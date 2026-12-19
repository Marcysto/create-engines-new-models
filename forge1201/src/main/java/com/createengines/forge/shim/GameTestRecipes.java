package com.createengines.forge.shim;

import javax.annotation.Nullable;

import net.minecraft.world.item.crafting.Recipe;

/**
 * 1.21's recipe lookups, as the GameTests make them: 1.21 hands a recipe out with its name in a {@link RecipeHolder}, and
 * 1.20.1 keeps the name on the recipe, so the holder is made from it. A missing recipe stays missing (null).
 */
public final class GameTestRecipes {

	private GameTestRecipes() {
	}

	public static <T extends Recipe<?>> @Nullable RecipeHolder<T> holder(@Nullable T recipe) {
		return recipe == null ? null : new RecipeHolder<>(recipe.getId(), recipe);
	}
}
