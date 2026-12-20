package com.createengines.content.differential;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.engine.sim.DifferentialSplit;
import com.createengines.engine.sim.DifferentialSplit.Split;
import com.createengines.registry.CELang;

import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A {@link TorsenDifferentialBlock}'s shares. Its dial is the bias ratio (the most torque the grippy side may carry over the
 * slipping one, in tenths: 15 is 1.5 to 1), and the bias follows the loads by {@link DifferentialSplit#torsen}, and what it holds the sides to is how fast
 * their wheels roll along the ground, so a corner is let through. Everything else
 * (the looks, the redstone lock, the comparator, saving) is the {@link DifferentialBlockEntity}'s.
 */
public class TorsenDifferentialBlockEntity extends DifferentialBlockEntity {

	public static final int MIN_DIAL = (int) Math.round(DifferentialSplit.MIN_TBR * 10);
	public static final int MAX_DIAL = (int) Math.round(DifferentialSplit.MAX_TBR * 10);
	public static final int DEFAULT_DIAL = 30;
	public static final int MAX_PRELOAD = (int) DifferentialSplit.MAX_PRELOAD;

	private static final BehaviourType<ScrollValueBehaviour> PRELOAD_TYPE = new BehaviourType<>("torsen_preload");

	/** The preload, 0 (default: none) to {@link #MAX_PRELOAD}, in stress per RPM: what the gear set carries on each side before it senses a load. */
	public ScrollValueBehaviour preloadDial;

	/** The bias the last look found, for goggles; 1 until it has looked. */
	private double sensed = 1;

	public TorsenDifferentialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		preloadDial = new SecondDial(CELang.translate("value.torsen_preload")
			.component(), this, new DifferentialValueBox(4.5), PRELOAD_TYPE, "PreloadDial");
		preloadDial.between(0, MAX_PRELOAD);
		preloadDial.value = 0;
		preloadDial.withCallback(v -> look());
		behaviours.add(preloadDial);
	}

	@Override
	protected double dialHeight() {
		return 11.5;
	}

	/** The preload the second dial sets, stress per RPM. */
	public double preload() {
		return preloadDial == null ? 0 : preloadDial.getValue();
	}

	/** The bias ratio the dial sets. */
	public double biasRatio() {
		return (lockDial == null ? DEFAULT_DIAL : lockDial.getValue()) / 10d;
	}

	@Override
	public double bias() {
		return sensed;
	}

	@Override
	protected Split freeSplit(DifferentialLoads.Loads loads) {
		double now = DifferentialSplit.torsenBias(loads.left(), loads.right(), biasRatio(), preload());
		if (Math.abs(now - sensed) >= 0.01) {
			sensed = now;
			sendData();
		}
		return DifferentialSplit.torsen(loads.left(), loads.right(), biasRatio(), preload(), loads.groundLeft(),
			loads.groundRight());
	}

	@Override
	protected String dialKey() {
		return "value.torsen_differential_ratio";
	}

	@Override
	protected int dialMin() {
		return MIN_DIAL;
	}

	@Override
	protected int dialMax() {
		return MAX_DIAL;
	}

	@Override
	protected int dialDefault() {
		return DEFAULT_DIAL;
	}

	@Override
	protected String dialText(int value) {
		return (value / 10) + "." + (value % 10) + ":1";
	}

	@Override
	protected void addDialLine(List<Component> tooltip) {
		GoggleLines.add(CELang.translate("goggles.torsen_differential.ratio", String.format("%.1f", biasRatio()),
			Math.round(sensed * 100)).style(ChatFormatting.DARK_AQUA), tooltip, 1);
		if (preload() > 0)
			GoggleLines.add(CELang.translate("goggles.torsen_differential.preload", (int) preload())
				.style(ChatFormatting.DARK_AQUA), tooltip, 1);
	}

	@Override
	protected String titleKey() {
		return "goggles.torsen_differential";
	}

	@Override
	protected String hintKey() {
		return "goggles.torsen_differential.hint";
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putDouble("Sensed", sensed);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		double saved = tag.contains("Sensed") ? tag.getDouble("Sensed") : 1;
		sensed = Double.isFinite(saved) ? Math.max(0, Math.min(1, saved)) : 1;
	}
}
