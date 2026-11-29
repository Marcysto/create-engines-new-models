package com.createengines.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.FramedBlueprintBlockEntity;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.muffler.SootTrapBlockEntity;
import com.createengines.content.refinery.ColumnPortBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.engine.sim.Wear;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A block that is moved takes what is in it along, so it must drop none of it. Create's contraptions and Sable's moving
 * structures both copy a block to its new place and then clear the old one with the "moved" flag set: anything dropped there
 * is a second copy. Breaking the same block still drops it.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class MovedBlockDropGameTests {

	private static final BlockPos AT = new BlockPos(3, 2, 3);

	/** How the old block is cleared. */
	private enum Removal {
		BROKEN((level, pos) -> level.setBlock(pos, Blocks.AIR.defaultBlockState(),
			Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)),
		/** As Create's {@code Contraption.removeBlocksFromWorld} does: the block entity first, then these flags. */
		BY_A_CONTRAPTION((level, pos) -> {
			level.removeBlockEntity(pos);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SUPPRESS_DROPS
				| Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS);
		}),
		/** As Sable's {@code SubLevelAssemblyHelper.moveBlocks} does: the block entity still there. */
		BY_A_STRUCTURE((level, pos) -> level.getChunkAt(pos)
			.setBlockState(pos, Blocks.AIR.defaultBlockState(), true));

		private final BiConsumer<ServerLevel, BlockPos> clear;

		Removal(BiConsumer<ServerLevel, BlockPos> clear) {
			this.clear = clear;
		}
	}

	/** Every block of the mod, with every part, casing and count it can hold. */
	@GameTest(template = "empty")
	public static void noBlockDropsAnythingWhenItIsMoved(GameTestHelper helper) {
		Set<Block> dropWhenBroken = new HashSet<>();
		List<String> wrong = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!BuiltInRegistries.BLOCK.getKey(block)
				.getNamespace()
				.equals(CreateEngines.MOD_ID))
				continue;
			BlockState full = full(block.defaultBlockState());
			for (Removal removal : Removal.values()) {
				List<String> dropped = removed(helper, full, removal, pos -> {
				});
				if (dropped.isEmpty())
					continue;
				if (removal == Removal.BROKEN)
					dropWhenBroken.add(block);
				else
					wrong.add(BuiltInRegistries.BLOCK.getKey(block)
						.getPath() + " " + removal + " " + dropped);
			}
		}
		// Or nothing was fitted, and the rest of this proves nothing
		for (Block block : List.of(CEBlocks.CYLINDER.get(), CEBlocks.CYLINDER_HEAD.get(), CEBlocks.ROTOR_HOUSING.get(),
			CEBlocks.CRANKSHAFT.get()))
			helper.assertTrue(dropWhenBroken.contains(block), "Breaking a full " + block + " should drop what is in it");
		helper.assertTrue(wrong.isEmpty(), "Moved blocks dropped copies: " + wrong);
		helper.succeed();
	}

	/** What a block holds in its block entity, not its state: soot, a blueprint, a filter, a gasket, a catalyst. */
	@GameTest(template = "empty")
	public static void noContentsSpillWhenABlockIsMoved(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> wrong = new ArrayList<>();
		check(helper, wrong, "soot trap", CEBlocks.SOOT_TRAP.getDefaultState(),
			pos -> ((SootTrapBlockEntity) level.getBlockEntity(pos)).catchSoot(1_000_000));
		check(helper, wrong, "blueprint frame", CEBlocks.FRAMED_BLUEPRINT.getDefaultState(), pos -> {
			CompoundTag tag = new CompoundTag();
			tag.put("Plan", RecordedBlueprint.CODEC
				.encodeStart(NbtOps.INSTANCE, new RecordedBlueprint("CEBP2:x", "Held", 1))
				.getOrThrow());
			((FramedBlueprintBlockEntity) level.getBlockEntity(pos)).loadWithComponents(tag, level.registryAccess());
		});
		check(helper, wrong, "sump filter", CEBlocks.SUMP.getDefaultState(),
			pos -> ((SumpBlockEntity) level.getBlockEntity(pos)).setFiltered(true));
		check(helper, wrong, "head gasket", CEBlocks.CYLINDER_HEAD.getDefaultState(),
			pos -> ((CylinderHeadBlockEntity) level.getBlockEntity(pos)).fit(Wear.Gasket.values()[Wear.Gasket.values().length - 1]));
		check(helper, wrong, "column catalyst", CEBlocks.REBOILER.getDefaultState(),
			pos -> ((ColumnPortBlockEntity) level.getBlockEntity(pos)).insertCatalyst(new ItemStack(Items.COAL, 4)));
		helper.assertTrue(wrong.isEmpty(), "Contents spilled from moved blocks: " + wrong);
		helper.succeed();
	}

	private static void check(GameTestHelper helper, List<String> wrong, String what, BlockState state, Consumer<BlockPos> fill) {
		helper.assertTrue(!removed(helper, state, Removal.BROKEN, fill).isEmpty(), "Breaking should spill the " + what);
		// A contraption takes the block entity away first, so only a structure can reach the contents
		List<String> dropped = removed(helper, state, Removal.BY_A_STRUCTURE, fill);
		if (!dropped.isEmpty())
			wrong.add(what + " " + dropped);
	}

	private static BlockState full(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if (property instanceof BooleanProperty flag)
				state = state.setValue(flag, true);
			if (property instanceof IntegerProperty number)
				state = state.setValue(number, number.getPossibleValues()
					.stream()
					.mapToInt(Integer::intValue)
					.max()
					.orElseThrow());
		}
		return state;
	}

	/** Places the block, fills it, clears it that way, and says what was dropped (and takes it away). */
	private static List<String> removed(GameTestHelper helper, BlockState state, Removal removal, Consumer<BlockPos> fill) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(AT);
		AABB around = new AABB(pos).inflate(3);
		level.getEntitiesOfClass(ItemEntity.class, around)
			.forEach(Entity::discard);
		level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		fill.accept(pos);
		level.getEntitiesOfClass(ItemEntity.class, around)
			.forEach(Entity::discard);
		removal.clear.accept(level, pos);
		List<String> dropped = new ArrayList<>();
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, around)) {
			dropped.add(item.getItem()
				.toString());
			item.discard();
		}
		return dropped;
	}
}
