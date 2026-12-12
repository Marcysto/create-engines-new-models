package com.createengines.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The Centre Differential (2.9). Text here is the English source; datagen writes it to the lang file. */
public final class VehicleDifferentialScenes {

	private VehicleDifferentialScenes() {
	}

	private record Rig(CreateSceneBuilder scene, Selection box, Selection west, Selection east, BlockPos boxPos) {

		void speeds(float westSpeed, float eastSpeed) {
			scene.world()
				.setKineticSpeed(west, westSpeed);
			scene.world()
				.setKineticSpeed(east, eastSpeed);
		}
	}

	/** The differential's layout: drive in from the north, a flywheel on each output, a lever over the box. */
	private static Rig rig(SceneBuilder builder, SceneBuildingUtil util, String id, String title) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title(id, title);
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);
		Selection input = util.select()
			.fromTo(3, 1, 0, 3, 1, 1);
		Rig rig = new Rig(scene, util.select()
			.position(3, 1, 2),
			util.select()
				.fromTo(0, 1, 2, 2, 1, 2),
			util.select()
				.fromTo(4, 1, 2, 6, 1, 2),
			util.grid()
				.at(3, 1, 2));
		scene.world()
			.showSection(input, Direction.DOWN);
		scene.world()
			.setKineticSpeed(input, 32);
		scene.idle(10);
		scene.world()
			.showSection(rig.box(), Direction.DOWN);
		scene.world()
			.showSection(rig.west(), Direction.EAST);
		scene.world()
			.showSection(rig.east(), Direction.WEST);
		scene.world()
			.setKineticSpeed(rig.box(), 32);
		rig.speeds(32, 32);
		scene.idle(15);
		return rig;
	}

	private static void say(Rig rig, int ticks, PonderPalette colour, String text, SceneBuildingUtil util, BlockPos at) {
		rig.scene()
			.overlay()
			.showText(ticks)
			.attachKeyFrame()
			.colored(colour)
			.text(text)
			.pointAt(util.vector()
				.topOf(at))
			.placeNearTarget();
		rig.scene()
			.idle(ticks + 10);
	}

	public static void centre(SceneBuilder builder, SceneBuildingUtil util) {
		Rig rig = rig(builder, util, "centre_differential", "All-Wheel Drive with a Centre Differential");
		say(rig, 120, PonderPalette.WHITE,
			"A Centre Differential sits between the two axles of an all-wheel drive. Its outputs go to a front and a rear Differential, and each of those to its own two wheels.",
			util, rig.boxPos());
		rig.speeds(38, 26);
		say(rig, 130, PonderPalette.GREEN,
			"The lower dial is the torque split: 30 to 70 percent to the west or north output. The side given more turns faster on equal loads. At 50 it is an ordinary Differential.",
			util, util.grid()
				.at(1, 1, 2));
		rig.speeds(32, 32);
		say(rig, 110, PonderPalette.BLUE,
			"The upper dial locks it, from 0 open to 100 locked, and a redstone signal on a free face locks it fully. A comparator reads how far the sides would differ.",
			util, rig.boxPos());
		rig.scene()
			.markAsFinished();
	}
}
