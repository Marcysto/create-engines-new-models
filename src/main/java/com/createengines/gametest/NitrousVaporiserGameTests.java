package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CENitrousBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Nitrous Vaporiser as a block: what it takes in, where, how redstone switches it, and that an engine's scan finds it. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class NitrousVaporiserGameTests {

	private static final BlockPos AT = new BlockPos(1, 1, 1);

	private static NitrousVaporiserBlockEntity place(GameTestHelper helper) {
		helper.setBlock(AT, CENitrousBlocks.NITROUS_VAPORISER.getDefaultState()
			.setValue(NitrousVaporiserBlock.AXIS, Axis.X));
		return helper.getBlockEntity(AT);
	}

	private static FluidStack nitrous(int amount) {
		return new FluidStack(CEFluids.NITROUS_OXIDE.get()
			.getSource(), amount);
	}

	private static IFluidHandler handler(GameTestHelper helper, Direction side) {
		return helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(AT), side);
	}

	/** A vaporiser runs on redstone, so a button or lever has to be able to go straight on it, on any side and either axis. */
	@GameTest(template = "empty")
	public static void buttonsAndLeversMountOnAVaporiser(GameTestHelper helper) {
		for (Axis axis : Axis.values()) {
			helper.setBlock(AT, CENitrousBlocks.NITROUS_VAPORISER.getDefaultState()
				.setValue(NitrousVaporiserBlock.AXIS, axis));
			for (Direction side : Direction.values())
				for (net.minecraft.world.level.block.Block mounted : java.util.List.of(Blocks.STONE_BUTTON, Blocks.LEVER)) {
					BlockState state = mounted.defaultBlockState()
						.setValue(BlockStateProperties.ATTACH_FACE, side == Direction.UP ? AttachFace.FLOOR
							: side == Direction.DOWN ? AttachFace.CEILING : AttachFace.WALL);
					if (side.getAxis()
						.isHorizontal())
						state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, side);
					helper.assertTrue(state.canSurvive(helper.getLevel(), helper.absolutePos(AT.relative(side))),
						mounted + " should mount on the " + side + " side of a vaporiser on the " + axis + " axis");
				}
		}
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void itTakesLiquidNitrousOnASideFaceAndNothingElse(GameTestHelper helper) {
		place(helper);
		IFluidHandler side = handler(helper, Direction.NORTH);
		helper.assertTrue(side != null, "a side face takes fluid");
		helper.assertTrue(handler(helper, Direction.EAST) == null && handler(helper, Direction.WEST) == null,
			"the two ends carry air, not liquid");
		helper.assertTrue(side.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0, "water is refused");
		helper.assertTrue(side.fill(new FluidStack(CEFluids.DIESEL.get()
			.getSource(), 1000), FluidAction.EXECUTE) == 0, "fuel is refused");
		helper.assertTrue(side.fill(nitrous(1500), FluidAction.EXECUTE) == NitrousVaporiserBlockEntity.CAPACITY,
			"nitrous fills it to its capacity");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void redstoneSwitchesItAndOnlyThenDoesItBoilLiquidOff(GameTestHelper helper) {
		NitrousVaporiserBlockEntity vaporiser = place(helper);
		helper.assertTrue(!vaporiser.ready() && vaporiser.comparatorSignal() == 0, "empty and off");
		vaporiser.tank()
			.fill(nitrous(500), FluidAction.EXECUTE);
		helper.assertTrue(!vaporiser.switchedOn() && !vaporiser.ready(), "full but unpowered: off");
		helper.assertTrue(vaporiser.draw(100) == 0 && vaporiser.tank()
			.getFluidAmount() == 500, "switched off, nothing is drawn");
		helper.setBlock(AT.above(), Blocks.REDSTONE_BLOCK);
		helper.assertTrue(vaporiser.switchedOn() && vaporiser.ready(), "a signal switches it on");
		helper.assertTrue(vaporiser.draw(100) == 100 && vaporiser.tank()
			.getFluidAmount() == 400, "switched on, it boils liquid off");
		helper.assertTrue(vaporiser.draw(1000) == 400 && !vaporiser.ready(), "it gives what it has, then is not ready");
		helper.assertTrue(vaporiser.draw(-5) == 0, "a negative draw takes nothing");
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void anEnginesScanFindsItInTheIntakeRun(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos gap = TestEngine.HEAD.east();
		helper.setBlock(TestEngine.AIR_INTAKE, Blocks.AIR);
		helper.setBlock(gap.east(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.EAST));
		helper.setBlock(gap, CENitrousBlocks.NITROUS_VAPORISER.getDefaultState()
			.setValue(NitrousVaporiserBlock.AXIS, Axis.X));
		helper.runAtTickTime(5, () -> {
			EngineLayout layout = EngineScanner.scan(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY));
			helper.assertTrue(layout != null, "the engine scans");
			helper.assertTrue(layout.ports()
				.stream()
				.anyMatch(network -> network.vaporisers()
					.contains(helper.absolutePos(gap))), "the vaporiser is on its intake network: " + layout.ports());
			helper.assertTrue(layout.ports()
				.stream()
				.anyMatch(network -> network.openings() > 0 && network.vaporisers()
					.contains(helper.absolutePos(gap))), "and the air still reaches the opening through it");
			helper.succeed();
		});
	}
}
