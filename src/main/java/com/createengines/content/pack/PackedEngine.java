package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.engine.EngineAnchor;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.EngineSimulation;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.GearRatios;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.fluid.CombinedTankWrapper;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A design running as a packed engine (benchtop designer, docs/ROADMAP-3.0.md): the design filled into its own level, the real
 * scanner's engine hosted on the design's crank, and everything the world would have done for it done here instead. A design
 * level is never ticked by the server, so the pack ticks the crank itself (stage 0's findings, in the roadmap entry):
 * <ul>
 * <li>the engine is scanned once and given to the crank with {@code adoptLayout}, its crank already turning, since no network
 * runs inside to start it;</li>
 * <li>every kinetic block of the drive line is given its speed from the crank's, through the ratios Create's own propagation
 * gives ({@link GearRatios}), since no network sets them;</li>
 * <li>the world around the engine (air, biome, pollution) is read at the block the pack stands in, and the size is applied to
 * the cylinders and the radiators, both through an {@link EngineAnchor}.</li>
 * </ul>
 * What it offers the world is {@link #speed} and {@link #capacity}; the packed block publishes them to its own network. A pack
 * does not save here: the design (and with it every block's data) is what the packed block stores.
 */
public final class PackedEngine {

	/** Where the design level's cells are: far from every loaded chunk, so nothing in it is also in the world. */
	public static final BlockPos CORNER = new BlockPos(1_000_000, 64, 1_000_000);

	/** Revolutions a minute a pack's crank is turning at when it starts: what its own starter will do. */
	public static final double STARTING_RPM = 300;

	/** Most kinetic blocks looked through for the drive line, as the bench's check does. */
	private static final int DRIVE_LIMIT = PackRules.DRIVE_LIMIT;

	private final SchematicLevel design;
	private final PackSize size;
	private final CrankshaftBlockEntity crank;
	private final Map<BlockPos, Float> ratios;
	private final List<KineticBlockEntity> driven = new ArrayList<>();
	private final List<BlockPos> blocks;
	private final PackPorts ports;
	private @Nullable IFluidHandler fluids;
	/** The wear mode the engine was built under: its controller reads each part's faults once, when it is built. */
	private final boolean builtWithWear = Tuning.wearMode;

	private PackedEngine(SchematicLevel design, List<BlockPos> blocks, PackSize size, CrankshaftBlockEntity crank,
		Map<BlockPos, Float> ratios, PackPorts ports) {
		this.ports = ports;
		this.design = design;
		this.blocks = blocks;
		this.size = size;
		this.crank = crank;
		this.ratios = ratios;
		for (BlockPos pos : ratios.keySet())
			if (!pos.equals(crank.getBlockPos()) && design.getBlockEntity(pos) instanceof KineticBlockEntity be)
				driven.add(be);
	}

	/**
	 * Fills a design level with the design and starts its engine, at {@code size}, standing at {@code anchor} in {@code world}.
	 *
	 * @return the running pack, or null if the design holds no working engine (the bench refuses those before it packs)
	 */
	public static @Nullable PackedEngine start(Level world, BlockPos anchor, PackedDesign design, PackSize size) {
		SchematicLevel level = design.build(world, CORNER);
		List<BlockPos> blocks = new ArrayList<>(design.entries()
			.size());
		for (PackedDesign.Entry entry : design.entries())
			blocks.add(CORNER.offset(entry.offset()));
		PackRules.Result verdict = PackRules.check(level, blocks);
		EngineLayout layout = verdict.layout();
		if (!verdict.accepted() || layout == null
			|| !(level.getBlockEntity(layout.primary()) instanceof CrankshaftBlockEntity crank))
			return null;

		crank.anchorTo(new EngineAnchor(world, anchor, size.scale()));
		EngineController.Motion spinning = new EngineController.Motion(0, EngineSimulation.rpmToOmega(STARTING_RPM), 1, 1, 0, 1,
			Thermal.NORMAL, false, null);
		crank.adoptLayout(layout, spinning);
		List<BlockPos> crankLine = layout.segments()
			.stream()
			.map(EngineLayout.Segment::pos)
			.toList();
		Map<BlockPos, Float> ratios = GearRatios.from(level, crankLine, DRIVE_LIMIT);
		return new PackedEngine(level, blocks, size, crank, ratios, PackPorts.find(level, blocks, ratios, crankLine, layout.members()));
	}

	/** Where the design meets the world: the faces that take fluid and the shaft the pack turns. */
	public PackPorts ports() {
		return ports;
	}

	/**
	 * What fills the engine's tanks: every head, rotor housing, oil pan and radiator of the design as one, so fuel, oil and coolant
	 * each go where the engine would take them in the world. No flow is simulated pipe by pipe.
	 */
	public IFluidHandler fluids() {
		if (fluids == null) {
			List<IFluidHandler> holders = new ArrayList<>();
			for (BlockEntity be : design.getBlockEntities())
				if (be instanceof CylinderHeadBlockEntity head)
					holders.add(head.fluidCapability());
				else if (be instanceof RotorHousingBlockEntity housing)
					holders.add(housing.fluidCapability());
			for (BlockEntity be : design.getBlockEntities())
				if (be instanceof SumpBlockEntity sump)
					holders.add(sump.fluidCapability());
				else if (be instanceof RadiatorBlockEntity radiator)
					holders.add(radiator.fluidCapability());
			fluids = new CombinedTankWrapper(holders.toArray(IFluidHandler[]::new));
		}
		return fluids;
	}

	/** One tick of the engine: the drive line follows the crank, then the crank runs the engine. */
	public void tick() {
		float turning = crank.getTheoreticalSpeed();
		for (KineticBlockEntity be : driven)
			be.setSpeed(turning * ratios.get(be.getBlockPos()));
		crank.tick();
	}

	/**
	 * Whether the wear mode has been switched since this engine was built. An engine in the world is then rebuilt by the world's
	 * topology index; a design level is in none, so the packed block starts the pack again from {@link #snapshot} instead, and until
	 * it does the engine does nothing.
	 */
	public boolean stale() {
		return builtWithWear != Tuning.wearMode;
	}

	public PackSize size() {
		return size;
	}

	/**
	 * The design as it stands now, every block's data as it has run (fuel, wear, heat): what the packed block saves, so a pack
	 * that is unloaded and loaded again carries on, not starts afresh.
	 */
	public PackedDesign snapshot() {
		return PackedDesign.capture(design, blocks);
	}

	/** The design level the engine runs in. */
	public SchematicLevel level() {
		return design;
	}

	/** The engine's crankshaft, the primary of the engine hosted in the design. */
	public CrankshaftBlockEntity crank() {
		return crank;
	}

	/** What the engine reports, or null before its first tick. */
	public @Nullable EngineSummary summary() {
		return crank.summary();
	}

	/**
	 * The speed the output shaft turns at, in rotations a minute (signed), as the pack offers it to a network: the crank's, through
	 * the gears, belts or chains between it and the shaft that leaves the design ({@link PackPorts}).
	 */
	public float speed() {
		return crank.getTheoreticalSpeed() * ports.ratio();
	}

	/** The stress capacity the engine offers at that speed, as it would offer to a network. */
	public float capacity() {
		return crank.publishedCapacity();
	}
}
