package com.createengines.engine.blueprint;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Lets each player import a pasted blueprint only so often. An import is the one thing a client can make the server do on its
 * own say-so that costs real work (unpack up to a megabyte, check every part against the registries, pack it again), so
 * a client that sends them in a flood is answered once per interval and ignored in between. Nobody pasting by hand
 * notices: the interval is a second. Plain Java so the rule is tested without a game; used from the server thread only.
 */
public final class ImportThrottle {

	/** Ticks between two imports from one player. */
	public static final int INTERVAL = 20;

	/** Past this many remembered players, the ones whose interval is over are forgotten. */
	static final int PRUNE_AT = 64;

	private final Map<UUID, Long> last = new HashMap<>();

	/** Whether the player may import now, at game time {@code tick}; if so the import is counted. */
	public boolean allow(UUID player, long tick) {
		Long before = last.get(player);
		// A clock that went backwards (a world swapped in) must not lock anyone out
		if (before != null && tick >= before && tick - before < INTERVAL)
			return false;
		last.put(player, tick);
		if (last.size() > PRUNE_AT)
			forgetFinished(tick);
		return true;
	}

	private void forgetFinished(long tick) {
		for (Iterator<Long> it = last.values().iterator(); it.hasNext();) {
			long at = it.next();
			if (tick < at || tick - at >= INTERVAL)
				it.remove();
		}
	}

	/** How many players are remembered. */
	int remembered() {
		return last.size();
	}
}
