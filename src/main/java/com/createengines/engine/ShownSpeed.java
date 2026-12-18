package com.createengines.engine;

/**
 * Which of the engine's two means is shown and sent: the quicker one for a while after the throttle is asked to move, then the
 * steadier one. Letting go of the quicker one at once drops the figure to the steadier mean, which still lags the climb or fall,
 * and it then comes back up: a dip. So the figure is handed over: the quicker mean's lead over the steadier one is faded out over
 * {@link #HAND_OFF_TICKS}, which the steadier mean spends catching up.
 * Part of {@link ShaftPublisher}; no Minecraft types, so it is unit tested.
 */
final class ShownSpeed {

	/** How long after the throttle is asked to move the quicker mean is used. */
	static final int EAGER_TICKS = 60;
	/** Ticks the quicker mean's lead over the steadier one takes to fade out after that. */
	static final int HAND_OFF_TICKS = 100;

	private int eagerTicks;
	private int handOffTicks;

	/** Once a tick: whether a throttle, a rack or a governed speed was asked to move, and the two means (RPM). */
	void tick(boolean moved, double quick, double steady) {
		if (moved) {
			eagerTicks = EAGER_TICKS;
			handOffTicks = 0;
		} else if (eagerTicks > 0) {
			if (--eagerTicks == 0)
				handOffTicks = HAND_OFF_TICKS;
		} else if (handOffTicks > 0) {
			handOffTicks--;
		}
	}

	boolean eager() {
		return eagerTicks > 0;
	}

	/** The speed to show and to send, RPM. */
	double rpm(double quick, double steady) {
		if (eagerTicks > 0)
			return quick;
		return steady + (quick - steady) * handOffTicks / HAND_OFF_TICKS;
	}
}
