package com.createengines.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createengines.client.SoundTickGuard;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundEngine;

/**
 * Stops anything from crashing the game by starting a ticking sound while the sound engine is walking its list of them.
 * {@code SoundEngine.tickNonPaused} loops over {@code tickingSounds} and ticks each, and {@code play} adds a ticking
 * sound to that same list, so a sound started from inside another sound's tick (by this mod, or by any other that plays
 * sounds from a tick, such as one that moves sounds with a contraption) ends the loop with a
 * ConcurrentModificationException and the game closes.
 *
 * <p>While the loop runs, a ticking sound that is played is handed to {@code queueTickingSound} instead, which the engine
 * plays at the start of its next tick, before it loops. Nothing else about the sound changes. {@code defaultRequire} is
 * 0, so it quietly does not apply if the methods change.
 */
@Mixin(SoundEngine.class)
public abstract class SoundTickGuardMixin {

	@Shadow
	public abstract void queueTickingSound(TickableSoundInstance sound);

	@Inject(method = "tickNonPaused", at = @At("HEAD"))
	private void createEngines$notWalking(CallbackInfo callback) {
		// A tick that threw before reaching its end must not leave the guard on
		SoundTickGuard.walking(false);
	}

	/** After the queued sounds are played and cleared, which is the first {@code clear} in the method, the loop follows. */
	@Inject(method = "tickNonPaused", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V", ordinal = 0, shift = At.Shift.AFTER))
	private void createEngines$walking(CallbackInfo callback) {
		SoundTickGuard.walking(true);
	}

	@Inject(method = "tickNonPaused", at = @At("RETURN"))
	private void createEngines$doneWalking(CallbackInfo callback) {
		SoundTickGuard.walking(false);
	}

	@Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
	private void createEngines$holdWhileWalking(SoundInstance sound, CallbackInfo callback) {
		if (SoundTickGuard.isWalking() && sound instanceof TickableSoundInstance ticking) {
			queueTickingSound(ticking);
			SoundTickGuard.deferred();
			callback.cancel();
		}
	}
}
