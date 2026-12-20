package com.createengines.content.transmission;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;

/**
 * The end of a transmission an engine drives it from. Once known, drive arriving at the other end is refused, so an engine
 * that stops does not leave the far side driving the crank backwards through the box. The end is a face of the shaft, so it
 * only means something while the box still runs along that face's axis: a box turned with a wrench keeps the remembered face
 * but now has the shaft along another axis, and a face off the shaft would refuse every drive there is.
 */
public final class InputEnd {

	private InputEnd() {
	}

	/** Whether the remembered end is still an end of a shaft along {@code axis}. */
	public static boolean onShaft(@Nullable Direction input, Direction.Axis axis) {
		return input != null && input.getAxis() == axis;
	}

	/** Whether drive arriving from {@code sourceFacing} is refused: an end is known, still on the shaft, and it is not that one. */
	public static boolean refuses(@Nullable Direction input, Direction.Axis axis, Direction sourceFacing) {
		return onShaft(input, axis) && sourceFacing != input;
	}
}
