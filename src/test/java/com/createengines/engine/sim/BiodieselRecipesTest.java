package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Biodiesel from plant oil, bone meal and either alcohol: the same diesel and glycerin out, ethanol's 17 mB or methanol's 20. */
class BiodieselRecipesTest {

	private static final Path DATA = Path.of("src/main/resources/data/create_engines/recipe/mixing");

	private static JsonObject read(String file) throws IOException {
		try (Reader in = Files.newBufferedReader(DATA.resolve(file))) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	private static void checkRoute(String file, String alcohol, int amount) throws IOException {
		JsonObject recipe = read(file);
		assertEquals("create:mixing", recipe.get("type").getAsString());
		assertEquals("heated", recipe.get("heat_requirement").getAsString());
		JsonArray in = recipe.getAsJsonArray("ingredients");
		assertEquals(3, in.size());
		assertEquals("create_engines:plant_oil", in.get(0).getAsJsonObject().get("fluid").getAsString());
		assertEquals(250, in.get(0).getAsJsonObject().get("amount").getAsInt());
		assertEquals("create_engines:" + alcohol, in.get(1).getAsJsonObject().get("fluid").getAsString());
		assertEquals(amount, in.get(1).getAsJsonObject().get("amount").getAsInt());
		assertEquals("minecraft:bone_meal", in.get(2).getAsJsonObject().get("item").getAsString());
		JsonArray out = recipe.getAsJsonArray("results");
		assertEquals("create_engines:diesel", out.get(0).getAsJsonObject().get("id").getAsString());
		assertEquals(300, out.get(0).getAsJsonObject().get("amount").getAsInt());
		assertEquals("create_engines:glycerin", out.get(1).getAsJsonObject().get("id").getAsString());
		assertEquals(50, out.get(1).getAsJsonObject().get("amount").getAsInt());
	}

	@Test
	void ethanolBiodieselIsAsItWas() throws IOException {
		checkRoute("biodiesel.json", "ethanol", 17);
	}

	@Test
	void methanolBiodieselMakesTheSameForAFewMoreMillibuckets() throws IOException {
		checkRoute("biodiesel_methanol.json", "methanol", 20);
	}
}
