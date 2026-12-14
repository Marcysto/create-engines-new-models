package com.createengines.forge.porttest;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Wave 3's check for the data: every recipe, advancement and loot table file the port ships is loaded by the game.
 * 1.20.1 skips a file it cannot read with only a line in the log, so a file data.py wrote in a shape 1.20.1 does not take
 * would otherwise go unseen. A recipe or advancement may be left out only when one of its own load conditions names a mod
 * that is not loaded.
 */
@GameTestHolder("create_engines")
@PrefixGameTestTemplate(false)
public class DataLoadGameTests {

	private static final String MOD = "create_engines";

	private static Map<ResourceLocation, Resource> files(MinecraftServer server, String folder) {
		return server.getResourceManager()
			.listResources(folder, path -> path.getNamespace()
				.equals(MOD) && path.getPath()
					.endsWith(".json"));
	}

	private static ResourceLocation id(ResourceLocation file, String folder) {
		String path = file.getPath();
		return new ResourceLocation(file.getNamespace(), path.substring(folder.length() + 1, path.length() - ".json".length()));
	}

	private static JsonObject read(Resource resource) throws Exception {
		try (Reader reader = resource.openAsReader()) {
			return JsonParser.parseReader(reader)
				.getAsJsonObject();
		}
	}

	/**
	 * Whether a file's load conditions leave it out: one of them names a mod that is not loaded. A file whose conditions all
	 * hold, or that has none, must load.
	 */
	static boolean leftOutByCondition(JsonObject file) {
		if (!file.has("conditions"))
			return false;
		for (var condition : file.getAsJsonArray("conditions")) {
			JsonObject each = condition.getAsJsonObject();
			if ("forge:mod_loaded".equals(each.get("type")
				.getAsString()) && !ModList.get()
					.isLoaded(each.get("modid")
						.getAsString()))
				return true;
		}
		return false;
	}

	private static void conclude(GameTestHelper helper, String what, int seen, List<String> missing) {
		if (seen == 0)
			helper.fail("no " + what + " files shipped");
		if (!missing.isEmpty())
			helper.fail(missing.size() + " of " + seen + " " + what + " did not load: " + missing);
		helper.succeed();
	}

	@GameTest(template = "port_empty")
	public static void everyRecipeLoads(GameTestHelper helper) throws Exception {
		MinecraftServer server = helper.getLevel()
			.getServer();
		var manager = server.getRecipeManager();
		List<String> missing = new ArrayList<>();
		int seen = 0;
		for (var file : files(server, "recipes").entrySet()) {
			seen++;
			ResourceLocation id = id(file.getKey(), "recipes");
			if (manager.byKey(id)
				.isPresent())
				continue;
			// Left out on purpose only when a load condition (another mod not present) says so
			if (leftOutByCondition(read(file.getValue())))
				continue;
			missing.add(id.toString());
		}
		conclude(helper, "recipes", seen, missing);
	}

	/** The recipe book's unlocks carry their recipe's conditions (the Air Filter's needs Adpother), so the same rule holds. */
	@GameTest(template = "port_empty")
	public static void everyAdvancementLoads(GameTestHelper helper) throws Exception {
		MinecraftServer server = helper.getLevel()
			.getServer();
		List<String> missing = new ArrayList<>();
		int seen = 0;
		for (var file : files(server, "advancements").entrySet()) {
			seen++;
			ResourceLocation id = id(file.getKey(), "advancements");
			if (server.getAdvancements()
				.getAdvancement(id) != null)
				continue;
			if (leftOutByCondition(read(file.getValue())))
				continue;
			missing.add(id.toString());
		}
		conclude(helper, "advancements", seen, missing);
	}

	@GameTest(template = "port_empty")
	public static void everyLootTableLoads(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel()
			.getServer();
		List<String> missing = new ArrayList<>();
		int seen = 0;
		for (ResourceLocation file : files(server, "loot_tables").keySet()) {
			seen++;
			ResourceLocation id = id(file, "loot_tables");
			if (server.getLootData()
				.getElement(LootDataType.TABLE, id) == null)
				missing.add(id.toString());
		}
		conclude(helper, "loot tables", seen, missing);
	}

	/** Soot burns in a furnace for 200 ticks, as NeoForge's furnace fuel map gives it on the main build. */
	@GameTest(template = "port_empty")
	public static void sootBurnsByTheFurnaceFuelMap(GameTestHelper helper) {
		int ticks = net.minecraftforge.common.ForgeHooks.getBurnTime(com.createengines.registry.CEItems.SOOT.asStack(),
			net.minecraft.world.item.crafting.RecipeType.SMELTING);
		helper.assertTrue(ticks == 200, "soot burns for " + ticks + " ticks, not 200");
		helper.succeed();
	}
}
