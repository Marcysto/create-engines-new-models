package com.createengines.gametest;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.api.EngineApi;
import com.createengines.api.EngineBuild;
import com.createengines.api.EngineExtensions;
import com.createengines.api.EngineSourceProvider;
import com.createengines.api.EngineStatus;
import com.createengines.api.EngineView;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.sim.AbstractTorqueSource;
import com.createengines.engine.sim.TorqueSource;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** API 1.4 in a real engine: what a source offers the dynamometer is in the capacity, and its firing counts as running. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SourceRatingGameTests {

	/** Many cylinders' worth, so that it shows whatever the test engine does. */
	private static final double TORQUE = 3;

	/** A motor of steady torque; whether it is offered to the dynamometer and whether it says it fired are switches. */
	private static final class Switched extends AbstractTorqueSource {
		static boolean offered;
		private final boolean fires;

		Switched(boolean fires) {
			this.fires = fires;
		}

		@Override
		public double advance(double angle, double rotaryAngle, int direction, double delta, double dt) {
			return TORQUE * Math.toRadians(delta);
		}

		@Override
		public double availableWork() {
			return TORQUE * Math.toRadians(720);
		}

		@Override
		public boolean fired() {
			return fires;
		}

		@Override
		public TorqueSource ratingCopy() {
			return offered ? new Switched(fires) : null;
		}

		@Override
		public Object ratingState() {
			return offered;
		}
	}

	private record Provider(boolean fires) implements EngineSourceProvider {
		@Override
		public List<TorqueSource> sourcesFor(Level level, EngineBuild build) {
			return List.of(new Switched(fires));
		}
	}

	private static float capacity(GameTestHelper helper) {
		return ((CrankshaftBlockEntity) helper.getLevel()
			.getBlockEntity(helper.absolutePos(TestEngine.PRIMARY))).publishedCapacity();
	}

	/** Each registers a provider every engine in the world is asked about, so each runs alone in its own batch. */
	@GameTest(template = "empty", timeoutTicks = 900, batch = "source-rating-capacity")
	public static void aSourceIsInTheStressCapacityWhileItOffersACopyAndOutOfItWhenItStops(GameTestHelper helper) {
		Provider provider = new Provider(false);
		Switched.offered = true;
		EngineExtensions.register(provider);
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		float[] with = new float[1];
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> {
			with[0] = capacity(helper);
			Switched.offered = false;
		});
		helper.runAtTickTime(800, () -> {
			float without = capacity(helper);
			EngineExtensions.unregister(provider);
			helper.assertTrue(with[0] > 0 && without > 0 && with[0] > without * 2,
				"three units of torque offered to the dynamometer dwarf one cylinder's: " + with[0] + " with, " + without + " without");
			helper.succeed();
		});
	}

	/** No cylinders at all: a crank and the source. Health counts what the source says, where it used to say unbuilt. */
	@GameTest(template = "empty", timeoutTicks = 200, batch = "source-rating-bare")
	public static void aBareCrankWithAFiringSourceIsNotCalledUnbuilt(GameTestHelper helper) {
		Provider provider = new Provider(true);
		Switched.offered = true;
		EngineExtensions.register(provider);
		helper.setBlock(TestEngine.PRIMARY, TestEngine.axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		helper.runAtTickTime(150, () -> {
			EngineView view = EngineApi.viewAt(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY))
				.orElseThrow();
			EngineExtensions.unregister(provider);
			helper.assertTrue(view.cylinders() == 0 && !view.health()
				.equals("failing"), "nothing missing from an engine that is all source: " + view);
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 600, batch = "source-rating-running")
	public static void anEngineWhoseOnlyFiringIsAnAddedSourceShowsAsRunning(GameTestHelper helper) {
		Provider provider = new Provider(true);
		Switched.offered = true;
		EngineExtensions.register(provider);
		// No fuel: the cylinder never fires, so only the added source can say the engine runs
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> {
			EngineView view = EngineApi.viewAt(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY))
				.orElseThrow();
			EngineExtensions.unregister(provider);
			helper.assertTrue(view.status() == EngineStatus.RUNNING && view.firing() == 0,
				"running on the added source with no cylinder firing: " + view);
			helper.succeed();
		});
	}
}
