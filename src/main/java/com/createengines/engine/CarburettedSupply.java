package com.createengines.engine;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.topology.CarburettorFit;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.sim.FuelSupply;
import com.createengines.registry.CEDataMaps;

import net.minecraft.world.level.material.Fluid;

/**
 * The engine's fuel as a carburetor sees it: only the early fuels in {@link CEDataMaps#CARBURETOR_FUELS}. A fuel it refuses
 * gives no shot, as an empty tank does.
 */
final class CarburettedSupply implements FuelSupply {

	private final GalleryFuelSupply gallery;

	CarburettedSupply(GalleryFuelSupply gallery) {
		this.gallery = gallery;
	}

	/** Per cylinder of the layout, whether a carburetor sits in its intake. */
	static boolean[] scan(EngineLayout layout, java.util.function.Function<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> state) {
		boolean[] found = new boolean[layout.cylinders().size()];
		for (int i = 0; i < found.length; i++)
			found[i] = CarburettorFit.in(layout.ports(), layout.cylinders().get(i).intake(), state);
		return found;
	}

	/** Whether a carburetor takes this fluid. */
	static boolean takes(@Nullable Fluid fluid) {
		return fluid != null && fluid.builtInRegistryHolder()
			.is(CEDataMaps.CARBURETOR_FUELS);
	}

	/** Whether the fuel the engine would burn is one the carburetor refuses; false with no fuel at all. */
	static boolean refuses(GalleryFuelSupply gallery) {
		Fluid fluid = gallery.fluid();
		return fluid != null && !takes(fluid);
	}

	@Override
	public double draw(double mb) {
		return takes(gallery.fluid()) ? gallery.draw(mb) : 0;
	}

	@Override
	public @Nullable FuelSpec fuel() {
		return takes(gallery.fluid()) ? gallery.fuel() : null;
	}
}
