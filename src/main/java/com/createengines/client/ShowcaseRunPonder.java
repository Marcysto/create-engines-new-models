package com.createengines.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;

import net.createmod.catnip.gui.ScreenOpener;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The showcase's Ponder set ({@code -PshowcaseSet=ponder}): opens every Ponder page this mod registers, scene by scene, and
 * photographs each one at the end of every step (the moment before the next keyframe) and at its last frame, so a release can
 * retake its Ponder pictures without anyone choosing ticks by hand. Nothing here lists the pages: they are read from the
 * Ponder index, so a new page is photographed the release it is added.
 *
 * <p>Stills are {@code showcase_ponder_<component>_<scene>_<step>_a.png} in the run's screenshots folder (the name the gallery
 * picks by, see tools/gallery.py), and {@code ponder-shots.txt} in the game folder lists each with its scene title and tick,
 * to look through when choosing a picture for tools/gallery_shots.txt.
 */
final class ShowcaseRunPonder {

	static final boolean SET = "ponder".equals(System.getProperty(ShowcaseRun.PROPERTY + ".set"));
	/** Ticks the scene is let run after it is shown or sought, so its text and blocks have faded in. */
	private static final int SETTLE = 14;
	private static final int START = 60;

	private static final List<Job> JOBS = new ArrayList<>();
	private static final List<String> INDEX = new ArrayList<>();
	private static int job;
	private static int wait;
	private static PonderUI ui;
	private static List<Integer> times = List.of();
	private static int shot;

	private record Job(ResourceLocation component, int scene) {
	}

	private ShowcaseRunPonder() {
	}

	static void schedule() {
		NeoForge.EVENT_BUS.addListener(ShowcaseRunPonder::onClientTick);
	}

	private static void collect() {
		Map<ResourceLocation, Integer> boards = new LinkedHashMap<>();
		for (var entry : PonderIndex.getSceneAccess()
			.getRegisteredEntries())
			if (CreateEngines.MOD_ID.equals(entry.getValue()
				.getNamespace()))
				boards.merge(entry.getKey(), 1, Integer::sum);
		boards.forEach((component, count) -> {
			for (int scene = 0; scene < count; scene++)
				JOBS.add(new Job(component, scene));
		});
		CreateEngines.LOGGER.info("Showcase Ponder: {} scenes on {} pages", JOBS.size(), boards.size());
	}

	private static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (ShowcaseRun.ticksInWorld < START)
			return;
		if (wait-- > 0)
			return;
		// No hotbar or tutorial toast behind the page (the page itself is a screen, which this does not hide)
		minecraft.options.hideGui = true;
		minecraft.getToasts()
			.clear();
		if (JOBS.isEmpty() && job == 0)
			collect();
		if (ui == null) {
			if (job >= JOBS.size()) {
				finish(minecraft);
				return;
			}
			open(minecraft, JOBS.get(job));
			return;
		}
		if (shot < times.size()) {
			PonderScene scene = ui.getActiveScene();
			int target = times.get(shot);
			// A shot is taken once the scene has settled on its tick; the seek lands SETTLE ticks early so it is there by then
			ShowcaseRun.shot(name(JOBS.get(job), shot));
			INDEX.add(name(JOBS.get(job), shot) + "\t" + scene.getTitle() + "\ttick " + target + " of " + scene.getTotalTime());
			shot++;
			if (shot < times.size()) {
				scene.seekToTime(Math.max(times.get(shot) - SETTLE, 0));
				wait = SETTLE;
			}
			return;
		}
		minecraft.setScreen(null);
		ui = null;
		job++;
		wait = 3;
	}

	private static String name(Job job, int shot) {
		return "showcase_ponder_" + job.component().getPath() + "_" + job.scene() + "_" + shot + "_a";
	}

	private static void open(Minecraft minecraft, Job next) {
		PonderUI opened = PonderUI.of(next.component());
		try {
			var scenes = PonderUI.class.getDeclaredField("scenes");
			scenes.setAccessible(true);
			List<?> list = (List<?>) scenes.get(opened);
			if (next.scene() > 0 && next.scene() < list.size())
				Collections.swap(list, 0, next.scene());
		} catch (ReflectiveOperationException | RuntimeException e) {
			CreateEngines.LOGGER.error("Showcase Ponder: could not pick scene {} of {}", next.scene(), next.component(), e);
		}
		ScreenOpener.open(opened);
		ui = opened;
		PonderScene scene = opened.getActiveScene();
		List<Integer> keys = new ArrayList<>();
		for (int i = 0; i < scene.getKeyframeCount(); i++)
			keys.add(scene.getKeyframeTime(i));
		times = PonderShotPlan.times(keys, scene.getTotalTime(), SETTLE);
		shot = 0;
		scene.seekToTime(Math.max(times.get(0) - SETTLE, 0));
		wait = SETTLE;
	}

	private static void finish(Minecraft minecraft) {
		try {
			java.nio.file.Files.write(minecraft.gameDirectory.toPath()
				.resolve("ponder-shots.txt"), INDEX);
		} catch (java.io.IOException e) {
			CreateEngines.LOGGER.error("Showcase Ponder: could not write the index", e);
		}
		CreateEngines.LOGGER.info("Showcase Ponder: {} stills taken", INDEX.size());
		minecraft.stop();
	}
}
