package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.pad;
import static com.createengines.client.ShowcaseRun.set;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import com.createengines.client.ShowcaseRunStaging.Cued;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/**
 * The trailer's open-air V8 (see {@link ShowcaseRun}): a bare exhaust on each bank and no flywheel, so that it revs, seen
 * from high up for its few openings and close by for its voice. The notes and the timing are the mod's own. What is staged:
 * the V8 gets the mod's own crank inertia back for the shot it revs in (see {@link ShowcaseRunStaging#light}).
 */
final class ShowcaseRunSounds {

	/** The V8's pad: the east end of the row north of the first, with no walls. */
	static final int V8_BAY = 29;
	private static final int V8_THROWS = 4;
	/** The V8's idle stop, in steps of five percent. */
	private static final int V8_IDLE = 6;

	private ShowcaseRunSounds() {
	}

	static void build(ServerLevel level, ServerPlayer player) {
		ShowcaseRun.attempt("the open V8", () -> {
			ShowcaseRunBuild.bank(level, player, pad(V8_BAY), BankBuilderItem.Layout.VEE, V8_THROWS,
				ShowcaseRun.Kit.plain(ShowcaseRun.Fuel.GASOLINE));
			// No flywheel, so that it revs
			set(level, pad(V8_BAY), V8_THROWS + 5, CY, CZ, Blocks.AIR.defaultBlockState());
			bare(level);
			rev(level, false);
		});
	}

	/** Ends every bank's exhaust in a bare pipe and its opening, in place of the Muffler the Bank Builder's engine has. */
	private static void bare(ServerLevel level) {
		BlockPos at = pad(V8_BAY);
		for (Direction bore : BankBuilderItem.faces(BankBuilderItem.Layout.VEE, Axis.X, Direction.UP)) {
			Direction exhaust = ShowcaseRunBuild.intakeSide(bore)
				.getOpposite();
			List<BlockPos> row = new ArrayList<>();
			for (int x = 2; x <= V8_THROWS + 2; x++)
				row.add(at.offset(x, CY, CZ)
					.relative(bore, 2)
					.relative(exhaust));
			ShowcaseRunBuild.pipe(level, row.get(row.size() - 1), (ManifoldBlock) CEBlocks.EXHAUST_MANIFOLD.get());
			// Each pipe joins up again to whatever is beside it now
			for (BlockPos pos : row)
				if (level.getBlockState(pos)
					.is(CEBlocks.EXHAUST_MANIFOLD.get()))
					ShowcaseRunBuild.pipe(level, pos, (ManifoldBlock) CEBlocks.EXHAUST_MANIFOLD.get());
		}
	}

	private static void rev(ServerLevel level, boolean open) {
		ShowcaseRunStaging.throttles(level, V8_BAY, V8_THROWS, open, V8_IDLE);
	}

	static void defineCues(BiConsumer<String, Cued> cue) {
		// Timed crossplane under the first shot, while the camera is elsewhere: a re-timed engine misfires for about five seconds
		cue.accept("title_sequence", new Cued(0,
			level -> TimingToolItem.apply(level, pad(V8_BAY).offset(1, CY, CZ), FiringPlanner.Style.CROSS_PLANE)));
		ShowcaseRunStaging.hold(cue, "voice_v8", 0, 6, level -> ShowcaseRunStaging.light(level, V8_BAY));
		cue.accept("voice_v8", new Cued(1.0, level -> rev(level, true)));
		cue.accept("voice_v8", new Cued(3.0, level -> ShowcaseRunStaging.log(level, V8_BAY, "revving")));
		cue.accept("voice_v8", new Cued(4.5, level -> rev(level, false)));
	}
}
