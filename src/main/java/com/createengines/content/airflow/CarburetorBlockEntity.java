package com.createengines.content.airflow;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.content.SavedNumbers;
import com.createengines.content.SentReading;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** What a {@link CarburetorBlock} shows on goggles: the breath it weighed and how far it moved each shot. The simulation does the mixing. */
public class CarburetorBlockEntity extends SensorBlockEntity {

	/** The mixture every shot is held to, as an equivalence ratio: 1.15 times balanced, and it cannot be set. */
	public static final double MIXTURE = 1.15;
	private static final float SHIFT_SHOWN = 0.02f;

	private boolean onEngine;
	private float charge;
	private float cut;
	private float added;
	private boolean refused;
	private boolean overrides;
	private final SentReading sent = new SentReading(MafSensorBlockEntity.SENT_STEP, MafSensorBlockEntity.SENT_STEP,
		MafSensorBlockEntity.SENT_STEP);

	public CarburetorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public boolean onEngine() {
		return onEngine;
	}

	/** What the engine saw this tick: see {@link MafSensorBlockEntity#reading}. */
	public void reading(float charge, float cut, float added, boolean refused, boolean overrides) {
		heard();
		if (!onEngine || refused != this.refused || overrides != this.overrides || sent.outOfDate(charge, cut, added))
			displayChanged();
		onEngine = true;
		this.charge = charge;
		this.cut = cut;
		this.added = added;
		this.refused = refused;
		this.overrides = overrides;
	}

	@Override
	protected void sent() {
		sent.sent(charge, cut, added);
	}

	@Override
	public void detachFromEngine() {
		if (!onEngine)
			return;
		onEngine = false;
		charge = 0;
		cut = 0;
		added = 0;
		refused = false;
		overrides = false;
		displayChanged();
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putBoolean("OnEngine", onEngine);
		tag.putFloat("Charge", charge);
		tag.putFloat("Cut", cut);
		tag.putFloat("Added", added);
		tag.putBoolean("Refused", refused);
		tag.putBoolean("Overrides", overrides);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		onEngine = tag.getBoolean("OnEngine");
		charge = SavedNumbers.read(tag, "Charge", 0);
		cut = SavedNumbers.read(tag, "Cut", 0);
		added = SavedNumbers.read(tag, "Added", 0);
		refused = tag.getBoolean("Refused");
		overrides = tag.getBoolean("Overrides");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.carburetor")
			.forGoggles(tooltip);
		if (!onEngine)
			GoggleLines.add(CELang.translate("goggles.sensor.no_engine")
				.style(ChatFormatting.RED), tooltip, 1);
		else {
			GoggleLines.add(CELang.translate("goggles.maf.charge", Math.round(charge * 100))
				.style(ChatFormatting.AQUA), tooltip, 1);
			if (cut >= SHIFT_SHOWN)
				GoggleLines.add(CELang.translate("goggles.maf.cutting", Math.round(cut * 100))
					.style(ChatFormatting.GOLD), tooltip, 1);
			else if (added >= SHIFT_SHOWN)
				GoggleLines.add(CELang.translate("goggles.maf.adding", Math.round(added * 100))
					.style(ChatFormatting.GREEN), tooltip, 1);
		}
		if (onEngine && refused)
			GoggleLines.add(CELang.translate("goggles.carburetor.refused")
				.style(ChatFormatting.RED), tooltip, 1);
		if (onEngine && overrides)
			GoggleLines.add(CELang.translate("goggles.carburetor.overrides")
				.style(ChatFormatting.GOLD), tooltip, 1);
		GoggleLines.add(CELang.translate("goggles.carburetor.mixture", Math.round(MIXTURE * 100))
			.style(ChatFormatting.DARK_AQUA), tooltip, 1);
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.carburetor.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		return true;
	}
}
