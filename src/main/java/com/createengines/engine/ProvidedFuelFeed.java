package com.createengines.engine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.FuelFeed;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.sim.FuelSupply;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** The {@link FuelFeed} an addon's source is given (API 1.5): the engine's fuel gallery or the tank of a block the provider named. */
final class ProvidedFuelFeed implements FuelFeed, FuelSupply {

	/** A supply that can say which fluid it is drawing. */
	interface Source extends FuelSupply {
		@Nullable Fluid fluid();
	}

	private final Source source;

	/**
	 * What an addon's source is given to burn: the engine's gallery if the block its provider named is one of the mod's heads, the
	 * fluid handler of that block otherwise, nothing if it named none.
	 */
	static FuelFeed of(Level level, List<BlockPos> heads, @Nullable BlockPos at, GalleryFuelSupply gallery) {
		if (at == null)
			return FuelFeed.NONE;
		return new ProvidedFuelFeed(heads.contains(at) ? gallery : new BlockFuelSupply(level, at));
	}

	ProvidedFuelFeed(Source source) {
		this.source = source;
	}

	@Override
	public @Nullable String fuelId() {
		Fluid fluid = source.fluid();
		return fluid == null ? null : BuiltInRegistries.FLUID.getKey(fluid)
			.toString();
	}

	@Override
	public @Nullable FuelSpec fuel() {
		return source.fuel();
	}

	@Override
	public double energyPerMb() {
		FuelSpec spec = source.fuel();
		return spec == null ? 0 : spec.energyPerMb();
	}

	@Override
	public double draw(double mb) {
		return mb <= 0 ? 0 : source.draw(mb);
	}
}
