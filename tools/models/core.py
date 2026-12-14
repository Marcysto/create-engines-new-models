"""Boxes, files and the texture names every model module uses."""

import json
import os

from handmade import may_write


OUT = "src/main/resources/assets/create_engines/models/block"
FACES = ("north", "south", "east", "west", "up", "down")


# Only the refinery models use this: older models were made and approved with the default patches, so they stay as
# they are. Set by the functions that want it.
WRAP_UV = False
# With WRAP_UV off, a face is still moved back inside its texture when it runs this many pixels outside it or more
WRAP_MIN_OVERRUN = 0.5


def _face_patch(a, b, face):
    """The [u0, v0, u1, v1] patch of its texture that a face of the box from a to b shows by default."""
    x1, y1, z1 = a
    x2, y2, z2 = b
    return {
        "down": (x1, 16 - z2, x2, 16 - z1),
        "up": (x1, z1, x2, z2),
        "north": (16 - x2, 16 - y2, 16 - x1, 16 - y1),
        "south": (x1, 16 - y2, x2, 16 - y1),
        "west": (z1, 16 - y2, z2, 16 - y1),
        "east": (16 - z2, 16 - y2, 16 - z1, 16 - y1),
    }[face]


def _wrapped_default_uv(a, b, face):
    """The patch a face would show by default, moved back inside the texture when the element pokes out of the block
    (a boss or port outside 0..16): outside the sprite the default patch samples the neighbouring sprites in the atlas
    and shows as stray colours. Returns None when the default is already inside and needs no uv."""
    u0, v0, u1, v1 = _face_patch(a, b, face)
    if min(u0, v0) >= 0 and max(u1, v1) <= 16:
        return None
    # Models made before WRAP_UV (the pipe arms and the like) keep their approved default patches where the overrun is a
    # fraction of a pixel; a pixel or more (the head plugs and injectors, rockers, pushrods, valves, pistons, rods) shows as
    # stray colour from the neighbouring sprite, which one atlas layout hides and another (a bigger modpack) does not
    overrun = max(-min(u0, v0, 0), max(u1, v1, 16) - 16)
    if not WRAP_UV and overrun < WRAP_MIN_OVERRUN:
        return None
    du = -(u0 // 16) * 16
    dv = -(v0 // 16) * 16
    patch = [u0 + du, v0 + dv, u1 + du, v1 + dv]
    # A piece wider than the texture would still overrun: show the whole texture instead
    if max(patch) > 16 or min(patch) < 0:
        return [0, 0, 16, 16]
    return [round(v, 4) for v in patch]


def box(a, b, tex, uv=None, **overrides):
    """One element from corner a to corner b. tex is the texture for every face; overrides retexture single faces; uv
    maps a face name to the [u0, v0, u1, v1] patch of its texture to show, instead of the one under it."""
    faces = {}
    for face in FACES:
        faces[face] = {"texture": "#" + overrides.get(face, tex)}
        if uv and face in uv:
            faces[face]["uv"] = uv[face]
        else:
            patch = _wrapped_default_uv(a, b, face)
            if patch:
                faces[face]["uv"] = patch
    return {"from": [round(v, 4) for v in a], "to": [round(v, 4) for v in b], "faces": faces}


# Create's industrial iron, the exhaust's metal. Both are a riveted plate with its frame at the sprite's edge, so faces
# smaller than a block take them through plated(), never by their default patch
INDUSTRIAL = "create:block/industrial_iron_block"
INDUSTRIAL_RIBBED = "create:block/industrial_iron_block_top"
DARK_METAL = "create:block/dark_metal_block"

# Each face's (axis across its texture, that runs backwards, axis down it, that runs backwards)
_FACE_UV = {"north": (0, True, 1, True), "south": (0, False, 1, True), "west": (2, False, 1, True),
            "east": (2, True, 1, True), "up": (0, False, 2, False), "down": (0, False, 2, True)}
_OUTER = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}


def plated(element, along=None):
    """An element cut so that each of its faces shows its texture's frame and rivets round its own edge, one texel to a
    pixel: each half of a face takes the near edge of the sprite. Along the axis named (a pipe's run) a face takes the
    sprite's plain middle instead, so that a run shows no seam at every block; a face 3 pixels or less across takes the
    lit row just inside the frame. Returns the pieces, which fill the same box."""
    a, b = element["from"], element["to"]
    size = [b[i] - a[i] for i in range(3)]

    def cuts(axis):
        if axis == along or size[axis] <= 3:
            return [(a[axis], b[axis])]
        middle = a[axis] + size[axis] / 2
        return [(a[axis], middle), (middle, b[axis])]

    def span(axis, lo, hi, backwards):
        length = size[axis]
        start, end = (b[axis] - hi, b[axis] - lo) if backwards else (lo - a[axis], hi - a[axis])
        if axis == along:
            shift = 8 - length / 2
        elif length <= 3:
            shift = 1
        else:
            shift = 0 if start + end < length else 16 - length
        return start + shift, end + shift

    pieces = []
    for x in cuts(0):
        for y in cuts(1):
            for z in cuts(2):
                part = (x, y, z)
                faces = {}
                for name, face in element["faces"].items():
                    axis, high = _OUTER[name]
                    if part[axis][high] != (b if high else a)[axis]:
                        continue
                    across, flip_u, down, flip_v = _FACE_UV[name]
                    u0, u1 = span(across, *part[across], flip_u)
                    v0, v1 = span(down, *part[down], flip_v)
                    faces[name] = {"texture": face["texture"], "uv": [round(v, 4) for v in (u0, v0, u1, v1)]}
                if faces:
                    piece = dict(element, faces=faces)
                    piece["from"] = [round(p[0], 4) for p in part]
                    piece["to"] = [round(p[1], 4) for p in part]
                    pieces.append(piece)
    return pieces


def shaft(a, b):
    """A Create-style shaft: axle texture along its length, end texture on the caps."""
    return box(a, b, "axis", up="end", down="end")


def write(path, textures, elements, **extra):
    data = {"parent": "block/block"}
    data.update(extra)
    data["textures"] = textures
    data["elements"] = elements
    _save(path, data)


def write_composite(path, textures, children, **extra):
    """A model of named child models drawn together (NeoForge's composite loader), each with its own elements."""
    data = {"parent": "block/block", "loader": "neoforge:composite"}
    data.update(extra)
    data["textures"] = textures
    data["children"] = children
    _save(path, data)


def _save(path, data):
    full = os.path.join(OUT, path + ".json")
    if not may_write(full):
        return
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w", newline="\n") as fh:
        json.dump(data, fh, indent=2)
        fh.write("\n")
    print("wrote", full)


def write_item(path, parent):
    full = os.path.join(OUT, path + ".json")
    if not may_write(full):
        return
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w", newline="\n") as fh:
        json.dump({"parent": "create_engines:block/" + parent}, fh, indent=2)
        fh.write("\n")


CASING = "create:block/andesite_casing"
COPPER_CASING = "create:block/copper_casing"
IRON = "create_engines:block/cast_iron"
DARK = "create_engines:block/black_oxide"
BRASS = "create_engines:block/brass"
ZINC = "create:block/zinc_block"
COPPER = "create_engines:block/copper"
CUT_COPPER = "create_engines:block/copper_panel"
INTAKE_FLANGE = "create_engines:block/intake_flange"
INTAKE_PIPE = "create_engines:block/intake_pipe"
INTAKE_BELL = "create_engines:block/intake_bell"
IRON_BLOCK = "create_engines:block/steel"
AXIS = "create:block/axis"
AXIS_TOP = "create:block/axis_top"
BLACK = "create_engines:block/screen"
QUARTZ = "create_engines:block/ceramic"
SMOOTH = "create_engines:block/heat_wrap"
BRASS_CASING = "create:block/brass_casing"
RED = "create_engines:block/enamel_red"
BLUE = "create_engines:block/enamel_blue"
RIVETED = "create_engines:block/rivet_plate"
MAGMA = "create_engines:block/heat_kindled"
LAVA = "create_engines:block/heat_seething"
GLASS = "minecraft:block/glass"
COIL_CAN = "create_engines:block/coil_can"


def write_child(path, parent, textures):
    """A model that is Create's, with its textures swapped."""
    full = os.path.join(OUT, path + ".json")
    if not may_write(full):
        return
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w", newline="\n") as fh:
        json.dump({"parent": parent, "textures": textures}, fh, indent=2)
        fh.write("\n")
    print("wrote", full)
