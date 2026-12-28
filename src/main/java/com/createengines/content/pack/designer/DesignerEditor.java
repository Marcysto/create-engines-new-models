package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.createengines.compat.bits.BitsChains;
import com.createengines.content.airflow.AirflowPort;
import com.createengines.content.tool.TimingToolItem;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One edit of a designer's build (benchtop designer, docs/ROADMAP-3.0.md, stage 2), on the server: the held stack used on a block or
 * placed as one, a part or a whole block taken out, a block turned. Parts move as they do in the world: a block is paid for by
 * the stack that placed it, and taking it out hands back what breaking it would, so nothing is made, lost or mended here.
 */
public final class DesignerEditor {

	private static final Logger LOGGER = LogUtils.getLogger();

	public enum Op {
		/** The held stack used on the aimed block, or placed against it. */
		USE,
		/** The aimed block taken out, parts and all. */
		TAKE_BLOCK,
		/** The last part fitted in the aimed block taken out, as a sneaking empty hand does. */
		TAKE_PART,
		/** The aimed block turned, as a wrench does. */
		TURN
	}

	/**
	 * What the player points at.
	 *
	 * @param cell   the block, or the empty cell of the floor
	 * @param face   the face pointed at
	 * @param within where on the block, each from 0 to 1
	 * @param yaw    the way the editor's camera looks, as a player's yaw
	 * @param pitch  and its pitch
	 */
	public record Aim(BlockPos cell, Direction face, Vec3 within, float yaw, float pitch) {
	}

	/** The stack in the player's hand on the designer: what the menu carries. */
	public interface Hand {
		ItemStack get();

		void set(ItemStack stack);

		/** What else pays for something that takes more than the hand holds: the stash and the player's own pockets. */
		default List<ItemStack> pockets() {
			return List.of();
		}
	}

	private DesignerEditor() {
	}

	/**
	 * Makes one edit. What comes out of the build goes to {@code back} (a creative player gets nothing back, as in the world).
	 *
	 * @param origin the designer's own place in the world
	 * @return whether anything may have changed
	 */
	public static boolean apply(Player player, ServerLevel world, BlockPos origin, DesignerBuild build, Op op, Aim aim, Hand hand,
		Consumer<ItemStack> back) {
		return apply(player, world, origin, build, op, aim, 0, hand, back);
	}

	/**
	 * As above, for a block turned before it is put down.
	 *
	 * @param turns for {@link Op#USE}: how many ways on from its own choice the placed block points; with a tool, anything but 0
	 *              uses it as a sneaking player does
	 */
	public static boolean apply(Player player, ServerLevel world, BlockPos origin, DesignerBuild build, Op op, Aim aim, int turns, Hand hand,
		Consumer<ItemStack> back) {
		return apply(player, world, origin, build, op, aim, turns, null, hand, back);
	}

	/** As above, for a block of a row, which stands the way {@code like} does: see {@link DesignerPlacing#of}. */
	static boolean apply(Player player, ServerLevel world, BlockPos origin, DesignerBuild build, Op op, Aim aim, int turns,
		@Nullable BlockState like, Hand hand, Consumer<ItemStack> back) {
		if (!DesignerGrid.holds(aim.cell()))
			return false;
		SchematicLevel design = build.level();
		BlockPos at = DesignerGrid.at(aim.cell());
		BlockState state = design.getBlockState(at);
		// The floor under the lowest block reads as dirt in a design level; only what stands here may be edited
		boolean stands = build.blocks()
			.contains(at);
		BlockHitResult hit = DesignerPlacing.hit(aim);
		try {
			boolean changed = switch (op) {
				case USE -> use(player, build, stands ? state : null, hit, aim, turns, like, hand, back);
				case TAKE_BLOCK -> stands && takeOut(player, world, origin, design, at, back);
				case TAKE_PART -> stands && takePart(player, design, state, hit, back);
				case TURN -> stands && turn(player, design, state, hit, back);
			};
			if (changed)
				settle(player, world, origin, build, back);
			return changed;
		} catch (RuntimeException e) {
			// A block of another mod that cannot work outside the world must not take the server with it
			LOGGER.warn("The benchtop designer could not {} {} at {}", op, state, aim.cell(), e);
			return true;
		}
	}

	private static boolean use(Player player, DesignerBuild build, BlockState there, BlockHitResult hit, Aim aim, int turns,
		@Nullable BlockState like, Hand hand, Consumer<ItemStack> back) {
		SchematicLevel design = build.level();
		if (hand.get()
			.isEmpty())
			return false;
		if (there != null && isWrench(hand.get()))
			return turn(player, design, there, hit, back);
		if (there != null && hand.get()
			.getItem() instanceof TimingToolItem)
			return withStack(player, hand, () -> useTool(player, design, hit, turns != 0));
		if (there != null && DesignerLinks.joins(hand.get(), there))
			return build.links()
				.use(player, design, hit.getBlockPos(), hand);
		if (there != null && withStack(player, hand, () -> DesignerHands.use(player, design, there, hit)))
			return true;
		ItemStack held = hand.get()
			.copy();
		DesignerPlacing placing = DesignerPlacing.of(design, player, held, aim, turns, like);
		if (placing == null || !placing.fits() || !(held.getItem() instanceof BlockItem item))
			return false;
		BlockState replaced = design.getBlockState(placing.target());
		design.setBlock(placing.target(), placing.state(), 3);
		// Paid for as soon as it stands: what follows runs other mods' code, and one that throws must not leave the block for nothing
		if (!player.isCreative())
			hand.set(held.copyWithCount(held.getCount() - 1));
		joinPipes(design, placing.target(), replaced);
		DesignerHands.placed(player, design, placing.target(), item, held);
		sound(player, design, placing.target(), placing.state(), true);
		return true;
	}

