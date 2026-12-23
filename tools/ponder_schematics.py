"""Writes the Ponder scene schematics to src/main/resources/assets/create_engines/ponder/.

Run from the repository root: python tools/ponder_schematics.py
Each scene is a list of (x, y, z, block, properties) on top of Create's usual snow / white concrete base plate.
"""
import gzip
import os
import struct

OUT = "src/main/resources/assets/create_engines/ponder"
DATA_VERSION = 3955  # Minecraft 1.21.1


def _string(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def _named(tag, name, payload):
    return bytes([tag]) + _string(name) + payload


def _int(value):
    return struct.pack(">i", value)


def _list(tag, items):
    return bytes([tag]) + struct.pack(">i", len(items)) + b"".join(items)


def _compound(entries):
    return b"".join(entries) + b"\x00"


def write_schematic(name, size, blocks):
    sx, sy, sz = size
    palette = []
    index = {}

    def state_id(block, properties):
        key = (block, tuple(sorted(properties.items())))
        if key not in index:
            index[key] = len(palette)
            palette.append(key)
        return index[key]

    placed = {}
    for x in range(sx):
        for z in range(sz):
            plate = "minecraft:snow_block" if (x + z) % 2 == 0 else "minecraft:white_concrete"
            placed[(x, 0, z)] = state_id(plate, {})
    for x, y, z, block, properties in blocks:
        placed[(x, y, z)] = state_id(block, properties)

    palette_tags = []
    for block, properties in palette:
        entries = [_named(8, "Name", _string(block))]
        if properties:
            entries.append(_named(10, "Properties",
                                  _compound([_named(8, k, _string(v)) for k, v in properties])))
        palette_tags.append(_compound(entries))
    block_tags = [_compound([_named(9, "pos", _list(3, [_int(c) for c in pos])), _named(3, "state", _int(state))])
                  for pos, state in sorted(placed.items())]
    root = _compound([
        _named(3, "DataVersion", _int(DATA_VERSION)),
        _named(9, "size", _list(3, [_int(sx), _int(sy), _int(sz)])),
        _named(9, "palette", _list(10, palette_tags)),
        _named(9, "blocks", _list(10, block_tags)),
        _named(9, "entities", _list(0, [])),
    ])
    path = os.path.join(OUT, name + ".nbt")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.open(path, "wb") as fh:
        fh.write(_named(10, "", root))
    print("wrote", path)


def ce(name):
    return "create_engines:" + name


def axis(a):
    return {"axis": a}


def cylinder(facing):
    return {"facing": facing, "piston": "true", "connecting_rod": "true"}


def head(facing):
    return {"facing": facing, "injector": "true"}


def facing(f):
    return {"facing": f}


def pipe(*open_ends):
    """A pipe open on the given sides."""
    return {side: "true" for side in open_ends}


write_schematic("crankshaft", (7, 5, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (4, 1, 3, ce("crank_throw"), axis("x")),
    (5, 1, 3, ce("crankshaft"), axis("x")),
    (6, 1, 3, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (4, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (4, 3, 3, ce("cylinder_head"), head("up")),
    # A second bank on the north face of the second throw, for the V layout
    (4, 1, 2, ce("cylinder"), cylinder("north")),
    (4, 1, 1, ce("cylinder_head"), head("north")),
])

write_schematic("cylinder", (5, 6, 5), [
    (1, 1, 2, ce("crankshaft"), axis("x")),
    (2, 1, 2, ce("crank_throw"), axis("x")),
    (3, 1, 2, ce("crankshaft"), axis("x")),
    (2, 2, 2, ce("cylinder"), cylinder("up")),
    (2, 3, 2, ce("cylinder_head"), head("up")),
    (2, 3, 1, ce("air_intake"), facing("north")),
    (2, 3, 3, ce("exhaust_outlet"), facing("south")),
    (2, 4, 2, ce("cam_lobe"), axis("x")),
    (1, 4, 2, ce("camshaft"), axis("x")),
    (3, 4, 2, ce("camshaft"), axis("x")),
])

write_schematic("camshaft", (7, 5, 7), [
    (1, 1, 2, ce("crankshaft"), axis("x")),
    (2, 1, 2, ce("crank_throw"), axis("x")),
    (3, 1, 2, ce("crankshaft"), axis("x")),
    (4, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (5, 1, 2, "create:cogwheel", {"axis": "x", "waterlogged": "false"}),
    (2, 2, 2, ce("cylinder"), cylinder("up")),
    (2, 3, 2, ce("cylinder_head"), head("up")),
    (2, 3, 1, ce("air_intake"), facing("north")),
    (1, 3, 2, ce("exhaust_outlet"), facing("west")),
    (2, 3, 3, ce("cam_lobe"), axis("x")),
    (3, 3, 3, ce("camshaft"), axis("x")),
    (4, 3, 3, ce("camshaft"), axis("x")),
    (5, 3, 3, ce("camshaft"), axis("x")),
    (5, 2, 3, "create:large_cogwheel", {"axis": "x", "waterlogged": "false"}),
    (6, 2, 3, "create:encased_chain_drive", {"axis": "x", "part": "none", "connected_along_first_coordinate": "false"}),
    (6, 3, 3, "create:encased_chain_drive", {"axis": "x", "part": "none", "connected_along_first_coordinate": "false"}),
])

write_schematic("airflow", (6, 6, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crank_throw"), axis("x")),
    (4, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (3, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (3, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("intake_manifold"), pipe("west", "east", "south")),
    (3, 3, 2, ce("intake_manifold"), pipe("west", "south")),
    (1, 3, 2, ce("air_intake"), facing("west")),
    (2, 3, 4, ce("exhaust_manifold"), pipe("north", "east")),
    (3, 3, 4, ce("exhaust_manifold"), pipe("north", "west", "up")),
    (3, 4, 4, ce("exhaust_outlet"), facing("up")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (3, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (4, 4, 3, ce("camshaft"), axis("x")),
])

write_schematic("spark", (6, 6, 6), [
    (0, 1, 3, ce("alternator"), axis("x")),
    (1, 2, 3, ce("battery"), {}),
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), {**head("up"), "spark_plug": "true"}),
    (2, 3, 2, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
])

write_schematic("starter", (5, 6, 5), [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("crank_throw"), axis("x")),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (2, 3, 3, ce("cylinder"), cylinder("up")),
    (2, 4, 3, ce("cylinder_head"), head("up")),
    (1, 2, 2, ce("starter"), facing("south")),
    (1, 2, 1, "create:shaft", {"axis": "z", "waterlogged": "false"}),
    (1, 2, 0, "create:creative_motor", facing("south")),
    (0, 2, 2, "minecraft:redstone_block", {}),
])

write_schematic("lubrication", (6, 6, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    # Oil comes in through a pipe from a tank, into the side of the head
    (3, 3, 3, "create:fluid_pipe", {"east": "true", "west": "true", "north": "false", "south": "false",
                                    "up": "false", "down": "false", "waterlogged": "false"}),
    (4, 3, 3, "create:fluid_tank", {}),
])

write_schematic("throttle", (6, 6, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("throttle"), pipe("north", "south")),
    (2, 3, 1, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
    # A lever beside the throttle body stands in for a pedal
    (3, 2, 2, "minecraft:stone", {}),
    (3, 3, 2, "minecraft:lever", {"face": "floor", "facing": "north", "powered": "false"}),
])

write_schematic("mixture", (6, 6, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
])

write_schematic("turbocharger", (7, 6, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    # The turbo is bolted to the head's exhaust; its compressor faces west
    (1, 3, 3, ce("turbocharger"), facing("west")),
    (0, 3, 3, ce("air_intake"), facing("west")),
    (1, 3, 4, ce("exhaust_outlet"), facing("south")),
    # The compressor's output runs round to the head's intake
    (1, 3, 2, ce("intake_manifold"), pipe("south", "east")),
    (2, 3, 2, ce("intake_manifold"), pipe("west", "south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
    # Redstone for the wastegate, kept out of sight until the scene shows it
    (1, 2, 3, "minecraft:redstone_block", {}),
])

# A turbo away from the heads, with neither port on it: a manifold into its turbine face, air to its compressor face, and
# both outlets leaving by side faces
write_schematic("turbo_piped", (7, 6, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crank_throw"), axis("x")),
    (4, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (3, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (3, 3, 3, ce("cylinder_head"), head("up")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (3, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (4, 4, 3, ce("camshaft"), axis("x")),
    (2, 3, 4, ce("exhaust_manifold"), pipe("north", "east")),
    (3, 3, 4, ce("exhaust_manifold"), pipe("north", "west", "east")),
    (4, 3, 4, ce("turbocharger"), facing("east")),
    (4, 4, 4, ce("exhaust_manifold"), pipe("down", "up")),
    (4, 5, 4, ce("exhaust_outlet"), facing("up")),
    (5, 3, 4, ce("intake_manifold"), pipe("west", "east")),
    (6, 3, 4, ce("air_intake"), facing("east")),
    # The charge pipe; the scene later puts an intercooler in place of its first length
    (4, 3, 3, ce("intake_manifold"), pipe("south", "north")),
    (4, 3, 2, ce("intake_manifold"), pipe("south", "west")),
    (3, 3, 2, ce("intake_manifold"), pipe("east", "west", "south")),
    (2, 3, 2, ce("intake_manifold"), pipe("east", "south")),
])

# Twin turbos: one on each head's exhaust, both compressors feeding one intake pipe
write_schematic("turbo_twin", (7, 6, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (4, 1, 3, ce("crank_throw"), axis("x")),
    (5, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (4, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (4, 3, 3, ce("cylinder_head"), head("up")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (4, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
    (5, 4, 3, ce("camshaft"), axis("x")),
    (2, 3, 4, ce("turbocharger"), facing("south")),
    (4, 3, 4, ce("turbocharger"), facing("south")),
    (2, 4, 4, ce("exhaust_outlet"), facing("up")),
    (4, 4, 4, ce("exhaust_outlet"), facing("up")),
    (2, 3, 5, ce("air_intake"), facing("south")),
    (4, 3, 5, ce("air_intake"), facing("south")),
    (1, 3, 4, ce("intake_manifold"), pipe("east", "north")),
    (1, 3, 3, ce("intake_manifold"), pipe("south", "north")),
    (1, 3, 2, ce("intake_manifold"), pipe("south", "east")),
    (2, 3, 2, ce("intake_manifold"), pipe("west", "south", "east")),
    (3, 3, 2, ce("intake_manifold"), pipe("west", "east")),
    (4, 3, 2, ce("intake_manifold"), pipe("west", "south", "east")),
    (5, 3, 2, ce("intake_manifold"), pipe("west", "south")),
    (5, 3, 3, ce("intake_manifold"), pipe("north", "south")),
    (5, 3, 4, ce("intake_manifold"), pipe("north", "west")),
])

write_schematic("supercharger", (7, 6, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (1, 3, 3, ce("exhaust_outlet"), facing("west")),
    # Air runs south from the intake through the blower (shaft along X) to the head. The pipe between blower and head is
    # where the scene later fits the intercooler, after the compressor
    (2, 3, 2, ce("intake_manifold"), pipe("north", "south")),
    (2, 3, 1, ce("supercharger"), axis("x")),
    (2, 3, 0, ce("air_intake"), facing("north")),
    (3, 3, 1, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (4, 3, 1, "create:creative_motor", facing("west")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
])

write_schematic("transmission", (8, 4, 5), [
    (0, 1, 2, "create:creative_motor", facing("east")),
    (1, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (2, 1, 2, ce("transmission"), axis("x")),
    (3, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (4, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (5, 1, 2, "create:flywheel", {"axis": "x", "waterlogged": "false"}),
    # A lever beside the transmission selects a gear by redstone strength
    (2, 1, 3, "minecraft:lever", {"face": "floor", "facing": "north", "powered": "false"}),
])

write_schematic("differential", (7, 3, 5), [
    # Drive comes in at the north face; the two outputs run east and west along the block's axis
    (3, 1, 0, "create:creative_motor", facing("south")),
    (3, 1, 1, "create:shaft", {"axis": "z", "waterlogged": "false"}),
    (3, 1, 2, ce("differential"), {"facing": "north", "axis_along_first_coordinate": "true"}),
    (2, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (1, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (4, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (5, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (0, 1, 2, "create:flywheel", {"axis": "x", "waterlogged": "false"}),
    (6, 1, 2, "create:flywheel", {"axis": "x", "waterlogged": "false"}),
    # A lever on top locks it
    (3, 2, 2, "minecraft:lever", {"face": "floor", "facing": "north", "powered": "false"}),
])

write_schematic("torsen_differential", (7, 3, 5), [
    # The differential's layout with the torque-sensing block: drive in at the north face, a flywheel on each output
    (3, 1, 0, "create:creative_motor", facing("south")),
    (3, 1, 1, "create:shaft", {"axis": "z", "waterlogged": "false"}),
    (3, 1, 2, ce("torsen_differential"), {"facing": "north", "axis_along_first_coordinate": "true"}),
    (2, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (1, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (4, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (5, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (0, 1, 2, "create:flywheel", {"axis": "x", "waterlogged": "false"}),
    (6, 1, 2, "create:flywheel", {"axis": "x", "waterlogged": "false"}),
    (3, 2, 2, "minecraft:lever", {"face": "floor", "facing": "north", "powered": "false"}),
])

write_schematic("center_differential", (7, 4, 5), [
    # A transfer case: drive in from above, the front output out to the east and the rear one to the west
    (3, 3, 2, "create:creative_motor", facing("down")),
    (3, 2, 2, "create:shaft", {"axis": "y", "waterlogged": "false"}),
    (3, 1, 2, ce("center_differential"),
     {"facing": "up", "axis_along_first_coordinate": "true", "flipped": "false"}),
    (2, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (1, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (0, 1, 2, "create:flywheel", {"axis": "x", "waterlogged": "false"}),
    (4, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (5, 1, 2, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (6, 1, 2, "create:flywheel", {"axis": "x", "waterlogged": "false"}),
    # A lever beside it locks it
    (3, 1, 1, "minecraft:lever", {"face": "floor", "facing": "north", "powered": "false"}),
])

write_schematic("summing_differential", (7, 3, 5), [
    # Two engines (crankshaft ends) against the side faces; the single shaft on the south face is the output
    (1, 1, 2, ce("crankshaft"), axis("x")),
    (2, 1, 2, ce("crankshaft"), axis("x")),
    (3, 1, 2, ce("summing_differential"), {"facing": "south", "axis_along_first_coordinate": "true"}),
    (4, 1, 2, ce("crankshaft"), axis("x")),
    (5, 1, 2, ce("crankshaft"), axis("x")),
    (3, 1, 3, "create:shaft", {"axis": "z", "waterlogged": "false"}),
    (3, 1, 4, "create:flywheel", {"axis": "z", "waterlogged": "false"}),
])

write_schematic("radiator", (6, 6, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (3, 1, 2, ce("radiator"), {}),
    # A fan blowing south at the radiator over one block of air
    (3, 1, 0, "create:encased_fan", facing("south")),
    (3, 2, 2, "create:basin", {"facing": "down"}),
])

write_schematic("sump", (6, 6, 6), [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("crank_throw"), axis("x")),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (2, 3, 3, ce("cylinder"), cylinder("up")),
    (2, 4, 3, ce("cylinder_head"), head("up")),
    (3, 1, 3, ce("sump"), {}),
    (4, 1, 3, "create:fluid_pipe", {"east": "true", "west": "true", "north": "false", "south": "false",
                                    "up": "false", "down": "false", "waterlogged": "false"}),
    (5, 1, 3, "create:fluid_tank", {}),
])

# Four cylinders in a row, with a cam lobe over each head, for setting the firing order
firing_order = [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (6, 1, 3, ce("crankshaft"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (6, 4, 3, ce("camshaft"), axis("x")),
]
for x in range(2, 6):
    firing_order += [
        (x, 1, 3, ce("crank_throw"), axis("x")),
        (x, 2, 3, ce("cylinder"), cylinder("up")),
        (x, 3, 3, ce("cylinder_head"), head("up")),
        (x, 3, 2, ce("air_intake"), facing("north")),
        (x, 3, 4, ce("exhaust_outlet"), facing("south")),
        (x, 4, 3, ce("cam_lobe"), axis("x")),
    ]
# A Create flywheel on the crank's axis, which the firing order page brings in to show inertia (other pages leave it hidden)
firing_order.append((7, 1, 3, "create:flywheel", {"axis": "x", "waterlogged": "false"}))
write_schematic("firing_order", (8, 5, 8), firing_order)

# A small V: one bank bored up and one bored north from the same two throws. One camshaft sits in the valley between
# them, against both banks' cylinder blocks, so the heads keep their faces for the intake and exhaust
compact_v = [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (4, 2, 3, ce("crankshaft"), axis("x")),
    (1, 3, 2, ce("camshaft"), axis("x")),
    (4, 3, 2, ce("camshaft"), axis("x")),
]
for x in range(2, 4):
    compact_v += [
        (x, 2, 3, ce("crank_throw"), axis("x")),
        # Upright bank
        (x, 3, 3, ce("cylinder"), cylinder("up")),
        (x, 4, 3, ce("cylinder_head"), head("up")),
        (x, 4, 2, ce("air_intake"), facing("north")),
        (x, 4, 4, ce("exhaust_outlet"), facing("south")),
        # The valley lobe, against the cylinder block of each bank
        (x, 3, 2, ce("cam_lobe"), axis("x")),
        # Bank bored north
        (x, 2, 2, ce("cylinder"), cylinder("north")),
        (x, 2, 1, ce("cylinder_head"), head("north")),
        (x, 3, 1, ce("air_intake"), facing("up")),
        (x, 1, 1, ce("exhaust_outlet"), facing("down")),
    ]
write_schematic("compact_v", (6, 6, 6), compact_v)

# The Split Pin page: a 90 degree V-twin on one Crank Throw, laid out as the compact V's first throw. The scene fits the pin
split_pin = [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("crank_throw"), axis("x")),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (1, 3, 2, ce("camshaft"), axis("x")),
    (2, 3, 2, ce("cam_lobe"), axis("x")),
    (3, 3, 2, ce("camshaft"), axis("x")),
    (2, 3, 3, ce("cylinder"), cylinder("up")),
    (2, 4, 3, ce("cylinder_head"), head("up")),
    (2, 4, 2, ce("air_intake"), facing("north")),
    (2, 4, 4, ce("exhaust_outlet"), facing("south")),
    (2, 2, 2, ce("cylinder"), cylinder("north")),
    (2, 2, 1, ce("cylinder_head"), head("north")),
    (2, 3, 1, ce("air_intake"), facing("up")),
    (2, 1, 1, ce("exhaust_outlet"), facing("down")),
]
write_schematic("split_pin", (5, 6, 5), split_pin)


# A MAF sensor in the intake run
write_schematic("maf_sensor", (6, 6, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("maf_sensor"), pipe("north", "south")),
    (2, 3, 1, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
])

# A carburetor in the intake run, over a head with no injector
write_schematic("carburetor", (6, 6, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), {"facing": "up", "injector": "false"}),
    (2, 3, 2, ce("carburetor"), pipe("north", "south")),
    (2, 3, 1, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
])

# A governor against the crankshaft, with a comparator reading it and a lamp beyond
write_schematic("governor", (6, 6, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
    (3, 2, 3, ce("governor"), {}),
    (4, 2, 3, "minecraft:comparator", {"facing": "east", "mode": "compare", "powered": "false"}),
    (5, 2, 3, "minecraft:redstone_lamp", {"lit": "false"}),
])

# The same four cylinders as the firing order page, for setting them with the timing tool
write_schematic("timing_tool", (8, 5, 8), firing_order)

# Two crank lines side by side, each with a cylinder under its own overhead cam, geared together by two cogwheels
write_schematic("coupled_cranks", (6, 6, 6), [
    (1, 1, 2, ce("crankshaft"), axis("x")),
    (2, 1, 2, ce("crank_throw"), axis("x")),
    (3, 1, 2, ce("crankshaft"), axis("x")),
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crankshaft"), axis("x")),
    (3, 1, 3, ce("crank_throw"), axis("x")),
    (4, 1, 3, ce("crankshaft"), axis("x")),
    (0, 1, 2, "create:cogwheel", {"axis": "x", "waterlogged": "false"}),
    (0, 1, 3, "create:cogwheel", {"axis": "x", "waterlogged": "false"}),
    (2, 2, 2, ce("cylinder"), cylinder("up")),
    (2, 3, 2, ce("cylinder_head"), head("up")),
    (2, 3, 1, ce("air_intake"), facing("north")),
    (1, 3, 2, ce("exhaust_outlet"), facing("west")),
    (2, 4, 2, ce("cam_lobe"), axis("x")),
    (1, 4, 2, ce("camshaft"), axis("x")),
    (3, 4, 2, ce("camshaft"), axis("x")),
    (3, 2, 3, ce("cylinder"), cylinder("up")),
    (3, 3, 3, ce("cylinder_head"), head("up")),
    (3, 3, 4, ce("air_intake"), facing("south")),
    (4, 3, 3, ce("exhaust_outlet"), facing("east")),
    (3, 4, 3, ce("cam_lobe"), axis("x")),
    (2, 4, 3, ce("camshaft"), axis("x")),
    (4, 4, 3, ce("camshaft"), axis("x")),
])

# One cylinder built entirely from precision parts
write_schematic("precision_parts", (5, 6, 5), [
    (1, 1, 2, ce("crankshaft"), axis("x")),
    (2, 1, 2, ce("crank_throw"), axis("x")),
    (3, 1, 2, ce("crankshaft"), axis("x")),
    (2, 2, 2, ce("precision_cylinder"),
     {"facing": "up", "piston": "true", "forged_piston": "true", "connecting_rod": "true"}),
    (2, 3, 2, ce("precision_cylinder_head"), {"facing": "up", "injector": "true", "fine_injector": "true"}),
    (2, 3, 1, ce("air_intake"), facing("north")),
    (2, 3, 3, ce("exhaust_outlet"), facing("south")),
    (2, 4, 2, ce("cam_lobe"), axis("x")),
    (1, 4, 2, ce("camshaft"), axis("x")),
    (3, 4, 2, ce("camshaft"), axis("x")),
])

write_schematic("flywheel", (6, 5, 5), [
    (1, 1, 2, ce("crankshaft"), axis("x")),
    (2, 1, 2, ce("crank_throw"), axis("x")),
    (3, 1, 2, ce("crankshaft"), axis("x")),
    (0, 1, 2, ce("cast_flywheel"), axis("x")),
    (2, 2, 2, ce("cylinder"), cylinder("up")),
    (2, 3, 2, ce("cylinder_head"), head("up")),
    (2, 4, 2, ce("cam_lobe"), axis("x")),
    (1, 4, 2, ce("camshaft"), axis("x")),
    (3, 4, 2, ce("camshaft"), axis("x")),
])

# A crank with two throws and every layout's cylinders on it, shown a stage at a time
write_schematic("bank_builder", (7, 7, 7), [
    (1, 3, 3, ce("crankshaft"), axis("x")),
    (2, 3, 3, ce("crank_throw"), axis("x")),
    (3, 3, 3, ce("crankshaft"), axis("x")),
    (4, 3, 3, ce("crank_throw"), axis("x")),
    (5, 3, 3, ce("crankshaft"), axis("x")),
    (2, 4, 3, ce("cylinder"), cylinder("up")),
    (2, 5, 3, ce("cylinder_head"), head("up")),
    (4, 4, 3, ce("cylinder"), cylinder("up")),
    (4, 5, 3, ce("cylinder_head"), head("up")),
    (2, 2, 3, ce("cylinder"), cylinder("down")),
    (2, 1, 3, ce("cylinder_head"), head("down")),
    (4, 2, 3, ce("cylinder"), cylinder("down")),
    (4, 1, 3, ce("cylinder_head"), head("down")),
    (2, 3, 2, ce("cylinder"), cylinder("north")),
    (2, 3, 1, ce("cylinder_head"), head("north")),
    (4, 3, 2, ce("cylinder"), cylinder("north")),
    (4, 3, 1, ce("cylinder_head"), head("north")),
    (2, 4, 2, ce("cylinder"), cylinder("up")),
    (2, 5, 2, ce("cylinder_head"), head("up")),
    (4, 4, 2, ce("cylinder"), cylinder("up")),
    (4, 5, 2, ce("cylinder_head"), head("up")),
    (2, 4, 4, ce("cylinder"), cylinder("up")),
    (2, 5, 4, ce("cylinder_head"), head("up")),
    (4, 4, 4, ce("cylinder"), cylinder("up")),
    (4, 5, 4, ce("cylinder_head"), head("up")),
])

write_schematic("dyno", (6, 6, 6), [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("crank_throw"), axis("x")),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (2, 3, 3, ce("cylinder"), cylinder("up")),
    (2, 4, 3, ce("cylinder_head"), head("up")),
    (3, 1, 3, ce("dyno"), {}),
])

write_schematic("black_box", (6, 6, 6), [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("crank_throw"), axis("x")),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (2, 3, 3, ce("cylinder"), cylinder("up")),
    (2, 4, 3, ce("cylinder_head"), head("up")),
    (3, 1, 3, ce("black_box"), {}),
])

write_schematic("turbo_tuning", (7, 6, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (1, 3, 3, ce("variable_turbocharger"), facing("west")),
    (0, 3, 3, ce("air_intake"), facing("west")),
    (1, 3, 4, ce("exhaust_outlet"), facing("south")),
    (1, 3, 2, ce("intake_manifold"), pipe("south", "east")),
    (2, 3, 2, ce("intake_manifold"), pipe("west", "south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
])

write_schematic("rotor", (7, 6, 6), [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("rotor_housing"), {"axis": "x", "rotor": "true", "injector": "true", "spark_plug": "true"}),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (4, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 2, ce("air_intake"), facing("north")),
    (2, 3, 3, ce("exhaust_outlet"), facing("up")),
    (3, 2, 2, ce("air_intake"), facing("north")),
    (3, 3, 3, ce("exhaust_outlet"), facing("up")),
])


# One cylinder with an exhaust heat exchanger in its exhaust run, a basin on top of the exchanger and a mixer over the basin
write_schematic("heat_exchanger", (6, 7, 6), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("heat_exchanger"), {"north": "true", "south": "true", "blaze": "none"}),
    (2, 3, 5, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
    (2, 4, 4, "create:basin", {}),
    (2, 6, 4, "create:mechanical_mixer", {"axis": "x"}),
    (3, 6, 4, "create:shaft", {"axis": "x", "waterlogged": "false"}),
])

# The refining chain: a pressed basin, a heated mixing basin and a superheated one on one shaft
write_schematic("fuels", (7, 6, 7), [
    (1, 1, 3, "create:andesite_casing", {}),
    (1, 2, 3, "create:basin", {}),
    (1, 4, 3, "create:mechanical_press", {"horizontal_facing": "north"}),
    (2, 4, 3, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (3, 1, 3, "create:blaze_burner", {"blaze": "kindled"}),
    (3, 2, 3, "create:basin", {}),
    (3, 4, 3, "create:mechanical_mixer", {"axis": "x"}),
    (4, 4, 3, "create:shaft", {"axis": "x", "waterlogged": "false"}),
    (5, 1, 3, "create:blaze_burner", {"blaze": "seething"}),
    (5, 2, 3, "create:basin", {}),
    (5, 4, 3, "create:mechanical_mixer", {"axis": "x"}),
])

# --- Muffler, engine casing and engine readouts ---------------------------------------------------------------------
write_schematic("muffler", (7, 6, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_manifold"), pipe("north", "south")),
    # The muffler sits in the exhaust run, between the head's pipe and the outlet
    (2, 3, 5, ce("muffler"), axis("z")),
    (2, 3, 6, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
])

write_schematic("engine_casing", (7, 6, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_manifold"), pipe("north", "south")),
    (2, 3, 5, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
    # The cowl: casing round the cylinder and the head, leaving the pipes' faces clear
    (1, 2, 3, ce("engine_casing"), {}),
    (3, 2, 3, ce("engine_casing"), {}),
    (2, 2, 2, ce("engine_casing"), {}),
    (2, 2, 4, ce("engine_casing"), {}),
    (1, 3, 3, ce("engine_casing"), {}),
    (3, 3, 3, ce("engine_casing"), {}),
])

write_schematic("engine_readouts", (6, 6, 6), [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("crank_throw"), axis("x")),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (2, 3, 3, ce("cylinder"), cylinder("up")),
    (2, 4, 3, ce("cylinder_head"), head("up")),
    (3, 1, 3, ce("sump"), {}),
])

# A rain cap on the mouth of the exhaust outlet of a single
RAIN_CAP_BLOCKS = [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_manifold"), pipe("north", "south")),
    (2, 3, 5, ce("exhaust_outlet"), facing("south")),
    (2, 3, 6, ce("rain_cap"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
]
write_schematic("rain_cap", (7, 6, 7), RAIN_CAP_BLOCKS)

# --- Refinery (1.3) ---------------------------------------------------------------------------------------------------
# A 2x2 refining column: a blaze burner under the Reboilers, two layers of sections, a Condenser layer and a flare stack
def _column_base(x0, z0):
    return [(x0, 1, z0, "create:blaze_burner", {"blaze": "kindled"})] + [
        (x0 + dx, 1, z0 + dz, "create:andesite_casing", {})
        for dx in (0, 1) for dz in (0, 1) if (dx, dz) != (0, 0)]


REFINERY_BLOCKS = _column_base(2, 2)
for _dx in (0, 1):
    for _dz in (0, 1):
        REFINERY_BLOCKS += [
            (2 + _dx, 2, 2 + _dz, ce("reboiler"), {}),
            (2 + _dx, 3, 2 + _dz, ce("column_section"), {}),
            (2 + _dx, 4, 2 + _dz, ce("column_section"), {}),
            (2 + _dx, 5, 2 + _dz, ce("condenser"), {}),
        ]
REFINERY_BLOCKS.append((2, 6, 2, ce("flare_stack"), {}))
# Pumped feed in at the Reboilers and product out of the Condensers, each with a tank and a pump
REFINERY_BLOCKS += [
    (1, 1, 3, "create:andesite_casing", {}),
    (0, 1, 3, "create:andesite_casing", {}),
    (0, 2, 3, "create:fluid_tank", {}),
    (1, 2, 3, "create:mechanical_pump", {"facing": "east", "waterlogged": "false"}),
    (0, 5, 2, "create:fluid_tank", {}),
    (1, 5, 2, "create:mechanical_pump", {"facing": "west", "waterlogged": "false"}),
]
write_schematic("refinery", (7, 8, 7), REFINERY_BLOCKS)

# A one-wide column that leans east twice
write_schematic("refinery_lean", (8, 8, 7), [
    (2, 1, 3, "create:blaze_burner", {"blaze": "kindled"}),
    (2, 2, 3, ce("reboiler"), {}),
    (2, 3, 3, ce("column_section"), {"lean_up": "east"}),
    (3, 4, 3, ce("column_section"), {"lean_down": "west", "lean_up": "east"}),
    (4, 5, 3, ce("column_section"), {"lean_down": "west"}),
    (4, 6, 3, ce("condenser"), {}),
])

# The muffler page's engine with a soot trap in the exhaust run and a hopper under it
write_schematic("soot_trap", (7, 6, 7), [
    (1, 1, 3, ce("crankshaft"), axis("x")),
    (2, 1, 3, ce("crank_throw"), axis("x")),
    (3, 1, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("cylinder"), cylinder("up")),
    (2, 3, 3, ce("cylinder_head"), head("up")),
    (2, 3, 2, ce("air_intake"), facing("north")),
    (2, 3, 4, ce("exhaust_manifold"), pipe("north", "south")),
    (2, 3, 5, ce("soot_trap"), axis("z")),
    (2, 2, 5, "minecraft:hopper", {"facing": "down"}),
    (2, 3, 6, ce("exhaust_outlet"), facing("south")),
    (2, 4, 3, ce("cam_lobe"), axis("x")),
    (1, 4, 3, ce("camshaft"), axis("x")),
    (3, 4, 3, ce("camshaft"), axis("x")),
])

# Two tanks, for filling a jerry can from one and emptying it into the other
write_schematic("jerry_can", (6, 5, 5), [
    (1, 1, 2, "create:fluid_tank", {}),
    (4, 1, 2, "create:fluid_tank", {}),
])

# The dyno page's engine with a maker's plate screwed to the side of the crankshaft
write_schematic("maker_plate", (6, 6, 6), [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("crank_throw"), axis("x")),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (2, 3, 3, ce("cylinder"), cylinder("up")),
    (2, 4, 3, ce("cylinder_head"), head("up")),
    (3, 2, 4, ce("maker_plate"), facing("south")),
])

# The blueprint page: a small engine to record and to apply a blueprint to
write_schematic("blueprint", (6, 6, 6), [
    (1, 2, 3, ce("crankshaft"), axis("x")),
    (2, 2, 3, ce("crank_throw"), axis("x")),
    (3, 2, 3, ce("crankshaft"), axis("x")),
    (2, 3, 3, ce("cylinder"), cylinder("up")),
    (2, 4, 3, ce("cylinder_head"), head("up")),
])
