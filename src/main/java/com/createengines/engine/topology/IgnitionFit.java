package com.createengines.engine.topology;

import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.rotor.RotorHousingBlockEntity;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a head or a rotor housing has fitted to light its charge. A Plasma Injection System and a coil both need the plug flag, and
 * they exclude each other: a state with one without what it sits on (only a command makes it) counts for nothing.
 *
 * @param sparkPlug a spark plug, or a plasma system in its place
 * @param coil      a high-energy coil on a spark plug
 * @param plasma    what is in the plug's place is a Plasma Injection System
 */
record IgnitionFit(boolean sparkPlug, boolean coil, boolean plasma) {

	static final IgnitionFit NONE = new IgnitionFit(false, false, false);

	static IgnitionFit head(BlockState head) {
		boolean plug = head.getValue(CylinderHeadBlock.HAS_SPARK_PLUG);
		boolean plasma = plug && head.getValue(CylinderHeadBlock.PLASMA);
		return new IgnitionFit(plug, plug && !plasma && head.getValue(CylinderHeadBlock.HAS_COIL), plasma);
	}

	static IgnitionFit rotor(BlockState state, BlockEntity entity) {
		boolean plug = state.getValue(RotorHousingBlock.HAS_SPARK_PLUG);
		boolean plasma = plug && entity instanceof RotorHousingBlockEntity housing && housing.hasPlasma();
		return new IgnitionFit(plug, plug && !plasma && state.getValue(RotorHousingBlock.HAS_COIL), plasma);
	}
}
