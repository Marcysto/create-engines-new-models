package com.createengines.advancement;

import com.createengines.CreateEngines;
import com.google.gson.JsonObject;

import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

/** Fires when the mod reports a {@link Milestone} by name to a player. One trigger type serves every such advancement. */
public class EventTrigger extends SimpleCriterionTrigger<EventTrigger.Instance> {

	private static final ResourceLocation ID = CreateEngines.asResource("event");

	public static final class Instance extends AbstractCriterionTriggerInstance {

		private final String event;

		public Instance(ContextAwarePredicate player, String event) {
			super(ID, player);
			this.event = event;
		}

		public String event() {
			return event;
		}

		@Override
		public JsonObject serializeToJson(SerializationContext context) {
			JsonObject json = super.serializeToJson(context);
			json.addProperty("event", event);
			return json;
		}
	}

	@Override
	public ResourceLocation getId() {
		return ID;
	}

	@Override
	protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
		return new Instance(player, GsonHelper.getAsString(json, "event"));
	}

	public void trigger(ServerPlayer player, Milestone milestone) {
		trigger(player, instance -> instance.event()
			.equals(milestone.id()));
	}

	/** The criterion an advancement uses to wait for {@code milestone}. */
	public Instance waitingFor(Milestone milestone) {
		return new Instance(ContextAwarePredicate.ANY, milestone.id());
	}
}
