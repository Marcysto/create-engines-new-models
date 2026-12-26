package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.ThrottleBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Redstone on a face of a packed engine reaches the design's blocks on that face (benchtop designer, stage 5). */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackSignalGameTests {

	/** North of the crank's throw, on the design's north face: carried by the engine, so it packs. */
	private static final BlockPos THROTTLE = new BlockPos(2, 2, 1);

	/** The test engine with a throttle on its north face, as a design. */
	private static PackedDesign design(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(THROTTLE, CEBlocks.THROTTLE.getDefaultState());
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	private static double opening(GameTestHelper helper, PackedEngineBlockEntity pack, PackedDesign design) {
		PackedEngine running = pack.engine();
		helper.assertTrue(running != null, "The pack should be running");
		for (PackedDesign.Entry entry : design.entries())
			if (entry.state()
				.is(CEBlocks.THROTTLE.get()))
				return ((ThrottleBlockEntity) running.level()
					.getBlockEntity(PackedEngine.CORNER.offset(entry.offset()))).opening();
		helper.fail("No throttle in the design");
		return 0;
	}

	@GameTest(template = "empty", batch = "pack-signals", timeoutTicks = 200)
	public static void aSignalOnAPackFaceOpensTheThrottleOnThatFace(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.HALF);
		BlockPos corner = pack.casing()
			.corner(pack.getBlockPos());
		// Against the casing's north face, and against its south one, which the throttle is not on
		BlockPos north = corner.relative(Direction.NORTH);
		BlockPos south = corner.relative(Direction.SOUTH, pack.casing()
			.cells()
			.getZ());
		double[] idle = new double[1];
		helper.runAfterDelay(10, () -> {
			idle[0] = opening(helper, pack, design);
			helper.getLevel()
				.setBlockAndUpdate(south, Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(opening(helper, pack, design) == idle[0],
				"A signal on another face leaves the throttle at idle: " + opening(helper, pack, design));
			helper.getLevel()
				.removeBlock(south, false);
			helper.getLevel()
				.setBlockAndUpdate(north, Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(opening(helper, pack, design) > idle[0],
				"A signal on the throttle's face opens it: " + opening(helper, pack, design) + " from " + idle[0]);
			helper.getLevel()
				.removeBlock(north, false);
		});
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(opening(helper, pack, design) == idle[0], "Without the signal it idles again");
			helper.succeed();
		});
	}
}
