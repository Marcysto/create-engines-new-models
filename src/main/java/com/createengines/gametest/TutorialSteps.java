package com.createengines.gametest;

import static net.minecraft.core.Direction.DOWN;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.UP;
import static net.minecraft.core.Direction.WEST;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.createengines.content.airflow.MafSensorBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.gametest.TutorialScript.Check;
import com.createengines.gametest.TutorialScript.Kind;
import com.createengines.gametest.TutorialScript.Step;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;

/**
 * The tutorial video's steps, in order: a single-cylinder diesel built by hand, started, then given a turbocharger and a
 * MAF sensor. Each step's name is the key of its words in tools/tutorial/captions.txt. Positions are relative to the pad's
 * corner; the eye is where the player stands (their eyes) and the aim is the point under the crosshair. See
 * {@link TutorialScript} for how a step is played.
 */
public final class TutorialSteps {

	private TutorialSteps() {
	}

	/** How long a block placed, fitted or broken is held, unless its section's words need longer. */
	private static final double QUICK = 1.5;

	/** The leg the crankshaft is first set on, already standing when the video begins. */
	public static final BlockPos STAND = new BlockPos(3, 2, 2);
	public static final BlockPos PRIMARY = new BlockPos(1, 3, 2);
	public static final BlockPos THROW = new BlockPos(2, 3, 2);
	public static final BlockPos HEAD = new BlockPos(2, 5, 2);
	/** Where the exhaust and then the turbo sit: off the end of the head, so nothing stands over the cam lobe's rockers. */
	public static final BlockPos TURBO = new BlockPos(1, 5, 2);
	public static final BlockPos MAF = new BlockPos(2, 5, 1);
	public static final BlockPos SUMP = new BlockPos(3, 3, 1);
	public static final BlockPos HAND_CRANK = new BlockPos(1, 1, 2);
	public static final BlockPos PUMP_CRANK = new BlockPos(3, 7, 2);
	public static final BlockPos STOP = new BlockPos(3, 4, 4);
	/** The pull back from the first start: nothing is said and no interface is shown, so the engine is heard and seen. */
	public static final String CATCH = "catch";
	/** The same after the restart, from the turbo's side, so that it is heard spooling. */
	public static final String SPOOL = "spool";
	/**
	 * The starter's crank seen from close by. The aim is right of its middle, so the crank stands left of the crosshair, out
	 * from behind the arm that turns it.
	 */
	private static final Vec3 STARTER_CRANK_AIM = new Vec3(1.7, 1.6, 2.72);
	private static final Vec3 STARTER_CRANK_EYE = new Vec3(-0.5, 1.9, 4.45);

	/** Whether a step is one only to be watched and heard. */
	public static boolean quiet(String name) {
		return name.equals(CATCH) || name.equals(SPOOL);
	}

	public static List<Step> all() {
		List<Step> steps = new ArrayList<>();
		engine(steps);
		turbo(steps);
		maf(steps);
		return steps;
	}

