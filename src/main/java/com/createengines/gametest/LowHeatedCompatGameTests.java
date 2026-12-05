package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.HeatExchangerBlockEntity;
import com.createengines.content.refinery.ColumnPortBlockEntity;
import com.createengines.engine.sim.Heat;
import com.createengines.engine.sim.HeatRecovery;
import com.createengines.engine.sim.RefiningColumn.Limit;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CERecipes;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Create: Low-Heated beside this mod ({@code lowheated.*} in src/smoke/compat-checks.txt): a refining column over its Basic
 * Burner, and the heat sources that mod's changes to Create could disturb. Its recipes are checked in
 * {@link CompatInterferenceGameTests}.
 * <p>
 * Without the mod loaded (the normal GameTest run) these only pass over; with {@code create_engines.requireLowHeated} set, as
 * {@code runGameTestServerLowHeated} does, a missing mod is a failure.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class LowHeatedCompatGameTests {

	static final String MOD = "createlowheated";

	private static final boolean REQUIRED = Boolean.getBoolean("create_engines.requireLowHeated");

	/** True, after passing the test, when the mod is not here and this run does not ask for it. */
	static boolean absent(GameTestHelper helper) {
		boolean absent = CompatChecks.absent(helper, MOD);
		helper.assertTrue(!absent || !REQUIRED, "The run requires Create: Low-Heated but it is not loaded");
		return absent;
	}

	/** Low heat is something a base is, never something a route asks for. */
	@GameTest(template = "empty")
	public static void aRouteCannotAskForLowHeat(GameTestHelper helper) {
		var ops = helper.getLevel()
			.registryAccess()
			.createSerializationContext(JsonOps.INSTANCE);
		for (String heat : new String[] {"low", "heated"}) {
			var json = JsonParser.parseString("{\"feed\":{\"fluid\":\"minecraft:water\",\"amount\":1000},"
				+ "\"product\":{\"id\":\"minecraft:lava\",\"amount\":10},\"heat\":\"" + heat + "\"}");
			boolean read = CERecipes.REFINING_SERIALIZER.get()
				.codec()
				.codec()
				.parse(ops, json)
				.isSuccess();
			helper.assertTrue(read == heat.equals("heated"), "a route asking for " + heat + " read as " + read);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void compatCheckLowHeatedBurnerRuns(GameTestHelper helper) {
		if (absent(helper))
			return;
		BlockPos base = new BlockPos(1, 1, 1);
		basicBurner(helper, base, new ItemStack(Items.COAL, 16));
		BlockPos reboiler = column(helper, base);
		helper.runAfterDelay(20, () -> feed(helper, reboiler, CEFluids.PLANT_OIL.getSource(), Items.COAL));
		helper.succeedWhen(() -> {
			ColumnPortBlockEntity port = port(helper, reboiler);
			helper.assertTrue(port.heat() == Heat.LOW, "the base should read as low heat, reads " + port.heat() + " over "
				+ helper.getBlockState(base));
			FluidStack made = port.productTank()
				.getFluid();
			helper.assertTrue(made.getFluid() == CEFluids.DIESEL.getSource() && made.getAmount() >= 5,
				"the column should be making diesel, holds " + made);
			CompatChecks.passed("lowheated.burner-runs");
		});
	}

	/** Two columns fed on the same tick: over low heat one passes half of what the other does over a kindled Blaze Burner. */
	@GameTest(template = "empty", timeoutTicks = 500)
	public static void compatCheckLowHeatedHalfSpeed(GameTestHelper helper) {
		if (absent(helper))
			return;
		BlockPos low = new BlockPos(1, 1, 1);
		BlockPos full = new BlockPos(5, 1, 1);
		basicBurner(helper, low, new ItemStack(Items.COAL, 16));
		blazeBurner(helper, full, new ItemStack(Items.COAL));
		BlockPos slow = column(helper, low);
		BlockPos fast = column(helper, full);
		helper.runAfterDelay(40, () -> {
			feed(helper, slow, CEFluids.PLANT_OIL.getSource(), Items.COAL);
			feed(helper, fast, CEFluids.PLANT_OIL.getSource(), Items.COAL);
		});
		helper.runAfterDelay(240, () -> {
			int bySlow = 1000 - port(helper, slow).feedTank()
				.getFluidAmount();
			int byFast = 1000 - port(helper, fast).feedTank()
				.getFluidAmount();
			boolean half = port(helper, slow).heat() == Heat.LOW && port(helper, fast).heat() == Heat.HEATED && byFast >= 80
				&& Math.abs(2 * bySlow - byFast) <= 4;
			CompatChecks.settle(helper, "lowheated.half-speed", half ? null : "after 200 ticks the column on "
				+ port(helper, slow).heat() + " heat took " + bySlow + " mB and the one on " + port(helper, fast).heat()
				+ " took " + byFast);
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void compatCheckLowHeatedNoSuperheat(GameTestHelper helper) {
		if (absent(helper))
			return;
		BlockPos base = new BlockPos(1, 1, 1);
		basicBurner(helper, base, new ItemStack(Items.COAL, 16));
		BlockPos reboiler = column(helper, base);
		// Water is methanol's feed alone, and that route asks for superheat
		helper.runAfterDelay(20, () -> feed(helper, reboiler, Fluids.WATER, Items.OAK_LOG));
		helper.runAfterDelay(120, () -> {
			ColumnPortBlockEntity port = port(helper, reboiler);
			boolean held = port.heat() == Heat.LOW && port.limit() == Limit.COLD && port.productTank()
				.getFluid()
				.isEmpty() && port.feedTank()
					.getFluidAmount() == 1000;
			CompatChecks.settle(helper, "lowheated.no-superheat", held ? null : "on " + port.heat() + " heat the column is "
				+ port.limit() + " and holds " + port.productTank()
					.getFluid());
		});
	}

	/** A Basic Burner that burns out leaves the column cold; fuelled and lit again, the column carries on. */
	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckLowHeatedBurnerOut(GameTestHelper helper) {
		if (absent(helper))
			return;
		BlockPos base = new BlockPos(1, 1, 1);
		// A stick is the shortest burn there is
		basicBurner(helper, base, new ItemStack(Items.STICK));
		BlockPos reboiler = column(helper, base);
		List<Integer> madeCold = new ArrayList<>();
		helper.startSequence()
			.thenExecuteAfter(15, () -> feed(helper, reboiler, CEFluids.PLANT_OIL.getSource(), Items.COAL))
			.thenWaitUntil(() -> helper.assertTrue(port(helper, reboiler).heat() == Heat.NONE
				&& port(helper, reboiler).limit() == Limit.COLD, "waiting for the burner to go out: " + helper.getBlockState(base)))
			.thenExecute(() -> {
				madeCold.add(port(helper, reboiler).productTank()
					.getFluidAmount());
				light(helper, base, new ItemStack(Items.COAL, 16));
			})
			.thenWaitUntil(() -> helper.assertTrue(port(helper, reboiler).heat() == Heat.LOW
				&& port(helper, reboiler).productTank()
					.getFluidAmount() > madeCold.get(0) + 4, "waiting for the column to pick up: " + helper.getBlockState(base)))
			.thenExecute(() -> CompatChecks.passed("lowheated.burner-out"))
			.thenSucceed();
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void compatCheckLowHeatedBlaze(GameTestHelper helper) {
		if (absent(helper))
			return;
		BlockPos kindled = new BlockPos(1, 1, 1);
		BlockPos seething = new BlockPos(5, 1, 1);
		blazeBurner(helper, kindled, new ItemStack(Items.COAL));
		blazeBurner(helper, seething, AllItems.BLAZE_CAKE.asStack());
		BlockPos one = column(helper, kindled);
		BlockPos two = column(helper, seething);
		helper.runAfterDelay(60, () -> {
			Heat first = port(helper, one).heat();
			Heat second = port(helper, two).heat();
			CompatChecks.settle(helper, "lowheated.blaze", first == Heat.HEATED && second == Heat.SUPERHEATED ? null
				: "a kindled Blaze Burner reads " + first + " and a seething one " + second);
		});
	}

	/** What a basin finds over this mod's heaters is what their own state says, as it is without the add-on. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void compatCheckLowHeatedExchanger(GameTestHelper helper) {
		if (absent(helper))
			return;
		List<String> wrong = new ArrayList<>();
		for (BlockState heater : new BlockState[] {CEBlocks.HEAT_EXCHANGER.getDefaultState(),
			CEBlocks.RADIATOR.getDefaultState()})
			for (HeatLevel level : new HeatLevel[] {HeatLevel.NONE, HeatLevel.SMOULDERING, HeatLevel.KINDLED, HeatLevel.SEETHING}) {
				HeatLevel read = BasinBlockEntity.getHeatLevelOf(heater.setValue(BlazeBurnerBlock.HEAT_LEVEL, level));
				if (read != level)
					wrong.add("a basin reads " + heater.getBlock()
						.getDescriptionId() + " at " + level + " as " + read);
			}
		BlockPos base = new BlockPos(1, 1, 1);
		helper.setBlock(base, CEBlocks.HEAT_EXCHANGER.getDefaultState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
		BlockPos reboiler = column(helper, base);
		helper.runAfterDelay(25, () -> {
			if (port(helper, reboiler).heat() != Heat.HEATED)
				wrong.add("a column over a kindled heat exchanger reads " + port(helper, reboiler).heat());
			CompatChecks.settle(helper, "lowheated.exchanger", wrong.isEmpty() ? null : String.join("; ", wrong));
		});
	}

	/**
	 * This mod has a basin ignore campfires (its passive-heater setting is off by default): the heat exchanger and battery still read
	 * a lit one as the least heat (2.8's campfire heat source read it as none here, caught by the release gate), and an unlit one as none.
	 */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void compatCheckLowHeatedCampfire(GameTestHelper helper) {
		if (absent(helper))
			return;
		List<String> wrong = new ArrayList<>();
		BlockState lit = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
		BlockState unlit = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false);
		if (HeatExchangerBlockEntity.heatOf(lit) != HeatRecovery.SMOULDER)
			wrong.add("a lit campfire gives " + HeatExchangerBlockEntity.heatOf(lit) + " (Create reads it as "
				+ BasinBlockEntity.getHeatLevelOf(lit) + ")");
		if (HeatExchangerBlockEntity.heatOf(unlit) != HeatRecovery.NONE)
			wrong.add("an unlit campfire gives " + HeatExchangerBlockEntity.heatOf(unlit));
		CompatChecks.settle(helper, "lowheated.campfire", wrong.isEmpty() ? null : String.join("; ", wrong));
	}

	/** A one-wide column standing on {@code base}, and where its Reboiler is. */
	private static BlockPos column(GameTestHelper helper, BlockPos base) {
		BlockPos reboiler = base.above();
		helper.setBlock(reboiler, CEBlocks.REBOILER.getDefaultState());
		helper.setBlock(reboiler.above(), CEBlocks.COLUMN_SECTION.getDefaultState());
		helper.setBlock(reboiler.above(2), CEBlocks.COLUMN_SECTION.getDefaultState());
		helper.setBlock(reboiler.above(3), CEBlocks.CONDENSER.getDefaultState());
		return reboiler;
	}

	private static ColumnPortBlockEntity port(GameTestHelper helper, BlockPos pos) {
		return (ColumnPortBlockEntity) helper.getBlockEntity(pos);
	}

	private static void feed(GameTestHelper helper, BlockPos reboiler, Fluid fluid, Item catalyst) {
		int taken = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(reboiler), Direction.UP)
			.fill(new FluidStack(fluid, 1000), IFluidHandler.FluidAction.EXECUTE);
		helper.assertTrue(taken == 1000, "the Reboiler should take 1000 mB, took " + taken);
		helper.getLevel()
			.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(reboiler), Direction.UP)
			.insertItem(0, new ItemStack(catalyst, 4), false);
	}

	/** A Basic Burner with this fuel in it, lit. */
	private static void basicBurner(GameTestHelper helper, BlockPos pos, ItemStack fuel) {
		Block burner = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(MOD + ":basic_burner"));
		helper.setBlock(pos, burner.defaultBlockState());
		light(helper, pos, fuel);
	}

	/** Puts fuel in a Basic Burner as a funnel would, and lights it as flint and steel would. */
	private static void light(GameTestHelper helper, BlockPos pos, ItemStack fuel) {
		var slot = helper.getLevel()
			.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
		helper.assertTrue(slot != null && slot.insertItem(0, fuel, false)
			.isEmpty(), "the Basic Burner should take " + fuel);
		BlockState state = helper.getBlockState(pos);
		Property<?> lit = state.getBlock()
			.getStateDefinition()
			.getProperty("lit");
		helper.assertTrue(lit != null, "no lit property on " + state);
		helper.setBlock(pos, set(state, lit, "true"));
	}

	/** A Create Blaze Burner, fed as a player would feed it. */
	private static void blazeBurner(GameTestHelper helper, BlockPos pos, ItemStack fuel) {
		helper.setBlock(pos, AllBlocks.BLAZE_BURNER.getDefaultState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
		BlazeBurnerBlock.tryInsert(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), fuel, false, false,
			false);
	}

	private static <T extends Comparable<T>> BlockState set(BlockState state, Property<T> property, String value) {
		return state.setValue(property, property.getValue(value)
			.orElseThrow(() -> new IllegalStateException(value + " is not a value of " + property.getName())));
	}
}
