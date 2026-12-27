package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.config.CEConfig;
import java.util.List;
import java.util.Map;

import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineAirProbe;
import com.createengines.engine.EngineAnchor;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.Altitude;
import com.createengines.engine.sim.BiomeAir;
import com.createengines.engine.sim.EngineSimulation;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.engine.topology.GearRatios;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 0 (docs/ROADMAP-3.0.md): the scanner on a catnip {@link SchematicLevel}, the level a packed
 * engine's design would live in. Findings are in the roadmap entry.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackSpikeGameTests {

	/** Far from every loaded chunk, so nothing in the design is also in the real world. */
	private static final BlockPos FAR = new BlockPos(1_000_000, 64, 1_000_000);

	/** The same engine, built in a design level far away, scans to the same shape as built in the world. */
	@GameTest(template = "empty", batch = "pack-spike")
	public static void aDesignLevelScansLikeTheWorld(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		EngineLayout real = EngineScanner.scan(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY));
		helper.assertTrue(real != null, "The world engine should scan");

		// A plain design level: its cells read as loaded wherever the anchor is, so the scanner needs no adapter for that
		SchematicLevel design = new SchematicLevel(FAR, helper.getLevel());
		TestEngine.build(design, FAR, true);
		EngineLayout packed = EngineScanner.scan(design, FAR.offset(TestEngine.PRIMARY));
		helper.assertTrue(packed != null, "The design should scan");
		helper.assertTrue(!packed.incomplete() && !packed.broken(), "The design should be whole: " + packed);

		helper.assertTrue(packed.cylinders().size() == real.cylinders().size(),
			"Cylinders " + packed.cylinders().size() + " against " + real.cylinders().size());
		helper.assertTrue(packed.segments().size() == real.segments().size(), "Crank segments differ");
		helper.assertTrue(packed.ports().size() == real.ports().size(), "Port networks differ");
		helper.assertTrue(packed.camLines().size() == real.camLines().size(), "Cam lines differ");
		helper.assertTrue(packed.heads().size() == real.heads().size(), "Heads differ");
		helper.assertTrue(packed.members().size() == real.members().size(), "Members differ");
		helper.succeed();
	}

	/**
	 * What a pack's own tick would do: adopt the scanned layout on the design's crank and tick it by hand, since a design
	 * level is never ticked by the server. Nothing may throw, and the engine must report a summary.
	 */
	@GameTest(template = "empty", batch = "pack-spike")
	public static void aDesignCrankHostsAnEngineAndTicks(GameTestHelper helper) {
		SchematicLevel design = new SchematicLevel(FAR, helper.getLevel());
		TestEngine.build(design, FAR, true);
		BlockPos primary = FAR.offset(TestEngine.PRIMARY);
		EngineLayout layout = EngineScanner.scan(design, primary);
		helper.assertTrue(layout != null, "The design should scan");

		CrankshaftBlockEntity crank = (CrankshaftBlockEntity) design.getBlockEntity(primary);
		helper.assertTrue(crank != null, "The design's crank should have a block entity");
		helper.assertTrue(crank.getLevel() == design, "The block entity should belong to the design level, not the world: "
			+ crank.getLevel());
		crank.adoptLayout(layout, null);
		helper.assertTrue(crank.controller() != null, "The crank should host a controller");
		for (int i = 0; i < 40; i++)
			crank.tick();
		helper.assertTrue(crank.summary() != null, "The hosted engine should report a summary");
		helper.succeed();
	}

	/**
	 * A design level does not run neighbour updates, so a block whose state follows its neighbours (a chain drive joined to the
	 * next) keeps the state it was placed with. A design is therefore filled the way a blueprint fills it: with the final states
	 * and data of an engine built in the world.
	 */
	private static void copyEngine(GameTestHelper helper, SchematicLevel design) {
		BlockPos from = helper.absolutePos(BlockPos.ZERO);
		TestEngine.build(helper.getLevel(), from, true);
		for (int x = 0; x <= 7; x++)
			for (int y = 0; y <= 6; y++)
				for (int z = 0; z <= 6; z++) {
					BlockPos offset = new BlockPos(x, y, z);
					var state = helper.getLevel().getBlockState(from.offset(offset));
					if (state.isAir())
						continue;
					BlockPos at = FAR.offset(offset);
					design.setBlock(at, state, 3);
					var source = helper.getLevel().getBlockEntity(from.offset(offset));
					var target = design.getBlockEntity(at);
					if (source != null && target != null)
						target.loadWithComponents(source.saveWithFullMetadata(helper.getLevel().registryAccess()),
							helper.getLevel().registryAccess());
				}
	}

	/** The speed of the cam against the crank, read through Create's rotation propagation in a level that never ticks. */
	@GameTest(template = "empty", batch = "pack-spike")
	public static void aDesignsGearRatioIsReadThroughCreate(GameTestHelper helper) {
		SchematicLevel design = new SchematicLevel(FAR, helper.getLevel());
		copyEngine(helper, design);
		EngineLayout layout = EngineScanner.scan(design, FAR.offset(TestEngine.PRIMARY));
		helper.assertTrue(layout != null, "The design should scan");
		List<BlockPos> crankLine = layout.segments().stream().map(EngineLayout.Segment::pos).toList();
		Map<BlockPos, Float> ratios = GearRatios.from(design, crankLine, 64);
		BlockPos lobe = layout.camLines().get(0).segments().get(0);
		Float ratio = ratios.get(lobe);
		helper.assertTrue(ratio != null, "The cam should be joined to the crank through the gearing: " + ratios.keySet());
		helper.assertTrue(Math.abs(Math.abs(ratio) - 0.5f) < 1e-3, "The cam should turn at half the crank, not " + ratio);
		helper.succeed();
	}

	/**
	 * A design engine started the way a pack's own starter will (a crank already turning), with the cam's speed set from the
	 * gear ratio, runs on its own fuel and air, and publishes a speed and a capacity.
	 */
	@GameTest(template = "empty", batch = "pack-spike", timeoutTicks = 600)
	public static void aDesignEngineRunsOnItsOwn(GameTestHelper helper) {
		SchematicLevel design = new SchematicLevel(FAR, helper.getLevel());
		copyEngine(helper, design);
		// The test engine's starter is switched on by a redstone block; a pack has no starter running until it is told to
		design.removeBlock(FAR.offset(TestEngine.STARTER_POWER), false);
		BlockPos primary = FAR.offset(TestEngine.PRIMARY);
		EngineLayout layout = EngineScanner.scan(design, primary);
		helper.assertTrue(layout != null, "The design should scan");
		CrankshaftBlockEntity crank = (CrankshaftBlockEntity) design.getBlockEntity(primary);
		EngineController.Motion spinning = new EngineController.Motion(0, EngineSimulation.rpmToOmega(300), 1, 1, 0, 1,
			Thermal.NORMAL, false, null);
		var head = (com.createengines.content.head.CylinderHeadBlockEntity) design.getBlockEntity(FAR.offset(TestEngine.HEAD));
		int fuelBefore = head.tank().getFluidAmount();
		helper.assertTrue(fuelBefore > 0, "The design's head should hold the fuel it was copied with: " + fuelBefore);
		crank.adoptLayout(layout, spinning);

		List<BlockPos> crankLine = layout.segments().stream().map(EngineLayout.Segment::pos).toList();
		Map<BlockPos, Float> ratios = GearRatios.from(design, crankLine, 64);
		CamshaftBlockEntity cam = (CamshaftBlockEntity) design.getBlockEntity(layout.camLines().get(0).segments().get(0));
		float ratio = ratios.get(cam.getBlockPos());
		for (int i = 0; i < 400; i++) {
			cam.setSpeed(crank.getTheoreticalSpeed() * ratio);
			crank.tick();
		}
		EngineSummary summary = crank.summary();
		helper.assertTrue(summary != null, "The engine should report a summary");
		helper.assertTrue(summary.state() == EngineState.RUNNING, "The engine should run on its own: " + summary
			+ ", fuel " + fuelBefore + " -> " + head.tank().getFluidAmount() + ", crank speed " + crank.getTheoreticalSpeed() + ", capacity " + crank.publishedCapacity());
		helper.assertTrue(crank.publishedCapacity() > 0, "The engine should offer capacity: " + crank.publishedCapacity());
		helper.succeed();
	}

	private static void setBiomeAir(boolean on) {
		CEConfig.BIOME_INTAKE_AIR.set(on);
		CEConfig.BIOME_INTAKE_AIR.save();
		CEConfig.applyTuning();
	}

	/** The air an engine should read in the block at {@code pos}: Sable's own pressure where it gives one, else by height. */
	private static double airAt(Level level, BlockPos pos) {
		double pressure = Tuning.sableAirPressure ? SableCompat.airPressure(level, pos) : Double.NaN;
		return Double.isNaN(pressure) ? Altitude.density(pos.getY() + 0.5) : pressure;
	}

	/**
	 * An engine in a design level reads the world at its anchor, the block the pack stands in, not at the far-off design cell:
	 * its air thins with the anchor's height, and (with the setting on) takes the anchor's biome for its intake air.
	 */
	@GameTest(template = "empty", batch = "pack-spike", timeoutTicks = 200)
	public static void aDesignEngineReadsTheWorldAtItsAnchor(GameTestHelper helper) {
		boolean thinning = Tuning.altitudeThinning;
		try {
			Tuning.altitudeThinning = true;
			// Through the config and saved, as the biome air tests do: a config saved by an earlier test is read back mid-test
			setBiomeAir(true);
			SchematicLevel design = new SchematicLevel(FAR, helper.getLevel());
			copyEngine(helper, design);
			BlockPos primary = FAR.offset(TestEngine.PRIMARY);
			EngineLayout layout = EngineScanner.scan(design, primary);
			helper.assertTrue(layout != null, "The design should scan");
			CrankshaftBlockEntity crank = (CrankshaftBlockEntity) design.getBlockEntity(primary);

			// Without an anchor the engine reads its own cell, which is at sea level here: full air by height, though Sable's
			// curve already has it a little thinner
			double atCell = airAt(design, primary);
			helper.assertTrue(SableCompat.installed() || atCell == 1, "The design cell should be at sea level: " + atCell);
			crank.adoptLayout(layout, null);
			helper.assertTrue(Math.abs(EngineAirProbe.ambientDensity(crank.controller()) - atCell) < 1e-9,
				"Air at the design cell should be " + atCell + ": " + EngineAirProbe.ambientDensity(crank.controller()));
			crank.releaseEngine();

			BlockPos high = helper.absolutePos(new BlockPos(0, 0, 0)).atY(300);
			crank.anchorTo(new EngineAnchor(helper.getLevel(), high));
			crank.adoptLayout(layout, null);
			// The engine reads the middle of the block, as it does for a Sable structure
			double expected = airAt(helper.getLevel(), high);
			helper.assertTrue(expected < atCell, "A block at 300 should have thinner air than the design cell: " + expected);
			helper.assertTrue(Math.abs(EngineAirProbe.ambientDensity(crank.controller()) - expected) < 1e-9,
				"The engine should breathe the air at its anchor, " + expected + ", not " + EngineAirProbe.ambientDensity(crank.controller()));
			for (int i = 0; i < 30; i++)
				crank.tick();
			float celsius = crank.summary() == null ? EngineSummary.NO_AIR_READING : crank.summary().intakeCelsius();
			float world = (float) BiomeAir.celsius(helper.getLevel()
				.getNoiseBiome(QuartPos.fromBlock(high.getX()), QuartPos.fromBlock(high.getY()), QuartPos.fromBlock(high.getZ()))
				.value()
				.getBaseTemperature());
			helper.assertTrue(Math.abs(celsius - world) < 0.01f, "The intake air should be the anchor's biome, " + world + ", not " + celsius);
			helper.succeed();
		} finally {
			Tuning.altitudeThinning = thinning;
			setBiomeAir(true);
		}
	}
}