	private static void engine(List<Step> steps) {
		steps.add(look("intro", 9, v(-2.6, 6.2, 7.4), v(3.0, 3.6, 2.5), false, null));

		// The bottom end: the crankshaft, then what it turns
		steps.add(place("crankshaft", CEBlocks.CRANKSHAFT::get, STAND, UP, v(3.5, 3.0, 2.5), v(1.0, 4.8, 4.2)).lasting(2.1));
		steps.add(place("crank_throw", CEBlocks.CRANK_THROW::get, new BlockPos(3, 3, 2), WEST, v(3.0, 3.5, 2.5), v(0.4, 4.7, 4.2)).lasting(2.1));
		steps.add(place("crank_end", CEBlocks.CRANKSHAFT::get, THROW, WEST, v(2.0, 3.5, 2.5), v(-0.6, 4.7, 4.2)).lasting(2.1));
		// The flywheel sits right on the crank's line: the engine looks no further along it than a cogwheel
		steps.add(use("flywheel", () -> new ItemStack(CEBlocks.CAST_FLYWHEEL.get()), new BlockPos(3, 3, 2), EAST,
			v(4.0, 3.5, 2.5), v(6.6, 4.7, 4.2), countedFlywheel(new BlockPos(4, 3, 2))).lasting(3.6));
		steps.add(place("cogwheel", AllBlocks.COGWHEEL::get, new BlockPos(4, 3, 2), EAST, v(5.0, 3.5, 2.5), v(7.6, 4.7, 4.2)).lasting(3.6));

		// The cylinder and its head
		steps.add(place("cylinder", CEBlocks.CYLINDER::get, THROW, UP, v(2.15, 4.0, 2.2), v(0.3, 5.9, 4.8)));
		steps.add(use("rod", () -> CEItems.CONNECTING_ROD.asStack(), new BlockPos(2, 4, 2), SOUTH, v(2.5, 4.5, 3.0),
			v(0.6, 5.6, 5.2), property(new BlockPos(2, 4, 2), CylinderBlock.HAS_ROD)));
		steps.add(use("piston", () -> CEItems.PISTON.asStack(), new BlockPos(2, 4, 2), SOUTH, v(2.5, 4.5, 3.0),
			v(0.6, 5.6, 5.2), property(new BlockPos(2, 4, 2), CylinderBlock.HAS_PISTON)));
		steps.add(place("head", CEBlocks.CYLINDER_HEAD::get, new BlockPos(2, 4, 2), UP, v(2.5, 5.0, 2.5), v(0.4, 6.9, 4.8)));
		steps.add(use("injector", () -> CEItems.FUEL_INJECTOR.asStack(), HEAD, SOUTH, v(2.15, 5.18, 3.0), v(0.6, 6.4, 5.2),
			property(HEAD, CylinderHeadBlock.HAS_INJECTOR)));

		// The camshaft beside the cylinder, geared to the crank by a large cogwheel on the small one
		steps.add(place("cam_lobe", CEBlocks.CAM_LOBE::get, new BlockPos(2, 4, 2), SOUTH, v(2.5, 4.5, 3.0), v(-0.6, 5.7, 4.9)).lasting(1.9));
		steps.add(place("camshaft", CEBlocks.CAMSHAFT::get, new BlockPos(2, 4, 3), EAST, v(3.0, 4.5, 3.5), v(5.6, 5.8, 6.0)).lasting(1.9));
		steps.add(place("camshaft_2", CEBlocks.CAMSHAFT::get, new BlockPos(3, 4, 3), EAST, v(4.0, 4.5, 3.5), v(6.4, 5.8, 6.0)).lasting(1.9));
		steps.add(place("large_cogwheel", AllBlocks.LARGE_COGWHEEL::get, new BlockPos(4, 4, 3), EAST, v(5.0, 4.5, 3.5),
			v(7.4, 5.8, 6.0)).lasting(1.9));

		// Breathing and oil
		steps.add(place("air_intake", CEBlocks.AIR_INTAKE::get, HEAD, NORTH, v(2.15, 5.18, 2.0), v(0.5, 6.6, -0.8)).lasting(3.2));
		steps.add(place("exhaust_outlet", CEBlocks.EXHAUST_OUTLET::get, HEAD, WEST, v(2.0, 5.18, 2.15), v(-0.6, 6.8, 0.3)).lasting(3.2));
		steps.add(place("sump", CEBlocks.SUMP::get, new BlockPos(3, 3, 2), NORTH, v(3.12, 3.32, 2.25), v(5.4, 4.8, -0.2)).lasting(2.7));
		steps.add(use("oil", () -> CEFluids.ENGINE_OIL.getBucket()
			.map(ItemStack::new)
			.orElse(ItemStack.EMPTY), SUMP, NORTH, v(3.12, 3.18, 1.05), v(5.2, 4.8, -1.4), (level, at) -> {
				return level.getBlockEntity(at.offset(SUMP)) instanceof SumpBlockEntity sump && sump.tank()
					.getFluidAmount() > 0 ? null : "the sump holds no oil";
			}).lasting(2.7));

		// The starter and the crank that turns it
		steps.add(place("starter", CEBlocks.STARTER::get, PRIMARY, DOWN, v(1.12, 3.25, 2.3), v(-1.0, 1.9, 4.6)).lasting(2.5));
		steps.add(place("hand_crank", AllBlocks.HAND_CRANK::get, new BlockPos(1, 2, 2), DOWN, v(1.5, 2.02, 2.5),
			v(-1.0, 0.9, 4.6)).lasting(2.5));

		// Fuel: a tank on a pump on the head, the pump cranked by hand
		steps.add(sneakPlace("pump", AllBlocks.MECHANICAL_PUMP::get, HEAD, UP, v(2.15, 5.98, 2.2), v(1.7, 9.0, 1.3)).lasting(2.3));
		steps.add(place("tank", AllBlocks.FLUID_TANK::get, new BlockPos(2, 6, 2), UP, v(2.5, 6.98, 2.5), v(0.6, 8.8, 0.4)).lasting(2.3));
		// Filled to the top, as anyone in creative would
		steps.add(pour("diesel", () -> CEFluids.DIESEL.getBucket()
			.map(ItemStack::new)
			.orElse(ItemStack.EMPTY), new BlockPos(2, 7, 2), NORTH, v(2.5, 7.5, 2.05), v(1.0, 8.5, -0.8),
			fullTank(new BlockPos(2, 7, 2))).lasting(3.6));
		steps.add(place("pump_cog", AllBlocks.COGWHEEL::get, new BlockPos(2, 6, 2), EAST, v(2.85, 6.5, 2.5), v(5.0, 8.2, 0.6)));
		steps.add(place("pump_crank", AllBlocks.HAND_CRANK::get, new BlockPos(3, 6, 2), UP, v(3.5, 6.62, 2.5),
			v(5.4, 8.6, 0.4)));
		steps.add(crank("pump_fuel", 4.5, PUMP_CRANK, v(5.4, 9.0, 0.2), (level, at) -> {
			if (level.getBlockEntity(at.offset(HEAD)) instanceof CylinderHeadBlockEntity head && head.tank()
				.getFluidAmount() > 0)
				return null;
			return "no diesel reached the head";
		}));

		// Timing, starting, and a look through goggles
		steps.add(use("timing", () -> CEItems.TIMING_TOOL.asStack(), THROW, NORTH, v(2.12, 3.32, 2.25), v(0.0, 4.8, -0.6), null).lasting(4));
		steps.add(crankBack("start", 6, HAND_CRANK, STARTER_CRANK_AIM, STARTER_CRANK_EYE, running()));
		steps.add(look("catch", 5, v(-1.6, 4.6, 7.4), v(2.6, 4.0, 2.5), false, running()));
		// On the first Crankshaft, whose goggle readout is the whole engine's
		steps.add(look("running", 8, v(-2.0, 5.2, 4.8), v(1.5, 3.5, 2.5), true, running()));
	}

