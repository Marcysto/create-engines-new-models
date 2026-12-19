package com.createengines.gametest;

import java.util.Map;
import java.util.WeakHashMap;

import com.createengines.CreateEngines;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Something that takes Forge Energy, for the GameTests: nothing in the game or in Create does apart from our own batteries,
 * which an alternator charges another way. A barrel {@link #place placed} by a test takes energy; every other barrel offers
 * none. Ported by hand: Forge 1.20.1 attaches a capability to a block entity as it is made, where NeoForge registers one per
 * block entity type, so every barrel carries the provider and answers only once a test has marked it.
 */
@Mod.EventBusSubscriber(modid = CreateEngines.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TestEnergySinks {

	private static final String MARK = "create_engines:test_energy_sink";
	private static final ResourceLocation KEY = new ResourceLocation(CreateEngines.MOD_ID, "test_energy_sink");
	private static final Map<BlockEntity, EnergyStorage> SINKS = new WeakHashMap<>();

	private TestEnergySinks() {
	}

	@SubscribeEvent
	static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
		if (!(event.getObject() instanceof BarrelBlockEntity barrel))
			return;
		event.addCapability(KEY, new ICapabilityProvider() {
			// Made once, so asking allocates nothing: the alternator's allocation test measures the asking too
			private LazyOptional<EnergyStorage> sink = LazyOptional.empty();

			@Override
			public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
				if (capability != ForgeCapabilities.ENERGY || !barrel.getPersistentData()
					.getBoolean(MARK))
					return LazyOptional.empty();
				if (!sink.isPresent()) {
					EnergyStorage storage = SINKS.computeIfAbsent(barrel, b -> new EnergyStorage(Integer.MAX_VALUE));
					sink = LazyOptional.of(() -> storage);
				}
				return sink.cast();
			}
		});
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
