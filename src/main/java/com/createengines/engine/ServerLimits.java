package com.createengines.engine;

import com.createengines.config.CEConfig;
import com.simibubi.create.infrastructure.config.AllConfigs;

/**
 * The two server settings that drawing and sound read, read as they may be there: leaving a world unloads its server configs
 * while the client can still draw a frame or tick once more, and reading an unloaded one throws (it crashed the game in a
 * Differential's renderer). While unloaded each reads as its default. What runs on the server reads the setting itself.
 */
public final class ServerLimits {

	/** Create's own default for {@code maxRotationSpeed}. */
	private static final int DEFAULT_MAX_ROTATION_SPEED = 256;

	private ServerLimits() {
	}

	/** Create's {@code maxRotationSpeed}. */
	public static int maxRotationSpeed() {
		return AllConfigs.server().specification.isLoaded() ? AllConfigs.server().kinetics.maxRotationSpeed.get()
			: DEFAULT_MAX_ROTATION_SPEED;
	}

	/** This mod's {@code power.rpmScale}, as set (see {@link OutputGearing#scale} for what it comes to). */
	public static double rpmScale() {
		return CEConfig.SPEC.isLoaded() ? CEConfig.RPM_SCALE.get() : 1;
	}
}
