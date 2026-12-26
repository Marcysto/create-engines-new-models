package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A packed engine runs in a level of its own that saves nothing, so the pack has to tell its chunk that there is something to
 * save: what it burns, what is piped into it, and a design grown too large to be saved at all.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackSavingGameTests {

	private static LevelChunk chunkOf(BlockEntity entity) {
		return (LevelChunk) entity.getLevel()
			.getChunk(entity.getBlockPos());
	}

	private static CylinderHeadBlockEntity head(PackedEngineBlockEntity pack) {
		PackedEngine engine = pack.engine();
		for (var entity : engine.level()
			.getBlockEntities())
			if (entity instanceof CylinderHeadBlockEntity head)
				return head;
		throw new AssertionError("No head in the pack");
	}

	@GameTest(template = "empty_large", batch = "pack-saving", timeoutTicks = 400)
	public static void aRunningPackMarksItsChunkToBeSaved(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, PackedEngineGameTests.design(helper), PackSize.HALF);
		boolean[] done = new boolean[1];
		EveryTick.run(helper, () -> {
			if (done[0] || helper.getTick() < 200 || helper.getLevel()
				.getGameTime() % 10 != 0)
				return;
			done[0] = true;
			helper.assertTrue(pack.turning() != 0, "The pack should be running");
			LevelChunk chunk = chunkOf(pack);
			int fuel = head(pack).tank()
				.getFluidAmount();
			helper.assertTrue(fuel > 0, "It has fuel to burn");
			// Ticked here, so that nothing else can have marked the chunk
			chunk.setUnsaved(false);
			pack.tick();
			helper.assertTrue(chunk.isUnsaved(), "What a running pack burns has to be saved");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-saving", timeoutTicks = 200)
	public static void fluidPutIntoOrTakenOutOfAPackMarksItsChunk(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, PackedEngineGameTests.design(helper), PackSize.HALF);
		helper.runAfterDelay(20, () -> {
			head(pack).tank()
				.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
			LevelChunk chunk = chunkOf(pack);
			IFluidHandler inlet = null;
			for (Direction side : Direction.values())
				if (inlet == null && pack.fluidCapability(side)
					.getTanks() > 0)
					inlet = pack.fluidCapability(side);
			helper.assertTrue(inlet != null, "The pack takes fluid on some face");
			chunk.setUnsaved(false);
			helper.assertTrue(inlet.fill(PackStoresGameTests.diesel(100), FluidAction.SIMULATE) == 100, "There is room for the fuel");
			helper.assertTrue(!chunk.isUnsaved(), "Only asking changes nothing");
			helper.assertTrue(inlet.fill(PackStoresGameTests.diesel(100), FluidAction.EXECUTE) == 100, "It takes the fuel");
			helper.assertTrue(chunk.isUnsaved(), "Fuel piped into a pack has to be saved");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-saving", timeoutTicks = 200)
	public static void aPackGrownPastTheCapIsSavedAsItWasBefore(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, PackedEngineGameTests.design(helper), PackSize.HALF);
		helper.runAfterDelay(20, () -> {
			int blocks = pack.currentDesign()
				.entries()
				.size();
			head(pack).getPersistentData()
				.putByteArray("tooMuch", new byte[2 << 20]);
			CompoundTag saved = pack.saveWithFullMetadata(helper.getLevel()
				.registryAccess());
			helper.assertTrue(saved.contains("Design"), "The save goes through and keeps a design");
			BlockPos copy = new BlockPos(20, 2, 2);
			helper.setBlock(copy, pack.getBlockState());
			PackedEngineBlockEntity loaded = (PackedEngineBlockEntity) helper.getBlockEntity(copy);
			loaded.loadWithComponents(saved, helper.getLevel()
				.registryAccess());
			helper.assertTrue(loaded.design() != null && loaded.design()
				.entries()
				.size() == blocks, "It loads again as the design it was");
			helper.succeed();
		});
	}
}
