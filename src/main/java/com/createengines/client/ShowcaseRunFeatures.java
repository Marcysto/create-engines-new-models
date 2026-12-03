package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.pad;
import static com.createengines.client.ShowcaseRun.set;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.client.ShowcaseRunStaging.Cued;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.sim.Turbocharger;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;
import com.createengines.registry.CECrankBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * More of the trailer's pads and what happens on them (see {@link ShowcaseRun}, which holds the shot list): the engine that
 * carries the radiators, the variable turbocharger and MAF sensor, the parts pad (built by {@link ShowcaseRunTurntable}), the
 * crank throws on a bare line, the Copper
 * Gasket line, and the engine of the night shots. The engines, machines, particles and sounds are the mod's and Create's
 * own. What is staged: as the first of that engine's shots begins (the flames by day) the harness warms it and gives it the
 * mod's own crank inertia back (see {@link ShowcaseRunStaging#light}), and its anti-lag dial is turned up or off per shot.
 * Everything else, the rev and the flames included, is the simulation's.
 */
final class ShowcaseRunFeatures {

	static final int HEAT_BAY = 19;
	static final int TUNING_BAY = 20;

	static final int GASKET_BAY = 22;
	static final int NIGHT_BAY = 23;
	static final int NEW_PARTS_BAY = 24;
	static final int THROWS_BAY = 26;

	/** The block temperature the night engine is warmed to as its shot begins: 95 degrees. */
	private static final double WARM_BLOCK = 0.75;
	private static final int HOT_THROWS = 6;
	/** How fast the motor turns the row of crank throws. */
	private static final int THROWS_RPM = 48;

	private static final int NIGHT_THROWS = 4;
	/** The night engine's idle stop, in steps of five percent: low enough to rev up from, and still counted as on the throttle. */
	private static final int NIGHT_IDLE = 3;
	private static final int GASKET_FROM = 0;
	private static final int GASKET_TO = 10;

	private ShowcaseRunFeatures() {
	}

	private static final List<BlockPos> DEPLOYERS = new ArrayList<>();
	private static BlockPos gasketBelt;
	private static BlockPos gasketEnd;

	static void build(ServerLevel level, ServerPlayer player) {
		ShowcaseRun.attempt("the hot engine", () -> ShowcaseRunBuild.bank(level, player, pad(HEAT_BAY), BankBuilderItem.Layout.INLINE, HOT_THROWS,
			new ShowcaseRun.Kit(ShowcaseRun.Fuel.GASOLINE, 1, false, 0, false, false, false)));
		ShowcaseRun.attempt("the tuning pad", () -> tuning(level, player, pad(TUNING_BAY)));
		ShowcaseRun.attempt("the gasket line", () -> gasketLine(level, pad(GASKET_BAY)));
		ShowcaseRun.attempt("the night engine", () -> night(level, player, pad(NIGHT_BAY)));
		ShowcaseRun.attempt("the new parts", () -> ShowcaseRunTurntable.build(level, pad(NEW_PARTS_BAY)));
		ShowcaseRun.attempt("the crank throws", () -> crankThrows(level, pad(THROWS_BAY)));
		// Along the north wall, behind the camera in the throws' shot, which looks south
		ShowcaseRun.attempt("the row of fluids", () -> ShowcaseRunNitrous.fluidRow(level, pad(THROWS_BAY)));
	}

