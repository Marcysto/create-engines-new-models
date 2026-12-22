package com.createengines.content.pack;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.EngineAttachments;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.engine.topology.GearRatios;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the bench accepts to pack (benchtop designer, docs/ROADMAP-3.0.md): one engine, and nothing in the design that is not part
 * of it. The bench runs the real scanner, so a design is valid exactly when the same blocks would run in the world.
 * <p>
 * Every block of the design gets one {@link Role}: one of the engine's own parts, on the drive line from its crank (anything
 * Create's rotation propagation joins), on a fluid line to one of its feeds, carried (touching one of those, drawn and given back
 * with no job), or loose. A block in the {@link #REFUSED} tag, or one that makes power of its own, is refused wherever it is; a
 * loose block is refused too. Either way {@link Result#offenders()} names them so the bench can mark them. Reads only.
 */
public final class PackRules {

	/** Blocks that never pack: another packed engine, motors, steam engines, other mods' generators, contraptions and trains. */
	public static final TagKey<net.minecraft.world.level.block.Block> REFUSED = TagKey.create(Registries.BLOCK,
		ResourceLocation.fromNamespaceAndPath(CreateEngines.MOD_ID, "pack_refused"));

	/** Most kinetic blocks looked through for the drive line. */
	static final int DRIVE_LIMIT = 512;

	/** What a block of a design does for the engine in it. */
	public enum Role {
		/** One of the engine's own parts, as the scanner found it. */
		ENGINE,
		/** A kinetic block joined to the crank by Create's propagation: shafts, cogs, gearboxes, belts, chains. */
		DRIVE,
		/** A pipe, pump, valve or tank that reaches one of the engine's fluid ports, or a Black Box beside it. */
		FLUID,
		/** Touches the engine, its drive line or its fluid line: drawn, saved and given back, with no job. */
		CARRIED,
		/** Belongs to no engine. Refused. */
		LOOSE,
		/** Never packs: in the {@link #REFUSED} tag, or makes power of its own. Refused. */
		REFUSED
	}

	/** Why a design is not accepted. */
	public enum Reason {
		/** Accepted. */
		NONE,
		/** The scanner finds no working engine in the design. */
		NO_ENGINE,
		/** More than one engine: separate crank lines in the design, each of which would be packed alone. */
		SEVERAL_ENGINES,
		/** The engine's crank line is geared 1:1 to another: one coupled engine in the world, which is not packed together. */
		COUPLED_LINES,
		/** A block that may never be in a pack. */
		REFUSED_BLOCKS,
		/** A block that belongs to no engine. */
		LOOSE_BLOCKS
	}

	/**
	 * The verdict on a design.
	 *
	 * @param reason    why it is refused, or {@link Reason#NONE}
	 * @param offenders the blocks at fault, empty when accepted or when no one block is to blame
	 * @param layout    the engine the scanner found, null when there is none
	 * @param roles     every block of the design, and what it does
	 */
	public record Result(Reason reason, Set<BlockPos> offenders, EngineLayout layout, Map<BlockPos, Role> roles) {

		public boolean accepted() {
			return reason == Reason.NONE;
		}
	}

	private PackRules() {
	}

	/**
	 * Checks the design whose blocks are {@code blocks} (every block that is not air) in {@code level}. The level is the bench's
	 * design level, or any level holding the design, as the tests do.
	 */
	public static Result check(Level level, Collection<BlockPos> blocks) {
		Map<BlockPos, Role> roles = new HashMap<>();
		// In the caller's order, so that of two engines the one listed first is the one that stays
		Set<BlockPos> design = new LinkedHashSet<>();
		for (BlockPos pos : blocks)
			design.add(pos.immutable());

		// One crank line or one rotor line: the scanner is asked from every crank, and must meet the same engine from each
		EngineLayout layout = null;
		Set<BlockPos> cranks = new LinkedHashSet<>();
		for (BlockPos pos : design)
			cranks.addAll(EngineScanner.crankSeeds(level, pos));
		for (BlockPos seed : cranks) {
			if (layout != null && layout.members().contains(seed))
				continue;
			EngineLayout found = EngineScanner.scan(level, seed);
			if (!working(found))
				continue;
			if (layout != null)
				return refused(Reason.SEVERAL_ENGINES, offendersOf(found, design), layout, roles);
			layout = found;
		}
		if (layout == null)
			return refused(Reason.NO_ENGINE, Set.of(), null, roles);
		if (layout.lines() > 1)
			return refused(Reason.COUPLED_LINES, Set.of(), layout, roles);

		for (BlockPos pos : layout.members())
			if (design.contains(pos))
				roles.put(pos, Role.ENGINE);

		// Everything Create's propagation joins to the crank is on the drive line
		for (BlockPos pos : GearRatios.from(level, layout.members(), DRIVE_LIMIT).keySet())
			if (design.contains(pos))
				roles.putIfAbsent(pos, Role.DRIVE);
		for (BlockPos pos : EngineAttachments.find(level, layout.members(), EngineAttachments.MAX_FLUID_BLOCKS)
			.blocks())
			if (design.contains(pos))
				roles.putIfAbsent(pos, Role.FLUID);

		// Carried: touching a block with a job, one step and no further, so a chain of loose blocks never joins in
		Set<BlockPos> working = new HashSet<>(roles.keySet());
		Deque<BlockPos> touching = new ArrayDeque<>(working);
		while (!touching.isEmpty()) {
			BlockPos at = touching.poll();
			for (Direction side : Direction.values()) {
				BlockPos next = at.relative(side);
				if (design.contains(next) && !roles.containsKey(next))
					roles.put(next.immutable(), Role.CARRIED);
			}
		}
		for (BlockPos pos : design)
			roles.putIfAbsent(pos, Role.LOOSE);

		Set<BlockPos> refusedBlocks = new LinkedHashSet<>();
		Set<BlockPos> loose = new LinkedHashSet<>();
		for (BlockPos pos : design) {
			if (refusedBlock(level, pos, roles.get(pos), layout)) {
				roles.put(pos, Role.REFUSED);
				refusedBlocks.add(pos);
			} else if (roles.get(pos) == Role.LOOSE)
				loose.add(pos);
		}
		if (!refusedBlocks.isEmpty())
			return refused(Reason.REFUSED_BLOCKS, refusedBlocks, layout, roles);
		if (!loose.isEmpty())
			return refused(Reason.LOOSE_BLOCKS, loose, layout, roles);
		return new Result(Reason.NONE, Set.of(), layout, roles);
	}

	private static boolean working(EngineLayout layout) {
		return layout != null && !layout.incomplete() && !layout.cylinders()
			.isEmpty();
	}

	/** The blocks of the second engine the scanner found, as far as they are in the design. */
	private static Set<BlockPos> offendersOf(EngineLayout other, Set<BlockPos> design) {
		Set<BlockPos> found = new LinkedHashSet<>();
		for (BlockPos pos : other.members())
			if (design.contains(pos))
				found.add(pos);
		return found;
	}

	/** Whether the block at {@code pos} may never be in a pack. The engine's own parts are exempt from the power check. */
	private static boolean refusedBlock(Level level, BlockPos pos, Role role, EngineLayout layout) {
		BlockState state = level.getBlockState(pos);
		if (state.is(REFUSED))
			return true;
		if (role == Role.ENGINE || layout.members()
			.contains(pos))
			return false;
		return level.getBlockEntity(pos) instanceof GeneratingKineticBlockEntity;
	}

	private static Result refused(Reason reason, Set<BlockPos> offenders, EngineLayout layout, Map<BlockPos, Role> roles) {
		return new Result(reason, offenders, layout, roles);
	}
}
