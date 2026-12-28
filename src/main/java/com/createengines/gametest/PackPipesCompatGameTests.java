package com.createengines.gametest;

import static com.createengines.gametest.PackStoresGameTests.diesel;
import static com.createengines.gametest.PackStoresGameTests.inPack;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A packed engine on a line of pipes under Create: Pipes'n Physics, which moves fluid by gravity ({@code PipesNPhysicsCompat}):
 * the pack fills as any tank would, however full its oil and coolant are, and nothing runs back out of it but its used oil,
 * underneath. No run loads the mod, so these only pass over: to run them, put its jar (3.4.0 was run) in a GameTest run's mods
 * folder.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackPipesCompatGameTests {

	private static final String MOD = "pipesnphysics";

	/** The casing's lowest corner; the test engine at half size is four cells east of it, two up and two south. */
	private static final BlockPos PACK = PackUnpackGameTests.PACK;
	/** The first cell past the casing's east end. */
	private static final BlockPos EAST = PACK.east(4);

	/** A pack of the test engine with a dry head and its oil in: no pipes in the design, so every face is an inlet. */
	private static PackedEngineBlockEntity pack(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		PackStoresGameTests.headIn(helper, TestEngine.HEAD)
			.tank()
			.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		PackedDesign design = PackStoresGameTests.capture(helper);
		return PackUnpackGameTests.standingPack(helper, design, PackSize.HALF);
	}

	static void pipe(GameTestHelper helper, BlockPos at, Direction.Axis axis) {
		BlockState pipe = AllBlocks.FLUID_PIPE.getDefaultState();
		for (Direction side : Direction.values())
			pipe = pipe.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), side.getAxis() == axis);
		// Placed without neighbour updates, which would close an end that has nothing to join yet
		helper.getLevel()
			.setBlock(helper.absolutePos(at), pipe, 2 | 16);
	}

	static FluidTankBlockEntity tank(GameTestHelper helper, BlockPos at, int fuel) {
		helper.setBlock(at, AllBlocks.FLUID_TANK.getDefaultState());
		FluidTankBlockEntity tank = (FluidTankBlockEntity) helper.getBlockEntity(at);
		if (fuel > 0)
			tank.getTankInventory()
				.fill(diesel(fuel), FluidAction.EXECUTE);
		return tank;
	}

	/** A turning pump east of the casing, pushing {@code towards} (east or west), between two pipes. */
	static void pump(GameTestHelper helper, BlockPos at, Direction towards) {
		pipe(helper, at.west(), Direction.Axis.X);
		pipe(helper, at.east(), Direction.Axis.X);
		helper.setBlock(at, AllBlocks.MECHANICAL_PUMP.getDefaultState()
			.setValue(PumpBlock.FACING, towards));
		helper.setBlock(at.north(), AllBlocks.COGWHEEL.getDefaultState()
			.setValue(CogWheelBlock.AXIS, Direction.Axis.X));
		helper.setBlock(at.north()
			.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		((CreativeMotorBlockEntity) helper.getBlockEntity(at.north()
			.west())).generatedSpeed.setValue(128);
	}

	/** What the pack's engine holds, tank by tank. */
	private static java.util.List<FluidStack> held(PackedEngineBlockEntity pack) {
		IFluidHandler tanks = pack.engine()
			.fluids();
		java.util.List<FluidStack> held = new java.util.ArrayList<>();
		for (int i = 0; i < tanks.getTanks(); i++)
			held.add(tanks.getFluidInTank(i)
				.copy());
		return held;
	}

	private static boolean same(java.util.List<FluidStack> now, java.util.List<FluidStack> then) {
		if (now.size() != then.size())
			return false;
		for (int i = 0; i < now.size(); i++)
			// Fluid and amount: what both this version and the 1.20.1 one can ask a stack
			if (now.get(i)
				.getFluid() != then.get(i)
					.getFluid()
				|| now.get(i)
					.getAmount() != then.get(i)
						.getAmount())
				return false;
		return true;
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsNothingDrainsOutOfAPack(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		PackedEngineBlockEntity pack = pack(helper);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(pack.fluidCapability(null)
				.fill(diesel(100), FluidAction.EXECUTE) == 100, "The pack takes fuel");
			java.util.List<FluidStack> before = held(pack);
			FluidTankBlockEntity below = tank(helper, PACK.below(2), 0);
			pipe(helper, PACK.below(), Direction.Axis.Y);
			FluidTankBlockEntity level = tank(helper, EAST.east(), 0);
			pipe(helper, EAST, Direction.Axis.X);
			helper.runAfterDelay(100, () -> {
				helper.assertTrue(below.getTankInventory()
					.isEmpty(), "Nothing runs down out of the pack: " + below.getTankInventory()
						.getFluidAmount());
				helper.assertTrue(level.getTankInventory()
					.isEmpty(), "Nothing runs out into a tank beside it: " + level.getTankInventory()
						.getFluidAmount());
				helper.assertTrue(same(held(pack), before), "The pack holds what it held: " + held(pack));
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsATankBesideAPackFillsIt(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		PackedEngineBlockEntity pack = pack(helper);
		helper.runAfterDelay(10, () -> {
			FluidTankBlockEntity supply = tank(helper, EAST.east(), 8000);
			pipe(helper, EAST, Direction.Axis.X);
			helper.runAfterDelay(100, () -> {
				var head = inPack(pack.engine(), CylinderHeadBlockEntity.class).tank();
				helper.assertTrue(head.getFluidAmount() == head.getCapacity(),
					"The head is full, for all the oil the pack holds: " + head.getFluidAmount());
				helper.assertTrue(supply.getTankInventory()
					.getFluidAmount() > 6000, "The rest stays in the tank or its pipe: " + supply.getTankInventory()
						.getFluidAmount());
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsAPumpFillsAPack(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		PackedEngineBlockEntity pack = pack(helper);
		helper.runAfterDelay(10, () -> {
			tank(helper, EAST.east(3), 8000);
			pump(helper, EAST.east(), Direction.WEST);
			helper.runAfterDelay(100, () -> {
				var head = inPack(pack.engine(), CylinderHeadBlockEntity.class).tank();
				helper.assertTrue(head.getFluidAmount() == head.getCapacity(), "The pump filled the head: " + head.getFluidAmount());
				helper.succeed();
			});
		});
	}

	/** As {@link #pack}, with a pan against its crank holding 300 mB of used oil. */
	private static PackedEngineBlockEntity packWithUsedOil(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		PackStoresGameTests.headIn(helper, TestEngine.HEAD)
			.tank()
			.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		BlockPos pan = TestEngine.PRIMARY.south();
		helper.setBlock(pan, CEBlocks.SUMP.getDefaultState());
		((SumpBlockEntity) helper.getBlockEntity(pan)).usedTank()
			.fill(new FluidStack(CEFluids.USED_OIL.get()
				.getSource(), 300), FluidAction.EXECUTE);
		return PackUnpackGameTests.standingPack(helper, PackStoresGameTests.capture(helper), PackSize.HALF);
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsUsedOilLeavesAFuelLineAlone(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		PackedEngineBlockEntity pack = packWithUsedOil(helper);
		helper.runAfterDelay(10, () -> {
			tank(helper, EAST.east(), 8000);
			pipe(helper, EAST, Direction.Axis.X);
			helper.runAfterDelay(100, () -> {
				var head = inPack(pack.engine(), CylinderHeadBlockEntity.class).tank();
				helper.assertTrue(head.getFluidAmount() == head.getCapacity(),
					"The line fills the head, used oil or none: " + head.getFluidAmount());
				helper.assertTrue(inPack(pack.engine(), SumpBlockEntity.class).usedTank()
					.getFluidAmount() == 300, "and the used oil stays in the pan");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsAPumpDrawsUsedOilFromAPacksSide(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		PackedEngineBlockEntity pack = packWithUsedOil(helper);
		helper.runAfterDelay(10, () -> {
			FluidTankBlockEntity drawn = tank(helper, EAST.east(3), 0);
			pump(helper, EAST.east(), Direction.EAST);
			helper.runAfterDelay(150, () -> {
				helper.assertTrue(CEFluids.isUsedOil(drawn.getTankInventory()
					.getFluid()) && drawn.getTankInventory()
						.getFluidAmount() > 0, "The pump got used oil: " + drawn.getTankInventory()
							.getFluidAmount());
				helper.assertTrue(inPack(pack.engine(), SumpBlockEntity.class).usedTank()
					.isEmpty(), "and emptied the pan of it");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsUsedOilDrainsFromBelow(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		PackedEngineBlockEntity pack = packWithUsedOil(helper);
		helper.runAfterDelay(10, () -> {
			FluidTankBlockEntity below = tank(helper, PACK.below(2), 0);
			pipe(helper, PACK.below(), Direction.Axis.Y);
			helper.runAfterDelay(100, () -> {
				helper.assertTrue(CEFluids.isUsedOil(below.getTankInventory()
					.getFluid()) && below.getTankInventory()
						.getFluidAmount() == 300, "The used oil runs out underneath: " + below.getTankInventory()
							.getFluidAmount());
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsAPumpDrawsNothingFromAPack(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		PackedEngineBlockEntity pack = pack(helper);
		helper.runAfterDelay(10, () -> {
			pack.fluidCapability(null)
				.fill(diesel(1000), FluidAction.EXECUTE);
			java.util.List<FluidStack> before = held(pack);
			FluidTankBlockEntity drawn = tank(helper, EAST.east(3), 0);
			pump(helper, EAST.east(), Direction.EAST);
			helper.runAfterDelay(100, () -> {
				helper.assertTrue(drawn.getTankInventory()
					.isEmpty(), "The pump got nothing out: " + drawn.getTankInventory()
						.getFluidAmount());
				helper.assertTrue(same(held(pack), before), "The pack holds what it held: " + held(pack));
				helper.succeed();
			});
		});
	}
}
