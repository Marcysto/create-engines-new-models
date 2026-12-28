package com.createengines.content.pack;

import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.createengines.compat.pipesnphysics.PipesNPhysicsCompat;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEFluids;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * One face of a packed engine as a fluid handler (benchtop designer, docs/ROADMAP-3.0.md). The block gives out one of these per
 * face for good, because a capability a block answered {@code null} to is remembered until the block says it changed: this one
 * answers with whatever the pack holds now, and with nothing before its engine has started. Engine oil and coolant go in on every
 * face, and everything else, fuel above all, on a fuel inlet alone ({@link PackPorts#takesFuelOn}). On any face only a pan's used
 * oil comes back out ({@link PackStores#inlet}), and under Pipes'n Physics only below or to a sucking pump
 * ({@link PipesNPhysicsCompat}).
 */
final class PackedFluidPort implements IFluidHandler {

	private final BlockEntity cell;
	private final @Nullable Direction side;
	private final Supplier<@Nullable PackedEngineBlockEntity> pack;

	PackedFluidPort(BlockEntity cell, @Nullable Direction side, Supplier<@Nullable PackedEngineBlockEntity> pack) {
		this.cell = cell;
		this.side = side;
		this.pack = pack;
	}

	private @Nullable PackedEngine running() {
		PackedEngineBlockEntity holder = pack.get();
		return holder == null ? null : holder.engine();
	}

	private @Nullable IFluidHandler open() {
		PackedEngine running = running();
		return running == null ? null : running.fluids();
	}

	/** The tanks, if this face lets {@code fluid} into them. */
	private @Nullable IFluidHandler taking(FluidStack fluid) {
		PackedEngine running = running();
		return running != null && (running.ports()
			.takesFuelOn(side) || isService(fluid)) ? running.fluids() : null;
	}

	/** Oil and coolant: what an engine is kept going with and does not burn. Plant oil burns, so it goes where the fuel does. */
	private static boolean isService(FluidStack fluid) {
		return (CEFluids.isLubricant(fluid) || CEFluids.isCoolant(fluid)) && !CEDataMaps.isFuel(fluid);
	}

	/** The tanks a drain may take from, if this face gives anything back at all. */
	private @Nullable IFluidHandler giving() {
		IFluidHandler tanks = open();
		// The line at this face is only walked when there is something to give
		return tanks == null || tanks.drain(1, FluidAction.SIMULATE)
			.isEmpty() || !PipesNPhysicsCompat.drawsOn(cell.getLevel(), cell.getBlockPos(), side) ? null : tanks;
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
		IFluidHandler tanks = taking(stack);
		return tanks != null && tanks.isFluidValid(tank, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		IFluidHandler tanks = taking(resource);
		int filled = tanks == null ? 0 : tanks.fill(resource, action);
		moved(action, filled);
		return filled;
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		IFluidHandler tanks = giving();
		FluidStack drained = tanks == null ? FluidStack.EMPTY : tanks.drain(resource, action);
		moved(action, drained.getAmount());
		return drained;
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		IFluidHandler tanks = giving();
		FluidStack drained = tanks == null ? FluidStack.EMPTY : tanks.drain(maxDrain, action);
		moved(action, drained.getAmount());
		return drained;
	}
}
