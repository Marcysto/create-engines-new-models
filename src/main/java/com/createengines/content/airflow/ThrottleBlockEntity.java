package com.createengines.content.airflow;

import java.util.List;

import com.createengines.config.CEConfig;
import com.createengines.engine.Signals;
import com.createengines.engine.sim.Throttle;
import com.createengines.content.GoggleLines;
import com.createengines.registry.CELang;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The valve of a {@link ThrottleBlock}. It holds the idle stop (how far open it sits with no signal) and the wide-open
 * bore (how far open a full signal takes it, 100% being the plain intake and more a bigger bore than the intake would
 * give on its own), and works out how open it is right now; the engine reads that every tick.
 */
public class ThrottleBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

	/** The idle stop is set in steps of this many percent, from one step to fully open. */
	public static final int IDLE_STEP = 5;
	public static final int MIN_IDLE = 1;
	public static final int MAX_IDLE = 20;
	public static final int DEFAULT_IDLE = 4;
	/** The wide-open bore is set in steps of this many percent, from the plain intake (100%) to {@link Throttle#MAX_WIDE_OPEN}. */
	public static final int WIDE_STEP = 5;
	public static final int MIN_WIDE = 100 / WIDE_STEP;
	public static final int MAX_WIDE = (int) Math.round(Throttle.MAX_WIDE_OPEN * 100 / WIDE_STEP);

	/** Smallest idle stop the value box offers, in {@link #IDLE_STEP}s: {@link #MIN_IDLE} unless the config raises it. */
	public static int minIdle() {
		return Math.max(MIN_IDLE, Math.min(MAX_IDLE, configSteps(CEConfig.THROTTLE_IDLE_MIN, MIN_IDLE, IDLE_STEP)));
	}

	/** Largest idle stop the value box offers, in {@link #IDLE_STEP}s: {@link #MAX_IDLE} unless the config lowers it. */
	public static int maxIdle() {
		return Math.max(minIdle(), Math.min(MAX_IDLE, configSteps(CEConfig.THROTTLE_IDLE_MAX, MAX_IDLE, IDLE_STEP)));
	}

	/** Smallest wide-open bore the value box offers, in {@link #WIDE_STEP}s: {@link #MIN_WIDE} (the plain intake) unless the config lowers it. */
	public static int minWide() {
		return Math.max(1, Math.min(MIN_WIDE, configSteps(CEConfig.THROTTLE_WIDE_MIN, MIN_WIDE, WIDE_STEP)));
	}

	/** Largest wide-open bore the value box offers, in {@link #WIDE_STEP}s: {@link #MAX_WIDE} unless the config lowers it. */
	public static int maxWide() {
		return Math.max(minWide(), Math.min(MAX_WIDE, configSteps(CEConfig.THROTTLE_WIDE_MAX, MAX_WIDE, WIDE_STEP)));
	}

	/** A percent setting as dial steps, or the shipped default if the config has not loaded (a client before it joins). */
	private static int configSteps(ModConfigSpec.IntValue setting, int fallback, int step) {
		try {
			return Math.round(setting.get() / (float) step);
		} catch (IllegalStateException notLoaded) {
			return fallback;
		}
	}

	private static final BehaviourType<ScrollValueBehaviour> IDLE_TYPE = new BehaviourType<>("throttle_idle");
	private static final BehaviourType<ScrollValueBehaviour> WIDE_TYPE = new BehaviourType<>("throttle_wide");
	private static final String WIDE_KEY = "WideBore";

	public ScrollValueBehaviour idle;
	public ScrollValueBehaviour wide;

	public ThrottleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		idle = new ScrollValueBehaviour(CELang.translate("value.throttle_idle")
			.component(), this, new ValueBox(ThrottleDials.IDLE_HEIGHT)) {
			@Override
			public BehaviourType<?> getType() {
				return IDLE_TYPE;
			}
		};
		idle.between(minIdle(), maxIdle());
		idle.value = Math.max(minIdle(), Math.min(maxIdle(), DEFAULT_IDLE));
		idle.withFormatter(v -> v * IDLE_STEP + "%");
		behaviours.add(idle);

		wide = new ScrollValueBehaviour(CELang.translate("value.throttle_wide")
			.component(), this, new ValueBox(ThrottleDials.WIDE_HEIGHT)) {
			@Override
			public BehaviourType<?> getType() {
				return WIDE_TYPE;
			}

			/** Create sends a setting to the first box with the matching network id; both said 0, so the bore dial set the idle stop. */
			@Override
			public int netId() {
				return 1;
			}

			@Override
			public String getClipboardKey() {
				return WIDE_KEY;
			}

			// A scroll value saves itself under one fixed key, so two on a block overwrite each other: the idle stop would
			// come back as the bore's value and the valve would sit wide open whatever the dial or the signal said
			@Override
			public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
				CompoundTag own = new CompoundTag();
				super.write(own, registries, clientPacket);
				nbt.put(WIDE_KEY, own);
			}

			@Override
			public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
				if (nbt.contains(WIDE_KEY))
					super.read(nbt.getCompound(WIDE_KEY), registries, clientPacket);
			}
		};
		wide.between(minWide(), maxWide());
		wide.value = MIN_WIDE;
		wide.withFormatter(v -> v * WIDE_STEP + "%");
		behaviours.add(wide);
	}

	/** How far the valve opens at full signal, as a multiple of the plain intake: 1, or more for a bigger bore. */
	public double wideFraction() {
		return Math.max(minWide(), Math.min(maxWide(), wide.getValue())) * WIDE_STEP / 100d;
	}

	/** How far open the valve rests with no signal: 0.05 (a crack) to 1 (no throttling at all). */
	public double idleFraction() {
		return Math.max(minIdle(), Math.min(maxIdle(), idle.getValue())) * IDLE_STEP / 100d;
	}

	/** How far open the valve is now, from the idle stop at no signal to 1 at full redstone strength. */
	public double opening() {
		return Throttle.opening(idleFraction(), wideFraction(), level == null ? 0 : Signals.bestNeighbour(level, worldPosition));
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.throttle")
			.forGoggles(tooltip);
		GoggleLines.add(CELang.translate("goggles.throttle.open", Math.round(opening() * 100))
			.style(ChatFormatting.AQUA), tooltip, 1);
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.throttle.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		return true;
	}

	/**
	 * A value box on any face that no pipe leaves through. It sits on the housing (12 sixteenths out, where the outline
	 * is), not on the block's face 4 sixteenths beyond it: Create counts a hit by distance from the cursor to the box,
	 * and a cursor on the outline was always 4 sixteenths short, so the dials could hardly be hit.
	 */
	private static class ValueBox extends ValueBoxTransform.Sided {

		private final double height;

		ValueBox(double height) {
			this.height = height;
		}

		@Override
		protected Vec3 getSouthLocation() {
			return VecHelper.voxelSpace(8, height, ThrottleDials.HOUSING);
		}

		@Override
		protected boolean isSideActive(BlockState state, Direction direction) {
			return !state.getValue(ManifoldBlock.CONNECTIONS.get(direction));
		}
	}
}
