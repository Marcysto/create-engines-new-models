package com.createengines.gametest;

import java.util.Locale;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Create: Cold Sweat, with the Cold Sweat it bridges to Create, beside this mod ({@code create_cold_sweat.*} in
 * src/smoke/compat-checks.txt): the temperature a player would feel beside this mod's engines and fuel. Its recipes are
 * checked in {@link CompatInterferenceGameTests}.
 * <p>
 * Without the mods loaded (the normal GameTest run) these only pass over; with {@code create_engines.requireColdSweat} set,
 * as {@code runGameTestServerColdSweat} does, a missing mod is a failure.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ColdSweatCompatGameTests {

	static final String MOD = "create_cold_sweat";

	static final String BASE_MOD = "cold_sweat";

	/** The bridge mod ships no recipe, so the recipes that must load are Cold Sweat's. */
	static final String MOD_WITH_RECIPES = BASE_MOD;

	private static final boolean REQUIRED = Boolean.getBoolean("create_engines.requireColdSweat");

	/** True, after passing the test, when the mods are not here and this run does not ask for them. */
	static boolean absent(GameTestHelper helper) {
		boolean absent = CompatChecks.absent(helper, BASE_MOD, MOD);
		helper.assertTrue(!absent || !REQUIRED, "The run requires Create: Cold Sweat but it is not loaded");
		return absent;
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckColdSweatEngineRuns(GameTestHelper helper) {
		if (!absent(helper))
			CompatRigs.runsOn(helper, "create_cold_sweat.runs", "create_engines:diesel", false);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckColdSweatBesideEngine(GameTestHelper helper) {
		if (absent(helper))
			return;
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			EngineSummary summary = crank.summary();
			helper.assertTrue(summary != null && summary.state() == EngineState.RUNNING, "the test engine is not running");
			double felt = temperatureAt(helper, TestEngine.PRIMARY.above(3));
			CompatChecks.settle(helper, "create_cold_sweat.beside-engine",
				Double.isFinite(felt) ? null : "beside a running engine the temperature reads " + felt);
		});
	}

	/**
	 * One tank, read from one place while it is empty, holds each of this mod's fuels, and holds lava. The lava shows that the
	 * tank is being felt at all.
	 */
	@GameTest(template = "empty")
	public static void compatCheckColdSweatFuelTank(GameTestHelper helper) {
		if (absent(helper))
			return;
		BlockPos tank = new BlockPos(2, 1, 2);
		BlockPos player = tank.east(2);
		helper.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState());
		helper.runAfterDelay(5, () -> {
			IFluidHandler held = helper.getLevel()
				.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(tank), null);
			helper.assertTrue(held != null, "the tank offers no fluid handler");
			double empty = temperatureAt(helper, player);
			double lava = withFluid(helper, held, Fluids.LAVA, player);
			helper.assertTrue(lava > empty + 1e-3, "a tank of lava should warm, reads " + lava + " against " + empty);
			String wrong = null;
			for (Fluid fuel : new Fluid[] {CEFluids.DIESEL.getSource(), CEFluids.GASOLINE.getSource(),
				CEFluids.ETHANOL.getSource(), CEFluids.PLANT_OIL.getSource()}) {
				double full = withFluid(helper, held, fuel, player);
				if (Math.abs(full - empty) > 1e-3)
					wrong = String.format(Locale.ROOT, "a tank of %s reads %.4f, an empty one %.4f",
						new FluidStack(fuel, 1).getHoverName()
							.getString(),
						full, empty);
			}
			helper.setBlock(tank, Blocks.AIR);
			CompatChecks.settle(helper, "create_cold_sweat.fuel-tank", wrong);
		});
	}

	private static double withFluid(GameTestHelper helper, IFluidHandler tank, Fluid fluid, BlockPos player) {
		int filled = tank.fill(new FluidStack(fluid, 8000), FluidAction.EXECUTE);
		helper.assertTrue(filled == 8000, "the tank took " + filled + " mB of " + fluid);
		double felt = temperatureAt(helper, player);
		tank.drain(8000, FluidAction.EXECUTE);
		return felt;
	}

	/** Cold Sweat's own world temperature at a place, reached by name: this mod never compiles against it. */
	private static double temperatureAt(GameTestHelper helper, BlockPos pos) {
		try {
			return (double) Class.forName("com.momosoftworks.coldsweat.util.world.WorldHelper")
				.getMethod("getTemperatureAt", Level.class, BlockPos.class)
				.invoke(null, helper.getLevel(), helper.absolutePos(pos));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Cold Sweat's temperature could not be read", e);
		}
	}
}
