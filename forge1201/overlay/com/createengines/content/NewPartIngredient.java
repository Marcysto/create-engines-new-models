package com.createengines.content;

import java.util.stream.Stream;

import com.google.gson.JsonObject;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Hand-ported (Forge 47 ingredients are classes with serializers): takes one item only when it is new,
 * {@code {"type": "create_engines:new_part", "item": "..."}}, the same JSON as the main build's.
 */
public final class NewPartIngredient extends AbstractIngredient {

	private final Item item;

	public NewPartIngredient(Item item) {
		super(Stream.of(new Ingredient.ItemValue(new ItemStack(item))));
		this.item = item;
	}

	public Item item() {
		return item;
	}

	@Override
	public boolean test(ItemStack stack) {
		return stack != null && stack.is(item) && WearService.isNew(stack);
	}

	/** Not simple: whether a stack matches depends on its data, not on its item alone. */
	@Override
	public boolean isSimple() {
		return false;
	}

	@Override
	public IIngredientSerializer<? extends Ingredient> getSerializer() {
		return Serializer.INSTANCE;
	}

	@Override
	public JsonObject toJson() {
		JsonObject json = new JsonObject();
		json.addProperty("type", CraftingHelper.getID(Serializer.INSTANCE)
			.toString());
		json.addProperty("item", ForgeRegistries.ITEMS.getKey(item)
			.toString());
		return json;
	}

	public static final class Serializer implements IIngredientSerializer<NewPartIngredient> {

		public static final Serializer INSTANCE = new Serializer();

		@Override
		public NewPartIngredient parse(JsonObject json) {
			return new NewPartIngredient(GsonHelper.getAsItem(json, "item"));
		}

		@Override
		public NewPartIngredient parse(FriendlyByteBuf buffer) {
			return new NewPartIngredient(buffer.readRegistryIdUnsafe(ForgeRegistries.ITEMS));
		}

		@Override
		public void write(FriendlyByteBuf buffer, NewPartIngredient ingredient) {
			buffer.writeRegistryIdUnsafe(ForgeRegistries.ITEMS, ingredient.item);
		}
	}
}
