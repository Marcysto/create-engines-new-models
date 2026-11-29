package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The list of compatibility checks: how a line reads, what is refused, and the page made from it. */
class CompatCatalogTest {

	private static final List<String> LIST = List.of("# a comment", "", "[a] Mod A", "[b] Mod B", "[c] Nothing listed",
		"a.works | it works", "a.gap | it should | gap: because: of this", "b.seen | seen | known: by hand",
		"b.never | never | untested: no run");

	@Test
	void aLineReadsAsACheck() {
		var catalog = CompatCatalog.parse(LIST);
		assertEquals(CompatCatalog.Kind.WORKS, catalog.get("a.works")
			.kind());
		var gap = catalog.get("a.gap");
		assertEquals(CompatCatalog.Kind.GAP, gap.kind());
		assertEquals("because: of this", gap.why());
		assertEquals("a", gap.mod());
		assertTrue(gap.tested());
		assertFalse(catalog.get("b.seen")
			.tested());
		assertEquals(CompatCatalog.Kind.UNTESTED, catalog.get("b.never")
			.kind());
		assertEquals(4, catalog.all()
			.size());
		assertEquals(2, catalog.of("b")
			.size());
		assertNull(catalog.get("a.nothing"));
	}

	@Test
	void aLineThatSaysTooLittleOrTooMuchIsRefused() {
		for (String bad : new String[] {"a.x", "a.x | y | gap: z | more", "A.X | y", "noDot | y", "a.x |  ",
			"a.x | y | broken: z", "a.x | y | gap:", "a.x | y | gap", "[a]", "[] Name"})
			assertThrows(IllegalArgumentException.class, () -> CompatCatalog.parse(List.of("[a] Mod A", bad)), bad);
		assertThrows(IllegalArgumentException.class,
			() -> CompatCatalog.parse(List.of("[a] Mod A", "a.x | y", "a.x | z")), "listed twice");
		assertThrows(IllegalArgumentException.class, () -> CompatCatalog.parse(List.of("a.x | y")), "an unnamed mod");
	}

	@Test
	void thePageSaysWhatWorksAndWhatDoesNot(@TempDir Path temp) throws IOException {
		Path file = temp.resolve("list.txt");
		Files.write(file, LIST);
		String page = CompatCatalog.read(file)
			.markdown();
		assertTrue(page.contains("## Mod A\n\n1 known gap.\n"), page);
		assertTrue(page.contains("| ✅ | it works |  |"), page);
		assertTrue(page.contains("| ❌ | it should | because: of this |"), page);
		assertTrue(page.contains("| ❌ | seen | by hand (no automated test) |"), page);
		assertTrue(page.contains("| ❔ | never | no run |"), page);
		assertFalse(page.contains("Nothing listed"), "a mod with no check has no section");
		String two = CompatCatalog.parse(List.of("[a] A", "a.x | y | gap: z", "a.w | v | gap: u", "[b] B",
			"b.x | y", "[c] C", "c.x | y | untested: z"))
			.markdown();
		assertTrue(two.contains("2 known gaps.") && two.contains("No known gap.\n")
			&& two.contains("No known gap, and not everything is tested."), two);
	}
}
