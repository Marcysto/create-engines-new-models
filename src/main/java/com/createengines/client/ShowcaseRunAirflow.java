package com.createengines.client;

import static com.createengines.client.ShowcaseRun.STEPS;
import static com.createengines.client.ShowcaseRun.command;
import static com.createengines.client.ShowcaseRun.server;

import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.gametest.TestEngine;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The showcase's airflow set ({@code -PshowcaseSet=airflow}): the first engine, running, with the camera close on its air
 * intake and on its exhaust, by day, at dusk and at night, a few frames each so the moving air and smoke are caught. Run it
 * as {@code runShowcaseShaders} too, to see them under a shader pack. Screenshots are {@code airflow_*.png} in the run's
 * screenshots folder.
 */
final class ShowcaseRunAirflow {

	static final boolean SET = "airflow".equals(System.getProperty(ShowcaseRun.PROPERTY + ".set"));
	private static final int BUILD = 60;
	/** When the starter is let go, and when the pictures start, the engine running by itself by then. */
	private static final int RELEASE = BUILD + 200;
	private static final int SHOTS = RELEASE + 200;
	private static final int FRAMES = 4;
	private static final int PER_VIEW = 30 + FRAMES * 3;
	private static BlockPos at = BlockPos.ZERO;

	private ShowcaseRunAirflow() {
	}

	static void schedule() {
		if (ShowcaseRunHotPipes.SET) {
			ShowcaseRunHotPipes.schedule();
			return;
		}
		STEPS.add(new ShowcaseRun.Step(40, () -> {
			Minecraft.getInstance().options.hideGui = true;
			server(server -> {
				ServerLevel level = server.overworld();
				int y = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, new BlockPos(0, 0, 3))
					.getY();
				at = new BlockPos(0, y, 3);
				for (String rule : new String[] {"sendCommandFeedback false", "doDaylightCycle false", "doWeatherCycle false",
					"doMobSpawning false", "announceAdvancements false"})
					command(server, "gamerule " + rule);
				command(server, "weather clear");
				command(server, "time set 2500");
				ShowcaseRunBuild.floor(level, at, true);
			});
		}));
		STEPS.add(new ShowcaseRun.Step(BUILD, () -> server(server -> {
			ShowcaseRun.TANKS.clear();
			ShowcaseRunBuild.firstEngine(server.overworld(), at);
		})));
		STEPS.add(new ShowcaseRun.Step(BUILD + 60, () -> server(server -> TimingToolItem.apply(server.overworld(),
			at.offset(TestEngine.PRIMARY), FiringPlanner.Style.SMOOTH))));
		for (int tick = BUILD + 20; tick < SHOTS + 3 * 2 * PER_VIEW + 100; tick += 40)
			STEPS.add(new ShowcaseRun.Step(tick, ShowcaseRunBuild::fuelUp));
		STEPS.add(new ShowcaseRun.Step(RELEASE, () -> server(server -> server.overworld()
			.removeBlock(at.offset(TestEngine.STARTER_POWER), false))));

		for (int t : new int[] {RELEASE - 10, SHOTS - 10})
			STEPS.add(new ShowcaseRun.Step(t, () -> {
				var level = Minecraft.getInstance().level;
				if (level != null && level.getBlockEntity(at.offset(TestEngine.PRIMARY)) instanceof
					com.createengines.content.crankshaft.CrankshaftBlockEntity crank)
					com.createengines.CreateEngines.LOGGER.info("Showcase airflow engine at tick {}: {}", t, crank.summary());
			}));
		int tick = SHOTS;
		String[] phases = {"day", "dusk", "night"};
		long[] times = {2500, 11800, 18000};
		for (int p = 0; p < phases.length; p++) {
			long time = times[p];
			STEPS.add(new ShowcaseRun.Step(tick - 5, () -> server(server -> command(server, "time set " + time))));
			// The intake faces north from above the head; the exhaust west, seen side on from the south so the jet crosses
			tick = view("airflow_intake_" + phases[p], tick, 4.6, 3.3, -1.3, 43, 8);
			tick = view("airflow_exhaust_" + phases[p], tick, -1.0, 3.0, 6.2, 190, -2);
		}
		STEPS.add(new ShowcaseRun.Step(tick + 20, () -> Minecraft.getInstance()
			.stop()));
	}

	/** Stands the camera at the pad-relative feet position and takes {@link #FRAMES} pictures three ticks apart. */
	private static int view(String name, int tick, double x, double feetY, double z, float yaw, float pitch) {
		STEPS.add(new ShowcaseRun.Step(tick, () -> ShowcaseRun.aim(at.getX() + x, at.getY() + feetY, at.getZ() + z, yaw,
			pitch)));
		for (int i = 0; i < FRAMES; i++) {
			String frame = name + "_" + i;
			STEPS.add(new ShowcaseRun.Step(tick + 30 + i * 3, () -> ShowcaseRun.shot(frame)));
		}
		return tick + PER_VIEW;
	}
}
