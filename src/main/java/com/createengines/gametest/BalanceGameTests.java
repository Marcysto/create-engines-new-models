package com.createengines.gametest;

import static com.createengines.gametest.TestEngine.PRIMARY;
import static com.createengines.gametest.TestEngine.STARTER_POWER;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.createengines.CreateEngines;
import com.createengines.config.CEBalanceConfig;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.starter.StarterBlockEntity;
import com.createengines.content.supercharger.SuperchargerBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.Balance;
import com.createengines.registry.CEBlocks;
import com.createengines.smoke.SmokeReport;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The finer balance settings ({@link Balance}) in the game: every one at both ends of its range under a running engine,
 * and the ones only a block reads, which no unit test can reach. Each test has a batch of its own, because the settings
 * are global.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class BalanceGameTests {

	/** Ticks each setting is held with a fresh engine under it. */
	private static final int PER_VARIANT = 500;

	@GameTest(template = "empty", batch = "balance-sweep", timeoutTicks = 38000)
	public static void everyBalanceSettingAtItsExtremesLeavesAnEngineSane(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("balance");
		ServerLevel level = helper.getLevel();
		List<Runnable> variants = new ArrayList<>();
		List<String> names = new ArrayList<>();
		CEBalanceConfig.values()
			.forEach((key, value) -> {
				for (int end = 0; end < 2; end++) {
					double at = end(key, end);
					names.add(key + "=" + at);
					variants.add(() -> set(key, at));
				}
			});
		for (int pattern = 0; pattern < 3; pattern++) {
			final int p = pattern;
			names.add("combined pattern " + p);
			variants.add(() -> {
				Random mix = new Random(p);
				for (String key : CEBalanceConfig.values()
					.keySet())
					set(key, end(key, p < 2 ? p : mix.nextInt(2)));
			});
		}
		// A setting added without room for it would time the sweep out and leave extreme values behind for every later test
		helper.assertTrue(variants.size() * PER_VARIANT < 38000, "raise the sweep's time limit with the settings: " + variants.size());
		BlockPos at = helper.absolutePos(new BlockPos(0, 1, 0));
		boolean[] done = {false};
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			int index = (int) (t / PER_VARIANT);
			int within = (int) (t % PER_VARIANT);
			if (index >= variants.size()) {
				if (!done[0]) {
					done[0] = true;
					Balance.reset();
					report.markCompleted();
					report.write(Path.of("smoke", "gametest-balance"));
					helper.assertTrue(report.passed(), report.problems()
						.toString());
					helper.succeed();
				}
				return;
			}
			// Every tick: a config file saved by an earlier batch is read back a moment later and would undo the setting
			Balance.reset();
			variants.get(index)
				.run();
			if (within == 0) {
				for (int x = 0; x <= 7; x++)
					for (int y = 0; y <= 6; y++)
						for (int z = 0; z <= 6; z++)
							level.removeBlock(at.offset(x, y, z), false);
				if (index % 2 == 0)
					TestEngine.build(level, at, true);
				else
					TestEngine.buildSpark(level, at, true);
			}
			if (within == 200)
				level.removeBlock(at.offset(STARTER_POWER), false);
			if (within == PER_VARIANT - 1) {
				String name = names.get(index);
				if (!(level.getBlockEntity(at.offset(PRIMARY)) instanceof CrankshaftBlockEntity crank) || crank.summary() == null) {
					report.fail("balance", name, "no engine summary");
					return;
				}
				EngineSummary summary = crank.summary();
				boolean finite = Float.isFinite(summary.rpm()) && Float.isFinite(summary.availableTorque())
					&& Float.isFinite(summary.loadTorque()) && Float.isFinite(summary.fuelPerMinute())
					&& Float.isFinite(summary.temperature()) && Float.isFinite(summary.condition());
				report.check("balance", name + " keeps every figure finite", finite, summary.toString());
				report.check("balance", name + " keeps rpm in a sane range", Math.abs(summary.rpm()) < 20000, "rpm " + summary.rpm());
				report.check("balance", name + " gives Create finite speed and stress", Float.isFinite(crank.getSpeed())
					&& Float.isFinite(crank.publishedCapacity()) && crank.publishedCapacity() >= 0,
					"speed " + crank.getSpeed() + ", capacity " + crank.publishedCapacity());
			}
		});
	}

	/** A setting's minimum ({@code end} 0) or maximum (1), as the config declares it. */
	private static double end(String key, int end) {
		var range = CEBalanceConfig.range(key);
		return end == 0 ? range[0] : range[1];
	}

	private static void set(String key, double value) {
		try {
			Field field = Balance.class.getField(key);
			field.setDouble(null, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(key, e);
		}
	}

	/** Doubling an alternator's stress and stopping its charge, on the engine's own alternator. */
	@GameTest(template = "empty", batch = "balance-alternator", timeoutTicks = 800)
	public static void anAlternatorsStressAndChargeFollowTheirSettings(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.BATTERY, CEBlocks.BATTERY.getDefaultState());
		helper.setBlock(TestEngine.ALTERNATOR, TestEngine.axisX(CEBlocks.ALTERNATOR.getDefaultState()));
		boolean[] still = {true};
		// Every tick: a config file saved by an earlier batch is read back a moment later and would undo the setting
		EveryTick.run(helper, () -> {
			if (still[0])
				Balance.alternatorCharge = 0;
		});
		helper.runAtTickTime(100, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(300, () -> {
			AlternatorBlockEntity alternator = helper.getBlockEntity(TestEngine.ALTERNATOR);
			float rate = alternator.chargeRate();
			still[0] = false;
			Balance.reset();
			helper.assertTrue(rate < 0.001f, "no charge should be made: " + rate);
		});
		// The battery is still empty, so the alternator now has something to charge
		helper.runAtTickTime(340, () -> {
			AlternatorBlockEntity alternator = helper.getBlockEntity(TestEngine.ALTERNATOR);
			float rate = alternator.chargeRate();
			float stock = alternator.calculateStressApplied();
			Balance.alternatorStress = 2;
			float doubled = alternator.calculateStressApplied();
			Balance.reset();
			alternator.calculateStressApplied();
			helper.assertTrue(rate > 0.001f, "charge should be made again: " + rate);
			helper.assertTrue(stock > 0 && Math.abs(doubled - 2 * stock) < 1e-4, "stress " + stock + " then " + doubled);
			helper.succeed();
		});
	}

	/** A blower's stress and a battery starter's speed, read in one tick. */
	@GameTest(template = "empty", batch = "balance-machines", timeoutTicks = 100)
	public static void aBlowerAndABatteryStarterFollowTheirSettings(GameTestHelper helper) {
		BlockPos blower = new BlockPos(1, 2, 1);
		BlockPos starter = new BlockPos(4, 2, 1);
		helper.setBlock(blower, CEBlocks.SUPERCHARGER.getDefaultState());
		helper.setBlock(starter, CEBlocks.STARTER.getDefaultState());
		helper.runAtTickTime(2, () -> {
			SuperchargerBlockEntity unit = helper.getBlockEntity(blower);
			StarterBlockEntity motor = helper.getBlockEntity(starter);
			try {
				unit.updateBlower(helper.absolutePos(starter), 4, 0.5f, 0);
				float stock = unit.calculateStressApplied();
				unit.detachFromEngine();
				Balance.superchargerStress = 2;
				unit.updateBlower(helper.absolutePos(starter), 4, 0.5f, 0);
				float doubled = unit.calculateStressApplied();
				unit.detachFromEngine();
				helper.assertTrue(stock > 0 && Math.abs(doubled - 2 * stock) < 1e-3, "blower stress " + stock + " then " + doubled);
				motor.setElectricReady(true);
				double usual = motor.crankRpm();
				Balance.electricStarterSpeed = 2;
				double quick = motor.crankRpm();
				motor.setElectricReady(false);
				helper.assertTrue(usual == StarterBlockEntity.ELECTRIC_RPM && quick == 2 * usual,
					"electric cranking " + usual + " then " + quick);
			} finally {
				Balance.reset();
			}
			helper.succeed();
		});
	}

	/** With {@code electrical.starterStress} at 0 a starter's input feels nothing while it cranks; back at 1 it does. */
	@GameTest(template = "empty", batch = "balance-starter", timeoutTicks = 200)
	public static void aStarterFeelsAsMuchStressAsItsSettingSays(GameTestHelper helper) {
		boolean[] free = {true};
		EveryTick.run(helper, () -> {
			if (free[0])
				Balance.starterStress = 0;
		});
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		helper.runAtTickTime(60, () -> {
			StarterBlockEntity motor = helper.getBlockEntity(TestEngine.STARTER);
			boolean turning = motor.isTurning();
			float stress = motor.calculateStressApplied();
			free[0] = false;
			Balance.reset();
			helper.assertTrue(turning && stress == 0, "cranking " + turning + " should cost nothing: " + stress);
		});
		helper.runAtTickTime(120, () -> {
			StarterBlockEntity motor = helper.getBlockEntity(TestEngine.STARTER);
			helper.assertTrue(motor.calculateStressApplied() > 0, "cranking should cost stress again");
			helper.succeed();
		});
	}
}
