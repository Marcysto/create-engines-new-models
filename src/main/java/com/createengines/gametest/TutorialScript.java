package com.createengines.gametest;

import com.createengines.registry.CECasingBlocks;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

/**
 * Plays the steps of {@link TutorialSteps} with a real player: the item goes in their hand, they stand where the step says
 * and look at its aim, and the game's own right click does the rest. The tutorial video ({@code client/ShowcaseRunTutorial})
 * and the GameTest that proves the tutorial still works play the same steps on the same ticks through here, so what the
 * video shows is what the mod does. Who makes each click is theirs ({@link Hands}): the video clicks from the player's own
 * game, which is what makes the sounds, swings and particles a player gets; the GameTest, with no client, clicks on the
 * server.
 */
public final class TutorialScript {

	private TutorialScript() {
	}

	/** Ticks into a step at which its click or break happens: long enough to see what is about to be done. */
	public static final int ACT_AT = 20;
	/** Ticks at the start and end of a cranking step in which the crank is left alone. */
	public static final int CRANK_LEAD = 30;
	public static final int CRANK_TAIL = 20;
	/** Ticks between the clicks of a held right click, on a hand crank or with a bucket: the game's own rate. */
	public static final int CRANK_EVERY = 4;
	/** Buckets that fill the tutorial's one Fluid Tank. */
	public static final int TANK_BUCKETS = 8;
	/**
	 * Ticks the video takes to move the eyes to a step. A step in which nothing is done at once (a look or a crank, often a
	 * long way off) gets a slower move than a placed block; either is over before the step's first click.
	 */
	public static final int QUICK_MOVE = 16;
	public static final int SLOW_MOVE = 28;

	/** How a step's clicks reach the world. */
	public interface Hands {
		/** One right click with what is held. A held hand crank is one of these every {@link #CRANK_EVERY} ticks. */
		void use(Step step, BlockPos at, BlockHitResult hit);

		/** The block is broken. */
		void breakBlock(Step step, BlockPos at);
	}

	/** Clicks made on the server for a player with no client, as the GameTest plays the steps. */
	public static Hands serverHands(ServerLevel level, ServerPlayer player, BlockPos origin) {
		return new Hands() {
			@Override
			public void use(Step step, BlockPos at, BlockHitResult hit) {
				if (step.kind() == Kind.CRANK || step.kind() == Kind.CRANK_BACK) {
					// The crank's own block does exactly this when clicked
					if (level.getBlockEntity(at) instanceof HandCrankBlockEntity crank)
						crank.turn(step.kind() == Kind.CRANK_BACK);
					return;
				}
				ready(player, origin, step);
				ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
				player.gameMode.useItemOn(player, level, held, InteractionHand.MAIN_HAND, hit);
			}

			@Override
			public void breakBlock(Step step, BlockPos at) {
				level.destroyBlock(at, false, player);
			}
		};
	}

	public enum Kind {
		/** Right click: a block placed, a part fitted, a fluid poured, a tool used. */
		USE,
		/** The same with sneak held, which places a pump facing the way the player looks. */
		SNEAK_USE,
		/** The block is broken. */
		BREAK,
		/** A hand crank held down for most of the step. */
		CRANK,
		/** The same with sneak held, which turns the crank the other way. */
		CRANK_BACK,
		/** Right click held with a bucket, until the {@link #TANK_BUCKETS} it takes to fill a tank have gone in. */
		POUR,
		/** Nothing is touched: the player looks. */
		LOOK
	}

	/** Returns null when the world is as the step should have left it, otherwise what is wrong. */
	@FunctionalInterface
	public interface Check {
		String check(ServerLevel level, BlockPos origin);
	}

	public record Step(String name, Kind kind, java.util.function.Supplier<ItemStack> item, BlockPos pos, Direction face,
		Vec3 aim, Vec3 eye, double seconds, boolean goggles, Check check) {

		/** The same step held for longer, so that its words can be read (TutorialCaptionsTest measures them). */
		public Step lasting(double longer) {
			return new Step(name, kind, item, pos, face, aim, eye, longer, goggles, check);
		}

		public int ticks() {
			return (int) Math.round(seconds * 20);
		}
	}

	/** How long the video's eyes take to get to {@code step}, in ticks. */
	public static int moveTicks(Step step) {
		return switch (step.kind()) {
			case LOOK, CRANK, CRANK_BACK -> SLOW_MOVE;
			default -> QUICK_MOVE;
		};
	}

	/** The tick of {@code step} at which something is first done, or its length if nothing is. */
	public static int firstActionTick(Step step) {
		return switch (step.kind()) {
			case LOOK -> step.ticks();
			case CRANK, CRANK_BACK -> CRANK_LEAD;
			default -> ACT_AT;
		};
	}

	/** What stands on the pad before the first step: the leg the crankshaft is started on. */
	public static void prepare(ServerLevel level, BlockPos origin) {
		for (int y = 0; y <= TutorialSteps.STAND.getY(); y++)
			level.setBlock(origin.offset(TutorialSteps.STAND.getX(), y, TutorialSteps.STAND.getZ()),
				CECasingBlocks.ENGINE_CASING.getDefaultState(), Block.UPDATE_ALL);
	}

	/** The player's yaw and pitch from the step's eye to its aim. */
	public static float[] look(Vec3 eye, Vec3 aim) {
		Vec3 to = aim.subtract(eye);
		float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
		float pitch = (float) -(Mth.atan2(to.y, Math.hypot(to.x, to.z)) * Mth.RAD_TO_DEG);
		return new float[] { yaw, pitch };
	}

	/** Stands the player where the step looks from, with its item in their main hand. */
	public static void ready(ServerPlayer player, BlockPos origin, Step step) {
		Vec3 eye = step.eye()
			.add(Vec3.atLowerCornerOf(origin));
		float[] look = look(step.eye(), step.aim());
		player.setShiftKeyDown(step.kind() == Kind.SNEAK_USE || step.kind() == Kind.CRANK_BACK);
		player.moveTo(eye.x, eye.y - player.getEyeHeight(), eye.z, look[0], look[1]);
		player.setYHeadRot(look[0]);
		player.setItemInHand(InteractionHand.MAIN_HAND, step.item()
			.get());
	}

	/** Plays tick {@code tick} (0 to {@code step.ticks() - 1}) of a step: its click or break, if it falls on this tick. */
	public static void tick(ServerPlayer player, BlockPos origin, Step step, int tick, Hands hands) {
		if (tick == 0)
			ready(player, origin, step);
		BlockPos at = origin.offset(step.pos());
		BlockHitResult hit = new BlockHitResult(step.aim()
			.add(Vec3.atLowerCornerOf(origin)), step.face(), at, false);
		switch (step.kind()) {
			case USE:
			case SNEAK_USE:
				if (tick == ACT_AT)
					hands.use(step, at, hit);
				return;
			case POUR:
				if (tick >= ACT_AT && tick < ACT_AT + TANK_BUCKETS * CRANK_EVERY && (tick - ACT_AT) % CRANK_EVERY == 0)
					hands.use(step, at, hit);
				return;
			case BREAK:
				if (tick == ACT_AT)
					hands.breakBlock(step, at);
				return;
			case CRANK:
			case CRANK_BACK:
				if (tick >= CRANK_LEAD && tick < step.ticks() - CRANK_TAIL && (tick - CRANK_LEAD) % CRANK_EVERY == 0)
					hands.use(step, at, hit);
				return;
			default:
		}
	}
}
