package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Radials: as many cylinders round one throw as fit, straight on its four faces and diagonal at its corners, built by
 * hand and with the Bank Builder. A player crashed building one; nothing here may throw.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class RadialGameTests {

	/** Where the test engine's corner goes in the large room, with space below the crank for the lower banks. */
	private static final BlockPos ORIGIN = new BlockPos(10, 3, 10);

	private record Bank(BlockPos cylinder, Direction bore) {
	}

	/**
	 * Round {@link TestEngine#THROW}, which already has its cylinder on top: the other three faces, and four corners,
	 * the lower two bored down and the upper two bored out sideways (the test engine's head and cam are above).
	 */
	private static final Bank[] RADIAL = {new Bank(new BlockPos(2, 1, 2), Direction.DOWN),
		new Bank(new BlockPos(2, 2, 1), Direction.NORTH), new Bank(new BlockPos(2, 2, 3), Direction.SOUTH),
		new Bank(new BlockPos(2, 1, 1), Direction.DOWN), new Bank(new BlockPos(2, 1, 3), Direction.DOWN),
		new Bank(new BlockPos(2, 3, 1), Direction.NORTH), new Bank(new BlockPos(2, 3, 3), Direction.SOUTH)};

	private static void fill(GameTestHelper helper, BlockPos head) {
		CylinderHeadBlockEntity entity = helper.getBlockEntity(head);
		entity.oilTank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		entity.tank()
			.fill(new FluidStack(CEFluids.DIESEL.get()
				.getSource(), 250), FluidAction.EXECUTE);
	}

	/** Eight cylinders on one throw, four of them diagonal, start, run and are timed without anything throwing. */
	@GameTest(template = StressRigs.LARGE, timeoutTicks = 600)
	public static void anEightCylinderRadialOnOneThrowRuns(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(ORIGIN), true);
		for (Bank bank : RADIAL) {
			BlockPos cylinder = ORIGIN.offset(bank.cylinder());
			helper.setBlock(cylinder, CEBlocks.CYLINDER.getDefaultState()
				.setValue(CylinderBlock.FACING, bank.bore())
				.setValue(CylinderBlock.HAS_PISTON, true)
				.setValue(CylinderBlock.HAS_ROD, true));
			helper.setBlock(cylinder.relative(bank.bore()), CEBlocks.CYLINDER_HEAD.getDefaultState()
				.setValue(CylinderHeadBlock.FACING, bank.bore())
				.setValue(CylinderHeadBlock.HAS_INJECTOR, true));
			fill(helper, cylinder.relative(bank.bore()));
		}
		List<String> problems = new ArrayList<>();
		BlockPos crank = helper.absolutePos(ORIGIN.offset(TestEngine.THROW));
		StressRigs.guard(problems, "scan", () -> {
			EngineLayout layout = EngineScanner.scan(helper.getLevel(), crank);
			if (layout == null || layout.cylinders()
				.size() != RADIAL.length + 1)
				problems.add("Eight cylinders: " + layout);
		});
		for (FiringPlanner.Style style : FiringPlanner.Style.values())
			StressRigs.guard(problems, "timing " + style, () -> TimingToolItem.apply(helper.getLevel(), crank, style));
		StressRigs.report(helper, problems);
		helper.runAtTickTime(400, () -> {
			EngineLayout layout = EngineScanner.scan(helper.getLevel(), crank);
			helper.assertTrue(layout != null && layout.cylinders()
				.size() == RADIAL.length + 1, "Still eight cylinders after running: " + layout);
			helper.succeed();
		});
	}

	/**
	 * The Bank Builder's X on a throw, then its vee on the same throw, then the corners filled by sneak-clicking a
	 * cylinder at each side edge of every face: every layout laid over every other.
	 */
	@GameTest(template = StressRigs.LARGE, timeoutTicks = 200)
	public static void bankBuilderLayoutsLaidOverEachOtherDoNotThrow(GameTestHelper helper) {
		BlockPos at = new BlockPos(10, 8, 10);
		helper.setBlock(at.west(), TestEngine.axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		helper.setBlock(at, TestEngine.axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		helper.setBlock(at.east(), TestEngine.axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		var player = helper.makeMockPlayer(GameType.CREATIVE);
		BlockPos crank = helper.absolutePos(at);
		List<String> problems = new ArrayList<>();
		for (BankBuilderItem.Layout layout : BankBuilderItem.Layout.values())
			for (Direction face : new Direction[] {Direction.UP, Direction.NORTH, Direction.DOWN, Direction.SOUTH})
				StressRigs.guard(problems, layout + " on " + face, () -> {
					BankBuilderItem.build(helper.getLevel(), crank, face, layout, player, true);
					EngineScanner.scan(helper.getLevel(), crank);
				});
		for (FiringPlanner.Style style : FiringPlanner.Style.values())
			StressRigs.guard(problems, "timing " + style, () -> TimingToolItem.apply(helper.getLevel(), crank, style));
		StressRigs.report(helper, problems);
		helper.runAtTickTime(100, () -> {
			EngineLayout layout = EngineScanner.scan(helper.getLevel(), crank);
			helper.assertTrue(layout != null && !layout.cylinders()
				.isEmpty(), "Built: " + layout);
			helper.succeed();
		});
	}
}