	/** Whether a stack turns a block it is used on, as Create's wrench does. */
	public static boolean isWrench(ItemStack stack) {
		return AllItems.WRENCH.isIn(stack);
	}

	/** A tool that works on the block it is used on, not through the block: the Timing Tool. */
	private static boolean useTool(Player player, SchematicLevel design, BlockHitResult hit, boolean sneaking) {
		ItemStack tool = player.getMainHandItem();
		boolean stood = player.isShiftKeyDown();
		player.setShiftKeyDown(sneaking);
		try {
			return tool.getItem()
				.useOn(new UseOnContext(design, player, InteractionHand.MAIN_HAND, tool, hit) {
				})
				.consumesAction();
		} finally {
			player.setShiftKeyDown(stood);
		}
	}

	/** Runs a use with the designer's stack in the player's own hand, then puts their own back; what is left goes back to the designer. */
	private static boolean withStack(Player player, Hand hand, BooleanSupplier use) {
		ItemStack own = player.getItemInHand(InteractionHand.MAIN_HAND);
		player.setItemInHand(InteractionHand.MAIN_HAND, hand.get()
			.copy());
		try {
			return use.getAsBoolean();
		} finally {
			hand.set(player.getItemInHand(InteractionHand.MAIN_HAND));
			player.setItemInHand(InteractionHand.MAIN_HAND, own);
		}
	}

	private static boolean takeOut(Player player, ServerLevel world, BlockPos origin, SchematicLevel design, BlockPos at,
		Consumer<ItemStack> back) {
		BlockState state = design.getBlockState(at);
		List<ItemStack> drops = DesignerLinks.breakOff(world, design, at, origin, player);
		sound(player, design, at, state, false);
		if (!player.isCreative())
			drops.forEach(back);
		return true;
	}

	/** The sound a block makes as it is set down or comes off, which the world plays for a player and a design level has to be asked for. */
	static void sound(Player player, SchematicLevel design, BlockPos at, BlockState state, boolean placed) {
		SoundType type = state.getSoundType(design, at, player);
		design.playSound(null, at, placed ? type.getPlaceSound() : type.getBreakSound(), SoundSource.BLOCKS, (type.getVolume() + 1) / 2,
			type.getPitch() * 0.8f);
	}

	private static boolean takePart(Player player, SchematicLevel design, BlockState state, BlockHitResult hit,
		Consumer<ItemStack> back) {
		ItemStack own = player.getItemInHand(InteractionHand.MAIN_HAND);
		boolean sneaking = player.isShiftKeyDown();
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(true);
		List<ItemStack> handed = new ArrayList<>();
		boolean taken;
		try {
			taken = DesignerHands.useEmpty(player, design, state, hit);
		} finally {
			// The part goes to the player's inventory, and may land in the hand that was emptied for this
			ItemStack landed = player.getItemInHand(InteractionHand.MAIN_HAND);
			if (!landed.isEmpty())
				handed.add(landed);
			player.setItemInHand(InteractionHand.MAIN_HAND, own);
			player.setShiftKeyDown(sneaking);
		}
		handed.forEach(back);
		return taken;
	}

	private static boolean turn(Player player, SchematicLevel design, BlockState state, BlockHitResult hit, Consumer<ItemStack> back) {
		if (DesignerLinks.chained(design, hit.getBlockPos())) {
			// Turned under its chain, a cogwheel would leave it hanging: the chain comes off first, and the next turn turns it
			ItemStack chain = BitsChains.takeOff(design, hit.getBlockPos());
			if (!player.isCreative() && !chain.isEmpty())
				back.accept(chain);
			return true;
		}
		if (state.getBlock() instanceof IWrenchable wrenchable) {
			wrenchable.onWrenched(state, new UseOnContext(design, player, InteractionHand.MAIN_HAND, player.getMainHandItem(), hit) {
			});
			joinPipes(design, hit.getBlockPos(), state);
			return true;
		}
		BlockState turned = state.rotate(Rotation.CLOCKWISE_90);
		if (turned == state || !turned.canSurvive(design, hit.getBlockPos()))
			return false;
		design.setBlock(hit.getBlockPos(), turned, 3);
		joinPipes(design, hit.getBlockPos(), state);
		return true;
	}

	/**
	 * A design level calls no {@code onPlace}, and that is where a pipe or port set down or turned opens the pipes already beside
	 * it, so it is called here. Only for airflow ports: another mod's block may reach for the world in its own.
	 *
	 * @param before what stood at {@code at} until now
	 */
	private static void joinPipes(SchematicLevel design, BlockPos at, BlockState before) {
		BlockState now = design.getBlockState(at);
		if (now != before && now.getBlock() instanceof AirflowPort)
			now.onPlace(design, at, before, false);
	}

	/**
	 * A design level runs no neighbour updates, so after an edit every block is told of its neighbours here: pipes and chains
	 * join, and a block that has lost what held it up comes off and is handed back.
	 */
	private static void settle(Player player, ServerLevel world, BlockPos origin, DesignerBuild build, Consumer<ItemStack> back) {
		SchematicLevel design = build.level();
		for (BlockPos at : build.blocks()) {
			BlockState state = design.getBlockState(at);
			if (state.isAir())
				continue;
			BlockState settled = Block.updateFromNeighbourShapes(state, design, at);
			if (settled == state)
				continue;
			if (settled.isAir())
				takeOut(player, world, origin, design, at, back);
			else
				design.setBlock(at, settled, 3);
		}
		DesignerMultiblocks.join(design, build.blocks());
	}
}
