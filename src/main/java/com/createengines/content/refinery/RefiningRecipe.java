package com.createengines.content.refinery;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.Heat;
import com.createengines.engine.sim.RefiningRoute;
import com.createengines.registry.CERecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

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
 * The format joins the 1.x promise on the day it ships, so a field may be added but never changed or removed.
 */
public final class RefiningRecipe implements Recipe<RefiningRecipe.NoInput> {

	/** Refining reads no items from a crafting grid: the column holds its own tanks. */
	public record NoInput() implements RecipeInput {
		@Override
		public ItemStack getItem(int slot) {
			return ItemStack.EMPTY;
		}

		@Override
		public int size() {
			return 0;
		}
	}

	/** An item the route uses up: one for every {@code feedPerItem} mB of feed. */
	public record Catalyst(Ingredient ingredient, int feedPerItem) {
		public static final Codec<Catalyst> CODEC = RecordCodecBuilder.create(i -> i.group(
				Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Catalyst::ingredient),
				ExtraCodecs.POSITIVE_INT.fieldOf("feed_per_item").forGetter(Catalyst::feedPerItem))
			.apply(i, Catalyst::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Catalyst> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, Catalyst::ingredient,
			ByteBufCodecs.VAR_INT, Catalyst::feedPerItem,
			Catalyst::new);
	}

	private static final Codec<Heat> HEAT_CODEC = Codec.STRING.comapFlatMap(
		name -> {
			Heat heat = Heat.fromName(name);
			return heat == null || heat == Heat.LOW ? DataResult.error(() -> "Unknown heat '" + name + "', expected none, heated or superheated")
				: DataResult.success(heat);
		}, Heat::serializedName);
	private static final StreamCodec<RegistryFriendlyByteBuf, Heat> HEAT_STREAM_CODEC =
		ByteBufCodecs.idMapper(i -> Heat.values()[i], Heat::ordinal).cast();

	private final SizedFluidIngredient feed;
	private final FluidStack product;
	private final Heat heat;
	private final double speed;
	@Nullable
	private final Catalyst catalyst;
	private final boolean compression;
	private final boolean bed;

	public RefiningRecipe(SizedFluidIngredient feed, FluidStack product, Heat heat, double speed, Optional<Catalyst> catalyst,
						  boolean compression, boolean bed) {
		this.compression = compression;
		this.bed = bed;
		this.feed = feed;
		this.product = product;
		this.heat = heat;
		this.speed = speed;
		this.catalyst = catalyst.orElse(null);
	}

	public SizedFluidIngredient feed() {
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
		List<RecipeHolder<RefiningRecipe>> all = level.getRecipeManager().getAllRecipesFor(CERecipes.REFINING.get());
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
		for (RecipeHolder<RefiningRecipe> route : level.getRecipeManager().getAllRecipesFor(CERecipes.REFINING.get()))
			if (route.id().equals(id))
				return route.value().feed.ingredient().test(feed) && baseHeat.satisfies(route.value().heat) ? route : null;
		return null;
	}

	/** Whether any route takes this fluid as feed, at any heat. */
	public static boolean takesFeed(Level level, FluidStack feed) {
		return !feed.isEmpty() && level.getRecipeManager().getAllRecipesFor(CERecipes.REFINING.get()).stream()
			.anyMatch(r -> r.value().feed.ingredient().test(feed));
	}

	/** Whether any route makes this fluid as its product. */
	public static boolean makes(Level level, FluidStack product) {
		return !product.isEmpty() && level.getRecipeManager().getAllRecipesFor(CERecipes.REFINING.get()).stream()
			.anyMatch(r -> FluidStack.isSameFluid(r.value().product, product));
	}

	/** Whether any route uses this item as its catalyst. */
	public static boolean takesCatalyst(Level level, ItemStack stack) {
		return !stack.isEmpty() && level.getRecipeManager().getAllRecipesFor(CERecipes.REFINING.get()).stream()
			.anyMatch(r -> r.value().catalyst != null && r.value().catalyst.ingredient().test(stack));
	}

	@Override
	public boolean matches(NoInput input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(NoInput input, HolderLookup.Provider registries) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider registries) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean isSpecial() {
		return true;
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
		private static final MapCodec<RefiningRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				SizedFluidIngredient.FLAT_CODEC.fieldOf("feed").forGetter(RefiningRecipe::feed),
				FluidStack.CODEC.fieldOf("product").forGetter(RefiningRecipe::product),
				HEAT_CODEC.optionalFieldOf("heat", Heat.HEATED).forGetter(RefiningRecipe::heat),
				Codec.doubleRange(0.01, 100).optionalFieldOf("speed", 1.0).forGetter(RefiningRecipe::speed),
				Catalyst.CODEC.optionalFieldOf("catalyst").forGetter(r -> Optional.ofNullable(r.catalyst)),
				Codec.BOOL.optionalFieldOf("compression", false).forGetter(RefiningRecipe::compression),
				Codec.BOOL.optionalFieldOf("bed", false).forGetter(RefiningRecipe::bed))
			.apply(i, RefiningRecipe::new));
		private static final StreamCodec<RegistryFriendlyByteBuf, RefiningRecipe> STREAM_CODEC = StreamCodec.of(
			(buf, r) -> {
				SizedFluidIngredient.STREAM_CODEC.encode(buf, r.feed);
				FluidStack.STREAM_CODEC.encode(buf, r.product);
				HEAT_STREAM_CODEC.encode(buf, r.heat);
				ByteBufCodecs.DOUBLE.encode(buf, r.speed);
				ByteBufCodecs.optional(Catalyst.STREAM_CODEC).encode(buf, Optional.ofNullable(r.catalyst));
				ByteBufCodecs.BOOL.encode(buf, r.compression);
				ByteBufCodecs.BOOL.encode(buf, r.bed);
			},
			buf -> new RefiningRecipe(SizedFluidIngredient.STREAM_CODEC.decode(buf), FluidStack.STREAM_CODEC.decode(buf),
				HEAT_STREAM_CODEC.decode(buf), ByteBufCodecs.DOUBLE.decode(buf),
				ByteBufCodecs.optional(Catalyst.STREAM_CODEC).decode(buf), ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.BOOL.decode(buf)));

		@Override
		public MapCodec<RefiningRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, RefiningRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	}
}
