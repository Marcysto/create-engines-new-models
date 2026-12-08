package com.createengines.client;

import static com.createengines.client.ShowcaseRun.STEPS;
import static com.createengines.client.ShowcaseRun.command;
import static com.createengines.client.ShowcaseRun.server;

import com.createengines.content.airflow.ExhaustManifoldBlock;
import com.createengines.registry.CEAirflowBlocks;
import com.createengines.registry.CEBlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The showcase's hot pipe set ({@code -PshowcaseSet=hotpipes}): a standard and a Hi-flow exhaust run, each lit as if the
 * engine behind it ran too hot, photographed close by day and at dusk. Screenshots are {@code hotpipes_*.png}.
 */
final class ShowcaseRunHotPipes {

	static final boolean SET = "hotpipes".equals(System.getProperty(ShowcaseRun.PROPERTY + ".set"));
	private static BlockPos at = BlockPos.ZERO;

	private ShowcaseRunHotPipes() {
	}

	static void schedule() {
		STEPS.add(new ShowcaseRun.Step(40, () -> {
			Minecraft.getInstance().options.hideGui = true;
			server(server -> {
				ServerLevel level = server.overworld();
				at = new BlockPos(0, level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, new BlockPos(0, 0, 3))
					.getY(), 3);
				for (String rule : new String[] {"sendCommandFeedback false", "doDaylightCycle false", "doWeatherCycle false",
					"doMobSpawning false"})
					command(server, "gamerule " + rule);
				command(server, "weather clear");
				command(server, "time set 2500");
				ShowcaseRunBuild.floor(level, at, true);
			});
		}));
		STEPS.add(new ShowcaseRun.Step(60, () -> server(server -> {
			ServerLevel level = server.overworld();
			for (int i = 0; i < 4; i++) {
				ShowcaseRunBuild.pipe(level, at.offset(i, 1, 0), CEBlocks.EXHAUST_MANIFOLD.get());
				ShowcaseRunBuild.pipe(level, at.offset(i, 1, 3), CEAirflowBlocks.HI_FLOW_EXHAUST_MANIFOLD.get());
			}
			for (int i = 0; i < 4; i++)
				for (int z : new int[] {0, 3})
					ExhaustManifoldBlock.setHot(level, at.offset(i, 1, z), true);
		})));
		int tick = 100;
		String[] phases = {"day", "night"};
		long[] times = {2500, 18000};
		for (int p = 0; p < phases.length; p++) {
			long time = times[p];
			STEPS.add(new ShowcaseRun.Step(tick - 5, () -> server(server -> command(server, "time set " + time))));
			tick += 40;
			String phase = phases[p];
			tick = view("hotpipes_standard_" + phase, tick, 1.5, 2.2, -1.6, 0, 30);
			tick = view("hotpipes_hiflow_" + phase, tick, 1.5, 2.2, 5.0, 180, 30);
			tick = view("hotpipes_both_" + phase, tick, -3.0, 3.0, 1.5, 270, 20);
		}
		STEPS.add(new ShowcaseRun.Step(tick + 20, () -> Minecraft.getInstance()
			.stop()));
	}

	private static int view(String name, int tick, double x, double feetY, double z, float yaw, float pitch) {
		STEPS.add(new ShowcaseRun.Step(tick, () -> ShowcaseRun.aim(at.getX() + x, at.getY() + feetY, at.getZ() + z, yaw,
			pitch)));
		STEPS.add(new ShowcaseRun.Step(tick + 30, () -> ShowcaseRun.shot(name)));
		return tick + 45;
	}
}
