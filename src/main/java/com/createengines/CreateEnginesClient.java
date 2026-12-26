package com.createengines;


import com.createengines.client.FuelTooltips;
import com.createengines.client.particle.ExhaustFlameParticle;
import com.createengines.client.particle.GasParticle;
import com.createengines.client.particle.SparkParticle;
import com.createengines.config.CEClientConfig;
import com.createengines.content.EngineCasingBlock;
import com.createengines.registry.CEBlocks;
import com.createengines.ponder.CEPonderPlugin;
import com.createengines.registry.CEParticles;
import com.createengines.registry.CEPartialModels;

import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;

@Mod(value = CreateEngines.MOD_ID, dist = Dist.CLIENT)
public class CreateEnginesClient {

	public CreateEnginesClient(IEventBus modEventBus, ModContainer modContainer) {
		modContainer.registerConfig(ModConfig.Type.CLIENT, CEClientConfig.SPEC, CEClientConfig.FILE);
		modEventBus.addListener(CEClientConfig::onConfig);
		com.createengines.content.CESpriteShifts.STYLED_CASING_BEHAVIOUR = com.createengines.client.StyledCasingCTBehaviour::new;
		com.createengines.content.CESpriteShifts.CASING_BEHAVIOUR = com.createengines.client.StyledCasingCTBehaviour::new;
		com.createengines.content.CESpriteShifts.COG_BEHAVIOUR = com.createengines.client.StyledCogCTBehaviour::new;
		CEPartialModels.init();
		com.createengines.client.designer.DesignerScreens.register(modEventBus);
		com.createengines.content.blueprint.BlueprintViewer.opener = com.createengines.client.BlueprintScreen::open;
		com.createengines.content.blueprint.BlueprintViewer.copier = com.createengines.client.BlueprintImportScreen::copy;
		com.createengines.content.blueprint.BlueprintViewer.importer = com.createengines.client.BlueprintImportScreen::open;
		modEventBus.addListener(CreateEnginesClient::registerBucketColours);
		modEventBus.addListener(CreateEnginesClient::registerParticles);
		modEventBus.addListener(CreateEnginesClient::registerRenderers);
		modEventBus.addListener(CreateEnginesClient::registerCasingColours);
		modEventBus.addListener(CreateEnginesClient::registerColumnColours);
		com.createengines.content.refinery.ColumnWindows.colourOf = com.createengines.client.FluidColours::of;
		modEventBus.addListener(com.createengines.client.SharedCasingModels::onModifyBakingResult);
		modEventBus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, com.createengines.client.SharedCasingModels::caseParticles);
		NeoForge.EVENT_BUS.addListener(FuelTooltips::onTooltip);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.PartTooltips::onTooltip);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.BuildPreview::onRender);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.designer.DesignerNotes::hear);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.CreativeSectionHeaders::beforeRender);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.CreativeSectionHeaders::drawHeaders);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.ShaftClock::onRenderFrame);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.render.ColdFrost::onRender);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.render.ColdFrost::onClientTick);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.render.NitrousBubbles::onRender);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.render.NitrousBubbles::onClientTick);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.CameraRumble::onCameraAngles);
		com.createengines.content.effects.RumbleReports.member = com.createengines.client.CameraRumble::member;
		com.createengines.content.effects.RumbleReports.engine = com.createengines.client.CameraRumble::engine;
		com.createengines.content.EngineNotePcm.failed = e -> com.mojang.logging.LogUtils.getLogger()
			.error("A synthesized sound threw and plays silence from here on", e);
		NeoForge.EVENT_BUS.addListener(CreateEnginesClient::onLoggingOut);
		// A dimension change unloads the client's world without logging out
		NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.LevelEvent.Unload event) -> {
			if (event.getLevel()
				.isClientSide())
				forgetWorld();
		});
		NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) ->
			com.createengines.content.effects.EngineEffects.tickFlashes());
		// Where a wrench would set a packed engine down, outlined before it is done
		NeoForge.EVENT_BUS.addListener(com.createengines.client.PackUnpackPreview::onClientTick);
		// What the engine notes, loops and starter whirs are aged and rested by
		NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Pre event) ->
			com.createengines.content.VoiceClock.tick());
		// The headphones: muffle on the sound card, and the tooltip's word on whether the card can
		com.createengines.content.headphones.HeadphonesItem.filterAvailable = com.createengines.client.HeadphoneMuffle::filtering;
		modEventBus.addListener(com.createengines.client.HeadphoneMuffle::onSoundEngineLoad);
		modEventBus.addListener(CreateEnginesClient::onClientSetup);
		modEventBus.addListener(com.createengines.client.AssemblyBadge::register);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.HeadphoneMuffle::onPlaySource);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.HeadphoneMuffle::onPlayStreaming);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.HeadphoneMuffle::onClientTick);
		NeoForge.EVENT_BUS.addListener(com.createengines.client.HeadphoneMuffle::onLoggingOut);
		PonderIndex.addPlugin(new CEPonderPlugin());
		registerDevelopmentHarnesses();
	}

	/** The development-only runs: present on the development classpath, left out of the release jar (see build.gradle). */
	private static final String[] DEVELOPMENT_HARNESSES = {"com.createengines.client.VisualSmokeTest",
		"com.createengines.client.smoke.SmokeAudit", "com.createengines.client.ShowcaseRun"};

	/**
	 * Registers each harness that is there. They are named, not imported, because the jar a player loads does not contain
	 * them and an import would make the game fail to start. A harness that is there and fails to register is a real error.
	 */
	private static void registerDevelopmentHarnesses() {
		for (String name : DEVELOPMENT_HARNESSES) {
			Class<?> harness;
			try {
				harness = Class.forName(name);
			} catch (ClassNotFoundException absent) {
				continue;
			}
			try {
				harness.getMethod("register").invoke(null);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException("The development harness " + name + " could not register", e);
			}
		}
	}

	/** Curios draws what is in its slots itself, so the headphones tell it how to draw them. Only when Curios is there. */
	private static void onClientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
		if (com.createengines.compat.curios.CuriosCompat.installed())
			event.enqueueWork(com.createengines.client.compat.CuriosClient::register);
	}

	private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		forgetWorld();
	}

	/**
	 * The sound engine drops every voice when the world closes, and on a dimension change too; forget ours as well, or they
	 * keep that world's machines alive. A dimension change also drops the old world's block entities without telling them,
	 * so their window paint goes here.
	 */
	private static void forgetWorld() {
		com.createengines.content.refinery.ColumnWindows.clearAll();
		com.createengines.content.EngineNoteSound.clear();
		com.createengines.content.effects.EngineEffects.clearFlashes();
		com.createengines.content.MachineLoopSound.clear();
		com.createengines.content.starter.StarterWhirSound.clear();
		com.createengines.client.RainCaps.clear();
		com.createengines.client.CameraRumble.clear();
		com.createengines.client.designer.DesignerDyno.clear();
	}

	/**
	 * Dyed Engine Casing: the plate is grey steel and the dye tints it. The plain casing blocks hold the dye in their state;
	 * the parts casing is clad onto (cylinders, cranks, cams, manifolds, cased shafts and cogs) hold it in their block entity,
	 * which is also what a moving contraption's render world keeps for them.
	 */
	private static void registerCasingColours(RegisterColorHandlersEvent.Block event) {
		event.register((state, level, pos, tintIndex) -> (state.hasProperty(EngineCasingBlock.PAINT)
			? state.getValue(EngineCasingBlock.PAINT)
			: com.createengines.content.PaintedBlockEntity.at(level, pos)).tint(),
			net.minecraft.core.registries.BuiltInRegistries.BLOCK.stream()
				.filter(com.createengines.content.CasingPaint::isDyed)
				.toArray(net.minecraft.world.level.block.Block[]::new));
	}

	/**
	 * The lit sight windows of a refining column glow the colour of the fluid in them. The windows are tint index 1: break
	 * particles ask for index 0, and tinted that way the plate crumbled in the colour of the oil (an oak-log brown).
	 */
	private static void registerColumnColours(RegisterColorHandlersEvent.Block event) {
		event.register((state, level, pos, tintIndex) -> {
			if (tintIndex != 1)
				return 0xFFFFFF;
			int colour = com.createengines.engine.sim.WindowTint
				.byOrdinal(state.getValue(com.createengines.content.refinery.ColumnSectionBlock.TINT))
				.colour();
			// A fluid with no tint of its own leaves the state amber; the column says what colour it really is
			Integer painted = pos == null ? null : com.createengines.content.refinery.ColumnWindows.paintedAt(pos);
			if (painted != null)
				colour = painted;
			// Bright enough to read as lit even for a dark oil
			int r = (colour >> 16 & 0xFF), g = (colour >> 8 & 0xFF), b = (colour & 0xFF);
			return (r + (255 - r) / 4) << 16 | (g + (255 - g) / 4) << 8 | (b + (255 - b) / 4);
		}, com.createengines.registry.CEBlocks.COLUMN_SECTION.get(), com.createengines.registry.CERefineryBlocks.CATALYST_SECTION.get());
	}

	/** The frame draws the blueprint hung in it. */
	private static void registerRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(com.createengines.registry.CEBlockEntities.FRAMED_BLUEPRINT.get(),
			com.createengines.client.FramedBlueprintRenderer::new);
	}

	private static void registerParticles(RegisterParticleProvidersEvent event) {
		event.registerSpriteSet(CEParticles.GAS.get(), GasParticle.Provider::new);
		event.registerSpriteSet(CEParticles.EXHAUST_FLAME.get(), ExhaustFlameParticle.Provider::new);
		event.registerSpriteSet(CEParticles.FUEL_FLAME.get(), ExhaustFlameParticle.KindProvider::new);
		event.registerSpriteSet(CEParticles.SPARK.get(), SparkParticle.Provider::new);
		event.registerSpriteSet(CEParticles.GLOW.get(), com.createengines.client.particle.GlowParticle.Provider::new);
		event.registerSpriteSet(CEParticles.DRAUGHT.get(), com.createengines.client.particle.DraughtParticle.Provider::new);
	}

	/**
	 * The fluid layer of a bucket is drawn in the fluid's own tint, but only if the bucket has a colour handler that
	 * asks for it; without one every bucket's fluid is the grey of the water texture it is drawn from.
	 */
	private static void registerBucketColours(RegisterColorHandlersEvent.Item event) {
		// Every bucket the mod registers, so a new fluid cannot be left out and drawn white
		for (var entry : CreateEngines.REGISTRATE.getAll(net.minecraft.core.registries.Registries.ITEM))
			if (entry.get() instanceof net.minecraft.world.item.BucketItem bucket)
				event.register(new DynamicFluidContainerModel.Colors(), bucket);
	}
}
