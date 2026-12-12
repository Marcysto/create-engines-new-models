package com.createengines.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CECreativeOrderTest {

	@Test
	void everyPathAppearsOnce() {
		Set<String> seen = new HashSet<>();
		for (String path : CECreativeOrder.order())
			assertTrue(seen.add(path), path + " is listed twice");
	}

	@Test
	void groupsComeInOrder() {
		assertTrue(CECreativeOrder.rank("crankshaft") < CECreativeOrder.rank("piston"));
		assertTrue(CECreativeOrder.rank("piston") < CECreativeOrder.rank("engine_casing"));
		assertTrue(CECreativeOrder.rank("muffler") < CECreativeOrder.rank("radiator"));
		assertTrue(CECreativeOrder.rank("gasoline_bucket") < CECreativeOrder.rank("blueprint"));
	}

	@Test
	void sectionsAreCoarse() {
		for (CECreativeOrder.Section section : CECreativeOrder.sections())
			assertTrue(section.items()
				.size() >= 10, section.key() + " is too small for a header of its own");
	}

	@Test
	void unplacedItemGoesLast() {
		assertEquals(CECreativeOrder.order().size(), CECreativeOrder.rank("some_new_item"));
		assertTrue(CECreativeOrder.rank("some_new_item") > CECreativeOrder.rank("creative_service_kit"));
	}
}
