package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.CasingPaint;
import com.createengines.content.plate.MakerPlateBlock;
import com.createengines.content.plate.MakerPlateBlockEntity;
import com.createengines.content.plate.PlateFinish;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Maker's Plate's enamel: dye on the face and, sneaking, the rim; water washes it; ink sacs light and put out the text. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlateFinishGameTests {

	private static final BlockPos AT = new BlockPos(2, 1, 2);

	private static MakerPlateBlockEntity plate(GameTestHelper helper) {
		helper.setBlock(AT.south(), Blocks.STONE);
		helper.setBlock(AT, CEBlocks.MAKER_PLATE.getDefaultState()
			.setValue(MakerPlateBlock.FACING, Direction.NORTH));
		return helper.getBlockEntity(AT);
	}

	private static ItemInteractionResult use(GameTestHelper helper, MakerPlateBlockEntity plate, Player player, ItemStack stack) {
		return PlateFinish.apply(stack, plate, helper.getLevel(), helper.absolutePos(AT), player);
	}

	@GameTest(template = "empty")
	public static void aDyeColoursTheFaceAndSneakingTheRimAndWaterWashesBoth(GameTestHelper helper) {
		MakerPlateBlockEntity plate = plate(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack red = new ItemStack(Items.RED_DYE, 2);
		helper.assertTrue(use(helper, plate, player, red).consumesAction() && plate.facePaint() == CasingPaint.RED
			&& plate.rimPaint() == CasingPaint.NONE && red.getCount() == 2, "red on the face, dye kept: " + plate.facePaint());
		helper.assertTrue(!use(helper, plate, player, red).consumesAction() && red.getCount() == 2,
			"the same paint again passes and keeps the dye");
		player.setShiftKeyDown(true);
		ItemStack blue = new ItemStack(Items.BLUE_DYE);
		use(helper, plate, player, blue);
		helper.assertTrue(plate.rimPaint() == CasingPaint.BLUE && plate.facePaint() == CasingPaint.RED,
			"sneaking dyes the rim alone: " + plate.rimPaint() + ", face " + plate.facePaint());
		player.setShiftKeyDown(false);
		ItemStack water = new ItemStack(Items.WATER_BUCKET);
		use(helper, plate, player, water);
		helper.assertTrue(plate.facePaint() == CasingPaint.NONE && plate.rimPaint() == CasingPaint.NONE && water.is(Items.WATER_BUCKET),
			"water washes both back to brass and is kept");
		helper.assertTrue(!use(helper, plate, player, water).consumesAction(), "water on bare brass passes");
		helper.assertTrue(!use(helper, plate, player, new ItemStack(Items.STICK)).consumesAction(), "anything else passes");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aGlowInkSacLightsTheTextAndAnInkSacPutsItOut(GameTestHelper helper) {
		MakerPlateBlockEntity plate = plate(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack glow = new ItemStack(Items.GLOW_INK_SAC);
		use(helper, plate, player, glow);
		helper.assertTrue(plate.glows() && glow.isEmpty(), "a glow ink sac lights the text and is used up");
		ItemStack ink = new ItemStack(Items.INK_SAC, 2);
		use(helper, plate, player, ink);
		helper.assertTrue(!plate.glows() && ink.getCount() == 1, "an ink sac puts it out");
		helper.assertTrue(!use(helper, plate, player, ink).consumesAction() && ink.getCount() == 1, "and passes on dark text");
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		ItemStack kept = new ItemStack(Items.GREEN_DYE);
		use(helper, plate, creative, kept);
		helper.assertTrue(plate.facePaint() == CasingPaint.GREEN && kept.getCount() == 1, "creative keeps its dye");
		ItemStack pink = new ItemStack(Items.PINK_DYE);
		use(helper, plate, player, pink);
		helper.assertTrue(plate.facePaint() == CasingPaint.PINK && pink.getCount() == 1, "survival keeps its dye too");
		helper.succeed();
	}

	/** A player sneaking with an item never reaches a block's own use: the plate lets a sneaking dye through, so the rim can be dyed. */
	@GameTest(template = "empty")
	public static void aSneakingDyeReachesThePlate(GameTestHelper helper) {
		plate(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_DYE));
		BlockPos pos = helper.absolutePos(AT);
		var event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
			new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
		helper.assertTrue(event.getUseBlock() == TriState.TRUE, "a sneaking dye is let through to the plate");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
			new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
		helper.assertTrue(event.getUseBlock() != TriState.TRUE, "anything else sneaking is left alone");
		helper.succeed();
	}

	/** Where a standing player's dye lands makes no difference: the face and the rim and edge all dye the face, the rim only for a sneak. */
	@GameTest(template = "empty")
	public static void aDyeOnTheFaceNeverDyesTheRim(GameTestHelper helper) {
		MakerPlateBlockEntity plate = plate(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos pos = helper.absolutePos(AT);
		Direction facing = helper.getBlockState(AT).getValue(com.createengines.content.plate.MakerPlateBlock.FACING);
		// Each side of the block in turn, and the very edge of the facing side: none of them is a rim click any more
		for (Direction side : Direction.values()) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(side == facing ? Items.RED_DYE : Items.BLUE_DYE));
			helper.getLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
				InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.49), side, pos, false));
			helper.assertTrue(plate.rimPaint() == CasingPaint.NONE, "a standing dye on side " + side + " left the rim bare: " + plate.rimPaint());
		}
		helper.assertTrue(plate.facePaint() != CasingPaint.NONE, "and the face took the paint: " + plate.facePaint());
		helper.succeed();
	}

	/** A finish is saved and read back; a bare plate saves exactly what it did before plates could be dyed, and loads bare. */
	@GameTest(template = "empty")
	public static void aFinishIsSavedAndAnOldPlateLoadsBare(GameTestHelper helper) {
		MakerPlateBlockEntity plate = plate(helper);
		var access = helper.getLevel()
			.registryAccess();
		CompoundTag bare = plate.saveWithoutMetadata(access);
		helper.assertTrue(!bare.contains("Face") && !bare.contains("Rim") && !bare.contains("Glow"),
			"a bare plate writes nothing new: " + bare.getAllKeys());
		plate.finish(CasingPaint.CYAN, CasingPaint.BLACK, true);
		CompoundTag finished = plate.saveWithoutMetadata(access);
		plate.finish(CasingPaint.NONE, CasingPaint.NONE, false);
		plate.loadWithComponents(finished, access);
		helper.assertTrue(plate.facePaint() == CasingPaint.CYAN && plate.rimPaint() == CasingPaint.BLACK && plate.glows(),
			"read back as saved");
		plate.loadWithComponents(bare, access);
		helper.assertTrue(plate.facePaint() == CasingPaint.NONE && plate.rimPaint() == CasingPaint.NONE && !plate.glows(),
			"a plate saved before dyes is bare brass");
		helper.succeed();
	}

	/** Near-black on bare brass, well apart from it; on paint the text is whichever of dark or pale reads better. */
	@GameTest(template = "empty")
	public static void theTextContrastsWithThePaint(GameTestHelper helper) {
		double bare = brightness(PlateFinish.BRASS) - brightness(PlateFinish.textColour(CasingPaint.NONE));
		helper.assertTrue(bare > 150, "the text on bare brass stands well apart from it: " + bare);
		int onWhite = PlateFinish.textColour(CasingPaint.WHITE);
		int onBlack = PlateFinish.textColour(CasingPaint.BLACK);
		helper.assertTrue(brightness(onWhite) < 100 && brightness(onBlack) > 150,
			"dark on white, pale on black: " + Integer.toHexString(onWhite) + ", " + Integer.toHexString(onBlack));
		for (CasingPaint paint : CasingPaint.values()) {
			if (paint == CasingPaint.NONE)
				continue;
			double ratio = PlateFinish.contrast(PlateFinish.textColour(paint), PlateFinish.shown(paint.tint()));
			helper.assertTrue(ratio >= 4.5, paint + " leaves the text too close to it: contrast " + ratio);
		}
		helper.succeed();
	}

	private static double brightness(int rgb) {
		return 0.2126 * (rgb >> 16 & 0xFF) + 0.7152 * (rgb >> 8 & 0xFF) + 0.0722 * (rgb & 0xFF);
	}
}
