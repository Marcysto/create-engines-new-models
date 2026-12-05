package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The figures of the methanol synthesis chain (2.8): dry-distilled logs, wood liquor, and the column route that needs a bed and compression. */
class MethanolSynthesisRecipesTest {

	private static final Path DATA = Path.of("src/main/resources/data/create_engines/recipe");

	private static JsonObject read(String file) throws IOException {
		try (Reader in = Files.newBufferedReader(DATA.resolve(file))) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	@Test
	void sixLogsAndNoWaterMakeFiveHundredOfLiquorAndACharcoalSuperheated() throws IOException {
		JsonObject recipe = read("mixing/wood_liquor.json");
		assertEquals("superheated", recipe.get("heat_requirement").getAsString());
		JsonArray in = recipe.getAsJsonArray("ingredients");
		assertEquals(6, in.size());
		for (var element : in)
			assertEquals("minecraft:logs_that_burn", element.getAsJsonObject().get("tag").getAsString(), "logs only, so it never takes the water-and-logs methanol recipe's inputs");
		JsonArray out = recipe.getAsJsonArray("results");
		assertEquals("create_engines:wood_liquor", out.get(0).getAsJsonObject().get("id").getAsString());
		assertEquals(500, out.get(0).getAsJsonObject().get("amount").getAsInt());
		assertEquals("minecraft:charcoal", out.get(1).getAsJsonObject().get("id").getAsString());
	}

	@Test
	void theWaterAndLogsMethanolRecipesAreStillTheCrudeRoute() throws IOException {
		JsonObject basin = read("mixing/methanol.json");
		assertEquals(10, basin.getAsJsonArray("results").get(0).getAsJsonObject().get("amount").getAsInt());
		JsonObject column = read("refining/methanol.json");
		assertEquals("minecraft:water", column.getAsJsonObject("feed").get("fluid").getAsString());
		assertEquals(264, column.getAsJsonObject("product").get("amount").getAsInt());
	}

	@Test
	void liquorSynthesisIsSuperheatedSlowCompressedAndNeedsABedButNoCatalystItem() throws IOException {
		JsonObject recipe = read("refining/methanol_synthesis.json");
		assertEquals("create_engines:wood_liquor", recipe.getAsJsonObject("feed").get("fluid").getAsString());
		assertEquals(1000, recipe.getAsJsonObject("feed").get("amount").getAsInt());
		assertEquals("create_engines:methanol", recipe.getAsJsonObject("product").get("id").getAsString());
		assertEquals(280, recipe.getAsJsonObject("product").get("amount").getAsInt());
		assertEquals("superheated", recipe.get("heat").getAsString());
		assertEquals(0.5, recipe.get("speed").getAsDouble(), 0);
		assertTrue(recipe.get("compression").getAsBoolean());
		assertTrue(recipe.get("bed").getAsBoolean());
		assertTrue(!recipe.has("catalyst"), "the bed is the catalyst");
	}

	@Test
	void theCatalystSectionIsACoveredSectionAndZincRepacksIt() throws IOException {
		JsonObject recipe = read("catalyst_section.json");
		assertEquals("create_engines:catalyst_section", recipe.getAsJsonObject("result").get("id").getAsString());
		assertTrue(recipe.toString().contains("create_engines:column_section"), "made from a Column Section");
		assertTrue(recipe.toString().contains("create:zinc_ingot") && recipe.toString().contains("create:copper_sheet"));
	}
}
