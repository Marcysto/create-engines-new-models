package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.transmission.Gears;
import com.createengines.content.transmission.TransmissionBlockEntity;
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

	private static final String BATCH = "speed-freeze";
	private static final BlockPos GOVERNOR = new BlockPos(3, 3, 2);
	/** The first block east of {@link TestEngine#buildRotary}'s own line. */
	private static final int LINE_START = 6;
	private static final int LINE_END = 9;
	private static final int REV_FROM = 400;
	private static final int REV_UNTIL = 1600;
	private static final int END = 2000;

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
		build(helper);
		for (int x = LINE_START; x <= LINE_END; x++)
			shaft(helper, new BlockPos(x, 2, 2));
		watch(helper, new BlockPos(LINE_END, 2, 2));
		helper.runAtTickTime(END, helper::succeed);
	}

	/** A transmission behind the engine, shifted while the engine revs; its output ends at its gear's share. */
	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aQuicklyRevvedRotaryWithAShiftingTransmissionKeepsBothSidesCurrent(GameTestHelper helper) {
		build(helper);
		BlockPos boxAt = new BlockPos(LINE_START, 2, 2);
		BlockPos out = new BlockPos(LINE_END, 2, 2);
		helper.setBlock(boxAt, CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		for (int x = LINE_START + 1; x <= LINE_END; x++)
			shaft(helper, new BlockPos(x, 2, 2));
		for (int tick = REV_FROM, step = 0; tick < REV_UNTIL; tick += 23, step++) {
			int gear = step % 2 == 0 ? 6 : 8;
			helper.runAtTickTime(tick, () -> box(helper, boxAt).panel.setValue(gear));
		}
		helper.runAtTickTime(REV_UNTIL, () -> box(helper, boxAt).panel.setValue(6));
		watch(helper, null);
		helper.runAtTickTime(END, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			KineticBlockEntity output = helper.getBlockEntity(out);
			double expected = crank.getTheoreticalSpeed() / Gears.ratio(6);
			helper.assertTrue(box(helper, boxAt).gear() == 6, "Sixth gear: " + box(helper, boxAt).gear());
			helper.assertTrue(Math.abs(output.getTheoreticalSpeed() - expected) < Math.abs(expected) * 0.02 + 1,
				"The output should turn at " + expected + " rpm, not " + output.getTheoreticalSpeed());
			helper.succeed();
		});
	}

	/** A closed ring of gears and shafts behind the engine, so every speed sent has two ways round it. */
	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aQuicklyRevvedRotaryDrivingALoopOfShaftsIsNeverDrivenByIt(GameTestHelper helper) {
		build(helper);
		// Three cogs in a row at each end turn the far side the same way as the near one, so the ring agrees with itself
		for (int x : new int[] {LINE_START - 1, LINE_END})
			for (int z = 2; z <= 4; z++)
				helper.setBlock(new BlockPos(x, 2, z), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()));
		for (int x = LINE_START; x < LINE_END; x++) {
			shaft(helper, new BlockPos(x, 2, 2));
			shaft(helper, new BlockPos(x, 2, 4));
		}
		watch(helper, new BlockPos(LINE_START, 2, 4));
		helper.runAtTickTime(END, helper::succeed);
	}

	/** A governed rotary whose target jumps every few ticks, then holds. */
	private static void build(GameTestHelper helper) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(GOVERNOR, CEBlocks.GOVERNOR.getDefaultState());
		((GovernorBlockEntity) helper.getBlockEntity(GOVERNOR)).target.setValue(600);
		helper.runAtTickTime(1, () -> signal(helper, 8));
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		Random random = new Random(1582609565L);
		for (int tick = REV_FROM; tick < REV_UNTIL; tick += 1 + random.nextInt(25)) {
			// A signal turns the governed speed down; near 15 it asks so little that a jump down stalls the engine
			int power = random.nextInt(10);
			helper.runAtTickTime(tick, () -> signal(helper, power));
		}
		helper.runAtTickTime(REV_UNTIL, () -> signal(helper, 8));
	}

	/**
	 * Checks every tick of the run, and at its end that the speed really moved and settled on the engine's.
	 *
	 * @param far a block turning at the crank's own speed, or null
	 */
	private static void watch(GameTestHelper helper, BlockPos far) {
		Set<Float> speeds = new HashSet<>();
		EveryTick.run(helper, () -> {
			if (helper.getTick() < REV_FROM)
				return;
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			if (helper.getTick() % 50 == 0)
				refuel(helper);
			float sent = crank.getGeneratedSpeed();
			helper.assertTrue(sent != 0, "At tick " + helper.getTick() + " the engine stopped: engine " + summary(helper).rpm()
				+ " rpm, " + summary(helper).state());
			float turning = crank.getTheoreticalSpeed();
			speeds.add(sent);
			helper.assertFalse(crank.hasSource(), "At tick " + helper.getTick() + " something else drives the crank at "
				+ turning + " rpm, sent " + sent);
			helper.assertTrue(turning == sent, "At tick " + helper.getTick() + " the crank sent " + sent + " rpm but turns "
				+ turning);
			if (far != null) {
				float there = ((KineticBlockEntity) helper.getBlockEntity(far)).getTheoreticalSpeed();
				helper.assertTrue(Math.abs(there) == Math.abs(sent), "At tick " + helper.getTick() + " the line turns "
					+ there + " rpm behind a crank that sent " + sent);
			}
		});
		helper.runAtTickTime(END - 1, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			float rpm = summary(helper).rpm();
			CreateEngines.LOGGER.info("[speedfreeze] {} speeds sent, ends at {} rpm, engine {}", speeds.size(),
				crank.getTheoreticalSpeed(), rpm);
			helper.assertTrue(speeds.size() > 10, "The engine should have been sending many speeds: " + speeds);
			helper.assertTrue(Math.abs(Math.abs(crank.getTheoreticalSpeed()) - rpm) < rpm * 0.1 + 2,
				"The shaft should end at the engine's speed: engine " + rpm + " rpm, shaft " + crank.getTheoreticalSpeed());
		});
	}

	/** A 250 mB tank does not last a run this long at these speeds. */
	private static void refuel(GameTestHelper helper) {
		RotorHousingBlockEntity housing = helper.getBlockEntity(TestEngine.HOUSING);
		housing.oilTank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		housing.tank()
			.fill(new FluidStack(CEFluids.GASOLINE.get()
				.getSource(), 250), FluidAction.EXECUTE);
	}

	private static void shaft(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
	}

	private static TransmissionBlockEntity box(GameTestHelper helper, BlockPos at) {
		helper.assertTrue(helper.getBlockState(at)
			.is(CEBlocks.TRANSMISSION.get()), "The transmission at " + at + " was broken");
		return helper.getBlockEntity(at);
	}

	private static void signal(GameTestHelper helper, int power) {
		BlockPos at = GOVERNOR.north();
		BlockState state = Blocks.TARGET.defaultBlockState();
		if (!helper.getBlockState(at)
			.is(Blocks.TARGET))
			helper.setBlock(at, state);
		helper.setBlock(at, state.setValue(BlockStateProperties.POWER, power));
	}
}
