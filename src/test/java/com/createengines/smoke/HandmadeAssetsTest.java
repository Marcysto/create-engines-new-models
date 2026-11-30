package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * The list of hand-made assets ({@code tools/handmade.txt}, read by {@code tools/handmade.py}) matches the files: every
 * line names something that is there, every model Blockbench exported is on it (an unlisted one would be generated over,
 * or stop the generator), and every texture of this mod that a hand-made model asks for exists. See
 * docs/HANDMADE-MODELS.md.
 */
class HandmadeAssetsTest {

	private static final Path ASSETS = Path.of("src/main/resources/assets/create_engines");
	private static final Path LIST = Path.of("tools/handmade.txt");

	private static List<String> entries() throws IOException {
		return Files.readAllLines(LIST)
			.stream()
			.map(line -> line.split("#", 2)[0].strip())
			.filter(line -> !line.isEmpty())
			.toList();
	}

	/** As in handmade.py: {@code *} stands for any run of characters, everything else for itself. */
	private static Pattern pattern(String entry) {
		return Pattern.compile(Stream.of(entry.split("\\*", -1))
			.map(Pattern::quote)
			.collect(Collectors.joining(".*")));
	}

	private static List<String> assets() throws IOException {
		try (Stream<Path> files = Files.walk(ASSETS)) {
			return files.filter(Files::isRegularFile)
				.map(file -> ASSETS.relativize(file)
					.toString()
					.replace('\\', '/'))
				.sorted()
				.toList();
		}
	}

	private static boolean listed(List<String> entries, String asset) {
		return entries.stream()
			.anyMatch(entry -> pattern(entry).matcher(asset)
				.matches());
	}

	private static JsonObject model(String asset) throws IOException {
		return JsonParser.parseString(Files.readString(ASSETS.resolve(asset)))
			.getAsJsonObject();
	}

	/** This mod's textures a model or its composite children name, as asset paths. */
	private static List<String> textures(JsonObject model) {
		List<String> out = new ArrayList<>();
		if (model.has("textures"))
			for (Map.Entry<String, JsonElement> texture : model.getAsJsonObject("textures")
				.entrySet()) {
				String id = texture.getValue()
					.getAsString();
				if (id.startsWith("create_engines:"))
					out.add("textures/" + id.substring("create_engines:".length()) + ".png");
			}
		if (model.has("children"))
			for (Map.Entry<String, JsonElement> child : model.getAsJsonObject("children")
				.entrySet())
				out.addAll(textures(child.getValue()
					.getAsJsonObject()));
		return out;
	}

	@Test
	void everyListedLineNamesAFile() throws IOException {
		List<String> assets = assets();
		assertEquals(List.of(), entries().stream()
			.filter(entry -> assets.stream()
				.noneMatch(asset -> pattern(entry).matcher(asset)
					.matches()))
			.toList(), "lines of " + LIST + " that match no file under " + ASSETS);
	}

	@Test
	void everyBlockbenchExportIsListed() throws IOException {
		List<String> entries = entries();
		List<String> unlisted = new ArrayList<>();
		for (String asset : assets())
			if (asset.startsWith("models/") && asset.endsWith(".json") && model(asset).has("credit") && !listed(entries, asset))
				unlisted.add(asset);
		assertEquals(List.of(), unlisted, "add these to " + LIST + " so the generators leave them alone");
	}

	@Test
	void everyTextureAHandMadeModelNamesExists() throws IOException {
		List<String> entries = entries();
		List<String> missing = new ArrayList<>();
		for (String asset : assets())
			if (asset.startsWith("models/") && asset.endsWith(".json") && listed(entries, asset))
				for (String texture : textures(model(asset)))
					if (!Files.exists(ASSETS.resolve(texture)))
						missing.add(asset + " -> " + texture);
		assertEquals(List.of(), missing, "hand-made models name textures that are not there");
	}

	@Test
	void aStarStandsForAnyRunAndNothingElseIsSpecial() {
		assertEquals(true, listed(List.of("models/block/turbo/*"), "models/block/turbo/a/b.json"));
		assertEquals(false, listed(List.of("models/block/turbo/*"), "models/block/turbo_port/b.json"));
		assertEquals(false, listed(List.of("textures/a.png"), "textures/aXpng"));
	}
}
