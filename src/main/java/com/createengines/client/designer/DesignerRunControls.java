package com.createengines.client.designer;

import org.jetbrains.annotations.Nullable;

import com.createengines.config.Temperatures;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackVoiceCrank;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.DesignerTrialState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.Thermal;
import com.createengines.registry.CELang;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The test run's controls, over the bottom of the designer's view: a throttle and a load to drag, and how the engine turns under
 * them. The server runs the engine; this asks for it, and gives it its voice.
 */
final class DesignerRunControls {

	/** Ticks between asks while nothing is touched, well within the server's patience. */
	private static final int ASK_EVERY = 10;
	private static final int PAD = 3, ROW = 11, NAME = 50, VALUE = 28;
	private static final int HEIGHT = 3 * ROW + PAD;

	private final int container;
	private final int x, y, width;
	private float throttle = 0.3f, load;
	/** The slider held, or -1. */
	private int held = -1;
	private boolean moved;
	private int since = ASK_EVERY;
	private @Nullable PackVoiceCrank voice;
	private float shaft;

	/** @param before the controls these take over from when the window changes size: their settings, and the voice that is sounding */
	DesignerRunControls(int container, int x, int bottom, int width, @Nullable DesignerRunControls before) {
		this.container = container;
		this.x = x;
		this.y = bottom - HEIGHT;
		this.width = width;
		if (before == null)
			return;
		throttle = before.throttle;
		load = before.load;
		shaft = before.shaft;
		since = before.since;
		// Made afresh, the old voice would be left with no one to silence it, and would sound on after the designer is closed
		voice = before.voice;
	}

	private static Component label(String key, Object... args) {
		return CELang.translate("designer.run." + key, args)
			.component();
	}

	/** How fast the shaft of the engine on trial turns, rotations a minute; 0 with none running. */
	float shaft() {
		return DesignerTrialState.latest(container) == null ? 0 : shaft;
	}

	boolean holds(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + HEIGHT;
	}

	boolean press(double mouseX, double mouseY) {
		if (!holds(mouseX, mouseY))
			return false;
		int row = (int) (mouseY - y - 2) / ROW;
		held = row == 0 || row == 1 ? row : -1;
		drag(mouseX);
		return true;
	}

	boolean drag(double mouseX) {
		if (held < 0)
			return false;
		int left = x + NAME, wide = width - NAME - VALUE;
		float set = (float) Math.max(0, Math.min(1, (mouseX - left) / (wide - 1)));
		moved |= set != (held == 0 ? throttle : load);
		if (held == 0)
			throttle = set;
		else
			load = set;
		return true;
	}

	void release() {
		held = -1;
	}

	/** One client tick with the run shown: asks for it to go on, and sounds what was last heard of it. */
	void tick(Level level, BlockPos designer, PackSize size, DesignerReport report) {
		if (!report.packs() || !report.fuelled()) {
			silence();
			return;
		}
		if (moved || ++since >= ASK_EVERY) {
			PacketDistributor.sendToServer(DesignerAction.tryOut(container, true, throttle, load));
			moved = false;
			since = 0;
		}
		DesignerTrialState state = DesignerTrialState.latest(container);
		if (state == null) {
			silence();
			return;
		}
		shaft = state.shaft();
		EngineSummary summary = EngineSummary.read(state.engine());
		voice = PackVoiceCrank.speak(level, designer, summary, size, shaft, voice);
	}

	private void silence() {
		if (voice != null)
			voice.silence();
		voice = null;
	}

	/** The run is no longer shown: stops it. */
	void stop() {
		silence();
		PacketDistributor.sendToServer(DesignerAction.tryOut(container, false, 0, 0));
		DesignerTrialState.forget();
		since = ASK_EVERY;
		held = -1;
	}

	void render(GuiGraphics graphics, Font font, DesignerReport report) {
		graphics.fill(x, y, x + width, y + HEIGHT, 0xD0141216);
		slider(graphics, font, 0, "throttle", throttle);
		slider(graphics, font, 1, "load", load);
		DesignerTrialState state = DesignerTrialState.latest(container);
		Component said;
		int colour = DesignerSkin.TEXT;
		if (!report.packs() || !report.fuelled()) {
			said = label("needs");
			colour = DesignerSkin.DIM;
		} else if (state == null) {
			said = label("starting");
			colour = DesignerSkin.DIM;
		} else {
			EngineSummary summary = EngineSummary.read(state.engine());
			said = summary.state()
				.turning() ? label("turning", Math.round(state.shaft()), Temperatures.format(Thermal.degrees(summary.temperature()))) : label("stalled");
			if (summary.temperature() >= Thermal.OVERHEATING || !summary.state()
				.turning())
				colour = DesignerSkin.WARN;
		}
		DesignerSkin.cut(graphics, font, said, x + PAD, y + 2 * ROW + 3, width - 2 * PAD, colour);
	}

	private void slider(GuiGraphics graphics, Font font, int row, String name, float value) {
		int top = y + 2 + row * ROW, left = x + NAME, wide = width - NAME - VALUE;
		DesignerSkin.cut(graphics, font, label(name), x + PAD, top + 1, NAME - 2 * PAD, DesignerSkin.DIM);
		graphics.fill(left, top + 3, left + wide, top + 6, 0xFF57514A);
		int at = left + Math.round(value * (wide - 1));
		graphics.fill(left, top + 3, at, top + 6, DesignerSkin.BRASS_DARK);
		graphics.fill(at - 2, top, at + 2, top + 9, DesignerSkin.BRASS_LIGHT);
		String percent = Math.round(value * 100) + "%";
		graphics.drawString(font, percent, x + width - PAD - font.width(percent), top + 1, DesignerSkin.TEXT, false);
	}
}
