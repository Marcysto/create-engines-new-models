package com.createengines.content.differential;

import java.util.List;
import java.util.Locale;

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
 * A {@link SteeringDifferentialBlock}'s shares. The two faces with neither a shaft nor the input behind them steer: the one
 * pointing up, south or east speeds up the output on the positive (east, up, south) side, the other the negative one, and
 * the two signals take from each other. The dial is how far a full signal goes. With no steering both outputs turn at the
 * input speed; a signal on the face opposite the input holds them there.
 */
public class SteeringDifferentialBlockEntity extends DifferentialBlockEntity {

	public static final int MIN_DIAL = 10;
	public static final int MAX_DIAL = (int) Math.round(DifferentialSplit.MAX_STEER * 100);
	public static final int DEFAULT_DIAL = 50;

	/** The net steering signal, -15 to 15; positive speeds up the positive output. */
	private int steer;

	public SteeringDifferentialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public int steering() {
		return steer;
	}

	/** The steering face that speeds up the positive output; its opposite speeds up the negative one. */
	public Direction positiveSteeringFace() {
		for (Direction.Axis axis : Direction.Axis.values())
			if (axis != input().getAxis() && axis != outputs())
				return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
		return input();
	}

	@Override
	protected boolean readSignals() {
		Direction face = positiveSteeringFace();
		int now = signalFrom(face) - signalFrom(face.getOpposite());
		boolean changed = now != steer;
		steer = now;
		return setSignalLocked(signalFrom(input().getOpposite()) > 0) || changed;
	}

	private int signalFrom(Direction face) {
		return Math.max(0, Math.min(15, level.getSignal(worldPosition.relative(face), face)));
	}

	@Override
	protected boolean readsLoads() {
		return false;
	}

	@Override
	protected Split freeSplit(double leftLoad, double rightLoad) {
		return DifferentialSplit.steer(steer, (lockDial == null ? DEFAULT_DIAL : lockDial.getValue()) / 100d);
	}

	/** Taken at once: a steering signal does not waver as loads do, and one step of it is meant. */
	@Override
	protected Split settle(Split current, Split wanted) {
		return wanted;
	}

	@Override
	public double bias() {
		return 0;
	}

	@Override
	protected String dialKey() {
		return "value.steering_differential_limit";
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
		GoggleLines.add(CELang.translate("goggles.steering_differential.limit",
			lockDial == null ? DEFAULT_DIAL : lockDial.getValue())
			.style(ChatFormatting.DARK_AQUA), tooltip, 1);
		Direction face = positiveSteeringFace();
		Direction side = Direction.fromAxisAndDirection(outputs(), Direction.AxisDirection.POSITIVE);
		for (boolean positive : new boolean[] {true, false})
			GoggleLines.add(CELang.translate("goggles.steering_differential.faces",
				direction(positive ? face : face.getOpposite()), direction(positive ? side : side.getOpposite()))
				.style(ChatFormatting.DARK_AQUA), tooltip, 1);
	}

	private static Component direction(Direction direction) {
		return CELang.translate("goggles.direction." + direction.getName()
			.toLowerCase(Locale.ROOT))
			.component();
	}

	@Override
	protected String titleKey() {
		return "goggles.steering_differential";
	}

	@Override
	protected String hintKey() {
		return "goggles.steering_differential.hint";
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		// Saved, so a reloaded one does not straighten for the moment before it reads its signals again
		tag.putInt("Steer", steer);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		steer = Math.max(-15, Math.min(15, tag.getInt("Steer")));
	}
}
