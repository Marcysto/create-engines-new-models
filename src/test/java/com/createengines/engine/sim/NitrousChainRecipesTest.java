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

/**
 * The figures of the nitrous oxide chain, read from the recipe files that ship (the author approved them on 2026-12-02): two
 * cakes from two soot, a bone meal and a rotten flesh; two nitre, and a quarter of a chance of a third, from washing a cake; four
 * nitre and a bucket of water for a bucket of solution; a bucket of solution refined at a heated base, at half speed, with
 * compression and no catalyst, for a quarter of a bucket of liquid. So a bucket of liquid is four batches, sixteen nitre.
 */
class NitrousChainRecipesTest {

	private static final Path DATA = Path.of("src/main/resources/data/create_engines/recipe");

	private static JsonObject read(String file) throws IOException {
		try (Reader in = Files.newBufferedReader(DATA.resolve(file))) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	private static int count(JsonArray items, String id) {
		int n = 0;
		for (var element : items) {
			JsonObject item = element.getAsJsonObject();
			if (item.has("item") && item.get("item").getAsString().equals(id))
				n++;
		}
		return n;
	}

	@Test
	void theCakeIsTwoSootABoneMealAndRottenFleshForTwoCakes() throws IOException {
		JsonObject recipe = read("mixing/compost_cake.json");
		JsonArray in = recipe.getAsJsonArray("ingredients");
		assertEquals(2, count(in, "create_engines:soot"));
		assertEquals(1, count(in, "minecraft:bone_meal"));
		assertEquals(1, count(in, "minecraft:rotten_flesh"));
		assertEquals(4, in.size());
		JsonObject out = recipe.getAsJsonArray("results").get(0).getAsJsonObject();
		assertEquals("create_engines:compost_cake", out.get("id").getAsString());
		assertEquals(2, out.get("count").getAsInt());
		assertTrue(!recipe.has("heat_requirement"), "no heat");
	}

	@Test
	void washingACakeGivesTwoNitreAndAQuarterChanceOfAThird() throws IOException {
		JsonObject recipe = read("splashing/nitre.json");
		assertEquals("create:splashing", recipe.get("type").getAsString());
		JsonArray out = recipe.getAsJsonArray("results");
		assertEquals(2, out.size());
		assertEquals(2, out.get(0).getAsJsonObject().get("count").getAsInt());
		assertEquals(0.25, out.get(1).getAsJsonObject().get("chance").getAsDouble(), 0);
		assertEquals(1, out.get(1).getAsJsonObject().get("count").getAsInt());
	}

	@Test
	void aBucketOfSolutionIsFourNitreAndABucketOfWater() throws IOException {
		JsonObject recipe = read("mixing/nitre_solution.json");
		JsonArray in = recipe.getAsJsonArray("ingredients");
		assertEquals(4, count(in, "create_engines:nitre"));
		int water = 0;
		for (var element : in) {
			JsonObject item = element.getAsJsonObject();
			if (item.has("fluid"))
				water += item.get("fluid").getAsString().equals("minecraft:water") ? item.get("amount").getAsInt() : -1000000;
		}
		assertEquals(1000, water);
		assertEquals(1000, recipe.getAsJsonArray("results").get(0).getAsJsonObject().get("amount").getAsInt());
		assertTrue(!recipe.has("heat_requirement"), "no heat");
	}

	@Test
	void aBucketOfSolutionRefinesToAQuarterBucketAtHalfSpeedWithCompression() throws IOException {
		JsonObject recipe = read("refining/nitrous_oxide.json");
		assertEquals(1000, recipe.getAsJsonObject("feed").get("amount").getAsInt());
		assertEquals("create_engines:nitre_solution", recipe.getAsJsonObject("feed").get("fluid").getAsString());
		assertEquals(250, recipe.getAsJsonObject("product").get("amount").getAsInt());
		assertEquals("create_engines:nitrous_oxide", recipe.getAsJsonObject("product").get("id").getAsString());
		assertEquals("heated", recipe.get("heat").getAsString());
		assertEquals(0.5, recipe.get("speed").getAsDouble(), 0);
		assertTrue(recipe.get("compression").getAsBoolean());
		assertTrue(!recipe.has("catalyst"), "the nitre is the cost");
	}

	@Test
	void aBucketOfLiquidCostsSixteenNitreAndEightCakes() throws IOException {
		RefiningRoute route = RefiningBalanceTest.column("nitrous_oxide");
		assertEquals(4000, route.feedPerBucket(), 1e-9);
		double solutionBuckets = route.feedPerBucket() / 1000;
		double nitre = solutionBuckets * 4;
		assertEquals(16, nitre, 1e-9);
		// Two cakes from each batch of four ingredients, two nitre from each cake
		assertEquals(8, nitre / 2, 1e-9);
	}
}
