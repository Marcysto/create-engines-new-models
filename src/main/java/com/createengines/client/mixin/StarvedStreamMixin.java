package com.createengines.client.mixin;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createengines.client.StarvedStreams;
import com.createengines.content.EngineNoteSound;
import com.mojang.blaze3d.audio.Channel;

import net.minecraft.client.sounds.AudioStream;

/**
 * Plays an engine voice on after a hitch ran its queue dry ({@link StarvedStreams}). The sound thread tops every stream up
 * in {@code updateStream} and right after lets go of any source that reads as stopped; a starved source of ours is played
 * again in between, from the audio just queued. A source the sound engine stopped itself is left to end. Applies to the
 * engine notes and the shared engine voice alone. {@code defaultRequire} is 0, so it quietly does not apply if the method
 * changes; the client audit fails then.
 */
@Mixin(Channel.class)
public abstract class StarvedStreamMixin {

	/** Named, as a logger taken from the caller here would be Minecraft's Channel, whose debug lines are filtered out. */
	@Unique
	private static final Logger CREATE_ENGINES$LOGGER = LoggerFactory.getLogger(StarvedStreams.class);

	@Shadow
	@Final
	public int source;

	@Shadow
	@Nullable
	private AudioStream stream;

	@Unique
	private volatile boolean createEngines$stopped;

	/**
	 * A stop asked for, or the source being deleted. A sound reload or "stop all sounds" never calls {@code stop} here (see
	 * {@code SoundStopRaceMixin}): it releases every channel, which deletes the source and takes it off the list
	 * {@code updateStream} is called from. A top-up already under way on the sound thread when that happens must not play
	 * the source on, so {@code destroy} counts as well.
	 */
	@Inject(method = {"stop", "destroy"}, at = @At("HEAD"))
	private void createEngines$stoppedOnPurpose(CallbackInfo callback) {
		createEngines$stopped = true;
	}

	@Inject(method = "updateStream", at = @At("TAIL"))
	private void createEngines$playOnIfStarved(CallbackInfo callback) {
		AudioStream current = stream;
		if (!(current instanceof EngineNoteSound.Stream) || createEngines$stopped)
			return;
		if (!StarvedStreams.resume(true, false, AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE),
			AL10.alGetSourcei(source, AL10.AL_BUFFERS_QUEUED)))
			return;
		AL10.alSourcePlay(source);
		// Once per hitch per voice, so cheap: shows how often the game ran a voice dry
		CREATE_ENGINES$LOGGER.debug("Engine voice ran dry in a hitch and plays on ({} so far)", StarvedStreams.resumed());
	}
}
