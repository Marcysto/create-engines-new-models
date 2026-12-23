package com.createengines.engine;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.CylinderSpec;
import com.createengines.engine.sim.PartStats;
import com.createengines.engine.sim.Radiator;

/**
 * What a packed engine's size does to the engine inside it (benchtop designer, docs/ROADMAP-3.0.md), applied from outside
 * {@code engine/sim}: each cylinder's swept volume, shot and friction through {@link PartStats}, and the radiators' quality
 * through {@link Radiator.Supply}. An engine built in the world has {@link #FULL}, which changes nothing and hands back the very
 * spec and supply it was given.
 *
 * @param output   share of the full-size output, by swept volume and the fuel a shot holds (0 to 1)
 * @param friction scale on both frictions: the output share times the size's fuel penalty, so a smaller engine is thirstier per SU
 * @param cooling  share of the full-size cooling the radiators shed (0 to 1)
 */
public record EngineScale(double output, double friction, double cooling) {

	public static final EngineScale FULL = new EngineScale(1, 1, 1);

	public EngineScale {
		if (!(output > 0 && output <= 1) || !(friction > 0) || !(cooling > 0 && cooling <= 1))
			throw new IllegalArgumentException("A scale needs output and cooling in (0, 1] and a positive friction: " + output + ", " + friction + ", " + cooling);
	}

	/** The size of the engine standing at {@code anchor}: a packed engine's own, and full size for an engine built in the world (no anchor). */
	public static EngineScale of(@Nullable EngineAnchor anchor) {
		return anchor == null ? FULL : anchor.scale();
	}

	public boolean isFull() {
		return equals(FULL);
	}

	/** The scales a cylinder is handed. */
	public PartStats stats() {
		return isFull() ? PartStats.NONE : new PartStats(1, 1, 1, output, 1, 1, friction, friction, 1, output, 1);
	}

	/** The spec with the size applied: the same instance at full size. */
	public CylinderSpec apply(CylinderSpec spec) {
		return stats().apply(spec);
	}

	/** The radiators as this size sees them: the same instance at full size. */
	public Radiator.Supply cool(Radiator.Supply radiators) {
		return cooling == 1 ? radiators : new Cooled(radiators, cooling);
	}

	/**
	 * Radiators shedding {@code cooling} of what they would. Shedding is linear in quality, so scaling quality scales the heat
	 * shed. Boiling divides by quality, which would boil {@code 1/cooling} as much coolant per heat shed, so what each radiator
	 * is told it boiled is scaled back to the heat it really shed.
	 */
	private record Cooled(Radiator.Supply inner, double cooling) implements Radiator.Supply {

		@Override
		public int count() {
			return inner.count();
		}

		@Override
		public double quality(int i) {
			return inner.quality(i) * cooling;
		}

		@Override
		public double airflow(int i) {
			return inner.airflow(i);
		}

		@Override
		public void ran(int i, double shed, double boiled) {
			inner.ran(i, shed, boiled * cooling);
		}
	}
}
