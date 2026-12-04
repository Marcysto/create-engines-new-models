package com.createengines.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The gear train inside a differential's casing, drawn from Create's own cogwheel models, shrunk to fit:
 * two side gears on the output shafts, the planet gears on a spider pin, the crown gear on the carrier and the input's
 * pinion. Positions are in pixels of the block, in the block's own frame: {@code u} along the output axis, {@code v}
 * along the spider pin, {@code w} towards the input.
 */
final class DifferentialGears {

	/** Create's small cogwheel is 18 px tip to tip, the large one 30 px. */
	private static final float SMALL = 9f;
	private static final float LARGE = 15f;

	private final PoseStack ms;
	private final VertexConsumer buffer;
	private final BlockState state;
	private final int light;
	private final Direction outputDir; // positive end of the output axis
	private final Direction pinDir; // positive end of the spider pin's axis
	private final Direction inputDir;

	DifferentialGears(PoseStack ms, VertexConsumer buffer, BlockState state, int light, Direction.Axis outputs,
					  Direction input) {
		this.ms = ms;
		this.buffer = buffer;
		this.state = state;
		this.light = light;
		this.outputDir = Direction.get(Direction.AxisDirection.POSITIVE, outputs);
		Direction.Axis pin = outputs;
		for (Direction.Axis axis : Direction.Axis.values())
			if (axis != outputs && axis != input.getAxis())
				pin = axis;
		this.pinDir = Direction.get(Direction.AxisDirection.POSITIVE, pin);
		this.inputDir = input;
	}

	/**
	 * Draws the train. Angles are radians about each gear's own axis, positive about the positive end: {@code left} and
	 * {@code right} are the two side gears (negative and positive end of the output axis), {@code pinion} the input.
	 */
	void draw(float left, float right, float pinion) {
		float carrier = (left + right) / 2;
		float planet = (right - left) / 2;
		// Side gears, on the output shafts either side of the middle
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, -1.6f, 0, 0, 2.7f / SMALL, outputDir.getAxis(), left, null, 0);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 1.6f, 0, 0, 2.7f / SMALL, outputDir.getAxis(), right, null, 0);
		// Planets on the spider pin, turning with the carrier and on the pin
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, 3.0f, 0, 2f / SMALL, pinDir.getAxis(), planet, outputDir, carrier);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, -3.0f, 0, 2f / SMALL, pinDir.getAxis(), -planet, outputDir, carrier);
		// The carrier: the spider pin and the axle out to the crown gear
		rod(pinDir, 0.55f, carrier);
		rod(pinDir.getOpposite(), 0.55f, carrier);
		rod(outputDir, 0.45f, carrier);
		cog(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, 3.6f, 0, 0, 5.4f / LARGE, outputDir.getAxis(), carrier, outputDir, carrier);
		// The input pinion meets the crown's rim
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, 0, 5.4f, 3.6f / SMALL, inputDir.getAxis(), pinion, null, 0);
	}

	private void cog(PartialModel model, float u, float v, float w, float scale, Direction.Axis axis, float spin,
					 Direction carrierAxis, float carrier) {
		SuperByteBuffer buf = CachedBuffers.partial(model, state);
		place(buf, u, v, w, scale, carrierAxis, carrier);
		switch (axis) {
			case X -> buf.rotateCentered((float) (Math.PI / 2), Direction.SOUTH);
			case Z -> buf.rotateCentered((float) (Math.PI / 2), Direction.EAST);
			default -> {
			}
		}
		buf.rotateCentered(spin, Direction.UP);
		buf.light(light).renderInto(ms, buffer);
	}

	private void rod(Direction face, float scale, float carrier) {
		SuperByteBuffer buf = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, face);
		place(buf, 0, 0, 0, scale, outputDir, carrier);
		buf.light(light).renderInto(ms, buffer);
	}

	/** Outermost first: the carrier's turn, the move to the gear's place, then the shrink about the gear's centre. */
	private void place(SuperByteBuffer buf, float u, float v, float w, float scale, Direction carrierAxis, float carrier) {
		if (carrierAxis != null)
			buf.rotateCentered(carrier, carrierAxis);
		double dx = (u * outputDir.getStepX() + v * pinDir.getStepX() + w * inputDir.getStepX()) / 16.0;
		double dy = (u * outputDir.getStepY() + v * pinDir.getStepY() + w * inputDir.getStepY()) / 16.0;
		double dz = (u * outputDir.getStepZ() + v * pinDir.getStepZ() + w * inputDir.getStepZ()) / 16.0;
		buf.translate(dx, dy, dz);
		buf.translate(0.5, 0.5, 0.5).scale(scale).translate(-0.5, -0.5, -0.5);
	}
}
