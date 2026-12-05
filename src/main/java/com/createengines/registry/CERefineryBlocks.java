package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.*;

import com.createengines.content.refinery.CatalystSectionBlock;
import com.createengines.content.refinery.ColumnSectionBlock;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

/** The blocks of the methanol synthesis chain (2.8) that are part of a refining column: the Catalyst Section. */
public final class CERefineryBlocks {

	static {
		REGISTRATE.setCreativeTab(CECreativeTabs.MAIN);
	}

	/**
	 * A Column Section packed with copper-zinc catalyst: part of the column's body, needed by the methanol synthesis route. In the
	 * wear mode it wears with the feed passing through and is re-packed with zinc ingots.
	 */
	public static final BlockEntry<CatalystSectionBlock> CATALYST_SECTION =
		REGISTRATE.block("catalyst_section", CatalystSectionBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> p.mapColor(MapColor.COLOR_ORANGE)
				.noOcclusion())
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> {
				// The body lit or dark and an arm for each lean, in the plate of the bed's wear: fresh copper to a spent grey
				var parts = p.getMultipartBuilder(c.get());
				for (int wear = 0; wear <= CatalystSectionBlock.SPENT; wear++) {
					String suffix = wear == 0 ? "" : "_w" + wear;
					for (boolean active : new boolean[] {false, true})
						parts.part()
							.modelFile(p.models()
								.getExistingFile(p.modLoc("block/catalyst_section/" + (active ? "active" : "block") + suffix)))
							.addModel()
							.condition(ColumnSectionBlock.ACTIVE, active)
							.condition(CatalystSectionBlock.WEAR, wear)
							.end();
					for (ColumnSectionBlock.Lean lean : ColumnSectionBlock.Lean.values()) {
						if (lean.direction() == null)
							continue;
						parts.part()
							.modelFile(p.models()
								.getExistingFile(p.modLoc("block/catalyst_section/wedge" + suffix)))
							.rotationY(southTurn(lean.direction()))
							.addModel()
							.condition(ColumnSectionBlock.LEAN_UP, lean)
							.condition(CatalystSectionBlock.WEAR, wear)
							.end();
						parts.part()
							.modelFile(p.models()
								.getExistingFile(p.modLoc("block/catalyst_section/brace" + suffix)))
							.rotationY(southTurn(lean.direction()
								.getOpposite()))
							.addModel()
							.condition(ColumnSectionBlock.LEAN_DOWN, lean)
							.condition(CatalystSectionBlock.WEAR, wear)
							.end();
					}
				}
			})
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static void register() {
	}

	private CERefineryBlocks() {
	}
}
