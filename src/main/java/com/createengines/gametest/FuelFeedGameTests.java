package com.createengines.gametest;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.api.EngineBuild;
import com.createengines.api.EngineExtensions;
import com.createengines.api.EngineSourceProvider;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.sim.FuelFeed;
import com.createengines.engine.sim.TorqueSource;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The fuel an engine gives an addon's source (API 1.5): the engine's gallery, the tank of a block the provider names, or nothing. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class FuelFeedGameTests {

	/** Keeps the feed the engine gave it. */
	private static final class FeedSource extends IdleSource {
		volatile FuelFeed feed;

		@Override
		public void setFuelFeed(FuelFeed feed) {
			this.feed = feed;
		}
	}

	private static EngineSourceProvider provider(BlockPos primary, FeedSource source, BlockPos fuelAt) {
		return new EngineSourceProvider() {
			@Override
			public List<TorqueSource> sourcesFor(Level level, EngineBuild build) {
				return build.primary()
					.equals(primary) ? List.of(source) : List.of();
			}

			@Override
			public BlockPos fuelAt(TorqueSource asked) {
				return fuelAt;
			}
		};
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aSourceNamingAHeadDrawsFromTheEnginesGallery(GameTestHelper helper) {
		BlockPos primary = helper.absolutePos(TestEngine.PRIMARY);
		FeedSource source = new FeedSource();
		EngineSourceProvider provider = provider(primary, source, helper.absolutePos(TestEngine.HEAD));
		EngineExtensions.register(provider);
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(100, () -> {
			EngineExtensions.unregister(provider);
			helper.assertTrue(source.feed != null && source.feed != FuelFeed.NONE, "the source should be given a feed");
			helper.assertTrue("create_engines:diesel".equals(source.feed.fuelId()), "it names the fuel: " + source.feed.fuelId());
			helper.assertTrue(source.feed.energyPerMb() > 0, "and its energy: " + source.feed.energyPerMb());
			CylinderHeadBlockEntity head = (CylinderHeadBlockEntity) helper.getBlockEntity(TestEngine.HEAD);
			int before = head.tank()
				.getFluidAmount();
			double given = source.feed.draw(40);
			helper.assertTrue(Math.abs(given - 40) < 1e-6, "a draw the tank can meet is met in full: " + given);
			int after = head.tank()
				.getFluidAmount();
			helper.assertTrue(before - after >= 1, "the head's tank is what paid: " + before + " to " + after);
			head.tank()
				.drain(10000, FluidAction.EXECUTE);
			helper.assertTrue(source.feed.draw(40) < 40, "a dry tank gives less than asked");
			helper.assertTrue(source.feed.fuelId() == null, "and names no fuel");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aSourceNamingAnotherBlockDrawsFromItsFluidTank(GameTestHelper helper) {
		BlockPos primary = helper.absolutePos(TestEngine.PRIMARY);
		BlockPos tankAt = new BlockPos(6, 2, 6);
		helper.setBlock(tankAt, AllBlocks.FLUID_TANK.getDefaultState());
		IFluidHandler tank = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(tankAt), null);
		helper.assertTrue(tank != null, "the test tank has a fluid handler");
		tank.fill(new FluidStack(CEFluids.DIESEL.get()
			.getSource(), 500), FluidAction.EXECUTE);
		FeedSource source = new FeedSource();
		EngineSourceProvider provider = provider(primary, source, helper.absolutePos(tankAt));
		EngineExtensions.register(provider);
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		helper.runAtTickTime(100, () -> {
			EngineExtensions.unregister(provider);
			helper.assertTrue(source.feed != null && "create_engines:diesel".equals(source.feed.fuelId()),
				"the tank's diesel is the fuel: " + (source.feed == null ? null : source.feed.fuelId()));
			double given = 0;
			for (int i = 0; i < 100; i++)
				given += source.feed.draw(0.5);
			helper.assertTrue(Math.abs(given - 50) < 1e-6, "halves of a mB add up: " + given);
			int left = tank.getFluidInTank(0)
				.getAmount();
			helper.assertTrue(left < 500 && left >= 440, "the tank paid for them, in whole mB: " + left);
			tank.drain(10000, FluidAction.EXECUTE);
			// The fraction of a mB the last whole one left over is still the source's to burn
			source.feed.draw(10);
			helper.assertTrue(source.feed.draw(1) == 0 && source.feed.fuelId() == null, "a dry tank gives nothing");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aSourceNamingNoBlockIsGivenNoFuel(GameTestHelper helper) {
		BlockPos primary = helper.absolutePos(TestEngine.PRIMARY);
		FeedSource source = new FeedSource();
		EngineSourceProvider provider = provider(primary, source, null);
		EngineExtensions.register(provider);
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(100, () -> {
			EngineExtensions.unregister(provider);
			helper.assertTrue(source.feed == FuelFeed.NONE, "no block named, no feed: " + source.feed);
			helper.assertTrue(source.feed.draw(10) == 0 && source.feed.fuelId() == null, "and it gives nothing");
			helper.succeed();
		});
	}
}
