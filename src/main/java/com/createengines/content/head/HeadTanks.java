package com.createengines.content.head;

import com.simibubi.create.foundation.fluid.CombinedTankWrapper;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The fuel and oil tanks of a cylinder head (or rotor housing) as pipes see them. A fluid only one of them takes goes to
 * that one. A fluid both take, such as plant oil, is shared out so that neither tank waits for the other to fill: the
 * emptier one is filled first and then both alike, the odd millibucket going to the oil. Filling one tank first would
 * leave the other with only the overflow, which an engine that is drawing on the first never lets happen.
 */
public final class HeadTanks extends CombinedTankWrapper {

	private final IFluidHandler fuel;
	private final IFluidHandler oil;

	public HeadTanks(IFluidHandler fuel, IFluidHandler oil) {
		super(fuel, oil);
		this.fuel = fuel;
		this.oil = oil;
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		if (resource.isEmpty())
			return 0;
		int fuelRoom = fuel.fill(resource, FluidAction.SIMULATE);
		int oilRoom = oil.fill(resource, FluidAction.SIMULATE);
		if (fuelRoom <= 0 || oilRoom <= 0)
			return super.fill(resource, action);
		int total = Math.min(resource.getAmount(), fuelRoom + oilRoom);
		int level = (total + fuel.getFluidInTank(0)
			.getAmount() - oil.getFluidInTank(0)
				.getAmount()
			+ 1) / 2;
		int toOil = Math.min(Math.min(total, oilRoom), Math.max(total - fuelRoom, Math.max(level, 0)));
		return pour(oil, resource, toOil, action) + pour(fuel, resource, total - toOil, action);
	}

	private static int pour(IFluidHandler tank, FluidStack resource, int amount, FluidAction action) {
		if (amount <= 0)
			return 0;
		FluidStack share = resource.copy();
		share.setAmount(amount);
		return tank.fill(share, action);
	}
}
