package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): a design running as a packed engine, with the size applied. The packed
 * block that publishes what it offers comes after; here the runtime is ticked by hand, as the block will tick it.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackedEngineGameTests {

	private static final int TICKS = 400;

	private static PackedDesign design(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		// The starter's redstone block would hold it engaged; a pack starts itself
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	private static PackedEngine run(GameTestHelper helper, PackedDesign design, PackSize size) {
		PackedEngine pack = PackedEngine.start(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)), design, size);
		helper.assertTrue(pack != null, "The design should start at " + size);
		for (int i = 0; i < TICKS; i++)
			pack.tick();
		return pack;
	}

	@GameTest(template = "empty", batch = "pack-engine", timeoutTicks = 600)
	public static void aPackRunsAtEverySizeAndOffersLessAsItShrinks(GameTestHelper helper) {
		PackedDesign design = design(helper);
		float previous = Float.MAX_VALUE;
		for (PackSize size : PackSize.values()) {
			PackedEngine pack = run(helper, design, size);
			EngineSummary summary = pack.summary();
			helper.assertTrue(summary != null, "The engine should report a summary at " + size);
			helper.assertTrue(summary.state() == EngineState.RUNNING, "The engine should run at " + size + ": " + summary);
			float capacity = pack.capacity();
			helper.assertTrue(capacity > 0, "The pack should offer capacity at " + size + ": " + capacity);
			helper.assertTrue(capacity < previous, "The pack should offer less at " + size + " than the size above, " + capacity + " against " + previous);
			helper.assertTrue(pack.speed() != 0, "The pack should turn at " + size);
			previous = capacity;
		}
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-engine", timeoutTicks = 600)
	public static void twoPacksOfOneDesignKeepTheirOwnFuel(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngine first = PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), design, PackSize.HALF);
		PackedEngine second = PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), design, PackSize.HALF);
		helper.assertTrue(first != null && second != null, "Both packs start");
		helper.assertTrue(first.level() != second.level(), "Each pack has a level of its own");
		var head = headOf(first);
		int before = head.tank()
			.getFluidAmount();
		for (int i = 0; i < TICKS; i++)
			first.tick();
		helper.assertTrue(head.tank()
			.getFluidAmount() < before, "The running pack burns its fuel");
		helper.assertTrue(headOf(second).tank()
			.getFluidAmount() == before, "The pack that did not run keeps its fuel: " + headOf(second).tank()
				.getFluidAmount() + " of " + before);
		helper.succeed();
	}

	private static CylinderHeadBlockEntity headOf(PackedEngine pack) {
		for (var entity : pack.level()
			.getBlockEntities())
			if (entity instanceof CylinderHeadBlockEntity head)
				return head;
		throw new AssertionError("No head in the pack");
	}

	@GameTest(template = "empty", batch = "pack-engine")
	public static void aDesignWithNoEngineDoesNotStart(GameTestHelper helper) {
		helper.setBlock(BlockPos.ZERO, Blocks.STONE);
		PackedDesign stone = PackedDesign.capture(helper.getLevel(), List.of(helper.absolutePos(BlockPos.ZERO)));
		helper.assertTrue(PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), stone, PackSize.HALF) == null,
			"A design with no engine in it does not start");
		helper.succeed();
	}
}
