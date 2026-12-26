package com.createengines.client;

import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.starter.StarterBlock;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The starter the smoke and showcase runs put against a packed engine, which does not start itself. */
final class VisualSmokeTestPackStarter {

	private static final int RPM = 80;

	private VisualSmokeTestPackStarter() {
	}

	/** A powered starter against the north side of the pack at {@code pos}, away from where the pictures are taken from. */
	static void against(ServerLevel level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack) || pack.casing() == null)
			return;
		BlockPos at = pack.casing()
			.corner(pos)
			.north();
		level.setBlock(at, CEBlocks.STARTER.getDefaultState()
			.setValue(StarterBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		level.setBlock(at.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		if (level.getBlockEntity(at.north()) instanceof CreativeMotorBlockEntity motor)
			motor.generatedSpeed.setValue(RPM);
		level.setBlock(at.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
	}
}
