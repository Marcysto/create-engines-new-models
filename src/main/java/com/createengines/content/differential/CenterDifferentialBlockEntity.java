package com.createengines.content.differential;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.engine.sim.DifferentialSplit;
import com.createengines.engine.sim.DifferentialSplit.Split;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A {@link CenterDifferentialBlock}'s shares: side A is the front output, side B the rear one. Its one dial is the share
 * of the torque the front gets, 30 to 70%, and it has no lock dial: a viscous coupling locks it harder the faster the
 * two differ ({@link DifferentialSplit#viscous}).
 */
public class CenterDifferentialBlockEntity extends DifferentialBlockEntity {

	public static final int MIN_DIAL = (int) Math.round(DifferentialSplit.MIN_TO_LEFT * 100);
	public static final int MAX_DIAL = (int) Math.round(DifferentialSplit.MAX_TO_LEFT * 100);
	public static final int DEFAULT_DIAL = 50;

	/** How far the coupling had locked at the last look. */
	private double coupled;

	public CenterDifferentialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public Direction outputA() {
		return getBlockState().getBlock() instanceof CenterDifferentialBlock block ? block.sideOutput(getBlockState())
			: super.outputA();
	}

	@Override
	public Direction outputB() {
		return input().getOpposite();
	}

	/** The rear shaft runs straight through, so it turns as the input does. */
	@Override
	protected float turn(Direction output) {
		return output == outputB() ? 1 : super.turn(output);
	}

	private int toFront() {
		return lockDial == null ? DEFAULT_DIAL : lockDial.getValue();
	}

	@Override
	public double bias() {
		return coupled;
	}

	@Override
	protected Split freeSplit(double frontLoad, double rearLoad) {
		double now = DifferentialSplit.viscousBias(frontLoad, rearLoad, toFront() / 100d);
		if (Math.abs(now - coupled) >= 0.01) {
			coupled = now;
			sendData();
		}
		return DifferentialSplit.viscous(frontLoad, rearLoad, toFront() / 100d);
	}

	@Override
	protected String dialKey() {
		return "value.torque_split";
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
	protected void addDialLine(List<Component> tooltip) {
		GoggleLines.add(CELang.translate("goggles.center_differential.split", toFront(), 100 - toFront(),
			Math.round(coupled * 100)).style(ChatFormatting.DARK_AQUA), tooltip, 1);
	}

	@Override
	protected String titleKey() {
		return "goggles.center_differential";
	}

	@Override
	protected String hintKey() {
		return "goggles.center_differential.hint";
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putDouble("Coupled", coupled);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		double saved = tag.getDouble("Coupled");
		coupled = Double.isFinite(saved) ? Math.max(0, Math.min(1, saved)) : 0;
	}
}
