package com.createengines.registry;

import com.createengines.CreateEngines;
import com.createengines.content.NewPartIngredient;
import com.createengines.content.refinery.RefiningRecipe;
import com.createengines.forge.shim.CopyCarriedData;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * Hand-ported: recipe types of our own (the refining column's routes) and the "part must be new" ingredient, which Forge 47
 * takes as a serializer registered beside the recipe serializers rather than as a registry entry.
 */
public final class CERecipes {

	private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, CreateEngines.MOD_ID);
	private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
		DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreateEngines.MOD_ID);

	public static final RegistryObject<RecipeType<RefiningRecipe>> REFINING =
		TYPES.register("refining", () -> RecipeType.simple(CreateEngines.asResource("refining")));
	public static final RegistryObject<RecipeSerializer<RefiningRecipe>> REFINING_SERIALIZER =
		SERIALIZERS.register("refining", RefiningRecipe.Serializer::new);

	private static final DeferredRegister<LootItemFunctionType> LOOT_FUNCTIONS =
		DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, CreateEngines.MOD_ID);

	static {
		LOOT_FUNCTIONS.register("copy_carried_data", () -> CopyCarriedData.TYPE);
	}

	private CERecipes() {
	}

	public static void register(IEventBus modEventBus) {
		TYPES.register(modEventBus);
		SERIALIZERS.register(modEventBus);
		LOOT_FUNCTIONS.register(modEventBus);
		modEventBus.addListener((RegisterEvent event) -> {
			if (event.getRegistryKey()
				.equals(Registries.RECIPE_SERIALIZER))
				CraftingHelper.register(CreateEngines.asResource("new_part"), NewPartIngredient.Serializer.INSTANCE);
		});
	}
}
