package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.airflow.ThrottleBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.turbo.TurbochargerBlock;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.WearKeeper;
import com.createengines.engine.sim.Wear;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The wear mode's leaking turbo seal in the world: when it starts, what keeps running on it, what stops it and what it survives. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SealLeakGameTests {

	// The wear mode and the forced roll are settings of the whole server, so each group runs alone
	private static final String DIESEL = "seal-leak-diesel";
	private static final String SPARK = "seal-leak-spark";
	private static final String RUNS = "seal-leak-runs";
	private static final String KEEPS = "seal-leak-keeps";

	/** Above the cam lobe: full redstone here shuts the fuel rack, as far as anything that meters fuel can go. */
	private static final BlockPos RACK_SIGNAL = TestEngine.LOBE.above();

	private static void restore() {
		GameTestConfig.wearMode(false);
		WearKeeper.roller = null;
		WearKeeper.filmOverride = null;
		WearKeeper.temperatureOverride = null;
	}

	@AfterBatch(batch = DIESEL)
	public static void afterDiesel(ServerLevel level) {
		restore();
	}

	@AfterBatch(batch = SPARK)
	public static void afterSpark(ServerLevel level) {
		restore();
	}

	@AfterBatch(batch = RUNS)
	public static void afterRuns(ServerLevel level) {
		restore();
	}

	@AfterBatch(batch = KEEPS)
	public static void afterKeeps(ServerLevel level) {
		restore();
	}

	/** A turbocharger on the test engine's exhaust, its compressor feeding the head through {@code intake}. */
	private static TurbochargerBlockEntity addTurbo(GameTestHelper helper, com.createengines.content.airflow.ManifoldBlock intake) {
		helper.setBlock(EXHAUST, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(TurbochargerBlock.FACING, Direction.WEST));
		helper.setBlock(EXHAUST.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(EXHAUST.south(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		helper.setBlock(TestEngine.AIR_INTAKE, Blocks.AIR);
		helper.setBlock(TestEngine.AIR_INTAKE, placePipe(helper, intake, TestEngine.AIR_INTAKE));
		helper.setBlock(EXHAUST.north(), placePipe(helper, CEBlocks.INTAKE_MANIFOLD.get(), EXHAUST.north()));
		return helper.getBlockEntity(EXHAUST);
	}

	/** The failure roll of each wear step misses and the roll after it, the seal's, comes up. */
	private static void rollOnlyTheSeal() {
		int[] rolls = {0};
		WearKeeper.filmOverride = () -> 1;
		WearKeeper.temperatureOverride = () -> 0.5;
		WearKeeper.roller = () -> rolls[0]++ % 2 == 0 ? 0.999999999 : 0;
	}

	@GameTest(template = "empty_large", timeoutTicks = 500, batch = DIESEL)
	public static void aWornTurboOnADieselLosesItsSeal(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		buildSingleCylinder(helper, true);
		TurbochargerBlockEntity turbo = addTurbo(helper, CEBlocks.INTAKE_MANIFOLD.get());
		turbo.addWear(1);
		rollOnlyTheSeal();
		helper.succeedWhen(() -> {
			helper.assertTrue(turbo.showsSealLeak(), "the seal gave");
			helper.assertTrue(!turbo.failed(), "and the turbo itself has not failed");
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 500, batch = SPARK)
	public static void aSparkEnginesTurboNeverLeaks(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		TurbochargerBlockEntity turbo = addTurbo(helper, CEBlocks.INTAKE_MANIFOLD.get());
		turbo.addWear(1);
		rollOnlyTheSeal();
		helper.runAtTickTime(400, () -> {
			helper.assertTrue(turbo.status() != null && turbo.status()
				.spool() > 0, "the engine ran and spun the turbo");
			helper.assertTrue(!turbo.sealLeaking(), "a spark engine's turbo keeps its seal");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 1500, batch = RUNS)
	public static void aLeakingDieselRunsWithItsFuelShutUntilAThrottleStarvesIt(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		WearKeeper.roller = () -> 0.999999999;
		buildSingleCylinder(helper, true);
		TurbochargerBlockEntity turbo = addTurbo(helper, CEBlocks.THROTTLE.get());
		ThrottleBlockEntity throttle = helper.getBlockEntity(TestEngine.AIR_INTAKE);
		throttle.idle.setValue(ThrottleBlockEntity.MAX_IDLE);
		turbo.addWear(1);
		int[] oil = {0};
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> {
			helper.assertTrue(firing(helper), "running on its own before the leak");
			turbo.startSealLeak();
			oil[0] = oil(helper);
			helper.setBlock(RACK_SIGNAL, Blocks.REDSTONE_BLOCK);
		});
		helper.runAtTickTime(900, () -> {
			helper.assertTrue(firing(helper), "still firing with its fuel shut: " + summary(helper));
			helper.assertTrue(oil(helper) < oil[0], "on its own oil: " + oil(helper) + " of " + oil[0]);
			throttle.idle.setValue(ThrottleBlockEntity.minIdle());
		});
		helper.runAtTickTime(1400, () -> {
			helper.assertTrue(!firing(helper), "starved of air it fires no more: " + summary(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 1500, batch = RUNS)
	public static void breakingTheIntakeStopsARunaway(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		WearKeeper.roller = () -> 0.999999999;
		buildSingleCylinder(helper, true);
		TurbochargerBlockEntity turbo = addTurbo(helper, CEBlocks.INTAKE_MANIFOLD.get());
		turbo.addWear(1);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> {
			turbo.startSealLeak();
			helper.setBlock(RACK_SIGNAL, Blocks.REDSTONE_BLOCK);
		});
		helper.runAtTickTime(900, () -> {
			helper.assertTrue(firing(helper), "running away with its fuel shut: " + summary(helper));
			helper.setBlock(TestEngine.AIR_INTAKE, Blocks.AIR);
		});
		helper.runAtTickTime(1400, () -> {
			helper.assertTrue(!firing(helper), "with no intake it fires no more: " + summary(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 1200, batch = RUNS)
	public static void aSoundTurboDieselStopsWhenItsFuelIsShut(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		WearKeeper.roller = () -> 0.999999999;
		buildSingleCylinder(helper, true);
		addTurbo(helper, CEBlocks.INTAKE_MANIFOLD.get()).addWear(1);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> helper.setBlock(RACK_SIGNAL, Blocks.REDSTONE_BLOCK));
		helper.runAtTickTime(1100, () -> {
			helper.assertTrue(!firing(helper), "no leak, no fuel, no fire: " + summary(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = KEEPS)
	public static void aLeakIsSavedCarriedByTheItemAndGoneWithTheWearModeOff(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		BlockPos at = new BlockPos(4, 2, 3);
		for (var block : java.util.List.of(CEBlocks.TURBOCHARGER, CEBlocks.VARIABLE_TURBOCHARGER)) {
			helper.setBlock(at, block.get()
				.defaultBlockState());
			TurbochargerBlockEntity turbo = helper.getBlockEntity(at);
			turbo.addWear(Wear.FAILURE_FROM + 0.1);
			turbo.startSealLeak();
			var registries = helper.getLevel()
				.registryAccess();
			BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(at), helper.getBlockState(at),
				turbo.saveWithFullMetadata(registries), registries);
			helper.assertTrue(loaded instanceof TurbochargerBlockEntity again && again.sealLeaking(), "saved and loaded: " + loaded);
			var drops = Block.getDrops(helper.getBlockState(at), helper.getLevel(), helper.absolutePos(at), turbo);
			helper.assertTrue(drops.size() == 1 && Boolean.TRUE.equals(drops.get(0)
				.get(CEComponents.SEAL_LEAK.get())), "the item keeps it: " + drops);
			helper.assertTrue(!turbo.service(), "no field kit cures it");
			GameTestConfig.wearMode(false);
			helper.assertTrue(!turbo.showsSealLeak() && turbo.sealLeaking(), "with the mode off it does nothing and is kept");
			GameTestConfig.wearMode(true);
			helper.assertTrue(turbo.restore() && !turbo.sealLeaking(), "the creative kit does");
			helper.setBlock(at, Blocks.AIR);
		}
		helper.succeed();
	}

	private static boolean firing(GameTestHelper helper) {
		return summary(helper).firing() > 0;
	}

	private static int oil(GameTestHelper helper) {
		CylinderHeadBlockEntity head = helper.getBlockEntity(HEAD);
		return head.oilTank()
			.getFluidAmount();
	}
}
