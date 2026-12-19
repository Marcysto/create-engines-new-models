package com.createengines.gametest;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.WearService;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.blueprint.EngineFittings;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.BatteryIgnition;
import com.createengines.engine.sim.IgnitionSource;
import com.createengines.engine.sim.PlasmaIgnition;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Plasma Injection System: fitted where a Spark Plug goes, on a head or a rotor housing. Fitting it, taking it out, what a schematic
 * and a broken block give, what the scanner makes of it and what a firing costs the bank.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlasmaIgnitionGameTests {

	private static final String BATCH = "plasma-ignition";

	private static final BlockPos HEAD = new BlockPos(2, 1, 2);
	private static final BlockPos A = new BlockPos(6, 1, 1);

	private static BlockState head(boolean plug, boolean plasma) {
		return CEBlocks.CYLINDER_HEAD.getDefaultState()
			.setValue(CylinderHeadBlock.HAS_SPARK_PLUG, plug)
			.setValue(CylinderHeadBlock.PLASMA, plasma);
	}

	private static Player holding(GameTestHelper helper, ItemStack stack) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return player;
	}

	private static void sneakEmptyHanded(GameTestHelper helper, Player player) {
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.useBlock(HEAD, player);
	}

	private static boolean needs(net.minecraft.world.level.block.Block block, BlockState state,
								 net.minecraft.world.level.block.entity.BlockEntity entity, Item item) {
		var needed = ((com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement) block).getRequiredItems(state, entity);
		boolean found = false;
		for (var required : needed.getRequiredItems())
			found |= required.stack.is(item);
		return found;
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void itGoesInWhereAPlugDoesAndComesOutAsItself(GameTestHelper helper) {
		helper.setBlock(HEAD, head(false, false));
		ItemStack held = new ItemStack(CEItems.PLASMA_INJECTION_SYSTEM.get(), 2);
		Player player = holding(helper, held);
		helper.useBlock(HEAD, player);
		BlockState fitted = helper.getBlockState(HEAD);
		helper.assertTrue(fitted.getValue(CylinderHeadBlock.HAS_SPARK_PLUG) && fitted.getValue(CylinderHeadBlock.PLASMA),
			"Fitted in the plug's place: " + fitted);
		helper.assertTrue(held.getCount() == 1, "using up one: " + held.getCount());
		sneakEmptyHanded(helper, player);
		BlockState emptied = helper.getBlockState(HEAD);
		helper.assertTrue(!emptied.getValue(CylinderHeadBlock.HAS_SPARK_PLUG) && !emptied.getValue(CylinderHeadBlock.PLASMA),
			"Taken out: " + emptied);
		helper.assertTrue(player.getInventory().countItem(CEItems.PLASMA_INJECTION_SYSTEM.get()) == 1
			&& player.getInventory().countItem(CEItems.SPARK_PLUG.get()) == 0, "and handed back as what it is");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aCoilDoesNotFitOnIt(GameTestHelper helper) {
		helper.setBlock(HEAD, head(true, true));
		ItemStack coil = new ItemStack(CEItems.IGNITION_COIL.get());
		helper.useBlock(HEAD, holding(helper, coil));
		helper.assertTrue(!helper.getBlockState(HEAD).getValue(CylinderHeadBlock.HAS_COIL), "No coil on a plasma system");
		helper.assertTrue(coil.getCount() == 1, "and it stays in the hand");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aBrokenHeadDropsItAndASchematicPricesIt(GameTestHelper helper) {
		BlockState state = head(true, true);
		helper.assertTrue(needs(state.getBlock(), state, null, CEItems.PLASMA_INJECTION_SYSTEM.get()), "A schematic is given one");
		helper.assertTrue(!needs(state.getBlock(), state, null, CEItems.SPARK_PLUG.get()), "and no plug with it");
		helper.setBlock(HEAD, state);
		helper.setBlock(HEAD, Blocks.AIR);
		helper.assertItemEntityPresent(CEItems.PLASMA_INJECTION_SYSTEM.get(), HEAD, 3);
		helper.assertItemEntityNotPresent(CEItems.SPARK_PLUG.get(), HEAD, 3);
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aRotorHousingTakesItKeepsItsWearAndRefusesACoil(GameTestHelper helper) {
		helper.setBlock(HEAD, CEBlocks.ROTOR_HOUSING.getDefaultState());
		ItemStack system = WearService.withWear(new ItemStack(CEItems.PLASMA_INJECTION_SYSTEM.get()), 0.25);
		Player player = holding(helper, system);
		helper.useBlock(HEAD, player);
		RotorHousingBlockEntity housing = helper.getBlockEntity(HEAD);
		helper.assertTrue(helper.getBlockState(HEAD).getValue(RotorHousingBlock.HAS_SPARK_PLUG) && housing.hasPlasma(), "Fitted");
		helper.assertTrue(Math.abs(housing.plugWear() - 0.25) < 1e-6, "with the wear it had: " + housing.plugWear());
		BlockState state = helper.getBlockState(HEAD);
		helper.assertTrue(needs(state.getBlock(), state, housing, CEItems.PLASMA_INJECTION_SYSTEM.get())
			&& !needs(state.getBlock(), state, housing, CEItems.SPARK_PLUG.get()), "A schematic is given it and no plug");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CEItems.IGNITION_COIL.get()));
		helper.useBlock(HEAD, player);
		helper.assertTrue(!helper.getBlockState(HEAD).getValue(RotorHousingBlock.HAS_COIL), "No coil on a plasma system");
		sneakEmptyHanded(helper, player);
		helper.assertTrue(!helper.getBlockState(HEAD).getValue(RotorHousingBlock.HAS_SPARK_PLUG) && !housing.hasPlasma(), "Taken out");
		ItemStack back = player.getInventory().items.stream()
			.filter(stack -> stack.is(CEItems.PLASMA_INJECTION_SYSTEM.get()))
			.findFirst()
			.orElse(ItemStack.EMPTY);
		helper.assertTrue(Math.abs(WearService.wearOf(back) - 0.25) < 1e-6, "handed back with its wear: " + back);
		// A plain plug fitted afterwards is a plain plug
		player.setShiftKeyDown(false);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CEItems.SPARK_PLUG.get()));
		helper.useBlock(HEAD, player);
		helper.assertTrue(helper.getBlockState(HEAD).getValue(RotorHousingBlock.HAS_SPARK_PLUG) && !housing.hasPlasma(), "A plug");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aBlueprintCarriesARotorsAndPaysForIt(GameTestHelper helper) {
		helper.setBlock(HEAD, CEBlocks.ROTOR_HOUSING.getDefaultState());
		helper.useBlock(HEAD, holding(helper, new ItemStack(CEItems.PLASMA_INJECTION_SYSTEM.get())));
		RotorHousingBlockEntity housing = helper.getBlockEntity(HEAD);
		java.util.Map<String, Integer> dials = new java.util.HashMap<>();
		EngineFittings.read(housing, dials);
		helper.assertTrue(Integer.valueOf(1).equals(dials.get(EngineFittings.PLASMA)), "Recorded: " + dials);
		List<ItemStack> cost = EngineFittings.cost(helper.getBlockState(HEAD), dials);
		helper.assertTrue(cost.stream().anyMatch(stack -> stack.is(CEItems.PLASMA_INJECTION_SYSTEM.get()))
			&& cost.stream().noneMatch(stack -> stack.is(CEItems.SPARK_PLUG.get())), "Paid for as itself: " + cost);
		housing.setPlasma(false);
		EngineFittings.apply(housing, dials);
		helper.assertTrue(housing.hasPlasma(), "and fitted by a build");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aBrokenRotorHousingDropsIt(GameTestHelper helper) {
		helper.setBlock(HEAD, CEBlocks.ROTOR_HOUSING.getDefaultState());
		helper.useBlock(HEAD, holding(helper, new ItemStack(CEItems.PLASMA_INJECTION_SYSTEM.get())));
		helper.setBlock(HEAD, Blocks.AIR);
		helper.assertItemEntityPresent(CEItems.PLASMA_INJECTION_SYSTEM.get(), HEAD, 3);
		helper.assertItemEntityNotPresent(CEItems.SPARK_PLUG.get(), HEAD, 3);
		helper.succeed();
	}

	private static EngineLayout scan(GameTestHelper helper) {
		EngineLayout layout = EngineScanner.scan(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY));
		if (layout == null || layout.cylinders().isEmpty())
			helper.fail("the test engine should scan to a layout with a cylinder");
		return layout;
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void theScannerCountsItAndNoCoilWithIt(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.assertTrue(!scan(helper).cylinders().get(0).plasma(), "A plug is not one");
		helper.setBlock(TestEngine.HEAD, helper.getBlockState(TestEngine.HEAD)
			.setValue(CylinderHeadBlock.PLASMA, true)
			.setValue(CylinderHeadBlock.HAS_COIL, true));
		EngineLayout.Cylinder fitted = scan(helper).cylinders().get(0);
		helper.assertTrue(fitted.plasma() && fitted.sparkPlug(), "Fitted, it is the cylinder's ignition");
		helper.assertTrue(!fitted.ignitionCoil(), "and a coil a command put on it counts for nothing");
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 100, batch = BATCH)
	public static void theScannerCountsItInAllThreeChambersOfARotor(GameTestHelper helper) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(20, () -> {
			RotorHousingBlockEntity housing = helper.getBlockEntity(TestEngine.HOUSING);
			housing.setPlasma(true);
			List<EngineLayout.Cylinder> chambers = scan(helper).cylinders();
			helper.assertTrue(chambers.size() == 3 && chambers.stream().allMatch(EngineLayout.Cylinder::plasma), "All three");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aFiringCostsTwoSparksAndAFlatBankStopsIt(GameTestHelper helper) {
		helper.setBlock(A, CEBlocks.BATTERY.getDefaultState());
		BatteryBlockEntity battery = helper.getBlockEntity(A);
		battery.charge(3);
		IgnitionSource plasma = new BatteryIgnition(helper.getLevel(), List.of(helper.absolutePos(A))).plasmaIgnition();
		helper.assertTrue(plasma.plasma() && plasma.installed() && plasma.powered(), "A charged bank can fire it");
		helper.assertTrue(plasma.spark(), "once");
		helper.assertTrue(Math.abs(battery.charge() - (3 - PlasmaIgnition.SPARKS)) < 1e-3, "for two sparks: " + battery.charge());
		helper.assertTrue(!plasma.powered() && !plasma.spark(), "with one left it does not fire");
		helper.succeed();
	}
}
