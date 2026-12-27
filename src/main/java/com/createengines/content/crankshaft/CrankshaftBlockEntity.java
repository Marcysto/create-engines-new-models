package com.createengines.content.crankshaft;

import com.createengines.content.CasingPaint;
import com.createengines.content.PaintedBlockEntity;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.LoadedBlocks;
import com.createengines.content.EngineNoteSound;
import com.createengines.content.RenderRotation;
import com.createengines.content.display.EngineReadout;
import com.createengines.content.effects.EngineAmbience;
import com.createengines.content.effects.EngineEffects;
import com.createengines.content.effects.MechanicalNoise;
import com.createengines.config.CEClientConfig;
import com.createengines.engine.Diagnosis;
import com.createengines.engine.EngineAnchor;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineOutput;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.FiringPattern;
import com.createengines.engine.sim.RoughCause;
import com.createengines.api.sim.StatusLine;
import com.createengines.engine.GhostRotation;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.sim.Torsion;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineMember;
import com.createengines.engine.topology.EngineTopology;
import com.createengines.content.GoggleLines;
import com.createengines.registry.CELang;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every crankshaft block is a Create kinetic block, so rotation propagates through the crank and anything attached
 * to its ends. One of them per engine, the primary (lowest along the axis), is the engine's generator and runs its
 * {@link EngineController}. The others just carry rotation and show the engine's figures.
 */
public class CrankshaftBlockEntity extends GeneratingKineticBlockEntity implements EngineMember, EngineOutput, PaintedBlockEntity {
	/** The dye on this part's casing, which a state property used to hold (see {@link PaintedBlockEntity}). */
	private final PaintedBlockEntity.Cell paint = new PaintedBlockEntity.Cell();

	@Override
	public CasingPaint casingPaint() {
		return paint.get();
	}

	@Override
	public void setCasingPaint(CasingPaint dye) {
		paint.set(dye);
		setChanged();
		sendData();
	}


	public static final int THROW_ANGLE_STEP = 15;

	public ScrollValueBehaviour throwAngle;

	/** The split angle is set in steps of this many degrees: finer than the throw's, as a split pin is a small offset. */
	public static final int SPLIT_ANGLE_STEP = 5;
	/** How far the two pins of this throw are set round from each other; null on a block that is not a Crank Throw. */
	public ScrollValueBehaviour splitAngle;

	private float publishedSpeed;
	private float publishedCapacity;
	/** See {@link #publishBrake}; not saved, the engine says it again. */
	private float brakeImpact;
	/** Summing differentials' loads on this crank, stress per RPM: a draw on the engine, unlike a brake's own load. */
	private final OutsideLoads<BlockPos> outsideLoads = new OutsideLoads<>();
	/** See {@link #lendCarry}; not saved, the engine says it again. */
	private boolean lendingCarry;
	private boolean mounted;
	/** Ticks between asking those differentials whether they still load this crank. */
	private static final int OUTSIDE_LOAD_CHECK = 10;
	/** Set by {@link #holdForTests}: speed and capacity are fixed. */
	private boolean held;
	private @Nullable BlockPos primaryPos;
	/** +1 if gearing turns this crank the way the engine's primary turns, -1 if the other way. */
	private int sense = 1;
	private @Nullable EngineController controller;
	private @Nullable EngineController.Motion savedMotion;
	private @Nullable EngineSummary summary;
	private final RenderRotation rotation = new RenderRotation();
	private final GhostRotation ghost = new GhostRotation();
	/** Client only, and only on the primary: the engine's own noises (see {@link EngineAmbience}). */
	private @Nullable EngineAmbience ambience;

