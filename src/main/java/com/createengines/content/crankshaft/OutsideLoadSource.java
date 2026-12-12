package com.createengines.content.crankshaft;

/**
 * A block that puts a load on a crank it is not part of ({@link CrankshaftBlockEntity#publishOutsideLoad}). The crank
 * asks it now and then whether it still does, so a load does not outlive the crank beside the block, the block's facing,
 * or the crank's place as its engine's primary.
 */
public interface OutsideLoadSource {

	/** Whether this block, as it stands, loads {@code crank}. */
	boolean loads(CrankshaftBlockEntity crank);
}
