package com.createengines.content.refinery;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.Heat;
import com.createengines.engine.sim.RefiningRoute;
import com.createengines.forge.shim.RecipeHolder;
import com.createengines.registry.CERecipes;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.simibubi.create.foundation.fluid.FluidIngredient;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * One route a refining column can run, as a data file in {@code data/<namespace>/recipe/refining/}:
 * <pre>{@code
 * {
 *   "type": "create_engines:refining",
 *   "feed": { "fluid": "create_engines:plant_oil", "amount": 1000 },
 *   "product": { "id": "create_engines:diesel", "amount": 1100 },
 *   "heat": "heated",
 *   "speed": 1.0,
 *   "catalyst": { "ingredient": { "tag": "minecraft:coals" }, "feed_per_item": 1000 }
 * }
 * }</pre>
 * {@code feed} and {@code product} give the ratio: 1000 mB of feed makes 1100 mB of product here, however fast the
 * column runs. {@code feed} may name a fluid tag instead of a fluid. {@code heat} is {@code none}, {@code heated} or
 * {@code superheated}, and is optional (it defaults to {@code heated}), like {@code speed} (how fast this route runs
 * against the column's top rate, default 1). {@code catalyst} is optional: one item of it is used up for every
 * {@code feed_per_item} mB of feed. {@code compression} is optional too (default {@code false}): a route that makes its product by
 * compressing a gas needs a Compression Condenser, turning on a shaft, set against the column. {@code bed} is optional as well
 * (default {@code false}): a route that needs a catalyst bed needs a working Catalyst Section in the column's body.
 * <p>
 * Port only: Forge 1.20.1 has no codecs for recipes, so the same file is read by hand. Keep the two in step.
 * <p>
 * The format joins the 1.x promise on the day it ships, so a field may be added but never changed or removed.
 */
public final class RefiningRecipe implements Recipe<Container> {

	/** What the feed tank may hold, and the amount the route's ratio is counted from. */
	public record Feed(FluidIngredient ingredient) {
		public int amount() {
			return ingredient.getRequiredAmount();
		}

		public FluidStack[] getFluids() {
			return ingredient.getMatchingFluidStacks()
				.toArray(FluidStack[]::new);
		}
	}

	/** An item the route uses up: one for every {@code feedPerItem} mB of feed. */
	public record Catalyst(Ingredient ingredient, int feedPerItem) {
	}

	private final ResourceLocation id;
	private final Feed feed;
	private final FluidStack product;
	private final Heat heat;
	private final double speed;
	@Nullable
	private final Catalyst catalyst;
	private final boolean compression;
	private final boolean bed;

	public RefiningRecipe(ResourceLocation id, Feed feed, FluidStack product, Heat heat, double speed, Optional<Catalyst> catalyst,
						  boolean compression, boolean bed) {
		this.id = id;
		this.compression = compression;
		this.bed = bed;
		this.feed = feed;
		this.product = product;
		this.heat = heat;
		this.speed = speed;
		this.catalyst = catalyst.orElse(null);
	}

	public Feed feed() {
		return feed;
	}

	public FluidStack product() {
		return product;
	}

	public Heat heat() {
		return heat;
	}

	public double speed() {
		return speed;
	}

	@Nullable
	public Catalyst catalyst() {
		return catalyst;
	}

	/** Whether the route makes its product by compressing a gas, so it needs a running Compression Condenser against the column. */
	public boolean compression() {
		return compression;
	}

	/** Whether the route needs a working Catalyst Section in the column's body. */
	public boolean bed() {
		return bed;
	}

	/** The numbers the simulation runs on. */
	public RefiningRoute route() {
		return new RefiningRoute(feed.amount(), product.getAmount(), heat, catalyst == null ? 0 : catalyst.feedPerItem(), speed);
	}

	/** Every route there is, each with its name. */
	public static List<RecipeHolder<RefiningRecipe>> all(Level level) {
		return level.getRecipeManager()
			.getAllRecipesFor(CERecipes.REFINING.get())
			.stream()
			.map(r -> new RecipeHolder<>(r.getId(), r))
			.toList();
	}

	/**
	 * The route a base of this heat runs for this feed (whatever the amount, which is a tank's content and not a batch): among the recipes that take it and ask no more heat than the base
	 * has, the one that asks for the most, since a hotter base is what that recipe is for.
	 */
	public static Optional<RecipeHolder<RefiningRecipe>> find(Level level, FluidStack feed, Heat baseHeat) {
		return find(level, feed, baseHeat, ItemStack.EMPTY);
	}

	/**
	 * As {@link #find(Level, FluidStack, Heat)}, but when the column holds a catalyst that one of those recipes takes, only the
	 * recipes that take it are looked at: a feed with two routes at one heat (diesel to gasoline with blaze powder, or to kerosene
	 * with glowstone) goes the way of the catalyst in the slot. A catalyst none of them takes, or none at all, changes nothing, so a
	 * feed that has one route runs it as before. Ties are broken by the recipe's name, the earlier one first, so the same
	 * column picks the same route every time (an empty slot over diesel is the gasoline route, as it always was).
	 */
	public static Optional<RecipeHolder<RefiningRecipe>> find(Level level, FluidStack feed, Heat baseHeat, ItemStack catalystHeld) {
		List<RecipeHolder<RefiningRecipe>> all = all(level);
		List<RecipeHolder<RefiningRecipe>> fits = all.stream()
			.filter(r -> r.value().feed.ingredient().test(feed) && baseHeat.satisfies(r.value().heat))
			.toList();
		if (!catalystHeld.isEmpty()) {
			List<RecipeHolder<RefiningRecipe>> taking = fits.stream()
				.filter(r -> r.value().catalyst != null && r.value().catalyst.ingredient().test(catalystHeld))
				.toList();
			if (!taking.isEmpty())
				fits = taking;
		}
		return fits.stream()
			.max(Comparator.<RecipeHolder<RefiningRecipe>>comparingInt(r -> r.value().heat.ordinal())
				.thenComparingDouble(r -> r.value().route().yield())
				.thenComparing(r -> r.id().toString(), Comparator.reverseOrder()));
	}

	/** The route of this name as the data packs have it now, or null when they no longer have it or it no longer takes this feed at this heat. */
	@Nullable
	public static RecipeHolder<RefiningRecipe> renewed(Level level, ResourceLocation id, FluidStack feed, Heat baseHeat) {
		for (RecipeHolder<RefiningRecipe> route : all(level))
			if (route.id().equals(id))
				return route.value().feed.ingredient().test(feed) && baseHeat.satisfies(route.value().heat) ? route : null;
		return null;
	}

	/** Whether any route takes this fluid as feed, at any heat. */
	public static boolean takesFeed(Level level, FluidStack feed) {
		return !feed.isEmpty() && all(level).stream()
			.anyMatch(r -> r.value().feed.ingredient().test(feed));
	}

	/** Whether any route makes this fluid as its product. */
	public static boolean makes(Level level, FluidStack product) {
		return !product.isEmpty() && all(level).stream()
			.anyMatch(r -> r.value().product.getFluid() == product.getFluid());
	}

	/** Whether any route uses this item as its catalyst. */
	public static boolean takesCatalyst(Level level, ItemStack stack) {
		return !stack.isEmpty() && all(level).stream()
			.anyMatch(r -> r.value().catalyst != null && r.value().catalyst.ingredient().test(stack));
	}

	@Override
	public boolean matches(Container input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(Container input, RegistryAccess registries) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Override
	public ItemStack getResultItem(RegistryAccess registries) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public ResourceLocation getId() {
		return id;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return CERecipes.REFINING_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType() {
		return CERecipes.REFINING.get();
	}

	public static final class Serializer implements RecipeSerializer<RefiningRecipe> {

		@Override
		public RefiningRecipe fromJson(ResourceLocation id, JsonObject json) {
			Heat heat = Heat.HEATED;
			if (json.has("heat")) {
				String name = GsonHelper.getAsString(json, "heat");
				heat = Heat.fromName(name);
				if (heat == null || heat == Heat.LOW)
					throw new JsonSyntaxException("Unknown heat '" + name + "', expected none, heated or superheated");
			}
			double speed = GsonHelper.getAsDouble(json, "speed", 1.0);
			if (!(speed >= 0.01 && speed <= 100))
				throw new JsonSyntaxException("speed must be from 0.01 to 100: " + speed);
			Optional<Catalyst> catalyst = Optional.empty();
			if (json.has("catalyst")) {
				JsonObject entry = GsonHelper.getAsJsonObject(json, "catalyst");
				catalyst = Optional.of(new Catalyst(Ingredient.fromJson(entry.get("ingredient"), false),
					positive(GsonHelper.getAsInt(entry, "feed_per_item"), "feed_per_item")));
			}
			return new RefiningRecipe(id, feed(GsonHelper.getAsJsonObject(json, "feed")),
				product(GsonHelper.getAsJsonObject(json, "product")), heat, speed, catalyst,
				GsonHelper.getAsBoolean(json, "compression", false), GsonHelper.getAsBoolean(json, "bed", false));
		}

		private static int positive(int value, String name) {
			if (value <= 0)
				throw new JsonSyntaxException(name + " must be above 0: " + value);
			return value;
		}

		private static Feed feed(JsonObject json) {
			int amount = positive(GsonHelper.getAsInt(json, "amount", 1000), "amount");
			if (json.has("tag")) {
				TagKey<Fluid> tag = TagKey.create(Registries.FLUID, new ResourceLocation(GsonHelper.getAsString(json, "tag")));
				return new Feed(FluidIngredient.fromTag(tag, amount));
			}
			return new Feed(FluidIngredient.fromFluid(fluid(GsonHelper.getAsString(json, "fluid")), amount));
		}

		private static FluidStack product(JsonObject json) {
			return new FluidStack(fluid(GsonHelper.getAsString(json, "id")),
				positive(GsonHelper.getAsInt(json, "amount"), "amount"));
		}

		private static Fluid fluid(String name) {
			ResourceLocation id = new ResourceLocation(name);
			if (!ForgeRegistries.FLUIDS.containsKey(id))
				throw new JsonSyntaxException("Unknown fluid '" + name + "'");
			return ForgeRegistries.FLUIDS.getValue(id);
		}

		@Override
		public RefiningRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
			Feed feed = new Feed(FluidIngredient.read(buf));
			FluidStack product = FluidStack.readFromPacket(buf);
			Heat heat = buf.readEnum(Heat.class);
			double speed = buf.readDouble();
			Optional<Catalyst> catalyst = buf.readBoolean()
				? Optional.of(new Catalyst(Ingredient.fromNetwork(buf), buf.readVarInt()))
				: Optional.empty();
			return new RefiningRecipe(id, feed, product, heat, speed, catalyst, buf.readBoolean(), buf.readBoolean());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buf, RefiningRecipe r) {
			r.feed.ingredient()
				.write(buf);
			r.product.writeToPacket(buf);
			buf.writeEnum(r.heat);
			buf.writeDouble(r.speed);
			buf.writeBoolean(r.catalyst != null);
			if (r.catalyst != null) {
				r.catalyst.ingredient()
					.toNetwork(buf);
				buf.writeVarInt(r.catalyst.feedPerItem());
			}
			buf.writeBoolean(r.compression);
			buf.writeBoolean(r.bed);
		}
	}
}
