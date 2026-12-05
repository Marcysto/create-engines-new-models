package com.createengines.ponder;

import com.createengines.content.refinery.CatalystSectionBlock;
import com.createengines.registry.CERefineryBlocks;
import com.createengines.registry.CENitrousBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The Ponder page for making methanol the long way: dry-distilled logs, wood liquor, and a column with a Catalyst Section. */
public final class MethanolScenes {

	private MethanolScenes() {
	}

	/** Shot on the refinery schematic, with its middle layer of sections packed with catalyst. */
	public static void synthesis(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("methanol_synthesis", "Making Methanol the Long Way");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.8f);
		scene.setSceneOffsetY(-1f);
		BlockPos condenser = util.grid()
			.at(4, 5, 2);
		BlockPos motor = util.grid()
			.at(4, 5, 3);
		Selection bed = util.select()
			.fromTo(2, 3, 2, 3, 3, 3);
		scene.world()
			.setBlocks(bed, CERefineryBlocks.CATALYST_SECTION.getDefaultState(), false);
		scene.world()
			.setBlock(condenser, CENitrousBlocks.COMPRESSION_CONDENSER.getDefaultState()
				.setValue(RotatedPillarKineticBlock.AXIS, Axis.Z), false);
		scene.world()
			.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(CreativeMotorBlock.FACING, Direction.NORTH), false);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);
		Selection column = util.select()
			.fromTo(2, 1, 2, 3, 5, 3);
		scene.world()
			.showSection(column, Direction.DOWN);
		scene.idle(20);

		scene.overlay()
			.showControls(util.vector()
				.topOf(2, 5, 2), Pointing.DOWN, 40)
			.withItem(new ItemStack(Items.OAK_LOG));
		scene.idle(15);
		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.text("Wood alcohol starts with dry distillation. Six logs and no water, in a basin over a Seething burner, give 500 mB of Wood Liquor and a charcoal. Logs and water still make methanol directly, the crude way, but dearly.")
			.pointAt(util.vector()
				.topOf(2, 5, 2))
			.placeNearTarget();
		scene.idle(150);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Pump the liquor into a Reboiler on a Seething base: heated is not hot enough. The route is slow, half the usual speed, and 1000 mB of liquor makes 280 mB of methanol.")
			.pointAt(util.vector()
				.topOf(3, 2, 3))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showOutline(PonderPalette.GREEN, bed, bed, 150);
		scene.overlay()
			.showText(150)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("The route needs a Catalyst Section: a Column Section packed with copper-zinc catalyst, made from a Column Section, two copper sheets and two zinc ingots. It is part of the column's body, so it stacks and glows like the rest.")
			.pointAt(util.vector()
				.blockSurface(new BlockPos(2, 3, 2), Direction.WEST))
			.placeNearTarget();
		scene.idle(160);

		scene.world()
			.setBlocks(bed, CERefineryBlocks.CATALYST_SECTION.getDefaultState()
				.setValue(CatalystSectionBlock.WEAR, 2), false);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("With wear and tear on, the catalyst wears as liquor passes through: three steps, and the copper greens and then goes grey. A spent section stops the route and the goggles say so.")
			.pointAt(util.vector()
				.blockSurface(new BlockPos(2, 3, 2), Direction.WEST))
			.placeNearTarget();
		scene.idle(140);
		scene.world()
			.setBlocks(bed, CERefineryBlocks.CATALYST_SECTION.getDefaultState()
				.setValue(CatalystSectionBlock.WEAR, CatalystSectionBlock.SPENT), false);
		scene.idle(20);
		scene.overlay()
			.showControls(util.vector()
				.blockSurface(new BlockPos(2, 3, 2), Direction.WEST), Pointing.RIGHT, 40)
			.withItem(new ItemStack(AllItems.ZINC_INGOT.get()));
		scene.idle(15);
		scene.world()
			.setBlocks(bed, CERefineryBlocks.CATALYST_SECTION.getDefaultState()
				.setValue(CatalystSectionBlock.WEAR, 2), false);
		scene.overlay()
			.showText(120)
			.text("Pack a zinc ingot into a worn section by hand to take one step of wear off. Without wear and tear it never wears.")
			.pointAt(util.vector()
				.blockSurface(new BlockPos(2, 3, 2), Direction.WEST))
			.placeNearTarget();
		scene.idle(130);
		scene.world()
			.setBlocks(bed, CERefineryBlocks.CATALYST_SECTION.getDefaultState(), false);

		Selection compressor = util.select()
			.position(condenser)
			.add(util.select()
				.position(motor));
		scene.world()
			.showSection(compressor, Direction.WEST);
		scene.idle(15);
		scene.world()
			.setKineticSpeed(compressor, 64);
		scene.overlay()
			.showOutline(PonderPalette.GREEN, condenser, util.select()
				.position(condenser), 130);
		scene.overlay()
			.showText(140)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Synthesis runs under pressure, so a Compression Condenser must turn against the column at 8 RPM or more, as for Nitrous Oxide. With no turning condenser or no working section the column holds back and keeps its liquor.")
			.pointAt(util.vector()
				.topOf(condenser))
			.placeNearTarget();
		scene.idle(150);
		scene.markAsFinished();
	}
}
