package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.CasingPaint;
import com.createengines.content.WallSheetJoins;
import com.createengines.content.plate.MakerPlateBlock;
import com.createengines.content.plate.MakerPlateBlockEntity;
import com.createengines.engine.blueprint.FrameSheet;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Maker's Plates side by side on the same face join into one bigger plate, as framed blueprints do: a full rectangle joins,
 * a ragged group does not, the first part with a name or stamp shows across all of it, a stamp goes on that part, a finish
 * on every part. (Goggles read {@link MakerPlateBlockEntity#sheetSource}, asserted here; their lines need the client.)
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlateJoinGameTests {

	/** Plates facing north on a stone wall behind them, at x 1 to 3 and y 1 to 2. */
	private static BlockPos plate(GameTestHelper helper, int x, int y) {
		BlockPos at = new BlockPos(x, y, 2);
		helper.setBlock(at.south(), Blocks.STONE);
		helper.setBlock(at, CEBlocks.MAKER_PLATE.getDefaultState()
			.setValue(MakerPlateBlock.FACING, Direction.NORTH));
		return at;
	}

	private static int mask(GameTestHelper helper, BlockPos at) {
		return WallSheetJoins.mask(helper.getBlockState(at));
	}

	private static MakerPlateBlockEntity be(GameTestHelper helper, BlockPos at) {
		return helper.getBlockEntity(at);
	}

	@GameTest(template = "empty")
	public static void twoPlatesSideBySideJoinAndTheNamedOneShowsAcrossBoth(GameTestHelper helper) {
		BlockPos a = plate(helper, 2, 1);
		BlockPos b = plate(helper, 3, 1);
		be(helper, b).setNameAndBuilder("Big Twin", "Tester");
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(mask(helper, a) != 0 && mask(helper, b) != 0, "both parts are joined: " + mask(helper, a) + ", "
				+ mask(helper, b));
			helper.assertTrue(Integer.bitCount(mask(helper, a)) == 1 && Integer.bitCount(mask(helper, b)) == 1,
				"each is joined on one side only");
			FrameSheet.Sheet sheet = be(helper, a).refreshSheet();
			helper.assertTrue(sheet.width() * sheet.height() == 2, "one plate two parts big: " + sheet);
			helper.assertTrue(be(helper, a).sheetSource() == be(helper, b) && be(helper, b).sheetSource() == be(helper, b),
				"the named part shows on both");
			helper.assertTrue(be(helper, a).stampTarget() == be(helper, b), "a stamp made on the other part goes on the named one");
			helper.assertTrue(be(helper, a).sheetPlates()
				.size() == 2, "the sheet has both parts");
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void anLShapeStaysApartAndBreakingAPartSplitsAJoinedPlate(GameTestHelper helper) {
		BlockPos a = plate(helper, 2, 1);
		BlockPos b = plate(helper, 3, 1);
		BlockPos c = plate(helper, 3, 2);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(mask(helper, a) == 0 && mask(helper, b) == 0 && mask(helper, c) == 0, "an L is three plates on their own");
			helper.setBlock(c, Blocks.AIR);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(mask(helper, a) != 0 && mask(helper, b) != 0, "taking the corner away leaves a row of two, joined");
				helper.destroyBlock(b);
				helper.runAfterDelay(3, () -> {
					helper.assertTrue(mask(helper, a) == 0, "the part left behind is on its own again");
					helper.succeed();
				});
			});
		});
	}

	@GameTest(template = "empty")
	public static void aDyeOnAnyPartFinishesTheWholePlate(GameTestHelper helper) {
		BlockPos a = plate(helper, 2, 1);
		BlockPos b = plate(helper, 3, 1);
		helper.runAfterDelay(3, () -> {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			ItemStack dye = new ItemStack(Items.LIME_DYE);
			BlockPos abs = helper.absolutePos(a);
			BlockState state = helper.getLevel()
				.getBlockState(abs);
			// On the flat face: the plate faces north, so its back is the block's south side and its face 1.2 pixels in
			state.useItemOn(dye, helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(new Vec3(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 1 - 1.2 / 16), Direction.NORTH, abs,
					false));
			helper.assertTrue(be(helper, a).facePaint() == CasingPaint.LIME && be(helper, b).facePaint() == CasingPaint.LIME,
				"both parts lime: " + be(helper, a).facePaint() + ", " + be(helper, b).facePaint());
			helper.assertTrue(dye.isEmpty(), "one dye for the whole plate");
			helper.succeed();
		});
	}

	/** A plate on its own keeps the outline it has always had, on every face. */
	@GameTest(template = "empty")
	public static void aLonePlateKeepsItsOutlineOnEveryFace(GameTestHelper helper) {
		AABB[] before = { new AABB(2, 14.5, 3.5, 14, 16, 12.5), new AABB(2, 0, 3.5, 14, 1.5, 12.5), new AABB(2, 3.5, 14.5, 14, 12.5, 16),
			new AABB(2, 3.5, 0, 14, 12.5, 1.5), new AABB(14.5, 3.5, 2, 16, 12.5, 14), new AABB(0, 3.5, 2, 1.5, 12.5, 14) };
		for (Direction facing : Direction.values()) {
			BlockState state = CEBlocks.MAKER_PLATE.getDefaultState()
				.setValue(MakerPlateBlock.FACING, facing);
			AABB shape = state.getShape(helper.getLevel(), BlockPos.ZERO)
				.bounds();
			AABB want = scaled(before[facing.ordinal()]);
			helper.assertTrue(close(shape, want), facing + ": " + shape + " not " + want);
		}
		helper.succeed();
	}

	private static AABB scaled(AABB pixels) {
		return new AABB(pixels.minX / 16, pixels.minY / 16, pixels.minZ / 16, pixels.maxX / 16, pixels.maxY / 16, pixels.maxZ / 16);
	}

	private static boolean close(AABB a, AABB b) {
		double e = 1e-4;
		return Math.abs(a.minX - b.minX) < e && Math.abs(a.minY - b.minY) < e && Math.abs(a.minZ - b.minZ) < e
			&& Math.abs(a.maxX - b.maxX) < e && Math.abs(a.maxY - b.maxY) < e && Math.abs(a.maxZ - b.maxZ) < e;
	}

	/** A plate put up against a dyed one takes its enamel, so extending a dyed plate keeps one colour. */
	@GameTest(template = "empty")
	public static void aPlateAddedToADyedOneTakesItsEnamel(GameTestHelper helper) {
		BlockPos a = plate(helper, 2, 1);
		be(helper, a).finish(CasingPaint.CYAN, CasingPaint.BLACK, true);
		BlockPos b = plate(helper, 3, 1);
		helper.runAfterDelay(5, () -> {
			MakerPlateBlockEntity added = be(helper, b);
			helper.assertTrue(added.facePaint() == CasingPaint.CYAN && added.rimPaint() == CasingPaint.BLACK && added.glows(),
				"the new part has the enamel: " + added.facePaint() + ", " + added.rimPaint());
			helper.succeed();
		});
	}

	/** A dye clicked on the rim of a standing player goes on the face: the rim takes a dye only when sneaking (E23). */
	@GameTest(template = "empty")
	public static void aDyeClickedOnTheRimStillColoursTheFace(GameTestHelper helper) {
		BlockPos a = plate(helper, 2, 1);
		helper.runAfterDelay(3, () -> {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			BlockPos abs = helper.absolutePos(a);
			BlockState state = helper.getLevel()
				.getBlockState(abs);
			state.useItemOn(new ItemStack(Items.RED_DYE), helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(new Vec3(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 1 - 1.4 / 16), Direction.NORTH, abs,
					false));
			helper.assertTrue(be(helper, a).facePaint() == CasingPaint.RED && be(helper, a).rimPaint() == CasingPaint.NONE,
				"face red, rim bare: " + be(helper, a).facePaint() + ", " + be(helper, a).rimPaint());
			helper.succeed();
		});
	}
}
