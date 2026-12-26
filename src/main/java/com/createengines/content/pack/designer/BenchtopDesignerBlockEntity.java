package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.createengines.content.pack.BenchtopDesignerBlock;
import com.createengines.content.pack.DesignOutlet;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.head.CylinderHeadBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.EngineController;
import com.createengines.engine.sim.PlateFigures;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.topology.EngineLayout;
import com.mojang.logging.LogUtils;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What a Benchtop Designer holds (docs/ROADMAP-3.0.md, stage 2): the build standing on it, a stash of parts, and
 * what the designer says of the build. The server owns all of it; a client is sent the build as it is seen and the report.
 */
public class BenchtopDesignerBlockEntity extends SmartBlockEntity {

	private static final Logger LOGGER = LogUtils.getLogger();

	/** Slots of the designer's own stash of parts. */
	public static final int STASH_SLOTS = 20;

	/** Ticks the figures stay wanted after a screen last asked. */
	private static final int WATCHED_FOR = 20;
	/** Parts set down on the bench are small: heard as loud and as high as this beside the full-size blocks. */
	private static final float LOUDNESS = 0.6f;
	private static final float PITCH = 1.2f;

	private final ItemStackHandler stash = new ItemStackHandler(STASH_SLOTS) {
		@Override
		protected void onContentsChanged(int slot) {
			setChanged();
		}
	};

	/** The build as saved; what {@link #build} is read from when first wanted, since a loading block has no level yet. */
	private CompoundTag saved = new CompoundTag();
	private @Nullable DesignerBuild build;
	private DesignerReport report = DesignerReport.EMPTY;
	/** The report has been worked out from the build that stands now. */
	private boolean reported;
	/** The wear mode it was worked out under, which decides whether wear and failures count. */
	private boolean reportedWithWear;

	/** The design being run only to be measured, while a screen is open; thrown away once it has been. */
	private @Nullable DesignerMeasuring measuring;
	/** Every size has been run for the build that stands. */
	private boolean rated;
	private int watched;
	/** The build being tried out by a player, or null. */
	private @Nullable DesignerTrial trial;

	private final DesignerHistory history = new DesignerHistory();

	/** On the client: how many steps the server says can be taken back and done again. */
	private int undos, redos;

	/** On the client: the build as the server last sent it, and a count of how often it has, so a view knows it is stale. */
	private CompoundTag seen = new CompoundTag();
	private int sent;
	/** On the client: the cells a belt or chain has been run through so far. */
	private List<BlockPos> linked = List.of();

	public BenchtopDesignerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	public ItemStackHandler stash() {
		return stash;
	}

	/** The build on this designer, on the server. */
	public DesignerBuild build() {
		if (build == null) {
			build = new DesignerBuild(level, new DesignOutlet(level, DesignerGrid.at(BlockPos.ZERO), Vec3.atCenterOf(worldPosition),
				1.0 / DesignerGrid.WIDTH, LOUDNESS, PITCH));
			try {
				build.read(saved);
			} catch (IllegalArgumentException e) {
				LOGGER.warn("The benchtop designer at {} holds a build that cannot be read, so it shows as empty", worldPosition, e);
			}
		}
		return build;
	}

	public PackSize packSize() {
		return BenchtopDesignerBlock.sizeOf(getBlockState());
	}

	public DesignerReport report() {
		if (!reported && level != null && !level.isClientSide)
			assess();
		return report;
	}

	DesignerHistory history() {
		return history;
	}

	/** The build as last saved: a tag of its own each time the build changes, never written to after. */
	CompoundTag saved() {
		return saved;
	}

	/** On the client: whether the build is a draft. */
	public boolean drafting() {
		return DesignerBuild.drafted(seen);
	}

	/** On the client: whether a step can be taken back. */
	public boolean canUndo() {
		return undos > 0;
	}

	/** On the client: whether a step taken back can be made again. */
	public boolean canRedo() {
		return redos > 0;
	}

	/** Call after the build or the size changed: saves it, judges it again and sends it. */
	public void changed() {
		saved = build().save();
		assess();
		setChanged();
		sendData();
	}

	/** A screen is open on this designer: keep measuring what stands on it. */
	public void watch() {
		if (watched <= 0 && !reported)
			report();
		else if (reported && reportedWithWear != Tuning.wearMode) {
			assess();
			sendData();
		}
		watched = WATCHED_FOR;
		if (measuring == null && !rated && report.packs() && report.fuelled())
			startMeasuring();
	}

	/** Works the report out from the build as it stands. */
	private void assess() {
		reported = true;
		reportedWithWear = Tuning.wearMode;
		stopMeasuring();
		stopTrial();
		rated = false;
		DesignerBuild standing = build();
		List<BlockPos> blocks = standing.blocks();
		if (blocks.isEmpty()) {
			report = DesignerReport.EMPTY;
			return;
		}
		PackRules.Result verdict = PackRules.check(standing.level(), blocks);
		List<BlockPos> offenders = verdict.offenders()
			.stream()
			.limit(DesignerReport.MAX_OFFENDERS)
			.map(DesignerGrid::cellOf)
			.toList();
		int cylinders = verdict.layout() == null ? 0 : verdict.layout()
			.cylinders()
			.size();
		int faults = 0;
		List<BlockPos> faulty = new ArrayList<>();
		List<Integer> faultsAt = new ArrayList<>();
		if (verdict.layout() != null)
			for (EngineLayout.Cylinder cylinder : verdict.layout()
				.cylinders())
				if (cylinder.faults() != 0) {
					faults |= cylinder.faults();
					if (faulty.size() < DesignerReport.MAX_OFFENDERS) {
						faulty.add(DesignerGrid.cellOf(cylinder.pos()));
						faultsAt.add(cylinder.faults());
					}
				}
		int cells = 0;
		Direction shaft = null;
		if (verdict.accepted()) {
			PackCasing casing = casingOf(standing, blocks);
			cells = casing == null || casing.volume() > PackSize.MAX_CELLS ? -1 : (int) casing.volume();
			shaft = casing == null ? null : casing.face();
		}
		report = new DesignerReport(false, verdict.reason(), offenders, cylinders, faults, faulty, faultsAt, cells, shaft,
			fuelled(standing, blocks), false, null, 0, List.of(), List.of());
	}

