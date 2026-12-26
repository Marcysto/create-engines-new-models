package com.createengines.gametest;

import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.starter.StarterBlock;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What the pack tests put round a packed engine. Positions are the world's, not the test's. */
final class PackRigs {

	private PackRigs() {
	}

	/**
	 * Where {@link #starter} puts its starter: on top of the casing's cell furthest from the pack's own block, so that one against
	 * a part of the casing is what is tried.
	 */
	static BlockPos starterAt(PackedEngineBlockEntity pack) {
		PackCasing casing = pack.casing();
		BlockPos cells = casing.cells();
		BlockPos own = pack.getBlockPos();
		BlockPos corner = casing.corner(own);
		return new BlockPos(own.getX() == corner.getX() ? corner.getX() + cells.getX() - 1 : corner.getX(), corner.getY() + cells.getY(),
			own.getZ() == corner.getZ() ? corner.getZ() + cells.getZ() - 1 : corner.getZ());
	}

	/**
	 * A powered starter against the pack, as a player would set one: a creative motor on it at {@code rpm} (none for 0, to crank
	 * from the batteries) and a redstone block beside it. Returns where the starter is.
	 */
	static BlockPos starter(GameTestHelper helper, PackedEngineBlockEntity pack, int rpm) {
		BlockPos at = starterAt(pack);
		starter(helper, at, rpm, Direction.SOUTH);
		return at;
	}

	/** A starter at {@code at}, its pinion downwards, powered from the {@code power} side. */
	static void starter(GameTestHelper helper, BlockPos at, int rpm, Direction power) {
		set(helper, at, CEBlocks.STARTER.getDefaultState()
			.setValue(StarterBlock.FACING, Direction.DOWN));
		if (rpm != 0) {
			set(helper, at.above(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(CreativeMotorBlock.FACING, Direction.DOWN));
			((CreativeMotorBlockEntity) helper.getLevel()
				.getBlockEntity(at.above())).generatedSpeed.setValue(rpm);
		}
		set(helper, at.relative(power), Blocks.REDSTONE_BLOCK.defaultBlockState());
	}

	/** Takes a starter away with its motor and its redstone block, which would otherwise reach the casing once no starter claims it. */
	static void clear(GameTestHelper helper, BlockPos at) {
		set(helper, at, Blocks.AIR.defaultBlockState());
		for (Direction side : Direction.values())
			if (helper.getLevel()
				.getBlockState(at.relative(side))
				.is(Blocks.REDSTONE_BLOCK) || side == Direction.UP)
				set(helper, at.relative(side), Blocks.AIR.defaultBlockState());
	}

	static void set(GameTestHelper helper, BlockPos at, BlockState state) {
		helper.getLevel()
			.setBlock(at, state, Block.UPDATE_ALL);
	}
}
