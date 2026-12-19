package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.starter.StarterBlockEntity;
import com.createengines.engine.EngineState;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A turning engine with no torque of its own lends its network capacity only while it coasts from its own firing. Neither
 * while another source turns it nor afterwards: the lent capacity had no fuel behind it, so one weak source and a dry engine
 * could carry any load, or be wound up for nothing and then run it off the flywheel.
 * Test engines as in {@link EngineGameTests}.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DryCarryGameTests {

	/** On the west end of the crankshaft, where the spark engine's alternator goes. */
	private static final BlockPos DRIVE = TestEngine.ALTERNATOR;
	private static final int DRIVE_RPM = 32;
	/** The second engine's crank, on the line {@link TestEngine#addCoupledLine} adds, and the free end beyond its throw. */
	private static final BlockPos SECOND_CRANK = new BlockPos(1, 2, 4);
	private static final BlockPos SECOND_END = TestEngine.THROW_2.east();

	/** A dry engine with no starter and two presses on its output, its crank ready for a drive at {@link #DRIVE}. */
	private static void buildDry(GameTestHelper helper, int presses) {
		buildSingleCylinder(helper, false);
		helper.setBlock(STARTER_POWER, Blocks.AIR);
		helper.setBlock(STARTER, Blocks.AIR);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(PRESS, alongX(AllBlocks.SHAFT.getDefaultState()));
		placePresses(helper, presses);
	}

	/** As {@link #buildDry}, its crank turned by a creative motor. */
	private static void build(GameTestHelper helper) {
		buildDry(helper, 2);
		motor(helper, DRIVE, Direction.EAST);
	}

	private static void motor(GameTestHelper helper, BlockPos at, Direction facing) {
		helper.setBlock(at, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, facing));
		((CreativeMotorBlockEntity) helper.getBlockEntity(at)).generatedSpeed.setValue(DRIVE_RPM);
	}

	/** The second line as an engine of its own: two engines on one network, the coupling told to leave them apart. */
	private static void addSecondEngine(GameTestHelper helper) {
		GameTestConfig.save(CEConfig.MAX_COUPLED_LINES, 1);
		TestEngine.addCoupledLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aDryEngineTurnedByAMotorLendsNoCapacity(GameTestHelper helper) {
		build(helper);
		helper.runAtTickTime(300, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			helper.assertTrue(crank.getTheoreticalSpeed() != 0 && crank.networkStress() > 0,
				"The motor should turn the loaded line: speed " + crank.getTheoreticalSpeed() + ", stress " + crank.networkStress());
			helper.assertTrue(crank.publishedCapacity() == 0,
				"A dry engine something else turns has nothing to lend: " + crank.publishedCapacity() + " per RPM against "
					+ crank.networkStress() + " SU");
			helper.succeed();
		});
	}

	/**
	 * A dry engine wound up by a drive gives nothing back once the drive lets go: turning it cost the drive nothing, so the
	 * presses would run off the flywheel for free. Its saved motion remembers that, or a reload would hand the energy over.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aDryEngineGivesNothingBackOfWhatADrivePutIn(GameTestHelper helper) {
		build(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(DRIVE, Blocks.AIR));
		helper.runAtTickTime(305, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			helper.assertTrue(crank.getTheoreticalSpeed() != 0, "The engine should still be turning");
			helper.assertTrue(crank.publishedCapacity() == 0 && crank.isOverStressed(),
				"Speed a drive put in is not lent back: capacity " + crank.publishedCapacity() + ", overstressed "
					+ crank.isOverStressed());
			helper.assertTrue(crank.captureMotion().motored(), "The motion carried over should remember the drive");
			CompoundTag saved = crank.saveWithoutMetadata(helper.getLevel().registryAccess());
			helper.assertTrue(saved.getCompound("Motion").getBoolean("Motored"), "The drive should be saved: " + saved);
			helper.succeed();
		});
	}

	/**
	 * A hand crank, a weak source, turning a dry engine with four presses on it: far more than the crank can give, so the line is
	 * overstressed, as it would be with no engine on it. The dry engine once made up the difference with no fuel behind it.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aWeakSourceTurningADryEngineIsStillOverstressed(GameTestHelper helper) {
		buildDry(helper, 4);
		helper.setBlock(DRIVE, AllBlocks.HAND_CRANK.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.WEST));
		EveryTick.run(helper, () -> {
			if (helper.getBlockEntity(DRIVE) instanceof HandCrankBlockEntity hand)
				hand.turn(false);
		});
		helper.runAtTickTime(300, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			helper.assertTrue(crank.getTheoreticalSpeed() != 0, "The hand crank should turn the line: " + crank.getTheoreticalSpeed());
			helper.assertTrue(crank.publishedCapacity() == 0 && crank.isOverStressed(),
				"A hand crank cannot carry four presses, and a dry engine adds nothing: capacity " + crank.publishedCapacity()
					+ " per RPM, overstressed " + crank.isOverStressed() + ", stress " + crank.networkStress());
			helper.succeed();
		});
	}

	/**
	 * A dry spark engine cranked by its starter from the batteries, with two presses on its line: the starter turns it, so it lends
	 * no more than its own starters put on its own network, with the carry's headroom, and what the line asks up to 16 SU per RPM
	 * per plain starter (four mechanical pumps). That starter's input is not on the line, so the first is nothing: four presses
	 * (8 each) are more than it carries and the line reads overstressed.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aDryEngineCrankedFromItsBatteriesLendsOnlyItsStartersStress(GameTestHelper helper) {
		buildBatteryCranked(helper, 4);
		helper.runAtTickTime(100, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			StarterBlockEntity starter = helper.getBlockEntity(STARTER);
			double speed = Math.abs(crank.getTheoreticalSpeed());
			helper.assertTrue(starter.isElectric() && speed != 0,
				"The batteries should crank the engine: electric " + starter.isElectric() + ", speed " + speed);
			double own = starter.hasNetwork() && starter.network.equals(crank.network) ? starter.drag() * Math.abs(starter.getTheoreticalSpeed()) : 0;
			double lent = crank.publishedCapacity() * speed;
			helper.assertTrue(lent <= 2 * own + 16 * starter.strength() * speed + 0.5,
				"A cranked dry engine lends only its own starters' stress, with headroom, and what its starter can carry: " + lent
					+ " SU against " + own + " of its starters and " + crank.networkStress() + " on the line");
			helper.succeed();
		});
	}

	/**
	 * The same engine with one press, a few pumps' load: the batteries' starter carries the line, which is not overstressed. But only
	 * for a start (a minute): batteries a generator keeps full must not have a dry engine carry a line for ever.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 1600)
	public static void aDryEngineCrankedFromItsBatteriesCarriesPumpsOnlyForAStart(GameTestHelper helper) {
		buildBatteryCranked(helper, 1);
		helper.runAtTickTime(100, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			double speed = Math.abs(crank.getTheoreticalSpeed());
			helper.assertTrue(speed != 0 && crank.networkStress() > 0 && !crank.isOverStressed(),
				"The line's load should be carried: speed " + speed + ", stress " + crank.networkStress() + ", overstressed "
					+ crank.isOverStressed() + ", capacity " + crank.publishedCapacity());
		});
		helper.runAtTickTime(1500, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			double lent = crank.publishedCapacity() * Math.abs(crank.getTheoreticalSpeed());
			helper.assertTrue(lent <= 0.5, "A dry engine that never fired carries nothing after its start: " + lent + " SU");
			helper.succeed();
		});
	}

	/** A dry spark engine, its alternator and motor gone, {@code presses} presses on its line and full batteries to crank it. */
	private static void buildBatteryCranked(GameTestHelper helper, int presses) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		((CylinderHeadBlockEntity) helper.getBlockEntity(HEAD)).tank()
			.drain(1000, FluidAction.EXECUTE);
		helper.setBlock(TestEngine.ALTERNATOR, Blocks.AIR);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(PRESS, alongX(AllBlocks.SHAFT.getDefaultState()));
		placePresses(helper, presses);
		((BatteryBlockEntity) helper.getBlockEntity(TestEngine.BATTERY)).charge(BatteryBlockEntity.CAPACITY);
	}

	/**
	 * Two dry engines on one line, a motor turning it: neither lends, since a turning engine that is not firing drives nothing. Nor
	 * once the motor lets go: the speed they coast on is the motor's.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 400, batch = CrankLineGameTests.COUPLING_OFF)
	public static void twoDryEnginesOnOneLineNeverLendWhatAMotorPutIn(GameTestHelper helper) {
		buildDry(helper, 2);
		addSecondEngine(helper);
		motor(helper, SECOND_END, Direction.WEST);
		helper.runAtTickTime(300, () -> {
			CrankshaftBlockEntity first = helper.getBlockEntity(PRIMARY);
			CrankshaftBlockEntity second = helper.getBlockEntity(SECOND_CRANK);
			helper.assertTrue(first.controller() != second.controller() && first.getTheoreticalSpeed() != 0
				&& second.getTheoreticalSpeed() != 0, "The motor should turn two separate engines: " + first.getTheoreticalSpeed()
					+ ", " + second.getTheoreticalSpeed());
			helper.assertTrue(first.publishedCapacity() == 0 && second.publishedCapacity() == 0,
				"Neither dry engine lends while the motor turns them: " + first.publishedCapacity() + ", "
					+ second.publishedCapacity());
			helper.setBlock(SECOND_END, Blocks.AIR);
		});
		helper.runAtTickTime(305, () -> {
			CrankshaftBlockEntity first = helper.getBlockEntity(PRIMARY);
			CrankshaftBlockEntity second = helper.getBlockEntity(SECOND_CRANK);
			helper.assertTrue(first.getTheoreticalSpeed() != 0, "The pair should still be coasting");
			helper.assertTrue(first.publishedCapacity() == 0 && second.publishedCapacity() == 0,
				"Coasting on the motor's speed, neither lends: " + first.publishedCapacity() + ", "
					+ second.publishedCapacity() + ", overstressed " + first.isOverStressed());
			helper.succeed();
		});
	}

	/**
	 * A firing engine turning a dry one beside it, with a press on the line: the dry one lends nothing while the other fires. When
	 * the firing one runs out of fuel, the line is carried as it coasts down, and not overstressed for a single tick.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 1200, batch = CrankLineGameTests.COUPLING_OFF)
	public static void aLineIsCarriedWhenItsFiringEngineStops(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		helper.setBlock(PRESS, alongX(AllBlocks.SHAFT.getDefaultState()));
		placePresses(helper, 1);
		addSecondEngine(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(600, () -> {
			CrankshaftBlockEntity second = helper.getBlockEntity(SECOND_CRANK);
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "The fuelled engine should be running: " + summary(helper));
			helper.assertTrue(second.getTheoreticalSpeed() != 0 && second.publishedCapacity() == 0,
				"The dry engine is turned by the firing one and lends nothing: speed " + second.getTheoreticalSpeed() + ", capacity "
					+ second.publishedCapacity());
			((CylinderHeadBlockEntity) helper.getBlockEntity(HEAD)).tank()
				.drain(1000, FluidAction.EXECUTE);
		});
		boolean[] coasted = new boolean[1];
		EveryTick.run(helper, () -> {
			if (helper.getTick() <= 600)
				return;
			CrankshaftBlockEntity first = helper.getBlockEntity(PRIMARY);
			if (first.getTheoreticalSpeed() == 0)
				return;
			helper.assertFalse(first.isOverStressed(),
				"The line went overstressed at tick " + helper.getTick() + " after the fuel ran out: first " + first.publishedCapacity()
					+ ", second " + ((CrankshaftBlockEntity) helper.getBlockEntity(SECOND_CRANK)).publishedCapacity() + " per RPM, stress "
					+ first.networkStress() + ", " + summary(helper));
			if (summary(helper).state() != EngineState.RUNNING)
				coasted[0] = true;
		});
		helper.runAtTickTime(1100, () -> {
			helper.assertTrue(coasted[0], "The engine should have stopped firing and coasted: " + summary(helper));
			helper.succeed();
		});
	}
}
