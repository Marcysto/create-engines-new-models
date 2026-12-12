package com.createengines.content.differential;

import java.util.List;

import com.createengines.advancement.Operators;
import com.createengines.content.GoggleLines;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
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
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The source of a summing differential's output: it turns at the mean of the two inputs at its sides (crankshafts, or any
 * other shaft or kinetic block, which gives its speed and what its network can spare but takes no load back)
 * ({@link DifferentialSum}) and offers what the weaker engine can carry. What its network asks is shared back to the two
 * engines as a load on each, half the output's torque, so each engine carries it as it would an alternator.
 * <p>
 * It does not join the engines' networks: only its output face has a shaft. An engine with nothing else on its crank has
 * only this to carry.
 */
public class SummingDifferentialBlockEntity extends GeneratingKineticBlockEntity {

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
	private int lookTicks;

	/** The share of the output's torque engine A (the negative side) carries, 30 to 70%, default 50: today's half and half. */
	public ScrollValueBehaviour biasDial;
	/** The overrun clutch: 0 off (default), 1 on. */
	public ScrollValueBehaviour clutchDial;

	public SummingDifferentialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		biasDial = dial("value.summing_bias", new ValueBox(11.5), BIAS_TYPE, 0);
		biasDial.between(30, 70);
		biasDial.value = 50;
		biasDial.withFormatter(v -> v + "%");
		clutchDial = dial("value.summing_clutch", new ValueBox(4.5), CLUTCH_TYPE, 1);
		clutchDial.between(0, 1);
		clutchDial.value = 0;
		clutchDial.withFormatter(v -> v == 1 ? "On" : "Off");
		behaviours.add(biasDial);
		behaviours.add(clutchDial);
	}

	private ScrollValueBehaviour dial(String key, ValueBox box, BehaviourType<ScrollValueBehaviour> type, int id) {
		ScrollValueBehaviour dial = new ScrollValueBehaviour(CELang.translate(key)
			.component(), this, box) {
			@Override
			public BehaviourType<?> getType() {
				return type;
			}

			/** Create sends a setting to the first box with the matching network id, so the two dials say different ones. */
			@Override
			public int netId() {
				return id;
			}

			@Override
			public String getClipboardKey() {
				return id == 0 ? super.getClipboardKey() : "ClutchDial";
			}

			// A scroll value saves itself under one fixed key, so two on a block overwrite each other
			@Override
			public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
				if (id == 0) {
					super.write(nbt, registries, clientPacket);
					return;
				}
				CompoundTag own = new CompoundTag();
				super.write(own, registries, clientPacket);
				nbt.put("ClutchDial", own);
			}

			@Override
			public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
				if (id == 0)
					super.read(nbt, registries, clientPacket);
				else if (nbt.contains("ClutchDial"))
					super.read(nbt.getCompound("ClutchDial"), registries, clientPacket);
			}

			@Override
			public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
				Operators.record(getWorld(), getPos(), player);
				super.setValueSettings(player, settings, ctrlDown);
			}
		};
		dial.withCallback(v -> lookTicks = LOOK_INTERVAL);
		return dial;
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
	 * What a plain input's network can spare, stress per RPM of its speed: its capacity less what it already carries. It
	 * cannot be handed a load back (it is not an engine), so this is a cap on the output, not a draw.
	 */
	private static float plainCapacity(KineticBlockEntity kinetic) {
		if (kinetic == null || !kinetic.hasNetwork() || kinetic.getTheoreticalSpeed() == 0)
			return 0;
		var network = kinetic.getOrCreateNetwork();
		float spare = Math.max(0, network.calculateCapacity() - network.calculateStress());
		return spare / Math.abs(kinetic.getTheoreticalSpeed());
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
		float capA = a != null ? a.publishedCapacity() : plainCapacity(plainA);
		float capB = b != null ? b.publishedCapacity() : plainCapacity(plainB);
		double share = shareOfA();
		DifferentialSum.Dropped wantedDrop = clutchOn() && hasA && hasB ? DifferentialSum.overrun(speedA, speedB, dropped)
			: DifferentialSum.Dropped.NONE;
		// A change of who is carrying goes through the flicker budget like a change of speed does
		if (wantedDrop != dropped && (wantedDrop == DifferentialSum.Dropped.NONE || !FlickerBudget.busy(this)))
			dropped = wantedDrop;
		float wantedSpeed = (float) DifferentialSum.outputRpm(speedA, speedB, dropped);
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
		double impact = DifferentialSum.outputImpact(stress, Math.abs(getTheoreticalSpeed()));
		boolean droppedA = dropped == DifferentialSum.Dropped.A;
		boolean droppedB = dropped == DifferentialSum.Dropped.B;
		shownA = give(a, impact, share, droppedA, droppedB);
		shownB = give(b, impact, 1 - share, droppedB, droppedA);
		shareShownA = shown(shownA, impact, share, droppedA, droppedB);
		shareShownB = shown(shownB, impact, 1 - share, droppedB, droppedA);
		sendData();
	}

	private static float give(CrankshaftBlockEntity crank, double outputImpact, double share, boolean dropped, boolean otherDropped) {
		float load = crank == null ? 0
			: (float) DifferentialSum.engineLoad(outputImpact, crank.publishedCapacity(), share, dropped, otherDropped);
		if (crank != null)
			crank.publishOutsideLoad(load);
		return load;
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
		Direction.Axis axis = inputs();
		for (Direction.AxisDirection sign : Direction.AxisDirection.values()) {
			CrankshaftBlockEntity crank = primaryOf(crankAt(Direction.get(sign, axis)));
			if (crank != null)
				crank.publishOutsideLoad(0);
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

	/** The dials, on the faces with no shaft; each sits at its own height so the two boxes do not overlap. */
	private static class ValueBox extends ValueBoxTransform.Sided {

		private final double y;

		ValueBox(double y) {
			this.y = y;
		}

		@Override
		protected Vec3 getSouthLocation() {
			return VecHelper.voxelSpace(8, y, 15.5);
		}

		@Override
		protected boolean isSideActive(BlockState state, Direction direction) {
			return direction != state.getValue(DirectionalAxisKineticBlock.FACING)
				&& direction.getAxis() != ((IRotate) state.getBlock()).getRotationAxis(state);
		}
	}
}
