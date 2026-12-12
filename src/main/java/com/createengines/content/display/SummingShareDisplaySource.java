package com.createengines.content.display;

import com.createengines.content.differential.SummingDifferentialBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;

import net.minecraft.core.Direction;

/**
 * A Display Link set against a Summing Differential: the share of the output's torque one of its two engines carries (0 when
 * the overrun clutch has dropped it), as a percentage or a progress bar, so a dashboard can show who is working.
 */
public class SummingShareDisplaySource extends EngineFillDisplaySource {

	private final Direction.AxisDirection side;

	public SummingShareDisplaySource(Direction.AxisDirection side) {
		this.side = side;
	}

	@Override
	protected Float getProgress(DisplayLinkContext context) {
		return context.getSourceBlockEntity() instanceof SummingDifferentialBlockEntity diff ? diff.shareShown(side) : 0f;
	}
}
