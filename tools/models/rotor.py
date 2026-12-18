"""Rotor and rotor housing."""

import math

from models.core import (
    AXIS, AXIS_TOP, BLUE, BRASS, COIL_CAN, COPPER_CASING, DARK, IRON, IRON_BLOCK, QUARTZ, RED, box,
    shaft, write, write_item)
from models.head import PLASMA_TEXTURES, PLASMA_UV, can


# --- rotor housing -------------------------------------------------------------------------------------------------

ROTOR_RADIUS = 4.6
ROTOR_ECCENTRICITY = 1.5


def rotor_rows(radius=ROTOR_RADIUS, step=1.5):
    """An equilateral triangle with its apex towards -Z, centred on (8, 8), as non-overlapping rows (z0, z1, half
    width) a few broad steps. Its flanks bulge a little, as a Wankel rotor's do."""
    top = 8 - radius
    rows = []
    z = top
    while z < 8 + radius / 2 - 1e-6:
        depth = z + step / 2 - top
        half = depth * math.tan(math.radians(30)) + min(depth, 3.0) * 0.12 + 0.3
        half = min(half, radius * math.sin(math.radians(60)) + 0.3)
        half = round(half / 0.25) * 0.25
        rows.append((z, min(z + step, 8 + radius / 2), half))
        z += step
    return rows


def rotor_elements(y0=5.0, y1=11.0):
    """The rotor: a slab with its end faces painted by position, and a dark apex seal at each corner. The seals stand a
    little proud of the slab on both faces, and nothing else shares a plane with it, so nothing flickers as it turns."""
    elements = []
    for z0, z1, half in rotor_rows():
        elements.append(box((8 - half, y0, z0), (8 + half, y1, z1), "rotor", up="face", down="face"))
    for angle in (0, 120, 240):
        a = math.radians(angle)
        x = 8 + (ROTOR_RADIUS - 0.2) * math.sin(a)
        z = 8 - (ROTOR_RADIUS - 0.2) * math.cos(a)
        elements.append(box((x - 0.45, y0 - 0.15, z - 0.45), (x + 0.45, y1 + 0.15, z + 0.45), "seal"))
    return elements


ROTOR_TEXTURES = {"rotor": "create_engines:block/rotor_flank", "face": "create_engines:block/rotor_face", "seal": DARK,
                  "particle": "create_engines:block/rotor_flank"}


def rotor_band(y0, y1, proud, tex):
    """A band round the rotor's flanks, standing proud of them, one box to a row. Each box also stands proud of the step
    it faces, so no face lies in the plane of the slab's."""
    rows = rotor_rows()
    starts = [z0 - proud for z0, _, _ in rows] + [rows[-1][1] + proud]
    return [box((8 - half - proud, y0, starts[i]), (8 + half + proud, y1, starts[i + 1]), tex)
            for i, (_, _, half) in enumerate(rows)]


def rotor_domes(thickness):
    """The high compression rotor's mark: its flanks built out by one broad red band."""
    return rotor_band(8 - thickness * 0.22, 8 + thickness * 0.22, 0.45, "high")


def rotor_dishes(thickness):
    """The low compression rotor's mark: a narrow blue band lying almost flush in its flanks."""
    return rotor_band(8 - thickness * 0.12, 8 + thickness * 0.12, 0.1, "low")


