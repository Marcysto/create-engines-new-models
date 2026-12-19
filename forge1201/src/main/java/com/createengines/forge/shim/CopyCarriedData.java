package com.createengines.forge.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** The loot function that puts what a {@link CarriesItemData} block entity carries onto its block's drop. */
public final class CopyCarriedData extends LootItemConditionalFunction {

	public static final LootItemFunctionType TYPE = new LootItemFunctionType(new Serializer());

	private CopyCarriedData(LootItemCondition[] conditions) {
		super(conditions);
	}

	public static LootItemFunction.Builder builder() {
		return simpleBuilder(CopyCarriedData::new);
	}

	@Override
	public LootItemFunctionType getType() {
		return TYPE;
	}

	@Override
	protected ItemStack run(ItemStack stack, LootContext context) {
		if (context.getParamOrNull(LootContextParams.BLOCK_ENTITY) instanceof CarriesItemData carrier)
			carrier.collectImplicitComponents(new CarriedData(stack));
		return stack;
	}

	private static final class Serializer extends LootItemConditionalFunction.Serializer<CopyCarriedData> {

		@Override
		public CopyCarriedData deserialize(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions) {
			return new CopyCarriedData(conditions);
		}
	}
}
