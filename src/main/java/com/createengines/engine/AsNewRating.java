package com.createengines.engine;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.config.CEConfig;
import com.createengines.engine.sim.Dynamometer;
import com.createengines.engine.sim.PlateFigures;
import com.createengines.engine.sim.Roughness;
import com.createengines.engine.sim.Torsion;

/**
 * The engine's figures as built and as new ({@link Dynamometer.Measurement} with {@code asNew}), which a Maker's Plate
 * compares with the ones it was stamped with to tell whether the engine has been changed since. Wear, heat, oil, the air
 * and a flat bank do not move them, so only a change to the build makes a stamp go stale. Measured only while a plate
 * asks for them, and only on ticks the engine's own rating is not being measured, so an engine with no plate pays
 * nothing and one with a plate never measures two curves in one tick. Part of {@link EngineController}.
 */
final class AsNewRating {

	/** Ticks a plate's request keeps the curve measured, well over the time between two of a plate's reads. */
	static final int ASKED_FOR = 200;

	private final EngineController engine;
	private int askedTick = -ASKED_FOR - 1;
	private @Nullable List<Object> key;
	private Dynamometer.@Nullable Measurement measuring;
	private double[] curve = new double[0];
	private double[] ripples = new double[0];
	private boolean measured;

	AsNewRating(EngineController engine) {
		this.engine = engine;
	}

	private boolean asked() {
		return engine.ticks - askedTick <= ASKED_FOR;
	}

	/** Starts measuring again when the build has changed since the curve was measured, while a plate wants it. */
	void update() {
		if (!asked())
			return;
		List<Object> next = new ArrayList<>();
		RatingKey.addBuild(next, engine.sim);
		float maxRpm = EngineController.engineLimit();
		engine.ratings.addSourcesAndSettings(next, maxRpm);
		if (next.equals(key))
			return;
		key = next;
		measured = false;
		measuring = new Dynamometer.Measurement(engine.sim, maxRpm, true);
	}

	/** Measures one more speed, unless the engine's own rating is being measured this tick. */
	void continueRating(boolean ratingBusy) {
		if (measuring == null || ratingBusy)
			return;
		if (measuring.advance()) {
			curve = measuring.curve();
			ripples = measuring.ripples();
			measuring = null;
			measured = true;
		}
	}

	/**
	 * The figures a plate would be stamped with were the engine as new, or null while they are being measured. Asking for
	 * them keeps them measured; the first ask starts the measurement.
	 */
	@Nullable PlateFigures figures() {
		boolean first = !asked();
		askedTick = engine.ticks;
		if (first)
			update();
		if (!measured || measuring != null)
			return null;
		double speedScale = EngineController.speedScale();
		double scale = CEConfig.STRESS_PER_TORQUE.get() / speedScale * EngineRating.RATING_MARGIN * Torsion.stiffness(engine.flexLoss);
		int points = Math.min(curve.length, Dynamometer.pointCount(EngineController.engineLimit()));
		float[] rpm = new float[points];
		float[] torque = new float[points];
		for (int i = 0; i < points; i++) {
			rpm[i] = (float) (Dynamometer.speed(i) * speedScale);
			torque[i] = (float) (Math.max(0, curve[i]) * Roughness.smoothness(ripples[i]) * scale);
		}
		PlateFigures figures = PlateFigures.of(rpm, torque);
		return figures == null ? null : figures.at((float) speedScale);
	}
}
