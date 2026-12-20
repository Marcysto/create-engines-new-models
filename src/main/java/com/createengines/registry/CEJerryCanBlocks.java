package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.content.jerrycan.JerryCanBlock;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

/** The jerry can set down in the world. Its item is {@link CEItems#JERRY_CAN}. */
public final class CEJerryCanBlocks {

	/** A jerry can set down: it keeps its fuel, drops as a can with the same fuel, and is a tank to pipes and buckets. */
	public static final BlockEntry<JerryCanBlock> JERRY_CAN = REGISTRATE.block("jerry_can", JerryCanBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_RED)
			.noOcclusion()
			.forceSolidOn())
		.transform(TagGen.pickaxeOnly())
		.blockstate(CEBlockstates::jerryCanBlockstate)
		.loot(CEBlockstates::keepsCanFluid)
		.register();

	public static void register() {
	}

	private CEJerryCanBlocks() {
	}
}
