"""
The mechanical rewrites port.py applies, in order. Most of them only swap an import: the 1.21 types the mod uses that
1.20.1 lacks are written once, in src/main/java/com/createengines/forge/shim, under the same simple names.
"""
import audit_rules
import compat_rules

SHIM = 'com.createengines.forge.shim.'

# 1.21 types with a stand-in of the same name
SHIMMED = [
    r'net\.neoforged\.neoforge\.network\.registration\.(PayloadRegistrar)',
    r'net\.neoforged\.neoforge\.network\.event\.(RegisterPayloadHandlersEvent)',
    r'net\.neoforged\.neoforge\.network\.(PacketDistributor)\b',
    r'net\.neoforged\.neoforge\.event\.tick\.(ServerTickEvent|LevelTickEvent)',
    r'net\.neoforged\.neoforge\.client\.event\.(ClientTickEvent|RenderFrameEvent)',
    r'net\.neoforged\.neoforge\.registries\.datamaps\.(DataMapType|RegisterDataMapTypesEvent)',
    r'net\.minecraft\.network\.(RegistryFriendlyByteBuf)',
    r'net\.minecraft\.network\.codec\.(StreamCodec|ByteBufCodecs)',
    r'net\.minecraft\.network\.protocol\.common\.custom\.(CustomPacketPayload)',
    r'net\.minecraft\.world\.(ItemInteractionResult)',
    r'net\.minecraft\.world\.item\.crafting\.(RecipeHolder)',
    r'net\.neoforged\.neoforge\.capabilities\.(BlockCapabilityCache)',
]

DATA_MAPS = r'(?:CEDataMaps\.)?(?:FUEL|PART_STATS|PART_EFFECT|FLYWHEEL)'

BLOCK_METHODS = ('canSurvive|getAnalogOutputSignal|getBlockSupportShape|getDrops|getFluidState|getRenderShape|getShape|'
                 'getSignal|hasAnalogOutputSignal|isSignalSource|mirror|neighborChanged|onPlace|onRemove|rotate|tick|'
                 'updateShape')

# 1.21 hands the registries to everything that saves; 1.20.1 has no such argument anywhere
NO_REGISTRIES = [
    (r'(?:net\.minecraft\.core\.)?HolderLookup\.Provider registries,\s*', ''),
    (r',\s*(?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\b', ''),
    (r'\((?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)', '()'),
    (r'\(registries,\s*', '('),
    (r',\s*registries(?=\s*[,)])', ''),
    (r'\(registries\)', '()'),
    (r'\bsaveWithoutMetadata\(level\.registryAccess\(\)\)', 'saveWithoutMetadata()'),
    (r'\bloadWithComponents\((\w+), level\.registryAccess\(\)\)', r'load(\1)'),
    # the same, as the GameTests write it
    (r'\b(saveWithFullMetadata|saveWithoutMetadata|saveCustomOnly)\((?:helper\.getLevel\(\)\s*\.registryAccess\(\)|level\.registryAccess\(\)|access)\)',
     r'\1()'),
    (r'\bloadWithComponents\((\w+(?:\.copy\(\))?|new CompoundTag\(\)),\s*(?:helper\.getLevel\(\)\s*\.registryAccess\(\)|access)\)',
     r'load(\1)'),
    (r'\bgetUpdateTag\((?:helper\.getLevel\(\)\s*\.registryAccess\(\)|level\.registryAccess\(\)|access)\)', 'getUpdateTag()'),
    (r'\bhandleUpdateTag\(([^;]*?),\s*(?:helper\.getLevel\(\)\s*\.registryAccess\(\)|level\.registryAccess\(\)|access)\)', r'handleUpdateTag(\1)'),
    (r'\b(\w+)\.loadWithComponents\(([^;]*?),\s*(?:helper\.getLevel\(\)\s*\.registryAccess\(\)|level\.registryAccess\(\)|access)\)', r'\1.load(\2)'),
    (r'\b(\w+)\.load\(([^;]*?),\s*(?:helper\.getLevel\(\)\s*\.registryAccess\(\)|level\.registryAccess\(\)|access)\)', r'\1.load(\2)'),
    (r'\bBlockEntity\.loadStatic\((\w+, [^;]*?),\s*(?:helper\.getLevel\(\)\s*\.registryAccess\(\)|level\.registryAccess\(\)|access)\)', r'BlockEntity.loadStatic(\1)'),
    (r'\bprotected void loadAdditional\(CompoundTag', 'public void load(CompoundTag'),
    (r'\bsuper\.loadAdditional\(', 'super.load('),
]

