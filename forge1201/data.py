#!/usr/bin/env python3
"""
The mod's data files for 1.20.1, from the main build's (one set of files, not a copy to keep in step).

  data.py OUT     writes OUT/data/... from ../src/main/resources and ../src/generated/resources

What differs on 1.20.1, and so what this does:
  - folders: recipe, advancement, loot_table, structure and tags/block|item|fluid are plural there (recipes, advancements,
    loot_tables, structures, tags/blocks|items|fluids); the mod's own folders (cam_profiles, part_effects) and NeoForge's
    furnace fuel map (read by the port's shim FurnaceFuels) go as they are, and the structure files (1.21 NBT) go byte for
    byte, checked by StructureFilesGameTests;
  - the fluid data maps (data/create_engines/data_maps) are copied by build.gradle, which the spike build without the
    generated tree needs too; Sable's files are left out, as Sable has no 1.20.1 build;
  - common tags: 1.21's c: are 1.20.1's forge:, in a file's place and in every reference to one;
  - recipes: a result names its item with "item", not "id"; Create 6.0.8 keys are camelCase (heatRequirement) and a fluid
    ingredient is {"fluid", "amount"} or {"fluidTag", "amount"}, a fluid result {"fluid", "amount"}; NeoForge's load
    conditions are Forge's ("conditions", forge:mod_loaded);
  - advancements: an icon names its item with "item", and an item predicate's "items" is a list;
  - loot tables: loot.py.
Anything not checked against 1.20.1 fails the build rather than load as something else or not at all: 1.20.1 skips a file it
cannot read with only a log line, and a recipe or advancement that quietly is not there is the failure this exists to prevent.
"""
import json
import os
import shutil
import sys

import loot

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = os.path.join(HERE, '..', 'src', 'main', 'resources', 'data')
GENERATED = os.path.join(HERE, '..', 'src', 'generated', 'resources', 'data')

TAG_FOLDERS = {'block': 'blocks', 'item': 'items', 'fluid': 'fluids'}
# Create's processing recipe keys, 1.21 name to 6.0.8's
CREATE_KEYS = {'heat_requirement': 'heatRequirement', 'processing_time': 'processingTime',
               'transitional_item': 'transitionalItem', 'accept_mirrored': 'acceptMirrored',
               'keep_held_item': 'keepHeldItem'}
PROCESSING = {'create:mixing', 'create:compacting', 'create:deploying', 'create:cutting', 'create:splashing',
              'create:pressing', 'create:filling', 'create:emptying', 'create:milling', 'create:crushing'}
# The mod's own ingredient, which the port registers with the same JSON (overlay NewPartIngredient)
OWN_INGREDIENTS = {'create_engines:new_part'}
class Unported(Exception):
    pass


def common(name):
    """A tag id with 1.21's common namespace moved to 1.20.1's."""
    tag = name.startswith('#')
    bare = name[1:] if tag else name
    if bare.startswith('c:'):
        bare = 'forge:' + bare[2:]
    return ('#' if tag else '') + bare


# Recipes

def ingredient(value, where):
    if isinstance(value, list):
        return [ingredient(v, where) for v in value]
    if not isinstance(value, dict):
        raise Unported(f'{where}: ingredient {value!r}')
    kind = value.get('type')
    if kind == 'neoforge:single':
        return {'fluid': value['fluid'], 'amount': value['amount']}
    if kind == 'neoforge:tag':
        return {'fluidTag': common(value['tag']), 'amount': value['amount']}
    if kind is not None and kind not in OWN_INGREDIENTS:
        raise Unported(f'{where}: ingredient type {kind}')
    out = dict(value)
    if 'tag' in out:
        out['tag'] = common(out['tag'])
    unknown = set(out) - {'type', 'item', 'tag'}
    if unknown:
        raise Unported(f'{where}: ingredient keys {sorted(unknown)}')
    return out


def item_result(value, where):
    unknown = set(value) - {'id', 'count', 'chance'}
    if unknown or 'id' not in value:
        raise Unported(f'{where}: result {value}')
    out = {'item': value['id']}
    for key in ('count', 'chance'):
        if key in value:
            out[key] = value[key]
    return out


def processing_result(value, where):
    if 'amount' in value:
        unknown = set(value) - {'id', 'amount'}
        if unknown:
            raise Unported(f'{where}: fluid result {value}')
        return {'fluid': value['id'], 'amount': value['amount']}
    return item_result(value, where)


