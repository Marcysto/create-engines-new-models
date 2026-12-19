package com.createengines.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** The Differential, the Torque-Sensing one and the Summing Differential (2.8). Text here is the English source; datagen writes it to the lang file. */
public final class DifferentialScenes {

	private DifferentialScenes() {
	}

	public static void differential(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("differential", "Splitting Drive with a Differential");
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection input = util.select()
			.fromTo(3, 1, 0, 3, 1, 1);
		Selection box = util.select()
			.position(3, 1, 2);
		Selection west = util.select()
			.fromTo(0, 1, 2, 2, 1, 2);
		Selection east = util.select()
			.fromTo(4, 1, 2, 6, 1, 2);
		Selection lever = util.select()
			.position(3, 2, 2);
		BlockPos boxPos = util.grid()
			.at(3, 1, 2);

		scene.world()
			.showSection(input, Direction.DOWN);
		scene.world()
			.setKineticSpeed(input, 32);
		scene.idle(10);
		scene.world()
			.showSection(box, Direction.DOWN);
		scene.world()
			.showSection(west, Direction.EAST);
		scene.world()
			.showSection(east, Direction.WEST);
		scene.world()
			.setKineticSpeed(box, 32);
		scene.world()
			.setKineticSpeed(west, 32);
		scene.world()
			.setKineticSpeed(east, 32);
		scene.idle(15);
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.text("A Differential is a gearbox with no straight output. Drive goes in at its single shaft and comes out of the two faces either side, both turning the same way.")
			.pointAt(util.vector()
				.topOf(boxPos))
			.placeNearTarget();
		scene.idle(120);

		scene.world()
			.setKineticSpeed(west, 62);
		scene.world()
			.setKineticSpeed(east, 2);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Open, both sides get the same torque. A side that loses its load spins up, to twice the input at most, and the loaded side creeps. This is what lets a car's wheels turn at different speeds in a bend.")
			.pointAt(util.vector()
				.topOf(1, 1, 2))
			.placeNearTarget();
		scene.idle(140);

		scene.world()
			.showSection(lever, Direction.DOWN);
		scene.idle(10);
		scene.world()
			.setKineticSpeed(west, 32);
		scene.world()
			.setKineticSpeed(east, 32);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Redstone locks it. A signal of any strength on any free face, from a lever, torch or repeater, makes both sides turn at the input speed whatever their loads. Take it away and it opens again.")
			.pointAt(util.vector()
				.topOf(3, 2, 2))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Redstone is an all-or-nothing lock. For a partway grip, the value panel sets a lock from 0 to 100 percent, blending open towards locked. This is a limited-slip differential: the sides still differ, but by less.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.NORTH))
			.placeNearTarget();
		scene.idle(140);

		BlockPos comparatorPos = util.grid()
			.at(3, 1, 3);
		Selection reading = util.select()
			.position(comparatorPos);

		scene.world()
			.setBlock(comparatorPos, Blocks.COMPARATOR.defaultBlockState()
				.setValue(ComparatorBlock.FACING, Direction.NORTH), false);
		scene.world()
			.showSection(reading, Direction.NORTH);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A comparator beside it reads how far the sides would differ if it were open: 0 when they turn together, 1 for the slightest slip, 15 for a gap of a whole input speed. Locking does not change the reading.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(150);

		// The loop needs the block over the box's side for its wire, so the comparator steps back and reads through stone.
		buildLockLoop(scene, util);
		scene.idle(10);
		scene.world()
			.setKineticSpeed(west, 32);
		scene.world()
			.setKineticSpeed(east, 32);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Wire that comparator back into the differential and it locks itself the moment a side slips, and holds while the slip would last: an automatic locking differential.")
			.pointAt(util.vector()
				.topOf(boxPos))
			.placeNearTarget();
		scene.idle(150);

		scene.overlay()
			.showText(100)
			.text("To lock only for a big slip, run the wire through a subtractor, which takes a set amount off the reading, or a repeater. Small slips then pass without the lock.")
			.pointAt(util.vector()
				.topOf(boxPos))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showText(90)
			.text("To read one side on its own, put a Speedometer on that output shaft and a comparator on the gauge. Either reading can feed a clock, a display or a Link.")
			.pointAt(util.vector()
				.topOf(5, 1, 2))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(100)
			.text("Driven through a side it passes nothing, and outputs geared back round to each other keep it locked.")
			.pointAt(util.vector()
				.topOf(5, 1, 2))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay()
			.showText(120)
			.text("With Create Aeronautics' Offroad wheels on the outputs, a brake with a redstone signal above it loads its side, more for a stronger signal. Brake the left wheels and that side slows while the right speeds up: steering.")
			.pointAt(util.vector()
				.topOf(5, 1, 2))
			.placeNearTarget();
		scene.idle(130);
		scene.markAsFinished();
	}

	/** Comparator, repeater, then wire round and up over supports to the top of the box, so no part hangs in the air. */
	private static void buildLockLoop(CreateSceneBuilder scene, SceneBuildingUtil util) {
		BlockState stone = Blocks.SMOOTH_STONE.defaultBlockState();
		scene.world()
			.setBlock(util.grid()
				.at(3, 1, 3), stone, false);
		for (int x = 4; x <= 5; x++)
			scene.world()
				.setBlock(util.grid()
					.at(x, 1, 3), stone, false);
		scene.world()
			.setBlock(util.grid()
				.at(3, 1, 4), Blocks.COMPARATOR.defaultBlockState()
					.setValue(ComparatorBlock.FACING, Direction.NORTH)
					.setValue(ComparatorBlock.POWERED, true), false);
		scene.world()
			.setBlock(util.grid()
				.at(3, 1, 5), Blocks.REPEATER.defaultBlockState()
					.setValue(RepeaterBlock.FACING, Direction.NORTH)
					.setValue(RepeaterBlock.POWERED, true), false);

		wire(scene, util.grid()
			.at(3, 1, 6), 15, Direction.NORTH, Direction.EAST);
		wire(scene, util.grid()
			.at(4, 1, 6), 14, Direction.WEST, Direction.EAST);
		wire(scene, util.grid()
			.at(5, 1, 6), 13, Direction.WEST, Direction.NORTH);
		wire(scene, util.grid()
			.at(5, 1, 5), 12, Direction.SOUTH, Direction.NORTH);
		BlockPos climb = util.grid()
			.at(5, 1, 4);
		wire(scene, climb, 11, Direction.SOUTH, Direction.NORTH);
		scene.world()
			.modifyBlock(climb, state -> state.setValue(RedStoneWireBlock.NORTH, RedstoneSide.UP), false);
		wire(scene, util.grid()
			.at(5, 2, 3), 10, Direction.SOUTH, Direction.WEST);
		wire(scene, util.grid()
			.at(4, 2, 3), 9, Direction.EAST, Direction.WEST);
		wire(scene, util.grid()
			.at(3, 2, 3), 8, Direction.EAST, Direction.NORTH);
		wire(scene, util.grid()
			.at(3, 2, 2), 7, Direction.SOUTH, Direction.NORTH);

		scene.world()
			.showSection(util.select()
				.fromTo(3, 1, 4, 5, 1, 6)
				.add(util.select()
					.fromTo(4, 1, 3, 5, 1, 3))
				.add(util.select()
					.fromTo(3, 2, 3, 5, 2, 3))
				.add(util.select()
					.position(3, 2, 2)), Direction.DOWN);
	}

	private static void wire(CreateSceneBuilder scene, BlockPos pos, int power, Direction first, Direction second) {
		BlockState state = Blocks.REDSTONE_WIRE.defaultBlockState()
			.setValue(RedStoneWireBlock.POWER, power)
			.setValue(RedStoneWireBlock.PROPERTY_BY_DIRECTION.get(first), RedstoneSide.SIDE)
			.setValue(RedStoneWireBlock.PROPERTY_BY_DIRECTION.get(second), RedstoneSide.SIDE);
		scene.world()
			.setBlock(pos, state, false);
	}

	public static void summing(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("summing_differential", "Two Engines on One Load");
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection left = util.select()
			.fromTo(1, 1, 2, 2, 1, 2);
		Selection right = util.select()
			.fromTo(4, 1, 2, 5, 1, 2);
		Selection box = util.select()
			.position(3, 1, 2);
		Selection output = util.select()
			.fromTo(3, 1, 3, 3, 1, 4);
		BlockPos boxPos = util.grid()
			.at(3, 1, 2);

		scene.world()
			.showSection(left, Direction.EAST);
		scene.world()
			.showSection(right, Direction.WEST);
		scene.idle(10);
		scene.world()
			.showSection(box, Direction.DOWN);
		scene.world()
			.showSection(output, Direction.NORTH);
		scene.world()
			.setKineticSpeed(left, 48);
		scene.world()
			.setKineticSpeed(right, 16);
		scene.world()
			.setKineticSpeed(box, 32);
		scene.world()
			.setKineticSpeed(output, 32);
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("A Summing Differential puts two engines onto one load without making them one engine. Put the end of a crankshaft against each side face. Its single shaft is the output.")
			.pointAt(util.vector()
				.topOf(boxPos))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("The output turns at the mean of the two engines' speeds, and each engine carries half the output's torque. Each keeps its own simulation, throttle and governor, so a diesel and a spark engine, or a big engine and a small helper, can share a load.")
			.pointAt(util.vector()
				.topOf(3, 1, 4))
			.placeNearTarget();
		scene.idle(140);

		scene.world()
			.setKineticSpeed(right, 0);
		scene.world()
			.setKineticSpeed(box, 24);
		scene.world()
			.setKineticSpeed(output, 24);
		scene.overlay()
			.showText(110)
			.colored(PonderPalette.RED)
			.text("It offers twice what the weaker engine can carry, so a weak engine caps it. With one engine stopped the output turns at half the other's speed.")
			.pointAt(util.vector()
				.topOf(5, 1, 2))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("The Summing Differential has no redstone of its own: it gives no signal and takes none. Redstone works on the engines it joins instead. A Variable Governor on each takes redstone as a hand throttle.")
			.pointAt(util.vector()
				.topOf(1, 1, 2))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(90)
			// New lines go after this one: the lang keys are numbered, so inserting above would shift the translations
			.text("Its side faces carry no shaft, so the engines stay in networks of their own.")
			.pointAt(util.vector()
				.topOf(boxPos))
			.placeNearTarget();
		scene.idle(100);

		scene.world()
			.setKineticSpeed(right, 48);
		scene.world()
			.setKineticSpeed(box, 48);
		scene.world()
			.setKineticSpeed(output, 48);
		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Two value panels sit on the faces with no shaft. The upper one is the torque dial: it gives engine A, on the west or north side, 30 to 70 percent of the output's torque and the other engine the rest. Set 70 for a big engine with a small helper.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.UP))
			.placeNearTarget();
		scene.idle(150);

		scene.world()
			.setKineticSpeed(right, 16);
		scene.overlay()
			.showText(150)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("The lower one is the overrun clutch, off by default. It drops an engine below 60 percent of the other's speed, until back above 75, and runs on the other alone. Without it, a stopped engine offers nothing and a loaded output stalls.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.UP))
			.placeNearTarget();
		scene.idle(160);

		scene.overlay()
			.showText(110)
			.text("Goggles show each engine's speed, its share and whether it is dropped. A Display Link can read either engine's share.")
			.pointAt(util.vector()
				.topOf(boxPos))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	public static void torsen(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("torsen_differential", "Torque-Sensing Differentials");
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection input = util.select()
			.fromTo(3, 1, 0, 3, 1, 1);
		Selection box = util.select()
			.position(3, 1, 2);
		Selection west = util.select()
			.fromTo(0, 1, 2, 2, 1, 2);
		Selection east = util.select()
			.fromTo(4, 1, 2, 6, 1, 2);
		Selection lever = util.select()
			.position(3, 2, 2);
		BlockPos boxPos = util.grid()
			.at(3, 1, 2);

		scene.world()
			.showSection(input, Direction.DOWN);
		scene.world()
			.setKineticSpeed(input, 32);
		scene.idle(10);
		scene.world()
			.showSection(box, Direction.DOWN);
		scene.world()
			.showSection(west, Direction.EAST);
		scene.world()
			.showSection(east, Direction.WEST);
		scene.world()
			.setKineticSpeed(box, 32);
		scene.world()
			.setKineticSpeed(west, 32);
		scene.world()
			.setKineticSpeed(east, 32);
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("A Torque-Sensing Differential is a Differential that decides its own grip. It reads the load on each side, and no dial or redstone tells it how much to lock.")
			.pointAt(util.vector()
				.topOf(boxPos))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("While the heavier side's load is within the bias ratio of the lighter side's, both sides turn together, locked. The wheels share the drive and neither can spin away with it.")
			.pointAt(util.vector()
				.topOf(1, 1, 2))
			.placeNearTarget();
		scene.idle(130);

		scene.world()
			.setKineticSpeed(west, 48);
		scene.world()
			.setKineticSpeed(east, 16);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Past the ratio the grip falls away smoothly, never in a step. A side that loses some of its load speeds up a little, and the other slows by as much. A side with no load at all is let go fully, as in an open Differential.")
			.pointAt(util.vector()
				.topOf(5, 1, 2))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("The value panel sets the bias ratio, from 1.5 to 1 up to 5 to 1. A higher ratio holds the sides locked through a bigger difference in load.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.NORTH))
			.placeNearTarget();
		scene.idle(130);

		scene.world()
			.setKineticSpeed(west, 62);
		scene.world()
			.setKineticSpeed(east, 2);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("It cannot help a wheel hanging in the air. That wheel carries almost no load, which is past any ratio, so it spins up and the wheel on the ground gets almost nothing. It helps a wheel that loses some grip, not one lifted off the ground.")
			.pointAt(util.vector()
				.topOf(1, 1, 2))
			.placeNearTarget();
		scene.idle(140);

		scene.world()
			.showSection(lever, Direction.DOWN);
		scene.idle(10);
		scene.world()
			.setKineticSpeed(west, 32);
		scene.world()
			.setKineticSpeed(east, 32);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("That is the job of the redstone lock. A signal of any strength on a free face locks it, as on the Differential, whatever the loads.")
			.pointAt(util.vector()
				.topOf(3, 2, 2))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(110)
			.colored(PonderPalette.GREEN)
			.text("A comparator beside it reads how far the sides would differ if it were free, as on the Differential, so it can drive a lock of your own. Goggles show the ratio and the grip it is giving.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}
}
