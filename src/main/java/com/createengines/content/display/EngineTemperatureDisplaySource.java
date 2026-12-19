package com.createengines.content.display;

import java.util.List;

import com.createengines.config.Temperatures;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.Thermal;
import com.createengines.registry.CELang;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The block's temperature: as a number, in the unit the link is set to (Celsius unless changed, so links made before the choice
 * existed read as they did); as a progress bar, how warm it is against a warm engine, full from there up,
 * as the bar always was.
 */
public class EngineTemperatureDisplaySource extends EngineFillDisplaySource {

	/** The link's saved choice of unit: 0 Celsius (also when the key is missing), 1 Fahrenheit. */
	public static final String UNIT_KEY = "TemperatureUnit";

	@Override
	protected Float getProgress(DisplayLinkContext context) {
		EngineSummary engine = EngineReadout.summary(context);
		EngineReadout.noteDisplayed(context, engine);
		if (engine == null)
			return 0f;
		return progressBarActive(context) ? EngineReadout.warmth(engine) : engine.temperature();
	}

	@Override
	public void initConfigurationWidgets(DisplayLinkContext context, ModularGuiLineBuilder builder, boolean isFirstLine) {
		super.initConfigurationWidgets(context, builder, isFirstLine);
		if (isFirstLine)
			return;
		builder.addSelectionScrollInput(125, 55, (input, label) -> input
			// Unit symbols, the same in every language, in the order of the saved choice
			.forOptions(List.of(Component.literal("°C"), Component.literal("°F")))
			.titled(CELang.translate("display_source.temperature_unit")
				.component()),
			UNIT_KEY);
	}

	@Override
	protected MutableComponent formatNumeric(DisplayLinkContext context, Float temperature) {
		Temperatures.Unit unit = Temperatures.unitOf(context.sourceConfig()
			.getInt(UNIT_KEY));
		return Component.literal(Temperatures.format(Thermal.degrees(temperature), unit));
	}
}