	private static void turbo(List<Step> steps) {
		steps.add(place("stop", () -> net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK, new BlockPos(3, 4, 3), SOUTH,
			v(3.15, 4.5, 3.62), v(5.6, 5.6, 6.4)).lasting(4.5));
		steps.add(remove("remove_exhaust", TURBO, WEST, v(1.5, 5.5, 2.5), v(-0.8, 6.8, 0.2)).lasting(1.8));
		steps.add(place("turbo", CEBlocks.TURBOCHARGER::get, HEAD, WEST, v(2.0, 5.18, 2.15), v(-0.6, 6.8, 0.3)).lasting(1.8));
		steps.add(place("turbo_intake", CEBlocks.AIR_INTAKE::get, TURBO, WEST, v(1.05, 5.25, 2.2), v(-1.8, 6.8, 0.2)).lasting(1.8));
		steps.add(place("turbo_outlet", CEBlocks.EXHAUST_OUTLET::get, TURBO, UP, v(1.8, 5.9, 2.2), v(-1.0, 7.9, 0.2)).lasting(1.8));
		steps.add(remove("remove_intake", MAF, NORTH, v(2.5, 5.5, 1.5), v(0.5, 6.6, -0.8)).lasting(2.3));
		Supplier<Block> pipe = CEBlocks.INTAKE_MANIFOLD::get;
		steps.add(place("pipe", pipe, TURBO, NORTH, v(1.8, 5.28, 2.05), v(-0.8, 6.9, -1.0)).lasting(2.3));
		steps.add(place("pipe_2", pipe, new BlockPos(1, 5, 1), EAST, v(1.67, 5.5, 1.5), v(3.0, 7.2, -1.2)).lasting(2.3));
		steps.add(remove("release", STOP, SOUTH, v(3.5, 4.5, 4.95), v(5.6, 5.6, 6.8)));
		steps.add(crankBack("restart", 6, HAND_CRANK, STARTER_CRANK_AIM, STARTER_CRANK_EYE, running()));
		steps.add(look("spool", 5, v(-2.8, 6.6, -1.4), v(1.8, 5.0, 2.2), false, running()));
		// Held long enough to see the boost build
		steps.add(look("boost", 11, v(-1.2, 6.4, 0.0), v(1.5, 5.5, 2.5), true, (level, at) -> {
			EngineSummary summary = summary(level, at);
			return summary != null && summary.boost() > 0 ? null : "the turbo made no boost";
		}));
	}

	private static void maf(List<Step> steps) {
		steps.add(remove("remove_pipe", MAF, NORTH, v(2.5, 5.5, 1.33), v(3.8, 6.6, -1.0)).lasting(3.4));
		steps.add(place("maf", CEBlocks.MAF_SENSOR::get, HEAD, NORTH, v(2.15, 5.18, 2.0), v(3.8, 6.6, -1.0)).lasting(3.4));
		steps.add(look("maf_reading", 6, v(3.9, 6.5, -1.0), v(2.5, 5.5, 1.5), true, (level, at) -> {
			if (!(level.getBlockEntity(at.offset(MAF)) instanceof MafSensorBlockEntity maf) || !maf.onEngine())
				return "the MAF sensor is not on the engine";
			return running().check(level, at);
		}));
		steps.add(look("outro", 6.5, v(-2.8, 8.4, 8.2), v(2.5, 4.6, 2.5), false, running()));
	}

	// -----------------------------------------------------------------------------------------------------------------

