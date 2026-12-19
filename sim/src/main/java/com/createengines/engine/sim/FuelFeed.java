package com.createengines.engine.sim;

import org.jetbrains.annotations.Nullable;

/**
 * The fuel an engine gives one of an addon's sources, which the source draws from as it burns. Handed over through
 * {@link TorqueSource#setFuelFeed}, once the engine is built and again after each rebuild. It is the engine's own gallery when
 * the provider's {@code fuelAt} names one of the mod's cylinder heads, or the fluid tank of the block it names. The
 * engine's consumption setting applies to every draw, so an addon's source costs what a cylinder of the mod would.
 * <p>
 * Pure Java, like the rest of the package. <b>Added in API 1.5.</b>
 */
public interface FuelFeed {

	/** A feed with nothing in it, which the default {@link TorqueSource#setFuelFeed} leaves a source holding. */
	FuelFeed NONE = new FuelFeed() {
		@Override
		public @Nullable String fuelId() {
			return null;
		}

		@Override
		public double energyPerMb() {
			return 0;
		}

		@Override
		public double draw(double mb) {
			return 0;
		}
	};

	/** The registry id of the fluid the next draw takes (such as {@code create_engines:diesel}), or null if there is none. */
	@Nullable String fuelId();

	/** The energy of a millibucket of {@link #fuelId()}, in the units of the mod's fuel data map; 0 with no fuel. */
	double energyPerMb();

	/**
	 * Takes up to {@code mb} of fuel and returns how much was really given, which is less when the tank runs short and 0 when it
	 * is dry or the block is not loaded. Fractions of a millibucket add up: the tank is only asked for whole ones.
	 */
	double draw(double mb);
}
