"""Says which release-gate checks a diff can break (docs/STABILITY.md, "Which checks run"). Prints the plan, runs nothing.

    python tools/gate_scope.py                      against the last release tag
    python tools/gate_scope.py --since COMMIT       rerun after a failure: what the fix since COMMIT can affect
    python tools/gate_scope.py --since COMMIT --failed pitest
    python tools/gate_scope.py --full               every check

When in doubt a check runs: an unreadable version, a changed build file or a changed dependency runs more, never less.
The rules are part of the stability contract: changing one is the author's decision.
"""
import argparse
import os
import re
import subprocess
import sys

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

CORE = ['smoke', 'check', 'build', 'jarServer', 'pitest', 'data']
GAMETEST_ROWS = ['Pollution', 'Sable', 'Tfmg', 'Copycats', 'Energy', 'ElectroEnergetics', 'Atmospherics', 'DeepSeas',
                 'LowHeated', 'ColdSweat']
CLIENT_ROWS = ['FlywheelOff', 'Sodium', 'Emi', 'Kubejs', 'Cc', 'Curios', 'Jade', 'Iris', 'SoundPhysics', 'AmbientSounds']
MUTATION_SETS = ['server', 'client', 'threads', 'jar', 'crash']

MAIN = 'src/main/'
SIM = 'sim/src/main/'  # the simulation module: game code for the gate's purposes, and the part pitest mutates
JAVA = 'src/main/java/com/createengines/'
# Test harness and picture-taking code: not shipped, so no integration or Create-facing change
HARNESS = re.compile(r'^' + JAVA + r'(smoke/|client/smoke/|client/ShowcaseRun|client/VisualSmokeTest)')

RENDER_PATH = r'(?i)(Renderer|Visual(s)?\.java|/render/|/particle/|/mixin/|shader|SharedCasingModels|CTBehaviour)'
RENDER_LINE = r'dev\.engine_room|net\.minecraft\.client\.renderer|RenderType|VertexConsumer|PartialModel|BakedModel'
SOUND_PATH = r'(?i)(sound|EngineNote|/synth)'
SOUND_LINE = r'SoundEvent|SoundInstance|SoundManager|org\.lwjgl\.openal'

# row: (pattern for a changed path, pattern for a changed line, gradle.properties keys of the other mod)
ROW_RULES = {
    'Pollution': (r'(?i)pollution', r'Pollution(Bridge|Compat|Probe)', r'pollution_|endertech_'),
    'Sable': (r'(?i)(sable|pocket)', r'Sable(Sound)?Bridge|SableCompat', r'sable_|aeronautics_'),
    'Tfmg': (r'(?i)(tfmg|/data/[^/]+/(tags/fluid|data_maps)/|Fuel\w*\.java$)', r'(?i)tfmg', r'tfmg_'),
    'Copycats': (r'(?i)copycat', r'(?i)copycats?plus|CopycatsPlus', r'copycats_'),
    'Energy': (r'(?i)(energy|alternator|battery)', r'I?EnergyStorage|Capabilities\.Energy', r'create_additions_'),
    'ElectroEnergetics': (r'(?i)(energy|energetics|alternator|battery)', r'I?EnergyStorage|Capabilities\.Energy',
                          r'electro_energetics_'),
    'Atmospherics': (r'(?i)(sable|pocket|atmospher)', r'Sable(Sound)?Bridge|SableCompat', r'atmospherics_|sable_|aeronautics_'),
    'DeepSeas': (r'(?i)(sable|pocket|deep_?seas)', r'Sable(Sound)?Bridge|SableCompat', r'deep_seas_|sable_|aeronautics_'),
    'LowHeated': (r'(?i)(low_?heat|refin|/Heat\w*\.java$)', r'HeatLevel|BlazeBurnerBlock', r'low_heated_'),
    'ColdSweat': (r'(?i)cold_?sweat', r'ColdSweat', r'cold_sweat_'),
    'FlywheelOff': (RENDER_PATH, RENDER_LINE, r'flywheel_'),
    'Sodium': (RENDER_PATH, RENDER_LINE, r'sodium_'),
    'Iris': (RENDER_PATH, RENDER_LINE, r'iris_|sodium_'),
    'Emi': (r'(?i)(/emi/|ViewerEntries)', r'ViewerEntries', r'emi_'),
    'Kubejs': (r'(?i)kubejs', r'CreateEnginesEvents', r'kubejs_|rhino_'),
    'Cc': (r'(?i)computercraft', r'ComputerCraftCompat', r'cc_tweaked_'),
    'Curios': (r'(?i)(curios|headphone)', r'CuriosBridge', r'curios_'),
    'Jade': (r'(?i)(jade|EngineTooltip)', r'EngineTooltip', r'jade_'),
    'SoundPhysics': (SOUND_PATH, SOUND_LINE, r'sound_physics_|cloth_config_'),
    'AmbientSounds': (SOUND_PATH, SOUND_LINE, r'ambient_sounds_|creative_core_'),
}
# A change to one of these can break any row
EVERY_ROW_FILE = re.compile(r'^(build\.gradle|settings\.gradle|gradle/|src/smoke/log-allowlist|' + JAVA
                            + r'(smoke/(SmokeVerify|LogScanner|SmokeReport)|client/smoke/IntegrationAudit))')
