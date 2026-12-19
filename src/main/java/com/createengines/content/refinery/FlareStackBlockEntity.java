package com.createengines.content.refinery;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import com.createengines.compat.pollution.PollutionCompat;
import com.createengines.config.CEConfig;
import com.createengines.engine.sim.Emissions;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CELang;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The used oil a Flare Stack holds to burn off. It takes used oil and nothing else, from its sides and its foot (not
 * its top), and {@link FlareStackBlock} burns it at a fixed rate. The oil is simply gone: no engine oil comes back.
 */
public class FlareStackBlockEntity extends BlockEntity implements IHaveGoggleInformation {

	/** Millibuckets the stack holds. */
	public static final int CAPACITY = 1000;
	/** Millibuckets burned in each 10-tick look: 50 mB a second. */
	public static final int BURN_PER_LOOK = 25;

	private final FluidTank tank = new FluidTank(CAPACITY, CEFluids::isUsedOil) {
		@Override
		protected void onContentsChanged() {
			setChanged();
		}
	};
	/** Whether oil was burning at the last look. Sent to the client, so the flame can be bigger and the smoke black. */
	private boolean oilFlame;
	private final IFluidHandler handler = new Intake();
	private final Emissions emissions = new Emissions();

	public FlareStackBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public int stored() {
		return tank.getFluidAmount();
	}

	public boolean oilFlame() {
		return oilFlame;
	}

	/**
	 * What goggles say: whether it is burning Used Oil off (the flame is what the client knows; the tank is not sent), and
	 * what it takes when it is not.
	 */
	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.flare_stack")
			.forGoggles(tooltip);
		if (oilFlame)
			CELang.translate("goggles.flare_stack.burning", BURN_PER_LOOK * 2)
				.style(ChatFormatting.GOLD)
				.forGoggles(tooltip, 1);
		else
			CELang.translate("goggles.flare_stack.idle")
				.style(ChatFormatting.GRAY)
				.forGoggles(tooltip, 1);
		if (isPlayerSneaking)
			CELang.translate("goggles.flare_stack.hint")
				.style(ChatFormatting.DARK_GRAY)
				.forGoggles(tooltip, 1);
		return true;
	}

	/** The pipe-facing handler of a side; nothing from the top. */
	public @Nullable IFluidHandler fluidCapability(@Nullable Direction side) {
		return side == Direction.UP ? null : handler;
	}

	/** Burns one look's worth of oil. Returns whether any burned. */
	boolean burn() {
		boolean burned = false;
		if (!tank.isEmpty()) {
			int mb = tank.drain(BURN_PER_LOOK, IFluidHandler.FluidAction.EXECUTE)
				.getAmount();
			burned = mb > 0;
			if (burned)
				pollute(mb);
		}
		if (burned != oilFlame) {
			oilFlame = burned;
			setChanged();
			if (level != null)
				level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
		}
		return burned;
	}

	/** With Pollution of the Realms installed, puts the gas of the oil just burned into the air above the stack. */
	private void pollute(int mb) {
		if (level == null || level.isClientSide || !PollutionCompat.active())
			return;
		var fuel = CEDataMaps.fuel(CEFluids.USED_OIL.get());
		double dirt = fuel == null ? 1 : fuel.sulfur();
		emissions.add(mb * Emissions.FLARE_DIRT, 0, dirt, CEConfig.POLLUTION_RATE.get(), CEConfig.CARBON_RATE.get(),
			CEConfig.SULFUR_RATE.get());
		PollutionCompat.releaseAbove(level, worldPosition, emissions.takeCarbon(), emissions.takeSulfur());
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tank.writeToNBT(registries, tag);
		tag.putBoolean("OilFlame", oilFlame);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		tank.readFromNBT(registries, tag);
		oilFlame = tag.getBoolean("OilFlame");
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.putBoolean("OilFlame", oilFlame);
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** Fills only; nothing can be drained out of a stack by a pipe. */
	private final class Intake implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public FluidStack getFluidInTank(int index) {
			return tank.getFluid();
		}

		@Override
		public int getTankCapacity(int index) {
			return CAPACITY;
		}

		@Override
		public boolean isFluidValid(int index, FluidStack stack) {
			return CEFluids.isUsedOil(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return tank.fill(resource, action);
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}
}
