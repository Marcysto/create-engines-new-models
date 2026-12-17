package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.dyno.DynoBlockEntity;
import com.createengines.content.plate.MakerPlateBlock;
import com.createengines.content.plate.MakerPlateBlockEntity;
import com.createengines.engine.WearKeeper;
import com.createengines.engine.sim.PlateClass;
import com.createengines.engine.sim.PlateFigures;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Maker's Plate's stale stamp and class on a real engine: worn parts leave the stamp as it is, a changed engine puts it out
 * of date until it is stamped again, and the reference it is judged by is saved, with an old plate loading without one.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlateStampGameTests {

	/** The wear mode is one setting for the whole server, so the test that turns it on runs alone in its own batch. */
	private static final String WEAR = "plate-stamp-wear";
	/** On the north face of the test engine's cylinder. */
	private static final BlockPos PLATE = TestEngine.CYLINDER.north();

	@AfterBatch(batch = WEAR)
	public static void restoreTheMode(ServerLevel level) {
		GameTestConfig.wearMode(false);
		WearKeeper.roller = null;
	}

	private static MakerPlateBlockEntity placePlate(GameTestHelper helper) {
		helper.setBlock(PLATE, CEBlocks.MAKER_PLATE.getDefaultState()
			.setValue(MakerPlateBlock.FACING, Direction.NORTH));
		return helper.getBlockEntity(PLATE);
	}

	private static void stamp(GameTestHelper helper, Player player) {
		BlockPos abs = helper.absolutePos(PLATE);
		helper.getBlockState(PLATE)
			.useWithoutItem(helper.getLevel(), player, new BlockHitResult(abs.getCenter(), Direction.NORTH, abs, false));
	}

	@GameTest(template = "empty", timeoutTicks = 1800, batch = WEAR)
	public static void wornPartsLeaveTheStampAndAChangedEngineMakesItStale(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		// Never a failure: the parts are only to be worn
		WearKeeper.roller = () -> 1;
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		MakerPlateBlockEntity plate = placePlate(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			stamp(helper, player);
			helper.assertTrue(plate.figures()
				.stamped() && !plate.stale(), "the plate takes the run: " + plate.figures());
			helper.assertTrue(PlateClass.tier(plate.rating()) != null, "and has a class: " + plate.rating());
		});
		helper.runAtTickTime(900, () -> {
			helper.assertTrue(plate.reference()
				.stamped(), "the plate knows the engine as new by now");
			CylinderBlockEntity cylinder = helper.getBlockEntity(TestEngine.CYLINDER);
			cylinder.fitPiston(0.9);
		});
		helper.runAtTickTime(1250, () -> {
			DynoBlockEntity.Readout live = DynoBlockEntity.readEngineAt(helper.getLevel(), helper.absolutePos(TestEngine.CYLINDER));
			PlateFigures now = live == null ? null : PlateFigures.of(live.rpm(), live.torque());
			helper.assertTrue(now != null && now.peakPower() < 0.97f * plate.figures()
				.peakPower(), "the worn engine makes less: " + now + " against " + plate.figures());
			helper.assertFalse(plate.stale(), "but wear alone leaves the stamp as it is");
			// A second cylinder on the throw, unfuelled: a different engine
			TestEngine.addSideCylinder(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		});
		helper.runAtTickTime(1650, () -> {
			helper.assertTrue(plate.stale(), "a changed engine puts the stamp out of date");
			stamp(helper, player);
			helper.assertFalse(plate.stale(), "and stamping it again brings it up to date");
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void theReferenceAndStaleAreSavedAndAnOldPlateLoadsWithNeither(GameTestHelper helper) {
		helper.setBlock(PLATE.south(), Blocks.STONE);
		MakerPlateBlockEntity plate = placePlate(helper);
		PlateFigures stamped = new PlateFigures(15, 768, 20000, 1536).at(8);
		plate.stamp(stamped, new PlateFigures(15.6f, 768, 21000, 1536).at(8));
		CompoundTag tag = plate.saveWithoutMetadata(helper.getLevel()
			.registryAccess());
		helper.assertTrue(tag.contains("Reference") && !tag.contains("Stale"), "a fresh stamp saves its reference and is not stale");
		MakerPlateBlockEntity copy = new MakerPlateBlockEntity(plate.getType(), plate.getBlockPos(), plate.getBlockState());
		copy.loadWithComponents(tag, helper.getLevel()
			.registryAccess());
		helper.assertTrue(copy.reference()
			.equals(plate.reference()) && !copy.stale(), "it reads back");
		// A plate stamped before 2.8 kept only its figures
		tag.remove("Reference");
		MakerPlateBlockEntity old = new MakerPlateBlockEntity(plate.getType(), plate.getBlockPos(), plate.getBlockState());
		old.loadWithComponents(tag, helper.getLevel()
			.registryAccess());
		helper.assertTrue(old.figures()
			.equals(stamped) && !old.reference()
				.stamped() && !old.stale(), "an old plate loads its figures, with no reference and not stale");
		helper.assertTrue(PlateClass.tier(old.rating()) != null, "and it has a class without being stamped again");
		helper.succeed();
	}
}
