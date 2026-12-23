package com.createengines.gametest;

import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.multistate.IMultiStateCopycatBlockEntity;
import com.createengines.CreateEngines;

import com.createengines.content.CasingPaint;
import com.createengines.content.CopycatPaint;
import com.createengines.content.EngineCasingBlock;
import com.createengines.registry.CECasingBlocks;

import java.util.List;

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
		CompatChecks.passed("copycats.block-dye");
		helper.assertTrue(!CopycatPaint.apply(new ItemStack(Items.RED_DYE), helper.getLevel(), pos), "the same dye again passes");
		CompatChecks.passed("copycats.block-same-dye");
		helper.assertTrue(CopycatPaint.apply(new ItemStack(Items.WATER_BUCKET), helper.getLevel(), pos)
			&& copycat.getMaterial().getValue(EngineCasingBlock.PAINT) == CasingPaint.NONE, "water washes it");
		CompatChecks.passed("copycats.block-wash");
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
		BlockPos pos = helper.absolutePos(AT);
		helper.assertTrue(CopycatPaint.apply(new ItemStack(Items.BLUE_DYE), helper.getLevel(), pos)
			&& multi.getMaterialItemStorage()
				.getMaterialMap()
				.get(part)
				.getValue(EngineCasingBlock.PAINT) == CasingPaint.BLUE, "blue tints the casing on that part");
		CompatChecks.passed("copycats.slab-dye");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aDyeAndWaterReachEveryCasingInAMultiStateCopycat(GameTestHelper helper) {
		if (!loaded(helper))
			return;
		Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("copycats", "copycat_slab"));
		helper.setBlock(AT, block);
		IMultiStateCopycatBlockEntity multi = (IMultiStateCopycatBlockEntity) helper.getBlockEntity(AT);
		List<String> parts = List.copyOf(multi.getMaterialItemStorage()
			.getAllProperties());
		helper.assertTrue(parts.size() > 1, "the slab copycat keeps several materials, not " + parts.size());
		for (String part : parts)
			multi.setMaterial(part, CECasingBlocks.ENGINE_CASING.getDefaultState());
		BlockPos pos = helper.absolutePos(AT);
		helper.assertTrue(CopycatPaint.apply(new ItemStack(Items.GREEN_DYE), helper.getLevel(), pos), "green tints the slab");
		helper.assertTrue(everyPart(multi, parts, CasingPaint.GREEN), "green is on every part: " + paints(multi, parts));
		CompatChecks.passed("copycats.slab-every-part");
		helper.assertTrue(CopycatPaint.apply(new ItemStack(Items.WATER_BUCKET), helper.getLevel(), pos), "water washes the slab");
		helper.assertTrue(everyPart(multi, parts, CasingPaint.NONE), "every part is washed: " + paints(multi, parts));
		CompatChecks.passed("copycats.slab-wash");
		helper.succeed();
	}

	// The helpers take Object, cast inside and use no lambda over the cast value: a Copycats+ type in a method signature (a lambda's
	// included) makes the class unloadable where the mod is absent (GameTestHooks reads every declared method's signature), which
	// would fail the whole GameTest run, not just this row

	private static boolean everyPart(Object multi, List<String> parts, CasingPaint paint) {
		return paints(multi, parts).stream()
			.allMatch(found -> found == paint);
	}

	private static List<CasingPaint> paints(Object state, List<String> parts) {
		IMultiStateCopycatBlockEntity multi = (IMultiStateCopycatBlockEntity) state;
		List<CasingPaint> found = new java.util.ArrayList<>();
		for (String part : parts)
			found.add(multi.getMaterialItemStorage()
				.getMaterialMap()
				.get(part)
				.getValue(EngineCasingBlock.PAINT));
		return found;
	}
}
