package com.createengines.gametest;

import com.createengines.content.camshaft.CompressionBrakeBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.exhaust.ExhaustBrakeBlockEntity;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEControlBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The test engines with a brake fitted: the diesel {@link TestEngine} with a Compression Brake on its camshaft, and the
 * rotary one with an Exhaust Brake under its outlet. Positions are from the corner each engine is built at.
 */
final class BrakeRigs {

	/** The camshaft block the brake takes the place of, and where each signal goes. */
	static final BlockPos BRAKE = new BlockPos(3, 4, 3);
	static final BlockPos BRAKE_SIGNAL = BRAKE.north();
	/** Redstone on the camshaft beyond the brake, which shuts the fuel rack. */
	static final BlockPos RACK_SIGNAL = new BlockPos(5, 4, 2);
	/** A motor on the west end of the crank, free on the diesel engine. */
	static final BlockPos DRIVE = new BlockPos(0, 2, 2);
	/** The exhaust brake over the rotor, its outlet above it, and its signal. */
	static final BlockPos VALVE = TestEngine.ROTARY_EXHAUST;
	static final BlockPos VALVE_SIGNAL = VALVE.south();

	private BrakeRigs() {
	}

	/** A target block gives whatever signal it is set to, as long as the block itself is not replaced. */
	static void signal(GameTestHelper helper, BlockPos at, int power) {
		BlockState state = Blocks.TARGET.defaultBlockState();
		if (!helper.getBlockState(at)
			.is(Blocks.TARGET))
			helper.setBlock(at, state);
		helper.setBlock(at, state.setValue(BlockStateProperties.POWER, power));
	}

	/** The diesel engine with its corner at {@code corner} and a Compression Brake on its camshaft. */
	static void piston(GameTestHelper helper, BlockPos corner) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(corner), true);
		helper.setBlock(corner.offset(BRAKE), TestEngine.axisX(CEControlBlocks.COMPRESSION_BRAKE.getDefaultState()));
	}

	/** The rotary engine with an Exhaust Brake between its rotor and its outlet. */
	static void rotary(GameTestHelper helper, BlockPos corner) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(corner), true);
		BlockPos valve = corner.offset(VALVE);
		helper.setBlock(valve.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(valve, Blocks.AIR);
		helper.setBlock(valve, EngineRigs.placePipe(helper, CEControlBlocks.EXHAUST_BRAKE.get(), valve));
	}

	/** Puts a creative motor on the end of the crank of the engine at {@code corner}, turning it at {@code rpm}. */
	static void drive(GameTestHelper helper, BlockPos corner, int rpm) {
		BlockPos at = corner.offset(DRIVE);
		helper.setBlock(at, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		CreativeMotorBlockEntity motor = helper.getBlockEntity(at);
		motor.generatedSpeed.setValue(rpm);
	}

	static CrankshaftBlockEntity crank(GameTestHelper helper, BlockPos corner) {
		return helper.getBlockEntity(corner.offset(TestEngine.PRIMARY));
	}

	/** The shaft speed of the engine at {@code corner}. */
	static float shaft(GameTestHelper helper, BlockPos corner) {
		return Math.abs(crank(helper, corner).getTheoreticalSpeed());
	}

	/** The stress the engine at {@code corner} is putting on its network for its brake, SU. */
	static float load(GameTestHelper helper, BlockPos corner) {
		CrankshaftBlockEntity crank = crank(helper, corner);
		return crank.brakeImpact() * Math.abs(crank.getTheoreticalSpeed());
	}

	static CompressionBrakeBlockEntity brake(GameTestHelper helper, BlockPos corner) {
		return helper.getBlockEntity(corner.offset(BRAKE));
	}

	static ExhaustBrakeBlockEntity valve(GameTestHelper helper, BlockPos corner) {
		return helper.getBlockEntity(corner.offset(VALVE));
	}
}
