package com.createengines.gametest;

/**
 * The time budget of the config sweep in {@link SmokeAuditGameTests}. A sweep that outruns its timeout never reaches the
 * restore of the shared config, and every later test in the run would then keep the extreme values of whichever variant was
 * running (the whole suite went red that way when new settings pushed the sweep past its old timeout).
 */
final class ConfigSweepBudget {

	/** The sweep test's timeout in ticks: room for every variant, and a few more settings. */
	static final int TIMEOUT = 36000;

	private static final int TICKS_PER_VARIANT = 500;

	private ConfigSweepBudget() {
	}

	/** Ticks to give each variant. Throws before anything is changed if the variants cannot all finish inside {@link #TIMEOUT}. */
	static int ticksPerVariant(int variants) {
		if ((long) (variants + 1) * TICKS_PER_VARIANT > TIMEOUT)
			throw new IllegalStateException(variants + " variants at " + TICKS_PER_VARIANT + " ticks do not fit in " + TIMEOUT
				+ " ticks: raise ConfigSweepBudget.TIMEOUT");
		return TICKS_PER_VARIANT;
	}
}
