package example.opposed;

import com.createengines.api.ApiVersion;
import com.createengines.api.EngineExtensions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * A worked example of an <b>engine-type addon</b> for Create: Engine Engineer: an opposed-piston two-stroke diesel. Where the
 * racing addon changes the mod's own cylinder with data, this one brings a cylinder of its own, with its own bore, tank and fuel supply, and the mod's own gas, ignition and burn, put on the crank through {@link EngineExtensions} (docs/ADDONS.md, "A provider and a source").
 *
 * <p>The pieces: {@link OpposedPistonSource} is the engine physics, {@link OpposedPistonProvider} finds the cylinders on an
 * engine, and {@link OpposedCylinderBlock} with its block entity is what the player places and pipes diesel into.
 *
 * <p>It needs API 1.5: a source can offer itself to the dynamometer (1.4), burns from the tank of a block it names (the engine's fuel feed) and gets its gas, injection and burn from the mod's combustion chamber (1.5).
 */
@Mod(OpposedAddon.ID)
public class OpposedAddon {

	public static final String ID = "opposed_addon";
	static final Logger LOGGER = LoggerFactory.getLogger(ID);

	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
	private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);

	public static final DeferredBlock<OpposedCylinderBlock> CYLINDER = BLOCKS.register("opposed_cylinder",
		() -> new OpposedCylinderBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_GRAY)
			.strength(3.5f, 6)
			.requiresCorrectToolForDrops()
			.noOcclusion()));

	public static final DeferredItem<BlockItem> CYLINDER_ITEM = ITEMS.register("opposed_cylinder",
		() -> new BlockItem(CYLINDER.get(), new Item.Properties()));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OpposedCylinderBlockEntity>> CYLINDER_ENTITY =
		ENTITIES.register("opposed_cylinder",
			() -> BlockEntityType.Builder.of(OpposedCylinderBlockEntity::new, CYLINDER.get())
				.build(null));

	public OpposedAddon(IEventBus modBus) {
		if (!ApiVersion.isAtLeast(1, 5))
			throw new IllegalStateException("This addon needs Create: Engine Engineer with API 1.5 or newer, not " + ApiVersion.VERSION);
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		ENTITIES.register(modBus);
		modBus.addListener((RegisterCapabilitiesEvent event) -> event
			.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CYLINDER_ENTITY.get(), (cylinder, side) -> cylinder.tank()));
		modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
			if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS)
				event.accept(CYLINDER_ITEM.get());
		});
		modBus.addListener((FMLCommonSetupEvent event) -> event
			.enqueueWork(() -> EngineExtensions.register(new OpposedPistonProvider())));
	}
}
