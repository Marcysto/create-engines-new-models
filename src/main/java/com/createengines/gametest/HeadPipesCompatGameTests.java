package com.createengines.gametest;

import static com.createengines.gametest.PackPipesCompatGameTests.pipe;
import static com.createengines.gametest.PackPipesCompatGameTests.pump;
import static com.createengines.gametest.PackPipesCompatGameTests.tank;
import static com.createengines.gametest.PackStoresGameTests.diesel;
import static com.createengines.gametest.PackStoresGameTests.headIn;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.head.GalleryMember;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Cylinder heads and rotor housings standing in the world, on pipes under Create: Pipes'n Physics ({@code PipesNPhysicsCompat}):
 * they fill as any tank would and nothing runs back out of them. All but the first only pass over without the mod; to run
 * them, put its jar (3.4.0 was run) in a GameTest run's mods folder.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class HeadPipesCompatGameTests {

	private static final String MOD = "pipesnphysics";

	private static FluidStack oil(int amount) {
		return new FluidStack(CEFluids.ENGINE_OIL.get()
			.getSource(), amount);
	}

	/** The test engine, not turning, with 250 mB of diesel and of oil in its head. */
	private static CylinderHeadBlockEntity stoppedEngine(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		return headIn(helper, TestEngine.HEAD);
	}

	/** A pipe joining two of its sides, placed without neighbour updates, which would close an end with nothing to join. */
	private static void bend(GameTestHelper helper, BlockPos at, Direction one, Direction other) {
		BlockState pipe = AllBlocks.FLUID_PIPE.getDefaultState();
		for (Direction side : Direction.values())
			pipe = pipe.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), side == one || side == other);
		helper.getLevel()
			.setBlock(helper.absolutePos(at), pipe, 2 | 16);
	}

	/** Pipes draw nothing under the mod and whatever is there without it; asking with no side is the same either way. */
	@GameTest(template = "empty", timeoutTicks = 100)
	public static void underPipesPhysicsOnlyAHeadsSidesAreShut(GameTestHelper helper) {
		boolean shut = ModList.get()
			.isLoaded(MOD);
		BlockPos at = new BlockPos(4, 2, 3);
		for (Block block : List.of(CEBlocks.CYLINDER_HEAD.get(), CEBlocks.PRECISION_CYLINDER_HEAD.get(),
			CEBlocks.ROTOR_HOUSING.get())) {
			helper.setBlock(at, block.defaultBlockState());
			for (Direction side : Direction.values()) {
				IFluidHandler face = helper.getLevel()
					.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at), side);
				face.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
				helper.assertTrue(face.fill(oil(100), FluidAction.EXECUTE) == 100, side + " takes oil");
				boolean drawn = !face.drain(oil(1), FluidAction.SIMULATE)
					.isEmpty() && !face.drain(1, FluidAction.SIMULATE)
						.isEmpty();
				helper.assertTrue(drawn != shut, block + " " + side + " gives oil back: " + drawn);
				IFluidHandler hand = helper.getLevel()
					.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at), null);
				helper.assertTrue(!hand.drain(Integer.MAX_VALUE, FluidAction.EXECUTE)
					.isEmpty(), "With no side it gives its oil");
			}
			helper.setBlock(at, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsNothingRunsOutOfAHead(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		List<Block> blocks = List.of(CEBlocks.CYLINDER_HEAD.get(), CEBlocks.PRECISION_CYLINDER_HEAD.get(),
			CEBlocks.ROTOR_HOUSING.get());
		// Each block twice: dry of fuel, where it was the oil that left, and holding both
		Map<BlockPos, Integer> fuelled = new LinkedHashMap<>();
		for (int i = 0; i < blocks.size(); i++)
			for (int fuel : new int[] { 0, 250 }) {
				BlockPos at = new BlockPos(2 + 6 * i, 4, fuel == 0 ? 4 : 10);
				fuelled.put(at, fuel);
				helper.setBlock(at, blocks.get(i)
					.defaultBlockState());
				GalleryMember member = (GalleryMember) helper.getBlockEntity(at);
				if (fuel > 0)
					member.tank()
						.fill(diesel(fuel), FluidAction.EXECUTE);
				member.oilTank()
					.fill(oil(250), FluidAction.EXECUTE);
				// An empty tank beside it, and one a block lower
				tank(helper, at.west(2), 0);
				pipe(helper, at.west(), Direction.Axis.X);
				tank(helper, at.east()
					.below(), 0);
				bend(helper, at.east(), Direction.WEST, Direction.DOWN);
			}
		helper.runAfterDelay(100, () -> {
			fuelled.forEach((at, fuel) -> {
				GalleryMember member = (GalleryMember) helper.getBlockEntity(at);
				helper.assertTrue(member.oilTank()
					.getFluidAmount() == 250 && member.tank()
						.getFluidAmount() == fuel,
					at + " holds oil " + member.oilTank()
						.getFluidAmount() + " and fuel " + member.tank()
							.getFluidAmount());
				for (BlockPos beside : List.of(at.west(2), at.east()
					.below()))
					helper.assertTrue(((FluidTankBlockEntity) helper.getBlockEntity(beside)).getTankInventory()
						.isEmpty(), "Nothing ran into the tank at " + beside);
			});
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsTanksFillAHead(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		CylinderHeadBlockEntity head = stoppedEngine(helper);
		FluidTankBlockEntity fuel = tank(helper, TestEngine.HEAD.east(2), 8000);
		pipe(helper, TestEngine.HEAD.east(), Direction.Axis.X);
		tank(helper, TestEngine.HEAD.above()
			.east(), 0)
				.getTankInventory()
				.fill(oil(8000), FluidAction.EXECUTE);
		bend(helper, TestEngine.HEAD.above(), Direction.DOWN, Direction.EAST);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(head.tank()
				.getFluidAmount() == head.tank()
					.getCapacity(), "The fuel line filled the head: " + head.tank()
						.getFluidAmount());
			helper.assertTrue(head.oilTank()
				.getFluidAmount() == head.oilTank()
					.getCapacity(), "The oil line filled the head: " + head.oilTank()
						.getFluidAmount());
			helper.assertTrue(fuel.getTankInventory()
				.getFluidAmount() > 6000, "The rest stays in the tank or its pipe: " + fuel.getTankInventory()
					.getFluidAmount());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsAPumpFillsAHead(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		CylinderHeadBlockEntity head = stoppedEngine(helper);
		tank(helper, TestEngine.HEAD.east(4), 8000);
		pump(helper, TestEngine.HEAD.east(2), Direction.WEST);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(head.tank()
				.getFluidAmount() == head.tank()
					.getCapacity(), "The pump filled the head: " + head.tank()
						.getFluidAmount());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsAPumpDrawsNothingFromAHead(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		CylinderHeadBlockEntity head = stoppedEngine(helper);
		FluidTankBlockEntity drawn = tank(helper, TestEngine.HEAD.east(4), 0);
		pump(helper, TestEngine.HEAD.east(2), Direction.EAST);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(drawn.getTankInventory()
				.isEmpty(), "The pump got nothing out: " + drawn.getTankInventory()
					.getFluidAmount());
			helper.assertTrue(head.oilTank()
				.getFluidAmount() == 250 && head.tank()
					.getFluidAmount() == 250, "The head holds what it held");
			helper.succeed();
		});
	}
}
