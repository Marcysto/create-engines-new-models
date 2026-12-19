package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * The pages that describe the code as it is name a member of a class as {@code Class.member} in backticks. Where the class is
 * one of ours, the member is in its file: a method that is moved or renamed takes its mentions with it. The roadmaps, release
 * records and the advancement page are dated history and are not read.
 */
class DocsMembersTest {

	private static final List<String> PAGES = List.of("README.md", "docs/DESIGN.md", "docs/SMOKE.md", "docs/STABILITY.md",
		"docs/ADDONS.md", "docs/API.md", "docs/COMPAT.md", "docs/COMPATIBILITY.md", "docs/DATA.md", "docs/INTEGRATIONS.md",
		"docs/PACKS.md", "docs/SOUND-FIT.md", "docs/WEAR.md", "docs/BALANCE-SWEEP.md", "docs/REFINING_BALANCE.md", "docs/HANDMADE-MODELS.md");
	private static final Pattern MEMBER = Pattern.compile("`([A-Z]\\w+)\\.(\\w+)(?:\\([^`]*\\))?`");

	/** Every source file's text by its class name. Two files of one name are read as one. */
	private static Map<String, String> sources() throws IOException {
		Map<String, String> found = new TreeMap<>();
		for (String root : new String[] { "src", "sim/src" })
			try (Stream<Path> files = Files.walk(Path.of(root))) {
				for (Path file : (Iterable<Path>) files.filter(p -> p.toString()
					.endsWith(".java"))::iterator)
					found.merge(file.getFileName()
						.toString()
						.replace(".java", ""), Files.readString(file), String::concat);
			}
		// The name a KubeJS script knows this one by, which is also the mod's main class
		found.merge("CreateEngines", found.get("CreateEnginesBinding"), String::concat);
		return found;
	}

	@Test
	void everyMemberTheDocsNameIsInItsClass() throws IOException {
		Map<String, String> sources = sources();
		TreeSet<String> gone = new TreeSet<>();
		int seen = 0;
		for (String page : PAGES) {
			Matcher member = MEMBER.matcher(Files.readString(Path.of(page)));
			while (member.find()) {
				String source = sources.get(member.group(1));
				if (source == null)
					continue;
				seen++;
				if (!Pattern.compile("\\b" + member.group(2) + "\\b")
					.matcher(source)
					.find())
					gone.add(page + ": " + member.group(1) + "." + member.group(2));
			}
		}
		assertTrue(seen > 200, "the scan of the docs found only " + seen + " members");
		assertEquals(new TreeSet<String>(), gone, "the docs name members that are not there any more");
	}
}
