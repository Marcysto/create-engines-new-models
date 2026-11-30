package com.createengines.gametest;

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
	private static int pour(GameTestHelper helper, BlockPos pos, Fluid fluid) {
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

	/**
	 * Places an engine at {@code pos} and says where its rotation shows: in the engine itself, or for one built like
	 * Create's steam engine ({@code onShaft}), in a shaft two blocks above it.
	 */
	private static BlockPos place(GameTestHelper helper, BlockPos pos, Block engine, boolean onShaft) {
		if (!onShaft) {
			helper.setBlock(pos, engine);
			return pos;
		}
		BlockState state = engine.defaultBlockState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, state);
		helper.setBlock(pos.above(2), AllBlocks.POWERED_SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, facing.getClockWise()
				.getAxis()));
		return pos.above(2);
	}

	/** Judges {@code check}: whether the engine {@code engineId} turns on {@code ours}, as it does on {@code theirs}. */
	private static void turns(GameTestHelper helper, String check, String engineId, boolean onShaft, Fluid theirs,
		Fluid ours) {
		Block engine = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(engineId))
			.orElse(null);
		helper.assertTrue(engine != null, "there is no block " + engineId);
		BlockPos control = place(helper, CONTROL, engine, onShaft);
		BlockPos tested = place(helper, OURS, engine, onShaft);
		int[] poured = new int[2];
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

	private static void dieselGenerator(GameTestHelper helper, String check, String theirs, Fluid ours) {
		if (!CompatChecks.absent(helper, CDG))
			turns(helper, check, CDG + ":diesel_engine", false, CompatRigs.fluid(helper, CDG + ":" + theirs), ours);
	}

	/** Petrochem's small engine burns its gasoline and kerosene; its medium engine, built on a shaft, its diesel. */
	private static void petrochem(GameTestHelper helper, String check, String theirs, Fluid ours) {
		if (CompatChecks.absent(helper, PETROCHEM))
			return;
		boolean diesel = theirs.equals("diesel");
		turns(helper, check, PETROCHEM + (diesel ? ":medium_engine" : ":small_engine"), diesel,
			CompatRigs.fluid(helper, PETROCHEM + ":" + theirs), ours);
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
