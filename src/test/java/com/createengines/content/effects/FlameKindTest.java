package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.FuelSpec;

/** How each fuel's fire looks where it leaves an engine: the kinds, which fuel is which, and that the usual one is the old flame. */
class FlameKindTest {

	@Test
	void everyBuiltInFuelHasTheLookOfItsFamily() {
		assertSame(FlameKind.GASOLINE, FlameKind.of(FuelSpec.GASOLINE));
		assertSame(FlameKind.GASOLINE, FlameKind.of(FuelSpec.NAPHTHA));
		assertSame(FlameKind.ETHANOL, FlameKind.of(FuelSpec.ETHANOL));
		assertSame(FlameKind.METHANOL, FlameKind.of(FuelSpec.METHANOL));
		assertSame(FlameKind.KEROSENE, FlameKind.of(FuelSpec.KEROSENE));
		for (FuelSpec diesel : new FuelSpec[] {FuelSpec.DIESEL, FuelSpec.PLANT_OIL, FuelSpec.BIODIESEL})
			assertSame(FlameKind.DIESEL, FlameKind.of(diesel));
	}

	@Test
	void aFuelThatIsNotKnownBurnsTheOldOrange() {
		assertSame(FlameKind.GASOLINE, FlameKind.of(null));
		assertTrue(FlameKind.GASOLINE.usual());
		for (FlameKind kind : FlameKind.values())
			assertEquals(kind == FlameKind.GASOLINE, kind.usual());
	}

	@Test
	void aPackFuelBurnsLikeTheBuiltInFuelItResembles() {
		// A clean, charge-cooling fuel is an alcohol, the more it cools the more it is methanol; a sooty one with no spark is a diesel
		assertSame(FlameKind.ETHANOL, FlameKind.of(new FuelSpec(27, 3.4, 1, 1, 0.05, 0)));
		assertSame(FlameKind.METHANOL, FlameKind.of(new FuelSpec(22, 3.8, 0.8, 1, 0.2, 0)));
		assertSame(FlameKind.DIESEL, FlameKind.of(new FuelSpec(36, 1.5, 1.7)));
		assertSame(FlameKind.GASOLINE, FlameKind.of(new FuelSpec(40, 2.7, 1.5)));
	}

	@Test
	void theUsualKindIsTheOldFlameAndNumbers() {
		FlameKind usual = FlameKind.GASOLINE;
		for (float life : new float[] {0, 0.25f, 0.5f, 0.8f, 1})
			assertArrayEquals(FlameMotion.flameColour(life), usual.colour(life), 0f);
		assertEquals(0xFFB848, usual.lickFrom());
		assertEquals(0xE03000, usual.lickTo());
		assertEquals(0xFFE0A0, usual.flashFrom());
		assertEquals(0xFF9828, usual.bloomFrom());
		assertEquals(1f, usual.strength(), 0);
		assertEquals(1f, usual.reach(), 0);
		assertEquals(1f, usual.sparkShare(), 0);
		assertEquals(1f, usual.smokiness(), 0);
	}

	@Test
	void everyKindLooksDifferentFromTheOthers() {
		FlameKind[] kinds = FlameKind.values();
		for (int a = 0; a < kinds.length; a++)
			for (int b = a + 1; b < kinds.length; b++) {
				assertFalse(java.util.Arrays.equals(kinds[a].colour(0), kinds[b].colour(0)), kinds[a] + " and " + kinds[b] + " start the same");
				assertFalse(java.util.Arrays.equals(kinds[a].colour(0.5f), kinds[b].colour(0.5f)), kinds[a] + " and " + kinds[b] + " cool the same");
				assertNotEquals(kinds[a].flashFrom(), kinds[b].flashFrom());
			}
	}

	@Test
	void methanolIsTheFaintestAndSparkestAndCleanestWhileDieselIsTheDirtiest() {
		for (FlameKind other : new FlameKind[] {FlameKind.GASOLINE, FlameKind.ETHANOL, FlameKind.DIESEL, FlameKind.KEROSENE}) {
			assertTrue(FlameKind.METHANOL.strength() < other.strength(), "dimmer than " + other);
			assertTrue(FlameKind.METHANOL.sparkShare() < other.sparkShare(), "fewer sparks than " + other);
			assertTrue(FlameKind.METHANOL.smokiness() < other.smokiness(), "less smoke than " + other);
		}
		for (FlameKind other : new FlameKind[] {FlameKind.GASOLINE, FlameKind.ETHANOL, FlameKind.METHANOL, FlameKind.KEROSENE})
			assertTrue(FlameKind.DIESEL.smokiness() > other.smokiness() - 1e-9, "dirtier than " + other);
	}

	@Test
	void methanolsFlameIsBluerThanItIsRedAndDieselsIsRedderThanItIsBlue() {
		float[] methanol = FlameKind.METHANOL.colour(0.5f);
		assertTrue(methanol[2] > methanol[0], "blue over red");
		float[] diesel = FlameKind.DIESEL.colour(0.5f);
		assertTrue(diesel[0] > diesel[2], "red over blue");
		for (FlameKind kind : FlameKind.values())
			for (float life : new float[] {0, 0.3f, 0.6f, 1})
				for (float part : kind.colour(life))
					assertTrue(part >= 0 && part <= 1, kind + " at " + life + ": " + part);
	}

	@Test
	void aNumberThatIsNoKindIsTheUsualOne() {
		assertSame(FlameKind.GASOLINE, FlameKind.byOrdinal(-1));
		assertSame(FlameKind.GASOLINE, FlameKind.byOrdinal(99));
		for (FlameKind kind : FlameKind.values())
			assertSame(kind, FlameKind.byOrdinal(kind.ordinal()));
	}
}