def processing(recipe, where):
    out = {}
    for key, value in recipe.items():
        key = CREATE_KEYS.get(key, key)
        if key == 'ingredients':
            value = [ingredient(v, where) for v in value]
        elif key == 'ingredient':
            value = ingredient(value, where)
        elif key == 'results':
            value = [processing_result(v, where) for v in value]
        elif key == 'transitionalItem':
            value = item_result(value, where)
        elif key == 'sequence':
            value = [step(s, where) for s in value]
        elif key not in ('type', 'heatRequirement', 'processingTime', 'loops', 'keepHeldItem'):
            raise Unported(f'{where}: key {key} of {recipe["type"]}')
        out[key] = value
    return out


def step(recipe, where):
    if recipe.get('type') not in PROCESSING:
        raise Unported(f'{where}: sequence step {recipe.get("type")}')
    return processing(recipe, where)


def crafting(recipe, where):
    out = {}
    for key, value in recipe.items():
        key = CREATE_KEYS.get(key, key)
        if key == 'key':
            value = {k: ingredient(v, where) for k, v in value.items()}
        elif key == 'ingredients':
            value = [ingredient(v, where) for v in value]
        elif key == 'result':
            value = item_result(value, where)
        elif key not in ('type', 'category', 'pattern', 'group', 'acceptMirrored', 'show_notification'):
            raise Unported(f'{where}: key {key} of {recipe["type"]}')
        out[key] = value
    return out


def refining(recipe, where):
    # The port's RefiningRecipe reads the main build's JSON as it is; only a common tag moves
    out = json.loads(json.dumps(recipe))
    catalyst = out.get('catalyst')
    if catalyst:
        catalyst['ingredient'] = ingredient(catalyst['ingredient'], where)
    if 'tag' in out.get('feed', {}):
        out['feed']['tag'] = common(out['feed']['tag'])
    return out


def conditions(recipe, where):
    found = recipe.pop('neoforge:conditions', None)
    if found is None:
        return None
    out = []
    for condition in found:
        if condition.get('type') != 'neoforge:mod_loaded' or set(condition) != {'type', 'modid'}:
            raise Unported(f'{where}: condition {condition}')
        out.append({'type': 'forge:mod_loaded', 'modid': condition['modid']})
    return out


def recipe_file(recipe, where):
    recipe = dict(recipe)
    loaded = conditions(recipe, where)
    kind = recipe.get('type')
    if kind in ('minecraft:crafting_shaped', 'minecraft:crafting_shapeless', 'create:mechanical_crafting'):
        out = crafting(recipe, where)
    elif kind in PROCESSING or kind == 'create:sequenced_assembly':
        out = processing(recipe, where)
    elif kind == 'create_engines:refining':
        out = refining(recipe, where)
    else:
        raise Unported(f'{where}: recipe type {kind}')
    if loaded:
        out = {'conditions': loaded, **out}
    return out


# Advancements

def icon(value, where):
    unknown = set(value) - {'id', 'count'}
    if unknown or value.get('count', 1) != 1:
        raise Unported(f'{where}: icon {value}')
    return {'item': value['id']}


def criterion(value, where):
    trigger = value.get('trigger')
    out = dict(value)
    if trigger == 'minecraft:inventory_changed':
        predicates = []
        for predicate in value['conditions']['items']:
            if set(predicate) != {'items'}:
                raise Unported(f'{where}: item predicate {predicate}')
            items = predicate['items']
            predicates.append({'items': items if isinstance(items, list) else [items]})
        out['conditions'] = {'items': predicates}
    elif trigger not in ('create_engines:event', 'minecraft:tick'):
        raise Unported(f'{where}: trigger {trigger}')
    return out


def advancement_file(advancement, where):
    out = dict(advancement)
    loaded = conditions(out, where)
    unknown = set(out) - {'parent', 'criteria', 'display', 'requirements', 'rewards', 'sends_telemetry_event'}
    if unknown:
        raise Unported(f'{where}: keys {sorted(unknown)}')
    if loaded:
        out['conditions'] = loaded
    if 'display' in out:
        display = dict(out['display'])
        display['icon'] = icon(display['icon'], where)
        out['display'] = display
    out['criteria'] = {k: criterion(v, where) for k, v in out['criteria'].items()}
    rewards = out.get('rewards', {})
    if set(rewards) - {'loot', 'experience', 'recipes', 'function'}:
        raise Unported(f'{where}: rewards {rewards}')
    return out


