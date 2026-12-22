package com.createengines.compat.copycats;

import java.util.Map;

import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.multistate.IMultiStateCopycatBlockEntity;
import com.createengines.content.CasingPaint;
import com.createengines.content.EngineCasingBlock;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The only class that names Copycats+ types; reach it through {@link CopycatsPlusCompat}. */
final class CopycatsPlusBridge {

	private CopycatsPlusBridge() {
	}

	static boolean paint(BlockEntity be, CasingPaint paint, boolean apply) {
		if (be instanceof IMultiStateCopycatBlockEntity multi) {
			boolean changed = false;
			for (Map.Entry<String, BlockState> part : Map.copyOf(multi.getMaterialItemStorage()
				.getMaterialMap())
				.entrySet()) {
				if (!differs(part.getValue(), paint))
					continue;
				changed = true;
				if (apply)
					multi.setMaterial(part.getKey(), part.getValue()
						.setValue(EngineCasingBlock.PAINT, paint));
			}
			return changed;
		}
		if (be instanceof ICopycatBlockEntity copycat) {
			BlockState material = copycat.getMaterial();
			if (!differs(material, paint))
				return false;
			if (apply)
				copycat.setMaterial(material.setValue(EngineCasingBlock.PAINT, paint));
			return true;
		}
		return false;
	}

	private static boolean differs(BlockState material, CasingPaint paint) {
		return material.hasProperty(EngineCasingBlock.PAINT) && material.getValue(EngineCasingBlock.PAINT) != paint;
	}
}
