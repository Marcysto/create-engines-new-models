package com.createengines.engine;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.config.CEConfig;
import com.createengines.engine.sim.Dynamometer;
import com.createengines.engine.sim.Roughness;
import com.createengines.engine.sim.Torsion;
import com.createengines.api.sim.TorqueSource;

/** The engine's torque curve, what it is rated at and the stress capacity it publishes. Part of {@link EngineController}. */
final class EngineRating {

	private final EngineController engine;
	/** The engine as built and as new, for a Maker's Plate's stale stamp: measured beside the rating, never in the same tick. */
	final AsNewRating asNew;

	EngineRating(EngineController engine) {
		this.engine = engine;
		this.asNew = new AsNewRating(engine);
	}

	static final int CAPACITY_INTERVAL = 5;
	/** Ticks of a small, steady difference between the rating and the published capacity before it is published. */
	static final int SETTLE_INTERVAL = 40;
	/** Rated torque is held back a little from the dyno peak, so a load Create accepts never quite stalls the engine. */
	static final double RATING_MARGIN = 0.9;
	/** How far above its load the rating must rise before an overstressed network is offered enough to lift. */
	static final double OVERLOAD_HYSTERESIS = 1.15;
	/** The tick a dynamometer block last read this engine's curve. */
	int dynoReadTick = -1000;
	int ticksSinceCapacity = CAPACITY_INTERVAL;
	double[] torqueCurve = new double[Dynamometer.SPEEDS.length];
	/** The free-running speed ripple at each speed of {@link #torqueCurve}, which roughness holds the rating back by. */
	double[] rippleCurve = new double[Dynamometer.SPEEDS.length];
	/** Fuel burnt at full load at each speed of {@link #torqueCurve}, mB a second. */
	private double[] fuelCurve = new double[Dynamometer.SPEEDS.length];
	@Nullable List<Object> ratingKey;
	/** The list the next {@link #ratingKey} is built in: the one before it, once it is out of date. */
	@Nullable List<Object> ratingSpare;
	/** The torque curve being measured, a speed a tick, and whether {@link #torqueCurve} has ever been a whole one. */
	Dynamometer.@Nullable Measurement rating;
	boolean rated;
	/** Set once something else has turned the engine, until it fires again: that speed is not the engine's to give back. */
	boolean motored;

	/** A rebuilt engine keeps its rating until it has been measured again. */
	void carryFrom(EngineRating old) {
		torqueCurve = old.torqueCurve;
		rippleCurve = old.rippleCurve;
		fuelCurve = old.fuelCurve;
		rated = old.rated;
	}

	/** Re-measures the torque curve when something it depends on (see {@link RatingKey}) has changed. */
	void updateRating() {
		// Two lists swap places each time the key changes, so a steady engine builds its key in the same one every second
		List<Object> key = ratingSpare != null ? ratingSpare : new ArrayList<>();
		key.clear();
		RatingKey.add(key, engine.sim);
		// The curve runs as fast as the engine is allowed to turn, so a raised limit has to be measured for
		float maxRpm = EngineController.engineLimit();
		addSourcesAndSettings(key, maxRpm);
		asNew.update();
		if (key.equals(ratingKey)) {
			ratingSpare = key;
			return;
		}
		ratingSpare = ratingKey;
		ratingKey = key;
		rating = new Dynamometer.Measurement(engine.sim, maxRpm);
	}

	/** Adds what packs and addons drive the crank with, the speed the curve runs to and the server's settings to a rating key. */
	void addSourcesAndSettings(List<Object> key, float maxRpm) {
		// What packs and addons drive the crank with, as far as each says its rating depends on anything
		List<TorqueSource> sources = engine.sim.sources();
		for (int i = engine.sim.cylinders().size(); i < sources.size(); i++) {
			try {
				key.add(sources.get(i).ratingState());
			} catch (RuntimeException e) {
				EngineProviders.reportSourceFailure(engine.layout.primary(), e);
			}
		}
		key.add(maxRpm);
		// And the server's settings scale what is measured
		key.add(CEConfig.revision());
	}

