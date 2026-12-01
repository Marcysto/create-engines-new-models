package com.createengines.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import com.createengines.CreateEngines;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/**
 * The opening turn saved by the game, frame by frame, because a recording of the screen picks the game's frames up unevenly
 * and the turn judders. The game is slowed to a twentieth of its speed, and each picture of a 60 frames a second video is
 * taken when the game's own time reaches it, with the camera exactly where it belongs for that picture. So the camera
 * moves evenly and the engine turns at its true speed once played back. The screen recording has stopped by now; the cut
 * takes the picture of the opening from these files and its sound from the turn recorded before. Part of
 * {@link ShowcaseRunTutorial}, and kept out of the jar like the rest of the showcase.
 */
final class ShowcaseRunTutorialFrames {

	private static final String FOLDER = "tutorial_frames";
	private static final int FPS = 60;
	private static final float SLOWED_TICK_RATE = 1;
	/** Client ticks before the first picture: the recording has stopped and the new rate has arrived. */
	private static final int SETTLE_TICKS = 5;

	private static final AtomicInteger WRITING = new AtomicInteger();
	/** Few writers, so that a long turn does not start a thread for every picture and stall the game. */
	private static final ExecutorService WRITERS = Executors.newFixedThreadPool(4);
	private static boolean active;
	private static int ticks;
	private static int frames;
	private static int next;
	/** The game's time, in ticks, at which the first picture was taken. */
	private static double from = Double.NaN;
	private static boolean due;
	private static double worstLate;
	private static volatile boolean failed;

	private ShowcaseRunTutorialFrames() {
	}

	static boolean active() {
		return active;
	}

	/** Starts taking {@code seconds} of video. */
	static void begin(double seconds) {
		active = true;
		frames = (int) Math.round(seconds * FPS);
		try {
			Files.createDirectories(folder());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.setScreen(null);
		var server = minecraft.getSingleplayerServer();
		server.execute(() -> server.tickRateManager()
			.setTickRate(SLOWED_TICK_RATE));
	}

	/** Once a client tick; closes the game when every picture is on disk. */
	static void tick() {
		ticks++;
		if (next < frames || WRITING.get() > 0)
			return;
		if (worstLate > 1000.0 / FPS)
			CreateEngines.LOGGER.error("Showcase tutorial step opening went wrong: a frame was taken late, so the engine jumps");
		if (failed)
			CreateEngines.LOGGER.error("Showcase tutorial step opening went wrong: a frame could not be written");
		CreateEngines.LOGGER.info(String.format(Locale.ROOT,
			"Showcase opening saved: %d frames, the latest %.1f ms of video late", frames, worstLate));
		active = false;
		WRITERS.shutdown();
		Minecraft.getInstance()
			.stop();
	}

	/**
	 * Before a frame is drawn: how far through the turn, 0 to 1, the camera belongs. A frame that the next picture is due
	 * on is drawn exactly at that picture's place.
	 */
	static double turn() {
		double now = ticks + Minecraft.getInstance()
			.getTimer()
			.getGameTimeDeltaPartialTick(false);
		double perPicture = SLOWED_TICK_RATE / FPS;
		if (Double.isNaN(from) && ticks >= SETTLE_TICKS)
			from = now;
		due = !Double.isNaN(from) && next < frames && now >= from + next * perPicture;
		if (due)
			worstLate = Math.max(worstLate, (now - from - next * perPicture) / SLOWED_TICK_RATE * 1000);
		return Math.min(1, next / (double) frames);
	}

	/** After a frame is drawn: saves it if a picture was due on it. */
	static void drawn() {
		if (!due)
			return;
		due = false;
		NativeImage picture = Screenshot.takeScreenshot(Minecraft.getInstance()
			.getMainRenderTarget());
		Path file = folder().resolve(String.format(Locale.ROOT, "%04d.png", next++));
		WRITING.incrementAndGet();
		WRITERS
			.execute(() -> {
				try (picture) {
					picture.writeToFile(file);
				} catch (IOException e) {
					failed = true;
				} finally {
					WRITING.decrementAndGet();
				}
			});
	}

	private static Path folder() {
		return Minecraft.getInstance().gameDirectory.toPath()
			.resolve(FOLDER);
	}
}
