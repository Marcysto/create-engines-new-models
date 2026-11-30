package com.createengines.gametest;

import java.util.Map;
import java.util.WeakHashMap;

import com.createengines.CreateEngines;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * Something that takes Forge Energy, for the GameTests: nothing in the game or in Create does apart from our own batteries,
 * which an alternator charges another way. A barrel {@link #place placed} by a test takes energy; every other barrel offers
 * none. The package is left out of the jar, so nobody's barrels change.
 */
@EventBusSubscriber(modid = CreateEngines.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class TestEnergySinks {

	private static final String MARK = "create_engines:test_energy_sink";
	private static final Map<BlockEntity, EnergyStorage> SINKS = new WeakHashMap<>();

	private TestEnergySinks() {
	}

	@SubscribeEvent
	static void register(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, BlockEntityType.BARREL, (barrel, side) -> barrel.getPersistentData()
			.getBoolean(MARK) ? SINKS.computeIfAbsent(barrel, b -> new EnergyStorage(Integer.MAX_VALUE)) : null);
	}

	/** Places a sink at {@code pos} (relative to the test) and returns its storage, empty. */
	static EnergyStorage place(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.BARREL);
		BlockEntity barrel = helper.getBlockEntity(pos);
		barrel.getPersistentData()
			.putBoolean(MARK, true);
		return SINKS.computeIfAbsent(barrel, b -> new EnergyStorage(Integer.MAX_VALUE));
	}
}
