package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.compat.bits.BitsChains;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What runs from block to block of a designer's build, and so takes more than one click: a belt from shaft to shaft, and a chain of
 * Create: Bits 'n' Bobs round its cogwheels, clicked in turn and closed on the first. In the world both keep what was clicked on the
 * item or on the client; here the build keeps it, so the screen can mark it and any other edit drops it.
 */
public final class DesignerLinks {

	/** Blocks clicked so far, in order, in the design level; empty when nothing is begun. */
	private final List<BlockPos> picked = new ArrayList<>();
	private @Nullable Item with;

	DesignerLinks() {
	}

	/** Whether {@code stack} is run from block to block, and may begin or go on at a block {@code state}. */
	public static boolean joins(ItemStack stack, BlockState state) {
		if (isBelt(stack))
			return ShaftBlock.isShaft(state);
		return BitsChains.isChain(stack) && BitsChains.takesChain(state);
	}

	static boolean isBelt(ItemStack stack) {
		return AllItems.BELT_CONNECTOR.isIn(stack);
	}

	/** The cells clicked so far, for the screen to mark. */
	List<BlockPos> cells() {
		return picked.stream()
			.map(DesignerGrid::cellOf)
			.toList();
	}

	void forget() {
		picked.clear();
		with = null;
	}

	/** The held stack used on a block it {@link #joins}. Returns whether anything may have changed. */
	boolean use(Player player, SchematicLevel design, BlockPos at, DesignerEditor.Hand hand) {
		ItemStack held = hand.get();
		// Another item, or a block gone since it was clicked: begun again
		if (with != held.getItem() || !picked.stream()
			.allMatch(pos -> joins(held, design.getBlockState(pos))))
			forget();
		if (picked.isEmpty()) {
			with = held.getItem();
			picked.add(at.immutable());
			return true;
		}
		// The last one clicked again takes it back
		if (at.equals(picked.get(picked.size() - 1))) {
			picked.remove(picked.size() - 1);
			return true;
		}
		return isBelt(held) ? belt(player, design, at, hand) : chain(player, design, at, hand);
	}

	private boolean belt(Player player, SchematicLevel design, BlockPos at, DesignerEditor.Hand hand) {
		BlockPos from = picked.get(0);
		if (!BeltConnectorItem.canConnect(design, from, at))
			return DesignerCommands.refuse(player, "designer.link.no_belt");
		BeltConnectorItem.createBelts(design, from, at);
		// Its segments find each other on their first tick in the world, and nothing here ticks
		BeltBlock.initBelt(design, from);
		pay(player, hand, 1);
		forget();
		return true;
	}

	private boolean chain(Player player, SchematicLevel design, BlockPos at, DesignerEditor.Hand hand) {
		boolean closes = at.equals(picked.get(0));
		List<BlockPos> cogs = new ArrayList<>(picked);
		if (!closes)
			cogs.add(at.immutable());
		try {
			BitsChains.Loop loop = BitsChains.loop(design, cogs, hand.get());
			if (loop == null)
				return DesignerCommands.refuse(player, "designer.link.no_chain");
			if (!closes) {
				picked.add(at.immutable());
				return true;
			}
			int cost = loop.cost();
			if (!player.isCreative() && has(hand) < cost)
				return DesignerCommands.refuse(player, "designer.link.short", cost, hand.get()
					.getHoverName());
			if (!loop.place(design, player.isCreative()))
				return DesignerCommands.refuse(player, "designer.link.no_chain");
			pay(player, hand, cost);
			forget();
			return true;
		} catch (BitsChains.Refused e) {
			// In the mod's own words
			player.displayClientMessage(e.why()
				.copy()
				.withStyle(ChatFormatting.RED), true);
			return false;
		}
	}

	/** How many of the held item the player can pay with. */
	private int has(DesignerEditor.Hand hand) {
		int count = hand.get()
			.getCount();
		for (ItemStack stack : hand.pockets())
			if (stack.is(with))
				count += stack.getCount();
		return count;
	}

	/** Takes {@code count} of the held item, from the hand first. */
	private void pay(Player player, DesignerEditor.Hand hand, int count) {
		if (player.isCreative())
			return;
		ItemStack held = hand.get()
			.copy();
		int left = count - Math.min(count, held.getCount());
		held.shrink(count - left);
		hand.set(held);
		for (ItemStack stack : hand.pockets())
			if (left > 0 && stack.is(with)) {
				int taken = Math.min(left, stack.getCount());
				stack.shrink(taken);
				left -= taken;
			}
	}

	/** Whether a chain runs round the block at {@code at}, which has to come off before the block is turned. */
	static boolean chained(SchematicLevel design, BlockPos at) {
		return BitsChains.hasChain(design, at);
	}

	/**
	 * Breaks a block off the build, and what runs over it with it: a belt goes whole, giving back its connector and leaving its
	 * shafts, and a chain gives back what it was made of. Everything that breaking it in the world would drop.
	 */
	static List<ItemStack> breakOff(ServerLevel world, SchematicLevel design, BlockPos at, BlockPos origin, Player player) {
		List<ItemStack> drops = new ArrayList<>();
		ItemStack chain = BitsChains.takeOff(design, at);
		if (!chain.isEmpty())
			drops.add(chain);
		List<BlockPos> belt = beltAt(design, at);
		// Asked before the first segment goes, since each finds the next by its neighbours
		List<BlockPos> pulleys = new ArrayList<>();
		for (BlockPos segment : belt)
			if (!segment.equals(at) && design.getBlockEntity(segment) instanceof BeltBlockEntity be && be.hasPulley())
				pulleys.add(segment);
		var axis = belt.isEmpty() ? null : ((BeltBlock) AllBlocks.BELT.get()).getRotationAxis(design.getBlockState(at));
		DesignerMultiblocks.leaving(design, at);
		drops.addAll(DesignerHands.breakOff(world, design, at, origin, player));
		for (BlockPos segment : belt)
			if (!segment.equals(at))
				design.setBlock(segment, pulleys.contains(segment) ? AllBlocks.SHAFT.getDefaultState()
					.setValue(ShaftBlock.AXIS, axis) : Blocks.AIR.defaultBlockState(), 3);
		return drops;
	}

	/** Every segment of the belt the block at {@code at} is part of; empty when it is none. */
	private static List<BlockPos> beltAt(SchematicLevel design, BlockPos at) {
		if (!AllBlocks.BELT.has(design.getBlockState(at)))
			return List.of();
		BlockPos start = at;
		for (int i = 0; i < DesignerGrid.WIDTH * 2; i++) {
			BlockPos before = BeltBlock.nextSegmentPosition(design.getBlockState(start), start, false);
			if (before == null || !AllBlocks.BELT.has(design.getBlockState(before)))
				break;
			start = before;
		}
		List<BlockPos> belt = new ArrayList<>(BeltBlock.getBeltChain(design, start));
		return belt.isEmpty() ? List.of(at) : belt;
	}
}
