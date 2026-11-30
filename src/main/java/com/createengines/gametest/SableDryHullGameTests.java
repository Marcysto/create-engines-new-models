package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Engines in the dry hull of a moving structure under water: a mod such as Create: Atmospherics registers the hull's air with
 * Sable as a dry space, and the sea in the world cells behind it must not count. Like {@link SableGameTests}, these run only with
 * Sable in the run, and pass at once without it.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SableDryHullGameTests {

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aBlockInADrySpaceUnderWaterIsNotWet(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
		level.setBlock(origin, Blocks.STONE.defaultBlockState(), 3);
		SableTestSupport.Held held = SableTestSupport.assemble(level, origin, origin, 150);
		BlockPos block = held.inPlot();
		BlockPos cell = SableCompat.worldBlockPos(level, block);
		fillAround(level, cell, 3, Blocks.WATER);
		boolean sunk = SableCompat.wetInWorld(level, block);
		Runnable flood = SableTestSupport.keepDry(level, block.offset(-1, -1, -1), block.offset(1, 1, 1));
		boolean inHull = SableCompat.wetInWorld(level, block);
		boolean mouthInside = SableCompat.fluidInWorldAt(level, block.above());
		boolean mouthOutside = SableCompat.fluidInWorldAt(level, block.above(3));
		flood.run();
		boolean drained = SableCompat.wetInWorld(level, block);
		// A dry space over one face only: the other faces are still in the sea
		Runnable partly = SableTestSupport.keepDry(level, block.above(), block.above());
		boolean halfIn = SableCompat.wetInWorld(level, block);
		partly.run();
		fillAround(level, cell, 3, Blocks.AIR);
		helper.assertTrue(sunk, "A structure under water with no dry space must read as wet");
		helper.assertFalse(inHull, "A block in a dry space under water read as wet");
		helper.assertFalse(mouthInside, "A mouth in a dry space read as flooded");
		helper.assertTrue(mouthOutside, "A mouth outside the dry space must stay flooded");
		helper.assertTrue(drained, "With the dry space gone the block must be wet again");
		helper.assertTrue(halfIn, "A block with open faces in the water is wet, whatever one dry face says");
		helper.succeed();
	}

	/** The middle cylinder of an engine has a block on every face, and a hull's dry space covers none of those blocks. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aBlockClosedInOnEverySideIsAsDryAsTheSpaceAroundIt(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
		for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(2, 2, 2)))
			level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
		SableTestSupport.Held held = SableTestSupport.assemble(level, origin, origin.offset(2, 2, 2), 150);
		BlockPos middle = held.inPlot()
			.offset(1, 1, 1);
		BlockPos cell = SableCompat.worldBlockPos(level, middle);
		fillAround(level, cell, 4, Blocks.WATER);
		boolean sunk = SableCompat.wetInWorld(level, middle);
		Runnable flood = SableTestSupport.keepDry(level, middle.offset(-2, -2, -2), middle.offset(2, 2, 2));
		boolean inHull = SableCompat.wetInWorld(level, middle);
		flood.run();
		fillAround(level, cell, 4, Blocks.AIR);
		helper.assertTrue(sunk, "A closed-in block of a structure under water, with no dry space, must read as wet");
		helper.assertFalse(inHull, "A closed-in block inside a dry hull read as wet");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void anEngineInADryHullRunsDryAndChokesWhenTheHullFloods(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		BlockPos origin = helper.absolutePos(BlockPos.ZERO);
		TestEngine.build(level, origin, true);
		SableTestSupport.Held held = SableTestSupport.assemble(level, origin, origin.offset(7, 5, 5), 200);
		BlockPos crankPos = SableTestSupport.find(level, held, CEBlocks.CRANKSHAFT.get());
		BlockPos cylinderPos = SableTestSupport.find(level, held, CEBlocks.CYLINDER.get());
		if (crankPos == null || cylinderPos == null) {
			helper.fail("the engine did not move into the structure: " + SableTestSupport.contents(level, held));
			return;
		}
		boolean[] flooding = {false};
		int[] dryFaults = {0};
		Runnable[] hull = {null};
		EveryTick.run(helper, () -> {
			// The water goes round wherever the structure is now, so a falling structure stays in it
			if (flooding[0])
				fillAround(level, SableCompat.worldBlockPos(level, cylinderPos), 5, Blocks.WATER);
		});
		helper.runAtTickTime(60, () -> {
			dryFaults[0] = faults(level, crankPos);
			helper.assertFalse(CylinderFault.SUBMERGED.in(dryFaults[0]), "An engine in dry air reads as underwater");
			hull[0] = SableTestSupport.keepDry(level, held.inPlot()
				.offset(-2, -2, -2),
				held.plotMax()
					.offset(2, 2, 2));
			flooding[0] = true;
		});
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(faults(level, crankPos) == dryFaults[0],
				"An engine in a dry hull under water changed its faults from " + dryFaults[0] + " to " + faults(level, crankPos));
			hull[0].run();
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getTick() > 200, "Not flooded yet");
			helper.assertTrue(CylinderFault.SUBMERGED.in(faults(level, crankPos)), "The hull flooded and the engine never noticed");
			flooding[0] = false;
			// Drain generously: the structure has been moving, and the water is round every cell it has been in
			BlockPos now = SableCompat.worldBlockPos(level, cylinderPos);
			for (int dy = -40; dy <= 9; dy++)
				fillAround(level, now.offset(0, dy, 0), 9, Blocks.AIR);
		});
	}

	private static int faults(ServerLevel level, BlockPos crankPos) {
		return ((CrankshaftBlockEntity) level.getBlockEntity(crankPos)).controller()
			.layout()
			.cylinders()
			.get(0)
			.faults();
	}

	private static void fillAround(ServerLevel level, BlockPos centre, int radius, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius)))
			if (level.isLoaded(pos) && level.getBlockState(pos)
				.getBlock() != block)
				level.setBlock(pos, block.defaultBlockState(), 2);
	}
}
