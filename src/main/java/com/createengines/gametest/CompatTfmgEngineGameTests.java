package com.createengines.gametest;

import java.util.Locale;
import java.util.function.Supplier;

import com.createengines.CreateEngines;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * This mod's fuels in Create: The Factory Must Grow's own engines, each beside the same engine on TFMG's fuel (see
 * {@link CompatForeignEngineGameTests}). Its engines are built as a player builds them: parts and cylinders go in by hand,
 * the throttle is redstone, and its large engines are given compressed air.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompatTfmgEngineGameTests {

	private static final String TFMG = "tfmg";
	/** More parts than any of its engines takes: a part that will not go in ends here and not in a hung test. */
	private static final int MOST_PARTS = 32;

	private CompatTfmgEngineGameTests() {
	}

	/** Its large engines turn a powered shaft and burn their fuel with compressed air. */
	private static CompatForeignEngineGameTests.Rig large() {
		return new CompatForeignEngineGameTests.Rig() {
			@Override
			public BlockPos place(GameTestHelper helper, BlockPos pos, Block engine) {
				return CompatForeignEngineGameTests.upright(AllBlocks.POWERED_SHAFT::getDefaultState)
					.place(helper, pos, engine);
			}

			@Override
			public void prepare(GameTestHelper helper, BlockPos pos) {
				int air = CompatForeignEngineGameTests.pour(helper, pos, CompatRigs.fluid(helper, TFMG + ":air"));
				helper.assertTrue(air > 0, "the engine took no air");
				helper.setBlock(pos.north(), Blocks.REDSTONE_BLOCK);
			}
		};
	}

	/** Its engines of cylinders: one block, given a shaft where it needs one, its parts, {@code cylinder} and full redstone. */
	private static CompatForeignEngineGameTests.Rig assembled(String cylinder) {
		return new CompatForeignEngineGameTests.Rig() {
			@Override
			public BlockPos place(GameTestHelper helper, BlockPos pos, Block engine) {
				helper.setBlock(pos, engine);
				return pos;
			}

			@Override
			public void prepare(GameTestHelper helper, BlockPos pos) {
				Player player = helper.makeMockPlayer(GameType.SURVIVAL);
				// An engine that is placed as one of a row has no output until a shaft goes in
				if (state(helper, pos).equals("normal"))
					use(helper, player, pos, new ItemStack(AllBlocks.SHAFT.asItem()));
				for (int i = 0; i < MOST_PARTS; i++) {
					Ingredient next = (Ingredient) ask(helper, pos, "nextComponent");
					if (next.isEmpty())
						break;
					use(helper, player, pos, next.getItems()[0].copy());
				}
				helper.assertTrue(((Ingredient) ask(helper, pos, "nextComponent")).isEmpty(), "a part would not go in");
				ItemStack fitted = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(TFMG + ":" + cylinder)));
				helper.assertTrue(!fitted.isEmpty(), "there is no item " + cylinder);
				for (int i = 0; i < MOST_PARTS && !(Boolean) ask(helper, pos, "hasAllPistons"); i++)
					use(helper, player, pos, fitted.copy());
				helper.assertTrue((Boolean) ask(helper, pos, "hasAllPistons"), "a cylinder would not go in");
				helper.setBlock(pos.below(), Blocks.REDSTONE_BLOCK);
			}
		};
	}

	private static String state(GameTestHelper helper, BlockPos pos) {
		BlockState state = helper.getBlockState(pos);
		for (Property<?> property : state.getProperties())
			if (property.getName()
				.equals("engine_state"))
				return String.valueOf(state.getValue(property))
					.toLowerCase(Locale.ROOT);
		return "";
	}

	private static void use(GameTestHelper helper, Player player, BlockPos pos, ItemStack held) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		helper.useBlock(pos, player);
	}

	/** TFMG is not compiled against, so what its engine still lacks is asked by name. */
	private static Object ask(GameTestHelper helper, BlockPos pos, String method) {
		Object engine = helper.getBlockEntity(pos);
		try {
			return engine.getClass()
				.getMethod(method)
				.invoke(engine);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(engine.getClass() + " has no usable " + method, e);
		}
	}

	private static void tfmg(GameTestHelper helper, String check, String engine, Supplier<CompatForeignEngineGameTests.Rig> rig,
		String theirs, Fluid ours) {
		if (!CompatChecks.absent(helper, TFMG))
			CompatForeignEngineGameTests.turns(helper, check, TFMG + ":" + engine, rig.get(),
				CompatRigs.fluid(helper, TFMG + ":" + theirs), ours);
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgLargeEngineOnOurDiesel(GameTestHelper helper) {
		tfmg(helper, "tfmg.large-diesel", "large_engine", () -> large(), "diesel", CEFluids.DIESEL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgLargeEngineOnOurKerosene(GameTestHelper helper) {
		tfmg(helper, "tfmg.large-kerosene", "large_engine", () -> large(), "kerosene", CEFluids.KEROSENE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgSimpleLargeEngineOnOurDiesel(GameTestHelper helper) {
		tfmg(helper, "tfmg.simple-large-diesel", "simple_large_engine", () -> large(), "diesel", CEFluids.DIESEL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgSimpleLargeEngineOnOurKerosene(GameTestHelper helper) {
		tfmg(helper, "tfmg.simple-large-kerosene", "simple_large_engine", () -> large(), "kerosene", CEFluids.KEROSENE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgRegularEngineOnOurGasoline(GameTestHelper helper) {
		tfmg(helper, "tfmg.regular-gasoline", "regular_engine", () -> assembled("engine_cylinder"), "gasoline", CEFluids.GASOLINE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgRegularEngineOnOurDiesel(GameTestHelper helper) {
		tfmg(helper, "tfmg.regular-diesel", "regular_engine", () -> assembled("diesel_engine_cylinder"), "diesel", CEFluids.DIESEL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgRegularEngineOnOurKerosene(GameTestHelper helper) {
		tfmg(helper, "tfmg.regular-kerosene", "regular_engine", () -> assembled("engine_cylinder"), "kerosene", CEFluids.KEROSENE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgRadialEngineOnOurGasoline(GameTestHelper helper) {
		tfmg(helper, "tfmg.radial-gasoline", "radial_engine", () -> assembled("engine_cylinder"), "gasoline", CEFluids.GASOLINE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgRadialEngineOnOurDiesel(GameTestHelper helper) {
		tfmg(helper, "tfmg.radial-diesel", "radial_engine", () -> assembled("diesel_engine_cylinder"), "diesel", CEFluids.DIESEL.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgRadialEngineOnOurKerosene(GameTestHelper helper) {
		tfmg(helper, "tfmg.radial-kerosene", "radial_engine", () -> assembled("engine_cylinder"), "kerosene", CEFluids.KEROSENE.get()
			.getSource());
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void compatCheckTfmgTurbineEngineOnOurKerosene(GameTestHelper helper) {
		tfmg(helper, "tfmg.turbine-kerosene", "turbine_engine", () -> assembled("turbine_blade"), "kerosene", CEFluids.KEROSENE.get()
			.getSource());
	}
}
