package com.createengines.gametest;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.BenchtopDesigner;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackUnpacker;
import com.createengines.content.pack.PackView;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEPackBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): a packed engine bigger than one block. Its item puts down the whole casing
 * or nothing, any cell is the pack to a pipe, the wrench and a pickaxe, and breaking any cell drops one item with the design.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackCasingGameTests {

	/** The block the pack's item is used on; its casing stands above, reaching south and east. */
	private static final BlockPos FLOOR = new BlockPos(4, 1, 4);

	private static ItemStack item(GameTestHelper helper, PackSize size) {
		PackedDesign design = PackedEngineGameTests.design(helper);
		for (int x = 0; x <= 8; x++)
			for (int y = 0; y <= 7; y++)
				for (int z = 0; z <= 6; z++)
					helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
		return BenchtopDesigner.packedItem(design, size, PackedEngine.casing(helper.getLevel(), design, size));
	}

	/** Uses the item on the top of {@link #FLOOR} with a player looking south. */
	private static InteractionResult put(GameTestHelper helper, Player player, ItemStack stack) {
		helper.setBlock(FLOOR, Blocks.STONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos floor = helper.absolutePos(FLOOR);
		return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(floor)
				.add(0, 0.5, 0), Direction.UP, floor, false)));
	}

	private static PackedEngineBlockEntity placed(GameTestHelper helper, PackSize size) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		InteractionResult result = put(helper, player, item(helper, size));
		helper.assertTrue(result.consumesAction(), "The pack is put down: " + result);
		for (int x = 0; x <= 6; x++)
			for (int y = 0; y <= 6; y++)
				for (int z = 0; z <= 6; z++)
					if (helper.getLevel()
						.getBlockEntity(helper.absolutePos(FLOOR.above()
							.offset(x, y, z))) instanceof PackedEngineBlockEntity pack)
						return pack;
		throw new AssertionError("No pack was placed");
	}

	private static BlockPos aPart(GameTestHelper helper, PackedEngineBlockEntity pack) {
		for (BlockPos pos : pack.casing()
			.positions(pack.getBlockPos()))
			if (!pos.equals(pack.getBlockPos()))
				return pos.subtract(helper.absolutePos(BlockPos.ZERO));
		throw new AssertionError("The casing is one block");
	}

	private static int drops(GameTestHelper helper) {
		List<ItemEntity> items = helper.getLevel()
			.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(FLOOR)).inflate(8),
				entity -> entity.getItem()
					.has(CEComponents.PACKED_DESIGN.get()));
		items.forEach(ItemEntity::discard);
		return items.size();
	}

	private static void assertGone(GameTestHelper helper, List<BlockPos> cells) {
		for (BlockPos cell : cells)
			helper.assertTrue(helper.getLevel()
				.getBlockState(cell)
				.isAir(), "Nothing is left at " + cell + ": " + helper.getLevel()
					.getBlockState(cell));
	}

	@GameTest(template = "empty_large", batch = "pack-casing")
	public static void theItemPutsDownTheWholeCasing(GameTestHelper helper) {
		PackedEngineBlockEntity pack = placed(helper, PackSize.HALF);
		PackCasing casing = pack.casing();
		helper.assertTrue(casing != null && casing.volume() > 1, "At 1/2 the test engine takes more than one block: " + casing);
		helper.assertTrue(casing.corner(pack.getBlockPos())
			.equals(helper.absolutePos(FLOOR.above())), "Its casing stands on the clicked block: " + casing);
		for (BlockPos pos : casing.positions(pack.getBlockPos()))
			helper.assertTrue(pos.equals(pack.getBlockPos()) || pack.isPart(pos), "Every other cell is a part of it: " + pos);
		helper.assertTrue(casing.face() == null || pack.getBlockState()
			.getValue(com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING) == casing.face(),
			"The pack faces where the design's shaft leaves");
		helper.succeed();
	}

	/** The outline is the design's own shapes at its size, to the pixel: the two have the same bounds. */
	@GameTest(template = "empty_large", batch = "pack-casing")
	public static void theOutlineIsTheDesignAtItsSize(GameTestHelper helper) {
		PackedEngineBlockEntity pack = placed(helper, PackSize.HALF);
		BlockPos corner = pack.casing()
			.corner(pack.getBlockPos());
		AABB all = null;
		for (BlockPos pos : pack.casing()
			.positions(pack.getBlockPos()))
			for (AABB part : helper.getLevel()
				.getBlockState(pos)
				.getShape(helper.getLevel(), pos)
				.toAabbs())
				all = union(all, part.move(pos.getX() - corner.getX(), pos.getY() - corner.getY(), pos.getZ() - corner.getZ()));

		var full = pack.design()
			.build(helper.getLevel(), PackedEngine.CORNER);
		AABB whole = null;
		for (PackedDesign.Entry entry : pack.design()
			.entries()) {
			BlockPos at = PackedEngine.CORNER.offset(entry.offset());
			for (AABB part : full.getBlockState(at)
				.getShape(full, at)
				.toAabbs())
				whole = union(whole, part.move(entry.offset()));
		}
		helper.assertTrue(all != null && whole != null, "Both have a shape");
		AABB wanted = new AABB(Math.floor(whole.minX * 8) / 16, Math.floor(whole.minY * 8) / 16, Math.floor(whole.minZ * 8) / 16,
			Math.ceil(whole.maxX * 8) / 16, Math.ceil(whole.maxY * 8) / 16, Math.ceil(whole.maxZ * 8) / 16);
		helper.assertTrue(all.equals(wanted), "The outline spans " + all + ", the design at 1/2 spans " + wanted);
		helper.succeed();
	}

	private static AABB union(AABB all, AABB part) {
		return all == null ? part : all.minmax(part);
	}

	/** What a client is sent is enough to make the same outline, and the figures alone do not carry it again. */
	@GameTest(template = "empty_large", batch = "pack-casing", timeoutTicks = 400)
	public static void aClientIsSentTheLookOnce(GameTestHelper helper) {
		PackedEngineBlockEntity pack = placed(helper, PackSize.HALF);
		helper.runAfterDelay(20, () -> {
			var registries = helper.getLevel()
				.registryAccess();
			var chunk = pack.getUpdateTag(registries);
			helper.assertTrue(chunk.contains("Look") && !chunk.contains("Design"), "A chunk carries how it looks, not the design");
			pack.getUpdatePacket();
			helper.assertTrue(!pack.getUpdatePacket()
				.getTag()
				.contains("Look"), "A later update carries the figures only");
			helper.succeed();
		});
	}

	/** What the miniature is drawn from: the moving parts know their crank, and the drive line its ratios, from what was sent. */
	@GameTest(template = "empty_large", batch = "pack-casing", timeoutTicks = 400)
	public static void theLookAClientGetsKnowsHowItsPartsMove(GameTestHelper helper) {
		PackedEngineBlockEntity pack = placed(helper, PackSize.HALF);
		PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		helper.runAfterDelay(30, () -> {
			var registries = helper.getLevel()
				.registryAccess();
			var tag = pack.getUpdateTag(registries);
			PackView view = new PackView(PackedDesign.load(tag.getCompound("Look"), registries), helper.getLevel());
			int cylinders = 0;
			for (var entity : view.level()
				.getBlockEntities())
				if (entity instanceof CylinderBlockEntity cylinder) {
					helper.assertTrue(cylinder.crankThrow() != null, "A piston finds its crank in the look");
					cylinders++;
				}
			helper.assertTrue(cylinders > 0, "The look holds the engine's cylinders");
			helper.assertTrue(view.ratios()
				.values()
				.stream()
				.anyMatch(ratio -> Math.abs(ratio) == 0.5f), "The camshaft turns at half the crank's speed: " + view.ratios());
			helper.assertTrue(Math.abs(tag.getFloat("Turning")) > 0, "The client is told how fast the crank turns");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-casing")
	public static void aCasingWithNoRoomPlacesNothing(GameTestHelper helper) {
		ItemStack stack = item(helper, PackSize.HALF);
		BlockPos stone = FLOOR.above()
			.offset(1, 0, 1);
		helper.setBlock(stone, Blocks.STONE);
		InteractionResult result = put(helper, helper.makeMockPlayer(GameType.SURVIVAL), stack);
		helper.assertTrue(!result.consumesAction(), "The pack is refused: " + result);
		helper.assertTrue(stack.getCount() == 1, "The item is kept");
		for (int x = 0; x <= 3; x++)
			for (int z = 0; z <= 3; z++) {
				BlockPos at = FLOOR.above()
					.offset(x, 0, z);
				helper.assertTrue(at.equals(stone) || helper.getBlockState(at)
					.isAir(), "Nothing is placed at " + at);
			}
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "pack-casing")
	public static void breakingAPartBreaksThePackAndDropsItOnce(GameTestHelper helper) {
		PackedEngineBlockEntity pack = placed(helper, PackSize.HALF);
		List<BlockPos> cells = pack.casing()
			.positions(pack.getBlockPos());
		drops(helper);
		helper.getLevel()
			.destroyBlock(helper.absolutePos(aPart(helper, pack)), true);
		assertGone(helper, cells);
		int dropped = drops(helper);
		helper.assertTrue(dropped == 1, "One item with the design drops, not " + dropped);
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "pack-casing")
	public static void breakingThePackTakesItsCasingWithIt(GameTestHelper helper) {
		PackedEngineBlockEntity pack = placed(helper, PackSize.HALF);
		List<BlockPos> cells = pack.casing()
			.positions(pack.getBlockPos());
		drops(helper);
		helper.getLevel()
			.destroyBlock(pack.getBlockPos(), true);
		assertGone(helper, cells);
		int dropped = drops(helper);
		helper.assertTrue(dropped == 1, "One item with the design drops, not " + dropped);
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "pack-casing", timeoutTicks = 600)
	public static void aPipeOnAPartFillsTheEngine(GameTestHelper helper) {
		PackedEngineBlockEntity pack = placed(helper, PackSize.HALF);
		BlockPos part = helper.absolutePos(aPart(helper, pack));
		helper.runAfterDelay(20, () -> {
			CylinderHeadBlockEntity head = null;
			for (var entity : pack.engine()
				.level()
				.getBlockEntities())
				if (entity instanceof CylinderHeadBlockEntity found)
					head = found;
			FluidStack fuel = head.tank()
				.getFluid()
				.copy();
			head.tank()
				.drain(head.tank()
					.getFluidAmount(), FluidAction.EXECUTE);
			// A design from the world has no fuel pipe, so every face is an inlet; an empty tank still knows its fuel from before
			IFluidHandler port = helper.getLevel()
				.getCapability(Capabilities.FluidHandler.BLOCK, part, Direction.UP);
			helper.assertTrue(port != null && port.fill(new FluidStack(fuel.getFluid(), 50), FluidAction.EXECUTE) == 50,
				"A part takes fuel for the pack");
			helper.assertTrue(head.tank()
				.getFluidAmount() == 50, "It reaches the head");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-casing", timeoutTicks = 400)
	public static void sneakWrenchingAPartSetsTheEngineDown(GameTestHelper helper) {
		PackedEngineBlockEntity pack = placed(helper, PackSize.HALF);
		BlockPos part = aPart(helper, pack);
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		helper.runAfterDelay(10, () -> {
			BlockPos at = helper.absolutePos(part);
			var state = helper.getBlockState(part);
			((com.simibubi.create.content.equipment.wrench.IWrenchable) state.getBlock()).onSneakWrenched(state,
				new UseOnContext(player, InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
			for (int x = 0; x <= 8; x++)
				for (int y = 0; y <= 6; y++)
					for (int z = 0; z <= 6; z++) {
						var there = helper.getBlockState(FLOOR.above()
							.offset(x, y, z));
						helper.assertTrue(!there.is(CEPackBlocks.PACKED_ENGINE.get()) && !there.is(CEPackBlocks.PACKED_PART.get()),
							"The pack and its casing are gone");
					}
			helper.assertTrue(player.getInventory()
				.contains(PackUnpacker.casing(PackSize.HALF)), "The empty casing is handed back");
			helper.succeed();
		});
	}
}
