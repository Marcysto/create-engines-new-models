package com.createengines.content.plate;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import com.createengines.CreateEngines;
import com.createengines.content.CasingPaint;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * The name and the figures on the face of a plate. The text is laid out for a plate facing up, then turned onto the way
 * the plate faces exactly as the blockstate turns the model (the same turning as the rain cap's flap). A dyed plate's enamel
 * ({@link PlateFinish}) is drawn here too, as tinted steel laid over the brass face and rim, so the model and its outline stay
 * as they were. A stamped plate's second line takes turns between power and torque, and a third carries its class and rating
 * ({@link com.createengines.engine.sim.PlateClass}). When the engine has changed since the stamp, both fade into the plate.
 */
public class MakerPlateRenderer extends SafeBlockEntityRenderer<MakerPlateBlockEntity> {

	/** Where the face of the plate is, in the modelled frame, in blocks. */
	private static final float FACE = 1.5f / 16 + 0.002f;
	private static final float SCALE = 0.0085f;

	/** The enamel's surface: plain steel, which the dye tints, as on dyed Engine Casing. */
	private static final ResourceLocation ENAMEL = ResourceLocation.fromNamespaceAndPath(CreateEngines.MOD_ID, "block/steel");
	/** Ticks each of the power and torque lines is shown before the other takes its turn. */
	static final int LINE_TICKS = 60;

	/** The plate's face inside the rim, and the rim's four strips, in modelled pixels: x from, x to, z from, z to. */
	private static final float[] FACE_AREA = {2.7f, 13.3f, 4.2f, 11.8f};
	private static final float[][] RIM_AREAS = {{2, 14, 3.5f, 4.2f}, {2, 14, 11.8f, 12.5f}, {2, 2.7f, 4.2f, 11.8f},
		{13.3f, 14, 4.2f, 11.8f}};
	private static final float FACE_TOP = 1.2f;
	private static final float RIM_TOP = 1.5f;

	private final Font font;

	public MakerPlateRenderer(BlockEntityRendererProvider.Context context) {
		this.font = context.getFont();
	}

	@Override
	protected void renderSafe(MakerPlateBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		String name = be.name();
		boolean stamped = be.figures()
			.stamped();
		CasingPaint face = be.facePaint();
		CasingPaint rim = be.rimPaint();
		if (name.isEmpty() && !stamped && face == CasingPaint.NONE && rim == CasingPaint.NONE)
			return;
		Direction facing = be.getBlockState()
			.getValue(MakerPlateBlock.FACING);
		int x = facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90;
		int y = facing.getAxis()
			.isVertical() ? 0 : ((int) facing.toYRot() + 180) % 360;
		Matrix4f pose = new Matrix4f().translate(0.5f, 0.5f, 0.5f)
			.rotateY((float) -Math.toRadians(y))
			.rotateX((float) -Math.toRadians(x))
			.translate(-0.5f, -0.5f, -0.5f);
		if (face != CasingPaint.NONE || rim != CasingPaint.NONE)
			enamel(ms, pose, buffer, face, rim, light);
		pose
			// Lay the text flat on the face, the right way up for someone reading it from the plate's south edge
			.translate(0.5f, FACE, 0.5f)
			.rotateX((float) Math.toRadians(-90))
			.rotateZ((float) Math.PI)
			.scale(SCALE, -SCALE, SCALE);
		ms.pushPose();
		ms.last()
			.pose()
			.mul(pose);
		ms.last()
			.normal()
			.mul(new Matrix3f(pose).normal());
		long time = be.getLevel() == null ? 0 : be.getLevel()
			.getGameTime();
		String line2 = stamped ? figuresLine(be, time) : be.builder();
		String badge = stamped ? com.createengines.engine.sim.PlateClass.badge(be.rating()) : "";
		int colour = PlateFinish.textColour(face);
		int figures = be.stale() ? PlateFinish.dimmed(colour, face) : colour;
		int textLight = be.glows() ? LightTexture.FULL_BRIGHT : light;
		// Three lines sit a little higher than two, so the block of text stays in the middle of the face
		int top = badge.isEmpty() ? -9 : -15;
		drawCentred(ms, buffer, name.isEmpty() ? be.builder() : name, top, colour, textLight);
		if (!line2.isEmpty() && !name.isEmpty() || stamped)
			drawCentred(ms, buffer, line2, top + 11, stamped ? figures : colour, textLight);
		if (!badge.isEmpty())
			drawCentred(ms, buffer, badge, top + 22, figures, textLight);
		ms.popPose();
	}

	/** Peak power, then peak torque, each for {@link #LINE_TICKS}. */
	static String figuresLine(MakerPlateBlockEntity be, long time) {
		boolean torque = time / LINE_TICKS % 2 == 1;
		return torque ? MakerPlateBlockEntity.compact(be.figures()
			.peakTorque()) + " SU/RPM @ " + be.figures()
			.torqueRpm()
			: MakerPlateBlockEntity.compact(be.figures()
				.peakPower()) + " SU @ " + be.figures()
				.powerRpm();
	}

	/** Tinted steel laid just over the painted parts of the plate, in the plate's turned frame. */
	private static void enamel(PoseStack ms, Matrix4f turn, MultiBufferSource buffer, CasingPaint face, CasingPaint rim, int light) {
		TextureAtlasSprite sprite = Minecraft.getInstance()
			.getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
			.apply(ENAMEL);
		VertexConsumer out = buffer.getBuffer(RenderType.cutout());
		ms.pushPose();
		ms.last()
			.pose()
			.mul(turn);
		ms.last()
			.normal()
			.mul(new Matrix3f(turn).normal());
		PoseStack.Pose pose = ms.last();
		if (face != CasingPaint.NONE)
			quad(out, pose, sprite, FACE_AREA, FACE_TOP, face.tint(), light);
		if (rim != CasingPaint.NONE)
			for (float[] area : RIM_AREAS)
				quad(out, pose, sprite, area, RIM_TOP, rim.tint(), light);
		ms.popPose();
	}

	private static void quad(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite sprite, float[] area, float top, int tint,
							 int light) {
		float y = top / 16 + 0.001f;
		float x0 = area[0] / 16, x1 = area[1] / 16, z0 = area[2] / 16, z1 = area[3] / 16;
		int argb = 0xFF000000 | tint;
		vertex(out, pose, sprite, x0, y, z0, argb, light);
		vertex(out, pose, sprite, x0, y, z1, argb, light);
		vertex(out, pose, sprite, x1, y, z1, argb, light);
		vertex(out, pose, sprite, x1, y, z0, argb, light);
	}

	private static void vertex(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite sprite, float x, float y, float z, int argb,
							   int light) {
		out.addVertex(pose.pose(), x, y, z)
			.setColor(argb)
			.setUv(sprite.getU(x), sprite.getV(z))
			.setLight(light)
			.setNormal(pose, 0, 1, 0);
	}

	/** Widest a line may be on the plate, in text pixels: the width inside the rim; longer lines are shrunk to fit. */
	private static final float ROOM = 74f;

	private void drawCentred(PoseStack ms, MultiBufferSource buffer, String text, int y, int colour, int light) {
		float width = font.width(text);
		float fit = width > ROOM ? ROOM / width : 1f;
		ms.pushPose();
		ms.scale(fit, fit, 1f);
		font.drawInBatch(text, -width / 2f, y / fit, colour, false, ms.last()
			.pose(), buffer, Font.DisplayMode.NORMAL, 0, light);
		ms.popPose();
	}
}