def rotor_housing():
    textures = {"casing": COPPER_CASING, "injector": BRASS, "ceramic": QUARTZ, "terminal": IRON_BLOCK,
                "particle": COPPER_CASING}
    base = []
    # A thick casing plate at each end of the shaft with a square window round it, and a post at each corner holding them
    # apart: the rotor shows through every side and down the shaft. The rotor's tips never reach the posts.
    for y0, y1 in ((0, 3), (13, 16)):
        base += [box((0, y0, 0), (16, y1, 5), "casing"), box((0, y0, 11), (16, y1, 16), "casing"),
                 box((0, y0, 5), (5, y1, 11), "casing"), box((11, y0, 5), (16, y1, 11), "casing")]
    for x in (0, 13):
        for z in (0, 13):
            base.append(box((x, 3, z), (x + 3, 13, z + 3), "casing"))
    # The injector and plug are screwed into the edge of the lower plate
    injector = [box((11, 0, 16), (14, 3, 17.5), "injector")]
    plug = [box((2.5, 0.25, 16), (5.5, 2.75, 19), "ceramic"), box((3.25, 0.75, 19), (4.75, 2.25, 20.5), "terminal"),
            box((2, 0, 16), (6, 3, 17), "terminal")]
    # The coil of a head's plug, laid along the plug (+Z): it swallows the terminal, so that box is left out under it
    coil = [can((2.3, 0.05, 18.9), (5.7, 2.95, 21.9)), box((3.25, 0.75, 21.8), (4.75, 2.25, 22.9), "terminal")]
    coiled = dict(textures, assist=COIL_CAN)
    # A plasma system, drawn over the plug by the renderer: every box encloses the plug's under it, so none of it shows through
    # The coil body lies along the plug, so its winding runs round it: across Z on the top and bottom, turned on the sides
    body = box((2.25, 0, 17.25), (5.75, 3, 19.25), "body", uv=PLASMA_UV)
    for face in ("east", "west"):
        body["faces"][face]["rotation"] = 90
    write("rotor_housing/plasma", dict(PLASMA_TEXTURES, ceramic=QUARTZ, terminal=IRON_BLOCK, particle=BRASS),
          [box((1.9, -0.1, 16), (6.1, 3.1, 17.25), "terminal"), body,
           box((3, 0.5, 19.25), (5, 2.5, 20.75), "ceramic"),
           box((2.75, 1.25, 20.75), (3.5, 1.75, 22.25), "terminal"), box((4.5, 1.25, 20.75), (5.25, 1.75, 22.25), "terminal")])
    write("rotor_housing/block", textures, base)
    write("rotor_housing/block_injector", textures, base + injector)
    write("rotor_housing/block_plug", textures, base + plug)
    write("rotor_housing/block_injector_plug", textures, base + injector + plug)
    coiled_plug = [plug[0], plug[2]] + coil
    write("rotor_housing/block_plug_coil", coiled, base + coiled_plug)
    write("rotor_housing/block_injector_plug_coil", coiled, base + injector + coiled_plug)
    write_item("rotor_housing/item", "rotor_housing/block")

    # What turns inside: the shaft, a web at each end of the rotor, and the eccentric journal between them (offset
    # towards +Z). The shaft stops at the webs rather than passing through the rotor, and the journal is inside the
    # rotor's own thickness, so the rotor can orbit round it with nothing poking out of its faces.
    e = ROTOR_ECCENTRICITY
    write("rotor_housing/eccentric",
          {"axis": AXIS, "end": AXIS_TOP, "journal": IRON, "web": DARK, "particle": IRON},
          [shaft((6.5, 0, 6.5), (9.5, 4, 9.5)), shaft((6.5, 12, 6.5), (9.5, 16, 9.5)),
           box((5.5, 4, 5.5), (10.5, 4.9, 10.5), "web"), box((5.5, 11.1, 5.5), (10.5, 12, 10.5), "web"),
           box((6, 5.05, 8 + e - 2), (10, 10.95, 8 + e + 2), "journal")])
    write("rotor_housing/rotor", ROTOR_TEXTURES, rotor_elements())
    write("rotor_housing/rotor_item", ROTOR_TEXTURES, rotor_elements(6.0, 10.0))
    for suffix, y0, y1 in (("", 5.0, 11.0), ("_item", 6.0, 10.0)):
        stock = rotor_elements(y0, y1)
        write("rotor_housing/high_compression_rotor" + suffix, dict(ROTOR_TEXTURES, high=RED), stock + rotor_domes(y1 - y0))
        write("rotor_housing/low_compression_rotor" + suffix, dict(ROTOR_TEXTURES, low=BLUE), stock + rotor_dishes(y1 - y0))
        # The two lighter rotors are marked by their apex seals: pale on the lightweight rotor, brass on the precision one
        write("rotor_housing/lightweight_rotor" + suffix, dict(ROTOR_TEXTURES, seal=IRON_BLOCK), stock)
        write("rotor_housing/precision_rotor" + suffix, dict(ROTOR_TEXTURES, seal=BRASS), stock)