	private static Vec3 v(double x, double y, double z) {
		return new Vec3(x, y, z);
	}

	private static EngineSummary summary(net.minecraft.server.level.ServerLevel level, BlockPos at) {
		return level.getBlockEntity(at.offset(PRIMARY)) instanceof CrankshaftBlockEntity crank ? crank.summary() : null;
	}

	private static Check running() {
		return (level, at) -> {
			EngineSummary summary = summary(level, at);
			if (summary != null && summary.state() == EngineState.RUNNING)
				return null;
			return "the engine is not running: " + summary;
		};
	}

	/** A Cast Flywheel at {@code pos} whose weight the engine counts, which is the reason it is there. */
	private static Check countedFlywheel(BlockPos pos) {
		return (level, at) -> {
			if (!level.getBlockState(at.offset(pos))
				.is(CEBlocks.CAST_FLYWHEEL.get()))
				return "no Cast Flywheel at " + pos.toShortString();
			EngineLayout layout = EngineScanner.scan(level, at.offset(PRIMARY));
			return layout != null && layout.flywheelInertia() > 0 ? null : "the engine does not count the flywheel";
		};
	}

	private static Check property(BlockPos pos, BooleanProperty property) {
		return (level, at) -> level.getBlockState(at.offset(pos))
			.getOptionalValue(property)
			.orElse(false) ? null : "the part was not fitted (" + property.getName() + ")";
	}

	/** A block placed against {@code face} of {@code pos}. */
	private static Step place(String name, Supplier<? extends Block> block, BlockPos pos, Direction face, Vec3 aim, Vec3 eye) {
		BlockPos at = pos.relative(face);
		return new Step(name, Kind.USE, () -> new ItemStack(block.get()), pos, face, aim, eye, QUICK, false, (level, origin) -> {
			Block found = level.getBlockState(origin.offset(at))
				.getBlock();
			return found == block.get() ? null
				: "expected " + BuiltInRegistries.BLOCK.getKey(block.get()) + " at " + at.toShortString() + ", found "
					+ BuiltInRegistries.BLOCK.getKey(found);
		});
	}

	private static Step use(String name, Supplier<ItemStack> item, BlockPos pos, Direction face, Vec3 aim, Vec3 eye, Check check) {
		return new Step(name, Kind.USE, item, pos, face, aim, eye, QUICK, false, check);
	}

	private static Step pour(String name, Supplier<ItemStack> item, BlockPos pos, Direction face, Vec3 aim, Vec3 eye, Check check) {
		return new Step(name, Kind.POUR, item, pos, face, aim, eye, QUICK, false, check);
	}

	/** A Fluid Tank at {@code pos} with no room left. */
	private static Check fullTank(BlockPos pos) {
		return (level, at) -> {
			if (!(level.getBlockEntity(at.offset(pos)) instanceof FluidTankBlockEntity tank))
				return "no Fluid Tank at " + pos.toShortString();
			var held = tank.getTankInventory();
			return held.getFluidAmount() == held.getCapacity() ? null
				: "the tank holds " + held.getFluidAmount() + " of " + held.getCapacity() + " mB";
		};
	}

	private static Step remove(String name, BlockPos pos, Direction face, Vec3 aim, Vec3 eye) {
		return new Step(name, Kind.BREAK, () -> new ItemStack(Items.AIR), pos, face, aim, eye, QUICK, false,
			(level, origin) -> level.getBlockState(origin.offset(pos))
				.isAir() ? null : "the block at " + pos.toShortString() + " is still there");
	}

	private static Step crank(String name, double seconds, BlockPos pos, Vec3 eye, Check check) {
		return new Step(name, Kind.CRANK, () -> ItemStack.EMPTY, pos, UP, Vec3.atCenterOf(pos), eye, seconds, false, check);
	}

	/** As {@link #place}, with sneak held. */
	private static Step sneakPlace(String name, Supplier<? extends Block> block, BlockPos pos, Direction face, Vec3 aim, Vec3 eye) {
		Step step = place(name, block, pos, face, aim, eye);
		return new Step(name, Kind.SNEAK_USE, step.item(), pos, face, aim, eye, step.seconds(), false, step.check());
	}

	/** As {@link #crank}, with sneak held: the way round that suits the cam as the Timing Tool leaves it here. */
	private static Step crankBack(String name, double seconds, BlockPos pos, Vec3 aim, Vec3 eye, Check check) {
		return new Step(name, Kind.CRANK_BACK, () -> ItemStack.EMPTY, pos, UP, aim, eye, seconds, false, check);
	}

	private static Step look(String name, double seconds, Vec3 eye, Vec3 aim, boolean goggles, Check check) {
		return new Step(name, Kind.LOOK, () -> ItemStack.EMPTY, BlockPos.containing(aim), UP, aim, eye, seconds, goggles,
			check);
	}
}
