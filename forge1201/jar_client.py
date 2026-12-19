#!/usr/bin/env python3
"""
Wave 6's client check: the built jar in a real Forge 1.20.1 client, launched as a launcher launches one.

  jar_client.py --install DIR --jar MOD_JAR --create CREATE_JAR --world WORLD_DIR --work DIR [--java JAVA] [--seconds N]

The development client runs Mojang's names from the classes folder, so it never reads the jar's refmap: a client mixin whose
remapped target is wrong works there and fails only in a real install. This starts the client from what Forge's installer
made (`--installClient` into DIR, with the vanilla 1.20.1 version file beside it), with the mod's jar and Create's released
jar (the -all one players install) alone in mods, offline, straight into a copy of WORLD_DIR (the world the jar server
check built, with its engines running). It lets the world run, closes the window as a player would, and fails unless:

- the game reached the world (the integrated server says the player joined) and stopped with no crash report;
- every mixin in the jar's two configs was applied (but those NOT_IN_PLAY names, whose target a game never loads): Forge's debug log names each one it mixes in, so a target the refmap
  does not resolve shows as a mixin that never applied, or as a mixin error;
- the log has no mixin, refmap, missing model or texture error, and no ERROR line from the mod or Create.

Vanilla's libraries the installer does not fetch are downloaded once into the install and checked by their SHA-1; the
assets are read from the Gradle cache the development client filled (index 5). Nothing here accepts a licence: a client
needs none, and no account is used (offline, singleplayer).
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import time
import urllib.request
import zipfile

VANILLA = '1.20.1'
FORGE = '1.20.1-forge-47.1.33'
ASSETS = os.path.join(os.path.expanduser('~'), '.gradle', 'caches', 'neoformruntime', 'assets')
JOIN = re.compile(r'\[Server thread/INFO\].*: (\w+) joined the game')
# Mixins whose target a player's game never loads, with the reason; each must still be in the jar and must not apply
NOT_IN_PLAY = {'GameTestStartMixin': 'its target, GameTestInfo, is loaded only when GameTests run',
               'GameTestBatchMixin': 'its target, GameTestBatchRunner, is loaded only when GameTests run'}
BAD = [
    # With countInjections, an injector that found fewer targets than it expects fails with "Injection validation failed";
    # the mod's configs set defaultRequire 0, so without it a target the refmap does not resolve would do nothing, silently
    (re.compile(r'Mixin apply .*failed|InvalidInjectionException|InvalidMixinException|Critical injection failure'
                r'|MixinTransformerError|Unable to locate obfuscation mapping|No refMap loaded|refmap.*could not be read'
                r'|Injection warning|Injection validation failed|expected \d+ invocation'),
     'mixin'),
    (re.compile(r'Missing (?:model|textures?)|Unable to load model|Exception loading blockstate', re.I), 'model'),
    (re.compile(r'/ERROR\] \[(?:com\.createengines|com\.simibubi|create_engines|net\.createmod)'), 'error'),
]


def rules_allow(rules):
    if not rules:
        return True
    allowed = False
    for rule in rules:
        os_rule = rule.get('os', {})
        if os_rule.get('name') not in (None, 'windows') or 'features' in rule or os_rule.get('arch') == 'x86':
            continue
        allowed = rule['action'] == 'allow'
    return allowed


def fetch(url, path, sha1):
    if os.path.isfile(path) and (not sha1 or hashlib.sha1(open(path, 'rb').read()).hexdigest() == sha1):
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    data = urllib.request.urlopen(url, timeout=120).read()
    if sha1 and hashlib.sha1(data).hexdigest() != sha1:
        sys.exit(f'jar_client.py: {url} does not match its SHA-1')
    with open(path, 'wb') as f:
        f.write(data)


def libraries(version, library_dir):
    paths = []
    for lib in version.get('libraries', []):
        if not rules_allow(lib.get('rules')):
            continue
        artifact = lib.get('downloads', {}).get('artifact')
        if not artifact:
            continue
        path = os.path.join(library_dir, *artifact['path'].split('/'))
        if artifact.get('url'):
            fetch(artifact['url'], path, artifact.get('sha1'))
        elif not os.path.isfile(path):
            sys.exit(f'jar_client.py: {path} is missing and has no download (run the Forge installer again)')
        paths.append(path)
    return paths


def flatten(args, values):
    out = []
    for arg in args:
        if isinstance(arg, dict):
            if not rules_allow(arg.get('rules')):
                continue
            arg = arg['value']
        for item in arg if isinstance(arg, list) else [arg]:
            out.append(re.sub(r'\$\{(\w+)\}', lambda m: values.get(m.group(1), ''), item))
    return out


def mixin_names(jar):
    """The mixins a client loads from the jar's configs, by class name as Mixin's log names them."""
    names = set()
    with zipfile.ZipFile(jar) as z:
        # A manifest wraps its lines at 72 bytes, going on in a line that starts with a space
        manifest = z.read('META-INF/MANIFEST.MF').decode('utf-8').replace('\r\n', '\n').replace('\n ', '')
        configs = re.search(r'^MixinConfigs: (.*)$', manifest, re.M)
        if not configs:
            sys.exit('jar_client.py: the jar names no MixinConfigs, so Forge would load none of its mixins')
        for config in configs.group(1).strip().split(','):
            data = json.loads(z.read(config.strip()))
            # 'server' mixins are a dedicated server's own; the client never loads them
            for key in ('mixins', 'client'):
                names.update(m.rsplit('.', 1)[-1] for m in data.get(key, []))
    return names


def main():
    global FORGE
    p = argparse.ArgumentParser()
    p.add_argument('--install', required=True)
    p.add_argument('--jar', required=True)
    p.add_argument('--create', required=True)
    p.add_argument('--world', required=True)
    p.add_argument('--work', required=True)
    p.add_argument('--java', default='java')
    p.add_argument('--seconds', type=int, default=60)
    # The loader's folder under versions/: NeoForge 47 installs as 1.20.1-forge-47.1.106
    p.add_argument('--loader-version', default=FORGE)
    a = p.parse_args()
    FORGE = a.loader_version

    install = os.path.abspath(a.install)
    library_dir = os.path.join(install, 'libraries')
    with open(os.path.join(install, 'versions', VANILLA, VANILLA + '.json')) as f:
        vanilla = json.load(f)
    with open(os.path.join(install, 'versions', FORGE, FORGE + '.json')) as f:
        forge = json.load(f)
    if not os.path.isfile(os.path.join(ASSETS, 'indexes', vanilla['assetIndex']['id'] + '.json')):
        sys.exit(f'jar_client.py: no asset index {vanilla["assetIndex"]["id"]} in {ASSETS} (run the port\'s runClient once)')

    classpath = libraries(forge, library_dir) + libraries(vanilla, library_dir)
    # A launcher puts the version's own jar last; Forge's ignore list keeps it off the module layer
    client_jar = os.path.join(install, 'versions', FORGE, FORGE + '.jar')
    if not os.path.isfile(client_jar):
        shutil.copyfile(os.path.join(install, 'versions', VANILLA, VANILLA + '.jar'), client_jar)
    classpath.append(client_jar)

    work = os.path.abspath(a.work)
    game = os.path.join(work, 'client')
    for stale in ('mods', 'saves', 'logs', 'crash-reports', 'config'):
        shutil.rmtree(os.path.join(game, stale), ignore_errors=True)
    os.makedirs(os.path.join(game, 'mods'))
    shutil.copy(a.jar, os.path.join(game, 'mods'))
    shutil.copy(a.create, os.path.join(game, 'mods'))
    shutil.copytree(a.world, os.path.join(game, 'saves', 'jar-server'))
    with open(os.path.join(game, 'options.txt'), 'w') as f:
        f.write('onboardAccessibility:false\npauseOnLostFocus:false\nskipMultiplayerWarning:true\n'
                'tutorialStep:none\nrenderDistance:6\nsoundCategory_master:0.0\n')
    natives = os.path.join(work, 'natives')
    os.makedirs(natives, exist_ok=True)

    values = {
        'library_directory': library_dir, 'classpath_separator': os.pathsep, 'version_name': FORGE,
        'natives_directory': natives, 'launcher_name': 'ce-jar-client', 'launcher_version': '1',
        'classpath': os.pathsep.join(classpath), 'auth_player_name': 'Dev', 'game_directory': game,
        'assets_root': ASSETS, 'assets_index_name': vanilla['assetIndex']['id'],
        'auth_uuid': '00000000000000000000000000000001', 'auth_access_token': '0', 'clientid': '', 'auth_xuid': '',
        'user_type': 'legacy', 'version_type': 'release',
    }
    command = ([a.java, '-Xmx3G', '-Dmixin.debug.countInjections=true'] + flatten(vanilla['arguments']['jvm'], values) + flatten(forge['arguments']['jvm'], values)
               + [forge['mainClass']] + flatten(vanilla['arguments']['game'], values)
               + flatten(forge['arguments']['game'], values) + ['--quickPlaySingleplayer', 'jar-server'])
    out_path = os.path.join(work, 'client-stdout.log')
    problems, passes = [], []
    with open(out_path, 'w', encoding='utf-8', errors='replace') as out:
        process = subprocess.Popen(command, cwd=game, stdout=out, stderr=subprocess.STDOUT)
        log = os.path.join(game, 'logs', 'latest.log')
        joined, deadline = None, time.time() + 600
        while time.time() < deadline and process.poll() is None:
            time.sleep(2)
            if os.path.isfile(log):
                m = JOIN.search(open(log, encoding='utf-8', errors='replace').read())
                if m:
                    joined = time.time()
                    break
        if joined is None:
            problems.append('the client did not reach the world within 600 s' if process.poll() is None
                            else f'the client stopped before it reached the world (exit {process.returncode})')
        else:
            passes.append('reached the world')
            time.sleep(a.seconds)
            if process.poll() is not None:
                problems.append(f'the client stopped by itself in the world (exit {process.returncode})')
        if process.poll() is None:
            # As a player closing the window: Minecraft saves the world and stops
            subprocess.run(['taskkill', '/PID', str(process.pid)], capture_output=True)
            try:
                process.wait(120)
                passes.append(f'closed, exit {process.returncode}')
            except subprocess.TimeoutExpired:
                problems.append('the client did not close within 120 s of its window being closed')
                process.kill()

    crashes = os.path.join(game, 'crash-reports')
    if os.path.isdir(crashes) and os.listdir(crashes):
        problems.append(f'a crash report was written in {crashes}')
    debug = os.path.join(game, 'logs', 'debug.log')
    text = open(debug, encoding='utf-8', errors='replace').read() if os.path.isfile(debug) else ''
    if not text:
        problems.append('no debug log')
    applied = {n.rsplit('.', 1)[-1] for n in re.findall(r'Mixing (\S+) from create_engines\.(?:client\.)?mixins\.json', text)}
    wanted = mixin_names(a.jar)
    never = sorted(wanted - applied - set(NOT_IN_PLAY))
    for name in never:
        problems.append(f'mixin {name} was never applied')
    for name, why in NOT_IN_PLAY.items():
        if name not in wanted:
            problems.append(f'NOT_IN_PLAY names {name}, which the jar no longer has')
        elif name in applied:
            problems.append(f'mixin {name} applied in play, so NOT_IN_PLAY is wrong about it')
        else:
            passes.append(f'mixin {name} not applied, as expected: {why}')
    passes.append(f'{len(wanted & applied)} of {len(wanted)} mixins applied')
    for line in text.splitlines():
        for pattern, kind in BAD:
            if pattern.search(line) and ('create_engines' in line or kind != 'model'):
                problems.append(f'[{kind}] {line.strip()[:300]}')
                break

    report = ['JAR CLIENT', *('PASS ' + p for p in passes), *('FAIL ' + p for p in problems),
              'RESULT: ' + ('FAIL' if problems else 'PASS')]
    os.makedirs(os.path.join(work, 'report'), exist_ok=True)
    with open(os.path.join(work, 'report', 'report.txt'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(report) + '\n')
    print('\n'.join(report))
    sys.exit(1 if problems else 0)


if __name__ == '__main__':
    main()
