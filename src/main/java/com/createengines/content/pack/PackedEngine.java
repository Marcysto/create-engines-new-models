package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineAnchor;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineMount;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.WearKeeper;
import com.createengines.engine.sim.EngineSimulation;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.GearRatios;
import com.createengines.registry.CEDataMaps;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A design running as a packed engine (benchtop designer, docs/ROADMAP-3.0.md): the design filled into its own level, the real
 * scanner's engine hosted on the design's crank, and everything the world would have done for it done here instead. A design
 * level is never ticked by the server, so the pack ticks the crank itself (stage 0's findings, in the roadmap entry):
 * <ul>
 * <li>the engine is scanned once and given to the crank with {@code adoptLayout}. A pack in the world takes up the crank's
 * saved motion, so it stands until a starter against its casing turns it over ({@link EngineMount}); one that is only measured
 * or tried has its crank already turning;</li>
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

	/** Revolutions a minute the crank of a pack that is measured or tried is already turning at, as a starter would have it. */
	public static final double STARTING_RPM = 300;

	/** Most kinetic blocks looked through for the drive line, as the designer's check does. */
	private static final int DRIVE_LIMIT = PackRules.DRIVE_LIMIT;

	private final DesignLevel design;
	private final PackSize size;
	private final CrankshaftBlockEntity crank;
	private final Map<BlockPos, Float> ratios;
	private final List<KineticBlockEntity> driven = new ArrayList<>();
	private final List<BlockPos> blocks;
	private final PackPorts ports;
	private final PackStores stores;
	private final PackSignals signals;
	private @Nullable IFluidHandler fluids;
	/** What clients are told of the stores' levels, set once by {@link #start}. */
	private PackTanks tanks;
	/** The wear mode the engine was built under: its controller reads each part's faults once, when it is built. */
	private final boolean builtWithWear = Tuning.wearMode;
	/** What had failed in the engine when it was last built, and how often it has been built again since it started. */
	private Map<BlockPos, Integer> failed = Map.of();
	private int failedTurbos;
	private int rebuilds;
	private int ticks;
	private boolean closed;

	private PackedEngine(DesignLevel design, List<BlockPos> blocks, PackSize size, CrankshaftBlockEntity crank,
		Map<BlockPos, Float> ratios, PackPorts ports, PackStores stores) {
		this.ports = ports;
		this.stores = stores;
		this.design = design;
		this.blocks = blocks;
		this.signals = PackSignals.of(design, blocks);
		this.size = size;
		this.crank = crank;
		this.ratios = ratios;
		for (BlockPos pos : ratios.keySet())
			if (!pos.equals(crank.getBlockPos()) && design.getBlockEntity(pos) instanceof KineticBlockEntity be)
				driven.add(be);
		if (builtWithWear)
			readFailures();
	}

	/**
	 * Fills a design level with the design, at {@code size}, standing at {@code anchor} in {@code world}, its engine warm and
	 * already turning: for one that is measured or tried, with no starter to put against it.
	 *
	 * @return the running pack, or null if the design holds no working engine (the designer refuses those before it packs)
	 */
	public static @Nullable PackedEngine start(Level world, BlockPos anchor, PackedDesign design, PackSize size) {
		return start(world, anchor, design, size, null);
	}

	/**
	 * The same for a pack in the world: its engine carries on from the motion its crank was saved with, at rest if it has none,
	 * and is turned over by the starters {@code mount} finds against it.
	 */
	static @Nullable PackedEngine start(Level world, BlockPos anchor, PackedDesign design, PackSize size,
		@Nullable EngineMount mount) {
		DesignLevel level = new DesignLevel(CORNER, world);
		design.fill(level, CORNER, world);
		List<BlockPos> blocks = new ArrayList<>(design.entries()
			.size());
		for (PackedDesign.Entry entry : design.entries()) {
			BlockPos at = CORNER.offset(entry.offset());
			blocks.add(at);
			// One recorded at work still says it drives the network, and would not say so again to the pack's own
			if (level.getBlockEntity(at) instanceof CrankshaftBlockEntity crank)
				crank.detachFromEngine();
		}
		PackRules.Result verdict = PackRules.check(level, blocks);
		EngineLayout layout = verdict.layout();
		if (!verdict.accepted() || layout == null
			|| !(level.getBlockEntity(layout.primary()) instanceof CrankshaftBlockEntity crank))
			return null;

		crank.anchorTo(new EngineAnchor(world, anchor, CEDataMaps.packFigures(size)
			.scale(), mount));
		// With no mount its crank is already turning, warmed through and oiled; a mounted one takes what the crank saved
		crank.adoptLayout(layout, mount != null ? null
			: new EngineController.Motion(0, EngineSimulation.rpmToOmega(STARTING_RPM), 1, 1, 0, 1, Thermal.NORMAL, false, null));
		List<BlockPos> crankLine = crankLine(layout);
		Map<BlockPos, Float> ratios = GearRatios.from(level, crankLine, DRIVE_LIMIT);
		PackedEngine engine = new PackedEngine(level, blocks, size, crank, ratios,
			PackPorts.find(level, blocks, ratios, crankLine, layout.members()), PackStores.of(level, blocks, verdict.roles()));
		engine.tanks = new PackTanks(level, design.size(), engine.stores.at());
		return engine;
	}

	/**
	 * The casing a design stands in at {@code size}, its pack's cell where the output shaft leaves. A design with no working
	 * engine has its pack at the corner and no shaft.
	 */
	public static PackCasing casing(Level world, PackedDesign design, PackSize size) {
		SchematicLevel level = design.build(world, CORNER);
		List<BlockPos> blocks = new ArrayList<>();
		for (PackedDesign.Entry entry : design.entries())
			blocks.add(CORNER.offset(entry.offset()));
		PackRules.Result verdict = PackRules.check(level, blocks);
		EngineLayout layout = verdict.layout();
		if (!verdict.accepted() || layout == null)
			return PackCasing.of(design, size, null, null);
		List<BlockPos> crankLine = crankLine(layout);
		PackPorts ports = PackPorts.find(level, blocks, GearRatios.from(level, crankLine, DRIVE_LIMIT), crankLine, layout.members());
		BlockPos output = ports.output();
		return PackCasing.of(design, size, output == null ? null : output.subtract(CORNER), ports.face());
	}

	/**
	 * Whether a design has fuel for its engine, as it would run: in a head or rotor housing, or in a tank that pipes join to it,
	 * which feeds them ({@link PackStores}).
	 *
	 * @param roles what {@link PackRules#check} made of each block
	 */
	public static boolean fuelled(Level design, List<BlockPos> blocks, Map<BlockPos, PackRules.Role> roles) {
		return PackStores.of(design, blocks, roles)
			.fuel() > 0;
	}

	private static List<BlockPos> crankLine(EngineLayout layout) {
		return layout.segments()
			.stream()
			.map(EngineLayout.Segment::pos)
			.toList();
	}

	/** Where the design meets the world: the faces that take fluid and the shaft the pack turns. */
	public PackPorts ports() {
		return ports;
	}

	/**
	 * What fills the engine's tanks: every head, rotor housing, oil pan and radiator of the design and then its fluid stores, as
	 * one, so fuel, oil and coolant each go where the engine would take them in the world ({@link PackStores}).
	 */
	public IFluidHandler fluids() {
		if (fluids == null)
			fluids = stores.inlet();
		return fluids;
	}

	/** The stores' levels as clients are told of them. */
	PackTanks tanks() {
		return tanks;
	}

	/** Hands the design the redstone the pack's faces receive ({@link PackSignals}); call before {@link #tick}. */
	public void signals(ToIntFunction<Direction> faces) {
		signals.feed(faces);
	}

	/** Tells the engine what the pack's network asks of it, SU: no network reaches its own level. */
	void mountedStress(float stress) {
		crank.mountedStress(stress);
	}

	/** One tick of the engine: the drive line follows the crank, the stores feed it, then the crank runs the engine. */
	public void tick() {
		float turning = crank.getTheoreticalSpeed();
		for (KineticBlockEntity be : driven)
			be.setSpeed(turning * ratios.get(be.getBlockPos()));
		stores.tick();
		crank.tick();
		ticks++;
		if (builtWithWear && ticks % WearKeeper.INTERVAL == 0 && readFailures())
			rebuild();
	}

	/**
	 * Stops the crank dead, as water does: the engine is as warm and as oily as it was, and stands until a starter turns it
	 * over again. Nothing to do for one already standing.
	 */
	void halt() {
		EngineController engine = crank.controller();
		EngineController.Motion moving = engine == null ? null : engine.motion();
		if (moving == null || moving.omega() == 0)
			return;
		EngineLayout layout = engine.layout();
		crank.releaseEngine();
		crank.adoptLayout(layout, new EngineController.Motion(moving.angle(), 0, moving.direction(), moving.film(), moving.dilution(),
			moving.condition(), moving.temperature(), moving.motored(), moving.source()));
	}

	/** Looks at what has failed in the engine: true if that is not what it was built with. */
	private boolean readFailures() {
		EngineController engine = crank.controller();
		if (engine == null)
			return false;
		Map<BlockPos, Integer> now = WearKeeper.wearFaults(design, engine.layout());
		int turbos = WearKeeper.failedTurbos(design, engine.layout());
		if (now.equals(failed) && turbos == failedTurbos)
			return false;
		failed = now;
		failedTurbos = turbos;
		return true;
	}

	/**
	 * Builds the engine again round a part that has failed, turning as it was. The world's topology index does it for an engine in
	 * the world, and knows nothing of a design level: a thrown rod's cylinder would go on firing.
	 */
	private void rebuild() {
		rebuilds++;
		EngineLayout now = PackRules.check(design, blocks)
			.layout();
		EngineLayout was = crank.controller()
			.layout();
		if (now == null || now.equals(was) || !now.primary()
			.equals(was.primary()))
			crank.rebuildEngine();
		else
			crank.adoptLayout(now, null);
	}

	/** How often a failed part has had the engine built again: the design no longer looks as it did when this grows. */
	public int rebuilds() {
		return rebuilds;
	}

	/** What is heard and seen in the design comes out in the world from here on, at the pack's size; until then nobody notices it. */
	public void open(Level world, BlockPos corner) {
		design.open(new DesignOutlet(world, CORNER, Vec3.atLowerCornerOf(corner), 1.0 / size.divisor(), size.loudness(), size.pitch()));
	}

	/** The pack is gone from the world, or measured: lets go of what the game keeps of its level. It does nothing from then on. */
	public void close() {
		closed = true;
		design.forget();
	}

	/**
	 * Whether this engine is done with, closed or because the wear mode has been switched since it was built. An engine in the world is then rebuilt by the world's
	 * topology index; a design level is in none, so the packed block starts the pack again from {@link #snapshot} instead, and until
	 * it does the engine does nothing.
	 */
	public boolean stale() {
		return closed || builtWithWear != Tuning.wearMode;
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

	/** The design as a client would be told of it, for {@link PackView}. */
	public PackedDesign seen() {
		return PackedDesign.seen(design, blocks);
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
