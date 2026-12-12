package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.createengines.content.crankshaft.OutsideLoads;
import com.createengines.content.differential.LentStress;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;

/** Holds the loads lent to a kinetic block ({@link LentStress}); {@link KineticNetworkLentMixin} counts them. */
@Mixin(value = KineticBlockEntity.class, remap = false)
public class KineticLentStressMixin implements LentStress {

	@Unique
	private OutsideLoads<BlockPos> createEngines$loans;

	@Override
	public boolean createEngines$lend(BlockPos source, float load) {
		if (createEngines$loans == null)
			createEngines$loans = new OutsideLoads<>();
		return createEngines$loans.put(source, load);
	}

	@Override
	public float createEngines$lent(BlockPos source) {
		return createEngines$loans == null ? 0 : createEngines$loans.get(source);
	}

	@Override
	public float createEngines$lentTotal() {
		return createEngines$loans == null ? 0 : createEngines$loans.total();
	}
}
