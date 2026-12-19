package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.differential.SummingDifferentialBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDrivelineBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The load a summing differential puts on an engine: it goes when the differential stops loading that crank, two
 * differentials on one engine add up, and one engine at both sides is not counted as two. Cranks are held by hand, as in
 * {@link SummingDifferentialGameTests}.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SummingLoadGameTests {

	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos A = DIFF.west();
	private static final BlockPos B = DIFF.east();

	/** The crank at the side is taken away: the primary beyond the gap is let go. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void losingTheSideCrankLetsTheEngineGo(GameTestHelper helper) {
		differential(helper, DIFF);
		CrankshaftBlockEntity side = crank(helper, A, 40, 10);
		CrankshaftBlockEntity primary = crank(helper, A.west(), 40, 10);
		crank(helper, B, 40, 10);
		side.setPrimary(helper.absolutePos(A.west()), 1);
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(primary.outsideLoad() > 0, "Loaded through the side crank: " + primary.outsideLoad());
			helper.setBlock(A, Blocks.AIR.defaultBlockState());
		});
		helper.runAtTickTime(150, () -> {
			helper.assertTrue(primary.outsideLoad() == 0, "Let go: " + primary.outsideLoad());
			helper.succeed();
		});
	}

	/**
	 * The line is built out past the side crank, which hands the engine to the new end: the old primary gives up the load,
	 * rather than leave it on the line twice.
	 */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aNewPrimaryDoesNotLeaveTheLoadOnTheOldOne(GameTestHelper helper) {
		differential(helper, DIFF);
		CrankshaftBlockEntity side = crank(helper, A, 40, 10);
		crank(helper, B, 40, 10);
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(side.outsideLoad() > 0, "The side crank is its own primary");
			crank(helper, A.west(), 40, 10);
		});
		helper.runAtTickTime(200, () -> {
			CrankshaftBlockEntity beyond = helper.getBlockEntity(A.west());
			helper.assertTrue(helper.absolutePos(A.west())
				.equals(side.primaryPos()), "The line's far end leads now: " + side.primaryPos());
			helper.assertTrue(beyond.outsideLoad() > 0, "The new primary carries it");
			helper.assertTrue(side.outsideLoad() == 0, "And the old one does not as well: " + side.outsideLoad());
			helper.succeed();
		});
	}

	/** One engine with a differential at each end of its crankshaft carries both loads, not whichever spoke last. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void twoDifferentialsOnOneEngineAddUp(GameTestHelper helper) {
		BlockPos middle = new BlockPos(3, 1, 3);
		differential(helper, middle.west());
		differential(helper, middle.east());
		CrankshaftBlockEntity shared = crank(helper, middle, 40, 100);
		CrankshaftBlockEntity west = crank(helper, middle.west(2), 40, 100);
		CrankshaftBlockEntity east = crank(helper, middle.east(2), 40, 100);
		helper.runAtTickTime(150, () -> {
			helper.assertTrue(west.outsideLoad() > 0 && east.outsideLoad() > 0, "Both outputs are loaded");
			helper.assertTrue(Math.abs(shared.outsideLoad() - west.outsideLoad() - east.outsideLoad()) < 0.01f,
				"The shared engine carries both: " + shared.outsideLoad() + " against " + west.outsideLoad() + " and " + east.outsideLoad());
			helper.succeed();
		});
	}

	/**
	 * Two lines geared together over the top, one at each side, are one engine: it offers what it has once, and carries the
	 * whole output.
	 */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void oneEngineAtBothSidesIsNotCountedTwice(GameTestHelper helper) {
		differential(helper, DIFF);
		// The first line leads the engine; the second is turned by the gearing and generates nothing, as in a built one
		gearOverTheTop(helper);
		CrankshaftBlockEntity b = crank(helper, B, 0, 0);
		CrankshaftBlockEntity a = crank(helper, A, 40, 10);
		helper.runAtTickTime(150, () -> {
			helper.assertTrue(helper.absolutePos(A)
				.equals(b.primaryPos()), "One engine, led by the first line: " + b.primaryPos());
			SummingDifferentialBlockEntity diff = helper.getBlockEntity(DIFF);
			helper.assertTrue(Math.abs(diff.calculateAddedStressCapacity() - 10) < 0.01f,
				"One engine's capacity: " + diff.calculateAddedStressCapacity());
			helper.assertTrue(Math.abs(a.outsideLoad() - 8) < 0.01f, "It carries all of the press's 8: " + a.outsideLoad());
			helper.assertTrue(Math.abs(a.networkStress() - 8 * 40) < 1, "And no more: " + a.networkStress());
			helper.succeed();
		});
	}

	/** A plain input's network carries what the output takes from it, and is let go with the differential. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aPlainInputPaysForWhatItGives(GameTestHelper helper) {
		differential(helper, DIFF);
		helper.setBlock(A, shaft(Axis.X));
		helper.setBlock(A.west(), motor());
		CrankshaftBlockEntity b = crank(helper, B, 40, 100);
		helper.runAtTickTime(150, () -> {
			KineticBlockEntity plain = helper.getBlockEntity(A);
			double taken = plain.getOrCreateNetwork()
				.calculateStress() + b.networkStress();
			double given = outputStress(helper);
			helper.assertTrue(given > 0 && Math.abs(taken - given) < 1, "In " + taken + ", out " + given);
			helper.setBlock(DIFF, Blocks.AIR.defaultBlockState());
		});
		helper.runAtTickTime(160, () -> {
			KineticBlockEntity plain = helper.getBlockEntity(A);
			float left = plain.getOrCreateNetwork()
				.calculateStress();
			helper.assertTrue(left == 0, "Let go: " + left);
			helper.succeed();
		});
	}

	/** Create saves a network's whole stress, the lent load in it: after a reload that load must not stay behind, to be lent again. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aSavedPlainInputIsNotLoadedTwice(GameTestHelper helper) {
		differential(helper, DIFF);
		helper.setBlock(A, shaft(Axis.X));
		helper.setBlock(A.west(), motor());
		crank(helper, B, 40, 100);
		helper.runAtTickTime(150, () -> {
			KineticBlockEntity plain = helper.getBlockEntity(A);
			CompoundTag tag = plain.saveWithFullMetadata(helper.getLevel()
				.registryAccess());
			float saved = tag.getCompound("Network")
				.getFloat("Stress");
			helper.assertTrue(saved > 0, "The load is in the saved stress: " + saved);
			BlockPos pos = plain.getBlockPos();
			KineticBlockEntity loaded = (KineticBlockEntity) BlockEntity.loadStatic(pos, plain.getBlockState(), tag, helper.getLevel()
				.registryAccess());
			loaded.setLevel(helper.getLevel());
			// A network as it comes back from disk, with this shaft the one member loaded
			KineticNetwork network = new KineticNetwork();
			network.initFromTE(0, saved, 1);
			network.addSilently(loaded, 0, 0);
			float left = network.calculateStress();
			helper.assertTrue(left < 0.01f, "Left behind of " + saved + ": " + left);
			helper.succeed();
		});
	}

	/** One network geared to both sides has its spare once, not once a side. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void oneNetworkAtBothSidesIsNotCountedTwice(GameTestHelper helper) {
		differential(helper, DIFF);
		gearOverTheTop(helper);
		helper.setBlock(A, shaft(Axis.X));
		helper.setBlock(B, shaft(Axis.X));
		helper.setBlock(A.west(2), motor());
		helper.runAtTickTime(150, () -> {
			KineticBlockEntity a = helper.getBlockEntity(A);
			SummingDifferentialBlockEntity diff = helper.getBlockEntity(DIFF);
			var network = a.getOrCreateNetwork();
			float offered = diff.calculateAddedStressCapacity() * Math.abs(a.getTheoreticalSpeed());
			helper.assertTrue(offered > 0 && offered <= network.calculateCapacity(),
				"Offers " + offered + " of " + network.calculateCapacity());
			helper.assertTrue(Math.abs(network.calculateStress() - outputStress(helper)) < 1,
				"Pays " + network.calculateStress() + " for " + outputStress(helper));
			helper.succeed();
		});
	}

	/** With the torque dial off the middle and unmatched speeds, no more power leaves than the engines are asked for. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void anUnevenShareMakesNoPower(GameTestHelper helper) {
		differential(helper, DIFF);
		CrankshaftBlockEntity a = crank(helper, A, 20, 100);
		CrankshaftBlockEntity b = crank(helper, B, 100, 100);
		SummingDifferentialBlockEntity diff = helper.getBlockEntity(DIFF);
		diff.biasDial.setValue(70);
		helper.runAtTickTime(150, () -> {
			helper.assertTrue(Math.abs(Math.abs(diff.getTheoreticalSpeed()) - 44) < 0.01f,
				"70% of 20 and 30% of 100: " + diff.getTheoreticalSpeed());
			double taken = a.networkStress() + b.networkStress();
			double given = outputStress(helper);
			helper.assertTrue(given > 0 && Math.abs(taken - given) < 1, "In " + taken + ", out " + given);
			helper.succeed();
		});
	}

	private static double outputStress(GameTestHelper helper) {
		KineticBlockEntity out = helper.getBlockEntity(DIFF.north());
		return out.getOrCreateNetwork()
			.calculateStress();
	}

	private static BlockState shaft(Axis axis) {
		return AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, axis);
	}

	private static BlockState motor() {
		return AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST);
	}

	/** Cogs beyond each side block, joined by shafts over the differential. */
	private static void gearOverTheTop(GameTestHelper helper) {
		for (BlockPos end : new BlockPos[] {A.west(), B.east()}) {
			helper.setBlock(end, cog());
			helper.setBlock(end.above(), cog());
		}
		for (BlockPos over : new BlockPos[] {A.above(), DIFF.above(), B.above()})
			helper.setBlock(over, shaft(Axis.X));
	}

	private static BlockState cog() {
		return AllBlocks.COGWHEEL.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X);
	}

	/** A differential with its output north, into a press. */
	private static void differential(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		helper.setBlock(at.north(), AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		helper.setBlock(at.north(2), AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
	}

	/** A crank held at a speed and capacity: a lone crank's engine controller would send it to a stop. */
	private static CrankshaftBlockEntity crank(GameTestHelper helper, BlockPos at, float speed, float capacity) {
		helper.setBlock(at, CEBlocks.CRANKSHAFT.getDefaultState()
			.setValue(CrankshaftBlock.AXIS, Axis.X));
		CrankshaftBlockEntity crank = helper.getBlockEntity(at);
		crank.holdForTests(speed, capacity);
		return crank;
	}
}
