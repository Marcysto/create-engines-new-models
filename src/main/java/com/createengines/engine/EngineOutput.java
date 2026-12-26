package com.createengines.engine;

import org.jetbrains.annotations.Nullable;

/**
 * A block in the world that an engine turns a network from: a crankshaft, or a packed engine's block. A starter asks it whether
 * its drive is an engine running under its own power, and is heard by what that engine reports.
 */
public interface EngineOutput {

	/** The engine hosted here, or null if this block hosts none. */
	@Nullable EngineController controller();

	/** What the engine reports of itself, or null before its first tick. */
	@Nullable EngineSummary summary();
}
