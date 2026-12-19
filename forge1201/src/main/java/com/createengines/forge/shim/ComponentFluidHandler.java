package com.createengines.forge.shim;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;

/** A fluid container item whose contents are one of this mod's item components, where the rest of the mod reads them. */
public class ComponentFluidHandler extends FluidHandlerItemStack {

	private final DataComponentType<FluidStack> component;

	public ComponentFluidHandler(DataComponentType<FluidStack> component, ItemStack container, int capacity) {
		super(container, capacity);
		this.component = component;
	}

	@Override
	public FluidStack getFluid() {
		FluidStack held = component.get(container);
		return held == null ? FluidStack.EMPTY : held.copy();
	}

	@Override
	protected void setFluid(FluidStack fluid) {
		component.set(container, fluid.copy());
	}

	@Override
	protected void setContainerToEmpty() {
		component.remove(container);
	}
}
