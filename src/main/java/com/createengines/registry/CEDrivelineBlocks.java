package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.part;

import com.createengines.content.differential.CenterDifferentialBlock;
import com.createengines.content.differential.DifferentialBlock;
import com.createengines.content.differential.SummingDifferentialBlock;
import com.createengines.content.differential.TorsenDifferentialBlock;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.core.Direction;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;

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

	public static final BlockEntry<CenterDifferentialBlock> CENTER_DIFFERENTIAL =
		REGISTRATE.block("center_differential", CenterDifferentialBlock::new)
			.initialProperties(SharedProperties::stone)
			.properties(p -> part(p)
				.mapColor(MapColor.PODZOL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> p.getVariantBuilder(c.get())
				// The casing is the same on all four sides of the drive, so only the input face turns it
				.forAllStatesExcept(state -> {
					Direction in = state.getValue(CenterDifferentialBlock.FACING);
					return ConfiguredModel.builder()
						.modelFile(AssetLookup.partialBaseModel(c, p))
						.rotationX(in == Direction.UP ? 90 : in == Direction.DOWN ? 270 : 0)
						.rotationY(in.getAxis().isVertical() ? 0 : (int) in.toYRot())
						.build();
				}, CenterDifferentialBlock.AXIS_ALONG_FIRST_COORDINATE, CenterDifferentialBlock.FLIPPED))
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
