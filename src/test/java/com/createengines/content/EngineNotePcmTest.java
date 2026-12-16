package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EngineNotePcmTest {

	/** A reader that reads until its buffer is full takes exactly one chunk, so the queue stays as short as the clock thinks. */
	@Test
	void oneReadFillsABufferOfTheSizeAskedFor() {
		EngineNotePcm pcm = new EngineNotePcm((out, offset, count) -> {
		});
		for (int read = 0; read < 100; read++) {
			int size = Math.min(EngineNotePcm.BUFFER_BYTES, EngineNotePcm.lengthOfRead(read) * 2);
			assertEquals(EngineNotePcm.BUFFER_BYTES, pcm.read(size)
				.remaining());
		}
	}

	@Test
	void theClocksLeadIsTheChunksQueuedAheadOfTheOneRendered() {
		double chunk = EngineNotePcm.BUFFER_BYTES / 2.0 / EngineNoteSynth.SAMPLE_RATE;
		assertEquals((EngineNoteClock.PRIMED_CHUNKS - 1) * chunk, EngineNoteSynth.OUTPUT_LATENCY, 1e-9);
	}
}
