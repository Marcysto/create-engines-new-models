package com.createengines.ponder;

import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.registry.CEAirflowBlocks;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The Hi-flow manifolds (2.8), on the engine of the "airflow" page. Text here is the English source; datagen writes it to the lang file. */
public final class HiFlowScenes {

	private HiFlowScenes() {
	}

	/** The same pipe, wide: every open end kept, so the run is the same run. */
	static BlockState widen(BlockState state, Block from, Block to) {
		if (!state.is(from))
			return state;
		BlockState wide = to.defaultBlockState();
		for (Direction direction : Direction.values())
			wide = wide.setValue(ManifoldBlock.CONNECTIONS.get(direction), state.getValue(ManifoldBlock.CONNECTIONS.get(direction)));
		return wide;
	}

	private static void widen(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos from, BlockPos to, Block thin, Block wide) {
		for (BlockPos pos : BlockPos.betweenClosed(from, to))
			scene.world()
				.modifyBlock(pos.immutable(), s -> widen(s, thin, wide), true);
	}

	public static void hiFlow(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("hi_flow", "Hi-flow Manifolds");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);
		Selection engine = util.select()
			.fromTo(1, 1, 3, 4, 1, 3)
			.add(util.select()
				.fromTo(2, 2, 3, 3, 3, 3))
			.add(util.select()
				.fromTo(1, 4, 3, 4, 4, 3))
			.add(util.select()
				.fromTo(1, 3, 2, 3, 3, 2))
			.add(util.select()
				.fromTo(2, 3, 4, 3, 4, 4));
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.idle(20);

		BlockPos intakePipe = util.grid()
			.at(3, 3, 2);
		widen(scene, util, new BlockPos(1, 3, 2), new BlockPos(3, 3, 2), CEBlocks.INTAKE_MANIFOLD.get(),
			CEAirflowBlocks.HI_FLOW_INTAKE_MANIFOLD.get());
		scene.idle(10);
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.text("A Hi-flow Intake Manifold is a wider pipe that drops in where an Intake Manifold was. It joins the same heads, pipes and openings.")
			.pointAt(util.vector()
				.blockSurface(intakePipe, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay()
			.showText(130)
			.text("A wide run lets cylinders fill further at high speed, about a quarter more at full speed with both sides wide. When slow, its air moves slower and rams a little less in, so it gives back a few percent below about 64 RPM.")
			.pointAt(util.vector()
				.blockSurface(intakePipe, Direction.NORTH))
			.placeNearTarget();
		scene.idle(140);

		BlockPos exhaustPipe = util.grid()
			.at(2, 3, 4);
		widen(scene, util, new BlockPos(2, 3, 4), new BlockPos(3, 4, 4), CEBlocks.EXHAUST_MANIFOLD.get(),
			CEAirflowBlocks.HI_FLOW_EXHAUST_MANIFOLD.get());
		scene.idle(10);
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.text("A cylinder can only fill as fast as its exhaust empties it. Fit the Hi-flow Exhaust Manifold too, or the exhaust holds the engine back. The goggles on a Hi-flow pipe say which side does.")
			.pointAt(util.vector()
				.topOf(exhaustPipe))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showOutline(PonderPalette.GREEN, intakePipe, util.select()
				.position(intakePipe), 200);
		scene.overlay()
			.showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A run that is only partly wide breathes by its share of wide pipe, and by where that pipe is.")
			.pointAt(util.vector()
				.blockSurface(intakePipe, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);
		scene.overlay()
			.showText(110)
			.colored(PonderPalette.GREEN)
			.text("A wide body behind a standard mouth (the pipe against the opening) gets some of the gain. A wide mouth on a standard body gets less, and loses nothing when slow.")
			.pointAt(util.vector()
				.blockSurface(intakePipe, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.text("More air needs more fuel. If goggles name the injector as what runs a cylinder lean, add an Injector Assist or a MAF Sensor.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay()
			.showText(110)
			.text("An exhaust run carrying more heat than its pipes take glows faintly along its flanges and wrapping. It is only a look. The coated Hi-flow exhaust takes half as much heat again before it glows.")
			.pointAt(util.vector()
				.topOf(exhaustPipe))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}
}