EVERY_ROW_KEY = r'^(neo_|create_|ponder_|flywheel_version|registrate_|minecraft_|loader_)'
NOT_EVERY_ROW_KEY = r'^create_additions_'

CREATE_PACKAGES = r'(com\.simibubi|net\.createmod|dev\.engine_room|com\.tterrag)'


def row_task(row):
    return ('runGameTestServer' if row in GAMETEST_ROWS else 'runSmokeAudit') + row


class Diff:
    """paths: every changed path. lines: path -> changed lines, marked + or -. read(path): the file as it is now."""

    def __init__(self, paths, lines, read):
        self.paths = sorted(set(paths))
        self.lines = lines
        self.read = read

    def changed(self, path):
        return [line[1:] for line in self.lines.get(path, [])]

    def keys(self):
        """gradle.properties keys whose line changed."""
        return {m.group(1) for line in self.changed('gradle.properties') if (m := re.match(r'\s*([\w.]+)\s*=', line))}


def is_docs(path):
    return path.endswith('.md') or path.startswith(('docs/', '.claude/'))


def release_kind(old, new):
    """'patch' only when both versions read as X.Y.Z, X.Y is the same and Z went up. Anything unclear is 'full'."""
    a, b = (re.fullmatch(r'(\d+)\.(\d+)\.(\d+)', v or '') for v in (old, new))
    if a and b and a.groups()[:2] == b.groups()[:2] and int(b.group(3)) > int(a.group(3)):
        return 'patch'
    return 'full'


def row_reason(diff, row):
    path_rule, line_rule, key_rule = ROW_RULES[row]
    for key in sorted(diff.keys()):
        if re.match(key_rule, key):
            return f'gradle.properties {key} changed'
        if re.match(EVERY_ROW_KEY, key) and not re.match(NOT_EVERY_ROW_KEY, key):
            return f'gradle.properties {key} changed'
    for path in diff.paths:
        if EVERY_ROW_FILE.match(path):
            return f'{path} changed'
        if not path.startswith((MAIN, SIM, 'src/generated/')) or HARNESS.match(path):
            continue
        if re.search(path_rule, path):
            return f'{path} changed'
        if path.endswith('.java') and any(re.search(line_rule, l) for l in diff.changed(path)):
            return f'{path} changes a line this row depends on'
    return None


def create_reason(diff):
    """Why the oldest and newest supported Create must be tried, or None."""
    for key in sorted(diff.keys()):
        if re.match(EVERY_ROW_KEY, key) and not re.match(NOT_EVERY_ROW_KEY, key):
            return f'gradle.properties {key} changed'
    for path in diff.paths:
        if path in ('build.gradle', 'settings.gradle') and any(
                re.search(CREATE_PACKAGES + r'|create_version|neo_version|ponder|flywheel', l) for l in diff.changed(path)):
            return f'{path} changes how Create or NeoForge is built against'
        if not path.startswith((MAIN, SIM)) or HARNESS.match(path) or path.startswith(JAVA + 'gametest/'):
            continue
        if re.search(r'(?i)mixin|neoforge\.mods\.toml|src/main/templates/', path):
            return f'{path} changed'
        if not path.endswith('.java'):
            continue
        text = diff.read(path)
        if text is None:
            continue  # deleted: whatever used it changed too
        names = re.findall(r'^import\s+(?:static\s+)?' + CREATE_PACKAGES + r'[\w.]*\.(\w+)\s*;', text, re.M)
        if not names:
            continue
        pattern = re.compile(r'\b(' + '|'.join(sorted({n for _, n in names})) + r')\b|' + CREATE_PACKAGES + r'|@Override')
        for line in diff.changed(path):
            if not line.lstrip().startswith(('//', '*', '/*')) and pattern.search(line):
                return f'{path} changes code that calls into Create'
    return None


