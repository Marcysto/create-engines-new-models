package com.createengines.gametest;

import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.multistate.IMultiStateCopycatBlockEntity;
import com.createengines.CreateEngines;

import com.createengines.content.CasingPaint;
import com.createengines.content.CopycatPaint;
import com.createengines.content.EngineCasingBlock;
import com.createengines.registry.CECasingBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A dye on a Create: Copycats+ copycat that copies an Engine Casing, for a single-material copycat and a multi-state one.
 * Without Copycats+ loaded the test only logs; {@code runGameTestServerCopycats} sets {@code create_engines.requireCopycats}
 * and loads the jar, and then a missing mod is a failure.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CopycatsPlusGameTests {

	private static final boolean REQUIRED = Boolean.getBoolean("create_engines.requireCopycats");
	private static final BlockPos AT = new BlockPos(2, 1, 2);

	private static boolean loaded(GameTestHelper helper) {
		if (ModList.get()
			.isLoaded("copycats"))
			return true;
		helper.assertTrue(!REQUIRED, "The run requires Copycats+ but it is not loaded");
		helper.succeed();
		return false;
	}

	@GameTest(template = "empty")
	public static void aDyeTintsACasingInACopycatsPlusCopycat(GameTestHelper helper) {
		if (!loaded(helper))
			return;
		Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("copycats", "copycat_block"));
		helper.setBlock(AT, block);
		ICopycatBlockEntity copycat = (ICopycatBlockEntity) helper.getBlockEntity(AT);
		copycat.setMaterial(CECasingBlocks.ENGINE_CASING.getDefaultState());
		BlockPos pos = helper.absolutePos(AT);
		helper.assertTrue(CopycatPaint.apply(new ItemStack(Items.RED_DYE), helper.getLevel(), pos)
			&& copycat.getMaterial().getValue(EngineCasingBlock.PAINT) == CasingPaint.RED, "red tints the copied casing");
		helper.assertTrue(!CopycatPaint.apply(new ItemStack(Items.RED_DYE), helper.getLevel(), pos), "the same dye again passes");
		helper.assertTrue(CopycatPaint.apply(new ItemStack(Items.WATER_BUCKET), helper.getLevel(), pos)
			&& copycat.getMaterial().getValue(EngineCasingBlock.PAINT) == CasingPaint.NONE, "water washes it");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aDyeTintsEveryCasingInAMultiStateCopycat(GameTestHelper helper) {
		if (!loaded(helper))
			return;
		Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("copycats", "copycat_slab"));
		helper.setBlock(AT, block);
		BlockEntity be = helper.getBlockEntity(AT);
		helper.assertTrue(be instanceof IMultiStateCopycatBlockEntity, "the slab copycat is multi-state");
		IMultiStateCopycatBlockEntity multi = (IMultiStateCopycatBlockEntity) be;
		String part = multi.getMaterialItemStorage()
			.getAllProperties()
			.iterator()
			.next();
		multi.setMaterial(part, CECasingBlocks.ENGINE_CASING.getDefaultState());
		helper.assertTrue(CopycatPaint.apply(new ItemStack(Items.BLUE_DYE), helper.getLevel(), helper.absolutePos(AT))
			&& multi.getMaterialItemStorage()
				.getMaterialMap()
				.get(part)
				.getValue(EngineCasingBlock.PAINT) == CasingPaint.BLUE, "blue tints the casing on that part");
		helper.succeed();
	}
}
