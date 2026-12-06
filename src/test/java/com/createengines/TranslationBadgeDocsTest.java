package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/**
 * The translation progress badges (docs/TRANSLATING.md, "Progress badges"): the README and the mod page show one badge for
 * each language in translations/languages.json and no other, each linked to its page, and CI makes and publishes them.
 */
class TranslationBadgeDocsTest {

	private static final String BADGE = "https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com"
		+ "%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2F";
	private static final String PAGE = "https://github.com/R-unic/create-engines/blob/badges/translations/";

	private static String read(String file) throws IOException {
		return Files.readString(Path.of(file), StandardCharsets.UTF_8)
			.replace("\r\n", "\n");
	}

	private static List<String> codes() throws IOException {
		return new ArrayList<>(JsonParser.parseString(read("translations/languages.json"))
			.getAsJsonObject()
			.keySet());
	}

	private static String description() throws IOException {
		Matcher description = Pattern.compile("(?s)\\n## Description\\n\\n```markdown\\n(.*?)\\n```\\n")
			.matcher(read("docs/LISTING.md"));
		assertTrue(description.find(), "docs/LISTING.md has no description");
		return description.group(1);
	}

	private static void showsEveryLanguageOnce(String where, String text) throws IOException {
		List<String> codes = codes();
		assertTrue(codes.size() >= 8, "translations/languages.json was not read: " + codes);
		for (String code : codes)
			assertEquals(1, Pattern.compile(Pattern.quote(BADGE + code + ".json)](" + PAGE + code + ".md)"))
				.matcher(text)
				.results()
				.count(), where + " should show the badge of " + code + " once, linked to its page");
		Matcher shown = Pattern.compile(Pattern.quote(BADGE) + "([^.]*)\\.json")
			.matcher(text);
		while (shown.find())
			assertTrue(codes.contains(shown.group(1)), where + " shows a badge for a language the table lacks: " + shown.group(1));
	}

	@Test
	void theReadmeShowsEveryLanguage() throws IOException {
		showsEveryLanguageOnce("README.md", read("README.md"));
	}

	@Test
	void theModPageShowsEveryLanguage() throws IOException {
		showsEveryLanguageOnce("The description in docs/LISTING.md", description());
	}

	@Test
	void theBadgesAreMadeAndPublishedByCi() throws IOException {
		String workflow = read(".github/workflows/translations.yml");
		assertTrue(workflow.contains("tools/translate.py --badges"));
		assertTrue(workflow.contains("scripts/publish-translation-badges.sh"));
		assertTrue(workflow.contains("refs/heads/master"), "badges are published from master only");
		String script = read("scripts/publish-translation-badges.sh");
		assertTrue(script.contains("$tree/translations") && !script.contains("$tree/compat"),
			"the script must touch only its own folder of the badges branch");
	}
}
