package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A Create Aeronautics propeller blowing at a radiator cools it as a fan does. Runs only with Sable and Aeronautics in the run
 * ({@code runGameTestServerSable}); without them each test passes at once. The direction of the wash is held without naming
 * which way a propeller's rotation sends it: flipping the propeller's reversed state must move the wash to the other side.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SablePropWashGameTests {

	private static final String BATCH = "propwash";
	/** The radiator, then the propeller facing it, a shaft and the motor, along the z axis. */
	private static final BlockPos RADIATOR = new BlockPos(3, 1, 1);
	private static final BlockPos PROPELLER = RADIATOR.south();

	private static Block block(String id) {
		return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
	}

	/** Places the rig and returns the radiator, or null when Aeronautics is not in the run. */
	private static RadiatorBlockEntity rig(GameTestHelper helper, boolean reversed) {
		Block propeller = block("aeronautics:andesite_propeller");
		Block motor = block("create:creative_motor");
		Block shaft = block("create:shaft");
		if (!SableCompat.installed() || propeller == net.minecraft.world.level.block.Blocks.AIR)
			return null;
		helper.setBlock(RADIATOR, CEBlocks.RADIATOR.getDefaultState());
		BlockState prop = propeller.defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.NORTH);
		for (var property : prop.getProperties())
			if (property instanceof BooleanProperty flag && property.getName()
				.equals("reversed"))
				prop = prop.setValue(flag, reversed);
		helper.setBlock(PROPELLER, prop);
		helper.setBlock(PROPELLER.south(), shaft.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
		helper.setBlock(PROPELLER.south(2), motor.defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.NORTH));
		return helper.getBlockEntity(RADIATOR);
	}

	private static String speed(GameTestHelper helper) {
		if (helper.getBlockEntity(PROPELLER) instanceof dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller p)
			return "thrust " + p.getThrust() + " airflow " + p.getAirflow() + " active " + p.isActive() + " facing " + p.getBlockDirection();
		return "none";
	}

	/** The air the radiator has read after the propeller has had time to spin up and the radiator to look. */
	private static final int LOOKED = 200;

	@GameTest(template = "empty", timeoutTicks = LOOKED * 2 + 40, batch = BATCH)
	public static void aPropellerBlowingAtARadiatorCoolsItAndFlippingItMovesTheWash(GameTestHelper helper) {
		RadiatorBlockEntity radiator = rig(helper, false);
		if (radiator == null) {
			helper.succeed();
			return;
		}
		helper.runAtTickTime(LOOKED, () -> {
			boolean first = radiator.airflow() > 1;
			String firstState = speed(helper) + " airflow " + radiator.airflow();
			rig(helper, true);
			helper.runAtTickTime(LOOKED * 2L, () -> {
				RadiatorBlockEntity again = helper.getBlockEntity(RADIATOR);
				boolean second = again.airflow() > 1;
				helper.assertTrue(first != second, "the wash is on exactly one side of a propeller, got " + first + " then "
					+ second + " when reversed; first " + firstState + ", then " + speed(helper)
					+ " motor " + ((com.simibubi.create.content.kinetics.base.KineticBlockEntity) helper.getBlockEntity(PROPELLER.south(2))).getSpeed());
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty", timeoutTicks = LOOKED + 20, batch = BATCH)
	public static void withPropWashOffAPropellerDoesNothingToARadiator(GameTestHelper helper) {
		Tuning.propWash = false;
		RadiatorBlockEntity radiator = rig(helper, false);
		RadiatorBlockEntity reversed = radiator == null ? null : rig(helper, true);
		if (radiator == null) {
			Tuning.propWash = true;
			helper.succeed();
			return;
		}
		helper.runAtTickTime(LOOKED, () -> {
			Tuning.propWash = true;
			helper.assertTrue(reversed.airflow() == 1, "still air with the setting off: " + reversed.airflow());
			helper.succeed();
		});
	}
}
