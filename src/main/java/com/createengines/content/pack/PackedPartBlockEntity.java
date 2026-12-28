package com.createengines.content.pack;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * What a casing part knows: where its pack is, counted from itself, so that a casing moved whole (a contraption, a structure
 * block) still finds it. See {@link PackedPartBlock}.
 */
public class PackedPartBlockEntity extends BlockEntity {

	private static final String TO_PACK = "ToPack";

	private @Nullable BlockPos toPack;
	private final PackedFluidPort[] ports = new PackedFluidPort[7];

	public PackedPartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		for (int i = 0; i < ports.length; i++)
			ports[i] = new PackedFluidPort(this, i == 6 ? null : Direction.values()[i], this::holder);
	}

	/** Sets the pack this part belongs to. */
	public void partOf(BlockPos pack) {
		toPack = pack.subtract(worldPosition);
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	/** Belongs to no pack any more: the pack is taking it away. */
	void forget() {
		toPack = null;
	}

	/** Where its pack is, or null before it was told. */
	public @Nullable BlockPos pack() {
		return toPack == null ? null : worldPosition.offset(toPack);
	}

	/** Whether it was ever told of a pack and still remembers one, there or not. */
	boolean claimed() {
		return toPack != null;
	}

	/** The fluid handler of one face (null is the unsided one): the pack's, reached through this cell. */
	public IFluidHandler fluidCapability(@Nullable Direction side) {
		return ports[side == null ? 6 : side.ordinal()];
	}

	private @Nullable PackedEngineBlockEntity holder() {
		BlockPos at = pack();
		return level != null && at != null && level.isLoaded(at) && level.getBlockEntity(at) instanceof PackedEngineBlockEntity pack
			? pack
			: null;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (toPack != null)
			tag.putIntArray(TO_PACK, new int[] {toPack.getX(), toPack.getY(), toPack.getZ()});
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		int[] at = tag.contains(TO_PACK, Tag.TAG_INT_ARRAY) ? tag.getIntArray(TO_PACK) : new int[0];
		toPack = at.length == 3 ? new BlockPos(at[0], at[1], at[2]) : null;
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
