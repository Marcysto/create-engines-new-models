package com.createengines.ponder;

import static com.createengines.ponder.SceneHelpers.*;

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
}
