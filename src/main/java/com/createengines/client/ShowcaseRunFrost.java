package com.createengines.client;

import static com.createengines.client.ShowcaseRun.STEPS;
import static com.createengines.client.ShowcaseRun.command;
import static com.createengines.client.ShowcaseRun.server;

import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The showcase's frost set ({@code -PshowcaseSet=frost}): a tank of liquid nitrous oxide pumped through fluid pipes, a corner
 * and a glass pipe into a second, empty tank, photographed as the frost grows and once it is full. Run it as
 * {@code runShowcaseShaders} too, to see the frost under a shader pack. Screenshots are {@code frost_*.png} in the run's
 * screenshots folder.
 */
final class ShowcaseRunFrost {

	static final boolean SET = "frost".equals(System.getProperty(ShowcaseRun.PROPERTY + ".set"));
	private static final int BUILD = 60;
	private static BlockPos at = BlockPos.ZERO;

	private ShowcaseRunFrost() {
	}

	static void schedule() {
		STEPS.add(new ShowcaseRun.Step(40, () -> {
			Minecraft.getInstance().options.hideGui = true;
			server(server -> {
				ServerLevel level = server.overworld();
				int y = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, new BlockPos(0, 0, 0))
					.getY();
				at = new BlockPos(0, y, 0);
				for (String rule : new String[] {"sendCommandFeedback false", "doDaylightCycle false", "doWeatherCycle false",
					"doMobSpawning false", "announceAdvancements false"})
					command(server, "gamerule " + rule);
				command(server, "weather clear");
				command(server, "time set 2500");
				command(server, String.format("fill %d %d %d %d %d %d minecraft:polished_deepslate", -4, y - 1, -5, 11, y - 1, 9));
			});
		}));
		STEPS.add(new ShowcaseRun.Step(BUILD, () -> server(server -> build(server.overworld()))));
		// The source tank is topped up, so nitrous keeps flowing through the pipes for every shot
		for (int tick = BUILD + 40; tick < BUILD + 700; tick += 40)
			STEPS.add(new ShowcaseRun.Step(tick, () -> server(server -> ShowcaseRunWorks.stockTank(server.overworld(), at,
				new FluidStack((net.minecraft.world.level.material.Fluid) CEFluids.NITROUS_OXIDE.getSource(), 4000)))));
		shots("growing", BUILD + 25);
		shots("full", BUILD + 400);
		STEPS.add(new ShowcaseRun.Step(BUILD + 400 + 4 * 30 + 20, () -> Minecraft.getInstance()
			.stop()));
	}

	/**
	 * A source tank three blocks tall, half full of nitrous; a pipe east through a pump, a glass pipe and a corner south into a
	 * two by two tank that fills while it runs.
	 */
	private static void build(ServerLevel level) {
		ShowcaseRunWorks.tank(level, at, 0, 0, 0, 3);
		ShowcaseRunWorks.pipes(level, at, new int[] {1, 0, 0}, new int[] {2, 0, 0});
		ShowcaseRunWorks.pump(level, at, 3, 0, 0, Direction.EAST);
		ShowcaseRunWorks.drive(level, at, 3, 0, -1, Axis.X, Direction.WEST, 96);
		level.setBlock(at.offset(4, 0, 0), AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X), Block.UPDATE_ALL);
		ShowcaseRunWorks.pipes(level, at, new int[] {5, 0, 0}, new int[] {6, 0, 0}, new int[] {6, 0, 1}, new int[] {6, 0, 2});
		for (int x = 6; x <= 7; x++)
			for (int z = 3; z <= 4; z++)
				ShowcaseRunWorks.tank(level, at, x, 0, z, 2);
		ShowcaseRunWorks.stockTank(level, at, new FluidStack((net.minecraft.world.level.material.Fluid) CEFluids.NITROUS_OXIDE.getSource(), 12000));
	}

	/** Four views of the rig, starting at {@code tick}. */
	private static void shots(String phase, int tick) {
		double[][] views = {
			// x, feet y, z, yaw, pitch, relative to the source tank's lowest block
			{3.5, 1.2, 8.5, 180, 18}, {9.5, 1.8, -3.5, 50, 22}, {4.6, 1.0, 3.4, 165, 32}, {-3.5, 3.0, 3.5, 235, 28}};
		String[] names = {"wide", "back", "pipe", "tank"};
		for (int i = 0; i < views.length; i++) {
			double[] v = views[i];
			String name = "frost_" + phase + "_" + names[i];
			STEPS.add(new ShowcaseRun.Step(tick + i * 30, () -> ShowcaseRun.aim(at.getX() + v[0], at.getY() + v[1], at.getZ() + v[2],
				(float) v[3], (float) v[4])));
			STEPS.add(new ShowcaseRun.Step(tick + i * 30 + 25, () -> ShowcaseRun.shot(name)));
		}
	}
}