# Tags

def tag_file(tag, where):
    out = dict(tag)
    values = []
    for value in tag.get('values', []):
        if isinstance(value, str):
            values.append(common(value))
        elif isinstance(value, dict) and set(value) <= {'id', 'required'}:
            values.append({**value, 'id': common(value['id'])})
        else:
            raise Unported(f'{where}: tag value {value}')
    out['values'] = values
    if set(out) - {'values', 'replace'}:
        raise Unported(f'{where}: keys {sorted(out)}')
    return out


# The walk

def json_files(root):
    for folder, _, files in os.walk(root):
        for name in sorted(files):
            if name.endswith('.json'):
                path = os.path.join(folder, name)
                yield os.path.relpath(path, root).replace(os.sep, '/'), path


def read(path):
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def write(out, rel, value):
    target = os.path.join(out, 'data', rel)
    if os.path.exists(target):
        sys.exit(f'data.py: two sources write {rel}')
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with open(target, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, indent=2)


def as_it_is(value, where):
    return value


# Folders the build copies itself, or that belong to a mod with no 1.20.1 build: (namespace, folder) -> why
NOT_HERE = {('create_engines', 'data_maps'): 'build.gradle copies it',
            ('sable', 'physics_block_properties'): 'Sable has no 1.20.1 build'}


def ported_path(rel):
    """Where a main build data file goes on 1.20.1, and how it is converted; None for what is not carried here."""
    parts = rel.split('/')
    namespace, folder = parts[0], parts[1]
    if (namespace, folder) in NOT_HERE:
        return None, None
    if folder in ('cam_profiles', 'part_effects') and namespace == 'create_engines':
        return rel, as_it_is
    if rel == 'neoforge/data_maps/item/furnace_fuels.json':
        return rel, as_it_is
    if folder == 'recipe':
        return '/'.join([namespace, 'recipes'] + parts[2:]), recipe_file
    if folder == 'advancement':
        return '/'.join([namespace, 'advancements'] + parts[2:]), advancement_file
    if folder == 'tags' and parts[2] in TAG_FOLDERS:
        return '/'.join(['forge' if namespace == 'c' else namespace, 'tags', TAG_FOLDERS[parts[2]]] + parts[3:]), tag_file
    if folder == 'loot_table':
        return '/'.join([namespace, 'loot_tables'] + parts[2:]), lambda t, w: loot.port_table(t, w)
    raise Unported(f'{rel}: a data folder data.py has not checked against 1.20.1')


def structures(root, out):
    """The structure files, byte for byte into 1.20.1's plural folder."""
    count = 0
    for folder, _, files in os.walk(root):
        for name in sorted(files):
            path = os.path.join(folder, name)
            rel = os.path.relpath(path, root).replace(os.sep, '/')
            parts = rel.split('/')
            if len(parts) < 3 or parts[1] != 'structure':
                continue
            if not name.endswith('.nbt'):
                sys.exit(f'data.py: {rel} is not a structure file')
            target = os.path.join(out, 'data', parts[0], 'structures', *parts[2:])
            os.makedirs(os.path.dirname(target), exist_ok=True)
            shutil.copyfile(path, target)
            count += 1
    return count


def main(out):
    data = os.path.join(out, 'data')
    if os.path.isdir(data):
        shutil.rmtree(data)
    counts = {}
    problems = []
    for root in (MAIN, GENERATED):
        structure_count = structures(root, out)
        if structure_count:
            counts['structures'] = counts.get('structures', 0) + structure_count
        for rel, path in json_files(root):
            try:
                target, convert = ported_path(rel)
            except Unported as e:
                problems.append(str(e))
                continue
            if target is None:
                continue
            value = read(path)
            try:
                write(out, target, convert(value, rel))
            except Unported as e:
                problems.append(str(e))
                continue
            kind = target.split('/')[1]
            counts[kind] = counts.get(kind, 0) + 1
    if problems:
        sys.exit('data.py: not checked against 1.20.1:\n  ' + '\n  '.join(problems))
    for kind in ('recipes', 'advancements', 'tags', 'loot_tables', 'structures', 'cam_profiles', 'part_effects',
                 'data_maps'):
        if not counts.get(kind):
            sys.exit(f'data.py: no {kind} ported')
    print('data.py: ' + ', '.join(f'{n} {k}' for k, n in sorted(counts.items())))


if __name__ == '__main__':
    main(sys.argv[1])
