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
	/** Tip radii in pixels of the block: crown gears and pinion, side gears, planets. */
	private static final float CROWN = 4.6f;
	private static final float SIDE = 3.5f;
	private static final float PLANET = 2.2f;
	/** How far from the middle the crown gears stand, along the output axis. */
	private static final float CROWN_AT = 3.8f;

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
		// The sides sum to twice the input, so the carrier turns at the input's speed and the pinion and the two crown
		// gears are the same size: they mesh one to one.
		float carrier = (left + right) / 2;
		// Turning on their pins by the sides' difference, as in a real differential, and by the carrier's turn as well: with the
		// sides at one speed a real planet only rides round, but the planets are the part to watch work, so they always turn
		float planet = (left - right) / 2 + carrier;
		Direction.Axis out = outputDir.getAxis();
		// Side gears on the output shafts, either side of the middle, small enough to clear the pinion
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, -1.6f, 0, 0, SIDE / SMALL, out, left, null, 0);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 1.6f, 0, 0, SIDE / SMALL, out, right, null, 0);
		// Planets on the spider pin, carried round with the carrier and turning on the pin; opposite ends turn opposite ways
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, SIDE, 0, PLANET / SMALL, pinDir.getAxis(), planet, outputDir, carrier);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, -SIDE, 0, PLANET / SMALL, pinDir.getAxis(), -planet, outputDir, carrier);
		// The carrier: the spider pin and an axle through each side gear out to a crown gear on either side
		// (only the stretches between gears: the middle is left open to see the planets and side gears)
		for (Direction pin : new Direction[] {pinDir, pinDir.getOpposite()})
			rod(pin, 1.2f, 4.4f, 0.5f, carrier);
		for (Direction axle : new Direction[] {outputDir, outputDir.getOpposite()})
			rod(axle, 2.2f, CROWN_AT, 0.45f, carrier);
		cog(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, CROWN_AT, 0, 0, CROWN / LARGE, out, carrier, outputDir, carrier);
		cog(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, -CROWN_AT, 0, 0, CROWN / LARGE, out, carrier, outputDir, carrier);
		// The input pinion meets both crown gears' rims
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, 0, CROWN, CROWN / SMALL, inputDir.getAxis(), pinion, null, 0);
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

	private void rod(Direction face, float from, float to, float thick, float carrier) {
		SuperByteBuffer buf = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, face);
		buf.rotateCentered(carrier, outputDir);
		trim(buf, face, from, to, thick);
		buf.light(light).renderInto(ms, buffer);
	}

	/**
	 * Cuts a shaft half (which runs from the middle to the block's face) down to the stretch {@code from} to {@code to}
	 * pixels out from the middle along {@code face}, `thick` times as thick as it is. Call before any turn of the shaft.
	 */
	static void trim(SuperByteBuffer buf, Direction face, float from, float to, float thick) {
		float along = (to - from) / 8f;
		buf.translate(face.getStepX() * from / 16.0, face.getStepY() * from / 16.0, face.getStepZ() * from / 16.0);
		buf.translate(0.5, 0.5, 0.5);
		buf.scale(face.getStepX() != 0 ? along : thick, face.getStepY() != 0 ? along : thick,
			face.getStepZ() != 0 ? along : thick);
		buf.translate(-0.5, -0.5, -0.5);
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
