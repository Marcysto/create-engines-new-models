package com.createengines.content.differential;

import java.lang.reflect.Field;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

/**
 * Offroad's wheel mounts, read by name because the mod is not a dependency. A mount hanging with its wheel off the ground
 * (Offroad's own {@code liftedUp}: no ground within reach of the suspension) turns freely and asks nothing, yet its shaft
 * still reports the stress of a wheel on the ground, so a differential reading stress would see a spinning wheel in the air
 * and a wheel gripping the ground as equals and give both the same speed. Only the mount's own flag can tell them apart.
 */
final class OffroadWheel {

	private static final String MOUNT = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity";
	private static final String AIRBORNE = "liftedUp";

	private OffroadWheel() {
	}

	/** Whether {@code be} is an Offroad wheel mount. */
	static boolean isMount(KineticBlockEntity be) {
		return mountClass(be) != null;
	}

	/** Whether {@code be} is an Offroad wheel mount with nothing under its wheel. False for anything else, or if the flag cannot be read. */
	static boolean airborne(KineticBlockEntity be) {
		Class<?> mount = mountClass(be);
		if (mount == null)
			return false;
		try {
			Field flag = mount.getDeclaredField(AIRBORNE);
			flag.setAccessible(true);
			return flag.getBoolean(be);
		} catch (ReflectiveOperationException | RuntimeException unreadable) {
			return false;
		}
	}

	private static Class<?> mountClass(KineticBlockEntity be) {
		for (Class<?> type = be.getClass(); type != null && type != KineticBlockEntity.class; type = type.getSuperclass())
			if (type.getName().equals(MOUNT))
				return type;
		return null;
	}
}
