#!/usr/bin/env python3
"""
Makes the Forge 1.20.1 source tree from the main build's, so the mod is written once.

  python port.py            -> build/ported/java

Steps: copy ../src/main/java, drop what the port leaves out (EXCLUDE), apply the mechanical rewrites (rules.py and
transforms.py), then add the files in overlay/, which are ported by hand and replace the generated file of the same path.
A change to the main build reaches the port by running this again; overlay/ is the only place the port's copy of the mod
differs by hand, and each file there is a line in the list printed at the end. What stands in for NeoForge and 1.21 types
is in src/main/java, with the port's own code.
"""
import os
import re
import shutil
import sys

import audit_rules
import compat_rules
import gametest_skip
import rules
import transforms

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = os.path.join(HERE, '..', 'src', 'main', 'java')
OUT = os.path.join(HERE, 'build', 'ported', 'java')
OVERLAY = os.path.join(HERE, 'overlay')
BASE = 'com/createengines/'

# The fuel and part pages the recipe viewers show, which the client audit checks with or without a viewer
KEEP = [BASE + 'client/compat/ViewerEntries.java']
# The optional mods' compatibility carried so far, one row at a time (compat_rules.py)
KEEP += compat_rules.KEEP
# The mod's GameTests: every file in gametest/ but those gametest_skip.py names, so a new one is carried by itself.
# Debugging aid: CE_PORT_ONLY=StressGameTests,StressWorldGameTests carries only those test classes (and the helpers, which
# are the classes not named ...GameTests), so one class runs alone
_only = [n for n in os.environ.get('CE_PORT_ONLY', '').split(',') if n]


def carried_tests():
    names = {f[:-5] for f in os.listdir(os.path.join(MAIN, BASE, 'gametest')) if f.endswith('.java')}
    gone = sorted(set(gametest_skip.SKIP) - names)
    if gone:
        sys.exit(f'port.py: gametest_skip.py names {gone}, which the main build no longer has')
    names -= set(gametest_skip.SKIP)
    if _only:
        names = {n for n in names if not n.endswith('GameTests')} | set(_only)
    return [BASE + 'gametest/' + n + '.java' for n in sorted(names)]


KEEP += carried_tests()
# Left out of the port: what needs porting on its own
EXCLUDE_DIRS = [# Optional-mod compatibility (each needs its own 1.20.1 API) and the GameTests gametest_skip.py names
                BASE + 'compat/', BASE + 'client/compat/', BASE + 'gametest/']
# The picture-taking runs, which the main build's jar also leaves out (VisualSmokeTest and the client audit, client/smoke/,
# are carried from wave 5: the audit is that wave's check)
EXCLUDE_PREFIXES = [BASE + 'client/ShowcaseRun']

COMPILED = [(re.compile(p, re.S), r) for p, r in rules.RULES]


def excluded(rel):
    return rel not in KEEP and any(rel.startswith(d) for d in EXCLUDE_DIRS + EXCLUDE_PREFIXES)


def java_files(root):
    for folder, _, files in os.walk(root):
        for name in files:
            if name.endswith('.java'):
                path = os.path.join(folder, name)
                yield os.path.relpath(path, root).replace(os.sep, '/'), path


def read(path):
    with open(path, encoding='utf-8') as f:
        return f.read()


def write(rel, text):
    target = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with open(target, 'w', encoding='utf-8', newline='\n') as f:
        f.write(text)


def rewrite(rel, text):
    for pattern, replacement in COMPILED:
        text = pattern.sub(replacement, text)
    if rel.startswith(BASE + 'gametest/'):
        for pattern, replacement in rules.GAMETEST_RULES:
            text = re.sub(pattern, replacement, text)
        text = transforms.gametest_calls(text)
    elif rel.startswith(audit_rules.HARNESS):
        text = transforms.gametest_calls(text)
    for path, pattern, replacement in rules.FILE_RULES:
        if rel == path:
            text, count = re.subn(pattern, lambda m: replacement, text)
            if not count:
                sys.exit(f'port.py: a rule for {rel} no longer matches: {pattern}')
    for name, method, why in rules.OPTIONAL_UNTIL:
        if rel == BASE + 'gametest/' + name + '.java':
            text, count = re.subn(r'@GameTest\(([^()]*)\)(?=\s*public static void ' + method + r'\()',
                                  lambda m: f'@GameTest({m.group(1)}, required = false) // port: optional until {why}', text)
            if count != 1:
                sys.exit(f'port.py: optional test {name}.{method} not found once')
    return transforms.vertices(transforms.carried_data(transforms.hover_text(rel, text)))


def check_mixins():
    """Every mixin of the main build's configs is in the port's config of the same name: one added on master and not here
    would load nowhere, and the first call through it would crash the game (as KineticFlickerAccess did)."""
    import json
    for config in ('create_engines.mixins.json', 'create_engines.client.mixins.json'):
        with open(os.path.join(HERE, '..', 'src', 'main', 'resources', config), encoding='utf-8') as f:
            main_config = json.load(f)
        with open(os.path.join(HERE, 'resources', config), encoding='utf-8') as f:
            port_config = json.load(f)
        if main_config['package'] != port_config['package']:
            sys.exit(f'port.py: resources/{config} names package {port_config["package"]}, the main build\'s {main_config["package"]}')
        for side in ('mixins', 'client', 'server'):
            missing = set(main_config.get(side, [])) - set(port_config.get(side, []))
            if missing:
                sys.exit(f'port.py: the main build\'s {side} mixins {sorted(missing)} are not in resources/{config}')


def check_capabilities():
    """Every block entity the main build gives a capability is in the port's hand-written list: one added on master and not
    here would take no pipe, funnel or wire (as the Flare Stack did)."""
    registry = read(os.path.join(MAIN, BASE, 'registry', 'CEBlockEntities.java'))
    attached = read(os.path.join(OVERLAY, BASE, 'registry', 'CECapabilities.java'))
    classes = {name: cls.rsplit('.', 1)[-1] for cls, name in re.findall(r'BlockEntityEntry<([\w.]+)>\s+(\w+)\s*=', registry)}
    for name in re.findall(r'registerBlockEntity\(Capabilities\.\w+\.BLOCK,\s*(\w+)\.get\(\)', registry):
        if not re.search(r'instanceof ' + classes[name] + r'\b', attached):
            sys.exit(f'port.py: the main build gives {classes[name]} a capability, overlay CECapabilities does not')


def main():
    check_mixins()
    check_capabilities()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    overlay = dict(java_files(OVERLAY))
    skipped, sources = [], {}
    for rel, path in java_files(MAIN):
        if excluded(rel):
            skipped.append(rel)
        elif rel not in overlay:
            sources[rel] = read(path)
    # The file rules are matched against the main build's text, with its own line endings read as \n
    sources = {rel: rewrite(rel, text) for rel, text in sources.items()}
    classes = transforms.classes_with_use(sources)
    for rel, text in sources.items():
        write(rel, transforms.block_use(text, classes))
    for rel, path in overlay.items():
        write(rel, read(path))
    print(f'ported {len(sources)} files, {len(overlay)} by hand, {len(skipped)} left out')
    for rel in sorted(overlay):
        print('  by hand', rel)


if __name__ == '__main__':
    main()
