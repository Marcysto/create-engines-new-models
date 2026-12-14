#!/usr/bin/env python3
"""Writes the recipe book unlocks: one advancement per crafting recipe, beside the recipes.

A recipe unlocks when the player holds its gating ingredient: the part of this mod it is built on, or else the
latest-game ingredient it asks for. Run it after adding or changing a crafting recipe (RecipeUnlocksTest says when).
"""

import json
import pathlib

DATA = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/data/create_engines'
RECIPES = DATA / 'recipe'
UNLOCKS = DATA / 'advancement/recipes'
BOOK = ('minecraft:crafting_shaped', 'minecraft:crafting_shapeless')

# Latest game first
GATES = [
    'create:precision_mechanism', 'create:electron_tube', 'create:brass_casing', 'create:brass_sheet',
    'create:brass_ingot', 'create:brass_nugget', 'create:copper_casing', 'create:copper_sheet', 'create:propeller',
    'create:basin', 'create:fluid_pipe', 'create:andesite_casing', 'create:large_cogwheel', 'create:iron_sheet',
    'create:cogwheel', 'create:shaft', 'create:cardboard', 'create:zinc_ingot',
    'create:zinc_nugget', 'create:andesite_alloy', 'minecraft:lever', 'minecraft:blue_dye', 'minecraft:quartz',
    'minecraft:redstone', 'minecraft:bucket', 'minecraft:copper_ingot', 'minecraft:iron_ingot', 'minecraft:paper',
    'minecraft:iron_nugget',
]


def ingredients(recipe):
    found = set()

    def walk(value):
        if isinstance(value, list):
            for each in value:
                walk(each)
        elif 'item' in value:
            found.add(value['item'])
        elif 'tag' in value:
            found.add('#' + value['tag'])

    walk(list(recipe['key'].values()) if 'key' in recipe else recipe['ingredients'])
    return found


def gate(name, found):
    ours = sorted(i for i in found if i.startswith('create_engines:'))
    if ours:
        return ours[0]
    for item in GATES:
        if item in found:
            return item
    raise SystemExit(f'{name}: none of {sorted(found)} is in GATES')


def unlock(name, recipe):
    item = gate(name, ingredients(recipe))
    out = {}
    if 'neoforge:conditions' in recipe:
        out['neoforge:conditions'] = recipe['neoforge:conditions']
    out['parent'] = 'minecraft:recipes/root'
    out['criteria'] = {'has_ingredient': {'trigger': 'minecraft:inventory_changed',
                                          'conditions': {'items': [{'items': item}]}}}
    out['rewards'] = {'recipes': [f'create_engines:{name}']}
    return out


def main():
    wanted = {}
    for path in sorted(RECIPES.rglob('*.json')):
        recipe = json.loads(path.read_text(encoding='utf-8'))
        if recipe['type'] in BOOK:
            name = path.relative_to(RECIPES).with_suffix('').as_posix()
            wanted[UNLOCKS / f'{name}.json'] = unlock(name, recipe)
    for stale in UNLOCKS.rglob('*.json'):
        if stale not in wanted:
            stale.unlink()
    for path, advancement in wanted.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(advancement, indent=2) + '\n', encoding='utf-8', newline='\n')
    print(f'{len(wanted)} recipe unlocks')


if __name__ == '__main__':
    main()
