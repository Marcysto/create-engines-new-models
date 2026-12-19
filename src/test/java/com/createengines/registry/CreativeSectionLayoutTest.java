package com.createengines.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CreativeSectionLayoutTest {

	@Test
	void eachSectionStartsUnderAHeaderRow() {
		// Ten items of section 0 and one of section 2: section 1 has nothing, so no header
		List<Integer> sections = new ArrayList<>();
		for (int i = 0; i < 10; i++)
			sections.add(0);
		sections.add(2);
		CreativeSectionLayout layout = CreativeSectionLayout.of(sections);

		assertEquals(Map.of(0, 0, 3, 2), layout.headers());
		for (int slot = 0; slot < 9; slot++)
			assertEquals(CreativeSectionLayout.EMPTY, layout.slots()
				.get(slot));
		assertEquals(0, layout.slots()
			.get(9));
		assertEquals(9, layout.slots()
			.get(18));
		for (int slot = 19; slot < 36; slot++)
			assertEquals(CreativeSectionLayout.EMPTY, layout.slots()
				.get(slot));
		assertEquals(10, layout.slots()
			.get(36));
		assertEquals(37, layout.slots()
			.size());
	}

	@Test
	void everyItemKeepsExactlyOneSlot() {
		CreativeSectionLayout layout = CreativeSectionLayout.of(List.of(3, 0, 3, 0));
		assertEquals(List.of(1, 3, 0, 2), layout.slots()
			.stream()
			.filter(slot -> slot != CreativeSectionLayout.EMPTY)
			.toList());
	}

	@Test
	void firstRowMatchesTheScreensScrolling() {
		assertEquals(0, CreativeSectionLayout.firstRow(0, 30));
		assertEquals(0, CreativeSectionLayout.firstRow(1, 30));
		assertEquals(5, CreativeSectionLayout.firstRow(1, 90));
		assertEquals(3, CreativeSectionLayout.firstRow(0.5F, 91));
	}

	@Test
	void everySectionAndOtherHaveTheirOwnTitle() {
		int other = CECreativeOrder.sections()
			.size();
		assertEquals(other, CECreativeOrder.sectionOf("some_new_item"));
		assertTrue(CECreativeOrder.titleKey(other)
			.endsWith("." + CECreativeOrder.OTHER));
		assertEquals("itemGroup.create_engines.section.engine", CECreativeOrder.titleKey(CECreativeOrder.sectionOf("crankshaft")));
	}
}
