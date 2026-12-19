package com.createengines.compat.deepseas;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Create: Deep Seas (mod id {@value #MOD_ID}) keeps the sealed compartments of a submarine dry. It tells Sable's water
 * occlusion about them on the client only, for drawing, and on a server keeps its own list, so it has to be asked. Optional,
 * and reached by name: it is never compiled against. A failure is quiet after one warning and turns only this read off.
 */
public final class DeepSeasCompat {

	public static final String MOD_ID = "create_submarine";

	private static final String TRACKER = "com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker";
	private static final Logger LOGGER = LogUtils.getLogger();

	private static MethodHandle sealed;
	private static boolean tried;

	private DeepSeasCompat() {
	}

	/** Whether the world point {@code at} is inside a sealed compartment. False without the mod. */
	public static boolean keptDry(Level level, Vec3 at) {
		try {
			if (!tried) {
				tried = true;
				if (ModList.get() != null && ModList.get()
					.isLoaded(MOD_ID))
					sealed = MethodHandles.publicLookup()
						.findStatic(Class.forName(TRACKER), "isInSealedExact",
							MethodType.methodType(boolean.class, Level.class, Vec3.class));
			}
			return sealed != null && (boolean) sealed.invokeExact(level, at);
		} catch (Throwable e) {
			sealed = null;
			LOGGER.warn("Create: Deep Seas did not answer whether a compartment is dry; water in the world will count inside its hulls this session", e);
			return false;
		}
	}
}
