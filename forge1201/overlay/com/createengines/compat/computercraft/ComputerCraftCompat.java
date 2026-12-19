package com.createengines.compat.computercraft;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;

import dan200.computercraft.api.ForgeComputerCraftAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Port only (replaces the main build's, which registers a NeoForge capability): CC: Tweaked 1.20.1 asks registered providers
 * for the peripheral at a position. Offers the same four blocks an {@link EnginePeripheral}. Loaded only when ComputerCraft is,
 * from {@code CreateEngines}; nothing else in the mod names a ComputerCraft class.
 */
public final class ComputerCraftCompat {

	private ComputerCraftCompat() {
	}

	public static void register() {
		ForgeComputerCraftAPI.registerPeripheralProvider(ComputerCraftCompat::peripheral);
	}

	private static LazyOptional<dan200.computercraft.api.peripheral.IPeripheral> peripheral(Level level, BlockPos pos,
		Direction side) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be instanceof CrankshaftBlockEntity || be instanceof CylinderBlockEntity || be instanceof CylinderHeadBlockEntity
			|| be instanceof RotorHousingBlockEntity)
			return LazyOptional.of(() -> new EnginePeripheral(be));
		return LazyOptional.empty();
	}
}
