package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Create: Electro Energetics, whose circuits meet Forge Energy at one block, the Converter, on the face behind it: a source
 * converter pulls energy from the block there into its circuit, a sink converter pushes it from the circuit into that block.
 * Converters take from an Alternator and a Battery and charge a Battery over two of the mod's wires, and the energy is
 * measured at both banks. {@code runGameTestServerElectroEnergetics} loads the mod and sets
 * {@code create_engines.requireElectroEnergetics}, so a run that names it cannot pass without it; without the mod each test
 * passes at once. Its wires are reached by name, as Electro Energetics is never compiled against.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ElectroEnergeticsCompatGameTests {

	private static final String MOD = "electroenergetics";
	private static final String ROOT = "com.george_vi.electroenergetics.";

	private static final BlockPos MOTOR = new BlockPos(1, 1, 2);
	private static final BlockPos ALTERNATOR = new BlockPos(2, 1, 2);
	private static final BlockPos FIRST_BANK = new BlockPos(2, 1, 2);
	private static final BlockPos SOURCE = new BlockPos(3, 1, 2);
	private static final BlockPos SINK = new BlockPos(5, 1, 2);
	private static final BlockPos SECOND_BANK = new BlockPos(6, 1, 2);

	private static boolean absent(GameTestHelper helper) {
		if (ModList.get()
			.isLoaded(MOD))
			return false;
		helper.assertTrue(!Boolean.getBoolean("create_engines.requireElectroEnergetics"),
			"This run is Electro Energetics' and it is not loaded");
		helper.succeed();
		return true;
	}

	/** A converter whose back, the one face it meets Forge Energy on, is toward {@code back}. */
	@SuppressWarnings("unchecked")
	private static void converter(GameTestHelper helper, BlockPos at, Direction back, boolean source) {
		var block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(MOD, "converter"))
			.orElse(null);
		helper.assertTrue(block != null, "Electro Energetics has no converter");
		BlockState state = block.defaultBlockState();
		for (Property<?> property : state.getProperties()) {
			if (property.getName()
				.equals("facing"))
				state = state.setValue((Property<Direction>) property, back.getOpposite());
			if (property.getName()
				.equals("source"))
				state = state.setValue((BooleanProperty) property, source);
		}
		helper.setBlock(at, state);
	}

	private static void alternator(GameTestHelper helper) {
		helper.setBlock(MOTOR, com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		CreativeMotorBlockEntity drive = helper.getBlockEntity(MOTOR);
		drive.generatedSpeed.setValue(64);
		helper.setBlock(ALTERNATOR, CEBlocks.ALTERNATOR.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
	}

	private static BatteryBlockEntity battery(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, CEBlocks.BATTERY.getDefaultState());
		return helper.getBlockEntity(at);
	}

	private static IEnergyStorage energy(GameTestHelper helper, BlockPos pos, Direction side) {
		IEnergyStorage energy = helper.getLevel()
			.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(pos), side);
		helper.assertTrue(energy != null, "No Forge Energy at " + pos + " from " + side);
		return energy;
	}

	/** The energy a converter has taken in and not yet sent round its circuit, in the mod's own units. */
	private static double buffered(GameTestHelper helper, BlockPos pos) {
		try {
			Object converter = helper.getBlockEntity(pos);
			var device = converter.getClass()
				.getDeclaredField("converterDevice");
			device.setAccessible(true);
			Object value = device.get(converter);
			helper.assertTrue(value != null, "The converter at " + pos + " registered no circuit device");
			return value.getClass()
				.getField("storedEnergy")
				.getDouble(value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Electro Energetics' converter is not made the way this test reads it", e);
		}
	}

	/** Runs a copper wire from each of the source converter's two terminals to the matching one of the sink. */
	private static void wire(GameTestHelper helper, BlockPos from, BlockPos to) {
		ServerLevel level = helper.getLevel();
		try {
			Class<?> data = Class.forName(ROOT + "simulation.infrastructure.InfrastructureSavedData");
			Class<?> node = Class.forName(ROOT + "foundation.nodes.InWorldNode");
			Class<?> type = Class.forName(ROOT + "simulation.WireType");
			Object holder = Class.forName(ROOT + "CEEWireTypes")
				.getField("COPPER")
				.get(null);
			Object copper = ((java.util.function.Supplier<?>) holder).get();
			Object infrastructure = data.getMethod("load", ServerLevel.class)
				.invoke(null, level);
			var at = node.getConstructor(int.class, BlockPos.class);
			var connect = data.getMethod("connect", node, node, type);
			for (int terminal = 0; terminal < 2; terminal++)
				connect.invoke(infrastructure, at.newInstance(terminal, helper.absolutePos(from)),
					at.newInstance(terminal, helper.absolutePos(to)), copper);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Electro Energetics' wires are not made the way this test makes them", e);
		}
	}

	private static void log(String format, Object... args) {
		org.slf4j.LoggerFactory.getLogger(ElectroEnergeticsCompatGameTests.class)
			.info("Electro Energetics: " + format, args);
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aSourceConverterTakesFromAnAlternator(GameTestHelper helper) {
		if (absent(helper))
			return;
		alternator(helper);
		converter(helper, SOURCE, Direction.WEST, true);
		helper.runAtTickTime(200, () -> {
			double held = buffered(helper, SOURCE);
			log("a source converter holds {} after 200 ticks beside an Alternator at 64 RPM", held);
			CompatChecks.settle(helper, "electroenergetics.alternator",
				held > 0 ? null : "its converter took nothing from a running Alternator");
		});
	}

	@GameTest(template = "empty", timeoutTicks = 700)
	public static void aBatteryIsDrawnAndAnotherChargedWithNoGain(GameTestHelper helper) {
		if (absent(helper))
			return;
		BatteryBlockEntity first = battery(helper, FIRST_BANK);
		first.charge(first.capacity());
		battery(helper, SECOND_BANK);
		converter(helper, SOURCE, Direction.WEST, true);
		converter(helper, SINK, Direction.EAST, false);
		int[] before = new int[1];
		helper.runAtTickTime(2, () -> {
			before[0] = energy(helper, FIRST_BANK, Direction.UP).getEnergyStored();
			helper.assertTrue(before[0] > 0, "The first bank was not charged");
		});
		helper.runAtTickTime(10, () -> wire(helper, SOURCE, SINK));
		helper.runAtTickTime(600, () -> {
			int left = energy(helper, FIRST_BANK, Direction.UP).getEnergyStored();
			int gained = energy(helper, SECOND_BANK, Direction.UP).getEnergyStored();
			int taken = before[0] - left;
			log("{} FE taken from the first bank, {} FE gained by the second", taken, gained);
			var results = new java.util.LinkedHashMap<String, String>();
			results.put("electroenergetics.battery-feeds", taken > 0 ? null : "its source converter took nothing from a charged battery");
			results.put("electroenergetics.charges-battery", gained > 0 ? null : "its sink converter put nothing into the battery");
			results.put("electroenergetics.no-gain", gained <= taken ? null
				: "energy came out larger than it went in: " + taken + " FE taken and " + gained + " gained");
			CompatChecks.settleAll(helper, results);
		});
	}

	/** An Alternator that feeds a bank also feeds the circuit that leads back to it: the bank takes nothing off the wire. */
	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aBankItsAlternatorFeedsTakesNothingBackFromTheCircuit(GameTestHelper helper) {
		if (absent(helper))
			return;
		alternator(helper);
		// One bank from beside the Alternator round to the block behind the sink converter
		for (int x = ALTERNATOR.getX(); x <= SINK.getX(); x++)
			battery(helper, new BlockPos(x, ALTERNATOR.getY(), ALTERNATOR.getZ() + 1));
		converter(helper, SOURCE, Direction.WEST, true);
		converter(helper, SINK, Direction.SOUTH, false);
		BlockPos faced = SINK.south();
		helper.runAtTickTime(10, () -> wire(helper, SOURCE, SINK));
		helper.runAtTickTime(300, () -> {
			int offered = energy(helper, faced, Direction.NORTH).receiveEnergy(100, true);
			CompatChecks.settle(helper, "electroenergetics.no-loop",
				offered == 0 ? null : "a bank fed by its Alternator took " + offered + " FE from the wire");
		});
	}
}
