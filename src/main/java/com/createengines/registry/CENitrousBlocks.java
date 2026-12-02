package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.*;

import com.createengines.content.condenser.CompressionCondenserBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlock;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

/** The blocks of nitrous oxide (2.7): the Nitrous Vaporiser and the Compression Condenser. The liquid itself is in {@link CEFluids}. */
public final class CENitrousBlocks {

	static {
		REGISTRATE.setCreativeTab(CECreativeTabs.MAIN);
	}

	/** Boils liquid nitrous oxide into the intake air while a redstone signal switches it on. */
	public static final BlockEntry<NitrousVaporiserBlock> NITROUS_VAPORISER =
		REGISTRATE.block("nitrous_vaporiser", NitrousVaporiserBlock::new)
			.initialProperties(SharedProperties::copperMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.METAL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.axisBlock(c, p, s -> AssetLookup.partialBaseModel(c, p)))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	/** Compresses the gas a refining column drives off nitre solution into liquid nitrous oxide, on a shaft, at a cost in stress. */
	public static final BlockEntry<CompressionCondenserBlock> COMPRESSION_CONDENSER =
		REGISTRATE.block("compression_condenser", CompressionCondenserBlock::new)
			.initialProperties(SharedProperties::copperMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.METAL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.axisBlock(c, p, s -> AssetLookup.partialBaseModel(c, p)))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static void register() {
	}

	private CENitrousBlocks() {
	}
}
