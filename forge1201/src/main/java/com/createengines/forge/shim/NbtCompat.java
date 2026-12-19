package com.createengines.forge.shim;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/** 1.21 reads a block position by its key, and says when there is none; and it reads a tank's bad data as empty. */
public final class NbtCompat {

	private NbtCompat() {
	}

	public static Optional<BlockPos> readBlockPos(CompoundTag tag, String key) {
		return tag.contains(key, Tag.TAG_COMPOUND) ? Optional.of(NbtUtils.readBlockPos(tag.getCompound(key))) : Optional.empty();
	}

	/** A fluid name that is no id throws on 1.20.1: such a tank is read as empty, as the main build reads it. */
	public static void readTank(FluidTank tank, CompoundTag tag) {
		if (tag.contains("FluidName", Tag.TAG_STRING) && ResourceLocation.tryParse(tag.getString("FluidName")) == null)
			tank.setFluid(FluidStack.EMPTY);
		else
			tank.readFromNBT(tag);
	}
}
