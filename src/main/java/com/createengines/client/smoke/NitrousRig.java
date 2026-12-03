package com.createengines.client.smoke;

import com.createengines.client.VisualSmokeTest;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CENitrousBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * A Nitrous Vaporiser in the audit fleet's first engine, so the spray, the cut-off and the flow loop are played and judged like every
 * other sound: nothing else in the fleet makes them.
 */
final class NitrousRig {

	private NitrousRig() {
	}

	/** Puts a vaporiser in the engine's intake run, east of its head, filled and with no signal yet; returns its position. */
	static BlockPos add(Level level, BlockPos origin) {
		BlockPos vaporiser = origin.offset(TestEngine.HEAD)
			.east();
		level.setBlock(origin.offset(TestEngine.AIR_INTAKE), Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(vaporiser.east(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.EAST), 3);
		level.setBlock(vaporiser, CENitrousBlocks.NITROUS_VAPORISER.getDefaultState()
			.setValue(NitrousVaporiserBlock.AXIS, Direction.Axis.X), 3);
		fill(level, vaporiser);
		return vaporiser;
	}

	/** Tops the vaporiser up to its capacity with liquid nitrous oxide. */
	static void fill(Level level, BlockPos vaporiser) {
		if (level.getBlockEntity(vaporiser) instanceof NitrousVaporiserBlockEntity be)
			be.tank()
				.fill(new FluidStack(CEFluids.NITROUS_OXIDE.get()
					.getSource(), 1000), FluidAction.EXECUTE);
	}

	/**
	 * What the fleet does with it at tick {@code t}: switched on once the client has seen it off (the spray is heard on the change, never
	 * for a world just loaded), kept filled while it feeds (the flow loop), and shut again so the cut-off is heard too.
	 */
	static void schedule(int t, BlockPos vaporiser) {
		if (t == 60)
			VisualSmokeTest.server(server -> server.overworld()
				.setBlock(vaporiser.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
		if (t >= 100 && t < 900 && t % 100 == 0)
			VisualSmokeTest.server(server -> fill(server.overworld(), vaporiser));
		if (t == 700)
			VisualSmokeTest.server(server -> server.overworld()
				.removeBlock(vaporiser.above(), false));
	}
}
