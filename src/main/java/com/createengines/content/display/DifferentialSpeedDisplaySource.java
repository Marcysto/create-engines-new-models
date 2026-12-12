package com.createengines.content.display;

import com.createengines.content.differential.DifferentialBlockEntity;
import com.createengines.registry.CELang;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.NumericSingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.MutableComponent;

/** A Display Link set against a differential with two outputs: the speed of one side in RPM, for a nixie tube or a board. */
public class DifferentialSpeedDisplaySource extends NumericSingleLineDisplaySource {

	private final Direction.AxisDirection side;

	public DifferentialSpeedDisplaySource(Direction.AxisDirection side) {
		this.side = side;
	}

	@Override
	protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
		int rpm = 0;
		if (context.getSourceBlockEntity() instanceof DifferentialBlockEntity diff) {
			DifferentialBlockEntity.Shares shares = diff.shares();
			rpm = (int) Math.round(Math.abs(diff.getSpeed())
				* (side == Direction.AxisDirection.NEGATIVE ? shares.left() : shares.right()));
		}
		return CELang.translate("display.engine.speed", rpm)
			.component();
	}

	@Override
	protected boolean allowsLabeling(DisplayLinkContext context) {
		return true;
	}

	@Override
	public int getPassiveRefreshTicks() {
		return EngineReadout.REFRESH_TICKS;
	}
}
