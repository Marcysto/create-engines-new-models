package com.createengines.forge.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;

/**
 * NeoForge's furnace fuel data map ({@code data/<namespace>/data_maps/item/furnace_fuels.json}, an item's
 * {@code burn_time} in ticks), read on 1.20.1 from the same file and answered through Forge's burn time event. The mod
 * names soot in it; no code of the mod's own gives an item a burn time.
 */
public final class FurnaceFuels {

	public record FurnaceFuel(int burnTime) {
		static final Codec<FurnaceFuel> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.intRange(1, Integer.MAX_VALUE)
			.fieldOf("burn_time")
			.forGetter(FurnaceFuel::burnTime))
			.apply(i, FurnaceFuel::new));
	}

	public static final DataMapType<Item, FurnaceFuel> MAP =
		DataMapType.builder(new ResourceLocation("neoforge", "furnace_fuels"), Registries.ITEM, FurnaceFuel.CODEC)
			.build();

	private FurnaceFuels() {
	}

	/** Item burn time for Forge's event: the data map's when it names the item, otherwise left as it was. */
	static void onBurnTime(FurnaceFuelBurnTimeEvent event) {
		if (event.getItemStack()
			.isEmpty())
			return;
		FurnaceFuel fuel = MAP.get(event.getItemStack()
			.getItem()
			.builtInRegistryHolder());
		if (fuel != null)
			event.setBurnTime(fuel.burnTime());
	}
}
