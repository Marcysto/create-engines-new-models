package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.supercharger.SuperchargerBlockEntity;
import com.createengines.content.turbo.TurbochargerBlock;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.registry.CEBlocks;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A packed engine's turbo is seen to spin: the pack tells its client how fast, since nothing ticks the miniature's own. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackTurboGameTests {

	/** The test engine with a turbo on its exhaust, as a design. */
	private static PackedDesign design(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(TestEngine.EXHAUST, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(TurbochargerBlock.FACING, Direction.WEST));
		helper.setBlock(TestEngine.EXHAUST.south(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		return captured(helper);
	}

	private static PackedDesign captured(GameTestHelper helper) {
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aPackTellsItsClientHowFastItsTurboSpins(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design(helper), PackSize.HALF);
		helper.succeedWhen(() -> {
			helper.assertTrue(pack.spool() > 0.02f, "The wheel spools up: " + pack.spool());
			float sent = pack.getUpdateTag(helper.getLevel()
				.registryAccess())
				.getFloat("Spool");
			helper.assertTrue(sent == pack.spool(), "and the client is told: " + sent);
		});
	}

	/** The test engine blown by a supercharger its own drive line turns, a gearbox under it: as a design. */
	private static PackedDesign blown(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(new BlockPos(5, 2, 1), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()));
		helper.setBlock(new BlockPos(4, 2, 1), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		helper.setBlock(new BlockPos(3, 2, 1), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		helper.setBlock(new BlockPos(2, 2, 1), AllBlocks.GEARBOX.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
		helper.setBlock(new BlockPos(2, 3, 1), AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
		helper.setBlock(TestEngine.AIR_INTAKE, CEBlocks.SUPERCHARGER.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
		helper.setBlock(TestEngine.AIR_INTAKE.west(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.WEST));
		return captured(helper);
	}

	/**
	 * A design recorded from an engine at work, its shafts saved as they turned, runs as steadily as one recorded at rest: the
	 * crank stopped for a second out of every two, taken for a shaft that nothing drives.
	 */
	@GameTest(template = "empty", timeoutTicks = 700)
	public static void aPackOfAnEngineRecordedAtWorkTurnsWithoutABreak(GameTestHelper helper) {
		blown(helper);
		helper.setBlock(TestEngine.MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.UP));
		((CreativeMotorBlockEntity) helper.getBlockEntity(TestEngine.MOTOR)).generatedSpeed.setValue(TestEngine.MOTOR_RPM);
		PackedEngineBlockEntity[] pack = new PackedEngineBlockEntity[1];
		int[] still = new int[1];
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			if (t == 200) {
				helper.assertTrue(((CrankshaftBlockEntity) helper.getBlockEntity(TestEngine.PRIMARY)).getTheoreticalSpeed() != 0,
					"The engine is at work when it is recorded");
				helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
				pack[0] = PackUnpackGameTests.runningPack(helper, captured(helper), PackSize.HALF);
			}
			// Cranked to life, then left to run by itself
			if (t == 260)
				PackRigs.clear(helper, PackRigs.starterAt(pack[0]));
			if (t > 220 && pack[0].turning() == 0)
				still[0]++;
			if (t < 500)
				return;
			helper.assertTrue(still[0] == 0, "It stood still for " + still[0] + " of 280 ticks");
			helper.succeed();
		});
	}

	/** A supercharger in a pack blows for as long as the engine runs, and not only until the engine has weighed its shaft. */
	@GameTest(template = "empty", timeoutTicks = 700)
	public static void aPacksSuperchargerBlowsForAsLongAsItRuns(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, blown(helper), PackSize.HALF);
		float[] least = {Float.MAX_VALUE};
		int[] worst = {0};
		EveryTick.run(helper, () -> {
			int t = (int) helper.getTick();
			if (t < 120)
				return;
			for (var part : pack.engine()
				.level()
				.getBlockEntities())
				if (part instanceof SuperchargerBlockEntity blower) {
					float blown = blower.onEngine() && blower.shaftRpm() > 0 ? blower.boost() : 0;
					if (blown < least[0]) {
						least[0] = blown;
						worst[0] = t;
					}
				}
			if (t < 600)
				return;
			helper.assertTrue(least[0] > 0.4f, "It is down to " + least[0] + " atmospheres at tick " + worst[0]);
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void aWheelTurnsAsItIsToldAndRunsDown(GameTestHelper helper) {
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at, CEBlocks.TURBOCHARGER.getDefaultState());
		TurbochargerBlockEntity turbo = (TurbochargerBlockEntity) helper.getBlockEntity(at);
		helper.assertTrue(turbo.wheelAngle(0) == 0, "Still at first");
		turbo.turnWheel(1);
		float first = turbo.wheelAngle(0);
		helper.assertTrue(first > 0, "Told to spin, it turns: " + first);
		for (int i = 0; i < 200; i++)
			turbo.turnWheel(0);
		float rest = turbo.wheelAngle(0);
		turbo.turnWheel(0);
		helper.assertTrue(Math.abs(turbo.wheelAngle(0) - rest) < 0.01f, "and it runs down");
		helper.succeed();
	}
}
