package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.ExhaustManifoldBlock;
import com.createengines.content.airflow.HiFlowManifoldBlockEntity;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortKind;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.engine.EngineState;
import com.createengines.engine.sim.PipeBore;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEAirflowBlocks;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Hi-flow manifolds (2.8): drop-in swaps for the standard pipes that keep the run, a run judged by its share of wide pipe
 * at its mouth and through its body, and goggles told what the run is doing. Test engine as in {@link TestEngine}, with its
 * intake led up through two pipes (body, then mouth) and its exhaust up through one.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class HiFlowManifoldGameTests {

	/** The intake pipe against the head (the run's body) and the one under the opening (its mouth). */
	private static final BlockPos BODY = TestEngine.AIR_INTAKE;
	private static final BlockPos MOUTH = BODY.above();
	private static final BlockPos EXHAUST_PIPE = TestEngine.EXHAUST;

	private static BlockState pipe(Block block, Direction... open) {
		BlockState state = block.defaultBlockState();
		for (Direction direction : open)
			state = state.setValue(ManifoldBlock.CONNECTIONS.get(direction), true);
		return state;
	}

	private static void intake(GameTestHelper helper, Block body, Block mouth) {
		helper.setBlock(MOUTH.above(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(BODY, pipe(body, Direction.SOUTH, Direction.UP));
		helper.setBlock(MOUTH, pipe(mouth, Direction.DOWN, Direction.UP));
	}

	private static void exhaust(GameTestHelper helper, Block pipe) {
		helper.setBlock(EXHAUST_PIPE.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(EXHAUST_PIPE, pipe(pipe, Direction.EAST, Direction.UP));
	}

	private static EngineLayout.PortNetwork network(GameTestHelper helper, PortKind kind) {
		EngineLayout layout = EngineScanner.scan(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY));
		if (layout == null)
			helper.fail("no engine");
		return layout.ports()
			.stream()
			.filter(network -> network.kind() == kind)
			.findFirst()
			.orElseThrow(() -> new AssertionError("no " + kind + " line in " + layout.ports()));
	}

	private static void expect(GameTestHelper helper, Block body, Block mouth, PipeBore bore) {
		intake(helper, body, mouth);
		EngineLayout.PortNetwork network = network(helper, PortKind.INTAKE);
		helper.assertTrue(network.openings() == 1 && network.heads() == 1 && network.pipes()
			.size() == 2, "the same run whatever its pipes are: " + network);
		helper.assertTrue(network.bore()
			.equals(bore), body + " body and " + mouth + " mouth should be " + bore + ", not " + network.bore());
	}

	/** Every mix of wide and standard pipe in the run keeps the run, and is judged by where the wide pipe is. */
	@GameTest(template = "empty_large", timeoutTicks = 100)
	public static void aRunIsJudgedByWhereItsWidePipeIs(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		Block thin = CEBlocks.INTAKE_MANIFOLD.get();
		Block wide = CEAirflowBlocks.HI_FLOW_INTAKE_MANIFOLD.get();
		expect(helper, thin, thin, PipeBore.THIN);
		expect(helper, wide, wide, new PipeBore(1, 1));
		expect(helper, wide, thin, new PipeBore(0, 1));
		expect(helper, thin, wide, new PipeBore(1, 0));
		helper.succeed();
	}

	/** A Hi-flow pipe joins a standard one like any pipe: placed beside it, each opens towards the other. */
	@GameTest(template = "empty_large", timeoutTicks = 100)
	public static void aHiFlowPipeJoinsAStandardOne(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(BODY, Blocks.AIR);
		helper.setBlock(MOUTH, pipe(CEBlocks.INTAKE_MANIFOLD.get(), Direction.UP));
		BlockState placed = EngineRigs.placePipe(helper, CEAirflowBlocks.HI_FLOW_INTAKE_MANIFOLD.get(), BODY);
		helper.assertTrue(placed.getValue(ManifoldBlock.CONNECTIONS.get(Direction.UP)), "opens towards the standard pipe above");
		helper.assertTrue(placed.getValue(ManifoldBlock.CONNECTIONS.get(Direction.SOUTH)), "and towards the head");
		helper.setBlock(BODY, placed);
		helper.assertTrue(helper.getBlockState(MOUTH)
			.getValue(ManifoldBlock.CONNECTIONS.get(Direction.DOWN)), "the standard pipe opens towards it");
		// An exhaust pipe will not take it, wide or not
		helper.assertFalse(CEAirflowBlocks.HI_FLOW_EXHAUST_MANIFOLD.get()
			.acceptsPipe(CEAirflowBlocks.HI_FLOW_EXHAUST_MANIFOLD.getDefaultState(), Direction.UP, PortKind.INTAKE), "kinds stay apart");
		helper.succeed();
	}

	/** A wrench turning a turbo so a face opens towards a pipe beside it joins that pipe, as placing it there would. */
	@GameTest(template = "empty_large", timeoutTicks = 100)
	public static void aTurboTurnedTowardsAPipeJoinsIt(GameTestHelper helper) {
		BlockPos turbo = new BlockPos(10, 2, 10);
		BlockPos pipe = turbo.east();
		helper.setBlock(pipe, pipe(CEAirflowBlocks.HI_FLOW_INTAKE_MANIFOLD.get()));
		// Facing east, the east face is the intake end of the compressor; facing up, it is a side port
		helper.setBlock(turbo, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(com.createengines.content.turbo.TurbochargerBlock.FACING, Direction.UP));
		helper.assertTrue(helper.getBlockState(pipe)
			.getValue(ManifoldBlock.CONNECTIONS.get(Direction.WEST)), "a side port takes the pipe when placed");
		helper.setBlock(pipe, pipe(CEAirflowBlocks.HI_FLOW_INTAKE_MANIFOLD.get()));
		helper.setBlock(turbo, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(com.createengines.content.turbo.TurbochargerBlock.FACING, Direction.WEST));
		helper.assertFalse(helper.getBlockState(pipe)
			.getValue(ManifoldBlock.CONNECTIONS.get(Direction.WEST)), "on the turbine end an intake pipe stays shut");
		helper.setBlock(turbo, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(com.createengines.content.turbo.TurbochargerBlock.FACING, Direction.UP));
		helper.assertTrue(helper.getBlockState(pipe)
			.getValue(ManifoldBlock.CONNECTIONS.get(Direction.WEST)), "turned so the side faces the pipe, it joins");
		helper.succeed();
	}

	/**
	 * A running engine on Hi-flow pipe both sides tells each pipe its run's gain and that the two sides are even, and a
	 * glow lit on its exhaust is only a look: the engine runs on, and is not scanned again.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 900)
	public static void aRunningEngineTellsItsHiFlowPipesWhatTheirRunIsDoing(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		Block wideIntake = CEAirflowBlocks.HI_FLOW_INTAKE_MANIFOLD.get();
		intake(helper, wideIntake, wideIntake);
		exhaust(helper, CEAirflowBlocks.HI_FLOW_EXHAUST_MANIFOLD.get());
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(600, () -> {
			helper.assertTrue(EngineRigs.summary(helper)
				.state() == EngineState.RUNNING, "runs on Hi-flow pipe: " + EngineRigs.summary(helper));
			HiFlowManifoldBlockEntity.Reading intake = helper.<HiFlowManifoldBlockEntity>getBlockEntity(BODY)
				.reading();
			HiFlowManifoldBlockEntity.Reading exhaust = helper.<HiFlowManifoldBlockEntity>getBlockEntity(EXHAUST_PIPE)
				.reading();
			helper.assertTrue(intake != null && exhaust != null, "both pipes hear from the engine: " + intake + ", " + exhaust);
			helper.assertTrue(intake.gain() == 15 && intake.loss() == 3 && intake.heat() == -1, "a wide intake: " + intake);
			helper.assertTrue(intake.side() == HiFlowManifoldBlockEntity.BALANCED, "both sides wide are even: " + intake);
			helper.assertTrue(exhaust.heat() >= 0 && exhaust.heat() < 100, "a single cylinder is well inside the margin: " + exhaust);
			helper.assertFalse(helper.getBlockState(EXHAUST_PIPE)
				.getValue(ExhaustManifoldBlock.HOT), "and does not glow");
			ExhaustManifoldBlock.setHot(helper.getLevel(), helper.absolutePos(EXHAUST_PIPE), true);
		});
		helper.runAtTickTime(700, () -> {
			helper.assertTrue(helper.getBlockState(EXHAUST_PIPE)
				.getValue(ExhaustManifoldBlock.HOT), "the glow stays as it was set");
			helper.assertTrue(EngineRigs.summary(helper)
				.state() == EngineState.RUNNING, "a glow changes nothing the engine does: " + EngineRigs.summary(helper));
			helper.assertTrue(helper.<HiFlowManifoldBlockEntity>getBlockEntity(BODY)
				.reading() != null, "and the engine was not taken apart and built again");
			helper.succeed();
		});
	}

	/** Thin pipe on one side only: goggles on the wide side say the other side holds the engine back. */
	@GameTest(template = "empty_large", timeoutTicks = 700)
	public static void aWideIntakeOnAStandardExhaustIsHeldBackByTheExhaust(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		Block wideIntake = CEAirflowBlocks.HI_FLOW_INTAKE_MANIFOLD.get();
		intake(helper, wideIntake, wideIntake);
		exhaust(helper, CEBlocks.EXHAUST_MANIFOLD.get());
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> {
			HiFlowManifoldBlockEntity.Reading intake = helper.<HiFlowManifoldBlockEntity>getBlockEntity(BODY)
				.reading();
			helper.assertTrue(intake != null && intake.side() == HiFlowManifoldBlockEntity.OTHER_SIDE,
				"the standard exhaust holds it back: " + intake);
			helper.succeed();
		});
	}
}
