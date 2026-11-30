package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The air at an engine's intakes taken from the biome there (the {@code biomeIntakeAir} setting). The same engine is built in
 * several biomes, painted into the test's own area and painted back afterwards.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class BiomeAirGameTests {

	private static final String ON = "biome-air-on";
	private static final String OFF = "biome-air-off";

	/** Where each engine goes, far enough apart that no biome painted for one reaches another. */
	private static final List<BlockPos> PLACES = List.of(new BlockPos(0, 0, 0), new BlockPos(24, 0, 0), new BlockPos(0, 0, 24),
		new BlockPos(24, 0, 24));
	private static final List<ResourceKey<Biome>> PAINTED = List.of(Biomes.SNOWY_PLAINS, Biomes.PLAINS, Biomes.DESERT,
		Biomes.NETHER_WASTES);

	/** What was there before anything was painted, and how to put it back: a failed test must not leave snow for the next one. */
	private static final List<Runnable> UNPAINT = new ArrayList<>();

	@AfterBatch(batch = ON)
	public static void afterOn(ServerLevel level) {
		restore();
	}

	@AfterBatch(batch = OFF)
	public static void afterOff(ServerLevel level) {
		restore();
	}

	private static void restore() {
		setting(false);
		UNPAINT.forEach(Runnable::run);
		UNPAINT.clear();
	}

	/**
	 * Through the config, as a server sets it, and saved: a config file saved by an earlier test is read back a moment later,
	 * in whatever test is running by then, and would put an unsaved setting back.
	 */
	private static void setting(boolean on) {
		CEConfig.BIOME_INTAKE_AIR.set(on);
		CEConfig.BIOME_INTAKE_AIR.save();
		CEConfig.applyTuning();
	}

	private static void paint(GameTestHelper helper, int place, ResourceKey<Biome> biome) {
		ServerLevel level = helper.getLevel();
		BlockPos from = helper.absolutePos(PLACES.get(place));
		ResourceKey<Biome> was = level.getBiome(from)
			.unwrapKey()
			.orElseThrow();
		UNPAINT.add(() -> fill(level, from, was));
		var painted = fill(level, from, biome);
		helper.assertTrue(painted.left()
			.isPresent(), "could not paint " + biome.location() + ": " + painted);
	}

	private static com.mojang.datafixers.util.Either<Integer, com.mojang.brigadier.exceptions.CommandSyntaxException> fill(
			ServerLevel level, BlockPos from, ResourceKey<Biome> biome) {
		return FillBiomeCommand.fill(level, from.offset(-4, -4, -4), from.offset(12, 8, 12), level.registryAccess()
			.registryOrThrow(Registries.BIOME)
			.getHolderOrThrow(biome));
	}

	private static void build(GameTestHelper helper) {
		for (int i = 0; i < PLACES.size(); i++) {
			paint(helper, i, PAINTED.get(i));
			TestEngine.build(helper.getLevel(), helper.absolutePos(PLACES.get(i)), true);
			// A MAF Sensor in the intake, so the fuel follows the air: on a fixed shot, more air only makes the mixture leaner
			BlockPos intake = PLACES.get(i)
				.offset(TestEngine.AIR_INTAKE);
			helper.setBlock(intake, Blocks.AIR);
			helper.setBlock(intake, EngineRigs.placePipe(helper, CEBlocks.MAF_SENSOR.get(), intake));
			helper.setBlock(intake.west(), CEBlocks.AIR_INTAKE.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.WEST));
		}
		helper.runAtTickTime(300, () -> {
			for (BlockPos place : PLACES)
				helper.setBlock(place.offset(TestEngine.STARTER_POWER), Blocks.AIR);
		});
	}

	private static EngineSummary summary(GameTestHelper helper, int place) {
		CrankshaftBlockEntity crank = helper.getBlockEntity(PLACES.get(place)
			.offset(TestEngine.PRIMARY));
		EngineSummary summary = crank.summary();
		if (summary == null)
			helper.fail("no engine in " + PAINTED.get(place)
				.location());
		return summary;
	}

	@GameTest(template = "empty_large", timeoutTicks = 900, batch = ON)
	public static void aColdBiomeGivesAnEngineMoreAndAHotOneLess(GameTestHelper helper) {
		setting(true);
		build(helper);
		helper.runAtTickTime(700, () -> {
			EngineSummary snow = summary(helper, 0);
			EngineSummary plains = summary(helper, 1);
			EngineSummary desert = summary(helper, 2);
			EngineSummary nether = summary(helper, 3);
			helper.assertTrue(Math.abs(snow.intakeCelsius() + 10) < 0.5, "snowy plains: " + snow.intakeCelsius());
			helper.assertTrue(Math.abs(plains.intakeCelsius() - 20) < 0.5, "plains: " + plains.intakeCelsius());
			helper.assertTrue(Math.abs(desert.intakeCelsius() - 40) < 0.5, "desert: " + desert.intakeCelsius());
			helper.assertTrue(Math.abs(nether.intakeCelsius() - 40) < 0.5, "nether wastes: " + nether.intakeCelsius());
			for (EngineSummary engine : List.of(snow, plains, desert, nether))
				helper.assertTrue(engine.state() == EngineState.RUNNING, "every one runs: " + engine);
			helper.assertTrue(snow.availableTorque() > plains.availableTorque() && plains.availableTorque() > desert.availableTorque(),
				"cold above temperate above hot: " + snow.availableTorque() + ", " + plains.availableTorque() + ", "
					+ desert.availableTorque());
			// Switched off while they run, every engine goes back to the temperate air and stops reading it
			setting(false);
		});
		helper.runAtTickTime(760, () -> {
			for (int i = 0; i < PLACES.size(); i++)
				helper.assertTrue(summary(helper, i).intakeCelsius() == EngineSummary.NO_AIR_READING,
					"still reading the air: " + summary(helper, i));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 900, batch = OFF)
	public static void withTheSettingOffEveryBiomeIsTheSame(GameTestHelper helper) {
		setting(false);
		build(helper);
		helper.runAtTickTime(700, () -> {
			float temperate = summary(helper, 1).availableTorque();
			helper.assertTrue(temperate > 0, "running: " + summary(helper, 1));
			for (int i = 0; i < PLACES.size(); i++) {
				EngineSummary engine = summary(helper, i);
				helper.assertTrue(engine.intakeCelsius() == EngineSummary.NO_AIR_READING, "read the air: " + engine);
				helper.assertTrue(Math.abs(engine.availableTorque() - temperate) < 0.5,
					PAINTED.get(i)
						.location() + " rates " + engine.availableTorque() + " against " + temperate);
			}
			helper.succeed();
		});
	}
}
