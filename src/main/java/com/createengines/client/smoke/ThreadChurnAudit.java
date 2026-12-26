package com.createengines.client.smoke;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.createengines.CreateEngines;
import com.createengines.client.SoundStopRace;
import com.createengines.client.StarvedStreams;
import com.createengines.client.VisualSmokeTest;
import com.createengines.content.EngineNotePcm;
import com.createengines.content.EngineNoteSound;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.gametest.TestEngine;
import com.createengines.smoke.SmokeReport;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Verification track item 6, the part no unit test can reach: the real sound engine and its thread, and the render thread
 * working while the integrated server ticks on its own. Beside running engines, for a minute or so, the client keeps pulling
 * the sound engine out from under the playing voices and throwing away what it has drawn, while the server thread keeps
 * breaking and rebuilding the engines being heard and drawn and reloads its data. An exception or an error on any thread
 * fails the run through the log scan; what is checked here is that everything is still alive and has come back afterwards.
 *
 * <p>It cannot prove there is no race: it gives one many chances to happen.
 */
final class ThreadChurnAudit {

	/** Ticks of disruption, then ticks left alone before the verdict. */
	private static final int CHURN = 900;
	private static final int END = CHURN + 300;
	/**
	 * A voice is given 20 ticks to start and its owner rests 40 after one ends, so this is time enough to be heard again.
	 * Counted in ticks the game ran: while it is paused (as it is under the loading screen of a resource reload, which can
	 * outlast a break's window on a busy machine) no engine ticks, so none can start its note, by design.
	 */
	private static final int RECOVERY = 100;
	/** The ticks the sound engine is disrupted at; each is judged after {@link #RECOVERY} running ticks. */
	private static final int[] SOUND_BREAKS = {120, 240, 360, 600, 720, 820};
	private static final String[] SOUND_BREAK_NAMES = {"the sound engine reloaded", "every sound was stopped",
		"the sound engine reloaded twice in two ticks", "sound paused, resumed and reloaded", "the sound engine reloaded again",
		"the client hitched for half a second"};
	/** The last break: the client thread stalls long enough to run every streamed voice's queue dry. */
	private static final int HITCH = SOUND_BREAKS.length - 1;
	private static final long HITCH_MILLIS = 500;
	/** Running ticks after the hitch at which the heard engine's voice must be the one it had before. */
	private static final int HITCH_JUDGED = 30;
	/** Resource packs reload here (F3+T): models, textures and the sound engine, under the running engines. */
	private static final int RESOURCE_RELOAD = 460;
	private static final Pattern VOICES = Pattern.compile("(\\d+)/(\\d+) \\+ (\\d+)/(\\d+)");
	/** The diesel is left alone to be heard; these two are broken and rebuilt all through the churn. */
	private static final int HEARD = 0;
	private static final int[] REBUILT = {1, 4};

	private final SmokeReport report;
	private final BlockPos origin;
	private final List<BlockPos> fleet;
	private final AtomicInteger breaks = new AtomicInteger();
	private final AtomicInteger rebuilds = new AtomicInteger();
	private final AtomicInteger dataReloads = new AtomicInteger();
	private CompletableFuture<Void> resources;
	/** Running ticks after each sound break at which a note was first heard again, or -1. */
	private final int[] cameBackAfter = {-1, -1, -1, -1, -1, -1};
	/** The tick each break happened at, or -1 before it; ticks the game ran since it, and ticks it was paused. */
	private final int[] brokeAt = {-1, -1, -1, -1, -1, -1};
	private final int[] ranSince = new int[SOUND_BREAKS.length];
	private final int[] pausedSince = new int[SOUND_BREAKS.length];
	/** The heard engine's voice when the client hitched, and how many starved voices had been played on before it. */
	private Object voiceBeforeHitch;
	private int starvedBefore;
	private int serverStart;
	private int serverTicks = -1;
	/** Client ticks of those the server was counted over that the game was paused, and the server with it. */
	private int serverPaused;
	private int frames;
	private int racesBefore;
	private int rendererResets;
	private int streamingPeak;
	private int staticPeak;
	private double directStart;
	private final java.util.function.Consumer<RenderFrameEvent.Pre> frameCounter = event -> frames++;

	ThreadChurnAudit(SmokeReport report, BlockPos origin, List<BlockPos> fleet) {
		this.report = report;
		this.origin = origin;
		this.fleet = fleet;
	}

