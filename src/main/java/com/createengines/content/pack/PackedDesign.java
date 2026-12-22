package com.createengines.content.pack;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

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
		List<Entry> entries = new ArrayList<>(blocks.size());
		for (BlockPos pos : blocks) {
			BlockEntity entity = level.getBlockEntity(pos);
			CompoundTag data = entity == null ? null : entity.saveWithFullMetadata(level.registryAccess());
			entries.add(new Entry(pos.subtract(corner), level.getBlockState(pos), data));
		}
		PackedDesign design = new PackedDesign(new BlockPos(maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1), entries);
		int bytes = bytes(design.save());
		if (bytes > MAX_BYTES)
			throw new IllegalArgumentException("A design's saved data is at most " + MAX_BYTES + " bytes, not " + bytes);
		return design;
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
		for (Entry entry : entries)
			design.setBlock(corner.offset(entry.offset()), entry.state(), 3);
		for (Entry entry : entries) {
			BlockEntity target = design.getBlockEntity(corner.offset(entry.offset()));
			if (target != null && entry.data() != null)
				target.loadWithComponents(entry.data(), template.registryAccess());
		}
		return design;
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
