package com.createengines.content.alternator;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.battery.BatteryBlock;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.engine.LoadedBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The batteries against an alternator's six faces, which it asks for every tick. Each is looked up once and kept while it
 * stands, and until then only the block is read: some mods patch the chunk and block entity lookups that
 * {@link com.createengines.engine.LoadedBlocks} makes, and each then makes garbage every time it is asked. Loads no chunk.
 */
final class TouchingBatteries {

	private final BatteryBlockEntity[] kept = new BatteryBlockEntity[6];

	/** The battery at {@code pos}, which is the neighbour on face {@code side}, or null if there is none loaded. */
	@Nullable
	BatteryBlockEntity at(Level level, BlockPos pos, int side) {
		if (!LoadedBlocks.isLoaded(level, pos) || !(level.getBlockState(pos)
			.getBlock() instanceof BatteryBlock)) {
			kept[side] = null;
			return null;
		}
		BatteryBlockEntity battery = kept[side];
		// An alternator moved with its structure keeps this list, so the place is checked as well
		if (battery == null || battery.isRemoved() || battery.getLevel() != level || !battery.getBlockPos()
			.equals(pos)) {
			battery = level.getBlockEntity(pos) instanceof BatteryBlockEntity found ? found : null;
			kept[side] = battery;
		}
		return battery;
	}
}
