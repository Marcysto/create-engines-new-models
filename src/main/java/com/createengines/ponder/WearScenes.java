package com.createengines.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.Direction;

/** The opt-in wear mode: what wears, what a gasket and a Service Kit do, and what a failure leaves. Text over a running engine. */
public final class WearScenes {

	private WearScenes() {
	}

	public static void wearAndTear(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("wear_and_tear", "Wear and Tear");
		scene.configureBasePlate(0, 0, 7);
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
				.position(2, 3, 2));
		Selection pipe = util.select()
			.position(2, 3, 4);
		Selection outlet = util.select()
			.position(2, 3, 5);

		SceneHelpers.setThrow(scene, util.select()
			.position(2, 1, 3), 0);
		SceneHelpers.setLobe(scene, util.select()
			.position(2, 4, 3), SceneHelpers.LOBE_FOR_UPRIGHT_CYLINDER);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.showSection(pipe, Direction.NORTH);
		scene.world()
			.showSection(outlet, Direction.NORTH);
		scene.world()
			.setKineticSpeed(crank, 64);
		scene.world()
			.setKineticSpeed(cam, 32);
		scene.idle(20);

		scene.overlay()
			.showText(90)
			.attachKeyFrame()
			.text("Wear and tear is a server option, off by default (wearMode in the config). Switched on, the parts that work hardest slowly wear out as an engine runs.")
			.pointAt(util.vector()
				.centerOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay()
			.showText(130)
			.text("Pistons, rods and head gaskets wear faster the faster the engine turns, the hotter it runs and the less oil it has, and gaskets faster under boost. Knock, boost lighting a spark engine's charge early, wears pistons faster still.")
			.pointAt(util.vector()
				.centerOf(2, 2, 3))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.text("Spark plugs wear with every spark, faster with a coil or soot, and a badly worn one misses. Turbochargers wear under boost and make less of it. A rotor's Apex Seals, fitted by right-clicking the housing, and batteries wear too.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Right-click a head with a gasket to fit it. A fitted gasket is worth a little power even with wear off: stock 1%%, cardboard 2.5%%, rubber 4%%, copper 6%%. A head with none runs as it always did.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("A worn part costs power and drags harder, and goggles show each part's wear. A Black Box or a Display Link gives one figure for the whole build. Parts keep their wear when taken out.")
			.pointAt(util.vector()
				.centerOf(2, 2, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showText(100)
			.colored(PonderPalette.BLUE)
			.text("A rod wears faster the harder the engine pulls: a light rod wears fast under load, a heavy one slowly. Wear or no wear, a light rod revs sooner and a heavy one runs smoother.")
			.pointAt(util.vector()
				.centerOf(2, 2, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A Service Kit sets light wear back to a tenth, on a part in the engine or one held in the other hand. A kit has 24 uses. Heavy wear needs a new part.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay()
			.showText(110)
			.colored(PonderPalette.GREEN)
			.text("A Deployer holding a kit services parts on a belt, in a basin or on a depot. Sneak with a kit on a head to take its gasket out. A Creative Service Kit mends anything, failures too, and never runs out.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(70)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("A badly worn gasket can blow: the cylinder under it stops, smoking, until a new gasket is fitted.")
			.pointAt(util.vector()
				.centerOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(80);

		scene.overlay()
			.showText(110)
			.colored(PonderPalette.RED)
			.text("A badly worn rod can be thrown: the piston and rod are lost and the head breaks. Replace the head, then clear the wreck with a Service Kit before new parts go in. A worn turbocharger can fail too.")
			.pointAt(util.vector()
				.centerOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Heat is the hardest thing on an engine. A very hot block wears pistons, rods and gaskets far faster and makes worn ones likelier to fail.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay()
			.showText(80)
			.colored(PonderPalette.RED)
			.text("Hotter still, a sound gasket can blow, an oiled piston can seize, and a head left there warps: its cylinder leaks power until the head is replaced.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Run a piston without oil for a few minutes and it seizes, a forged one far later: the cylinder locks and drags on the crank, and the piston is left badly worn. A Service Kit takes it out.")
			.pointAt(util.vector()
				.centerOf(2, 2, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(70)
			.colored(PonderPalette.GREEN)
			.text("Keep the oil in and the engine cool, and the goggles warn you before it comes to that.")
			.pointAt(util.vector()
				.centerOf(2, 2, 3))
			.placeNearTarget();
		scene.idle(80);

		// Last, so the lines before it keep their translations
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("On a diesel, a worn turbo can leak its oil into the intake. The engine burns it and runs away past its governor: starve it of air with a Throttle at its lowest idle stop, or break the intake.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(140);
		scene.markAsFinished();
	}
}
