package com.createengines.content.airflow;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.GoggleLines;
import com.createengines.engine.topology.EngineMember;
import com.createengines.registry.CELang;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Hi-flow pipe (2.8): the dye of its casing, like any plain pipe, and what its run is doing for goggles, which the engine
 * tells it ({@code ManifoldReadings}). Nothing here feeds back into the engine.
 */
public class HiFlowManifoldBlockEntity extends ManifoldBlockEntity implements IHaveGoggleInformation, EngineMember {

	/** Which side of the cylinders' breathing has the less room. */
	public static final int BALANCED = 0, THIS_SIDE = 1, OTHER_SIDE = 2;
	/** Heat is shown and sent in steps of this many percent of what the pipe takes. */
	static final int HEAT_STEP = 5;

	/**
	 * What the engine says about this pipe's run.
	 * @param gain  percent more the run carries at high speed than a standard one
	 * @param loss  percent of its push the run loses standing, fading out with speed
	 * @param side  {@link #BALANCED}, {@link #THIS_SIDE} or {@link #OTHER_SIDE}
	 * @param heat  the run's exhaust heat as a percent of what this pipe takes, or -1 on an intake
	 */
	public record Reading(int gain, int loss, int side, int heat) {

		public Reading {
			if (heat >= 0)
				heat = Math.round(heat / (float) HEAT_STEP) * HEAT_STEP;
		}

		void write(CompoundTag tag) {
			tag.putIntArray("HiFlow", new int[] {gain, loss, side, heat});
		}

		static @Nullable Reading read(CompoundTag tag) {
			int[] values = tag.getIntArray("HiFlow");
			return values.length == 4 ? new Reading(values[0], values[1], values[2], values[3]) : null;
		}
	}

	private @Nullable Reading reading;

	public HiFlowManifoldBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** What the engine last said about this pipe's run, or null off an engine. */
	public @Nullable Reading reading() {
		return reading;
	}

	/** What the engine says now; sent to clients only when it changes. */
	public void reading(Reading next) {
		if (next.equals(reading))
			return;
		reading = next;
		sync();
	}

	@Override
	public void detachFromEngine() {
		if (reading == null)
			return;
		reading = null;
		sync();
	}

	private void sync() {
		if (level != null && !level.isClientSide)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		if (reading != null)
			reading.write(tag);
		return tag;
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		// Only an update from the server carries a reading; a save does not, so a reloaded pipe waits for its engine
		if (level != null && level.isClientSide)
			reading = Reading.read(tag);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean exhaust = getBlockState().getBlock() instanceof ExhaustManifoldBlock;
		CELang.translate(exhaust ? "goggles.hi_flow.exhaust" : "goggles.hi_flow.intake")
			.forGoggles(tooltip);
		if (reading == null)
			GoggleLines.add(CELang.translate("goggles.hi_flow.no_engine")
				.style(ChatFormatting.GRAY), tooltip, 1);
		else {
			GoggleLines.add(CELang.translate("goggles.hi_flow.gain", reading.gain)
				.style(ChatFormatting.AQUA), tooltip, 1);
			if (reading.loss > 0)
				GoggleLines.add(CELang.translate("goggles.hi_flow.loss", reading.loss)
					.style(ChatFormatting.GRAY), tooltip, 1);
			String side = switch (reading.side) {
				case THIS_SIDE -> exhaust ? "goggles.hi_flow.limit.exhaust" : "goggles.hi_flow.limit.intake";
				case OTHER_SIDE -> exhaust ? "goggles.hi_flow.limit.intake" : "goggles.hi_flow.limit.exhaust";
				default -> "goggles.hi_flow.limit.balanced";
			};
			GoggleLines.add(CELang.translate(side)
				.style(reading.side == BALANCED ? ChatFormatting.GREEN : ChatFormatting.GOLD), tooltip, 1);
			if (reading.heat >= 0)
				GoggleLines.add(CELang.translate(reading.heat > 100 ? "goggles.hi_flow.heat.over" : "goggles.hi_flow.heat",
					reading.heat)
					.style(reading.heat > 100 ? ChatFormatting.RED : ChatFormatting.GRAY), tooltip, 1);
		}
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.hi_flow.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		return true;
	}
}
