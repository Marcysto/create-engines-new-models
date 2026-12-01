package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.*;

import com.createengines.content.camshaft.CompressionBrakeBlock;
import com.createengines.content.exhaust.ExhaustBrakeBlock;
import com.createengines.content.governor.VariableGovernorBlock;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.MapColor;

/** The blocks that command an engine from outside: the Variable Governor and the brakes. */
public final class CEControlBlocks {

	static {
		REGISTRATE.setCreativeTab(CECreativeTabs.MAIN);
	}

	public static final BlockEntry<VariableGovernorBlock> VARIABLE_GOVERNOR =
		REGISTRATE.block("variable_governor", VariableGovernorBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.GOLD))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.simpleBlock(c, p, s -> AssetLookup.partialBaseModel(c, p)))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	/** What a Compression Brake is made from: the little rocker that lifts the exhaust valve off its seat. */
	public static final ItemEntry<Item> BRAKE_ROCKER = REGISTRATE.item("brake_rocker", Item::new)
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/compression_brake/rocker_item")))
		.register();

	public static final BlockEntry<CompressionBrakeBlock> COMPRESSION_BRAKE =
		REGISTRATE.block("compression_brake", CompressionBrakeBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.METAL))
			.transform(TagGen.pickaxeOnly())
			.transform(CEBlockstates::casedShaftPart)
			.blockstate((c, p) -> axisIgnoringPaint(c, p, s -> shaftModel(c, p, s)))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	/** What an Exhaust Brake is made from: a plate on a spindle that shuts across a pipe. */
	public static final ItemEntry<Item> BUTTERFLY_VALVE = REGISTRATE.item("butterfly_valve", Item::new)
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/exhaust_brake/butterfly_item")))
		.register();

	public static final BlockEntry<ExhaustBrakeBlock> EXHAUST_BRAKE =
		REGISTRATE.block("exhaust_brake", ExhaustBrakeBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.COLOR_GRAY))
			.transform(TagGen.pickaxeOnly())
			.blockstate(CEBlockstates::pipeBlockstate)
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static void register() {
	}

	private CEControlBlocks() {
	}
}
