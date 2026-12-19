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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Ponder scenes for air, fuel, spark and the fuels. Text here is the English source; datagen writes it to the lang file. */
public final class AirFuelScenes {

	private AirFuelScenes() {
	}

	public static void airflow(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("airflow", "Intake and Exhaust");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 1, 3, 4, 1, 3);
		Selection cylinders = util.select()
			.fromTo(2, 2, 3, 3, 3, 3)
			.add(util.select()
				.fromTo(1, 4, 3, 4, 4, 3));
		Selection intake = util.select()
			.fromTo(1, 3, 2, 3, 3, 2);
		Selection exhaust = util.select()
			.fromTo(2, 3, 4, 3, 4, 4);
		BlockPos airIntake = util.grid()
			.at(1, 3, 2);

		setThrow(scene, util.select()
			.position(3, 1, 3), THROW_HALF_TURN);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(cylinders, Direction.DOWN);
		scene.idle(20);
		scene.overlay()
			.showText(70)
			.attachKeyFrame()
			.text("Every cylinder head needs an intake and an exhaust on its free faces.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(80);

		scene.world()
			.showSection(intake, Direction.SOUTH);
		scene.idle(15);
		scene.overlay()
			.showText(90)
			.attachKeyFrame()
			.text("Intake Manifolds are pipes. They connect to the heads, pipes and openings beside them, and run from the heads to an Air Intake.")
			.pointAt(util.vector()
				.blockSurface(util.grid()
					.at(2, 3, 2), Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		scene.world()
			.showSection(exhaust, Direction.NORTH);
		scene.idle(15);
		scene.overlay()
			.showText(70)
			.text("Exhaust Manifolds do the same for an Exhaust Outlet. Pipes can bend and join, like a real exhaust.")
			.pointAt(util.vector()
				.topOf(3, 4, 4))
			.placeNearTarget();
		scene.idle(80);

		scene.overlay()
			.showText(150)
			.text("One opening for every four heads gives nearly all the air they can breathe, on the intake and the exhaust alike: a V8 needs only two of each. Openings touching each other count for half.")
			.pointAt(util.vector()
				.topOf(3, 4, 4))
			.placeNearTarget();
		scene.idle(160);
		scene.overlay()
			.showText(90)
			.text("A Wrench cuts or restores the pipe connection on the side you click, so two runs can lie side by side without joining.")
			.pointAt(util.vector()
				.blockSurface(util.grid()
					.at(2, 3, 4), Direction.UP))
			.placeNearTarget();
		scene.idle(100);

		scene.world()
			.setKineticSpeed(crank, 48);
		scene.world()
			.setKineticSpeed(util.select()
				.fromTo(1, 4, 3, 4, 4, 3), 24);
		scene.world()
			.setBlock(airIntake.west(), Blocks.STONE.defaultBlockState(), false);
		scene.overlay()
			.showOutline(PonderPalette.RED, airIntake, util.select()
				.position(airIntake.west()), 80);
		scene.overlay()
			.showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Openings need a clear mouth. Covering the air intake starves every cylinder on it; an engine that cannot exhaust chokes on its own burned gas.")
			.pointAt(util.vector()
				.blockSurface(airIntake, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
		scene.world()
			.setBlock(airIntake.west(), Blocks.AIR.defaultBlockState(), false);
		scene.idle(10);

		scene.overlay()
			.showText(90)
			.text("Smoke from the outlet follows each firing. Black smoke means more fuel than air: the engine is running rich. Turn down the Fuel Metering on its cylinder heads.")
			.pointAt(util.vector()
				.topOf(3, 4, 4))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	public static void spark(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("spark", "Spark Plugs, Batteries and the Alternator");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 1, 3, 3, 1, 3);
		Selection alternator = util.select()
			.position(0, 1, 3);
		Selection battery = util.select()
			.position(1, 2, 3);
		Selection engine = util.select()
			.fromTo(2, 2, 3, 2, 3, 3)
			.add(util.select()
				.fromTo(2, 3, 2, 2, 3, 4))
			.add(util.select()
				.fromTo(1, 4, 3, 3, 4, 3));
		BlockPos head = util.grid()
			.at(2, 3, 3);

		setThrow(scene, util.select()
			.position(2, 1, 3), 0);
		setLobe(scene, util.select()
			.position(2, 4, 3), LOBE_FOR_UPRIGHT_CYLINDER);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.idle(20);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("A Spark Plug in a Cylinder Head lights the fuel with a spark instead of by compression. Gasoline, kerosene, ethanol and methanol need one; diesel and plant oil light without.")
			.pointAt(util.vector()
				.topOf(head))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(battery, Direction.DOWN);
		scene.idle(15);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("Plugs fire from a Battery touching the crankshaft or a cylinder head. Each spark uses a little charge, and a flat bank gives no spark.")
			.pointAt(util.vector()
				.topOf(1, 2, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(alternator, Direction.EAST);
		scene.idle(15);
		scene.world()
			.setKineticSpeed(crank.add(alternator), 48);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("A battery makes no charge itself. An Alternator charges the batteries touching it, and those of the engine it touches, while its shaft turns, for a little stress.")
			.pointAt(util.vector()
				.topOf(0, 1, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showText(110)
			.text("Its value panel holds it to 25, 50, 75 or 100%% of its output, for less stress. Goggles say how fast it charges and what share of the engine's rating it takes; fit several and each reads its own share.")
			.pointAt(util.vector()
				.blockSurface(util.grid()
					.at(0, 1, 3), Direction.UP))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(100)
			.text("On the crank's own shaft line, or a shaft geared to it one to one, cranking charges the battery and the running engine keeps it topped up.")
			.pointAt(util.vector()
				.topOf(1, 2, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Cold costs charge: a cold engine makes each spark cost more, and a cold battery gives only part of what it holds. Batteries: Three Sizes covers banks, reserves and keeping them warm.")
			.pointAt(util.vector()
				.topOf(1, 2, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.text("A Starter cranking a spark engine draws on the batteries too. With rotation on its input it turns at full speed; with none, the batteries alone turn it, and a flat bank leaves it stopped.")
			.pointAt(util.vector()
				.topOf(1, 2, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("A spark only lights a mixture that is neither too lean nor too rich, so tune each head's Fuel Metering: see Tuning the Fuel Mixture.")
			.pointAt(util.vector()
				.blockSurface(head, Direction.EAST))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(100)
			.text("Running rich cakes a plug with soot, and it misses until it burns clean. An Ignition Coil on the plug burns through soot: see Spending Charge.")
			.pointAt(util.vector()
				.blockSurface(head, Direction.EAST))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void mafSensor(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("maf_sensor", "Matching Fuel to Air with a MAF Sensor");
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
		Selection lamp = util.select()
			.position(3, 3, 2);
		BlockPos sensor = util.grid()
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
			.showText(110)
			.colored(PonderPalette.RED)
			.text("An injector delivers the shot it was set to, however much air the cylinder breathed. Breathing falls as the engine speeds up, so a shot that suits slow running is rich at speed.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.world()
			.showSection(body, Direction.SOUTH);
		scene.idle(15);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("A MAF Sensor is a length of intake pipe that weighs the air each cylinder behind it breathes.")
			.pointAt(util.vector()
				.topOf(sensor))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Every injector on its network is given the fuel that air can burn: trimmed back as the engine speeds up and the air thins, topped up as it slows.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay()
			.showText(120)
			.colored(PonderPalette.GREEN)
			.text("Fuel Metering no longer matters, and the injector can give at most twice its usual shot.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(sensor, Direction.WEST), Pointing.RIGHT, 40)
			.rightClick();
		scene.idle(10);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Its Mixture Target, set with the value panel, is how lean or rich it holds the shot: 80%% to 125%% of balanced.")
			.pointAt(util.vector()
				.blockSurface(sensor, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(lamp, Direction.DOWN);
		scene.idle(15);
		scene.world()
			.modifyBlock(util.grid()
				.at(3, 3, 2), state -> state.setValue(BlockStateProperties.LIT, true), false);
		scene.effects()
			.indicateRedstone(util.grid()
				.at(3, 3, 2));
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.text("Engineer's Goggles on it show the air charge of a breath and how much fuel is being cut or added.")
			.pointAt(util.vector()
				.topOf(3, 3, 2))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	public static void throttle(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("throttle", "Throttling an Engine");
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
		Selection pedal = util.select()
			.fromTo(3, 2, 2, 3, 3, 2);
		BlockPos throttle = util.grid()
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
			.setKineticSpeed(crank, 64);
		scene.world()
			.setKineticSpeed(cam, 32);
		scene.idle(20);

		scene.world()
			.showSection(body, Direction.SOUTH);
		scene.idle(15);
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.text("A Throttle Body is a length of intake pipe with a valve in it. Close it and every cylinder behind it draws less air.")
			.pointAt(util.vector()
				.topOf(throttle))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.text("It replaces a piece of the intake line between the Air Intake and the cylinders, and air runs through it like any manifold piece. Only the cylinders behind it feel the valve.")
			.pointAt(util.vector()
				.topOf(throttle))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(throttle, Direction.WEST), Pointing.RIGHT, 40)
			.rightClick();
		scene.idle(10);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Its Idle Stop, set with the value panel, is how far open the valve rests with no signal: 5%% to 100%% in steps of 5%%, and 20%% to begin with. Set it higher for an engine that should idle strongly; set it low for one that should barely tick over.")
			.pointAt(util.vector()
				.blockSurface(throttle, Direction.WEST))
			.placeNearTarget();
		scene.world()
			.setKineticSpeed(crank, 24);
		scene.world()
			.setKineticSpeed(cam, 12);
		scene.idle(140);

		scene.world()
			.showSection(pedal, Direction.DOWN);
		scene.idle(15);
		scene.world()
			.toggleRedstonePower(pedal);
		scene.effects()
			.indicateRedstone(util.grid()
				.at(3, 3, 2));
		scene.world()
			.setKineticSpeed(crank, 96);
		scene.world()
			.setKineticSpeed(cam, 48);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Redstone opens it, evenly from the idle stop at no signal to wide open at full strength. A lever, button or pressure plate fits on any face of it, and works like a gas pedal.")
			.pointAt(util.vector()
				.topOf(3, 3, 2))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(130)
			.text("The opening rises in a straight line with signal strength. With a 20%% idle stop, strength 0 is 20%%, strength 8 is about 63%% and strength 15 is 100%%. Engineer's Goggles on the valve read its opening right now.")
			.pointAt(util.vector()
				.topOf(throttle))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.colored(PonderPalette.BLUE)
			.text("A second value panel, the Wide-Open Bore, sets how far full signal opens it: 100%% is the plain intake, and up to 150%% is a bigger bore that lets a fast engine breathe more than the intake alone gives. It does nothing with no signal.")
			.pointAt(util.vector()
				.topOf(3, 3, 2))
			.placeNearTarget();
		scene.idle(130);

		scene.world()
			.toggleRedstonePower(pedal);
		scene.world()
			.setKineticSpeed(crank, 24);
		scene.world()
			.setKineticSpeed(cam, 12);
		scene.overlay()
			.showText(90)
			.text("Less air means less power: a throttled engine runs slower and has less torque to spare. Nearly shut, the piston spends more dragging air through the valve than it earns.")
			.pointAt(util.vector()
				.topOf(2, 2, 3))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay()
			.showText(130)
			.text("Air gain flattens as the valve opens, so the first stretch of travel matters most and the last adds little.")
			.pointAt(util.vector()
				.topOf(2, 2, 3))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Its linkage trims every injector's fuel along with the air, so closing it does not flood the engine. Fuel Metering is still tuned for the speed the engine runs at.")
			.pointAt(util.vector()
				.blockSurface(util.grid()
					.at(2, 3, 3), Direction.EAST))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(120)
			.text("Throttle bodies in one intake line act together: the most closed one governs every cylinder behind it. A bore past 100%% only helps when every body in the line is set that wide.")
			.pointAt(util.vector()
				.topOf(throttle))
			.placeNearTarget();
		scene.idle(130);
		scene.markAsFinished();
	}

	public static void mixture(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("mixture", "Tuning the Fuel Mixture");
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
		BlockPos head = util.grid()
			.at(2, 3, 3);

		setThrow(scene, util.select()
			.position(2, 1, 3), 0);
		setLobe(scene, util.select()
			.position(2, 4, 3), LOBE_FOR_UPRIGHT_CYLINDER);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.setKineticSpeed(crank, 48);
		scene.world()
			.setKineticSpeed(cam, 24);
		scene.idle(20);

		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("A Fuel Injector delivers the same shot however much air the cylinder drew in. Fuel Metering sets that shot as a share of the usual one.")
			.pointAt(util.vector()
				.topOf(head))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showControls(util.vector()
				.blockSurface(head, Direction.EAST), Pointing.RIGHT, 40)
			.rightClick();
		scene.idle(10);
		scene.overlay()
			.showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Set it on the cylinder head's value panel. Each head has its own, and so does a Rotor Housing.")
			.pointAt(util.vector()
				.blockSurface(head, Direction.EAST))
			.placeNearTarget();
		scene.idle(100);

		scene.world()
			.setKineticSpeed(crank, 128);
		scene.world()
			.setKineticSpeed(cam, 64);
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("A cylinder breathes less air the faster it turns, so a setting that is right at one speed is rich above it: fuel wasted, black smoke, less power.")
			.pointAt(util.vector()
				.topOf(2, 3, 4))
			.placeNearTarget();
		scene.idle(120);

		scene.world()
			.setKineticSpeed(crank, 16);
		scene.world()
			.setKineticSpeed(cam, 8);
		scene.overlay()
			.showText(100)
			.colored(PonderPalette.RED)
			.text("Too little fuel is just as bad. A lean cylinder is weak, and a spark engine cannot light a mixture that is too thin or too rich.")
			.pointAt(util.vector()
				.topOf(head))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.setKineticSpeed(crank, 48);
		scene.world()
			.setKineticSpeed(cam, 24);
		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Goggles on a cylinder read its air-fuel mixture. Balanced is the target; 2× rich means twice the fuel the air can burn, and 2× lean means half.")
			.pointAt(util.vector()
				.blockSurface(head, Direction.EAST))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Scale Fuel Metering by the reading: at 2× rich halve it, at 2× lean double it. Do it with the engine at the speed and load it will really work at, then check again.")
			.pointAt(util.vector()
				.blockSurface(head, Direction.EAST))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.colored(PonderPalette.BLUE)
			.text("Goggles suggest the figure when the mixture is off. A Timing Tool set to tune does every injector at once, for the speed the engine is turning: see Setting a Firing Order.")
			.pointAt(util.vector()
				.blockSurface(head, Direction.EAST))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(120)
			.colored(PonderPalette.GREEN)
			.text("Anything that changes the air changes the mixture. A turbocharger packs in more air, so raise the metering to match. A Throttle Body cuts the air and trims the shot with it.")
			.pointAt(util.vector()
				.topOf(2, 3, 4))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(100)
			.text("A MAF Sensor in the intake does this tuning by itself, at every speed: see Matching Fuel to Air with a MAF Sensor.")
			.pointAt(util.vector()
				.topOf(2, 3, 4))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void fuels(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("fuels", "Making Fuel in a Basin");
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection pressed = util.select()
			.fromTo(1, 1, 3, 2, 4, 3);
		Selection heated = util.select()
			.fromTo(3, 1, 3, 4, 4, 3);
		Selection superheated = util.select()
			.fromTo(5, 1, 3, 5, 4, 3);
		Selection drive = util.select()
			.fromTo(1, 4, 3, 5, 4, 3);

		scene.world()
			.showSection(pressed, Direction.DOWN);
		scene.world()
			.setKineticSpeed(drive, 32);
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("A Basin makes every fuel; a Refining Column makes the same ones faster and from less feed. Pressed, six seeds make 100 mB of Plant Oil, and two saplings or sunflowers, four cocoa beans or six dried kelp 50 mB.")
			.pointAt(util.vector()
				.topOf(1, 2, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(100)
			.text("Four sugar cane or beetroot, or three potatoes, pressed with 250 mB of water make 250 mB of Sugar Mash, the feed for Ethanol.")
			.pointAt(util.vector()
				.topOf(1, 2, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.world()
			.showSection(heated, Direction.DOWN);
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Heated, over a Blaze Burner or an Exhaust Heat Exchanger, a Basin cooks Plant Oil with coal into Diesel. Diesel then cracks with blaze powder into Gasoline, or with glowstone dust into Kerosene.")
			.pointAt(util.vector()
				.topOf(3, 2, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(120)
			.colored(PonderPalette.GREEN)
			.text("Sugar Mash with a sugar and an apple or any mushroom ferments into 35 mB of Ethanol. Plant Oil with a little Ethanol or Methanol and bone meal makes more Diesel than the oil it took, with Glycerin on the side.")
			.pointAt(util.vector()
				.topOf(3, 2, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.world()
			.showSection(superheated, Direction.DOWN);
		scene.idle(15);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Superheated, as over a big engine's Exhaust Heat Exchanger, the same mash needs no sugar and gives 70 mB. Leave the sugar out: with it, the basin runs the heated recipe instead.")
			.pointAt(util.vector()
				.topOf(5, 2, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(90)
			.colored(PonderPalette.RED)
			.text("Superheated too, logs and water make Methanol: 10 mB to the log, the crude way. See Making Methanol the Long Way.")
			.pointAt(util.vector()
				.topOf(5, 2, 3))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Nothing is wasted. Glycerin with water makes Engine Coolant, and with Plant Oil a better Engine Oil. Used Oil from an oil exchange, heated on its own, cokes into charcoal for the next Diesel.")
			.pointAt(util.vector()
				.topOf(3, 2, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(120)
			.colored(PonderPalette.GREEN)
			.text("Or cook it back into oil: 400 mB of Used Oil with charcoal and a clay ball makes 250 mB of Engine Oil, and superheated with charcoal alone 400 mB. Again, leave the clay out over superheat.")
			.pointAt(util.vector()
				.topOf(5, 2, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(90)
			.colored(PonderPalette.BLUE)
			.text("What each fuel is good for, and which need a spark plug, is on Choosing a Fuel.")
			.pointAt(util.vector()
				.topOf(3, 2, 3))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}
}
