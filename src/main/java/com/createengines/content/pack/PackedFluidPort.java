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
	private final Supplier<@Nullable PackedEngine> engine;

	PackedFluidPort(@Nullable Direction side, Supplier<@Nullable PackedEngine> engine) {
		this.side = side;
		this.engine = engine;
	}

	private @Nullable IFluidHandler open() {
		PackedEngine running = engine.get();
		return running != null && running.ports()
			.takesFluidOn(side) ? running.fluids() : null;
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
		return tanks == null ? 0 : tanks.fill(resource, action);
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		IFluidHandler tanks = open();
		return tanks == null ? FluidStack.EMPTY : tanks.drain(resource, action);
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		IFluidHandler tanks = open();
		return tanks == null ? FluidStack.EMPTY : tanks.drain(maxDrain, action);
	}
}
