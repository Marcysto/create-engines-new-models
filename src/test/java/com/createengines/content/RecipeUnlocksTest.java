package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A survival player finds a recipe in the recipe book only if an advancement unlocks it. Every crafting recipe has one, on
 * one of its own ingredients, under the same load conditions. {@code tools/recipe_unlocks.py} writes them.
 */
class RecipeUnlocksTest {

	private static final Path DATA = Path.of("src/main/resources/data/create_engines");

	private static final Set<String> BOOK = Set.of("minecraft:crafting_shaped", "minecraft:crafting_shapeless");

	private static Map<String, JsonObject> read(Path root) throws IOException {
		Map<String, JsonObject> files = new TreeMap<>();
		try (Stream<Path> paths = Files.walk(root)) {
			for (Path path : paths.filter(p -> p.toString().endsWith(".json")).toList())
				files.put(root.relativize(path).toString().replace('\\', '/').replace(".json", ""),
					JsonParser.parseString(Files.readString(path)).getAsJsonObject());
		}
		return files;
	}

	private static Map<String, JsonObject> craftingRecipes() throws IOException {
		Map<String, JsonObject> recipes = read(DATA.resolve("recipe"));
		recipes.values().removeIf(recipe -> !BOOK.contains(recipe.get("type").getAsString()));
		return recipes;
	}

	private static void ingredients(JsonElement element, Set<String> found) {
		if (element.isJsonArray()) {
			element.getAsJsonArray().forEach(each -> ingredients(each, found));
			return;
		}
		JsonObject object = element.getAsJsonObject();
		if (object.has("item"))
			found.add(object.get("item").getAsString());
		else if (object.has("tag"))
			found.add("#" + object.get("tag").getAsString());
		else
			object.entrySet().forEach(each -> ingredients(each.getValue(), found));
	}

	private static String unlockItem(JsonObject unlock) {
		return unlock.getAsJsonObject("criteria").getAsJsonObject("has_ingredient").getAsJsonObject("conditions")
			.getAsJsonArray("items").get(0).getAsJsonObject().get("items").getAsString();
	}

	@Test
	void everyCraftingRecipeHasAnUnlockAndNothingElseDoes() throws IOException {
		assertEquals(craftingRecipes().keySet(), read(DATA.resolve("advancement/recipes")).keySet(),
			"run python tools/recipe_unlocks.py");
	}

	@Test
	void eachUnlockGrantsItsRecipeFromOneOfItsIngredients() throws IOException {
		Map<String, JsonObject> unlocks = read(DATA.resolve("advancement/recipes"));
		for (Map.Entry<String, JsonObject> entry : craftingRecipes().entrySet()) {
			String name = entry.getKey();
			JsonObject recipe = entry.getValue();
			JsonObject unlock = unlocks.get(name);
			Set<String> found = new HashSet<>();
			ingredients(recipe.has("key") ? recipe.get("key") : recipe.get("ingredients"), found);
			assertEquals("create_engines:" + name,
				unlock.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
			assertTrue(found.contains(unlockItem(unlock)), name + " unlocks on something it does not use");
			assertEquals(recipe.get("neoforge:conditions"), unlock.get("neoforge:conditions"), name);
		}
	}

	@Test
	void aPartBuiltOnAnotherWaitsForIt() throws IOException {
		Map<String, JsonObject> unlocks = read(DATA.resolve("advancement/recipes"));
		for (Map.Entry<String, JsonObject> entry : craftingRecipes().entrySet()) {
			Set<String> found = new HashSet<>();
			JsonObject recipe = entry.getValue();
			ingredients(recipe.has("key") ? recipe.get("key") : recipe.get("ingredients"), found);
			if (found.stream().anyMatch(item -> item.startsWith("create_engines:")))
				assertTrue(unlockItem(unlocks.get(entry.getKey())).startsWith("create_engines:"), entry.getKey());
		}
	}
}