# Block behaviour is public on 1.20.1 and protected since 1.20.5
VERSION_RULES = NO_REGISTRIES + [
    (r'\bprotected(?=\s+[\w.<>?]+\s+(?:' + BLOCK_METHODS + r')\()', 'public'),
    # 1.20.1 does not say who is pouring
    (r'\bcanPlaceLiquid\(@Nullable Player \w+, ', 'canPlaceLiquid('),
    (r'\bNbtUtils\.readBlockPos\((?=\w+,)', SHIM + 'NbtCompat.readBlockPos('),

    # an item's custom data
    (r'import net\.minecraft\.world\.item\.component\.CustomData;', 'import ' + SHIM + 'CustomData;'),
    (r'import net\.minecraft\.core\.component\.DataComponents;\n', ''),
    (r'\b(\w+)\.get\(DataComponents\.CUSTOM_DATA\)', r'CustomData.of(\1)'),
    (r'\bCustomData\.update\(DataComponents\.CUSTOM_DATA,\s*', 'CustomData.update('),

    # a block entity's implicit components (see the shim)
    (r'net\.minecraft\.core\.component\.DataComponentMap\.Builder\b', SHIM + 'CarriedData'),
    (r'\bDataComponentInput\b', SHIM + 'CarriedData'),
    (r'@Override\s+protected void (?=(?:collect|apply)ImplicitComponents\()', 'public void '),
    (r'[ \t]*super\.(?:collect|apply)ImplicitComponents\(components\);\n', ''),
    (r'@Override\s+(?=@SuppressWarnings\("deprecation"\)\s+public void removeComponentsFromTag\()', ''),
    (r'[ \t]*super\.removeComponentsFromTag\(tag\);\n', ''),

    # capabilities
    (r'import net\.minecraftforge\.capabilities\.Capabilities;\n', ''),
    (r'\bCapabilities\.EnergyStorage\.BLOCK\b', 'net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY'),

    # 1.20.1 has no block codecs
    (r'\s*@Override\s+protected (?:com\.mojang\.serialization\.)?MapCodec<\? extends [\w.]+> codec\(\) \{[^{}]*\}', ''),
    (r'[ \t]*(?:public|private) static final (?:com\.mojang\.serialization\.)?MapCodec<\w+> \w+ = simpleCodec\([^;]*;\n', ''),

    (r'FluidUtil\.getFluidHandler\((\w+)\)(\s*)\.isEmpty\(\)', r'!FluidUtil.getFluidHandler(\1)\2.isPresent()'),
    (r'\bFluidStack\.(?=isSameFluid(?:SameComponents)?\()', SHIM + 'FluidStacks.'),
    (r'\bCodec\.string\(', SHIM + 'Codecs.string('),
    (r'\b(\w+)\.get\(DataComponents\.CUSTOM_NAME\)', r'(\1.hasCustomHoverName() ? \1.getHoverName() : null)'),
    (r'\b(\w+)\.has\(DataComponents\.CUSTOM_NAME\)', r'\1.hasCustomHoverName()'),
    (r'\b(\w+)\.set\((?:net\.minecraft\.core\.component\.)?DataComponents\.CUSTOM_NAME,\s*', r'\1.setHoverName('),
    (r'\.getGameTimeDeltaPartialTick\((?:false|true)\)', ''),

    # GameTests: 1.21's helper reads a typed block entity, and makes a mock player of a given game mode
    (r'\bhelper\.getBlockEntity\(', SHIM + 'GameTestBlocks.at(helper, '),
    (r'\bhelper\.<([\w.]+)>getBlockEntity\(', SHIM + r'GameTestBlocks.<\1>at(helper, '),
    (r'\b(\w+)\.makeMockPlayer\(([\w.]+)\)', SHIM + r'GameTestPlayers.mock(\1, \2)'),
    # the one-argument form, whatever the argument; a two-argument one left over is a compile error, never a quiet change
    (r'\.loadWithComponents\(', '.load('),

    (r'\.hurtAndBreak\((\w+), (\w+), LivingEntity\.getSlotForHand\((\w+)\)\)', r'.hurtAndBreak(\1, \2, wielder -> wielder.broadcastBreakEvent(\3))'),
]

RULES = [(pattern, SHIM + r'\1') for pattern in SHIMMED] + [
    # Java 21 on the main build, 17 here: the simulation keeps the JDK's own definition
    (r'(?<![\w.])Math\.clamp\(', 'com.createengines.engine.sim.SimMath.clamp('),

    # renamed classes
    (r'net\.neoforged\.neoforge\.registries\.DeferredHolder', 'net.minecraftforge.registries.RegistryObject'),
    (r'\bDeferredHolder<[\w.]+(?:<\?>)?,\s*', 'RegistryObject<'),
    (r'\bBaseFlowingFluid\b', 'ForgeFlowingFluid'),
    (r'\bAdvancementType\b', 'FrameType'),
    (r'net\.neoforged\.neoforge\.common\.ModConfigSpec', 'net.minecraftforge.common.ForgeConfigSpec'),
    (r'\bModConfigSpec\b', 'ForgeConfigSpec'),
    (r'net\.neoforged\.neoforge\.common\.NeoForge\b', 'net.minecraftforge.common.MinecraftForge'),
    (r'\bNeoForge\.EVENT_BUS', 'MinecraftForge.EVENT_BUS'),

    # Create 6.0.8 and 1.20.1 signatures
    (r'\bRegistryEntry<[\w.]+(?:<\?>)?,\s*', 'RegistryEntry<'),
    (r'\bcontext\.get\(\)\.content\b', 'context.get().getFluid()'),
    (r'\bgetServerDirectory\(\)(?=\s*\.resolve\()', 'getServerDirectory().toPath()'),
    (r'\bmodContainer\.registerConfig\(', 'net.minecraftforge.fml.ModLoadingContext.get().registerConfig('),

    # packages that moved between NeoForge 21.1 and Forge 47
    (r'net\.neoforged\.neoforge\.', 'net.minecraftforge.'),
    (r'net\.neoforged\.bus\.api\.', 'net.minecraftforge.eventbus.api.'),
    (r'net\.neoforged\.fml\.', 'net.minecraftforge.fml.'),
    (r'net\.neoforged\.api\.distmarker\.', 'net.minecraftforge.api.distmarker.'),
    (r'(?<![\w.])@EventBusSubscriber', '@Mod.EventBusSubscriber'),

    # ids
    (r'ResourceLocation\.fromNamespaceAndPath\(', 'new ResourceLocation('),
    (r'(?:net\.minecraft\.resources\.)?ResourceLocation\.parse\(', 'new net.minecraft.resources.ResourceLocation('),
    (r'ResourceLocation\.withDefaultNamespace\(', 'new ResourceLocation("minecraft", '),

    # data maps: the holder is asked on NeoForge, the map on the port
    (r'(\b[A-Za-z_][\w.]*(?:\(\))?(?:\s*\.\s*\w+\(\))*)\s*\.getData\((' + DATA_MAPS + r')\)', r'\2.get(\1)'),

    # item data components: the stack is asked on NeoForge, the component on the port. A block entity's implicit
    # components (a receiver called "components") are ported with the block entities.
    (r'\b(?!components\b)(\w+)\.(get|has|remove)\(((?:com\.createengines\.registry\.)?CEComponents\.\w+\.get\(\))\)',
     r'\3.\2(\1)'),
    (r'\b(?!components\b)(\w+)\.set\(((?:com\.createengines\.registry\.)?CEComponents\.\w+\.get\(\)),\s*', r'\2.set(\1, '),

    # particles
    (r'new ParticleType<>\((\w+)\) \{.*?return ([\w.]+)\.CODEC;.*?return [\w.]+\.STREAM_CODEC;\s*\}\s*\}',
     r'new ' + SHIM + r'CodecParticleType<>(\1, \2.CODEC, \2.STREAM_CODEC)'),
    (r'\bimplements ParticleOptions\b', 'implements ' + SHIM + 'StreamedParticleOptions'),
] + VERSION_RULES

