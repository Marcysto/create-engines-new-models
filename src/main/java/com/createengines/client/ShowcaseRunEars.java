package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.pad;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.effects.ExhaustLook;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.sim.Knock;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * What a trailer shot's engines are doing that is heard as more than their note, written to the log at the middle of each shot:
 * how many cylinders light early (each such firing spits flame and, past {@link Knock#AUDIBLE_FROM} with the wear mode on, pings),
 * how many fail to light (each can pop in a hot pipe), how many have no spark plug (a compression engine's knock is in its note)
 * and the hottest charge against its fuel's ignition point. A take that sounds rough is traced to its engine from this, as the
 * blow-offs are from {@link ShowcaseRunHooks}. Read from the client's copy of each cylinder, which the server keeps current.
 */
final class ShowcaseRunEars {

	/** How far from a pad's corner the cylinders are looked for: every pad's engines stand inside this. */
	private static final int REACH_X = 24;
	private static final int REACH_Y = 10;
	private static final int REACH_Z = 6;

	private ShowcaseRunEars() {
	}

	/** Logs the cylinders of the pad of {@code scene} as {@code shot} is filmed; a scene with no pad is passed over. */
	static void check(String shot, String scene) {
		var level = Minecraft.getInstance().level;
		if (level == null)
			return;
		ShowcaseRun.Scene found = null;
		for (ShowcaseRun.Scene each : ShowcaseRun.SCENES)
			if (each.name()
				.equals(scene))
				found = each;
		if (found == null)
			return;
		BlockPos at = pad(found.bay());
		int cylinders = 0;
		int early = 0;
		int pinging = 0;
		int unlit = 0;
		int compression = 0;
		float worstEarly = 0;
		float hottest = 0;
		float lightsAt = Float.NaN;
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-4, 0, CZ - REACH_Z), at.offset(REACH_X, REACH_Y, CZ + REACH_Z))) {
			if (!(level.getBlockEntity(pos) instanceof CylinderBlockEntity cylinder))
				continue;
			CylinderStatus status = cylinder.status();
			if (status == null)
				continue;
			cylinders++;
			if (ExhaustLook.preignitionRattle(status.preignition()) > 0)
				early++;
			if (Knock.audible(status.preignition()))
				pinging++;
			if (ExhaustLook.unlit(status.result()))
				unlit++;
			if (!status.sparkPlug())
				compression++;
			worstEarly = Math.max(worstEarly, status.preignition());
			if (status.chargeTemp() > hottest) {
				hottest = status.chargeTemp();
				lightsAt = status.ignitionTemp();
			}
		}
		if (cylinders > 0)
			CreateEngines.LOGGER.info(
				"Showcase ears {}: {} cylinders, {} lighting early (worst {}), {} pinging, {} unlit, {} without a plug, hottest charge {} of {}",
				shot, cylinders, early, String.format(java.util.Locale.ROOT, "%.3f", worstEarly), pinging, unlit, compression,
				String.format(java.util.Locale.ROOT, "%.2f", hottest), String.format(java.util.Locale.ROOT, "%.2f", lightsAt));
	}
}
