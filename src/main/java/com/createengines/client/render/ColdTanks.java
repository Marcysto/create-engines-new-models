package com.createengines.client.render;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.createengines.CreateEngines;
import com.createengines.registry.CEFluids;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Finds the stores of liquid nitrous oxide that frost: Create's tanks, the ones other mods build on them (Create: Connected's
 * Fluid Vessel, standing or lying), and any other mod's tank that shows its fluid to the client through the fluid capability.
 */
final class ColdTanks {

	/** Another mod's block must be at least this big each way to count as a tank, so its pipes and cables are left alone. */
	private static final double MIN_SIZE = 0.7;
	/** Block entities whose fluid handler threw on the client: logged once, not asked again. */
	private static final Set<BlockEntityType<?>> BROKEN = new HashSet<>();

	/** Another mod's cold block, held until the scan knows which of its neighbours are cold too. */
	record Store(BlockPos pos, AABB bounds, float fill) {
	}

	private ColdTanks() {
	}

	/** The frost of a Create tank (or one built on it) at its controller, or null if it is not a controller holding nitrous. */
	static ColdFrost.Cold tank(FluidTankBlockEntity tank) {
		if (!tank.isController() || !CEFluids.isNitrous(tank.getTankInventory()
			.getFluid()))
			return null;
		int axis = tank.getMainConnectionAxis()
			.ordinal();
		FrostShape.Box box = FrostShape.tank(tank.getWidth(), tank.getHeight(), axis);
		int rise = axis == Direction.Axis.Y.ordinal() ? tank.getHeight() : tank.getWidth();
		return new ColdFrost.Cold(tank.getBlockPos(), List.of(box), rise, tank.getFillState());
	}

	/** Another mod's tank holding nitrous, or null. Our own blocks have their own look and are left alone. */
	static Store other(ClientLevel level, BlockEntity be) {
		if (BROKEN.contains(be.getType()) || be.getClass()
			.getName()
			.startsWith("com.createengines."))
			return null;
		try {
			IFluidHandler handler = handler(level, be.getBlockPos());
			if (handler == null)
				return null;
			long held = 0, room = 0;
			for (int i = 0; i < handler.getTanks(); i++) {
				FluidStack stack = handler.getFluidInTank(i);
				if (!CEFluids.isNitrous(stack))
					continue;
				held += stack.getAmount();
				room += handler.getTankCapacity(i);
			}
			if (held <= 0)
				return null;
			VoxelShape shape = be.getBlockState()
				.getShape(level, be.getBlockPos());
			if (shape.isEmpty())
				return null;
			AABB bounds = shape.bounds();
			if (Math.min(bounds.getXsize(), Math.min(bounds.getYsize(), bounds.getZsize())) < MIN_SIZE)
				return null;
			return new Store(be.getBlockPos(), bounds, room > 0 ? (float) held / room : 1f);
		} catch (RuntimeException e) {
			BROKEN.add(be.getType());
			CreateEngines.LOGGER.warn("No frost on {}: its fluid handler failed on the client", be.getType(), e);
			return null;
		}
	}

	/** The first handler the block offers: the sideless one, or else one of its sides'. */
	private static IFluidHandler handler(ClientLevel level, BlockPos pos) {
		IFluidHandler handler = handlerOn(level, pos, null);
		for (Direction side : Direction.values()) {
			if (handler != null)
				break;
			handler = handlerOn(level, pos, side);
		}
		return handler;
	}

	private static IFluidHandler handlerOn(ClientLevel level, BlockPos pos, Direction side) {
		return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
	}

	/** The frost of other mods' tanks, with no face drawn between two cold blocks that meet. */
	static List<ColdFrost.Cold> join(List<Store> stores) {
		Set<BlockPos> cold = new HashSet<>();
		for (Store store : stores)
			cold.add(store.pos);
		List<ColdFrost.Cold> joined = new ArrayList<>(stores.size());
		for (Store store : stores) {
			Set<FrostShape.Face> neighbours = EnumSet.noneOf(FrostShape.Face.class);
			for (Direction side : Direction.values())
				if (cold.contains(store.pos.relative(side)))
					neighbours.add(FrostShape.Face.values()[side.ordinal()]);
			AABB b = store.bounds;
			joined.add(new ColdFrost.Cold(store.pos,
				List.of(FrostShape.block(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, neighbours)), (float) b.maxY,
				store.fill));
		}
		return joined;
	}
}
