package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Create: Power Grid, whose circuit meets Forge Energy at two blocks: the FE Inverter takes it on its facing side, and the
 * Device Connector pushes it into the block it faces. An Alternator is run into the one, a Battery is charged from the other,
 * and the energy is measured at both ends. {@code runGameTestServerPowerGrid} loads the mod and sets
 * {@code create_engines.requirePowerGrid}, so a run that names it cannot pass without it; without the mod each test passes at
 * once. The wire is the one thing reached by name, as Power Grid is never compiled against.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PowerGridCompatGameTests {

	private static final String MOD = "powergrid";
	private static final String ELECTRICITY = "org.patryk3211.powergrid.electricity.wire.";

	private static final BlockPos MOTOR = new BlockPos(1, 1, 2);
	private static final BlockPos ALTERNATOR = new BlockPos(2, 1, 2);
	private static final BlockPos INVERTER = new BlockPos(3, 1, 2);
	private static final BlockPos CONNECTOR = new BlockPos(5, 1, 2);
	private static final BlockPos BATTERY = new BlockPos(6, 1, 2);
	/** What is put into the inverter by hand where no Alternator runs. */
	private static final int PUT = 2000;

	private static boolean absent(GameTestHelper helper) {
		if (ModList.get()
			.isLoaded(MOD))
			return false;
		helper.assertTrue(!Boolean.getBoolean("create_engines.requirePowerGrid"), "This run is Power Grid's and it is not loaded");
		helper.succeed();
		return true;
	}

	/** A Power Grid block facing {@code facing}. */
	private static BlockState block(GameTestHelper helper, String name, Direction facing) {
		var block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(MOD, name))
			.orElse(null);
		helper.assertTrue(block != null, "Power Grid has no block " + name);
		return facing(block.defaultBlockState(), facing);
	}

	@SuppressWarnings("unchecked")
	private static BlockState facing(BlockState state, Direction facing) {
		for (Property<?> property : state.getProperties())
			if (property.getName()
				.equals("facing"))
				return state.setValue((Property<Direction>) property, facing);
		throw new IllegalStateException(state + " has no facing");
	}

	private static void alternator(GameTestHelper helper) {
		helper.setBlock(MOTOR, com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		CreativeMotorBlockEntity drive = helper.getBlockEntity(MOTOR);
		drive.generatedSpeed.setValue(64);
		helper.setBlock(ALTERNATOR, CEBlocks.ALTERNATOR.getDefaultState()
			.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.X));
	}

	private static IEnergyStorage energy(GameTestHelper helper, BlockPos pos, Direction side) {
		IEnergyStorage energy = helper.getLevel()
			.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(pos), side);
		helper.assertTrue(energy != null, "No Forge Energy at " + pos + " from " + side);
		return energy;
	}

	/** Runs a wire from each of the inverter's two output terminals to the matching terminal of the connector. */
	private static void wire(GameTestHelper helper) {
		Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(MOD, "wire"))
			.orElse(null);
		helper.assertTrue(item != null, "Power Grid has no wire item");
		try {
			Class<?> endpoint = Class.forName(ELECTRICITY + "BlockWireEndpoint");
			var at = endpoint.getConstructor(BlockPos.class, int.class);
			var create = Class.forName(ELECTRICITY + "HangingWireEntity")
				.getMethod("create", Level.class, endpoint, endpoint, ItemStack.class, Float.class);
			for (int terminal = 0; terminal < 2; terminal++) {
				Object wire = create.invoke(null, helper.getLevel(), at.newInstance(helper.absolutePos(INVERTER), terminal),
					at.newInstance(helper.absolutePos(CONNECTOR), terminal), new ItemStack(item, 8), null);
				helper.assertTrue(helper.getLevel()
					.addFreshEntity((Entity) wire), "The wire did not join the world");
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Power Grid's wires are not made the way this test makes them", e);
		}
	}

	private static void circuit(GameTestHelper helper) {
		helper.setBlock(INVERTER, block(helper, "fe_inverter", Direction.WEST));
		helper.setBlock(BATTERY, CEBlocks.BATTERY.getDefaultState());
		helper.setBlock(CONNECTOR, block(helper, "device_connector", Direction.EAST));
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void anAlternatorFeedsThePowerGridInverter(GameTestHelper helper) {
		if (absent(helper))
			return;
		alternator(helper);
		helper.setBlock(INVERTER, block(helper, "fe_inverter", Direction.WEST));
		helper.runAtTickTime(200, () -> {
			int held = energy(helper, INVERTER, Direction.WEST).getEnergyStored();
			org.slf4j.LoggerFactory.getLogger(PowerGridCompatGameTests.class)
				.info("Power Grid: the inverter holds {} FE after 200 ticks beside an Alternator at 64 RPM", held);
			CompatChecks.settle(helper, "powergrid.alternator", held > 0 ? null : "its inverter was given nothing by an Alternator");
		});
	}

	@GameTest(template = "empty", timeoutTicks = 500)
	public static void aDeviceConnectorChargesABatteryWithNoMoreThanWasPutIn(GameTestHelper helper) {
		if (absent(helper))
			return;
		circuit(helper);
		int[] taken = {0};
		helper.runAtTickTime(5, () -> {
			wire(helper);
			taken[0] = energy(helper, INVERTER, Direction.WEST).receiveEnergy(PUT, false);
			helper.assertTrue(taken[0] > 0, "The inverter took nothing by hand");
		});
		helper.runAtTickTime(400, () -> {
			int left = energy(helper, INVERTER, Direction.WEST).getEnergyStored();
			int stored = energy(helper, BATTERY, Direction.DOWN).getEnergyStored();
			org.slf4j.LoggerFactory.getLogger(PowerGridCompatGameTests.class)
				.info("Power Grid: {} FE into the inverter, {} FE left in it, {} FE in the battery", taken[0], left, stored);
			var results = new java.util.LinkedHashMap<String, String>();
			results.put("powergrid.charges-battery", stored > 0 ? null : "its Device Connector put nothing into the battery");
			results.put("powergrid.no-gain", stored + left <= taken[0] ? null
				: "energy came out larger than it went in: " + taken[0] + " in, " + left + " left and " + stored + " in the battery");
			CompatChecks.settleAll(helper, results);
		});
	}

	/** An Alternator that feeds a bank also feeds the circuit that leads back to it: the bank takes nothing off the wire. */
	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aBankItsAlternatorFeedsTakesNothingBackFromTheCircuit(GameTestHelper helper) {
		if (absent(helper))
			return;
		alternator(helper);
		helper.setBlock(INVERTER, block(helper, "fe_inverter", Direction.WEST));
		helper.setBlock(CONNECTOR, block(helper, "device_connector", Direction.SOUTH));
		// One bank from beside the Alternator round to the block the connector faces
		for (int x = ALTERNATOR.getX(); x <= CONNECTOR.getX(); x++)
			helper.setBlock(new BlockPos(x, ALTERNATOR.getY(), ALTERNATOR.getZ() + 1), CEBlocks.BATTERY.getDefaultState());
		BlockPos faced = CONNECTOR.south();
		helper.runAtTickTime(5, () -> wire(helper));
		helper.runAtTickTime(300, () -> {
			int offered = energy(helper, faced, Direction.NORTH).receiveEnergy(100, true);
			CompatChecks.settle(helper, "powergrid.no-loop", offered == 0 ? null
				: "a bank fed by its Alternator took " + offered + " FE from the wire");
		});
	}
}
