package com.createengines.gametest;

import java.util.function.Supplier;

import com.createengines.CreateEngines;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * This mod's fuels in the other mods' own engines. A fluid tag says an engine ought to take a fuel; these place that
 * engine, pour the fuel in and see that it turns. Beside it stands the same engine on its own mod's fuel: if that one
 * does not turn either, the rig is broken, and the test fails whatever the check list says.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompatForeignEngineGameTests {

	private static final String CDG = "createdieselgenerators";
	private static final String PETROCHEM = "petrochem";

	/** Far enough apart that neither engine's shaft reaches the other. */
	private static final BlockPos CONTROL = new BlockPos(1, 2, 1);
	private static final BlockPos OURS = new BlockPos(6, 2, 4);
	private static final int POURED = 500;

	private CompatForeignEngineGameTests() {
	}

	/** Pours {@code fluid} into the block at {@code pos} by whichever face takes it, and says how much went in. */
	static int pour(GameTestHelper helper, BlockPos pos, Fluid fluid) {
		BlockPos at = helper.absolutePos(pos);
		for (Direction face : new Direction[] {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
			Direction.WEST, Direction.EAST}) {
			IFluidHandler tank = helper.getLevel()
				.getCapability(Capabilities.FluidHandler.BLOCK, at, face);
			if (tank == null)
				continue;
			int taken = tank.fill(new FluidStack(fluid, POURED), FluidAction.EXECUTE);
			if (taken > 0)
				return taken;
		}
		return 0;
	}

	private static float speed(GameTestHelper helper, BlockPos pos) {
		if (!(helper.getLevel()
			.getBlockEntity(helper.absolutePos(pos)) instanceof KineticBlockEntity engine))
			return 0;
		return Math.abs(engine.getGeneratedSpeed());
	}

	/** How one mod's engine is put in the world. */
	@FunctionalInterface
	interface Rig {

		/** Places {@code engine} at {@code pos} and says where its rotation shows: in the engine itself, or on its shaft. */
		BlockPos place(GameTestHelper helper, BlockPos pos, Block engine);

		/** Whatever the engine needs besides fuel, once it has ticked. */
		default void prepare(GameTestHelper helper, BlockPos pos) {
		}
	}

	/** An engine that is one block and turns by itself. */
	private static final Rig ALONE = (helper, pos, engine) -> {
		helper.setBlock(pos, engine);
		return pos;
	};

	/** An engine built like Create's steam engine: on the floor, turning {@code shaft} two blocks above it. */
	private static Rig standing(Supplier<BlockState> shaft) {
		return (helper, pos, engine) -> {
			BlockState state = engine.defaultBlockState()
				.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
			Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
			helper.setBlock(pos.below(), Blocks.STONE);
			helper.setBlock(pos, state);
			helper.setBlock(pos.above(2), shaft.get()
				.setValue(BlockStateProperties.AXIS, facing.getClockWise()
					.getAxis()));
			return pos.above(2);
		};
	}

	/** An engine that faces its shaft, two blocks away: here it stands on a floor facing up, {@code shaft} above it. */
	static Rig upright(Supplier<BlockState> shaft) {
		return (helper, pos, engine) -> {
			helper.setBlock(pos.below(), Blocks.STONE);
			helper.setBlock(pos, engine.defaultBlockState()
				.setValue(BlockStateProperties.FACING, Direction.UP));
			helper.setBlock(pos.above(2), shaft.get()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
			return pos.above(2);
		};
	}

	/** Judges {@code check}: whether the engine {@code engineId} turns on {@code ours}, as it does on {@code theirs}. */
	static void turns(GameTestHelper helper, String check, String engineId, Rig rig, Fluid theirs, Fluid ours) {
		Block engine = block(helper, engineId);
		BlockPos control = rig.place(helper, CONTROL, engine);
		BlockPos tested = rig.place(helper, OURS, engine);
		int[] poured = new int[2];
		helper.runAtTickTime(3, () -> {
			rig.prepare(helper, CONTROL);
			rig.prepare(helper, OURS);
		});
		helper.runAtTickTime(5, () -> {
			poured[0] = pour(helper, CONTROL, theirs);
			poured[1] = pour(helper, OURS, ours);
		});
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(poured[0] > 0 && speed(helper, control) > 0, engineId + " does not turn on its own mod's fuel: took "
				+ poured[0] + " mB, speed " + speed(helper, control));
			String name = BuiltInRegistries.FLUID.getKey(ours)
				.toString();
			String problem = poured[1] <= 0 ? engineId + " does not take " + name
				: speed(helper, tested) > 0 ? null : engineId + " takes " + name + " and does not turn on it";
			CompatChecks.settle(helper, check, problem);
		});
	}

	/** The block another mod registers under {@code id}: its absence is a broken check, not a gap. */
	static Block block(GameTestHelper helper, String id) {
		Block block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id))
			.orElse(null);
		helper.assertTrue(block != null, "there is no block " + id);
		return block;
	}

	private static void dieselGenerator(GameTestHelper helper, String check, String theirs, Fluid ours) {
		dieselGenerators(helper, check, "diesel_engine", () -> ALONE, theirs, ours);
	}

	/** Its modular engine turns a shaft of its own. */
	private static void modularEngine(GameTestHelper helper, String check, String theirs, Fluid ours) {
		dieselGenerators(helper, check, "large_diesel_engine", () -> ALONE, theirs, ours);
	}

	/** Its huge engine turns a shaft of its own kind. */
	private static void hugeEngine(GameTestHelper helper, String check, String theirs, Fluid ours) {
		dieselGenerators(helper, check, "huge_diesel_engine",
			() -> upright(() -> block(helper, CDG + ":powered_engine_shaft").defaultBlockState()), theirs, ours);
	}

	private static void dieselGenerators(GameTestHelper helper, String check, String engine, Supplier<Rig> rig, String theirs,
		Fluid ours) {
		if (!CompatChecks.absent(helper, CDG))
			turns(helper, check, CDG + ":" + engine, rig.get(), CompatRigs.fluid(helper, CDG + ":" + theirs), ours);
	}

	/** Petrochem's small engine burns its gasoline and kerosene; its medium engine, built on a shaft, its diesel. */
	private static void petrochem(GameTestHelper helper, String check, String theirs, Fluid ours) {
		if (CompatChecks.absent(helper, PETROCHEM))
			return;
		boolean diesel = theirs.equals("diesel");
		turns(helper, check, PETROCHEM + (diesel ? ":medium_engine" : ":small_engine"),
			diesel ? standing(AllBlocks.POWERED_SHAFT::getDefaultState) : ALONE, CompatRigs.fluid(helper, PETROCHEM + ":" + theirs),
			ours);
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsEngineOnOurDiesel(GameTestHelper helper) {
		dieselGenerator(helper, "createdieselgenerators.engine-diesel", "diesel", CEFluids.DIESEL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsEngineOnOurGasoline(GameTestHelper helper) {
		dieselGenerator(helper, "createdieselgenerators.engine-gasoline", "gasoline", CEFluids.GASOLINE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsEngineOnOurEthanol(GameTestHelper helper) {
		dieselGenerator(helper, "createdieselgenerators.engine-ethanol", "ethanol", CEFluids.ETHANOL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsEngineOnOurPlantOil(GameTestHelper helper) {
		dieselGenerator(helper, "createdieselgenerators.engine-plant-oil", "plant_oil", CEFluids.PLANT_OIL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsModularEngineOnOurDiesel(GameTestHelper helper) {
		modularEngine(helper, "createdieselgenerators.modular-diesel", "diesel", CEFluids.DIESEL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsModularEngineOnOurGasoline(GameTestHelper helper) {
		modularEngine(helper, "createdieselgenerators.modular-gasoline", "gasoline", CEFluids.GASOLINE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsModularEngineOnOurEthanol(GameTestHelper helper) {
		modularEngine(helper, "createdieselgenerators.modular-ethanol", "ethanol", CEFluids.ETHANOL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsModularEngineOnOurPlantOil(GameTestHelper helper) {
		modularEngine(helper, "createdieselgenerators.modular-plant-oil", "plant_oil", CEFluids.PLANT_OIL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsHugeEngineOnOurDiesel(GameTestHelper helper) {
		hugeEngine(helper, "createdieselgenerators.huge-diesel", "diesel", CEFluids.DIESEL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsHugeEngineOnOurGasoline(GameTestHelper helper) {
		hugeEngine(helper, "createdieselgenerators.huge-gasoline", "gasoline", CEFluids.GASOLINE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsHugeEngineOnOurEthanol(GameTestHelper helper) {
		hugeEngine(helper, "createdieselgenerators.huge-ethanol", "ethanol", CEFluids.ETHANOL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckDieselGeneratorsHugeEngineOnOurPlantOil(GameTestHelper helper) {
		hugeEngine(helper, "createdieselgenerators.huge-plant-oil", "plant_oil", CEFluids.PLANT_OIL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckPetrochemEngineOnOurDiesel(GameTestHelper helper) {
		petrochem(helper, "petrochem.engine-diesel", "diesel", CEFluids.DIESEL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckPetrochemEngineOnOurGasoline(GameTestHelper helper) {
		petrochem(helper, "petrochem.engine-gasoline", "gasoline", CEFluids.GASOLINE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckPetrochemEngineOnOurKerosene(GameTestHelper helper) {
		petrochem(helper, "petrochem.engine-kerosene", "kerosene", CEFluids.KEROSENE.get()
			.getSource());
	}
}
