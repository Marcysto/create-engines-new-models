package com.createengines.ponder;

import static com.createengines.ponder.SceneHelpers.FLASH_TICKS;
import static com.createengines.ponder.SceneHelpers.TIMING_DEGREES_PER_TICK;
import static com.createengines.ponder.SceneHelpers.TIMING_SPEED;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.crankshaft.CrankThrowBlock;
import com.createengines.engine.CrankGeometry;
import com.createengines.registry.CEItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.Vec3;

/** The Split Pin: a 90° V-twin that cannot fire evenly on one pin, and the second pin that lets it. */
public final class SplitPinScenes {

	private SplitPinScenes() {
	}

	/** The upright bank's cylinder and head, then the bank bored north. */
	private static final int UPRIGHT = 0;
	private static final int NORTH = 1;

	/**
	 * The split angle, in value steps, that brings the two rods' top dead centres together: the pins sit half of it either side
	 * of the throw angle, the rod whose bank is ahead on the one ahead, so it is the gap between the banks, the short way
	 * round. Worked out from the crank's geometry, as the Timing Tool works it out, so the pins drawn and the flashes agree.
	 */
	static int evenSplitSteps() {
		double split = CrankGeometry.topDeadCentreAngle(Axis.X, 0, Direction.NORTH)
			- CrankGeometry.topDeadCentreAngle(Axis.X, 0, Direction.UP);
		split = (split % 360 + 360) % 360;
		if (split > 180)
			split = 360 - split;
		return (int) Math.round(split / CrankshaftBlockEntity.SPLIT_ANGLE_STEP) % (360 / CrankshaftBlockEntity.SPLIT_ANGLE_STEP);
	}

	public static void splitPin(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("split_pin", "Fitting a Split Pin");
		scene.configureBasePlate(0, 0, 5);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		BlockPos throwPos = util.grid()
			.at(2, 2, 3);
		BlockPos northCylinder = util.grid()
			.at(2, 2, 2);
		Selection crank = util.select()
			.fromTo(1, 2, 3, 3, 2, 3);
		Selection cams = util.select()
			.fromTo(1, 3, 2, 3, 3, 2);
		Selection engine = util.select()
			.fromTo(1, 1, 1, 3, 4, 4);

		// The north bank starts with its rod and no pin, as a player builds it
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.idle(20);
		scene.world()
			.setKineticSpeed(crank, TIMING_SPEED);
		scene.world()
			.setKineticSpeed(cams, TIMING_SPEED / 2);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Two cylinders on one Crank Throw, one bank upright and one bored north, make a 90° V-twin. Both rods ride the throw's one pin, so their pistons peak a quarter turn apart.")
			.pointAt(util.vector()
				.blockSurface(throwPos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(150)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("A four-stroke cylinder fires once every 720°, so these two can only fire 270° and 450° apart: a short gap, then a long one. No throw or lobe setting evens that out while they share a pin.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		playFirings(scene, util, PonderPalette.RED, new int[] {0, 270});
		scene.idle(10);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Right-click a Split Pin onto the Crank Throw. The throw now has two pins, one half-length each, and the two connecting rods ride one each, side by side along the shaft.")
			.pointAt(util.vector()
				.blockSurface(throwPos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(20);
		scene.overlay()
			.showControls(util.vector()
				.blockSurface(throwPos, Direction.SOUTH), Pointing.DOWN, 50)
			.rightClick()
			.withItem(CEItems.SPLIT_PIN.asStack());
		scene.idle(10);
		scene.world()
			.modifyBlock(throwPos, s -> s.setValue(CrankThrowBlock.SPLIT_PIN, true), false);
		scene.idle(120);

		// The split angle's value box sits below the throw angle's, on the throw's free side
		Vec3 splitBox = util.vector()
			.blockSurface(throwPos, Direction.SOUTH)
			.add(0, -5 / 16f, 0);
		scene.overlay()
			.showText(180)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("The throw now shows a second value box under its Throw Angle: the Split Pin Angle, in 5° steps. It sets how far apart the two pins are, half either side of the Throw Angle, so one rod's top dead centre moves back and the other's forward.")
			.pointAt(splitBox)
			.placeNearTarget();
		scene.idle(20);
		scene.overlay()
			.showScrollInput(splitBox, Direction.SOUTH, 60);
		scene.overlay()
			.showControls(splitBox, Pointing.DOWN, 60)
			.scroll();
		scene.idle(30);
		int steps = evenSplitSteps();
		scene.world()
			.modifyBlockEntityNBT(util.select()
				.position(throwPos), CrankshaftBlockEntity.class, nbt -> nbt.putInt("SplitAngle", steps));
		scene.idle(140);

		scene.overlay()
			.showText(150)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Set to a quarter turn here, both pistons peak together and the cams fire them a whole turn apart: one firing every 360°, as evenly as two cylinders can.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		playFirings(scene, util, PonderPalette.GREEN, new int[] {0, 360});
		scene.idle(10);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("The Timing Tool's Smooth style picks the split angles along with the throws and the cams. Its other styles leave them as built.")
			.pointAt(util.vector()
				.blockSurface(throwPos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(20);
		scene.overlay()
			.showControls(util.vector()
				.blockSurface(throwPos, Direction.SOUTH), Pointing.DOWN, 50)
			.rightClick()
			.withItem(CEItems.TIMING_TOOL.asStack());
		scene.idle(120);

		scene.overlay()
			.showText(140)
			.text("A V4 or V6 works the same way, with a pin on each throw that has a pair of cylinders. A throw with one cylinder, or two straight across from each other, gets nothing from it. Sneak with an empty hand to take a pin off.")
			.pointAt(util.vector()
				.blockSurface(northCylinder, Direction.WEST))
			.placeNearTarget();
		scene.idle(150);
		scene.markAsFinished();
	}

	/** Outlines one bank's cylinder and head as a power stroke. */
	private static void flash(CreateSceneBuilder scene, SceneBuildingUtil util, PonderPalette color, int bank) {
		Selection cylinder = bank == UPRIGHT ? util.select()
			.fromTo(2, 3, 3, 2, 4, 3)
			: util.select()
				.fromTo(2, 2, 1, 2, 2, 2);
		scene.overlay()
			.showOutline(color, "firing" + bank, cylinder, FLASH_TICKS);
	}

	/**
	 * Flashes the upright bank at {@code angles[0]} and the north bank at {@code angles[1]} of each 720° cycle, for two cycles,
	 * in real time for the page's crank speed. The flashes keep the spacing the page is about but are not locked to the pistons.
	 */
	private static void playFirings(CreateSceneBuilder scene, SceneBuildingUtil util, PonderPalette color, int[] angles) {
		int clock = 0;
		for (int cycle = 0; cycle < 2; cycle++)
			for (int bank = UPRIGHT; bank <= NORTH; bank++) {
				int target = cycle * 720 + angles[bank];
				int wait = Math.round((target - clock) / TIMING_DEGREES_PER_TICK);
				if (wait > 0)
					scene.idle(wait);
				clock = target;
				flash(scene, util, color, bank);
			}
		int rest = Math.round((2 * 720 - clock) / TIMING_DEGREES_PER_TICK);
		if (rest > 0)
			scene.idle(rest);
	}
}
