package com.createengines.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Where the items of the creative tab go once each section has a header of its own: an empty row for the header, then the
 * section's items, the last row of them padded out so the next header starts a row.
 *
 * @param slots   for each slot of the padded list, the index of the item it holds in the list laid out, or {@link #EMPTY}
 * @param headers for each header row, by its row number, the section it titles
 */
public record CreativeSectionLayout(List<Integer> slots, Map<Integer, Integer> headers) {

	public static final int EMPTY = -1;
	public static final int COLUMNS = 9;
	public static final int ROWS_SHOWN = 5;

	/**
	 * @param sections the section of each item, in the list's order. Items of a section are gathered under one header and
	 *                 keep their order; a section with no items gets no header.
	 */
	public static CreativeSectionLayout of(List<Integer> sections) {
		Map<Integer, List<Integer>> bySection = new TreeMap<>();
		for (int i = 0; i < sections.size(); i++)
			bySection.computeIfAbsent(sections.get(i), key -> new ArrayList<>())
				.add(i);
		List<Integer> slots = new ArrayList<>();
		Map<Integer, Integer> headers = new TreeMap<>();
		bySection.forEach((section, items) -> {
			while (slots.size() % COLUMNS != 0)
				slots.add(EMPTY);
			headers.put(slots.size() / COLUMNS, section);
			for (int i = 0; i < COLUMNS; i++)
				slots.add(EMPTY);
			slots.addAll(items);
		});
		return new CreativeSectionLayout(slots, headers);
	}

	/** The first row on screen at this scroll position, as the creative screen itself works it out. */
	public static int firstRow(float scroll, int slotCount) {
		int hidden = (slotCount + COLUMNS - 1) / COLUMNS - ROWS_SHOWN;
		return Math.max((int) (scroll * hidden + 0.5F), 0);
	}
}
