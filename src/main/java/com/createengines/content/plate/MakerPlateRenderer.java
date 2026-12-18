package com.createengines.content.plate;

import java.util.List;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import com.createengines.CreateEngines;
import com.createengines.content.CasingPaint;
import com.createengines.content.WallSheetJoins;
import com.createengines.engine.blueprint.FrameSheet;
import com.createengines.engine.blueprint.PlateOutline;
import com.createengines.registry.CELang;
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
import net.minecraft.world.level.block.state.BlockState;

/**
 * The name and the figures on the face of a plate. The text is laid out for a plate facing up, then turned onto the way
 * the plate faces exactly as the blockstate turns the model (the same turning as the rain cap's flap). A dyed plate's enamel
 * ({@link PlateFinish}) is drawn here too, as tinted steel laid over the brass face and rim, so the model and its outline stay
 * as they were. The lines are {@link PlateLettering}'s: the engine's name and its builder, both when both are known, then on
 * a stamped plate a line that takes turns between power and torque and one with its class and rating
 * ({@link com.createengines.engine.sim.PlateClass}). When the engine has changed since the stamp, the figures fade into the
 * plate.
 * Plates joined into one bigger plate draw their enamel each on its own part, and the lettering of the part that shows
 * ({@link MakerPlateBlockEntity#sheet}) centred across all of them, larger on a plate two or more parts high.
 */
public class MakerPlateRenderer extends SafeBlockEntityRenderer<MakerPlateBlockEntity> {

	/** Where the face of the plate is, in the modelled frame, in blocks. */
	private static final float FACE = 1.5f / 16 + 0.002f;
	private static final float SCALE = 0.0085f;

	/** The enamel's surface: a seamless pale tile with no frame, which the dye tints, so joined dyed plates read as one sheet. */
	private static final ResourceLocation ENAMEL = ResourceLocation.fromNamespaceAndPath(CreateEngines.MOD_ID, "block/maker_plate_enamel");
	/** Ticks each of the power and torque lines is shown before the other takes its turn. */
	static final int LINE_TICKS = 60;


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
		BlockState state = be.getBlockState();
		if (!(state.getBlock() instanceof MakerPlateBlock))
			return;
		Direction facing = state.getValue(MakerPlateBlock.FACING);
		Matrix4f pose = new Matrix4f().translate(0.5f, 0.5f, 0.5f)
			.rotateY((float) -Math.toRadians(WallSheetJoins.turnY(facing)))
			.rotateX((float) -Math.toRadians(WallSheetJoins.turnX(facing)))
			.translate(-0.5f, -0.5f, -0.5f);
		if (face != CasingPaint.NONE || rim != CasingPaint.NONE)
			enamel(ms, pose, buffer, face, rim, WallSheetJoins.mask(state), light);
		// Of plates joined into one, only the part that shows draws the lettering, across all of it
		FrameSheet.Sheet sheet = be.sheet();
		if (sheet.source() == null || sheet.source()
			.u() != 0 || sheet.source()
				.v() != 0)
			return;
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
		// One block is 1 / SCALE text pixels: the lettering is centred on the whole plate and grows with its shorter side
		float pitch = 1f / SCALE;
		float textScale = Math.max(1, Math.min(sheet.width(), sheet.height()));
		float room = (ROOM + (sheet.width() - 1) * pitch) / textScale;
		ms.translate((sheet.minU() + (sheet.width() - 1) / 2f) * pitch, (sheet.minV() + (sheet.height() - 1) / 2f) * pitch, 0);
		ms.scale(textScale, textScale, 1f);
		long time = be.getLevel() == null ? 0 : be.getLevel()
			.getGameTime();
		String builtBy = be.builder()
			.isEmpty() ? "" : CELang.translate("goggles.plate.builder", be.builder())
				.component()
				.getString();
		List<PlateLettering.Line> lines = PlateLettering.lines(name, builtBy, stamped ? figuresLine(be, time) : "",
			stamped ? com.createengines.engine.sim.PlateClass.badge(be.rating()) : "");
		int colour = PlateFinish.textColour(face);
		int figures = be.stale() ? PlateFinish.dimmed(colour, face) : colour;
		int textLight = be.glows() ? LightTexture.FULL_BRIGHT : light;
		// The block of text stays in the middle of the face however many lines it has
		float y = PlateLettering.top(lines.size());
		for (PlateLettering.Line line : lines) {
			drawCentred(ms, buffer, line.text(), y, line.figures() ? figures : colour, textLight, room);
			y += PlateLettering.LINE_PITCH;
		}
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
	private static void enamel(PoseStack ms, Matrix4f turn, MultiBufferSource buffer, CasingPaint face, CasingPaint rim, int mask,
							   int light) {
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
		// The same boxes the model of this part of the plate is made of, so a joined side has no rim to paint
		if (face != CasingPaint.NONE)
			quad(out, pose, sprite, PlateOutline.face(mask), face.tint(), light);
		if (rim != CasingPaint.NONE)
			for (float[] area : PlateOutline.rims(mask))
				quad(out, pose, sprite, area, PlateFinish.rimShade(rim.tint()), light);
		// The edges of the plate and of its rim take the finish too, so no brass shows round a dyed plate
		if (face != CasingPaint.NONE || rim != CasingPaint.NONE) {
			int edge = rim != CasingPaint.NONE ? PlateFinish.rimShade(rim.tint()) : face.tint();
			sides(out, pose, sprite, PlateOutline.plate(mask), edge, light);
			if (rim != CasingPaint.NONE)
				for (float[] area : PlateOutline.rims(mask))
					sides(out, pose, sprite, area, PlateFinish.rimShade(rim.tint()), light);
		}
		ms.popPose();
	}

