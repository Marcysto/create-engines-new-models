package com.createengines.content.jerrycan;

import com.createengines.registry.CEComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** The fluid in a placed jerry can: the same four buckets of one fluid the item holds, carried over both ways. */
public class JerryCanBlockEntity extends BlockEntity {

	private final FluidTank tank = new FluidTank(JerryCanItem.CAPACITY) {
		@Override
		protected void onContentsChanged() {
			setChanged();
			if (level != null)
				level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
		}
	};

	public JerryCanBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public IFluidHandler fluidCapability() {
		return tank;
	}

	public FluidStack contents() {
		return tank.getFluid();
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		tank.readFromNBT(registries, tag.getCompound("Tank"));
	}

	/** A can placed from a full item is full. */
	@Override
	protected void applyImplicitComponents(DataComponentInput components) {
		super.applyImplicitComponents(components);
		SimpleFluidContent content = components.get(CEComponents.CAN_FLUID.get());
		FluidStack held = content == null ? FluidStack.EMPTY : content.copy();
		if (held.getAmount() > JerryCanItem.CAPACITY)
			held.setAmount(JerryCanItem.CAPACITY);
		tank.setFluid(held);
	}

	/** A can broken, or picked with its data, keeps what is in it. */
	@Override
	protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		if (!tank.getFluid().isEmpty())
			components.set(CEComponents.CAN_FLUID.get(), SimpleFluidContent.copyOf(tank.getFluid()));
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
