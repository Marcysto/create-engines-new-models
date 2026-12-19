package com.createengines.client;

import com.createengines.content.differential.CenterDifferentialBlockEntity;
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
		Direction a = be.outputA();
		Direction b = be.outputB();
		boolean center = be instanceof CenterDifferentialBlockEntity;
		float[] angles = new float[Direction.values().length];
		for (Direction face : Direction.values()) {
			if (face != in && face != a && face != b)
				continue;
			Direction.Axis axis = face.getAxis();
			float offset = KineticBlockEntityRenderer.getRotationOffsetForPosition(be, pos, axis);
			float modifier = be.hasSource() ? be.getRotationSpeedModifier(face) : 1;
			float angle = DifferentialGears.turned(time, be.getSpeed() * modifier) + (float) Math.toRadians(offset);
			angles[face.ordinal()] = angle;
			SuperByteBuffer half = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, face);
			// Outputs end at their side gear's outer face, so the shaft never swallows it, the input at the pinion's. In the center one
			// the input stops at the planet carrier and each output at its bevel
			float from = center ? face == in ? 5f : face == a ? 3.4f : 2f : face == in ? 4.6f : 2.3f;
			DifferentialGears.trim(half, face, from, 8, 1);
			KineticBlockEntityRenderer.kineticRotationTransform(half, be, axis, angle, light);
			half.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		}
		DifferentialGears gears = new DifferentialGears(ms, buffer.getBuffer(RenderType.solid()), state, light, outputs, in);
		if (center) {
			gears.drawPlanetary(time, be.getSpeed(), be.shares(), a, angles[a.ordinal()], angles[b.ordinal()]);
			return;
		}
		float left = angles[a.ordinal()];
		float right = angles[b.ordinal()];
		if (be instanceof TorsenDifferentialBlockEntity)
			gears.drawTorsen(left, right, angles[in.ordinal()]);
		else
			gears.draw(left, right, angles[in.ordinal()]);
	}
}
