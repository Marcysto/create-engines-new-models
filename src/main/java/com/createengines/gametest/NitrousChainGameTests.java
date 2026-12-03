package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.condenser.CompressionCondenserBlockEntity;
import com.createengines.content.refinery.ColumnPortBlockEntity;
import com.createengines.content.refinery.RefiningRecipe;
import com.createengines.engine.sim.Heat;
import com.createengines.engine.sim.RefiningColumn;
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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The way liquid nitrous oxide is made: the recipes of the chain, and a column that needs a Compression Condenser to run it. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class NitrousChainGameTests {

	private static final int BASE_Y = 2;
	private static final BlockPos REBOILER = new BlockPos(1, BASE_Y, 1);
	private static final BlockPos TOP = new BlockPos(1, BASE_Y + 3, 1);
	private static final BlockPos CONDENSER = new BlockPos(2, BASE_Y + 3, 1);
	private static final int SOLUTION = 800;

	private static FluidStack solution(int amount) {
		return new FluidStack((net.minecraft.world.level.material.Fluid) CEFluids.NITRE_SOLUTION.getSource(), amount);
	}

	private static boolean hasRecipe(GameTestHelper helper, String id) {
		return helper.getLevel()
			.getRecipeManager()
			.byKey(ResourceLocation.fromNamespaceAndPath(CreateEngines.MOD_ID, id))
			.isPresent();
	}

	@GameTest(template = "empty")
	public static void everyStepOfTheChainHasARecipe(GameTestHelper helper) {
		for (String id : new String[] {"mixing/compost_cake", "splashing/nitre", "mixing/nitre_solution", "refining/nitrous_oxide",
			"compression_condenser", "nitrous_vaporiser"})
			helper.assertTrue(hasRecipe(helper, id), "the recipe " + id + " should load");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void nitreSolutionRefinesToLiquidNitrousOnlyWithCompression(GameTestHelper helper) {
		var found = RefiningRecipe.find(helper.getLevel(), solution(1000), Heat.HEATED);
		helper.assertTrue(found.isPresent(), "a heated base should have a route for nitre solution");
		RefiningRecipe recipe = found.get()
			.value();
		helper.assertTrue(recipe.compression(), "the route needs a Compression Condenser");
		helper.assertTrue(CEFluids.isNitrous(recipe.product()) && recipe.product()
			.getAmount() == 250 && recipe.feed()
				.amount() == 1000, "1000 mB of solution makes 250 mB of liquid nitrous oxide: " + recipe.product());
		helper.assertTrue(recipe.speed() == 0.5 && recipe.catalyst() == null, "slow, and no catalyst item");
		helper.assertTrue(RefiningRecipe.find(helper.getLevel(), solution(1000), Heat.NONE)
			.isEmpty(), "a cold base has no route for it");
		helper.assertTrue(RefiningRecipe.find(helper.getLevel(), new FluidStack((net.minecraft.world.level.material.Fluid) Fluids.WATER, 1000), Heat.HEATED)
			.filter(r -> r.value()
				.compression())
			.isEmpty(), "no other feed takes the compression route");
		helper.succeed();
	}

	private static void column(GameTestHelper helper, boolean turning) {
		for (int y = 0; y < 4; y++)
			helper.setBlock(new BlockPos(1, BASE_Y + y, 1), switch (y) {
				case 0 -> CEBlocks.REBOILER.getDefaultState();
				case 3 -> CEBlocks.CONDENSER.getDefaultState();
				default -> CEBlocks.COLUMN_SECTION.getDefaultState();
			});
		helper.setBlock(new BlockPos(1, 1, 1), CEBlocks.HEAT_EXCHANGER.getDefaultState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED));
		helper.setBlock(CONDENSER, CENitrousBlocks.COMPRESSION_CONDENSER.getDefaultState()
			.setValue(RotatedPillarKineticBlock.AXIS, Axis.Z));
		if (turning) {
			BlockPos motor = CONDENSER.south();
			helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(CreativeMotorBlock.FACING, Direction.NORTH));
			CreativeMotorBlockEntity be = helper.getBlockEntity(motor);
			be.generatedSpeed.setValue(64);
		}
		helper.runAfterDelay(15, () -> helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(REBOILER), Direction.UP)
			.fill(solution(SOLUTION), IFluidHandler.FluidAction.EXECUTE));
	}

	private static IFluidHandler top(GameTestHelper helper) {
		return helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(TOP), Direction.UP);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aColumnWithATurningCondenserMakesLiquidNitrousAndLoadsItsShaft(GameTestHelper helper) {
		column(helper, true);
		helper.succeedWhen(() -> {
			FluidStack made = top(helper)
				.getFluidInTank(0);
			helper.assertTrue(CEFluids.isNitrous(made) && made.getAmount() >= 5, "the column should hold liquid nitrous oxide, holds " + made);
			CompressionCondenserBlockEntity condenser = helper.getBlockEntity(CONDENSER);
			helper.assertTrue(condenser.working(), "the condenser should be loading its shaft while it compresses");
			helper.assertTrue(condenser.calculateStressApplied() == CompressionCondenserBlockEntity.STRESS, "at 4 SU per RPM");
		});
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aColumnWithNoTurningCondenserMakesNothingAndKeepsItsSolution(GameTestHelper helper) {
		column(helper, false);
		helper.runAfterDelay(300, () -> {
			ColumnPortBlockEntity controller = (ColumnPortBlockEntity) helper.getBlockEntity(REBOILER);
			helper.assertTrue(top(helper)
				.getFluidInTank(0)
				.isEmpty(), "with nothing turning the condenser the column makes nothing");
			helper.assertTrue(controller.feedTank()
				.getFluidAmount() == SOLUTION, "and none of the solution is used: " + controller.feedTank()
					.getFluidAmount());
			helper.assertTrue(controller.limit() == RefiningColumn.Limit.NO_COMPRESSION, "it says why: " + controller.limit());
			helper.succeed();
		});
	}
}
