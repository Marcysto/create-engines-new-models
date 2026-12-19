package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createengines.content.differential.LentStress;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

/** A member's stress on its network includes what has been lent to it ({@link LentStress}). */
@Mixin(value = KineticNetwork.class, remap = false)
public class KineticNetworkLentMixin {

	/** The stress of members not loaded yet, from the saved total. */
	@Shadow
	private float unloadedStress;

	/** Create takes only a member's own stress off that as it loads; what had been lent to it comes off here. */
	@Inject(method = "addSilently", at = @At("TAIL"))
	private void createEngines$dropSavedLent(KineticBlockEntity member, float lastCapacity, float lastStress, CallbackInfo ci) {
		float saved = member instanceof LentStress lent ? lent.createEngines$takeSaved() : 0;
		if (saved > 0)
			unloadedStress = Math.max(0, unloadedStress - saved * Math.abs(member.getTheoreticalSpeed()));
	}

	@Inject(method = "getActualStressOf", at = @At("RETURN"), cancellable = true)
	private void createEngines$addLent(KineticBlockEntity member, CallbackInfoReturnable<Float> cir) {
		if (member instanceof LentStress lent && lent.createEngines$lentTotal() > 0)
			cir.setReturnValue(cir.getReturnValueF() + lent.createEngines$lentTotal() * Math.abs(member.getTheoreticalSpeed()));
	}
}
