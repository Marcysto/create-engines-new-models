package com.createengines.registry;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import com.createengines.CreateEngines;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.jerrycan.JerryCanBlockEntity;
import com.createengines.content.muffler.SootTrapBlockEntity;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.content.refinery.ColumnPortBlockEntity;
import com.createengines.content.refinery.FlareStackBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;

/**
 * Port only: what the main build registers in {@code CEBlockEntities.registerCapabilities}, attached to each block entity
 * as it is made. port.py fails when a block entity the main build registers is missing here.
 */
public final class CECapabilities {

	private CECapabilities() {
	}

	public static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
		BlockEntity be = event.getObject();
		Provider provider = new Provider();
		if (be instanceof CylinderHeadBlockEntity head)
			provider.add(ForgeCapabilities.FLUID_HANDLER, side -> head.fluidCapability());
		else if (be instanceof RotorHousingBlockEntity housing)
			provider.add(ForgeCapabilities.FLUID_HANDLER, side -> housing.fluidCapability());
		else if (be instanceof PackedEngineBlockEntity pack)
			provider.add(ForgeCapabilities.FLUID_HANDLER, pack::fluidCapability);
		else if (be instanceof JerryCanBlockEntity can)
			provider.add(ForgeCapabilities.FLUID_HANDLER, side -> can.fluidCapability());
		else if (be instanceof SumpBlockEntity sump)
			provider.add(ForgeCapabilities.FLUID_HANDLER, side -> sump.fluidCapability());
		else if (be instanceof RadiatorBlockEntity radiator)
			provider.add(ForgeCapabilities.FLUID_HANDLER, side -> radiator.fluidCapability());
		else if (be instanceof NitrousVaporiserBlockEntity vaporiser)
			provider.add(ForgeCapabilities.FLUID_HANDLER, vaporiser::fluidCapability);
		else if (be instanceof ColumnPortBlockEntity port) {
			provider.add(ForgeCapabilities.FLUID_HANDLER, side -> port.fluidCapability());
			provider.add(ForgeCapabilities.ITEM_HANDLER, side -> port.itemCapability());
		} else if (be instanceof FlareStackBlockEntity flare)
			provider.add(ForgeCapabilities.FLUID_HANDLER, flare::fluidCapability);
		else if (be instanceof SootTrapBlockEntity trap)
			provider.add(ForgeCapabilities.ITEM_HANDLER, side -> trap.itemCapability());
		else if (be instanceof AlternatorBlockEntity alternator)
			provider.add(ForgeCapabilities.ENERGY, side -> alternator.energyOutput());
		else if (be instanceof BatteryBlockEntity battery)
			provider.add(ForgeCapabilities.ENERGY, side -> battery.energyOutput());
		else
			return;
		event.addCapability(CreateEngines.asResource("capabilities"), provider);
		event.addListener(provider::invalidate);
	}

	private static final class Provider implements ICapabilityProvider {

		private final Map<Capability<?>, Function<Direction, ?>> handlers = new HashMap<>();
		private final Map<Capability<?>, Map<Direction, LazyOptional<Object>>> made = new HashMap<>();

		<T> void add(Capability<T> capability, Function<Direction, T> handler) {
			handlers.put(capability, handler);
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
			Function<Direction, ?> handler = handlers.get(capability);
			if (handler == null || handler.apply(side) == null)
				return LazyOptional.empty();
			// A handler that is rebuilt (a head's two tanks combined) is asked for again once the old one is dropped
			Map<Direction, LazyOptional<Object>> bySide = made.computeIfAbsent(capability, c -> new HashMap<>());
			LazyOptional<Object> held = bySide.computeIfAbsent(side, s -> LazyOptional.of(() -> handler.apply(s)));
			return held.cast();
		}

		void invalidate() {
			made.values()
				.forEach(bySide -> bySide.values()
					.forEach(LazyOptional::invalidate));
			made.clear();
		}
	}
}
