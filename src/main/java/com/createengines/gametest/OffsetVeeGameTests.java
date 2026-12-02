package com.createengines.gametest;

import static com.createengines.gametest.TestEngine.axisX;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.cylinder.CylinderItem;
import com.createengines.content.cylinder.CylinderSeat;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Upright cylinders standing diagonal to their crank, the two banks of a V. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class OffsetVeeGameTests {

	private static final BlockPos THROW = new BlockPos(2, 2, 2);
	private static final BlockPos NORTH_BANK = new BlockPos(2, 3, 1);
	private static final BlockPos SOUTH_BANK = new BlockPos(2, 3, 3);
	private static final BlockPos VALLEY = new BlockPos(2, 3, 2);

	/** An upright cylinder: whether it is offset depends on where it stands, not on its state. */
	private static BlockState cylinder() {
		return CEBlocks.CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP)
			.setValue(CylinderBlock.HAS_PISTON, true)
			.setValue(CylinderBlock.HAS_ROD, true);
	}

	private static void crank(GameTestHelper helper) {
		helper.setBlock(THROW.west(), axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		helper.setBlock(THROW, axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		helper.setBlock(THROW.east(), axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
	}

	private static EngineLayout scan(GameTestHelper helper) {
		return EngineScanner.scan(helper.getLevel(), helper.absolutePos(THROW));
	}

	/** Both banks join the throw's engine, 45 degrees either side of straight up and a quarter turn apart. */
	@GameTest(template = "empty")
	public static void twoDiagonalCylindersShareOneThrow(GameTestHelper helper) {
		crank(helper);
		helper.setBlock(NORTH_BANK, cylinder());
		helper.setBlock(SOUTH_BANK, cylinder());
		EngineLayout layout = scan(helper);
		helper.assertTrue(layout != null && layout.cylinders()
			.size() == 2, "Two cylinders: " + layout);
		double first = layout.cylinders()
			.get(0)
			.tdcAngle();
		double second = layout.cylinders()
			.get(1)
			.tdcAngle();
		helper.assertTrue(Math.abs(Math.abs(first - second) - 90) < 0.001 && Math.abs(Math.abs(first % 90) - 45) < 0.001,
			"Top dead centres: " + first + ", " + second);
		for (EngineLayout.Cylinder placed : layout.cylinders()) {
			helper.assertTrue(placed.throwPos()
				.equals(helper.absolutePos(THROW)) && placed.bore() == Direction.UP, "On the throw, bored up: " + placed);
		}
		for (BlockPos pos : new BlockPos[] {NORTH_BANK, SOUTH_BANK})
			helper.assertTrue(EngineScanner.crankSeeds(helper.getLevel(), helper.absolutePos(pos))
				.contains(helper.absolutePos(THROW)), "A change at " + pos + " finds the crank");
		CylinderBlockEntity body = helper.getBlockEntity(NORTH_BANK);
		helper.assertTrue(body.crankThrow() != null && body.crankThrow()
			.getBlockPos()
			.equals(helper.absolutePos(THROW)), "The rod finds its throw");
		helper.succeed();
	}

	/**
	 * A cylinder with a crank right behind it is straight on that crank, whatever else is diagonal to it: it joins the
	 * crank it stands on and no other, and is not an offset one.
	 */
	@GameTest(template = "empty")
	public static void aCylinderOnAThrowIsStraightWhateverIsDiagonalToIt(GameTestHelper helper) {
		crank(helper);
		helper.setBlock(VALLEY, cylinder());
		// A second crank diagonal to it, which it must not take instead
		helper.setBlock(THROW.south(), axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		EngineLayout layout = scan(helper);
		helper.assertTrue(layout != null && layout.cylinders()
			.size() == 1, "One cylinder: " + layout);
		var placed = layout.cylinders()
			.get(0);
		helper.assertTrue(placed.throwPos()
			.equals(helper.absolutePos(THROW)), "On the throw behind it: " + placed);
		helper.assertTrue(!CylinderSeat.offset(helper.absolutePos(THROW), helper.absolutePos(VALLEY), Direction.UP),
			"Straight, not offset");
		helper.succeed();
	}

	/** With a crank diagonal on both sides there is no saying which one it drives, so it drives neither. */
	@GameTest(template = "empty")
	public static void anOffsetCylinderBetweenTwoCranksTakesNeither(GameTestHelper helper) {
		crank(helper);
		helper.setBlock(NORTH_BANK, cylinder());
		helper.setBlock(THROW.north(2), axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		EngineLayout layout = scan(helper);
		helper.assertTrue(layout != null && layout.cylinders()
			.isEmpty(), "Neither crank takes it: " + layout);
		helper.succeed();
	}

	/** The throw is read from the world, so a V turned a quarter round is still a V. */
	@GameTest(template = "empty")
	public static void aTurnedVeeStillFindsItsThrow(GameTestHelper helper) {
		BlockPos turned = new BlockPos(2, 2, 2);
		helper.setBlock(turned, CEBlocks.CRANK_THROW.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		for (BlockPos bank : new BlockPos[] {turned.above()
			.east(), turned.above()
				.west()})
			helper.setBlock(bank, cylinder().rotate(Rotation.CLOCKWISE_90));
		EngineLayout layout = EngineScanner.scan(helper.getLevel(), helper.absolutePos(turned));
		helper.assertTrue(layout != null && layout.cylinders()
			.size() == 2, "Both banks on the turned crank: " + layout);
		helper.succeed();
	}

	/** By hand: sneaking, near a side edge of the throw's top face the cylinder goes diagonal, in the middle straight on. */
	@GameTest(template = "empty")
	public static void clickingTheEdgeOfAThrowPlacesACylinderDiagonally(GameTestHelper helper) {
		crank(helper);
		var player = helper.makeMockPlayer(GameType.CREATIVE);
		BlockPos at = helper.absolutePos(THROW);
		ItemStack held = new ItemStack(CEBlocks.CYLINDER.get(), 3);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		for (double lean : new double[] {-0.4, 0.4, 0}) {
			Vec3 hit = Vec3.atCenterOf(at)
				.add(0, 0.5, lean);
			player.setShiftKeyDown(true);
			held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, at, false)));
		}
		for (BlockPos bank : new BlockPos[] {NORTH_BANK, SOUTH_BANK}) {
			helper.assertBlockState(bank, s -> s.getBlock() instanceof CylinderBlock
				&& s.getValue(CylinderBlock.FACING) == Direction.UP, () -> "A cylinder at " + bank);
			helper.assertTrue(CylinderSeat.offset(helper.absolutePos(THROW), helper.absolutePos(bank), Direction.UP),
				"Diagonal to the throw at " + bank);
		}
		helper.assertBlockState(VALLEY, s -> s.getBlock() instanceof CylinderBlock, () -> "A cylinder on the throw");
		helper.assertTrue(!CylinderSeat.offset(helper.absolutePos(THROW), helper.absolutePos(VALLEY), Direction.UP),
			"Straight on the throw");
		helper.assertTrue(CylinderItem.side(Axis.X, Direction.UP, new Vec3(0.4, 0.5, 0)) == null,
			"The edges across the crank's ends do not lean");
		// Without sneaking the same edge click places straight on, as it always has
		helper.setBlock(VALLEY, Blocks.AIR);
		player.setShiftKeyDown(false);
		held.setCount(1);
		held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(at)
				.add(0, 0.5, 0.4), Direction.UP, at, false)));
		helper.assertBlockState(VALLEY, s -> s.getBlock() instanceof CylinderBlock, () -> "An edge click without sneaking places a cylinder");
		helper.assertTrue(!CylinderSeat.offset(helper.absolutePos(THROW), helper.absolutePos(VALLEY), Direction.UP),
			"An edge click without sneaking is straight on");
		helper.succeed();
	}

	/**
	 * A diagonal V runs: one lobe between the banks times both, geared to half speed through an idler beside the crank.
	 */
	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aDiagonalVeeRunsOnOneValleyLobe(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		for (BlockPos gone : new BlockPos[] {TestEngine.CYLINDER, TestEngine.HEAD, TestEngine.AIR_INTAKE, TestEngine.EXHAUST,
			TestEngine.LOBE, new BlockPos(3, 4, 3), new BlockPos(4, 4, 3), new BlockPos(5, 4, 3), new BlockPos(5, 3, 3),
			new BlockPos(6, 3, 3), new BlockPos(6, 4, 3)})
			helper.setBlock(gone, Blocks.AIR);
		for (BlockPos bank : new BlockPos[] {NORTH_BANK, SOUTH_BANK}) {
			helper.setBlock(bank, cylinder());
			helper.setBlock(bank.above(), CEBlocks.CYLINDER_HEAD.getDefaultState()
				.setValue(CylinderHeadBlock.FACING, Direction.UP)
				.setValue(CylinderHeadBlock.HAS_INJECTOR, true));
			// East and west of each head, not north or south: the template's wall is there and would cover a mouth
			helper.setBlock(bank.above()
				.east(), CEBlocks.AIR_INTAKE.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.EAST));
			helper.setBlock(bank.above()
				.west(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.WEST));
		}
		helper.setBlock(VALLEY, axisX(CEBlocks.CAM_LOBE.getDefaultState()));
		for (int x = 3; x <= 5; x++)
			helper.setBlock(new BlockPos(x, 3, 2), axisX(CEBlocks.CAMSHAFT.getDefaultState()));
		// The crank's small cog turns one beside it, whose shaft carries a second that meshes the cam's large cog: 1:2
		helper.setBlock(new BlockPos(5, 2, 3), axisX(AllBlocks.COGWHEEL.getDefaultState()));
		helper.setBlock(new BlockPos(6, 2, 3), axisX(AllBlocks.COGWHEEL.getDefaultState()));
		helper.setBlock(new BlockPos(6, 3, 2), axisX(AllBlocks.LARGE_COGWHEEL.getDefaultState()));

		EngineLayout layout = scan(helper);
		double tdc = layout.cylinders()
			.get(0)
			.tdcAngle();
		CamshaftBlockEntity cam = helper.getBlockEntity(VALLEY);
		cam.lobeAngle.setValue((int) Math.round(((tdc / 2) % 180 + 180) % 180 / CamshaftBlockEntity.LOBE_ANGLE_STEP));
		for (BlockPos bank : new BlockPos[] {NORTH_BANK, SOUTH_BANK}) {
			CylinderHeadBlockEntity head = helper.getBlockEntity(bank.above());
			head.oilTank()
				.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
					.getSource(), 250), FluidAction.EXECUTE);
			head.tank()
				.fill(new FluidStack(CEFluids.DIESEL.get()
					.getSource(), 250), FluidAction.EXECUTE);
		}

		helper.runAtTickTime(400, () -> {
			CylinderBlockEntity north = helper.getBlockEntity(NORTH_BANK);
			CylinderBlockEntity south = helper.getBlockEntity(SOUTH_BANK);
			CylinderStatus first = north.status();
			CylinderStatus second = south.status();
			helper.assertTrue(first != null && second != null, "Both banks are part of the engine");
			helper.assertTrue(first.lobe() != null && first.lobe()
				.equals(second.lobe()), "One lobe works both: " + first + " and " + second);
			helper.assertTrue(Math.abs(first.timingError()) < 1 && Math.abs(second.timingError()) < 1,
				"Both on time: " + first + " and " + second);
			CrankshaftBlockEntity primary = helper.getBlockEntity(TestEngine.PRIMARY);
			helper.assertTrue(primary.summary() != null && primary.summary()
				.firing() == 2, "Both banks fire: " + primary.summary());
			helper.succeed();
		});
	}
}
