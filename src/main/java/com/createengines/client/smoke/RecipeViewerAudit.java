package com.createengines.client.smoke;

import java.util.List;

import com.createengines.smoke.SmokeReport;

import net.minecraft.client.Minecraft;

/** The recipe viewer checks of {@link SmokeAudit}. */
final class RecipeViewerAudit {
	private RecipeViewerAudit() {
	}

	/**
	 * In a compatibility row that loads JEI or EMI, the viewer must have found this mod's plugin and been given every
	 * refining route. Without the viewer there is nothing to check, and the plugin classes are never touched.
	 */
	static void run(SmokeReport report) {
		var level = Minecraft.getInstance().level;
		if (level == null)
			return;
		int routes = level.getRecipeManager().getAllRecipesFor(com.createengines.registry.CERecipes.REFINING.get()).size();
		// A compatibility row names the viewer it is meant to load, so a row that silently loaded nothing fails
		String required = System.getProperty("create_engines.smokeAudit.requireViewer");
		if (required != null)
			report.check("compat", required + " is loaded in the row that is meant to test it",
				net.neoforged.fml.ModList.get().isLoaded(required), "the row names " + required + " but the game has no such mod");
		for (String viewer : List.of("jei", "emi")) {
			if (!net.neoforged.fml.ModList.get().isLoaded(viewer))
				continue;
			int given = com.createengines.client.compat.CompatStatus.refiningRoutes(viewer);
			report.metric(viewer + " refining routes shown", given, "");
			int fuels = com.createengines.client.compat.ViewerEntries.fuels().size();
			int parts = com.createengines.client.compat.ViewerEntries.parts().size();
			report.check("compat", viewer + " was given every fuel and every part page",
				fuels >= 4 && parts > 0 && com.createengines.client.compat.CompatStatus.fuelPages(viewer) == fuels
					&& com.createengines.client.compat.CompatStatus.partPages(viewer) == parts,
				viewer + " should show " + fuels + " fuels and " + parts + " parts, but its plugin registered "
					+ com.createengines.client.compat.CompatStatus.fuelPages(viewer) + " and "
					+ com.createengines.client.compat.CompatStatus.partPages(viewer) + " (-1 means the plugin never ran)");
			report.check("compat", viewer + " was given every refining route", routes > 0 && given == routes,
				viewer + " is installed and the game has " + routes + " refining routes, but its plugin registered " + given
					+ " (-1 means the plugin never ran)");
		}
	}
}
