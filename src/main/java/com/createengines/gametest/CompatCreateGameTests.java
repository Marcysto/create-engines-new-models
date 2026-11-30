package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllTags;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.equipment.clipboard.ClipboardCloneable;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.utility.BlockHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What a player expects of Create's own machines beside an engine: the compatibility checks {@code create.*} of
 * src/smoke/compat-checks.txt. See {@link CompatChecks} for how a check that is a known gap passes and still counts.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatCreateGameTests {

	private static final BlockPos AT = new BlockPos(2, 2, 2);

	@GameTest(template = "empty")
	public static void compatCheckCreatePipes(GameTestHelper helper) {
		BlockPos head = AT;
		BlockPos sump = AT.east(2);
		helper.setBlock(head, CEBlocks.CYLINDER_HEAD.getDefaultState());
		helper.setBlock(sump, CEBlocks.SUMP.getDefaultState());
		CompatChecks.check(helper, "create.pipes", () -> {
			List<String> closed = new ArrayList<>();
			for (BlockPos at : List.of(head, sump))
				for (Direction side : Direction.values())
					if (helper.getLevel()
						.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at), side) == null)
						closed.add(helper.getBlockState(at)
							.getBlock()
							.getDescriptionId() + " " + side);
			return closed.isEmpty() ? null : "no fluid connection on " + closed;
		});
	}

	@GameTest(template = "empty")
	public static void compatCheckCreateDisplayLink(GameTestHelper helper) {
		List<Block> read = List.of(CEBlocks.CRANKSHAFT.get(), CEBlocks.SUMP.get(), CEBlocks.BATTERY.get(),
			CEBlocks.TRANSMISSION.get());
		for (int i = 0; i < read.size(); i++)
			helper.setBlock(AT.east(i), read.get(i)
				.defaultBlockState());
		CompatChecks.check(helper, "create.display-link", () -> {
			List<String> silent = new ArrayList<>();
			for (int i = 0; i < read.size(); i++)
				if (DisplaySource.getAll(helper.getLevel(), helper.absolutePos(AT.east(i)))
					.isEmpty())
					silent.add(BuiltInRegistries.BLOCK.getKey(read.get(i))
						.getPath());
			return silent.isEmpty() ? null : "a Display Link has nothing to read on " + silent;
		});
	}

	@GameTest(template = "empty")
	public static void compatCheckCreateGoggles(GameTestHelper helper) {
		List<Block> read = List.of(CEBlocks.CRANKSHAFT.get(), CEBlocks.CYLINDER.get(), CEBlocks.CYLINDER_HEAD.get(),
			CEBlocks.SUMP.get(), CEBlocks.BATTERY.get(), CEBlocks.TRANSMISSION.get(), CEBlocks.RADIATOR.get());
		for (int i = 0; i < read.size(); i++)
			helper.setBlock(new BlockPos(1 + i, 2, 2), read.get(i)
				.defaultBlockState());
		CompatChecks.check(helper, "create.goggles", () -> {
			List<String> silent = new ArrayList<>();
			for (int i = 0; i < read.size(); i++)
				if (!(helper.getLevel()
					.getBlockEntity(helper.absolutePos(new BlockPos(1 + i, 2, 2))) instanceof IHaveGoggleInformation))
					silent.add(BuiltInRegistries.BLOCK.getKey(read.get(i))
						.getPath());
			return silent.isEmpty() ? null : "goggles show nothing on " + silent;
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void compatCheckCreateThresholdSump(GameTestHelper helper) {
		helper.setBlock(AT, CEBlocks.SUMP.getDefaultState());
		com.createengines.content.sump.SumpBlockEntity sump = helper.getBlockEntity(AT);
		sump.tank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 500), FluidAction.EXECUTE);
		threshold(helper, "create.threshold-sump");
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void compatCheckCreateThresholdBattery(GameTestHelper helper) {
		helper.setBlock(AT, CEBlocks.BATTERY.getDefaultState());
		com.createengines.content.battery.BatteryBlockEntity battery = helper.getBlockEntity(AT);
		battery.charge(100);
		threshold(helper, "create.threshold-battery");
	}

	@GameTest(template = "empty")
	public static void aThresholdSwitchReadsTheWholeBankInPercent(GameTestHelper helper) {
		helper.setBlock(AT, CEBlocks.BATTERY.getDefaultState());
		helper.setBlock(AT.above(), CEBlocks.BATTERY.getDefaultState());
		com.createengines.content.battery.BatteryBlockEntity battery = helper.getBlockEntity(AT);
		helper.assertTrue(battery.getCurrentValue() == 0, "a flat bank reads " + battery.getCurrentValue());
		battery.charge(battery.capacity() / 2);
		helper.assertTrue(battery.getCurrentValue() == 25, "one half full of two reads " + battery.getCurrentValue());
		helper.assertTrue(battery.getMinValue() == 0 && battery.getMaxValue() == 100, "the range is 0 to 100");
		helper.assertTrue(battery.format(25)
			.getString()
			.equals("25%"), "the switch shows percent");
		helper.succeed();
	}

	/** Sets a Threshold Switch against the block at {@link #AT} and asks whether it reads how full it is. */
	private static void threshold(GameTestHelper helper, String id) {
		BlockPos at = AT.east();
		BlockState facing = AllBlocks.THRESHOLD_SWITCH.get()
			.getStateDefinition()
			.getPossibleStates()
			.stream()
			.filter(state -> ThresholdSwitchBlock.getTargetDirection(state) == Direction.WEST)
			.findFirst()
			.orElseThrow();
		helper.setBlock(at, facing);
		helper.runAtTickTime(20, () -> {
			ThresholdSwitchBlockEntity gauge = helper.getBlockEntity(at);
			gauge.updateCurrentLevel();
			CompatChecks.settle(helper, id, gauge.currentMaxLevel > 0 && gauge.currentLevel > 0 ? null
				: "the Threshold Switch reads " + gauge.currentLevel + " of " + gauge.currentMaxLevel);
		});
	}

	@GameTest(template = "empty", timeoutTicks = 600)
	public static void compatCheckCreateDeployer(GameTestHelper helper) {
		BlockPos cylinder = new BlockPos(4, 1, 3);
		BlockPos at = cylinder.above(2);
		helper.setBlock(cylinder, CEBlocks.CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP));
		helper.setBlock(at, AllBlocks.DEPLOYER.getDefaultState()
			.setValue(DeployerBlock.FACING, Direction.DOWN));
		helper.runAfterDelay(5, () -> {
			DeployerBlockEntity deployer = helper.getBlockEntity(at);
			var hand = helper.getLevel()
				.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(at), null);
			helper.assertTrue(hand != null && hand.insertItem(0, CEItems.PISTON.asStack(), false)
				.isEmpty(), "the Deployer takes the piston");
			deployer.setSpeed(32);
		});
		helper.runAtTickTime(500, () -> CompatChecks.settle(helper, "create.deployer",
			helper.getBlockState(cylinder)
				.getValue(CylinderBlock.HAS_PISTON) ? null : "a powered Deployer holding a piston did not fit it"));
	}

	@GameTest(template = "empty")
	public static void compatCheckCreateSchematicParts(GameTestHelper helper) {
		helper.setBlock(AT, CEBlocks.CYLINDER.getDefaultState()
			.setValue(CylinderBlock.HAS_PISTON, true)
			.setValue(CylinderBlock.HAS_ROD, true));
		CompatChecks.check(helper, "create.schematic-parts", () -> {
			List<ItemStack> asked = ItemRequirement.of(helper.getBlockState(AT), helper.getBlockEntity(AT))
				.getRequiredItems()
				.stream()
				.map(requirement -> requirement.stack)
				.toList();
			boolean parts = asked.stream()
				.anyMatch(CEItems.PISTON::isIn) && asked.stream()
					.anyMatch(CEItems.CONNECTING_ROD::isIn);
			return parts ? null : "a Schematicannon asks only for " + asked;
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void compatCheckCreateSchematicSettings(GameTestHelper helper) {
		BlockPos from = AT;
		BlockPos to = AT.east(3);
		helper.setBlock(from, TestEngine.axisX(CEBlocks.CAM_LOBE.getDefaultState()));
		CamshaftBlockEntity cam = helper.getBlockEntity(from);
		cam.lobeAngle.setValue(7);
		helper.runAtTickTime(5, () -> {
			BlockState state = helper.getBlockState(from);
			CompoundTag data = BlockHelper.prepareBlockEntityData(helper.getLevel(), state, helper.getBlockEntity(from));
			BlockHelper.placeSchematicBlock(helper.getLevel(), state, helper.absolutePos(to), new ItemStack(state.getBlock()), data);
		});
		helper.runAtTickTime(20, () -> {
			CamshaftBlockEntity built = helper.getBlockEntity(to);
			CompatChecks.settle(helper, "create.schematic-settings", built.lobeAngle.getValue() == 7 ? null
				: "a Schematicannon's copy of a cam lobe set to step 7 is at step " + built.lobeAngle.getValue());
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void compatCheckCreateClipboard(GameTestHelper helper) {
		BlockPos from = AT;
		BlockPos to = AT.east(3);
		for (BlockPos at : List.of(from, to))
			helper.setBlock(at, TestEngine.axisX(CEBlocks.CAM_LOBE.getDefaultState()));
		CamshaftBlockEntity cam = helper.getBlockEntity(from);
		cam.lobeAngle.setValue(7);
		helper.runAtTickTime(10, () -> CompatChecks.settle(helper, "create.clipboard",
			copied(helper, from, to) ? null : "a clipboard does not carry a cam lobe's angle to another"));
	}

	private static boolean copied(GameTestHelper helper, BlockPos from, BlockPos to) {
		SmartBlockEntity source = helper.getBlockEntity(from);
		CamshaftBlockEntity target = helper.getBlockEntity(to);
		var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		var registries = helper.getLevel()
			.registryAccess();
		for (var behaviour : source.getAllBehaviours()) {
			if (!(behaviour instanceof ClipboardCloneable copy))
				continue;
			for (var other : target.getAllBehaviours()) {
				if (!(other instanceof ClipboardCloneable paste) || !paste.getClipboardKey()
					.equals(copy.getClipboardKey()))
					continue;
				for (Direction side : Direction.values()) {
					CompoundTag board = new CompoundTag();
					if (copy.writeToClipboard(registries, board, side))
						paste.readFromClipboard(registries, board, player, side, false);
					if (target.lobeAngle.getValue() == 7)
						return true;
				}
			}
		}
		return false;
	}

	@GameTest(template = "empty")
	public static void compatCheckCreateWrench(GameTestHelper helper) {
		CompatChecks.check(helper, "create.wrench", () -> {
			List<String> stuck = new ArrayList<>();
			for (Block block : BuiltInRegistries.BLOCK) {
				var id = BuiltInRegistries.BLOCK.getKey(block);
				if (!id.getNamespace()
					.equals(CreateEngines.MOD_ID) || block instanceof LiquidBlock)
					continue;
				if (!(block instanceof IWrenchable) && !block.defaultBlockState()
					.is(AllTags.AllBlockTags.WRENCH_PICKUP.tag))
					stuck.add(id.getPath());
			}
			return stuck.isEmpty() ? null : "the Wrench cannot pick up " + stuck;
		});
	}

	/** An engine taken up by a bearing and set down again: nothing drops, and it keeps its parts and its fuel. */
	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void compatCheckCreateContraptionIntact(GameTestHelper helper) {
		BlockPos corner = new BlockPos(10, 3, 10);
		BlockPos origin = helper.absolutePos(corner);
		TestEngine.build(helper.getLevel(), origin, true);
		// Not running while it is taken up: the starter's power is left out, so any change to the tank is the move's doing
		helper.getLevel()
			.removeBlock(origin.offset(TestEngine.STARTER_POWER), false);
		AABB box = AABB.encapsulatingFullBlocks(origin, origin.offset(6, 4, 3));
		helper.getLevel()
			.addFreshEntity(new SuperGlueEntity(helper.getLevel(), box));
		helper.runAtTickTime(20, () -> {
			// The bearing would sit west of the primary crankshaft, facing it
			BearingContraption moved = new BearingContraption(false, Direction.EAST);
			try {
				helper.assertTrue(moved.assemble(helper.getLevel(), origin.offset(TestEngine.PRIMARY)
					.west()), "the engine assembles into a contraption");
			} catch (AssemblyException e) {
				helper.fail("the engine does not assemble: " + e.component.getString());
			}
			moved.removeBlocksFromWorld(helper.getLevel(), BlockPos.ZERO);
			// A contraption's entity does this when it is made; without one it has to be asked for
			moved.getStorage()
				.initialize();
			helper.assertTrue(helper.getLevel()
				.getBlockState(origin.offset(TestEngine.CYLINDER))
				.isAir(), "the cylinder was taken up");
			moved.addBlocksToWorld(helper.getLevel(), new StructureTransform(moved.anchor, Direction.Axis.X, Rotation.NONE, Mirror.NONE));
		});
		helper.runAtTickTime(40, () -> {
			List<String> wrong = new ArrayList<>();
			List<ItemEntity> dropped = helper.getLevel()
				.getEntitiesOfClass(ItemEntity.class, box.inflate(4));
			if (!dropped.isEmpty())
				wrong.add("it dropped " + dropped.stream()
					.map(item -> item.getItem()
						.toString())
					.toList());
			BlockState cylinder = helper.getLevel()
				.getBlockState(origin.offset(TestEngine.CYLINDER));
			if (!cylinder.is(CEBlocks.CYLINDER.get()) || !cylinder.getValue(CylinderBlock.HAS_PISTON))
				wrong.add("the cylinder came back as " + cylinder);
			if (!(helper.getLevel()
				.getBlockEntity(origin.offset(TestEngine.HEAD)) instanceof CylinderHeadBlockEntity head) || head.tank()
					.getFluidAmount() != 250)
				wrong.add("the head lost its fuel");
			CompatChecks.settle(helper, "create.contraption-intact", wrong.isEmpty() ? null : String.join("; ", wrong));
		});
	}
}
