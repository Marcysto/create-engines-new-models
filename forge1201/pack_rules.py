"""
The rewrites for the engine designer's packed engine (content/pack/), kept apart from rules.py so that file does not grow.
Same form as rules.FILE_RULES, which takes these in: (file, pattern, replacement), each of which must match, and a
replacement is literal.

1.20.1 has no item components: the packed block's item keeps the design through the port's CarriedData (see
rules.py, a block entity's implicit components), and its loot table through CopyCarriedData. Its block registry is read
from BuiltInRegistries, as nothing hands registries to a save here.
"""

BASE = 'com/createengines/'
SHIM = 'com.createengines.forge.shim.'
PACK = BASE + 'content/pack/'

FILE_RULES = [
    (PACK + 'PackedDesign.java', r'var blocks = registries\.lookupOrThrow\(Registries\.BLOCK\);',
     'var blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup();'),
    # loadWithComponents is load by now, with the registries still after the tag
    (PACK + 'PackedDesign.java', r'target\.load\(PackUnpacker\.scrubbed\(PackedPositions\.absolute\(entry\.data\(\), corner, size\)\),\s+template\.registryAccess\(\)\);',
     'target.load(PackUnpacker.scrubbed(PackedPositions.absolute(entry.data(), corner, size)));'),
    (PACK + 'PackedDesign.java', r'target\.handleUpdateTag\(PackedPositions\.absolute\(entry\.data\(\), corner, size\), template\.registryAccess\(\)\);',
     'target.handleUpdateTag(PackedPositions.absolute(entry.data(), corner, size));'),
    (PACK + 'PackedEngineBlockEntity.java', r'readPacked\(packed, level\.registryAccess\(\)\);', 'readPacked(packed);'),
    # 1.20.1 asks the block entity for a fluid handler; there are no block capabilities
    (PACK + 'PackStores.java', r'return level\.getCapability\(Capabilities\.FluidHandler\.BLOCK, pos, null\);',
     'return level.getBlockEntity(pos) == null ? null : level.getBlockEntity(pos)\n\t\t\t.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER)\n\t\t\t.resolve()\n\t\t\t.orElse(null);'),
    # 1.20.1's playerWillDestroy returns nothing
    (PACK + 'PackedPartBlock.java', r'public BlockState playerWillDestroy\(', 'public void playerWillDestroy('),
    (PACK + 'PackedPartBlock.java', r'return super\.playerWillDestroy\(', 'super.playerWillDestroy('),
    (BASE + 'registry/CEBlockstates.java',
     r'(?s)\.apply\(net\.minecraft\.world\.level\.storage\.loot\.functions\.CopyComponentsFunction[^;]*?PACKED_DESIGN\.get\(\)\)\)',
     '.apply(' + SHIM + 'CopyCarriedData.builder())'),
    (BASE + 'gametest/PackedBlockGameTests.java', r'placed\.applyComponentsFromItemStack\(drops\.get\(0\)\);',
     'placed.applyImplicitComponents(new ' + SHIM + 'CarriedData(drops.get(0)));'),
    (BASE + 'gametest/PackStartingGameTests.java', r'placed\.applyComponentsFromItemStack\(drops\.get\(0\)\);',
     'placed.applyImplicitComponents(new ' + SHIM + 'CarriedData(drops.get(0)));'),
    (PACK + 'BenchtopDesignerBlock.java', r'player\.openMenu\(menu, buffer -> buffer\.writeBlockPos\(pos\)\);',
     # A GameTest's mock player is no ServerPlayer, and has no screen to open
     'if (player instanceof net.minecraft.server.level.ServerPlayer serving) '
     'net.minecraftforge.network.NetworkHooks.openScreen(serving, menu, pos);'),
    (BASE + 'registry/CEMenus.java', r'common\.extensions\.IMenuTypeExtension',
     'common.extensions.IForgeMenuType'),
    (BASE + 'registry/CEMenus.java', r'IMenuTypeExtension\.create\(', 'IForgeMenuType.create('),
    # A Deployer line's steps, made on the spot as the wear repair is: 1.20.1 has no holder round a recipe (see rules.py)
    (PACK + 'assembly/PackAssemblyRecipes.java', r'RecipeHolder<DeployerApplicationRecipe> recipe\(', 'DeployerApplicationRecipe recipe('),
    (PACK + 'assembly/PackAssemblyRecipes.java', r'return new RecipeHolder<>\(id, recipe\);', 'return recipe;'),
    (PACK + 'assembly/PackAssemblyRecipes.java', r'new ItemApplicationRecipe\.Builder<DeployerApplicationRecipe>',
     'new com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder<DeployerApplicationRecipe>'),
    (PACK + 'assembly/PackAssemblyRecipes.java', r'import [\w.]*\.ItemApplicationRecipe;\n', ''),
    # The designer (content/pack/designer/): the registries its design readers no longer take, and 1.20.1's one-way wheel
    (PACK + 'designer/DesignerBuild.java', r'loadKept\(tag\.getCompound\(DESIGN\), world\.registryAccess\(\)\)',
     'loadKept(tag.getCompound(DESIGN))'),
    (PACK + 'designer/DesignerBuild.java', r'loadKept\(seen\.getCompound\(DESIGN\), world\.registryAccess\(\)\)',
     'loadKept(seen.getCompound(DESIGN))'),
    (PACK + 'designer/DesignerCommands.java', r'designOf\(packed, designer\.getLevel\(\)\s*\.registryAccess\(\)\)', 'designOf(packed)'),
    (BASE + 'client/designer/BenchtopDesignerScreen.java', r'mouseScrolled\(double mouseX, double mouseY, double scrollX, double scrollY\)',
     'mouseScrolled(double mouseX, double mouseY, double scrollY)'),
    (BASE + 'client/designer/BenchtopDesignerScreen.java', r'super\.mouseScrolled\(mouseX, mouseY, scrollX, scrollY\)',
     'super.mouseScrolled(mouseX, mouseY, scrollY)'),
    (BASE + 'client/designer/BenchtopDesignerScreen.java', r'scrollY != 0 \? scrollY : scrollX', 'scrollY'),
    (BASE + 'client/VisualSmokeTestDesigner.java', r'mouseScrolled\(x\(screen\), y\(screen\), 0, notches\)',
     'mouseScrolled(x(screen), y(screen), notches)'),
    # The same item with the same data: components on 1.21, the tag on 1.20.1
    (PACK + 'designer/DesignerHistory.java', r'\bItemStack\.isSameItemSameComponents\(', 'ItemStack.isSameItemSameTags('),
    (BASE + 'gametest/OnlyGameTests.java', r'\.testName\(\)', '.getTestName()'),
]
