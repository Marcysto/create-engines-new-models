"""
The rewrites for the optional-mod compatibility carried to the port (wave 6's second half), one mod at a time, kept apart
from rules.py so that file does not grow. Same form as rules.FILE_RULES, which takes these in: (file, pattern,
replacement), each of which must match. As there, a replacement is literal (no group references) and a pattern spanning
lines says (?s) itself.

KEEP lists the compat sources port.py carries (compat/ and client/compat/ are otherwise left out): a mod's package goes in
with its row.

JEI: the port builds against JEI 15.75 for 1.20.1, whose API has the pages' calls (slot backgrounds, rich tooltips, recipe
extras, width and height) as JEI 19 does. What differs: Forge's fluid ingredient type is ForgeTypes, and 1.20.1 hands out a
recipe without a holder, so the refining page keeps the port's RecipeHolder (its id and the recipe) and its recipe type is
made from that class under the same id JEI 19 gives it (the recipe type's name, create_engines:refining).
"""

BASE = 'com/createengines/'
SHIM = 'com.createengines.forge.shim.'
JEI = BASE + 'client/compat/jei/'

EMI = BASE + 'client/compat/emi/'
KUBE = BASE + 'compat/kubejs/'
AUDIT = BASE + 'client/smoke/'

KEEP = [BASE + 'compat/sable/PropWash.java', BASE + 'client/compat/CompatStatus.java'] + [JEI + name + '.java' for name in
                                                     ['CEJeiPlugin', 'FuelCategory', 'PartCategory', 'RefiningCategory']] + \
    [BASE + 'compat/jade/' + n + '.java' for n in ['CreateEnginesJadePlugin', 'EngineJadeProvider', 'EngineTooltip']] + \
    [BASE + 'compat/curios/' + n + '.java' for n in ['CuriosBridge', 'CuriosCompat']] + [BASE + 'client/compat/CuriosClient.java'] + \
    [BASE + 'compat/computercraft/' + n + '.java' for n in ['EnginePeripheral']] + \
    [BASE + 'compat/kubejs/' + n + '.java' for n in ['CreateEnginesBinding', 'CreateEnginesEvents', 'CreateEnginesKubePlugin',
                                                     'EngineMilestoneKubeEvent', 'EngineStateKubeEvent']] + \
    [EMI + name + '.java' for name in ['CEEmiPlugin', 'FuelEmiRecipe', 'PartEmiRecipe', 'RefiningEmiRecipe']] + \
    [BASE + 'compat/bits/BitsChains.java'] + \
    [BASE + 'compat/pipesnphysics/' + n + '.java' for n in ['PipesNPhysicsCompat', 'PumpedLine']] + \
    [BASE + 'compat/copycats/' + n + '.java' for n in ['CopycatsPlusBridge', 'CopycatsPlusCompat']] + \
    [BASE + 'compat/pollution/' + n + '.java' for n in ['AreaCapCache', 'PollutionBridge', 'PollutionCompat', 'PollutionProbe']]

