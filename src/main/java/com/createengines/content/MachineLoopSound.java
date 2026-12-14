package com.createengines.content;

import java.util.IdentityHashMap;
import java.util.Map;

import com.createengines.compat.sable.SableCompat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A seamless loop that follows a machine: one instance per source, faded in when the machine starts working, bent in
 * pitch and volume as its {@link LoopSource} says, and faded out and stopped when it winds down. Used for the whistle of
 * a spooling turbo, the whine of a supercharger, and an engine's valve gear and dry bearings. Client only; callers reach it from a client-side check, so a
 * dedicated server never loads this class.
 */
public final class MachineLoopSound extends AbstractTickableSoundInstance {

	private static final Map<Object, MachineLoopSound> PLAYING = new IdentityHashMap<>();
	private static final float FADE_IN = 0.1f;
	private static final float FADE_OUT = 0.08f;
	/** Below this the loop is wanted silent. */
	private static final float AUDIBLE = 0.02f;
	/** How often, in ticks, loops the sound engine dropped are forgotten. */
	private static final int PRUNE_TICKS = 200;
	/** Most loops alive at once: a field of dry engines gets the nearest few voices, not hundreds of sources. */
	private static final int MAX_LOOPS = 16;
	private static final VoiceBudget BUDGET = new VoiceBudget(MAX_LOOPS);
	private static long lastPrune;
	/** Whether a loop the sound engine refused has been logged; once is enough to find it. */
	private static boolean playFailed;
	private final Object owner;
	private final long startedAt;
	private final LoopSource source;
	private final float loudest;
	/** How far the loop has faded in, 0 (silent) to 1. */
	private float fade;
	/** The level and pitch the loop is at now, on their way to what the source asks for. */
	private float level;
	private float currentPitch;
	/** How far the loop has crossed over to its engine's note, which is carrying it, 0 to 1. */
	private float handover;
	/** The loop's Doppler shift, from how fast the machine and the listener close or part. */
	private final NoteDoppler doppler = new NoteDoppler();

	private MachineLoopSound(Object owner, BlockPos at, SoundEvent sound, float loudest, LoopSource source, long startedAt) {
		super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
		this.owner = owner;
		this.source = source;
		this.loudest = loudest;
		this.startedAt = startedAt;
		this.level = LoopSanity.finite(source.loopLevel(), 0, 1, 0);
		this.currentPitch = LoopSanity.finite(source.loopPitch(), 0.5f, 2f, 1f);
		looping = true;
		delay = 0;
		volume = 0;
		x = at.getX() + 0.5;
		y = at.getY() + 0.5;
		z = at.getZ() + 0.5;
	}