	/** The casing the build would pack into, or null when it is more than a design may be. */
	private @Nullable PackCasing casingOf(DesignerBuild standing, List<BlockPos> blocks) {
		try {
			return PackedEngine.casing(level, PackedDesign.capture(standing.level(), blocks), packSize());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static boolean fuelled(DesignerBuild standing, List<BlockPos> blocks) {
		for (BlockPos pos : blocks) {
			BlockEntity entity = standing.level()
				.getBlockEntity(pos);
			IFluidHandler holds = entity instanceof CylinderHeadBlockEntity head ? head.fluidCapability()
				: entity instanceof RotorHousingBlockEntity housing ? housing.fluidCapability() : null;
			if (holds == null)
				continue;
			for (int tank = 0; tank < holds.getTanks(); tank++)
				if (!holds.getFluidInTank(tank)
					.isEmpty())
					return true;
		}
		return false;
	}

	private void stopMeasuring() {
		if (measuring != null)
			measuring.close();
		measuring = null;
	}

	/** Whether the build is being tried out. */
	public boolean trying() {
		return trial != null;
	}

	private void stopTrial() {
		if (trial != null)
			trial.close();
		trial = null;
	}

	/**
	 * Tries the build out for {@code player} with these controls, starting it if it is not running; with {@code on} false, stops
	 * it.
	 */
	void tryOut(ServerPlayer player, int container, boolean on, float throttle, float load) {
		if (!on || !report().packs() || !report.fuelled()) {
			stopTrial();
			return;
		}
		if (trial == null) {
			DesignerBuild standing = build();
			trial = DesignerTrial.start(level, worldPosition, PackedDesign.capture(standing.level(), standing.blocks()), packSize());
		}
		if (trial != null)
			trial.control(player, container, throttle, load);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		stopMeasuring();
		stopTrial();
		if (build != null)
			build.forget();
	}

	private void startMeasuring() {
		DesignerBuild standing = build();
		measuring = new DesignerMeasuring(level, worldPosition, PackedDesign.capture(standing.level(), standing.blocks()), packSize());
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (trial != null && !trial.tick())
			stopTrial();
		if (watched > 0)
			watched--;
		if (watched <= 0 || measuring == null || !measuring.tick())
			return;
		report = report.withRuns(measuring.runs());
		// The figures of the size the designer is set to, which is run first
		DesignerRun run = report.run(packSize().ordinal());
		if (!report.measured()) {
			PlateFigures figures = run.figures();
			report = report.withFigures(figures == null ? null : figures.at((float) EngineController.speedScale()), run.fuel())
				.withFirings(measuring.firings());
		}
		if (measuring.done()) {
			stopMeasuring();
			rated = true;
		}
		sendData();
	}

	/** Every block of the build taken off, highest first, and what breaking it gives handed to {@code back}. */
	public List<BlockPos> highestFirst() {
		List<BlockPos> blocks = new ArrayList<>(build().blocks());
		java.util.Collections.reverse(blocks);
		return blocks;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.put("Stash", stash.serializeNBT(registries));
		if (!clientPacket) {
			tag.put("Build", saved);
			return;
		}
		tag.put("Report", report().save());
		tag.putInt("Undo", history.undos());
		tag.putInt("Redo", history.redos());
		// The build is laid out in a level of its own, which needs the world's: none before the block is in one
		if (level == null)
			return;
		tag.put("Seen", build().seen());
		long[] cells = build().links()
			.cells()
			.stream()
			.mapToLong(BlockPos::asLong)
			.toArray();
		if (cells.length > 0)
			tag.putLongArray("Linked", cells);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		if (tag.contains("Stash")) {
			// A handler takes its size from the tag: a damaged one must not resize the stash, or ask for the memory
			CompoundTag held = tag.getCompound("Stash")
				.copy();
			held.putInt("Size", STASH_SLOTS);
			stash.deserializeNBT(registries, held);
		}
		if (clientPacket) {
			report = DesignerReport.load(tag.getCompound("Report"));
			undos = tag.getInt("Undo");
			redos = tag.getInt("Redo");
			seen = tag.getCompound("Seen");
			linked = LongStream.of(tag.getLongArray("Linked"))
				.mapToObj(BlockPos::of)
				.toList();
			sent++;
			return;
		}
		saved = tag.getCompound("Build");
		build = null;
		reported = false;
		history.forget();
	}

	/** On the client: the build as it is seen, and {@link #sent} to tell when it has changed. */
	public CompoundTag seen() {
		return seen;
	}

	/** On the client: the cells a belt or chain has been run through so far, in order. */
	public List<BlockPos> linked() {
		return linked;
	}

	public int sent() {
		return sent;
	}
}
