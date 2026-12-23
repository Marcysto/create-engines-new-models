package com.createengines.compat.sable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** No Sable build for 1.20.1 is known: every answer is the main build's for a game without it. */
public final class SableCompat {

	public static final String MOD_ID = "sable";

	private SableCompat() {
	}

	public static boolean installed() {
		return false;
	}

	public static Vec3 worldPosition(Level level, BlockPos pos) {
		return Vec3.atCenterOf(pos);
	}

	public static Vec3 worldPosition(Level level, Vec3 centre) {
		return centre;
	}

	public static BlockPos worldBlockPos(Level level, BlockPos pos) {
		return pos;
	}

	public static boolean wetInWorld(Level level, BlockPos pos) {
		return false;
	}

	public static boolean fluidInWorldAt(Level level, BlockPos pos) {
		return false;
	}

	public static boolean onStructure(Level level, BlockPos pos) {
		return false;
	}

	public static Object playedAs(Object sound) {
		return sound;
	}

	public static double airPressure(Level level, BlockPos pos) {
		return Double.NaN;
	}

	public static double worldY(Level level, BlockPos pos) {
		return worldPosition(level, pos).y;
	}

	public static double propWashRpm(net.minecraft.world.level.block.entity.BlockEntity entity, net.minecraft.core.Direction toward) {
		return 0;
	}

	public static double propWashRadius(net.minecraft.world.level.block.entity.BlockEntity entity) {
		return 0;
	}

	public static double rollSpeed(net.minecraft.world.level.block.entity.BlockEntity mount, net.minecraft.core.Direction outward, double yaw, double reach) {
		return Double.NaN;
	}
}
