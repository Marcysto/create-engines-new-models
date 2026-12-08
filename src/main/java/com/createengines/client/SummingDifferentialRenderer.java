package com.createengines.client;

import com.createengines.content.differential.SummingDifferentialBlockEntity;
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

/** The summing differential's shaft half on its output face, turning at the output's speed, and one in the socket of any input a plain shaft ends at. */
public class SummingDifferentialRenderer extends SafeBlockEntityRenderer<SummingDifferentialBlockEntity> {

	public SummingDifferentialRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(SummingDifferentialBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		BlockState state = be.getBlockState();
		BlockPos pos = be.getBlockPos();
		float time = AnimationTickHolder.getRenderTime(be.getLevel());
		Direction face = be.output();
		Direction.Axis axis = face.getAxis();
		float offset = KineticBlockEntityRenderer.getRotationOffsetForPosition(be, pos, axis);
		float angle = ((time * be.getSpeed() * 3f / 10) % 360 + offset) / 180 * (float) Math.PI;
		SuperByteBuffer half = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, face);
		DifferentialGears.trim(half, face, 4.6f, 8, 1);
		KineticBlockEntityRenderer.kineticRotationTransform(half, be, axis, angle, light);
		half.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		Direction.Axis inputs = be.inputs();
		// A shaft ending at an input face reads as plugged in: its end goes through the socket to the side gear's hub
		for (Direction.AxisDirection sign : Direction.AxisDirection.values()) {
			if (!be.hasPlainInput(sign))
				continue;
			Direction side = Direction.get(sign, inputs);
			float sideAngle = turn(time, be.sideSpeed(sign)) + KineticBlockEntityRenderer.getRotationOffsetForPosition(be, pos, inputs) / 180 * (float) Math.PI;
			SuperByteBuffer stub = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, side);
			DifferentialGears.trim(stub, side, 4.6f, 8, 1);
			KineticBlockEntityRenderer.kineticRotationTransform(stub, be, inputs, sideAngle, light);
			stub.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		}
		new DifferentialGears(ms, buffer.getBuffer(RenderType.solid()), state, light, inputs, face).draw(
			turn(time, be.sideSpeed(Direction.AxisDirection.NEGATIVE)),
			turn(time, be.sideSpeed(Direction.AxisDirection.POSITIVE)), angle);
	}

	/** Radians a gear at `speed` rpm has turned at render time `time`. */
	private static float turn(float time, float speed) {
		return (float) Math.toRadians((time * speed * 3f / 10) % 360);
	}
}
