package com.createengines.forge.porttest;

import java.util.Collection;

import com.createengines.CreateEngines;
import com.createengines.compat.pollution.PollutionCompat;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECreativeOrder;
import com.createengines.registry.CECreativeTabs;
import com.createengines.smoke.SmokeReport;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.RegistryEntry;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The main build's GameTest {@code EngineGameTests.creativeTabListsEachItemOnce}, as a step of the port's client audit.
 * Forge 1.20.1 builds a creative tab's contents through ForgeHooksClient, which only a client has, so on the port the
 * check cannot be a GameTest on the dedicated test server (rules.py takes its {@code @GameTest} off). The same checks, the
 * same items: each is listed once in the mod's tab and in search and has a place in {@link CECreativeOrder}, and a
 * sequenced assembly step, or the air filter without Pollution of the Realms, is listed in neither. A duplicate crashes
 * the creative inventory. Called from ClientAudit (audit_rules.py adds the call).
 */
public final class CreativeTabOnce {

	private CreativeTabOnce() {
	}

	public static void check(SmokeReport report) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			report.skip("tab", "each item listed once", "not in a world");
			return;
		}
		CreativeModeTabs.tryRebuildTabContents(minecraft.player.connection.enabledFeatures(), true,
			minecraft.level.registryAccess());
		Collection<ItemStack> ours = CECreativeTabs.MAIN.get()
			.getDisplayItems();
		Collection<ItemStack> search = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(CreativeModeTabs.SEARCH)
			.getDisplayItems();
		for (RegistryEntry<Item> entry : CreateEngines.REGISTRATE.getAll(Registries.ITEM)) {
			String id = entry.getId()
				.toString();
			if (entry.get() instanceof SequencedAssemblyItem || entry.get() == CEBlocks.AIR_FILTER.asItem() && !PollutionCompat.installed()) {
				report.check("tab", id + " is not in the mod's tab", count(ours, entry) == 0, "it is listed");
				report.check("tab", id + " is not in search", count(search, entry) == 0, "it is listed");
				continue;
			}
			report.check("tab", id + " has a place in CECreativeOrder", CECreativeOrder.isPlaced(entry.getId()
				.getPath()), "no place");
			report.check("tab", id + " is listed once in the mod's tab", count(ours, entry) == 1, "found " + count(ours, entry));
			report.check("tab", id + " is listed once in search", count(search, entry) == 1, "found " + count(search, entry));
		}
	}

	private static long count(Collection<ItemStack> listed, RegistryEntry<Item> entry) {
		return listed.stream()
			.filter(stack -> stack.is(entry.get()))
			.count();
	}
}
