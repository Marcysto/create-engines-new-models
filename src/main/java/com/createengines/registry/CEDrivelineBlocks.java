package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.part;

import com.createengines.content.differential.CentreDifferentialBlock;
import com.createengines.content.differential.DifferentialBlock;
import com.createengines.content.differential.SteeringDifferentialBlock;
import com.createengines.content.differential.SummingDifferentialBlock;
import com.createengines.content.differential.TorsenDifferentialBlock;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

/** The blocks that carry an engine's drive to its loads: the differentials. */
public final class CEDrivelineBlocks {

	static {
		REGISTRATE.setCreativeTab(CECreativeTabs.MAIN);
	}

	public static final BlockEntry<DifferentialBlock> DIFFERENTIAL =
		REGISTRATE.block("differential", DifferentialBlock::new)
			.initialProperties(SharedProperties::stone)
			.properties(p -> part(p)
				.mapColor(MapColor.PODZOL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.directionalAxisBlock(c, p, (s, vertical) -> AssetLookup.partialBaseModel(c, p)))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SLIP))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SPEED_A))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SPEED_B))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static final BlockEntry<SummingDifferentialBlock> SUMMING_DIFFERENTIAL =
		REGISTRATE.block("summing_differential", SummingDifferentialBlock::new)
			.initialProperties(SharedProperties::stone)
			.properties(p -> part(p)
				.mapColor(MapColor.PODZOL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.directionalAxisBlock(c, p, (s, vertical) -> AssetLookup.partialBaseModel(c, p)))
				.transform(DisplaySource.displaySource(CEDisplaySources.SUMMING_SHARE_A))
				.transform(DisplaySource.displaySource(CEDisplaySources.SUMMING_SHARE_B))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static final BlockEntry<TorsenDifferentialBlock> TORSEN_DIFFERENTIAL =
		REGISTRATE.block("torsen_differential", TorsenDifferentialBlock::new)
			.initialProperties(SharedProperties::stone)
			.properties(p -> part(p)
				.mapColor(MapColor.PODZOL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.directionalAxisBlock(c, p, (s, vertical) -> AssetLookup.partialBaseModel(c, p)))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SLIP))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SPEED_A))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SPEED_B))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static final BlockEntry<CentreDifferentialBlock> CENTRE_DIFFERENTIAL =
		REGISTRATE.block("centre_differential", CentreDifferentialBlock::new)
			.initialProperties(SharedProperties::stone)
			.properties(p -> part(p)
				.mapColor(MapColor.PODZOL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.directionalAxisBlock(c, p, (s, vertical) -> AssetLookup.partialBaseModel(c, p)))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SLIP))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SPEED_A))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SPEED_B))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static final BlockEntry<SteeringDifferentialBlock> STEERING_DIFFERENTIAL =
		REGISTRATE.block("steering_differential", SteeringDifferentialBlock::new)
			.initialProperties(SharedProperties::stone)
			.properties(p -> part(p)
				.mapColor(MapColor.PODZOL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.directionalAxisBlock(c, p, (s, vertical) -> AssetLookup.partialBaseModel(c, p)))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SLIP))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SPEED_A))
				.transform(DisplaySource.displaySource(CEDisplaySources.DIFFERENTIAL_SPEED_B))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static void register() {
	}

	private CEDrivelineBlocks() {
	}
}
