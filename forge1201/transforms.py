"""The rewrites that need more than a pattern: dropped registrations, and 1.20.1's single block use method."""
import re

SHIM_RESULT = 'com.createengines.forge.shim.ItemInteractionResult'

CLASS = re.compile(r'^(?:public\s+)?(?:abstract\s+|final\s+)?class\s+(\w+)(?:<[^{]*?>)?(?:\s+extends\s+([\w.]+))?', re.M)
USE_ITEM_ON = re.compile(r'(?:@Override\s+)?protected\s+(?:[\w.]*\.)?ItemInteractionResult\s+useItemOn\(')
USE_WITHOUT_ITEM = re.compile(r'(?:@Override\s+)?protected\s+(?:[\w.]*\.)?InteractionResult\s+useWithoutItem\(')


def classes_with_use(sources):
    """
    {class name: (parent name, declares one of the two use methods)} for every file. Class names are unique in the mod.
    """
    found = {}
    for text in sources.values():
        match = CLASS.search(text)
        if match:
            declares = bool(USE_ITEM_ON.search(text) or USE_WITHOUT_ITEM.search(text))
            found[match.group(1)] = ((match.group(2) or '').split('.')[-1], declares)
    return found


def _inherits(classes, name):
    """Whether an ancestor of the class, within the mod, already declares a use method."""
    parent = classes.get(name, ('', False))[0]
    while parent in classes:
        if classes[parent][1]:
            return True
        parent = classes[parent][0]
    return False


def block_use(text, classes):
    """
    1.20.5 asks a block `useItemOn` and then `useWithoutItem`. The first class of a family that declares either gets both
    (the missing one passing) and 1.20.1's `use`, which asks them in the same order and then the game's own parent.
    """
    match = CLASS.search(text)
    if not match or not classes.get(match.group(1), ('', False))[1]:
        return text
    has_item = bool(USE_ITEM_ON.search(text))
    has_empty = bool(USE_WITHOUT_ITEM.search(text))
    # 1.20.1 has neither method to override
    text = USE_ITEM_ON.sub(lambda m: m.group(0).replace('@Override', '').lstrip(), text)
    text = USE_WITHOUT_ITEM.sub(lambda m: m.group(0).replace('@Override', '').lstrip(), text)
    if _inherits(classes, match.group(1)):
        return text
    text = re.sub(r'super\.useItemOn\([^()]*\)', SHIM_RESULT + '.PASS_TO_DEFAULT_BLOCK_INTERACTION', text)
    text = re.sub(r'super\.useWithoutItem\([^()]*\)', 'net.minecraft.world.InteractionResult.PASS', text)
    state = 'net.minecraft.world.level.block.state.BlockState state'
    where = ('net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, '
             'net.minecraft.world.entity.player.Player player')
    hand = 'net.minecraft.world.InteractionHand hand'
    hit = 'net.minecraft.world.phys.BlockHitResult hit'
    added = [
        '',
        '\t@Override',
        '\t@SuppressWarnings("deprecation")',
        f'\tpublic net.minecraft.world.InteractionResult use({state}, {where}, {hand}, {hit}) {{',
        f'\t\tnet.minecraft.world.InteractionResult own = {SHIM_RESULT}.resolve(hand,',
        '\t\t\tuseItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit),',
        '\t\t\t() -> useWithoutItem(state, level, pos, player, hit));',
        '\t\treturn own == net.minecraft.world.InteractionResult.PASS',
        '\t\t\t? super.use(state, level, pos, player, hand, hit) : own;',
        '\t}',
    ]
    if not has_item:
        added += ['', f'\tprotected {SHIM_RESULT} useItemOn(net.minecraft.world.item.ItemStack stack, {state}, {where}, {hand}, {hit}) {{',
                  f'\t\treturn {SHIM_RESULT}.PASS_TO_DEFAULT_BLOCK_INTERACTION;', '\t}']
    if not has_empty:
        added += ['', f'\tprotected net.minecraft.world.InteractionResult useWithoutItem({state}, {where}, {hit}) {{',
                  '\t\treturn net.minecraft.world.InteractionResult.PASS;', '\t}']
    end = text.rstrip().rfind('}')
    return text[:end] + '\n'.join(added) + '\n}\n'


def hover_text(rel, text):
    """1.21 gives a tooltip a context; 1.20.1 gives an item the level and a block's item the block getter, either maybe null."""
    kind = 'net.minecraft.world.level.Level' if rel.endswith('Item.java') else 'net.minecraft.world.level.BlockGetter'
    return re.sub(r'\b(appendHoverText\(\s*ItemStack \w+,\s*)(?:[\w.]*\.)?TooltipContext\b', r'\g<1>' + kind, text)


def carried_data(text):
    """Marks the block entities whose items carry state, for the loot function and the placement hook."""
    if 'void collectImplicitComponents(' not in text:
        return text
    marker = 'com.createengines.forge.shim.CarriesItemData'

    def declare(match):
        head = match.group(1).rstrip()
        return head + (', ' if re.search(r'\bimplements\b', head) else ' implements ') + marker + ' {'

    return re.sub(r'^(public (?:abstract |final )?class [^{]+)\{', declare, text, count=1, flags=re.M)


