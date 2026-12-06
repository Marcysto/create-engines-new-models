package com.createengines.client.mixin;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEventListener;

/**
 * Makes the sound engine's lists safe to change while it walks them, whoever changes them. {@code tickNonPaused} loops
 * over {@code tickingSounds} calling each sound's {@code tick}, over {@code queuedSounds} (sounds waiting to start) ticking
 * and playing each, and streams {@code queuedTickableSounds} into {@code play}; {@code play} loops over {@code listeners}.
 * They are plain {@code ArrayList}s and a {@code HashMap}, so anything that starts, queues or stops a sound from inside one
 * of those calls ends the loop with a ConcurrentModificationException and the game closes. {@link SoundTickGuardMixin} holds
 * back the ticking sounds {@code play} is given, but not a sound that reaches a list another way (another mod wrapping a
 * plain sound into a ticking one, a delayed sound whose tick starts another, an event handler queuing a sound), which is how
 * the crash still happened with Sable and Aeronautics loaded.
 *
 * <p>The lists become copy-on-write and the map a concurrent one. Their walks are over a snapshot (or weakly consistent),
 * so a change made mid-walk takes effect on the next tick and nothing throws. The lists are small and change only when a
 * sound starts or ends, so the copying costs next to nothing. Only a sound queued in the instant its queue is being played
 * and cleared can be lost, and that moment threw before. {@code defaultRequire} is 0, so it quietly does not apply if
 * the engine changes; the sound smoke probes ({@code VisualSmokeTestEffects.tickGuardProbe}, {@code listProbes}) crash then.
 */
@Mixin(SoundEngine.class)
public abstract class SoundTickListMixin {

	@Shadow
	@Final
	@Mutable
	private List<TickableSoundInstance> tickingSounds;

	@Shadow
	@Final
	@Mutable
	private List<TickableSoundInstance> queuedTickableSounds;

	@Shadow
	@Final
	@Mutable
	private List<SoundEventListener> listeners;

	@Shadow
	@Final
	@Mutable
	private Map<SoundInstance, Integer> queuedSounds;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void createEngines$walkASnapshot(CallbackInfo callback) {
		tickingSounds = new CopyOnWriteArrayList<>(tickingSounds);
		queuedTickableSounds = new CopyOnWriteArrayList<>(queuedTickableSounds);
		listeners = new CopyOnWriteArrayList<>(listeners);
		queuedSounds = new ConcurrentHashMap<>(queuedSounds);
	}
}
