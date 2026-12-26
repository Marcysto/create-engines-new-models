package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.DesignLevel;
import com.createengines.content.pack.DesignOutlet;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

/**
 * What stands on a designer: real blocks with their real data (a fitted part's wear, the fuel in a head) in a design level of their
 * own, which nothing ticks. Saved as the design and the cell of its lowest corner, so a block stays where the player put it.
 */
public final class DesignerBuild {

	private static final String DESIGN = "design";
	private static final String AT = "at";
	private static final String DRAFT = "draft";

	private final Level world;
	/** A draft's parts are no one's: see {@link DesignerDraft}. Kept with the build, so that the two cannot come apart. */
	private boolean draft;
	private final DesignerLinks links = new DesignerLinks();
	private final @Nullable DesignOutlet heard;
	private DesignLevel level;

	public DesignerBuild(Level world) {
		this(world, null);
	}

	/** A build that is heard in the world through {@code heard} as it is worked on. */
	DesignerBuild(Level world, @Nullable DesignOutlet heard) {
		this.world = world;
		this.heard = heard;
		clear();
	}

	/** Whether what stands here was set down without being paid for, so none of it may leave the designer. */
	public boolean draft() {
		return draft;
	}

	void draft(boolean draft) {
		this.draft = draft;
	}

	/** Whether a tag {@link #save} or {@link #seen} wrote is of a draft. */
	public static boolean drafted(CompoundTag tag) {
		return tag.getBoolean(DRAFT);
	}

	/** The belt or chain being run through it. */
	DesignerLinks links() {
		return links;
	}

	public SchematicLevel level() {
		return level;
	}

	/** Where every block stands, in the design level: lowest first, then north to south and west to east. */
	public List<BlockPos> blocks() {
		List<BlockPos> found = new ArrayList<>();
		// The level keys its blocks by their offset from the corner, which is the cell
		level.getBlockMap()
			.forEach((cell, state) -> {
				if (!state.isAir())
					found.add(DesignerGrid.at(cell));
			});
		found.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY)
			.thenComparingInt(BlockPos::getZ)
			.thenComparingInt(BlockPos::getX));
		return found;
	}

	public boolean isEmpty() {
		return blocks().isEmpty();
	}

	/** The cell of the lowest corner of what stands here, or null with nothing standing. */
	public @Nullable BlockPos corner() {
		List<BlockPos> blocks = blocks();
		if (blocks.isEmpty())
			return null;
		int x = Integer.MAX_VALUE, y = Integer.MAX_VALUE, z = Integer.MAX_VALUE;
		for (BlockPos at : blocks) {
			x = Math.min(x, at.getX());
			y = Math.min(y, at.getY());
			z = Math.min(z, at.getZ());
		}
		return DesignerGrid.cellOf(new BlockPos(x, y, z));
	}

	/** The designer is gone from the world: see {@link DesignLevel#forget}. */
	void forget() {
		level.forget();
	}

	/** Empties the designer; a draft stays one. */
	public void clear() {
		if (level != null)
			level.forget();
		level = new DesignLevel(PackedEngine.CORNER, world);
		level.open(heard);
		links.forget();
	}

	/** Puts a design on the designer, its lowest corner in {@code corner}, in place of what stood there. */
	public void load(PackedDesign design, BlockPos corner) {
		clear();
		// Blocks set down all at once are not each to be heard
		level.open(null);
		design.fill(level, DesignerGrid.at(corner), world);
		DesignerMultiblocks.join(level, blocks());
		level.open(heard);
	}

	/** The build as the designer saves it; empty with nothing standing. */
	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		if (draft)
			tag.putBoolean(DRAFT, true);
		BlockPos corner = corner();
		if (corner == null)
			return tag;
		tag.put(DESIGN, PackedDesign.kept(level, blocks())
			.save());
		tag.putIntArray(AT, new int[] {corner.getX(), corner.getY(), corner.getZ()});
		return tag;
	}

	/**
	 * Reads what {@link #save} wrote.
	 *
	 * @throws IllegalArgumentException if the tag is damaged
	 */
	public void read(CompoundTag tag) {
		clear();
		draft = drafted(tag);
		if (!tag.contains(DESIGN))
			return;
		int[] at = tag.getIntArray(AT);
		if (at.length != 3)
			throw new IllegalArgumentException("A designer's build says where its corner stands");
		load(PackedDesign.loadKept(tag.getCompound(DESIGN), world.registryAccess()), new BlockPos(at[0], at[1], at[2]));
	}

	/** The same as a client is told of it: each block entity's update tag, not what it saves. Empty with nothing standing. */
	public CompoundTag seen() {
		CompoundTag tag = new CompoundTag();
		if (draft)
			tag.putBoolean(DRAFT, true);
		BlockPos corner = corner();
		if (corner == null)
			return tag;
		tag.put(DESIGN, PackedDesign.seen(level, blocks())
			.save());
		tag.putIntArray(AT, new int[] {corner.getX(), corner.getY(), corner.getZ()});
		return tag;
	}

	/** On the client: a level holding what {@link #seen} told of. */
	public static SchematicLevel view(CompoundTag seen, Level world) {
		SchematicLevel view = new SchematicLevel(PackedEngine.CORNER, world);
		if (!seen.contains(DESIGN))
			return view;
		int[] at = seen.getIntArray(AT);
		if (at.length == 3)
			PackedDesign.loadKept(seen.getCompound(DESIGN), world.registryAccess())
				.fillSeen(view, DesignerGrid.at(new BlockPos(at[0], at[1], at[2])), world);
		return view;
	}
}
