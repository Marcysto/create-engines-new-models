package com.createengines.content.pack;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.GoggleLines;
import com.createengines.content.SavedNumbers;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CELang;
import com.createengines.registry.CEComponents;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A packed engine standing in the world (benchtop designer, docs/ROADMAP-3.0.md): it holds a {@link PackedDesign} and its
 * {@link PackSize}, runs them as a {@link PackedEngine} on the server, and offers the engine's speed and stress capacity to the
 * kinetic network on its output face, as a crankshaft does. What it saves is the design as it has run, so a pack that is
 * unloaded or reloaded carries on with its fuel and wear.
 * <p>
 * A pack never runs underwater, whatever its pipes join: submerged, it offers nothing and its engine is not ticked.
 */
public class PackedEngineBlockEntity extends GeneratingKineticBlockEntity {

	private @Nullable PackedDesign design;
	private PackSize size = PackSize.HALF;
	/** The running engine, built from {@link #design} on the first server tick; never saved, the design is. */
	private @Nullable PackedEngine engine;
	/** The design holds no working engine (or could not be read): it is kept as it is, and does nothing. */
	private boolean refused;

	private float publishedSpeed;
	private float publishedCapacity;
	/** What the engine inside reports: kept on the server as it changes and sent to the client, for the goggles. */
	private @Nullable EngineSummary summary;

	/** One handler for each face and one for none, made once: see {@link PackedFluidPort}. */
	private final PackedFluidPort[] ports = new PackedFluidPort[7];

	public PackedEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		for (int i = 0; i < ports.length; i++)
			ports[i] = new PackedFluidPort(i == 6 ? null : Direction.values()[i], () -> engine);
	}

	/** Puts a design in this block, at a size, replacing what it held; it starts running on the next tick. */
	public void pack(PackedDesign design, PackSize size) {
		this.design = design;
		this.size = size;
		this.engine = null;
		this.refused = false;
		setChanged();
		sendData();
	}

	public @Nullable PackedDesign design() {
		return design;
	}

	public PackSize size() {
		return size;
	}

	/** The engine running inside, or null before its first tick, when it holds none, or on the client. */
	public @Nullable PackedEngine engine() {
		return engine;
	}

	/** The fluid handler of one face (null is the unsided one), for the capability: see {@link PackedFluidPort}. */
	public IFluidHandler fluidCapability(@Nullable Direction side) {
		return ports[side == null ? 6 : side.ordinal()];
	}

	/** Whether the design it holds has no engine that can run, so it sits idle. */
	public boolean refused() {
		return refused;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide || design == null || refused)
			return;
		if (level.getFluidState(worldPosition)
			.is(FluidTags.WATER)) {
			offer(0, 0);
			return;
		}
		if (engine != null && engine.stale()) {
			// The wear mode was switched: start again from what it has run, as a rebuilt engine in the world would carry on
			design = engine.snapshot();
			engine = null;
		}
		if (engine == null) {
			engine = PackedEngine.start(level, worldPosition, design, size);
			if (engine == null) {
				refused = true;
				return;
			}
		}
		engine.tick();
		offer(engine.speed(), engine.capacity());
		EngineSummary reported = engine.summary();
		if (reported != null && (summary == null || reported.differsFrom(summary))) {
			summary = reported;
			sendData();
		}
	}

	/** What the engine inside reported last: on the client, what the server sent. Null before the engine's first tick. */
	public @Nullable EngineSummary summary() {
		return summary;
	}

	private void offer(float speed, float capacity) {
		if (capacity != publishedCapacity) {
			publishedCapacity = capacity;
			if (hasNetwork() && publishedSpeed != 0)
				notifyStressCapacityChange(calculateAddedStressCapacity());
		}
		if (speed != publishedSpeed) {
			publishedSpeed = speed;
			updateGeneratedRotation();
		}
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

	/** The design as it stands now, every block's data as it has run; the one a save, a break and unpacking all take. Null when it holds none. */
	public @Nullable PackedDesign currentDesign() {
		return design == null ? null : engine != null ? engine.snapshot() : design;
	}

	/** The design as it has run and its size, the one tag a save and the packed block's item both hold. Null when it holds none. */
	private @Nullable CompoundTag packedTag() {
		PackedDesign current = currentDesign();
		return current == null ? null : packedTag(current, size);
	}

	/** The tag form of a design at a size, which the bench puts on a new Packed Engine item and {@link #readPacked} reads. */
	public static CompoundTag packedTag(PackedDesign design, PackSize size) {
		CompoundTag tag = new CompoundTag();
		tag.put("Design", design.save());
		tag.putInt("PackSize", size.ordinal());
		return tag;
	}

	/** Takes a design and size from {@link #packedTag}'s form; a damaged or oversized one leaves the block idle, not crashed. */
	private void readPacked(CompoundTag tag, HolderLookup.Provider registries) {
		int saved = tag.getInt("PackSize");
		size = saved >= 0 && saved < PackSize.values().length ? PackSize.values()[saved] : PackSize.HALF;
		engine = null;
		refused = false;
		try {
			design = tag.contains("Design", Tag.TAG_COMPOUND) ? PackedDesign.load(tag.getCompound("Design"), registries) : null;
		} catch (IllegalArgumentException e) {
			design = null;
		}
	}

	// The block's item keeps the design, so breaking a pack and placing it again loses nothing

	@Override
	protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		CompoundTag packed = packedTag();
		if (packed != null)
			components.set(CEComponents.PACKED_DESIGN.get(), packed);
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput components) {
		super.applyImplicitComponents(components);
		CompoundTag packed = components.get(CEComponents.PACKED_DESIGN.get());
		if (packed == null || level == null)
			return;
		readPacked(packed, level.registryAccess());
		setChanged();
		sendData();
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		tag.putFloat("PackSpeed", publishedSpeed);
		tag.putFloat("PackCapacity", publishedCapacity);
		tag.putInt("PackSize", size.ordinal());
		CompoundTag packed = clientPacket ? null : packedTag();
		if (packed != null)
			tag.put("Design", packed.get("Design"));
		if (clientPacket && summary != null)
			tag.put("Summary", summary.write());
		super.write(tag, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		publishedSpeed = SavedNumbers.read(tag, "PackSpeed", 0);
		publishedCapacity = SavedNumbers.read(tag, "PackCapacity", 0);
		if (clientPacket) {
			int saved = tag.getInt("PackSize");
			size = saved >= 0 && saved < PackSize.values().length ? PackSize.values()[saved] : PackSize.HALF;
		} else if (tag.contains("Design", Tag.TAG_COMPOUND))
			readPacked(tag, registries);
		if (clientPacket)
			summary = tag.contains("Summary", Tag.TAG_COMPOUND) ? EngineSummary.read(tag.getCompound("Summary")) : null;
		super.read(tag, registries, clientPacket);
	}

	// Goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		if (design == null)
			return false;
		CELang.translate("goggles.pack", EngineBench.sizeName(size))
			.forGoggles(tooltip);
		GoggleLines.add(CELang.translate("goggles.pack.figures", Math.round(size.output() * 100), Math.round((size.fuel() - 1) * 100),
			Math.round(size.cooling() * 100))
			.style(ChatFormatting.GRAY), tooltip, 1);
		if (refused)
			GoggleLines.add(CELang.translate("goggles.pack.refused")
				.style(ChatFormatting.RED), tooltip, 1);
		else if (summary != null)
			CrankshaftBlockEntity.addEngineTooltip(tooltip, summary, isPlayerSneaking);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}
}
