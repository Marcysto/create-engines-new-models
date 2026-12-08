package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.pad;
import static com.createengines.client.ShowcaseRun.set;

import java.util.function.BiConsumer;

import com.createengines.CreateEngines;
import com.createengines.client.ShowcaseRunStaging.Cued;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.governor.VariableGovernorBlockEntity;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEControlBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The 2.7 trailer's pad for 2.6's Stop and Go blocks (see {@link ShowcaseRun}): a gasoline inline four with no flywheel, with
 * a Variable Governor on its far journal, a Compression Brake in its cam line and a Create speedometer on the end of its
 * crank line; and east of it, behind a wall of its own, a twin-rotor rotary whose two exhausts each go out through an Exhaust
 * Brake. The speeds, the barks and the valve are the
 * mod's own. What is staged: the redstone, which cues set (target blocks set to a strength, as the GameTests do), and the
 * mod's own crank inertia given back to each engine for its shot ({@link ShowcaseRunStaging#light}), as the recorder's heavy
 * crank would slow every change down.
 */
final class ShowcaseRunStopGo {

	static final int STOP_GO_BAY = 18;
	private static final int THROWS = 4;
	/**
	 * The Variable Governor's two dials, shaft RPM: a slow idle, and the speed a full signal asks for. The trailer runs at an
	 * rpmScale of 3 (tools/trailer/record.py), so the engine itself turns at 40 to 120: any slower and a four fires too seldom
	 * to climb within a shot.
	 */
	private static final int LOW_IDLE = 120;
	private static final int HIGH_IDLE = 360;
	/** The rotary's corner on the pad, east of the four (its crank is a block in and two up from it). */
	static final BlockPos ROTARY = new BlockPos(14, 0, CZ - 2);

	/** The pad's two engines are heard one at a time: the four west of this line (blocks from the pad's corner), the rotary east. */
	private static final double SPLIT_X = 12;
	private static final java.util.Set<String> ROTARY_SHOTS = java.util.Set.of("exhaust_brake");

	private ShowcaseRunStopGo() {
	}

	/**
	 * Whether a sound at {@code x} on the pad of {@code bay} belongs to the shot: on this pad only the engine the shot frames is
	 * heard, or the bare-exhaust rotary drowns the muffled four. Every sound on any other pad passes.
	 */
	static boolean heard(String shot, int bay, double x) {
		if (bay != STOP_GO_BAY)
			return true;
		boolean east = x >= pad(STOP_GO_BAY).getX() + SPLIT_X;
		return east == ROTARY_SHOTS.contains(shot);
	}

	/** On top of the four's far journal, where a test-bed engine has its governor. */
	private static BlockPos governor(BlockPos at) {
		return at.offset(THROWS + 2, CY + 1, CZ);
	}

	/** In the cam line past the last lobe, in place of its second camshaft block. */
	private static BlockPos brake(BlockPos at) {
		return at.offset(THROWS + 3, CY + 1, CZ - 1);
	}

	static void build(ServerLevel level, ServerPlayer player) {
		ShowcaseRun.attempt("the governed four", () -> four(level, player, pad(STOP_GO_BAY)));
		ShowcaseRun.attempt("the braked rotary", () -> rotary(level, pad(STOP_GO_BAY).offset(ROTARY)));
		// A wall between the two, so the rotary does not stand behind the four in its shots, nor the four behind the rotary
		ShowcaseRun.attempt("the wall between", () -> ShowcaseRunBuild.crossWall(level, pad(STOP_GO_BAY), (int) SPLIT_X));
	}

	/**
	 * Where a shot's camera may stand: on this pad, the room of the engine it frames, west or east of the wall between them
	 * ({@link #build}); anywhere else, {@code courtyard}.
	 */
	static ShowcaseRunCameraPath.Room room(String shot, int bay, ShowcaseRunCameraPath.Room courtyard) {
		if (bay != STOP_GO_BAY)
			return courtyard;
		if (ROTARY_SHOTS.contains(shot))
			return new ShowcaseRunCameraPath.Room(SPLIT_X + 1.6, courtyard.x1(), courtyard.z0(), courtyard.z1(), courtyard.y0(),
				courtyard.y1());
		return new ShowcaseRunCameraPath.Room(courtyard.x0(), SPLIT_X - 0.6, courtyard.z0(), courtyard.z1(), courtyard.y0(),
			courtyard.y1());
	}

