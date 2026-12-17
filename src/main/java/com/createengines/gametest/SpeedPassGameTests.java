package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * {@code power.rpmScale} and a raised {@code maxRotationSpeed} against what depends on a speed: the engine runs as at 1, and
 * whatever shows or sets a speed uses the shaft's. The alternator and the Dynamometer are in {@link SpeedScaleGameTests}.
 * Scale 8 takes the shaft far past 256 RPM; an unscaled engine past it is only tested in the simulation
 * ({@code SimTablesTest}), as none of the small rigs here revs that high.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SpeedPassGameTests {

	private static final BlockPos GOVERNOR = new BlockPos(3, 3, 2);
	/** The engine's own speed the Governor holds it at, whatever its shaft turns at. */
	private static final int HELD = 96;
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
