package com.createengines.content.differential;

import java.util.List;

import com.createengines.advancement.Operators;
import com.createengines.content.GoggleLines;
import com.createengines.engine.FlickerBudget;
import com.createengines.engine.Signals;
import com.createengines.engine.sim.DifferentialSplit;
import com.createengines.engine.sim.DifferentialSplit.Split;
import com.createengines.registry.CELang;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.transmission.SplitShaftBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.ticks.TickPriority;

/**
 * A {@link DifferentialBlock}'s shares, and the speed modifier each output face gets from them. Every half second it reads
 * each side's load from the network ({@link DifferentialLoads}) and moves the shares as {@link DifferentialSplit} says,
 * detaching and re-adding itself as the Transmission does for a shift, so the rest of the network stays in one piece.
 * <p>
 * The dial sets how near a locked one it is: 0% open, 100% locked. A redstone signal on any face locks it, and so does an
 * output geared back round to the other. The comparator reads how far the sides would differ unlocked, so a comparator
 * wired back into the lock holds rather than flickering on and off.
 */
public class DifferentialBlockEntity extends SplitShaftBlockEntity {

	/** Ticks between looks at the loads. */
	private static final int LOOK_INTERVAL = 4;

	/** The shares of the negative ({@code left}) and positive ({@code right}) output faces. */
	public record Shares(double left, double right) {
	}

	public ScrollValueBehaviour lockDial;

	private Split split = Split.EVEN;
	/** The split the dial alone would give, lock or no lock: what the comparator reads. */
	private Split free = Split.EVEN;
	private boolean signalLocked;
	private boolean tied;
	private int signal;
	private int lookTicks;
	/** Offroad wheel mounts found by the last look: watched every tick, as a wheel can leave and regain the ground between looks. */
	private java.util.List<com.simibubi.create.content.kinetics.base.KineticBlockEntity> mounts = java.util.List.of();
	/** What the last look read from the network, in words, for goggles while sneaking. */

