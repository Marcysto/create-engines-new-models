package com.createengines.client;

import com.createengines.content.differential.DifferentialBlockEntity;
import com.createengines.registry.CEPartialModels;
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
	/** The torque-sensing train: side gear and element gear tip radii, the element gears' distance from the output axis. */
	private static final float WORM_SIDE = 2.1f;
	private static final float ELEMENT = 1.1f;
	private static final float ELEMENT_AT = 3.1f;

	/** The planetary set: tip radii of the sun, a planet and the ring's teeth, and where its parts sit along {@code w}. */
	private static final float SUN = 1.8f;
	private static final float PLANET_OF_SET = 1.3f;
	private static final float RING = SUN + 2 * PLANET_OF_SET;
	private static final float SET_AT = -4.4f;
	/** The bevel pair that takes the drive out to the side. */
	private static final float BEVEL = 2.4f;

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
		float planet = (left - right) / 2;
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
		drive(carrier, pinion);
	}

	/**
	 * The torque-sensing train, in place of {@link #draw}'s spider: long side gears and six element gears lying alongside
	 * them, parallel to the output axis, alternately meshing with the left and the right one. Same angles as {@code draw}.
	 */
	void drawTorsen(float left, float right, float pinion) {
		float carrier = (left + right) / 2;
		float planet = (left - right) / 2;
		Direction.Axis out = outputDir.getAxis();
		for (int i = 0; i < 3; i++) {
			// each slice turned a little further than the last, so the stack reads as a helical gear
			float u = 0.8f + i * 0.7f;
			cog(AllPartialModels.SHAFTLESS_COGWHEEL, -u, 0, 0, WORM_SIDE / SMALL, out, left - i * 0.2f, null, 0);
			cog(AllPartialModels.SHAFTLESS_COGWHEEL, u, 0, 0, WORM_SIDE / SMALL, out, right + i * 0.2f, null, 0);
		}
		for (int n = 0; n < 6; n++) {
			int side = n % 2 == 0 ? -1 : 1;
			double around = n * Math.PI / 3;
			float v = ELEMENT_AT * (float) Math.cos(around);
			float w = ELEMENT_AT * (float) Math.sin(around);
			float spin = side * planet * WORM_SIDE / ELEMENT;
			// three slices on its own side gear and one at the far end, where it meshes with its partner
			for (int i = 0; i < 3; i++)
				cog(AllPartialModels.SHAFTLESS_COGWHEEL, side * (0.8f + i * 0.7f), v, w, ELEMENT / SMALL, out,
					spin - side * i * 0.35f, outputDir, carrier);
			cog(AllPartialModels.SHAFTLESS_COGWHEEL, -side * 2.2f, v, w, ELEMENT / SMALL, out, spin, outputDir, carrier);
			axle(v, w, -2.6f, 2.6f, 0.25f, carrier, spin);
		}
		for (Direction axle : new Direction[] {outputDir, outputDir.getOpposite()})
			rod(axle, 2.5f, CROWN_AT, 0.45f, carrier);
		drive(carrier, pinion);
	}

	/**
	 * The center differential's planetary transfer case. The input turns the planet carrier, the ring turns the rear
	 * shaft straight behind it and the sun drives the front output through a bevel pair. {@code frontAngle} and
	 * {@code rearAngle} are the two output shafts' own; the set's turns are found from the shares, so its teeth roll.
	 */
	void drawPlanetary(float time, float speed, DifferentialBlockEntity.Shares shares, Direction front, float frontAngle,
					   float rearAngle) {
		Direction.Axis through = inputDir.getAxis();
		float sunShare = (float) shares.left();
		float ringShare = (float) shares.right();
		float carrierShare = (SUN * sunShare + RING * ringShare) / (SUN + RING);
		float sun = turned(time, speed * sunShare);
		float ring = turned(time, speed * ringShare);
		float carrier = turned(time, speed * carrierShare);
		float planet = turned(time, -speed * (sunShare - carrierShare) * SUN / PLANET_OF_SET);
		Direction turn = Direction.get(Direction.AxisDirection.POSITIVE, through);
		for (int i = 0; i < 2; i++) {
			float w = SET_AT - 0.4f + i * 0.8f;
			cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, 0, w, SUN / SMALL, through, sun, null, 0);
			for (int n = 0; n < 4; n++) {
				float at = n % 2 == 0 ? 1 : -1;
				float far = at * (SUN + PLANET_OF_SET);
				cog(AllPartialModels.SHAFTLESS_COGWHEEL, n < 2 ? far : 0, n < 2 ? 0 : far, w, PLANET_OF_SET / SMALL,
					through, planet, turn, carrier);
			}
		}
		cog(CEPartialModels.CENTER_DIFFERENTIAL_RING, 0, 0, SET_AT, 1, through, ring, null, 0);
		cog(CEPartialModels.CENTER_DIFFERENTIAL_HUB, 0, 0, SET_AT - 0.9f, 1, through, ring, null, 0);
		cog(CEPartialModels.CENTER_DIFFERENTIAL_CARRIER, 0, 0, SET_AT + 1.1f, 1, through, carrier, null, 0);
		// The sun's sleeve round the input shaft, out to the bevel pair
		SuperByteBuffer sleeve = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, inputDir);
		sleeve.rotateCentered(sun, turn);
		trim(sleeve, inputDir, SET_AT, -BEVEL, 1.3f);
		sleeve.light(light).renderInto(ms, buffer);
		float side = front.getAxisDirection().getStep();
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, 0, -BEVEL, BEVEL / SMALL, through, sun, null, 0);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, side * BEVEL, 0, 0, BEVEL / SMALL, outputDir.getAxis(), frontAngle, null, 0);
	}

	/** The crown gears on the carrier and the input pinion that meets both their rims. */
	private void drive(float carrier, float pinion) {
		Direction.Axis out = outputDir.getAxis();
		cog(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, CROWN_AT, 0, 0, CROWN / LARGE, out, carrier, outputDir, carrier);
		cog(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, -CROWN_AT, 0, 0, CROWN / LARGE, out, carrier, outputDir, carrier);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, 0, CROWN, CROWN / SMALL, inputDir.getAxis(), pinion, null, 0);
	}

	/** A shaft parallel to the output axis, {@code v}, {@code w} off it, from {@code from} to {@code to} along it. */
	private void axle(float v, float w, float from, float to, float thick, float carrier, float spin) {
		SuperByteBuffer buf = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, outputDir);
		buf.rotateCentered(carrier, outputDir);
		buf.translate((v * pinDir.getStepX() + w * inputDir.getStepX()) / 16.0,
			(v * pinDir.getStepY() + w * inputDir.getStepY()) / 16.0,
			(v * pinDir.getStepZ() + w * inputDir.getStepZ()) / 16.0);
		buf.rotateCentered(spin, outputDir);
		trim(buf, outputDir, from, to, thick);
		buf.light(light).renderInto(ms, buffer);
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
	 * Radians a shaft at {@code speed} rpm has turned at render time {@code time}, as Create turns the shaft joined to it.
	 * The speed must already be the face's own: wrapping first and then taking a share of it puts the two out of line.
	 * Wraps at two turns, so the carrier (half the sum of the sides) never jumps by a half turn.
	 */
	static float turned(float time, float speed) {
		return (float) Math.toRadians((time * speed * 3f / 10) % 720);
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
