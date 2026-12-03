package com.createengines.ponder;

import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.createengines.registry.CENitrousBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Ponder scenes for nitrous oxide: the Nitrous Vaporiser in an intake run, and how the liquid is made. */
public final class NitrousScenes {

	private NitrousScenes() {
	}

	/** Shot on the intake and exhaust schematic, like the Air Filter's: a vaporiser where the filter goes, fed from a tank by a pump. */
	public static void vaporiser(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("nitrous_vaporiser", "Nitrous Vaporiser");
		scene.configureBasePlate(0, 0, 6);
		BlockPos vaporiser = util.grid()
			.at(1, 3, 2);
		BlockPos mouth = vaporiser.west();
		BlockPos pump = vaporiser.north();
		BlockPos tank = pump.north();
		BlockPos signal = vaporiser.above();
		scene.world()
			.setBlock(vaporiser, CENitrousBlocks.NITROUS_VAPORISER.getDefaultState()
				.setValue(NitrousVaporiserBlock.AXIS, Axis.X), false);
		scene.world()
			.setBlock(mouth, CEBlocks.AIR_INTAKE.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.WEST), false);
		scene.world()
			.setBlock(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState()
				.setValue(PumpBlock.FACING, Direction.SOUTH), false);
		scene.world()
			.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState(), false);
		scene.world()
			.modifyBlockEntity(tank, FluidTankBlockEntity.class, be -> be.getTankInventory()
				.fill(new FluidStack(CEFluids.NITROUS_OXIDE.get()
					.getSource(), 4000), FluidAction.EXECUTE));
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);
		scene.idle(5);
		scene.world()
			.showSection(util.select()
				.fromTo(1, 1, 3, 4, 1, 3)
				.add(util.select()
					.fromTo(2, 2, 3, 3, 3, 3))
				.add(util.select()
					.fromTo(0, 3, 2, 3, 3, 2)), Direction.DOWN);
		scene.idle(20);

		scene.overlay()
			.showOutline(PonderPalette.GREEN, vaporiser, util.select()
				.position(vaporiser), 120);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("A Nitrous Vaporiser sits in an intake run like an Intercooler: the air goes through its two ends. Liquid Nitrous Oxide goes in on a side face, from a pipe, a pump or a tank. Do not pour it from a bucket onto the ground: it boils off.")
			.pointAt(util.vector()
				.topOf(vaporiser))
			.placeNearTarget();
		scene.idle(130);

		scene.world()
			.showSection(util.select()
				.position(tank)
				.add(util.select()
					.position(pump)), Direction.SOUTH);
		scene.idle(10);
		scene.world()
			.setKineticSpeed(util.select()
				.position(pump), 32);
		scene.world()
			.modifyBlockEntity(vaporiser, NitrousVaporiserBlockEntity.class, be -> be.tank()
				.fill(new FluidStack(CEFluids.NITROUS_OXIDE.get()
					.getSource(), NitrousVaporiserBlockEntity.CAPACITY), FluidAction.EXECUTE));
		scene.idle(30);

		scene.world()
			.setBlock(signal, Blocks.REDSTONE_BLOCK.defaultBlockState(), true);
		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A redstone signal switches it on. While it is on and holds liquid, every cylinder on that intake draws a denser, colder charge: about 30%% more power on the dynamometer.")
			.pointAt(util.vector()
				.topOf(signal))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("It uses 2 mB of liquid for each firing of those cylinders: a V8 at 128 RPM uses about 17 mB a second, so a full vaporiser lasts about a minute. With no signal or no liquid the air goes through untouched.")
			.pointAt(util.vector()
				.blockSurface(vaporiser, Direction.NORTH))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.text("The charge is squeezed like boost, so a high compression engine may pre-ignite sooner, and one short of fuel gains little. For where the liquid comes from, see Making Nitrous Oxide.")
			.pointAt(util.vector()
				.topOf(vaporiser))
			.placeNearTarget();
		scene.idle(140);
		scene.markAsFinished();
	}

	/** Shot on the refinery schematic: the column that makes the liquid, with a Compression Condenser turning against it. */
	public static void chain(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("nitrous_chain", "Making Nitrous Oxide");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.8f);
		scene.setSceneOffsetY(-1f);
		BlockPos condenser = util.grid()
			.at(4, 5, 2);
		BlockPos motor = util.grid()
			.at(4, 5, 3);
		scene.world()
			.setBlock(condenser, CENitrousBlocks.COMPRESSION_CONDENSER.getDefaultState()
				.setValue(RotatedPillarKineticBlock.AXIS, Axis.Z), false);
		scene.world()
			.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(CreativeMotorBlock.FACING, Direction.NORTH), false);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);
		Selection column = util.select()
			.fromTo(2, 1, 2, 3, 5, 3);
		scene.world()
			.showSection(column, Direction.DOWN);
		scene.idle(20);

		scene.overlay()
			.showControls(util.vector()
				.topOf(2, 5, 2), Pointing.DOWN, 40)
			.withItem(new ItemStack(CEItems.SOOT.get()));
		scene.idle(15);
		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.text("Liquid Nitrous Oxide is made from nitre. In a basin, 2 soot, a bone meal and a rotten flesh make 2 Compost Cakes. Wash a cake in a fan for 2 nitre, and a quarter of a chance of a third.")
			.pointAt(util.vector()
				.topOf(2, 5, 2))
			.placeNearTarget();
		scene.idle(150);

		scene.overlay()
			.showControls(util.vector()
				.topOf(3, 2, 3), Pointing.DOWN, 40)
			.withItem(new ItemStack(CEItems.NITRE.get()));
		scene.idle(15);
		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.text("4 nitre and a bucket of water, mixed in a basin, make a bucket of Nitre Solution. Pump it into a Reboiler over a heated base: no catalyst, and half the usual speed.")
			.pointAt(util.vector()
				.topOf(3, 2, 3))
			.placeNearTarget();
		scene.idle(150);

		Selection compressor = util.select()
			.position(condenser)
			.add(util.select()
				.position(motor));
		scene.world()
			.showSection(compressor, Direction.WEST);
		scene.idle(15);
		scene.world()
			.setKineticSpeed(compressor, 64);
		scene.overlay()
			.showOutline(PonderPalette.GREEN, condenser, util.select()
				.position(condenser), 130);
		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("This route compresses the gas the solution gives off. Set a Compression Condenser against any block of the column and turn its shaft at 8 RPM or more. It puts 4 SU per RPM on the shaft only while it works.")
			.pointAt(util.vector()
				.topOf(condenser))
			.placeNearTarget();
		scene.idle(150);

		scene.overlay()
			.showText(130)
			.text("A bucket of solution makes a quarter bucket of liquid, so a bucket of liquid costs 16 nitre. Never pour it out in the open: it boils off at once, bucket and all. Keep it in tanks and pipes.")
			.pointAt(util.vector()
				.blockSurface(new BlockPos(2, 3, 2), Direction.WEST))
			.placeNearTarget();
		scene.idle(140);
		scene.overlay()
			.showText(100)
			.text("With nothing turning the condenser the column holds back and keeps its solution. For what the liquid does, see Nitrous Vaporiser.")
			.pointAt(util.vector()
				.blockSurface(new BlockPos(2, 3, 2), Direction.WEST))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}
}
