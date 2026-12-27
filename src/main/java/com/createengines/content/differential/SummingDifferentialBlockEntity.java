package com.createengines.content.differential;

import java.util.List;

import com.createengines.advancement.Operators;
import com.createengines.content.GoggleLines;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.crankshaft.OutsideLoadSource;
import com.createengines.engine.FlickerBudget;
import com.createengines.engine.LoadedBlocks;
import com.createengines.engine.sim.DifferentialSum;
import com.createengines.registry.CELang;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The source of a summing differential's output: it turns at the mean of the two inputs at its sides (crankshafts, or any
 * other shaft or kinetic block, which gives its speed and what its network can spare), weighted by the torque dial
 * ({@link DifferentialSum}), and offers what the weaker side can carry. What its network asks is shared back to the two
 * sides as a load on each, half the output's torque, so an engine carries it as it would an alternator and a plain input's
 * network is stressed by it ({@link PlainDraw}).
 * <p>
 * It does not join the engines' networks: only its output face has a shaft. An engine with nothing else on its crank has
 * only this to carry. A side gives only what its line is not already using ({@link SideSupply}).
 */
public class SummingDifferentialBlockEntity extends GeneratingKineticBlockEntity implements OutsideLoadSource {

	private static final BehaviourType<ScrollValueBehaviour> BIAS_TYPE = new BehaviourType<>("summing_bias");
	private static final BehaviourType<ScrollValueBehaviour> CLUTCH_TYPE = new BehaviourType<>("summing_clutch");

	/** Ticks between looks at the engines. */
	private static final int LOOK_INTERVAL = 10;
	/** The least change of the output speed worth sending, as a share of the speed last sent. */
	private static final float DEADBAND = 0.04f;

	private float speed;
	private float capacity;
	private float shownA;
	private float shownB;
	/** Each engine's share of the output's torque as last handed out (0 to 1), for goggles and Display Links. */
	private float shareShownA = 0.5f;
	private float shareShownB = 0.5f;
	private DifferentialSum.Dropped dropped = DifferentialSum.Dropped.NONE;
	/** What clients were last sent, so a look that changes none of it sends nothing. */
	private Readout sent;
	private int lookTicks;
	/** The most stress the output has had since the last look: a load there for less than that is still charged. */
	private float peakStress;
	/** What a side that is not an engine is charged. */
	private final PlainDraw drawA;
	private final PlainDraw drawB;

	/** The share of the output's torque engine A (the negative side) carries, 30 to 70%, default 50: today's half and half. */
	public ScrollValueBehaviour biasDial;
	/** The overrun clutch: 0 off (default), 1 on. */
	public ScrollValueBehaviour clutchDial;

