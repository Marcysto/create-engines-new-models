package com.createengines.forge.shim;

import net.minecraft.resources.ResourceLocation;

/** A recipe with its name, which 1.21 hands out together and 1.20.1 keeps on the recipe. */
public record RecipeHolder<T>(ResourceLocation id, T value) {
}
