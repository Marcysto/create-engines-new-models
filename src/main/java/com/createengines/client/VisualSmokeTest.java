package com.createengines.client;

import static com.createengines.client.VisualSmokeTestScenes.*;
import static com.createengines.client.VisualSmokeTestEffects.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import com.createengines.CreateEngines;
import com.createengines.content.EnginePoses;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.CrankGeometry;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.gui.ScreenOpener;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Development aid, off unless the {@code visualSmokeTest} run is used: creates a flat creative world, builds the
 * single-cylinder {@link TestEngine}, takes screenshots from fixed viewpoints while it cranks and
 * runs (some wearing Engineer's Goggles), then quits. Screenshots land in {@code run/screenshots}.
 */
public final class VisualSmokeTest {

	static final String PROPERTY = "create_engines.visualSmokeTest";
	/** Run only the newest Ponder pages (gradle {@code -PsmokeScenes}), for a short check of those. */
	static final String SCENES_ONLY = "create_engines.visualSmokeTest.scenes";

	/** Run only the twin-rotor engine (gradle {@code -PsmokeRotary}), for a short look at the rotary parts. */
	static final String ROTARY_ONLY = "create_engines.visualSmokeTest.rotary";

	/** Run only the flywheel, dynamometer, variable turbo and bank builder (gradle {@code -PsmokeNewParts}). */
	static final String NEW_PARTS_ONLY = "create_engines.visualSmokeTest.newParts";

	/** Run only the engines' smoke, steam, sparks and bubbles (gradle {@code -PsmokeEffects}). */
	static final String EFFECTS_ONLY = "create_engines.visualSmokeTest.effects";

	/** Run only the wear mode's wrecks (gradle {@code -PsmokeWear}): a thrown rod and its broken head, a blown gasket and a seized piston, each against a sound engine. */
	static final String WEAR_ONLY = "create_engines.visualSmokeTest.wear";

	/** Run only the pushrod close-up (gradle {@code -PsmokePushrods}): one cylinder with its cam beside the block. */
	static final String PUSHRODS_ONLY = "create_engines.visualSmokeTest.pushrods";
	/** Run only the casing wall (gradle {@code -PsmokeCasings}): every casing plate in a row of dyes. */
	static final String CASINGS_ONLY = "create_engines.visualSmokeTest.casings";
	/** Run only the rain cap close-up (gradle {@code -PsmokeRainCap}): a cap on the first engine's exhaust outlet. */
	static final String RAIN_CAP_ONLY = "create_engines.visualSmokeTest.rainCap";
	/** Run only the window casing close-up (gradle {@code -PsmokeWindow}): the first engine's crank behind glass. */
	static final String WINDOW_ONLY = "create_engines.visualSmokeTest.window";

	/** Run only the refinery (gradle {@code -PsmokeRefinery}): a working column with a flare stack and a basin's goggle line. */
	static final String REFINERY_ONLY = "create_engines.visualSmokeTest.refinery";

	/** Run only the sound bench (gradle {@code -PsmokeSound}, driven by tools/sound_bench.py): see {@link ShowcaseRunSoundBench}. */
	static final String SOUND_ONLY = "create_engines.visualSmokeTest.sound";

	record Step(int tick, Runnable action) {
	}

	/** Where the spark engine stands, relative to the first. */
	static final BlockPos SPARK_OFFSET = new BlockPos(12, 0, 0);

	static final List<Step> STEPS = new ArrayList<>();
	static boolean worldRequested;
	static int ticksInWorld = -1;
	static BlockPos origin = BlockPos.ZERO;

	private VisualSmokeTest() {
	}

	public static void register() {
		if (!Boolean.getBoolean(PROPERTY))
			return;
		if (Boolean.getBoolean(SOUND_ONLY)) {
			ShowcaseRunSoundBench.register();
			return;
		}
		CreateEngines.LOGGER.info("Visual smoke test enabled");
		NeoForge.EVENT_BUS.addListener(VisualSmokeTest::onClientTick);
		NeoForge.EVENT_BUS.addListener(VisualSmokeTest::onRenderFrame);
		NeoForge.EVENT_BUS.addListener(VisualSmokeTestEffects::onPlaySound);
		schedule();
	}

	static void schedule() {
		STEPS.add(new Step(40, () -> {
			Minecraft.getInstance().options.hideGui = true;
			server(server -> {
				var level = server.overworld();
				int y = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, new BlockPos(0, 0, 3))
					.getY();
				origin = new BlockPos(0, y, 3);
				command(server, "gamerule sendCommandFeedback false");
				command(server, "gamerule doDaylightCycle false");
				command(server, "gamerule doMobSpawning false");
				command(server, "time set noon");
				TestEngine.build(level, origin, true);
			});
		}));

		if (Boolean.getBoolean(ROTARY_ONLY)) {
			rotaryBench(100);
			return;
		}

		if (Boolean.getBoolean(PUSHRODS_ONLY)) {
			pushrods(60);
			return;
		}

		if (Boolean.getBoolean(CASINGS_ONLY)) {
			casings(60);
			return;
		}

		if (Boolean.getBoolean(REFINERY_ONLY)) {
			refinery(60);
			return;
		}

		if (Boolean.getBoolean(RAIN_CAP_ONLY)) {
			rainCap(60);
			return;
		}

		if (Boolean.getBoolean(WINDOW_ONLY)) {
			windowCasing(60);
			return;
		}

		if (Boolean.getBoolean(EFFECTS_ONLY)) {
			effects(60);
			return;
		}

		if (Boolean.getBoolean(WEAR_ONLY)) {
			wear(60);
			return;
		}

		if (Boolean.getBoolean(NEW_PARTS_ONLY)) {
			newParts(100);
			return;
		}

		if (Boolean.getBoolean(SCENES_ONLY)) {
			// Goggle lines that used to run off the screen, then the new pages
			STEPS.add(new Step(100, () -> {
				Minecraft.getInstance().options.hideGui = false;
				server(server -> command(server, "item replace entity @a armor.head with create:goggles"));
			}));
			goggles("head", 110, 4.5, 4.0, 1.0, 45, 0);
			goggles("crankshaft", 130, 1.5, 2.0, 0.4, 0, 28);
			goggles("cylinder", 150, 2.5, 2.0, -0.5, 0, 2.3f);
			// The troubleshooting pages: the second page of the starter, the third of the crankshaft
			ponderScene("troubleshooting_start", 200, CEBlocks.STARTER::asStack, 1, 150, 400, 700, 1000, 1300);
			ponderScene("troubleshooting_running", 1700, CEBlocks.CRANKSHAFT::asStack, 3, 150, 400, 700, 1000, 1300);
			newBlocks(3100);
			return;
		}

		// Cranking on the starter: from the intake side, then from the camshaft side
		frames("cranking_front", 100, 2.5, 2.0, -1.2, 0, 9.5f);
		frames("cranking_back", 140, 2.5, 2.0, 6.2, 180, 9.5f);
		STEPS.add(new Step(180, () -> view(-2.5, 6.5, -1.5, -55, 37)));
		STEPS.add(new Step(195, () -> shot("overview_cranking")));

		// Release the starter; the engine should carry on by itself
		STEPS.add(new Step(260, () -> server(server -> server.overworld()
			.removeBlock(origin.offset(TestEngine.STARTER_POWER), false))));
		frames("running_front", 400, 2.5, 2.0, -1.2, 0, 9.5f);
		frames("running_back", 440, 2.5, 2.0, 6.2, 180, 9.5f);
		frames("valves", 480, -0.5, 4.6, 4.5, -116.6f, 19.7f);
		// Looking straight down the crank axis, so the throw turns in the picture plane
		frames("along_crank", 500, -1.5, 2.0, 2.5, -90, 8.8f);
		STEPS.add(new Step(525, () -> view(-2.5, 6.5, -1.5, -55, 37)));
		STEPS.add(new Step(538, () -> shot("overview_running")));

		// Goggles on each component
		STEPS.add(new Step(540, () -> {
			Minecraft.getInstance().options.hideGui = false;
			server(server -> command(server, "item replace entity @a armor.head with create:goggles"));
		}));
		goggles("crankshaft", 545, 1.5, 2.0, 0.4, 0, 28);
		goggles("cylinder", 565, 2.5, 2.0, -0.5, 0, 2.3f);
		goggles("cam_lobe", 585, 2.5, 6.5, 1.6, 0, 59.5f);
		goggles("head", 605, 4.5, 4.0, 1.0, 45, 0);
		goggles("starter", 625, 1.5, 0.0, 0.0, 0, 2.7f);
		// Ponder scenes, which draw engine parts with the fallback renderers rather than Flywheel
		ponder("crankshaft", 660, CEBlocks.CRANK_THROW::asStack, 160, 420);
		ponder("cylinder", 1120, CEBlocks.CYLINDER::asStack, 300, 600);
		ponder("camshaft", 1780, CEBlocks.CAM_LOBE::asStack, 300, 560);
		ponder("airflow", 2400, CEBlocks.AIR_INTAKE::asStack, 340, 450);
		ponder("starter", 2900, CEBlocks.STARTER::asStack, 220, 420);
		// Buckets in the hotbar: each fluid layer should wear its own colour, not the grey of the water texture
		STEPS.add(new Step(3340, () -> {
			Minecraft.getInstance().options.hideGui = false;
			server(server -> {
				for (String bucket : List.of("plant_oil_bucket", "diesel_bucket", "engine_oil_bucket"))
					command(server, "give @a create_engines:" + bucket);
			});
			view(2.5, 2.0, -0.5, 0, 2.3f);
		}));
		STEPS.add(new Step(3365, () -> shot("buckets")));

		// A piston with no connecting rod isn't tied to the crank, so it must stay put while the crank turns
		STEPS.add(new Step(3370, () -> {
			Minecraft.getInstance().options.hideGui = true;
			server(server -> {
				var level = server.overworld();
				BlockPos cylinder = origin.offset(TestEngine.CYLINDER);
				level.setBlock(cylinder, level.getBlockState(cylinder)
					.setValue(CylinderBlock.HAS_ROD, false), 3);
				level.setBlock(origin.offset(TestEngine.STARTER_POWER), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
			});
		}));
		frames("no_rod", 3400, 2.5, 2.0, -0.5, 0, 2.3f);
		ponder("lubrication", 3450, () -> CEFluids.ENGINE_OIL.getBucket()
			.orElseThrow()
			.getDefaultInstance(), 150, 330, 560, 700, 880);

		// A spark engine beside it: gasoline, a spark plug, a battery on the crank's shaft line, and real pipes
		// leading to its intake and exhaust openings
		STEPS.add(new Step(4400, () -> {
			Minecraft.getInstance().options.hideGui = true;
			server(server -> {
				var level = server.overworld();
				BlockPos spark = origin.offset(SPARK_OFFSET);
				TestEngine.buildSpark(level, spark, true);
				level.removeBlock(spark.offset(TestEngine.AIR_INTAKE), false);
				level.removeBlock(spark.offset(TestEngine.EXHAUST), false);
				BlockPos intake = spark.offset(TestEngine.AIR_INTAKE);
				level.setBlock(intake.north(), pipe(CEBlocks.INTAKE_MANIFOLD.get(), Direction.SOUTH, Direction.WEST), 3);
				level.setBlock(intake.north()
					.west(), CEBlocks.AIR_INTAKE.getDefaultState()
						.setValue(PortOpeningBlock.FACING, Direction.WEST),
					3);
				level.setBlock(intake, pipe(CEBlocks.THROTTLE.get(), Direction.SOUTH, Direction.NORTH), 3);
				BlockPos exhaust = spark.offset(TestEngine.EXHAUST);
				level.setBlock(exhaust.above(2), CEBlocks.EXHAUST_OUTLET.getDefaultState()
					.setValue(PortOpeningBlock.FACING, Direction.UP), 3);
				level.setBlock(exhaust.above(), pipe(CEBlocks.EXHAUST_MANIFOLD.get(), Direction.UP, Direction.DOWN), 3);
				level.setBlock(exhaust, pipe(CEBlocks.EXHAUST_MANIFOLD.get(), Direction.EAST, Direction.UP), 3);
			});
		}));
		STEPS.add(new Step(4700, () -> server(server -> server.overworld()
			.removeBlock(origin.offset(SPARK_OFFSET)
				.offset(TestEngine.STARTER_POWER), false))));
		frames("spark_front", 4900, SPARK_OFFSET.getX() + 2.5, 2.0, -1.2, 0, 9.5f);
		frames("spark_pipes", 4950, SPARK_OFFSET.getX() - 1.5, 6.0, -2.5, -35, 32);
		STEPS.add(new Step(5000, () -> view(SPARK_OFFSET.getX() - 2.5, 6.5, -1.5, -55, 37)));
		STEPS.add(new Step(5015, () -> shot("spark_overview")));
		STEPS.add(new Step(5020, () -> Minecraft.getInstance().options.hideGui = false));
		goggles("spark_battery", 5025, SPARK_OFFSET.getX() + 1.5, 3.0, 0.4, 0, 28);
		goggles("spark_head", 5045, SPARK_OFFSET.getX() + 4.5, 4.0, 1.0, 45, 0);
		goggles("spark_cylinder", 5065, SPARK_OFFSET.getX() + 2.5, 2.0, -0.5, 0, 2.3f);
		ponder("spark", 5100, CEBlocks.ALTERNATOR::asStack, 250, 450, 650);
		ponder("throttle", 5900, CEBlocks.THROTTLE::asStack, 250, 650, 1000);
		ponder("mixture", 7050, CEItems.FUEL_INJECTOR::asStack, 250, 650);
		// Blocks added later, standing in the world: a turbo, an oil sump and a motor-driven transmission
		STEPS.add(new Step(7720, () -> {
			Minecraft.getInstance().options.hideGui = true;
			server(server -> {
				var level = server.overworld();
				BlockPos base = origin.offset(24, 0, 0);
				var x = net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS;
				level.setBlock(base.offset(0, 1, 0), CEBlocks.TURBOCHARGER.getDefaultState()
					.setValue(com.createengines.content.turbo.TurbochargerBlock.FACING, Direction.WEST), 3);
				level.setBlock(base.offset(2, 1, 0), CEBlocks.SUMP.getDefaultState(), 3);
				level.setBlock(base.offset(0, 1, 3), com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState()
					.setValue(com.simibubi.create.content.kinetics.motor.CreativeMotorBlock.FACING, Direction.EAST), 3);
				if (level.getBlockEntity(base.offset(0, 1, 3)) instanceof com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity motor)
					motor.generatedSpeed.setValue(64);
				level.setBlock(base.offset(1, 1, 3), com.simibubi.create.AllBlocks.SHAFT.getDefaultState()
					.setValue(x, Direction.Axis.X), 3);
				level.setBlock(base.offset(2, 1, 3), CEBlocks.TRANSMISSION.getDefaultState()
					.setValue(x, Direction.Axis.X), 3);
				level.setBlock(base.offset(3, 1, 3), com.simibubi.create.AllBlocks.SHAFT.getDefaultState()
					.setValue(x, Direction.Axis.X), 3);
			});
		}));
		frames("turbo_sump", 7740, 24 + 1.5, 2.6, -2.5, 0, 18);
		frames("transmission", 7790, 24 + 2.5, 2.6, 0.2, 0, 25);
		// The new Ponder scenes
		ponder("turbocharger", 7850, CEBlocks.TURBOCHARGER::asStack, 250, 650, 1000);
		ponder("transmission", 8900, CEBlocks.TRANSMISSION::asStack, 250, 650, 900);
		ponder("sump", 9850, CEBlocks.SUMP::asStack, 250, 450, 650);
		newScenes(10600);
	}

	/** The first engine's exhaust opened into a turbine, its intake drawn through the compressor (as the turbo GameTest). */
	public static void addTurbo(net.minecraft.world.level.Level level, BlockPos origin) {
		BlockPos turbo = origin.offset(TestEngine.EXHAUST);
		level.setBlock(turbo, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(com.createengines.content.turbo.TurbochargerBlock.FACING, Direction.WEST), 3);
		level.setBlock(turbo.above(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(com.createengines.content.airflow.PortOpeningBlock.FACING, Direction.UP), 3);
		level.setBlock(turbo.south(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(com.createengines.content.airflow.PortOpeningBlock.FACING, Direction.SOUTH), 3);
		level.setBlock(origin.offset(TestEngine.AIR_INTAKE), pipe(CEBlocks.INTAKE_MANIFOLD.get(), Direction.SOUTH, Direction.WEST), 3);
		level.setBlock(turbo.north(), pipe(CEBlocks.INTAKE_MANIFOLD.get(), Direction.SOUTH, Direction.EAST), 3);
		// Anti-lag burns fuel in the exhaust, which cracks now and then: an afterfire
		if (level.getBlockEntity(turbo) instanceof com.createengines.content.turbo.TurbochargerBlockEntity be)
			be.antiLag.setValue(com.createengines.engine.sim.Turbocharger.MAX_ANTI_LAG);
	}

	/** A spark engine with a supercharger on its head, turned by its own creative motor, as the boost GameTests build it. */
	public static void addBlower(net.minecraft.world.level.Level level, BlockPos origin) {
		BlockPos head = origin.offset(TestEngine.HEAD);
		BlockPos blower = head.east();
		level.setBlock(origin.offset(TestEngine.AIR_INTAKE), Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(blower.east(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(com.createengines.content.airflow.PortOpeningBlock.FACING, Direction.EAST), 3);
		level.setBlock(blower, CEBlocks.SUPERCHARGER.getDefaultState()
			.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.Y), 3);
		level.setBlock(blower.below(), com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(com.simibubi.create.content.kinetics.motor.CreativeMotorBlock.FACING, Direction.UP), 3);
		if (level.getBlockEntity(blower.below()) instanceof com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity motor)
			motor.generatedSpeed.setValue(128);
		if (level.getBlockEntity(blower) instanceof com.createengines.content.supercharger.SuperchargerBlockEntity charger)
			charger.limit.setValue(com.createengines.content.supercharger.SuperchargerBlockEntity.MAX_LIMIT);
		if (level.getBlockEntity(head) instanceof CylinderHeadBlockEntity cylinderHead)
			cylinderHead.metering.setValue(CylinderHeadBlockEntity.MAX_METERING);
	}

	/** Writes each of the {@link #effects} engines' figures, as this client has them, to the log. */
	static void logEngines(String when) {
		Minecraft minecraft = Minecraft.getInstance();
		for (BlockPos offset : List.of(BlockPos.ZERO, RICH_OFFSET, FLOODED_OFFSET, DRY_OFFSET))
			if (minecraft.level != null && minecraft.level.getBlockEntity(origin.offset(offset)
				.offset(TestEngine.PRIMARY)) instanceof CrankshaftBlockEntity crank)
				CreateEngines.LOGGER.info("Smoke test engine at +{} {}: {}, particles alive {}", offset.getX(), when,
					crank.summary(), minecraft.particleEngine.countParticles());
	}

	static BlockState pipe(Block block, Direction... open) {
		BlockState state = block.defaultBlockState();
		for (Direction direction : open)
			state = state.setValue(ManifoldBlock.CONNECTIONS.get(direction), true);
		return state;
	}

	/** Four screenshots two ticks apart from one viewpoint, to see things move. */
	static void frames(String name, int tick, double x, double y, double z, float yaw, float pitch) {
		STEPS.add(new Step(tick, () -> view(x, y, z, yaw, pitch)));
		for (int i = 0; i < 4; i++) {
			int frame = i;
			STEPS.add(new Step(tick + 15 + i * 2, () -> shot(name + "_" + frame)));
		}
	}

	static void ponder(String name, int tick, Supplier<ItemStack> component, int... shotsAfter) {
		STEPS.add(new Step(tick, () -> ScreenOpener.open(PonderUI.of(component.get()))));
		for (int after : shotsAfter)
			STEPS.add(new Step(tick + after, () -> shot("ponder_" + name + "_" + after)));
		STEPS.add(new Step(tick + shotsAfter[shotsAfter.length - 1] + 5, () -> Minecraft.getInstance()
			.setScreen(null)));
	}

	/** As {@link #ponder}, for the {@code scene}th page of a component with several. */
	static void ponderScene(String name, int tick, Supplier<ItemStack> component, int scene, int... shotsAfter) {
		STEPS.add(new Step(tick, () -> {
			PonderUI ui = PonderUI.of(component.get());
			try {
				var scenes = PonderUI.class.getDeclaredField("scenes");
				scenes.setAccessible(true);
				Collections.swap((List<?>) scenes.get(ui), 0, scene);
			} catch (ReflectiveOperationException | RuntimeException e) {
				CreateEngines.LOGGER.error("Could not pick the {} Ponder scene", name, e);
			}
			ScreenOpener.open(ui);
		}));
		for (int after : shotsAfter)
			STEPS.add(new Step(tick + after, () -> shot("ponder_" + name + "_" + after)));
		STEPS.add(new Step(tick + shotsAfter[shotsAfter.length - 1] + 5, () -> Minecraft.getInstance()
			.setScreen(null)));
	}

	static void goggles(String name, int tick, double x, double y, double z, float yaw, float pitch) {
		STEPS.add(new Step(tick, () -> view(x, y, z, yaw, pitch)));
		STEPS.add(new Step(tick + 15, () -> shot("goggles_" + name)));
	}

	// Animation smoothness: while the engine cranks, fires and speeds up, compare each frame's drawn crank angle with
	// how far its speed says it should have turned since the last frame
	static final int MEASURE_FROM = 60;
	static final int MEASURE_TO = 520;
	static float lastTime = Float.NaN;
	static float lastAngle;
	static float lastCreateAngle;
	static float worstJump;
	static float worstCreateJump;
	static int speedChanges;
	static float lastSpeed;

	static void onRenderFrame(RenderFrameEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || ticksInWorld < MEASURE_FROM)
			return;
		if (ticksInWorld > MEASURE_TO) {
			if (!Float.isNaN(lastTime)) {
				CreateEngines.LOGGER.info(
					"Smoke test smoothness: worst crank jump {} degrees beyond its speed over {} speed changes; "
						+ "time x speed would have jumped {} degrees", worstJump, speedChanges, worstCreateJump);
				lastTime = Float.NaN;
			}
			return;
		}
		if (!(minecraft.level.getBlockEntity(origin.offset(TestEngine.THROW)) instanceof CrankshaftBlockEntity crank))
			return;
		float time = AnimationTickHolder.getRenderTime(minecraft.level);
		float speed = crank.getTheoreticalSpeed();
		float angle = EnginePoses.crankAngle(crank, time);
		float createAngle = CrankGeometry.renderAngle(time, speed);
		if (!Float.isNaN(lastTime) && time > lastTime) {
			float expected = (time - lastTime) * speed * 3 / 10;
			float jump = Math.abs(Mth.wrapDegrees(angle - lastAngle - expected));
			worstJump = Math.max(worstJump, jump);
			worstCreateJump = Math.max(worstCreateJump, Math.abs(Mth.wrapDegrees(createAngle - lastCreateAngle - expected)));
			if (speed != lastSpeed)
				speedChanges++;
		}
		lastTime = time;
		lastAngle = angle;
		lastCreateAngle = createAngle;
		lastSpeed = speed;
	}

	static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!worldRequested) {
			if (minecraft.screen instanceof TitleScreen || minecraft.screen instanceof AccessibilityOnboardingScreen) {
				worldRequested = true;
				minecraft.options.pauseOnLostFocus = false;
				// No tutorial toast: one that comes up after the churn's resource reload draws glyphs for the first time and has
				// crashed the client in vanilla's font code ("Image is not allocated"), in a different row each time
				minecraft.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
				minecraft.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
				createWorld(minecraft);
			}
			return;
		}
		if (minecraft.player == null || minecraft.level == null || minecraft.getSingleplayerServer() == null)
			return;
		ticksInWorld++;
		for (Step step : STEPS)
			if (step.tick() == ticksInWorld)
				step.action()
					.run();
	}

	public static void createWorld(Minecraft minecraft) {
		LevelSettings settings = new LevelSettings("engine_smoke_" + System.currentTimeMillis(), GameType.CREATIVE,
			false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
		WorldOptions options = new WorldOptions(0, false, false);
		minecraft.createWorldOpenFlows()
			.createFreshLevel(settings.levelName(), settings, options, registries -> registries
				.registryOrThrow(Registries.WORLD_PRESET)
				.getHolderOrThrow(WorldPresets.FLAT)
				.value()
				.createWorldDimensions(), minecraft.screen);
	}

	/** Stands the camera on an invisible barrier at a position relative to the test structure's origin. */
	static void view(double x, double y, double z, float yaw, float pitch) {
		double wx = origin.getX() + x;
		double wy = origin.getY() + y;
		double wz = origin.getZ() + z;
		server(server -> {
			command(server, String.format(java.util.Locale.ROOT, "setblock %d %d %d minecraft:barrier",
				(int) Math.floor(wx), (int) Math.floor(wy) - 1, (int) Math.floor(wz)));
			command(server, String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", wx, wy, wz, yaw,
				pitch));
		});
	}

	static void shot(String name) {
		Minecraft minecraft = Minecraft.getInstance();
		Screenshot.grab(minecraft.gameDirectory, "engine_" + name + ".png", minecraft.getMainRenderTarget(),
			message -> CreateEngines.LOGGER.info("Smoke test screenshot: {}", message.getString()));
	}

	public static void server(java.util.function.Consumer<MinecraftServer> action) {
		MinecraftServer server = Minecraft.getInstance()
			.getSingleplayerServer();
		if (server != null)
			server.execute(() -> action.accept(server));
	}

	public static void command(MinecraftServer server, String command) {
		server.getCommands()
			.performPrefixedCommand(server.createCommandSourceStack(), command);
	}
}
