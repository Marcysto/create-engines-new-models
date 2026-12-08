package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * An air intake on the outside of a moving structure (Sable) reads the sea the structure is in at its mouth, and the world
 * is only ever put in the world's cells, never the plot's. The intake is checked where the scanner checks it
 * ({@link PortOpeningBlock#isFlooded} and {@link PortOpeningBlock#isOpen}), not through a whole engine, so a wrong answer is
 * the opening's and not the engine's. Like {@link SableGameTests}, these pass at once without Sable.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SableIntakeGameTests {

	private static final BlockState WATER = Blocks.WATER.defaultBlockState();
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	/** One intake, mouth up, alone in a structure at {@code worldY}. */
	private static SableTestSupport.Held intakeOnAStructure(GameTestHelper helper, double worldY) {
		BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
		helper.getLevel()
			.setBlock(origin, CEBlocks.AIR_INTAKE.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.UP), 3);
		return SableTestSupport.assemble(helper.getLevel(), origin, origin, worldY);
	}

	/** Water in the world cell the mouth looks into, set or cleared; the cell is read each time, as the structure may move. */
	private static void setMouthWater(GameTestHelper helper, BlockPos intake, boolean water) {
		var level = helper.getLevel();
		BlockPos cell = SableCompat.worldBlockPos(level, intake.above());
		level.setBlock(cell, water ? WATER : AIR, 3);
	}

	/** Above the water, in it, and out of it again: the opening reads each, with the plot holding no water at all. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void anIntakeOutsideAStructureReadsTheSeaAtItsMouth(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		SableTestSupport.Held held = intakeOnAStructure(helper, 100);
		BlockPos intake = held.inPlot();
		BlockState state = level.getBlockState(intake);
		if (!(state.getBlock() instanceof PortOpeningBlock)) {
			helper.fail("the intake did not move into the structure: " + SableTestSupport.contents(level, held));
			return;
		}
		if (PortOpeningBlock.isFlooded(level, intake, state))
			helper.fail("an intake in dry air reads as flooded");
		if (!PortOpeningBlock.isOpen(level, intake, state))
			helper.fail("an intake in dry air with a free mouth reads as shut");

		setMouthWater(helper, intake, true);
		boolean floodedInWater = PortOpeningBlock.isFlooded(level, intake, state);
		setMouthWater(helper, intake, false);
		boolean floodedAfter = PortOpeningBlock.isFlooded(level, intake, state);

		if (!floodedInWater)
			helper.fail("the sea is in the world cell the mouth looks into and the intake on the structure is not flooded");
		if (floodedAfter)
			helper.fail("the water is gone and the intake still reads as flooded");
		helper.succeed();
	}

	/**
	 * Water against the back or the sides of the intake, never in front of its mouth, must not flood it: only the mouth's own
	 * cell counts, or an intake on a hull's side would be shut by the sea it is not looking at.
	 */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void seaBesideAnIntakeButNotAtItsMouthDoesNotFloodIt(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		SableTestSupport.Held held = intakeOnAStructure(helper, 100);
		BlockPos intake = held.inPlot();
		BlockState state = level.getBlockState(intake);
		BlockPos cell = SableCompat.worldBlockPos(level, intake);
		java.util.List<BlockPos> put = new java.util.ArrayList<>();
		for (Direction side : Direction.values())
			if (side != Direction.UP) {
				BlockPos beside = cell.relative(side);
				level.setBlock(beside, WATER, 3);
				put.add(beside);
			}
		boolean flooded = PortOpeningBlock.isFlooded(level, intake, state);
		for (BlockPos pos : put)
			level.setBlock(pos, AIR, 3);
		if (flooded)
			helper.fail("water against the sides and back of an intake, with its mouth in air, flooded it");
		helper.succeed();
	}

	/**
	 * An intake inside a hull kept dry (a space registered with Sable, as Atmospherics registers one) is not flooded by the sea
	 * in the world cell its mouth is in, as that cell is the hull's air.
	 */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void anIntakeLookingIntoADryHullIsNotFloodedBySeaInTheWorld(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		SableTestSupport.Held held = intakeOnAStructure(helper, 100);
		BlockPos intake = held.inPlot();
		BlockState state = level.getBlockState(intake);
		Runnable release = SableTestSupport.keepDry(level, intake, intake.above(2));
		try {
			setMouthWater(helper, intake, true);
			boolean flooded = PortOpeningBlock.isFlooded(level, intake, state);
			setMouthWater(helper, intake, false);
			if (flooded)
				helper.fail("an intake whose mouth is in a dry hull reads as flooded by the sea outside it");
		} finally {
			release.run();
		}
		helper.succeed();
	}
}