def vertices(text):
    """1.21's addVertex(..).setColor(..); becomes 1.20.1's vertex(..).color(..).endVertex();"""
    def statement(match):
        chain = match.group(0)[:-1]
        chain = re.sub(r'\b(\w+)\.addVertex\(', r'com.createengines.forge.shim.Vertices.at(\1, ', chain, count=1)
        for new, old in (('setColor', 'color'), ('setUv', 'uv'), ('setOverlay', 'overlayCoords'), ('setLight', 'uv2')):
            chain = chain.replace('.' + new + '(', '.' + old + '(')
        chain = re.sub(r'\.setNormal\((\w+), ', r'.normal(\1.normal(), ', chain)
        return chain + '.endVertex();'

    return re.sub(r'\b\w+\.addVertex\([^;]*;', statement, text)


def _skip_string(text, i, step):
    """From a quote at i, the index of its closing quote walking by step (1 or -1)."""
    quote, i = text[i], i + step
    while 0 <= i < len(text) and text[i] != quote:
        i += step
    return i


def _match(text, i, step):
    """The bracket that closes the one at i, walking forward (step 1) or back (step -1)."""
    pairs = {'(': ')', '<': '>', ')': '(', '>': '<'}
    here, there, depth = text[i], pairs[text[i]], 0
    while 0 <= i < len(text):
        c = text[i]
        if c in '"\'':
            i = _skip_string(text, i, step)
        elif c == here:
            depth += 1
        elif c == there:
            depth -= 1
            if depth == 0:
                return i
        i += step
    raise ValueError('unbalanced ' + here)


def _receiver_start(text, dot):
    """Where the expression whose member is selected by the '.' at dot begins: a chain of names, calls and generics."""
    while True:
        j = dot - 1
        while text[j].isspace():
            j -= 1
        if text[j] == ')':
            j = _match(text, j, -1) - 1
        while text[j].isalnum() or text[j] == '_':
            j -= 1
        if text[j] == '>':
            j = _match(text, j, -1) - 1
        start, k = j + 1, j
        while text[k].isspace():
            k -= 1
        if text[k] != '.':
            return start
        dot = k


def rewrite_calls(text, method, build):
    """
    Each `receiver.method(args)`, the receiver a whole chain, replaced by build(receiver, args), or left alone where build
    answers None.
    """
    call = re.compile(r'\.' + method + r'\(')
    pos = 0
    while True:
        m = call.search(text, pos)
        if not m:
            return text
        start, close = _receiver_start(text, m.start()), _match(text, m.end() - 1, 1)
        new = build(text[start:m.start()].rstrip(), text[m.end():close])
        if new is None:
            pos = m.end()
            continue
        text = text[:start] + new + text[close + 1:]
        pos = start


GAMETEST_SHIM = 'com.createengines.forge.shim.'
_BLOCK_CAPABILITY = re.compile(r'^\s*(?:net\.minecraftforge\.capabilities\.)?Capabilities\.(FluidHandler|ItemHandler)\.BLOCK\s*,')
_ITEM_FLUID_CAPABILITY = re.compile(r'^\s*(?:net\.minecraftforge\.capabilities\.)?Capabilities\.FluidHandler\.ITEM\s*$')
_COMPONENT = re.compile(r'^\s*((?:com\.createengines\.registry\.)?CEComponents\.\w+\.get\(\))\s*$')
_FORGE_CAPABILITY = {'FluidHandler': 'FLUID_HANDLER', 'ItemHandler': 'ITEM_HANDLER'}


def _block_capability(receiver, args):
    m = _BLOCK_CAPABILITY.match(args)
    if m:
        return (f'{GAMETEST_SHIM}GameTestCaps.block({receiver}, net.minecraftforge.common.capabilities.ForgeCapabilities.'
                f'{_FORGE_CAPABILITY[m.group(1)]},{args[m.end():]})')
    if _ITEM_FLUID_CAPABILITY.match(args):
        return f'{receiver}.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null)'
    return None


def _component(verb):
    def build(receiver, args):
        m = _COMPONENT.match(args)
        return f'{m.group(1)}.{verb}({receiver})' if m else None
    return build


def gametest_calls(text):
    """
    The GameTests' 1.21 calls on a receiver that is a whole chain, which a pattern cannot move: a block state's two uses, a
    level's block capabilities, and an item's data components (the component is asked on the port; see rules.py).
    """
    text = rewrite_calls(text, 'useItemOn', lambda r, a: f'{GAMETEST_SHIM}GameTestUse.itemOn({r}, {a})')
    text = rewrite_calls(text, 'useWithoutItem', lambda r, a: f'{GAMETEST_SHIM}GameTestUse.withoutItem({r}, {a})')
    text = rewrite_calls(text, 'getCapability', _block_capability)
    for verb in ('get', 'has', 'remove'):
        text = rewrite_calls(text, verb, _component(verb))
    return text
