package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.*;

import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderItem;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

/** The two-stroke's cylinders: a Cylinder or a Precision Cylinder with intake ports sawn in its barrel. */
public final class CETwoStrokeBlocks {

	static {
		REGISTRATE.setCreativeTab(CECreativeTabs.MAIN);
	}

	/** A Cylinder with intake ports sawn in its barrel: a two-stroke's, firing every turn. */
	public static final BlockEntry<CylinderBlock> PORTED_CYLINDER =
		REGISTRATE.block("ported_cylinder", p -> new CylinderBlock(p, false, true))
			.transform(CEBlockstates::casedPart)
			.loot(CEBlockstates::keepsWear)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.METAL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> directionalIgnoringPaint(c, p,
				s -> cylinderModel(c, p, s)))
			.item(CylinderItem::new)
			.transform(ModelGen.customItemModel())
			.register();

	/** The Precision Cylinder's two-stroke, ported the same way. */
	public static final BlockEntry<CylinderBlock> PRECISION_PORTED_CYLINDER =
		REGISTRATE.block("precision_ported_cylinder", p -> new CylinderBlock(p, true, true))
			.transform(CEBlockstates::casedPart)
			.loot(CEBlockstates::keepsWear)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.GOLD))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> directionalIgnoringPaint(c, p,
				s -> cylinderModel(c, p, s)))
			.item(CylinderItem::new)
			.transform(ModelGen.customItemModel())
			.register();

	public static void register() {
	}

	private CETwoStrokeBlocks() {
	}
}
