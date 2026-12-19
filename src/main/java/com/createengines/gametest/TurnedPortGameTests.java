package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A wrench turning a port so a face opens towards a pipe beside it joins that pipe, as placing it there would: pipes
 * only ever close themselves on a neighbour's change, so the port has to open them.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TurnedPortGameTests {

	private static final BlockPos PORT = new BlockPos(3, 2, 3);
	private static final BlockPos PIPE = PORT.east();

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void aTurnedAirIntakeJoinsThePipeAtItsBack(GameTestHelper helper) {
		BlockState intake = CEBlocks.AIR_INTAKE.getDefaultState();
		// An opening takes its pipe on the back, so its mouth points away from it
		turns(helper, CEBlocks.INTAKE_MANIFOLD.get(), intake.setValue(PortOpeningBlock.FACING, Direction.UP),
			intake.setValue(PortOpeningBlock.FACING, Direction.WEST));
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void aTurnedExhaustOutletJoinsThePipeAtItsBack(GameTestHelper helper) {
		BlockState outlet = CEBlocks.EXHAUST_OUTLET.getDefaultState();
		turns(helper, CEBlocks.EXHAUST_MANIFOLD.get(), outlet.setValue(PortOpeningBlock.FACING, Direction.UP),
			outlet.setValue(PortOpeningBlock.FACING, Direction.WEST));
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void aTurnedCylinderHeadJoinsThePipeAtItsOpenedSide(GameTestHelper helper) {
		BlockState head = CEBlocks.CYLINDER_HEAD.getDefaultState();
		// Facing west its east face is the one against the cylinder, which takes no pipe
		turns(helper, CEBlocks.INTAKE_MANIFOLD.get(), head.setValue(CylinderHeadBlock.FACING, Direction.WEST),
			head.setValue(CylinderHeadBlock.FACING, Direction.UP));
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void aTurnedSuperchargerJoinsThePipeAtItsSide(GameTestHelper helper) {
		BlockState charger = CEBlocks.SUPERCHARGER.getDefaultState();
		turns(helper, CEBlocks.INTAKE_MANIFOLD.get(), charger.setValue(BlockStateProperties.AXIS, Axis.X),
			charger.setValue(BlockStateProperties.AXIS, Axis.Z));
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void aTurnedRotorHousingJoinsThePipeAtItsSide(GameTestHelper helper) {
		BlockState housing = CEBlocks.ROTOR_HOUSING.getDefaultState();
		turns(helper, CEBlocks.EXHAUST_MANIFOLD.get(), housing.setValue(BlockStateProperties.AXIS, Axis.X),
			housing.setValue(BlockStateProperties.AXIS, Axis.Z));
	}

	/** The port stands {@code closed} towards the pipe, then is turned to {@code open}: the pipe joins only then. */
	private static void turns(GameTestHelper helper, Block pipe, BlockState closed, BlockState open) {
		helper.setBlock(PIPE, pipe.defaultBlockState());
		helper.setBlock(PORT, closed);
		helper.assertFalse(joined(helper), "Shut while the port's face is closed");
		helper.setBlock(PORT, open);
		helper.assertTrue(joined(helper), "Joined once turned towards it");
		helper.succeed();
	}

	private static boolean joined(GameTestHelper helper) {
		return helper.getBlockState(PIPE)
			.getValue(ManifoldBlock.CONNECTIONS.get(Direction.WEST));
	}
}