	public CrankshaftBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		if (!(getBlockState().getBlock() instanceof CrankshaftBlock crank) || !crank.isThrow())
			return;
		throwAngle = new ScrollValueBehaviour(CELang.translate("value.throw_angle")
			.component(), this, throwAngleBox());
		throwAngle.between(0, 360 / THROW_ANGLE_STEP - 1);
		throwAngle.withFormatter(v -> v * THROW_ANGLE_STEP + "°");
		throwAngle.withCallback(v -> EngineTopology.markDirty(level, worldPosition));
		behaviours.add(throwAngle);
		if (crank instanceof CrankThrowBlock) {
			splitAngle = new SplitAngleBehaviour(CELang.translate("value.split_angle")
				.component(), this, new SplitValueBox(14.5f));
			splitAngle.between(0, 360 / SPLIT_ANGLE_STEP - 1);
			splitAngle.withFormatter(v -> v * SPLIT_ANGLE_STEP + "°");
			splitAngle.withCallback(v -> EngineTopology.markDirty(level, worldPosition));
			behaviours.add(splitAngle);
		}
	}

	/** Where the throw angle's value box sits on each side of the block. */
	protected ValueBoxTransform throwAngleBox() {
		return new SideValueBox(14.5f);
	}

	/** Whether a Split Pin is fitted on this throw. */
	public boolean hasSplitPin() {
		BlockState state = getBlockState();
		return state.hasProperty(CrankThrowBlock.SPLIT_PIN) && state.getValue(CrankThrowBlock.SPLIT_PIN);
	}

	/**
	 * How far, degrees, the throw's two pins are set round from each other: each of the two rods on it rides half of it from
	 * the throw angle. Zero where no split pin is fitted.
	 */
	public double splitAngle() {
		return splitAngle == null || !hasSplitPin() ? 0 : splitAngle.getValue() * SPLIT_ANGLE_STEP;
	}

	/** Angle of this throw's crank pin, in degrees. Zero for plain journals. */
	public double throwAngle() {
		return throwAngle == null ? 0 : throwAngle.getValue() * THROW_ANGLE_STEP;
	}

	@Override
	public void initialize() {
		super.initialize();
		EngineTopology.markDirty(level, worldPosition);
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide)
			tickClient();
		else {
			if (controller != null)
				controller.tick();
			ghost.tick(this);
			checkOutsideLoads();
		}
	}

	private void checkOutsideLoads() {
		if (!outsideLoads.isEmpty() && level.getGameTime() % OUTSIDE_LOAD_CHECK == 0 && outsideLoads.retain(this::stillLoadedBy))
			restress();
	}

	/** A source over an unloaded chunk cannot be asked, and keeps its load. */
	private boolean stillLoadedBy(BlockPos source) {
		return !level.isLoaded(source)
			|| LoadedBlocks.blockEntity(level, source) instanceof OutsideLoadSource by && by.loads(this);
	}

	/**
	 * Sparks off any throw whose bearings are dry, and from the primary only, which knows the engine's speed and firing
	 * order, the engine's exhaust note and the noises of its machinery.
	 */
	private void tickClient() {
		if (throwAngle != null)
			dryBearingSparks();
		// Every crankshaft says how near the player is, so a long engine is felt along all of it
		if (primaryPos != null)
			com.createengines.content.effects.RumbleReports.member.near(primaryPos, worldPosition, level);
		if (summary == null || !worldPosition.equals(primaryPos))
			return;
		com.createengines.content.effects.RumbleReports.engine.running(worldPosition, summary);
		if (ambience == null)
			ambience = new EngineAmbience(this);
		// The note first, so that a catch the ambience hears has a note to play it, not a recording under one starting
		if (summary.state()
			.turning())
			EngineNoteSound.ensurePlaying(this);
		ambience.tick(summary);
	}

	/** A crank pin turning in a bearing with no oil on it throws sparks, more of them the drier and faster it runs. */
	private void dryBearingSparks() {
		if (((level.getGameTime() + worldPosition.asLong()) & 1) != 0 || !CEClientConfig.particles())
			return;
		EngineSummary engine = engineSummary();
		if (engine == null || engine.state() == EngineState.STALLED)
			return;
		float dryness = MechanicalNoise.squealLevel(engine.rpm(), engine.lubrication());
		if (dryness <= 0.05f || level.random.nextFloat() >= 0.5f * dryness)
			return;
		Vec3 at = Vec3.atCenterOf(worldPosition)
			.add((level.random.nextDouble() - 0.5) * 0.5, (level.random.nextDouble() - 0.5) * 0.5,
				(level.random.nextDouble() - 0.5) * 0.5);
		com.createengines.content.effects.ExhaustFire.sparks(level, at, Vec3.ZERO, 1 + level.random.nextInt(2), 0.16);
		if (level.random.nextFloat() < MechanicalNoise.crankcaseSmoke(engine.rpm(), engine.lubrication()))
			EngineEffects.crankcaseSmoke(level, at);
	}

	/** Client only: a cylinder of this engine has an intake mouth open to the air at {@code mouth}, where the roar is heard from. */
	public void offerIntake(Vec3 mouth) {
		if (ambience != null)
			ambience.offerIntake(mouth);
		else if (primaryPos != null && !primaryPos.equals(worldPosition) && level != null
			&& LoadedBlocks.blockEntity(level, primaryPos) instanceof CrankshaftBlockEntity primary && primary.ambience != null)
			primary.ambience.offerIntake(mouth);
	}

	/**
	 * Client only: whether this crank's engine caught a moment ago, so its cylinders cough out what pooled in them
	 * while it cranked.
	 */
	public boolean catching() {
		if (ambience != null)
			return ambience.catching();
		return primaryPos != null && !primaryPos.equals(worldPosition) && level != null
			&& LoadedBlocks.blockEntity(level, primaryPos) instanceof CrankshaftBlockEntity primary && primary.ambience != null
			&& primary.ambience.catching();
	}

	@Override
	public void onSpeedChanged(float previousSpeed) {
		super.onSpeedChanged(previousSpeed);
		// Create's blocks never tell the engine scanner they were placed, but a crank line that gearing has just joined to
		// a turning network, or cut from one, starts or stops here: look again at once rather than at the next revalidation
		if (level != null && !level.isClientSide && (previousSpeed == 0) != (getSpeed() == 0))
			EngineTopology.markDirty(level, worldPosition);
	}

	// Engine hosting

	public void adoptLayout(EngineLayout layout, @Nullable EngineController.Motion carried) {
		if (controller != null && controller.layout()
			.equals(layout))
			return;
		EngineController.Motion motion = carried != null ? carried : controller != null ? controller.motion()
			: savedMotion;
		savedMotion = null;
		controller = new EngineController(this, layout, motion);
		setPrimary(worldPosition, 1);
	}

	/**
	 * Builds this engine again from the layout it has, carrying its speed, oil and heat over, so that whatever is asked
	 * when an engine is built (the sources packs and addons add) is asked again.
	 */
	public void rebuildEngine() {
		if (controller == null)
			return;
		controller = new EngineController(this, controller.layout(), controller.motion());
		setPrimary(worldPosition, 1);
	}

	/** Where the engine really is when this crank sits in a design level; null for an engine built in the world. */
	private @Nullable EngineAnchor anchor;

	/** Set before {@link #adoptLayout}: the engine reads its world (air, biome, pollution) at this anchor from then on. */
	public void anchorTo(@Nullable EngineAnchor anchor) {
		this.anchor = anchor;
	}

	public @Nullable EngineAnchor anchor() {
		return anchor;
	}

	/** The engine this crankshaft hosts, if it is the primary of a built one. */
	@Override
	public @Nullable EngineController controller() {
		return controller;
	}

	public @Nullable EngineController.Motion captureMotion() {
		return controller != null ? controller.motion() : savedMotion;
	}

	public void releaseEngine() {
		if (controller != null)
			controller.shutDown();
		controller = null;
		savedMotion = null;
		summary = null;
		sendData();
	}

	@Override
	public void detachFromEngine() {
		if (controller != null)
			releaseEngine();
		stopGenerating();
		if (primaryPos != null) {
			primaryPos = null;
			sendData();
		}
	}

	public void setPrimary(BlockPos primary, int sense) {
		// Only the primary generates. A crank that turned an engine before (and was saved still publishing it), or that an engine
		// has since taken in, must not go on offering the old speed and capacity: it would drive the network on its own, with
		// the engine it belongs to stalled, and the pair would keep each other turning
		if (!primary.equals(worldPosition))
			stopGenerating();
		if (primary.equals(primaryPos) && sense == this.sense)
			return;
		primaryPos = primary;
		this.sense = sense;
		sendData();
	}

	/** Stops offering rotation and stress capacity to the network; nothing happens if it already is not. */
	private void stopGenerating() {
		if (controller != null)
			return;
		publishBrake(0);
		publishCapacity(0);
		publishSpeed(0);
	}

	public void updateSummary(EngineSummary next) {
		if (summary != null && !next.differsFrom(summary))
			return;
		summary = next;
		sendData();
	}

	/**
	 * Holds this crank at a speed and a capacity whatever its engine says, so a test can stand in for an engine with nothing
	 * built on it (a lone crank's controller would send it to a stop every tick). Never used outside tests.
	 */
	public void holdForTests(float speed, float capacity) {
		held = false;
		publishSpeed(speed);
		publishCapacity(capacity);
		held = true;
	}

	public void publishSpeed(float speed) {
		if (held || speed == publishedSpeed)
			return;
		publishedSpeed = speed;
		updateGeneratedRotation();
	}

	public void publishCapacity(float capacity) {
		if (held || capacity == publishedCapacity)
			return;
		publishedCapacity = capacity;
		if (hasNetwork() && publishedSpeed != 0)
			notifyStressCapacityChange(calculateAddedStressCapacity());
	}

	public float publishedCapacity() {
		return publishedCapacity;
	}

	/** Puts a braking engine's load on the network, stress per RPM, as an Alternator puts its own. */
	public void publishBrake(float impact) {
		if (impact == 0 && brakeImpact == 0 && lastStressApplied == 0)
			return;
		brakeImpact = impact;
		if (hasNetwork())
			getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
	}

	/**
	 * Puts the share of a summing differential's output that the one at {@code source} asks of this crank on its network,
	 * stress per RPM. The engine counts it as load it carries (a brake's own load is not).
	 */
	public void publishOutsideLoad(BlockPos source, float impact) {
		if (outsideLoads.put(source, impact))
			restress();
	}

	private void restress() {
		if (hasNetwork())
			getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
	}

	public float outsideLoad() {
		return outsideLoads.total();
	}

	/** What one differential has put on this crank, stress per RPM. */
	public float outsideLoadFrom(BlockPos source) {
		return outsideLoads.get(source);
	}

	/** Says whether the capacity offered is only a carry for a starter: nothing a differential may take. */
	public void lendCarry(boolean carry) {
		lendingCarry = carry;
	}

	public boolean lendsCarry() {
		return lendingCarry;
	}

	/** For a crank in a packed engine's own level, which no network reaches: what the pack's network asks, SU. */
	public void mountedStress(float stress) {
		this.stress = stress;
		mounted = true;
	}

	/** Whether this crank is in a packed engine, which lends its line no carry. */
	public boolean isMounted() {
		return mounted;
	}

	/** The load a brake is putting on this crank's network, stress per RPM. */
	public float brakeImpact() {
		return brakeImpact;
	}

	/** Total capacity (SU) of the kinetic network this crank is in. */
	public float networkCapacity() {
		return capacity;
	}

	/** Total stress (SU) the kinetic network this crank is in is asking for. */
	public float networkStress() {
		return stress;
	}

	@Override
	public float getGeneratedSpeed() {
		return publishedSpeed;
	}

	@Override
	public float calculateAddedStressCapacity() {
		lastCapacityProvided = publishedCapacity;
		return publishedCapacity;
	}

	@Override
	public float calculateStressApplied() {
		lastStressApplied = brakeImpact + outsideLoads.total();
		return lastStressApplied;
	}

	/**
	 * How far the crank has turned for drawing, in degrees (not wrapped, and before this block's throw angle). Every
	 * block of an engine's crankshaft takes it from the primary, so that the whole crank, its pistons and its cams
	 * move as one. A crank that gearing turns the other way follows the primary's mirror image, so a coupled engine's
	 * banks stay in step with each other.
	 */
	public double rotation(float renderTime) {
		float speed = getTheoreticalSpeed();
		if (primaryPos != null && !primaryPos.equals(worldPosition) && level != null
			&& LoadedBlocks.blockEntity(level, primaryPos) instanceof CrankshaftBlockEntity primary
			&& primary.getTheoreticalSpeed() * sense == speed)
			return rotation.follow(renderTime, sense * primary.rotation.alignedAt(renderTime, primary.getTheoreticalSpeed()));
		return rotation.alignedAt(renderTime, speed);
	}

	public @Nullable BlockPos primaryPos() {
		return primaryPos;
	}

	public @Nullable EngineSummary summary() {
		return summary;
	}

	// Sync

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		paint.write(tag);
		tag.putFloat("EngineSpeed", publishedSpeed);
		tag.putFloat("EngineCapacity", publishedCapacity);
		if (primaryPos != null)
			tag.put("Primary", NbtUtils.writeBlockPos(primaryPos));
		tag.putInt("Sense", sense);
		EngineController.Motion motion = captureMotion();
		if (motion != null && !clientPacket) {
			CompoundTag motionTag = new CompoundTag();
			motionTag.putDouble("Angle", motion.angle());
			motionTag.putDouble("Omega", motion.omega());
			motionTag.putInt("Direction", motion.direction());
			motionTag.putDouble("Film", motion.film());
			motionTag.putDouble("Dilution", motion.dilution());
			motionTag.putDouble("Condition", motion.condition());
			motionTag.putDouble("Temperature", motion.temperature());
			if (motion.motored())
				motionTag.putBoolean("Motored", true);
			tag.put("Motion", motionTag);
		}
		if (clientPacket && summary != null)
			tag.put("Summary", summary.write());
		super.write(tag, registries, clientPacket);
	}

	private static double finite(double value, double fallback) {
		return Double.isFinite(value) ? value : fallback;
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		paint.read(tag, level, worldPosition, getBlockState());
		publishedSpeed = com.createengines.content.SavedNumbers.read(tag, "EngineSpeed", 0);
		publishedCapacity = com.createengines.content.SavedNumbers.read(tag, "EngineCapacity", 0);
		primaryPos = NbtUtils.readBlockPos(tag, "Primary")
			.orElse(null);
		sense = tag.contains("Sense") && tag.getInt("Sense") < 0 ? -1 : 1;
		if (tag.contains("Motion")) {
			CompoundTag motion = tag.getCompound("Motion");
			// A damaged save must not hand the simulation NaN or infinity: it would never stall or settle
			savedMotion = new EngineController.Motion(finite(motion.getDouble("Angle"), 0), finite(motion.getDouble("Omega"), 0),
				motion.getInt("Direction"), finite(motion.getDouble("Film"), 0), finite(motion.getDouble("Dilution"), 0),
				// An engine saved before oil went off has new oil, and a block that has had time to settle
				motion.contains("Condition") ? finite(motion.getDouble("Condition"), 1) : 1,
				motion.contains("Temperature") ? finite(motion.getDouble("Temperature"), Thermal.NORMAL) : Thermal.NORMAL, motion.getBoolean("Motored"), null);
		}
		if (clientPacket)
			summary = tag.contains("Summary") ? EngineSummary.read(tag.getCompound("Summary")) : null;
		super.read(tag, registries, clientPacket);
	}

	// Goggles

	/** The figures of the engine this crankshaft block is part of, from whichever of its blocks is the primary. */
	public @Nullable EngineSummary engineSummary() {
		if (summary != null)
			return summary;
		if (primaryPos != null && level != null && LoadedBlocks.blockEntity(level, primaryPos) instanceof CrankshaftBlockEntity p)
			return p.summary;
		return null;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		EngineSummary engine = engineSummary();
		if (engine != null)
			addEngineTooltip(tooltip, engine, isPlayerSneaking);
		boolean kinetics = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		boolean split = SplitPinGoggles.forThrow(this, tooltip);
		return engine != null || kinetics || split;
	}

	/** The goggle readout of an engine's figures: what a crankshaft shows, and what a packed engine shows for the engine inside. */
	public static void addEngineTooltip(List<Component> tooltip, EngineSummary engine, boolean isPlayerSneaking) {
		CELang.translate("goggles.engine")
			.forGoggles(tooltip);
		ChatFormatting stateColour = switch (engine.state()) {
			case RUNNING -> ChatFormatting.GREEN;
			case CRANKING -> ChatFormatting.YELLOW;
			case COASTING -> ChatFormatting.GRAY;
			case OVERLOADED -> ChatFormatting.GOLD;
			case STALLED, INCOMPLETE, BROKEN -> ChatFormatting.RED;
		};
		GoggleLines.add(CELang.translate(engine.state()
				.langKey())
			.style(stateColour), tooltip, 1);
		if (engine.state() == EngineState.BROKEN) {
			GoggleLines.add(CELang.translate("goggles.broken.hint")
				.style(ChatFormatting.GRAY), tooltip, 1);
			return;
		}
		if (engine.lines() > 1)
			GoggleLines.add(CELang.translate("goggles.coupled", engine.lines())
				.style(ChatFormatting.GRAY), tooltip, 1);
		if (engine.state() != EngineState.INCOMPLETE) {
			addHealth(tooltip, engine, isPlayerSneaking);
			int oil = Math.round(engine.lubrication() * 100);
			GoggleLines.add(CELang.translate("goggles.lubrication", oil)
				.style(oil < 30 ? ChatFormatting.RED : oil < 70 ? ChatFormatting.GOLD : ChatFormatting.GREEN), tooltip, 1);
			if (oil < 30)
				GoggleLines.add(CELang.translate("goggles.lubrication.dry")
					.style(ChatFormatting.GRAY), tooltip, 2);
			int fresh = Math.round(engine.condition() * 100);
			GoggleLines.add(CELang.translate("goggles.oil_condition", fresh)
				.style(fresh < 30 ? ChatFormatting.RED : fresh < 60 ? ChatFormatting.GOLD : ChatFormatting.GREEN), tooltip, 1);
			if (fresh < 30 && isPlayerSneaking)
				GoggleLines.add(CELang.translate("goggles.oil_condition.hint")
					.style(ChatFormatting.DARK_GRAY), tooltip, 2);
			if (engine.oilPerMinute() >= 0.05)
				GoggleLines.add(CELang.translate("goggles.oil_use", format(engine.oilPerMinute()))
					.style(ChatFormatting.GRAY), tooltip, 2);
			if (engine.filtered())
				GoggleLines.add(CELang.translate("goggles.oil_filtered")
					.style(ChatFormatting.GRAY), tooltip, 2);
			addTemperature(tooltip, engine, isPlayerSneaking);
			if (engine.intakeCelsius() != EngineSummary.NO_AIR_READING)
				GoggleLines.add(CELang.translate("goggles.intake_temperature", com.createengines.config.Temperatures.format(Math.round(engine.intakeCelsius())))
					.style(ChatFormatting.GRAY), tooltip, 1);
			int dirty = Math.round(engine.intakeDirt() * 100);
			if (dirty >= 1) {
				GoggleLines.add(CELang.translate("goggles.intake_air", dirty)
					.style(ChatFormatting.GOLD), tooltip, 1);
				if (isPlayerSneaking)
					GoggleLines.add(CELang.translate("goggles.intake_air.hint")
						.style(ChatFormatting.DARK_GRAY), tooltip, 2);
			}
			if (engine.muffling() > 0)
				GoggleLines.add(CELang.translate("goggles.muffled", Math.round(engine.muffling() * 100))
					.style(ChatFormatting.GRAY), tooltip, 2);
			int thinned = Math.round(engine.thinning() * 100);
			if (thinned >= 5) {
				GoggleLines.add(CELang.translate("goggles.lubrication.thinned", thinned)
					.style(ChatFormatting.GOLD), tooltip, 1);
				if (isPlayerSneaking)
					GoggleLines.add(CELang.translate("goggles.lubrication.thinned.hint")
						.style(ChatFormatting.DARK_GRAY), tooltip, 2);
			}
		}
		// An engine whose only drive is a pack's own source has no cylinders to count and is not an empty one
		if (engine.cylinders() == 0 && engine.sourceLines()
			.isEmpty()) {
			GoggleLines.add(CELang.translate("goggles.no_cylinders")
				.style(ChatFormatting.GRAY), tooltip, 1);
			return;
		}
		if (engine.state() != EngineState.STALLED) {
			pair(tooltip, "goggles.speed", ChatFormatting.AQUA, CELang.translate("goggles.rpm", Math.round(engine.rpm())));
			pair(tooltip, "goggles.available_torque", ChatFormatting.AQUA, CELang.translate("goggles.su_per_rpm", format(engine.availableTorque())));
			pair(tooltip, "goggles.load", engine.loadTorque() > engine.availableTorque() ? ChatFormatting.GOLD : ChatFormatting.AQUA,
				CELang.translate("goggles.su_per_rpm", format(engine.loadTorque())));
			pair(tooltip, "goggles.horsepower", engine.loadTorque() > engine.availableTorque() ? ChatFormatting.GOLD : ChatFormatting.AQUA,
				CELang.translate("goggles.hp", EngineReadout.hp(EngineReadout.output(engine)), EngineReadout.hp(EngineReadout.capacity(engine))));
			pair(tooltip, "goggles.fuel_use", ChatFormatting.AQUA, CELang.translate("goggles.mb_per_minute", format(engine.fuelPerMinute())));
		}
		addSourceLines(tooltip, engine);
		if (engine.cylinders() == 0) {
			GoggleLines.add(CELang.translate("goggles.inertia", format(engine.inertia()))
				.style(ChatFormatting.DARK_GRAY), tooltip, 1);
			return;
		}
		GoggleLines.add(CELang.translate("goggles.firing", engine.firing(), engine.cylinders())
			.style(engine.firing() == engine.cylinders() ? ChatFormatting.GREEN : ChatFormatting.GOLD), tooltip, 1);
		float[] intervals = engine.firingIntervals();
		if (intervals.length > 0)
			GoggleLines.add(CELang.translate("goggles.firing_intervals", FiringPattern.describe(intervals))
				.style(ChatFormatting.GRAY), tooltip, 1);
		if (engine.state() != EngineState.STALLED) {
			int ripple = Math.round(engine.ripple() * 100);
			GoggleLines.add(CELang.translate("goggles.ripple", ripple)
				.style(ripple > 15 ? ChatFormatting.GOLD : ChatFormatting.GRAY), tooltip, 1);
			int lost = Math.round(engine.roughness() * 100);
			if (lost >= 2) {
				GoggleLines.add(CELang.translate("goggles.roughness", lost)
					.style(ChatFormatting.GOLD), tooltip, 1);
				if (isPlayerSneaking)
					GoggleLines.add(CELang.translate("goggles.roughness."
							+ RoughCause.of(engine.cylinders(), engine.firing(), intervals).name().toLowerCase(java.util.Locale.ROOT))
						.style(ChatFormatting.DARK_GRAY), tooltip, 2);
			}
		}
		int flexed = Math.round(engine.flex() * 100);
		if (flexed >= 1) {
			GoggleLines.add(CELang.translate("goggles.flex", flexed, engine.longestLine())
				.style(ChatFormatting.GOLD), tooltip, 1);
			if (isPlayerSneaking)
				GoggleLines.add(CELang.translate("goggles.flex.hint", Torsion.FREE_THROWS)
					.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		}
		GoggleLines.add(CELang.translate("goggles.inertia", format(engine.inertia()))
			.style(ChatFormatting.DARK_GRAY), tooltip, 1);
		if (engine.starterEngaged())
			GoggleLines.add(CELang.translate("goggles.starter_engaged")
				.style(ChatFormatting.YELLOW), tooltip, 1);
	}

	/** The lines sources added by packs and addons give for themselves, coloured by how they say things are. */
	private static void addSourceLines(List<Component> tooltip, EngineSummary engine) {
		for (StatusLine line : engine.sourceLines()) {
			ChatFormatting colour = switch (line.tone()) {
				case NOTE -> ChatFormatting.GRAY;
				case GOOD -> ChatFormatting.GREEN;
				case WARN -> ChatFormatting.GOLD;
				case BAD -> ChatFormatting.RED;
			};
			GoggleLines.add(CELang.builder()
				.add(Component.translatable(line.key(), line.args()
					.toArray()))
				.style(colour), tooltip, 1);
		}
	}

	/** A grey label and its coloured value on one line, so the readout stays short. */
	private static void pair(List<Component> tooltip, String labelKey, ChatFormatting valueColour, LangBuilder value) {
		GoggleLines.add(CELang.builder()
			.add(CELang.translate(labelKey)
				.style(ChatFormatting.GRAY))
			.space()
			.add(value.style(valueColour)), tooltip, 1);
	}

	/** One line saying how the engine is running, and under it, when something is wrong, the one thing to look at. */
	private static void addHealth(List<Component> tooltip, EngineSummary engine, boolean isPlayerSneaking) {
		ChatFormatting colour = switch (engine.health()) {
			case HEALTHY -> ChatFormatting.GREEN;
			case ROUGH -> ChatFormatting.GOLD;
			case FAILING -> ChatFormatting.RED;
		};
		GoggleLines.add(CELang.translate("goggles.health.line", CELang.translate(engine.health()
				.langKey())
			.string())
			.style(colour), tooltip, 1);
		// A failing engine says what to look at at once; a rough one waits for the sneak, so a healthy-ish engine's readout stays short
		if (engine.cause() != Diagnosis.Cause.NONE && (engine.health() == Diagnosis.Health.FAILING || isPlayerSneaking))
			GoggleLines.add(CELang.translate(engine.cause()
					.langKey())
				.style(ChatFormatting.GRAY), tooltip, 2);
	}

	/** The block's temperature in words, with the coolant it is spending and a note when a pilot shot is lighting the fuel. */
	private static void addTemperature(List<Component> tooltip, EngineSummary engine, boolean isPlayerSneaking) {
		float temperature = engine.temperature();
		if (engine.cooling()) {
			GoggleLines.add(CELang.translate("goggles.temperature.cooling", com.createengines.config.Temperatures.format(Thermal.degrees(temperature)))
				.style(ChatFormatting.AQUA), tooltip, 1);
			if (isPlayerSneaking)
				GoggleLines.add(CELang.translate("goggles.temperature.cooling.hint")
					.style(ChatFormatting.DARK_GRAY), tooltip, 2);
			return;
		}
		Thermal.Band band = Thermal.band(temperature);
		ChatFormatting colour = switch (band) {
			case COLD -> ChatFormatting.AQUA;
			case COOL -> ChatFormatting.BLUE;
			case WARM -> ChatFormatting.GREEN;
			case HOT -> ChatFormatting.GOLD;
			case OVERHEATING -> ChatFormatting.RED;
			// A critical block's line flashes, a second red and a second dark red
			case CRITICAL -> System.currentTimeMillis() / 500 % 2 == 0 ? ChatFormatting.RED : ChatFormatting.DARK_RED;
		};
		GoggleLines.add(CELang.translate(band.langKey(), com.createengines.config.Temperatures.format(Thermal.degrees(temperature)))
			.style(colour), tooltip, 1);
		if (engine.coolantRate() > 0)
			GoggleLines.add(CELang.translate("goggles.coolant_use", format(engine.coolantRate()))
				.style(ChatFormatting.GRAY), tooltip, 2);
		else if (isPlayerSneaking && temperature >= Thermal.COOL_NONE)
			GoggleLines.add(CELang.translate("goggles.temperature.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		if (engine.pilot())
			GoggleLines.add(CELang.translate("goggles.pilot_lit")
				.style(ChatFormatting.YELLOW), tooltip, 1);
	}

	public static String format(double value) {
		if (Math.abs(value) >= 100)
			return String.valueOf(Math.round(value));
		return String.format(java.util.Locale.ROOT, "%.1f", value);
	}
}
