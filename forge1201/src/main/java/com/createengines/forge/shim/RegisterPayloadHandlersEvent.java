package com.createengines.forge.shim;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Posted once on the mod bus at common setup, by {@link ShimEvents}. */
public class RegisterPayloadHandlersEvent extends Event implements IModBusEvent {

	public PayloadRegistrar registrar(String version) {
		return new PayloadRegistrar(version);
	}
}
