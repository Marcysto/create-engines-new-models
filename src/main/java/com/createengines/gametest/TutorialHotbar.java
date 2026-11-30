package com.createengines.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.createengines.gametest.TutorialScript.Kind;
import com.createengines.gametest.TutorialScript.Step;

import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The hotbar of a player building the tutorial's engine: its parts in the order they are first needed, a page at a time,
 * and the last slot kept empty for the hand. Each step switches to the slot of what it uses, as a player scrolls to it.
 */
public final class TutorialHotbar {

	/** The slot with nothing in it, for cranking and looking. */
	public static final int EMPTY_SLOT = 8;

	/** What a step finds in the first eight slots, and which slot it has selected. */
	public record Loadout(List<Item> parts, int slot) {
	}

	private static Map<String, Loadout> tutorial;

	private TutorialHotbar() {
	}

	/** Each step's hotbar, by the step's name. A page's list is shared by its steps, so it is full from the first of them. */
	static Map<String, Loadout> plan(List<Step> steps) {
		Map<String, Loadout> plan = new HashMap<>();
		List<Item> page = new ArrayList<>();
		int slot = EMPTY_SLOT;
		for (Step step : steps) {
			Item item = step.item()
				.get()
				.getItem();
			if (item != Items.AIR) {
				if (!page.contains(item)) {
					if (page.size() == EMPTY_SLOT)
						page = new ArrayList<>();
					page.add(item);
				}
				slot = page.indexOf(item);
			} else if (step.kind() != Kind.BREAK) {
				// A block is broken with whatever is already held; the crank and a look want an empty hand
				slot = EMPTY_SLOT;
			}
			plan.put(step.name(), new Loadout(page, slot));
		}
		return plan;
	}

	/** Fills the player's hotbar as {@code step} finds it, and switches them to its slot. */
	static void hold(ServerPlayer player, Step step) {
		if (tutorial == null)
			tutorial = plan(TutorialSteps.all());
		Loadout loadout = tutorial.get(step.name());
		Inventory inventory = player.getInventory();
		for (int i = 0; i < Inventory.getSelectionSize(); i++)
			inventory.setItem(i, i < loadout.parts()
				.size() ? new ItemStack(loadout.parts()
					.get(i)) : ItemStack.EMPTY);
		inventory.selected = loadout.slot();
		player.connection.send(new ClientboundSetCarriedItemPacket(loadout.slot()));
	}
}
