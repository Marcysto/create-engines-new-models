package com.createengines.ponder;

import static com.createengines.ponder.SceneHelpers.*;

import com.createengines.content.plate.MakerPlateBlockEntity;
import com.createengines.registry.CEItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/** Ponder scenes for tools, upgrades and readouts. Text here is the English source; datagen writes it to the lang file. */
public final class ToolScenes {

	private ToolScenes() {
	}

	public static void timingTool(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("timing_tool", "Setting a Firing Order");
		scene.configureBasePlate(0, 0, 8);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 1, 3, 6, 1, 3);
		Selection engine = util.select()
			.fromTo(2, 2, 3, 5, 3, 3)
			.add(util.select()
				.fromTo(2, 3, 2, 5, 3, 2))
			.add(util.select()
				.fromTo(2, 3, 4, 5, 3, 4));
		Selection cam = util.select()
			.fromTo(1, 4, 3, 6, 4, 3);

		int[] throwSteps = {0, THROW_HALF_TURN, THROW_HALF_TURN, 0};
		for (int i = 0; i < 4; i++) {
			setThrow(scene, util.select()
				.position(2 + i, 1, 3), throwSteps[i]);
			setLobe(scene, util.select()
				.position(2 + i, 4, 3), lobeFor(throwSteps[i], Direction.UP, false));
		}
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.showSection(cam, Direction.DOWN);
		scene.world()
			.setKineticSpeed(crank, 32);
		scene.world()
			.setKineticSpeed(cam, 16);
		scene.idle(20);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Set by hand, every crank throw and every cam lobe is a value to work out. Built like this, the cylinders fire in pairs and the engine is lumpy.")
			.pointAt(util.vector()
				.topOf(3, 4, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(util.grid()
					.at(3, 1, 3), Direction.NORTH), Pointing.RIGHT, 50)
			.rightClick()
			.withItem(CEItems.TIMING_TOOL.asStack());
		scene.idle(15);
		setLobe(scene, util.select()
			.position(4, 4, 3), lobeFor(THROW_HALF_TURN, Direction.UP, true));
		setLobe(scene, util.select()
			.position(5, 4, 3), lobeFor(0, Direction.UP, true));
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Use a Timing Tool on any block of the engine. It works out the most even firing the layout allows and sets every throw and lobe to it, then tells you the firing order.")
			.pointAt(util.vector()
				.topOf(4, 4, 3))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Sneak-use it to change what it may set: any throw angle (smooth), quarter turns (cross-plane V8), half turns (flat-plane), or cams only, which leaves the crank as built. One more press sets it to tune.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.colored(PonderPalette.WHITE)
			.text("Some layouts can't fire evenly, such as a 90° V12, and a cam lobe shared by two cylinders can only time one of them. The tool says so, and gets as close as it can.")
			.pointAt(util.vector()
				.topOf(5, 4, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Set to tune, it times nothing. Used on a running engine, it sets every injector's Fuel Metering to a balanced mixture at the speed the engine is turning, so run it at its working speed and load first.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(100)
			.colored(PonderPalette.GREEN)
			.text("Heads whose fuel a MAF Sensor or a closed fuel rack already holds are left alone. Above the tuned speed the mixture drifts rich again.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void precisionParts(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("precision_parts", "Precision Parts");
		scene.configureBasePlate(0, 0, 5);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 1, 2, 3, 1, 2);
		Selection cams = util.select()
			.fromTo(1, 4, 2, 3, 4, 2);
		Selection cylinder = util.select()
			.position(2, 2, 2);
		Selection head = util.select()
			.position(2, 3, 2);
		Selection pipes = util.select()
			.position(2, 3, 1)
			.add(util.select()
				.position(2, 3, 3));

		setThrow(scene, util.select()
			.position(2, 1, 2), 0);
		setLobe(scene, util.select()
			.position(2, 4, 2), LOBE_FOR_UPRIGHT_CYLINDER);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(cams, Direction.DOWN);
		scene.idle(10);
		scene.world()
			.showSection(cylinder, Direction.DOWN);
		scene.idle(10);
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.text("A Precision Cylinder has a machined liner. It squeezes the charge harder and rubs less, so each stroke makes more work for the same fuel.")
			.pointAt(util.vector()
				.topOf(2, 2, 2))
			.placeNearTarget();
		scene.idle(120);

		scene.world()
			.showSection(head, Direction.DOWN);
		scene.world()
			.showSection(pipes, Direction.DOWN);
		scene.idle(10);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("A Precision Cylinder Head has four valves and a pent roof. It breathes about half as freely again, which matters most at speed, and lights the charge sooner.")
			.pointAt(util.vector()
				.topOf(2, 3, 2))
			.placeNearTarget();
		scene.world()
			.setKineticSpeed(crank, 64);
		scene.world()
			.setKineticSpeed(cams, 32);
		scene.idle(130);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Two parts are installed like their ordinary versions: a Forged Piston, which is lighter and drags less, and a Precision Injector, which atomises the fuel so it ignites sooner and burns faster.")
			.pointAt(util.vector()
				.topOf(2, 2, 2))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(120)
			.colored(PonderPalette.GREEN)
			.text("Each part helps on its own and they add up. A fully precision engine rates well over half as much again as a crude one, and a turbocharger multiplies that. They are made from Precision Mechanisms.")
			.pointAt(util.vector()
				.topOf(2, 3, 2))
			.placeNearTarget();
		scene.idle(130);
		scene.markAsFinished();
	}

	public static void bankBuilder(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("bank_builder", "Laying Out a Bank");
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 3, 3, 5, 3, 3);
		Selection up = util.select()
			.fromTo(2, 4, 3, 2, 5, 3)
			.add(util.select()
				.fromTo(4, 4, 3, 4, 5, 3));
		Selection down = util.select()
			.fromTo(2, 1, 3, 2, 2, 3)
			.add(util.select()
				.fromTo(4, 1, 3, 4, 2, 3));
		Selection north = util.select()
			.fromTo(2, 3, 1, 2, 3, 2)
			.add(util.select()
				.fromTo(4, 3, 1, 4, 3, 2));
		// The two upright banks of a vee, diagonal to the throws
		Selection vee = util.select()
			.fromTo(2, 4, 2, 2, 5, 2)
			.add(util.select()
				.fromTo(4, 4, 2, 4, 5, 2))
			.add(util.select()
				.fromTo(2, 4, 4, 2, 5, 4))
			.add(util.select()
				.fromTo(4, 4, 4, 4, 5, 4));
		BlockPos throwPos = util.grid()
			.at(2, 3, 3);

		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.idle(15);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("Every cylinder wants a block, a head, a piston, a rod and an injector. The Bank Builder places a whole bank in one click.")
			.pointAt(util.vector()
				.topOf(throwPos))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(throwPos, Direction.UP), Pointing.DOWN, 50)
			.rightClick()
			.withItem(new ItemStack(CEItems.BANK_BUILDER.get()));
		scene.idle(15);
		scene.world()
			.showSection(up, Direction.DOWN);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Use it on a throw: the cylinder and head go on the face you click, on every throw of the crankshaft. It takes blocks, pistons, rods and injectors from your pockets, and spark plugs too if you carry any: a diesel needs none.")
			.pointAt(util.vector()
				.topOf(2, 5, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Sneak-use steps through its layouts, inline, vee, flat, W and X, and each time round swaps between standard and precision parts. Set to precision, it also upgrades the standard parts already on the throws.")
			.pointAt(util.vector()
				.topOf(throwPos))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(80)
			.colored(PonderPalette.BLUE)
			.text("Flat builds the opposite face as well, for a boxer.")
			.pointAt(util.vector()
				.blockSurface(throwPos, Direction.DOWN))
			.placeNearTarget();
		scene.idle(20);
		scene.world()
			.showSection(down, Direction.UP);
		scene.idle(70);

		scene.world()
			.hideSection(up, Direction.UP);
		scene.world()
			.hideSection(down, Direction.DOWN);
		scene.idle(20);
		scene.overlay()
			.showText(70)
			.colored(PonderPalette.GREEN)
			.text("Vee builds two upright banks diagonal to the throw, one to each side, for a 90 degree V.")
			.pointAt(util.vector()
				.topOf(throwPos))
			.placeNearTarget();
		scene.idle(20);
		scene.world()
			.showSection(vee, Direction.DOWN);
		scene.idle(60);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Carry a Camshaft and Cam Lobes and it lays the cam line too: beside each cylinder block, or in a vee's valley, where one lobe times both. Gear it to half the crank's speed, add pipes and fuel, and let the Timing Tool set the firing order.")
			.pointAt(util.vector()
				.topOf(throwPos))
			.placeNearTarget();
		scene.idle(140);
		scene.world()
			.hideSection(vee, Direction.UP);
		scene.idle(20);
		scene.world()
			.showSection(up, Direction.DOWN);
		scene.world()
			.showSection(down, Direction.UP);
		scene.world()
			.showSection(north, Direction.SOUTH);
		scene.idle(15);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.WHITE)
			.text("W builds three banks, the face you click and both beside it, as here, with a cam line in each valley. X builds all four. Not every W fires evenly: eight throws of three cannot, nine with a bank left off three can, and so can six throws of an X.")
			.pointAt(util.vector()
				.blockSurface(throwPos, Direction.NORTH))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("With a recorded Blueprint in the other hand it builds that whole engine instead, crankshaft first, from the parts you carry. An outline shows where it will go: see Recording an Engine.")
			.pointAt(util.vector()
				.blockSurface(throwPos, Direction.NORTH))
			.placeNearTarget();
		scene.idle(130);
		scene.markAsFinished();
	}

	public static void dyno(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("dyno", "The Dynamometer");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 2, 3, 3, 2, 3);
		Selection engine = util.select()
			.fromTo(2, 3, 3, 2, 4, 3);
		Selection dyno = util.select()
			.position(3, 1, 3);
		BlockPos dynoPos = util.grid()
			.at(3, 1, 3);

		setThrow(scene, util.select()
			.position(2, 2, 3), 0);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.setKineticSpeed(crank, 48);
		scene.idle(20);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("How much can this engine carry, and at what speed? The Dynamometer answers.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(dyno, Direction.UP);
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Set it against any crankshaft block, cylinder or head. Goggles on it draw the engine's torque and power at each speed, with the peaks and the powerband.")
			.pointAt(util.vector()
				.blockSurface(dynoPos, Direction.NORTH))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(110)
			.colored(PonderPalette.BLUE)
			.text("It shows what the engine is rated for, in SU and horsepower: after its fuel, mixture, boost and how roughly it runs.")
			.pointAt(util.vector()
				.blockSurface(dynoPos, Direction.UP))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Change a part and it measures again. Goggles then set the new run against the last one: its peak power, peak torque and powerband, each up or down.")
			.pointAt(util.vector()
				.blockSurface(dynoPos, Direction.UP))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(100)
			.colored(PonderPalette.GREEN)
			.text("It gives a redstone signal that rises as the engine's speed climbs to the speed of its peak power: a shift light for a transmission.")
			.pointAt(util.vector()
				.blockSurface(dynoPos, Direction.EAST))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void makerPlate(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("maker_plate", "The Maker's Plate");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 2, 3, 3, 2, 3);
		Selection engine = util.select()
			.fromTo(2, 3, 3, 2, 4, 3);
		Selection plate = util.select()
			.position(3, 2, 4);
		BlockPos platePos = util.grid()
			.at(3, 2, 4);

		setThrow(scene, util.select()
			.position(2, 2, 3), 0);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.setKineticSpeed(crank, 48);
		scene.idle(20);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("Every engine builder puts a name on their work. The Maker's Plate is that nameplate.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(plate, Direction.NORTH);
		scene.world()
			.modifyBlockEntity(platePos, MakerPlateBlockEntity.class, be -> be.setNameAndBuilder("Old Faithful", "You"));
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Screw it to any solid part of the engine. Rename it on an anvil first and the name is engraved on the plate, with the name of whoever placed it.")
			.pointAt(util.vector()
				.blockSurface(platePos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(platePos, Direction.SOUTH), Pointing.RIGHT, 40)
			.rightClick();
		scene.idle(50);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Use it with an empty hand once the engine's curve has been measured, as a Dynamometer does, and it stamps the engine's peak power and peak torque. Goggles read them back.")
			.pointAt(util.vector()
				.blockSurface(platePos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(100)
			.colored(PonderPalette.GREEN)
			.text("It is for looks and bragging: it changes nothing about how the engine runs.")
			.pointAt(util.vector()
				.blockSurface(platePos, Direction.UP))
			.placeNearTarget();
		scene.idle(110);

		// Appended after the last line, so the numbered lines translations already have keep their meaning
		scene.overlay()
			.showControls(util.vector()
				.blockSurface(platePos, Direction.SOUTH), Pointing.RIGHT, 40)
			.rightClick()
			.withItem(new ItemStack(net.minecraft.world.item.Items.CYAN_DYE));
		scene.idle(20);
		scene.world()
			.modifyBlockEntity(platePos, MakerPlateBlockEntity.class, be -> be.finish(com.createengines.content.CasingPaint.CYAN,
				com.createengines.content.CasingPaint.NONE, false));
		scene.idle(30);
		scene.overlay()
			.showControls(util.vector()
				.blockSurface(platePos, Direction.SOUTH), Pointing.RIGHT, 40)
			.rightClick()
			.whileSneaking()
			.withItem(new ItemStack(net.minecraft.world.item.Items.BLACK_DYE));
		scene.idle(20);
		scene.world()
			.modifyBlockEntity(platePos, MakerPlateBlockEntity.class, be -> be.finish(com.createengines.content.CasingPaint.CYAN,
				com.createengines.content.CasingPaint.BLACK, true));
		scene.idle(20);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("A dye colours its face, or its rim when sneaking or when you click the rim itself, and a bucket of water washes it back to brass. A glow ink sac makes the text glow; an ink sac puts it out.")
			.pointAt(util.vector()
				.blockSurface(platePos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(140);

		scene.world()
			.modifyBlockEntity(platePos, MakerPlateBlockEntity.class,
				be -> be.stamp(new com.createengines.engine.sim.PlateFigures(200, 96, 30000, 192)));
		scene.idle(20);
		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("A stamped plate carries a class, from D up through C, B, A, S1 and S2 to X, and a rating from 100 to 999, worked out from its peak power and peak torque.")
			.pointAt(util.vector()
				.blockSurface(platePos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(150);
		scene.overlay()
			.showText(130)
			.colored(PonderPalette.RED)
			.text("Change the engine after stamping it and the figures fade: the stamp is out of date until it is stamped again. Wear never counts.")
			.pointAt(util.vector()
				.blockSurface(platePos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(140);

		// A second plate beside the first joins it into one wider plate (the Ponder world runs no block ticks, so the joins are set here)
		BlockPos besidePos = util.grid()
			.at(2, 2, 4);
		scene.world()
			.setBlock(besidePos, com.createengines.registry.CEBlocks.MAKER_PLATE.getDefaultState()
				.setValue(com.createengines.content.plate.MakerPlateBlock.FACING, Direction.SOUTH)
				.setValue(com.createengines.content.WallSheetJoins.JOIN_RIGHT, true), false);
		scene.world()
			.modifyBlock(platePos, s -> s.setValue(com.createengines.content.WallSheetJoins.JOIN_LEFT, true), false);
		scene.world()
			.modifyBlockEntity(besidePos, MakerPlateBlockEntity.class, be -> be.finish(com.createengines.content.CasingPaint.CYAN,
				com.createengines.content.CasingPaint.BLACK, true));
		scene.world()
			.showSection(util.select()
				.position(besidePos), Direction.NORTH);
		scene.idle(20);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Plates side by side join into one bigger plate, as framed blueprints do, up to 8 by 8 when they make a full rectangle. The name and figures stretch across it, and a dye on any part finishes all of it.")
			.pointAt(util.vector()
				.blockSurface(besidePos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(140);
		scene.markAsFinished();
	}

	public static void blackBox(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("black_box", "The Black Box");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 2, 3, 3, 2, 3);
		Selection engine = util.select()
			.fromTo(2, 3, 3, 2, 4, 3);
		Selection box = util.select()
			.position(3, 1, 3);
		BlockPos boxPos = util.grid()
			.at(3, 1, 3);

		setThrow(scene, util.select()
			.position(2, 2, 3), 0);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.setKineticSpeed(crank, 48);
		scene.idle(20);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("An engine that stalls rarely says why, and by the time you look it is cold. The Black Box remembers.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(box, Direction.UP);
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Set it against any block of a built engine: a crankshaft, a cylinder or a head. Once a second it notes the engine's speed, its load and how warm it is, and keeps the last ten minutes.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.NORTH))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(110)
			.colored(PonderPalette.BLUE)
			.text("Goggles on it read the tape back as rows of bars, oldest first, with a mark for each state the engine was in: stalled, cranking, coasting, running or overloaded.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.UP))
			.placeNearTarget();
		scene.idle(120);

		scene.world()
			.setKineticSpeed(crank, 0);
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.colored(PonderPalette.RED)
			.text("Every time the engine changes state it logs the change, and says what the figures point to: no fuel reaching it, a load more than it could pull, or no oil.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.EAST))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(110)
			.colored(PonderPalette.RED)
			.text("With the wear mode on it logs a part that fails, such as a warped head or a dead turbocharger, and shows how fast the whole build is wearing: see Wear and Tear.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.EAST))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(90)
			.colored(PonderPalette.GREEN)
			.text("The tape is kept in the block, so it is still there after the world is saved and loaded.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay()
			.showText(130)
			.colored(PonderPalette.BLUE)
			.text("Turn the Replay dial, the value panel on its side, to step back along the tape. Goggles then show what the engine was doing at that moment and what it blamed, and the moment holds still while the tape runs on.")
			.pointAt(util.vector()
				.blockSurface(boxPos, Direction.WEST))
			.placeNearTarget();
		scene.idle(140);
		scene.markAsFinished();
	}

	public static void engineReadouts(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("engine_readouts", "Reading an Engine from Afar");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 2, 3, 3, 2, 3);
		Selection engine = util.select()
			.fromTo(2, 3, 3, 2, 4, 3);
		Selection sump = util.select()
			.position(3, 1, 3);
		BlockPos crankPos = util.grid()
			.at(3, 2, 3);
		BlockPos sumpPos = util.grid()
			.at(3, 1, 3);

		setThrow(scene, util.select()
			.position(2, 2, 3), 0);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.setKineticSpeed(crank, 48);
		scene.idle(20);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("Goggles show an engine's figures, but only from beside it. A Display Link can carry them anywhere.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(crankPos, Direction.SOUTH), Pointing.RIGHT, 50)
			.rightClick()
			.withItem(new ItemStack(AllBlocks.DISPLAY_LINK.get()));
		scene.idle(15);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Set a Display Link against any crankshaft block of an engine, and give it a display board or nixie tubes. Engine Status lists what the engine is doing, its speed, load, temperature and oil, a line each.")
			.pointAt(util.vector()
				.blockSurface(crankPos, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Engine Speed gives the RPM for a nixie tube, and Engine Horsepower its power. Engine Load, Oil Condition, Smoothness and Wear each give a percentage or a progress bar.")
			.pointAt(util.vector()
				.blockSurface(crankPos, Direction.UP))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.colored(PonderPalette.BLUE)
			.text("Load is how much of its rating the network asks of it. Temperature gives degrees, in the unit set on the link, or a bar that is full when the block is warm. Engine Boost and Engine Rated Torque are there too, and Engine Fault names what is wrong.")
			.pointAt(util.vector()
				.blockSurface(crankPos, Direction.UP))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(100)
			.colored(PonderPalette.BLUE)
			.text("Against a battery, Battery Charge shows its bank's charge, and against a Transmission, Transmission Gear shows the gear it is in.")
			.pointAt(util.vector()
				.blockSurface(crankPos, Direction.UP))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(sump, Direction.UP);
		scene.idle(15);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Against an oil sump, Oil Sump Levels lists what is in each of its four tanks. A comparator on the sump reads one of them too, to switch a pump or sound an alarm when the oil runs low.")
			.pointAt(util.vector()
				.blockSurface(sumpPos, Direction.NORTH))
			.placeNearTarget();
		scene.idle(140);
		scene.markAsFinished();
	}
}