	boolean tick(int t) {
		Minecraft minecraft = Minecraft.getInstance();
		if (t == 0) {
			NeoForge.EVENT_BUS.addListener(frameCounter);
			racesBefore = SoundStopRace.count();
			serverStart = minecraft.getSingleplayerServer()
				.getTickCount();
			VisualSmokeTest.server(server -> {
				var level = server.overworld();
				VisualSmokeTest.command(server, String.format(java.util.Locale.ROOT, "tp @a %.1f %d %.1f -18 5",
					origin.getX() - 1.5, origin.getY() + 4, origin.getZ() - 2.0));
				build(level, HEARD);
				for (int i : REBUILT)
					build(level, i);
			});
		}
		if (t > 0 && t % 100 == 0)
			refuel();
		if (t > 0 && t <= CHURN + 100 && minecraft.isPaused())
			serverPaused++;
		int[] voices = voices();
		streamingPeak = Math.max(streamingPeak, voices[2]);
		staticPeak = Math.max(staticPeak, voices[0]);
		if (t == 100) {
			report.check("threads", "an engine note is playing before the churn", noteCount() > 0,
				"no engine of the fleet has its note playing, so the churn would prove nothing");
			directStart = settledDirect();
		}
		// Looked for on every tick of the window, not just its last: when the server stalls, the client's game time (which the
		// voices rest by) is set back, and a note that came back can be resting again. The first tick is left out, as a reload
		// asked for twice is not over until it. Only ticks the game ran count (see RECOVERY).
		boolean paused = minecraft.isPaused();
		for (int i = 0; i < SOUND_BREAKS.length; i++) {
			if (brokeAt[i] < 0 || t <= brokeAt[i] || ranSince[i] >= RECOVERY)
				continue;
			if (paused) {
				pausedSince[i]++;
				continue;
			}
			int since = ++ranSince[i];
			if (since > 1 && cameBackAfter[i] < 0 && noteCount() > 0)
				cameBackAfter[i] = since;
			if (i == HITCH && since == HITCH_JUDGED)
				judgeHitch();
			if (since == RECOVERY) {
				report.metric("thread churn: ticks until a note was back, break " + (i + 1), cameBackAfter[i], "");
				report.metric("thread churn: ticks paused in the window, break " + (i + 1), pausedSince[i], "");
				report.check("threads", "an engine note comes back after " + SOUND_BREAK_NAMES[i], cameBackAfter[i] >= 0,
					"no engine note was playing at any time in the " + RECOVERY + " ticks the game ran after");
			}
		}
		for (int i = 0; i < HITCH; i++)
			if (t == SOUND_BREAKS[i])
				brokeAt[i] = t;
		// Held until the game runs and the heard engine has its note, as a paused game has paused its voices and a hitch
		// with nothing playing would prove nothing. However late that is: on a slow machine the resource reload's pause can
		// outlast the churn itself
		if (brokeAt[HITCH] < 0 && t >= SOUND_BREAKS[HITCH] && !paused && EngineNoteSound.voiceFor(primary(HEARD)) != null)
			hitch(t);
		var sounds = minecraft.getSoundManager();
		if (t == SOUND_BREAKS[0] || t == SOUND_BREAKS[4])
			sounds.reload();
		if (t == SOUND_BREAKS[1])
			sounds.stop();
		if (t == SOUND_BREAKS[2] || t == SOUND_BREAKS[2] + 1)
			sounds.reload();
		if (t == SOUND_BREAKS[3])
			sounds.pause();
		if (t == SOUND_BREAKS[3] + 1) {
			sounds.resume();
			sounds.reload();
		}
		if (t > 100 && t < CHURN) {
			// Throwing the drawn chunks and Flywheel's visuals away while the server changes the blocks they are made from
			if (t % 35 == 0) {
				minecraft.levelRenderer.allChanged();
				rendererResets++;
			}
			// One of the two engines loses a part, and six ticks later is whole again
			int which = REBUILT[t / 12 % REBUILT.length];
			if (t % 12 == 0) {
				BlockPos part = new BlockPos[] {TestEngine.PRIMARY, TestEngine.CYLINDER, TestEngine.HEAD, TestEngine.THROW,
					TestEngine.EXHAUST}[t / 24 % 5];
				VisualSmokeTest.server(server -> {
					server.overworld()
						.setBlock(origin.offset(fleet.get(which))
							.offset(part), Blocks.AIR.defaultBlockState(), 3);
					breaks.incrementAndGet();
				});
			}
			if (t % 12 == 6)
				VisualSmokeTest.server(server -> {
					build(server.overworld(), which);
					rebuilds.incrementAndGet();
				});
			// The data maps the engines and the client both read are swapped under them
			if (t % 270 == 150)
				VisualSmokeTest.server(server -> {
					VisualSmokeTest.command(server, "reload");
					dataReloads.incrementAndGet();
				});
		}
		if (t == RESOURCE_RELOAD) {
			resources = minecraft.reloadResourcePacks();
			resources.thenRun(ThreadChurnAudit::forgetCachedFont);
		}
		if (t == CHURN)
			VisualSmokeTest.server(server -> {
				for (int i : REBUILT) {
					build(server.overworld(), i);
					VisualSmokeTest.command(server, "kill @e[type=item]");
				}
			});
		// With its starter powered an engine reads as cranking: cut the power so that "running" means on its own
		if (t == CHURN + 100)
			VisualSmokeTest.server(server -> {
				for (int i : new int[] {HEARD, REBUILT[0], REBUILT[1]})
					server.overworld()
						.removeBlock(origin.offset(fleet.get(i))
							.offset(TestEngine.STARTER_POWER), false);
			});
		if (t == CHURN + 100)
			serverTicks = minecraft.getSingleplayerServer()
				.getTickCount() - serverStart;
		if (t < END || (resources != null && !resources.isDone() || !allJudged()) && t < END + 600)
			return false;
		conclude(t);
		NeoForge.EVENT_BUS.unregister(frameCounter);
		return true;
	}

