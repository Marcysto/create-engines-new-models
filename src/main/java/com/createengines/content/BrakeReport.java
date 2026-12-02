package com.createengines.content;

import java.util.List;

import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * What a brake block shows of its work, kept by either kind: the signal on it, how hard it brakes and the stress the
 * braking engine puts on its network. The engine reports it every tick; the client is told at most every half second.
 */
public final class BrakeReport {

	private static final int SYNC_INTERVAL = 10;

	private int signal;
	private float strength;
	private float stress;
	private long sentAt = Long.MIN_VALUE / 2;
	private boolean unsent;

	/** Takes a reading, and says whether it differs from the last one by enough to show. */
	public boolean read(int signal, float strength, float stress) {
		boolean changed = signal != this.signal || Math.abs(strength - this.strength) >= 0.01f
			|| Math.round(stress) != Math.round(this.stress);
		this.signal = signal;
		this.strength = strength;
		this.stress = stress;
		return changed;
	}

	/** Whether the client should be told now: something has changed and it has not just been told. */
	public boolean due(boolean changed, long time) {
		unsent |= changed;
		if (!unsent || time - sentAt < SYNC_INTERVAL && time >= sentAt)
			return false;
		unsent = false;
		sentAt = time;
		return true;
	}

	/** Forgets the engine's readings, and says whether there were any. */
	public boolean clear() {
		return read(0, 0, 0);
	}

	public int signal() {
		return signal;
	}

	public float strength() {
		return strength;
	}

	public float stress() {
		return stress;
	}

	public void write(CompoundTag tag) {
		tag.putInt("BrakeSignal", signal);
		tag.putFloat("BrakeStrength", strength);
		tag.putFloat("BrakeStress", stress);
	}

	public void load(CompoundTag tag) {
		signal = tag.getInt("BrakeSignal");
		strength = SavedNumbers.read(tag, "BrakeStrength", 0);
		stress = SavedNumbers.read(tag, "BrakeStress", 0);
	}

	/** The goggle lines of a brake that is on: how hard, and the load it takes. */
	public void lines(List<Component> tooltip) {
		GoggleLines.add(CELang.translate("goggles.brake.braking", Math.round(strength * 100))
			.style(ChatFormatting.GOLD), tooltip, 1);
		if (stress >= 0.5f)
			GoggleLines.add(CELang.translate("goggles.brake.stress", Math.round(stress))
				.style(ChatFormatting.AQUA), tooltip, 1);
		else
			GoggleLines.add(CELang.translate("goggles.brake.coasting")
				.style(ChatFormatting.GRAY), tooltip, 1);
	}
}