	/**
	 * Starts {@code owner}'s loop unless it is already going. An instance the sound engine declined to start (master
	 * volume at zero, no free channel) never ticks to finish itself, so a dead one is replaced.
	 */
	public static void ensurePlaying(Object owner, BlockPos at, SoundEvent sound, float loudest, LoopSource source) {
		if (source.loopVolume() <= 0)
			return;
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || !near(at))
			return;
		SoundManager sounds = minecraft.getSoundManager();
		long now = VoiceClock.now();
		if (now < lastPrune || now - lastPrune >= PRUNE_TICKS) {
			lastPrune = now;
			// Loops the sound engine dropped without ticking would otherwise keep their sources alive until the world is left
			PLAYING.values()
				.removeIf(loop -> {
					boolean dropped = VoiceClock.settled(now, loop.startedAt) && (loop.isStopped() || !stillPlaying(sounds, loop));
					if (dropped)
						BUDGET.finished(loop.owner, now);
					return dropped;
				});
			BUDGET.prune(now);
		}
		MachineLoopSound current = PLAYING.get(owner);
		// A new instance gets a moment to start; one the sound engine declined is only tried again after that, not every tick
		if (current != null && (!VoiceClock.settled(now, current.startedAt) || !current.isStopped() && stillPlaying(sounds, current)))
			return;
		// A replaced instance the sound engine dropped counts as finished, so a flapping source rests between starts
		if (current != null)
			BUDGET.finished(owner, now);
		if (!BUDGET.tryStart(owner, now, PLAYING.size() - (PLAYING.containsKey(owner) ? 1 : 0)))
			return;
		MachineLoopSound loop = new MachineLoopSound(owner, at, sound, loudest, source, now);
		PLAYING.put(owner, loop);
		try {
			sounds.play(loop);
		} catch (RuntimeException e) {
			// Sound trouble must never take the game tick down with it, but it is said once, not swallowed
			PLAYING.remove(owner, loop);
			BUDGET.finished(owner, now);
			if (!playFailed) {
				playFailed = true;
				com.mojang.logging.LogUtils.getLogger()
					.warn("A machine loop could not be played; further failures are not logged", e);
			}
		}
	}

	/**
	 * Whether the sound engine still has {@code sound}. Every sound of ours that is started again once it has gone must ask
	 * here, not the sound manager: on a moving structure the manager knows the sound only by Sable's wrapper, so asked
	 * directly it always says no, and a new copy would start on top of the old one again and again.
	 */
	public static boolean stillPlaying(SoundManager sounds, SoundInstance sound) {
		return sounds.isActive((SoundInstance) SableCompat.playedAs(sound));
	}

	private static boolean near(BlockPos at) {
		Player player = Minecraft.getInstance().player;
		return player != null && LoopSanity.inRange(player.distanceToSqr(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5));
	}

	private static boolean near(double x, double y, double z) {
		Player player = Minecraft.getInstance().player;
		return player != null && LoopSanity.inRange(player.distanceToSqr(x, y, z));
	}

	/** Forgets every loop, for when the player leaves a world: the sound engine has already dropped them, and the map would keep their sources alive. */
	public static void clear() {
		PLAYING.clear();
		BUDGET.clear();
	}

	/** The loop fades in from nothing, which the sound engine would otherwise skip as inaudible. */
	@Override
	public boolean canStartSilent() {
		return true;
	}

	@Override
	public void tick() {
		if (source.isRemoved()) {
			finish();
			return;
		}
		float wanted = LoopSanity.finite(source.loopLevel(), 0, 1, 0);
		// A spinning part keeps turning after it is let go: it is working while it is asked to, and, for a source that
		// coasts, until its own spin has run down. Out of earshot it is not worth a channel.
		boolean working = near(x, y, z) && (wanted > AUDIBLE || source.loopCoasts() && level > AUDIBLE);
		fade = Mth.clamp(fade + (working ? FADE_IN : -FADE_OUT), 0, 1);
		if (fade <= 0 && !working) {
			finish();
			return;
		}
		level += (wanted - level) * (wanted > level ? source.loopSpinUp() : source.loopSpinDown());
		float wantedPitch = LoopSanity.finite(source.loopPitch(), 0.5f, 2f, 1f);
		currentPitch += (wantedPitch - currentPitch) * (wantedPitch > currentPitch ? source.loopSpinUp() : source.loopSpinDown());
		Vec3 at = source.loopAt();
		if (at != null) {
			x = at.x;
			y = at.y;
			z = at.z;
		}
		handover = NoteHandover.step(handover, EngineNoteSound.carries(source));
		if (handover >= 1) {
			// The note has it now. Not counted as finished, so it may start again the moment the note lets it go
			PLAYING.remove(owner, this);
			stop();
			return;
		}
		volume = loudest * source.loopVolume() * level * fade * NoteHandover.roomGain(handover);
		Minecraft minecraft = Minecraft.getInstance();
		pitch = Mth.clamp(currentPitch * doppler.step(EngineNoteSound.heardFrom(minecraft.level, new Vec3(x, y, z))), 0.5f, 2f);
		SoundProbe.level(getLocation().getPath(), this, volume, pitch);
	}

	private void finish() {
		if (PLAYING.remove(owner, this)) {
			BUDGET.finished(owner, VoiceClock.now());
		}
		stop();
	}
}
