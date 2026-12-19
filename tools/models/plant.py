"""Transmission, refining column, flare stack, radiator and sump."""

from models import core
from models.core import (
    BLACK, BRASS, CASING, COPPER, COPPER_CASING, DARK, IRON, IRON_BLOCK, MAGMA, RIVETED, box, write, write_item)


def transmission():
    """A split-shaft gearbox: a casing round the axis, with the shaft halves drawn by the renderer in the openings.
    Stepped bands on the faces show the gear train and a small selector plate shows it is a gearbox."""
    textures = {"casing": CASING, "band": BRASS, "cover": IRON, "dial": DARK, "bolt": BRASS, "particle": CASING}
    elements = [
        box((2, 2, 2), (14, 14, 14), "casing"),
        box((1, 3, 1), (15, 5, 15), "cover"),
        box((1, 11, 1), (15, 13, 15), "cover"),
        box((4, 5, 1.6), (12, 11, 2), "dial"),
        box((4, 5, 14), (12, 11, 14.4), "dial"),
        box((1.6, 5, 4), (2, 11, 12), "dial"),
        box((14, 5, 4), (14.4, 11, 12), "dial"),
        box((6, 6.5, 14.4), (10, 9.5, 15), "band"),
    ]
    for x in (2, 13):
        for z in (2, 13):
            elements.append(box((x, 14, z), (x + 1, 14.6, z + 1), "bolt"))
    write("transmission/block", textures, elements)


def _ports(y0, y1, texture):
    """A square port plate, 6 pixels across, standing a pixel proud of each side of a column part. Low, so that where parts
    sit side by side in a wide column the ports do not read as studs."""
    return [box((5, y0, 16), (11, y1, 17), texture), box((5, y0, -1), (11, y1, 0), texture),
            box((16, y0, 5), (17, y1, 11), texture), box((-1, y0, 5), (0, y1, 11), texture)]


def refinery():
    """The parts of a refining column, as riveted industrial plant. A column is a square tower of these blocks, so each
    part fills its block to the edge and has no frame, post or step of its own at the sides: plate runs unbroken across
    a layer, and only the bands run round the whole tower, so a wide column reads as one vessel. What says which part it
    is sits in the middle of each face (the port plates, the sight windows) or in a band that runs the whole layer (the
    dark firebox foot, the copper jacket)."""
    core.WRAP_UV = True
    textures = {"plate": RIVETED, "band": IRON_BLOCK, "foot": DARK, "port": BRASS, "particle": RIVETED}
    # Reboiler: a dark firebox foot under riveted plate with a steel cap, and a brass feed plate on each side
    write("reboiler/block", textures,
          [box((0, 0, 0), (16, 4, 16), "foot"), box((0, 4, 0), (16, 13, 16), "plate"),
           box((0, 13, 0), (16, 16, 16), "band")] + _ports(6, 12, "port"))
    write_item("reboiler/item", "reboiler/block")
    # Column section: riveted plate between steel bands, with a sight window in a steel frame in the middle of every
    # side, dark while idle and glowing while it works
    for name, glass in (("block", BLACK), ("active", "create_engines:block/column_glow")):
        elements = [box((0, 2, 0), (16, 14, 16), "plate"), box((0, 0, 0), (16, 2, 16), "band"),
                    box((0, 14, 0), (16, 16, 16), "band")]
        for lo, hi, frame_lo, frame_hi in (
                ((4, 4, -0.6), (12, 12, 0), (3, 3, -0.3), (13, 13, 0)),
                ((4, 4, 16), (12, 12, 16.6), (3, 3, 16), (13, 13, 16.3)),
                ((-0.6, 4, 4), (0, 12, 12), (-0.3, 3, 3), (0, 13, 13)),
                ((16, 4, 4), (16.6, 12, 12), (16, 3, 3), (16.3, 13, 13))):
            elements.append(box(frame_lo, frame_hi, "band"))
            elements.append(box(lo, hi, "glass"))
        if name == "active":
            # The lit glass is pale and takes the colour of the fluid in it (tint index 1, so break particles, which use index 0, stay plain)
            for element in elements:
                for face in element["faces"].values():
                    if face["texture"] == "#glass":
                        face["tintindex"] = 1
        write("column_section/" + name, {"plate": RIVETED, "band": IRON_BLOCK, "glass": glass, "particle": RIVETED},
              elements)
    write_item("column_section/item", "column_section/block")
    # Condenser: a steel foot under riveted plate, and above it a finned copper jacket: three cooling fins that run right
    # across the block, round a narrower core, so the grooves between them line up all the way along a wide condenser and
    # its top is one flat lid. A copper port plate on each side.
    write("condenser/block", {"plate": RIVETED, "band": IRON_BLOCK, "fin": COPPER, "core": DARK, "port": COPPER,
                              "particle": RIVETED},
          [box((0, 0, 0), (16, 3, 16), "band"), box((0, 3, 0), (16, 10, 16), "plate"),
           box((1, 10, 1), (15, 14.4, 15), "core"), box((0, 10, 0), (16, 11.6, 16), "fin"),
           box((0, 12.2, 0), (16, 13.8, 16), "fin"), box((0, 14.4, 0), (16, 16, 16), "fin")] + _ports(4, 9, "port"))
    write_item("condenser/item", "condenser/block")
    column_arms()
    core.WRAP_UV = False


