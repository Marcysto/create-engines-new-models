package com.createengines.ponder;

import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The Packed Engine: a design running at a fraction of its size. Text here is the English source; datagen writes it to the lang file. */
public final class PackScenes {

	private PackScenes() {
	}

	public static void bench(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("engine_bench", "Packing an Engine");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		BlockPos bench = util.grid()
			.at(3, 1, 3);
		scene.world()
			.setBlock(bench, CEPackBlocks.ENGINE_BENCH.getDefaultState(), false);
		scene.world()
			.showSection(util.select()
				.position(bench), Direction.DOWN);
		scene.idle(20);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("The Engine Bench is where an engine is packed. Use a recorded Blueprint on it and it packs that engine into a Packed Engine, taking the parts from you.")
			.pointAt(util.vector()
				.topOf(bench))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Use it with an empty hand to choose the size: half, a quarter or an eighth. Only one engine packs at a time, and a design with anything in it that is not part of that engine is refused, with the blocks named.")
			.pointAt(util.vector()
				.topOf(bench))
			.placeNearTarget();
		scene.idle(140);
	}

	public static void packedEngine(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("packed_engine", "A Whole Engine in One Block");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		BlockPos pack = util.grid()
			.at(2, 1, 3);
		BlockPos shaft = util.grid()
			.at(3, 1, 3);
		scene.world()
			.setBlock(pack, CEPackBlocks.PACKED_ENGINE.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.EAST), false);
		scene.world()
			.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
				.setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.X), false);
		Selection both = util.select()
			.fromTo(2, 1, 3, 3, 1, 3);
		scene.world()
			.showSection(both, Direction.DOWN);
		scene.world()
			.setKineticSpeed(both, 48);
		scene.idle(20);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("A Packed Engine runs a whole engine design at a fraction of its size. Its shaft is on the face it points at, and it turns whatever is attached there.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("It makes less power than the full-size engine did, and the smaller it is the thirstier it runs for what it gives. It never runs under water.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Break it and its item keeps the design as it ran, fuel and wear included, so placing it again loses nothing.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(130);
	}
}
