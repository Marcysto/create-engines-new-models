package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.CasingPaint;
import com.createengines.content.CopycatPaint;
import com.createengines.content.EngineCasingBlock;
import com.createengines.registry.CECasingBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A dye or water used on a copycat that copies an Engine Casing paints or washes the copied casing. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CopycatPaintGameTests {

	private static final BlockPos AT = new BlockPos(2, 1, 2);

	@GameTest(template = "empty")
	public static void aDyeTintsACopiedCasingAndWaterWashesIt(GameTestHelper helper) {
		helper.setBlock(AT, AllBlocks.COPYCAT_PANEL.get());
		CopycatBlockEntity copycat = helper.getBlockEntity(AT);
		copycat.setMaterial(CECasingBlocks.ENGINE_CASING.getDefaultState());
		BlockPos pos = helper.absolutePos(AT);
		ItemStack red = new ItemStack(Items.RED_DYE, 2);
		helper.assertTrue(CopycatPaint.apply(red, helper.getLevel(), pos)
			&& copycat.getMaterial().getValue(EngineCasingBlock.PAINT) == CasingPaint.RED && red.getCount() == 2,
			"red tints the copied casing and the dye is kept");
		helper.assertTrue(!CopycatPaint.apply(red, helper.getLevel(), pos), "the same dye again passes");
		helper.assertTrue(CopycatPaint.apply(new ItemStack(Items.WATER_BUCKET), helper.getLevel(), pos)
			&& copycat.getMaterial().getValue(EngineCasingBlock.PAINT) == CasingPaint.NONE, "water washes it");
		helper.assertTrue(!CopycatPaint.apply(new ItemStack(Items.STICK), helper.getLevel(), pos), "another item passes");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aDyeLeavesACopycatOfAnotherBlockAlone(GameTestHelper helper) {
		helper.setBlock(AT, AllBlocks.COPYCAT_PANEL.get());
		CopycatBlockEntity copycat = helper.getBlockEntity(AT);
		copycat.setMaterial(Blocks.STONE.defaultBlockState());
		helper.assertTrue(!CopycatPaint.apply(new ItemStack(Items.RED_DYE), helper.getLevel(), helper.absolutePos(AT))
			&& copycat.getMaterial().is(Blocks.STONE), "stone copy is untouched");
		helper.succeed();
	}
}
