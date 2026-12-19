package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createengines.content.crankshaft.OutsideLoads;
import com.createengines.content.differential.LentStress;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/** Holds the loads lent to a kinetic block ({@link LentStress}); {@link KineticNetworkLentMixin} counts them. */
@Mixin(value = KineticBlockEntity.class, remap = false)
public class KineticLentStressMixin implements LentStress {

	@Unique
	private static final String createEngines$KEY = "CreateEnginesLent";

	@Unique
	private OutsideLoads<BlockPos> createEngines$loans;

	@Unique
	private float createEngines$saved;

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

	@Override
	public float createEngines$takeSaved() {
		float saved = createEngines$saved;
		createEngines$saved = 0;
		return saved;
	}

	/** The loans are not saved, only their total: the lenders lend again, and the old amount has to come off the network. */
	@Inject(method = "write", at = @At("TAIL"))
	private void createEngines$writeLent(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
		float total = createEngines$lentTotal();
		if (!clientPacket && total > 0)
			tag.putFloat(createEngines$KEY, total);
	}

	@Inject(method = "read", at = @At("TAIL"))
	private void createEngines$readLent(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
		if (clientPacket)
			return;
		float saved = tag.getFloat(createEngines$KEY);
		createEngines$saved = Float.isFinite(saved) ? Math.max(0, saved) : 0;
	}
}
