package com.createengines.content.differential;

import java.util.List;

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

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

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

	/** Ticks between looks at the engines. */
	private static final int LOOK_INTERVAL = 10;
	/** The least change of the output speed worth sending, as a share of the speed last sent. */
	private static final float DEADBAND = 0.04f;

	private float speed;
	private float capacity;
	private float shownA;
	private float shownB;
	private int lookTicks;

	public SummingDifferentialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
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
		float wantedSpeed = (float) DifferentialSum.outputRpm(speedA, speedB);
		float wantedCapacity = !hasA || !hasB ? 0 : (float) DifferentialSum.outputCapacity(capA, capB);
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
		shownA = give(a, impact);
		shownB = give(b, impact);
		sendData();
	}

	private static float give(CrankshaftBlockEntity crank, double outputImpact) {
		float load = crank == null ? 0 : (float) DifferentialSum.engineLoad(outputImpact, crank.publishedCapacity());
		if (crank != null)
			crank.publishOutsideLoad(load);
		return load;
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
		super.write(tag, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		speed = finite(tag.getFloat("Speed"));
		capacity = Math.max(0, finite(tag.getFloat("Capacity")));
		shownA = finite(tag.getFloat("LoadA"));
		shownB = finite(tag.getFloat("LoadB"));
		super.read(tag, registries, clientPacket);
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
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.summing_differential.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}
}
