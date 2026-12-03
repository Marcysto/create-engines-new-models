package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import java.util.Comparator;

import com.createengines.CreateEngines;
import com.createengines.compat.pollution.PollutionCompat;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CECreativeTabs {

	private static final DeferredRegister<CreativeModeTab> TABS =
		DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateEngines.MOD_ID);

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
		() -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.create_engines.main"))
			.icon(CEBlocks.CRANK_THROW::asStack)
			.displayItems((parameters, output) -> {
				// Sorted by group; the sort is stable, so an item with no place keeps its registration order at the end
				REGISTRATE.getAll(Registries.ITEM)
					.stream()
					.filter(entry -> isListed(entry.get()))
					.sorted(Comparator.comparingInt(entry -> CECreativeOrder.rank(entry.getId()
						.getPath())))
					.forEach(entry -> output.accept(entry.get()));
			})
			.build());

	private CECreativeTabs() {
	}

	/**
	 * Whether the tab offers this item. A half-made item of a sequenced assembly only exists inside its recipe, and the air filter
	 * only does something, and can only be made, in a game with Pollution of the Realms.
	 */
	public static boolean isListed(Item item) {
		if (item == CEBlocks.AIR_FILTER.asItem() && !PollutionCompat.installed())
			return false;
		return !(item instanceof SequencedAssemblyItem);
	}

	public static void register(IEventBus modEventBus) {
		TABS.register(modEventBus);
	}
}
