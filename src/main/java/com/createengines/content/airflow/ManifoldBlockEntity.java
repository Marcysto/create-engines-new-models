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

	public ManifoldBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** On a client, the glow's opacity when the pipe last turned hot or cool, and the game time that was; the fade runs from there. */
	private float fadeFrom;
	private long fadeAt = Long.MIN_VALUE;

	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		boolean changes = level != null && level.isClientSide && hot(state) != hot(getBlockState());
		float now = changes ? glowOpacity(0) : 0;
		super.setBlockState(state);
		if (changes) {
			fadeFrom = now;
			fadeAt = level.getGameTime();
		}
	}

	/** The glow's opacity now, 0 to 1: easing up after the pipe turned hot, easing down after it cooled; a pipe seen already hot is full. */
	public float glowOpacity(float partialTicks) {
		boolean hot = hot(getBlockState());
		if (fadeAt == Long.MIN_VALUE || level == null)
			return hot ? 1 : 0;
		return GlowFade.opacity(fadeFrom, hot, level.getGameTime() - fadeAt + partialTicks);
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