	/**
	 * One crank line turned by a motor, with a pair of each throw along it, half a turn apart: lightweight, then standard,
	 * then heavy-duty, a shaft between the kinds. It carries no cylinders, so the whole of each throw shows.
	 */
	private static void crankThrows(ServerLevel level, BlockPos at) {
		ShowcaseRunBuild.dais(level, at, 12);
		for (int x : new int[] { 1, 10 }) {
			set(level, at, x, 1, CZ, CECasingBlocks.ENGINE_CASING.getDefaultState());
			set(level, at, x, 2, CZ, axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		}
		BlockState[] kinds = { CECrankBlocks.LIGHT_CRANK_THROW.getDefaultState(), CEBlocks.CRANK_THROW.getDefaultState(),
			CECrankBlocks.HEAVY_CRANK_THROW.getDefaultState() };
		for (int kind = 0; kind < kinds.length; kind++)
			for (int i = 0; i < 2; i++) {
				int x = 2 + 3 * kind + i;
				set(level, at, x, 2, CZ, axisX(kinds[kind]));
				if (level.getBlockEntity(at.offset(x, 2, CZ)) instanceof CrankshaftBlockEntity crank)
					crank.throwAngle.setValue(i * 180 / CrankshaftBlockEntity.THROW_ANGLE_STEP);
				else
					CreateEngines.LOGGER.warn("Showcase: no crank throw at {} along the line", x);
			}
		for (int x : new int[] { 4, 7 })
			set(level, at, x, 2, CZ, axisX(AllBlocks.SHAFT.getDefaultState()));
		ShowcaseRunBuild.motor(level, at.offset(0, 2, CZ), Direction.EAST, THROWS_RPM);
	}

	/** A Create depot at {@code x} along a pad's dais, showing one of {@code item}. */
	static void depot(ServerLevel level, BlockPos at, int x, Item item) {
		BlockPos pos = at.offset(x, 1, CZ);
		level.setBlock(pos, AllBlocks.DEPOT.getDefaultState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof DepotBlockEntity depot) {
			var held = depot.getBehaviour(DepotBehaviour.TYPE);
			if (held != null)
				held.setHeldItem(new TransportedItemStack(new ItemStack(item)));
			depot.sendData();
		}
	}

	/**
	 * A gasoline four (a diesel's knock is loud in a take) with a variable-geometry turbocharger, and a MAF sensor in the intake
	 * pipe on the turbo's way in.
	 */
	private static void tuning(ServerLevel level, ServerPlayer player, BlockPos at) {
		ShowcaseRunBuild.bank(level, player, at, BankBuilderItem.Layout.INLINE, 4,
			new ShowcaseRun.Kit(ShowcaseRun.Fuel.GASOLINE, 1, true, 0, false, false, false));
		// The last pipe between the throttle off the compressor and the intake row (an inline's intake is on its north side)
		ShowcaseRunBuild.pipe(level, at.offset(6, CY + 2, CZ - 1), (ManifoldBlock) CEBlocks.MAF_SENSOR.get());
	}

	/**
	 * The Copper Gasket's sequenced assembly on a belt: Rubber Gaskets go on at the west end, and a Deployer with copper
	 * sheets, a Press, a second Deployer and a second Press stand over it, turned by one shaft line from a motor.
	 */
	private static void gasketLine(ServerLevel level, BlockPos at) {
		DEPLOYERS.clear();
		ShowcaseRunBuild.dais(level, at, GASKET_TO + 2);
		BlockState shaftZ = AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z);
		set(level, at, GASKET_FROM, 1, CZ, shaftZ);
		set(level, at, GASKET_TO, 1, CZ, shaftZ);
		ShowcaseRunBuild.motor(level, at.offset(GASKET_FROM, 1, CZ + 1), Direction.NORTH, 24);
		com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem.createBelts(level, at.offset(GASKET_FROM, 1, CZ),
			at.offset(GASKET_TO, 1, CZ));
		set(level, at, GASKET_TO + 1, 1, CZ, AllBlocks.DEPOT.getDefaultState());
		gasketBelt = at.offset(GASKET_FROM + 1, 2, CZ);
		gasketEnd = at.offset(GASKET_TO + 1, 1, CZ);

		BlockState deployer = AllBlocks.DEPLOYER.getDefaultState()
			.setValue(com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING, Direction.DOWN)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true);
		BlockState press = AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
		ShowcaseRunBuild.motor(level, at.offset(1, 3, CZ), Direction.EAST, 128);
		for (int x = 2; x <= 8; x++) {
			boolean machine = x % 2 == 0;
			boolean deploys = x == 2 || x == 6;
			set(level, at, x, 3, CZ, !machine ? axisX(AllBlocks.SHAFT.getDefaultState()) : deploys ? deployer : press);
			if (deploys)
				DEPLOYERS.add(at.offset(x, 3, CZ));
		}
	}

	/**
	 * A warm, free-running twin-turbo gasoline V8 with anti-lag on and no flywheel, so that it revs. Its throttles sit at their
	 * idle stop until the shot opens them, and its lift-off is redstone on the camshaft, the mod's own fuel shut-off (see
	 * {@link #defineCues}). No load and no rich fuel: either holds it to a slow, uneven crawl.
	 */
	private static void night(ServerLevel level, ServerPlayer player, BlockPos at) {
		ShowcaseRunBuild.bank(level, player, at, BankBuilderItem.Layout.VEE, NIGHT_THROWS,
			new ShowcaseRun.Kit(ShowcaseRun.Fuel.GASOLINE, 2, false, 0, false, false, false));
		set(level, at, NIGHT_THROWS + 5, CY, CZ, Blocks.AIR.defaultBlockState());
		antiLag(level, true);
		throttles(level, false);
	}

	/** Opens the night engine's throttles all the way, or puts them back to idle. */
	private static void throttles(ServerLevel level, boolean open) {
		ShowcaseRunStaging.throttles(level, NIGHT_BAY, NIGHT_THROWS, open, NIGHT_IDLE);
	}

	/** The gasket line's stock: copper sheets in each Deployer's hand, a Rubber Gasket onto the belt, the finished ones taken. */
	static void stock(ServerLevel level) {
		if (gasketBelt == null)
			return;
		for (BlockPos pos : DEPLOYERS) {
			var hand = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
			if (hand == null)
				continue;
			ItemStack rest = new ItemStack(AllItems.COPPER_SHEET.get(), 16);
			for (int slot = 0; slot < hand.getSlots() && !rest.isEmpty(); slot++)
				rest = hand.insertItem(slot, rest, false);
		}
		if (level.getBlockEntity(gasketEnd) instanceof com.simibubi.create.content.logistics.depot.DepotBlockEntity depot) {
			var held = depot.getBehaviour(com.simibubi.create.content.logistics.depot.DepotBehaviour.TYPE);
			if (held != null && !held.getHeldItemStack()
				.isEmpty())
				held.removeHeldItem();
		}
		ItemEntity gasket = new ItemEntity(level, gasketBelt.getX() + 0.5, gasketBelt.getY() + 0.1, gasketBelt.getZ() + 0.5,
			new ItemStack(CEItems.RUBBER_GASKET.get()), 0, 0, 0);
		gasket.setPickUpDelay(32767);
		level.addFreshEntity(gasket);
	}

	static void defineCues(java.util.function.BiConsumer<String, Cued> cue) {
		// The same engine by day first, for the redrawn flames: warmed, given its stock crank and opened up, then lifted off once
		// while the camera is close on its openings, so the anti-lag throws flame out of them
		cue.accept("flames_day", new Cued(0, level -> wakeNight(level, true)));
		lifts(cue, "flames_day", 0.8, 2.0);
		// After dark, the same again: anti-lag is something it does whenever it lifts, not only at night
		cue.accept("antilag_flames", new Cued(0, level -> wakeNight(level, true)));
		// The throttles stay open through the night shots: each drop to idle, like each lift, opens both blow-off valves, so
		// there is one short lift a shot (a valve held open repeats about once a second). Back on the fuel, the note climbs again
		lifts(cue, "antilag_flames", 1.2, 2.4);
		// For the end the anti-lag is switched off, so the note is heard clean under it, with no lift
		cue.accept("finale_night", new Cued(0, level -> antiLag(level, false)));
		// The Short's: anti-lag on again and lifted off over and over, a flame from the openings every second and a half
		cue.accept("short_flames", new Cued(0, level -> wakeNight(level, true)));
		lifts(cue, "short_flames", 0.3, 1.1, 1.8, 2.6, 3.3, 4.1, 4.8, 5.6, 6.3, 7.1, 7.8, 8.6);
	}

	/** Warms the night engine, gives it its stock crank (once: {@link ShowcaseRunStaging#light}), opens its throttles and sets its anti-lag. */
	private static void wakeNight(ServerLevel level, boolean antiLag) {
		ShowcaseRunStaging.heat(level, NIGHT_BAY, WARM_BLOCK);
		ShowcaseRunStaging.light(level, NIGHT_BAY);
		throttles(level, true);
		antiLag(level, antiLag);
	}

	/** The night engine's two turbochargers' anti-lag, all the way up or off. */
	private static void antiLag(ServerLevel level, boolean on) {
		for (BlockEntity part : ShowcaseRunStaging.parts(level, NIGHT_BAY, NIGHT_THROWS))
			if (part instanceof TurbochargerBlockEntity turbo)
				turbo.antiLag.setValue(on ? Turbocharger.MAX_ANTI_LAG : 0);
	}

	/** Lifts off and gets back on, in turn, at the given seconds into a shot. */
	private static void lifts(java.util.function.BiConsumer<String, Cued> cue, String shot, double... at) {
		for (int i = 0; i < at.length; i++) {
			boolean off = i % 2 == 0;
			cue.accept(shot, new Cued(at[i], level -> lift(level, off)));
		}
	}

	static void radiator(ServerLevel level, int x) {
		BlockPos pos = pad(HEAT_BAY).offset(x, CY, CZ - 1);
		level.setBlock(pos, CEBlocks.RADIATOR.getDefaultState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof com.createengines.content.radiator.RadiatorBlockEntity loop)
			loop.tank()
				.fill(new FluidStack(CEFluids.COOLANT.get()
					.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE);
		level.playSound(null, pos, net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_PLACE,
			net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.0f);
	}

	/** Redstone on the camshaft line shuts its rack; taking it away gives the fuel back. */
	private static void lift(ServerLevel level, boolean off) {
		// Beside the camshaft block past the last lobe's neighbour, clear of the vee's throttles
		BlockPos beside = BankBuilderItem.camOffsets(BankBuilderItem.Layout.VEE, Axis.X, Direction.UP)
			.get(0);
		BlockPos pos = pad(NIGHT_BAY).offset(NIGHT_THROWS + 3, CY + beside.getY(), CZ + beside.getZ() - 1);
		level.setBlock(pos, off ? Blocks.REDSTONE_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(pad(NIGHT_BAY).offset(1, CY, CZ)) instanceof CrankshaftBlockEntity crank)
			CreateEngines.LOGGER.info("Showcase night engine, {}: {}", off ? "lifting off" : "back on", crank.summary());
	}
}
