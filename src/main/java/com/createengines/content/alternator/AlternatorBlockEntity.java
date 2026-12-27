package com.createengines.content.alternator;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.Balance;
import com.createengines.advancement.Achievements;
import com.createengines.advancement.Milestone;
import com.createengines.config.CEConfig;
import com.createengines.content.battery.BatteryBank;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.GhostRotation;
import com.createengines.engine.LoadedBlocks;
import com.createengines.engine.sim.BatteryEnergy;
import com.createengines.engine.sim.ChargeRate;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import com.createengines.engine.topology.EngineMember;
import com.createengines.content.GoggleLines;
import com.createengines.registry.CELang;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Charges batteries while its shaft turns: those touching it (and the rest of their banks), and those of the engine it touches. The charge it makes
 * is shared out between them, and it only puts stress on its shaft while there is a battery to fill.
 * <p>
 * It also makes Forge Energy for whatever else wants it, so an engine can run other mods' machines: a small buffer
 * on every face that cables and machines can draw from, which it also pushes into any neighbour that takes energy. The
 * buffer tops itself up for nothing, but a shaft only feels stress while energy is really being drawn.
 */
public class AlternatorBlockEntity extends KineticBlockEntity implements EngineMember {

	/** Sparks of charge made per tick, per RPM of the shaft. */
	private static final float CHARGE_PER_RPM = 0.01f;
	/** Stress per RPM the alternator puts on its shaft while it is charging or supplying power. */
	private static final float CHARGING_STRESS = 2;
	/** Ticks of full output the buffer holds, at the fastest shaft Create allows. */
	private static final int BUFFER_TICKS = 20;
	private static final int FASTEST_RPM = 256;
	/** Ticks after energy last left the buffer for which the shaft is still counted as supplying. */
	private static final int SUPPLY_GRACE = 10;
	/**
	 * Ticks after a battery last had room for which the shaft is still counted as charging. A spark engine takes a spark
	 * out of a full battery every time a plug fires, so without this the load would switch on and off with every firing.
	 */
	private static final int CHARGE_GRACE = 20;
	/** How quickly the charge rate follows what was put in last tick: about the last second. */
	private static final float RATE_SMOOTHING = 0.05f;
	/** Ticks between working out the share of the engine's torque and what the other alternators make. */
	private static final int READOUT_INTERVAL = 10;
	/** Kept: {@code Direction.values()} makes a new array each time it is asked. */
	private static final Direction[] SIDES = Direction.values();

	private static final BehaviourType<ScrollValueBehaviour> RATE_TYPE = new BehaviourType<>("alternator_charge_rate");

	/** How much of its full output the alternator is allowed, in four steps (see {@link ChargeRate}). */
	public ScrollValueBehaviour chargeRateDial;

	private @Nullable BlockPos primaryPos;
	/** Batteries of the engine this alternator touches, set by the engine. */
	private List<BlockPos> engineBatteries = List.of();
	private boolean charging;
	private boolean supplying;
	private int batteriesFound;
	private final Output output = new Output();
	/** Energy made but too small to store as a whole unit yet. */
	private double energyCarry;
	private int idleTicks = SUPPLY_GRACE;
	private int chargeHold;
	private final GhostRotation ghost = new GhostRotation();
	/** Alternators of the engine this one touches (this one included), set by the engine. */
	private List<BlockPos> engineAlternators = List.of();
	/** Charge actually put into batteries a tick, smoothed over about a second: worked out on the server, sent to the client. */
	private float chargeRate;
	/** See {@link #markBatteryCranked}. Not saved: the engine says it again every tick. */
	private long batteryCrankedUntil = Long.MIN_VALUE;
	/** Its stress as a share of the engine's rated torque, 0 to 1. */
	private float engineShare;
	/** How many alternators the engine has charging, and the charge they make together a tick. */
	private int fellows = 1;
	private float fellowRate;
	private int ticks;
	/**
	 * How much faster this shaft turns than the engine sees it: other than 1 only for an alternator of the engine on its own
	 * scaled shaft ({@code power.rpmScale}). Saved, so a loaded world does not feel the unscaled stress before the engine
	 * has looked.
	 */
	private double gearing = 1;
	/** The positions touching this one, in {@link #SIDES} order: made when first needed. */
	private BlockPos[] touching;
	/** What takes energy at each of those, as NeoForge keeps it while blocks change. */
	@SuppressWarnings("unchecked")
	private final BlockCapabilityCache<IEnergyStorage, Direction>[] takers = new BlockCapabilityCache[SIDES.length];
	/** The batteries of the tick being run, in the order found, and the same ones for looking up: kept, so finding them allocates nothing. */
	private final List<BatteryBlockEntity> found = new ArrayList<>();
	private final Set<BatteryBlockEntity> seen = new ReferenceOpenHashSet<>();

