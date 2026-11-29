package com.createengines.gametest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import it.unimi.dsi.fastutil.shorts.ShortSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What an engine costs a real server that no timing budget sees: how often it makes Create re-propagate a network, how
 * much of the network one of those marks to be sent, and what a watching player is sent. All are counts, the same on
 * every machine, so each is pinned at the figure measured; docs/ROADMAP-3.0.md, "Server load on real servers", has what each
 * costs.
 * <p>
 * A number here moves only when the change is meant to move it. Each test runs in a batch of its own.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ServerBudgetGameTests {

	/** Tick the starter's power is taken away from a 1-cylinder test engine, by which it has long caught. */
	private static final int RELEASE = 300;

	private static void log(String format, Object... args) {
		CreateEngines.LOGGER.info("[serverbudget] " + format, args);
	}

	private static void topUp(Level level, BlockPos head) {
		if (!(level.getBlockEntity(head) instanceof CylinderHeadBlockEntity be))
			return;
		int fuel = CylinderHeadBlockEntity.CAPACITY - be.tank()
			.getFluidAmount();
		if (fuel > 0)
			be.tank()
				.fill(new FluidStack(CEFluids.DIESEL.get()
					.getSource(), fuel), FluidAction.EXECUTE);
		int oil = CylinderHeadBlockEntity.CAPACITY - be.oilTank()
			.getFluidAmount();
		if (oil > 0)
			be.oilTank()
				.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
					.getSource(), oil), FluidAction.EXECUTE);
	}

	private static void releaseStarter(Level level, BlockPos power) {
		level.setBlock(power, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Publishing: every speed published makes Create walk the whole driven network, so how often is the cost
	// ---------------------------------------------------------------------------------------------------------------

	/** Where each window of the publishing count ends: starting (the starter on), warming, steady. */
	private static final int[] WINDOW_ENDS = {299, 699, 1099};
	private static final String[] WINDOWS = {"starting", "warming", "steady"};

	/** Counts the speeds and capacities an engine publishes, window by window, against the most it may. */
	private static final class Publishes {
		final String name;
		final BlockPos origin;
		final int[] mostSpeeds, mostCapacities;
		float speed = Float.NaN, capacity = Float.NaN;
		int speeds, capacities, allSpeeds;

		Publishes(String name, BlockPos origin, int[] mostSpeeds, int[] mostCapacities) {
			this.name = name;
			this.origin = origin;
			this.mostSpeeds = mostSpeeds;
			this.mostCapacities = mostCapacities;
		}

		void tick(Level level) {
			if (!(level.getBlockEntity(origin.offset(TestEngine.PRIMARY)) instanceof CrankshaftBlockEntity crank))
				return;
			float s = crank.getGeneratedSpeed(), c = crank.publishedCapacity();
			if (!Float.isNaN(speed) && s != speed) {
				speeds++;
				allSpeeds++;
			}
			if (!Float.isNaN(capacity) && c != capacity)
				capacities++;
			speed = s;
			capacity = c;
		}

		void endWindow(int window, List<String> problems) {
			log("{} {}: {} speeds and {} capacities published", name, WINDOWS[window], speeds, capacities);
			if (speeds > mostSpeeds[window])
				problems.add(name + ", " + WINDOWS[window] + ": " + speeds + " speeds published, at most " + mostSpeeds[window]);
			if (capacities > mostCapacities[window])
				problems.add(name + ", " + WINDOWS[window] + ": " + capacities + " capacities published, at most " + mostCapacities[window]);
			speeds = capacities = 0;
		}
	}

	@GameTest(template = StressRigs.LARGE, timeoutTicks = 1200, batch = "server_publish")
	public static void anEnginePublishesNoMoreOftenThanMeasured(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Publishes plain = new Publishes("an engine left alone", helper.absolutePos(BlockPos.ZERO), new int[] {15, 4, 0},
			new int[] {9, 1, 1});
		Publishes governed = new Publishes("an engine governed at 80 RPM", helper.absolutePos(new BlockPos(0, 0, 28)),
			new int[] {3, 0, 0}, new int[] {10, 9, 14});
		List<Publishes> engines = List.of(plain, governed);
		for (Publishes engine : engines)
			TestEngine.build(level, engine.origin, true);
		BlockPos governor = governed.origin.offset(3, 3, 2);
		level.setBlock(governor, CEBlocks.GOVERNOR.getDefaultState(), Block.UPDATE_ALL);
		((GovernorBlockEntity) level.getBlockEntity(governor)).target.setValue(80);

		List<String> problems = new ArrayList<>();
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			if (t % 10 == 0)
				for (Publishes engine : engines)
					topUp(level, engine.origin.offset(TestEngine.HEAD));
			if (t == RELEASE)
				for (Publishes engine : engines)
					releaseStarter(level, engine.origin.offset(TestEngine.STARTER_POWER));
			for (Publishes engine : engines)
				engine.tick(level);
			for (int window = 0; window < WINDOW_ENDS.length; window++)
				if (t == WINDOW_ENDS[window])
					for (Publishes engine : engines)
						engine.endWindow(window, problems);
			if (t == WINDOW_ENDS[WINDOW_ENDS.length - 1]) {
				// The counts mean nothing for an engine that never ran
				for (Publishes engine : engines) {
					CrankshaftBlockEntity crank = (CrankshaftBlockEntity) level.getBlockEntity(engine.origin.offset(TestEngine.PRIMARY));
					helper.assertTrue(engine.allSpeeds > 0 && crank.summary() != null && crank.summary()
						.state() == EngineState.RUNNING, engine.name + " should have started and be running: " + crank.summary());
				}
				StressRigs.report(helper, problems);
				helper.succeed();
			}
		});
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Network size: one publish sends every block of the network, and nothing else
	// ---------------------------------------------------------------------------------------------------------------

	/** The positions the chunks over {@code from} to {@code to} will send as changed. */
	private static Set<BlockPos> markedToSend(ServerLevel level, BlockPos from, BlockPos to) {
		try {
			Field field = ChunkHolder.class.getDeclaredField("changedBlocksPerSection");
			field.setAccessible(true);
			Set<BlockPos> marked = new HashSet<>();
			for (int cx = from.getX() >> 4; cx <= to.getX() >> 4; cx++)
				for (int cz = from.getZ() >> 4; cz <= to.getZ() >> 4; cz++) {
					ChunkHolder holder = level.getChunkSource().chunkMap.getVisibleChunkIfPresent(ChunkPos.asLong(cx, cz));
					if (holder == null)
						continue;
					ShortSet[] sections = (ShortSet[]) field.get(holder);
					for (int i = 0; i < sections.length; i++) {
						if (sections[i] == null)
							continue;
						SectionPos section = SectionPos.of(new ChunkPos(cx, cz), level.getSectionYFromSectionIndex(i));
						for (short local : sections[i])
							marked.add(section.relativeToBlockPos(local));
					}
				}
			return marked;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Set<BlockPos> networkOf(KineticBlockEntity be) {
		KineticNetwork network = be.getOrCreateNetwork();
		Set<BlockPos> positions = new LinkedHashSet<>();
		for (KineticBlockEntity member : network.members.keySet())
			positions.add(member.getBlockPos());
		for (KineticBlockEntity source : network.sources.keySet())
			positions.add(source.getBlockPos());
		return positions;
	}

	@GameTest(template = StressRigs.LARGE, timeoutTicks = 600, batch = "server_network")
	public static void aPublishedSpeedSendsEveryBlockOfTheNetworkAndNoMore(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(BlockPos.ZERO);
		TestEngine.build(level, origin, true);
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			if (t % 10 == 0)
				topUp(level, origin.offset(TestEngine.HEAD));
			if (t == RELEASE) {
				releaseStarter(level, origin.offset(TestEngine.STARTER_POWER));
				// An 8 x 8 wall of meshed cogwheels on the output shaft
				for (int x = 6; x < 9; x++)
					level.setBlock(origin.offset(x, 2, 2), AllBlocks.SHAFT.getDefaultState()
						.setValue(BlockStateProperties.AXIS, Axis.X), Block.UPDATE_ALL);
				for (int y = 0; y < 8; y++)
					for (int z = 0; z < 8; z++) {
						BlockPos pos = origin.offset(9, y, z);
						if (level.getBlockState(pos)
							.isAir())
							level.setBlock(pos, AllBlocks.COGWHEEL.getDefaultState()
								.setValue(BlockStateProperties.AXIS, Axis.X), Block.UPDATE_ALL);
					}
			}
			// Long enough after for the engine to be steady again, so the only publish here is the one asked for
			if (t != 500)
				return;
			CrankshaftBlockEntity crank = (CrankshaftBlockEntity) level.getBlockEntity(origin.offset(TestEngine.PRIMARY));
			Set<BlockPos> network = networkOf(crank);
			helper.assertTrue(network.size() > 64, "The cogwheels should be on the engine's network: " + network.size() + " blocks");
			BlockPos far = origin.offset(20, 12, 20);
			Set<BlockPos> before = markedToSend(level, origin.offset(-2, 0, -2), far);
			crank.publishSpeed(crank.getGeneratedSpeed() + 2);
			Set<BlockPos> after = markedToSend(level, origin.offset(-2, 0, -2), far);
			Set<BlockPos> missed = new HashSet<>(network);
			missed.removeAll(after);
			Set<BlockPos> extra = new HashSet<>(after);
			extra.removeAll(before);
			extra.removeAll(network);
			log("a publish on a {}-block network: {} positions newly marked", network.size(), after.size() - before.size());
			helper.assertTrue(missed.isEmpty(), "Every block of the network is sent: " + missed.size() + " of " + network.size() + " were not");
			helper.assertTrue(extra.isEmpty(), "and nothing outside it: " + extra);
			helper.succeed();
		});
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Sync traffic: what one watching player is sent over 20 seconds of a running engine
	// ---------------------------------------------------------------------------------------------------------------

	/** Ticks counted, once the engine is warm enough. */
	private static final int COUNTED = 400;
	private static final String HEADS = "cylinder heads";
	private static final String CRANK = "crankshaft summary";
	private static final String CYLINDERS = "cylinders";
	private static final String OTHER = "other block entities";
	/** Changed blocks of the engine's own parts (block states, as the glow's), counted as blocks. */
	private static final String BLOCKS = "changed blocks";
	/** Two Create fluid tanks given every fill and drain the head's fuel and oil get, as a measure; not part of the engine. */
	private static final String TANK = "reference tanks";

	/**
	 * What Create Simulated (in the Aeronautics bundle) adds to each packet of a kinetic block entity: its mixin saves
	 * {@code ConnectedToExtraKinetics} in every one, a byte under a 24 letter name, 28 bytes. Measured 2026-11-29: the same
	 * packets as without it, each kinetic one larger by exactly this.
	 */
	private static long simulatedBytes() {
		return ModList.get()
			.isLoaded("simulated") ? 28 : 0;
	}

	private static String group(String type) {
		return switch (type) {
			case "create_engines:cylinder_head" -> HEADS;
			case "create_engines:crankshaft" -> CRANK;
			case "create_engines:cylinder" -> CYLINDERS;
			case "create:fluid_tank" -> TANK;
			default -> OTHER;
		};
	}

	private static void checkTraffic(GameTestHelper helper, String engine, WatchingPlayer watcher,
		Map<String, WatchingPlayer.Traffic> most, long mostBlocks) {
		Map<String, WatchingPlayer.Traffic> counted = watcher.traffic(ServerBudgetGameTests::group);
		long blocks = watcher.blocksChanged(CreateEngines.MOD_ID);
		watcher.leave();
		List<String> problems = new ArrayList<>();
		log("{}, {}: {} over {} ticks", engine, BLOCKS, blocks, COUNTED);
		if (counted.containsKey(TANK))
			log("{}, {}: {}", engine, TANK, counted.get(TANK));
		if (blocks > mostBlocks)
			problems.add(engine + ", " + BLOCKS + ": " + blocks + ", at most " + mostBlocks);
		for (Map.Entry<String, WatchingPlayer.Traffic> group : most.entrySet()) {
			WatchingPlayer.Traffic got = counted.getOrDefault(group.getKey(), WatchingPlayer.Traffic.NONE);
			WatchingPlayer.Traffic allowed = group.getValue();
			log("{}, {}: {} packets, {} bytes over {} ticks", engine, group.getKey(), got.packets(), got.bytes(), COUNTED);
			if (got.packets() > allowed.packets() || got.bytes() > allowed.bytes())
				problems.add(engine + ", " + group.getKey() + ": " + got.packets() + " packets and " + got.bytes() + " bytes, at most "
					+ allowed.packets() + " and " + allowed.bytes());
		}
		// The counts mean nothing if the player saw no engine
		helper.assertTrue(counted.containsKey(HEADS) && counted.containsKey(CRANK), "The player should have been sent the engine: " + counted);
		StressRigs.report(helper, problems);
		helper.succeed();
	}

	private static WatchingPlayer watch(GameTestHelper helper, BlockPos at) {
		AABB bounds = helper.getBounds();
		return new WatchingPlayer(helper.getLevel(), at, BoundingBox.fromCorners(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
			BlockPos.containing(bounds.maxX - 1, bounds.maxY - 1, bounds.maxZ - 1)));
	}

	/** Gives the Create tank at {@code pos} the change a head's tank has had since it was last looked at. */
	private static int mirror(Level level, BlockPos pos, FluidTank head, int last) {
		int now = head.getFluidAmount();
		if (level.getBlockEntity(pos) instanceof FluidTankBlockEntity reference) {
			if (now < last)
				reference.getTankInventory()
					.drain(last - now, FluidAction.EXECUTE);
			else if (now > last)
				reference.getTankInventory()
					.fill(head.getFluid()
						.copyWithAmount(now - last), FluidAction.EXECUTE);
		}
		return now;
	}

	/** Gives the head's changes so far to the two reference tanks, and remembers where its own tanks stand. */
	private static void mirror(Level level, BlockPos head, BlockPos[] references, int[] last) {
		if (!(level.getBlockEntity(head) instanceof CylinderHeadBlockEntity be))
			return;
		last[0] = mirror(level, references[0], be.tank(), last[0]);
		last[1] = mirror(level, references[1], be.oilTank(), last[1]);
	}

	@GameTest(template = StressRigs.LARGE, timeoutTicks = 900, batch = "server_sync_one")
	public static void aWatchedOneCylinderEngineSendsNoMoreThanMeasured(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(BlockPos.ZERO);
		TestEngine.build(level, origin, true);
		BlockPos[] tanks = {helper.absolutePos(new BlockPos(30, 1, 30)), helper.absolutePos(new BlockPos(30, 1, 34))};
		for (BlockPos tank : tanks)
			level.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState(), Block.UPDATE_ALL);
		BlockPos head = origin.offset(TestEngine.HEAD);
		int from = RELEASE + 100;
		WatchingPlayer[] watcher = new WatchingPlayer[1];
		int[] last = new int[2];
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			if (t == 2)
				watcher[0] = watch(helper, origin.offset(10, 2, 10));
			// Part full to begin with, so that there is room for what the head is given and fluid for what it burns
			if (t == 3 && level.getBlockEntity(head) instanceof CylinderHeadBlockEntity be) {
				Fluid[] fluids = {CEFluids.DIESEL.get()
					.getSource(), CEFluids.ENGINE_OIL.get()
						.getSource()};
				for (int i = 0; i < tanks.length; i++)
					if (level.getBlockEntity(tanks[i]) instanceof FluidTankBlockEntity reference)
						reference.getTankInventory()
							.fill(new FluidStack(fluids[i], 4000), FluidAction.EXECUTE);
				last[0] = be.tank()
					.getFluidAmount();
				last[1] = be.oilTank()
					.getFluidAmount();
			}
			// What the engine burnt this tick, then what the head is topped up with: each a change of its own, as for the head
			if (t > 3)
				mirror(level, head, tanks, last);
			if (t % 10 == 0) {
				topUp(level, head);
				if (t > 3)
					mirror(level, head, tanks, last);
			}
			if (t == RELEASE)
				releaseStarter(level, origin.offset(TestEngine.STARTER_POWER));
			if (watcher[0] != null) {
				watcher[0].counting = t >= from && t < from + COUNTED;
				watcher[0].tick();
			}
			if (t == from + COUNTED)
				checkTraffic(helper, "1 cylinder", watcher[0], Map.of(
					HEADS, new WatchingPlayer.Traffic(26, 7618),
					// Two of the crankshaft's packets, and all the others, are kinetic block entities
					CRANK, new WatchingPlayer.Traffic(13, 7999 + 2 * simulatedBytes()),
					CYLINDERS, new WatchingPlayer.Traffic(2, 578),
					OTHER, new WatchingPlayer.Traffic(9, 1378 + 9 * simulatedBytes())), 45);
		});
	}

	@GameTest(template = StressRigs.LARGE, timeoutTicks = 1100, batch = "server_sync_twelve")
	public static void aWatchedTwelveCylinderEngineSendsNoMoreThanMeasured(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 20));
		StressScaleGameTests.buildLine(level, origin, 12, true);
		BlockPos head = origin.offset(2, 4, 2);
		int release = 500;
		int from = release + 100;
		WatchingPlayer[] watcher = new WatchingPlayer[1];
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			if (t == 2)
				watcher[0] = watch(helper, origin.offset(20, 2, 2));
			if (t % 10 == 0)
				topUp(level, head);
			if (t == release)
				releaseStarter(level, origin.offset(0, 1, 2));
			if (watcher[0] != null) {
				watcher[0].counting = t >= from && t < from + COUNTED;
				watcher[0].tick();
			}
			if (t == from + COUNTED)
				checkTraffic(helper, "12 cylinders", watcher[0], Map.of(
					HEADS, new WatchingPlayer.Traffic(96, 28128),
					CRANK, new WatchingPlayer.Traffic(4, 3212),
					CYLINDERS, new WatchingPlayer.Traffic(12, 3468),
					OTHER, new WatchingPlayer.Traffic(0, 0)), 112);
		});
	}
}
