package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.content.fuel.FuelLiquidBlock;
import com.tterrag.registrate.builders.FluidBuilder;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import com.tterrag.registrate.util.entry.FluidEntry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.generators.loaders.DynamicFluidContainerModelBuilder;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

public final class CEFluids {

	private static final ResourceLocation THIN_STILL = CreateEngines.asResource("block/fluid/thin_still");
	private static final ResourceLocation THIN_FLOW = CreateEngines.asResource("block/fluid/thin_flow");
	private static final ResourceLocation THICK_STILL = CreateEngines.asResource("block/fluid/thick_still");
	private static final ResourceLocation THICK_FLOW = CreateEngines.asResource("block/fluid/thick_flow");
	private static final ResourceLocation NITROUS_STILL = CreateEngines.asResource("block/fluid/nitrous_still");
	private static final ResourceLocation NITROUS_FLOW = CreateEngines.asResource("block/fluid/nitrous_flow");

	private static final int PLANT_OIL_COLOUR = 0xFF6E4A1A;
	private static final int DIESEL_COLOUR = 0xFFC7A93B;
	private static final int GASOLINE_COLOUR = 0xFFE6D27A;
	private static final int KEROSENE_COLOUR = 0xFFE3B66A;
	private static final int METHANOL_COLOUR = 0xFFC9BCE6;
	private static final int ENGINE_OIL_COLOUR = 0xFFD99A1E;
	private static final int SUGAR_MASH_COLOUR = 0xFFB89A5E;
	private static final int ETHANOL_COLOUR = 0xFFC9E8EC;
	private static final int GLYCERIN_COLOUR = 0xFFE3D9A0;
	private static final int USED_OIL_COLOUR = 0xFF7F7A74;
	private static final int COOLANT_COLOUR = 0xFF6CE02E;
	private static final int NITROUS_COLOUR = 0xFFDDF2FA;
	private static final int NITRE_COLOUR = 0xFFE4E6A8;