	/**
	 * Measures one more speed of the torque curve being re-measured. The curve in use stays the old one until the new
	 * one is whole, except for an engine that has none yet, which uses its new one as it fills: it is measured from the
	 * slowest speed up, so the speeds it is turning at are there first.
	 */
	void continueRating() {
		asNew.continueRating(rating != null);
		if (rating == null)
			return;
		boolean done = rating.advance();
		if (done || !rated) {
			torqueCurve = rating.curve();
			rippleCurve = rating.ripples();
			fuelCurve = rating.fuel();
		}
		if (done) {
			rating = null;
			rated = true;
		}
	}

	/** What a dynamometer block shows; asking for it counts as a dynamometer reading this engine. */
	public EngineController.Curve curve() {
		dynoReadTick = engine.ticks;
		float maxRpm = EngineController.engineLimit();
		double speedScale = EngineController.speedScale();
		int points = Dynamometer.pointCount(maxRpm);
		float[] rpm = new float[points];
		float[] torque = new float[points];
		double scale = CEConfig.STRESS_PER_TORQUE.get() / speedScale * RATING_MARGIN * Torsion.stiffness(engine.flexLoss);
		for (int i = 0; i < points; i++) {
			rpm[i] = (float) (Dynamometer.speed(i) * speedScale);
			// The curve in use may have been measured before the limit was raised, so it can be shorter than points
			if (i < torqueCurve.length && i < rippleCurve.length)
				torque[i] = (float) (Math.max(0, torqueCurve[i]) * Roughness.smoothness(rippleCurve[i]) * scale);
		}
		return new EngineController.Curve(rpm, torque, (float) (engine.sim.meanRpm() * speedScale),
			(float) (ratedTorque() * CEConfig.STRESS_PER_TORQUE.get() / speedScale),
			rated && rating == null);
	}

	/** See {@link EngineFuelRate#at}. */
	float fuelAt(float rpm) {
		double speedScale = EngineController.speedScale();
		int nearest = 0;
		for (int i = 1; i < fuelCurve.length; i++)
			if (Math.abs(Dynamometer.speed(i) * speedScale - rpm) < Math.abs(Dynamometer.speed(nearest) * speedScale - rpm))
				nearest = i;
		return (float) (fuelCurve[nearest] * 60);
	}

	double ratedTorque() {
		return engine.sim.isStopped() ? 0
			: Dynamometer.ratedTorque(torqueCurve, rippleCurve, engine.sim.meanRpm()) * RATING_MARGIN * Torsion.stiffness(engine.flexLoss);
	}

	/**
	 * How much more than the network asks a coasting engine lends. The capacity is published in steps, so it trails a load that
	 * rises: with no room, each rise overstressed the line and stopped it.
	 */
	private static final double CARRY_HEADROOM = 2;

	/**
	 * The most an engine turned by batteries' starters lends its network for the load on it, SU per RPM per plain starter (a Heavy
	 * Starter counts for more): four of Create's mechanical pumps (4 each), enough to pump fuel, oil and coolant into the heads
	 * but not to run presses, which need the engine firing. Only a battery starter carries: a shaft-driven one's drive could be
	 * fed by a generator on the line it carries, a loop, while the alternator of a battery-cranked engine makes no charge.
	 */
	static final double STARTER_CARRY = 16;

	/** How long, ticks, a starter carries a line before the engine has to have fired: a minute, long enough to fill the heads. */
	static final int STARTER_CARRY_TICKS = 1200;

	/** Ticks a starter has carried the line since the engine last fired; not saved, so a reload gives another start. */
	private int starterCarryTicks;

	/** Whether the capacity was last held at nothing for a brake that something else was driving. */
	private boolean wasBraking;
	/** Whether a carry was last held back because something else turned the engine. */
	private boolean wasHeld;

	/** As {@link #publishCapacity(double, boolean)} for an engine nothing else turns: a split or broken one. */
	void publishCapacity(double torqueScale) {
		publishCapacity(torqueScale, false, 0);
	}

