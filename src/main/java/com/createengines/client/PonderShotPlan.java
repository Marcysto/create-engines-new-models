package com.createengines.client;

import java.util.ArrayList;
import java.util.List;

/** Which ticks of a Ponder scene the screenshot set ({@link ShowcaseRunPonder}) photographs. No game classes, so it is unit-tested. */
final class PonderShotPlan {

	/** At most this many stills per scene: the first step, the last frame and steps spread between. */
	static final int PER_SCENE = 8;

	private PonderShotPlan() {
	}

	/**
	 * The ticks just before each keyframe (the end of a step, once its text and blocks are in) and the scene's last, thinned
	 * to {@link #PER_SCENE} keeping the first and the last. A keyframe at or before {@code settle} is the scene's own start
	 * and gives no still.
	 */
	static List<Integer> times(List<Integer> keyframes, int total, int settle) {
		List<Integer> all = new ArrayList<>();
		for (int key : keyframes)
			if (key > settle)
				all.add(key - 1);
		all.add(Math.max(total - 1, 0));
		if (all.size() <= PER_SCENE)
			return all;
		List<Integer> thinned = new ArrayList<>();
		for (int i = 0; i < PER_SCENE; i++)
			thinned.add(all.get(Math.round(i * (all.size() - 1) / (float) (PER_SCENE - 1))));
		return thinned;
	}
}