	public static final FluidEntry<BaseFlowingFluid.Flowing> PLANT_OIL =
		REGISTRATE.fluid("plant_oil", THICK_STILL, THICK_FLOW, tinted(PLANT_OIL_COLOUR))
			.lang("Plant Oil")
			.properties(b -> b.viscosity(1500)
				.density(920))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(20)
				.slopeFindDistance(3)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block(FuelLiquidBlock::new)
			.properties(p -> p.mapColor(MapColor.TERRACOTTA_BROWN))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	public static final FluidEntry<BaseFlowingFluid.Flowing> DIESEL =
		REGISTRATE.fluid("diesel", THIN_STILL, THIN_FLOW, tinted(DIESEL_COLOUR))
			.lang("Diesel")
			.properties(b -> b.viscosity(1200)
				.density(840))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(15)
				.slopeFindDistance(3)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block(FuelLiquidBlock::new)
			.properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** Too hard to light by compression alone: it burns only in an engine with spark plugs. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> GASOLINE =
		REGISTRATE.fluid("gasoline", THIN_STILL, THIN_FLOW, tinted(GASOLINE_COLOUR))
			.lang("Gasoline")
			.properties(b -> b.viscosity(600)
				.density(740))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(10)
				.slopeFindDistance(4)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block(FuelLiquidBlock::new)
			.properties(p -> p.mapColor(MapColor.COLOR_YELLOW))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** Lubricates an engine's moving parts: a thick, dark oil, made from plant oil. Not a fuel. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> ENGINE_OIL =
		REGISTRATE.fluid("engine_oil", THICK_STILL, THICK_FLOW, tinted(ENGINE_OIL_COLOUR))
			.lang("Engine Oil")
			.properties(b -> b.viscosity(2500)
				.density(880))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(25)
				.slopeFindDistance(2)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block()
			.properties(p -> p.mapColor(MapColor.COLOR_ORANGE))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** Crushed and watered sugar crops, ready to ferment: the first step towards ethanol. Not a fuel. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> SUGAR_MASH =
		REGISTRATE.fluid("sugar_mash", THICK_STILL, THICK_FLOW, tinted(SUGAR_MASH_COLOUR))
			.lang("Sugar Mash")
			.properties(b -> b.viscosity(2000)
				.density(1100))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(25)
				.slopeFindDistance(2)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block()
			.properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** The cut between diesel and gasoline: a spark fuel with more energy than diesel, that holds out against boost better than gasoline. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> KEROSENE =
		REGISTRATE.fluid("kerosene", THIN_STILL, THIN_FLOW, tinted(KEROSENE_COLOUR))
			.lang("Kerosene")
			.properties(b -> b.viscosity(700)
				.density(800))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(10)
				.slopeFindDistance(4)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block(FuelLiquidBlock::new)
			.properties(p -> p.mapColor(MapColor.COLOR_ORANGE))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** Wood spirit: a spark fuel with little energy in the bucket that boost will hardly light early. Made from logs and water. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> METHANOL =
		REGISTRATE.fluid("methanol", THIN_STILL, THIN_FLOW, tinted(METHANOL_COLOUR))
			.lang("Methanol")
			.properties(b -> b.viscosity(600)
				.density(790))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(10)
				.slopeFindDistance(4)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block(FuelLiquidBlock::new)
			.properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** Distilled from mash. Too hard to light by compression, so it burns only with a spark plug, and boost will not light it early. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> ETHANOL =
		REGISTRATE.fluid("ethanol", THIN_STILL, THIN_FLOW, tinted(ETHANOL_COLOUR))
			.lang("Ethanol")
			.properties(b -> b.viscosity(500)
				.density(790))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(10)
				.slopeFindDistance(4)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block(FuelLiquidBlock::new)
			.properties(p -> p.mapColor(MapColor.ICE))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** What is left when plant oil is made into diesel with ethanol. It thickens engine oil. Not a fuel. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> GLYCERIN =
		REGISTRATE.fluid("glycerin", THICK_STILL, THICK_FLOW, tinted(GLYCERIN_COLOUR))
			.lang("Glycerin")
			.properties(b -> b.viscosity(3000)
				.density(1260))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(30)
				.slopeFindDistance(2)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block()
			.properties(p -> p.mapColor(MapColor.SAND))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/**
	 * Engine oil that has been through an engine. An oil pan with an exchange setting pushes it out as it takes fresh oil
	 * in, and it has to go somewhere: burned as a poor fuel, refined back into oil, coked into charcoal, or let go.
	 */
	public static final FluidEntry<BaseFlowingFluid.Flowing> USED_OIL =
		REGISTRATE.fluid("used_oil", THICK_STILL, THICK_FLOW, tinted(USED_OIL_COLOUR))
			.lang("Used Oil")
			.properties(b -> b.viscosity(3000)
				.density(900))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(30)
				.slopeFindDistance(2)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block(FuelLiquidBlock::new)
			.properties(p -> p.mapColor(MapColor.COLOR_BLACK))
			.build()
			.bucket()
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** Water thickened with glycerin so it carries more heat before it boils. Cools an engine; not a fuel. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> COOLANT =
		REGISTRATE.fluid("coolant", THIN_STILL, THIN_FLOW, tinted(COOLANT_COLOUR))
			.lang("Engine Coolant")
			.properties(b -> b.viscosity(1100)
				.density(1030))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(10)
				.slopeFindDistance(4)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block()
			.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GREEN))
			.lang("Engine Coolant")
			.build()
			.bucket()
			.lang("Engine Coolant Bucket")
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/**
	 * Nitrous oxide condensed to a liquid; it boils at about -89 C, so it is drawn as a clear, pale liquid that boils: a restless
	 * surface with small bubbles rising. It carries oxygen and nothing in it burns, so it is no fuel, lubricant or coolant and
	 * its block is inert (no {@link FuelLiquidBlock}): spilled or stored it adds no fire.
	 */
	public static final FluidEntry<BaseFlowingFluid.Flowing> NITROUS_OXIDE =
		REGISTRATE.fluid("nitrous_oxide", NITROUS_STILL, NITROUS_FLOW, tinted(NITROUS_COLOUR))
			.lang("Liquid Nitrous Oxide")
			.properties(b -> b.viscosity(400)
				.density(1220)
				.temperature(184))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(8)
				.slopeFindDistance(4)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block()
			.properties(p -> p.mapColor(MapColor.ICE))
			.lang("Liquid Nitrous Oxide")
			.build()
			.bucket()
			.lang("Liquid Nitrous Oxide Bucket")
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** Nitre dissolved in water: the feed of the route that makes liquid nitrous oxide. Inert, and no fuel, oil or coolant. */
	public static final FluidEntry<BaseFlowingFluid.Flowing> NITRE_SOLUTION =
		REGISTRATE.fluid("nitre_solution", THIN_STILL, THIN_FLOW, tinted(NITRE_COLOUR))
			.lang("Nitre Solution")
			.properties(b -> b.viscosity(1100)
				.density(1100))
			.fluidProperties(p -> p.levelDecreasePerBlock(2)
				.tickRate(10)
				.slopeFindDistance(4)
				.explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block()
			.properties(p -> p.mapColor(MapColor.COLOR_YELLOW))
			.lang("Nitre Solution")
			.build()
			.bucket()
			.lang("Nitre Solution Bucket")
			.model(CEFluids::bucketModel)
			.build()
			.register();

	/** How well water carries heat compared with a proper coolant. */
	public static final double WATER_COOLING = 0.5;

	private CEFluids() {
	}

	public static void register() {
	}

	/** Whether a fluid is liquid nitrous oxide. */
	public static boolean isNitrous(FluidStack stack) {
		return stack != null && !stack.isEmpty() && stack.getFluid()
			.isSame(NITROUS_OXIDE.get());
	}

	public static boolean isEngineOil(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid()
			.isSame(ENGINE_OIL.get());
	}

	/** How well plant oil lubricates next to engine oil: a poor man's oil that thins and breaks down quickly. */
	public static final double PLANT_OIL_LUBRICITY = 0.6;

	/** Anything an engine's oil tank will take: engine oil, another mod's full-strength lubricant, or plant oil in a pinch. */
	public static boolean isLubricant(FluidStack stack) {
		return lubricity(stack) > 0;
	}

	/** How well a fluid lubricates, as a share of engine oil: 0 if it will not oil an engine at all. */
	public static double lubricity(FluidStack stack) {
		if (stack.isEmpty())
			return 0;
		if (stack.getFluid()
			.isSame(ENGINE_OIL.get()))
			return 1;
		Fluid fluid = stack.getFluid();
		if (fluid.builtInRegistryHolder()
			.is(LUBRICANTS))
			return 1;
		return fluid.isSame(PLANT_OIL.get()) || fluid.builtInRegistryHolder()
			.is(POOR_LUBRICANTS) ? PLANT_OIL_LUBRICITY : 0;
	}

	/**
	 * Other mods' lubricating oils, as good as engine oil in a running engine. They are not engine oil: an oil exchange burns them
	 * off and makes no used oil, so one can never be recycled into this mod's engine oil.
	 */
	public static final TagKey<Fluid> LUBRICANTS =
		TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath(CreateEngines.MOD_ID, "lubricants"));

	/** Plant oils from any mod ({@code c:plantoil}, {@code c:vegetable_oil}, {@code c:seed_oil}...): oil enough for an engine in a pinch. */
	public static final TagKey<Fluid> POOR_LUBRICANTS =
		TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath(CreateEngines.MOD_ID, "poor_lubricants"));

	public static boolean isUsedOil(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid()
			.isSame(USED_OIL.get());
	}

	/** Coolant, or plain water for an engine that does not need the good stuff. */
	public static boolean isCoolant(FluidStack stack) {
		return coolingQuality(stack) > 0;
	}

	/** How well a fluid carries heat away, as a share of a proper coolant: 0 if it will not cool an engine at all. */
	public static double coolingQuality(FluidStack stack) {
		if (stack.isEmpty())
			return 0;
		Fluid fluid = stack.getFluid();
		if (fluid.isSame(COOLANT.get()) || fluid.builtInRegistryHolder()
			.is(COOLANTS))
			return 1;
		return fluid.isSame(Fluids.WATER) ? WATER_COOLING : 0;
	}

	/** Other mods' coolants, as good as this mod's Engine Coolant in an oil pan or a Radiator. */
	public static final TagKey<Fluid> COOLANTS =
		TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath(CreateEngines.MOD_ID, "coolants"));

	/** A standard bucket with the fluid drawn inside, so buckets need no textures of their own. */
	private static void bucketModel(DataGenContext<Item, BucketItem> context, RegistrateItemModelProvider provider) {
		provider.withExistingParent(context.getName(), ResourceLocation.fromNamespaceAndPath("neoforge", "item/bucket"))
			.customLoader(DynamicFluidContainerModelBuilder::begin)
			.fluid(context.get().content);
	}

	/** The mod's greyscale fluid textures, tinted to a fixed colour. */
	private static FluidBuilder.FluidTypeFactory tinted(int argb) {
		// A fluid type has no sounds of its own, and a bucket poured into a tank or scooped from one is silent without them
		return (properties, still, flow) -> new FluidType(properties
			.sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
			.sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {
			@Override
			public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
				consumer.accept(new IClientFluidTypeExtensions() {
					@Override
					public ResourceLocation getStillTexture() {
						return still;
					}

					@Override
					public ResourceLocation getFlowingTexture() {
						return flow;
					}

					@Override
					public int getTintColor() {
						return argb;
					}

					@Override
					public int getTintColor(FluidStack stack) {
						return argb;
					}

					@Override
					public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
						return argb;
					}
				});
			}
		};
	}
}
