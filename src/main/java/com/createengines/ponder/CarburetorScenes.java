package com.createengines.ponder;

import static com.createengines.ponder.SceneHelpers.*;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The Carburetor's Ponder page. */
public final class CarburetorScenes {

	private CarburetorScenes() {}

	public static void carburetor(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("carburetor", "Mixing Fuel with a Carburetor");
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
				.position(2, 3, 4));
		Selection airIntake = util.select()
			.position(2, 3, 1);
		Selection body = util.select()
			.position(2, 3, 2);
		BlockPos carburetor = util.grid()
			.at(2, 3, 2);

		setThrow(scene, util.select()
			.position(2, 1, 3), 0);
		setLobe(scene, util.select()
			.position(2, 4, 3), LOBE_FOR_UPRIGHT_CYLINDER);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.showSection(airIntake, Direction.SOUTH);
		scene.world()
			.setKineticSpeed(crank, 96);
		scene.world()
			.setKineticSpeed(cam, 48);
		scene.idle(20);

		scene.overlay()
			.showText(100)
			.colored(PonderPalette.RED)
			.text("This head has no Fuel Injector, so on its own it gets no fuel.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(body, Direction.SOUTH);
		scene.idle(15);
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.text("A Carburetor is a length of intake pipe that mixes the fuel itself. Every cylinder on its intake gets its shot from the air it drew in, when an injector would have given it.")
			.pointAt(util.vector()
				.topOf(carburetor))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("It always mixes a little rich, 115%% of balanced, and has no setting. A MAF Sensor or injector on the same intake does nothing.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(carburetor, Direction.WEST), Pointing.RIGHT, 40)
			.rightClick();
		scene.idle(10);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Engineer's Goggles on it show the air charge of a breath and how far each shot was moved.")
			.pointAt(util.vector()
				.blockSurface(carburetor, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}
}
