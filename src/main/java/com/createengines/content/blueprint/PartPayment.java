package com.createengines.content.blueprint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.content.WearService;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a set of blocks costs in parts and whether a player carries them: the bill the blueprint builder and the engine bench
 * both pay. Parts are counted per kind, checked against the player's inventory (a worn or wrecked part does not pay, since that
 * would be a free repair) and taken only once everything is there. Creative players pay nothing: the caller skips the check.
 */
public final class PartPayment {

	private static final class Need {
		final ItemStack sample;
		int count;

		Need(ItemStack sample) {
			this.sample = sample;
		}
	}

	private final Map<String, Need> needs = new LinkedHashMap<>();

	/**
	 * Adds one block to the bill: its housing and every part fitted in it.
	 *
	 * @return false if the block has no item to pay for it, so it cannot be laid out by hand
	 */
	public boolean add(BlockState state, Map<String, Integer> dials) {
		List<ItemStack> cost = EngineFittings.cost(state, dials);
		if (cost == null)
			return false;
		for (ItemStack stack : cost)
			needs.computeIfAbsent(key(stack), k -> new Need(stack.copyWithCount(1)))
				.count += stack.getCount();
		return true;
	}

	/** What the player is short of, ready to show ("3 x Cylinder"), at most {@code max} lines. Empty if they carry it all. */
	public List<Component> missing(Player player, int max) {
		List<Component> lines = new ArrayList<>();
		for (Need need : needs.values()) {
			int carried = carried(player, need.sample);
			if (carried < need.count && lines.size() < max)
				lines.add(Component.literal((need.count - carried) + " x ")
					.append(need.sample.getHoverName()));
		}
		return lines;
	}

	/** Takes every part from the player: call only when {@link #missing} is empty. */
	public void take(Player player) {
		for (Need need : needs.values())
			take(player, need.sample, need.count);
	}

	private static String key(ItemStack stack) {
		return stack.getItem()
			.toString();
	}

	/** The blueprint builds new parts, so a worn or wrecked one does not pay for one: that would be a free repair. */
	private static boolean pays(ItemStack held, ItemStack sample) {
		return ItemStack.isSameItem(held, sample) && WearService.isNew(held);
	}

	private static int carried(Player player, ItemStack sample) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++) {
			ItemStack held = player.getInventory()
				.getItem(slot);
			if (pays(held, sample))
				total += held.getCount();
		}
		return total;
	}

	private static void take(Player player, ItemStack sample, int count) {
		int left = count;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize() && left > 0; slot++) {
			ItemStack held = player.getInventory()
				.getItem(slot);
			if (!pays(held, sample))
				continue;
			int used = Math.min(left, held.getCount());
			held.shrink(used);
			left -= used;
		}
	}
}
