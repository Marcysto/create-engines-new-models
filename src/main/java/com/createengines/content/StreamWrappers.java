package com.createengines.content;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds a stream inside the streams another mod wrapped it in. Pym wraps every streamed sound in a stretching stream, even at
 * scale 1, so the game's channel holds that wrapper and not the engine's own stream; a plain {@code instanceof} then misses
 * the engine voice on a scaled structure and its buffers grow back to the long size the game asks for. Reads the wrapper's
 * fields that hold the same kind of object, a few levels deep. Takes {@code Object} so a unit test needs no game classes.
 */
public final class StreamWrappers {

	private static final int MAX_DEPTH = 4;

	/** The fields of a class (and its parents) whose type could hold the wrapped stream, found once per class. */
	private static final ClassValue<List<Field>> HOLDERS = new ClassValue<>() {
		@Override
		protected List<Field> computeValue(Class<?> type) {
			List<Field> found = new ArrayList<>();
			for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass())
				for (Field f : c.getDeclaredFields()) {
					if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive() || f.getType().isArray())
						continue;
					try {
						f.setAccessible(true);
						found.add(f);
					} catch (RuntimeException e) {
						// a field the game's module system keeps closed: that wrapper cannot be looked into
					}
				}
			return found;
		}
	};

	private StreamWrappers() {
	}

	/** True when {@code stream} is a {@code target}, or holds one in a field, up to {@value #MAX_DEPTH} wrappers deep. */
	public static boolean holds(Object stream, Class<?> target) {
		return holds(stream, target, 0);
	}

	private static boolean holds(Object stream, Class<?> target, int depth) {
		if (stream == null)
			return false;
		if (target.isInstance(stream))
			return true;
		if (depth >= MAX_DEPTH || stream.getClass().getName().startsWith("java."))
			return false;
		for (Field f : HOLDERS.get(stream.getClass())) {
			try {
				if (holds(f.get(stream), target, depth + 1))
					return true;
			} catch (IllegalAccessException | RuntimeException e) {
				// unreadable: treated as not holding
			}
		}
		return false;
	}
}
