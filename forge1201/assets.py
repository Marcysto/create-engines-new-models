#!/usr/bin/env python3
"""
The mod's client assets for 1.20.1, from the main build's (one set of files, not a copy to keep in step).

  assets.py OUT     writes OUT/assets/... from ../src/main/resources/assets and ../src/generated/resources/assets

Lang, textures, sounds, particles, blockstates and models are the same files on 1.20.1, with NeoForge's model extensions
under Forge's names: a model loader neoforge:X is forge:X (the bucket's fluid_container, composite), the bucket parent
neoforge:item/bucket is forge:item/bucket, and an element's neoforge_data (its own light level) is forge_data. Any other
NeoForge name in a JSON asset fails the build rather than leave a model that renders as the missing texture.
The Ponder scenes (.nbt) go as they are; StructureFilesGameTests checks that each one reads on 1.20.1.
No client runs on the test server, so the build also checks what it can without one: every create_engines model a
blockstate or model names, and every create_engines texture a model names, is a file it ships.
"""
import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
SOURCES = [os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets'),
           os.path.join(HERE, '..', 'src', 'generated', 'resources', 'assets')]

LOADERS = {'neoforge:fluid_container': 'forge:fluid_container', 'neoforge:composite': 'forge:composite'}
PARENTS = {'neoforge:item/bucket': 'forge:item/bucket', 'neoforge:item/bucket_drip': 'forge:item/bucket_drip'}
KEYS = {'neoforge_data': 'forge_data'}

class Unported(Exception):
    pass


def convert(value, where):
    if isinstance(value, dict):
        out = {}
        for key, item in value.items():
            if key == 'loader':
                if item not in LOADERS and 'neoforge' in item:
                    raise Unported(f'{where}: loader {item}')
                item = LOADERS.get(item, item)
            elif key == 'parent' and isinstance(item, str):
                if item not in PARENTS and item.startswith('neoforge:'):
                    raise Unported(f'{where}: parent {item}')
                item = PARENTS.get(item, item)
            else:
                item = convert(item, where)
            key = KEYS.get(key, key)
            if 'neoforge' in key:
                raise Unported(f'{where}: key {key}')
            out[key] = item
        return out
    if isinstance(value, list):
        return [convert(v, where) for v in value]
    return value


def references(value, found):
    """The model and texture ids a blockstate or model names, as (kind, id)."""
    if isinstance(value, dict):
        for key, item in value.items():
            if key in ('model', 'parent') and isinstance(item, str):
                found.add(('models', item))
            elif key == 'textures' and isinstance(item, dict):
                for texture in item.values():
                    if isinstance(texture, str) and not texture.startswith('#'):
                        found.add(('textures', texture))
            else:
                references(item, found)
    elif isinstance(value, list):
        for item in value:
            references(item, found)


def check_references(root):
    problems = []
    base = os.path.join(root, 'create_engines')
    for folder in ('blockstates', 'models'):
        for parent, _, files in os.walk(os.path.join(base, folder)):
            for name in files:
                if not name.endswith('.json'):
                    continue
                path = os.path.join(parent, name)
                with open(path, encoding='utf-8') as f:
                    found = set()
                    references(json.load(f), found)
                for kind, ref in sorted(found):
                    if not ref.startswith('create_engines:'):
                        continue
                    suffix = '.json' if kind == 'models' else '.png'
                    target = os.path.join(base, kind, *ref.split(':', 1)[1].split('/')) + suffix
                    if not os.path.isfile(target):
                        problems.append(f'{os.path.relpath(path, root)} names {kind[:-1]} {ref}, which is not shipped')
    return problems


def main(out):
    target_root = os.path.join(out, 'assets')
    if os.path.isdir(target_root):
        shutil.rmtree(target_root)
    problems = []
    copied = converted = 0
    for source in SOURCES:
        for folder, _, files in os.walk(source):
            for name in sorted(files):
                path = os.path.join(folder, name)
                rel = os.path.relpath(path, source)
                target = os.path.join(target_root, rel)
                if os.path.exists(target):
                    problems.append(f'{rel}: in both the main and the generated assets')
                    continue
                os.makedirs(os.path.dirname(target), exist_ok=True)
                # Lang files are text the game shows, not model JSON: copied byte for byte, so nothing in them moves
                if name.endswith('.json') and os.sep + 'lang' + os.sep not in path:
                    with open(path, encoding='utf-8') as f:
                        value = json.load(f)
                    try:
                        ported = convert(value, rel.replace(os.sep, '/'))
                    except Unported as e:
                        problems.append(str(e))
                        continue
                    if ported != value:
                        converted += 1
                        with open(target, 'w', encoding='utf-8', newline='\n') as f:
                            json.dump(ported, f, indent=2)
                        continue
                shutil.copyfile(path, target)
                copied += 1
    if problems:
        sys.exit('assets.py: not checked against 1.20.1:\n  ' + '\n  '.join(problems))
    if not copied:
        sys.exit('assets.py: no assets found')
    missing = check_references(target_root)
    if missing:
        sys.exit('assets.py: missing assets:\n  ' + '\n  '.join(missing))
    print(f'assets.py: {copied} files copied, {converted} models moved to Forge names')


if __name__ == '__main__':
    main(sys.argv[1])
