package com.createengines.gametest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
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
	/** Where in the test the engine is built; the hull goes round it. */
	private static final BlockPos ENGINE = new BlockPos(10, 3, 8);

	private static boolean absent(GameTestHelper helper) {
		if (ModList.get()
			.isLoaded(MOD))
			return false;
		helper.assertTrue(!Boolean.getBoolean("create_engines.requireAtmospherics"), "This run is Atmospherics' and it is not loaded");
		helper.succeed();
		return true;
	}

	/** An engine on a structure, sealed in a hull, held where it is with water put all round it. */
	private static final class Hull {

		final ServerLevel level;
		final SableTestSupport.Held held;
		final BlockPos crank;
		final BlockPos cylinder;
		private final PocketTestSupport.Pin pin = new PocketTestSupport.Pin();
		private final List<BlockPos> water = new ArrayList<>();

		/**
		 * @param piped whether the exhaust is led out through the hull's wall on a manifold, in place of an outlet in the room
		 * @param valve whether a Ballast Valve is set into the roof
		 */
		Hull(GameTestHelper helper, boolean piped, boolean valve) {
			level = helper.getLevel();
			BlockPos origin = helper.absolutePos(ENGINE);
			TestEngine.build(level, origin, true);
			if (piped)
				leadExhaustOut(helper);
			for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(8, 6, 5))) {
				int x = pos.getX() - origin.getX(), y = pos.getY() - origin.getY(), z = pos.getZ() - origin.getZ();
				boolean wall = x == -1 || x == 8 || y == -1 || y == 6 || z == -1 || z == 5;
				if (wall && level.getBlockState(pos)
					.isAir())
					level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
			}
			if (valve) {
				var block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(MOD, "ballast_valve"))
					.orElse(null);
				helper.assertTrue(block != null, "Atmospherics has no ballast valve");
				level.setBlock(origin.offset(4, 6, 2), block.defaultBlockState(), 3);
			}
			held = SableTestSupport.assemble(level, origin.offset(-2, -1, -1), origin.offset(8, 6, 5), 200);
			crank = SableTestSupport.find(level, held, CEBlocks.CRANKSHAFT.get());
			cylinder = SableTestSupport.find(level, held, CEBlocks.CYLINDER.get());
			helper.assertTrue(crank != null && cylinder != null, "The engine did not move into the structure: "
				+ SableTestSupport.contents(level, held));
		}

		/** Manifolds from the head westwards through the wall's plane, with the outlet outside the hull. */
		private void leadExhaustOut(GameTestHelper helper) {
			BlockPos head = ENGINE.offset(TestEngine.HEAD);
			helper.setBlock(ENGINE.offset(TestEngine.EXHAUST), Blocks.AIR);
			BlockPos[] pipes = {head.west(), head.west(2), head.west(3)};
			for (BlockPos pipe : pipes)
				helper.setBlock(pipe, EngineRigs.placePipe(helper, CEBlocks.EXHAUST_MANIFOLD.get(), pipe)
					.setValue(ManifoldBlock.CONNECTIONS.get(Direction.EAST), true)
					.setValue(ManifoldBlock.CONNECTIONS.get(Direction.WEST), true));
			helper.setBlock(head.west(4), CEBlocks.EXHAUST_OUTLET.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.WEST));
		}

		/** Every tick: the structure is held still, and from the tenth the water is round it. */
		void tick(long tick) {
			var structure = SableTestSupport.structureOf(level, held);
			if (structure != null)
				pin.hold(level, structure);
			if (tick == 10)
				flood();
		}

		private void flood() {
			BlockPos a = SableCompat.worldBlockPos(level, held.inPlot());
			BlockPos b = SableCompat.worldBlockPos(level, held.plotMax());
			for (BlockPos pos : BlockPos.betweenClosed(
				new BlockPos(Math.min(a.getX(), b.getX()) - 3, Math.min(a.getY(), b.getY()) - 3, Math.min(a.getZ(), b.getZ()) - 3),
				new BlockPos(Math.max(a.getX(), b.getX()) + 3, Math.max(a.getY(), b.getY()) + 4, Math.max(a.getZ(), b.getZ()) + 3)))
				if (level.getBlockState(pos)
					.isAir()) {
					level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
					water.add(pos.immutable());
				}
		}

		/** Takes the structure and its sea out of the world, so neither is there for the tests that run after. */
		void clear() {
			var structure = SableTestSupport.structureOf(level, held);
			if (structure != null)
				PocketTestSupport.remove(level, structure);
			for (BlockPos pos : water)
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
		}

		/** {dry cells, flooded spaces, whether Sable has been told of a dry region}, as the mod counts them. */
		int[] described() {
			Object structure = SableTestSupport.structure(level, held);
			try {
				return (int[]) Class.forName(HULL_DRY)
					.getMethod("describe", Class.forName("dev.ryanhcode.sable.sublevel.SubLevel"))
					.invoke(null, structure);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException("Atmospherics' hull drying is not asked the way this test asks it", e);
			}
		}

		boolean driedByTheMod() {
			int[] described = described();
			return described[0] > 0 && described[2] == 1;
		}

		void releaseStarter() {
			BlockPos redstone = SableTestSupport.find(level, held, Blocks.REDSTONE_BLOCK);
			if (redstone != null)
				level.setBlock(redstone, Blocks.AIR.defaultBlockState(), 3);
		}

		int faults() {
			return ((CrankshaftBlockEntity) level.getBlockEntity(crank)).controller()
				.layout()
				.cylinders()
				.get(0)
				.faults();
		}

		/** Null while the engine runs dry, and otherwise what is wrong with it. */
		String notRunning() {
			EngineSummary summary = ((CrankshaftBlockEntity) level.getBlockEntity(crank)).summary();
			if (CylinderFault.SUBMERGED.in(faults()))
				return "the engine reads as underwater";
			return summary != null && summary.state() == EngineState.RUNNING ? null
				: "the engine is not running: " + (summary == null ? "no summary" : summary.state());
		}

		String describe() {
			return java.util.Arrays.toString(described()) + ", faults " + faults();
		}
	}

	private static void log(String format, Object... args) {
		org.slf4j.LoggerFactory.getLogger(AtmosphericsCompatGameTests.class)
			.info("Atmospherics: " + format, args);
	}

	@GameTest(template = "empty_large", timeoutTicks = 700, batch = "atmospherics-sealed")
	public static void anEngineSealedInAHullKeepsRunningUnderWater(GameTestHelper helper) {
		if (absent(helper))
			return;
		Hull hull = new Hull(helper, false, false);
		EveryTick.run(helper, () -> hull.tick(helper.getTick()));
		helper.runAtTickTime(200, () -> {
			log("sealed hull {}", hull.describe());
			hull.releaseStarter();
		});
		helper.runAtTickTime(500, () -> {
			log("sealed hull, starter long released, {}", hull.describe());
			String problem = !hull.driedByTheMod() ? "the mod never dried the hull: " + hull.describe() : hull.notRunning();
			hull.clear();
			CompatChecks.settle(helper, "atmospherics.dry-hull", problem);
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 1000, batch = "atmospherics-valve")
	public static void aBallastValveFloodsTheEngineRoomAndClosingItDriesIt(GameTestHelper helper) {
		if (absent(helper))
			return;
		Hull hull = new Hull(helper, false, true);
		EveryTick.run(helper, () -> hull.tick(helper.getTick()));
		BlockPos[] power = new BlockPos[1];
		var results = new LinkedHashMap<String, String>();
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(hull.driedByTheMod() && !CylinderFault.SUBMERGED.in(hull.faults()),
				"The hull should start dry: " + hull.describe());
			var valve = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MOD, "ballast_valve"));
			power[0] = SableTestSupport.find(hull.level, hull.held, valve)
				.above();
			hull.level.setBlock(power[0], Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
		});
		helper.runAtTickTime(320, () -> {
			log("valve powered, {}", hull.describe());
			results.put("atmospherics.flooded", CylinderFault.SUBMERGED.in(hull.faults()) ? null
				: "the valve is open and the engine does not report it is underwater: " + hull.describe());
			hull.level.setBlock(power[0], Blocks.AIR.defaultBlockState(), 3);
		});
		// The starter is still engaged: the drained engine is cranked back to life, then left to itself
		helper.runAtTickTime(500, () -> {
			log("valve closed, {}", hull.describe());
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
		Hull hull = new Hull(helper, true, false);
		EveryTick.run(helper, () -> hull.tick(helper.getTick()));
		helper.runAtTickTime(300, () -> {
			log("exhaust led through the wall, {}", hull.describe());
			String problem = !hull.driedByTheMod() ? "a pipe through the wall left the hull undried: " + hull.describe()
				: CylinderFault.SUBMERGED.in(hull.faults()) ? "the engine reads as underwater: " + hull.describe()
					: CylinderFault.EXHAUST_FLOODED.in(hull.faults()) ? null
						: "its exhaust opens into the sea and does not report it flooded: " + hull.describe();
			hull.clear();
			CompatChecks.settle(helper, "atmospherics.outside-wet", problem);
		});
	}
}
