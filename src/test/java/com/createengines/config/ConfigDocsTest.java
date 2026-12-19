package com.createengines.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * docs/CONFIG.md lists every setting of the two config files with its default, its range and what the config's own comment
 * says, and what each shipped preset sets. Those tables are generated from the source and the preset files and held to them
 * here, so the reference can never drift from the mod: a setting added, renamed, re-ranged or re-worded without the doc
 * fails until {@code DOCS_REGEN=1 ./gradlew test --tests "*ConfigDocsTest"} rewrites the generated blocks (the text
 * around them is written by hand and never touched).
 */
class ConfigDocsTest {

	private static final Path ROOT = Path.of("src/main/java/com/createengines/config");
	private static final Path DOC = Path.of("docs/CONFIG.md");
	private static final Path PRESETS = Path.of("src/main/resources/config_presets");
	private static final List<String> PRESET_NAMES = List.of("casual", "standard", "expert");

	private static final Pattern SETTING = Pattern.compile(
		"value\\(\"([\\w.]+)\",\\s*builder\\.comment\\((.*?)\\)\\s*\\.(defineInRange|defineEnum|define)\\(\"(\\w+)\",\\s*([^;]*?)\\)\\);",
		Pattern.DOTALL);
	private static final Pattern SECTION = Pattern.compile("builder\\.comment\\(([^;]*?)\\)\\s*\\.push\\(\"(\\w+)\"\\)",
		Pattern.DOTALL);
	private static final Pattern STRING = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"");

	private static String source(String file) throws IOException {
		return Files.readString(ROOT.resolve(file))
			.replace("\r\n", "\n");
	}

	private static String join(String commentArguments) {
		List<String> parts = new ArrayList<>();
		Matcher m = STRING.matcher(commentArguments);
		while (m.find())
			parts.add(m.group(1)
				.replace("\\\"", "\""));
		return String.join(" ", parts)
			.replace("|", "\\|");
	}

	private static String settingsBlock(String source, String file) {
		Map<String, String> intro = new LinkedHashMap<>();
		Matcher sections = SECTION.matcher(source);
		while (sections.find())
			intro.put(sections.group(2), join(sections.group(1)));
		StringBuilder out = new StringBuilder();
		String current = null;
		Matcher m = SETTING.matcher(source);
		int found = 0;
		while (m.find()) {
			found++;
			String path = m.group(1);
			String section = path.substring(0, path.indexOf('.'));
			if (!section.equals(current)) {
				if (current != null)
					out.append('\n');
				current = section;
				out.append("### `[").append(section).append("]`\n\n");
				if (intro.containsKey(section))
					out.append(intro.get(section)).append("\n\n");
				out.append("| Setting | Default | Range | What it does |\n|---|---|---|---|\n");
			}
			String[] args = m.group(5).split(",");
			boolean ranged = m.group(3).equals("defineInRange");
			boolean named = m.group(3).equals("defineEnum");
			String shown = named ? args[0].trim().substring(args[0].trim().lastIndexOf('.') + 1) : args[0].trim();
			out.append("| `").append(m.group(4)).append("` | `").append(shown).append("` | ")
				.append(ranged ? args[1].trim() + " to " + args[2].trim() : named ? "one of the names in the description" : "on or off")
				.append(" | ")
				.append(join(m.group(2))).append(" |\n");
		}
		long declared = Pattern.compile("value\\(\"").matcher(source).results().count();
		assertEquals(declared, found, "the scan of " + file + " skipped a setting it should have read");
		assertTrue(found > 0, file + ": no settings found");
		return out.toString().stripTrailing();
	}

	private static Map<String, Map<String, String>> preset(String name) throws IOException {
		Map<String, Map<String, String>> tables = new LinkedHashMap<>();
		String table = null;
		for (String line : Files.readAllLines(PRESETS.resolve(name + ".toml"))) {
			String t = line.strip();
			if (t.startsWith("#") || t.isEmpty())
				continue;
			if (t.startsWith("[")) {
				table = t.substring(1, t.length() - 1);
				tables.put(table, new LinkedHashMap<>());
			} else {
				String[] kv = t.split("=", 2);
				tables.get(table).put(kv[0].strip(), kv[1].strip());
			}
		}
		return tables;
	}

	private static String presetsBlock() throws IOException {
		Map<String, Map<String, Map<String, String>>> all = new LinkedHashMap<>();
		for (String name : PRESET_NAMES)
			all.put(name, preset(name));
		StringBuilder out = new StringBuilder("| Setting | casual | standard | expert |\n|---|---|---|---|\n");
		for (Map.Entry<String, Map<String, String>> table : all.get("standard").entrySet())
			for (String key : table.getValue().keySet()) {
				out.append("| `").append(table.getKey()).append('.').append(key).append("`");
				for (String name : PRESET_NAMES)
					out.append(" | `").append(all.get(name).get(table.getKey()).get(key)).append("`");
				out.append(" |\n");
			}
		return out.toString().stripTrailing();
	}

	/** Each section of the server file in its order, with the settings under it. */
	private static Map<String, List<String>> serverSections() throws IOException {
		Map<String, List<String>> sections = new LinkedHashMap<>();
		Matcher m = SETTING.matcher(source("CEConfig.java"));
		while (m.find()) {
			String path = m.group(1);
			int dot = path.indexOf('.');
			sections.computeIfAbsent(path.substring(0, dot), section -> new ArrayList<>()).add(path.substring(dot + 1));
		}
		return sections;
	}

	private static Map<String, String> sectionComments(String source) {
		Map<String, String> comments = new LinkedHashMap<>();
		Matcher m = SECTION.matcher(source);
		while (m.find())
			comments.put(m.group(2), join(m.group(1)));
		return comments;
	}

	/** Where to find what: one row a section, so a reader need not search the tables. */
	private static String indexBlock() throws IOException {
		Map<String, String> comments = sectionComments(source("CEConfig.java"));
		StringBuilder out = new StringBuilder("| Section | What is in it | Settings |\n|---|---|---|\n");
		serverSections().forEach((section, keys) -> out.append("| [`[").append(section).append("]`](#").append(section)
			.append(") | ").append(comments.get(section)).append(" | `").append(String.join("`, `", keys)).append("` |\n"));
		return out.toString().stripTrailing();
	}

	/** Which keys left which of the old sections for which new one. */
	private static String movedBlock() {
		Map<String, List<String>> rows = new LinkedHashMap<>();
		ConfigCarryOver.REGROUP.forEach((from, to) -> {
			if (!from.equals(to))
				rows.computeIfAbsent("| `[" + to.substring(0, to.indexOf('.')) + "]` | `[" + from.substring(0, from.indexOf('.'))
					+ "]` | ", row -> new ArrayList<>()).add(to.substring(to.indexOf('.') + 1));
		});
		StringBuilder out = new StringBuilder("| Now in | Was in | Settings |\n|---|---|---|\n");
		rows.forEach((row, keys) -> out.append(row).append('`').append(String.join("`, `", keys)).append("` |\n"));
		return out.toString().stripTrailing();
	}

	private static Map<String, String> generated() throws IOException {
		Map<String, String> blocks = new LinkedHashMap<>();
		blocks.put("server-index", indexBlock());
		blocks.put("server-settings", settingsBlock(source("CEConfig.java"), "CEConfig.java"));
		blocks.put("client-settings", settingsBlock(source("CEClientConfig.java"), "CEClientConfig.java"));
		blocks.put("presets", presetsBlock());
		blocks.put("moved", movedBlock());
		return blocks;
	}

	private static String begin(String name) {
		return "<!-- generated:" + name + " -->";
	}

	private static String end(String name) {
		return "<!-- /generated:" + name + " -->";
	}

	@Test
	void theScanReadsTheSettingsItShould() throws IOException {
		Map<String, String> blocks = generated();
		assertTrue(blocks.get("server-settings").contains("| `stressPerTorque` | `78.7` | 1.0 to 10000.0 |"), blocks.get("server-settings"));
		assertTrue(blocks.get("server-settings").contains("| `forcedInduction` | `true` | on or off |"), blocks.get("server-settings"));
		assertTrue(blocks.get("client-settings").contains("| `density` | `1.0` | 0.1 to 4.0 |"), blocks.get("client-settings"));
		// Photosensitive mode is opt-in: a player who never touched it sees the effects they always saw
		assertTrue(blocks.get("client-settings").contains("| `photosensitive` | `false` | on or off |"), blocks.get("client-settings"));
		assertTrue(blocks.get("presets").contains("| `fuel.fuelConsumption` | `0.6`"), blocks.get("presets"));
	}

	@Test
	void theCommentAtTheTopOfTheFileNamesEverySectionInOrder() throws IOException {
		String index = sectionComments(source("CEConfig.java")).get("meta");
		List<String> named = Pattern.compile("\\[(\\w+)\\]")
			.matcher(index)
			.results()
			.map(found -> found.group(1))
			.toList();
		assertEquals(List.copyOf(serverSections().keySet()), named, "the file's own index must list the sections it has");
	}

	@Test
	void theConfigReferenceHoldsExactlyWhatTheSourceSays() throws IOException {
		String doc = Files.readString(DOC);
		boolean crlf = doc.contains("\r\n");
		String text = doc.replace("\r\n", "\n");
		List<String> stale = new ArrayList<>();
		for (Map.Entry<String, String> block : generated().entrySet()) {
			String name = block.getKey();
			int from = text.indexOf(begin(name));
			int to = text.indexOf(end(name));
			assertTrue(from >= 0 && to > from, "docs/CONFIG.md has no " + begin(name) + " ... " + end(name) + " pair");
			String body = "\n" + block.getValue() + "\n";
			if (!text.substring(from + begin(name).length(), to).equals(body)) {
				stale.add(name);
				text = text.substring(0, from + begin(name).length()) + body + text.substring(to);
			}
		}
		if (!stale.isEmpty() && System.getenv("DOCS_REGEN") != null) {
			Files.writeString(DOC, crlf ? text.replace("\n", "\r\n") : text);
			stale.clear();
		}
		assertEquals(List.of(), stale, "docs/CONFIG.md is out of date with the source in these blocks; regenerate with DOCS_REGEN=1");
	}

	@Test
	void everyPresetNamesTheSameSettingsAsTheStandardOne() throws IOException {
		Map<String, Map<String, String>> standard = preset("standard");
		for (String name : PRESET_NAMES)
			for (String table : standard.keySet())
				assertEquals(standard.get(table).keySet(), preset(name).get(table).keySet(), name + " [" + table + "]");
	}
}
