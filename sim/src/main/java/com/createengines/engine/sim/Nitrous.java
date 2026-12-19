package com.createengines.engine.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Nitrous oxide boiled into the intake of the cylinders downstream of a Nitrous Vaporiser. The gas carries oxygen, so the
 * charge holds more to burn: it reads as extra intake pressure, which an injector that can feed it turns into more power
 * (a lean engine gains little) and which the pre-ignition model already reads, so a high compression engine loses more of the
 * burn to it than a low compression one. The liquid boiling off also cools the charge.
 * <p>
 * A cylinder takes one dose, however many vaporisers its intake passes: the first of them with liquid feeds it and pays for
 * it, and another takes over when that one runs dry. Without that, a vaporiser on every runner of a shared manifold would
 * multiply the gas once per vaporiser. The gas also never costs a spark engine its light: the plug judges the mixture as it
 * would without it, so an engine at its injector's limit that fires without the gas still fires with it.
 * <p>
 * The gas is a flow and not a stored quantity: it is there while the vaporiser is switched on and has liquid, and the liquid
 * is used only while a cylinder downstream is burning. Nothing here punishes (rule 4): the cost is the liquid and the
 * pre-ignition margin. Pure Java, like the rest of this package.
 */
public final class Nitrous {

	/** Extra charge the gas adds, as a share of the intake pressure it arrives at (so on top of any boost). */
	public static final double OXYGEN_GAIN = 0.13;
	/** Share of the charge's temperature (ambient = 1) that boiling the liquid takes out. */
	public static final double CHARGE_COOLING = 0.05;
	/**
	 * Liquid boiled off for each firing of a cylinder on the vaporiser, in millibuckets. A cylinder burns for only a small part
	 * of its cycle, so the use follows how often the engine fires: a V8 at 128 RPM fires about 8.5 times a second, which is about
	 * 17 mB a second and a full vaporiser in a minute.
	 */
	public static final double DRAW_PER_FIRING = 2;

	/** Liquid boiled off for each firing now: {@link #DRAW_PER_FIRING} as the nitrousUse setting scales it. */
	public static double drawPerFiring() {
		return DRAW_PER_FIRING * Balance.nitrousUse;
	}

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
	/** Which cylinders were burning last tick, so a burn that lasts several ticks is one firing. */
	private final boolean[] burning;

	/** Which cylinders this vaporiser is the one feeding, decided each tick. */
	private final boolean[] feeding;

	/**
	 * @param charge cylinders that breathe through the vaporiser
	 * @param feed   its tank
	 */
	public Nitrous(List<? extends Breather> charge, Feed feed) {
		this.charge = List.copyOf(charge);
		this.feed = feed;
		this.burning = new boolean[this.charge.size()];
		this.feeding = new boolean[this.charge.size()];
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
	 * Reads the tank, takes the cylinders no vaporiser before this one is feeding and uses liquid for each of them that began a
	 * burn last tick. Called once a tick, before the air is set.
	 *
	 * @param fed cylinders already fed this tick, to which this adds its own
	 */
	void tick(double dt, Set<Breather> fed) {
		active = feed.ready();
		Arrays.fill(feeding, false);
		if (!active || charge.isEmpty())
			return;
		for (int i = 0, n = charge.size(); i < n; i++) {
			feeding[i] = fed.add(charge.get(i));
			boolean now = charge.get(i) instanceof CylinderModel cylinder && cylinder.burnHeatLastTick() > 0;
			if (feeding[i] && now && !burning[i])
				owed += drawPerFiring();
			burning[i] = now;
		}
		int whole = (int) owed;
		if (whole <= 0)
			return;
		owed -= whole;
		// A tank that could not give all of it is empty: the gas stops with the liquid, and the cylinders are free for the next
		if (feed.draw(whole) < whole) {
			active = false;
			for (int i = 0, n = charge.size(); i < n; i++)
				if (feeding[i]) {
					fed.remove(charge.get(i));
					feeding[i] = false;
				}
		}
	}

	/** Puts the gas into the air each cylinder this one feeds is about to draw in, in place. */
	void apply() {
		double gain = 1 + OXYGEN_GAIN * Balance.nitrousGain;
		for (int i = 0, n = charge.size(); i < n; i++) {
			if (!feeding[i])
				continue;
			Breather cylinder = charge.get(i);
			cylinder.setIntakePressure(cylinder.intakePressure() * gain);
			cylinder.setIntakeTemperature(cylinder.intakeTemperature() * (1 - CHARGE_COOLING));
			if (cylinder instanceof CylinderModel model)
				model.nitrousCharge = gain / (1 - CHARGE_COOLING);
		}
	}
}
