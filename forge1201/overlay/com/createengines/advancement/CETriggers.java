package com.createengines.advancement;

import java.util.function.Supplier;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** Port only: 1.20.1 has no trigger registry, so the trigger goes into the game's own list at common setup. */
public final class CETriggers {

	private static final EventTrigger TRIGGER = new EventTrigger();

	public static final Supplier<EventTrigger> EVENT = () -> TRIGGER;

	private CETriggers() {
	}

	public static void register(IEventBus modEventBus) {
		modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
			CriteriaTriggers.register(TRIGGER);
		}));
	}
}
