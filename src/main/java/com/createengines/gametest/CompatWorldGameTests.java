package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.compat.pollution.PollutionCompat;
import com.createengines.compat.pollution.PollutionProbe;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Energy, air and moving structures: the compatibility checks {@code createaddition.*} (its energy), {@code tfmg.power},
 * {@code adpother.intake} and {@code aeronautics.*}. Each passes at once in a run without its mod.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatWorldGameTests {

	private static final BlockPos MOTOR = new BlockPos(2, 2, 2);
	private static final BlockPos GENERATOR = MOTOR.east();

	/** Another mod's alternator, turned by a motor, with a battery on every face its shaft is not on. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void compatCheckAdditionsChargesOurBattery(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "createaddition"))
			return;
		Block theirs = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("createaddition:alternator"))
			.orElse(null);
		helper.assertTrue(theirs != null, "Crafts & Additions has an alternator");
		helper.setBlock(MOTOR, com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(com.simibubi.create.content.kinetics.motor.CreativeMotorBlock.FACING, Direction.EAST));
		((com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity) helper.getBlockEntity(MOTOR)).generatedSpeed
			.setValue(128);
		helper.setBlock(GENERATOR, theirs.defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.WEST));
		BlockPos[] batteries = {GENERATOR.above(), GENERATOR.east(), GENERATOR.north(), GENERATOR.south()};
		for (BlockPos at : batteries)
			helper.setBlock(at, CEBlocks.BATTERY.getDefaultState());
		helper.runAtTickTime(250, () -> {
			int held = 0;
			boolean gives = false;
			for (BlockPos at : batteries) {
				IEnergyStorage energy = helper.getLevel()
					.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(at), Direction.DOWN);
				helper.assertTrue(energy != null, "a battery offers energy");
				held += energy.getEnergyStored();
				gives |= energy.extractEnergy(100, true) > 0;
			}
			var results = new java.util.LinkedHashMap<String, String>();
			results.put("createaddition.charges-battery", held > 0 ? null : "its alternator puts nothing into our battery");
			results.put("createaddition.battery-supplies", gives ? null : "its wires could draw nothing from our battery");
			CompatChecks.settleAll(helper, results);
		});
	}

	/** Whether any of TFMG's electric blocks would take the Forge Energy an Alternator makes. */
	@GameTest(template = "empty")
	public static void compatCheckTfmgTakesOurPower(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "tfmg"))
			return;
		Block accumulator = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("tfmg:accumulator"))
			.orElse(null);
		helper.assertTrue(accumulator != null, "TFMG has an accumulator");
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at, accumulator.defaultBlockState());
		helper.runAfterDelay(10, () -> {
			boolean takes = false;
			for (Direction side : Direction.values()) {
				IEnergyStorage energy = helper.getLevel()
					.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(at), side);
				takes |= energy != null && energy.canReceive() && energy.receiveEnergy(100, true) > 0;
			}
			CompatChecks.settle(helper, "tfmg.power", takes ? null
				: "TFMG's accumulator takes no Forge Energy, so an Alternator cannot feed TFMG's machines");
		});
	}

	/** The gas the mod really holds round an intake is what this mod reads there. */
	@GameTest(template = "empty", timeoutTicks = 100)
	public static void compatCheckPollutionIntake(GameTestHelper helper) {
		if (CompatChecks.absent(helper, PollutionCompat.MOD_ID))
			return;
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at, CEBlocks.AIR_INTAKE.getDefaultState());
		PollutionProbe.pumpCarbon(helper.getLevel(), helper.absolutePos(at.north()), 50);
		helper.runAfterDelay(2, () -> CompatChecks.settle(helper, "adpother.intake",
			PollutionCompat.gasAtMouth(helper.getLevel(), helper.absolutePos(at)) > 0 ? null
				: "an intake does not read the gas beside it"));
	}

	/** An engine taken onto a moving structure keeps its parts and fuel, drops nothing, and starts there. */
	@GameTest(template = "empty_large", timeoutTicks = 900)
	public static void compatCheckStructureEngine(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, "sable", "aeronautics"))
			CompatStructure.judge(helper);
	}
}
