package com.createengines.client;

import static com.createengines.client.ShowcaseRun.*;
import static com.createengines.client.ShowcaseRunBuild.floor;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.createengines.CreateEngines;
import com.createengines.gametest.TutorialScript;
import com.createengines.gametest.TutorialScript.Step;
import com.createengines.gametest.TutorialSteps;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The tutorial video's run ({@code -PshowcaseSet=tutorial}, recorded and cut by tools/tutorial): on one pad the player builds
 * an engine through their own eyes, with the crosshair on each block as it is placed. The steps are
 * {@link TutorialSteps}, played by {@link TutorialScript} on the server's ticks and clicked from the player's own game
 * ({@link ShowcaseRunTutorialHands}); this moves the eyes between them, keeps the interface and writes down when each step
 * began. After the last step it goes once round the finished engine without the interface and then lists the parts
 * ({@link ShowcaseRunTutorialParts}); the cut puts both first, as the video's opening. Part of {@link ShowcaseRun}, and
 * like it kept out of the jar.
 */
final class ShowcaseRunTutorial {

	private ShowcaseRunTutorial() {
	}

	/** Ticks in the world before the pad is built, before the recording is asked for, and from then to the first step. */
	private static final int BUILD_AT = 40;
	private static final int READY_AT = 220;
	private static final int FLASH_AFTER = 80;
	private static final int LEAD_IN = 160;
	private static final float FOV = 70;
	/** The middle of the engine, which the eyes go round, not through, from one step to the next. */
	private static final double CENTRE_X = 2.8;
	private static final double CENTRE_Z = 2.5;
	/** The opening's turn round the finished engine: how long, how far out and high, and from which side to which. */
	private static final double OPENING_SECONDS = 6;
	private static final double OPENING_RADIUS = 7.5;
	private static final double OPENING_HEIGHT = 6.8;
	// Across the crank, which runs east and west: seen from near either end the engine is a narrow column
	private static final double OPENING_FROM = Math.toRadians(160);
	private static final double OPENING_TO = Math.toRadians(105);
	private static final Vec3 OPENING_AIM = new Vec3(CENTRE_X, 4.2, CENTRE_Z);
	/** How long the list of parts is left up to be recorded. */
	private static final double PARTS_SECONDS = 8;

	private static final List<Step> ALL = TutorialSteps.all();
	private static final List<Double> BEGAN = new ArrayList<>();

	// Written by the server thread, read by the renderer
	private static volatile int current = -1;
	private static volatile long currentNanos;
	private static volatile boolean running;
	private static volatile boolean over;

	private static int stepTick;
	private static long startNanos;
	private static long startMillis;
	private static boolean syncPending;
	private static int overTicks;
	private static long openingNanos;
	private static long partsNanos;
	private static long narrowNanos;
	private static int landedStep = -1;