	/** A box's top face, {x0, y0, z0, x1, y1, z1} in modelled pixels, laid just over it. */
	private static void quad(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite sprite, float[] box, int tint, int light) {
		float y = box[4] / 16 + 0.001f;
		float x0 = box[0] / 16, x1 = box[3] / 16, z0 = box[2] / 16, z1 = box[5] / 16;
		int argb = 0xFF000000 | tint;
		vertex(out, pose, sprite, x0, y, z0, argb, light);
		vertex(out, pose, sprite, x0, y, z1, argb, light);
		vertex(out, pose, sprite, x1, y, z1, argb, light);
		vertex(out, pose, sprite, x1, y, z0, argb, light);
	}

	/** A box's four side faces, laid just outside it; a side on the block's edge is joined to a neighbour and left alone. */
	private static void sides(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite sprite, float[] b, int tint, int light) {
		float e = 0.001f;
		float x0 = b[0] / 16, y0 = b[1] / 16, z0 = b[2] / 16, x1 = b[3] / 16, y1 = b[4] / 16, z1 = b[5] / 16;
		int argb = 0xFF000000 | tint;
		if (b[2] > 0) // north
			side(out, pose, sprite, new float[] { x0, y0, z0 - e, x0, y1, z0 - e, x1, y1, z0 - e, x1, y0, z0 - e }, 0, 0, -1, argb, light);
		if (b[5] < 16) // south
			side(out, pose, sprite, new float[] { x1, y0, z1 + e, x1, y1, z1 + e, x0, y1, z1 + e, x0, y0, z1 + e }, 0, 0, 1, argb, light);
		if (b[0] > 0) // west
			side(out, pose, sprite, new float[] { x0 - e, y0, z1, x0 - e, y1, z1, x0 - e, y1, z0, x0 - e, y0, z0 }, -1, 0, 0, argb, light);
		if (b[3] < 16) // east
			side(out, pose, sprite, new float[] { x1 + e, y0, z0, x1 + e, y1, z0, x1 + e, y1, z1, x1 + e, y0, z1 }, 1, 0, 0, argb, light);
	}

	private static void side(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite sprite, float[] v, float nx, float ny, float nz,
							 int argb, int light) {
		for (int i = 0; i < 12; i += 3)
			out.addVertex(pose.pose(), v[i], v[i + 1], v[i + 2])
				.setColor(argb)
				.setUv(sprite.getU(v[i] + v[i + 2]), sprite.getV(v[i + 1]))
				.setLight(light)
				.setNormal(pose, nx, ny, nz);
	}

	private static void vertex(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite sprite, float x, float y, float z, int argb,
							   int light) {
		out.addVertex(pose.pose(), x, y, z)
			.setColor(argb)
			.setUv(sprite.getU(x), sprite.getV(z))
			.setLight(light)
			.setNormal(pose, 0, 1, 0);
	}

	/**
	 * Widest a line may be on a plate on its own, in text pixels: the width inside the rim; longer lines are shrunk to fit. A
	 * joined plate has a block's worth more for each part across.
	 */
	private static final float ROOM = 74f;

	private void drawCentred(PoseStack ms, MultiBufferSource buffer, String text, float y, int colour, int light, float room) {
		float width = font.width(text);
		float fit = width > room ? room / width : 1f;
		ms.pushPose();
		ms.scale(fit, fit, 1f);
		font.drawInBatch(text, -width / 2f, y / fit, colour, false, ms.last()
			.pose(), buffer, Font.DisplayMode.NORMAL, 0, light);
		ms.popPose();
	}
}
