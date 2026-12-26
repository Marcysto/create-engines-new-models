package com.createengines.content.pack;

import java.util.function.DoubleSupplier;

import org.jetbrains.annotations.Nullable;

import com.createengines.config.CEClientConfig;
import com.createengines.content.BoostSounds;
import com.createengines.content.EngineNoteSound;
import com.createengines.content.LoopSource;
import com.createengines.content.MachineLoopSound;
import com.createengines.content.effects.BlowOffValve;
import com.createengines.content.effects.Pitches;
import com.createengines.content.supercharger.SuperchargerBlockEntity;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;
import com.createengines.engine.sim.Supercharger;
import com.createengines.registry.CESounds;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The forced induction of a packed engine, heard from the pack: a turbo's whistle, its blow-off and its wastegate, a
 * supercharger's whine and a nitrous spray, each as its block sounds in the world but higher and quieter by the pack's size. The
 * whistle and the whine ride in the pack's note when it has one, as they do in a full-size engine's. Client only, one to a pack.
 */
final class PackBlowers {

	private final PackedEngineBlockEntity pack;
	private final Loop whistle;
	private final Loop whine;
	private final Loop flow;
	private final BlowOffValve valve = new BlowOffValve();
	private PackBoost boost = PackBoost.NONE;
	/** Whether nitrous was spraying when last looked at; null until the first look, which makes no sound. */
	private @Nullable Boolean spraying;
	private boolean silenced;

	PackBlowers(PackedEngineBlockEntity pack) {
		this.pack = pack;
		whistle = new Loop(() -> TurbochargerBlockEntity.whistleLevel(boost.spool()),
			() -> TurbochargerBlockEntity.whistlePitch(boost.spool(), boost.has(PackBoost.LEAKING)), 0.06f, 0.03f, true,
			CEClientConfig::turboVolume);
		whine = new Loop(() -> SuperchargerBlockEntity.whineLevel(boost.blower()),
			() -> Pitches.superchargerWhine(boost.blower(), boost.blowerBoost() / (float) Supercharger.FULL_BOOST), 0.045f, 0.025f, true,
			CEClientConfig::superchargerVolume);
		flow = new Loop(() -> boost.has(PackBoost.FEEDING) ? 1 : 0, () -> 1, 0.25f, 0.2f, false, CEClientConfig::boostVolume);
	}

	/** One client tick, by what the server last sent. */
	void tick(PackBoost now) {
		boost = now;
		Level level = pack.getLevel();
		if (level == null)
			return;
		BlockPos at = pack.getBlockPos();
		float loudness = pack.size()
			.loudness();
		float pitch = pack.size()
			.pitch();
		if (whistle.loopLevel() > 0.02f
			&& !EngineNoteSound.carryTurbo(at, whistle, at, TurbochargerBlockEntity.LOUDEST_WHISTLE * loudness))
			MachineLoopSound.ensurePlaying(whistle, at, CESounds.TURBO_WHISTLE.get(), TurbochargerBlockEntity.LOUDEST_WHISTLE * loudness,
				whistle);
		if (whine.loopLevel() > 0.02f
			&& !EngineNoteSound.carrySupercharger(at, whine, at, SuperchargerBlockEntity.LOUDEST_WHINE * loudness))
			MachineLoopSound.ensurePlaying(whine, at, CESounds.SUPERCHARGER_WHINE.get(), SuperchargerBlockEntity.LOUDEST_WHINE * loudness,
				whine);
		if (now.has(PackBoost.FEEDING))
			MachineLoopSound.ensurePlaying(flow, at, CESounds.NITROUS_FLOW.get(), NitrousVaporiserBlockEntity.LOUDEST_FLOW * loudness, flow);
		BoostSounds.valve(level, at, valve.step(level.getGameTime(), CEClientConfig.effectDensity(), now.boost(), now.has(PackBoost.OPEN),
			now.has(PackBoost.DUMPING), now.has(PackBoost.LIFTED)), valve, now.boost(), loudness, pitch);
		boolean sprays = now.has(PackBoost.SPRAYING);
		if (spraying != null && spraying != sprays)
			BoostSounds.spray(level, at, sprays, loudness, pitch);
		spraying = sprays;
	}

	/** The pack is gone, and its loops with it. */
	void silence() {
		silenced = true;
	}

	/** One of the pack's loops, as high as the pack is small. */
	private final class Loop implements LoopSource {

		private final DoubleSupplier level;
		private final DoubleSupplier pitch;
		private final float spinUp;
		private final float spinDown;
		private final boolean coasts;
		private final DoubleSupplier volume;

		Loop(DoubleSupplier level, DoubleSupplier pitch, float spinUp, float spinDown, boolean coasts, DoubleSupplier volume) {
			this.level = level;
			this.pitch = pitch;
			this.spinUp = spinUp;
			this.spinDown = spinDown;
			this.coasts = coasts;
			this.volume = volume;
		}

		@Override
		public float loopVolume() {
			return (float) volume.getAsDouble();
		}

		@Override
		public boolean isRemoved() {
			return silenced;
		}

		@Override
		public float loopLevel() {
			return (float) level.getAsDouble();
		}

		@Override
		public float loopPitch() {
			return Math.min(2, (float) pitch.getAsDouble() * pack.size()
				.pitch());
		}

		@Override
		public float loopSpinUp() {
			return spinUp;
		}

		@Override
		public float loopSpinDown() {
			return spinDown;
		}

		@Override
		public boolean loopCoasts() {
			return coasts;
		}
	}
}