	/** Whether this run is the tutorial's, in which case it registers itself and the rest of the showcase stays out. */
	static boolean takesOver() {
		if (!"tutorial".equals(System.getProperty(PROPERTY + ".set")))
			return false;
		CreateEngines.LOGGER.info("Showcase tutorial run enabled");
		NeoForge.EVENT_BUS.addListener(ShowcaseRunTutorial::onClientTick);
		NeoForge.EVENT_BUS.addListener(ShowcaseRunTutorial::onServerTick);
		NeoForge.EVENT_BUS.addListener(ShowcaseRunTutorial::onRenderFrame);
		NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post drawn) -> ShowcaseRunTutorialFrames.drawn());
		NeoForge.EVENT_BUS.addListener(ShowcaseRunTutorial::onFov);
		NeoForge.EVENT_BUS.addListener(ShowcaseRunHooks::onPlaySound);
		NeoForge.EVENT_BUS.addListener(ShowcaseRunTutorialHands::onRealClick);
		return true;
	}

	private static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!worldRequested) {
			ShowcaseRun.onClientTick(event);
			return;
		}
		if (minecraft.player == null || minecraft.level == null || minecraft.getSingleplayerServer() == null)
			return;
		ticksInWorld++;
		if (ticksInWorld == BUILD_AT)
			build(minecraft);
		// Seen once: most of the pad's walls never drawn. Every chunk is meshed again once the pad is up, before recording
		if (ticksInWorld == (BUILD_AT + READY_AT) / 2)
			minecraft.levelRenderer.allChanged();
		if (ticksInWorld == READY_AT)
			CreateEngines.LOGGER.info("Showcase tutorial ready");
		if (ticksInWorld == READY_AT + FLASH_AFTER)
			syncPending = true;
		if (ticksInWorld == READY_AT + LEAD_IN) {
			startNanos = System.nanoTime();
			startMillis = System.currentTimeMillis();
			running = true;
		}
		if (running && !over)
			checkStillFlying(minecraft.player);
		if (!over)
			return;
		if (ShowcaseRunTutorialFrames.active()) {
			ShowcaseRunTutorialFrames.tick();
			return;
		}
		if (++overTicks == 30) {
			openingNanos = System.nanoTime();
			minecraft.options.hideGui = true;
		} else if (overTicks > 30 && partsNanos == 0 && (System.nanoTime() - openingNanos) / 1e9 >= OPENING_SECONDS) {
			partsNanos = System.nanoTime();
			minecraft.setScreen(new ShowcaseRunTutorialParts(false));
		} else if (partsNanos != 0 && narrowNanos == 0 && (System.nanoTime() - partsNanos) / 1e9 >= PARTS_SECONDS) {
			narrowNanos = System.nanoTime();
			minecraft.setScreen(new ShowcaseRunTutorialParts(true));
		} else if (narrowNanos != 0 && (System.nanoTime() - narrowNanos) / 1e9 >= PARTS_SECONDS) {
			writeShotList((openingNanos - startNanos) / 1e9, (partsNanos - startNanos) / 1e9,
				(narrowNanos - startNanos) / 1e9);
			CreateEngines.LOGGER.info("Showcase after the tutorial");
			// The screen recording stops on that line; the turn is then taken again, frame by frame, and the game closes
			ShowcaseRunTutorialFrames.begin(OPENING_SECONDS);
		}
	}

	/**
	 * A flier who touches the floor stops flying, and one who is sneaking then crouches: the camera drops until the next
	 * frame puts them back, which shows as a jolt. A take in which that happens is not to be used.
	 */
	private static void checkStillFlying(LocalPlayer player) {
		if (current < 0 || current == landedStep || player.getAbilities().flying && player.getPose() != Pose.CROUCHING)
			return;
		landedStep = current;
		CreateEngines.LOGGER.error("Showcase tutorial step {} went wrong: the player landed, which jolts the camera",
			ALL.get(current)
				.name());
	}

	private static void build(Minecraft minecraft) {
		// The tutorial teaches with the game's own interface: the hotbar, the crosshair and Create's goggle readout
		minecraft.options.hideGui = false;
		if (!minecraft.getWindow()
			.isFullscreen())
			minecraft.getWindow()
				.toggleFullScreen();
		minecraft.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
		minecraft.getTutorial()
			.setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
		server(server -> {
			ServerLevel level = server.overworld();
			int y = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, new BlockPos(0, 0, 3))
				.getY();
			origin = new BlockPos(0, y, 3);
			for (String rule : new String[] { "sendCommandFeedback false", "doDaylightCycle false", "doWeatherCycle false",
				"doMobSpawning false", "announceAdvancements false" })
				command(server, "gamerule " + rule);
			command(server, "weather clear");
			command(server, "time set 4000");
			floor(level, origin, true);
			TutorialScript.prepare(level, origin);
			ServerPlayer player = server.getPlayerList()
				.getPlayers()
				.get(0);
			player.setGameMode(GameType.CREATIVE);
			player.getInventory()
				.clearContent();
			player.getAbilities().flying = true;
			// No sinking while sneaking: the eyes are placed every frame, and a sinking flier can reach the floor between two
			player.getAbilities()
				.setFlyingSpeed(0);
			player.onUpdateAbilities();
			TutorialScript.ready(player, origin, ALL.get(0));
			Vec3 eye = ALL.get(0)
				.eye();
			command(server, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f", origin.getX() + eye.x,
				origin.getY() + eye.y - player.getEyeHeight(), origin.getZ() + eye.z));
		});
	}

	/** The script runs on the server's ticks, as in the GameTest, so a slow frame never skips part of a step. */
	private static void onServerTick(ServerTickEvent.Post event) {
		if (!running || over || event.getServer()
			.getPlayerList()
			.getPlayers()
			.isEmpty())
			return;
		ServerLevel level = event.getServer()
			.overworld();
		ServerPlayer player = event.getServer()
			.getPlayerList()
			.getPlayers()
			.get(0);
		if (current < 0 || stepTick >= ALL.get(current)
			.ticks()) {
			if (current >= 0)
				report(level, ALL.get(current));
			if (current + 1 >= ALL.size()) {
				over = true;
				return;
			}
			Step next = ALL.get(current + 1);
			BEGAN.add((System.nanoTime() - startNanos) / 1e9);
			currentNanos = System.nanoTime();
			current = current + 1;
			stepTick = 0;
			ShowcaseRunTutorialHands.sneak(next.kind() == TutorialScript.Kind.SNEAK_USE
				|| next.kind() == TutorialScript.Kind.CRANK_BACK);
			ShowcaseRunTutorialHands.showInterface(!TutorialSteps.quiet(next.name()));
			player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			CreateEngines.LOGGER.info("Showcase tutorial step {} {}", current + 1, next.name());
		}
		// Goggles go on once the eyes have arrived, so the readouts of everything passed on the way do not flicker by
		Step step = ALL.get(current);
		if (step.goggles() && stepTick == TutorialScript.moveTicks(step))
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(com.simibubi.create.AllItems.GOGGLES.get()));
		TutorialScript.tick(player, origin, step, stepTick++, ShowcaseRunTutorialHands.INSTANCE);
	}

	private static void report(ServerLevel level, Step step) {
		if (step.check() == null)
			return;
		String problem = step.check()
			.check(level, origin);
		if (problem != null)
			CreateEngines.LOGGER.error("Showcase tutorial step {} went wrong: {}", step.name(), problem);
	}

	private static void onFov(ViewportEvent.ComputeFov event) {
		if (event.usedConfiguredFov() && running)
			event.setFOV(FOV);
	}

	/** Every frame the eyes are put where they belong: moving from the last step's place to this one's, then still. */
	private static void onRenderFrame(RenderFrameEvent.Pre event) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null)
			return;
		if (syncPending && minecraft.screen == null) {
			syncPending = false;
			minecraft.setScreen(new ShowcaseRunCamera.SyncFlash());
		}
		minecraft.getToasts()
			.clear();
		minecraft.gui.getChat()
			.clearMessages(false);
		if (ticksInWorld <= BUILD_AT)
			return;
		int index = Math.max(current, 0);
		Step to = ALL.get(index);
		Step from = ALL.get(Math.max(index - 1, 0));
		double t = current < 0 ? 1
			: Math.min(1, (System.nanoTime() - currentNanos) / 1e9 / (TutorialScript.moveTicks(to) / 20.0));
		double e = t * t * (3 - 2 * t);
		Vec3 eye = round(from.eye(), to.eye(), e);
		Vec3 aim = from.aim()
			.lerp(to.aim(), e);
		if (openingNanos != 0) {
			double turn = ShowcaseRunTutorialFrames.active() ? ShowcaseRunTutorialFrames.turn()
				: Math.min(1, (System.nanoTime() - openingNanos) / 1e9 / OPENING_SECONDS);
			double angle = OPENING_FROM + (OPENING_TO - OPENING_FROM) * turn;
			eye = new Vec3(CENTRE_X + Math.cos(angle) * OPENING_RADIUS, OPENING_HEIGHT,
				CENTRE_Z + Math.sin(angle) * OPENING_RADIUS);
			aim = OPENING_AIM;
		}
		float[] look = TutorialScript.look(eye, aim);
		double x = origin.getX() + eye.x;
		double y = origin.getY() + eye.y - player.getEyeHeight();
		double z = origin.getZ() + eye.z;
		player.getAbilities().flying = true;
		player.setPos(x, y, z);
		player.xo = player.xOld = x;
		player.yo = player.yOld = y;
		player.zo = player.zOld = z;
		player.setDeltaMovement(0, 0, 0);
		player.setYRot(look[0]);
		player.setXRot(look[1]);
		player.yRotO = look[0];
		player.xRotO = look[1];
		player.yHeadRot = player.yHeadRotO = look[0];
		// The hand follows the view at once, so it does not swim across the screen after a move
		player.yBob = player.yBobO = look[0];
		player.xBob = player.xBobO = look[1];
	}

	/** Part of the way from one eye to the next, going round the engine's middle instead of straight through it. */
	static Vec3 round(Vec3 from, Vec3 to, double e) {
		double a0 = Math.atan2(from.z - CENTRE_Z, from.x - CENTRE_X);
		double a1 = Math.atan2(to.z - CENTRE_Z, to.x - CENTRE_X);
		double turn = Math.IEEEremainder(a1 - a0, Math.PI * 2);
		double r0 = Math.hypot(from.x - CENTRE_X, from.z - CENTRE_Z);
		double r1 = Math.hypot(to.x - CENTRE_X, to.z - CENTRE_Z);
		double angle = a0 + turn * e;
		double radius = r0 + (r1 - r0) * e;
		return new Vec3(CENTRE_X + Math.cos(angle) * radius, from.y + (to.y - from.y) * e, CENTRE_Z + Math.sin(angle) * radius);
	}

	/** When each step began, in the trailer's shot-list form, which tools/trailer/record.py and tools/tutorial/post.py read. */
	private static void writeShotList(double total, double parts, double narrow) {
		StringBuilder json = new StringBuilder(String.format(Locale.ROOT, "{\"startEpochMs\": %d, \"shots\": [%n", startMillis));
		for (int i = 0; i < BEGAN.size(); i++)
			json.append(String.format(Locale.ROOT, "  {\"name\": \"%s\", \"start\": %.2f, \"end\": %.2f}%s%n", ALL.get(i)
				.name(), BEGAN.get(i), i + 1 < BEGAN.size() ? BEGAN.get(i + 1) : total, i + 1 < BEGAN.size() ? "," : ""));
		json.append(String.format(Locale.ROOT,
			"], \"total\": %.2f, \"opening\": {\"start\": %.2f, \"end\": %.2f}, \"parts\": {\"start\": %.2f, \"end\": %.2f}"
				+ ", \"parts_narrow\": {\"start\": %.2f, \"end\": %.2f}}%n",
			total, total, total + OPENING_SECONDS, parts, parts + PARTS_SECONDS, narrow, narrow + PARTS_SECONDS));
		try {
			Files.writeString(Minecraft.getInstance().gameDirectory.toPath()
				.resolve("tutorial_shots.json"), json.toString());
		} catch (IOException e) {
			CreateEngines.LOGGER.warn("Showcase: could not write the tutorial's shot list", e);
		}
	}
}
