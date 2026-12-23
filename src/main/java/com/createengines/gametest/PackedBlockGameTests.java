package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): the packed block in the world. It runs its design, offers speed and
 * capacity to the network on its output face, keeps what it has burnt through a save, and does nothing under water.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackedBlockGameTests {

	private static final BlockPos PACK = new BlockPos(12, 2, 2);
	private static final BlockPos SHAFT = PACK.east();

	private static BlockState packState(boolean wet) {
		return CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST)
			.setValue(ProperWaterloggedBlock.WATERLOGGED, wet);
	}

	private static PackedEngineBlockEntity packAt(GameTestHelper helper, BlockPos at, boolean wet, PackedDesign design, PackSize size) {
		helper.setBlock(at, packState(wet));
		helper.setBlock(at.east(), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(at);
		pack.pack(design, size);
		return pack;
	}

	private static CylinderHeadBlockEntity headOf(PackedEngine engine) {
		for (var entity : engine.level()
			.getBlockEntities())
			if (entity instanceof CylinderHeadBlockEntity head)
				return head;
		throw new AssertionError("No head in the pack");
	}

	@GameTest(template = "empty", batch = "pack-block", timeoutTicks = 600)
	public static void aPackedBlockTurnsTheShaftOnItsFace(GameTestHelper helper) {
		PackedEngineBlockEntity pack = packAt(helper, PACK, false, PackedEngineGameTests.design(helper), PackSize.HALF);
		helper.runAfterDelay(300, () -> {
			PackedEngine engine = pack.engine();
			helper.assertTrue(engine != null && !pack.refused(), "The pack should be running its design");
			helper.assertTrue(engine.summary() != null && engine.summary()
				.state() == EngineState.RUNNING, "The engine inside should run: " + engine.summary());
			helper.assertTrue(pack.calculateAddedStressCapacity() > 0, "The pack should offer capacity");
			helper.assertTrue(pack.getSpeed() != 0, "The pack should turn");
			helper.assertTrue(((KineticBlockEntity) helper.getBlockEntity(SHAFT)).getSpeed() == pack.getSpeed(),
				"The shaft on its output face should turn with it, not " + ((KineticBlockEntity) helper.getBlockEntity(SHAFT)).getSpeed());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-block", timeoutTicks = 800)
	public static void aPackedBlockKeepsWhatItBurntThroughASave(GameTestHelper helper) {
		PackedEngineBlockEntity pack = packAt(helper, PACK, false, PackedEngineGameTests.design(helper), PackSize.HALF);
		BlockPos copy = PACK.offset(0, 0, 4);
		int[] fuel = new int[2];
		helper.runAfterDelay(2, () -> fuel[0] = headOf(pack.engine()).tank()
			.getFluidAmount());
		helper.runAfterDelay(300, () -> {
			fuel[1] = headOf(pack.engine()).tank()
				.getFluidAmount();
			helper.assertTrue(fuel[1] < fuel[0], "The pack burns its fuel: " + fuel[1] + " of " + fuel[0]);
			CompoundTag saved = pack.saveWithFullMetadata(helper.getLevel()
				.registryAccess());
			helper.setBlock(copy, packState(false));
			helper.setBlock(copy.east(), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
			PackedEngineBlockEntity loaded = (PackedEngineBlockEntity) helper.getBlockEntity(copy);
			loaded.loadWithComponents(saved, helper.getLevel()
				.registryAccess());
			helper.assertTrue(loaded.design() != null && loaded.size() == PackSize.HALF, "The design and its size come back");
			helper.runAfterDelay(2, () -> {
				helper.assertTrue(loaded.engine() != null, "The loaded pack starts its engine");
				int again = headOf(loaded.engine()).tank()
					.getFluidAmount();
				helper.assertTrue(again <= fuel[1] && again < fuel[0], "The loaded pack carries on from its fuel, not a full tank: " + again
					+ " against " + fuel[1] + " saved and " + fuel[0] + " at the start");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty", batch = "pack-block", timeoutTicks = 800)
	public static void aBrokenPackDropsItsDesignAndPlacingItBringsItBack(GameTestHelper helper) {
		PackedEngineBlockEntity pack = packAt(helper, PACK, false, PackedEngineGameTests.design(helper), PackSize.QUARTER);
		helper.runAfterDelay(300, () -> {
			int burnt = headOf(pack.engine()).tank()
				.getFluidAmount();
			var drops = Block.getDrops(helper.getBlockState(PACK), helper.getLevel(), helper.absolutePos(PACK), pack,
				helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(Items.NETHERITE_PICKAXE));
			helper.assertTrue(drops.size() == 1 && drops.get(0)
				.has(CEComponents.PACKED_DESIGN.get()), "Breaking a pack drops one item holding its design: " + drops);
			BlockPos again = PACK.offset(0, 0, 4);
			helper.setBlock(again, packState(false));
			PackedEngineBlockEntity placed = (PackedEngineBlockEntity) helper.getBlockEntity(again);
			placed.applyComponentsFromItemStack(drops.get(0));
			helper.assertTrue(placed.design() != null && placed.size() == PackSize.QUARTER, "The placed pack has its design and its size");
			helper.runAfterDelay(2, () -> {
				helper.assertTrue(placed.engine() != null, "The placed pack runs");
				helper.assertTrue(headOf(placed.engine()).tank()
					.getFluidAmount() <= burnt, "It carries on from the fuel it had burnt down to, not a full tank");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty", batch = "pack-block", timeoutTicks = 400)
	public static void aWaterloggedPackDoesNotRun(GameTestHelper helper) {
		PackedEngineBlockEntity pack = packAt(helper, PACK, true, PackedEngineGameTests.design(helper), PackSize.HALF);
		helper.runAfterDelay(150, () -> {
			helper.assertTrue(pack.engine() == null, "A pack under water does not start its engine");
			helper.assertTrue(pack.getSpeed() == 0 && pack.calculateAddedStressCapacity() == 0, "A pack under water offers nothing");
			helper.assertTrue(((KineticBlockEntity) helper.getBlockEntity(SHAFT)).getSpeed() == 0, "Its shaft stands still");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-block")
	public static void aPackWithNoDesignSitsIdle(GameTestHelper helper) {
		helper.setBlock(PACK, packState(false));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(PACK);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(pack.engine() == null && pack.getSpeed() == 0, "A pack holding nothing does nothing");
			helper.succeed();
		});
	}
}
