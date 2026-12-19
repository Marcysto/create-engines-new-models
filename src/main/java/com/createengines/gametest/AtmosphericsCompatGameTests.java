package com.createengines.gametest;

import java.util.LinkedHashMap;

import com.createengines.CreateEngines;
import com.createengines.engine.topology.CylinderFault;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Create: Atmospherics dries the sealed spaces of a moving structure's hull under water by itself, and its Ballast Valve
 * floods them. A real hollow hull is built round the test engine, put on a structure and held in water; the test never
 * registers a dry space of its own, and first asks the mod whether it found one, so a hull it never recognised cannot pass
 * or fail for the wrong reason. {@code runGameTestServerAtmospherics} loads the mod and sets
 * {@code create_engines.requireAtmospherics}; without the mod each test passes at once. Its classes are reached by name, as
 * it is never compiled against.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class AtmosphericsCompatGameTests {

	private static final String MOD = "aeronauticswinds";
	private static final String HULL_DRY = "com.enzonic.aeronauticswinds.ocean.contact.HullDry";

	private static boolean absent(GameTestHelper helper) {
		if (ModList.get()
			.isLoaded(MOD))
			return false;
		helper.assertTrue(!Boolean.getBoolean("create_engines.requireAtmospherics"), "This run is Atmospherics' and it is not loaded");
		helper.succeed();
		return true;
	}

	/**
	 * @param piped whether the exhaust is led out through the hull's wall
	 * @param valve whether a Ballast Valve is set into the roof
	 */
	private static SubmergedHull hull(GameTestHelper helper, boolean piped, boolean valve) {
		return new SubmergedHull(helper, piped, (level, origin) -> {
			if (!valve)
				return;
			var block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(MOD, "ballast_valve"))
				.orElse(null);
			helper.assertTrue(block != null, "Atmospherics has no ballast valve");
			level.setBlock(origin.offset(4, 6, 2), block.defaultBlockState(), 3);
		});
	}

	/** {dry cells, flooded spaces, whether Sable has been told of a dry region}, as the mod counts them. */
	private static int[] described(SubmergedHull hull) {
		Object structure = SableTestSupport.structure(hull.level, hull.held);
		try {
			return (int[]) Class.forName(HULL_DRY)
				.getMethod("describe", Class.forName("dev.ryanhcode.sable.sublevel.SubLevel"))
				.invoke(null, structure);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Atmospherics' hull drying is not asked the way this test asks it", e);
		}
	}

	private static boolean driedByTheMod(SubmergedHull hull) {
		int[] described = described(hull);
		return described[0] > 0 && described[2] == 1;
	}

	private static String describe(SubmergedHull hull) {
		return java.util.Arrays.toString(described(hull)) + ", faults " + hull.faults();
	}

	private static void log(String format, Object... args) {
		org.slf4j.LoggerFactory.getLogger(AtmosphericsCompatGameTests.class)
			.info("Atmospherics: " + format, args);
	}

	@GameTest(template = "empty_large", timeoutTicks = 700, batch = "atmospherics-sealed")
	public static void anEngineSealedInAHullKeepsRunningUnderWater(GameTestHelper helper) {
		if (absent(helper))
			return;
		SubmergedHull hull = hull(helper, false, false);
		EveryTick.run(helper, () -> hull.tick(helper.getTick()));
		helper.runAtTickTime(200, () -> {
			log("sealed hull {}", describe(hull));
			hull.releaseStarter();
		});
		helper.runAtTickTime(500, () -> {
			log("sealed hull, starter long released, {}", describe(hull));
			String problem = !driedByTheMod(hull) ? "the mod never dried the hull: " + describe(hull) : hull.notRunning();
			hull.clear();
			CompatChecks.settle(helper, "atmospherics.dry-hull", problem);
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 1000, batch = "atmospherics-valve")
	public static void aBallastValveFloodsTheEngineRoomAndClosingItDriesIt(GameTestHelper helper) {
		if (absent(helper))
			return;
		SubmergedHull hull = hull(helper, false, true);
		EveryTick.run(helper, () -> hull.tick(helper.getTick()));
		BlockPos[] power = new BlockPos[1];
		var results = new LinkedHashMap<String, String>();
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(driedByTheMod(hull) && !CylinderFault.SUBMERGED.in(hull.faults()),
				"The hull should start dry: " + describe(hull));
			var valve = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MOD, "ballast_valve"));
			power[0] = SableTestSupport.find(hull.level, hull.held, valve)
				.above();
			hull.level.setBlock(power[0], Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
		});
		helper.runAtTickTime(320, () -> {
			log("valve powered, {}", describe(hull));
			results.put("atmospherics.flooded", CylinderFault.SUBMERGED.in(hull.faults()) ? null
				: "the valve is open and the engine does not report it is underwater: " + describe(hull));
			hull.level.setBlock(power[0], Blocks.AIR.defaultBlockState(), 3);
		});
		// The starter is still engaged: the drained engine is cranked back to life, then left to itself
		helper.runAtTickTime(500, () -> {
			log("valve closed, {}", describe(hull));
			hull.releaseStarter();
		});
		helper.runAtTickTime(800, () -> {
			results.put("atmospherics.drained", hull.notRunning());
			hull.clear();
			CompatChecks.settleAll(helper, results);
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 500, batch = "atmospherics-outside")
	public static void anExhaustThatOpensOutsideTheHullStaysFlooded(GameTestHelper helper) {
		if (absent(helper))
			return;
		SubmergedHull hull = hull(helper, true, false);
		EveryTick.run(helper, () -> hull.tick(helper.getTick()));
		helper.runAtTickTime(300, () -> {
			log("exhaust led through the wall, {}", describe(hull));
			String problem = !driedByTheMod(hull) ? "a pipe through the wall left the hull undried: " + describe(hull)
				: CylinderFault.SUBMERGED.in(hull.faults()) ? "the engine reads as underwater: " + describe(hull)
					: CylinderFault.EXHAUST_FLOODED.in(hull.faults()) ? null
						: "its exhaust opens into the sea and does not report it flooded: " + describe(hull);
			hull.clear();
			CompatChecks.settle(helper, "atmospherics.outside-wet", problem);
		});
	}
}
