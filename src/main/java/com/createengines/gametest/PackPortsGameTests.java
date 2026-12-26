package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackPorts;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): where a design meets the world. Fuel goes in through the packed block's fluid
 * capability and reaches the engine's head, a face with no pipe behind it takes nothing once the design has pipes, and the
 * shaft that leaves the design, and its ratio to the crank, are found from the design's own blocks.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackPortsGameTests {

	private static final BlockPos PACK = new BlockPos(12, 2, 2);

	private static CylinderHeadBlockEntity headOf(PackedEngine engine) {
		for (var entity : engine.level()
			.getBlockEntities())
			if (entity instanceof CylinderHeadBlockEntity head)
				return head;
		throw new AssertionError("No head in the pack");
	}

	@GameTest(template = "empty_large", batch = "pack-ports", timeoutTicks = 600)
	public static void fuelPouredIntoAPackReachesItsHead(GameTestHelper helper) {
		helper.setBlock(PACK, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST)
			.setValue(ProperWaterloggedBlock.WATERLOGGED, false));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(PACK);
		IFluidHandler before = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(PACK), Direction.WEST);
		helper.assertTrue(before != null && before.getTanks() == 0, "A pack that has not started holds no tanks");
		pack.pack(PackedEngineGameTests.design(helper), PackSize.HALF);
		helper.runAfterDelay(20, () -> {
			PackedEngine engine = pack.engine();
			helper.assertTrue(engine != null, "The pack should be running");
			CylinderHeadBlockEntity head = headOf(engine);
			FluidStack fuel = head.tank()
				.getFluid()
				.copy();
			helper.assertTrue(!fuel.isEmpty(), "The test engine starts fuelled");
			head.tank()
				.drain(head.tank()
					.getFluidAmount(), FluidAction.EXECUTE);
			helper.assertTrue(head.tank()
				.getFluidAmount() == 0, "The head is emptied");

			// Any face, and the unsided one, since the design has no pipe on its edge
			for (Direction side : new Direction[] { Direction.WEST, Direction.UP, null }) {
				IFluidHandler port = helper.getLevel()
					.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(PACK), side);
				helper.assertTrue(port != null, "The pack has a fluid port on " + side);
				int taken = port.fill(new FluidStack(fuel.getFluid(), 50), FluidAction.EXECUTE);
				helper.assertTrue(taken == 50, "The port on " + side + " takes the fuel, took " + taken);
			}
			helper.assertTrue(head.tank()
				.getFluidAmount() == 150, "The fuel reaches the head: " + head.tank()
					.getFluidAmount());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-ports")
	public static void aPipeOnTheEdgeMakesThatFaceTheInlet(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		// A new pipe is open on every side; this one runs east to west only
		BlockState pipe = AllBlocks.FLUID_PIPE.getDefaultState();
		for (Direction side : Direction.values())
			pipe = pipe.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), side.getAxis() == Direction.Axis.X);
		// Placed without neighbour updates, which would close a pipe that has nothing to join
		helper.getLevel()
			.setBlock(at, pipe, 2 | 16);
		PackPorts ports = PackPorts.find(helper.getLevel(), List.of(at), Map.of(), Set.of(), Set.of());
		helper.assertTrue(ports.inlets()
			.equals(Set.of(Direction.EAST, Direction.WEST)), "Only the faces the pipe opens towards: " + ports.inlets());
		helper.assertTrue(ports.output() == null && ports.ratio() == 1, "A design with no shaft offers the crank's speed");
		helper.assertFalse(ports.takesFuelOn(Direction.UP), "A closed face takes no fuel");
		helper.assertTrue(ports.takesFuelOn(null), "The unsided capability always asks the pack");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-ports")
	public static void aDesignWithNoPipeTakesFluidOnEveryFace(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		helper.getLevel()
			.setBlock(at, TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()), 3);
		PackPorts ports = PackPorts.find(helper.getLevel(), List.of(at), Map.of(at, 1f), Set.of(at), Set.of(at));
		helper.assertTrue(ports.inlets()
			.size() == 6, "With no pipe the casing takes fluid on every face: " + ports.inlets());
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-ports")
	public static void theShaftAtTheEndOfTheGearTrainIsTheOutput(GameTestHelper helper) {
		BlockPos crank = helper.absolutePos(new BlockPos(2, 2, 2));
		BlockPos cam = crank.east();
		BlockPos end = crank.east(2);
		BlockState shaft = TestEngine.axisX(AllBlocks.SHAFT.getDefaultState());
		for (BlockPos pos : List.of(crank, cam, end))
			helper.getLevel()
				.setBlock(pos, shaft, 3);

		// Nothing off the train: the crank's own end, and the cam (a member, at the other edge) is never the output
		PackPorts alone = PackPorts.find(helper.getLevel(), List.of(crank, cam), Map.of(crank, 1f, cam, 0.5f), Set.of(crank),
			Set.of(crank, cam));
		helper.assertTrue(crank.equals(alone.output()) && alone.face() == Direction.WEST && alone.ratio() == 1,
			"The crank's end is the output: " + alone);

		PackPorts geared = PackPorts.find(helper.getLevel(), List.of(crank, cam, end), Map.of(crank, 1f, cam, 0.5f, end, -0.5f),
			Set.of(crank), Set.of(crank, cam));
		helper.assertTrue(end.equals(geared.output()) && geared.face() == Direction.EAST,
			"A shaft off the train beats the crank's end: " + geared);
		helper.assertTrue(geared.ratio() == -0.5f, "Its ratio to the crank is the speed it is offered at: " + geared.ratio());
		helper.succeed();
	}

	/** The common build: a shaft and a flywheel out of the crank, which the engine counts as its own parts. */
	@GameTest(template = "empty", batch = "pack-ports")
	public static void aFlywheelOnTheCranksEndIsWhereThePacksShaftLeaves(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(new BlockPos(6, 2, 2), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		helper.setBlock(new BlockPos(7, 2, 2), TestEngine.axisX(AllBlocks.FLYWHEEL.getDefaultState()));
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		PackCasing casing = PackedEngine.casing(helper.getLevel(), PackedDesign.capture(helper.getLevel(), blocks), PackSize.HALF);
		helper.assertTrue(casing.face() == Direction.EAST && casing.shaft()
			.getX() == casing.cells()
				.getX() - 1,
			"The shaft leaves through the flywheel's end: " + casing);
		helper.succeed();
	}
}
