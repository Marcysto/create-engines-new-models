package com.createengines.ponder;

import com.createengines.registry.CEItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;

/** Choosing a piston or a rotor by its compression, and the rings that go on a piston. */
public final class PistonScenes {

	private PistonScenes() {
	}

	/** Shot on the precision engine's schematic: one cylinder, open enough to see into. */
	public static void compressionAndRings(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("compression", "Choosing a Piston");
		scene.configureBasePlate(0, 0, 5);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);
		scene.idle(5);
		scene.world()
			.showSection(util.select()
				.fromTo(1, 1, 2, 3, 1, 2)
				.add(util.select()
					.position(2, 2, 2)), Direction.DOWN);
		scene.idle(15);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.text("The Engine Piston is the plain one. A Forged Piston, made with a Precision Mechanism, is lighter and drags less, and in the wear mode it lasts far longer. The next two pistons are made from it.")
			.pointAt(util.vector()
				.centerOf(2, 2, 2))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showControls(util.vector()
				.topOf(2, 2, 2), Pointing.DOWN, 90)
			.rightClick()
			.withItem(CEItems.HIGH_COMPRESSION_PISTON.asStack());
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("A High-Compression Piston squeezes the charge harder: harder to crank and weaker at low speed, but much stronger once the engine is turning fast. Under heavy boost give it ethanol or methanol.")
			.pointAt(util.vector()
				.centerOf(2, 2, 2))
			.placeNearTarget();
		scene.idle(135);

		scene.overlay()
			.showControls(util.vector()
				.topOf(2, 2, 2), Pointing.DOWN, 90)
			.rightClick()
			.withItem(CEItems.LOW_COMPRESSION_PISTON.asStack());
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("A Low-Compression Piston does the opposite: less power with no boost, and room for far more boost on gasoline. A diesel with no plug lights as easily as it did on a Forged Piston.")
			.pointAt(util.vector()
				.centerOf(2, 2, 2))
			.placeNearTarget();
		scene.idle(135);

		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("Both keep the Forged Piston's light weight: deploy an iron sheet onto one for high compression, or cut one with a Mechanical Saw for low. Rotors are made the same two ways.")
			.pointAt(util.vector()
				.centerOf(2, 2, 2))
			.placeNearTarget();
		scene.idle(115);

		scene.overlay()
			.showText(120)
			.colored(PonderPalette.BLUE)
			.text("A Rotor Housing takes High- and Low-Compression Rotors, a Lightweight Rotor that picks up speed sooner, or a Precision Rotor that is lighter with less drag. Each sends more heat to a turbo or Heat Exchanger.")
			.pointAt(util.vector()
				.centerOf(2, 2, 2))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showControls(util.vector()
				.topOf(2, 2, 2), Pointing.DOWN, 90)
			.rightClick()
			.withItem(CEItems.PISTON_RING.asStack());
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Right-click a fitted piston with up to three Piston Rings. Each seals the charge a little better for a little more power. They never wear. With the rod out, sneak with an empty hand to take them off.")
			.pointAt(util.vector()
				.centerOf(2, 2, 2))
			.placeNearTarget();
		scene.idle(135);
		scene.markAsFinished();
	}
}
