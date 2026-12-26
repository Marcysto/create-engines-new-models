package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** With {@code fuel.fuelFireLeavesFire} off, lit fuel is used up and no fire is left where it lay. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class FuelFireNoFlameGameTests {

	private static final int POOL = 5;

	/**
	 * A row of diesel, the fuel that is slowest to catch and does not always catch first time, lit at one end by magma. The
	 * wave has to travel the whole row with no flame left behind it to relight a block. Its own batch: it flips a global.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 600, batch = "fuel-fire-no-flame")
	public static void aDieselPoolBurnsAwayAndLeavesNoFire(GameTestHelper helper) {
		Tuning.fuelFireLeavesFire = false;
		var diesel = CEFluids.DIESEL.get()
			.getSource();
		// A trough one block wide, so the fuel stays where it is laid
		for (int x = 0; x <= POOL + 1; x++) {
			helper.setBlock(new BlockPos(x, 1, 1), Blocks.STONE);
			helper.setBlock(new BlockPos(x, 2, 0), Blocks.STONE);
			helper.setBlock(new BlockPos(x, 2, 2), Blocks.STONE);
		}
		helper.setBlock(new BlockPos(0, 2, 1), Blocks.STONE);
		for (int x = 1; x <= POOL; x++)
			helper.setBlock(new BlockPos(x, 2, 1), diesel.defaultFluidState()
				.createLegacyBlock());
		// Magma lights as lava does, and does not flow into the cells the fuel leaves
		helper.setBlock(new BlockPos(POOL + 1, 2, 1), Blocks.MAGMA_BLOCK);
		// A run that times out must not leave the setting off for the tests after it
		helper.runAtTickTime(590, () -> Tuning.fuelFireLeavesFire = true);

		EveryTick.run(helper, () -> {
			for (int x = 0; x <= POOL; x++)
				for (int y = 2; y <= 3; y++)
					if (helper.getBlockState(new BlockPos(x, y, 1))
						.is(Blocks.FIRE)) {
						Tuning.fuelFireLeavesFire = true;
						helper.fail("no fire should be left at x=" + x + " y=" + y);
					}
			for (int x = 1; x <= POOL; x++)
				if (!helper.getBlockState(new BlockPos(x, 2, 1))
					.getFluidState()
					.isEmpty())
					return;
			Tuning.fuelFireLeavesFire = true;
			helper.succeed();
		});
	}
}
