"""
The rewrites for the client audit and the visual smoke test (wave 5's check), kept apart from rules.py so that file does
not grow. Same form as rules.FILE_RULES, which takes these in: (file, pattern, replacement), each of which must match. As there,
a replacement is literal (no group references) and a pattern spanning lines says (?s) itself.

HARNESS lists the harness sources that also get the GameTests' call rewrites (transforms.gametest_calls): they ask a level
for block capabilities the way the GameTests do.
"""

BASE = 'com/createengines/'
SHIM = 'com.createengines.forge.shim.'

HARNESS = (BASE + 'client/smoke/', BASE + 'smoke/', BASE + 'client/VisualSmokeTest')

# 1.21 hands out each advancement in a holder with its id; 1.20.1's advancement carries its own. The audits' loops are
# given the same id-and-value pair (the shim's RecipeHolder record), so their holder.id() and holder.value() read as on 1.21.
ADVANCEMENTS = r'for \(var holder : server\.getAdvancements\(\)\s*\.getAllAdvancements\(\)\) \{'
ADVANCEMENT_HOLDERS = ('for (var holder : server.getAdvancements()\n\t\t\t.getAllAdvancements()\n\t\t\t.stream()\n\t\t\t.map(each -> new '
                       + SHIM + 'RecipeHolder<>(each.getId(), each))\n\t\t\t.toList()) {')

FILE_RULES = [
    # 1.20.1 leaves a world by clearing the level
    (BASE + 'client/smoke/OrderlyStop.java', r'minecraft\.disconnect\(\);', 'minecraft.clearLevel();'),
    # The sound bench is a ShowcaseRun, which the port does not carry
    (BASE + 'client/VisualSmokeTest.java', r'ShowcaseRunSoundBench\.register\(\);\s*return;',
     'throw new IllegalStateException("The sound bench (ShowcaseRunSoundBench) is not carried to the Forge port");'),
    # 1.20.1 makes a new world without the screen to come back to
    (BASE + 'client/VisualSmokeTest.java', r'(?<=\.createWorldDimensions\(\)), minecraft\.screen\);', ');'),
    # 1.20.1's sound listeners are not told the sound's range
    (BASE + 'client/VisualSmokeTestEffects.java', r'WeighedSoundEvents events, float range\)', 'WeighedSoundEvents events)'),
    (BASE + 'client/VisualSmokeTestEffects.java', r'addListener\(\(s, e, r\) ->', 'addListener((s, e) ->'),
    # EngineGameTests.creativeTabListsEachItemOnce needs a client on 1.20.1 (rules.py), so the audit runs it, after its own
    # creative tab check
    (BASE + 'client/smoke/ClientAudit.java',
     r'(?<=ServerAudit\.guard\(report, "tab", "creative tab", \(\) -> creativeTab\(report\)\);)',
     '\n\t\tServerAudit.guard(report, "tab", "each item listed once", () -> com.createengines.forge.porttest.CreativeTabOnce.check(report));'),
    # advancements: 1.20.1 has no holder (each is wrapped in one, above), and the display is nullable
    (BASE + 'client/smoke/ClientAudit.java', ADVANCEMENTS, ADVANCEMENT_HOLDERS),
    (BASE + 'client/smoke/ClientAudit.java', r'holder\.value\(\)\s*\.display\(\)',
     'java.util.Optional.ofNullable(holder.value()\n\t\t\t\t.getDisplay())'),
    # Forge 1.20.1 keeps the loading warnings on its mod loader, each able to say itself
    (BASE + 'client/smoke/LoadWarningCheck.java',
     r'(?s)ModLoader\.getLoadingIssues\(\)\s*\.stream\(\)\s*\.map\(issue -> (?:(?!\.collect).)*\)(?=\s*\.collect)',
     'ModLoader.get()\n\t\t\t.getWarnings()\n\t\t\t.stream()\n\t\t\t.map(net.minecraftforge.fml.ModLoadingWarning::formatToString)'),
    # 1.20.1's tooltips are asked with the player and flag alone
    (BASE + 'client/smoke/ReadoutAudit.java', r'getTooltipLines\(Item\.TooltipContext\.of\(minecraft\.level\), ', 'getTooltipLines('),
    # loot tables are 1.20.1's loot data, named by a plain id
    (BASE + 'smoke/audit/ServerAudit.java', r'server\.reloadableRegistries\(\)', 'server.getLootData()'),
    (BASE + 'smoke/audit/ServerAudit.java', r'"loot table " \+ key\.location\(\)', '"loot table " + key'),
    # recipes: 1.20.1's recipe manager hands out the recipes themselves, each with its own id
    (BASE + 'smoke/audit/ServerAudit.java', r'for \(RecipeHolder<\?> holder : server\.getRecipeManager\(\)\s*\.getRecipes\(\)\) \{',
     'for (net.minecraft.world.item.crafting.Recipe<?> each : server.getRecipeManager()\n\t\t\t.getRecipes()) {\n\t\t\tvar holder = ' + SHIM + 'GameTestRecipes.holder(each);'),
    (BASE + 'smoke/audit/ServerAudit.java', r'ingredient\.hasNoItems\(\)', SHIM + 'Ingredients.hasNoItems(ingredient)'),
    # advancements: no holder (each is wrapped in one, above), the parent is the advancement itself (or null), and the
    # criteria are a map
    (BASE + 'smoke/audit/ServerAudit.java', ADVANCEMENTS, ADVANCEMENT_HOLDERS),
    (BASE + 'smoke/audit/ServerAudit.java', r'advancement\.parent\(\)',
     'java.util.Optional.ofNullable(advancement.getParent())\n\t\t\t\t.map(net.minecraft.advancements.Advancement::getId)'),
    (BASE + 'smoke/audit/ServerAudit.java', r'!advancement\.criteria\(\)', '!advancement.getCriteria()'),
    (BASE + 'smoke/audit/ServerAudit.java', r'server\.getAdvancements\(\)\s*\.get\(parent\)',
     'server.getAdvancements()\n\t\t\t\t\t\t.getAdvancement(parent)'),
]
