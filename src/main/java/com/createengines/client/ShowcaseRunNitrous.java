package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.pad;
import static com.createengines.client.ShowcaseRun.set;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import com.createengines.CreateEngines;
import com.createengines.client.ShowcaseRunStaging.Cued;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.vaporiser.NitrousVaporiserBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CENitrousBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The 2.7 trailer's nitrous pad (see {@link ShowcaseRun}): a gasoline V8 breathing through a Nitrous Vaporiser at the west end
 * of its intake, fed by a pump from a tall tank of liquid nitrous oxide (which frosts), and a small refining column making more
 * from nitre solution with a Compression Condenser turning against it (its sight windows glow). The row of tanks holding
 * each of the mod's fuels, oils and coolant ({@link #fluidRow}) stands on the crank throws' pad. The engine, the vaporiser's vapour and sound, the frost
 * and the column are the mod's own. What is staged: the stock in the tanks, the column's feed and the vaporiser are topped up
 * by the harness and the column's product is drawn off (see {@link #stock}), the vaporiser is switched on by a redstone block
 * a cue switches on a lever on a casing on top of it, and the V8 gets the mod's own crank inertia back for its shots ({@link ShowcaseRunStaging#light}).
 */
final class ShowcaseRunNitrous {

	static final int NITROUS_BAY = 21;
	private static final int THROWS = 4;
	/** The V8's idle stop, in steps of five percent: part throttle, so the extra charge shows as speed. */
	private static final int IDLE = 6;
	/** Where the column stands on the pad, east of the V8, and how many sections it has. */
	private static final int COLUMN_X = 14;
	private static final int SECTIONS = 2;
	/** The row of tanks along the north wall: one per fluid, a block apart so they do not join into one tank. */
	static final int TANK_ROW_Z = -6;
	private static final int TANK_HEIGHT = 2;
	private static final int TANK_FILL = 12000;

	private static BlockPos vaporiser;
	private static BlockPos nitrousTank;
	private static BlockPos reboiler;
	private static BlockPos condenser;

	private ShowcaseRunNitrous() {
	}

	static void build(ServerLevel level, ServerPlayer player) {
		ShowcaseRun.attempt("the nitrous V8", () -> engine(level, player, pad(NITROUS_BAY)));
		ShowcaseRun.attempt("the nitrous column", () -> column(level, pad(NITROUS_BAY)));
	}

