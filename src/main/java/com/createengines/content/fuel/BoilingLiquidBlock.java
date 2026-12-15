package com.createengines.content.fuel;

import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * A liquid too cold to lie in the world (liquid nitrous oxide): however it got there (an open pipe, a Hose Pulley, a command),
 * it boils off at once, so it never pools or flows. A bucket or a dispenser never gets as far as placing it (see
 * {@link CEFluids}); this covers everything that sets the block itself. A block saved before it did this goes at its next
 * neighbour update or random tick.
 */
public class BoilingLiquidBlock extends LiquidBlock {

	public BoilingLiquidBlock(FlowingFluid fluid, Properties properties) {
		super(fluid, properties);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		boilOff(level, pos);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
		boilOff(level, pos);
	}

	@Override
	public boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		boilOff(level, pos);
	}

	private static void boilOff(Level level, BlockPos pos) {
		if (!(level instanceof ServerLevel server))
			return;
		server.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f,
			1.6f + (server.random.nextFloat() - server.random.nextFloat()) * 0.4f);
		CEFluids.vapourCloud(server, pos);
	}
}
