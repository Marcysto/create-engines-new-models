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
	/**
	 * The torque-sensing train: side gear and element gear tip radii, the element gears' distance from the output axis and
	 * how far round from straight up or down each of a pair sits, so the two just mesh.
	 */
	private static final float WORM_SIDE = 2.2f;
	private static final float ELEMENT = 1.4f;
	private static final float ELEMENT_AT = 3.4f;
	private static final float PAIR = (float) Math.toRadians(24);
	/** The torsen gear models' tip radius, at full size. */
	private static final float CHUNKY = 8f;

	/** The planetary set: tip radii of the sun, a planet and the ring's teeth, and where its parts sit along {@code w}. */
	private static final float SUN = 1.8f;
	private static final float PLANET_OF_SET = 1.3f;
	private static final float RING = SUN + 2 * PLANET_OF_SET;
	private static final float SET_AT = 3.9f;
	/**
	 * The two bevel pairs that turn the drive out to the front and rear: the front output's gear stands {@link #FRONT_AT}
	 * along its shaft and meets the sun's crown under the axis, the rear one's, at {@link #REAR_AT}, the ring's crown above
	 * it. Each gear's radius is its crown's height, and the sizes keep either gear clear of the other pair.
	 */
	private static final float FRONT_AT = 3.4f;
	private static final float FRONT_BEVEL = 2.6f;
	private static final float REAR_AT = 2f;
	private static final float REAR_BEVEL = 1.9f;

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
			rod(pin, 1.2f, SIDE, 0.5f, carrier);
		for (Direction axle : new Direction[] {outputDir, outputDir.getOpposite()})
			rod(axle, 2.2f, CROWN_AT, 0.45f, carrier);
		drive(carrier, pinion);
	}

	/**
	 * The torque-sensing train, in place of {@link #draw}'s spider: two long side gears and, above and below them, a pair
	 * of element gears lying alongside. Each element gear is long on its own side gear and has a short spur at both ends,
	 * where it meshes with its partner. Same angles as {@code draw}.
	 */
	void drawTorsen(float left, float right, float pinion) {
		float carrier = (left + right) / 2;
		float planet = (left - right) / 2;
		Direction.Axis out = outputDir.getAxis();
		helix(CEPartialModels.TORSEN_SIDE_GEAR, -1.3f, 0, 0, WORM_SIDE, 2, left, null, 0);
		helix(CEPartialModels.TORSEN_SIDE_GEAR, 1.3f, 0, 0, WORM_SIDE, 2, right, null, 0);
		for (int half = 0; half < 2; half++) {
			for (int side = -1; side <= 1; side += 2) {
				float around = (float) (half * Math.PI) + side * PAIR;
				float v = ELEMENT_AT * (float) Math.cos(around);
				float w = ELEMENT_AT * (float) Math.sin(around);
				float spin = side * planet * WORM_SIDE / ELEMENT;
				helix(CEPartialModels.TORSEN_ELEMENT_GEAR, side * 1.3f, v, w, ELEMENT, 2, spin, outputDir, carrier);
				for (int end = -1; end <= 1; end += 2)
					cog(CEPartialModels.TORSEN_ELEMENT_GEAR, end * 2.8f, v, w, ELEMENT / CHUNKY, out, spin, outputDir, carrier,
						0.8f);
				axle(v, w, -CROWN_AT, CROWN_AT, 0.25f, carrier, spin);
			}
		}
		// One crown and the pinion on it: a second would only hide the gears
		cog(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, CROWN_AT, 0, 0, CROWN / LARGE, out, carrier, outputDir, carrier);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, 0, CROWN, CROWN_AT / SMALL, inputDir.getAxis(), pinion, null, 0);
	}

	/** A long gear along the output axis: three slices end to end, each a little further round, so it reads as helical. */
	private void helix(PartialModel model, float u, float v, float w, float radius, float length, float spin,
					   Direction carrierAxis, float carrier) {
		float slice = length / 3;
		for (int i = 0; i < 3; i++)
			cog(model, u + (i - 1) * slice, v, w, radius / CHUNKY, outputDir.getAxis(), spin + (i - 1) * 0.2f, carrierAxis,
				carrier, slice);
	}

	/**
	 * The center differential's planetary transfer case, seen with the input on top. The input turns the planet carrier,
	 * the sun drives the front output and the ring the rear one, each through a crown and bevel. {@code frontAngle} and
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
		cog(CEPartialModels.CENTER_DIFFERENTIAL_HUB, 0, 0, SET_AT - 0.8f, 1, through, ring, null, 0);
		cog(CEPartialModels.CENTER_DIFFERENTIAL_CARRIER, 0, 0, SET_AT + 0.7f, 1, through, carrier, null, 0);
		// The ring's sleeve down to its crown, and the sun's thinner one on through it to the lower crown
		sleeve(ring, turn, REAR_BEVEL, SET_AT - 0.8f, 0.8f);
		sleeve(sun, turn, -FRONT_BEVEL, SET_AT, 0.45f);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, 0, 0, REAR_BEVEL, REAR_AT / SMALL, through, ring, null, 0);
		cog(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, 0, 0, -FRONT_BEVEL, FRONT_AT / LARGE, through, sun, null, 0);
		// u runs towards the positive end of the output axis
		float side = front.getAxisDirection().getStep();
		Direction.Axis out = outputDir.getAxis();
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, side * FRONT_AT, 0, 0, FRONT_BEVEL / SMALL, out, frontAngle, null, 0);
		cog(AllPartialModels.SHAFTLESS_COGWHEEL, -side * REAR_AT, 0, 0, REAR_BEVEL / SMALL, out, rearAngle, null, 0);
	}

	/** A shaft about the input's axis from {@code from} to {@code to} pixels towards the input. */
	private void sleeve(float spin, Direction turn, float from, float to, float thick) {
		SuperByteBuffer buf = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, inputDir);
		buf.rotateCentered(spin, turn);
		trim(buf, inputDir, from, to, thick);
		buf.light(light).renderInto(ms, buffer);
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
		cog(model, u, v, w, scale, axis, spin, carrierAxis, carrier, 0);
	}

	/** {@code length} is the gear's in pixels along its axis, or 0 to keep the model's shape. */
	private void cog(PartialModel model, float u, float v, float w, float scale, Direction.Axis axis, float spin,
					 Direction carrierAxis, float carrier, float length) {
		SuperByteBuffer buf = CachedBuffers.partial(model, state);
		place(buf, u, v, w, scale, carrierAxis, carrier);
		switch (axis) {
			case X -> buf.rotateCentered((float) (Math.PI / 2), Direction.SOUTH);
			case Z -> buf.rotateCentered((float) (Math.PI / 2), Direction.EAST);
			default -> {
			}
		}
		buf.rotateCentered(spin, Direction.UP);
		if (length > 0)
			// Create's cogwheels are 4 px long
			buf.translate(0.5, 0.5, 0.5).scale(1, length / (4 * scale), 1).translate(-0.5, -0.5, -0.5);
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
