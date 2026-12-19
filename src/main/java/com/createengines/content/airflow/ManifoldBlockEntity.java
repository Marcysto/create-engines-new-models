package com.createengines.content.airflow;

import com.createengines.content.CasingPaint;
import com.createengines.content.PaintedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a plain manifold holds besides its shape: the dye of the casing it is clad in, and on a client when an exhaust pipe
 * turned hot, for its glow to fade in from. It does nothing else and never ticks.
 */
public class ManifoldBlockEntity extends BlockEntity implements PaintedBlockEntity {

	private final PaintedBlockEntity.Cell paint = new PaintedBlockEntity.Cell();

	/** On a client, the game time this pipe turned hot while loaded; one that loaded already hot has none and glows in full. */
	private long litAt = Long.MIN_VALUE;

	public ManifoldBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		boolean lights = level != null && level.isClientSide && hot(state) && !hot(getBlockState());
		super.setBlockState(state);
		if (lights)
			litAt = level.getGameTime();
	}

	/** Ticks this pipe has been glowing for, as far as this client saw. */
	public float glowAge(float partialTicks) {
		return litAt == Long.MIN_VALUE || level == null ? Float.POSITIVE_INFINITY : level.getGameTime() - litAt + partialTicks;
	}

	private static boolean hot(BlockState state) {
		return state.hasProperty(ExhaustManifoldBlock.HOT) && state.getValue(ExhaustManifoldBlock.HOT);
	}

	@Override
	public CasingPaint casingPaint() {
		return paint.get();
	}

	@Override
	public void setCasingPaint(CasingPaint dye) {
		paint.set(dye);
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		paint.write(tag);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		paint.read(tag, level, worldPosition, getBlockState());
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