	private void conclude(int t) {
		report.metric("thread churn: engine parts broken", breaks.get(), "");
		report.metric("thread churn: data reloads", dataReloads.get(), "");
		report.metric("thread churn: server ticks in " + (CHURN + 100) + " client ticks", serverTicks, "");
		report.metric("thread churn: frames drawn", frames, "");
		report.check("threads", "the server broke and rebuilt engines while the client drew them",
			breaks.get() >= 60 && rebuilds.get() >= 60 && dataReloads.get() >= 3 && rendererResets >= 20,
			"broken " + breaks.get() + ", rebuilt " + rebuilds.get() + ", data reloads " + dataReloads.get()
				+ ", renderer resets " + rendererResets);
		// Against the ticks the game ran: the integrated server is paused under the resource reload's loading screen, and
		// how long that lasts is the machine's speed, not the server thread's health
		int running = CHURN + 100 - serverPaused;
		report.metric("thread churn: client ticks the game was paused while the server was counted", serverPaused, "");
		report.check("threads", "the server thread kept ticking through the churn", serverTicks > running / 2,
			serverTicks + " server ticks in " + running + " client ticks the game ran (" + serverPaused + " paused)");
		report.check("threads", "the client kept drawing through the churn", frames > 200, frames + " frames");
		report.check("threads", "the resource reload under running engines finished",
			resources != null && resources.isDone() && !resources.isCompletedExceptionally(),
			resources == null ? "it never started" : "done " + resources.isDone() + ", failed " + resources.isCompletedExceptionally());
		var level = Minecraft.getInstance().level;
		for (int i : new int[] {HEARD, REBUILT[0], REBUILT[1]}) {
			EngineSummary summary = level.getBlockEntity(primary(i)) instanceof CrankshaftBlockEntity crank
				? crank.engineSummary() : null;
			report.check("threads", "engine " + i + " is running on the client after the churn",
				summary != null && summary.state() == EngineState.RUNNING && Float.isFinite(summary.rpm()), String.valueOf(summary));
		}
		// The error that race leaves in the log is too rare to show by its absence that the fix still applies
		report.check("threads", "every sound reload went through the stop race fix",
			SoundStopRace.count() - racesBefore >= HITCH,
			"the mixin on SoundEngine.stopAll ran " + (SoundStopRace.count() - racesBefore) + " times");
		// A reader that fills whatever is asked of it would otherwise queue seconds of the engine (StreamBufferMixin)
		report.check("threads", "engine voices are read a chunk at a time",
			EngineNoteSound.Stream.mostAsked() == EngineNotePcm.BUFFER_BYTES,
			"asked for " + EngineNoteSound.Stream.mostAsked() + " bytes at once");
		report.check("threads", "an engine note is playing after the churn", noteCount() > 0, "none after " + t + " ticks");
		report.check("threads", "the client hitched under a playing note", brokeAt[HITCH] >= 0,
			"the heard engine had no note on any running tick from " + SOUND_BREAKS[HITCH] + " to " + t);
		for (int i = 0; i < SOUND_BREAKS.length; i++)
			if (brokeAt[i] >= 0 && ranSince[i] < RECOVERY)
				report.check("threads", "the window after " + SOUND_BREAK_NAMES[i] + " ran out", false,
					"only " + ranSince[i] + " running ticks of " + RECOVERY + " by tick " + t);
		// Three engine notes, and the music and weather streams the game may have going
		report.check("threads", "streaming voices stayed bounded through the churn", streamingPeak <= 8, "peaked at " + streamingPeak);
		report.check("threads", "static voices stayed below the channel limit through the churn", staticPeak < 240,
			"peaked at " + staticPeak);
		double grown = settledDirect() - directStart;
		report.metric("thread churn: direct memory growth", grown, "MB");
		// A leak of a stream buffer per replaced voice or per reload shows here; the limit is the fleet run's
		report.check("threads", "direct memory did not climb through the churn", grown < 16, "grew " + grown + " MB");
		CreateEngines.LOGGER.info("Thread churn done: {} breaks, {} server ticks, {} frames", breaks.get(), serverTicks, frames);
	}

