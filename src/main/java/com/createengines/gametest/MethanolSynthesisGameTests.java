package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.refinery.BedLink;
import com.createengines.content.refinery.CatalystSectionBlock;
import com.createengines.content.refinery.ColumnPortBlockEntity;
import com.createengines.content.refinery.RefiningColumns;
import com.createengines.content.refinery.RefiningRecipe;
import com.createengines.engine.sim.Heat;
import com.createengines.engine.sim.RefiningColumn;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CENitrousBlocks;
import com.createengines.registry.CERefineryBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The methanol synthesis route: wood liquor in a superheated column that holds a Catalyst Section and a turning Compression Condenser. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class MethanolSynthesisGameTests {

	private static final int BASE_Y = 2;
	private static final BlockPos REBOILER = new BlockPos(1, BASE_Y, 1);
	private static final BlockPos TOP = new BlockPos(1, BASE_Y + 3, 1);
	private static final BlockPos BED = new BlockPos(1, BASE_Y + 1, 1);
	private static final BlockPos CONDENSER = new BlockPos(2, BASE_Y + 3, 1);
	private static final int LIQUOR = 800;

	private static FluidStack liquor(int amount) {
		return new FluidStack((net.minecraft.world.level.material.Fluid) CEFluids.WOOD_LIQUOR.getSource(), amount);
	}

	@GameTest(template = "empty")
	public static void liquorHasASynthesisRouteOnlyAtSuperheatWithCompressionAndABed(GameTestHelper helper) {
		var found = RefiningRecipe.find(helper.getLevel(), liquor(1000), Heat.SUPERHEATED);
		helper.assertTrue(found.isPresent(), "a superheated base has a route for wood liquor");
		RefiningRecipe recipe = found.get()
			.value();
		helper.assertTrue(recipe.compression() && recipe.bed() && recipe.catalyst() == null, "compression and a bed, no catalyst item");
		helper.assertTrue(RefiningRecipe.find(helper.getLevel(), liquor(1000), Heat.HEATED)
			.isEmpty(), "a merely heated base has none");
		helper.succeed();
	}

	private static void column(GameTestHelper helper, boolean bed, boolean turning) {
		for (int y = 0; y < 4; y++)
			helper.setBlock(new BlockPos(1, BASE_Y + y, 1), switch (y) {
				case 0 -> CEBlocks.REBOILER.getDefaultState();
				case 3 -> CEBlocks.CONDENSER.getDefaultState();
				case 1 -> bed ? CERefineryBlocks.CATALYST_SECTION.getDefaultState() : CEBlocks.COLUMN_SECTION.getDefaultState();
				default -> CEBlocks.COLUMN_SECTION.getDefaultState();
			});
		helper.setBlock(new BlockPos(1, 1, 1), CEBlocks.HEAT_EXCHANGER.getDefaultState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SEETHING));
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
			.fill(liquor(LIQUOR), IFluidHandler.FluidAction.EXECUTE));
	}

	private static IFluidHandler top(GameTestHelper helper) {
		return helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(TOP), Direction.UP);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aColumnWithABedAndATurningCondenserMakesMethanolFromLiquor(GameTestHelper helper) {
		column(helper, true, true);
		helper.succeedWhen(() -> {
			FluidStack made = top(helper)
				.getFluidInTank(0);
			helper.assertTrue(FluidStack.isSameFluid(made, new FluidStack((net.minecraft.world.level.material.Fluid) CEFluids.METHANOL.getSource(), 1)) && made.getAmount() >= 5, "the column should hold methanol, holds " + made);
		});
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aColumnWithNoCatalystSectionMakesNothingAndKeepsItsLiquor(GameTestHelper helper) {
		column(helper, false, true);
		helper.runAfterDelay(300, () -> {
			ColumnPortBlockEntity controller = (ColumnPortBlockEntity) helper.getBlockEntity(REBOILER);
			helper.assertTrue(top(helper)
				.getFluidInTank(0)
				.isEmpty(), "with no bed the column makes nothing");
			helper.assertTrue(controller.feedTank()
				.getFluidAmount() == LIQUOR, "and none of the liquor is used: " + controller.feedTank()
					.getFluidAmount());
			helper.assertTrue(controller.limit() == RefiningColumn.Limit.NO_BED, "it says why: " + controller.limit());
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void feedWearsABedOnlyInTheWearModeAndSpentOnesStopWorking(GameTestHelper helper) {
		column(helper, true, false);
		helper.runAfterDelay(5, () -> {
			var level = helper.getLevel();
			var shape = RefiningColumns.scan(level, helper.absolutePos(REBOILER));
			BedLink link = new BedLink();
			boolean was = Tuning.wearMode;
			try {
				Tuning.wearMode = false;
				link.pass(level, shape, BedLink.FEED_PER_STEP * 3);
				helper.assertTrue(helper.getBlockState(BED)
					.getValue(CatalystSectionBlock.WEAR) == 0, "out of the wear mode a bed never wears");
				Tuning.wearMode = true;
				link.pass(level, shape, BedLink.FEED_PER_STEP);
				helper.assertTrue(helper.getBlockState(BED)
					.getValue(CatalystSectionBlock.WEAR) == 1, "a step of feed is a step of wear");
				link.pass(level, shape, BedLink.FEED_PER_STEP * 5);
				helper.assertTrue(helper.getBlockState(BED)
					.getValue(CatalystSectionBlock.WEAR) == CatalystSectionBlock.SPENT, "wear stops at spent");
				helper.assertFalse(link.ready(level, shape), "a spent bed no longer catalyses");
			} finally {
				Tuning.wearMode = was;
			}
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void aZincIngotRepacksOneStepOfWear(GameTestHelper helper) {
		helper.setBlock(BED, CERefineryBlocks.CATALYST_SECTION.getDefaultState()
			.setValue(CatalystSectionBlock.WEAR, 2));
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack zinc = new ItemStack(AllItems.ZINC_INGOT.get(), 2);
		BlockState state = helper.getBlockState(BED);
		player.setItemInHand(InteractionHand.MAIN_HAND, zinc);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(BED)), Direction.UP, helper.absolutePos(BED), false);
		state.useItemOn(zinc, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
		helper.assertTrue(helper.getBlockState(BED)
			.getValue(CatalystSectionBlock.WEAR) == 1, "one ingot takes one step off");
		helper.assertTrue(zinc.getCount() == 1, "and is used up: " + zinc.getCount());
		helper.succeed();
	}
}
