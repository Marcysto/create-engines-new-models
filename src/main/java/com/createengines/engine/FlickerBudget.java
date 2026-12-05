package com.createengines.engine;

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
