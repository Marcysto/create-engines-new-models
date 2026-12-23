package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.*;

import com.createengines.content.pack.PackedEngineBlock;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

/**
 * The blocks of the benchtop designer (3.0, docs/ROADMAP-3.0.md). The Packed Engine is in the creative tab last, empty: nothing
 * else makes one until the bench does, and one with no design does nothing. Its item carries the design, so breaking a pack loses nothing.
 */
public final class CEPackBlocks {

	/** A design running at a fraction of its size, with its shaft on the face it points at. */
	public static final BlockEntry<PackedEngineBlock> PACKED_ENGINE =
		REGISTRATE.block("packed_engine", PackedEngineBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.METAL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.directionalBlockIgnoresWaterlogged(c, p, s -> AssetLookup.partialBaseModel(c, p)))
			.loot(CEBlockstates::keepsDesign)
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static void register() {
	}

	private CEPackBlocks() {
	}
}