FILE_RULES = [
    (BASE + 'gametest/ColdSweatCompatGameTests.java', r'\.getHoverName\(\)', '.getDisplayName()'),
    # 1.20.1's data folder for recipes is plural, in this mod's jar and the others'
    (BASE + 'gametest/CompatInterferenceGameTests.java', r'\.equals\("recipe"\)', '.equals("recipes")'),
    # A conditional recipe is skipped, as in the main build; 1.20.1 also writes one as a recipe of type forge:conditional
    (BASE + 'gametest/CompatInterferenceGameTests.java', r'json\.has\("neoforge:conditions"\)',
     'json.has("conditions") || json.has("type") && "forge:conditional".equals(json.get("type").getAsString())'),
    # 1.20.1's recipes come without holders: the shim's holder takes any value, so it is cast
    (BASE + 'gametest/CompatInterferenceGameTests.java', r'recipe\.value\(\)\s*\.getResultItem\(',
     '((net.minecraft.world.item.crafting.Recipe<?>) recipe.value()).getResultItem('),
    # Jade 11 for 1.20.1: the registration is a field, asked by the block entity alone, and there are no block capabilities
    (BASE + 'gametest/CompatJade.java', r'(?s)WailaCommonRegistration\.instance\(\)\s*\.getBlockNBTProviders\(block, ',
     'WailaCommonRegistration.INSTANCE.getBlockNBTProviders('),
    (BASE + 'gametest/CompatJade.java', r'(?s)WailaCommonRegistration\.instance\(\)\s*\.getBlockNBTProviders\(CEBlocks\.TRANSMISSION\.get\(\), ',
     'WailaCommonRegistration.INSTANCE.getBlockNBTProviders('),
    *[(BASE + 'gametest/' + f + '.java', r'helper\.getLevel\(\)\s*\.getCapability\((?=[\w.]*ForgeCapabilities\.ENERGY)',
       'com.createengines.forge.shim.GameTestCaps.block(helper.getLevel(), ')
      for f in ['CompatJade', 'CompatWorldGameTests', 'EnergyCompatGameTests']],
    # 1.20.1 has no recipe codecs: the port's serializer reads the file, and throws on one it refuses
    (BASE + 'gametest/LowHeatedCompatGameTests.java',
     r'(?s)var ops = helper\.getLevel\(\)\s*\.registryAccess\(\)\s*\.createSerializationContext\(JsonOps\.INSTANCE\);\s*', ''),
    (BASE + 'gametest/LowHeatedCompatGameTests.java', r'(?s)boolean read = CERecipes\.REFINING_SERIALIZER.*?\.isSuccess\(\);',
     'boolean read;\n'
     '\t\t\ttry {\n'
     '\t\t\t\tCERecipes.REFINING_SERIALIZER.get()\n'
     '\t\t\t\t\t.fromJson(new ResourceLocation("create_engines", "test"), json.getAsJsonObject());\n'
     '\t\t\t\tread = true;\n'
     '\t\t\t} catch (RuntimeException refused) {\n'
     '\t\t\t\tread = false;\n'
     '\t\t\t}'),
    # 1.20.1's scoreboard keys a score by the holder's name
    (BASE + 'gametest/CompatScriptGameTests.java', r'import net\.minecraft\.world\.scores\.ReadOnlyScoreInfo;\nimport net\.minecraft\.world\.scores\.ScoreHolder;\n', ''),
    (BASE + 'gametest/CompatScriptGameTests.java', r'(?s)ReadOnlyScoreInfo info = .*?info\.value\(\);',
     'return scoreboard.hasPlayerScore(name, objective) ? scoreboard.getOrCreatePlayerScore(name, objective)\n'
     '\t\t\t.getScore() : 0;'),
    (JEI + 'FuelCategory.java', r'import mezz\.jei\.api\.neoforge\.NeoForgeTypes;', 'import mezz.jei.api.forge.ForgeTypes;'),
    (JEI + 'FuelCategory.java', r'\bNeoForgeTypes\.FLUID_STACK\b', 'ForgeTypes.FLUID_STACK'),
    (JEI + 'RefiningCategory.java', r'import mezz\.jei\.api\.neoforge\.NeoForgeTypes;', 'import mezz.jei.api.forge.ForgeTypes;'),
    (JEI + 'RefiningCategory.java', r'\bNeoForgeTypes\.FLUID_STACK\b', 'ForgeTypes.FLUID_STACK'),
    (JEI + 'RefiningCategory.java', r'RecipeType\.createFromVanilla\(CERecipes\.REFINING\.get\(\)\);',
     'new RecipeType<>(com.createengines.CreateEngines.asResource("refining"), refiningClass());\n\n'
     '\t@SuppressWarnings("unchecked")\n'
     '\tprivate static Class<? extends RecipeHolder<RefiningRecipe>> refiningClass() {\n'
     '\t\treturn (Class<? extends RecipeHolder<RefiningRecipe>>) (Class<?>) RecipeHolder.class;\n'
     '\t}'),
    # 1.20.1's recipe manager hands out the recipes; each is given its id, as 1.21's holders carry it
    (JEI + 'CEJeiPlugin.java', r'\.getAllRecipesFor\(CERecipes\.REFINING\.get\(\)\);',
     '.getAllRecipesFor(CERecipes.REFINING.get()).stream()\n'
     '\t\t\t.map(route -> new RecipeHolder<>(route.getId(), route))\n\t\t\t.toList();'),
    # EMI 1.1.24 for 1.20.1: Forge's ingredient helpers are ForgeEmiStack and ForgeEmiIngredient
    (EMI + 'FuelEmiRecipe.java', r'dev\.emi\.emi\.api\.neoforge\.NeoForgeEmiStack', 'dev.emi.emi.api.forge.ForgeEmiStack'),
    (EMI + 'FuelEmiRecipe.java', r'\bNeoForgeEmiStack\.of\(', 'ForgeEmiStack.of('),
    (EMI + 'RefiningEmiRecipe.java', r'dev\.emi\.emi\.api\.neoforge\.NeoForgeEmiStack', 'dev.emi.emi.api.forge.ForgeEmiStack'),
    (EMI + 'RefiningEmiRecipe.java', r'import dev\.emi\.emi\.api\.neoforge\.NeoForgeEmiIngredient;\n', ''),
    (EMI + 'RefiningEmiRecipe.java', r'\bNeoForgeEmiStack\.of\(', 'ForgeEmiStack.of('),
    # 1.20.1's EMI has no fluid ingredient helper: a tag's fluids go in as the list of stacks the display already makes
    (EMI + 'RefiningEmiRecipe.java', r'NeoForgeEmiIngredient\.of\(route\.feed\(\)\)',
     'EmiIngredient.of(RefiningDisplay.feeds(route).stream().map(ForgeEmiStack::of).toList())'),
    # 1.20.1's EMI backs a page with the vanilla recipe, not a holder
    (EMI + 'RefiningEmiRecipe.java', r'public RecipeHolder<\?> getBackingRecipe\(\) \{\n\t\treturn holder;',
     'public net.minecraft.world.item.crafting.Recipe<?> getBackingRecipe() {\n\t\treturn holder.value();'),
    (EMI + 'CEEmiPlugin.java', r'\.getAllRecipesFor\(CERecipes\.REFINING\.get\(\)\);',
     '.getAllRecipesFor(CERecipes.REFINING.get()).stream()\n'
     '\t\t\t.map(route -> new RecipeHolder<>(route.getId(), route))\n\t\t\t.toList();'),
    # KubeJS 6 (1.20.1): an event is an EventJS, the plugin is a class, and the global is added to a bindings event
    *[(KUBE + f, r'import dev\.latvian\.mods\.kubejs\.event\.KubeEvent;', 'import dev.latvian.mods.kubejs.event.EventJS;')
      for f in ['EngineMilestoneKubeEvent.java', 'EngineStateKubeEvent.java']],
    *[(KUBE + f, r'implements KubeEvent', 'extends EventJS') for f in ['EngineMilestoneKubeEvent.java', 'EngineStateKubeEvent.java']],
    (KUBE + 'CreateEnginesKubePlugin.java', r'import dev\.latvian\.mods\.kubejs\.event\.EventGroupRegistry;\n', ''),
    (KUBE + 'CreateEnginesKubePlugin.java', r'import dev\.latvian\.mods\.kubejs\.plugin\.KubeJSPlugin;',
     'import dev.latvian.mods.kubejs.KubeJSPlugin;'),
    (KUBE + 'CreateEnginesKubePlugin.java', r'import dev\.latvian\.mods\.kubejs\.script\.BindingRegistry;',
     'import dev.latvian.mods.kubejs.script.BindingsEvent;'),
    (KUBE + 'CreateEnginesKubePlugin.java', r'implements KubeJSPlugin', 'extends KubeJSPlugin'),
    (KUBE + 'CreateEnginesKubePlugin.java',
     r'public void registerEvents\(EventGroupRegistry registry\) \{\n\t\tregistry\.register\(CreateEnginesEvents\.GROUP\);',
     'public void registerEvents() {\n\t\tCreateEnginesEvents.GROUP.register();'),
    (KUBE + 'CreateEnginesKubePlugin.java', r'public void registerBindings\(BindingRegistry bindings\)',
     'public void registerBindings(BindingsEvent bindings)'),
    # the integration audit (carried as the main build's own): CC 1.20.1 is asked through its provider list, and Curios hands
    # its inventory out in a LazyOptional
    (AUDIT + 'IntegrationAudit.java',
     r'level\.getCapability\(dan200\.computercraft\.api\.peripheral\.PeripheralCapability\.get\(\), engine, null\);',
     'dan200.computercraft.impl.Peripherals.getPeripheral(level, engine, net.minecraft.core.Direction.UP,\n'
     '\t\t\t\t\t\t(dan200.computercraft.shared.platform.InvalidateCallback) () -> {\n\t\t\t\t\t\t});'),
    (AUDIT + 'IntegrationAudit.java', r'top\.theillusivec4\.curios\.api\.CuriosApi\.getCuriosInventory\(player\);',
     'top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)\n\t\t\t\t\t\t\t\t.resolve();'),
]