	public AlternatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		chargeRateDial = new ScrollValueBehaviour(CELang.translate("value.alternator_rate")
			.component(), this, new ValueBox()) {
			@Override
			public BehaviourType<?> getType() {
				return RATE_TYPE;
			}

			@Override
			public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
				tag.putInt("ChargeRateSetting", value);
			}

			@Override
			public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
				// An alternator saved before the dial has no key and reads as full output; a damaged one is held to the dial's range
				value = tag.contains("ChargeRateSetting") ? ChargeRate.clamp(tag.getInt("ChargeRateSetting")) : ChargeRate.DEFAULT_SETTING;
			}
		};
		chargeRateDial.between(ChargeRate.MIN_SETTING, ChargeRate.MAX_SETTING);
		chargeRateDial.value = ChargeRate.DEFAULT_SETTING;
		chargeRateDial.withFormatter(v -> ChargeRate.percent(v) + "%");
		// The load on the shaft follows the dial at once, not at the next change of charging
		chargeRateDial.withCallback(v -> {
			if (level != null && !level.isClientSide && hasNetwork())
				getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
		});
		behaviours.add(chargeRateDial);
	}

	/** The share of full output the dial allows, 0.25 to 1; 1 before the dial exists. */
	public float outputShare() {
		return chargeRateDial == null ? 1 : (float) ChargeRate.share(chargeRateDial.getValue());
	}

	/** A value box on any face the shaft does not run out of. */
	private static class ValueBox extends ValueBoxTransform.Sided {

		@Override
		protected Vec3 getSouthLocation() {
			return VecHelper.voxelSpace(8, 8, 14);
		}

		@Override
		protected boolean isSideActive(BlockState state, Direction direction) {
			return direction.getAxis() != state.getValue(BlockStateProperties.AXIS);
		}
	}

	public void attachToEngine(BlockPos primary, List<BlockPos> batteries, List<BlockPos> alternators) {
		if (primary.equals(primaryPos) && batteries.equals(engineBatteries) && alternators.equals(engineAlternators))
			return;
		primaryPos = primary;
		engineBatteries = List.copyOf(batteries);
		engineAlternators = List.copyOf(alternators);
	}

	/** The stress this alternator puts on its shaft as a share of the engine's rated torque, 0 to 1 (0 with no engine running). */
	public float engineShare() {
		return engineShare;
	}

	/** How many alternators the engine has, this one included. */
	public int fellowCount() {
		return fellows;
	}

	/** The charge all the engine's alternators make together, in sparks a tick lately. */
	public float fellowRate() {
		return fellowRate;
	}

	/** Sparks of charge this alternator has been putting into batteries a tick lately. */
	public float chargeRate() {
		return chargeRate;
	}

	/**
	 * Said by the engine each tick: its crank is being turned by a starter on the batteries alone, with nothing burning. An alternator
	 * then makes nothing, for what it made out of the batteries' own charge turned a dry engine for ever (it made about three times
	 * what the starter drew).
	 */
	public void markBatteryCranked() {
		if (level != null)
			batteryCrankedUntil = level.getGameTime() + 1;
	}

	private boolean batteryCranked() {
		return level != null && level.getGameTime() <= batteryCrankedUntil;
	}

	/** Called by the engine: see {@link #gearing}. */
	public void setGearing(double gearing) {
		if (this.gearing == gearing)
			return;
		this.gearing = gearing;
		if (level != null && !level.isClientSide && hasNetwork())
			getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
		sendData();
	}

	/** The shaft's speed as the engine sees it, RPM: what the charge and the energy are made from. */
	private float gearedSpeed() {
		return (float) (Math.abs(getSpeed()) / gearing);
	}

	/** Stress per RPM while charging or supplying: it shrinks as the shaft is geared up, so the SU stays the same. */
	private float loadPerRpm() {
		return (float) (CHARGING_STRESS * outputShare() * Balance.alternatorStress / gearing);
	}

	@Override
	public void detachFromEngine() {
		setGearing(1);
		batteryCrankedUntil = Long.MIN_VALUE;
		primaryPos = null;
		engineBatteries = List.of();
		engineAlternators = List.of();
	}

	/** The Forge Energy this alternator offers on every face: take only, nothing can be put in. */
	public IEnergyStorage energyOutput() {
		return output;
	}

	@Override
	public float calculateStressApplied() {
		lastStressApplied = charging || supplying ? loadPerRpm() : 0;
		return lastStressApplied;
	}

	private final TouchingBatteries beside = new TouchingBatteries();

	private BlockPos[] touching() {
		if (touching == null) {
			touching = new BlockPos[SIDES.length];
			for (int side = 0; side < SIDES.length; side++)
				touching[side] = worldPosition.relative(SIDES[side]);
		}
		return touching;
	}

	/**
	 * The batteries this alternator charges: those touching it, then those of its engine, each with its whole bank. None
	 * while the shaft is not turning. The list is reused by the next tick.
	 */
	private List<BatteryBlockEntity> batteries(boolean turning) {
		found.clear();
		seen.clear();
		if (!turning)
			return found;
		List<BatteryBlockEntity> last = null;
		for (int side = 0; side < SIDES.length; side++)
			last = addBank(beside.at(level, touching()[side], side), last);
		for (int i = 0; i < engineBatteries.size(); i++)
			last = addBank(LoadedBlocks.blockEntity(level, engineBatteries.get(i)) instanceof BatteryBlockEntity battery
				? battery
				: null, last);
		return found;
	}

	/** Adds the bank of {@code battery}, if there is one, and returns the last bank added. */
	private List<BatteryBlockEntity> addBank(@Nullable BatteryBlockEntity battery, List<BatteryBlockEntity> last) {
		if (battery == null)
			return last;
		List<BatteryBlockEntity> bank = battery.bank();
		// The members of a bank share one list, so a second battery of it brings nothing new
		if (bank != last)
			for (int i = 0; i < bank.size(); i++)
				if (seen.add(bank.get(i)))
					found.add(bank.get(i));
		return bank;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		ghost.tick(this);
		boolean turning = getSpeed() != 0 && !isOverStressed();
		List<BatteryBlockEntity> batteries = batteries(turning);
		float budget = turning && !batteryCranked() ? (float) (gearedSpeed() * CHARGE_PER_RPM * outputShare() * Balance.alternatorCharge) : 0;
		// A bank this alternator feeds takes nothing from a wire, full or not. Indexed loops, here as above: an iterator is
		// an allocation each tick unless the JIT happens to remove it
		for (int i = 0; i < batteries.size(); i++)
			batteries.get(i)
				.feedByAlternator();
		boolean wanted = false;
		for (int i = 0; i < batteries.size() && !wanted; i++)
			wanted = !batteries.get(i)
				.isFull();
		// The charge is shared out in proportion to the room each has, so a bank fills evenly
		float put = wanted ? BatteryBank.fill(batteries, budget) : 0;
		chargeRate += (put - chargeRate) * RATE_SMOOTHING;
		if (Math.abs(chargeRate) < 1e-3f)
			chargeRate = 0;
		batteriesFound = batteries.size();
		// An overstressed shaft reads as stopped, but the grace runs down through it instead of resetting: dropping the load
		// the moment the network overstresses, then restoring it the next tick, flipped the whole crank line between
		// stopped and turning every tick, and the throw and alternator were destroyed within a couple of seconds
		chargeHold = wanted ? CHARGE_GRACE : getTheoreticalSpeed() != 0 ? Math.max(0, chargeHold - 1) : 0;
		wanted = chargeHold > 0;

		boolean drawing = supplyEnergy(turning);
		boolean changed = wanted != charging || drawing != supplying;
		if (ticks++ % READOUT_INTERVAL == 0)
			changed |= updateReadout();
		if (wanted != charging && wanted)
			Achievements.award(level, List.of(worldPosition), Milestone.ALTERNATOR_CHARGING);
		if (drawing && !supplying)
			Achievements.award(level, List.of(worldPosition), Milestone.ENERGY_GENERATED);
		charging = wanted;
		supplying = drawing;
		if (changed) {
			if (hasNetwork())
				getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
			sendData();
		}
	}

	/**
	 * Works out what the goggles say about this alternator's part in the engine: its stress as a share of the engine's rated torque,
	 * and how much of what all the engine's alternators make is its own. Returns whether anything a player would see changed.
	 */
	private boolean updateReadout() {
		float share = 0;
		if (primaryPos != null && LoadedBlocks.blockEntity(level, primaryPos) instanceof CrankshaftBlockEntity crank
			&& crank.publishedCapacity() > 0)
			share = Math.min(1, loadPerRpm() / crank.publishedCapacity());
		int count = 0;
		float total = 0;
		// By index: an iterator would be the only thing a tick allocates
		for (int i = 0; i < engineAlternators.size(); i++)
			if (LoadedBlocks.blockEntity(level, engineAlternators.get(i)) instanceof AlternatorBlockEntity other) {
				count++;
				total += other.chargeRate;
			}
		if (count == 0) {
			count = 1;
			total = chargeRate;
		}
		boolean changed = Math.round(share * 100) != Math.round(engineShare * 100) || count != fellows
			|| Math.round(total * 200) != Math.round(fellowRate * 200) || Math.round(chargeRate * 200) != Math.round(syncedRate * 200);
		engineShare = share;
		fellows = count;
		fellowRate = total;
		syncedRate = chargeRate;
		return changed;
	}

	private float syncedRate;

	/** Forge Energy made each tick at the speed the shaft is turning, whole: what the goggles show. */
	public long energyPerTick() {
		return Math.round(gearedSpeed() * energyPerRpm());
	}

	/** Forge Energy made each tick for every RPM of the shaft, as the server's setting and the dial allow. */
	private double energyPerRpm() {
		return batteryCranked() ? 0 : CEConfig.ALTERNATOR_ENERGY.get() * outputShare();
	}

	/**
	 * Tops the buffer up from the shaft and pushes it into neighbours that take energy. Returns whether energy has been
	 * leaving it lately, which is when the shaft is made to work for it.
	 */
	private boolean supplyEnergy(boolean turning) {
		double perRpm = energyPerRpm();
		if (turning && perRpm > 0) {
			double made = gearedSpeed() * perRpm + energyCarry;
			int whole = (int) made;
			int stored = output.fill(Math.min(whole, output.space()));
			energyCarry = stored < whole ? 0 : made - whole;
		}
		for (int side = 0; side < SIDES.length; side++) {
			if (output.energy <= 0)
				break;
			// A battery is charged in sparks (see tick): pushing energy into it as well would charge it twice for the same stress
			if (beside.at(level, touching()[side], side) != null)
				continue;
			IEnergyStorage neighbour = takerAt(side);
			if (neighbour == null || !neighbour.canReceive())
				continue;
			// Another mod's answer: it can have taken no less than nothing and no more than there was
			int moved = Math.clamp(neighbour.receiveEnergy(output.energy, false), 0, output.energy);
			output.energy -= moved;
			output.drawn += moved;
		}
		idleTicks = output.drawn > 0 ? 0 : Math.min(SUPPLY_GRACE, idleTicks + 1);
		output.drawn = 0;
		return turning && idleTicks < SUPPLY_GRACE;
	}

	/** The energy storage touching face {@code side}, or null; none where the chunk is not loaded. */
	private @Nullable IEnergyStorage takerAt(int side) {
		BlockPos at = touching()[side];
		Direction from = SIDES[side].getOpposite();
		if (!(level instanceof ServerLevel server))
			return level.getCapability(Capabilities.EnergyStorage.BLOCK, at, from);
		if (takers[side] == null || takers[side].level() != server)
			takers[side] = BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, server, at, from);
		return takers[side].getCapability();
	}

	private static float finite(float value) {
		return Float.isFinite(value) ? value : 0;
	}

	private int capacity() {
		return (int) Math.max(1000, Math.min(Integer.MAX_VALUE / 2d, CEConfig.ALTERNATOR_ENERGY.get() * FASTEST_RPM * BUFFER_TICKS));
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putBoolean("Charging", charging);
		tag.putBoolean("Supplying", supplying);
		tag.putInt("Batteries", batteriesFound);
		tag.putFloat("ChargeRate", chargeRate);
		tag.putFloat("EngineShare", engineShare);
		tag.putInt("Fellows", fellows);
		tag.putFloat("FellowRate", fellowRate);
		tag.putDouble("Gearing", gearing);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		charging = tag.getBoolean("Charging");
		supplying = tag.getBoolean("Supplying");
		// No key, or a damaged one, reads as ungeared
		double saved = tag.getDouble("Gearing");
		gearing = saved > 0 && Double.isFinite(saved) ? Math.clamp(saved, 0.25, 12) : 1;
		batteriesFound = tag.getInt("Batteries");
		if (clientPacket) {
			chargeRate = finite(tag.getFloat("ChargeRate"));
			engineShare = Math.clamp(finite(tag.getFloat("EngineShare")), 0, 1);
			fellows = Math.clamp(tag.getInt("Fellows"), 1, 64);
			fellowRate = finite(tag.getFloat("FellowRate"));
		}
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.alternator")
			.forGoggles(tooltip);
		String key;
		ChatFormatting colour;
		if (charging) {
			key = "goggles.alternator.charging";
			colour = ChatFormatting.GREEN;
		} else if (supplying) {
			key = "goggles.alternator.supplying";
			colour = ChatFormatting.GREEN;
		} else if (batteriesFound == 0 && getSpeed() != 0) {
			key = "goggles.alternator.no_battery";
			colour = ChatFormatting.GOLD;
		} else {
			key = "goggles.alternator.idle";
			colour = ChatFormatting.GRAY;
		}
		if (supplying && charging)
			GoggleLines.add(CELang.translate("goggles.alternator.supplying")
				.style(ChatFormatting.GREEN), tooltip, 1);
		GoggleLines.add(CELang.translate(key)
			.style(colour), tooltip, 1);
		int allowed = chargeRateDial == null ? 100 : ChargeRate.percent(chargeRateDial.getValue());
		if (allowed < 100)
			GoggleLines.add(CELang.translate("goggles.alternator.limited", allowed)
				.style(ChatFormatting.GRAY), tooltip, 1);
		if (charging && chargeRate > 0)
			GoggleLines.add(CELang.translate("goggles.alternator.rate", BatteryEnergy.shown(chargeRate))
				.style(ChatFormatting.DARK_GREEN), tooltip, 1);
		if (fellows > 1 && fellowRate > 0)
			GoggleLines.add(CELang.translate("goggles.alternator.fellows", fellows, Math.round(chargeRate / fellowRate * 100))
				.style(ChatFormatting.GRAY), tooltip, 1);
		if ((charging || supplying) && engineShare > 0)
			GoggleLines.add(CELang.translate("goggles.alternator.share", Math.max(1, Math.round(engineShare * 100)))
				.style(ChatFormatting.GOLD), tooltip, 1);
		if (supplying)
			GoggleLines.add(CELang.translate("goggles.alternator.energy",
					energyPerTick())
				.style(ChatFormatting.DARK_GREEN), tooltip, 1);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}

	/** The buffer: anything may take from it, nothing may put in. */
	private final class Output implements IEnergyStorage {

		private int energy;
		/** Energy that has left since the tick began, taken by neighbours or by anything drawing from the capability. */
		private int drawn;

		private int space() {
			return capacity() - energy;
		}

		private int fill(int amount) {
			int added = Math.max(0, Math.min(amount, space()));
			energy += added;
			return added;
		}

		@Override
		public int receiveEnergy(int toReceive, boolean simulate) {
			return 0;
		}

		@Override
		public int extractEnergy(int toExtract, boolean simulate) {
			int out = Math.max(0, Math.min(toExtract, energy));
			if (!simulate) {
				energy -= out;
				drawn += out;
			}
			return out;
		}

		@Override
		public int getEnergyStored() {
			return energy;
		}

		@Override
		public int getMaxEnergyStored() {
			return capacity();
		}

		@Override
		public boolean canExtract() {
			return true;
		}

		@Override
		public boolean canReceive() {
			return false;
		}
	}
}
