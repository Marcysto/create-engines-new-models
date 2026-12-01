package com.createengines.gametest;

import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.content.blueprint.BlueprintRecorder;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.governor.VariableGovernorBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEControlBlocks;
import com.simibubi.create.content.equipment.clipboard.ClipboardCloneable;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Variable Governor: an engine's speed follows the signal between its two dials, and both dials keep. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class VariableGovernorGameTests {

	private static final BlockPos AT = new BlockPos(3, 3, 2);
	/** Where the signal goes: beside the governor and clear of the camshaft, which would take it as a fuel rack. */
	private static final BlockPos SIGNAL = AT.north();

	private static VariableGovernorBlockEntity place(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, CEControlBlocks.VARIABLE_GOVERNOR.getDefaultState());
		return helper.getBlockEntity(at);
	}

	/** A target block gives whatever signal it is set to, as long as the block itself is not replaced. */
	private static void signal(GameTestHelper helper, BlockPos at, int power) {
		BlockState state = Blocks.TARGET.defaultBlockState();
		if (!helper.getBlockState(at)
			.is(Blocks.TARGET))
			helper.setBlock(at, state);
		helper.setBlock(at, state.setValue(BlockStateProperties.POWER, power));
	}

	private static float shaft(GameTestHelper helper) {
		CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
		return Math.abs(crank.getGeneratedSpeed());
	}

	/** The diesel test engine with an alternator charging a flat battery, which is its load. */
	private static void loadedEngine(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.ALTERNATOR, TestEngine.axisX(CEBlocks.ALTERNATOR.getDefaultState()));
		helper.setBlock(TestEngine.BATTERY, CEBlocks.BATTERY.getDefaultState());
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
	}

	private static void holds(GameTestHelper helper, long at, float wanted) {
		helper.runAtTickTime(at, () -> helper.assertTrue(Math.abs(shaft(helper) - wanted) <= 8,
			"At tick " + at + " the shaft should be near " + wanted + " RPM, it is at " + shaft(helper)));
	}

	@GameTest(template = "empty", timeoutTicks = 2700, batch = "variable-governor")
	public static void theSpeedFollowsTheSignalUnderLoad(GameTestHelper helper) {
		loadedEngine(helper);
		VariableGovernorBlockEntity governor = place(helper, AT);
		governor.low.setValue(60);
		governor.target.setValue(120);
		holds(helper, 700, 60);
		helper.runAtTickTime(700, () -> signal(helper, SIGNAL, 15));
		holds(helper, 1200, 120);
		helper.runAtTickTime(1200, () -> signal(helper, SIGNAL, 5));
		holds(helper, 1800, 80);
		helper.runAtTickTime(1800, () -> signal(helper, SIGNAL, 15));
		// All the way down in one step: the rack shuts while the engine coasts, and must open again before it dies
		helper.runAtTickTime(2200, () -> signal(helper, SIGNAL, 0));
		holds(helper, 2650, 60);
		helper.runAtTickTime(2660, helper::succeed);
	}

	@GameTest(template = "empty", timeoutTicks = 1700, batch = "variable-governor")
	public static void theLowestSpeedAskedGovernsBesideAGovernor(GameTestHelper helper) {
		loadedEngine(helper);
		VariableGovernorBlockEntity variable = place(helper, AT);
		variable.low.setValue(60);
		variable.target.setValue(140);
		// A plain Governor on the other side of the crank, set between the two
		BlockPos plain = new BlockPos(3, 2, 1);
		helper.setBlock(plain, CEBlocks.GOVERNOR.getDefaultState());
		GovernorBlockEntity governor = helper.getBlockEntity(plain);
		governor.target.setValue(90);
		holds(helper, 700, 60);
		helper.runAtTickTime(700, () -> signal(helper, SIGNAL, 15));
		holds(helper, 1500, 90);
		helper.runAtTickTime(1520, helper::succeed);
	}

	@GameTest(template = "empty")
	public static void theSignalPicksASpeedBetweenTheTwoDials(GameTestHelper helper) {
		VariableGovernorBlockEntity governor = place(helper, AT);
		governor.low.setValue(60);
		governor.target.setValue(180);
		helper.assertTrue(governor.governedSpeed() == 60, "No signal holds the low idle: " + governor.governedSpeed());
		signal(helper, SIGNAL, 10);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(Math.abs(governor.governedSpeed() - 140) < 1e-9, "Signal 10 asks for 140: " + governor.governedSpeed());
			governor.low.setValue(220);
			helper.assertTrue(governor.governedSpeed() == 180, "A low idle above the high one counts as it: " + governor.governedSpeed());
			helper.assertTrue(governor.low.getValue() == 220, "The setting itself is not rewritten: " + governor.low.getValue());
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void eachValuePanelSetsItsOwnDial(GameTestHelper helper) {
		VariableGovernorBlockEntity governor = place(helper, AT);
		helper.assertTrue(governor.lowIdle() == VariableGovernorBlockEntity.DEFAULT_LOW
			&& governor.target() == VariableGovernorBlockEntity.DEFAULT_HIGH,
			"The range as placed: " + governor.lowIdle() + " to " + governor.target());
		var player = helper.makeMockPlayer(GameType.CREATIVE);
		for (var behaviour : governor.getAllBehaviours())
			if (behaviour instanceof ValueSettingsBehaviour dial && dial.acceptsValueSettings())
				dial.setValueSettings(player, new ValueSettings(0, 100 + dial.netId() * 7), false);
		helper.assertTrue(governor.target.getValue() == 100 && governor.low.getValue() == 107,
			"The two panels should have ids of their own: " + governor.target.getValue() + " and " + governor.low.getValue());
		governor.low.setValueSettings(player, new ValueSettings(1, 100), false);
		helper.assertTrue(governor.low.getValue() == 500 && governor.target.getValue() == 100,
			"The low idle has the Governor's coarse row too: " + governor.low.getValue());
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void bothDialsComeBackAfterAReload(GameTestHelper helper) {
		VariableGovernorBlockEntity governor = place(helper, AT);
		governor.low.setValue(47);
		governor.target.setValue(193);
		HolderLookup.Provider registries = helper.getLevel()
			.registryAccess();
		CompoundTag saved = governor.saveWithFullMetadata(registries);
		VariableGovernorBlockEntity again = place(helper, AT.east(3));
		again.loadWithComponents(saved, registries);
		helper.assertTrue(again.low.getValue() == 47 && again.target.getValue() == 193,
			"Saved 47 and 193, read back " + again.low.getValue() + " and " + again.target.getValue());
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aClipboardCarriesBothDials(GameTestHelper helper) {
		VariableGovernorBlockEntity from = place(helper, AT);
		VariableGovernorBlockEntity to = place(helper, AT.east(3));
		from.low.setValue(52);
		from.target.setValue(177);
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		HolderLookup.Provider registries = helper.getLevel()
			.registryAccess();
		CompoundTag board = new CompoundTag();
		for (var behaviour : from.getAllBehaviours())
			if (behaviour instanceof ClipboardCloneable copy) {
				CompoundTag entry = new CompoundTag();
				if (copy.writeToClipboard(registries, entry, Direction.NORTH))
					board.put(copy.getClipboardKey(), entry);
			}
		for (var behaviour : to.getAllBehaviours())
			if (behaviour instanceof ClipboardCloneable paste && board.contains(paste.getClipboardKey()))
				paste.readFromClipboard(registries, board.getCompound(paste.getClipboardKey()), player, Direction.NORTH, false);
		helper.assertTrue(to.low.getValue() == 52 && to.target.getValue() == 177,
			"Copied 52 and 177, pasted " + to.low.getValue() + " and " + to.target.getValue());
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aBlueprintRecordsBothDials(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		VariableGovernorBlockEntity governor = place(helper, AT);
		governor.low.setValue(55);
		governor.target.setValue(155);
		BlueprintRecorder.Result result = BlueprintRecorder.record(helper.getLevel(), helper.absolutePos(TestEngine.HEAD), "g", "t");
		helper.assertTrue(result.ok(), "recording failed: " + result.failure());
		Map<String, Integer> dials = result.blueprint()
			.parts()
			.stream()
			.filter(part -> part.block()
				.equals(CreateEngines.MOD_ID + ":variable_governor"))
			.map(Blueprint.Part::dials)
			.findFirst()
			.orElse(Map.of());
		helper.assertTrue(Integer.valueOf(155)
			.equals(dials.get("target"))
			&& Integer.valueOf(55)
				.equals(dials.get("idle_target")),
			"The blueprint should hold both speeds: " + dials);
		helper.succeed();
	}
}
