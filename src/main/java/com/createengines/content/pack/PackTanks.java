package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The tanks a packed engine's miniature shows (benchtop designer, docs/ROADMAP-3.0.md). The design as seen is sent only when it
 * changes shape, so what the tanks hold is sent on its own: the server looks at them now and then and tells of each whose level
 * has moved, and the client hands that to the tank it draws and eases its level along, as a ticking tank in the world does.
 */
final class PackTanks {

	/** Ticks between two looks at the tanks. */
	static final int LOOK_EVERY = 10;

	/** Shares of a tank: a level that has moved by less than one is not worth telling. */
	private static final int STEPS = 100;

	private static final String TANKS = "Tanks";
	private static final String POS = "pos";
	private static final String DATA = "data";

	private final SchematicLevel level;
	/** The design's edges, which its positions are counted within. */
	private final BlockPos size;
	/** Each store once, a tank of several cells at the cell that holds its fluid. */
	private final List<BlockPos> tanks;
	/** What each tank held when clients were last told of it. */
	private final List<List<FluidStack>> told = new ArrayList<>();
	/** The tanks the next update has to carry. */
	private final Set<BlockPos> due = new LinkedHashSet<>();

	PackTanks(SchematicLevel level, BlockPos size, List<BlockPos> tanks) {
		this.level = level;
		this.size = size;
		this.tanks = tanks;
		for (BlockPos pos : tanks)
			told.add(held(pos));
	}

	/** On the server: whether any tank has moved since clients were told, which the next {@link #writeDue} then carries. */
	boolean look() {
		boolean moved = false;
		for (int i = 0; i < tanks.size(); i++) {
			BlockPos pos = tanks.get(i);
			List<FluidStack> now = held(pos);
			if (!differs(pos, now, told.get(i)))
				continue;
			told.set(i, now);
			due.add(pos);
			moved = true;
		}
		return moved;
	}

	/** Puts the tanks that have moved in an update, once. */
	void writeDue(CompoundTag tag) {
		if (due.isEmpty())
			return;
		write(tag, due);
		due.clear();
	}

	/** Puts every tank in the tag of a chunk being sent, whose design as seen may be older than what they hold. */
	void writeAll(CompoundTag tag) {
		if (!tanks.isEmpty())
			write(tag, tanks);
	}

	private void write(CompoundTag tag, Iterable<BlockPos> which) {
		ListTag list = new ListTag();
		BlockPos corner = PackedEngine.CORNER;
		for (BlockPos pos : which) {
			BlockEntity entity = level.getBlockEntity(pos);
			if (entity == null)
				continue;
			CompoundTag one = new CompoundTag();
			BlockPos at = pos.subtract(corner);
			one.putIntArray(POS, new int[] {at.getX(), at.getY(), at.getZ()});
			one.put(DATA, PackedPositions.relative(entity.getUpdateTag(level.registryAccess()), corner, size));
			list.add(one);
		}
		tag.put(TANKS, list);
	}

	private List<FluidStack> held(BlockPos pos) {
		IFluidHandler handler = PackStores.handler(level, pos);
		if (handler == null)
			return List.of();
		List<FluidStack> held = new ArrayList<>(handler.getTanks());
		for (int tank = 0; tank < handler.getTanks(); tank++)
			held.add(handler.getFluidInTank(tank)
				.copy());
		return held;
	}

	private boolean differs(BlockPos pos, List<FluidStack> now, List<FluidStack> then) {
		if (now.size() != then.size())
			return true;
		IFluidHandler handler = PackStores.handler(level, pos);
		for (int tank = 0; tank < now.size(); tank++) {
			FluidStack is = now.get(tank);
			FluidStack was = then.get(tank);
			if (is.isEmpty() != was.isEmpty())
				return true;
			if (!is.isEmpty() && (is.getFluid() != was.getFluid()
				|| Math.abs(is.getAmount() - was.getAmount()) >= Math.max(1, handler.getTankCapacity(tank) / STEPS)))
				return true;
		}
		return false;
	}

	/** On the client: hands the tanks an update carries to the ones drawn in {@code view}'s miniature. */
	static void read(CompoundTag tag, PackView view, HolderLookup.Provider registries) {
		ListTag list = tag.getList(TANKS, Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag one = list.getCompound(i);
			int[] at = one.getIntArray(POS);
			if (at.length != 3)
				continue;
			BlockEntity drawn = view.level()
				.getBlockEntity(new BlockPos(at[0], at[1], at[2]));
			if (drawn != null)
				drawn.handleUpdateTag(PackedPositions.absolute(one.getCompound(DATA), BlockPos.ZERO, view.seen()
					.size()), registries);
		}
	}

	/** One client tick of every drawn tank's level, which nothing else in a miniature moves. */
	static void ease(SchematicLevel miniature) {
		for (BlockEntity entity : miniature.getBlockEntities())
			if (entity instanceof FluidTankBlockEntity tank && tank.getFluidLevel() != null)
				tank.getFluidLevel()
					.tickChaser();
	}
}