	/**
	 * Create wraps an item's description with the client's font, and the game builds tooltips on worker threads to fill its
	 * search index, which the data reloads here start. One that asks for a font while the resource reload is replacing them
	 * can leave the closed one cached in {@code FontManager}, and the next new character drawn with it crashes in vanilla's
	 * code ("Image is not allocated"), in a different compatibility row each time. Asking for another font drops that
	 * cache. The race is not this mod's, and not one the audit is looking for.
	 */
	private static void forgetCachedFont() {
		Minecraft.getInstance().font.width(Component.literal("a")
			.withStyle(style -> style.withFont(Minecraft.ALT_FONT)));
	}

	/** Stalls the client thread, which tops up the sound engine's streams, for longer than their queues last. */
	private void hitch(int t) {
		brokeAt[HITCH] = t;
		voiceBeforeHitch = EngineNoteSound.voiceFor(primary(HEARD));
		starvedBefore = StarvedStreams.count();
		try {
			Thread.sleep(HITCH_MILLIS);
		} catch (InterruptedException e) {
			Thread.currentThread()
				.interrupt();
		}
	}

	/** The heard engine's note ran dry in the hitch and played on: the same voice, not one started in its place. */
	private void judgeHitch() {
		int starved = StarvedStreams.count() - starvedBefore;
		report.metric("thread churn: voices that ran dry in the hitch and played on", starved, "");
		report.check("threads", "a voice that ran dry in a hitch plays on", starved > 0,
			"no stream was played on after a " + HITCH_MILLIS + " ms hitch: the starved-stream mixin did not apply");
		Object after = EngineNoteSound.voiceFor(primary(HEARD));
		report.check("threads", "the heard engine keeps its note through a hitch", after != null && after == voiceBeforeHitch,
			after == null ? "it has no note " + HITCH_JUDGED + " ticks after" : "its note was replaced, so it was dropped");
	}

	/** Whether the hitch has happened and every break's window is over; until then the audit goes on, up to its limit. */
	private boolean allJudged() {
		if (brokeAt[HITCH] < 0)
			return false;
		for (int i = 0; i < SOUND_BREAKS.length; i++)
			if (brokeAt[i] >= 0 && ranSince[i] < RECOVERY)
				return false;
		return true;
	}

	private BlockPos primary(int engine) {
		return origin.offset(fleet.get(engine))
			.offset(TestEngine.PRIMARY);
	}

	private void build(net.minecraft.server.level.ServerLevel level, int engine) {
		// The starter keeps its power, so an engine that was broken comes back turning
		TestEngine.build(level, origin.offset(fleet.get(engine)), true);
		fuel(level, engine);
	}

	private void refuel() {
		VisualSmokeTest.server(server -> {
			fuel(server.overworld(), HEARD);
			for (int i : REBUILT)
				fuel(server.overworld(), i);
		});
	}

	private void fuel(net.minecraft.server.level.ServerLevel level, int engine) {
		if (level.getBlockEntity(origin.offset(fleet.get(engine))
			.offset(TestEngine.HEAD)) instanceof com.createengines.content.head.CylinderHeadBlockEntity head) {
			var action = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
			head.tank()
				.fill(new net.neoforged.neoforge.fluids.FluidStack(com.createengines.registry.CEFluids.DIESEL.get()
					.getSource(), 250), action);
			head.oilTank()
				.fill(new net.neoforged.neoforge.fluids.FluidStack(com.createengines.registry.CEFluids.ENGINE_OIL.get()
					.getSource(), 250), action);
		}
	}

	private int noteCount() {
		int playing = 0;
		for (int i = 0; i < fleet.size(); i++)
			if (EngineNoteSound.isPlayingFor(primary(i)))
				playing++;
		return playing;
	}

	/** Static channels in use, their limit, streaming channels in use, their limit. */
	private static int[] voices() {
		Matcher matcher = VOICES.matcher(Minecraft.getInstance()
			.getSoundManager()
			.getDebugString());
		return matcher.find() ? new int[] {Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
			Integer.parseInt(matcher.group(3)), Integer.parseInt(matcher.group(4))} : new int[4];
	}

	private static double settledDirect() {
		System.gc();
		for (var pool : java.lang.management.ManagementFactory.getPlatformMXBeans(java.lang.management.BufferPoolMXBean.class))
			if (pool.getName()
				.equals("direct"))
				return pool.getMemoryUsed() / 1048576.0;
		return 0;
	}
}
