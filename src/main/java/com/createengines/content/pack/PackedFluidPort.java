package com.createengines.content.pack;

import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * One face of a packed engine as a fluid handler (benchtop designer, docs/ROADMAP-3.0.md). The block gives out one of these per
 * face for good, because a capability a block answered {@code null} to is remembered until the block says it changed: this one
 * answers with whatever the pack holds now, and with nothing before its engine has started or on a face that is not an inlet
 * ({@link PackPorts#takesFluidOn}).
 */
final class PackedFluidPort implements IFluidHandler {

	private final @Nullable Direction side;
	private final Supplier<@Nullable PackedEngineBlockEntity> pack;

	PackedFluidPort(@Nullable Direction side, Supplier<@Nullable PackedEngineBlockEntity> pack) {
		this.side = side;
		this.pack = pack;
	}

	private @Nullable IFluidHandler open() {
		PackedEngineBlockEntity holder = pack.get();
		PackedEngine running = holder == null ? null : holder.engine();
		return running != null && running.ports()
			.takesFluidOn(side) ? running.fluids() : null;
	}

	/** The tanks are in the design's own level, which saves nothing: the pack's chunk has to be told that they moved. */
	private void moved(FluidAction action, int amount) {
		PackedEngineBlockEntity holder = amount > 0 && action.execute() ? pack.get() : null;
		if (holder != null)
			holder.keep();
	}

	@Override
	public int getTanks() {
		IFluidHandler tanks = open();
		return tanks == null ? 0 : tanks.getTanks();
	}

	@Override
	public FluidStack getFluidInTank(int tank) {
		IFluidHandler tanks = open();
		return tanks == null ? FluidStack.EMPTY : tanks.getFluidInTank(tank);
	}

	@Override
	public int getTankCapacity(int tank) {
		IFluidHandler tanks = open();
		return tanks == null ? 0 : tanks.getTankCapacity(tank);
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		IFluidHandler tanks = open();
		return tanks != null && tanks.isFluidValid(tank, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		IFluidHandler tanks = open();
		int filled = tanks == null ? 0 : tanks.fill(resource, action);
		moved(action, filled);
		return filled;
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		IFluidHandler tanks = open();
		FluidStack drained = tanks == null ? FluidStack.EMPTY : tanks.drain(resource, action);
		moved(action, drained.getAmount());
		return drained;
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		IFluidHandler tanks = open();
		FluidStack drained = tanks == null ? FluidStack.EMPTY : tanks.drain(maxDrain, action);
		moved(action, drained.getAmount());
		return drained;
	}
}
