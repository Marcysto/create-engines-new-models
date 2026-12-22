package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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
	@GameTest(template = "empty")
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
	@GameTest(template = "empty")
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
}
