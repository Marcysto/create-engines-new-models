package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.StringJoiner;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.PlateClass;

/** The Maker's Plate classes the docs name are the ones {@link PlateClass} has, so a retuned table cannot leave them behind. */
class PlateClassDocsTest {

	private static String text(String path) throws IOException {
		return Files.readString(Path.of(path))
			.replace("\r\n", "\n")
			.replaceAll("\n\s*", " ");
	}

	@Test
	void theRoadmapNamesEachClassAndWhereItStarts() throws IOException {
		StringJoiner table = new StringJoiner(", ", "Classes from ", ".");
		for (PlateClass.Tier tier : PlateClass.Tier.values())
			table.add(tier.label() + " " + tier.from);
		assertTrue(text("docs/ROADMAP-3.0.md").contains(table.toString()), "docs/ROADMAP-3.0.md should say: " + table);
	}

	@Test
	void theChangelogNamesTheClassesInOrderAndTheEndsOfTheRating() throws IOException {
		PlateClass.Tier[] all = PlateClass.Tier.values();
		StringJoiner order = new StringJoiner(", ");
		for (int i = 0; i < all.length - 1; i++)
			order.add(all[i].label());
		String classes = order + " and " + all[all.length - 1].label();
		String listing = text("docs/LISTING.md");
		assertTrue(listing.contains(classes), "docs/LISTING.md should name the classes as: " + classes);
		assertTrue(listing.contains("a rating from " + PlateClass.MIN_RATING + " to " + PlateClass.MAX_RATING), "the rating's ends");
		assertTrue(listing.contains("rates " + PlateClass.MIN_RATING) && listing.contains("rates " + PlateClass.MAX_RATING), "the two pins");
		assertTrue(listing.contains("more than " + Math.round(PlateClass.STALE_SHARE * 100) + "%"), "the stale share");
	}
}
