package com.createengines.ponder;

import com.createengines.content.starter.StarterBlock;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CEPackItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.catnip.math.Pointing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The designer, its plans and the Packed Engine: a design running at a fraction of its size. Text here is the English source; datagen writes it to the lang file. */
public final class PackScenes {

	private PackScenes() {
	}

	public static void designer(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("benchtop_designer", "Packing an Engine");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		BlockPos designer = util.grid()
			.at(3, 1, 3);
		scene.world()
			.setBlock(designer, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState(), false);
		scene.world()
			.showSection(util.select()
				.position(designer), Direction.DOWN);
		scene.idle(20);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("The Benchtop Designer is where an engine is packed. Use a recorded Blueprint on it and it packs that engine into a Packed Engine, taking the parts from you.")
			.pointAt(util.vector()
				.topOf(designer))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Use it with an empty hand to build an engine right on the designer, and sneak to change the size: half, a quarter or an eighth. Only one engine packs at a time, and anything that is not part of that engine is refused, with the blocks named.")
			.pointAt(util.vector()
				.topOf(designer))
			.placeNearTarget();
		scene.idle(140);
	}

	public static void assembly(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("pack_assembly", "Packing on a Line");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		BlockPos designer = util.grid()
			.at(4, 1, 3);
		BlockPos depot = util.grid()
			.at(1, 1, 3);
		BlockPos deployer = util.grid()
			.at(1, 3, 3);
		scene.world()
			.setBlock(designer, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState(), false);
		scene.world()
			.setBlock(depot, AllBlocks.DEPOT.getDefaultState(), false);
		scene.world()
			.setBlock(deployer, AllBlocks.DEPLOYER.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.DOWN), false);
		scene.world()
			.showSection(util.select()
				.position(designer), Direction.DOWN);
		scene.idle(20);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("The designer prints the engine standing on it as an Engine Plan, for a sheet of paper. The design stays where it is.")
			.pointAt(util.vector()
				.topOf(designer))
			.placeNearTarget();
		scene.overlay()
			.showControls(util.vector()
				.topOf(designer), Pointing.DOWN, 80)
			.withItem(CEPackItems.ENGINE_PLAN.asStack());
		scene.idle(130);

		scene.world()
			.showSection(util.select()
				.position(depot)
				.add(util.select()
					.position(deployer)), Direction.DOWN);
		scene.idle(20);
		scene.overlay()
			.showControls(util.vector()
				.topOf(depot), Pointing.RIGHT, 80)
			.withItem(CEPackItems.HALF_PACK_CASING.asStack());
		scene.overlay()
			.showControls(util.vector()
				.blockSurface(deployer, Direction.WEST), Pointing.LEFT, 80)
			.withItem(CEPackItems.ENGINE_PLAN.asStack());
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("A Deployer holding the plan to a pack casing of its size starts the engine, and keeps the plan.")
			.pointAt(util.vector()
				.blockSurface(deployer, Direction.WEST))
			.placeNearTarget();
		scene.idle(20);
		scene.world()
			.moveDeployer(deployer, 1, 20);
		scene.idle(20);
		scene.world()
			.moveDeployer(deployer, -1, 20);
		scene.idle(100);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Then each Deployer holding the part it asks for next fits one. The last part leaves a Packed Engine.")
			.pointAt(util.vector()
				.topOf(depot))
			.placeNearTarget();
		scene.overlay()
			.showControls(util.vector()
				.topOf(depot), Pointing.RIGHT, 90)
			.withItem(CEPackItems.ENGINE_ASSEMBLY.asStack());
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Without a line, use the plan on the designer to build the pack from your pockets. A half-built engine used on it comes apart again.")
			.pointAt(util.vector()
				.topOf(designer))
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
			.text("A Packed Engine runs a whole engine design at a fraction of its size. A big design takes a casing of several blocks. Its shaft is where the design's own shaft leaves it.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(140);

		BlockPos starter = util.grid()
			.at(2, 1, 2);
		BlockPos drive = util.grid()
			.at(2, 1, 1);
		BlockPos button = util.grid()
			.at(1, 1, 2);
		scene.world()
			.setBlock(starter, CEBlocks.STARTER.getDefaultState()
				.setValue(StarterBlock.FACING, Direction.SOUTH), false);
		scene.world()
			.setBlock(drive, AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.SOUTH), false);
		scene.world()
			.setBlock(button, Blocks.REDSTONE_BLOCK.defaultBlockState(), false);
		Selection cranking = util.select()
			.fromTo(2, 1, 1, 2, 1, 2);
		scene.world()
			.showSection(cranking.add(util.select()
				.position(button)), Direction.DOWN);
		scene.world()
			.setKineticSpeed(cranking, 32);
		scene.idle(20);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("It does not start itself. Put a Starter or Heavy Starter against any side, pinion towards it, and power it as on a full engine: a drive and a redstone signal, or a Hand Crank.")
			.pointAt(util.vector()
				.topOf(starter))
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
			.showText(130)
			.attachKeyFrame()
			.text("A small engine sheds heat slowly: run flat out for long it overheats and loses power, unless the design carries radiators or coolant.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Redstone on a face reaches the blocks on that face, so a Throttle built in still takes a lever. Pipe oil and coolant into any face, fuel where the design's pipes reach its edge, or anywhere if none do.")
			.pointAt(util.vector()
				.blockSurface(pack, Direction.NORTH))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Hold a wrench on it to see where the full engine would stand, then sneak and wrench it to set it down. Right-click it with an empty hand to see how to use it.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(130);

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
