package com.createengines.content;

import com.createengines.config.CEClientConfig;
import com.createengines.content.effects.BlowOffCrowd;
import com.createengines.content.effects.BlowOffValve;
import com.createengines.content.effects.Pitches;
import com.createengines.registry.CESounds;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * The passing sounds of forced induction: a turbo's blow-off and its wastegate's chuff, and a nitrous spray opening and shutting,
 * from a block in the world or from a packed engine. Those opening together share one loudness ({@link BlowOffCrowd}), wherever
 * they come from. Client only.
 */
public final class BoostSounds {

	private static final BlowOffCrowd BLOW_OFFS = new BlowOffCrowd();
	private static final BlowOffCrowd CHUFFS = new BlowOffCrowd();
	private static final BlowOffCrowd SPRAYS = new BlowOffCrowd();
	/** A wastegate's flutter is higher than a blow-off's. */
	private static final float CHUFF_PITCH = 1.2f;

	private BoostSounds() {
	}

	/**
	 * What {@code valve} just did, at the turbo's own loudness and pitch times these.
	 *
	 * @param boost what the compressor makes now, atmospheres
	 */
	public static void valve(Level level, BlockPos at, BlowOffValve.Act act, BlowOffValve valve, float boost, float loudness, float pitch) {
		if (act == BlowOffValve.Act.OPENS)
			play(level, at, BLOW_OFFS, CESounds.TURBO_BLOWOFF.get(), CEClientConfig.turboVolume(),
				BlowOffValve.loudness(valve.held()) * loudness, pitch);
		else if (act == BlowOffValve.Act.CHUFFS)
			play(level, at, CHUFFS, CESounds.TURBO_BLOWOFF.get(), CEClientConfig.turboVolume(),
				BlowOffValve.chuffLoudness(boost) * loudness, CHUFF_PITCH * pitch);
	}

	/** A nitrous spray opening, or shutting. */
	public static void spray(Level level, BlockPos at, boolean opens, float loudness, float pitch) {
		play(level, at, SPRAYS, (opens ? CESounds.NITROUS_SPRAY : CESounds.NITROUS_CUTOFF).get(), CEClientConfig.boostVolume(),
			loudness, pitch);
	}

	/** @param setting the player's volume for this kind of sound */
	private static void play(Level level, BlockPos at, BlowOffCrowd crowd, SoundEvent sound, float setting, float volume, float pitch) {
		if (setting <= 0)
			return;
		float share = crowd.share(level.getGameTime(), at.getX(), at.getY(), at.getZ());
		if (share > 0)
			level.playLocalSound(at, sound, SoundSource.BLOCKS, volume * share * setting, Pitches.near(pitch, level.random.nextFloat()),
				false);
	}
}
