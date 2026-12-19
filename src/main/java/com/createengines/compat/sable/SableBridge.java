package com.createengines.compat.sable;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;

import dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** The only class that names Sable's types; {@link SableCompat} reaches it only once the mod is known to be there. */
final class SableBridge {

	private SableBridge() {
	}

	static Vec3 project(Level level, Vec3 position) {
		return SableCompanion.INSTANCE.projectOutOfSubLevel(level, position);
	}

	/** Whether {@code pos} lies in the plot grid, where moving structures are kept, and so is not where it is drawn. */
	static boolean inPlot(Level level, BlockPos pos) {
		return SableCompanion.INSTANCE.isInPlotGrid(level, pos);
	}

	/** Whether the world point {@code at} is in a space some mod keeps dry inside a moving structure (a sealed hull). */
	static boolean occluded(Level level, Vec3 at) {
		WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(level);
		return container != null && container.isOccluded(at);
	}

	/**
	 * What a propeller's air is, as a fan's RPM, at a block it blows toward. Sable's propeller (the small ones and the Propeller
	 * Bearing of Create Aeronautics alike) is pushed along its facing by the sign of its thrust, and the air it throws goes that way
	 * too, so the wash is {@code facing} when the thrust is positive and the other way when it is reversed. 0 for another block
	 * entity, a stopped propeller, or a wash that goes elsewhere. Sable's airflow is Aeronautics' per-type scale times the RPM
	 * ({@link PropWash#RPM_PER_AIRFLOW}).
	 */
	static double washToward(BlockEntity entity, Direction toward) {
		if (!(entity instanceof BlockEntityPropeller propeller) || !propeller.isActive())
			return 0;
		double thrust = propeller.getThrust();
		if (thrust == 0 || Double.isNaN(thrust))
			return 0;
		Direction wash = thrust > 0 ? propeller.getBlockDirection() : propeller.getBlockDirection()
			.getOpposite();
		return wash == toward ? PropWash.rpm(propeller.getAirflow()) : 0;
	}
}
