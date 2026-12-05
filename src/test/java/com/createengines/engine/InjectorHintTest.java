package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The goggle hint for a lean charge the injector, not the metering, is to blame for. */
class InjectorHintTest {

	private static InjectorHint maf(double capped, boolean precision, boolean assist, boolean flat) {
		return InjectorHint.of(true, capped, 0.7, 1, 1, precision, true, assist, flat);
	}

	@Test
	void aMafShotWithinTheLimitSaysNothing() {
		assertEquals(InjectorHint.NONE, maf(0, false, false, false));
		assertEquals(InjectorHint.NONE, maf(InjectorHint.CAPPED - 0.001, false, false, false));
	}

	@Test
	void aCappedMafShotSuggestsWhatIsNotFittedYet() {
		assertEquals(InjectorHint.PRECISION_OR_ASSIST, maf(0.2, false, false, false));
		assertEquals(InjectorHint.ASSIST, maf(0.2, true, false, false));
		assertEquals(InjectorHint.PRECISION, maf(0.2, false, true, false));
		assertEquals(InjectorHint.FULL, maf(0.2, true, true, false));
		assertEquals(InjectorHint.PRECISION_OR_ASSIST, maf(InjectorHint.CAPPED, false, false, false));
	}

	@Test
	void anAssistWithNoChargeIsToldToBePowered() {
		assertEquals(InjectorHint.ASSIST_CHARGE, maf(0.2, false, true, true));
		assertEquals(InjectorHint.ASSIST_CHARGE, maf(0.2, true, true, true));
	}

	@Test
	void aPrecisionInjectorTheBalanceMakesWorthlessIsNotSuggested() {
		assertEquals(InjectorHint.ASSIST, InjectorHint.of(true, 0.2, 0.7, 1, 1, false, false, false, false));
		assertEquals(InjectorHint.FULL, InjectorHint.of(true, 0.2, 0.7, 1, 1, false, false, true, false));
	}

	@Test
	void withoutAMafOnlyALeanShotAtTheTopSettingAndWideOpenGetsAHint() {
		assertEquals(InjectorHint.METERING_TOP, InjectorHint.of(false, 0, 0.7, 2, 1, false, true, false, false));
		// Not at the top: more metering is the fix, as the goggles already say
		assertEquals(InjectorHint.NONE, InjectorHint.of(false, 0, 0.7, 1.9, 1, false, true, false, false));
		// Balanced or rich
		assertEquals(InjectorHint.NONE, InjectorHint.of(false, 0, 0.8, 2, 1, false, true, false, false));
		assertEquals(InjectorHint.NONE, InjectorHint.of(false, 0, 1.2, 2, 1, false, true, false, false));
		// Nothing injected
		assertEquals(InjectorHint.NONE, InjectorHint.of(false, 0, 0, 2, 1, false, true, false, false));
		// A part-shut rack or throttle is what leaned it
		assertEquals(InjectorHint.NONE, InjectorHint.of(false, 0, 0.7, 2, 0.5, false, true, false, false));
	}

	@Test
	void noModelNoHint() {
		assertEquals(InjectorHint.NONE, InjectorHint.of(null));
	}

	@Test
	void everyHintHasItsOwnKey() {
		assertEquals("goggles.injector_limit.assist_charge", InjectorHint.ASSIST_CHARGE.key());
		assertEquals(InjectorHint.values().length, java.util.Arrays.stream(InjectorHint.values())
			.map(InjectorHint::key)
			.distinct()
			.count());
	}
}
