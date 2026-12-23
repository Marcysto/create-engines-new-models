package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.createengines.content.BuildPermission;
import com.createengines.registry.CELang;
import com.createengines.registry.CEPackBlocks;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Setting a packed engine down at full size (benchtop designer, docs/ROADMAP-3.0.md, stage 1): sneak and wrench the pack. The
 * design's box is laid out in the world with its lowest corner where the pack stands, every block with the final state and the
 * whole of the data it had as the pack ran (fuel, wear, paint, gears), and the empty casing is handed back.
 * <p>
 * It is all or nothing. The whole box has to be clear (air or replaceable, nobody standing in a solid block's place) and the
 * player has to be allowed to build in every cell, asked through the ordinary place event so claim mods are honoured; if not,
 * nothing changes and the first blocked cells are named. The pack's own cell counts as clear.
 */
public final class PackUnpacker {

	/** How an attempt ended. */
	public enum Status {
		UNPACKED,
		/** The pack holds no design: there is nothing to set down. */
		EMPTY,
		/** Part of the box is not loaded or is outside the world. */
		UNLOADED,
		/** Something is in the way: {@link Result#lines()} says where. */
		BLOCKED,
		/** The player may not build there: {@link Result#lines()} says where. */
		PROTECTED
	}

	/**
	 * @param status how it ended
	 * @param placed blocks set down
	 * @param lines  the first few cells that stopped it, as positions
	 */
	public record Result(Status status, int placed, List<Component> lines) {

		static Result of(Status status) {
			return new Result(status, 0, List.of());
		}
	}

	/** Most cells listed when the box is blocked. */
	public static final int MAX_LINES = 5;

	private PackUnpacker() {
	}

	/** The empty casing a pack leaves behind: a Packed Engine item holding no design. */
	public static ItemStack casing() {
		return new ItemStack(CEPackBlocks.PACKED_ENGINE.asItem());
	}

	/**
	 * Sets the pack at {@code at} down at full size for {@code player}. On success the pack is gone, its blocks stand in the
	 * world and the casing is in the player's inventory (or at their feet).
	 */
	public static Result unpack(Player player, ServerLevel level, BlockPos at) {
		if (!(level.getBlockEntity(at) instanceof PackedEngineBlockEntity pack))
			return Result.of(Status.EMPTY);
		PackedDesign design = pack.currentDesign();
		if (design == null)
			return Result.of(Status.EMPTY);

		List<Placement> placements = new ArrayList<>(design.entries()
			.size());
		for (PackedDesign.Entry entry : design.entries())
			placements.add(new Placement(at.offset(entry.offset()), entry));
		placements.sort(Comparator.comparingInt((Placement p) -> p.pos.getY()));

		for (Placement placement : placements)
			if (!level.isLoaded(placement.pos) || level.isOutsideBuildHeight(placement.pos) || !level.getWorldBorder()
				.isWithinBounds(placement.pos))
				return Result.of(Status.UNLOADED);

		List<Component> lines = new ArrayList<>();
		for (Placement placement : placements) {
			if (placement.pos.equals(at))
				continue;
			BlockState there = level.getBlockState(placement.pos);
			boolean taken = !(there.isAir() || there.canBeReplaced()) || isOccupied(player, level, placement);
			if (taken && lines.size() < MAX_LINES)
				lines.add(at(placement.pos));
		}
		if (!lines.isEmpty())
			return new Result(Status.BLOCKED, 0, lines);

		if (!level.mayInteract(player, at))
			lines.add(at(at));
		for (Placement placement : placements)
			if (!placement.pos.equals(at) && !BuildPermission.mayBuild(player, level, placement.pos) && lines.size() < MAX_LINES)
				lines.add(at(placement.pos));
		if (!lines.isEmpty())
			return new Result(Status.PROTECTED, 0, lines);

		// The pack goes first, without a drop: what it held is about to stand here instead
		level.removeBlock(at, false);
		// Final states as the design kept them (no neighbour re-derivation), then each block's data
		for (Placement placement : placements)
			level.setBlock(placement.pos, placement.entry.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		for (Placement placement : placements) {
			CompoundTag data = placement.entry.data();
			BlockEntity entity = level.getBlockEntity(placement.pos);
			if (entity == null || data == null)
				continue;
			entity.loadWithComponents(scrubbed(data), level.registryAccess());
			entity.setChanged();
			level.sendBlockUpdated(placement.pos, placement.entry.state(), placement.entry.state(), Block.UPDATE_ALL);
		}
		for (Placement placement : placements)
			level.blockUpdated(placement.pos, placement.entry.state()
				.getBlock());

		ItemStack casing = casing();
		if (!player.getInventory()
			.add(casing))
			player.drop(casing, false);
		level.playSound(null, at, SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.BLOCKS, 0.8f, 1.2f);
		return new Result(Status.UNPACKED, placements.size(), List.of());
	}

	/**
	 * A block entity's saved data without what a network in another level wrote: the speed it turned at and its source and network.
	 * Create works those out again in the world, so nothing stale is carried across.
	 */
	static CompoundTag scrubbed(CompoundTag data) {
		CompoundTag copy = data.copy();
		copy.remove("Speed");
		copy.remove("Source");
		copy.remove("Network");
		return copy;
	}

	private record Placement(BlockPos pos, PackedDesign.Entry entry) {
	}

	/** Whether a mob, another player or a vehicle stands where a solid block of the engine would go. The unpacker is not counted. */
	private static boolean isOccupied(Player player, ServerLevel level, Placement placement) {
		VoxelShape shape = placement.entry.state()
			.getCollisionShape(level, placement.pos);
		return !shape.isEmpty() && !level.isUnobstructed(player, shape.move(placement.pos.getX(), placement.pos.getY(),
			placement.pos.getZ()));
	}

	private static Component at(BlockPos pos) {
		return Component.literal(pos.toShortString());
	}

	/** Tells the player how it went. */
	public static void report(Player player, Result result) {
		switch (result.status()) {
			case UNPACKED -> tell(player, CELang.translate("pack.unpacked", result.placed())
				.component(), ChatFormatting.GREEN, true);
			case EMPTY -> tell(player, CELang.translate("pack.unpack.empty")
				.component(), ChatFormatting.RED, true);
			case UNLOADED -> tell(player, CELang.translate("pack.unpack.unloaded")
				.component(), ChatFormatting.RED, true);
			case BLOCKED -> {
				tell(player, CELang.translate("pack.unpack.blocked")
					.component(), ChatFormatting.RED, true);
				list(player, result);
			}
			case PROTECTED -> {
				tell(player, CELang.translate("blueprint.build.protected")
					.component(), ChatFormatting.RED, true);
				list(player, result);
			}
		}
	}

	private static void list(Player player, Result result) {
		for (Component line : result.lines())
			tell(player, Component.literal("  ")
				.append(line), ChatFormatting.GRAY, false);
	}

	private static void tell(Player player, Component message, ChatFormatting colour, boolean overlay) {
		player.displayClientMessage(message.copy()
			.withStyle(colour), overlay);
	}
}
