package com.createengines.ponder;

import static com.createengines.ponder.SceneHelpers.*;

import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEControlBlocks;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Ponder scenes for the blocks that command an engine from outside. Text here is the English source; datagen writes it to the lang file. */
public final class ControlScenes {

	private ControlScenes() {
	}

	/** Shown on the Governor's schematic, with the Variable Governor and a lever put where the Governor stands. */
	public static void variableGovernor(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("variable_governor", "A Hand Throttle for an Engine");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 1, 3, 3, 1, 3);
		Selection cam = util.select()
			.fromTo(1, 4, 3, 3, 4, 3);
		Selection engine = util.select()
			.fromTo(2, 2, 3, 2, 3, 3)
			.add(cam)
			.add(util.select()
				.fromTo(2, 3, 2, 2, 3, 2))
			.add(util.select()
				.position(2, 3, 4));
		BlockPos block = util.grid()
			.at(3, 2, 3);
		BlockPos lever = util.grid()
			.at(3, 3, 3);
		scene.world()
			.setBlock(block, CEControlBlocks.VARIABLE_GOVERNOR.getDefaultState(), false);
		scene.world()
			.setBlock(lever, Blocks.LEVER.defaultBlockState()
				.setValue(LeverBlock.FACE, AttachFace.FLOOR), false);

