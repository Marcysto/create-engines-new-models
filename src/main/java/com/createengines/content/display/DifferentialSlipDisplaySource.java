package com.createengines.content.display;

import com.createengines.content.differential.DifferentialBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;

/**
 * A Display Link set against a differential with two outputs: how far the sides differ, as a share of the input speed (full
 * from a whole input speed up, as the comparator reads it), as a percentage or a progress bar.
 */
public class DifferentialSlipDisplaySource extends EngineFillDisplaySource {

	@Override
	protected Float getProgress(DisplayLinkContext context) {
		if (!(context.getSourceBlockEntity() instanceof DifferentialBlockEntity diff))
			return 0f;
		DifferentialBlockEntity.Shares shares = diff.shares();
		return (float) Math.min(1, Math.abs(shares.left() - shares.right()));
	}
}
