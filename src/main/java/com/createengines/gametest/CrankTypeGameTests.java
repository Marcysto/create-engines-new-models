package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.EngineDials;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECrankBlocks;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The lightweight, heavy-duty and balanced crank throws in a world. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CrankTypeGameTests {

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aLightweightThrowCarriesAnEngine(GameTestHelper helper) {
		runsOn(helper, CECrankBlocks.LIGHT_CRANK_THROW);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aHeavyDutyThrowCarriesAnEngine(GameTestHelper helper) {
		runsOn(helper, CECrankBlocks.HEAVY_CRANK_THROW);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aBalancedThrowCarriesAnEngine(GameTestHelper helper) {
		runsOn(helper, CECrankBlocks.BALANCED_CRANK_THROW);
	}

	@GameTest(template = "empty")
	public static void everyThrowKeepsItsAngleInABlueprint(GameTestHelper helper) {
		for (var block : new BlockEntry<?>[] {CEBlocks.CRANK_THROW, CECrankBlocks.LIGHT_CRANK_THROW, CECrankBlocks.HEAVY_CRANK_THROW,
			CECrankBlocks.BALANCED_CRANK_THROW}) {
			boolean listed = false;
			for (String id : EngineDials.blocks())
				listed |= id.equals(block.getId()
					.toString());
			helper.assertTrue(listed, "no dials for " + block.getId());
		}
		helper.succeed();
	}

	/** The one cylinder test engine with its throw swapped for this one, started and left to run. */
	private static void runsOn(GameTestHelper helper, BlockEntry<?> block) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockState old = helper.getBlockState(TestEngine.THROW);
		BlockState swapped = block.getDefaultState();
		for (var property : old.getProperties())
			swapped = copy(old, swapped, property);
		helper.setBlock(TestEngine.THROW, swapped);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			EngineSummary summary = crank.summary();
			helper.assertTrue(summary != null && summary.state() == EngineState.RUNNING && summary.firing() == 1,
				"should run on its own: " + summary);
			helper.succeed();
		});
	}

	private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to,
															net.minecraft.world.level.block.state.properties.Property<T> property) {
		return to.setValue(property, from.getValue(property));
	}
}