		setThrow(scene, util.select()
			.position(2, 1, 3), 0);
		setLobe(scene, util.select()
			.position(2, 4, 3), LOBE_FOR_UPRIGHT_CYLINDER);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.setKineticSpeed(crank, 60);
		scene.world()
			.setKineticSpeed(cam, 30);
		scene.idle(20);
		scene.world()
			.showSection(util.select()
				.position(block), Direction.DOWN);
		scene.idle(15);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("A Variable Governor holds an engine's speed as a Governor does, and takes a redstone signal as a hand throttle: it sits against a crankshaft block or a cylinder head the same way.")
			.pointAt(util.vector()
				.topOf(block))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(block, Direction.NORTH), Pointing.RIGHT, 40)
			.rightClick();
		scene.idle(10);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("It has two value panels, Low Idle and High Idle, each from 20 RPM to the Governor's top. With no signal it holds the low idle.")
			.pointAt(util.vector()
				.blockSurface(block, Direction.NORTH))
			.placeNearTarget();
		scene.idle(130);

		scene.world()
			.showSection(util.select()
				.position(lever), Direction.DOWN);
		scene.idle(15);
		scene.world()
			.modifyBlock(lever, state -> state.setValue(LeverBlock.POWERED, true), false);
		scene.effects()
			.indicateRedstone(lever);
		scene.world()
			.setKineticSpeed(crank, 160);
		scene.world()
			.setKineticSpeed(cam, 80);
		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A signal of 15 asks for the high idle, and the signals between for the speeds between: set to 60 and 180 RPM, a signal of 5 asks for 100 and 10 for 140.")
			.pointAt(util.vector()
				.topOf(lever))
			.placeNearTarget();
		scene.idle(150);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("It never lets the speed asked fall below 20 RPM, and a low idle set above the high one counts as the high one. A small engine under a heavy load may not be able to turn at a very low idle, and stalls.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.text("With several governors on one engine the lowest speed asked governs, and redstone on a camshaft or a Throttle Body still caps it. A comparator reads the rack, as on the Governor.")
			.pointAt(util.vector()
				.topOf(block))
			.placeNearTarget();
		scene.idle(130);
		scene.markAsFinished();
	}

	/** Shown on the Governor's schematic, with the brake put in the camshaft beside the lobe and a lever for each signal. */
	public static void compressionBrake(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("compression_brake", "Braking with the Compression Brake");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 1, 3, 3, 1, 3);
		Selection cam = util.select()
			.fromTo(1, 4, 3, 3, 4, 3);
		Selection engine = util.select()
			.fromTo(2, 2, 3, 2, 3, 3)
			.add(cam)
			.add(util.select()
				.fromTo(2, 3, 2, 2, 3, 2))
			.add(util.select()
				.position(2, 3, 4));
		BlockPos brake = util.grid()
			.at(3, 4, 3);
		BlockPos rackLever = util.grid()
			.at(1, 4, 2);
		BlockPos brakeLever = util.grid()
			.at(3, 4, 2);
		scene.world()
			.setBlock(brake, CEControlBlocks.COMPRESSION_BRAKE.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.X), false);
		for (BlockPos lever : new BlockPos[] {rackLever, brakeLever})
			scene.world()
				.setBlock(lever, Blocks.LEVER.defaultBlockState()
					.setValue(LeverBlock.FACE, AttachFace.WALL)
					.setValue(LeverBlock.FACING, Direction.NORTH), false);

		setThrow(scene, util.select()
			.position(2, 1, 3), 0);
		setLobe(scene, util.select()
			.position(2, 4, 3), LOBE_FOR_UPRIGHT_CYLINDER);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.setKineticSpeed(crank, 96);
		scene.world()
			.setKineticSpeed(cam, 48);
		scene.idle(25);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("A Compression Brake is a length of camshaft. It opens the exhaust valves as each piston reaches the top of its compression stroke, so the squeezed air escapes instead of pushing the piston back down.")
			.pointAt(util.vector()
				.centerOf(brake))
			.placeNearTarget();
		scene.idle(140);

		scene.world()
			.showSection(util.select()
				.position(rackLever), Direction.SOUTH);
		scene.idle(15);
		scene.world()
			.modifyBlock(rackLever, state -> state.setValue(LeverBlock.POWERED, true), false);
		scene.effects()
			.indicateRedstone(rackLever);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("It brakes only with the fuel cut: give the rest of the camshaft a redstone signal of 15, so the brake can never fight a firing engine.")
			.pointAt(util.vector()
				.centerOf(rackLever))
			.placeNearTarget();
		scene.idle(130);

		scene.world()
			.showSection(util.select()
				.position(brakeLever), Direction.SOUTH);
		scene.idle(15);
		scene.world()
			.modifyBlock(brakeLever, state -> state.setValue(LeverBlock.POWERED, true), false);
		scene.effects()
			.indicateRedstone(brakeLever);
		scene.world()
			.setKineticSpeed(crank, 24);
		scene.world()
			.setKineticSpeed(cam, 12);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A signal on the brake itself sets how hard it brakes, up to 15, and moves no fuel rack. The engine stops sooner, with a hard bark from its exhaust.")
			.pointAt(util.vector()
				.centerOf(brakeLever))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.text("While something else turns the crank, the braked engine is a stress on that network, rising with its speed. It never takes more than the network has to spare, and an engine turning only itself is never charged.")
			.pointAt(util.vector()
				.centerOf(util.grid()
					.at(1, 1, 3)))
			.placeNearTarget();
		scene.idle(150);

		scene.overlay()
			.showText(110)
			.text("A bigger engine, more compression and more boost brake harder. A rotor has no valves and ignores it: use an Exhaust Brake.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	/** Shown on the rotor's schematic, with the brake put in the first rotor's exhaust and the outlet moved above it. */
	public static void exhaustBrake(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("exhaust_brake", "Stopping a Rotary with the Exhaust Brake");
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection line = util.select()
			.fromTo(1, 2, 3, 4, 2, 3);
		Selection intakes = util.select()
			.fromTo(2, 2, 2, 3, 2, 2);
		BlockPos valve = util.grid()
			.at(2, 3, 3);
		BlockPos outlet = util.grid()
			.at(2, 4, 3);
		BlockPos lever = util.grid()
			.at(2, 3, 2);
		scene.world()
			.setBlock(outlet, CEBlocks.EXHAUST_OUTLET.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.UP), false);
		scene.world()
			.setBlock(valve, CEControlBlocks.EXHAUST_BRAKE.getDefaultState()
				.setValue(ManifoldBlock.CONNECTIONS.get(Direction.UP), true)
				.setValue(ManifoldBlock.CONNECTIONS.get(Direction.DOWN), true), false);
		scene.world()
			.setBlock(lever, Blocks.LEVER.defaultBlockState()
				.setValue(LeverBlock.FACE, AttachFace.WALL)
				.setValue(LeverBlock.FACING, Direction.NORTH), false);

		scene.idle(10);
		scene.world()
			.showSection(line, Direction.DOWN);
		scene.world()
			.setKineticSpeed(line, 96);
		scene.idle(10);
		scene.world()
			.showSection(intakes, Direction.SOUTH);
		scene.world()
			.showSection(util.select()
				.fromTo(2, 3, 3, 2, 4, 3)
				.add(util.select()
					.position(3, 3, 3)), Direction.DOWN);
		scene.idle(15);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("A Rotor Housing has no camshaft to cut its fuel. An Exhaust Brake, a butterfly valve piped into its exhaust, stops and brakes it.")
			.pointAt(util.vector()
				.centerOf(valve))
			.placeNearTarget();
		scene.idle(130);

		scene.world()
			.showSection(util.select()
				.position(lever), Direction.SOUTH);
		scene.idle(15);
		scene.world()
			.modifyBlock(lever, state -> state.setValue(LeverBlock.POWERED, true), false);
		scene.effects()
			.indicateRedstone(lever);
		scene.world()
			.setKineticSpeed(line, 16);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Any redstone signal cuts the fuel of the rotors on that exhaust. The higher the signal, the further the valve shuts and the harder they brake.")
			.pointAt(util.vector()
				.centerOf(lever))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.text("While something else turns the crank, the braked rotors are a stress on that network, never more than it has to spare. Pistons on the same exhaust are left alone: theirs is the Compression Brake.")
			.pointAt(util.vector()
				.centerOf(util.grid()
					.at(1, 2, 3)))
			.placeNearTarget();
		scene.idle(150);
		scene.markAsFinished();
	}
}
