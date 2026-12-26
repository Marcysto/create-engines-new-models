package com.createengines.engine;

import java.util.List;

import com.createengines.content.starter.StarterBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

/**
 * What stands in the world for an engine whose blocks are elsewhere (a packed engine): the starters put against it and the block
 * its output turns. Part of the engine's {@link EngineAnchor}; an engine built in the world has neither, and finds its starters
 * round its own crank.
 */
public interface EngineMount {

	/** The starters whose pinions are in the mount now. */
	List<StarterBlockEntity> starters();

	/** The block whose network the engine's output turns: a starter fed only from there must not crank it. */
	KineticBlockEntity shaft();
}