	/**
	 * Offers the network the engine's rated capacity, or, for an engine turning with no torque of its own, a carry.
	 *
	 * @param held      whether something else turns the engine this tick: a drive, a starter or another firing engine
	 * @param ownStress the stress, SU, of the engine's own starters on its own network: its own effort coming back round, which
	 *                  it still carries while held, or a starter looped onto its crank would overstress the loop
	 */
	void publishCapacity(double torqueScale, boolean held, double ownStress) {
		boolean braking = engine.brakes.driven();
		// A braking engine that something else turns gives the network nothing: it is a load on it
		double target = braking ? 0 : ratedTorque() * torqueScale;
		// An overstressed network lifts only once the engine could carry the load with room to spare: otherwise it revs, the
		// rating steps up, the load returns, it slows, the rating steps down, and the line is overstressed again
		if (engine.primary.isOverStressed() && !held)
			target /= OVERLOAD_HYSTERESIS;
		// A turning engine with no torque of its own (dry, stalled) still carries what its network asks of it, as a flywheel
		// does: offering none while publishing a speed overstresses the line and stops it each time a drive lets go
		// Capacity is published per RPM of the shaft, as a stress is not: the network multiplies it by the speed. Lent as a
		// stress it came out that many times too big. Only while it coasts: lent while something else turns it, the carry had
		// no fuel behind it, and one weak source with a dry engine on it carried any load
		if (engine.sim.isSustaining()) {
			motored = false;
			starterCarryTicks = 0;
		} else if (held)
			motored = true;
		// Nor does it coast on speed another drive gave it: turning a dry engine costs that drive nothing, so its flywheel
		// would hand back free work
		boolean carry = target == 0 && !braking && (held || !motored) && !engine.sim.isStopped() && !engine.primary.isMounted();
		// Carried while something turns it, there is nothing behind it that a differential could take to another line
		engine.primary.lendCarry(carry && held);
		if (carry) {
			double speed = Math.abs(engine.primary.getTheoreticalSpeed());
			double carried = held ? ownStress : engine.primary.networkStress() - engine.brakes.stress();
			target = speed == 0 ? 0 : CARRY_HEADROOM * Math.max(0, carried) / speed;
			// A starter the batteries are turning carries the line's load, up to what it can, so pumps can feed the heads to start it
			// Only for a start: an engine that has not fired within STARTER_CARRY_TICKS of being cranked is dry, and a generator from
			// another mod keeping the batteries full would otherwise have it carry a line for ever
			double strength = held && speed != 0 && starterCarryTicks < STARTER_CARRY_TICKS ? engine.starters.batteryStrength() : 0;
			if (strength > 0) {
				starterCarryTicks++;
				double load = Math.max(0, engine.primary.networkStress() - engine.brakes.stress() - ownStress);
				target += Math.min(CARRY_HEADROOM * load / speed, STARTER_CARRY * strength);
			}
		}
		float current = engine.primary.publishedCapacity();
		ticksSinceCapacity++;
		boolean dropped = target == 0 && current != 0;
		// The least worth telling, half a SU per RPM of the engine: per RPM of a shaft geared by power.rpmScale, that much less
		double least = 0.5 / EngineController.speedScale();
		boolean significant = Math.abs(target - current) > Math.max(least, 0.05 * current);
		// A change too small to be worth a network update is still published once things have been steady a while, so what
		// the network offers never sits a few percent off what the dynamometer rates the engine at
		boolean drifted = Math.abs(target - current) > least && ticksSinceCapacity >= SETTLE_INTERVAL;
		// The drive that took a brake's capacity, or a carry, to nothing has let go: the line must not wait to be carried again
		boolean released = target > current && (!braking && wasBraking || carry && !held && wasHeld);
		wasBraking = braking;
		wasHeld = carry && held;
		if (dropped || released || significant && ticksSinceCapacity >= CAPACITY_INTERVAL || drifted) {
			engine.primary.publishCapacity((float) target);
			ticksSinceCapacity = 0;
		}
	}
}
