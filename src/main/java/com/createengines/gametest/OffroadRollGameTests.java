package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The part of {@link OffroadDifferentialGameTests} that needs a moving structure: what Sable says of a wheel's speed along the
 * ground. Runs only with Offroad and Sable in the run and passes at once without them.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class OffroadRollGameTests {

	/**
	 * What a differential reads of a wheel on a moving structure: how fast the wheel rolls along the ground, from the structure's
	 * own speed and spin at the wheel's place. The mount sits on its own in a structure that is driven along and then spun; its
	 * wheel rolls across its X axle, along Z.
	 */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aWheelOnAMovingStructureRollsAtTheSpeedItIsCarriedAt(GameTestHelper helper) {
		Block mount = OffroadDifferentialGameTests.mount();
		if (mount == null || !SableCompat.installed()) {
			helper.succeed();
			return;
		}
		BlockPos local = new BlockPos(3, 2, 3);
		BlockPos at = helper.absolutePos(local);
		ServerLevel level = helper.getLevel();
		level.setBlock(at, OffroadDifferentialGameTests.mountTowards(helper, mount, local, Direction.EAST), 3);
		SableTestSupport.Held[] held = new SableTestSupport.Held[1];
		helper.runAtTickTime(5, () -> held[0] = SableTestSupport.assemble(level, at, at, at.getY()));
		// Driven along Z at 5 a second, then not driven and spun at 2 radians a second. Driven only briefly: after some blocks it
		// is out of this test's own space, where what it runs into stops it (as happened in a whole run of the suite)
		for (int tick = 6; tick <= 15; tick++)
			helper.runAtTickTime(tick, () -> SableTestSupport.drive(level, held[0], 0, 0, 5, 0));
		helper.runAtTickTime(16, () -> {
			BlockEntity wheel = level.getBlockEntity(SableTestSupport.find(level, held[0], mount));
			helper.assertTrue(near(SableCompat.rollSpeed(wheel, Direction.EAST, 0, 0.75), 5, 0.5),
				"A wheel facing the way it is carried rolls at that speed: " + SableCompat.rollSpeed(wheel, Direction.EAST, 0, 0.75));
			helper.assertTrue(near(SableCompat.rollSpeed(wheel, Direction.EAST, Math.PI / 2, 0.75), 0, 0.5),
				"Turned square across it, it does not roll: " + SableCompat.rollSpeed(wheel, Direction.EAST, Math.PI / 2, 0.75));
		});
		for (int tick = 17; tick <= 55; tick++)
			helper.runAtTickTime(tick, () -> SableTestSupport.drive(level, held[0], 0, 0, 0, 2));
		helper.runAtTickTime(56, () -> {
			BlockEntity wheel = level.getBlockEntity(SableTestSupport.find(level, held[0], mount));
			// 0.75 out from the structure's centre, turning at 2 a second, the wheel's point moves at 1.5 along Z
			double rolling = SableCompat.rollSpeed(wheel, Direction.EAST, 0, 0.75);
			helper.assertTrue(near(rolling, 1.5, 0.5), "A spinning structure carries the wheel round: " + rolling);
			helper.succeed();
		});
	}

	private static boolean near(double value, double expected, double within) {
		return Math.abs(value - expected) <= within;
	}
}
