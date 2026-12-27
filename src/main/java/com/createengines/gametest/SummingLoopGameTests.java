package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.differential.SummingDifferentialBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDrivelineBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A summing differential wired back to its own inputs offers nothing from that side: what an input takes from the output's
 * network is the output's own power. The output leaves north into a gearbox, and the loops run round to the inputs.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SummingLoopGameTests {

	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos A = DIFF.west();
	private static final BlockPos B = DIFF.east();
	private static final BlockPos OUT = DIFF.north();

	/** Both sides are shafts from the output, with a motor on the loop. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void shaftsFromTheOutputGiveNothing(GameTestHelper helper) {
		differential(helper, DIFF);
		helper.setBlock(OUT, gearbox());
		loop(helper, A);
		helper.setBlock(A, shaft(Axis.X));
		loop(helper, B);
		helper.setBlock(B, shaft(Axis.X));
		motor(helper, B.east().south(), Direction.NORTH);
		expectNothing(helper, DIFF);
	}

	/** One side is an engine whose crank is also on the output's network: what it offers is already on that network. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aCrankOnTheOutputNetworkGivesNothing(GameTestHelper helper) {
		differential(helper, DIFF);
		helper.setBlock(OUT, gearbox());
		loop(helper, A);
		crank(helper, A, -40, 100);
		crank(helper, B, -40, 100);
		expectNothing(helper, DIFF);
	}

	/** Two differentials, each fed at both sides by the other's output, with a motor on one of the loops. */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void twoDifferentialsFeedingEachOtherGiveNothing(GameTestHelper helper) {
		BlockPos first = new BlockPos(5, 1, 5);
		BlockPos second = new BlockPos(2, 1, 5);
		differential(helper, first);
		helper.setBlock(second, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.EAST)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
		// The second's output turns one line over the first that ends in both its sides
		for (BlockPos end : new BlockPos[] {first.west(2), first.east(2)}) {
			helper.setBlock(end, cog(Axis.X));
			helper.setBlock(end.above(), cog(Axis.X));
		}
		for (BlockPos side : new BlockPos[] {first.west(), first.east()})
			helper.setBlock(side, shaft(Axis.X));
		for (BlockPos over : new BlockPos[] {first.west().above(), first.above(), first.east().above()})
			helper.setBlock(over, shaft(Axis.X));
		// And the first's output turns the same kind of line over the second
		for (BlockPos end : new BlockPos[] {second.north(2), second.south(2)}) {
			helper.setBlock(end, cog(Axis.Z));
			helper.setBlock(end.above(), cog(Axis.Z));
		}
		for (BlockPos side : new BlockPos[] {second.north(), second.south()})
			helper.setBlock(side, shaft(Axis.Z));
		for (BlockPos over : new BlockPos[] {second.north().above(), second.above(), second.south().above()})
			helper.setBlock(over, shaft(Axis.Z));
		helper.setBlock(new BlockPos(5, 1, 4), shaft(Axis.Z));
		helper.setBlock(new BlockPos(5, 1, 3), shaft(Axis.Z));
		helper.setBlock(new BlockPos(5, 1, 2), gearbox());
		helper.setBlock(new BlockPos(4, 1, 2), shaft(Axis.X));
		helper.setBlock(new BlockPos(3, 1, 2), shaft(Axis.X));
		helper.setBlock(new BlockPos(2, 1, 2), gearbox());
		motor(helper, new BlockPos(5, 1, 1), Direction.SOUTH);
		helper.runAtTickTime(300, () -> {
			SummingDifferentialBlockEntity one = helper.getBlockEntity(first);
			SummingDifferentialBlockEntity two = helper.getBlockEntity(second);
			helper.assertTrue(one.getTheoreticalSpeed() != 0 && two.getTheoreticalSpeed() != 0, "Both loops turn");
			helper.assertTrue(one.calculateAddedStressCapacity() == 0 && two.calculateAddedStressCapacity() == 0,
				"Offer " + one.calculateAddedStressCapacity() + " and " + two.calculateAddedStressCapacity());
			helper.succeed();
		});
	}

	private static void expectNothing(GameTestHelper helper, BlockPos at) {
		helper.runAtTickTime(200, () -> {
			SummingDifferentialBlockEntity diff = helper.getBlockEntity(at);
			helper.assertTrue(diff.hasNetwork() && diff.getTheoreticalSpeed() != 0, "The loop turns");
			float offered = diff.calculateAddedStressCapacity();
			helper.assertTrue(offered == 0, "Offers " + offered + " per RPM from its own output");
			helper.succeed();
		});
	}

	/** Gearboxes from the output round to an input face, ending one block beyond it. */
	private static void loop(GameTestHelper helper, BlockPos input) {
		int side = input.getX() < DIFF.getX() ? -1 : 1;
		helper.setBlock(OUT.east(side), shaft(Axis.X));
		helper.setBlock(OUT.east(2 * side), gearbox());
		helper.setBlock(input.east(side), gearbox());
	}

	private static BlockState shaft(Axis axis) {
		return AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, axis);
	}

	private static BlockState cog(Axis axis) {
		return AllBlocks.COGWHEEL.getDefaultState()
			.setValue(BlockStateProperties.AXIS, axis);
	}

	private static BlockState gearbox() {
		return AllBlocks.GEARBOX.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Y);
	}

	/** A creative motor turning the way a differential's output does: the other way, Create would break one of them. */
	private static void motor(GameTestHelper helper, BlockPos at, Direction facing) {
		helper.setBlock(at, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, facing));
		CreativeMotorBlockEntity motor = helper.getBlockEntity(at);
		motor.generatedSpeed.setValue(-16);
	}

	/** A differential with its output north. */
	private static void differential(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
	}

	/** A crank held at a speed and capacity: a lone crank's engine controller would send it to a stop. */
	private static void crank(GameTestHelper helper, BlockPos at, float speed, float capacity) {
		helper.setBlock(at, CEBlocks.CRANKSHAFT.getDefaultState()
			.setValue(CrankshaftBlock.AXIS, Axis.X));
		CrankshaftBlockEntity crank = helper.getBlockEntity(at);
		crank.holdForTests(speed, capacity);
	}
}
