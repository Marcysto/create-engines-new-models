package com.createengines.compat.sable;

import org.joml.Vector3d;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;

import dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller;

import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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

	/**
	 * How far from its axis a propeller's air reaches, in blocks: the farthest sail of a Propeller Bearing (its sails are moved
	 * blocks, so the wash is a disc as wide as they are). A small propeller's blades are narrower than a block, so its wash is
	 * only in line with it and this is 0, as it is for any other block entity.
	 */
	static double washRadius(BlockEntity entity) {
		if (!(entity instanceof MechanicalBearingBlockEntity bearing) || !(entity instanceof BlockEntityPropeller))
			return 0;
		ControlledContraptionEntity moved = bearing.getMovedContraption();
		if (moved == null || moved.getContraption() == null)
			return 0;
		Direction.Axis axis = bearing.getBlockState().getValue(BlockStateProperties.FACING).getAxis();
		double farthest = 0;
		for (BlockPos local : moved.getContraption().getBlocks().keySet()) {
			int a = axis == Direction.Axis.X ? local.getY() : local.getX();
			int b = axis == Direction.Axis.Z ? local.getY() : local.getZ();
			farthest = Math.max(farthest, Math.hypot(a, b));
		}
		return farthest;
	}

	/**
	 * How fast the wheel on a horizontal-axle mount rolls over the ground, as the structure it is on carries it: the velocity of the
	 * wheel's own point along the direction it rolls in. The wheel is {@code reach} blocks beyond the mount toward {@code outward}, and
	 * rolls across its axle, turned about the vertical by {@code yaw}, as Offroad turns a steered wheel. NaN when the mount is not on a
	 * moving structure, or its axle is vertical.
	 */
	static double rollSpeed(KineticBlockEntity mount, Direction outward, double yaw, double reach) {
		SubLevel structure = Sable.HELPER.getContaining(mount);
		BlockState state = mount.getBlockState();
		if (structure == null || mount.getLevel() == null || !(state.getBlock() instanceof IRotate rotate))
			return Double.NaN;
		Direction.Axis axle = rotate.getRotationAxis(state);
		if (axle == Direction.Axis.Y)
			return Double.NaN;
		Vector3d roll = new Vector3d(axle == Direction.Axis.X ? 0 : 1, 0, axle == Direction.Axis.X ? 1 : 0).rotateY(yaw);
		Vec3 alongGround = structure.logicalPose()
			.transformNormal(new Vec3(roll.x, roll.y, roll.z));
		Vec3 wheel = Vec3.atCenterOf(mount.getBlockPos())
			.add(outward.getStepX() * reach, 0, outward.getStepZ() * reach);
		Vec3 velocity = Sable.HELPER.getVelocity(mount.getLevel(), wheel);
		return com.createengines.engine.sim.DifferentialSplit.groundSpeed(new double[] {velocity.x, velocity.y, velocity.z},
			new double[] {alongGround.x, alongGround.y, alongGround.z});
	}
}
