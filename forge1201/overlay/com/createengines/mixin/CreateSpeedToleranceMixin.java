package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

/**
 * Port only: Create 6.0.10's float tolerance on 1.20.1's Create 6.0.8, for the mod's own blocks.
 * <p>
 * When a new speed spreads, Create skips a neighbour that already turns at the speed it would be given. 6.0.10 asks
 * whether the two are within 1e-4 of each other; 6.0.8 asks whether they are equal. A transmission's gear ratio there and
 * back does not always come to the same float (256 through gear 4 and back is 255.99998), so on 6.0.8 the box's own
 * output reads as a second, conflicting source and Create breaks the box. The main build, on 6.0.10, never sees this.
 * <p>
 * Only a comparison with one of this mod's blocks on either side is made tolerant, so Create's own networks behave
 * exactly as 6.0.8 does. Held by {@code TransmissionSpeedGameTests}.
 */
@Mixin(value = RotationPropagator.class, remap = false)
public abstract class CreateSpeedToleranceMixin {

	private static final float TOLERANCE = 1.0E-4f;

	@ModifyExpressionValue(method = "propagateNewSource", require = 1,
		at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;getTheoreticalSpeed()F",
			ordinal = 2))
	private static float createEngines$sameSpeedWithinTolerance(float neighbourSpeed, @Local(argsOnly = true) KineticBlockEntity currentTE,
			@Local(index = 4) KineticBlockEntity neighbourTE, @Local(index = 7) float newSpeed) {
		if (neighbourSpeed != newSpeed && Math.abs(neighbourSpeed - newSpeed) <= TOLERANCE && (ours(currentTE) || ours(neighbourTE)))
			return newSpeed;
		return neighbourSpeed;
	}

	private static boolean ours(KineticBlockEntity be) {
		return be != null && be.getClass()
			.getName()
			.startsWith("com.createengines.");
	}
}
