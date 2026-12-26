package com.createengines.content.pack;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A design as a pack keeps it (benchtop designer, docs/ROADMAP-3.0.md): every block's final state and the whole of its block
 * entity data (wear, paint, fuel, gears, a silo's contents), with positions counted from the design's lowest corner. It is filled
 * into a design level from those final states, never by placing, since a design level runs no neighbour updates. Saved as one
 * NBT compound, which is what a packed block stores and an unpacked engine is rebuilt from.
 * <p>
 * The saved size is capped at {@link #MAX_BYTES} uncompressed, as a blueprint import is, which also stops a pack from
 * compressing storage without limit. Reading is defensive: a tag that names no block, or holds a position outside its own size,
 * is refused with {@link IllegalArgumentException}.
 */
public final class PackedDesign {

	/** Most bytes of NBT a design may hold, uncompressed: the cap blueprint imports have. */
	public static final int MAX_BYTES = 1 << 20;

	/** Most blocks a design may hold, so a hostile tag cannot make a level of millions. */
	public static final int MAX_BLOCKS = 32 * 32 * 32;

	private static final String SIZE = "size";
	private static final String BLOCKS = "blocks";
	private static final String POS = "pos";
	private static final String STATE = "state";
	private static final String DATA = "data";

	/** One block of a design. */
	public record Entry(BlockPos offset, BlockState state, @Nullable CompoundTag data) {
	}

	private final BlockPos size;
	private final List<Entry> entries;

	private PackedDesign(BlockPos size, List<Entry> entries) {
		this.size = size;
		this.entries = entries;
	}

	/**
	 * The same design with its crank standing still: a pack that is put somewhere does not arrive running, whatever it was taken
	 * from. Oil and heat stay as they were saved.
	 */
	PackedDesign atRest() {
		List<Entry> still = new ArrayList<>(entries.size());
		for (Entry entry : entries) {
			CompoundTag data = entry.data();
			if (data != null && data.contains("Motion")) {
				data = data.copy();
				data.getCompound("Motion")
					.putDouble("Omega", 0);
			}
			still.add(new Entry(entry.offset(), entry.state(), data));
		}
		return new PackedDesign(size, still);
	}

	/** Edges of the design's bounding box, in blocks. */
	public BlockPos size() {
		return size;
	}

	public List<Entry> entries() {
		return entries;
	}

	/**
	 * Takes the blocks at {@code blocks} (all of them non-air) out of {@code level}, with their data.
	 *
	 * @throws IllegalArgumentException if there are none, or more than {@link #MAX_BLOCKS}, or the saved data is over {@link #MAX_BYTES}
	 */
	public static PackedDesign capture(Level level, Collection<BlockPos> blocks) {
		return capture(level, blocks, entity -> entity.saveWithFullMetadata(level.registryAccess()));
	}

	/**
	 * The same blocks as a client would be told of them: each block entity's update tag, not what it saves. This is what a pack
	 * sends to be drawn and to have its outline made.
	 */
	public static PackedDesign seen(Level level, Collection<BlockPos> blocks) {
		return capture(level, blocks, entity -> entity.getUpdateTag(level.registryAccess()));
	}

	/** {@link #capture} with no cap on the saved data: what a benchtop designer keeps of its build, which the cap meets when packed. */
	public static PackedDesign kept(Level level, Collection<BlockPos> blocks) {
		return capture(level, blocks, entity -> entity.saveWithFullMetadata(level.registryAccess()), Integer.MAX_VALUE);
	}

	private static PackedDesign capture(Level level, Collection<BlockPos> blocks, Function<BlockEntity, CompoundTag> read) {
		return capture(level, blocks, read, MAX_BYTES);
	}

	private static PackedDesign capture(Level level, Collection<BlockPos> blocks, Function<BlockEntity, CompoundTag> read, int cap) {
		if (blocks.isEmpty())
			throw new IllegalArgumentException("A design holds at least one block");
		if (blocks.size() > MAX_BLOCKS)
			throw new IllegalArgumentException("A design holds at most " + MAX_BLOCKS + " blocks, not " + blocks.size());
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (BlockPos pos : blocks) {
			minX = Math.min(minX, pos.getX());
			minY = Math.min(minY, pos.getY());
			minZ = Math.min(minZ, pos.getZ());
			maxX = Math.max(maxX, pos.getX());
			maxY = Math.max(maxY, pos.getY());
			maxZ = Math.max(maxZ, pos.getZ());
		}
		BlockPos corner = new BlockPos(minX, minY, minZ);
		BlockPos size = new BlockPos(maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1);
		List<Entry> entries = new ArrayList<>(blocks.size());
		for (BlockPos pos : blocks) {
			BlockEntity entity = level.getBlockEntity(pos);
			CompoundTag data = entity == null ? null : PackedPositions.relative(read.apply(entity), corner, size);
			entries.add(new Entry(pos.subtract(corner), level.getBlockState(pos), data));
		}
		PackedDesign design = new PackedDesign(size, entries);
		int bytes = cap == Integer.MAX_VALUE ? 0 : bytes(design.save());
		if (bytes > cap)
			throw new IllegalArgumentException("A design's saved data is at most " + cap + " bytes, not " + bytes);
		return design;
	}

	/** The edges of a saved design, read without loading its blocks, or null if the tag holds none that reads. */
	static @Nullable BlockPos sizeOf(CompoundTag tag) {
		int[] edges = tag.getIntArray(SIZE);
		return edges.length == 3 && edges[0] > 0 && edges[1] > 0 && edges[2] > 0 ? new BlockPos(edges[0], edges[1], edges[2]) : null;
	}

	/** The design as the NBT a packed block stores. */
	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putIntArray(SIZE, new int[] {size.getX(), size.getY(), size.getZ()});
		ListTag list = new ListTag();
		for (Entry entry : entries) {
			CompoundTag one = new CompoundTag();
			one.putIntArray(POS, new int[] {entry.offset().getX(), entry.offset().getY(), entry.offset().getZ()});
			one.put(STATE, NbtUtils.writeBlockState(entry.state()));
			if (entry.data() != null)
				one.put(DATA, entry.data().copy());
			list.add(one);
		}
		tag.put(BLOCKS, list);
		return tag;
	}

	/**
	 * Reads a design saved by {@link #save}.
	 *
	 * @throws IllegalArgumentException if the tag is over {@link #MAX_BYTES}, is malformed, names a block that is not registered, or places a block outside its size
	 */
	public static PackedDesign load(CompoundTag tag, HolderLookup.Provider registries) {
		int saved = bytes(tag);
		if (saved > MAX_BYTES)
			throw new IllegalArgumentException("A design's saved data is at most " + MAX_BYTES + " bytes, not " + saved);
		return loadKept(tag, registries);
	}

	/** {@link #load} with no cap on the saved data, for a tag written by {@link #kept} or {@link #seen}. */
	public static PackedDesign loadKept(CompoundTag tag, HolderLookup.Provider registries) {
		int[] edges = tag.getIntArray(SIZE);
		if (edges.length != 3 || edges[0] < 1 || edges[1] < 1 || edges[2] < 1 || (long) edges[0] * edges[1] * edges[2] > Integer.MAX_VALUE)
			throw new IllegalArgumentException("A design's size is three edges of at least one block");
		ListTag list = tag.getList(BLOCKS, Tag.TAG_COMPOUND);
		if (list.size() > MAX_BLOCKS)
			throw new IllegalArgumentException("A design holds at most " + MAX_BLOCKS + " blocks, not " + list.size());
		List<Entry> entries = new ArrayList<>(list.size());
		var blocks = registries.lookupOrThrow(Registries.BLOCK);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag one = list.getCompound(i);
			int[] at = one.getIntArray(POS);
			if (at.length != 3 || at[0] < 0 || at[1] < 0 || at[2] < 0 || at[0] >= edges[0] || at[1] >= edges[1] || at[2] >= edges[2])
				throw new IllegalArgumentException("A block of the design lies outside its size");
			CompoundTag stateTag = one.getCompound(STATE);
			ResourceLocation name = stateTag.contains("Name", Tag.TAG_STRING) ? ResourceLocation.tryParse(stateTag.getString("Name")) : null;
			if (name == null || blocks.get(ResourceKey.create(Registries.BLOCK, name)).isEmpty())
				throw new IllegalArgumentException("A block of the design is not registered: " + stateTag.getString("Name"));
			entries.add(new Entry(new BlockPos(at[0], at[1], at[2]), NbtUtils.readBlockState(blocks, stateTag),
				one.contains(DATA, Tag.TAG_COMPOUND) ? one.getCompound(DATA) : null));
		}
		return new PackedDesign(new BlockPos(edges[0], edges[1], edges[2]), entries);
	}

	/**
	 * Fills a design level with the design, its lowest corner at {@code corner}: final states first, then each block's data. The
	 * level is a {@link SchematicLevel} over {@code template}, as the stage 0 spike's is.
	 */
	public SchematicLevel build(Level template, BlockPos corner) {
		SchematicLevel design = new SchematicLevel(corner, template);
		fill(design, corner, template);
		return design;
	}

	/** {@link #build} into a design level that already stands, the design's lowest corner at {@code corner}. */
	public void fill(SchematicLevel design, BlockPos corner, Level template) {
		for (Entry entry : entries)
			design.setBlock(corner.offset(entry.offset()), entry.state(), 3);
		for (Entry entry : entries) {
			BlockEntity target = design.getBlockEntity(corner.offset(entry.offset()));
			if (target != null && entry.data() != null)
				// Not how it turned when it was recorded: a crank that remembers another level's network joins none here
				target.loadWithComponents(PackUnpacker.scrubbed(PackedPositions.absolute(entry.data(), corner, size)),
					template.registryAccess());
		}
	}

	/** {@link #build} for a design taken with {@link #seen}: each block entity is told its data as a client is. */
	public SchematicLevel buildSeen(Level template, BlockPos corner) {
		SchematicLevel design = new SchematicLevel(corner, template);
		fillSeen(design, corner, template);
		return design;
	}

	/** {@link #fill} for a design taken with {@link #seen}. */
	public void fillSeen(SchematicLevel design, BlockPos corner, Level template) {
		for (Entry entry : entries)
			design.setBlock(corner.offset(entry.offset()), entry.state(), 3);
		for (Entry entry : entries) {
			BlockEntity target = design.getBlockEntity(corner.offset(entry.offset()));
			if (target != null && entry.data() != null)
				target.handleUpdateTag(PackedPositions.absolute(entry.data(), corner, size), template.registryAccess());
		}
	}

	/** Bytes of NBT a tag takes to write, uncompressed. */
	static int bytes(CompoundTag tag) {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try {
			NbtIo.write(tag, new DataOutputStream(out));
		} catch (IOException e) {
			throw new IllegalStateException("A byte array does not fail to write", e);
		}
		return out.size();
	}
}
