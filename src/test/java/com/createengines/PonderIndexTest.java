package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Every item the mod adds opens a Ponder page: pressing W over it in the inventory shows what it is for. Until 2.9 the Riveted,
 * Louvred and Window casings opened nothing though plain Engine Casing did. An item made only as a step of a sequenced assembly
 * ({@code INCOMPLETE_}) is not one a player looks up, and is left out.
 */
class PonderIndexTest {

	private static final Path REGISTRY = Path.of("src/main/java/com/createengines/registry");
	private static final Path PLUGIN = Path.of("src/main/java/com/createengines/ponder/CEPonderPlugin.java");
	/** A registry entry: its type and its constant name. */
	private static final Pattern ENTRY = Pattern.compile("^(\\w+)<.*?>\\s+([A-Z][A-Z0-9_]+)\\s*=", Pattern.DOTALL);

	@Test
	void everyItemOpensAPonderPage() throws IOException {
		String plugin = Files.readString(PLUGIN, StandardCharsets.UTF_8);
		List<String> items = new ArrayList<>();
		List<String> missing = new ArrayList<>();
		try (Stream<Path> files = Files.list(REGISTRY)) {
			for (Path file : files.sorted()
				.toList()) {
				String[] chunks = Files.readString(file, StandardCharsets.UTF_8)
					.split("public static final ");
				for (int i = 1; i < chunks.length; i++) {
					Matcher entry = ENTRY.matcher(chunks[i]);
					if (!entry.find())
						continue;
					String body = chunks[i].split(";")[0];
					boolean item = entry.group(1)
						.equals("ItemEntry") || entry.group(1)
						.equals("BlockEntry") && body.contains(".item(");
					String name = entry.group(2);
					if (!item || name.startsWith("INCOMPLETE_"))
						continue;
					items.add(name);
					boolean named = Pattern.compile("\\." + name + "\\b")
						.matcher(plugin)
						.find() || plugin.contains("asResource(\"" + name.toLowerCase(Locale.ROOT) + "\")");
					if (!named)
						missing.add(file.getFileName() + " " + name);
				}
			}
		}
		assertTrue(items.size() > 60, "found only " + items.size() + " items: the pattern no longer reads the registry");
		assertTrue(missing.isEmpty(), "items with no Ponder page (add them to a page in CEPonderPlugin): " + missing);
	}
}
