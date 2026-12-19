package com.createengines.gametest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.compat.deepseas.DeepSeasCompat;
import com.createengines.compat.sable.SableCompat;
import com.createengines.engine.topology.CylinderFault;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Create: Deep Seas finds the sealed compartments of a submarine by itself once the structure carries one of its controller
 * blocks, and floods them with real water when the hull is holed. A hollow hull with its Creative Oxygenator is built round
 * the test engine; each test first asks the mod whether it holds the room dry, so a hull it never recognised cannot pass or
 * fail for the wrong reason. {@code runGameTestServerDeepSeas} loads the mod and sets
 * {@code create_engines.requireDeepSeas}; without the mod each test passes at once.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DeepSeasCompatGameTests {

	private static boolean absent(GameTestHelper helper) {
		if (ModList.get()
			.isLoaded(DeepSeasCompat.MOD_ID))
			return false;
		helper.assertTrue(!Boolean.getBoolean("create_engines.requireDeepSeas"), "This run is Deep Seas' and it is not loaded");
		helper.succeed();
		return true;
	}

	private static SubmergedHull hull(GameTestHelper helper, boolean piped) {
		SubmergedHull hull = new SubmergedHull(helper, piped, (level, origin) -> {
			var block = BuiltInRegistries.BLOCK
				.getOptional(ResourceLocation.fromNamespaceAndPath(DeepSeasCompat.MOD_ID, "creative_oxygenator"))
				.orElse(null);
			helper.assertTrue(block != null, "Deep Seas has no creative oxygenator");
			level.setBlock(origin.offset(4, 6, 2), block.defaultBlockState(), 3);
		});
		// The mod scans a hull on a thread of its own, which a server running its ticks back to back would outrun
		EveryTick.run(helper, () -> {
			hull.tick(helper.getTick());
			NormalPace.hold(hull.level);
		});
		return hull;
	}

	/** Whether the mod itself holds any of the room's air beside the cylinder dry. */
	private static boolean driedByTheMod(SubmergedHull hull) {
		for (Direction first : Direction.values())
			for (Direction second : Direction.values()) {
				BlockPos beside = hull.cylinder.relative(first)
					.relative(second);
				if (hull.level.getBlockState(beside)
					.isAir() && DeepSeasCompat.keptDry(hull.level, SableCompat.worldPosition(hull.level, beside)))
					return true;
			}
		return false;
	}

	/** Three blocks of the hull's floor, nearest the cylinder. */
	private static List<BlockPos> floorUnderTheCylinder(SubmergedHull hull) {
		var floor = new ArrayList<BlockPos>();
		int lowest = Integer.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(hull.held.inPlot(), hull.held.plotMax())) {
			if (!hull.level.getBlockState(pos)
				.is(Blocks.STONE))
				continue;
			if (pos.getY() < lowest) {
				lowest = pos.getY();
				floor.clear();
			}
			if (pos.getY() == lowest && hull.level.getBlockState(pos.above())
				.isAir())
				floor.add(pos.immutable());
		}
		floor.sort(Comparator.comparingDouble(pos -> pos.distSqr(hull.cylinder)));
		return List.copyOf(floor.subList(0, Math.min(3, floor.size())));
	}

	private static void takeOutWater(SubmergedHull hull) {
		for (BlockPos pos : BlockPos.betweenClosed(hull.held.inPlot(), hull.held.plotMax()))
			if (hull.level.getBlockState(pos)
				.is(Blocks.WATER))
				hull.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
	}

	private static String describe(SubmergedHull hull) {
		return "dried by the mod " + driedByTheMod(hull) + ", faults " + hull.faults();
	}

	private static void log(String format, Object... args) {
		org.slf4j.LoggerFactory.getLogger(DeepSeasCompatGameTests.class)
			.info("Deep Seas: " + format, args);
	}

	@GameTest(template = "empty_large", timeoutTicks = 900, batch = "deepseas-sealed")
	public static void anEngineSealedInACompartmentKeepsRunningUnderWater(GameTestHelper helper) {
		if (absent(helper))
			return;
		SubmergedHull hull = hull(helper, false);
		helper.runAtTickTime(400, () -> {
			log("sealed hull, {}", describe(hull));
			hull.releaseStarter();
		});
		helper.runAtTickTime(700, () -> {
			log("sealed hull, starter long released, {}", describe(hull));
			String problem = !driedByTheMod(hull) ? "the mod never dried the hull: " + describe(hull) : hull.notRunning();
			hull.clear();
			CompatChecks.settle(helper, "deepseas.dry-hull", problem);
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 1900, batch = "deepseas-holed")
	public static void aHoledHullFloodsTheEngineAndPatchingItDriesIt(GameTestHelper helper) {
		if (absent(helper))
			return;
		SubmergedHull hull = hull(helper, false);
		var hole = new ArrayList<BlockPos>();
		var results = new LinkedHashMap<String, String>();
		helper.runAtTickTime(400, () -> {
			helper.assertTrue(driedByTheMod(hull) && !CylinderFault.SUBMERGED.in(hull.faults()),
				"The hull should start dry: " + describe(hull));
			hole.addAll(floorUnderTheCylinder(hull));
			helper.assertTrue(!hole.isEmpty(), "No floor to hole");
			for (BlockPos pos : hole)
				hull.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
		});
		helper.runAtTickTime(900, () -> {
			log("hull holed, {}", describe(hull));
			results.put("deepseas.flooded", CylinderFault.SUBMERGED.in(hull.faults()) ? null
				: "the hull is holed and the engine does not report it is underwater: " + describe(hull));
			for (BlockPos pos : hole)
				hull.level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
			takeOutWater(hull);
		});
		// The starter is still engaged: the drained engine is cranked back to life, then left to itself
		helper.runAtTickTime(1400, () -> {
			log("hole patched, {}", describe(hull));
			takeOutWater(hull);
			hull.releaseStarter();
		});
		helper.runAtTickTime(1700, () -> {
			results.put("deepseas.drained", hull.notRunning());
			hull.clear();
			CompatChecks.settleAll(helper, results);
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 700, batch = "deepseas-outside")
	public static void anExhaustThatOpensOutsideTheCompartmentStaysFlooded(GameTestHelper helper) {
		if (absent(helper))
			return;
		SubmergedHull hull = hull(helper, true);
		helper.runAtTickTime(500, () -> {
			log("exhaust led through the wall, {}", describe(hull));
			String problem = !driedByTheMod(hull) ? "a pipe through the wall left the hull undried: " + describe(hull)
				: CylinderFault.SUBMERGED.in(hull.faults()) ? "the engine reads as underwater: " + describe(hull)
					: CylinderFault.EXHAUST_FLOODED.in(hull.faults()) ? null
						: "its exhaust opens into the sea and does not report it flooded: " + describe(hull);
			hull.clear();
			CompatChecks.settle(helper, "deepseas.outside-wet", problem);
		});
	}
}
