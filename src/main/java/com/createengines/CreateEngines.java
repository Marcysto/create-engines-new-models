package com.createengines;

import org.slf4j.Logger;

import com.createengines.advancement.AdvancementSting;
import com.createengines.advancement.CEAdvancements;
import com.createengines.advancement.CETriggers;
import com.createengines.advancement.Operators;
import com.createengines.config.CEConfig;
import com.createengines.engine.topology.EngineTopology;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECompat;
import com.createengines.registry.CECreativeTabs;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEDisplaySources;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.createengines.registry.CELang;
import com.createengines.registry.CEParticles;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CERecipes;
import com.createengines.registry.CESounds;
import com.mojang.logging.LogUtils;
import com.simibubi.create.foundation.data.CreateRegistrate;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(CreateEngines.MOD_ID)
public class CreateEngines {
	public static final String MOD_ID = "create_engines";
	public static final Logger LOGGER = LogUtils.getLogger();

	// Our tab lists every entry itself, as Create's do. Registrate's default would also add each one to search, and
	// search already collects them from our tab, so the duplicates crash the creative inventory.
	public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(MOD_ID)
		.defaultCreativeTab((ResourceKey<CreativeModeTab>) null);

	public CreateEngines(IEventBus modEventBus, ModContainer modContainer) {
		REGISTRATE.registerEventListeners(modEventBus);

		CECreativeTabs.register(modEventBus);
		CETriggers.register(modEventBus);
		CEDisplaySources.register();
		CEBlocks.register();
		com.createengines.registry.CECrankBlocks.register();
		com.createengines.registry.CEControlBlocks.register();
		com.createengines.registry.CETwoStrokeBlocks.register();
		com.createengines.registry.CENitrousBlocks.register();
		com.createengines.registry.CEJerryCanBlocks.register();
		com.createengines.registry.CERefineryBlocks.register();
		com.createengines.registry.CEAirflowBlocks.register();
		com.createengines.registry.CEDrivelineBlocks.register();
		com.createengines.registry.CEPackBlocks.register();
		com.createengines.registry.CEPackItems.register();
		CEItems.register();
		CEFluids.register();
		CEBlockEntities.register();
		com.createengines.registry.CEMenus.register(modEventBus);
		CERecipes.register(modEventBus);
		CEComponents.register(modEventBus);
		CESounds.register(modEventBus);
		CEParticles.register(modEventBus);
		CELang.register();
		CEAdvancements.register();

		modEventBus.addListener(CECompat::onCommonSetup);
		modEventBus.addListener(CEDataMaps::register);
		modEventBus.addListener(CEBlockEntities::registerCapabilities);
		modEventBus.addListener(CEConfig::onConfig);
		modEventBus.addListener(AdvancementSting::register);
		modContainer.registerConfig(ModConfig.Type.SERVER, CEConfig.SPEC, CEConfig.FILE);

		NeoForge.EVENT_BUS.addListener(com.createengines.engine.PartEffectLoader::onAddListeners);
		NeoForge.EVENT_BUS.addListener(com.createengines.engine.CamProfileLoader::onAddListeners);
		NeoForge.EVENT_BUS.addListener(com.createengines.content.WearRepairRecipes::onDeployer);
		NeoForge.EVENT_BUS.addListener(com.createengines.content.pack.assembly.PackAssemblyRecipes::onDeployer);
		NeoForge.EVENT_BUS.addListener(com.createengines.command.CeCommand::register);
		NeoForge.EVENT_BUS.addListener(com.createengines.command.CeCommand::onServerStarted);
		NeoForge.EVENT_BUS.addListener(com.createengines.content.PaintMigration::onChunkLoad);
		NeoForge.EVENT_BUS.addListener(EngineTopology::onLevelTick);
		NeoForge.EVENT_BUS.addListener(EngineTopology::onLevelUnload);
		NeoForge.EVENT_BUS.addListener(EngineTopology::onBlockPlaced);
		NeoForge.EVENT_BUS.addListener(EngineTopology::onBlockBroken);
		NeoForge.EVENT_BUS.addListener(AdvancementSting::onEarned);
		NeoForge.EVENT_BUS.addListener(com.createengines.config.WearModeSync::onServerTick);
		NeoForge.EVENT_BUS.addListener(com.createengines.config.WearModeSync::onLogin);
		NeoForge.EVENT_BUS.addListener(Operators::onBlockPlaced);
		NeoForge.EVENT_BUS.addListener(Operators::onBlockUsed);
		NeoForge.EVENT_BUS.addListener(com.createengines.content.plate.PlateFinish::onRightClickBlock);
		NeoForge.EVENT_BUS.addListener(com.createengines.content.CopycatPaint::onRightClickBlock);
		NeoForge.EVENT_BUS.addListener(Operators::onBlockBroken);
	}

	public static ResourceLocation asResource(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