	/**
	 * The V8 as the Bank Builder lays it, then the west end of its shared intake: the air intake beyond the throttle gives way
	 * to the vaporiser (along the row), with a new air intake past it. North of the vaporiser a pump, a pipe and a tank of
	 * liquid nitrous oxide as tall as the engine; a cogwheel and a motor turn the pump.
	 */
	private static void engine(ServerLevel level, ServerPlayer player, BlockPos at) {
		ShowcaseRunBuild.bank(level, player, at, BankBuilderItem.Layout.VEE, THROWS, ShowcaseRun.Kit.plain(ShowcaseRun.Fuel.GASOLINE));
		ShowcaseRunBuild.Bank first = ShowcaseRunBuild.banks(BankBuilderItem.Layout.VEE)
			.get(0);
		BlockPos intakeFirst = first.head(at.offset(2, CY, CZ))
			.relative(first.intake());
		// The Bank Builder's engine: throttle west of the row, its air intake west of that
		vaporiser = intakeFirst.west()
			.west();
		level.setBlock(vaporiser, CENitrousBlocks.NITROUS_VAPORISER.getDefaultState()
			.setValue(NitrousVaporiserBlock.AXIS, Axis.X), Block.UPDATE_ALL);
		level.setBlock(vaporiser.west(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
		fillVaporiser(level);
		// Its switch: a casing on top and a lever on the casing's west face (see vaporiser())
		level.setBlock(vaporiser.above(), AllBlocks.ANDESITE_CASING.getDefaultState(), Block.UPDATE_ALL);
		level.setBlock(vaporiser.above()
			.west(), Blocks.LEVER.defaultBlockState()
				.setValue(LeverBlock.FACE, AttachFace.WALL)
				.setValue(LeverBlock.FACING, Direction.WEST), Block.UPDATE_ALL);

		// Pump into its north face, a pipe, then the tank, standing on the floor and as tall as the vaporiser is high
		int height = vaporiser.getY() - at.getY();
		BlockPos pumpAt = vaporiser.north();
		ShowcaseRunWorks.pump(level, pumpAt, 0, 0, 0, Direction.SOUTH);
		ShowcaseRunWorks.drive(level, pumpAt, -1, 0, 0, Axis.Z, Direction.NORTH, 64);
		ShowcaseRunWorks.pipes(level, vaporiser, new int[] { 0, 0, -2 });
		ShowcaseRunWorks.tank(level, vaporiser, 0, 1 - height, -3, height);
		nitrousTank = vaporiser.offset(0, 1 - height, -3);
		ShowcaseRunWorks.stockTank(level, nitrousTank, nitrous(height * 6000));
		ShowcaseRunStaging.throttles(level, NITROUS_BAY, THROWS, false, IDLE);
		CreateEngines.LOGGER.info("Showcase nitrous V8: vaporiser at {}, tank at {}", vaporiser, nitrousTank);
	}

	/**
	 * A one-block refining column as the mod's GameTest builds it: a kindled Heat Exchanger, a Reboiler, two Column Sections and
	 * a Condenser, with a Compression Condenser beside the top turned by a motor. The Reboiler is fed nitre solution.
	 */
	private static void column(ServerLevel level, BlockPos at) {
		set(level, at, COLUMN_X, 0, CZ, CEBlocks.HEAT_EXCHANGER.getDefaultState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED));
		reboiler = at.offset(COLUMN_X, 1, CZ);
		level.setBlock(reboiler, CEBlocks.REBOILER.getDefaultState(), Block.UPDATE_ALL);
		for (int y = 2; y < 2 + SECTIONS; y++)
			set(level, at, COLUMN_X, y, CZ, CEBlocks.COLUMN_SECTION.getDefaultState());
		condenser = at.offset(COLUMN_X, 2 + SECTIONS, CZ);
		level.setBlock(condenser, CEBlocks.CONDENSER.getDefaultState(), Block.UPDATE_ALL);
		BlockPos compressor = condenser.east();
		level.setBlock(compressor, CENitrousBlocks.COMPRESSION_CONDENSER.getDefaultState()
			.setValue(RotatedPillarKineticBlock.AXIS, Axis.Z), Block.UPDATE_ALL);
		BlockPos motor = compressor.south();
		level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
		if (level.getBlockEntity(motor) instanceof CreativeMotorBlockEntity drive)
			drive.generatedSpeed.setValue(64);
		// A stand under the motor, so it does not hang in the air
		for (int y = 1; y < 2 + SECTIONS; y++)
			level.setBlock(motor.atY(at.getY() + y), AllBlocks.ANDESITE_CASING.getDefaultState(), Block.UPDATE_ALL);
	}

	/**
	 * Each of the mod's fuels, oils and coolant in a Create tank of its own, in a row along the north wall of the pad at
	 * {@code at}. Built on the crank throws' pad, whose one other shot looks south, away from that wall, so the row is in no
	 * other shot's background (on the Stop and Go pad it stood beside the governed four).
	 */
	static void fluidRow(ServerLevel level, BlockPos at) {
		List<Fluid> fluids = new ArrayList<>(List.of(CEFluids.GASOLINE.get()
			.getSource(),
			CEFluids.DIESEL.get()
				.getSource(),
			CEFluids.KEROSENE.get()
				.getSource(),
			CEFluids.METHANOL.get()
				.getSource(),
			CEFluids.ETHANOL.get()
				.getSource(),
			CEFluids.PLANT_OIL.get()
				.getSource(),
			CEFluids.ENGINE_OIL.get()
				.getSource(),
			CEFluids.USED_OIL.get()
				.getSource(),
			CEFluids.COOLANT.get()
				.getSource()));
		for (int i = 0; i < fluids.size(); i++) {
			int x = 2 * i;
			ShowcaseRunWorks.tank(level, at, x, 1, TANK_ROW_Z, TANK_HEIGHT);
			ShowcaseRunWorks.stockTank(level, at.offset(x, 1, TANK_ROW_Z), new FluidStack(fluids.get(i), TANK_FILL));
		}
	}

	private static FluidStack nitrous(int amount) {
		return new FluidStack(CEFluids.NITROUS_OXIDE.get()
			.getSource(), amount);
	}

	private static void fillVaporiser(ServerLevel level) {
		if (vaporiser != null && level.getBlockEntity(vaporiser) instanceof NitrousVaporiserBlockEntity be)
			be.tank()
				.fill(nitrous(1000), IFluidHandler.FluidAction.EXECUTE);
	}

	/**
	 * Run with the other pads' stock: the vaporiser and the nitrous tank topped up, the column's Reboiler given nitre solution
	 * and its Condenser's product taken away, so it never stops for a full top.
	 */
	static void stock(ServerLevel level) {
		if (vaporiser == null)
			return;
		fillVaporiser(level);
		ShowcaseRunWorks.stockTank(level, nitrousTank, nitrous(4000));
		if (reboiler == null)
			return;
		var feed = level.getCapability(Capabilities.FluidHandler.BLOCK, reboiler, Direction.UP);
		if (feed != null)
			feed.fill(new FluidStack((Fluid) CEFluids.NITRE_SOLUTION.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE);
		var top = level.getCapability(Capabilities.FluidHandler.BLOCK, condenser, Direction.UP);
		if (top != null)
			top.drain(1000, IFluidHandler.FluidAction.EXECUTE);
	}

	/**
	 * Switches the vaporiser on or off as a player would: a lever on the west face of a casing block on top of it, which powers the
	 * casing and so the vaporiser under it.
	 */
	private static void vaporiser(ServerLevel level, boolean on) {
		if (vaporiser == null)
			return;
		BlockPos lever = vaporiser.above()
			.west();
		BlockState state = level.getBlockState(lever);
		if (state.getBlock() instanceof LeverBlock)
			level.setBlock(lever, state.setValue(LeverBlock.POWERED, on), Block.UPDATE_ALL);
		level.updateNeighborsAt(vaporiser.above(), Blocks.LEVER);
		level.updateNeighborsAt(vaporiser, CENitrousBlocks.NITROUS_VAPORISER.get());
		ShowcaseRunStaging.log(level, NITROUS_BAY, on ? "nitrous on" : "nitrous off");
	}

	static void defineCues(BiConsumer<String, Cued> cue) {
		// The title opens on the V8 at part throttle; a second in, the vaporiser opens with its hiss and the cold vapour pours
		cue.accept("title_sequence", new Cued(0, level -> ShowcaseRunStaging.light(level, NITROUS_BAY)));
		cue.accept("title_sequence", new Cued(1.0, level -> vaporiser(level, true)));
		cue.accept("nitrous_vapour", new Cued(3.0, level -> ShowcaseRunStaging.log(level, NITROUS_BAY, "on nitrous")));
		// Shut with its click as the camera moves to the frosted tank; the frost stays
		cue.accept("nitrous_vapour", new Cued(5.5, level -> vaporiser(level, false)));
		// The Short: on again from the start of its shot, off at its end
		cue.accept("short_nitrous", new Cued(0, level -> ShowcaseRunStaging.light(level, NITROUS_BAY)));
		cue.accept("short_nitrous", new Cued(0.3, level -> vaporiser(level, true)));
		cue.accept("short_nitrous", new Cued(5.7, level -> vaporiser(level, false)));
		// Open again for the thumbnails' stills, after dark
		cue.accept("thumb_nitrous", new Cued(0, level -> vaporiser(level, true)));
	}
}
