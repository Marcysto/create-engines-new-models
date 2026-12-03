package com.createengines.content.condenser;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.registry.CELang;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The shaft side of a Compression Condenser: it turns at the speed of its network, and while a refining column asks it to
 * compress (see {@link #demand}) it puts {@link #STRESS} on that network. The column decides what is made; this only reports
 * whether the shaft is turning fast enough ({@link #ready}) and carries the stress.
 */
public class CompressionCondenserBlockEntity extends KineticBlockEntity {

	/** Stress, SU per RPM, while it compresses (256 SU at 64 RPM). */
	public static final float STRESS = 4;
	/** Slowest shaft, RPM, that compresses at all. */
	public static final float MIN_RPM = 8;
	/** Ticks without a request after which it stops loading the shaft. */
	private static final int IDLE_AFTER = 20;

	private boolean working;
	/** Ticks since a column last asked. */
	private int idle = IDLE_AFTER + 1;

	public CompressionCondenserBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Turning fast enough, and not stopped by an overstressed network. */
	public boolean ready() {
		return !isOverStressed() && Math.abs(getSpeed()) >= MIN_RPM;
	}

	/** Whether it is loading the shaft now. */
	public boolean working() {
		return working;
	}

	/** Asked by a column each tick it has gas to condense; loads the shaft until the asking stops. */
	public void demand() {
		if (level == null)
			return;
		idle = 0;
		set(true);
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (idle <= IDLE_AFTER)
			idle++;
		if (working && idle > IDLE_AFTER)
			set(false);
	}

	private void set(boolean on) {
		if (working == on)
			return;
		working = on;
		if (hasNetwork())
			getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
		sendData();
	}

	@Override
	public float calculateStressApplied() {
		float impact = working ? STRESS : 0;
		lastStressApplied = impact;
		return impact;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.compression_condenser")
			.forGoggles(tooltip);
		boolean turning = ready();
		GoggleLines.add(CELang.translate(working ? "goggles.compression_condenser.working"
			: turning ? "goggles.compression_condenser.idle" : "goggles.compression_condenser.slow")
			.style(working ? ChatFormatting.AQUA : turning ? ChatFormatting.GRAY : ChatFormatting.RED), tooltip, 1);
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.compression_condenser.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}

	@Override
	protected void write(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putBoolean("Working", working);
	}

	@Override
	protected void read(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		working = tag.getBoolean("Working");
	}
}
