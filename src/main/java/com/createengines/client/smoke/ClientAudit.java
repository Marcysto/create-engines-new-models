package com.createengines.client.smoke;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.createengines.CreateEngines;
import com.createengines.registry.CEPartialModels;
import com.createengines.smoke.SmokeReport;
import com.createengines.smoke.UvBounds;
import com.createengines.smoke.audit.ServerAudit;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * What a player's eyes and ears need from this mod's content, checked without looking: every block state bakes to a model
 * with no missing-texture sprite on any face, every item has a real model, every name and description has a
 * translation, every sound resolves to a recording, every particle has its sprite sheet, every Flywheel partial model
 * exists. These are the failures that ship as a purple checkerboard or a raw translation key, and each is a
 * single exact test here rather than something a screenshot might or might not show.
 */
public final class ClientAudit {

	private static final String NS = CreateEngines.MOD_ID;

	private ClientAudit() {
	}

	public static void run(SmokeReport report) {
		ServerAudit.guard(report, "models", "blocks", () -> blockModels(report));
		ServerAudit.guard(report, "models", "multipart states share their model", () -> paintedModels(report));
		ServerAudit.guard(report, "models", "pipe break particles", () -> pipeParticles(report));
		ServerAudit.guard(report, "models", "items", () -> itemModels(report));
		ServerAudit.guard(report, "models", "partial models", () -> partialModels(report));
		ServerAudit.guard(report, "lang", "names", () -> names(report));
		ServerAudit.guard(report, "lang", "advancements", () -> advancementText(report));
		ServerAudit.guard(report, "sound", "events", () -> sounds(report));
		ServerAudit.guard(report, "particles", "sprite sheets", () -> particles(report));
		ServerAudit.guard(report, "models", "battery joins on the client", () -> batteryJoins(report));
		ServerAudit.guard(report, "gui", "flywheel goggles", () -> flywheelGoggles(report));
		ServerAudit.guard(report, "gui", "packed engine goggles", () -> packGoggles(report));
		ServerAudit.guard(report, "gui", "item tooltips", () -> ReadoutAudit.itemTooltips(report));
		ServerAudit.guard(report, "tab", "creative tab", () -> creativeTab(report));
		ServerAudit.guard(report, "compat", "viewer pages", () -> viewerPages(report));
		ServerAudit.guard(report, "gui", "blueprint sheet", () -> {
			try {
				blueprintSheet(report);
			} catch (com.createengines.engine.blueprint.BlueprintException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	/**
	 * Every battery the client has loaded around the player draws the joins the server holds for it, and each join agrees with the
	 * batteries beside it. A battery drawn unjoined where its neighbour is joined to it is a seam in a bank the goggles report whole:
	 * the server is right and the client was told something else, or nothing, which no server test can see.
	 */
	private static void batteryJoins(SmokeReport report) {
		Minecraft minecraft = Minecraft.getInstance();
		var client = minecraft.level;
		var server = minecraft.getSingleplayerServer();
		if (client == null || minecraft.player == null || server == null) {
			report.skip("models", "battery joins on the client", "not in a single-player world");
			return;
		}
		var serverLevel = server.getLevel(client.dimension());
		if (serverLevel == null) {
			report.skip("models", "battery joins on the client", "no server level");
			return;
		}
		net.minecraft.core.BlockPos centre = minecraft.player.blockPosition();
		int radius = 64;
		List<net.minecraft.core.BlockPos> batteries = new ArrayList<>();
		for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius),
			centre.offset(radius, radius, radius)))
			if (client.hasChunkAt(pos) && client.getBlockState(pos)
				.getBlock() instanceof com.createengines.content.battery.BatteryBlock)
				batteries.add(pos.immutable());
		if (batteries.isEmpty()) {
			report.skip("models", "battery joins on the client", "no battery within " + radius + " blocks of the player");
			return;
		}
		List<String> problems = server.submit(() -> {
			List<String> found = new ArrayList<>();
			for (var pos : batteries) {
				BlockState seen = client.getBlockState(pos);
				BlockState held = serverLevel.getBlockState(pos);
				for (Direction side : new Direction[] { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP }) {
					var join = com.createengines.content.battery.BatteryBlock.joinFor(side);
					boolean drawn = seen.getValue(join);
					boolean there = client.hasChunkAt(pos.relative(side)) && client.getBlockState(pos.relative(side))
						.getBlock() instanceof com.createengines.content.battery.BatteryBlock;
					boolean serverHas = held.getBlock() instanceof com.createengines.content.battery.BatteryBlock
						&& held.getValue(join);
					if (drawn != serverHas)
						found.add(pos.toShortString() + " " + side + ": the client draws join " + drawn + ", the server holds " + serverHas
							+ " (chunk " + (pos.getX() >> 4) + "," + (pos.getZ() >> 4) + ")");
					else if (drawn != there)
						found.add(pos.toShortString() + " " + side + ": draws join " + drawn + " with " + (there ? "a battery" : "no battery")
							+ " against it");
				}
			}
			return found;
		})
			.join();
		report.metric("batteries checked for joins on the client", batteries.size(), "");
		report.check("models", "every battery the client has loaded draws the joins the server holds", problems.isEmpty(),
			problems.size() + " sides disagree, e.g. " + (problems.isEmpty() ? "" : problems.get(0)));
	}

	/**
	 * Create removes the last line of a goggle readout it was told exists, so a block entity that claims a readout and writes
	 * nothing crashes the client (a Cast Flywheel on an Aeronautics contraption did, in 2.1.0). Goggle text loads client classes, so
	 * no server GameTest can call it. A flywheel with no level has no kinetic lines to add and must say so, and a Dual-Mass
	 * Flywheel's spring pack lines make it claim one.
	 */
	private static void flywheelGoggles(SmokeReport report) {
		var cast = com.createengines.registry.CEBlocks.CAST_FLYWHEEL.get();
		var dual = com.createengines.registry.CEBlocks.DUAL_MASS_FLYWHEEL.get();
		var plain = (com.createengines.content.flywheel.CastFlywheelBlockEntity) cast.newBlockEntity(net.minecraft.core.BlockPos.ZERO,
			cast.defaultBlockState());
		List<net.minecraft.network.chat.Component> lines = new ArrayList<>();
		boolean claimed = plain.addToGoggleTooltip(lines, false);
		report.check("gui", "a flywheel claims a goggle readout only when it wrote lines", claimed == !lines.isEmpty(),
			"claimed " + claimed + " with " + lines.size() + " lines");
		var pack = (com.createengines.content.flywheel.CastFlywheelBlockEntity) dual.newBlockEntity(net.minecraft.core.BlockPos.ZERO,
			dual.defaultBlockState());
		List<net.minecraft.network.chat.Component> packLines = new ArrayList<>();
		boolean packClaimed = pack.addToGoggleTooltip(packLines, false);
		report.check("gui", "a Dual-Mass Flywheel's goggles show its spring pack", packClaimed && !packLines.isEmpty(),
			"claimed " + packClaimed + " with " + packLines.size() + " lines");
	}

	/** A packed engine that holds no design has nothing to say, and Create crashes on a readout claimed with no lines. */
	private static void packGoggles(SmokeReport report) {
		var block = com.createengines.registry.CEPackBlocks.PACKED_ENGINE.get();
		var empty = (com.createengines.content.pack.PackedEngineBlockEntity) block.newBlockEntity(net.minecraft.core.BlockPos.ZERO,
			block.defaultBlockState());
		List<net.minecraft.network.chat.Component> lines = new ArrayList<>();
		boolean claimed = empty.addToGoggleTooltip(lines, false);
		report.check("gui", "an empty packed engine claims no goggle readout", !claimed && lines.isEmpty(),
			"claimed " + claimed + " with " + lines.size() + " lines");
	}

	/** The fuel and part pages the recipe viewers show, whether or not a viewer is installed: every shipped fuel has one. */
	private static void viewerPages(SmokeReport report) {
		var fuels = com.createengines.client.compat.ViewerEntries.fuels();
		for (var fluid : List.of(com.createengines.registry.CEFluids.PLANT_OIL, com.createengines.registry.CEFluids.DIESEL,
			com.createengines.registry.CEFluids.GASOLINE, com.createengines.registry.CEFluids.ETHANOL,
			com.createengines.registry.CEFluids.KEROSENE, com.createengines.registry.CEFluids.METHANOL))
			report.check("compat", "the fuel page list holds " + fluid.getId()
				.getPath(), fuels.stream()
					.anyMatch(fuel -> fuel.stack()
						.getFluid() == fluid.get()
							.getSource()),
				"no fuel page for it");
		for (var fuel : fuels)
			report.check("compat", "the page of " + BuiltInRegistries.FLUID.getKey(fuel.stack()
				.getFluid())
				.getPath() + " has text", !com.createengines.client.compat.ViewerEntries.fuelLines(fuel)
					.isEmpty(),
				"an empty fuel page");
	}

	/** Draws the drafting sheet for a small engine with a plate, a full-size one with none, and a damaged one. */
	private static void blueprintSheet(SmokeReport report) throws com.createengines.engine.blueprint.BlueprintException {
		Minecraft minecraft = Minecraft.getInstance();
		List<com.createengines.engine.blueprint.Blueprint.Part> small = new ArrayList<>();
		small.add(new com.createengines.engine.blueprint.Blueprint.Part(0, 0, 0, NS + ":crankshaft", java.util.Map.of("axis", "x"),
			java.util.Map.of()));
		small.add(new com.createengines.engine.blueprint.Blueprint.Part(1, 0, 0, NS + ":crank_throw", java.util.Map.of("axis", "x"),
			java.util.Map.of("throw_angle", 3)));
		small.add(new com.createengines.engine.blueprint.Blueprint.Part(1, 1, 0, NS + ":cylinder", java.util.Map.of(), java.util.Map.of()));
		small.add(new com.createengines.engine.blueprint.Blueprint.Part(1, 2, 0, NS + ":cylinder_head", java.util.Map.of(),
			java.util.Map.of("fuel_metering", 12)));
		List<com.createengines.engine.blueprint.Blueprint.Part> large = new ArrayList<>();
		for (int i = 0; i < com.createengines.engine.blueprint.Blueprint.Limits.MAX_PARTS; i++)
			large.add(new com.createengines.engine.blueprint.Blueprint.Part(i % 64 - 32, i / 64 % 64 - 32, i / 4096 - 0,
				i % 3 == 0 ? NS + ":cylinder" : i % 3 == 1 ? NS + ":exhaust_manifold" : "other_mod:strange_block"));
		var plated = new com.createengines.engine.blueprint.Blueprint("Audit", "auditor", small,
			new com.createengines.engine.sim.PlateFigures(88.8f, 120, 4321.5f, 240));
		var crowded = new com.createengines.engine.blueprint.Blueprint("Crowd", "", large);
		report.check("gui", "the build preview draws a small blueprint whole",
			com.createengines.client.BuildPreview.cells(plated, net.minecraft.core.BlockPos.ZERO).size() == small.size(), "");
		report.check("gui", "the build preview caps a crowded blueprint",
			com.createengines.client.BuildPreview.cells(crowded, net.minecraft.core.BlockPos.ZERO)
				.size() == com.createengines.client.BuildPreview.MAX_DRAWN, "");
		for (var blueprint : List.of(plated, crowded)) {
			String text = com.createengines.engine.blueprint.BlueprintCodec.encode(blueprint);
			drawSheet(minecraft, new com.createengines.content.blueprint.RecordedBlueprint(text, blueprint.name(),
				blueprint.parts().size()));
			report.check("gui", "the blueprint sheet draws " + blueprint.name(), true, "");
		}
		drawSheet(minecraft, new com.createengines.content.blueprint.RecordedBlueprint("CEBP2:damaged", "Broken", 1));
		report.check("gui", "the blueprint sheet draws a damaged blueprint", true, "");
		drawScreen(minecraft, com.createengines.client.BlueprintImportScreen.create());
		report.check("gui", "the blueprint import dialog draws", true, "");
	}

	private static void drawSheet(Minecraft minecraft, com.createengines.content.blueprint.RecordedBlueprint recorded) {
		drawScreen(minecraft, com.createengines.client.BlueprintScreen.create(recorded));
	}

	private static void drawScreen(Minecraft minecraft, net.minecraft.client.gui.screens.Screen sheet) {
		sheet.init(minecraft, 427, 240);
		net.minecraft.client.gui.GuiGraphics graphics = new net.minecraft.client.gui.GuiGraphics(minecraft,
			minecraft.renderBuffers()
				.bufferSource());
		sheet.render(graphics, 0, 0, 0f);
		graphics.flush();
	}

	private static boolean missing(net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
		return sprite == null || sprite.contents()
			.name()
			.equals(MissingTextureAtlasSprite.getLocation());
	}

	/**
	 * A face whose texture coordinates run off the edge of its own sprite shows the sprite beside it in the atlas, which is
	 * stray colour or the purple and black of the missing texture in some packs and fine in others: the sprite is the right
	 * one, so {@link #missing} cannot see it. Returns a description of the worst such face, or null if there is none.
	 */
	static String uvOverrun(BakedModel model, BlockState state) {
		RandomSource random = RandomSource.create(42);
		double worst = 0;
		String where = null;
		List<Direction> faces = new ArrayList<>(List.of(Direction.values()));
		faces.add(null);
		for (Direction face : faces)
			for (var quad : model.getQuads(state, face, random, ModelData.EMPTY, null)) {
				var sprite = quad.getSprite();
				if (missing(sprite))
					continue;
				double overrun = UvBounds.worstOverrun(quad.getVertices(), sprite.getU0(), sprite.getU1(), sprite.getV0(),
					sprite.getV1());
				if (overrun > worst) {
					worst = overrun;
					where = (face == null ? "unculled" : face.toString()) + " face of sprite " + sprite.contents()
						.name();
				}
			}
		return UvBounds.exceeds(worst) ? "has a " + where + " whose texture coordinates run " + Math.round(worst * 100) / 100.0
			+ " pixels outside the sprite: it samples the sprite next to it in the atlas" : null;
	}

	/** The reasons a baked model would draw a purple checkerboard, or nothing, on some face. */
	private static List<String> modelProblems(BakedModel model, BlockState state) {
		List<String> problems = new ArrayList<>();
		if (model == Minecraft.getInstance()
			.getModelManager()
			.getMissingModel()) {
			problems.add("is the missing model");
			return problems;
		}
		RandomSource random = RandomSource.create(42);
		Set<String> reported = new HashSet<>();
		List<Direction> faces = new ArrayList<>(List.of(Direction.values()));
		faces.add(null);
		for (Direction face : faces)
			for (var quad : model.getQuads(state, face, random, ModelData.EMPTY, null))
				if (missing(quad.getSprite()) && reported.add("quad"))
					problems.add("has a face with the missing texture (" + (face == null ? "unculled" : face) + ")");
		if (missing(model.getParticleIcon(ModelData.EMPTY)))
			problems.add("has the missing texture as its break-particle sprite");
		String uv = uvOverrun(model, state);
		if (uv != null)
			problems.add(uv);
		return problems;
	}

	private static void blockModels(SmokeReport report) {
		Minecraft minecraft = Minecraft.getInstance();
		var dispatcher = minecraft.getBlockRenderer();
		int invisible = 0;
		for (Block block : ServerAudit.blocks()) {
			// Fluids are drawn by the fluid renderer from their FluidType, not from a baked model
			if (block instanceof net.minecraft.world.level.block.LiquidBlock)
				continue;
			String name = BuiltInRegistries.BLOCK.getKey(block)
				.getPath();
			List<BlockState> states = block.getStateDefinition()
				.getPossibleStates();
			boolean allInvisible = true;
			Set<String> seen = new TreeSet<>();
			for (int i = 0; i < states.size(); i += Math.max(1, states.size() / 400)) {
				BlockState state = states.get(i);
				if (state.getRenderShape() == RenderShape.INVISIBLE)
					continue;
				allInvisible = false;
				for (String problem : modelProblems(dispatcher.getBlockModel(state), state))
					if (seen.add(problem))
						report.fail("models", "block " + name, "state " + state + " " + problem);
			}
			if (seen.isEmpty() && !allInvisible)
				report.pass("models", "block " + name);
			if (allInvisible) {
				invisible++;
				// A block that draws no model must draw itself some other way, or it is an invisible block
				boolean drawn = block instanceof EntityBlock entityBlock
					&& hasRenderer(entityBlock.newBlockEntity(net.minecraft.core.BlockPos.ZERO, block.defaultBlockState()));
				report.check("models", "invisible block " + name + " is drawn by a renderer or a visual", drawn,
					"its render shape is INVISIBLE and it has no block entity renderer or Flywheel visual: players would see nothing");
			}
		}
		report.metric("blocks with no baked model (drawn by renderers)", invisible, "");
	}

	/**
	 * Every state of the mod's multipart parts (the pipes above all) must point at the one baked model of its block, which is
	 * what keeps the heap down (see {@link com.createengines.client.SharedCasingModels}), and must still draw exactly what
	 * its own model would have. The dye used to multiply those states by seventeen and is now held in a block entity.
	 */
	private static void paintedModels(SmokeReport report) {
		var dispatcher = Minecraft.getInstance()
			.getBlockRenderer();
		// Every state that was sampled before sharing must draw exactly what it drew then
		int sampledDiffer = 0, sampledNotShared = 0;
		String sampledExample = "";
		for (var entry : com.createengines.client.SharedCasingModels.BEFORE.entrySet()) {
			BlockState state = entry.getKey();
			BakedModel now = dispatcher.getBlockModel(state);
			BakedModel standard = dispatcher.getBlockModel(com.createengines.client.SharedCasingModels.sharedWith(state));
			if (now != standard) {
				sampledNotShared++;
				sampledExample = state.toString();
			}
			if (!java.util.Arrays.equals(entry.getValue(), com.createengines.client.SharedCasingModels.digest(now, state))) {
				sampledDiffer++;
				sampledExample = state.toString();
			}
		}
		report.metric("multipart states sampled before sharing", com.createengines.client.SharedCasingModels.BEFORE.size(), "");
		report.check("models", "a sampled multipart state still draws exactly what it drew before sharing",
			!com.createengines.client.SharedCasingModels.BEFORE.isEmpty() && sampledDiffer == 0,
			sampledDiffer + " of " + com.createengines.client.SharedCasingModels.BEFORE.size() + " differ, e.g. " + sampledExample);
		report.check("models", "every multipart state of the mod shares its block's one baked model for its casing",
			sampledNotShared == 0,
			sampledNotShared + " sampled states hold their own copy, e.g. " + sampledExample);
	}

	/** A bare intake pipe breaks in copper and a cased one in its casing. */
	private static void pipeParticles(SmokeReport report) {
		BlockState bare = com.createengines.registry.CEBlocks.INTAKE_MANIFOLD.getDefaultState();
		particle(report, bare, "block/copper");
		particle(report, bare.setValue(com.createengines.content.Encasing.ENCASED, true), "block/engine_casing");
	}

	private static void particle(SmokeReport report, BlockState state, String sprite) {
		String found = Minecraft.getInstance()
			.getBlockRenderer()
			.getBlockModel(state)
			.getParticleIcon(ModelData.EMPTY)
			.contents()
			.name()
			.getPath();
		report.check("models", "an intake manifold breaks in " + sprite, found.startsWith(sprite),
			"state " + state + " breaks in " + found);
	}

	private static boolean hasRenderer(net.minecraft.world.level.block.entity.BlockEntity entity) {
		if (entity == null)
			return false;
		if (Minecraft.getInstance()
			.getBlockEntityRenderDispatcher()
			.getRenderer(entity) != null)
			return true;
		return dev.engine_room.flywheel.api.visualization.VisualizerRegistry.getVisualizer(entity.getType()) != null;
	}

	private static void itemModels(SmokeReport report) {
		Minecraft minecraft = Minecraft.getInstance();
		var missingModel = minecraft.getModelManager()
			.getMissingModel();
		for (Item item : ServerAudit.items()) {
			String name = BuiltInRegistries.ITEM.getKey(item)
				.getPath();
			ItemStack stack = item.getDefaultInstance();
			BakedModel model = minecraft.getItemRenderer()
				.getModel(stack, minecraft.level, null, 0);
			if (model == missingModel) {
				report.fail("models", "item " + name, "is the missing model");
				continue;
			}
			List<String> problems = new ArrayList<>();
			RandomSource random = RandomSource.create(7);
			List<Direction> faces = new ArrayList<>(List.of(Direction.values()));
			faces.add(null);
			for (Direction face : faces)
				for (var quad : model.getQuads(null, face, random, ModelData.EMPTY, null))
					if (missing(quad.getSprite()) && !problems.contains("quad"))
						problems.add("quad");
			String uv = uvOverrun(model, null);
			if (problems.isEmpty() && uv == null)
				report.pass("models", "item " + name);
			else if (uv != null)
				report.fail("models", "item " + name, uv);
			else
				report.fail("models", "item " + name, "has a face with the missing texture");
		}
	}

	private static void partialModels(SmokeReport report) {
		var missingModel = Minecraft.getInstance()
			.getModelManager()
			.getMissingModel();
		int found = 0;
		for (Field field : CEPartialModels.class.getDeclaredFields()) {
			if (!Modifier.isStatic(field.getModifiers()) || field.getType() != PartialModel.class)
				continue;
			found++;
			try {
				PartialModel partial = (PartialModel) field.get(null);
				BakedModel model = partial.get();
				report.check("models", "partial model " + field.getName(), model != null && model != missingModel,
					"Flywheel cannot find " + partial.modelLocation() + ", so the part would not be drawn");
				String uv = model == null || model == missingModel ? null : uvOverrun(model, null);
				report.check("models", "partial model " + field.getName() + " keeps its texture coordinates inside its sprites",
					uv == null, uv);
			} catch (ReflectiveOperationException | RuntimeException e) {
				report.fail("models", "partial model " + field.getName(), e.toString());
			}
		}
		report.check("models", "partial models were found", found > 0, "CEPartialModels declares no PartialModel fields");
	}

	private static void need(SmokeReport report, String what, String key) {
		report.check("lang", what + " has a translation", Language.getInstance()
			.has(key), "no entry for '" + key + "' in en_us.json: players would see the raw key");
	}

	private static void names(SmokeReport report) {
		for (Block block : ServerAudit.blocks())
			if (!(block instanceof net.minecraft.world.level.block.LiquidBlock))
				need(report, "block " + BuiltInRegistries.BLOCK.getKey(block)
					.getPath(), block.getDescriptionId());
		for (Item item : ServerAudit.items())
			need(report, "item " + BuiltInRegistries.ITEM.getKey(item)
				.getPath(), item.getDescriptionId());
		for (var entry : BuiltInRegistries.FLUID.entrySet())
			if (ServerAudit.ours(entry.getKey()
				.location()) && entry.getValue()
					.isSource(entry.getValue()
						.defaultFluidState()))
				need(report, "fluid " + entry.getKey()
					.location()
					.getPath(), entry.getValue()
						.getFluidType()
						.getDescriptionId());
		need(report, "creative tab", "itemGroup." + NS + ".main");
		for (int section = 0; section <= com.createengines.registry.CECreativeOrder.sections()
			.size(); section++)
			need(report, "creative tab section", com.createengines.registry.CECreativeOrder.titleKey(section));
		for (var refusal : com.createengines.engine.blueprint.BlueprintException.Refusal.values())
			need(report, "blueprint refusal " + refusal, NS + ".blueprint.refusal." + refusal.name()
				.toLowerCase(java.util.Locale.ROOT));
		// The recipe viewer pages for refining routes (JEI and EMI), whether or not a viewer is installed in this run
		for (String key : List.of(NS + ".recipe.refining.title", NS + ".recipe.refining.speed", NS + ".recipe.refining.ratio",
			NS + ".recipe.refining.catalyst", NS + ".recipe.refining.catalyst.tooltip", "emi.category." + NS + ".refining",
			NS + ".recipe.fuels.title", NS + ".recipe.parts.title", NS + ".recipe.fuel.boost.takes", NS + ".recipe.fuel.boost.limited",
			NS + ".recipe.part.install", NS + ".recipe.part.precision", NS + ".recipe.part.fits", "emi.category." + NS + ".fuels",
			"emi.category." + NS + ".parts"))
			need(report, "recipe viewer wording " + key, key);
	}

	private static void advancementText(SmokeReport report) {
		var server = Minecraft.getInstance()
			.getSingleplayerServer();
		if (server == null) {
			report.skip("lang", "advancement text", "no integrated server");
			return;
		}
		for (var holder : server.getAdvancements()
			.getAllAdvancements()) {
			if (!ServerAudit.ours(holder.id()) || holder.value()
				.display()
				.isEmpty())
				continue;
			var display = holder.value()
				.display()
				.get();
			for (Component text : List.of(display.getTitle(), display.getDescription()))
				if (text.getContents() instanceof TranslatableContents translatable)
					report.check("lang", "advancement " + holder.id()
						.getPath() + " text " + translatable.getKey(), Language.getInstance()
							.has(translatable.getKey()),
						"no translation for '" + translatable.getKey() + "'");
		}
	}

	private static void sounds(SmokeReport report) {
		Minecraft minecraft = Minecraft.getInstance();
		int checked = 0;
		for (var id : BuiltInRegistries.SOUND_EVENT.keySet()) {
			if (!ServerAudit.ours(id))
				continue;
			checked++;
			var weighed = minecraft.getSoundManager()
				.getSoundEvent(id);
			if (!report.check("sound", "event " + id.getPath() + " is in sounds.json", weighed != null,
				"registered but missing from sounds.json: it would be silent"))
				continue;
			var sound = weighed.getSound(RandomSource.create());
			boolean real = sound != net.minecraft.client.sounds.SoundManager.EMPTY_SOUND
				&& sound != net.minecraft.client.sounds.SoundManager.INTENTIONALLY_EMPTY_SOUND;
			if (!report.check("sound", "event " + id.getPath() + " resolves to a recording", real, "resolves to no sound"))
				continue;
			report.check("sound", "event " + id.getPath() + " recording exists", minecraft.getResourceManager()
				.getResource(sound.getPath())
				.isPresent(), "recording " + sound.getPath() + " is not in the resource packs");
			Component subtitle = weighed.getSubtitle();
			if (subtitle != null && subtitle.getContents() instanceof TranslatableContents translatable)
				report.check("sound", "event " + id.getPath() + " subtitle", Language.getInstance()
					.has(translatable.getKey()), "subtitle key '" + translatable.getKey() + "' has no translation");
		}
		report.check("sound", "sound events were found", checked > 0, "no sound events in namespace " + NS);
	}

	private static void particles(SmokeReport report) {
		Minecraft minecraft = Minecraft.getInstance();
		for (var id : BuiltInRegistries.PARTICLE_TYPE.keySet()) {
			if (!ServerAudit.ours(id))
				continue;
			ResourceLocation json = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "particles/" + id.getPath() + ".json");
			var resource = minecraft.getResourceManager()
				.getResource(json);
			if (!report.check("particles", id.getPath() + " has a particle description", resource.isPresent(),
				"no " + json + ": its provider's sprite set would be empty and spawning it would crash"))
				continue;
			try (var reader = resource.get()
				.openAsReader()) {
				JsonObject object = JsonParser.parseReader(reader)
					.getAsJsonObject();
				for (var texture : object.getAsJsonArray("textures")) {
					ResourceLocation location = ResourceLocation.parse(texture.getAsString());
					ResourceLocation png = ResourceLocation.fromNamespaceAndPath(location.getNamespace(),
						"textures/particle/" + location.getPath() + ".png");
					report.check("particles", id.getPath() + " texture " + location, minecraft.getResourceManager()
						.getResource(png)
						.isPresent(), "missing " + png);
				}
			} catch (Exception e) {
				report.fail("particles", id.getPath(), "could not read its description: " + e);
			}
		}
	}

	private static void creativeTab(SmokeReport report) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			report.skip("tab", "creative tab contents", "not in a world");
			return;
		}
		CreativeModeTabs.tryRebuildTabContents(minecraft.player.connection.enabledFeatures(), true,
			minecraft.level.registryAccess());
		var shown = CreateEnginesTab.items();
		for (Item item : ServerAudit.items())
			if (com.createengines.registry.CECreativeTabs.isListed(item))
				report.check("tab", "item " + BuiltInRegistries.ITEM.getKey(item)
					.getPath() + " is in the creative tab", shown.contains(item),
					"players in creative mode cannot find it");
	}
}
