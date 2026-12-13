package com.createengines.client.smoke;

import java.util.Locale;

import org.joml.Matrix4f;

import com.createengines.client.GoggleOverlayLayout;
import com.createengines.client.VisualSmokeTest;
import com.createengines.smoke.SmokeReport;
import com.simibubi.create.AllItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The goggle readout as it is really drawn: the player puts goggles on, sneaks and looks at a running engine's crankshaft on
 * the largest GUI scale the window takes, and the box Create draws is measured where it lands on the screen. A readout that
 * tall only fits because {@code GoggleOverlayMixin} shrinks it, and each of its injectors may quietly not apply to a Create
 * version ({@code require = 0}), which nothing but the drawn box shows.
 */
final class GoggleFitAudit {

	/** A sneaking player's eyes above their feet. */
	private static final double SNEAKING_EYES = 1.27;
	/** Air bubbles start this far above the bottom of the screen, the highest of the status bars. */
	private static final int STATUS_BARS = 49;

	private static boolean listening;
	private static int oldScale;
	private static float left, top, right, bottom, scale;
	private static boolean drawn;

	private GoggleFitAudit() {
	}

	/** One tick of the check on the block at {@code target}; true when it is done. */
	static boolean step(SmokeReport report, int t, BlockPos target) {
		Minecraft minecraft = Minecraft.getInstance();
		if (t == 0) {
			if (!listening) {
				listening = true;
				NeoForge.EVENT_BUS.addListener(GoggleFitAudit::onBox);
			}
			oldScale = minecraft.options.guiScale()
				.get();
			minecraft.options.guiScale()
				.set(0);
			minecraft.resizeDisplay();
			minecraft.options.hideGui = false;
			minecraft.options.keyShift.setDown(true);
			wear(new ItemStack(AllItems.GOGGLES.get()));
		}
		if (t == 5 && !lookAt(target)) {
			report.fail("gui", "the goggle readout stays on the screen", "no clear view of the block at " + target.toShortString());
			restore();
			return true;
		}
		if (t == 40)
			drawn = false;
		if (t < 45)
			return false;
		judge(report);
		restore();
		return true;
	}

	private static void judge(SmokeReport report) {
		var window = Minecraft.getInstance()
			.getWindow();
		int width = window.getGuiScaledWidth();
		int height = window.getGuiScaledHeight();
		int lines = GoggleOverlayLayout.lines.size();
		report.check("gui", "goggles looking at an engine draw its readout", drawn,
			"no readout was drawn; the player is looking at " + Minecraft.getInstance().hitResult.getLocation());
		if (!drawn)
			return;
		report.metric("goggle readout lines", lines, "");
		float expected = GoggleOverlayLayout.fitScale(height, lines);
		report.check("gui", "the engine's readout is tall enough to need shrinking", expected < 1f,
			lines + " lines fit a screen " + height + " high at full size, so the shrinking was not tried");
		report.check("gui", "a tall goggle readout is drawn smaller", Math.abs(scale - expected) < 0.01f,
			lines + " lines on a screen " + height + " high are drawn at " + scale + ", not " + expected);
		String box = String.format(Locale.ROOT, "drawn from %.0f,%.0f to %.0f,%.0f on a %d by %d screen", left, top, right,
			bottom, width, height);
		report.check("gui", "the goggle readout stays on the screen", left >= 0 && top >= 0 && right <= width && bottom <= height,
			box);
		// Past the smallest scale a readout is allowed to run under the bars, rather than be drawn too small to read
		if (expected > GoggleOverlayLayout.MIN_SCALE)
			report.check("gui", "the goggle readout clears the status bars", bottom <= height - STATUS_BARS, box);
		else
			report.metric("goggle readout bottom, above the screen's", height - bottom, "px");
	}

	/** Where the box of the frame being drawn lands: its place in the readout's own units, through the pose it is drawn with. */
	private static void onBox(RenderTooltipEvent.Color event) {
		int textWidth = 0;
		for (ClientTooltipComponent line : event.getComponents())
			textWidth = Math.max(textWidth, line.getWidth(event.getFont()));
		int textHeight = GoggleOverlayLayout.heightOf(event.getComponents()
			.size());
		Matrix4f pose = event.getGraphics()
			.pose()
			.last()
			.pose();
		scale = pose.m00();
		left = (event.getX() - 4) * pose.m00() + pose.m30();
		top = (event.getY() - 4) * pose.m11() + pose.m31();
		right = (event.getX() + textWidth + 4) * pose.m00() + pose.m30();
		bottom = (event.getY() + textHeight + 4) * pose.m11() + pose.m31();
		drawn = true;
	}

	/** Stands the sneaking player where the block is the first thing in front of their eyes. False if nowhere near is clear. */
	private static boolean lookAt(BlockPos target) {
		Minecraft minecraft = Minecraft.getInstance();
		Vec3 centre = Vec3.atCenterOf(target);
		// Feet on a whole height, so the player stands on the barrier exactly where the view was tried from
		for (int up : new int[] { 0, 1, 2 })
			for (double across : new double[] { 0, 1, -1 })
				for (double[] side : new double[][] { { 0, -3 }, { 0, 3 }, { -3, 0 }, { 3, 0 } }) {
					Vec3 eyes = new Vec3(centre.x + (side[0] == 0 ? across : side[0]), target.getY() - 1 + up + SNEAKING_EYES,
						centre.z + (side[1] == 0 ? across : side[1]));
					BlockHitResult hit = minecraft.level.clip(new ClipContext(eyes, centre, ClipContext.Block.OUTLINE,
						ClipContext.Fluid.NONE, minecraft.player));
					if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos()
						.equals(target) || !minecraft.level.getBlockState(BlockPos.containing(eyes))
							.isAir())
						continue;
					stand(eyes, centre);
					return true;
				}
		return false;
	}

	private static void stand(Vec3 eyes, Vec3 at) {
		Vec3 way = at.subtract(eyes);
		double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
		double pitch = Math.toDegrees(-Math.atan2(way.y, Math.sqrt(way.x * way.x + way.z * way.z)));
		int feet = (int) Math.round(eyes.y - SNEAKING_EYES);
		VisualSmokeTest.server(server -> {
			// a barrier under the feet, clear of the line of sight, so the player does not fall while being measured
			BlockPos under = BlockPos.containing(eyes.x, feet - 1.0, eyes.z);
			if (server.overworld()
				.getBlockState(under)
				.isAir())
				VisualSmokeTest.command(server, String.format(Locale.ROOT, "setblock %d %d %d minecraft:barrier", under.getX(),
					under.getY(), under.getZ()));
			VisualSmokeTest.command(server,
				String.format(Locale.ROOT, "tp @a %.2f %d %.2f %.1f %.1f", eyes.x, feet, eyes.z, yaw, pitch));
		});
	}

	private static void wear(ItemStack stack) {
		VisualSmokeTest.server(server -> server.getPlayerList()
			.getPlayers()
			.get(0)
			.setItemSlot(EquipmentSlot.HEAD, stack));
	}

	private static void restore() {
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.options.keyShift.setDown(false);
		minecraft.options.hideGui = true;
		minecraft.options.guiScale()
			.set(oldScale);
		minecraft.resizeDisplay();
		wear(ItemStack.EMPTY);
	}
}
