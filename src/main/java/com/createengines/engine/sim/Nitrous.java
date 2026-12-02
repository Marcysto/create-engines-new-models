package com.createengines.engine.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Nitrous oxide boiled into the intake of the cylinders downstream of a Nitrous Vaporiser. The gas carries oxygen, so the
 * charge holds more to burn: it reads as extra intake pressure, which an injector that can feed it turns into more power
 * (a lean engine gains little) and which the pre-ignition model already reads, so a high compression engine loses more of the
 * burn to it than a low compression one. The liquid boiling off also cools the charge.
 * <p>
 * The gas is a flow and not a stored quantity: it is there while the vaporiser is switched on and has liquid, and the liquid
 * is used only while a cylinder downstream is burning. Nothing here punishes (rule 4): the cost is the liquid and the
 * pre-ignition margin. Pure Java, like the rest of this package.
 */
public final class Nitrous {

	/** Extra charge the gas adds, as a share of the intake pressure it arrives at (so on top of any boost). */
	public static final double OXYGEN_GAIN = 0.12;
	/** Share of the charge's temperature (ambient = 1) that boiling the liquid takes out. */
	public static final double CHARGE_COOLING = 0.05;
	/** Liquid boiled off a second while every cylinder on the vaporiser burns, in millibuckets. */
	public static final double DRAW_PER_SECOND = 20;

	/** Where the liquid comes from: the vaporiser's tank. */
	public interface Feed {

		/** Switched on and holding liquid. */
		boolean ready();

		/** Takes up to {@code millibuckets} of liquid and says how much there was. */
		int draw(int millibuckets);

		/** A supply that never runs out, for rating an engine on the dyno. */
		Feed UNLIMITED = new Feed() {
			@Override
			public boolean ready() {
				return true;
			}

			@Override
			public int draw(int millibuckets) {
				return millibuckets;
			}
		};
	}

	private final List<Breather> charge;
	private final Feed feed;
	private boolean active;
	/** Liquid owed but not yet drawn, below a whole millibucket. */
	private double owed;

	/**
	 * @param charge cylinders that breathe through the vaporiser
	 * @param feed   its tank
	 */
	public Nitrous(List<? extends Breather> charge, Feed feed) {
		this.charge = List.copyOf(charge);
		this.feed = feed;
	}

	public Nitrous copyOnto(Map<? extends Breather, ? extends Breather> copies, Feed feed) {
		List<Breather> mapped = new ArrayList<>();
		for (Breather cylinder : charge) {
			Breather copy = copies.get(cylinder);
			if (copy != null)
				mapped.add(copy);
		}
		return new Nitrous(mapped, feed);
	}

	public List<Breather> charge() {
		return charge;
	}

	/** Whether the cylinders downstream breathe nitrous right now. */
	public boolean active() {
		return active;
	}

	/**
	 * Reads the tank and uses liquid for the burning that went on last tick. Called once a tick, before the air is set.
	 */
	void tick(double dt) {
		active = feed.ready();
		if (!active || charge.isEmpty())
			return;
		int burning = 0;
		for (int i = 0, n = charge.size(); i < n; i++)
			if (charge.get(i) instanceof CylinderModel cylinder && cylinder.burnHeatLastTick() > 0)
				burning++;
		if (burning == 0)
			return;
		owed += DRAW_PER_SECOND * dt * burning / charge.size();
		int whole = (int) owed;
		if (whole <= 0)
			return;
		owed -= whole;
		// A tank that could not give all of it is empty: the gas stops with the liquid
		if (feed.draw(whole) < whole)
			active = false;
	}

	/** Puts the gas into the air each cylinder is about to draw in, in place. A no-op while it is not active. */
	void apply() {
		if (!active)
			return;
		for (int i = 0, n = charge.size(); i < n; i++) {
			Breather cylinder = charge.get(i);
			cylinder.setIntakePressure(cylinder.intakePressure() * (1 + OXYGEN_GAIN));
			cylinder.setIntakeTemperature(cylinder.intakeTemperature() * (1 - CHARGE_COOLING));
		}
	}
}
