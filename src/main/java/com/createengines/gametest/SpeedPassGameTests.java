package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * {@code power.rpmScale} and a raised {@code maxRotationSpeed} against what depends on a speed: the engine runs as at 1, and
 * whatever shows or sets a speed uses the shaft's. The alternator and the Dynamometer are in {@link SpeedScaleGameTests}.
 * Scale 8 takes the shaft far past 256 RPM; an unscaled engine past it is one of precision parts.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SpeedPassGameTests {

	private static final BlockPos GOVERNOR = new BlockPos(3, 3, 2);
	/** The engine's own speed the Governor holds it at, whatever its shaft turns at. */
	private static final int HELD = 96;
	/** A Governor setting no test engine reaches. */
	private static final int OUT_OF_REACH = 512;
	private static final int[] SCALES = { 1, 2, 8 };
	/** Ticks for the engine to settle after a change. */
	private static final int STAGE = 600;

	/**
	 * A governed engine at 1, 2 and 8 with the limit raised to match: its Governor, set in shaft speed, holds the same
	 * engine speed, and it offers the same SU, at each.
	 */
	@GameTest(template = "empty", batch = "rpm-pass-governor", timeoutTicks = 2400)
	public static void aGovernedEngineRunsTheSameAtOneTwoAndEight(GameTestHelper helper) {
		Runnable restore = scaled(1);
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(GOVERNOR, CEBlocks.GOVERNOR.getDefaultState());
		govern(helper, HELD);
		helper.runAtTickTime(100, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		double[] su = new double[SCALES.length];
		for (int i = 0; i < SCALES.length; i++) {
			int stage = i;
			helper.runAtTickTime(STAGE * (i + 1), () -> {
				int scale = SCALES[stage];
				CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
				float shaft = Math.abs(crank.getGeneratedSpeed());
				float capacity = crank.publishedCapacity();
				float rated = crank.controller()
					.curve()
					.rated();
				su[stage] = shaft * capacity;
				String at = "at " + scale + ": shaft " + shaft + ", capacity " + capacity + ", rated " + rated;
				check(helper, restore, Math.abs(shaft / scale - HELD) <= 0.08 * HELD, "the governed engine speed " + at);
				check(helper, restore, capacity > 0 && Math.abs(capacity - rated) <= 0.06 * rated, "what it offers " + at);
				check(helper, restore, Math.abs(su[stage] / su[0] - 1) <= 0.1, "SU " + su[0] + " as at 1, " + su[stage] + " " + at);
				check(helper, restore, Math.abs(crank.engineSummary()
					.rpm() / shaft - 1) <= 0.08, "the shaft's speed is what is shown " + at);
				if (stage == SCALES.length - 1) {
					restore.run();
					helper.succeed();
					return;
				}
				set(SCALES[stage + 1]);
				govern(helper, HELD * SCALES[stage + 1]);
			});
		}
	}

	/**
	 * The same governed engine lit by a Plasma Injection System on a battery, at 1, 2 and 8: it draws its charge per firing, in
	 * engine speed, so it runs at the same engine speed, offers the same SU and its bank keeps up with its alternator at each.
	 */
	@GameTest(template = "empty", batch = "rpm-pass-plasma", timeoutTicks = 2400)
	public static void aPlasmaLitEngineRunsTheSameAtOneTwoAndEight(GameTestHelper helper) {
		Runnable restore = scaled(1);
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.HEAD, CEBlocks.CYLINDER_HEAD.getDefaultState()
			.setValue(CylinderHeadBlock.FACING, Direction.UP)
			.setValue(CylinderHeadBlock.HAS_INJECTOR, true)
			.setValue(CylinderHeadBlock.HAS_SPARK_PLUG, true)
			.setValue(CylinderHeadBlock.PLASMA, true));
		CylinderHeadBlockEntity head = helper.getBlockEntity(TestEngine.HEAD);
		head.tank()
			.fill(new FluidStack(CEFluids.GASOLINE.get()
				.getSource(), 250), FluidAction.EXECUTE);
		head.oilTank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		BatteryBlockEntity battery = helper.getBlockEntity(TestEngine.BATTERY);
		battery.charge(BatteryBlockEntity.CAPACITY);
		helper.setBlock(GOVERNOR, CEBlocks.GOVERNOR.getDefaultState());
		govern(helper, HELD);
		double[] su = new double[SCALES.length];
		for (int i = 0; i < SCALES.length; i++) {
			int stage = i;
			helper.runAtTickTime(STAGE * (i + 1), () -> {
				int scale = SCALES[stage];
				CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
				float shaft = Math.abs(crank.getGeneratedSpeed());
				float capacity = crank.publishedCapacity();
				su[stage] = shaft * capacity;
				String at = "at " + scale + ": shaft " + shaft + ", capacity " + capacity + ", bank " + battery.charge();
				check(helper, restore, Math.abs(shaft / scale - HELD) <= 0.08 * HELD, "the lit engine speed " + at);
				check(helper, restore, capacity > 0 && su[0] > 0 && Math.abs(su[stage] / su[0] - 1) <= 0.1, "SU " + su[0] + " as at 1, " + su[stage] + " " + at);
				check(helper, restore, battery.charge() > 0, "the bank is not run flat " + at);
				if (stage == SCALES.length - 1) {
					restore.run();
					helper.succeed();
					return;
				}
				set(SCALES[stage + 1]);
				govern(helper, HELD * SCALES[stage + 1]);
			});
		}
	}

	/**
	 * The same governed engine fed by a Carburetor with no Fuel Injector, at 1, 2 and 8: it meters each cycle's air, so it works
	 * in engine speed and runs at the same engine speed and offers the same SU at each.
	 */
	@GameTest(template = "empty", batch = "rpm-pass-carburetor", timeoutTicks = 2400)
	public static void aCarburettedEngineRunsTheSameAtOneTwoAndEight(GameTestHelper helper) {
		Runnable restore = scaled(1);
		CarburetorGameTests.fit(helper, true);
		helper.setBlock(GOVERNOR, CEBlocks.GOVERNOR.getDefaultState());
		govern(helper, HELD);
		helper.runAtTickTime(100, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		double[] su = new double[SCALES.length];
		for (int i = 0; i < SCALES.length; i++) {
			int stage = i;
			helper.runAtTickTime(STAGE * (i + 1), () -> {
				int scale = SCALES[stage];
				CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
				float shaft = Math.abs(crank.getGeneratedSpeed());
				float capacity = crank.publishedCapacity();
				su[stage] = shaft * capacity;
				String at = "at " + scale + ": shaft " + shaft + ", capacity " + capacity;
				check(helper, restore, Math.abs(shaft / scale - HELD) <= 0.08 * HELD, "the carburetted engine speed " + at);
				check(helper, restore, capacity > 0 && su[0] > 0 && Math.abs(su[stage] / su[0] - 1) <= 0.1, "SU " + su[0] + " as at 1, " + su[stage] + " " + at);
				if (stage == SCALES.length - 1) {
					restore.run();
					helper.succeed();
					return;
				}
				set(SCALES[stage + 1]);
				govern(helper, HELD * SCALES[stage + 1]);
			});
		}
	}

	/** A Starter with a drive of its own is not geared: its engine is cranked at that speed, and the shaft shows it scaled. */
	@GameTest(template = "empty", batch = "rpm-pass-starter", timeoutTicks = 200)
	public static void aStarterWithItsOwnDriveCranksTheEngineAtItsSpeed(GameTestHelper helper) {
		Runnable restore = scaled(8);
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		helper.runAtTickTime(60, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			float shaft = Math.abs(crank.getGeneratedSpeed());
			check(helper, restore, Math.abs(shaft / 8 - TestEngine.MOTOR_RPM) <= 0.08 * TestEngine.MOTOR_RPM,
				"cranked at the motor's speed, shown eight times over: " + shaft);
			restore.run();
			helper.succeed();
		});
	}

	/**
	 * A signal turns a Governor down to 20 RPM of the engine and no further, so on a shaft at 8 to 160 and not 20. The
	 * setting is read off the block: the small test engine stalls at that floor at any scale.
	 */
	@GameTest(template = "empty", batch = "rpm-pass-floor", timeoutTicks = 100)
	public static void aRedstoneSignalNeverTurnsAGovernorBelowTheEnginesFloor(GameTestHelper helper) {
		Runnable restore = scaled(8);
		helper.setBlock(GOVERNOR, CEBlocks.GOVERNOR.getDefaultState());
		govern(helper, HELD * 8);
		// A target block only holds a signal set after it is placed. 1/15 of the setting is 51 RPM of the shaft
		helper.setBlock(GOVERNOR.above(), Blocks.TARGET.defaultBlockState());
		helper.setBlock(GOVERNOR.above(), Blocks.TARGET.defaultBlockState()
			.setValue(BlockStateProperties.POWER, 1));
		GovernorBlockEntity governor = helper.getBlockEntity(GOVERNOR);
		check(helper, restore, governor.command() == 1, "signal " + governor.command());
		check(helper, restore, Math.abs(governor.governedSpeed() - 160) < 1e-6, "at 8 " + governor.governedSpeed());
		set(1);
		govern(helper, HELD);
		check(helper, restore, Math.abs(governor.governedSpeed() - 20) < 1e-6, "at 1 " + governor.governedSpeed());
		restore.run();
		helper.succeed();
	}

	/**
	 * At 1 with the limit raised, an engine of precision parts revs past 256 RPM, and says so. It is wide open there, its
	 * Governor set out of reach: no small rig here has speed to spare past 256 for one to hold.
	 */
	@GameTest(template = "empty", batch = "rpm-pass-unscaled", timeoutTicks = 1200)
	public static void anUnscaledEngineRunsAndIsShownPast256(GameTestHelper helper) {
		Runnable unscale = scaled(1);
		double friction = CEConfig.BEARING_FRICTION.get();
		AllConfigs.server().kinetics.maxRotationSpeed.set(1024);
		// One small cylinder only revs this high without its bearings' drag
		GameTestConfig.save(CEConfig.BEARING_FRICTION, 0.0);
		Runnable restore = () -> {
			unscale.run();
			GameTestConfig.save(CEConfig.BEARING_FRICTION, friction);
		};
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		precise(helper);
		helper.setBlock(GOVERNOR, CEBlocks.GOVERNOR.getDefaultState());
		govern(helper, OUT_OF_REACH);
		helper.runAtTickTime(100, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(1000, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			float shaft = Math.abs(crank.getGeneratedSpeed());
			float capacity = crank.publishedCapacity();
			check(helper, restore, shaft > 256, "it revs to " + shaft);
			check(helper, restore, capacity > 0, "it offers " + capacity);
			check(helper, restore, Math.abs(crank.engineSummary()
				.rpm() / shaft - 1) <= 0.08, "shown at " + crank.engineSummary()
					.rpm());
			restore.run();
			helper.succeed();
		});
	}

	/** The test engine's cylinder and head changed for precision ones with a forged piston, then fuelled and oiled. */
	private static void precise(GameTestHelper helper) {
		helper.setBlock(TestEngine.CYLINDER, CEBlocks.PRECISION_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP)
			.setValue(CylinderBlock.HAS_PISTON, true)
			.setValue(CylinderBlock.FORGED_PISTON, true)
			.setValue(CylinderBlock.HAS_ROD, true));
		helper.setBlock(TestEngine.HEAD, CEBlocks.PRECISION_CYLINDER_HEAD.getDefaultState()
			.setValue(CylinderHeadBlock.FACING, Direction.UP)
			.setValue(CylinderHeadBlock.HAS_INJECTOR, true)
			.setValue(CylinderHeadBlock.FINE_INJECTOR, true));
		CylinderHeadBlockEntity head = helper.getBlockEntity(TestEngine.HEAD);
		head.oilTank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		head.tank()
			.fill(new FluidStack(CEFluids.DIESEL.get()
				.getSource(), 250), FluidAction.EXECUTE);
	}

	private static void govern(GameTestHelper helper, int rpm) {
		GovernorBlockEntity governor = helper.getBlockEntity(GOVERNOR);
		governor.target.setValue(rpm);
	}

	/** Sets the scale with Create's limit raised to match. */
	private static void set(int scale) {
		AllConfigs.server().kinetics.maxRotationSpeed.set(256 * scale);
		GameTestConfig.save(CEConfig.RPM_SCALE, (double) scale);
	}

	/** {@link #set}, giving what puts both configs back. */
	private static Runnable scaled(int scale) {
		int max = AllConfigs.server().kinetics.maxRotationSpeed.get();
		double before = CEConfig.RPM_SCALE.get();
		set(scale);
		return () -> {
			AllConfigs.server().kinetics.maxRotationSpeed.set(max);
			GameTestConfig.save(CEConfig.RPM_SCALE, before);
		};
	}

	/** Puts the shared configs back before a failed assertion ends the test. */
	private static void check(GameTestHelper helper, Runnable restore, boolean passed, String message) {
		if (!passed)
			restore.run();
		helper.assertTrue(passed, message);
	}
}
