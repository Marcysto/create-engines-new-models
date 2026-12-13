package com.createengines.content.cylinder;

import com.createengines.config.CEClientConfig;
import com.createengines.content.effects.ExhaustLook;
import com.createengines.content.effects.Pitches;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CESounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * The wear mode's knock, heard from the piston it is wearing: a high, hard ping on some of the firings that light early.
 * An engine heard through its note has the ping in the note, on its own firing; the recording is then played too faint to
 * hear, only so that the subtitle still shows.
 */
final class KnockPing {

	private static final float SUBTITLE_ONLY = 0.001f;

	private KnockPing() {
	}

	static void firing(Level level, BlockPos pos, CylinderStatus status, int cylinders, boolean inTheNote) {
		if (!Tuning.wearMode || status == null)
			return;
		float volume = CEClientConfig.mechanicalVolume();
		if (volume > 0 && level.random.nextFloat() < ExhaustLook.knockPing(status.preignition(), cylinders))
			level.playLocalSound(pos, CESounds.PREIGNITION_KNOCK.get(), SoundSource.BLOCKS,
				inTheNote ? SUBTITLE_ONLY : 0.5f * volume, Pitches.near(1.55f, level.random.nextFloat()), false);
	}
}
