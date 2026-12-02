package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

/**
 * The translations that ship in the jar ({@code src/main/resources/.../lang}, written by {@code tools/translate.py}; see
 * docs/TRANSLATING.md) are read offline here: every key exists in the English, no value is empty, and every argument of the
 * English is in the translation, no more and no fewer. A line that fails any of these would show the wrong text or a
 * "Format error" in game. The harness checks the same before it writes; this is the build's own guard on the committed files.
 */
class TranslationFilesTest {

	private static final Path ENGLISH = Path.of("src/generated/resources/assets/create_engines/lang/en_us.json");
	private static final Path TRANSLATED_DIR = Path.of("src/main/resources/assets/create_engines/lang");
	private static final Pattern ARGUMENT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%])");

	private static Map<String, String> read(Path file) throws IOException {
		return new Gson().fromJson(Files.readString(file, StandardCharsets.UTF_8), new TypeToken<TreeMap<String, String>>() {
		}.getType());
	}

	private static List<String> arguments(String text) {
		List<String> found = new ArrayList<>();
		Matcher m = ARGUMENT.matcher(text);
		while (m.find())
			found.add(m.group());
		found.sort(null);
		return found;
	}

	@Test
	void everyTranslatedLineMatchesItsEnglish() throws IOException {
		if (!Files.isDirectory(TRANSLATED_DIR))
			return;
		Map<String, String> english = read(ENGLISH);
		List<String> bad = new ArrayList<>();
		try (Stream<Path> files = Files.list(TRANSLATED_DIR)) {
			for (Path file : files.filter(p -> p.toString()
				.endsWith(".json"))
				.sorted()
				.toList()) {
				read(file).forEach((key, value) -> {
					String name = file.getFileName() + ": " + key;
					String source = english.get(key);
					if (source == null)
						bad.add(name + " is not a key of the English");
					else if (value == null || value.isBlank())
						bad.add(name + " is empty");
					else if (!arguments(source).equals(arguments(value)))
						bad.add(name + " has arguments " + arguments(value) + ", the English has " + arguments(source));
				});
			}
		}
		assertTrue(bad.isEmpty(), "Translated lines that do not match the English (run python tools/translate.py --check): " + bad);
	}
}
