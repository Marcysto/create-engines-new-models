package com.createengines.engine.sim;

/** Figures accumulated over one cylinder cycle. */
public final class CycleStats {
	/** Net p·dV work done on the crank (normalized units). */
	public double work;
	public double fuelInjected;
	public double fuelBurned;
	/**
	 * Fuel still burning, with air to burn it in, when the cycle ended: the flame ran out of time (a fast engine opens its
	 * exhaust before a slow burn is done), which is not fuel the mixture could not burn. Set as the cycle ends.
	 */
	public double fuelLate;
	/** Oil a leaking turbo seal added to the charge, in the mB of the burning fuel that holds the same energy; not drawn from any fuel tank. */
	public double oilBled;
	/** Charge temperature from injection until ignition: what compression achieved, compared with autoignition. */
	public double compressionTemp;
	public double peakPressure;
	/** Fresh charge in the cylinder when fuel was injected. */
	public double freshAirAtInjection;
	/** Fuel-air equivalence ratio when fuel was injected: 1 is exactly enough air to burn it, above 1 is rich. */
	public double equivalence;
	/** Sparks the plug fired this cycle, and attempts that produced nothing because the supply was flat. */
	public int sparks;
	public int deadSparks;
	/** Shots an injector assist had its charge for this cycle, and shots it was fitted for but the bank could not spare it. */
	public int assistedShots;
	public int deadAssists;
	/** Sparks an ignition coil had its charge for this cycle, and sparks it was fitted for but the bank could not spare it. */
	public int coiledSparks;
	public int deadCoils;
	/** Why a spark failed to light the charge: -1 too lean, 1 too rich, 2 a fouled plug, 0 it didn't fail. */
	public int flameOut;
	/** Share of the shot a MAF sensor held back because the air could not burn it: 0 (none) to 1 (all of it). */
	public double mafCut;
	/** Share of the shot a MAF sensor added because the air could burn more than the injector was set to give: 0 to 1. */
	public double mafAdded;
	/**
	 * Share of the shot a MAF sensor wanted that the injector could not deliver, 0 (none) to 1: the injector's limit, not the
	 * air, set the shot. Only recorded; nothing in the cycle reads it.
	 */
	public double injectorCapped;
	/** Pilot fuel injected to light the charge this cycle, mB: above zero means the pilot, not compression, lit it. */
	public double pilotShot;
	/** Share of the burn's heat lost because the charge lit itself early, 0 to {@link FuelSpec#PREIGNITION_MAX_LOSS}. */
	public double preignition;
	public CycleResult result = CycleResult.NONE;

	public double unburnedFraction() {
		double fuel = fuelInjected + oilBled;
		return fuel <= 0 ? 0 : Math.max(0, 1 - fuelBurned / fuel);
	}

	/**
	 * The share of the fuel that did not burn and was not late: what washes the oil off the walls. Fuel the air could not burn,
	 * or that never lit, counts; fuel a flame was still burning when the cycle ended does not, however fast the engine turns.
	 */
	public double washedFraction() {
		double fuel = fuelInjected + oilBled;
		return fuel <= 0 ? 0 : Math.max(0, 1 - (fuelBurned + fuelLate) / fuel);
	}

	public boolean rich() {
		return result.fired() && unburnedFraction() > Mixture.RICH_UNBURNED;
	}

	/** Fired with air to spare: more than a third of the charge's air went unused. */
	public boolean lean() {
		return result.fired() && equivalence > 0 && equivalence < 0.65;
	}

	public void copyFrom(CycleStats other) {
		work = other.work;
		fuelInjected = other.fuelInjected;
		fuelBurned = other.fuelBurned;
		fuelLate = other.fuelLate;
		oilBled = other.oilBled;
		compressionTemp = other.compressionTemp;
		peakPressure = other.peakPressure;
		freshAirAtInjection = other.freshAirAtInjection;
		equivalence = other.equivalence;
		sparks = other.sparks;
		deadSparks = other.deadSparks;
		assistedShots = other.assistedShots;
		deadAssists = other.deadAssists;
		coiledSparks = other.coiledSparks;
		deadCoils = other.deadCoils;
		flameOut = other.flameOut;
		mafCut = other.mafCut;
		mafAdded = other.mafAdded;
		injectorCapped = other.injectorCapped;
		pilotShot = other.pilotShot;
		preignition = other.preignition;
		result = other.result;
	}

	void reset() {
		work = 0;
		fuelInjected = 0;
		fuelBurned = 0;
		fuelLate = 0;
		oilBled = 0;
		compressionTemp = 0;
		peakPressure = 0;
		freshAirAtInjection = 0;
		equivalence = 0;
		sparks = 0;
		deadSparks = 0;
		assistedShots = 0;
		deadAssists = 0;
		coiledSparks = 0;
		deadCoils = 0;
		flameOut = 0;
		mafCut = 0;
		mafAdded = 0;
		injectorCapped = 0;
		pilotShot = 0;
		preignition = 0;
		result = CycleResult.NONE;
	}
}
