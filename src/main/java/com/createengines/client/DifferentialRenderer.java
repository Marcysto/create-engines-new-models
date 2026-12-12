package com.createengines.client;

import com.createengines.content.differential.DifferentialBlockEntity;
import com.createengines.content.differential.TorsenDifferentialBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The differential's three shaft halves: the input at the input's speed and each output at its share. Drawn here always,
 * with or without Flywheel, as Create's split-shaft visual knows only two halves on one axis.
 */
public class DifferentialRenderer extends SafeBlockEntityRenderer<DifferentialBlockEntity> {

	public DifferentialRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(DifferentialBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		BlockState state = be.getBlockState();
		BlockPos pos = be.getBlockPos();
		float time = AnimationTickHolder.getRenderTime(be.getLevel());
		Direction in = be.input();
		Direction.Axis outputs = be.outputs();
		float[] angles = new float[Direction.values().length];
		for (Direction face : Direction.values()) {
			if (face != in && face.getAxis() != outputs)
				continue;
			Direction.Axis axis = face.getAxis();
			float offset = KineticBlockEntityRenderer.getRotationOffsetForPosition(be, pos, axis);
			float angle = (time * be.getSpeed() * 3f / 10) % 360;
			float modifier = be.hasSource() ? be.getRotationSpeedModifier(face) : 1;
			angle = (angle * modifier + offset) / 180 * (float) Math.PI;
			angles[face.ordinal()] = angle;
			SuperByteBuffer half = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, face);
			// Outputs run in to their side gear's hub, the input to the pinion's: the middle stays open
			DifferentialGears.trim(half, face, 8 - (face == in ? 3.4f : 6.4f), 8, 1);
			KineticBlockEntityRenderer.kineticRotationTransform(half, be, axis, angle, light);
			half.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		}
		DifferentialGears gears = new DifferentialGears(ms, buffer.getBuffer(RenderType.solid()), state, light, outputs, in);
		float left = angles[Direction.get(Direction.AxisDirection.NEGATIVE, outputs).ordinal()];
		float right = angles[Direction.get(Direction.AxisDirection.POSITIVE, outputs).ordinal()];
		if (be instanceof TorsenDifferentialBlockEntity)
			gears.drawTorsen(left, right, angles[in.ordinal()]);
		else
			gears.draw(left, right, angles[in.ordinal()]);
	}
}