	public SummingDifferentialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		drawA = new PlainDraw(worldPosition);
		drawB = new PlainDraw(worldPosition);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		biasDial = new ScrollValueBehaviour(CELang.translate("value.summing_bias")
			.component(), this, new DifferentialValueBox(11.5)) {
			@Override
			public BehaviourType<?> getType() {
				return BIAS_TYPE;
			}

			@Override
			public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
				Operators.record(getWorld(), getPos(), player);
				super.setValueSettings(player, settings, ctrlDown);
			}
		};
		biasDial.between(30, 70);
		biasDial.value = 50;
		biasDial.withFormatter(v -> v + "%");
		biasDial.withCallback(v -> lookTicks = LOOK_INTERVAL);
		clutchDial = new SecondDial(CELang.translate("value.summing_clutch")
			.component(), this, new DifferentialValueBox(4.5), CLUTCH_TYPE, "ClutchDial");
		clutchDial.between(0, 1);
		clutchDial.value = 0;
		clutchDial.withFormatter(v -> CELang.translate(v == 1 ? "value.on" : "value.off")
			.string());
		clutchDial.withCallback(v -> lookTicks = LOOK_INTERVAL);
		behaviours.add(biasDial);
		behaviours.add(clutchDial);
	}

	/** Engine A's share of the output's torque, from the dial. */
	public double shareOfA() {
		return biasDial == null ? 0.5 : DifferentialSum.shareOfA(biasDial.getValue() / 100d);
	}

	public boolean clutchOn() {
		return clutchDial != null && clutchDial.getValue() == 1;
	}

	/** The engine the overrun clutch has let go of. */
	public DifferentialSum.Dropped dropped() {
		return dropped;
	}

	/** An engine's share of the output's torque as last handed out, 0 to 1. */
	public float shareShown(Direction.AxisDirection sign) {
		return sign == Direction.AxisDirection.NEGATIVE ? shareShownA : shareShownB;
	}

	public Direction output() {
		return getBlockState().getValue(DirectionalAxisKineticBlock.FACING);
	}

	public Direction.Axis inputs() {
		return ((IRotate) getBlockState().getBlock()).getRotationAxis(getBlockState());
	}

	/** The crank ending at an input face, or null: a crank turning on this axis, with its end to the block. */
	private CrankshaftBlockEntity crankAt(Direction face) {
		if (level == null)
			return null;
		// Only through the loaded chunk: reading the state of a block over a chunk edge would load it
		if (LoadedBlocks.blockEntity(level, worldPosition.relative(face)) instanceof CrankshaftBlockEntity crank
			&& crank.getBlockState()
				.getValue(CrankshaftBlock.AXIS) == face.getAxis())
			return crank;
		return null;
	}

	/**
	 * Any other rotating block at an input face, on this axis, with its end to the block: a shaft, a gearbox, a wheel's
	 * output. Not a crankshaft (that one is read as an engine) and not another summing differential.
	 */
	private KineticBlockEntity plainAt(Direction face) {
		if (level == null || crankAt(face) != null)
			return null;
		if (LoadedBlocks.blockEntity(level, worldPosition.relative(face)) instanceof KineticBlockEntity kinetic
			&& !(kinetic instanceof SummingDifferentialBlockEntity)
			&& kinetic.getBlockState()
				.getBlock() instanceof IRotate rotate
			&& rotate.hasShaftTowards(level, kinetic.getBlockPos(), kinetic.getBlockState(), face.getOpposite()))
			return kinetic;
		return null;
	}

	/** A plain input's speed, absolute, or 0 with none. */
	private static float plainSpeed(KineticBlockEntity kinetic) {
		return kinetic == null ? 0 : Math.abs(kinetic.getTheoreticalSpeed());
	}

	/**
	 * The crank that carries an engine's rating and load: its primary. The crank at the differential's side is often another
	 * block of the same crankshaft, and only the primary publishes capacity, so reading the side crank gave 0 SU.
	 */
	private CrankshaftBlockEntity primaryOf(CrankshaftBlockEntity crank) {
		if (crank == null)
			return null;
		BlockPos at = crank.primaryPos();
		if (at != null && !at.equals(crank.getBlockPos()) && LoadedBlocks.blockEntity(level, at) instanceof CrankshaftBlockEntity primary)
			return primary;
		return crank;
	}

	/** What is at one side: the engine's primary crank, else a plain input, else null. */
	KineticBlockEntity input(Direction.AxisDirection sign) {
		Direction face = Direction.get(sign, inputs());
		CrankshaftBlockEntity crank = primaryOf(crankAt(face));
		return crank != null ? crank : plainAt(face);
	}

	/** The speed of the crank at one input face as shown (signed), 0 with none: what the side gear there turns at. */
	public float sideSpeed(Direction.AxisDirection sign) {
		Direction face = Direction.get(sign, inputs());
		CrankshaftBlockEntity crank = crankAt(face);
		// The theoretical speed, as the crank draws itself: getSpeed() reads 0 whenever its network is flagged overstressed
		if (crank != null)
			return crank.getTheoreticalSpeed();
		KineticBlockEntity plain = plainAt(face);
		return plain == null ? 0 : plain.getTheoreticalSpeed();
	}

	/** Whether a plain shaft (not a crankshaft) ends at an input face: the renderer pushes a shaft end into the socket for it. */
	public boolean hasPlainInput(Direction.AxisDirection sign) {
		return plainAt(Direction.get(sign, inputs())) != null;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide || ++lookTicks < LOOK_INTERVAL)
			return;
		lookTicks = 0;
		look();
	}

	@Override
	public void updateFromNetwork(float maxStress, float currentStress, int networkSize) {
		super.updateFromNetwork(maxStress, currentStress, networkSize);
		peakStress = Math.max(peakStress, currentStress);
	}

	/** Reads the two engines, moves the output and hands each its share of the load. */
	private void look() {
		Direction.Axis axis = inputs();
		Direction faceA = Direction.get(Direction.AxisDirection.NEGATIVE, axis);
		Direction faceB = Direction.get(Direction.AxisDirection.POSITIVE, axis);
		CrankshaftBlockEntity a = primaryOf(crankAt(faceA));
		CrankshaftBlockEntity b = primaryOf(crankAt(faceB));
		KineticBlockEntity plainA = a == null ? plainAt(faceA) : null;
		KineticBlockEntity plainB = b == null ? plainAt(faceB) : null;
		float speedA = a != null ? Math.abs(a.getTheoreticalSpeed()) : plainSpeed(plainA);
		float speedB = b != null ? Math.abs(b.getTheoreticalSpeed()) : plainSpeed(plainB);
		boolean hasA = a != null || plainA != null;
		boolean hasB = b != null || plainB != null;
		// Two sides on one network, at least one of them plain, have its spare once between them
		boolean oneNetwork = (plainA != null || plainB != null)
			&& PlainDraw.sameNetwork(a != null ? a : plainA, b != null ? b : plainB);
		float[] supply = SideSupply.read(this, a != null ? a : plainA, b != null ? b : plainB);
		float capA = supply[0];
		float capB = supply[1];
		double share = shareOfA();
		// Coupled lines make one engine of both sides: it has its capacity once, part of it to each side
		boolean oneEngine = a != null && a == b;
		if (oneEngine || oneNetwork) {
			capA = (float) (capA * share);
			capB = (float) (capB * (1 - share));
		}
		DifferentialSum.Dropped wantedDrop = clutchOn() && hasA && hasB ? DifferentialSum.overrun(speedA, speedB, dropped)
			: DifferentialSum.Dropped.NONE;
		// A change of who is carrying goes through the flicker budget like a change of speed does
		if (wantedDrop != dropped && (wantedDrop == DifferentialSum.Dropped.NONE || !FlickerBudget.busy(this)))
			dropped = wantedDrop;
		float wantedSpeed = (float) DifferentialSum.outputRpm(speedA, speedB, share, dropped);
		float wantedCapacity = !hasA || !hasB ? 0 : (float) DifferentialSum.outputCapacity(capA, capB, share, dropped);
		boolean moved = Math.abs(wantedSpeed - speed) > DEADBAND * Math.max(speed, 1) || wantedSpeed == 0 && speed != 0;
		if (moved && !FlickerBudget.busy(this)) {
			speed = wantedSpeed;
			updateGeneratedRotation();
		}
		if (wantedCapacity != capacity) {
			capacity = wantedCapacity;
			if (hasNetwork() && speed != 0)
				notifyStressCapacityChange(calculateAddedStressCapacity());
		}
		// Over the speed the inputs make, not the one last sent (which may lag it): they are asked for the power given out
		double impact = getTheoreticalSpeed() == 0 ? 0 : DifferentialSum.outputImpact(Math.max(stress, peakStress), wantedSpeed);
		peakStress = stress;
		boolean droppedA = dropped == DifferentialSum.Dropped.A;
		boolean droppedB = dropped == DifferentialSum.Dropped.B;
		shownA = ask(hasA, impact, capA, share, droppedA, droppedB);
		shownB = ask(hasB, impact, capB, 1 - share, droppedB, droppedA);
		drawA.put(plainA, shownA);
		drawB.put(plainB, shownB);
		if (oneEngine)
			a.publishOutsideLoad(worldPosition, shownA + shownB);
		else {
			if (a != null)
				a.publishOutsideLoad(worldPosition, shownA);
			if (b != null)
				b.publishOutsideLoad(worldPosition, shownB);
		}
		shareShownA = shown(shownA, impact, share, droppedA, droppedB);
		shareShownB = shown(shownB, impact, 1 - share, droppedB, droppedA);
		Readout now = new Readout(Math.round(shownA * 10d), Math.round(shownB * 10d), Math.round(shareShownA * 100),
			Math.round(shareShownB * 100), dropped, capacity);
		if (!now.equals(sent)) {
			sent = now;
			sendData();
		}
	}

	/** What the goggles show, as finely as they show it: the loads to a tenth and the shares in percent. */
	private record Readout(long loadA, long loadB, int shareA, int shareB, DifferentialSum.Dropped dropped, float capacity) {
	}

	/** What one side is asked to carry; nothing for a side with no input. */
	private static float ask(boolean present, double outputImpact, float engineCapacity, double share,
		boolean dropped, boolean otherDropped) {
		return !present ? 0
			: (float) DifferentialSum.engineLoad(outputImpact, engineCapacity, share, dropped, otherDropped);
	}

	@Override
	public boolean loads(CrankshaftBlockEntity crank) {
		for (Direction.AxisDirection sign : Direction.AxisDirection.values())
			if (primaryOf(crankAt(Direction.get(sign, inputs()))) == crank)
				return true;
		return false;
	}

	/** The share of the output an engine carries: what it was handed when the output is loaded, else what it would be. */
	private static float shown(float load, double impact, double share, boolean dropped, boolean otherDropped) {
		if (dropped)
			return 0;
		if (otherDropped)
			return 1;
		return impact > 0 ? (float) Math.min(1, load / impact) : (float) share;
	}

	@Override
	public void remove() {
		release();
		super.remove();
	}

	/** Takes the load off both engines. */
	private void release() {
		if (level == null || level.isClientSide)
			return;
		drawA.put(null, 0);
		drawB.put(null, 0);
		Direction.Axis axis = inputs();
		for (Direction.AxisDirection sign : Direction.AxisDirection.values()) {
			CrankshaftBlockEntity crank = primaryOf(crankAt(Direction.get(sign, axis)));
			if (crank != null)
				crank.publishOutsideLoad(worldPosition, 0);
		}
	}

	@Override
	public float getGeneratedSpeed() {
		return speed;
	}

	@Override
	public float calculateAddedStressCapacity() {
		lastCapacityProvided = capacity;
		return capacity;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		tag.putFloat("Speed", speed);
		tag.putFloat("Capacity", capacity);
		tag.putFloat("LoadA", shownA);
		tag.putFloat("LoadB", shownB);
		tag.putFloat("ShareA", shareShownA);
		tag.putFloat("ShareB", shareShownB);
		tag.putInt("Dropped", dropped.ordinal());
		super.write(tag, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		speed = finite(tag.getFloat("Speed"));
		capacity = Math.max(0, finite(tag.getFloat("Capacity")));
		shownA = finite(tag.getFloat("LoadA"));
		shownB = finite(tag.getFloat("LoadB"));
		shareShownA = tag.contains("ShareA") ? Math.min(1f, Math.max(0f, finite(tag.getFloat("ShareA")))) : 0.5f;
		shareShownB = tag.contains("ShareB") ? Math.min(1f, Math.max(0f, finite(tag.getFloat("ShareB")))) : 0.5f;
		int drop = tag.getInt("Dropped");
		dropped = drop > 0 && drop < DifferentialSum.Dropped.values().length ? DifferentialSum.Dropped.values()[drop]
			: DifferentialSum.Dropped.NONE;
		super.read(tag, registries, clientPacket);
	}

	/** One engine's line: its speed, its share of the output's torque, and whether it carries the output or is dropped. */
	private void engineLine(List<Component> tooltip, String name, Direction.AxisDirection sign, DifferentialSum.Dropped drop) {
		boolean out = dropped == drop;
		GoggleLines.add(CELang.translate(out ? "goggles.summing_differential.engine_dropped" : "goggles.summing_differential.engine",
			name, Math.round(Math.abs(sideSpeed(sign))), Math.round(shareShown(sign) * 100))
			.style(out ? ChatFormatting.GOLD : ChatFormatting.AQUA), tooltip, 1);
	}

	private static float finite(float value) {
		return Float.isFinite(value) ? value : 0;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.summing_differential")
			.forGoggles(tooltip);
		GoggleLines.add(CELang.translate("goggles.summing_differential.loads", Math.round(shownA * 10) / 10d,
			Math.round(shownB * 10) / 10d)
			.style(ChatFormatting.AQUA), tooltip, 1);
		engineLine(tooltip, "A", Direction.AxisDirection.NEGATIVE, DifferentialSum.Dropped.A);
		engineLine(tooltip, "B", Direction.AxisDirection.POSITIVE, DifferentialSum.Dropped.B);
		GoggleLines.add(CELang.translate("goggles.summing_differential.bias", Math.round(shareOfA() * 100),
			Math.round((1 - shareOfA()) * 100))
			.style(ChatFormatting.DARK_AQUA), tooltip, 1);
		if (clutchOn())
			GoggleLines.add(CELang.translate("goggles.summing_differential.clutch")
				.style(ChatFormatting.DARK_AQUA), tooltip, 1);
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.summing_differential.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}
}
