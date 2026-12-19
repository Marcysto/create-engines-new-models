package com.createengines.forge.shim;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Posts the shim events from Forge's own. Called once, by the port's mod constructor. */
public final class ShimEvents {

	private ShimEvents() {
	}

	public static void install(IEventBus modBus) {
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
			ModLoader.get()
				.postEvent(new RegisterPayloadHandlersEvent());
			ModLoader.get()
				.postEvent(new RegisterDataMapTypesEvent());
			// NeoForge's own map, which the mod's data uses (soot) and Forge 1.20.1 does not read
			DataMapType.register(FurnaceFuels.MAP);
		}));
		MinecraftForge.EVENT_BUS.addListener(FurnaceFuels::onBurnTime);
		MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(DataMapType.loader(event.getConditionContext())));
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END)
				MinecraftForge.EVENT_BUS.post(new ServerTickEvent.Post(event.getServer()));
		});
		MinecraftForge.EVENT_BUS.addListener((TickEvent.LevelTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END)
				MinecraftForge.EVENT_BUS.post(new LevelTickEvent.Post(event.level));
		});
		if (FMLEnvironment.dist == Dist.CLIENT)
			client();
	}

	private static void client() {
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> MinecraftForge.EVENT_BUS
			.post(event.phase == TickEvent.Phase.START ? new ClientTickEvent.Pre() : new ClientTickEvent.Post()));
		MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
			MinecraftForge.EVENT_BUS.post(event.phase == TickEvent.Phase.START ? new RenderFrameEvent.Pre(event.renderTickTime)
				: new RenderFrameEvent.Post(event.renderTickTime));
		});
	}
}
