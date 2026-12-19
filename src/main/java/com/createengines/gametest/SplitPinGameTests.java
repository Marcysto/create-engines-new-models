package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.content.crankshaft.CrankThrowBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.crankshaft.SplitValueBox;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A split pin gives its throw two pins, half the split angle either side of the throw angle, one for each rod of a V. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SplitPinGameTests {

	private static final BlockPos THROW = TestEngine.THROW;
	private static final BlockPos SIDE = TestEngine.SIDE_CYLINDER;
	/** The side cylinder's lobe, on top of its head. */
	private static final BlockPos SIDE_LOBE = new BlockPos(2, 3, 0);

	private static void vee(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		TestEngine.addSideCylinder(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
	}

	private static void split(GameTestHelper helper, int steps) {
		helper.setBlock(THROW, helper.getBlockState(THROW)
			.setValue(CrankThrowBlock.SPLIT_PIN, true));
		((CrankshaftBlockEntity) helper.getBlockEntity(THROW)).splitAngle.setValue(steps);
	}

	private static double tdc(GameTestHelper helper, BlockPos at) {
		EngineLayout layout = EngineScanner.scan(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY));
		for (EngineLayout.Cylinder cylinder : layout.cylinders())
			if (cylinder.pos()
				.equals(helper.absolutePos(at)))
				return cylinder.tdcAngle();
		helper.fail("no cylinder at " + at);
		return 0;
	}

	private static double gap(double a, double b) {
		double gap = Math.abs(a - b) % 360;
		return Math.min(gap, 360 - gap);
	}

	@GameTest(template = "empty")
	public static void aSplitPinGoesOnAThrowAndComesOffAgain(GameTestHelper helper) {
		vee(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CEItems.SPLIT_PIN.get(), 2));
		helper.useBlock(THROW, player);
		helper.assertTrue(helper.getBlockState(THROW)
			.getValue(CrankThrowBlock.SPLIT_PIN), "The pin goes on the throw");
		helper.assertTrue(player.getMainHandItem()
			.getCount() == 1, "One pin is used");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(true);
		helper.useBlock(THROW, player);
		helper.assertTrue(!helper.getBlockState(THROW)
			.getValue(CrankThrowBlock.SPLIT_PIN), "Sneaking with an empty hand takes it off");
		helper.assertTrue(player.getInventory()
			.contains(new ItemStack(CEItems.SPLIT_PIN.get())), "and it comes back to the hand");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aSplitPinDoesNotGoOnACylinder(GameTestHelper helper) {
		vee(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CEItems.SPLIT_PIN.get()));
		helper.useBlock(SIDE, player);
		helper.assertTrue(player.getMainHandItem()
			.getCount() == 1, "A cylinder does not take it");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void theTwoRodsOfAThrowAreTimedHalfTheSplitAngleEitherWay(GameTestHelper helper) {
		vee(helper);
		double plainSide = tdc(helper, SIDE);
		double plainUp = tdc(helper, TestEngine.CYLINDER);
		split(helper, 18);
		double side = tdc(helper, SIDE);
		double up = tdc(helper, TestEngine.CYLINDER);
		helper.assertTrue(gap(side, plainSide) < 45 + 1e-6 && gap(side, plainSide) > 45 - 1e-6,
			"One rod moves half the split angle: " + plainSide + " to " + side);
		helper.assertTrue(gap(up, plainUp) < 45 + 1e-6 && gap(up, plainUp) > 45 - 1e-6,
			"and the other moves as far: " + plainUp + " to " + up);
		helper.assertTrue(gap((side - plainSide) + (up - plainUp), 0) < 1e-6, "in opposite directions");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aSplitPinMovesNothingOnAThrowWithOneRod(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		double before = tdc(helper, TestEngine.CYLINDER);
		split(helper, 18);
		helper.assertTrue(gap(tdc(helper, TestEngine.CYLINDER), before) < 1e-6, "A lone rod has no pair to be split from");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aSplitAngleDoesNothingWithoutAPin(GameTestHelper helper) {
		vee(helper);
		double before = tdc(helper, SIDE);
		((CrankshaftBlockEntity) helper.getBlockEntity(THROW)).splitAngle.setValue(30);
		helper.assertTrue(gap(tdc(helper, SIDE), before) < 1e-6, "Without a split pin the split angle is not read");
		helper.assertTrue(!SplitValueBox.fitted(helper.getBlockState(THROW)), "and the split box stays hidden");
		split(helper, 30);
		helper.assertTrue(SplitValueBox.fitted(helper.getBlockState(THROW)), "With a pin the split box shows");
		helper.succeed();
	}

	/** A ninety degree V on one throw cannot fire evenly; with a split pin the Timing Tool makes it fire every half turn. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void theTimingToolSetsTheSplitAngleSoAVeeFiresEvenly(GameTestHelper helper) {
		vee(helper);
		helper.setBlock(SIDE_LOBE, TestEngine.axisX(CEBlocks.CAM_LOBE.getDefaultState()));
		TimingToolItem.Result plain = TimingToolItem.apply(helper.getLevel(), helper.absolutePos(THROW), FiringPlanner.Style.SMOOTH);
		helper.assertTrue(plain != null && plain.plan() != null && !plain.plan()
			.even(), "On one pin a ninety degree V is uneven");
		split(helper, 0);
		TimingToolItem.Result result = TimingToolItem.apply(helper.getLevel(), helper.absolutePos(THROW), FiringPlanner.Style.SMOOTH);
		helper.assertTrue(result != null && result.plan() != null && result.plan()
			.even(), "With a split pin it is even: " + (result == null || result.plan() == null ? null : result.plan()
				.deviation()));
		helper.assertTrue(gap(tdc(helper, SIDE), tdc(helper, TestEngine.CYLINDER)) < 1e-6,
			"Both rods reach top dead centre together, a turn apart in the cycle: " + tdc(helper, SIDE) + ", "
				+ tdc(helper, TestEngine.CYLINDER));
		helper.succeed();
	}

	/** The pin and the angle are in a blueprint, and a turn or a mirror leaves the engine as it was. */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aTurnedSplitPinEngineScansAsTheSameEngine(GameTestHelper helper) throws BlueprintException {
		vee(helper);
		split(helper, 18);
		BlockState seen = helper.getBlockState(THROW);
		helper.assertTrue(seen.getValue(CrankThrowBlock.SPLIT_PIN), "built with a pin");
		BlueprintTurnGameTests.turnedCopiesScanAlike(helper, TestEngine.HEAD);
	}
}
