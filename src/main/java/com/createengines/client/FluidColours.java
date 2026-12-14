package com.createengines.client;

import com.createengines.content.refinery.TextureColour;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** The colour a fluid looks in the world: its still texture averaged, times its tint. */
public final class FluidColours {

	private FluidColours() {
	}

	/** ARGB. A tint alone would not do: many fluids paint their colour into the texture and leave the tint white. */
	public static int of(Fluid fluid) {
		FluidStack stack = new FluidStack(fluid, 1);
		IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(fluid);
		int tint = look.getTintColor(stack);
		if (look.getStillTexture(stack) == null)
			return 0xFF000000 | tint;
		TextureAtlasSprite sprite = Minecraft.getInstance()
			.getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
			.apply(look.getStillTexture(stack));
		int width = sprite.contents()
			.width();
		int height = sprite.contents()
			.height();
		int[] pixels = new int[width * height];
		for (int y = 0; y < height; y++)
			for (int x = 0; x < width; x++)
				pixels[y * width + x] = sprite.getPixelRGBA(0, x, y);
		return TextureColour.average(pixels, tint);
	}
}
