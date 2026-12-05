package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A lever, a button or a pressure plate can sit on a throttle, and it reads them as a pedal. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ThrottleAttachGameTests {

	private static final BlockPos THROTTLE = new BlockPos(1, 1, 1);

	@GameTest(template = "empty")
	public static void leverStaysOnThrottleSide(GameTestHelper helper) {
		helper.setBlock(THROTTLE, CEBlocks.THROTTLE.get()
			.defaultBlockState());
		BlockPos at = THROTTLE.north();
		helper.setBlock(at, Blocks.LEVER.defaultBlockState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		helper.runAfterDelay(2, () -> {
			helper.assertBlockPresent(Blocks.LEVER, at);
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void buttonStaysOnThrottleTop(GameTestHelper helper) {
		helper.setBlock(THROTTLE, CEBlocks.THROTTLE.get()
			.defaultBlockState());
		BlockPos at = THROTTLE.above();
		helper.setBlock(at, Blocks.STONE_BUTTON.defaultBlockState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
		helper.runAfterDelay(2, () -> {
			helper.assertBlockPresent(Blocks.STONE_BUTTON, at);
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void pressurePlateStaysOnThrottle(GameTestHelper helper) {
		helper.setBlock(THROTTLE, CEBlocks.THROTTLE.get()
			.defaultBlockState());
		BlockPos at = THROTTLE.above();
		helper.setBlock(at, Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
		helper.runAfterDelay(2, () -> {
			helper.assertBlockPresent(Blocks.STONE_PRESSURE_PLATE, at);
			helper.succeed();
		});
	}
}