	public DifferentialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		lockDial = new ScrollValueBehaviour(CELang.translate(dialKey())
			.component(), this, new DifferentialValueBox(dialHeight())) {
			@Override
			public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
				Operators.record(getWorld(), getPos(), player);
				super.setValueSettings(player, settings, ctrlDown);
			}
		};
		lockDial.between(dialMin(), dialMax());
		lockDial.value = dialDefault();
		lockDial.withFormatter(this::dialText);
		lockDial.withCallback(v -> look());
		behaviours.add(lockDial);
	}

	/** The dial's name in the language file; a torque-sensing differential's dial is something else. */
	protected String dialKey() {
		return "value.differential_lock";
	}

	protected int dialMin() {
		return 0;
	}

	protected int dialMax() {
		return 100;
	}

	protected int dialDefault() {
		return 0;
	}

	/** How high on its face the dial sits, in pixels. */
	protected double dialHeight() {
		return 8;
	}

	protected String dialText(int value) {
		return value + "%";
	}

	/** The split this differential gives for these two loads before any redstone lock: the dial's bias on an open one. */
	protected Split freeSplit(double leftLoad, double rightLoad) {
		return DifferentialSplit.split(leftLoad, rightLoad, bias());
	}

	/**
	 * The split for what the last look read: by the loads, and while a moving structure carries the wheels, by how fast each side's
	 * wheels roll along the ground (see {@link DifferentialSplit#split(double, double, double, double, double)}).
	 */
	private Split freeSplit(DifferentialLoads.Loads loads) {
		if (!followsGround())
			return freeSplit(loads.left(), loads.right());
		return DifferentialSplit.split(loads.left(), loads.right(), bias(), loads.groundLeft(), loads.groundRight());
	}

	/** Whether a corner changes the split: for the sides of an axle, as a car's differential does; not a centre differential's. */
	protected boolean followsGround() {
		return true;
	}

	/** The goggle line for the dial's setting. */
	protected void addDialLine(List<Component> tooltip) {
		GoggleLines.add(CELang.translate("goggles.differential.lock", lockDial == null ? 0 : lockDial.getValue())
			.style(ChatFormatting.DARK_AQUA), tooltip, 1);
	}

	public Direction input() {
		return getBlockState().getValue(DirectionalAxisKineticBlock.FACING);
	}

	public Direction.Axis outputs() {
		return ((IRotate) getBlockState().getBlock()).getRotationAxis(getBlockState());
	}

	/** The face that gets the {@code left} share. */
	public Direction outputA() {
		return Direction.get(Direction.AxisDirection.NEGATIVE, outputs());
	}

	/** The face that gets the {@code right} share. */
	public Direction outputB() {
		return Direction.get(Direction.AxisDirection.POSITIVE, outputs());
	}

	/** Which way an output turns against the input: as a gearbox turns its output on the positive side. */
	protected float turn(Direction output) {
		return input().getAxisDirection() == Direction.AxisDirection.POSITIVE ? -1 : 1;
	}

	/**
	 * The split turned at: the one the loads chose, held to what Create allows at the input's speed now. Held here and not
	 * only at a look, as a change of input speed goes straight through to the outputs before the next one.
	 */
	private Split turning() {
		return DifferentialSplit.capped(split, ceiling());
	}

	private double ceiling() {
		return DifferentialSplit.ceiling(getTheoreticalSpeed(), AllConfigs.server().kinetics.maxRotationSpeed.get());
	}

	public Shares shares() {
		Split now = turning();
		return new Shares(now.left(), now.right());
	}

	/** The speed one side turns at, RPM and unsigned: 0 for a side nothing passes to. */
	public float sideRpm(Direction.AxisDirection side) {
		return Math.abs(getSpeed() * getRotationSpeedModifier(Direction.get(side, outputs())));
	}

	/** 0 open, 1 locked, from the dial. */
	public double bias() {
		return lockDial == null ? 0 : lockDial.getValue() / 100d;
	}

	public boolean isLocked() {
		return signalLocked || tied || bias() >= 1;
	}

	public int comparatorSignal() {
		return signal;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		for (int i = 0; i < mounts.size(); i++)
			OffroadWheel.airborne(mounts.get(i));
		if (++lookTicks < LOOK_INTERVAL)
			return;
		lookTicks = 0;
		look();
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		updateLock();
	}

	/** Reads the signals around it; any strength locks. */
	public void updateLock() {
		if (level == null || level.isClientSide || !Signals.neighboursLoaded(level, worldPosition))
			return;
		boolean now = Signals.bestNeighbour(level, worldPosition) > 0;
		if (now == signalLocked)
			return;
		signalLocked = now;
		sendData();
		look();
	}

	/** Reads the loads and moves the shares if they should move. */
	void look() {
		if (level == null || level.isClientSide)
			return;
		if (!hasSource() || getSourceFacing() != input()) {
			publishSignal(0);
			// Nothing passes, so there are no shares to keep: start level next time, or outputs geared together meanwhile
			// would be started uneven and Create would break one
			if (!split.equals(Split.EVEN)) {
				split = Split.EVEN;
				setChanged();
				sendData();
			}
			return;
		}
		// The loop that held it level may be gone, and level loads would never ask it to move and find out
		if (tied && !DifferentialLoads.tied(this)) {
			tied = false;
			sendData();
		}
		DifferentialLoads.Loads loads = DifferentialLoads.read(this);
		mounts = loads.mounts();
		free = freeSplit(loads);
		publishSignal(DifferentialSplit.signal(free.slip()));
		Split wanted = signalLocked ? Split.EVEN : DifferentialSplit.capped(free, ceiling());
		Split now = turning();
		Split next = DifferentialSplit.settle(now, wanted);
		if (next.equals(now))
			return;
		// Leaving even is only safe while nothing gears the outputs back together
		if (split.equals(Split.EVEN)) {
			boolean nowTied = DifferentialLoads.tied(this);
			if (nowTied != tied) {
				tied = nowTied;
				sendData();
			}
			if (tied)
				return;
		}
		if (FlickerBudget.busy(this))
			return;
		RotationPropagator.handleRemoved(level, worldPosition, this);
		split = next;
		setChanged();
		sendData();
		level.scheduleTick(worldPosition, getBlockState().getBlock(), 0, TickPriority.EXTREMELY_HIGH);
	}

	private void publishSignal(int now) {
		if (now == signal)
			return;
		signal = now;
		level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
	}

	/**
	 * Driven at its input: each output its share, both turning the same way (as a gearbox turns its output on the
	 * positive side). Driven through an output instead, nothing passes: it is not a summing differential.
	 */
	@Override
	public float getRotationSpeedModifier(Direction face) {
		Direction in = input();
		if (!hasSource() || getSourceFacing() != in)
			return hasSource() && face == getSourceFacing() ? 1 : 0;
		if (face == in)
			return 1;
		if (face == outputA())
			return turn(face) * (float) turning().left();
		return face == outputB() ? turn(face) * (float) turning().right() : 0;
	}

	@Override
	public float calculateStressApplied() {
		lastStressApplied = 0;
		return 0;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putDouble("LeftShare", split.left());
		tag.putDouble("RightShare", split.right());
		tag.putInt("Signal", signal);
		// Saved, so a reloaded locked differential does not unlock for the moment before it reads its signal again
		tag.putBoolean("SignalLocked", signalLocked);
		tag.putBoolean("Tied", tied);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		split = tag.contains("LeftShare")
			? new Split(DifferentialSplit.share(tag.getDouble("LeftShare")), DifferentialSplit.share(tag.getDouble("RightShare")))
			: Split.EVEN;
		signal = Math.max(0, Math.min(15, tag.getInt("Signal")));
		signalLocked = tag.getBoolean("SignalLocked");
		tied = tag.getBoolean("Tied");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate(titleKey())
			.forGoggles(tooltip);
		Shares turning = shares();
		GoggleLines.add(CELang.translate("goggles.differential.shares", percent(turning.left()), percent(turning.right()))
			.style(ChatFormatting.AQUA), tooltip, 1);
		if (signalLocked)
			GoggleLines.add(CELang.translate("goggles.differential.locked")
				.style(ChatFormatting.GOLD), tooltip, 1);
		else if (tied)
			GoggleLines.add(CELang.translate("goggles.differential.tied")
				.style(ChatFormatting.GOLD), tooltip, 1);
		else
			addDialLine(tooltip);
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate(hintKey())
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}

	protected String hintKey() {
		return "goggles.differential.hint";
	}

	/** The goggle title. */
	protected String titleKey() {
		return "goggles.differential";
	}

	private static long percent(double share) {
		return Math.round(share * 100);
	}
}
