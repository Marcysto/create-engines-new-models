package com.createengines.engine;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.sim.EngineSimulation;
import com.simibubi.create.infrastructure.config.AllConfigs;

/**
 * Tells a crankshaft's network how fast its engine turns. Every speed sent is a full propagation through the network, so a
 * steady engine sends only a change worth having, and never within {@link #INTERVAL} ticks of the last. For a few seconds
 * after the throttle is asked to move it sends smaller changes, of a mean with less lag, and on a small network sends them
 * {@link #QUICK_INTERVAL} ticks apart: the engine takes hold as it is asked to. Part of {@link EngineController}.
 * <p>
 * The interval must not be shortened where the flicker is not handed back ({@link FlickerBudget.Restart}). A faster speed
 * has Create detach the network and attach it again, which counts every block of it as flickering; the count drains one a
 * tick, and a block that passes 128 is broken. At one speed
 * every three ticks a quick climb broke a crank throw within three seconds. Even at ten, a speed only just drains, so one
 * waits while any block of the network is close to the limit ({@link FlickerBudget}).
 */
final class ShaftPublisher {

	/** The least ticks between two speeds. */
	private static final int INTERVAL = 10;
	/** The least ticks just after a throttle change, where the flicker a speed costs the line is handed back. */
	private static final int QUICK_INTERVAL = 5;
	/** Ticks between summaries for the sound while a throttle change settles. */
	private static final int SUMMARY_INTERVAL = 2;
	/** Members a network may have for the quick interval: a speed is a full propagation, and a big one costs ms. */
	private static final int QUICK_MEMBERS = 100;
	/** The least change worth sending, as a share of the speed last sent. */
	private static final float DEADBAND = 0.04f;
	private static final float EAGER_DEADBAND = 0.01f;
	private final CrankshaftBlockEntity primary;
	private final EngineSimulation sim;
	private int sinceSent = INTERVAL;
	private final ShownSpeed shown = new ShownSpeed();
	/** Set while the speed last sent is the quicker mean's, which the steadier one has yet to catch up with. */
	private boolean ahead;

	ShaftPublisher(CrankshaftBlockEntity primary, EngineSimulation sim) {
		this.primary = primary;
		this.sim = sim;
	}

	/** Once a tick: whether a throttle, a rack or a governed speed was asked to move. */
	void throttle(boolean moved) {
		sim.noteThrottle(moved);
		shown.tick(moved, sim.slidingRpm(), sim.meanRpm());
	}

	boolean eager() {
		return shown.eager();
	}

	/**
	 * Whether the sound is to be told the engine's summary this tick, outside the regular sync: while a throttle change settles,
	 * with each new speed and every {@link #SUMMARY_INTERVAL} ticks between, since the load the note follows starts rising long
	 * before a speed is worth sending. A summary that has not changed is not sent.
	 */
	boolean summaryDue(int ticks, boolean sent) {
		return eager() && (sent || ticks % SUMMARY_INTERVAL == 0);
	}

	/** The engine speed to show and to send, RPM: the quicker mean just after a throttle change, the steadier one otherwise. */
	double shownRpm() {
		return shown.rpm(sim.slidingRpm(), sim.meanRpm());
	}

	/** Ticks to wait between two speeds on this network now. */
	private int interval() {
		return eager() && FlickerBudget.refunds(primary) && primary.hasNetwork()
			&& primary.getOrCreateNetwork().getSize() <= QUICK_MEMBERS ? QUICK_INTERVAL : INTERVAL;
	}

	/**
	 * @param ticks the engine's age
	 * @return whether a new speed went to the shaft
	 */
	boolean publish(int ticks) {
		float maxSpeed = AllConfigs.server().kinetics.maxRotationSpeed.get();
		double scale = EngineController.speedScale();
		float target = 0;
		if (!sim.isStopped())
			target = sim.direction() * Math.min(maxSpeed, Math.max(1, Math.round(shownRpm() * scale)));
		float current = primary.getGeneratedSpeed();
		sinceSent++;
		// Create zeroes a crank when a rotation conflict breaks a source beside it (a hand crank turned against the engine)
		// or when it moves it into a moving structure, and never asks it again: the engine would run on, firing, with a crank
		// that does not turn. Whatever it turns at now: a speed a little off the last one sent is not sent again by itself.
		if (target != 0 && current != 0 && primary.getSpeed() == 0 && !primary.hasSource() && ticks % 20 == 0)
			primary.updateGeneratedRotation();
		if (target == current)
			return false;
		boolean eager = eager();
		boolean startOrStop = target == 0 || current == 0 || Math.signum(target) != Math.signum(current);
		boolean significant = Math.abs(target - current) >= Math.max(1, Math.abs(current) * (eager ? EAGER_DEADBAND : DEADBAND));
		if (!startOrStop && !(significant && sinceSent >= interval()))
			return false;
		// The steadier mean still lags a climb or a fall for a while: it must not take the shaft back the other way
		if (!eager && ahead && !startOrStop
			&& Math.signum(Math.abs(target) - Math.abs(current)) != Math.signum(sim.slidingRpm() * scale - Math.abs(current)))
			return false;
		// Create destroys a source whose speed it finds against, or faster than, the network it already belongs to: a
		// hand crank or another engine turning this crank at a speed this engine would then overrun. Held until that stops.
		float driven = primary.getTheoreticalSpeed();
		if (primary.hasSource() && driven != 0 && target != 0
			&& (Math.signum(target) != Math.signum(driven) || Math.abs(target) > Math.abs(driven)))
			return false;
		// A line that something else keeps stopping (a shift, a second box, another engine) would climb to Create's flicker
		// limit with a new speed every interval: the change waits while that drains. Starting and stopping never wait.
		if (!startOrStop && FlickerBudget.busy(primary))
			return false;
		ahead = eager;
		// A speed while running is Create taking the network off and putting it back; every block is turning again at once,
		// so what that cost in flicker is handed back. A real start or stop stays counted.
		FlickerBudget.Restart restart = startOrStop ? null : FlickerBudget.watch(primary);
		primary.publishSpeed(target);
		if (restart != null)
			restart.refund();
		sinceSent = 0;
		return true;
	}
}
