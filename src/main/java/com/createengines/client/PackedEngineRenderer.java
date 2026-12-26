package com.createengines.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import com.createengines.client.render.SparePose;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackView;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.schematics.client.SchematicRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A packed engine as it looks (benchtop designer, docs/ROADMAP-3.0.md): the design itself at its size, over the whole casing.
 * Blocks that stand still are one mesh, built once, as Create's schematic preview builds it; the moving parts are drawn by
 * their own renderers, the ones Ponder uses, with the drive line turning as the engine inside does. A pack holding no design is
 * drawn as its casing.
 */
public class PackedEngineRenderer extends SafeBlockEntityRenderer<PackedEngineBlockEntity> {

	private static final Logger LOGGER = LogUtils.getLogger();

	/** Past this many blocks from the camera only the still mesh is drawn. */
	private static final int MOVING_PARTS_WITHIN = 48;

	/** One mesh for each look a pack has been sent; it goes when the look does. */
	private final Map<PackView, Miniature> drawn = new WeakHashMap<>();

	public PackedEngineRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(PackedEngineBlockEntity pack, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		PackView view = pack.view();
		PackCasing casing = pack.casing();
		if (view == null || casing == null) {
			CachedBuffers.block(pack.getBlockState())
				.light(light)
				.renderInto(ms, buffer.getBuffer(RenderType.solid()));
			return;
		}
		Miniature miniature = drawn.computeIfAbsent(view, look -> new Miniature(look.level()));
		BlockPos corner = casing.corner(pack.getBlockPos());
		float scale = 1f / pack.size()
			.divisor();
		BlockPos from = corner.subtract(pack.getBlockPos());
		ms.pushPose();
		ms.translate(from.getX(), from.getY(), from.getZ());
		ms.scale(scale, scale, scale);
		miniature.blocks(ms, buffer, light);

		if (Minecraft.getInstance()
			.getCameraEntity() != null && pack.getBlockPos()
				.closerToCenterThan(Minecraft.getInstance()
					.getCameraEntity()
					.position(), MOVING_PARTS_WITHIN)) {
			turn(view, pack.turning());
			miniature.parts(ms, buffer, light);
		}
		ms.popPose();
	}

	/** Each block of the drive line at its own share of the crank's speed, which is all its renderer poses it by. */
	private static void turn(PackView view, float crank) {
		view.ratios()
			.forEach((pos, ratio) -> {
				if (view.level()
					.getBlockEntity(pos) instanceof KineticBlockEntity part && part.getTheoreticalSpeed() != crank * ratio)
					part.setSpeed(crank * ratio);
			});
	}

	/** The design's mesh and the list of its block entities. */
	private static final class Miniature extends SchematicRenderer {

		private final List<BlockEntity> entities = new ArrayList<>();
		private final Map<RenderType, SuperByteBuffer> layers = new java.util.LinkedHashMap<>();
		private boolean built;

		private Miniature(SchematicLevel level) {
			super(level);
			for (BlockEntity entity : level.getBlockEntities())
				entities.add(entity);
		}

		private void blocks(PoseStack ms, MultiBufferSource buffer, int light) {
			if (!built) {
				built = true;
				for (RenderType type : RenderType.chunkBufferLayers()) {
					SuperByteBuffer layer = drawLayer(type);
					if (!layer.isEmpty())
						layers.put(type, layer);
				}
			}
			layers.forEach((type, layer) -> layer.light(light)
				.renderInto(ms, buffer.getBuffer(type)));
		}

		/** Each moving part by its own renderer, at its place in the design, in the light the pack stands in. */
		private void parts(PoseStack ms, MultiBufferSource buffer, int light) {
			var renderers = Minecraft.getInstance()
				.getBlockEntityRenderDispatcher();
			float partialTicks = AnimationTickHolder.getPartialTicks();
			PoseStack own = SparePose.of(ms);
			for (var each = entities.iterator(); each.hasNext();) {
				BlockEntity entity = each.next();
				BlockEntityRenderer<BlockEntity> renderer = renderers.getRenderer(entity);
				if (renderer == null)
					continue;
				BlockPos at = entity.getBlockPos();
				own.pushPose();
				own.translate(at.getX(), at.getY(), at.getZ());
				try {
					renderer.render(entity, partialTicks, own, buffer, light, OverlayTexture.NO_OVERLAY);
				} catch (RuntimeException e) {
					// One that cannot be drawn outside the world is left still rather than tried every frame
					LOGGER.warn("A packed engine leaves {} still: it could not be drawn", entity.getBlockState(), e);
					each.remove();
					own = SparePose.of(ms);
					continue;
				}
				own.popPose();
			}
		}
	}
}