def port_reason(diff, since):
    """Why the Forge 1.20.1 build is checked (tools/port_steps.py), or None. Every release publishes it."""
    if not since:
        return 'every release'
    for path in diff.paths:
        if path.startswith((MAIN, SIM, 'src/generated/', 'forge1201/', 'tools/port_', 'build.gradle', 'settings.gradle',
                            'gradle')) and not is_docs(path):
            return f'{path} changed'
    return None


def mutation_reasons(diff):
    """set -> why it must be re-run: only the sets whose checkers changed."""
    found = {}

    def add(sets, why):
        for name in sets:
            found.setdefault(name, why)

    for path in diff.paths:
        why = f'{path} changed'
        if path == 'scripts/smoke-mutations.ps1':
            add(MUTATION_SETS, why)
        elif path.startswith('src/smoke/log-allowlist'):
            add(['server', 'client', 'threads', 'crash'], why)
        elif path in ('build.gradle', 'settings.gradle'):
            if any(re.search(r'(?i)smoke|verify|jarServer|exclude ', l) for l in diff.changed(path)):
                add(MUTATION_SETS, why + ' (harness lines)')
        elif path.startswith(JAVA + 'smoke/'):
            name = path.rsplit('/', 1)[1]
            if name.startswith('Compat'):
                continue  # the compatibility scores: not part of what the script breaks
            if name == 'JarServer.java':
                add(['jar'], why)
            else:
                add(MUTATION_SETS, why)
        elif path.startswith(JAVA + 'client/smoke/'):
            if path.endswith('ThreadChurnAudit.java'):
                add(['threads'], why)
            else:
                add(['client', 'threads', 'crash'], why)
        elif re.match(JAVA + r'gametest/(SmokeAudit|ServerBudget)\w*\.java$', path):
            add(['server'], why)
        elif re.match(r'src/test/java/com/createengines/smoke/', path):
            continue
    return found


def core_reasons(diff, since):
    """step -> why. A release runs every core step. A rerun runs what the fix can affect."""
    if not since:
        return {step: 'every release' for step in CORE}
    found = {}
    for path in diff.paths:
        why = f'{path} changed'
        sim = '/engine/sim/' in path or path.startswith('sim/')
        if is_docs(path):
            steps = ['check']
        elif path.startswith('src/test/'):
            steps = ['check'] + (['pitest'] if sim else [])
        elif path.startswith(('tools/', 'scripts/', '.github/')):
            steps = ['check']
        elif path.startswith(JAVA + 'gametest/'):
            steps = ['smoke', 'check', 'build', 'jarServer']
        elif path.startswith((MAIN, SIM, 'src/generated/')):
            steps = ['smoke', 'check', 'build', 'jarServer', 'data'] + (['pitest'] if sim else [])
        elif path == 'src/smoke/mutation-ratchet.txt':
            steps = ['pitest']
        else:
            steps = CORE  # build files, compat guards, anything not placed above
        for step in steps:
            found.setdefault(step, why)
    return found


