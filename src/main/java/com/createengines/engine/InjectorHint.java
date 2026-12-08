package com.createengines.engine;

import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.sim.CycleStats;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.Mixture;
import com.createengines.engine.sim.Tuning;

/**
 * What goggles suggest when a cylinder runs lean because its injector, not its metering, is the limit. Raising the metering
 * is the usual advice for a lean charge, and it is wrong here: a MAF sensor already asks for all the air can burn, and a
 * head without one is already at its top setting. What passes more is a Precision Injector or an Injector Assist, and they
 * only raise the limit a MAF sensor's shot is held to.
 */
public enum InjectorHint {
	/** Nothing to say: the injector is not what limits the shot. */
	NONE,
	/** MAF engine at the injector's limit, neither part fitted. */
	PRECISION_OR_ASSIST,
	/** MAF engine at the limit with a Precision Injector, no assist. */
	ASSIST,
	/** MAF engine at the limit with a powered assist, no Precision Injector. */
	PRECISION,
	/** MAF engine at the limit whose assist had no charge to spend. */
	ASSIST_CHARGE,
	/** MAF engine at the limit with every upgrade there is working. */
	FULL,
	/** No MAF sensor, lean at the top metering setting: only a MAF sensor lets the upgrades pass more. */
	METERING_TOP;

	/** Share of the wanted shot the injector must hold back before it is worth a line. */
	static final double CAPPED = 0.05;
	/** Within this of the top metering setting counts as at it. */
	private static final double AT_TOP = 1e-6;
	/** Rack and throttle trim from which the shot counts as wide open. */
	private static final double OPEN = 0.99;

	/** The hint for a cylinder's last cycle, or {@link #NONE} if there is no model or nothing to say. */
	public static InjectorHint of(CylinderModel model) {
		if (model == null)
			return NONE;
		CycleStats last = model.lastCycle();
		// A charge the capped shot left too lean to light is the same trouble, and the likeliest one to be looked at
		if (!last.result.fired() && last.result != CycleResult.TOO_LEAN)
			return NONE;
		boolean assistInstalled = model.assist.installed();
		return of(model.airMatch > 0, last.injectorCapped, last.equivalence, model.metering, model.rack * model.fuelTrim,
			model.spec.injectorFlow() > 1, Tuning.precisionBonus > 0, assistInstalled,
			assistInstalled && last.assistedShots == 0 && last.deadAssists > 0);
	}

	/**
	 * @param maf            a MAF sensor sets the shot
	 * @param capped         share of the MAF's shot the injector held back ({@link CycleStats#injectorCapped})
	 * @param equivalence    fuel-air ratio of the last shot, 1 balanced
	 * @param metering       the head's metering, as a share of the usual shot
	 * @param open           rack times throttle fuel trim: below wide open, a lean charge is the throttle's doing
	 * @param precision      the injector already passes more than a plain one
	 * @param precisionHelps a Precision Injector would raise the limit with the current balance settings
	 * @param assist         an Injector Assist is fitted
	 * @param assistFlat     the assist was fitted but had no charge for any shot
	 */
	static InjectorHint of(boolean maf, double capped, double equivalence, double metering, double open, boolean precision,
						   boolean precisionHelps, boolean assist, boolean assistFlat) {
		if (!maf)
			return equivalence > 0 && equivalence < Mixture.LEAN_BAND && open >= OPEN
				&& metering >= CylinderModel.INJECTOR_CAPACITY - AT_TOP ? METERING_TOP : NONE;
		if (capped < CAPPED)
			return NONE;
		if (assistFlat)
			return ASSIST_CHARGE;
		boolean wantsPrecision = !precision && precisionHelps;
		if (wantsPrecision && !assist)
			return PRECISION_OR_ASSIST;
		if (wantsPrecision)
			return PRECISION;
		if (!assist)
			return ASSIST;
		return FULL;
	}

	/** The goggle line's language key. */
	public String key() {
		return "goggles.injector_limit." + name().toLowerCase(java.util.Locale.ROOT);
	}
}
