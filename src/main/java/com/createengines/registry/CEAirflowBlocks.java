package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.*;

import com.createengines.content.airflow.ExhaustManifoldBlock;
import com.createengines.content.airflow.PlainManifoldBlock;
import com.createengines.content.airflow.PortKind;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.MapColor;

/**
 * The Hi-flow Intake and Exhaust Manifolds (2.8): drop-in wide pipes that carry more air at high speed
 * ({@link com.createengines.engine.sim.PipeBore}), and what they are part way through their assembly.
 */
public final class CEAirflowBlocks {

	static {
		REGISTRATE.setCreativeTab(CECreativeTabs.MAIN);
	}

	public static final BlockEntry<PlainManifoldBlock> HI_FLOW_INTAKE_MANIFOLD =
		REGISTRATE.block("hi_flow_intake_manifold", p -> new PlainManifoldBlock(p, PortKind.INTAKE, true))
			.lang("Hi-flow Intake Manifold")
			.transform(CEBlockstates::casedPart)
			.initialProperties(SharedProperties::copperMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.GOLD))
			.transform(TagGen.pickaxeOnly())
			.blockstate(CEBlockstates::pipeBlockstate)
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static final BlockEntry<ExhaustManifoldBlock> HI_FLOW_EXHAUST_MANIFOLD =
		REGISTRATE.block("hi_flow_exhaust_manifold", p -> new ExhaustManifoldBlock(p, true))
			.lang("Hi-flow Exhaust Manifold")
			.transform(CEBlockstates::casedPart)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.QUARTZ))
			.transform(TagGen.pickaxeOnly())
			.blockstate(CEBlockstates::pipeBlockstate)
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	/** An Intake Manifold part way through its sequenced assembly into a Hi-flow one: lined, flared, then ported smooth. */
	public static final ItemEntry<Item> INCOMPLETE_HI_FLOW_INTAKE_MANIFOLD = REGISTRATE.item("incomplete_hi_flow_intake_manifold",
			p -> (Item) new SequencedAssemblyItem(p))
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/intake_manifold/item")))
		.register();

	/** An Exhaust Manifold part way through its sequenced assembly into a Hi-flow one: lined, flared, ported, then coated. */
	public static final ItemEntry<Item> INCOMPLETE_HI_FLOW_EXHAUST_MANIFOLD = REGISTRATE.item("incomplete_hi_flow_exhaust_manifold",
			p -> (Item) new SequencedAssemblyItem(p))
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/exhaust_manifold/item")))
		.register();

	public static void register() {
	}

	private CEAirflowBlocks() {
	}
}
