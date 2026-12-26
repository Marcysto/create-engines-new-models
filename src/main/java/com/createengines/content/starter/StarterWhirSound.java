package com.createengines.content.starter;

import java.nio.ByteBuffer;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.sound.sampled.AudioFormat;

import com.createengines.config.CEClientConfig;
import com.createengines.content.EngineNotePcm;
import com.createengines.content.LoopSanity;
import com.createengines.content.MachineLoopSound;
import com.createengines.content.VoiceClock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CESounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * The starter motor turning an engine over: one streamed voice per starter, made by {@link StarterSynth} so that every
 * compression stroke of the engine it cranks is heard where it falls and the motor's pitch glides with it, which the
 * game's twenty ticks a second could never place. The pinion's clunk going in and its clack coming out are one-shots.
 * Client only; the block entity reaches it from a client-side check so a dedicated server never loads this class.
 */
public final class StarterWhirSound extends AbstractTickableSoundInstance {

	private static final Map<StarterBlockEntity, StarterWhirSound> PLAYING = new IdentityHashMap<>();
	/** How loud the stream is at full level. */
	private static final float LEVEL = 0.9f;
	/** Ticks after letting go for the motor to wind down before the voice ends. */
	private static final int WIND_DOWN_TICKS = 30;

	private final StarterBlockEntity starter;
	private final StarterVoice voice;
	private final StarterSynth synth;
	private final long startedAt;
	/** Whether the pinion was in mesh last tick, so letting go is heard once. */
	private boolean meshed;
	private int idle;

	private static boolean near(BlockPos at) {
		Player player = Minecraft.getInstance().player;
		return player != null && LoopSanity.inRange(player.distanceToSqr(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5));
	}

	private StarterWhirSound(StarterBlockEntity starter, long startedAt) {
		super(CESounds.STARTER_WHIR.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
		this.starter = starter;
		this.startedAt = startedAt;
		this.voice = starter.getBlockState()
			.getBlock() instanceof StarterBlock block && block.strength() > 1 ? StarterVoice.MOTOR : StarterVoice.GEAR;
		this.synth = new StarterSynth(starter.getBlockPos()
			.hashCode(), voice);
		looping = true;
		delay = 0;
		pitch = 1;
		BlockPos at = starter.getBlockPos();
		x = at.getX() + 0.5;
		y = at.getY() + 0.5;
		z = at.getZ() + 0.5;
		update();
	}

	/**
	 * Starts this starter's voice unless it is already going. An instance the sound engine declined to start (master
	 * volume at zero, no free channel) never ticks to finish itself, so a dead one is replaced.
	 */
	public static void ensurePlaying(StarterBlockEntity starter) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || !near(starter.getBlockPos()) || CEClientConfig.starterVolume() <= 0)
			return;
		SoundManager sounds = minecraft.getSoundManager();
		long now = VoiceClock.now();
		StarterWhirSound current = PLAYING.get(starter);
		// A new instance gets a moment to start; one the sound engine declined is only tried again after that
		if (current != null && (!VoiceClock.settled(now, current.startedAt) || !current.isStopped() && MachineLoopSound.stillPlaying(sounds, current)))
			return;
		PLAYING.values()
			.removeIf(whir -> VoiceClock.settled(now, whir.startedAt) && (whir.isStopped() || !MachineLoopSound.stillPlaying(sounds, whir)));
		StarterWhirSound whir = new StarterWhirSound(starter, now);
		PLAYING.put(starter, whir);
		sounds.play(whir);
		// The pinion throws in with the voice's first moment, not on every replacement of a declined instance
		if (current == null)
			oneShot(starter, CESounds.STARTER_ENGAGE.get(), whir.voice.engage);
	}

	/** Forgets every voice, for when the player leaves a world: the sound engine has already dropped them. */
	public static void clear() {
		PLAYING.clear();
	}

	/** The voice fades in from nothing, which the sound engine would otherwise skip as inaudible. */
	@Override
	public boolean canStartSilent() {
		return true;
	}

	/** The sound engine asks for the audio here instead of reading a file. */
	@Override
	public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
		return CompletableFuture.completedFuture(new Stream(synth));
	}

	@Override
	public void tick() {
		if (starter.isRemoved()) {
			finish();
			return;
		}
		boolean turning = update();
		if (meshed && !turning)
			oneShot(starter, CESounds.STARTER_RELEASE.get(), voice.release);
		meshed = turning;
		idle = turning ? 0 : idle + 1;
		if (idle > WIND_DOWN_TICKS)
			finish();
	}

	/** Tells the synthesizer what it is cranking; returns whether the pinion is in mesh. */
	private boolean update() {
		// Read each tick, so a changed setting is heard on the next one
		volume = CEClientConfig.starterVolume();
		boolean heard = near(starter.getBlockPos());
		boolean turning = starter.isTurning() && heard;
		int cylinders = 4;
		boolean diesel = false;
		boolean caught = false;
		BlockPos primary = starter.primaryPos();
		if (primary != null && starter.getLevel() != null
			&& starter.getLevel()
				.getBlockEntity(primary) instanceof CrankshaftBlockEntity crank) {
			EngineSummary summary = crank.summary();
			if (summary != null) {
				caught = summary.state() == EngineState.RUNNING || summary.state() == EngineState.OVERLOADED;
				if (summary.cylinders() > 0)
					cylinders = summary.cylinders();
				diesel = summary.sound() != null && summary.sound()
					.compression();
			}
		}
		// The starter sets the crank's speed while it turns it, steadier than the engine's own report. The level stays up
		// after letting go, so the motor is heard winding down
		synth.setCaught(caught);
		synth.set((float) starter.crankRpm(), cylinders, diesel, turning, heard ? LEVEL : 0);
		return turning;
	}

	private static void oneShot(StarterBlockEntity starter, SoundEvent sound, float volume) {
		Minecraft minecraft = Minecraft.getInstance();
		float setting = CEClientConfig.starterVolume();
		if (minecraft.level == null || !near(starter.getBlockPos()) || setting <= 0)
			return;
		minecraft.level.playLocalSound(starter.getBlockPos(), sound, SoundSource.BLOCKS, volume * setting,
			0.95f + 0.1f * minecraft.level.random.nextFloat(), false);
	}

	private void finish() {
		PLAYING.remove(starter, this);
		stop();
	}

	/** The synthesizer as the sound engine reads it: mono, 16 bit, a twentieth of a second at a time. */
	private static final class Stream implements AudioStream {

		private static final AudioFormat FORMAT = new AudioFormat(StarterSynth.SAMPLE_RATE, 16, 1, true, false);

		private final EngineNotePcm pcm;

		private Stream(StarterSynth synth) {
			this.pcm = new EngineNotePcm(synth::render, (StarterSynth.SAMPLE_RATE + 19) / 20);
		}

		@Override
		public AudioFormat getFormat() {
			return FORMAT;
		}

		@Override
		public ByteBuffer read(int size) {
			return pcm.read(size);
		}

		@Override
		public void close() {
		}
	}
}
