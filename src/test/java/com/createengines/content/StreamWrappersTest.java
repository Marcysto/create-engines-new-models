package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Holds the look through another mod's stream wrapper (Pym's stretching stream), which hid the engine voice from the buffer mixin. */
class StreamWrappersTest {

	private interface Source {
	}

	private static final class Engine implements Source {
	}

	private static final class Other implements Source {
	}

	private static final class Wrapper implements Source {
		private final Source source;
		private final double factor = 1;

		Wrapper(Source source) {
			this.source = source;
		}
	}

	@Test
	void theStreamItselfCounts() {
		assertTrue(StreamWrappers.holds(new Engine(), Engine.class));
	}

	@Test
	void aWrappedStreamIsFoundThroughOneAndSeveralWrappers() {
		assertTrue(StreamWrappers.holds(new Wrapper(new Engine()), Engine.class));
		assertTrue(StreamWrappers.holds(new Wrapper(new Wrapper(new Wrapper(new Engine()))), Engine.class));
	}

	@Test
	void anotherStreamIsNotTakenForTheEngine() {
		assertFalse(StreamWrappers.holds(new Other(), Engine.class));
		assertFalse(StreamWrappers.holds(new Wrapper(new Other()), Engine.class));
		assertFalse(StreamWrappers.holds(null, Engine.class));
	}

	@Test
	void aWrapperChainPastTheLimitIsLeftAlone() {
		Source chain = new Engine();
		for (int i = 0; i < 6; i++)
			chain = new Wrapper(chain);
		assertFalse(StreamWrappers.holds(chain, Engine.class));
	}
}
