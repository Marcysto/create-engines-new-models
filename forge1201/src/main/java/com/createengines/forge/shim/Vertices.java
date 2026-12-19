package com.createengines.forge.shim;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** Starts a vertex the way 1.21 does, from a matrix or a pose; the caller ends it with {@code endVertex()}. */
public final class Vertices {

	private Vertices() {
	}

	public static VertexConsumer at(VertexConsumer out, Matrix4f matrix, float x, float y, float z) {
		return out.vertex(matrix, x, y, z);
	}

	public static VertexConsumer at(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z) {
		return out.vertex(pose.pose(), x, y, z);
	}

	public static VertexConsumer at(VertexConsumer out, float x, float y, float z) {
		return out.vertex(x, y, z);
	}
}
