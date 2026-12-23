#!/usr/bin/env python3
"""
The block loot tables for 1.20.1, from the main build's generated ones (one set of tables, not a copy to keep in step).

Used by data.py, which walks the main build's data and puts the tables in 1.20.1's folder.

Two differences: 1.20.1's folder is loot_tables (plural), and it has no item components, so the one 1.21 function the tables
use, copy_components of a part's wear and failure, becomes the port's create_engines:copy_carried_data, which puts the same
state on the drop through the block entity. Anything else 1.21-only fails the build: 1.20.1 drops a table it cannot read
with only a log line, and a block that quietly drops nothing is the failure this exists to prevent.
"""
import sys

# What the main build's tables copy, and so what copy_carried_data must stand for: the block entities carry exactly these
CARRIED = {'create_engines:wear', 'create_engines:failed'}
# A jerry can's table copies its fluid alone
CARRIED_CAN = {'create_engines:can_fluid'}
# Functions and conditions 1.20.1 reads as they are
KNOWN_1201 = {'minecraft:survives_explosion', 'minecraft:explosion_decay', 'minecraft:set_count', 'minecraft:copy_name',
              'minecraft:match_tool', 'minecraft:block_state_property'}


def port_function(function, where):
    name = function.get('function')
    if name == 'minecraft:copy_components':
        if function.get('source') != 'block_entity' or set(function.get('include', [])) not in (CARRIED, CARRIED_CAN) or 'exclude' in function:
            sys.exit(f'loot.py: {where} copies {function}, not the wear and failure state copy_carried_data stands for')
        if 'conditions' in function:
            sys.exit(f'loot.py: {where} has a condition on its copy_components, which the port does not carry over')
        return {'function': 'create_engines:copy_carried_data'}
    if name == 'minecraft:set_name':
        # 1.20.1 reads the name as a text component, which a plain string is; 1.21's "target" it does not have
        if set(function) - {'function', 'name'}:
            sys.exit(f'loot.py: {where} sets a name with {sorted(function)}, more than 1.20.1 reads')
        return function
    if name not in KNOWN_1201:
        sys.exit(f'loot.py: {where} uses {name}, which the port has not checked against 1.20.1')
    return function


def check_conditions(conditions, where):
    for condition in conditions or []:
        if condition.get('condition') not in KNOWN_1201:
            sys.exit(f'loot.py: {where} uses condition {condition.get("condition")}, which the port has not checked against 1.20.1')


def port_table(table, where):
    for pool in table.get('pools', []):
        check_conditions(pool.get('conditions'), where)
        for function in pool.get('functions', []):
            port_function(function, where)
        for entry in pool.get('entries', []):
            check_conditions(entry.get('conditions'), where)
            if 'functions' in entry:
                entry['functions'] = [port_function(f, where) for f in entry['functions']]
    return table