def column_arms():
    """The arms a column section grows where a layer leans, built for a lean to the south (the block state turns them).
    They are drawn into the empty block above (the wedge) or below (the brace) the section, so the model reaches outside
    its own block. Both are a triangle in the z-y plane under the line y = z: the brace, which hangs under a leaning
    section and meets the wall of the section below it, is above that line; the wedge, which stands on a section and meets
    the wall of the leaning one, below it. A stepped fill of 2-pixel slices sits just inside the slope and a 45-degree
    plate lies along it, so the slope reads as one slab."""
    textures = {"fill": RIVETED, "slab": IRON_BLOCK, "particle": RIVETED}

    def slab(y0):
        # Built lying along z and tipped up by 45 degrees, so that the box stays inside the range models may use
        piece = box((0, y0 + 8 - 1.5, 8 - 9.5), (16, y0 + 8 + 1.5, 8 + 9.5), "slab")
        piece["rotation"] = {"angle": -45, "axis": "x", "origin": [8, y0 + 8, 8]}
        return piece

    brace = [box((0, -16 + 2 * k + 2, 2 * k), (16, 0, 2 * k + 2), "fill") for k in range(8)] + [slab(-16)]
    wedge = [box((0, 16, 2 * k), (16, 16 + 2 * k, 2 * k + 2), "fill") for k in range(1, 8)] + [slab(16)]
    write("column_section/brace", textures, brace)
    write("column_section/wedge", textures, wedge)


def flare_stack():
    """A chimney: a dark footing, a thick steel stack with one collar, and a wider burner cup on top. The flame is the
    block's own particles, not a model, so the lit model is the same as the dark one (the blockstate still tells them
    apart, for the light)."""
    core.WRAP_UV = True
    textures = {"pipe": IRON_BLOCK, "foot": DARK, "cup": IRON, "particle": IRON_BLOCK}
    base = [box((3, 0, 3), (13, 3, 13), "foot"), box((5.5, 3, 5.5), (10.5, 12, 10.5), "pipe"),
            box((5, 6.5, 5), (11, 8, 11), "foot"), box((4, 12, 4), (12, 15, 12), "cup")]
    write("flare_stack/block", textures, base)
    write("flare_stack/lit", textures, base)
    write_item("flare_stack/item", "flare_stack/lit")
    core.WRAP_UV = False


def radiator():
    """A radiator: header tanks top and bottom, a copper core of tubes set back from all four faces, thin dark fins
    across it, and brass posts at the corners with a filler cap on top."""
    textures = {"tank": COPPER_CASING, "core": COPPER, "fin": DARK, "post": BRASS, "cap": BRASS, "particle": COPPER_CASING}
    elements = [
        box((0, 0, 0), (16, 3, 16), "tank"),
        box((0, 13, 0), (16, 16, 16), "tank"),
        box((2, 3, 2), (14, 13, 14), "core"),
    ]
    # Fins stand proud of the core and stay inside the posts, and share no face plane with either
    for y in (4, 6, 8, 10):
        elements.append(box((1, y + 0.2, 1), (15, y + 1, 15), "fin"))
    for x in (0.1, 13.9):
        for z in (0.1, 13.9):
            elements.append(box((x, 3, z), (x + 2, 13, z + 2), "post"))
    elements += [box((6.5, 16, 6.5), (9.5, 17, 9.5), "cap"), box((7.25, 17, 7.25), (8.75, 17.8, 8.75), "fin")]
    write("radiator/block", textures, elements)
    write_item("radiator/item", "radiator/block")


def sump():
    """An oil pan: a shallow sheet-metal tub under a flange, with one strengthening rib, a drain plug, dipstick and filler."""
    textures = {"pan": DARK, "flange": IRON, "rib": IRON_BLOCK, "bolt": BRASS, "cap": COPPER, "particle": DARK}
    elements = [
        box((2, 0, 2), (14, 11, 14), "pan"),
        box((1, 5, 1), (15, 6, 15), "rib"),
        box((0, 11, 0), (16, 14, 16), "flange"),
        box((1, 14, 1), (15, 16, 15), "pan"),
        # Drain plug in the bottom edge, dipstick handle, filler cap
        box((6, 0, 13.5), (10, 2.5, 14.5), "bolt"),
        box((11.5, 16, 11.5), (14, 17.5, 14), "cap"),
        box((3, 16, 3), (6, 17.2, 6), "bolt"),
    ]
    write("sump/block", textures, elements)
    write_item("sump/item", "sump/block")
    # The oil filter that fits in the pan, a spin-on canister: a wrench nut under a painted can, then the base plate with its
    # gasket and inlet holes painted on, and the threaded spigot
    can = "create_engines:block/oil_filter_can"
    write("sump/filter_item",
          {"can": can, "base": "create_engines:block/oil_filter_base", "metal": IRON_BLOCK, "thread": IRON, "particle": can},
          [box((5.5, 1, 5.5), (10.5, 2.5, 10.5), "metal"),
           box((4, 2.5, 4), (12, 11.5, 12), "can", uv={side: [0, 0, 8, 9] for side in ("north", "south", "east", "west")}),
           box((3.5, 11.5, 3.5), (12.5, 13, 12.5), "metal", up="base"),
           box((6.5, 13, 6.5), (9.5, 14.5, 9.5), "thread")])
