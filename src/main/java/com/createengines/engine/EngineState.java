package com.createengines.engine;

import java.util.Locale;

public enum EngineState {
	STALLED,
	CRANKING,
	COASTING,
	RUNNING,
	OVERLOADED,
	INCOMPLETE,
	/** A plain shaft splits the crankshaft, so there is no single engine to run. */
	BROKEN;

	/** Whether the crank turns in this state: an engine that is stalled, split or broken stands still. */
	public boolean turning() {
		return this == CRANKING || this == COASTING || this == RUNNING || this == OVERLOADED;
	}

	public String langKey() {
		return "goggles.state." + name().toLowerCase(Locale.ROOT);
	}
}