def plan(diff, kind, since=False, failed=(), full=False):
    """check name -> reason to run it, or None to skip it. Names: core steps, rows, 'create-range', 'mutations:SET'."""
    core = core_reasons(diff, since and not full)
    result = {step: core.get(step) for step in CORE}
    every_row = full or (not since and kind != 'patch')
    for row in GAMETEST_ROWS + CLIENT_ROWS:
        result[row] = ('full gate' if full else 'not a patch release') if every_row else row_reason(diff, row)
    result['create-range'] = 'full gate' if full else create_reason(diff)
    result['port'] = 'full gate' if full else port_reason(diff, since)
    mutations = mutation_reasons(diff)
    for name in MUTATION_SETS:
        result['mutations:' + name] = 'full gate' if full else mutations.get(name)
    for name in failed:
        match = next((k for k in result if k.lower() == name.lower() or
                      (k in GAMETEST_ROWS + CLIENT_ROWS and row_task(k).lower() == name.lower())), None)
        if match is None:
            raise ValueError(f'--failed {name}: no such check. Known: {", ".join(result)}')
        result[match] = 'it failed'
    return result


def git(root, *args):
    r = subprocess.run(['git', '-c', 'core.quotepath=off', *args], cwd=root, capture_output=True)
    if r.returncode:
        raise RuntimeError(f'git {" ".join(args)}: {r.stderr.decode("utf-8", "replace").strip()}')
    return r.stdout.decode('utf-8', 'replace')


def parse_diff(text):
    """path -> changed lines, from `git diff -U0 --no-renames` output."""
    lines, path, in_hunk = {}, None, False
    for line in text.splitlines():
        if line.startswith('diff --git '):
            path, in_hunk = line.rsplit(' b/', 1)[1], False
        elif line.startswith('@@'):
            in_hunk = True
        elif in_hunk and line[:1] in '+-' and path:
            lines.setdefault(path, []).append(line)
    return lines


def read_file(root, path):
    try:
        with open(os.path.join(root, path), encoding='utf-8', errors='replace') as f:
            return f.read()
    except OSError:
        return None


def load_diff(root, base):
    """Everything between base and the checkout as it is now, uncommitted and untracked files too."""
    paths = git(root, 'diff', '--name-only', '--no-renames', base).splitlines()
    lines = parse_diff(git(root, 'diff', '-U0', '--no-renames', '--no-color', '--no-ext-diff', base))
    for path in git(root, 'ls-files', '--others', '--exclude-standard').splitlines():
        paths.append(path)
        text = read_file(root, path)
        lines[path] = ['+' + l for l in (text or '').splitlines()]
    return Diff(paths, lines, lambda p: read_file(root, p))


def version_in(properties):
    m = re.search(r'^mod_version=(\S+)', properties or '', re.M)
    return m.group(1) if m else None


def scope(root=REPO, since=None, base=None, failed=(), full=False):
    """Returns (header line, plan)."""
    tag = base or git(root, 'describe', '--tags', '--abbrev=0', '--match', 'v*').strip()
    against = since or tag
    diff = load_diff(root, against)
    old = version_in(git(root, 'show', f'{tag}:gradle.properties'))
    new = version_in(read_file(root, 'gradle.properties'))
    kind = release_kind(old, new)
    result = plan(diff, kind, bool(since), failed, full)
    what = f'rerun of what changed since {since}' if since else f'release {old} -> {new} ({kind} gate)'
    if full:
        what = 'full gate'
    return f'{what}: {len(diff.paths)} files differ from {against}', result


def render(header, result):
    out = [header]
    for name, why in result.items():
        out.append(f'  {"RUN " if why else "skip"} {name:<22} {why or "n/a: nothing in the diff can affect it"}')
    if result['create-range']:
        out.append('  By hand: the oldest and newest supported Create (docs/STABILITY.md 2.2).')
    sets = [n.split(':')[1] for n, why in result.items() if n.startswith('mutations:') and why]
    if sets:
        out.append(f'  By hand: scripts/smoke-mutations.ps1, sets {", ".join(sets)}.')
    return '\n'.join(out)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--since', help='the commit the earlier gate run was on: scope a rerun after a fix')
    parser.add_argument('--base', help='the last release (default: the newest v* tag behind HEAD)')
    parser.add_argument('--failed', action='append', default=[], help='a check that failed and must run again')
    parser.add_argument('--full', action='store_true')
    args = parser.parse_args()
    try:
        print(render(*scope(REPO, args.since, args.base, args.failed, args.full)))
    except (RuntimeError, ValueError) as e:
        sys.exit(str(e))


if __name__ == '__main__':
    main()
