package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackUnpacker;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): setting a packed engine down at full size. Every block comes back with its
 * state and its data, the casing is handed back, and the design packs again as the same engine; a box that is not clear, or a
 * claim that says no, changes nothing and says where.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackUnpackGameTests {

	/** The lowest corner of the pack's casing, and so of the box its design unpacks into. */
	static final BlockPos PACK = new BlockPos(2, 3, 2);

	/** The lowest corner of the design the test engine makes, in {@link TestEngine}'s frame: what a design's offsets are counted from. */
	private static final BlockPos CORNER_IN_TEST_ENGINE = new BlockPos(0, 1, 1);

	/** The motor sits under the starter, outside the design's box, at this offset from the pack. */
	private static final BlockPos MOTOR_FROM_CORNER = TestEngine.MOTOR.subtract(CORNER_IN_TEST_ENGINE);

	private static ServerLevel level(GameTestHelper helper) {
		return helper.getLevel();
	}

	/** The test engine packed at {@link #PACK}, the area it was built in cleared. */
	private static PackedEngineBlockEntity testPack(GameTestHelper helper, PackSize size) {
		return standingPack(helper, PackedEngineGameTests.design(helper), size);
	}

	/**
	 * A pack of {@code design} with its casing's lowest corner at {@link #PACK}, the area up to y 7 cleared first, so that
	 * unpacking it sets the design down there.
	 */
	static PackedEngineBlockEntity standingPack(GameTestHelper helper, PackedDesign design, PackSize size) {
		for (int x = 0; x <= 8; x++)
			for (int y = 0; y <= 7; y++)
				for (int z = 0; z <= 6; z++)
					helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
		BlockPos at = PACK.offset(PackedEngine.casing(level(helper), design, size)
			.shaft());
		helper.setBlock(at, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST)
			.setValue(ProperWaterloggedBlock.WATERLOGGED, false));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(at);
		pack.pack(design, size);
		return pack;
	}

	/** {@link #standingPack} with a powered starter against it, which a pack needs to run; clear it before unpacking. */
	static PackedEngineBlockEntity runningPack(GameTestHelper helper, PackedDesign design, PackSize size) {
		PackedEngineBlockEntity pack = standingPack(helper, design, size);
		PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		return pack;
	}

	/** Where a running pack stands, counted as {@code helper} counts. */
	private static BlockPos standing(GameTestHelper helper, PackedEngineBlockEntity pack) {
		return pack.getBlockPos()
			.subtract(helper.absolutePos(BlockPos.ZERO));
	}

	/** Whether a cell, counted from the casing's corner, is part of the casing. */
	private static boolean inCasing(PackCasing casing, BlockPos offset) {
		return offset.getX() < casing.cells()
			.getX()
			&& offset.getY() < casing.cells()
				.getY()
			&& offset.getZ() < casing.cells()
				.getZ();
	}

	private static CylinderHeadBlockEntity headIn(GameTestHelper helper, PackedDesign design) {
		for (PackedDesign.Entry entry : design.entries())
			if (level(helper).getBlockEntity(helper.absolutePos(PACK.offset(entry.offset()))) instanceof CylinderHeadBlockEntity head)
				return head;
		throw new AssertionError("No head came back");
	}

	private static boolean holdsCasing(Player player) {
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++) {
			ItemStack stack = player.getInventory()
				.getItem(slot);
			if (stack.getItem() instanceof com.createengines.content.pack.assembly.PackCasingItem)
				return true;
		}
		return false;
	}

	private static BlockPos someCellOutsideTheCasing(PackCasing casing, PackedDesign design) {
		for (PackedDesign.Entry entry : design.entries())
			if (!inCasing(casing, entry.offset()))
				return PACK.offset(entry.offset());
		throw new AssertionError("The design fits inside its casing");
	}

	@GameTest(template = "empty_large", batch = "pack-unpack", timeoutTicks = 600)
	public static void anUnpackedEngineComesBackBlockForBlockWithItsFuelAndPacksAgain(GameTestHelper helper) {
		PackedEngineBlockEntity pack = testPack(helper, PackSize.QUARTER);
		PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.runAfterDelay(120, () -> {
			// The starter stands where the engine is to be set down
			PackRigs.clear(helper, PackRigs.starterAt(pack));
			PackedDesign before = pack.currentDesign();
			helper.assertTrue(before != null, "The running pack holds a design");
			PackCasing casing = pack.casing();
			PackUnpacker.Result result = PackUnpacker.unpack(player, level(helper), pack.getBlockPos());
			helper.assertTrue(result.status() == PackUnpacker.Status.UNPACKED && result.placed() == before.entries()
				.size(), "A clear box unpacks every block: " + result);
			for (PackedDesign.Entry entry : before.entries())
				helper.assertTrue(helper.getBlockState(PACK.offset(entry.offset()))
					.equals(entry.state()), "Block " + entry.offset() + " keeps its state: wanted " + entry.state() + ", found "
						+ helper.getBlockState(PACK.offset(entry.offset())));
			for (BlockPos cell : casing.positions(pack.getBlockPos()))
				helper.assertTrue(!level(helper).getBlockState(cell)
					.is(CEPackBlocks.PACKED_ENGINE.get()) && !level(helper).getBlockState(cell)
						.is(CEPackBlocks.PACKED_PART.get()), "No pack or casing part is left at " + cell);
			helper.assertTrue(player.getInventory()
				.contains(new ItemStack(com.createengines.registry.CEPackItems.QUARTER_PACK_CASING.get())), "The casing of its size is handed back");

			// The fuel burnt while it ran is what stands in the world, not a full tank
			int standing = headIn(helper, before).tank()
				.getFluidAmount();
			int wasInPack = 0;
			var level = before.build(level(helper), PackedEngine.CORNER);
			for (BlockEntity entity : level.getBlockEntities())
				if (entity instanceof CylinderHeadBlockEntity head)
					wasInPack = head.tank()
						.getFluidAmount();
			helper.assertTrue(standing == wasInPack && standing < 250, "The head carries the fuel it had burnt down to: " + standing + " against "
				+ wasInPack + " in the pack");

			// Nothing made or lost: the same blocks, taken from the world again, are one accepted engine of the same size
			List<BlockPos> blocks = new ArrayList<>();
			for (PackedDesign.Entry entry : before.entries())
				blocks.add(helper.absolutePos(PACK.offset(entry.offset())));
			PackedDesign again = PackedDesign.capture(level(helper), blocks);
			helper.assertTrue(again.entries()
				.size() == before.entries()
					.size() && again.size()
						.equals(before.size()), "Repacking takes the same box and the same blocks");
			for (int i = 0; i < before.entries()
				.size(); i++)
				helper.assertTrue(again.entries()
					.get(i)
					.state()
					.equals(before.entries()
						.get(i)
						.state()), "Repacked block " + i + " has the state it had");
			PackRules.Result verdict = PackRules.check(level(helper), blocks);
			helper.assertTrue(verdict.accepted(), "The unpacked engine is one working engine the designer takes again: " + verdict.reason());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-unpack", timeoutTicks = 1200)
	public static void anUnpackedEngineStartsAndRunsInTheWorld(GameTestHelper helper) {
		PackedEngineBlockEntity pack = testPack(helper, PackSize.HALF);
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		helper.runAfterDelay(20, () -> {
			PackUnpacker.Result result = PackUnpacker.unpack(player, level(helper), pack.getBlockPos());
			helper.assertTrue(pack.currentDesign() != null && result.status() == PackUnpacker.Status.UNPACKED, "It unpacks: " + result);
			BlockPos motor = PACK.offset(MOTOR_FROM_CORNER);
			helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(CreativeMotorBlock.FACING, Direction.UP));
			((CreativeMotorBlockEntity) helper.getBlockEntity(motor)).generatedSpeed.setValue(TestEngine.MOTOR_RPM);
			BlockPos crank = PACK.offset(TestEngine.PRIMARY.subtract(CORNER_IN_TEST_ENGINE));
			// The starter's redstone block holds it engaged, as in the other engine tests: let it go once it is cranking
			helper.runAfterDelay(150, () -> helper.setBlock(PACK.offset(TestEngine.STARTER_POWER.subtract(CORNER_IN_TEST_ENGINE)), Blocks.AIR));
			helper.runAfterDelay(700, () -> {
				var be = helper.getBlockEntity(crank);
				helper.assertTrue(be instanceof com.createengines.content.crankshaft.CrankshaftBlockEntity, "The crank stands at " + crank);
				var summary = ((com.createengines.content.crankshaft.CrankshaftBlockEntity) be).summary();
				helper.assertTrue(summary != null && summary.state() == EngineState.RUNNING, "The engine runs in the world: " + summary);
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-unpack", timeoutTicks = 400)
	public static void aBoxThatIsNotClearIsNamedAndNothingChanges(GameTestHelper helper) {
		PackedEngineBlockEntity pack = testPack(helper, PackSize.HALF);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.runAfterDelay(10, () -> {
			PackedDesign design = pack.currentDesign();
			PackCasing casing = pack.casing();
			BlockPos blocked = someCellOutsideTheCasing(casing, design);
			helper.setBlock(blocked, Blocks.STONE);
			PackUnpacker.Result result = PackUnpacker.unpack(player, level(helper), pack.getBlockPos());
			helper.assertTrue(result.status() == PackUnpacker.Status.BLOCKED, "A stone in the box blocks it: " + result);
			helper.assertTrue(result.lines()
				.size() == 1 && result.lines()
					.get(0)
					.getString()
					.equals(helper.absolutePos(blocked)
						.toShortString()),
				"It names the blocked cell: " + result.lines());
			helper.assertTrue(helper.getBlockState(standing(helper, pack))
				.is(CEPackBlocks.PACKED_ENGINE.get()), "The pack is still there");
			helper.assertTrue(helper.getBlockState(blocked)
				.is(Blocks.STONE), "The stone is untouched");
			int placed = 0;
			for (PackedDesign.Entry entry : design.entries())
				if (!inCasing(casing, entry.offset()) && !helper.getBlockState(PACK.offset(entry.offset()))
						.isAir() && !PACK.offset(entry.offset())
							.equals(blocked))
					placed++;
			helper.assertTrue(placed == 0, "Nothing else was placed: " + placed);
			helper.assertTrue(!holdsCasing(player), "No casing is handed back for a refused unpack");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-unpack", timeoutTicks = 400)
	public static void aClaimThatCancelsPlacingStopsTheUnpackAndChangesNothing(GameTestHelper helper) {
		PackedEngineBlockEntity pack = testPack(helper, PackSize.EIGHTH);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.runAfterDelay(10, () -> {
			PackedDesign design = pack.currentDesign();
			Consumer<BlockEvent.EntityPlaceEvent> veto = event -> event.setCanceled(true);
			NeoForge.EVENT_BUS.addListener(veto);
			PackUnpacker.Result result;
			try {
				result = PackUnpacker.unpack(player, level(helper), pack.getBlockPos());
			} finally {
				NeoForge.EVENT_BUS.unregister(veto);
			}
			helper.assertTrue(result.status() == PackUnpacker.Status.PROTECTED, "A vetoed place stops it: " + result);
			helper.assertTrue(helper.getBlockState(standing(helper, pack))
				.is(CEPackBlocks.PACKED_ENGINE.get()), "The pack is still there");
			helper.assertTrue(helper.getBlockState(someCellOutsideTheCasing(pack.casing(), design))
				.isAir(), "No block was placed");
			helper.assertTrue(!holdsCasing(player), "No casing is handed back");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-unpack")
	public static void aCasingHoldingNothingHasNothingToSetDown(GameTestHelper helper) {
		helper.setBlock(PACK, CEPackBlocks.PACKED_ENGINE.getDefaultState());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		PackUnpacker.Result result = PackUnpacker.unpack(player, level(helper), helper.absolutePos(PACK));
		helper.assertTrue(result.status() == PackUnpacker.Status.EMPTY, "An empty casing is not unpacked: " + result);
		helper.assertTrue(helper.getBlockState(PACK)
			.is(CEPackBlocks.PACKED_ENGINE.get()), "It stays");
		helper.succeed();
	}
}
