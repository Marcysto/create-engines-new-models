package com.createengines.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BiConsumer;

import com.createengines.CreateEngines;
import com.createengines.content.CasingPaint;
import com.createengines.content.PaintedBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Engines picked up and put down again by Create: Pocket Sized itself (docs/COMPAT.md): built, made into a moving structure,
 * pocketed by a sneaking right-click with a pocket case and placed by using the case.
 * <p>
 * Pocket Sized puts a structure back on the plot it left when that plot is still free, and on another one when it is not, or
 * in another dimension. On another one it leaves Create's own saved rotation links pointing at the old plot, and Create then
 * unlinks the drive train and breaks pieces of it once it turns; a Create motor and shafts alone do the same (docs/COMPAT.md).
 * So an engine moved elsewhere is moved at rest here and started where it lands, with a copy of it taking the old plot so
 * that every stale position names another engine's block, and a running engine is only put back on its own plot.
 * <p>
 * Without Pocket Sized loaded (the normal GameTest run) the tests only pass over. With {@code create_engines.requirePocket}
 * set, which {@code runGameTestServerPocket} does and loads the jars for, a missing mod is a failure. Wear mode is on for the
 * batch. A server restart with a pocketed engine is not covered.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PocketCompatGameTests {

	private static final boolean REQUIRED = Boolean.getBoolean("create_engines.requirePocket");
	private static final String BATCH = "pocket";

	/** Where the engine's corner is built, and what will take its plot: a twin of it, or one block. */
	private static final BlockPos AT = new BlockPos(2, 2, 2);
	private static final BlockPos TWIN_AT = new BlockPos(16, 2, 2);
	/** The block the case is used on, clear of both. */
	private static final BlockPos GROUND = new BlockPos(30, 8, 10);
	private static final BlockPos BOX = new BlockPos(7, 5, 5);

	/**
	 * What a block entity's saved data may differ by: where it is, Create's place in its rotation network, and the flag that
	 * has Create look for that place again.
	 */
	private static final Set<String> MOVES = Set.of("x", "y", "z", "Source", "Network", "Speed", "NeedsSpeedUpdate");

	@BeforeBatch(batch = BATCH)
	public static void wearOn(ServerLevel level) {
		if (installed())
			GameTestConfig.wearMode(true);
	}

	@AfterBatch(batch = BATCH)
	public static void wearOff(ServerLevel level) {
		if (installed())
			GameTestConfig.wearMode(false);
	}

	private static boolean installed() {
		return ModList.get()
			.isLoaded("pocket");
	}

	/** True, after passing the test, when Pocket Sized is not here and this run does not ask for it. */
	private static boolean absent(GameTestHelper helper) {
		if (installed())
			return false;
		helper.assertTrue(!REQUIRED, "The run requires Create: Pocket Sized but it is not loaded");
		helper.succeed();
		return true;
	}

	private static void buildSpark(Level level, BlockPos origin) {
		TestEngine.buildSpark(level, origin, true);
	}

	/**
	 * Fuel, parts, wear, charge and paint on an engine at rest come back exactly as they were, no block is lost, and its
	 * blocks and the twin's each still name their own crankshaft.
	 */
	@GameTest(template = "empty_large", batch = BATCH, timeoutTicks = 400)
	public static void aPocketedEngineKeepsEverythingItSaves(GameTestHelper helper) {
		if (absent(helper))
			return;
		ServerLevel level = helper.getLevel();
		Rig rig = new Rig(helper, TestEngine::buildEverything, true);
		rig.stop();
		CylinderBlockEntity cylinder = entity(level, rig.origin.offset(TestEngine.CYLINDER));
		cylinder.addWear(0.4, 0.3);
		((CylinderHeadBlockEntity) entity(level, rig.origin.offset(TestEngine.HEAD))).addPlugWear(0.2);
		((TurbochargerBlockEntity) entity(level, rig.origin.offset(TestEngine.EXHAUST))).addWear(0.25);
		((BatteryBlockEntity) entity(level, rig.origin.offset(TestEngine.BATTERY))).charge(100);
		cylinder.setCasingPaint(CasingPaint.RED);
		((PaintedBlockEntity) level.getBlockEntity(rig.origin.offset(TestEngine.PRIMARY))).setCasingPaint(CasingPaint.BLUE);

		helper.runAtTickTime(40, rig::assemble);
		helper.runAtTickTime(100, () -> {
			Map<BlockPos, Saved> before = saved(level, rig.plot);
			helper.assertTrue(before.size() > 20, "Only " + before.size() + " blocks made it into the structure");
			rig.remember(level);
			rig.moveByCase(level);
			assertSame(helper, before, saved(level, rig.plot));
		});
		helper.runAtTickTime(200, () -> {
			rig.assertAsRemembered(level, rig.plot, "the placed engine");
			assertEquals(helper, rig.pointers, pointers(level, rig.twinPlot), "the twin's blocks point elsewhere");
			rig.cleanUp(level);
			CompatChecks.passed("pocket.keeps-state");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = BATCH, timeoutTicks = 900)
	public static void aCoupledBankEnginePocketedAtRestStartsWhereItIsPut(GameTestHelper helper) {
		if (!absent(helper))
			pocketAtRest(helper, "pocket.bank-at-rest", TestEngine::buildEverything);
	}

	@GameTest(template = "empty_large", batch = BATCH, timeoutTicks = 900)
	public static void aSparkEnginePocketedAtRestStartsWhereItIsPut(GameTestHelper helper) {
		if (!absent(helper))
			pocketAtRest(helper, "pocket.spark-at-rest", PocketCompatGameTests::buildSpark);
	}

	/** Moved at rest onto another plot, with a twin on the one it left, then started where it is. */
	private static void pocketAtRest(GameTestHelper helper, String check, BiConsumer<Level, BlockPos> build) {
		ServerLevel level = helper.getLevel();
		Rig rig = new Rig(helper, build, true);
		rig.stop();
		helper.runAtTickTime(40, rig::assemble);
		helper.runAtTickTime(80, () -> {
			rig.remember(level);
			rig.moveByCase(level);
		});
		helper.runAtTickTime(100, () -> rig.start(level));
		helper.runAtTickTime(340, () -> rig.releaseStarter(level));
		helper.runAtTickTime(440, () -> {
			assertRunning(helper, level, rig.in(TestEngine.PRIMARY), "started after being pocketed and placed");
			rig.assertAsRemembered(level, rig.plot, "the placed engine");
			rig.cleanUp(level);
			CompatChecks.passed(check);
			helper.succeed();
		});
	}

	/** Pocketed at rest in the overworld, placed in the End and started there. */
	@GameTest(template = "empty_large", batch = BATCH, timeoutTicks = 900)
	public static void anEngineCarriedToTheEndStartsThere(GameTestHelper helper) {
		if (absent(helper))
			return;
		ServerLevel level = helper.getLevel();
		ServerLevel end = level.getServer()
			.getLevel(Level.END);
		helper.assertTrue(end != null, "The test server has no End");
		Rig rig = new Rig(helper, PocketCompatGameTests::buildSpark, false);
		rig.stop();
		BlockPos ground = new BlockPos(200, 80, 200);
		ChunkPos chunk = new ChunkPos(ground);
		end.setChunkForced(chunk.x, chunk.z, true);
		end.setBlock(ground, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);

		helper.runAtTickTime(40, rig::assemble);
		helper.runAtTickTime(80, () -> {
			rig.remember(level);
			PocketTestSupport.Pocketer player = new PocketTestSupport.Pocketer(level);
			ItemStack filled = rig.pocket(level, player);
			rig.plot = PocketTestSupport.place(end, player, filled, ground);
			helper.assertTrue(rig.plot != null, "Pocket Sized placed nothing in the End");
		});
		helper.runAtTickTime(100, () -> rig.start(end));
		helper.runAtTickTime(340, () -> rig.releaseStarter(end));
		helper.runAtTickTime(440, () -> {
			assertRunning(helper, end, rig.in(TestEngine.PRIMARY), "started in the End");
			rig.assertAsRemembered(end, rig.plot, "the engine in the End");
			PocketTestSupport.remove(end, rig.plot.id());
			end.setBlock(ground, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			end.setChunkForced(chunk.x, chunk.z, false);
			CompatChecks.passed("pocket.end");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = BATCH, timeoutTicks = 900)
	public static void aRunningCoupledBankEngineKeepsRunningOnItsOwnPlot(GameTestHelper helper) {
		if (!absent(helper))
			pocketWhileRunning(helper, "pocket.bank-running", TestEngine::buildEverything);
	}

	@GameTest(template = "empty_large", batch = BATCH, timeoutTicks = 900)
	public static void aRunningSparkEngineKeepsRunningOnItsOwnPlot(GameTestHelper helper) {
		if (!absent(helper))
			pocketWhileRunning(helper, "pocket.spark-running", PocketCompatGameTests::buildSpark);
	}

	/** Pocketed while running and put straight back, onto the plot it left. */
	private static void pocketWhileRunning(GameTestHelper helper, String check, BiConsumer<Level, BlockPos> build) {
		ServerLevel level = helper.getLevel();
		Rig rig = new Rig(helper, build, false);
		// The starter is let go before anything moves, so an engine that stops stays stopped
		helper.runAtTickTime(200, rig::releaseStarterOnTheGround);
		helper.runAtTickTime(260, () -> {
			assertRunning(helper, level, rig.origin.offset(TestEngine.PRIMARY), "on the ground");
			rig.assemble();
		});
		helper.runAtTickTime(360, () -> {
			assertRunning(helper, level, rig.in(TestEngine.PRIMARY), "on a structure");
			rig.remember(level);
			rig.moveByCase(level);
		});
		helper.runAtTickTime(560, () -> {
			assertRunning(helper, level, rig.in(TestEngine.PRIMARY), "after being pocketed and placed");
			rig.assertAsRemembered(level, rig.plot, "the placed engine");
			rig.cleanUp(level);
			CompatChecks.passed(check);
			helper.succeed();
		});
	}

	/**
	 * Shrunk to 1/32 before it is pocketed, put back still that small, then grown to 8x: it runs at each. The structure is held
	 * still throughout ({@link PocketTestSupport.Pin}): this is about size, not about where gravity takes it.
	 */
	@GameTest(template = "empty_large", batch = BATCH, timeoutTicks = 900)
	public static void anEngineRunsAtTheSmallestAndLargestSizes(GameTestHelper helper) {
		if (absent(helper))
			return;
		ServerLevel level = helper.getLevel();
		Rig rig = new Rig(helper, PocketCompatGameTests::buildSpark, false);
		helper.runAtTickTime(200, rig::releaseStarterOnTheGround);
		helper.runAtTickTime(260, rig::assemble);
		PocketTestSupport.Pin pin = new PocketTestSupport.Pin();
		EveryTick.run(helper, () -> {
			if (rig.plot != null)
				pin.hold(level, rig.plot.id());
		});
		helper.runAtTickTime(300, () -> PocketTestSupport.resize(level, rig.plot.id(), 1.0 / 32));
		helper.runAtTickTime(400, () -> {
			assertRunning(helper, level, rig.in(TestEngine.PRIMARY), "at 1/32");
			rig.remember(level);
			rig.moveByCase(level);
			assertScale(helper, level, rig.plot.id(), 1.0 / 32);
		});
		helper.runAtTickTime(500, () -> {
			assertRunning(helper, level, rig.in(TestEngine.PRIMARY), "placed at 1/32");
			PocketTestSupport.resize(level, rig.plot.id(), 8);
		});
		helper.runAtTickTime(600, () -> {
			assertScale(helper, level, rig.plot.id(), 8);
			assertRunning(helper, level, rig.in(TestEngine.PRIMARY), "at 8x");
			rig.assertAsRemembered(level, rig.plot, "the engine at 8x");
			rig.cleanUp(level);
			CompatChecks.passed("pocket.sizes");
			helper.succeed();
		});
	}

	/** An engine built on the ground, and where it is once it is a moving structure. */
	private static final class Rig {
		private final GameTestHelper helper;
		private final BlockPos origin;
		private final BlockPos other;
		/** Whether a copy of the engine takes the plot it leaves. */
		private final boolean twinned;
		/** The speeds {@link #stop} took from the engine's motors, by place in the engine. */
		private final Map<BlockPos, Integer> motors = new LinkedHashMap<>();
		/** The engine's lowest corner, which is its plot's once it is a structure, less where it was built. */
		private BlockPos corner;
		private PocketTestSupport.Plot plot;
		private PocketTestSupport.Plot twinPlot;
		private Map<BlockPos, BlockPos> pointers;
		private Map<BlockPos, Block> blocks;

		private Rig(GameTestHelper helper, BiConsumer<Level, BlockPos> build, boolean twinned) {
			this.helper = helper;
			this.twinned = twinned;
			origin = helper.absolutePos(AT);
			other = helper.absolutePos(TWIN_AT);
			build.accept(helper.getLevel(), origin);
			if (twinned)
				build.accept(helper.getLevel(), other);
			helper.getLevel()
				.setBlock(helper.absolutePos(GROUND), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
		}

		/** Brings the engine, and its twin, to rest: no starter engaged and every motor at zero. */
		private void stop() {
			ServerLevel level = helper.getLevel();
			releaseStarterOnTheGround();
			for (BlockPos at : BlockPos.betweenClosed(BlockPos.ZERO, BOX))
				if (level.getBlockEntity(origin.offset(at)) instanceof CreativeMotorBlockEntity motor) {
					motors.put(at.immutable(), motor.generatedSpeed.getValue());
					motor.generatedSpeed.setValue(0);
					if (twinned)
						((CreativeMotorBlockEntity) level.getBlockEntity(other.offset(at))).generatedSpeed.setValue(0);
				}
		}

		/** Turns the motors of the placed engine again and engages its starter. */
		private void start(ServerLevel level) {
			motors.forEach((at, speed) -> ((CreativeMotorBlockEntity) level.getBlockEntity(in(at))).generatedSpeed.setValue(speed));
			level.setBlock(in(TestEngine.STARTER_POWER), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		}

		private void releaseStarter(ServerLevel level) {
			level.setBlock(in(TestEngine.STARTER_POWER), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}

		private void releaseStarterOnTheGround() {
			for (BlockPos at : twinned ? new BlockPos[] {origin, other} : new BlockPos[] {origin})
				helper.getLevel()
					.setBlock(at.offset(TestEngine.STARTER_POWER), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}

		/** Where a block of the engine, named as it was built, is in the structure's plot. */
		private BlockPos in(BlockPos built) {
			return plot.min()
				.offset(built)
				.subtract(corner);
		}

		private void assemble() {
			corner = lowestCorner(origin).subtract(origin);
			plot = assemble(origin);
		}

		private PocketTestSupport.Plot assemble(BlockPos at) {
			ServerLevel level = helper.getLevel();
			Set<UUID> items = items(level);
			SableTestSupport.Held held = SableTestSupport.assemble(level, at, at.offset(BOX), at.getY() + 2);
			assertNoNewItems(level, items, "making it a structure");
			return PocketTestSupport.at(level, held.inPlot());
		}

		private BlockPos lowestCorner(BlockPos at) {
			int x = Integer.MAX_VALUE;
			int y = Integer.MAX_VALUE;
			int z = Integer.MAX_VALUE;
			for (BlockPos pos : BlockPos.betweenClosed(at, at.offset(BOX))) {
				if (helper.getLevel()
					.getBlockState(pos)
					.isAir())
					continue;
				x = Math.min(x, pos.getX());
				y = Math.min(y, pos.getY());
				z = Math.min(z, pos.getZ());
			}
			return new BlockPos(x, y, z);
		}

		/** What blocks the engine is made of and which crankshaft each names, to be held to after it is placed. */
		private void remember(ServerLevel level) {
			blocks = engineBlocks(level, plot);
			pointers = pointers(level, plot);
			helper.assertTrue(!pointers.isEmpty(), "No block of the engine says where its crankshaft is");
		}

		private void assertAsRemembered(ServerLevel level, PocketTestSupport.Plot placed, String what) {
			assertEquals(helper, blocks, engineBlocks(level, placed), what + " lost or changed blocks");
			assertEquals(helper, pointers, pointers(level, placed), what + "'s blocks point elsewhere");
		}

		/**
		 * Pockets the engine, checking that it left nothing behind. A twinned engine's copy then takes the plot it was in, so
		 * it cannot go back there.
		 */
		private ItemStack pocket(ServerLevel level, PocketTestSupport.Pocketer player) {
			PocketTestSupport.Plot old = plot;
			Set<UUID> items = items(level);
			ItemStack filled = PocketTestSupport.pocket(player, in(TestEngine.PRIMARY));
			helper.assertTrue(!PocketTestSupport.exists(level, old.id()),
				"Pocket Sized did not pick the engine up, holding " + filled + "; the structure: "
					+ PocketTestSupport.sizeState(level, old.id()) + "; the player was told " + player.told);
			assertNoNewItems(level, items, "pocketing it");
			if (twinned) {
				twinPlot = assemble(other);
				helper.assertTrue(twinPlot.min()
					.equals(old.min()), "The twin should take the freed plot at " + old.min() + ", not " + twinPlot.min());
			}
			return filled;
		}

		/** Pockets it and places it again in the same level: on another plot if twinned, else back on its own. */
		private void moveByCase(ServerLevel level) {
			PocketTestSupport.Pocketer player = new PocketTestSupport.Pocketer(level);
			BlockPos old = plot.min();
			ItemStack filled = pocket(level, player);
			Set<UUID> items = items(level);
			plot = PocketTestSupport.place(level, player, filled, helper.absolutePos(GROUND));
			helper.assertTrue(plot != null, "Pocket Sized placed nothing from " + filled);
			helper.assertTrue(plot.min()
				.equals(old) != twinned, "Expected " + (twinned ? "another plot than " : "the same plot as ") + old + ", got "
					+ plot.min());
			assertNoNewItems(level, items, "placing it");
		}

		private void assertNoNewItems(ServerLevel level, Set<UUID> before, String when) {
			Set<UUID> now = items(level);
			now.removeAll(before);
			List<String> dropped = new ArrayList<>();
			for (UUID id : now)
				dropped.add(String.valueOf(level.getEntity(id)));
			helper.assertTrue(dropped.isEmpty(), "Items appeared on " + when + ": " + dropped);
		}

		private void cleanUp(ServerLevel level) {
			PocketTestSupport.remove(level, plot.id());
			if (twinPlot != null)
				PocketTestSupport.remove(level, twinPlot.id());
		}
	}

	private static Set<UUID> items(ServerLevel level) {
		Set<UUID> ids = new HashSet<>();
		level.getEntities(EntityType.ITEM, item -> true)
			.forEach(item -> ids.add(item.getUUID()));
		return ids;
	}

	@SuppressWarnings("unchecked")
	private static <T extends BlockEntity> T entity(ServerLevel level, BlockPos pos) {
		return (T) level.getBlockEntity(pos);
	}

	private static Iterable<BlockPos> within(PocketTestSupport.Plot plot) {
		return BlockPos.betweenClosed(plot.min(), plot.max());
	}

	/** Which block is where in a structure, but for the redstone block a test puts in or takes out to work the starter. */
	private static Map<BlockPos, Block> engineBlocks(ServerLevel level, PocketTestSupport.Plot plot) {
		Map<BlockPos, Block> blocks = new LinkedHashMap<>();
		for (BlockPos pos : within(plot)) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && !state.is(Blocks.REDSTONE_BLOCK))
				blocks.put(pos.subtract(plot.min()), state.getBlock());
		}
		return blocks;
	}

	private record Saved(BlockState state, CompoundTag data) {
	}

	/** Every block of a structure, by its place in the plot, with what its block entity saves less what moving changes. */
	private static Map<BlockPos, Saved> saved(ServerLevel level, PocketTestSupport.Plot plot) {
		Map<BlockPos, Saved> blocks = new LinkedHashMap<>();
		for (BlockPos pos : within(plot)) {
			BlockState state = level.getBlockState(pos);
			if (state.isAir())
				continue;
			BlockEntity entity = level.getBlockEntity(pos);
			CompoundTag data = new CompoundTag();
			if (entity != null) {
				data = entity.saveWithFullMetadata(level.registryAccess());
				MOVES.forEach(data::remove);
				forgetTankAnimation(data);
				// A saved crankshaft position is a place, checked on its own by pointers()
				for (String key : new String[] {"Primary", "Engine"})
					if (NbtUtils.readBlockPos(data, key)
						.isPresent())
						data.remove(key);
			}
			blocks.put(pos.subtract(plot.min()), new Saved(state, data));
		}
		return blocks;
	}

	/**
	 * Takes out the flag Create sets on loading a tank to jump its drawn fluid level to the true one. It sits beside the
	 * level's animation, not the tank's contents, which are compared.
	 */
	private static void forgetTankAnimation(Tag tag) {
		if (tag instanceof CompoundTag compound) {
			if (compound.get("Level") instanceof CompoundTag drawn)
				drawn.remove("Force");
			compound.getAllKeys()
				.forEach(key -> forgetTankAnimation(compound.get(key)));
		} else if (tag instanceof ListTag list)
			list.forEach(PocketCompatGameTests::forgetTankAnimation);
	}

	private static void assertSame(GameTestHelper helper, Map<BlockPos, Saved> before, Map<BlockPos, Saved> after) {
		List<String> differences = new ArrayList<>();
		Set<BlockPos> places = new HashSet<>(before.keySet());
		places.addAll(after.keySet());
		for (BlockPos pos : places) {
			Saved a = before.get(pos);
			Saved b = after.get(pos);
			if (a == null || b == null) {
				differences.add((a == null ? "a new block " + b.state() : "a lost block " + a.state()) + " at " + pos.toShortString());
				continue;
			}
			if (!a.state()
				.equals(b.state()))
				differences.add(a.state() + " became " + b.state() + " at " + pos.toShortString());
			Set<String> keys = new TreeSet<>(a.data()
				.getAllKeys());
			keys.addAll(b.data()
				.getAllKeys());
			for (String key : keys)
				if (a.data()
					.get(key) == null || !a.data()
						.get(key)
						.equals(b.data()
							.get(key)))
					differences.add(a.state()
						.getBlock() + " " + key + ": " + a.data()
							.get(key)
						+ " became " + b.data()
							.get(key));
		}
		helper.assertTrue(differences.isEmpty(), "Pocketing changed: " + differences);
	}

	/** Which block of the structure each block's saved or sent crankshaft position is, by places within the plot. */
	private static Map<BlockPos, BlockPos> pointers(ServerLevel level, PocketTestSupport.Plot plot) {
		Map<BlockPos, BlockPos> pointers = new LinkedHashMap<>();
		for (BlockPos pos : within(plot)) {
			BlockEntity entity = level.getBlockEntity(pos);
			if (entity == null)
				continue;
			CompoundTag sent = entity.getUpdateTag(level.registryAccess());
			for (String key : new String[] {"Primary", "Engine"})
				NbtUtils.readBlockPos(sent, key)
					.ifPresent(at -> pointers.put(pos.subtract(plot.min()), at.subtract(plot.min())));
		}
		return pointers;
	}

	private static void assertEquals(GameTestHelper helper, Object expected, Object actual, String what) {
		helper.assertTrue(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
	}

	private static void assertScale(GameTestHelper helper, ServerLevel level, UUID id, double scale) {
		double actual = PocketTestSupport.scale(level, id);
		helper.assertTrue(Math.abs(actual - scale) < 1e-6,
			"The structure should be at " + scale + ", not " + actual + ": " + PocketTestSupport.sizeState(level, id));
	}

	private static void assertRunning(GameTestHelper helper, ServerLevel level, BlockPos primary, String when) {
		BlockEntity entity = level.getBlockEntity(primary);
		EngineSummary summary = entity instanceof CrankshaftBlockEntity crank ? crank.engineSummary() : null;
		helper.assertTrue(summary != null && summary.state() == EngineState.RUNNING,
			"The engine " + when + " should run: " + summary + " at " + primary + " (" + level.getBlockState(primary) + ")");
	}
}
