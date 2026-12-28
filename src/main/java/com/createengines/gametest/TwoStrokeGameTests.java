package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.CrankGeometry;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CETwoStrokeBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The two two-strokes, built in the world from the test engine: a Ported Cylinder with no camshaft, which its crankcase
 * pumps, and one with a camshaft geared 1:1, which only a Supercharger fills.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TwoStrokeGameTests {

	private static final String BATCH = "two-stroke";

	/** Where the blower stands, on the head's east face, with its intake beyond it. */
	private static final BlockPos BLOWER = TestEngine.HEAD.east();

	/** A Ported Cylinder where the test engine's Cylinder is, with its piston and rod. */
	private static void port(GameTestHelper helper) {
		BlockState ported = CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP)
			.setValue(CylinderBlock.HAS_PISTON, true)
			.setValue(CylinderBlock.HAS_ROD, true);
		helper.setBlock(TestEngine.CYLINDER, ported);
	}

	/** The camshaft and all that turns it, gone. */
	private static void removeCam(GameTestHelper helper) {
		helper.setBlock(TestEngine.LOBE, Blocks.AIR);
		for (int x = 3; x <= 5; x++)
			helper.setBlock(new BlockPos(x, 4, 3), Blocks.AIR);
		helper.setBlock(new BlockPos(5, 3, 3), Blocks.AIR);
		helper.setBlock(new BlockPos(6, 3, 3), Blocks.AIR);
		helper.setBlock(new BlockPos(6, 4, 3), Blocks.AIR);
	}

	/**
	 * The test engine's camshaft regeared to the crank's own speed: its small cogwheel meshes a second small one, which
	 * turns the chain drives up to the camshaft. The lobe is set for a cam that fires at its own angle.
	 */
	private static void gearCamOneToOne(GameTestHelper helper) {
		helper.setBlock(new BlockPos(5, 3, 3), Blocks.AIR);
		helper.setBlock(new BlockPos(5, 2, 3), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()));
		helper.setBlock(new BlockPos(6, 2, 3), TestEngine.axisX(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState()));
		double tdc = CrankGeometry.topDeadCentreAngle(Axis.X, 0, Direction.UP);
		CamshaftBlockEntity cam = helper.getBlockEntity(TestEngine.LOBE);
		cam.lobeAngle.setValue((int) Math.round((tdc % 360 + 360) % 360 / CamshaftBlockEntity.LOBE_ANGLE_STEP));
	}

	/** A Supercharger turned by its own motor between the head and the air intake, which moves out beyond it. */
	private static void blow(GameTestHelper helper) {
		helper.setBlock(TestEngine.AIR_INTAKE, Blocks.AIR);
		helper.setBlock(BLOWER.east(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.EAST));
		helper.setBlock(BLOWER, CEBlocks.SUPERCHARGER.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Y));
		helper.setBlock(BLOWER.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.UP));
		CreativeMotorBlockEntity motor = helper.getBlockEntity(BLOWER.below());
		motor.generatedSpeed.setValue(128);
	}

	/** Plant oil as a pipe would deliver it: one fluid to the head, which shares it between its fuel and oil tanks. */
	private static void pipePlantOil(GameTestHelper helper) {
		CylinderHeadBlockEntity head = helper.getBlockEntity(TestEngine.HEAD);
		for (int push = 0; push < 2; push++)
			head.fluidCapability()
				.fill(new FluidStack(CEFluids.PLANT_OIL.get()
					.getSource(), 250), FluidAction.EXECUTE);
		helper.assertTrue(head.tank()
			.getFluidAmount() > 0 && head.oilTank()
				.getFluidAmount() > 0, "One pipe of plant oil should fill both tanks");
	}

	private static void runsOnItsOwn(GameTestHelper helper) {
		EngineSummary summary = summary(helper);
		CylinderStatus status = cylinder(helper);
		helper.assertTrue(status.faults() == 0, "No faults: " + status);
		helper.assertTrue(summary.state() == EngineState.RUNNING && summary.firing() == 1, "Should run on its own: " + summary
			+ ", " + status);
		helper.assertTrue(status.result() == CycleResult.FIRED, "Should be firing: " + status);
		float[] intervals = summary.firingIntervals();
		helper.assertTrue(intervals.length == 2 && Math.abs(intervals[0] - 360) < 1 && Math.abs(intervals[1] - 360) < 1,
			"One two-stroke fires once a turn: " + Arrays.toString(intervals));
	}

	@GameTest(template = "empty", batch = BATCH, timeoutTicks = 900)
	public static void aCrankcaseTwoStrokeRunsOnOnePipeOfPlantOil(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false, false);
		port(helper);
		removeCam(helper);
		pipePlantOil(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			runsOnItsOwn(helper);
			helper.assertTrue(cylinder(helper).lobe() == null, "No cam lobe times it");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = BATCH, timeoutTicks = 1700)
	public static void aBlownTwoStrokeRunsBehindASuperchargerWithItsCamAtCrankSpeed(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		port(helper);
		gearCamOneToOne(helper);
		blow(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(900, () -> {
			runsOnItsOwn(helper);
			CylinderStatus status = cylinder(helper);
			helper.assertTrue(status.lobe() != null && Math.abs(status.timingError()) < 7.5f, "Timed at 1:1: " + status);
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = BATCH, timeoutTicks = 900)
	public static void aBlownTwoStrokeWithNoSuperchargerSaysSoAndDoesNotRun(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		port(helper);
		gearCamOneToOne(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(600, () -> {
			CylinderStatus status = cylinder(helper);
			helper.assertTrue(CylinderFault.NO_BLOWER.in(status.faults()), "It should say it has no blower: " + status);
			helper.assertTrue(summary(helper).firing() == 0, "Nothing moves air through it: " + summary(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void theDesignerTakesATwoStrokeAndKeepsItsPorts(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		port(helper);
		removeCam(helper);
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 6, 6)) {
			BlockState state = helper.getBlockState(pos);
			// The template's wall is not part of the design
			if (!state.isAir() && !state.is(Blocks.BARRIER))
				blocks.add(helper.absolutePos(pos.immutable()));
		}
		PackRules.Result result = PackRules.check(helper.getLevel(), blocks);
		helper.assertTrue(result.accepted(), "A crankcase engine needs no camshaft to pack: " + result.reason() + " "
			+ result.offenders());
		PackedDesign design = PackedDesign.capture(helper.getLevel(), blocks);
		helper.assertTrue(design.entries()
			.stream()
			.anyMatch(entry -> entry.state()
				.is(CETwoStrokeBlocks.PORTED_CYLINDER.get())), "The design holds the Ported Cylinder");
		helper.succeed();
	}

	/** Two throws on an X axis crank, for the Bank Builder to fill. */
	private static void crank(GameTestHelper helper) {
		for (int x = 1; x <= 5; x++)
			helper.setBlock(new BlockPos(x, 3, 3), (x % 2 == 0 ? CEBlocks.CRANK_THROW : CEBlocks.CRANKSHAFT).getDefaultState()
				.setValue(BlockStateProperties.AXIS, Axis.X));
	}

	private static BankBuilderItem.Result bank(GameTestHelper helper, Player player, boolean precision, boolean free) {
		return BankBuilderItem.build(helper.getLevel(), helper.absolutePos(new BlockPos(2, 3, 3)), Direction.UP,
			BankBuilderItem.Layout.INLINE, precision, player, free);
	}

	private static void assertCylinders(GameTestHelper helper, Block block) {
		for (int x : new int[] {2, 4})
			helper.assertBlockPresent(block, new BlockPos(x, 4, 3));
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void theBankBuilderFillsATwoStrokeCrankWithPortsAndKeepsThemInAPrecisionBuild(GameTestHelper helper) {
		crank(helper);
		helper.setBlock(new BlockPos(2, 4, 3), CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP));
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		bank(helper, player, false, true);
		assertCylinders(helper, CETwoStrokeBlocks.PORTED_CYLINDER.get());
		bank(helper, player, true, true);
		assertCylinders(helper, CETwoStrokeBlocks.PRECISION_PORTED_CYLINDER.get());
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aBuilderCarryingOnlyPortedCylindersBuildsTwoStrokes(GameTestHelper helper) {
		crank(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory()
			.add(new ItemStack(CETwoStrokeBlocks.PORTED_CYLINDER.get(), 2));
		player.getInventory()
			.add(new ItemStack(CEBlocks.CYLINDER_HEAD.get(), 2));
		BankBuilderItem.Result result = bank(helper, player, false, false);
		helper.assertTrue(result.cylinders() == 2 && result.missing() == 0, "Both throws: " + result);
		assertCylinders(helper, CETwoStrokeBlocks.PORTED_CYLINDER.get());
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void theTimingToolSpacesCrankcaseTwoStrokesByTheirThrows(GameTestHelper helper) {
		crank(helper);
		helper.setBlock(new BlockPos(2, 4, 3), CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP));
		bank(helper, helper.makeMockPlayer(GameType.CREATIVE), false, true);
		TimingToolItem.Result timed = TimingToolItem.apply(helper.getLevel(), helper.absolutePos(new BlockPos(2, 3, 3)),
			FiringPlanner.Style.SMOOTH);
		helper.assertTrue(timed != null && timed.plan() != null && timed.cylinders() == 2 && timed.skipped() == 0,
			"Both cylinders, with no cam: " + timed);
		helper.assertTrue(timed.plan()
			.even() && timed.plan()
			.firings().length == 4, "Four firings a cycle, a quarter of it apart");
		CrankshaftBlockEntity first = helper.getBlockEntity(new BlockPos(2, 3, 3));
		CrankshaftBlockEntity second = helper.getBlockEntity(new BlockPos(4, 3, 3));
		helper.assertTrue(Math.abs(Math.floorMod(Math.round(first.throwAngle() - second.throwAngle()), 360) - 180) < 1,
			"Throws " + first.throwAngle() + " and " + second.throwAngle() + " should be opposite");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void theTimingToolSetsATwoStrokesLobeToTheAngleItFiresAt(GameTestHelper helper) {
		crank(helper);
		helper.setBlock(new BlockPos(2, 4, 3), CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP));
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		player.getInventory()
			.add(new ItemStack(CEBlocks.CAM_LOBE.get()));
		player.getInventory()
			.add(new ItemStack(CEBlocks.CAMSHAFT.get()));
		bank(helper, player, false, true);
		BlockPos primary = helper.absolutePos(new BlockPos(2, 3, 3));
		TimingToolItem.apply(helper.getLevel(), primary, FiringPlanner.Style.SMOOTH);
		EngineLayout layout = EngineScanner.scan(helper.getLevel(), primary);
		helper.assertTrue(layout.cylinders()
			.size() == 2, "Two cylinders: " + layout.cylinders());
		for (EngineLayout.Cylinder cylinder : layout.cylinders()) {
			double out = ((cylinder.lobeAngle() - cylinder.tdcAngle()) % 360 + 360) % 360;
			helper.assertTrue(cylinder.uniflow() && Math.min(out, 360 - out) < 1,
				"A cam at crank speed fires at its own angle: " + cylinder);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aSawCutsATwoStrokeFromEitherCylinder(GameTestHelper helper) {
		for (String name : new String[] {"ported_cylinder", "precision_ported_cylinder"})
			helper.assertTrue(helper.getLevel()
				.getRecipeManager()
				.byKey(ResourceLocation.fromNamespaceAndPath(CreateEngines.MOD_ID, name))
				.isPresent(), "no recipe loaded for " + name);
		helper.succeed();
	}
}
