package com.createengines.client;

import com.createengines.config.CEClientConfig;
import com.createengines.content.Encasing;
import com.createengines.content.airflow.ExhaustManifoldBlock;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.ManifoldBlockEntity;
import com.createengines.registry.CEPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The faint glow of a hot exhaust pipe, thin or Hi-flow, fading in after the pipe turns hot and out after it cools
 * ({@link com.createengines.content.airflow.GlowFade}). Drawn here
 * rather than in the chunk's block model, which can only put it on or take it off at once.
 */
public class ExhaustGlowRenderer<T extends ManifoldBlockEntity> extends SafeBlockEntityRenderer<T> {

	/** The least light the ember is drawn in, block and sky. */
	private static final int EMBER_LIGHT = 6;
	/** The six sides once: {@code Direction.values()} makes a new array on every call, and this draws every hot pipe every frame. */
	private static final Direction[] SIDES = Direction.values();

	public ExhaustGlowRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		BlockState state = be.getBlockState();
		if (!(state.getBlock() instanceof ExhaustManifoldBlock pipe) || state.getValue(Encasing.ENCASED)
			|| !CEClientConfig.exhaustGlow())
			return;
		// Not only while hot: after it cools the glow is still drawn here as it eases out
		int alpha = Math.round(255 * be.glowOpacity(partialTicks));
		if (alpha <= 0)
			return;
		PartialModel[] models = pipe.wide() ? CEPartialModels.HI_FLOW_EXHAUST_GLOW : CEPartialModels.EXHAUST_GLOW;
		int lit = LightTexture.pack(Math.max(LightTexture.block(light), EMBER_LIGHT), Math.max(LightTexture.sky(light), EMBER_LIGHT));
		// See-through only while it is coming up, so a settled glow needs no sorting
		VertexConsumer vertices = buffer.getBuffer(alpha < 255 ? RenderType.translucent() : RenderType.solid());
		for (Direction direction : SIDES)
			if (state.getValue(ManifoldBlock.CONNECTIONS.get(direction)))
				CachedBuffers.partial(models[direction.ordinal()], state)
					.light(lit)
					.color(255, 255, 255, alpha)
					.renderInto(ms, vertices);
	}

	/** As far off as a block model shows, near enough: past the 64 blocks a block entity is drawn to by default. */
	@Override
	public int getViewDistance() {
		return 192;
	}
}
