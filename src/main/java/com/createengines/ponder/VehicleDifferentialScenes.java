package com.createengines.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The Center Differential (2.9). Text here is the English source; datagen writes it to the lang file. */
public final class VehicleDifferentialScenes {

	private VehicleDifferentialScenes() {
	}

	public static void center(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("center_differential", "All-Wheel Drive with a Center Differential");
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);
		BlockPos at = util.grid()
			.at(3, 1, 2);
		Selection input = util.select()
			.fromTo(3, 1, 0, 3, 1, 1);
		Selection box = util.select()
			.position(3, 1, 2);
		Selection rear = util.select()
			.fromTo(3, 1, 3, 3, 1, 4);
		Selection front = util.select()
			.fromTo(4, 1, 2, 6, 1, 2);
		scene.world()
			.showSection(input, Direction.DOWN);
		scene.world()
			.setKineticSpeed(input, 32);
		scene.idle(10);
		scene.world()
			.showSection(box, Direction.DOWN);
		scene.world()
			.showSection(rear, Direction.NORTH);
		scene.world()
			.showSection(front, Direction.WEST);
		scene.world()
			.setKineticSpeed(box.add(rear)
				.add(front), 32);
		scene.idle(15);
		say(scene, 130, PonderPalette.WHITE,
			"A Center Differential is the transfer case of an all-wheel drive. The rear output runs straight through it and the front output leaves one side. A wrench on a side moves the front output across.",
			util, at);
		scene.world()
			.setKineticSpeed(front, 38);
		scene.world()
			.setKineticSpeed(rear, 26);
		say(scene, 130, PonderPalette.GREEN,
			"The dial is the torque split: 30 to 70 percent to the front. The output given more turns faster on equal loads.",
			util, util.grid()
				.at(5, 1, 2));
		scene.world()
			.setKineticSpeed(front, 34);
		scene.world()
			.setKineticSpeed(rear, 30);
		say(scene, 130, PonderPalette.BLUE,
			"A viscous coupling locks it, harder the faster front and rear differ: it lets them differ a little in a corner and holds on when one end loses grip. A redstone signal locks it fully.",
			util, at);
		scene.markAsFinished();
	}

	private static void say(CreateSceneBuilder scene, int ticks, PonderPalette colour, String text, SceneBuildingUtil util,
							BlockPos at) {
		scene.overlay()
			.showText(ticks)
			.attachKeyFrame()
			.colored(colour)
			.text(text)
			.pointAt(util.vector()
				.topOf(at))
			.placeNearTarget();
		scene.idle(ticks + 10);
	}
}