# Only in the GameTests (gametest/), which wave 0 did not make Java 17 clean
GAMETEST_RULES = [
    # Java 21's List.getFirst. Elsewhere getFirst is Create's Couple, so this stays here; a Deque's getFirst would turn
    # into a compile error, never a quiet change.
    (r'\.getFirst\(\)', '.get(0)'),
    # Java 19's Thread.threadId; getId is the same number for the platform threads a test runs on
    (r'\.threadId\(\)', '.getId()'),
    # the same item with the same changes: components on 1.21, the tag on 1.20.1
    (r'\bItemStack\.isSameItemSameComponents\(', 'ItemStack.isSameItemSameTags('),
    # 1.20.1's DataFixerUpper has no plain getOrThrow; this one throws on an error too
    (r'\.getOrThrow\(\)', '.getOrThrow(false, message -> {})'),
    # an item's changes from its defaults: 1.20.1 keeps them all in its tag
    (r'\.getComponentsPatch\(\)', '.getTag()'),
    (r'net\.minecraft\.nbt\.NbtIo\.readCompressed\(([^,]+), net\.minecraft\.nbt\.NbtAccounter\.unlimitedHeap\(\)\)',
     r'net.minecraft.nbt.NbtIo.readCompressed(\1.toFile())'),
    # Java 21's List.getLast; a Deque's would turn into a compile error, never a quiet change
    (r'\b(\w+)\.getLast\(\)', r'\1.get(\1.size() - 1)'),
    # 1.20.1 averages a tick in milliseconds already
    (r'\.getAverageTickTimeNanos\(\)\s*/\s*1e6\b', '.getAverageTickTime()'),
    # 1.20.3 renamed the short plant
    (r'\bBlocks\.SHORT_GRASS\b', 'Blocks.GRASS'),
    # an item saved and read back: 1.20.1 reads a broken tag as the empty stack, which the tests' checks then fail on
    (r'\bItemStack\.parse\((\w+), (\w+)\.save\(\1\)\)\s*\.(?:orElse\(ItemStack\.EMPTY\)|orElseThrow\(\))',
     r'ItemStack.of(\2.save(new net.minecraft.nbt.CompoundTag()))'),
    # a bucket's fluid is private on 1.20.1, behind a getter; a fluid stack's type is its fluid's
    (r'\(\(BucketItem\) (\w+)\)\.content\b', r'((BucketItem) \1).getFluid()'),
    (r'\b(stack|water)\.getFluidType\(\)', r'\1.getFluid().getFluidType()'),
    # 1.21 hands a recipe out with its name (RecipeHolder); 1.20.1 hands out the recipe, so the shim adds the name
    (r'(\.(?:byKey|getRecipeFor)\((?:[^()]|\([^()]*\))*\))', r'\1.map(com.createengines.forge.shim.GameTestRecipes::holder)'),
    # (only a for loop over every recipe: WearCreativeKitGameTests streams them, and its own file rule drops the .value())
    (r'\.getRecipeManager\(\)(\s*)\.getRecipes\(\)(?=\))',
     r'.getRecipeManager()\1.getRecipes().stream().map(com.createengines.forge.shim.GameTestRecipes::holder).toList()'),
    # a crafting grid with no menu
    (r'import net\.minecraft\.world\.item\.crafting\.CraftingInput;', 'import com.createengines.forge.shim.CraftingInput;'),
    # Registrate 1.20's item entry has one type argument
    (r'\bItemProviderEntry<\?, \?>', 'ItemProviderEntry<?>'),
    # Create 6.0.8's processing recipe has one type argument (its container), 6.0.10's two
    (r'\bProcessingRecipe<\?, \?>', 'ProcessingRecipe<?>'),
]

# (class, test method, why): GameTests that run and report on the port but do not fail the run until the wave that ports
# what they need. Each names its wave; when that wave lands its lines go, so the tests are required again. Never a place for
# a test that fails for a reason not understood.
OPTIONAL_UNTIL = [
]

