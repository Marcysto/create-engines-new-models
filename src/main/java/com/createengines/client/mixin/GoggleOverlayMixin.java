package com.createengines.client.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.createengines.client.GoggleOverlayLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.goggles.GoggleOverlayRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Keeps Create's goggle readout on the screen. Create clamps the readout's top with the second {@code Math.min} of
 * {@code renderOverlay} (the first clamps x); that call is swapped for one with a higher bottom margin that clears the hunger
 * bar and air bubbles. A readout taller than the screen even so (an engine with every line showing) is drawn smaller: the
 * pose is scaled after Create pushes it, and the screen size Create lays the readout out against is divided by the same
 * scale, so its own placement maths puts the shrunk readout where the full-size one would have gone. {@code require = 0} lets
 * each quietly not apply if a later Create changes the method.
 */
@Mixin(value = GoggleOverlayRenderer.class, remap = false)
public abstract class GoggleOverlayMixin {

	@Redirect(method = "renderOverlay", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I", ordinal = 1),
		require = 0, remap = false)
	private static int createEngines$clearStatusBars(int y, int createLimit) {
		return GoggleOverlayLayout.clampTop(y, createLimit);
	}

	@Redirect(method = "renderOverlay", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/api/equipment/goggles/IHaveGoggleInformation;addToGoggleTooltip(Ljava/util/List;Z)Z"),
		require = 0, remap = false)
	private static boolean createEngines$noteLines(IHaveGoggleInformation info, List<Component> tooltip, boolean sneaking) {
		GoggleOverlayLayout.lines = tooltip;
		return info.addToGoggleTooltip(tooltip, sneaking);
	}

	@Redirect(method = "renderOverlay", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0), require = 0, remap = false)
	private static void createEngines$shrinkTall(PoseStack pose) {
		pose.pushPose();
		GoggleOverlayLayout.scale = GoggleOverlayLayout.fitScale(Minecraft.getInstance()
			.getWindow()
			.getGuiScaledHeight(), GoggleOverlayLayout.lines.size());
		if (GoggleOverlayLayout.scale < 1f)
			pose.scale(GoggleOverlayLayout.scale, GoggleOverlayLayout.scale, 1f);
	}

	@Redirect(method = "renderOverlay", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphics;guiWidth()I", ordinal = 0), require = 0, remap = false)
	private static int createEngines$widthInScale(GuiGraphics graphics) {
		return Math.round(graphics.guiWidth() / GoggleOverlayLayout.scale);
	}

	@Redirect(method = "renderOverlay", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphics;guiHeight()I", ordinal = 0), require = 0, remap = false)
	private static int createEngines$heightInScale(GuiGraphics graphics) {
		return Math.round(graphics.guiHeight() / GoggleOverlayLayout.scale);
	}
}
