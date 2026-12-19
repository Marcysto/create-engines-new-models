package com.createengines.forge.shim;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Posted once on the mod bus at common setup, by {@link ShimEvents}. */
public class RegisterDataMapTypesEvent extends Event implements IModBusEvent {

	public void register(DataMapType<?, ?> type) {
		DataMapType.register(type);
	}
}
