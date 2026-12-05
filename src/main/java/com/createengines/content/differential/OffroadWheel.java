package com.createengines.content.differential;

import java.lang.reflect.Field;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

/**
 * Offroad's wheel mounts, read by name because the mod is not a dependency. A mount hanging with its wheel off the ground
 * (its suspension at full reach, which is where the server holds it while nothing is under the wheel; Offroad's {@code liftedUp}
 * flag looks the same but is only ever updated on the client) turns freely and asks nothing, yet its shaft
 * still reports the stress of a wheel on the ground, so a differential reading stress would see a spinning wheel in the air
 * and a wheel gripping the ground as equals and give both the same speed. Only the mount's own suspension can tell them apart.
 */
final class OffroadWheel {

	private static final String MOUNT = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity";
	/** Offroad's suspension reach; the server sets a mount's {@code extension} to exactly this each physics step it finds no ground. */
	private static final double HANGING = 0.65;
	private static final String EXTENSION = "extension";

	private OffroadWheel() {
	}

	/** Whether {@code be} is an Offroad wheel mount. */
	static boolean isMount(KineticBlockEntity be) {
		return mountClass(be) != null;
	}

	/** How long a wheel that has just touched down still counts as in the air, ticks: a bouncing car would otherwise flip its sides' speeds back and forth, and every flip is a visible jolt in the shafts. */
	static final long HOLD_TICKS = 10;
	private static final java.util.Map<KineticBlockEntity, Long> LAST_AIR = new java.util.WeakHashMap<>();

	/** {@link #hanging} held for {@link #HOLD_TICKS} after the wheel last hung, so a bounce is not read as landing and leaving again. */
	static boolean airborne(KineticBlockEntity be) {
		if (be.getLevel() == null)
			return false;
		long now = be.getLevel().getGameTime();
		if (hanging(be))
			LAST_AIR.put(be, now);
		Long last = LAST_AIR.get(be);
		return last != null && now - last <= HOLD_TICKS;
	}

	/** Whether {@code be} is an Offroad wheel mount with nothing under its wheel right now. False for anything else, or if the flag cannot be read. */
	private static boolean hanging(KineticBlockEntity be) {
		Class<?> mount = mountClass(be);
		if (mount == null)
			return false;
		try {
			Field extension = mount.getDeclaredField(EXTENSION);
			extension.setAccessible(true);
			// Exactly: a wheel on the ground can sit at or above this reach too (it follows the ground up to a quarter block past it)
			return Math.abs(extension.getDouble(be) - HANGING) < 1e-9;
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
