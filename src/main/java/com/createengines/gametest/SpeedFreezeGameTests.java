package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.transmission.Gears;
import com.createengines.content.transmission.TransmissionBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Banjo0300's report (2026-12-15, "Transmission output not correct"): after the engine's speed changed quickly the line
 * kept an old speed until the engine was moved into or out of a sublevel. A rotary with the reported speed limit and
 * scale is revved up and down at uneven, short intervals, and on every tick the crank must be turning its own network at
 * the speed it last sent, driven by nothing else, with every shaft behind it at that speed.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SpeedFreezeGameTests {

	static final String BATCH = "speed-freeze";
	private static final BlockPos GOVERNOR = new BlockPos(3, 3, 2);
	/** The first block east of {@link TestEngine#buildRotary}'s own line. */
	private static final int LINE_START = 6;
	static final int LINE_END = 9;
	private static final BlockPos BOX = new BlockPos(LINE_START, 2, 2);
	static final int REV_FROM = 400;
	private static final int REV_UNTIL = 1600;
	static final int END = 2000;
	/** Ticks a line is given to come together again after something is done to it. */
	private static final int SETTLE = 40;

	/** Where one test's engine is now, and until when it is left to come together. */
	static final class Rig {
		/** How far the engine has been carried from where it was built: into a moving structure's plot. */
		BlockPos shift = BlockPos.ZERO;
		private long quietUntil;

		BlockPos at(BlockPos built) {
			return built.offset(shift);
		}

		void disturbed(GameTestHelper helper) {
			quietUntil = helper.getTick() + SETTLE;
		}
	}

	private static int limitBefore;
	private static double scaleBefore;

	@BeforeBatch(batch = BATCH)
	public static void raiseTheLimits(ServerLevel level) {
		limitBefore = AllConfigs.server().kinetics.maxRotationSpeed.get();
		scaleBefore = CEConfig.RPM_SCALE.get();
		AllConfigs.server().kinetics.maxRotationSpeed.set(1024);
		GameTestConfig.save(CEConfig.RPM_SCALE, 3.0);
	}

	@AfterBatch(batch = BATCH)
	public static void restoreTheLimits(ServerLevel level) {
		AllConfigs.server().kinetics.maxRotationSpeed.set(limitBefore);
		GameTestConfig.save(CEConfig.RPM_SCALE, scaleBefore);
	}

	/** Plain shafts behind the engine. */
	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aQuicklyRevvedRotaryNeverLeavesItsShaftAtAnOldSpeed(GameTestHelper helper) {
		Rig rig = new Rig();
		build(helper, rig);
		watch(helper, rig, shaftLine(helper, rig));
		helper.runAtTickTime(END, helper::succeed);
	}

	/** A transmission behind the engine, shifted while the engine revs; its output ends at its gear's share. */
	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aQuicklyRevvedRotaryWithAShiftingTransmissionKeepsBothSidesCurrent(GameTestHelper helper) {
		Rig rig = new Rig();
		build(helper, rig);
		transmissionLine(helper, rig);
		watch(helper, rig, null);
		helper.runAtTickTime(END, () -> {
			assertGeared(helper, rig);
			helper.succeed();
		});
	}

	/** A closed ring of gears and shafts behind the engine, so every speed sent has two ways round it. */
	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aQuicklyRevvedRotaryDrivingALoopOfShaftsIsNeverDrivenByIt(GameTestHelper helper) {
		Rig rig = new Rig();
		build(helper, rig);
		watch(helper, rig, loop(helper, rig));
		helper.runAtTickTime(END, helper::succeed);
	}

	/** Lays the shafts and returns the far one. */
	static BlockPos shaftLine(GameTestHelper helper, Rig rig) {
		for (int x = LINE_START; x <= LINE_END; x++)
			shaft(helper, rig.at(new BlockPos(x, 2, 2)));
		return new BlockPos(LINE_END, 2, 2);
	}

	/** A transmission and the shafts behind it, shifted between sixth and eighth while revving, and left in sixth. */
	static void transmissionLine(GameTestHelper helper, Rig rig) {
		helper.setBlock(rig.at(BOX), CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		for (int x = LINE_START + 1; x <= LINE_END; x++)
			shaft(helper, rig.at(new BlockPos(x, 2, 2)));
		for (int tick = REV_FROM, step = 0; tick < REV_UNTIL; tick += 23, step++) {
			int gear = step % 2 == 0 ? 6 : 8;
			helper.runAtTickTime(tick, () -> box(helper, rig.at(BOX)).panel.setValue(gear));
		}
		helper.runAtTickTime(REV_UNTIL, () -> box(helper, rig.at(BOX)).panel.setValue(6));
	}

	static void assertGeared(GameTestHelper helper, Rig rig) {
		CrankshaftBlockEntity crank = helper.getBlockEntity(rig.at(TestEngine.PRIMARY));
		KineticBlockEntity output = helper.getBlockEntity(rig.at(new BlockPos(LINE_END, 2, 2)));
		double expected = crank.getTheoreticalSpeed() / Gears.ratio(6);
		int gear = box(helper, rig.at(BOX)).gear();
		helper.assertTrue(gear == 6, "Sixth gear: " + gear);
		helper.assertTrue(Math.abs(output.getTheoreticalSpeed() - expected) < Math.abs(expected) * 0.02 + 1,
			"The output should turn at " + expected + " rpm, not " + output.getTheoreticalSpeed());
	}

	/** Closes a ring behind the engine and returns a block on its far side. */
	static BlockPos loop(GameTestHelper helper, Rig rig) {
		// Three cogs in a row at each end turn the far side the same way as the near one, so the ring agrees with itself
		for (int x : new int[] {LINE_START - 1, LINE_END})
			for (int z = 2; z <= 4; z++)
				helper.setBlock(rig.at(new BlockPos(x, 2, z)), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()));
		for (int x = LINE_START; x < LINE_END; x++) {
			shaft(helper, rig.at(new BlockPos(x, 2, 2)));
			shaft(helper, rig.at(new BlockPos(x, 2, 4)));
		}
		return new BlockPos(LINE_START, 2, 4);
	}

	/** A governed rotary whose target jumps every few ticks, then holds. */
	static void build(GameTestHelper helper, Rig rig) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		// No alternator (the author's call, 2026-12-26, after a rare stall in CI): nothing here checks it. It was no cure: the
		// engine dips as low and has stalled in CI without it. The battery is filled by hand for the spark plug instead
		helper.setBlock(TestEngine.ALTERNATOR, Blocks.AIR);
		charge(helper, rig);
		helper.setBlock(GOVERNOR, CEBlocks.GOVERNOR.getDefaultState());
		((GovernorBlockEntity) helper.getBlockEntity(GOVERNOR)).target.setValue(600);
		helper.runAtTickTime(1, () -> signal(helper, rig, 8));
		helper.runAtTickTime(300, () -> helper.setBlock(rig.at(STARTER_POWER), Blocks.AIR));
		Random random = new Random(1582609565L);
		for (int tick = REV_FROM; tick < REV_UNTIL; tick += 1 + random.nextInt(25)) {
			// A signal turns the governed speed down
			int power = random.nextInt(10);
			helper.runAtTickTime(tick, () -> signal(helper, rig, power));
		}
		helper.runAtTickTime(REV_UNTIL, () -> signal(helper, rig, 8));
	}

	/**
	 * Checks every tick of the run, and at its end that the speed really moved and settled on the engine's.
	 *
	 * @param far a block turning at the crank's own speed, or null
	 */
	static void watch(GameTestHelper helper, Rig rig, BlockPos far) {
		Set<Float> speeds = new HashSet<>();
		StringBuilder history = new StringBuilder();
		EveryTick.run(helper, () -> {
			if (helper.getTick() % 50 == 0 && helper.getTick() < END)
				note(history, helper, rig);
			// Not on the last tick: a test that has just passed there has had its moving structure taken away again
			if (helper.getTick() < REV_FROM || helper.getTick() >= END)
				return;
			if (helper.getTick() % 50 == 0)
				refuel(helper, rig);
			if (helper.getTick() < rig.quietUntil)
				return;
			CrankshaftBlockEntity crank = helper.getBlockEntity(rig.at(TestEngine.PRIMARY));
			float sent = crank.getGeneratedSpeed();
			if (sent == 0)
				helper.fail(stopped(helper, rig) + " History (tick:rpm/oil/heat/load):" + history);
			float turning = crank.getTheoreticalSpeed();
			speeds.add(sent);
			helper.assertFalse(crank.hasSource(), "At tick " + helper.getTick() + " something else drives the crank at "
				+ turning + " rpm, sent " + sent);
			helper.assertTrue(turning == sent, "At tick " + helper.getTick() + " the crank sent " + sent + " rpm but turns "
				+ turning);
			if (far != null) {
				float there = ((KineticBlockEntity) helper.getBlockEntity(rig.at(far))).getTheoreticalSpeed();
				helper.assertTrue(Math.abs(there) == Math.abs(sent), "At tick " + helper.getTick() + " the line turns "
					+ there + " rpm behind a crank that sent " + sent);
			}
		});
		helper.runAtTickTime(END - 1, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(rig.at(TestEngine.PRIMARY));
			float rpm = summary(helper, rig).rpm();
			CreateEngines.LOGGER.info("[speedfreeze] {} speeds sent, ends at {} rpm, engine {}", speeds.size(),
				crank.getTheoreticalSpeed(), rpm);
			helper.assertTrue(speeds.size() > 10, "The engine should have been sending many speeds: " + speeds);
			helper.assertTrue(Math.abs(Math.abs(crank.getTheoreticalSpeed()) - rpm) < rpm * 0.1 + 2,
				"The shaft should end at the engine's speed: engine " + rpm + " rpm, shaft " + crank.getTheoreticalSpeed());
		});
	}

	/** A full battery lasts 200 sparks, far more than the engine takes between two refuels. */
	private static void charge(GameTestHelper helper, Rig rig) {
		BatteryBlockEntity battery = helper.getBlockEntity(rig.at(TestEngine.BATTERY));
		battery.charge(BatteryBlockEntity.CAPACITY);
	}

	/** A 250 mB tank does not last a run this long at these speeds, and nothing else charges the battery. */
	private static void refuel(GameTestHelper helper, Rig rig) {
		charge(helper, rig);
		RotorHousingBlockEntity housing = helper.getBlockEntity(rig.at(TestEngine.HOUSING));
		housing.oilTank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		housing.tank()
			.fill(new FluidStack(CEFluids.GASOLINE.get()
				.getSource(), 250), FluidAction.EXECUTE);
	}

	/**
	 * Everything that could say why the engine stopped. It does, rarely, in CI, with an alternator on the rig or none (from
	 * tick 1500 on, while the governed speed is low), and has not been made to happen on demand; why is not known.
	 */
	private static String stopped(GameTestHelper helper, Rig rig) {
		RotorHousingBlockEntity housing = helper.getBlockEntity(rig.at(TestEngine.HOUSING));
		BatteryBlockEntity battery = helper.getBlockEntity(rig.at(TestEngine.BATTERY));
		return "At tick " + helper.getTick() + " (game time " + helper.getLevel().getGameTime() + ") the engine stopped: fuel "
			+ housing.tank().getFluidAmount() + ", oil " + housing.oilTank().getFluidAmount() + ", battery " + battery.charge()
			+ ", raining " + helper.getLevel().isRaining() + ", wear mode " + Tuning.wearMode + ", speed limit "
			+ AllConfigs.server().kinetics.maxRotationSpeed.get() + ", " + summary(helper, rig);
	}

	/** One entry of a rig's history: passing runs have read the same here, so a stall shows where it parted from them. */
	private static void note(StringBuilder history, GameTestHelper helper, Rig rig) {
		if (helper.getLevel().getBlockEntity(helper.absolutePos(rig.at(TestEngine.PRIMARY))) instanceof CrankshaftBlockEntity crank
			&& crank.summary() != null) {
			EngineSummary now = crank.summary();
			history.append(String.format(Locale.ROOT, " %d:%.1f/%.3f/%.3f/%.3f", helper.getTick(), now.rpm(), now.lubrication(),
				now.temperature(), now.loadTorque()));
		}
	}

	static void shaft(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
	}

	private static TransmissionBlockEntity box(GameTestHelper helper, BlockPos at) {
		helper.assertTrue(helper.getBlockState(at)
			.is(CEBlocks.TRANSMISSION.get()), "The transmission at " + at + " was broken");
		return helper.getBlockEntity(at);
	}

	private static EngineSummary summary(GameTestHelper helper, Rig rig) {
		return ((CrankshaftBlockEntity) helper.getBlockEntity(rig.at(TestEngine.PRIMARY))).summary();
	}

	private static void signal(GameTestHelper helper, Rig rig, int power) {
		BlockPos at = rig.at(GOVERNOR.north());
		BlockState state = Blocks.TARGET.defaultBlockState();
		if (!helper.getBlockState(at)
			.is(Blocks.TARGET))
			helper.setBlock(at, state);
		helper.setBlock(at, state.setValue(BlockStateProperties.POWER, power));
	}
}
