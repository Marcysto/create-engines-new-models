package com.createengines.client.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.createengines.client.GoggleOverlayLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.goggles.GoggleOverlayRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Keeps Create's goggle readout on the screen (ported by hand from the main build's mixin of the same name). Create clamps
 * the readout's top with the second {@code Math.min} of {@code renderOverlay} (the first clamps x); that call is swapped for
 * one with a higher bottom margin that clears the hunger bar and air bubbles. A readout taller than the screen even so is
 * drawn smaller: the pose is scaled after Create pushes it, and the screen size Create lays the readout out against is
 * divided by the same scale, so its own placement maths puts the shrunk readout where the full-size one would have gone.
 *
 * <p>Two differences from the main build, both from Create 6.0.8 on Forge 1.20.1:
 * <ul>
 * <li>Its {@code renderOverlay(ForgeGui, GuiGraphics, float, int width, int height)} is handed the screen size instead of
 * asking {@code GuiGraphics.guiWidth()} and {@code guiHeight()}, so the two size arguments are divided in place, once each,
 * at Create's {@code AllConfigs.client()} call: after the {@code pushPose} that sets the scale and before the first read of
 * either. A {@code LOAD} injector will not do: it stores what it returns, so every read would divide again.</li>
 * <li>Create's jar is in SRG names outside the dev world, so the {@code pushPose} target is remapped ({@code remap = true}
 * on its {@code @At}) while Create's own method and Java's {@code Math.min} are not.</li>
 * </ul>
 * {@code require = 0} lets each quietly not apply if a later Create changes the method.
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
		target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, remap = true), require = 0, remap = false)
	private static void createEngines$shrinkTall(PoseStack pose) {
		pose.pushPose();
		GoggleOverlayLayout.scale = GoggleOverlayLayout.fitScale(Minecraft.getInstance()
			.getWindow()
			.getGuiScaledHeight(), GoggleOverlayLayout.lines.size());
		if (GoggleOverlayLayout.scale < 1f)
			pose.scale(GoggleOverlayLayout.scale, GoggleOverlayLayout.scale, 1f);
	}

	@ModifyVariable(method = "renderOverlay", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/infrastructure/config/AllConfigs;client()Lcom/simibubi/create/infrastructure/config/CClient;",
		ordinal = 0), argsOnly = true, ordinal = 0, require = 0, remap = false)
	private static int createEngines$widthInScale(int width) {
		return Math.round(width / GoggleOverlayLayout.scale);
	}

	@ModifyVariable(method = "renderOverlay", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/infrastructure/config/AllConfigs;client()Lcom/simibubi/create/infrastructure/config/CClient;",
		ordinal = 0), argsOnly = true, ordinal = 1, require = 0, remap = false)
	private static int createEngines$heightInScale(int height) {
		return Math.round(height / GoggleOverlayLayout.scale);
	}
}
