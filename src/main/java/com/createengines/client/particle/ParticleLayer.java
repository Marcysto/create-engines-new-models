package com.createengines.client.particle;

import com.createengines.content.effects.ParticleLayerOrder;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;

/** The render type of each of the mod's particle layers ({@link ParticleLayerOrder}). */
final class ParticleLayer implements ParticleRenderType {

	/** Made before any is given its layer, so they can be dealt out in the order the engine will draw them. */
	private static final ParticleLayer[] DRAWN = ParticleLayerOrder.inDrawOrder(
		new ParticleLayer[] {new ParticleLayer(), new ParticleLayer(), new ParticleLayer()});

	static final ParticleLayer GAS = of(ParticleLayerOrder.GAS);
	static final ParticleLayer FLAME = of(ParticleLayerOrder.FLAME);
	static final ParticleLayer GLOW = of(ParticleLayerOrder.GLOW);

	private ParticleLayerOrder layer;

	private ParticleLayer() {
	}

	private static ParticleLayer of(ParticleLayerOrder layer) {
		ParticleLayer type = DRAWN[layer.ordinal()];
		type.layer = layer;
		return type;
	}

	@Override
	public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
		RenderSystem.depthMask(layer.writesDepth());
		RenderSystem.setShader(GameRenderer::getParticleShader);
		RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
		RenderSystem.enableBlend();
		if (layer.additive())
			RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		else
			RenderSystem.defaultBlendFunc();
		return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
	}

	@Override
	public String toString() {
		return "create_engines:" + layer.name().toLowerCase(java.util.Locale.ROOT);
	}
}
