package com.createengines.registry;

import com.createengines.content.WallSheetJoins;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;

/**
 * The blockstates of blocks that join into sheets ({@link WallSheetJoins}): the Framed Blueprint and the Maker's Plate. One
 * model per set of joined sides ({@code block/NAME/c0} to {@code c15}), turned as the block has always been turned: x then y,
 * for the face it is fixed to.
 */
final class SheetBlockStates {

	private SheetBlockStates() {
	}

	static <T extends Block> void joined(DataGenContext<Block, T> c, RegistrateBlockstateProvider p, String name) {
		p.getVariantBuilder(c.get())
			.forAllStates(s -> {
				Direction facing = s.getValue(DirectionalBlock.FACING);
				return ConfiguredModel.builder()
					.modelFile(p.models()
						.getExistingFile(p.modLoc("block/" + name + "/c" + WallSheetJoins.mask(s))))
					.rotationX(WallSheetJoins.turnX(facing))
					.rotationY(WallSheetJoins.turnY(facing))
					.build();
			});
	}
}
