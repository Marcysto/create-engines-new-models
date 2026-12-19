package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.*;

import com.createengines.content.crankshaft.CrankThrowBlock;
import com.createengines.engine.sim.CrankType;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

/** The Crank Throws that are a choice; the standard one is {@link CEBlocks#CRANK_THROW}. */
public final class CECrankBlocks {

	static {
		REGISTRATE.setCreativeTab(CECreativeTabs.MAIN);
	}

	/** A lightweight throw: less to swing, and it twists sooner. */
	public static final BlockEntry<CrankThrowBlock> LIGHT_CRANK_THROW = REGISTRATE.block("light_crank_throw",
		p -> new CrankThrowBlock(p, CrankType.LIGHT))
		.transform(CEBlockstates::engineReadouts)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> part(p)
			.mapColor(MapColor.METAL))
		.transform(TagGen.pickaxeOnly())
		.transform(CEBlockstates::casedShaftPart)
			.blockstate((c, p) -> axisIgnoringPaint(c, p, s -> shaftModel(c, p, s)))
		.item()
		.transform(ModelGen.customItemModel())
		.register();

	/** A heavy-duty throw: more to swing, and a long line of them stays stiff. */
	public static final BlockEntry<CrankThrowBlock> HEAVY_CRANK_THROW = REGISTRATE.block("heavy_crank_throw",
		p -> new CrankThrowBlock(p, CrankType.HEAVY))
		.transform(CEBlockstates::engineReadouts)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> part(p)
			.mapColor(MapColor.METAL))
		.transform(TagGen.pickaxeOnly())
		.transform(CEBlockstates::casedShaftPart)
			.blockstate((c, p) -> axisIgnoringPaint(c, p, s -> shaftModel(c, p, s)))
		.item()
		.transform(ModelGen.customItemModel())
		.register();

	/** A balanced throw: counterweights cancel part of its cylinders' ripple without the mass of a flywheel. */
	public static final BlockEntry<CrankThrowBlock> BALANCED_CRANK_THROW = REGISTRATE.block("balanced_crank_throw",
		p -> new CrankThrowBlock(p, CrankType.BALANCED))
		.transform(CEBlockstates::engineReadouts)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> part(p)
			.mapColor(MapColor.METAL))
		.transform(TagGen.pickaxeOnly())
		.transform(CEBlockstates::casedShaftPart)
			.blockstate((c, p) -> axisIgnoringPaint(c, p, s -> shaftModel(c, p, s)))
		.item()
		.transform(ModelGen.customItemModel())
		.register();

	public static void register() {
	}

	private CECrankBlocks() {
	}
}
