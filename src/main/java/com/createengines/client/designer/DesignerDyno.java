package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.BenchtopDesigner;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.DesignerRun;
import com.createengines.content.plate.MakerPlateBlockEntity;
import com.createengines.engine.sim.PlateFigures;
import com.createengines.registry.CELang;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * The designer's dynamometer, shown in place of its view: the torque and power curves of the build at the designer's size, over a
 * run pinned earlier to compare them with, and what every size would make side by side.
 */
public final class DesignerDyno {

	private static final int TORQUE = DesignerSkin.BRASS_LIGHT;
	private static final int POWER = 0xFF73CCFF;
	private static final int PINNED_TORQUE = 0xFF8A7A55;
	private static final int PINNED_POWER = 0xFF4A7590;
	private static final int GRID = 0xFF35343A;

	/** The graph's place in the view, from its top. */
	private static final int PLOT_TOP = 12, PLOT_LEFT = 4;
	/** What the view keeps under the graph and above it: the labels and the table of sizes. The graph has the rest. */
	private static final int AROUND_PLOT = 64;

	/** What each designer had pinned, kept until its world is left. */
	private static final Map<BlockPos, DesignerRun> PINS = new HashMap<>();

	private final BlockPos designer;
	private final int x, y, width, height;
	private final int plotHeight;

	DesignerDyno(BlockPos designer, int x, int y, int width, int height) {
		this.designer = designer;
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		plotHeight = height - AROUND_PLOT;
	}

	/** Forgets every pinned run: another world, or another dimension, may have a designer at the same place. */
	public static void clear() {
		PINS.clear();
	}

	private static Component label(String key, Object... args) {
		return CELang.translate("designer.dyno." + key, args)
			.component();
	}

	boolean pinned() {
		return PINS.containsKey(designer);
	}

	/** Pins the run shown, or lets the pinned one go. */
	void pin(DesignerReport report, PackSize size) {
		if (pinned())
			PINS.remove(designer);
		else if (report.run(size.ordinal())
			.figures() != null)
			PINS.put(designer, report.run(size.ordinal()));
	}

	void render(GuiGraphics graphics, Font font, DesignerReport report, PackSize size) {
		DesignerRun run = report.run(size.ordinal());
		DesignerRun pin = PINS.get(designer);
		if (run.figures() == null && pin == null) {
			Component waiting = label(report.packs() && report.fuelled() ? "running" : "nothing");
			graphics.drawWordWrap(font, waiting, x + 8, y + height / 2 - 8, width - 16, DesignerSkin.DIM);
			return;
		}
		graphics.drawString(font, label("torque"), x + PLOT_LEFT, y + 2, TORQUE, false);
		graphics.drawString(font, label("power"), x + PLOT_LEFT + font.width(label("torque")) + 8, y + 2, POWER, false);

		float maxRpm = Math.max(topRpm(run), topRpm(pin));
		float maxTorque = Math.max(topTorque(run), topTorque(pin));
		float maxPower = Math.max(topPower(run), topPower(pin));
		int left = x + PLOT_LEFT, top = y + PLOT_TOP, wide = width - 2 * PLOT_LEFT;
		for (int line = 0; line <= 4; line++)
			graphics.fill(left, top + line * plotHeight / 4, left + wide, top + line * plotHeight / 4 + 1, GRID);
		if (maxRpm > 0) {
			if (pin != null) {
				curve(graphics, pin, false, maxRpm, maxTorque, PINNED_TORQUE);
				curve(graphics, pin, true, maxRpm, maxPower, PINNED_POWER);
			}
			curve(graphics, run, false, maxRpm, maxTorque, TORQUE);
			curve(graphics, run, true, maxRpm, maxPower, POWER);
		}
		Component most = label("rpm", Math.round(maxRpm));
		graphics.drawString(font, most, left + wide - font.width(most), top + plotHeight + 2, DesignerSkin.DIM, false);
		graphics.drawString(font, "0", left, top + plotHeight + 2, DesignerSkin.DIM, false);
		table(graphics, font, report, size);
	}