	private static void four(ServerLevel level, ServerPlayer player, BlockPos at) {
		// Gasoline and no flywheel (the gauge takes its place), so the speed answers the governor and the brake within a shot
		ShowcaseRunBuild.bank(level, player, at, BankBuilderItem.Layout.INLINE, THROWS,
			ShowcaseRun.Kit.plain(ShowcaseRun.Fuel.GASOLINE));
		BlockPos governor = governor(at);
		level.setBlock(governor, CEControlBlocks.VARIABLE_GOVERNOR.getDefaultState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(governor) instanceof VariableGovernorBlockEntity be) {
			be.low.setValue(LOW_IDLE);
			be.target.setValue(HIGH_IDLE);
		}
		// Its signal comes from the south, clear of the camshaft on its north side, which would take it as a fuel rack
		signal(level, governor.south(), 0);
		level.setBlock(brake(at), axisX(CEControlBlocks.COMPRESSION_BRAKE.getDefaultState()), Block.UPDATE_ALL);
		// A speedometer where the flywheel was, its dial to the north, where the camera mostly stands
		BlockState gauge = AllBlocks.SPEEDOMETER.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true);
		set(level, at, THROWS + 5, CY, CZ, gauge);
		CreateEngines.LOGGER.info("Showcase Stop and Go four: governor at {}, brake at {}", governor, brake(at));
	}

	/** The twin-rotor engine of the rotary pad, its two exhaust openings lifted a block onto an Exhaust Brake each. */
	private static void rotary(ServerLevel level, BlockPos corner) {
		ShowcaseRunBuild.rotary(level, corner);
		for (BlockPos housing : new BlockPos[] { TestEngine.HOUSING, TestEngine.HOUSING_2 }) {
			BlockPos valve = corner.offset(housing)
				.above();
			level.setBlock(valve.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.UP), Block.UPDATE_ALL);
			level.setBlock(valve, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		for (BlockPos housing : new BlockPos[] { TestEngine.HOUSING, TestEngine.HOUSING_2 })
			ShowcaseRunBuild.pipe(level, corner.offset(housing)
				.above(), (ManifoldBlock) CEControlBlocks.EXHAUST_BRAKE.get());
		for (BlockPos housing : new BlockPos[] { TestEngine.HOUSING, TestEngine.HOUSING_2 })
			signal(level, corner.offset(housing)
				.above()
				.south(), 0);
	}

	/**
	 * The rotary's starter is let go and its rotors timed with the other engines' (the pad's scene names only the four's crank).
	 * Added by {@link ShowcaseRun#schedule}, before the run starts: the step list is not to change while it is being run.
	 */
	static void schedule() {
		ShowcaseRun.STEPS.add(new ShowcaseRun.Step(260, () -> ShowcaseRun.server(server -> TimingToolItem.apply(server.overworld(),
			pad(STOP_GO_BAY).offset(ROTARY)
				.offset(TestEngine.PRIMARY),
			FiringPlanner.Style.SMOOTH))));
		ShowcaseRun.STEPS.add(new ShowcaseRun.Step(520, () -> ShowcaseRun.server(server -> server.overworld()
			.removeBlock(pad(STOP_GO_BAY).offset(ROTARY)
				.offset(TestEngine.STARTER_POWER), false))));
	}

	/** A target block gives whatever signal it is set to, as long as the block itself is not replaced (as in the GameTests). */
	private static void signal(ServerLevel level, BlockPos at, int power) {
		BlockState target = Blocks.TARGET.defaultBlockState();
		if (!level.getBlockState(at)
			.is(Blocks.TARGET))
			level.setBlock(at, target, Block.UPDATE_ALL);
		level.setBlock(at, target.setValue(BlockStateProperties.POWER, power), Block.UPDATE_ALL);
	}

	/** The speed of the engine whose first journal is at {@code crank}, for the log. */
	private static void log(ServerLevel level, BlockPos crank, String what) {
		if (level.getBlockEntity(crank) instanceof CrankshaftBlockEntity be)
			CreateEngines.LOGGER.info("Showcase Stop and Go, {}: {}", what, be.summary());
	}

	static void defineCues(BiConsumer<String, Cued> cue) {
		// The governor: from its low idle the signal goes to full, and the speed climbs after it, needle and all (a four takes some
		// seconds to get there, so it is one step, not several)
		cue.accept("governor_lever", new Cued(0, level -> ShowcaseRunStaging.light(level, STOP_GO_BAY)));
		cue.accept("governor_lever", new Cued(0.75, level -> {
			signal(level, governor(pad(STOP_GO_BAY)).south(), 15);
			log(level, pad(STOP_GO_BAY).offset(1, CY, CZ), "governor signal 15");
		}));
		cue.accept("governor_lever", new Cued(10.0, level -> log(level, pad(STOP_GO_BAY).offset(1, CY, CZ), "governed up")));
		// The compression brake: the cam line's fuel is cut (redstone beside a plain camshaft block) and the brake given a full
		// signal, and the four barks down to a stop
		cue.accept("compression_brake", new Cued(1.5, level -> {
			BlockPos at = pad(STOP_GO_BAY);
			level.setBlock(brake(at).west()
				.north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
			signal(level, brake(at).north(), 15);
			log(level, at.offset(1, CY, CZ), "fuel cut, brake on");
		}));
		for (double at : new double[] { 3.0, 6.0, 9.0, 11.5 })
			cue.accept("compression_brake", new Cued(at, level -> {
				log(level, pad(STOP_GO_BAY).offset(1, CY, CZ), "braking");
				if (level.getBlockEntity(brake(pad(STOP_GO_BAY))) instanceof com.createengines.content.camshaft.CompressionBrakeBlockEntity be)
					CreateEngines.LOGGER.info("Showcase Stop and Go, the brake: signal {}, strength {}, stress {}", be.signal(), be.strength(),
						be.stress());
			}));
		// The exhaust brake: both valves shut on a full signal and the rotary chokes down; near the end they let go
		cue.accept("exhaust_brake", new Cued(0, level -> lightRotary(level)));
		cue.accept("exhaust_brake", new Cued(1.0, level -> valves(level, 15)));
		cue.accept("exhaust_brake", new Cued(5.0, level -> valves(level, 0)));
	}

	private static void valves(ServerLevel level, int power) {
		BlockPos corner = pad(STOP_GO_BAY).offset(ROTARY);
		for (BlockPos housing : new BlockPos[] { TestEngine.HOUSING, TestEngine.HOUSING_2 })
			signal(level, corner.offset(housing)
				.above()
				.south(), power);
		log(level, corner.offset(TestEngine.PRIMARY), "exhaust brake " + power);
	}

	/** The rotary's crank is not the pad's first journal, which {@link ShowcaseRunStaging#light} looks at, so it is reached here. */
	private static void lightRotary(ServerLevel level) {
		ShowcaseRunStaging.light(level, pad(STOP_GO_BAY).offset(ROTARY)
			.offset(TestEngine.PRIMARY), "the braked rotary");
	}
}