# (file, pattern, replacement) for the few places that are one of a kind
FILE_RULES = [
    # wave 7: the GameTests that read recipes, chunks and fluids
    ('com/createengines/gametest/RefiningDisplayGameTests.java',
     r'helper\.getLevel\(\)\.getRecipeManager\(\)\.getAllRecipesFor\(CERecipes\.REFINING\.get\(\)\)',
     'RefiningRecipe.all(helper.getLevel())'),
    ('com/createengines/gametest/RefiningDisplayGameTests.java', r'feed\.getHoverName\(\)', 'feed.getDisplayName()'),
    ('com/createengines/gametest/PaintMigrationGameTests.java',
     r'new net\.minecraft\.world\.level\.chunk\.storage\.RegionStorageInfo\("test", level\.dimension\(\), "chunk"\), pos, tag',
     'pos, tag'),
    ('com/createengines/gametest/StressGameTests.java', r'\.handleNeighborChanged\(', '.neighborChanged('),
    # The block-state walk makes blocks break themselves and drop (~72,000 items over 39,000 states). They are never
    # ticked in the walk, so on 1.20.1 they pile up and every later tick of ItemEntity checks collisions against all of
    # them (the server fell 17,000 ticks behind): the walk sweeps up what it dropped.
    ('com/createengines/gametest/StressGameTests.java',
     r'(?<=\n)(\t+)level\.setBlock\(pos, Blocks\.AIR\.defaultBlockState\(\), Block\.UPDATE_ALL\);\n(?=\t+\}\n\t+\}\n\t+CreateEngines\.LOGGER\.info\("Stress test walked)',
     'level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);\n'
     'level.getEntities(net.minecraft.world.entity.EntityType.ITEM, e -> true).forEach(net.minecraft.world.entity.Entity::discard);\n'),
    # 1.20.1's optionalFieldOf swallows an out-of-range value and takes the default; 1.21 refuses the entry
    ('com/createengines/registry/CEDataMaps.java', r'scale\(\)\.optionalFieldOf\(',
     'com.createengines.forge.shim.StrictFields.optionalFieldOf(scale(), '),
    # Forge 1.20.1 builds a creative tab's contents through ForgeHooksClient, so only a client can: this test is not a
    # GameTest on the dedicated test server, and the client audit runs the same checks (porttest/.../CreativeTabOnce)
    ('com/createengines/gametest/EngineGameTests.java',
     r'@GameTest\(template = "empty"\)\s*(?=public static void creativeTabListsEachItemOnce\()', ''),
    # 1.20.1 has no advancement holder: an advancement carries its own id, and the manager names the lookup
    ('com/createengines/gametest/CrossoverGameTests.java', r'import net\.minecraft\.advancements\.AdvancementHolder;\n', ''),
    ('com/createengines/gametest/CrossoverGameTests.java', r'\bAdvancementHolder\b', 'net.minecraft.advancements.Advancement'),
    ('com/createengines/gametest/CrossoverGameTests.java', r'\.get\((?=CreateEngines\.asResource\(path\)\);)', '.getAdvancement('),
    # night-config 3.6 (Forge 1.20.1's) has no SynchronizedConfig; the same ordered TOML config by its factory
    ('com/createengines/gametest/CrossoverGameTests.java',
     r'import com\.electronwill\.nightconfig\.core\.concurrent\.SynchronizedConfig;\n', ''),
    ('com/createengines/gametest/CrossoverGameTests.java', r'new SynchronizedConfig\(TomlFormat\.instance\(\), LinkedHashMap::new\)',
     'CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance())'),
    # a data map read with its full name, which the general rule (short names) does not see
    ('com/createengines/gametest/CrossoverGameTests.java',
     r'fluid\.builtInRegistryHolder\(\)\s*\.getData\(com\.createengines\.registry\.CEDataMaps\.FUEL\)',
     'com.createengines.registry.CEDataMaps.FUEL.get(fluid.builtInRegistryHolder())'),
    # Create 6.0.8's deployer hands out the recipe alone
    ('com/createengines/gametest/WearRepairGameTests.java', r'= deployer\.getRecipe\(worn\);',
     '= com.createengines.forge.shim.GameTestRecipes.holder(deployer.getRecipe(worn));'),
    # The fuel report names the common tags, which are forge: on 1.20.1, and its test looks for them by name
    ('com/createengines/command/PackReport.java',
     r'c:gasoline, c:diesel, c:biodiesel, c:ethanol, c:kerosene, c:methanol, c:naphtha or c:plantoil',
     'forge:gasoline, forge:diesel, forge:biodiesel, forge:ethanol, forge:kerosene, forge:methanol, forge:naphtha or forge:plantoil'),
    ('com/createengines/gametest/PackCommandGameTests.java', r'(?<=["#])c:(?=gasoline"|kerosene"|methanol")', 'forge:'),
    # 1.20.1's common tags are forge:, not c: (data.py moves the tag files the same way)
    ('com/createengines/registry/CEDataMaps.java', r'(?<=ResourceLocation)\("c", name\)', '("forge", name)'),
    # 1.20.1's right-click hook is ForgeHooks', and its event answers with an Event.Result, not a TriState
    ('com/createengines/gametest/PlateFinishGameTests.java', r'import [\w.]+\.(?:CommonHooks|TriState);\n', ''),
    ('com/createengines/gametest/PlateFinishGameTests.java', r'\bCommonHooks\.onRightClickBlock\b',
     'net.minecraftforge.common.ForgeHooks.onRightClickBlock'),
    ('com/createengines/gametest/PlateFinishGameTests.java', r'\bTriState\.TRUE\b',
     'net.minecraftforge.eventbus.api.Event.Result.ALLOW'),
    # 1.20.1's fluid types are a Forge registry behind a supplier
    ('com/createengines/gametest/SumpOilGameTests.java', r'import [\w.]+\.NeoForgeRegistries;\n', ''),
    ('com/createengines/gametest/SumpOilGameTests.java', r'\bNeoForgeRegistries\.FLUID_TYPES\.entrySet\(\)',
     'net.minecraftforge.registries.ForgeRegistries.FLUID_TYPES.get().getEntries()'),
    # 1.20.1's fill is private and takes a command source: the shim runs the same command
    ('com/createengines/gametest/BiomeAirGameTests.java', r'\bFillBiomeCommand\.fill\(level,',
     'com.createengines.forge.shim.GameTestBiomes.fill(level,'),
    # an over-full can: the component holds a plain fluid stack on the port
    ('com/createengines/gametest/SootAndCanGameTests.java',
     r'stack\.set\(com\.createengines\.registry\.CEComponents\.CAN_FLUID,\s*net\.minecraftforge\.fluids\.SimpleFluidContent\.copyOf\('
     r'fs\(CEFluids\.DIESEL\.getSource\(\), 90_000\)\)\)',
     'com.createengines.registry.CEComponents.CAN_FLUID.get().set(stack, fs(CEFluids.DIESEL.getSource(), 90_000))'),
    # 1.20.1's recipes are not held: the repair recipe and the recipe manager's entries are the recipes themselves
    ('com/createengines/gametest/WearCreativeKitGameTests.java', r'(?<=WearRepairRecipes\.repair\(worn, kit\(\)\))\s*\.value\(\)',
     ''),
    ('com/createengines/gametest/WearCreativeKitGameTests.java', r'holder -> CreativeService\.isKit\(holder\.value\(\)',
     'holder -> CreativeService.isKit(holder'),

    # advancements: 1.20.1 has no holder, and its criteria are the trigger instances themselves
    ('com/createengines/advancement/CEAdvancements.java', r'\bAdvancementHolder\b', 'Advancement'),
    ('com/createengines/advancement/CEAdvancements.java', r'\bCriterion<\?>', 'net.minecraft.advancements.CriterionTriggerInstance'),
    ('com/createengines/advancement/CEAdvancements.java',
     r'CriteriaTriggers\.TICK\.createCriterion\(new PlayerTrigger\.TriggerInstance\(Optional\.empty\(\)\)\)',
     'PlayerTrigger.TriggerInstance.tick()'),
    ('com/createengines/advancement/CEAdvancements.java',
     r'ResourceKey<LootTable> CHIEF_ENGINEER_REWARD =\s*ResourceKey\.create\(Registries\.LOOT_TABLE, (?=CreateEngines)',
     'ResourceLocation CHIEF_ENGINEER_REWARD = java.util.Objects.requireNonNull('),
    ('com/createengines/advancement/CEAdvancements.java', r', SetNameFunction\.Target\.CUSTOM_NAME', ''),

    ('com/createengines/advancement/LegacyProgress.java', r'\bAdvancementHolder\b', 'Advancement'),
    ('com/createengines/advancement/LegacyProgress.java', r'import net\.minecraft\.advancements\.Advancement;',
     'import net.minecraft.advancements.Advancement;'),
    ('com/createengines/advancement/LegacyProgress.java', r'manager\.get\(', 'manager.getAdvancement('),
    ('com/createengines/advancement/LegacyProgress.java', r'holder\.value\(\)\s*\.criteria\(\)', 'holder.getCriteria()'),

    ('com/createengines/advancement/AdvancementSting.java', r'holder\.id\(\)', 'holder.getId()'),
    ('com/createengines/advancement/AdvancementSting.java', r'holder\.value\(\)\s*\.display\(\)\s*\.orElse\(null\)',
     'holder.getDisplay()'),
    ('com/createengines/advancement/AdvancementSting.java', r'display\.getType\(\)', 'display.getFrame()'),

    ('com/createengines/advancement/Operators.java', r'[ \t]*private static final SavedData\.Factory<Operators> FACTORY[^\n]*\n', ''),
    ('com/createengines/advancement/Operators.java', r'computeIfAbsent\(FACTORY, NAME\)',
     'computeIfAbsent(Operators::load, Operators::new, NAME)'),
    ('com/createengines/content/vaporiser/NitrousVaporiserBlockEntity.java',
     r'(?<=containedFluidTooltip\(tooltip, isPlayerSneaking, liquid\.getCapability\(\))(?=\))', '.cast()'),
    ('com/createengines/content/refinery/ColumnPortBlockEntity.java', r'recipe\.product\(\)\s*\.copyWithAmount\(',
     'new FluidStack(recipe.product(), '),
    ('com/createengines/content/refinery/BasinHints.java', r'(?<=\.product\(\))\s*\.getHoverName\(\)', '.getDisplayName()'),
    ('com/createengines/content/refinery/BasinHints.java', r'(?<=\.getRequiredHeat\(\))\s*\.getSerializedName\(\)', '.serialize()'),
    ('com/createengines/ponder/CEPonderPlugin.java', r'ItemProviderEntry<\?, \?>', 'ItemProviderEntry<?>'),
    ('com/createengines/content/refinery/BasinHints.java',
     r'level\.getRecipeManager\(\)\s*\.getAllRecipesFor\(com\.createengines\.registry\.CERecipes\.REFINING\.get\(\)\)',
     'RefiningRecipe.all(level)'),
    ('com/createengines/content/refinery/BasinHints.java',
     r'for \(RecipeHolder<\?> holder : level\.getRecipeManager\(\)\s*\.getAllRecipesFor\(mixing\)\) \{\s*Recipe<\?> recipe = holder\.value\(\);',
     'for (Recipe<?> recipe : level.getRecipeManager()\n\t\t\t.getAllRecipesFor(mixing)) {'),
    ('com/createengines/content/refinery/BasinHints.java', r'ProcessingRecipe<\?, \?>', 'ProcessingRecipe<?>'),
    ('com/createengines/content/refinery/BasinHints.java', r'import [\w.]*SizedFluidIngredient;\n', ''),
    ('com/createengines/content/refinery/BasinHints.java', r'List<SizedFluidIngredient>',
     'List<com.simibubi.create.foundation.fluid.FluidIngredient>'),
    ('com/createengines/content/refinery/BasinHints.java', r'in\.get\(0\)\s*\.ingredient\(\)\s*\.test', 'in.get(0)\n\t\t\t\t\t.test'),
    ('com/createengines/content/refinery/BasinHints.java', r'in\.get\(0\)\s*\.amount\(\)', 'in.get(0)\n\t\t\t\t.getRequiredAmount()'),

    # 1.20.1 asks the block entity for a fluid handler; there are no block capabilities
    ('com/createengines/engine/BlockFuelSupply.java',
     r'level\.getCapability\(Capabilities\.FluidHandler\.BLOCK, pos, null\)',
     'level.getBlockEntity(pos) == null ? null : level.getBlockEntity(pos)\n\t\t\t.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER)\n\t\t\t.resolve()\n\t\t\t.orElse(null)'),
    # the deployer's recipe, which 1.20.1 takes without a holder
    ('com/createengines/content/WearRepairRecipes.java', r'RecipeHolder<DeployerApplicationRecipe> repair\(', 'DeployerApplicationRecipe repair('),
    ('com/createengines/content/WearRepairRecipes.java', r'return new RecipeHolder<>\(id, recipe\);', 'return recipe;'),
    ('com/createengines/content/WearRepairRecipes.java', r'new ItemApplicationRecipe\.Builder<DeployerApplicationRecipe>',
     'new com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder<DeployerApplicationRecipe>'),
    ('com/createengines/content/WearRepairRecipes.java', r'import [\w.]*\.ItemApplicationRecipe;\n', ''),
    ('com/createengines/CreateEngines.java', r'modEventBus\.addListener\(CEBlockEntities::registerCapabilities\);',
     'net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(\n'
     '\t\t\tnet.minecraft.world.level.block.entity.BlockEntity.class, com.createengines.registry.CECapabilities::attach);\n'
     '\t\tif (net.minecraftforge.fml.ModList.get().isLoaded("computercraft"))\n'
     '\t\t\tmodEventBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent setup) ->\n'
     '\t\t\t\tsetup.enqueueWork(com.createengines.compat.computercraft.ComputerCraftCompat::register));'),
    ('com/createengines/registry/CEBlockEntities.java', r'(?s)\s*public static void registerCapabilities\(.*?\n\t\}', ''),
    ('com/createengines/registry/CEBlockEntities.java', r'import net\.minecraftforge\.capabilities\.RegisterCapabilitiesEvent;\n', ''),
    # 1.20.1's Level.isLoaded allocates on each call; the alternator's allocation test measures it six times a tick
    ('com/createengines/content/alternator/TouchingBatteries.java', r'!level\.isLoaded\(pos\)',
     'level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null'),
    ('com/createengines/content/alternator/AlternatorBlockEntity.java', r'level\.getCapability\(',
     SHIM + 'BlockCapabilityCache.get(level, '),
    ('com/createengines/content/head/CylinderHeadBlockEntity.java',
     r'new HeadTanks\(tank\.getCapability\(\), oil\.getCapability\(\)\)',
     'new HeadTanks(tank.getCapability().orElse(null), oil.getCapability().orElse(null))'),
    ('com/createengines/content/rotor/RotorHousingBlockEntity.java',
     r'new HeadTanks\(tank\.getCapability\(\), oil\.getCapability\(\)\)',
     'new HeadTanks(tank.getCapability().orElse(null), oil.getCapability().orElse(null))'),
    ('com/createengines/client/render/ColdTanks.java',
     r'return level\.getCapability\(Capabilities\.FluidHandler\.BLOCK, pos, side\);',
     'return level.getBlockEntity(pos) == null ? null : level.getBlockEntity(pos)\n\t\t\t.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, side)\n\t\t\t.resolve()\n\t\t\t.orElse(null);'),
    ('com/createengines/content/radiator/RadiatorBlockEntity.java', r'return coolant\.getCapability\(\);',
     'return coolant.getCapability().orElse(null);'),
    ('com/createengines/content/vaporiser/NitrousVaporiserBlockEntity.java', r'return liquid\.getCapability\(\);',
     'return liquid.getCapability().orElse(null);'),
] + [(f'com/createengines/content/{path}.java', r'containedFluidTooltip\(tooltip, isPlayerSneaking, fluidCapability\(\)\)',
      'containedFluidTooltip(tooltip, isPlayerSneaking, net.minecraftforge.common.util.LazyOptional.of(() -> fluidCapability()))')
     for path in ('head/CylinderHeadBlockEntity', 'rotor/RotorHousingBlockEntity', 'radiator/RadiatorBlockEntity',
                  'refinery/ColumnPortBlockEntity', 'sump/SumpBlockEntity')] + [

    # the loot table keeps a worn part's state through the port's own function
    ('com/createengines/registry/CEBlockstates.java',
     r'(?s)\.apply\(net\.minecraft\.world\.level\.storage\.loot\.functions\.CopyComponentsFunction.*?FAILED\.get\(\)\)\)',
     '.apply(' + SHIM + 'CopyCarriedData.builder())'),
    ('com/createengines/registry/CEBlockstates.java',
     r'(?s)\.apply\(net\.minecraft\.world\.level\.storage\.loot\.functions\.CopyComponentsFunction[^;]*?CAN_FLUID\.get\(\)\)\)',
     '.apply(' + SHIM + 'CopyCarriedData.builder())'),

    # the jerry can
    ('com/createengines/content/jerrycan/JerryCanItem.java', r'import net\.minecraftforge\.fluids\.SimpleFluidContent;\n', ''),
    ('com/createengines/content/jerrycan/JerryCanItem.java', r'new FluidHandlerItemStack\(CEComponents\.CAN_FLUID, ',
     'new ' + SHIM + 'ComponentFluidHandler(CEComponents.CAN_FLUID.get(), '),
    ('com/createengines/content/jerrycan/JerryCanItem.java', r'SimpleFluidContent content = stack\.get\(CEComponents\.CAN_FLUID\);',
     'FluidStack content = CEComponents.CAN_FLUID.get().get(stack);'),
    ('com/createengines/content/jerrycan/JerryCanItem.java', r'held\.copyWithAmount\(BUCKET\)', 'new FluidStack(held, BUCKET)'),
    ('com/createengines/content/jerrycan/JerryCanItem.java', r'handler\.isEmpty\(\)', '!handler.isPresent()'),
    ('com/createengines/content/jerrycan/JerryCanItem.java', r'handler\.get\(\), bucket', 'handler.orElse(null), bucket'),
    ('com/createengines/content/jerrycan/JerryCanItem.java', r'held\.getHoverName\(\)', 'held.getDisplayName()'),
    ('com/createengines/content/jerrycan/JerryCanItem.java', r'(?=\t/\*\* What a can holds, capped)',
     '\t@Override\n\tpublic net.minecraftforge.common.capabilities.ICapabilityProvider initCapabilities(ItemStack stack,\n'
     '\t\tnet.minecraft.nbt.CompoundTag nbt) {\n\t\treturn handler(stack);\n\t}\n\n'),
    # the placed jerry can: the component holds a plain fluid stack on the port
    ('com/createengines/content/jerrycan/JerryCanBlockEntity.java', r'import net\.minecraftforge\.fluids\.SimpleFluidContent;\n', ''),
    ('com/createengines/content/jerrycan/JerryCanBlockEntity.java', r'SimpleFluidContent content = ', 'FluidStack content = '),
    ('com/createengines/content/jerrycan/JerryCanBlockEntity.java', r'SimpleFluidContent\.copyOf\(', 'java.util.Objects.requireNonNull('),
    ('com/createengines/ponder/RefineryScenes.java', r'import net\.minecraftforge\.fluids\.SimpleFluidContent;\n', ''),
    ('com/createengines/ponder/RefineryScenes.java', r'SimpleFluidContent\.copyOf\(', 'java.util.Objects.requireNonNull('),

    # Java 17 will not pattern match a value to the type it already has
    ('com/createengines/engine/WearKeeper.java', r'\b(?=(?:rotor|turbo)\(level, [\w.()]+\) instanceof)', '(Object) '),

    ('com/createengines/content/blueprint/BlueprintSchematic.java', r'directory\.resolve\(file\)\);', 'directory.resolve(file).toFile());'),
    ('com/createengines/content/headphones/HeadphonesItem.java', r'public Holder<SoundEvent> getEquipSound', 'public SoundEvent getEquipSound'),
    ('com/createengines/content/plate/PlateFinish.java', r'import net\.minecraftforge\.common\.util\.TriState;\n', ''),
    ('com/createengines/content/plate/PlateFinish.java', r'TriState\.TRUE', 'net.minecraftforge.eventbus.api.Event.Result.ALLOW'),

    # client
    ('com/createengines/client/SharedCasingModels.java', r'Map<ModelResourceLocation, BakedModel>', 'Map<net.minecraft.resources.ResourceLocation, BakedModel>'),
    ('com/createengines/client/particle/ParticleLayer.java', r'public BufferBuilder begin\(Tesselator tesselator, TextureManager textures\)',
     'public void begin(BufferBuilder buffer, TextureManager textures)'),
    ('com/createengines/client/particle/ParticleLayer.java', r'return tesselator\.begin\(VertexFormat\.Mode\.QUADS, DefaultVertexFormat\.PARTICLE\);\n\t\}',
     'buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);\n\t}\n\n'
     '\t@Override\n\tpublic void end(Tesselator tesselator) {\n\t\ttesselator.end();\n\t}'),
    ('com/createengines/CreateEngines.java',
     r'public CreateEngines\(IEventBus modEventBus, ModContainer modContainer\) \{',
     'public CreateEngines() {\n'
     '\t\tIEventBus modEventBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();\n'
     '\t\t' + SHIM + 'ShimEvents.install(modEventBus);\n'
     '\t\tif (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT)\n'
     '\t\t\tCreateEnginesClient.init(modEventBus);'),
    ('com/createengines/CreateEngines.java', r'import net\.minecraftforge\.fml\.ModContainer;\n', ''),
    # Forge 47 has one @Mod class: the client half is called from it
    ('com/createengines/CreateEnginesClient.java', r'@Mod\([^)]*\)\n', ''),
    ('com/createengines/CreateEnginesClient.java',
     r'public CreateEnginesClient\(IEventBus modEventBus, ModContainer modContainer\) \{',
     'static void init(IEventBus modEventBus) {'),
    ('com/createengines/CreateEnginesClient.java', r'import net\.minecraftforge\.fml\.ModContainer;\n', ''),
    # Forge 47's LiquidBlock takes the fluid later, as Registrate hands it over
    ('com/createengines/content/fuel/FuelLiquidBlock.java', r'\(FlowingFluid fluid, Properties properties\)',
     '(java.util.function.Supplier<? extends FlowingFluid> fluid, Properties properties)'),
    ('com/createengines/content/fuel/BoilingLiquidBlock.java', r'\(FlowingFluid fluid, Properties properties\)',
     '(java.util.function.Supplier<? extends FlowingFluid> fluid, Properties properties)'),
    ('com/createengines/config/CEBalanceConfig.java',
     r'ForgeConfigSpec\.Range<Double> range = spec\.getRange\(\);\s*return new double\[\] \{range\.getMin\(\), range\.getMax\(\)\};',
     'return ' + SHIM + 'ConfigRanges.of(spec.getRange());'),
    # the shim's sender already leaves out a player who never agreed to the channel
    ('com/createengines/config/WearModeSync.java',
     r'[ \t]*// A connection that never agreed[^\n]*\n\s*if \(player\.connection\.hasChannel\(Payload\.TYPE\)\)\n', ''),
    # Forge 47's correct() returns how many entries it changed
    ('com/createengines/mixin/ModConfigSpecMixin.java', r'CommentedConfig;\)V', 'CommentedConfig;)I'),
    ('com/createengines/mixin/ModConfigSpecMixin.java', r'CallbackInfo ci\)',
     'org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> ci)'),
    # a bad fluid name in the Flare Stack's save must not throw (the hostile-data smoke audit)
    ('com/createengines/content/refinery/FlareStackBlockEntity.java', r'tank\.readFromNBT\(tag\);',
     SHIM + 'NbtCompat.readTank(tank, tag);'),
    # a port opens no world an older main build saved (docs/PORTS.md), so only the empty-save check of this class runs
    ('com/createengines/gametest/LegacyWorldGameTests.java',
     r'(?s)\t/\*\* Writes the fixture.*?(?=\t@GameTest\(template = "empty"\)\n)', ''),
    # 1.20.1's own bytes for the same packets (its NBT and block positions are written longer), measured on this build
    # 2026-12-10; the packet counts and block counts stay the main build's
    ('com/createengines/gametest/ServerBudgetGameTests.java', r'Traffic\(26, 7618\)', 'Traffic(26, 7904)'),
    ('com/createengines/gametest/ServerBudgetGameTests.java', r'Traffic\(13, 7999 \+', 'Traffic(13, 8160 +'),
    ('com/createengines/gametest/ServerBudgetGameTests.java', r'Traffic\(2, 578\)', 'Traffic(2, 618)'),
    ('com/createengines/gametest/ServerBudgetGameTests.java', r'Traffic\(9, 1378 \+', 'Traffic(9, 1513 +'),
    ('com/createengines/gametest/ServerBudgetGameTests.java', r'Traffic\(96, 28128\)', 'Traffic(95, 28880)'),
    ('com/createengines/gametest/ServerBudgetGameTests.java', r'Traffic\(4, 3212\)', 'Traffic(4, 3256)'),
    ('com/createengines/gametest/ServerBudgetGameTests.java', r'Traffic\(12, 3468\)', 'Traffic(12, 3708)'),
    # wave 7: Create 6.0.8's processing recipes take fluids as its own FluidIngredient
    ('com/createengines/gametest/CompatRigs.java', r'import net\.minecraftforge\.fluids\.crafting\.SizedFluidIngredient;',
     'import com.simibubi.create.foundation.fluid.FluidIngredient;'),
    ('com/createengines/gametest/CompatRigs.java', r'\bSizedFluidIngredient\b', 'FluidIngredient'),
    ('com/createengines/gametest/CompatRigs.java',
     r'FluidStack\[\] stacks = wanted\.getFluids\(\);\s*if \(stacks\.length == 0 \|\| !takeOne\(fluids, ingredient -> ingredient\.ingredient\(\)\s*\.test\(stacks\[0\]\)\)\)',
     'List<FluidStack> stacks = wanted.getMatchingFluidStacks();\n'
     '\t\t\t\tif (stacks.isEmpty() || !takeOne(fluids, ingredient -> ingredient.test(stacks.get(0))))'),
    ('com/createengines/gametest/CompatRigs.java', r'\.getRecipes\(\);',
     '.getRecipes().stream().map(com.createengines.forge.shim.GameTestRecipes::holder).toList();'),
    # the shim's holder takes any value, so a recipe's type is asked of the recipe
    ('com/createengines/gametest/CompatRigs.java', r'theirs\.value\(\)\s*\.getType\(\)',
     '((net.minecraft.world.item.crafting.Recipe<?>) theirs.value()).getType()'),
    ('com/createengines/gametest/CompatRigs.java', r'ours\.value\(\)\s*\.getType\(\)',
     '((net.minecraft.world.item.crafting.Recipe<?>) ours.value()).getType()'),
    # wave 7: 1.20.1 saves a block entity for a schematic without the level, and has no whole-block box of two corners
    ('com/createengines/gametest/CompatCreateGameTests.java', r'prepareBlockEntityData\(helper\.getLevel\(\), ',
     'prepareBlockEntityData('),
    ('com/createengines/gametest/CompatCreateGameTests.java', r'AABB\.encapsulatingFullBlocks\(origin, origin\.offset\(6, 4, 3\)\)',
     'new AABB(origin, origin.offset(7, 5, 4))'),
    # Forge 47 has no disableConfigWatcher: porttest's GameTestConfigWatch removes the watch, and fails the run if it cannot
    ('com/createengines/gametest/HarnessGameTests.java',
     r'(?s)\t/\*\*\n\t \* With NeoForge\'s file watcher on.*?(?=\t/\*\* The chunks are often)', ''),
    ('com/createengines/gametest/HarnessGameTests.java', r'import net\.minecraftforge\.fml\.loading\.FMLConfig;\n', ''),
    ('com/createengines/gametest/SmokeChunkGameTests.java', r'\bLoadedEdgeGameTests\.ticking\(', 'ChunkTicking.ticking('),
    # 1.20.1 keeps a chunk's holder and a test's bounds to itself; both are read in the dev run only, by their own names
    ('com/createengines/gametest/SentBlocks.java',
     r'level\.getChunkSource\(\)\.chunkMap\.getVisibleChunkIfPresent\(ChunkPos\.asLong\(cx, cz\)\)',
     'visibleChunk(level, ChunkPos.asLong(cx, cz))'),
    ('com/createengines/gametest/SentBlocks.java',
     r'\t/\*\* The positions the chunks over',
     '\tprivate static ChunkHolder visibleChunk(ServerLevel level, long pos) throws ReflectiveOperationException {\n'
     '\t\tvar method = net.minecraft.server.level.ChunkMap.class.getDeclaredMethod("getVisibleChunkIfPresent", long.class);\n'
     '\t\tmethod.setAccessible(true);\n'
     '\t\treturn (ChunkHolder) method.invoke(level.getChunkSource().chunkMap, pos);\n'
     '\t}\n\n'
     '\t/** The positions the chunks over'),
    # every test with a watcher uses empty_large, 48 x 20 x 48, unturned
    ('com/createengines/gametest/ServerBudgetGameTests.java', r'AABB bounds = helper\.getBounds\(\);',
     'AABB bounds = new AABB(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(48, 20, 48)));'),
    ('com/createengines/gametest/ServerBudgetGameTests.java',
     r'head\.getFluid\(\)\s*\.copyWithAmount\(now - last\)', 'new FluidStack(head.getFluid(), now - last)'),
] + audit_rules.FILE_RULES  # the client audit's and visual smoke test's own (wave 5), in a file of their own
FILE_RULES += compat_rules.FILE_RULES  # the optional mods' compatibility (wave 6), likewise