	/** Every size on a line of its own: its most torque and power, and what it keeps of them worked flat out. */
	private void table(GuiGraphics graphics, Font font, DesignerReport report, PackSize chosen) {
		int[] columns = {x + width * 62 / 198, x + width * 120 / 198, x + width - 6};
		int at = y + PLOT_TOP + plotHeight + 14;
		right(graphics, font, label("torque"), columns[0], at, DesignerSkin.DIM);
		right(graphics, font, label("power"), columns[1], at, DesignerSkin.DIM);
		right(graphics, font, label("held"), columns[2], at, DesignerSkin.DIM);
		for (PackSize size : PackSize.values()) {
			at += 9;
			int colour = size == chosen ? DesignerSkin.TEXT : DesignerSkin.DIM;
			graphics.drawString(font, BenchtopDesigner.sizeName(size), x + PLOT_LEFT, at, colour, false);
			DesignerRun run = report.run(size.ordinal());
			PlateFigures figures = run.figures();
			if (figures == null) {
				right(graphics, font, Component.literal("-"), columns[1], at, colour);
				continue;
			}
			right(graphics, font, Component.literal(MakerPlateBlockEntity.compact(figures.peakTorque())), columns[0], at, colour);
			right(graphics, font, Component.literal(MakerPlateBlockEntity.compact(figures.peakPower())), columns[1], at, colour);
			right(graphics, font, Component.literal(Math.round(run.held() * 100) + "%"), columns[2], at, colour);
		}
	}

	private static void right(GuiGraphics graphics, Font font, Component text, int end, int at, int colour) {
		graphics.drawString(font, text, end - font.width(text), at, colour, false);
	}

	/** A curve, one column of pixels at a time, so that it is a line at any slope. */
	private void curve(GuiGraphics graphics, DesignerRun run, boolean power, float maxRpm, float most, int colour) {
		if (run.rpm().length == 0 || most <= 0)
			return;
		int left = x + PLOT_LEFT, top = y + PLOT_TOP, wide = width - 2 * PLOT_LEFT;
		int before = -1;
		for (int column = 0; column < wide; column++) {
			float value = value(run, maxRpm * column / (wide - 1), power);
			if (value < 0) {
				before = -1;
				continue;
			}
			int at = top + plotHeight - 1 - Math.round(value / most * (plotHeight - 2));
			int from = before < 0 ? at : before;
			graphics.fill(left + column, Math.min(at, from), left + column + 1, Math.max(at, from) + 1, colour);
			before = at;
		}
	}

	/** The torque or power of a run at a speed, between its measured points; -1 off either end of them. */
	static float value(DesignerRun run, float rpm, boolean power) {
		float[] speeds = run.rpm(), torque = run.torque();
		for (int i = 1; i < speeds.length; i++)
			if (rpm >= speeds[i - 1] && rpm <= speeds[i]) {
				float share = (rpm - speeds[i - 1]) / Math.max(1e-6f, speeds[i] - speeds[i - 1]);
				float at = Math.max(0, torque[i - 1] + (torque[i] - torque[i - 1]) * share);
				return power ? at * rpm : at;
			}
		return -1;
	}

	private static float topRpm(@Nullable DesignerRun run) {
		float top = 0;
		if (run != null)
			for (float rpm : run.rpm())
				top = Math.max(top, rpm);
		return top;
	}

	private static float topTorque(@Nullable DesignerRun run) {
		float top = 0;
		if (run != null)
			for (float torque : run.torque())
				top = Math.max(top, torque);
		return top;
	}

	private static float topPower(@Nullable DesignerRun run) {
		float top = 0;
		if (run != null)
			for (int i = 0; i < run.rpm().length; i++)
				top = Math.max(top, run.rpm()[i] * run.torque()[i]);
		return top;
	}

	/** What both curves read under the mouse, or nothing off the graph. */
	List<Component> tooltip(DesignerReport report, PackSize size, double mouseX, double mouseY) {
		List<Component> said = new ArrayList<>();
		int left = x + PLOT_LEFT, top = y + PLOT_TOP, wide = width - 2 * PLOT_LEFT;
		DesignerRun run = report.run(size.ordinal());
		DesignerRun pin = PINS.get(designer);
		float maxRpm = Math.max(topRpm(run), topRpm(pin));
		if (mouseX < left || mouseX >= left + wide || mouseY < top || mouseY >= top + plotHeight || maxRpm <= 0)
			return said;
		float rpm = (float) (maxRpm * (mouseX - left) / (wide - 1));
		said.add(label("rpm", Math.round(rpm)));
		read(said, "now", run, rpm);
		if (pin != null)
			read(said, "pinned", pin, rpm);
		return said;
	}

	private static void read(List<Component> said, String key, DesignerRun run, float rpm) {
		float torque = value(run, rpm, false);
		if (torque >= 0)
			said.add(label(key, MakerPlateBlockEntity.compact(torque), MakerPlateBlockEntity.compact(value(run, rpm, true))));
	}
}
