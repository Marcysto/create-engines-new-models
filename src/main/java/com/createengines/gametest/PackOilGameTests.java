package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.jerrycan.JerryCanItem;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Oil and coolant at a packed engine: they go in on every face, used oil is all that a pump draws back out, and a bucket or
 * can pours them by hand, however the design's fuel pipe was laid.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackOilGameTests {

	private static final BlockPos PACK = new BlockPos(12, 2, 2);
	/** Against the first crankshaft block, out of the way of the cam drive. */
	private static final BlockPos SUMP = TestEngine.PRIMARY.south();
	/** On top of the head, so that the top is the one face of the pack that takes fuel. */
	private static final BlockPos FUEL_PIPE = TestEngine.HEAD.above();

	/** The test engine, fuelled and dry of oil, with a pan against its crank and a fuel pipe standing on its head. */
	private static PackedDesign design(GameTestHelper helper, int usedOil) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true, false);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(SUMP, CEBlocks.SUMP.getDefaultState());
		BlockState pipe = AllBlocks.FLUID_PIPE.getDefaultState();
		for (Direction side : Direction.values())
			pipe = pipe.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), side.getAxis() == Direction.Axis.Y);
		// Placed without neighbour updates, which would close the end that has nothing to join
		helper.getLevel()
			.setBlock(helper.absolutePos(FUEL_PIPE), pipe, 2 | 16);
		if (usedOil > 0)
			((SumpBlockEntity) helper.getBlockEntity(SUMP)).usedTank()
				.fill(fluid(CEFluids.USED_OIL.get()
					.getSource(), usedOil), FluidAction.EXECUTE);
		return PackStoresGameTests.capture(helper);
	}

	private static FluidStack fluid(net.minecraft.world.level.material.Fluid fluid, int amount) {
		return new FluidStack(fluid, amount);
	}

	private static FluidStack oil(int amount) {
		return fluid(CEFluids.ENGINE_OIL.get()
			.getSource(), amount);
	}

	private static FluidStack diesel(int amount) {
		return PackStoresGameTests.diesel(amount);
	}

	/** A fluid stack as a failed assertion names it. */
	private static String said(FluidStack stack) {
		return stack.getAmount() + " " + BuiltInRegistries.FLUID.getKey(stack.getFluid());
	}

	private static PackedEngineBlockEntity pack(GameTestHelper helper, PackedDesign design) {
		helper.setBlock(PACK, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(PACK);
		pack.pack(design, PackSize.HALF);
		return pack;
	}

	private static IFluidHandler port(GameTestHelper helper, BlockPos at, Direction side) {
		return helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at), side);
	}

	/** The pan of the running pack. */
	private static SumpBlockEntity pan(PackedEngine engine) {
		return PackStoresGameTests.inPack(engine, SumpBlockEntity.class);
	}

	private static CylinderHeadBlockEntity head(PackedEngine engine) {
		return PackStoresGameTests.inPack(engine, CylinderHeadBlockEntity.class);
	}

	private static int oilIn(PackedEngine engine) {
		int held = 0;
		IFluidHandler all = engine.fluids();
		for (int tank = 0; tank < all.getTanks(); tank++)
			if (CEFluids.isEngineOil(all.getFluidInTank(tank)))
				held += all.getFluidInTank(tank)
					.getAmount();
		return held;
	}

	@GameTest(template = "empty_large", batch = "pack-oil", timeoutTicks = 100)
	public static void oilAndCoolantGoInOnEveryFaceAndFuelOnlyByItsPipe(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper, design(helper, 0));
		helper.runAfterDelay(10, () -> {
			PackedEngine engine = pack.engine();
			helper.assertTrue(engine != null && !engine.ports()
				.takesFuelOn(Direction.NORTH) && engine.ports()
					.takesFuelOn(Direction.UP), "The pipe on the head should make the top the one fuel face: " + engine);
			// Room for the fuel to go to, so that a refusal is the face's and not a full tank's
			head(engine).tank()
				.drain(100, FluidAction.EXECUTE);

			int before = oilIn(engine);
			for (Direction side : new Direction[] { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.DOWN,
				Direction.UP }) {
				IFluidHandler port = port(helper, PACK, side);
				helper.assertTrue(port.fill(oil(20), FluidAction.EXECUTE) == 20, "Oil should go in on " + side);
				helper.assertTrue(port.fill(fluid(Fluids.WATER, 10), FluidAction.EXECUTE) == 10,
					"Coolant should go in on " + side);
			}
			helper.assertTrue(oilIn(engine) - before == 100, "The oil should be in the engine: " + (oilIn(engine) - before));
			helper.assertTrue(pan(engine).coolantTank()
				.getFluidAmount() == 50, "and the water in the pan's coolant tank");

			helper.assertTrue(port(helper, PACK, Direction.NORTH).fill(diesel(20), FluidAction.EXECUTE) == 0,
				"A face away from the fuel pipe takes no fuel");
			helper.assertTrue(!port(helper, PACK, Direction.NORTH).isFluidValid(0, diesel(20)), "and says so");
			helper.assertTrue(port(helper, PACK, Direction.UP).fill(diesel(20), FluidAction.EXECUTE) == 20,
				"The pipe's face still takes it");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-oil", timeoutTicks = 100)
	public static void aPumpDrawsUsedOilFromAPackAndNothingElse(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper, design(helper, 300));
		helper.runAfterDelay(10, () -> {
			PackedEngine engine = pack.engine();
			helper.assertTrue(engine != null, "The pack should be running");
			port(helper, PACK, Direction.WEST).fill(oil(100), FluidAction.EXECUTE);
			int fuel = head(engine).tank()
				.getFluidAmount();
			helper.assertTrue(fuel > 0, "The head holds fuel to be left alone");
			FluidStack offered = port(helper, PACK, Direction.NORTH).drain(1000, FluidAction.SIMULATE);
			helper.assertTrue(CEFluids.isUsedOil(offered),
				"A face away from the fuel pipe should give the used oil: " + said(offered));
			// The fuel pipe's own face, where a pump was handed the head's fuel before any used oil
			IFluidHandler port = port(helper, PACK, Direction.UP);
			helper.assertTrue(port.drain(diesel(100), FluidAction.EXECUTE)
				.isEmpty(), "Asking for the fuel gets nothing");
			helper.assertTrue(port.drain(oil(100), FluidAction.EXECUTE)
				.isEmpty(), "Asking for the oil gets nothing");

			FluidStack drawn = port.drain(1000, FluidAction.EXECUTE);
			helper.assertTrue(CEFluids.isUsedOil(drawn) && drawn.getAmount() == 300,
				"A pump should get the used oil: " + said(drawn));
			helper.assertTrue(port.drain(1000, FluidAction.EXECUTE)
				.isEmpty(), "and then nothing, never the fuel or oil the engine lives on");
			helper.assertTrue(pan(engine).usedTank()
				.isEmpty() && head(engine).tank()
					.getFluidAmount() == fuel, "The fuel stayed in the head");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-oil", timeoutTicks = 100)
	public static void aCanPoursAndDrawsByHandAtAnyCellOfAPack(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper, design(helper, 300));
		helper.runAfterDelay(10, () -> {
			PackedEngine engine = pack.engine();
			helper.assertTrue(engine != null, "The pack should be running");
			BlockPos cell = cell(helper, pack);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			int before = oilIn(engine);
			// A bucket goes in whole or not at all, so it is poured first, into the empty pan
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CEFluids.ENGINE_OIL.get()
				.getBucket()));
			helper.useBlock(cell, player);
			helper.assertTrue(player.getMainHandItem()
				.is(Items.BUCKET) && oilIn(engine) - before == 1000, "The oil bucket should have poured in");
			before = oilIn(engine);
			for (BlockPos at : new BlockPos[] { PACK, cell }) {
				ItemStack can = CEItems.JERRY_CAN.asStack();
				JerryCanItem.handler(can)
					.fill(oil(100), FluidAction.EXECUTE);
				player.setItemInHand(InteractionHand.MAIN_HAND, can);
				helper.useBlock(at, player);
				helper.assertTrue(JerryCanItem.contents(player.getMainHandItem())
					.isEmpty(), "The can should have poured into " + at);
			}
			helper.assertTrue(oilIn(engine) - before == 200, "Both cans are in the engine: " + (oilIn(engine) - before));

			player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.JERRY_CAN.asStack());
			helper.useBlock(cell, player);
			FluidStack held = JerryCanItem.contents(player.getMainHandItem());
			helper.assertTrue(CEFluids.isUsedOil(held) && held.getAmount() == 300,
				"An empty can takes the used oil: " + held.getAmount());
			helper.succeed();
		});
	}

	/** A cell of the pack's casing that is not the pack's own block. */
	private static BlockPos cell(GameTestHelper helper, PackedEngineBlockEntity pack) {
		for (Direction side : Direction.values()) {
			BlockPos at = PACK.relative(side);
			if (pack.isPart(helper.absolutePos(at)))
				return at;
		}
		throw new AssertionError("The pack of this design should be more than one block");
	}
}
