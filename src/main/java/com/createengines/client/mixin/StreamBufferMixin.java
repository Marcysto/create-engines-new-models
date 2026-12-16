package com.createengines.client.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createengines.content.EngineNotePcm;
import com.createengines.content.EngineNoteSound;
import com.mojang.blaze3d.audio.Channel;

import net.minecraft.client.sounds.AudioStream;

/**
 * Keeps each queued buffer of an engine voice one chunk long. The game asks a stream for a second of audio at a time, and
 * the engine voices hand over a chunk ({@link EngineNotePcm#CHUNK}) whatever is asked, so the sound is a fifth of a second
 * behind at most. Something that reads again until the buffer is full (another mod, or a launcher's sound library) made
 * every buffer a second long, and the engine was heard seconds late: throttle changes, firings against the animation and
 * backfires alike. Asking for one chunk leaves such a reader nothing to add. {@code defaultRequire} is 0, so it quietly
 * does not apply if the method changes; the client audit fails then.
 */
@Mixin(Channel.class)
public abstract class StreamBufferMixin {

	@Shadow
	private int streamingBufferSize;

	@Shadow
	@Nullable
	private AudioStream stream;

	/** Set after {@code attachBufferStream} has chosen its size and before anything is read with it. */
	@Inject(method = "pumpBuffers", at = @At("HEAD"))
	private void createEngines$oneChunkBuffers(int readCount, CallbackInfo callback) {
		if (stream instanceof EngineNoteSound.Stream)
			streamingBufferSize = EngineNotePcm.BUFFER_BYTES;
	}
}
