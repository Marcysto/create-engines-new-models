package com.createengines.engine;

import com.createengines.mixin.KineticFlickerAccess;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

/**
 * Create's flicker count, shared by everything of ours that stops and starts a network. Create adds 5 to a block's score
 * each time it stops or starts and takes 1 off a tick; a block whose score passes {@link #LIMIT} is broken. A new engine
 * speed, or a transmission's shift, stops and starts every block past it: 10 each.
 * <p>
 * An engine revving sends a speed at most every 10 ticks, which only just drains, so a line with anything else stopping
 * it (a shift, a second box in a row, a second engine) used to climb until something in it broke. A change that can wait
 * now waits while any block of the network is above {@link #BUSY}, and the count drains in the meantime. Starting and
 * stopping never wait.
 */
public final class FlickerBudget {

	/** Create breaks a block whose score passes this ({@code RotationPropagator.MAX_FLICKER_SCORE}). */
	public static final int LIMIT = 128;
	/**
	 * Above this a change that can wait does. Room for three more restarts on top of it in the same tick (an engine, a
	 * shift and one more source) before {@link #LIMIT}.
	 */
	public static final int BUSY = 90;

	private FlickerBudget() {
	}

	/**
	 * A speed change of ours while the engine runs is not a real stop and start: Create takes the network off and puts it
	 * back to carry it, which is what costs every block 10, and each block is turning again at once. So what that added is
	 * handed back. At most {@link #RESTART} a block: a conflict that swings a block more than that (a hand crank fighting
	 * the engine) stays counted, and so does everything else that stopped the line.
	 */
	public static final int RESTART = 10;

	/** The scores of a network before a change of ours, to hand back what the change added. */
	public static final class Restart {

		private final KineticBlockEntity[] blocks;
		private final int[] before;

		private Restart(KineticBlockEntity[] blocks) {
			this.blocks = blocks;
			before = new int[blocks.length];
			for (int i = 0; i < blocks.length; i++)
				before[i] = blocks[i].getFlickerScore();
		}

		/** Call once the change is done. */
		public void refund() {
			for (int i = 0; i < blocks.length; i++) {
				KineticBlockEntity block = blocks[i];
				if (block.isRemoved() || !(block instanceof KineticFlickerAccess access))
					continue;
				int added = block.getFlickerScore() - before[i];
				if (added > 0)
					access.createEngines$setTally(before[i] + Math.max(0, added - RESTART));
			}
		}
	}

	/** Whether a speed of {@code be}'s can have its flicker handed back (the accessor mixin applied). */
	public static boolean refunds(KineticBlockEntity be) {
		return be instanceof KineticFlickerAccess;
	}

	/** Takes the scores of {@code be}'s network, itself included, before a speed change. */
	public static Restart watch(KineticBlockEntity be) {
		if (!be.hasNetwork())
			return new Restart(new KineticBlockEntity[] {be});
		java.util.Set<KineticBlockEntity> members = be.getOrCreateNetwork().members.keySet();
		KineticBlockEntity[] blocks = new KineticBlockEntity[members.size() + 1];
		int i = 0;
		blocks[i++] = be;
		for (KineticBlockEntity member : members)
			if (member != be && i < blocks.length)
				blocks[i++] = member;
		return new Restart(i == blocks.length ? blocks : java.util.Arrays.copyOf(blocks, i));
	}

	/** Whether any block of {@code be}'s network, itself included, is above {@link #BUSY}. */
	public static boolean busy(KineticBlockEntity be) {
		if (be.getFlickerScore() > BUSY)
			return true;
		if (!be.hasNetwork())
			return false;
		KineticNetwork network = be.getOrCreateNetwork();
		for (KineticBlockEntity member : network.members.keySet())
			if (member.getFlickerScore() > BUSY)
				return true;
		return false;
	}
}
