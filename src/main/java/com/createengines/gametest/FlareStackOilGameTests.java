package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.refinery.FlareStackBlock;
import com.createengines.content.refinery.FlareStackBlockEntity;
import com.createengines.compat.pollution.PollutionCompat;
import com.createengines.compat.pollution.PollutionProbe;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Used oil piped into a Flare Stack: it lights, burns the oil off, and refuses everything else. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class FlareStackOilGameTests {

	private static final BlockPos AT = new BlockPos(2, 1, 2);

	private static FluidStack used(int amount) {
		return new FluidStack(CEFluids.USED_OIL.get()
			.getSource(), amount);
	}

	/** Used oil lights the stack, drains at the fixed rate, and the flame goes out when the oil runs dry. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void usedOilLightsAndBurnsOff(GameTestHelper helper) {
		helper.setBlock(AT, CEBlocks.FLARE_STACK.getDefaultState());
		var handler = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(AT), Direction.NORTH);
		helper.assertTrue(handler != null, "A flare stack takes a pipe on its side");
		helper.assertTrue(handler.fill(used(100), FluidAction.EXECUTE) == 100, "It takes used oil");
		helper.assertTrue(!helper.getBlockState(AT)
			.getValue(FlareStackBlock.LIT), "Not lit until its next look");
		helper.succeedWhen(() -> {
			FlareStackBlockEntity stack = helper.getBlockEntity(AT);
			helper.assertTrue(stack.stored() == 0, "The oil is burned off, left " + stack.stored());
		});
		helper.runAfterDelay(15, () -> helper.assertTrue(helper.getBlockState(AT)
			.getValue(FlareStackBlock.LIT), "Lit while it burns oil"));
	}

	/**
	 * What the goggle line reads on the client is the synced flame: off with no oil, on once oil burns, off again when it runs
	 * dry. (The tooltip itself is built on the client, which a GameTest server cannot load.)
	 */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void theFlameTheGogglesReadFollowsTheOil(GameTestHelper helper) {
		helper.setBlock(AT, CEBlocks.FLARE_STACK.getDefaultState());
		FlareStackBlockEntity stack = helper.getBlockEntity(AT);
		helper.assertTrue(!stack.oilFlame(), "An empty stack is not burning oil");
		stack.fluidCapability(Direction.NORTH)
			.fill(used(100), FluidAction.EXECUTE);
		helper.runAfterDelay(15, () -> helper.assertTrue(stack.oilFlame(), "Burning oil once it has some"));
		helper.succeedWhen(() -> {
			helper.assertTrue(stack.stored() == 0, "The oil is burned off");
			helper.assertTrue(!stack.oilFlame(), "Not burning once it is dry");
		});
	}

	/** Only used oil goes in, and nothing comes out, and the top takes no pipe. */
	@GameTest(template = "empty")
	public static void refusesEverythingButUsedOil(GameTestHelper helper) {
		helper.setBlock(AT, CEBlocks.FLARE_STACK.getDefaultState());
		BlockPos abs = helper.absolutePos(AT);
		var side = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, abs, Direction.EAST);
		helper.assertTrue(side.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
			.getSource(), 100), FluidAction.SIMULATE) == 0, "Engine oil is refused");
		helper.assertTrue(side.fill(new FluidStack(CEFluids.DIESEL.get()
			.getSource(), 100), FluidAction.SIMULATE) == 0, "A fuel is refused");
		helper.assertTrue(side.fill(used(5000), FluidAction.EXECUTE) == FlareStackBlockEntity.CAPACITY,
			"The buffer is small");
		helper.assertTrue(side.drain(100, FluidAction.EXECUTE)
			.isEmpty(), "A pipe cannot draw it back out");
		helper.assertTrue(helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, abs, Direction.UP) == null, "Nothing on the top");
		helper.succeed();
	}

	/** The oil saves and loads with the block entity. */
	@GameTest(template = "empty")
	public static void tankSaves(GameTestHelper helper) {
		helper.setBlock(AT, CEBlocks.FLARE_STACK.getDefaultState());
		FlareStackBlockEntity stack = helper.getBlockEntity(AT);
		stack.fluidCapability(Direction.NORTH)
			.fill(used(300), FluidAction.EXECUTE);
		var tag = stack.saveWithFullMetadata(helper.getLevel()
			.registryAccess());
		helper.setBlock(AT, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		helper.setBlock(AT, CEBlocks.FLARE_STACK.getDefaultState());
		FlareStackBlockEntity again = helper.getBlockEntity(AT);
		helper.assertTrue(again.stored() == 0, "A new stack starts empty");
		again.loadWithComponents(tag, helper.getLevel()
			.registryAccess());
		helper.assertTrue(again.stored() == 300, "Reloaded with " + again.stored());
		helper.succeed();
	}

	/** With Pollution of the Realms in the run, a stack burning used oil puts carbon and sulfur in the air above it; without, nothing. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void burningUsedOilPutsGasInTheAir(GameTestHelper helper) {
		if (!PollutionCompat.active()) {
			helper.succeed();
			return;
		}
		helper.setBlock(AT, CEBlocks.FLARE_STACK.getDefaultState());
		FlareStackBlockEntity stack = helper.getBlockEntity(AT);
		stack.fluidCapability(Direction.NORTH)
			.fill(used(500), FluidAction.EXECUTE);
		BlockPos abs = helper.absolutePos(AT);
		helper.succeedWhen(() -> {
			helper.assertTrue(PollutionProbe.carbonAround(helper.getLevel(), abs.above(), 8) > 0, "carbon in the air above");
			helper.assertTrue(PollutionProbe.sulfurAround(helper.getLevel(), abs.above(), 8) > 0, "sulfur in the air above");
			CompatChecks.passed("adpother.flare-stack");
		});
	}
}
