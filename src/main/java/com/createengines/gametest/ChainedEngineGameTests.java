package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.compat.bits.BitsChains;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * An engine with a chain of Create: Bits 'n' Bobs on its drive line, full size and packed: it turns without a break. The mod
 * hands rotation round the chain itself, so the engine's crank must still count as what drives the network.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChainedEngineGameTests {

	private static final BlockPos COG = new BlockPos(6, 2, 2);
	private static final BlockPos FAR_COG = new BlockPos(6, 2, 5);

	/** The test engine with the chain on, or null with what went wrong told to {@code helper}. */
	private static void build(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockState cog = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(BitsChains.MOD_ID + ":small_flanged_cogwheel"))
			.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
		helper.setBlock(COG, cog);
		helper.setBlock(FAR_COG, cog);
	}

	private static void chain(GameTestHelper helper) {
		try {
			BitsChains.Loop loop = BitsChains.loop(helper.getLevel(), List.of(helper.absolutePos(COG), helper.absolutePos(FAR_COG)),
				new ItemStack(Items.CHAIN));
			helper.assertTrue(loop != null && loop.place(helper.getLevel(), true), "The chain goes on");
		} catch (BitsChains.Refused e) {
			helper.fail("The chain was refused: " + e.getMessage());
		}
	}

	/** Ticks of the last {@code watched} in which nothing turned, once it had turned at all. */
	private static final class Breaks {
		private boolean turned;
		private int still;

		void look(double speed) {
			turned |= speed != 0;
			if (turned && speed == 0)
				still++;
		}
	}

	@GameTest(template = "empty", timeoutTicks = 500, batch = "chained")
	public static void compatCheckAPackWithAChainOnItsDriveLineTurnsWithoutABreak(GameTestHelper helper) {
		if (CompatChecks.absent(helper, BitsChains.MOD_ID))
			return;
		build(helper);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		chain(helper);
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 1), new BlockPos(7, 6, 5)))
			if (!helper.getBlockState(pos)
				.isAir() && !pos.equals(TestEngine.STARTER_POWER))
				blocks.add(helper.absolutePos(pos));
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, PackedDesign.capture(helper.getLevel(), blocks), PackSize.HALF);
		Breaks breaks = new Breaks();
		EveryTick.run(helper, () -> {
			breaks.look(pack.turning());
			if (helper.getTick() == 300)
				CompatChecks.settle(helper, "bits_n_bobs.chained-pack", !breaks.turned ? "the pack never turned" : breaks.still == 0 ? null
					: "the pack stood still for " + breaks.still + " of 300 ticks");
		});
	}

	@GameTest(template = "empty", timeoutTicks = 900, batch = "chained")
	public static void compatCheckAnEngineWithAChainOnItsDriveLineTurnsWithoutABreak(GameTestHelper helper) {
		if (CompatChecks.absent(helper, BitsChains.MOD_ID))
			return;
		build(helper);
		Breaks breaks = new Breaks();
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			if (t == 5)
				chain(helper);
			if (t == 300)
				helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR);
			if (t < 400)
				return;
			CrankshaftBlockEntity crank = (CrankshaftBlockEntity) helper.getBlockEntity(TestEngine.PRIMARY);
			breaks.look(crank.getTheoreticalSpeed());
			if (t == 700)
				CompatChecks.settle(helper, "bits_n_bobs.chained-engine", !breaks.turned ? "the engine never turned" : breaks.still == 0 ? null
					: "the engine stood still for " + breaks.still + " of 300 ticks");
		});
	}
}
