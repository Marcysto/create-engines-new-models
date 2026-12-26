package com.createengines.content.pack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.blueprint.EngineAttachments;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.registry.CEDataMaps;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.fluid.CombinedTankWrapper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The fluid side of a pack (benchtop designer, docs/ROADMAP-3.0.md, stage 4). The engine's holders are its heads, rotor housings,
 * oil pan and radiators; its stores are the tanks, vessels and other fluid holders that pipes join to it, whatever mod they come
 * from ({@link #reach}). No flow is simulated pipe by pipe: the stores are the pack's tank. Every {@link #EVERY} ticks each holder
 * takes what it has room for from them, and the casing's inlet fills the holders first, then the stores.
 */
final class PackStores {

	/** Ticks between two feeds from the stores. */
	static final int EVERY = 10;

	/** Most millibuckets one holder takes from a store at a feed, so a little fuel is shared by every head. */
	private static final int SHOT = 100;

	private final List<IFluidHandler> holders;
	/** The oil pans among the {@link #holders}, which are all a pack gives anything back from. */
	private final List<IFluidHandler> pans;
	private final List<IFluidHandler> stores;
	/** Where each of the {@link #stores} stands in the design. */
	private final List<BlockPos> at;
	/** Ticks until the next feed: none before the first. */
	private int wait;

	private PackStores(List<IFluidHandler> holders, List<IFluidHandler> pans, List<IFluidHandler> stores, List<BlockPos> at) {
		this.holders = holders;
		this.pans = pans;
		this.stores = stores;
		this.at = at;
	}

	/** The cells of the stores, a tank of several cells once. */
	List<BlockPos> at() {
		return at;
	}

	/** The holders and stores among a design's {@code blocks}, filled into {@code design}. */
	static PackStores of(Level design, List<BlockPos> blocks, Map<BlockPos, PackRules.Role> roles) {
		List<IFluidHandler> holders = new ArrayList<>();
		for (BlockPos pos : blocks) {
			BlockEntity be = design.getBlockEntity(pos);
			if (be instanceof CylinderHeadBlockEntity head)
				holders.add(head.fluidCapability());
			else if (be instanceof RotorHousingBlockEntity housing)
				holders.add(housing.fluidCapability());
		}
		List<IFluidHandler> pans = new ArrayList<>();
		for (BlockPos pos : blocks) {
			BlockEntity be = design.getBlockEntity(pos);
			if (be instanceof SumpBlockEntity sump) {
				holders.add(sump.fluidCapability());
				pans.add(sump.fluidCapability());
			} else if (be instanceof RadiatorBlockEntity radiator)
				holders.add(radiator.fluidCapability());
		}
		List<IFluidHandler> stores = new ArrayList<>();
		List<BlockPos> at = new ArrayList<>();
		// A tank of several cells answers from each of them with the one tank it is
		Set<BlockPos> counted = new HashSet<>();
		for (BlockPos pos : blocks) {
			if (roles.get(pos) != PackRules.Role.FLUID)
				continue;
			BlockPos whole = design.getBlockEntity(pos) instanceof IMultiBlockEntityContainer part ? part.getController() : pos;
			if (!counted.add(whole))
				continue;
			IFluidHandler tanks = handler(design, whole);
			if (tanks != null) {
				stores.add(tanks);
				at.add(whole);
			}
		}
		return new PackStores(holders, pans, stores, at);
	}

	/**
	 * The blocks of a design that fluid gets to from the engine, past the Create pipes and tanks {@code line} already holds: any
	 * block that holds fluid and that a pipe opens to, and the pipes that lead on from it.
	 */
	static Set<BlockPos> reach(Level level, Set<BlockPos> design, Collection<BlockPos> line, Collection<BlockPos> engine) {
		Set<BlockPos> seen = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		for (BlockPos pos : line)
			if (design.contains(pos) && seen.add(pos))
				queue.add(pos);
		for (BlockPos pos : engine)
			if (design.contains(pos) && handler(level, pos) != null && seen.add(pos))
				queue.add(pos);
		Set<BlockPos> found = new HashSet<>();
		while (!queue.isEmpty()) {
			BlockPos at = queue.poll();
			for (Direction side : Direction.values()) {
				BlockPos next = at.relative(side);
				if (!design.contains(next) || seen.contains(next) || !joins(level, at, next, side))
					continue;
				seen.add(next.immutable());
				found.add(next.immutable());
				queue.add(next.immutable());
			}
		}
		return found;
	}

	/** Whether fluid passes between two neighbours: a pipe to another pipe or to a holder, each pipe open towards the other. */
	private static boolean joins(Level level, BlockPos at, BlockPos next, Direction side) {
		boolean from = isPipe(level, at);
		boolean to = isPipe(level, next);
		if (from && !EngineAttachments.opensTowards(level, at, level.getBlockState(at), side))
			return false;
		if (to)
			return EngineAttachments.opensTowards(level, next, level.getBlockState(next), side.getOpposite());
		// Two holders that only touch are not piped
		return from && handler(level, next) != null;
	}

	private static boolean isPipe(Level level, BlockPos pos) {
		return BlockEntityBehaviour.get(level, pos, FluidTransportBehaviour.TYPE) != null;
	}

	static @Nullable IFluidHandler handler(Level level, BlockPos pos) {
		return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
	}

	/** What the casing's faces fill, the engine's holders then its stores, and draw from, its pans. */
	IFluidHandler inlet() {
		List<IFluidHandler> all = new ArrayList<>(holders);
		for (IFluidHandler store : stores)
			all.add(new Store(store));
		return new Inlet(all.toArray(IFluidHandler[]::new), new CombinedTankWrapper(pans.toArray(IFluidHandler[]::new)));
	}

	/**
	 * The engine's tanks as one. Only what a pan lets go of comes back out, which is its used oil: a head gives its fuel to
	 * whatever asks, so a pump after the used oil would have emptied the heads of fuel before it got any.
	 */
	private static final class Inlet extends CombinedTankWrapper {

		private final IFluidHandler pans;

		Inlet(IFluidHandler[] tanks, IFluidHandler pans) {
			super(tanks);
			this.pans = pans;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return pans.drain(resource, action);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return pans.drain(maxDrain, action);
		}
	}

	/** The fuel in the engine and its stores, mB. */
	int fuel() {
		return fuel(holders) + fuel(stores);
	}

	private static int fuel(List<IFluidHandler> tanks) {
		int held = 0;
		for (IFluidHandler tank : tanks)
			for (int i = 0; i < tank.getTanks(); i++)
				if (CEDataMaps.isFuel(tank.getFluidInTank(i)))
					held += tank.getFluidInTank(i)
						.getAmount();
		return held;
	}

	/** One tick: now and then the holders are topped up from the stores. */
	void tick() {
		if (--wait > 0)
			return;
		wait = EVERY;
		for (IFluidHandler store : stores)
			for (int tank = 0; tank < store.getTanks(); tank++)
				feed(store, tank);
	}

	private void feed(IFluidHandler store, int tank) {
		for (IFluidHandler holder : holders) {
			FluidStack held = store.getFluidInTank(tank);
			if (held.isEmpty())
				return;
			FluidStack offer = held.copy();
			offer.setAmount(Math.min(SHOT, held.getAmount()));
			int room = holder.fill(offer, IFluidHandler.FluidAction.SIMULATE);
			if (room <= 0)
				continue;
			offer.setAmount(room);
			FluidStack taken = store.drain(offer, IFluidHandler.FluidAction.EXECUTE);
			if (!taken.isEmpty())
				holder.fill(taken, IFluidHandler.FluidAction.EXECUTE);
		}
	}

	/**
	 * A store as the inlet sees it: it takes more of what it holds, and only fuel while it is empty, so that water or oil pumped
	 * at a pack never settles in its fuel tank.
	 */
	private record Store(IFluidHandler tanks) implements IFluidHandler {

		private boolean takes(FluidStack fluid) {
			boolean empty = true;
			for (int tank = 0; tank < tanks.getTanks(); tank++) {
				FluidStack held = tanks.getFluidInTank(tank);
				if (held.isEmpty())
					continue;
				if (held.getFluid() == fluid.getFluid())
					return true;
				empty = false;
			}
			return empty && CEDataMaps.isFuel(fluid);
		}

		@Override
		public int getTanks() {
			return tanks.getTanks();
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			return tanks.getFluidInTank(tank);
		}

		@Override
		public int getTankCapacity(int tank) {
			return tanks.getTankCapacity(tank);
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return takes(stack) && tanks.isFluidValid(tank, stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return !resource.isEmpty() && takes(resource) ? tanks.fill(resource, action) : 0;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return tanks.drain(resource, action);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return tanks.drain(maxDrain, action);
		}
	}
}
