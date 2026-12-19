package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.differential.SummingDifferentialBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.sim.DifferentialSum;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDrivelineBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Two real engines on one summing differential, its output driving a press: a spark engine against a diesel, a big engine
 * against a small one, and one starved of fuel mid-run with the overrun clutch off and on.
 * <p>
 * Engine A is {@link TestEngine} with its camshaft drive moved to the west end of its crankshaft, so the differential can
 * sit against the east end; engine B is the same engine four blocks east of A, its crankshaft starting at the other side.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SummingTwoEngineGameTests {

	/** Room to the west of engine A for its cam drive. */
	private static final BlockPos ORIGIN_A = new BlockPos(2, 0, 0);
	private static final BlockPos ORIGIN_B = ORIGIN_A.east(4);
	private static final BlockPos DIFF = ORIGIN_B.offset(0, 2, 2);
	private static final BlockPos OUT = DIFF.north();
	private static final BlockPos PRIMARY_A = ORIGIN_A.offset(TestEngine.PRIMARY);
	private static final BlockPos PRIMARY_B = ORIGIN_B.offset(TestEngine.PRIMARY);
	/** Against the second journal of each engine. */
	private static final BlockPos GOVERNOR_A = ORIGIN_A.offset(3, 3, 2);
	private static final BlockPos GOVERNOR_B = ORIGIN_B.offset(3, 3, 2);
	/** The starters are released here, once both engines have caught. */
	private static final int STARTERS_OFF = 300;

	@GameTest(template = "empty_large", timeoutTicks = 1200)
	public static void aSparkEngineAndADieselShareAPress(GameTestHelper helper) {
		build(helper, true);
		govern(helper, GOVERNOR_A, 80);
		govern(helper, GOVERNOR_B, 48);
		helper.runAtTickTime(1000, () -> {
			CrankshaftBlockEntity a = helper.getBlockEntity(PRIMARY_A);
			CrankshaftBlockEntity b = helper.getBlockEntity(PRIMARY_B);
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
			String figures = figures(a, b, d, out);
			float speedA = Math.abs(a.getTheoreticalSpeed());
			float speedB = Math.abs(b.getTheoreticalSpeed());
			helper.assertTrue(speedA >= 20 && speedB >= 20, "Both engines run " + figures);
			helper.assertTrue(speedA - speedB > 10, "Each holds its own governor's speed " + figures);
			near(helper, Math.abs(out.getSpeed()), (speedA + speedB) / 2, 0.1f, "The output turns at the mean " + figures);
			helper.assertTrue(!out.isOverStressed(), "The two carry the press " + figures);
			near(helper, d.calculateAddedStressCapacity(), 2 * Math.min(a.publishedCapacity(), b.publishedCapacity()), 0.1f,
				"Twice the weaker engine " + figures);
			near(helper, a.outsideLoad(), b.outsideLoad(), 0.05f, "Half each " + figures);
			helper.assertTrue(a.outsideLoad() > 0, "Loaded " + figures);
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 1200)
	public static void aBigEngineTakesTheBigShare(GameTestHelper helper) {
		build(helper, false);
		addInlineCylinder(helper);
		SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
		// The dial is engine A's share: 30 leaves 70 for B
		d.biasDial.setValue(30);
		helper.runAtTickTime(900, () -> {
			CrankshaftBlockEntity a = helper.getBlockEntity(PRIMARY_A);
			CrankshaftBlockEntity b = helper.getBlockEntity(PRIMARY_B);
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			String figures = figures(a, b, d, out);
			helper.assertTrue(b.publishedCapacity() > a.publishedCapacity() && a.publishedCapacity() > 0,
				"Two cylinders offer more than one " + figures);
			near(helper, d.calculateAddedStressCapacity(),
				(float) DifferentialSum.outputCapacity(a.publishedCapacity(), b.publishedCapacity(), 0.3), 0.1f,
				"The weighted capacity " + figures);
			helper.assertTrue(a.outsideLoad() > 0 && b.outsideLoad() > 0, "Both carry " + figures);
			near(helper, b.outsideLoad() / (a.outsideLoad() + b.outsideLoad()), 0.7f, 0.02f, "The big one takes 70% " + figures);
			helper.succeed();
		});
	}

	/**
	 * A starved engine coasts down slowly under its share of a light load. Once it stops it offers nothing, so with no clutch
	 * the output would turn at half speed with no capacity: the press overstresses it.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 3000)
	public static void aStarvedEngineStallsALoadedOutputWithoutTheClutch(GameTestHelper helper) {
		build(helper, false);
		starveB(helper, 600);
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getTick() > 700, "Starving B");
			CrankshaftBlockEntity a = helper.getBlockEntity(PRIMARY_A);
			CrankshaftBlockEntity b = helper.getBlockEntity(PRIMARY_B);
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
			String figures = figures(a, b, d, out);
			helper.assertTrue(Math.abs(a.getTheoreticalSpeed()) >= 20, "A runs on " + figures);
			helper.assertTrue(Math.abs(b.getTheoreticalSpeed()) < 1, "B has stopped " + figures);
			helper.assertTrue(d.dropped() == DifferentialSum.Dropped.NONE, "No clutch, nothing dropped " + figures);
			near(helper, Math.abs(out.getTheoreticalSpeed()), Math.abs(a.getTheoreticalSpeed()) / 2, 0.1f, "Half of A " + figures);
			helper.assertTrue(d.calculateAddedStressCapacity() == 0 && out.isOverStressed(), "Nothing carries the press " + figures);
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 1600)
	public static void theClutchLetsAStarvedEngineGo(GameTestHelper helper) {
		build(helper, false);
		SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
		d.clutchDial.setValue(1);
		starveB(helper, 600);
		helper.runAtTickTime(1300, () -> {
			CrankshaftBlockEntity a = helper.getBlockEntity(PRIMARY_A);
			CrankshaftBlockEntity b = helper.getBlockEntity(PRIMARY_B);
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			String figures = figures(a, b, d, out);
			helper.assertTrue(d.dropped() == DifferentialSum.Dropped.B, "B is dropped " + figures);
			near(helper, Math.abs(out.getSpeed()), Math.abs(a.getTheoreticalSpeed()), 0.1f, "The output follows A " + figures);
			near(helper, d.calculateAddedStressCapacity(), a.publishedCapacity(), 0.1f, "On A alone " + figures);
			helper.assertTrue(a.outsideLoad() > 0 && b.outsideLoad() == 0, "Only A is loaded " + figures);
			helper.succeed();
		});
	}

	/** Both engines, the differential between their crankshafts and a press on its output. {@code sparkA} makes A burn gasoline. */
	private static void build(GameTestHelper helper, boolean sparkA) {
		BlockPos origin = helper.absolutePos(ORIGIN_A);
		if (sparkA)
			TestEngine.buildSpark(helper.getLevel(), origin, true);
		else
			TestEngine.build(helper.getLevel(), origin, true);
		moveCamDriveWest(helper, sparkA);
		TestEngine.build(helper.getLevel(), helper.absolutePos(ORIGIN_B), true);
		helper.setBlock(DIFF, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		helper.setBlock(OUT, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		helper.setBlock(OUT.north(), AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		helper.runAtTickTime(STARTERS_OFF, () -> {
			helper.setBlock(ORIGIN_A.offset(TestEngine.STARTER_POWER), Blocks.AIR.defaultBlockState());
			helper.setBlock(ORIGIN_B.offset(TestEngine.STARTER_POWER), Blocks.AIR.defaultBlockState());
		});
	}

	/**
	 * The same gear train off the other end of A's crankshaft: small cogwheel, large one, chain drives up to the camshaft.
	 * A spark engine's alternator moves one out, past the small cogwheel.
	 */
	private static void moveCamDriveWest(GameTestHelper helper, boolean alternator) {
		for (BlockPos old : new BlockPos[] { new BlockPos(4, 2, 2), new BlockPos(5, 2, 2), new BlockPos(3, 4, 3),
			new BlockPos(4, 4, 3), new BlockPos(5, 4, 3), new BlockPos(5, 3, 3), new BlockPos(6, 3, 3), new BlockPos(6, 4, 3) })
			helper.setBlock(ORIGIN_A.offset(old), Blocks.AIR.defaultBlockState());
		helper.setBlock(ORIGIN_A.offset(0, 2, 2), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()));
		helper.setBlock(ORIGIN_A.offset(0, 3, 3), TestEngine.axisX(AllBlocks.LARGE_COGWHEEL.getDefaultState()));
		helper.setBlock(ORIGIN_A.offset(-1, 3, 3), TestEngine.axisX(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState()));
		helper.setBlock(ORIGIN_A.offset(-1, 4, 3), TestEngine.axisX(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState()));
		for (int x = 0; x <= 1; x++)
			helper.setBlock(ORIGIN_A.offset(x, 4, 3), TestEngine.axisX(CEBlocks.CAMSHAFT.getDefaultState()));
		if (alternator)
			helper.setBlock(ORIGIN_A.offset(-1, 2, 2), TestEngine.axisX(CEBlocks.ALTERNATOR.getDefaultState()));
	}

	private static void govern(GameTestHelper helper, BlockPos at, int rpm) {
		helper.setBlock(at, CEBlocks.GOVERNOR.getDefaultState());
		GovernorBlockEntity governor = helper.getBlockEntity(at);
		governor.target.setValue(rpm);
	}

	/** A second cylinder beside B's first, on a throw of its own where its output shaft was, and the engine retimed. */
	private static void addInlineCylinder(GameTestHelper helper) {
		BlockPos second = ORIGIN_B.offset(4, 2, 2);
		helper.setBlock(second, TestEngine.axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		helper.setBlock(second.above(), CEBlocks.CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP)
			.setValue(CylinderBlock.HAS_PISTON, true)
			.setValue(CylinderBlock.HAS_ROD, true));
		BlockPos head = second.above(2);
		helper.setBlock(head, CEBlocks.CYLINDER_HEAD.getDefaultState()
			.setValue(CylinderHeadBlock.FACING, Direction.UP)
			.setValue(CylinderHeadBlock.HAS_INJECTOR, true));
		helper.setBlock(head.north(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.NORTH));
		helper.setBlock(head.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(head.south(), TestEngine.axisX(CEBlocks.CAM_LOBE.getDefaultState()));
		CylinderHeadBlockEntity be = helper.getBlockEntity(head);
		be.oilTank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		be.tank()
			.fill(new FluidStack(CEFluids.DIESEL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		TimingToolItem.Result timed = TimingToolItem.apply(helper.getLevel(), helper.absolutePos(ORIGIN_B.offset(TestEngine.THROW)),
			FiringPlanner.Style.SMOOTH);
		helper.assertTrue(timed != null && timed.plan() != null, "The twin should be timed: " + timed);
	}

	private static void starveB(GameTestHelper helper, int tick) {
		helper.runAtTickTime(tick, () -> {
			CylinderHeadBlockEntity head = helper.getBlockEntity(ORIGIN_B.offset(TestEngine.HEAD));
			head.tank()
				.drain(100000, FluidAction.EXECUTE);
		});
	}

	private static void near(GameTestHelper helper, float actual, float expected, float tolerance, String message) {
		helper.assertTrue(Math.abs(actual - expected) <= tolerance * Math.max(Math.abs(expected), 1),
			message + ": " + actual + " against " + expected);
	}

	private static String figures(CrankshaftBlockEntity a, CrankshaftBlockEntity b, SummingDifferentialBlockEntity d,
		KineticBlockEntity out) {
		return "[A " + a.getTheoreticalSpeed() + " RPM, offers " + a.publishedCapacity() + ", carries " + a.outsideLoad()
			+ "; B " + b.getTheoreticalSpeed() + " RPM, offers " + b.publishedCapacity() + ", carries " + b.outsideLoad()
			+ "; out " + out.getSpeed() + ", capacity " + d.calculateAddedStressCapacity() + ", dropped " + d.dropped() + "]";
	}
}
