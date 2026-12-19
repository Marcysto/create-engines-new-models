package com.createengines.forge.porttest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.createengines.forge.shim.CarriedData;
import com.createengines.forge.shim.CarriesItemData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The port's smoke test, until wave 7 brings the mod's own GameTests: every block of the mod is placed, ticked, used,
 * saved and loaded. It says nothing about what the blocks do, only that none of that throws.
 */
@GameTestHolder("create_engines")
@PrefixGameTestTemplate(false)
public class PortLoadGameTests {

	private static final int PER_ROW = 10;

	/**
	 * The mod's GameTests are written for the flat world vanilla's GameTest server makes. Forge 1.20.1 makes the test world
	 * from server.properties instead (build.gradle sets it flat): in a normal world the tests sit underground, beside caves
	 * of water and lava in a random biome, and engines drown and batteries go cold at random.
	 */
	@GameTest(template = "port_empty", batch = "port-world")
	public static void theTestWorldIsFlat(GameTestHelper helper) {
		helper.assertTrue(helper.getLevel()
			.getChunkSource()
			.getGenerator() instanceof net.minecraft.world.level.levelgen.FlatLevelSource, "the GameTest world is not flat");
		helper.succeed();
	}

	/** Its own batch, so its many blocks share no batch with an engine test. */
	@GameTest(template = "port_empty", timeoutTicks = 300, batch = "port-every-block")
	public static void everyBlockTicksSavesAndLoads(GameTestHelper helper) {
		List<String> failures = new ArrayList<>();
		List<BlockPos> placed = new ArrayList<>();
		int n = 0;
		int fluids = 0;
		for (Map.Entry<net.minecraft.resources.ResourceKey<Block>, Block> entry : ForgeRegistries.BLOCKS.getEntries()) {
			ResourceLocation id = entry.getKey()
				.location();
			if (!id.getNamespace()
				.equals("create_engines"))
				continue;
			// The fuels' fluid blocks are the game's own LiquidBlock, with none of the mod's code in them; placed, they flow
			// out of the test and stay in the ground later batches are built on
			if (entry.getValue() instanceof LiquidBlock) {
				fluids++;
				continue;
			}
			BlockPos pos = new BlockPos(1 + 3 * (n % PER_ROW), 2, 1 + 3 * (n / PER_ROW));
			n++;
			try {
				helper.setBlock(pos, entry.getValue()
					.defaultBlockState());
				placed.add(pos);
			} catch (Throwable t) {
				report(failures, "place " + id, t);
			}
		}
		if (n < 20 || n > PER_ROW * PER_ROW)
			failures.add("expected the mod's blocks to fit the test, found " + n);
		if (fluids == 0)
			failures.add("expected the fuels' fluid blocks to be registered, found none");
		System.out.println("PORT smoke: " + fluids + " fluid blocks registered, not placed");

		helper.runAfterDelay(100, () -> {
			Player player = helper.makeMockPlayer();
			long entities = placed.stream()
				.filter(pos -> helper.getLevel()
					.getBlockEntity(helper.absolutePos(pos)) != null)
				.count();
			System.out.println("PORT smoke: " + placed.size() + " blocks placed, " + entities + " block entities after 100 ticks");
			for (BlockPos pos : placed)
				check(helper, pos, player, failures);
			if (failures.isEmpty())
				helper.succeed();
			else
				helper.fail(failures.size() + " failures: " + String.join("; ", failures));
		});
	}

	private static void check(GameTestHelper helper, BlockPos pos, Player player, List<String> failures) {
		BlockState state = helper.getBlockState(pos);
		if (state.isAir())
			return;
		String name = String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock()));
		BlockPos at = helper.absolutePos(pos);
		String step = "save and load";
		try {
			if (state.getBlock() instanceof EntityBlock entityBlock) {
				BlockEntity be = helper.getLevel()
					.getBlockEntity(at);
				if (be != null) {
					CompoundTag saved = be.saveWithFullMetadata();
					BlockEntity again = entityBlock.newBlockEntity(at, state);
					again.load(saved);
					again.getUpdateTag();
					step = "item data";
					if (be instanceof CarriesItemData carrier) {
						ItemStack stack = new ItemStack(state.getBlock());
						carrier.collectImplicitComponents(new CarriedData(stack));
						((CarriesItemData) again).applyImplicitComponents(new CarriedData(stack));
					}
					step = "capabilities";
					for (Direction side : Direction.values()) {
						be.getCapability(ForgeCapabilities.FLUID_HANDLER, side);
						be.getCapability(ForgeCapabilities.ITEM_HANDLER, side);
						be.getCapability(ForgeCapabilities.ENERGY, side);
					}
				}
			}
			step = "use";
			state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
			step = "break";
			helper.getLevel()
				.destroyBlock(at, true);
		} catch (Throwable t) {
			report(failures, step + " " + name, t);
		}
	}

	private static void report(List<String> failures, String what, Throwable t) {
		t.printStackTrace();
		failures.add(what + ": " + t);
	}
}
