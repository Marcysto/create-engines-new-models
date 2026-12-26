package com.createengines.client.designer;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.createengines.client.render.SparePose;
import com.createengines.content.pack.designer.DesignerPlacing;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The held block shown through where it would stand, turned as it would be, before it is put there. */
final class DesignerGhost {

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final float STRENGTH = 0.55f;

	private final int light;
	/** The block entity of the last ghost, kept while it stays where it is; its renderer draws the moving parts. */
	private @Nullable BlockEntity entity;
	private @Nullable DesignerPlacing made;
	private @Nullable SchematicLevel madeIn;
	/** A block whose renderer failed, drawn by its outline alone from then on. */
	private @Nullable BlockState broken;

	DesignerGhost(int light) {
		this.light = light;
	}

	/** Everything drawn before this must have been sent to the screen: the ghost is drawn see-through and at once. */
	void render(PoseStack ms, MultiBufferSource.BufferSource buffer, SchematicLevel build, DesignerPlacing placing) {
		BlockState state = placing.state();
		if (state == null || state == broken)
			return;
		BlockPos cell = placing.cell();
		ms.pushPose();
		ms.translate(cell.getX(), cell.getY(), cell.getZ());
		// A hair small, so it does not fight with the faces it is put against
		ms.translate(0.5, 0.5, 0.5);
		ms.scale(0.995f, 0.995f, 0.995f);
		ms.translate(-0.5, -0.5, -0.5);
		RenderSystem.setShaderColor(1, 1, 1, STRENGTH);
		MultiBufferSource through = type -> buffer.getBuffer(seeThrough(type));
		try {
			if (state.getRenderShape() == RenderShape.MODEL)
				Minecraft.getInstance()
					.getBlockRenderer()
					.renderSingleBlock(state, ms, through, light, OverlayTexture.NO_OVERLAY);
			BlockEntity moving = entityFor(build, placing, state);
			BlockEntityRenderer<BlockEntity> renderer = moving == null ? null : Minecraft.getInstance()
				.getBlockEntityRenderDispatcher()
				.getRenderer(moving);
			if (renderer != null)
				renderer.render(moving, AnimationTickHolder.getPartialTicks(), SparePose.of(ms), through, light, OverlayTexture.NO_OVERLAY);
		} catch (RuntimeException e) {
			LOGGER.warn("The benchtop designer shows {} by its outline alone: it could not be drawn", state, e);
			broken = state;
		} finally {
			buffer.endBatch();
			RenderSystem.setShaderColor(1, 1, 1, 1);
			ms.popPose();
		}
	}

	private @Nullable BlockEntity entityFor(SchematicLevel build, DesignerPlacing placing, BlockState state) {
		if (!placing.equals(made) || build != madeIn) {
			made = placing;
			madeIn = build;
			entity = state.getBlock() instanceof EntityBlock block ? block.newBlockEntity(placing.target(), state) : null;
			if (entity != null)
				entity.setLevel(build);
		}
		return entity;
	}

	/** The kind of drawing that lets the build behind show, for one off the block sheet that does not; any other as it is. */
	private static RenderType seeThrough(RenderType type) {
		if (type == Sheets.solidBlockSheet() || type == Sheets.cutoutBlockSheet())
			return Sheets.translucentCullBlockSheet();
		return type.format() == DefaultVertexFormat.BLOCK ? RenderType.translucent() : type;
	}
}
