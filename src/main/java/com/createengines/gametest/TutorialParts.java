package com.createengines.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.gametest.TutorialScript.Kind;
import com.createengines.gametest.TutorialScript.Step;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What a player has to gather to follow the tutorial, counted from its steps: for the engine as first started, and then what
 * the upgrades need on top. A block broken again is back in hand, so a block counts as many times as it stands at once.
 */
public final class TutorialParts {

	public record Part(Item item, int count) {
	}

	/** Each list in the order the parts are first needed. */
	public record Lists(List<Part> engine, List<Part> upgrades) {
	}

	/** The first step after the engine has been built, started and looked at. */
	private static final String UPGRADES_FROM = "stop";

	private TutorialParts() {
	}

	public static Lists count() {
		Map<Item, Integer> needed = new LinkedHashMap<>();
		Map<Item, Integer> engine = null;
		Map<Item, Integer> standing = new HashMap<>();
		Map<BlockPos, Item> placed = new HashMap<>();
		List<Step> steps = TutorialSteps.all();
		// Worn for the looks, so in no step's hand
		if (steps.stream()
			.anyMatch(Step::goggles))
			needed.put(AllItems.GOGGLES.get(), 1);
		for (Step step : steps) {
			if (step.name()
				.equals(UPGRADES_FROM))
				engine = new LinkedHashMap<>(needed);
			if (step.kind() == Kind.BREAK) {
				Item back = placed.remove(step.pos());
				if (back != null)
					standing.merge(back, -1, Integer::sum);
				continue;
			}
			Item item = step.item()
				.get()
				.getItem();
			if (item == Items.AIR)
				continue;
			if (item instanceof BlockItem) {
				placed.put(step.pos()
					.relative(step.face()), item);
				needed.merge(item, standing.merge(item, 1, Integer::sum), Math::max);
			} else
				needed.merge(item, step.kind() == Kind.POUR ? TutorialScript.TANK_BUCKETS : 1, Integer::sum);
		}
		List<Part> first = new ArrayList<>();
		List<Part> more = new ArrayList<>();
		for (Map.Entry<Item, Integer> entry : needed.entrySet()) {
			int atStart = engine.getOrDefault(entry.getKey(), 0);
			if (atStart > 0)
				first.add(new Part(entry.getKey(), atStart));
			if (entry.getValue() > atStart)
				more.add(new Part(entry.getKey(), entry.getValue() - atStart));
		}
		return new Lists(first, more);
	}
}
