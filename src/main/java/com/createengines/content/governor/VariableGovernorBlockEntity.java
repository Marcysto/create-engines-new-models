package com.createengines.content.governor;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.engine.sim.Governor;
import com.createengines.registry.CELang;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The two speeds a {@link VariableGovernorBlock} moves between, a low idle and a high idle. The inherited speed dial is
 * the high idle; the redstone signal asks for a speed between the two (see {@link Governor#ranged}). Everything else,
 * the control loop and the comparator output included, is the Governor's.
 */
public class VariableGovernorBlockEntity extends GovernorBlockEntity {

	public static final int DEFAULT_LOW = 60;
	public static final int DEFAULT_HIGH = 160;
	private static final BehaviourType<ScrollValueBehaviour> LOW_TYPE = new BehaviourType<>("governed_low_idle");
	private static final String LOW_KEY = "IdleTarget";

	public ScrollValueBehaviour low;

	/** The signal the engine was last governed by, kept for the client's goggles. */
	private int heard;

	public VariableGovernorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		low = new GovernedSpeedBehaviour(CELang.translate("value.low_idle")
			.component(), this, new ValueBox(5), LOW_TYPE, DEFAULT_LOW) {
			/** Create sends a setting to the first box with the matching network id, and the high idle's is 0. */
			@Override
			public int netId() {
				return 1;
			}

			@Override
			public String getClipboardKey() {
				return LOW_KEY;
			}

			// A scroll value saves itself under one fixed key, so two on a block would overwrite each other
			@Override
			public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
				CompoundTag own = new CompoundTag();
				super.write(own, registries, clientPacket);
				nbt.put(LOW_KEY, own);
			}

			@Override
			public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
				if (nbt.contains(LOW_KEY))
					super.read(nbt.getCompound(LOW_KEY), registries, clientPacket);
			}
		};
		behaviours.add(low);
	}

	@Override
	protected String targetLabel() {
		return "value.high_idle";
	}

	@Override
	protected ValueBoxTransform targetBox() {
		return new ValueBox(11);
	}

	@Override
	protected int defaultTarget() {
		return DEFAULT_HIGH;
	}

	/** The low idle as set, RPM. It counts as no more than the high idle, but is not rewritten when it is above it. */
	public double lowIdle() {
		return Math.max(MIN_TARGET, low.getValue());
	}

	@Override
	public double governedSpeed() {
		return Governor.ranged(lowIdle(), target(), command());
	}

	/** With no signal it holds the low idle; any signal is what sets its speed, so nothing it asks then is turned down. */
	@Override
	public double speedWithoutRedstone() {
		return command() > 0 ? Double.MAX_VALUE : Governor.ranged(lowIdle(), target(), 0);
	}

	@Override
	public void reading(float rpm, float position, float held) {
		int command = command();
		if (command != heard) {
			heard = command;
			resend();
		}
		super.reading(rpm, position, held);
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putInt("Command", heard);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		heard = tag.getInt("Command");
	}

	@Override
	protected String title() {
		return "goggles.variable_governor";
	}

	@Override
	protected void settingLines(List<Component> tooltip, float held) {
		GoggleLines.add(CELang.translate("goggles.variable_governor.range",
			Math.round(Governor.ranged(lowIdle(), target(), 0)), Math.round(target()))
			.style(ChatFormatting.DARK_AQUA), tooltip, 1);
		if (held < 0)
			return;
		GoggleLines.add(CELang.translate("goggles.variable_governor.asked", heard, Math.round(held))
			.style(ChatFormatting.GREEN), tooltip, 1);
	}

	@Override
	protected LangBuilder hint() {
		return CELang.translate("goggles.variable_governor.hint");
	}
}
