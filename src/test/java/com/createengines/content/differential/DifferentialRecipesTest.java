package com.createengines.content.differential;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The two differentials are craftable: the Differential from brass parts, the Summing one from the Differential. */
class DifferentialRecipesTest {

	private static JsonObject recipe(String name) throws IOException {
		return JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/create_engines/recipe/" + name + ".json")))
			.getAsJsonObject();
	}

	private static String ingredient(JsonObject recipe, String key) {
		return recipe.getAsJsonObject("key").getAsJsonObject(key).get("item").getAsString();
	}

	@Test
	void centreAndSteeringAreMadeFromTheDifferential() throws IOException {
		for (String name : new String[] {"centre_differential", "steering_differential"}) {
			JsonObject recipe = recipe(name);
			assertEquals("create_engines:" + name, recipe.getAsJsonObject("result").get("id").getAsString());
			assertEquals("create_engines:differential", ingredient(recipe, "D"));
		}
	}

	@Test
	void differentialIsBrassGearing() throws IOException {
		JsonObject recipe = recipe("differential");
		assertEquals("create_engines:differential", recipe.getAsJsonObject("result").get("id").getAsString());
		assertEquals("create:brass_casing", ingredient(recipe, "K"));
		assertEquals("create:large_cogwheel", ingredient(recipe, "G"));
		assertEquals("create:cogwheel", ingredient(recipe, "C"));
	}

	@Test
	void torsenDifferentialIsBuiltFromTheDifferential() throws IOException {
		JsonObject recipe = recipe("torsen_differential");
		assertEquals("create_engines:torsen_differential", recipe.getAsJsonObject("result").get("id").getAsString());
		assertEquals("create_engines:differential", ingredient(recipe, "D"));
		assertEquals("create:precision_mechanism", ingredient(recipe, "M"));
	}

	@Test
	void summingDifferentialIsBuiltFromTheDifferential() throws IOException {
		JsonObject recipe = recipe("summing_differential");
		assertEquals("create_engines:summing_differential", recipe.getAsJsonObject("result").get("id").getAsString());
		assertEquals("create_engines:differential", ingredient(recipe, "D"));
		assertEquals("create:precision_mechanism", ingredient(recipe, "M"));
	}
}
