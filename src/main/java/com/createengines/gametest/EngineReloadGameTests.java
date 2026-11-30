package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.topology.EngineTopology;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A running engine loaded back from its saved data. Test engines as in {@link EngineGameTests}. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class EngineReloadGameTests {

	/**
	 * Its cylinders' gas is not saved, so a loaded engine keeps its speed while they fill again: without that, a throttled
	 * idle can stop before it fires.
	 */
	@GameTest(template = "empty", timeoutTicks = 1200)
	public static void aLoadedEngineKeepsItsSpeedWhileItsCylindersFill(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		double[] saved = new double[1];
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			var registries = helper.getLevel()
				.registryAccess();
			CompoundTag tag = crank.saveWithFullMetadata(registries);
			saved[0] = tag.getCompound("Motion")
				.getDouble("Omega");
			helper.assertTrue(saved[0] > 0, "The engine should be running when it is saved: " + summary(helper));
			// What leaving the world and rejoining does: the controller goes, and one is built from what was saved
			crank.releaseEngine();
			crank.loadWithComponents(tag, registries);
			EngineTopology.rebuild(helper.getLevel(), crank.getBlockPos());
		});
		helper.runAtTickTime(704, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			double now = crank.captureMotion()
				.omega();
			helper.assertTrue(now >= saved[0] * 0.999, "A loaded engine should keep its speed at first: " + now + " of " + saved[0]);
		});
		helper.runAtTickTime(1100, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			double now = crank.captureMotion()
				.omega();
			helper.assertTrue(now > saved[0] * 0.8, "And then run on under its own power: " + now + " of " + saved[0]);
			helper.succeed();
		});
	}
}
