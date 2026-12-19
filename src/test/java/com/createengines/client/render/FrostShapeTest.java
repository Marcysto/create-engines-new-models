package com.createengines.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.createengines.client.render.FrostShape.Face;

class FrostShapeTest {

	@Test
	void facesFollowMinecraftsDirectionOrder() {
		assertEquals(List.of("DOWN", "UP", "NORTH", "SOUTH", "WEST", "EAST"), List.of(Face.values())
			.stream()
			.map(Enum::name)
			.toList());
		for (Face face : Face.values()) {
			assertEquals(face, face.opposite()
				.opposite());
			assertEquals(face.axis, face.opposite().axis);
			assertTrue(face.positive != face.opposite().positive);
		}
	}

	@Test
	void aStandingTankIsFrostedOnItsSidesAndTop() {
		FrostShape.Box box = FrostShape.tank(2, 4, 1);
		assertEquals(4 + FrostShape.LIFT, box.y1(), 1e-9);
		assertEquals(2 + FrostShape.LIFT, box.x1(), 1e-9);
		assertEquals(2 + FrostShape.LIFT, box.z1(), 1e-9);
		assertFalse(box.draws(Face.DOWN), "the floor side is never frosted");
		assertTrue(box.draws(Face.UP) && box.draws(Face.NORTH));
	}

	@Test
	void aLyingVesselRunsAlongItsAxisAndIsAsTallAsItIsWide() {
		FrostShape.Box alongX = FrostShape.tank(2, 5, 0);
		assertEquals(5 + FrostShape.LIFT, alongX.x1(), 1e-9);
		assertEquals(2 + FrostShape.LIFT, alongX.y1(), 1e-9);
		assertEquals(2 + FrostShape.LIFT, alongX.z1(), 1e-9);
		FrostShape.Box alongZ = FrostShape.tank(2, 5, 2);
		assertEquals(2 + FrostShape.LIFT, alongZ.x1(), 1e-9);
		assertEquals(2 + FrostShape.LIFT, alongZ.y1(), 1e-9);
		assertEquals(5 + FrostShape.LIFT, alongZ.z1(), 1e-9);
	}

	@Test
	void anotherModsTankLeavesOutOnlyTheSidesThatMeetAColdNeighbour() {
		FrostShape.Box full = FrostShape.block(0, 0, 0, 1, 1, 1, EnumSet.of(Face.EAST));
		assertFalse(full.draws(Face.EAST));
		assertEquals(1, full.x1(), 1e-9, "no lift where the face is left out");
		assertEquals(-FrostShape.LIFT, full.x0(), 1e-9);
		FrostShape.Box narrow = FrostShape.block(0.125, 0, 0.125, 0.875, 1, 0.875, EnumSet.of(Face.EAST, Face.UP));
		assertTrue(narrow.draws(Face.EAST), "a side short of the block's edge is seen past a neighbour");
		assertFalse(narrow.draws(Face.UP));
	}

	@Test
	void aStraightPipeHasAMiddleAndTwoArmsReachingTheBlockEdges() {
		List<FrostShape.Box> boxes = FrostShape.pipe(EnumSet.of(Face.EAST, Face.WEST));
		assertEquals(3, boxes.size());
		FrostShape.Box middle = boxes.get(0);
		assertFalse(middle.draws(Face.EAST) || middle.draws(Face.WEST), "the middle hides its faces under the arms");
		assertTrue(middle.draws(Face.UP));
		assertEquals(1, boxes.stream()
			.mapToDouble(FrostShape.Box::x1)
			.max()
			.orElseThrow(), 1e-9);
		assertEquals(0, boxes.stream()
			.mapToDouble(FrostShape.Box::x0)
			.min()
			.orElseThrow(), 1e-9);
		for (FrostShape.Box arm : boxes.subList(1, 3)) {
			assertFalse(arm.draws(Face.EAST) || arm.draws(Face.WEST), "an arm's ends meet the middle and the next pipe");
			assertTrue(arm.draws(Face.UP) && arm.draws(Face.NORTH));
		}
	}

	@Test
	void everyBoxWrapsThePipeBodyFromOutside() {
		for (Set<Face> arms : List.of(EnumSet.noneOf(Face.class), EnumSet.of(Face.UP), EnumSet.allOf(Face.class)))
			for (FrostShape.Box box : FrostShape.pipe(arms)) {
				assertTrue(box.x0() < box.x1() && box.y0() < box.y1() && box.z0() < box.z1(), box.toString());
				assertTrue(box.x0() >= 0 && box.x1() <= 1 && box.y0() >= 0 && box.y1() <= 1 && box.z0() >= 0 && box.z1() <= 1);
			}
		FrostShape.Box lone = FrostShape.pipe(EnumSet.noneOf(Face.class))
			.get(0);
		assertEquals(FrostShape.ALL, lone.faces(), "a pipe with no connections is frosted all round");
		assertTrue(lone.x0() < FrostShape.PIPE_LOW && lone.x1() > FrostShape.PIPE_HIGH, "frost stands outside the pipe");
	}

	@Test
	void theGlintLayerMovesOnlyTheDrawnFacesOut() {
		double gap = FrostTexture.GLINT_LIFT;
		List<FrostShape.Box> straight = FrostShape.pipe(EnumSet.of(Face.EAST, Face.WEST));
		for (FrostShape.Box box : straight) {
			FrostShape.Box shell = box.grow(gap);
			assertEquals(box.x0(), shell.x0(), 1e-9, "the pipe's run is not lengthened, so neighbours' shells meet edge to edge");
			assertEquals(box.x1(), shell.x1(), 1e-9);
			assertEquals(box.y1() + gap, shell.y1(), 1e-9);
			assertEquals(box.z0() - gap, shell.z0(), 1e-9);
			assertEquals(box.faces(), shell.faces());
		}
		// Every shell of every pipe stays inside its block
		for (Set<Face> arms : List.of(EnumSet.noneOf(Face.class), EnumSet.of(Face.UP), EnumSet.of(Face.NORTH, Face.EAST),
			EnumSet.allOf(Face.class)))
			for (FrostShape.Box box : FrostShape.pipe(arms)) {
				FrostShape.Box shell = box.grow(gap);
				assertTrue(shell.x0() >= 0 && shell.x1() <= 1 && shell.y0() >= 0 && shell.y1() <= 1 && shell.z0() >= 0
					&& shell.z1() <= 1, shell.toString());
			}
		FrostShape.Box tank = FrostShape.tank(2, 3, 1);
		assertEquals(tank.y0(), tank.grow(gap).y0(), 1e-9, "a tank's undrawn floor side stays on the ground");
		assertEquals(tank, tank.grow(Double.NaN));
		assertEquals(tank, tank.grow(-1));
	}
}
