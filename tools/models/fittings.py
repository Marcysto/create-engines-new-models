"""Dynamometer, Black Box, intercooler, filter, muffler, soot trap, soot and jerry can."""

from models.core import (
    BLACK, BRASS, CASING, COPPER, COPPER_CASING, DARK, DARK_METAL, EXHAUST_FLANGE, INDUSTRIAL, IRON, IRON_BLOCK, RED,
    RIVETED, box, flanged, write, write_item)


def dyno():
    """A chassis dynamometer: a low bench with a pair of rollers between two frames and a read-out screen behind."""
    textures = {"base": CASING, "frame": IRON, "drum": DARK, "axle": IRON_BLOCK, "screen": BLACK, "bar": BRASS,
                "trace": RED, "bolt": BRASS, "particle": CASING}
    elements = [
        box((0, 0, 0), (16, 3, 16), "base"),
        box((0, 3, 1), (2.5, 9, 15), "frame"),
        box((13.5, 3, 1), (16, 9, 15), "frame"),
        # Two rollers, each on an axle through both frames
        box((2.5, 3.5, 2.5), (13.5, 7.5, 6.5), "drum"),
        box((2.5, 3.5, 9.5), (13.5, 7.5, 13.5), "drum"),
        box((1, 5, 4), (15, 6, 5), "axle"),
        box((1, 5, 11), (15, 6, 12), "axle"),
        # The read-out: a screen on the back rail with a few bars of the curve
        box((4, 9, 13.5), (12, 12, 15.5), "frame"),
        box((4.5, 9.5, 13.4), (11.5, 11.5, 13.5), "screen"),
    ]
    for i, height in enumerate((0.6, 1.0, 1.4, 1.8, 1.5, 1.0)):
        x = 5 + i * 1.0
        elements.append(box((x, 9.6, 13.3), (x + 0.6, 9.6 + height, 13.4), "bar"))
    elements.append(box((5, 11, 13.3), (11, 11.2, 13.4), "trace"))
    for x in (0.7, 14.2):
        for z in (2.2, 13.2):
            elements.append(box((x, 9, z), (x + 1, 9.5, z + 1), "bolt"))
    write("dyno/block", textures, elements)
    write_item("dyno/item", "dyno/block")


def black_box():
    """A flight recorder: a squat crash case in red enamel under a riveted lid, with a little read-out window on the front
    and a carrying handle."""
    textures = {"case": RED, "lid": RIVETED, "trim": IRON, "window": BLACK, "bar": BRASS, "trace": RED, "bolt": BRASS,
                "particle": RED}
    elements = [
        box((1, 0, 1), (15, 8, 15), "case"),
        box((0.5, 8, 0.5), (15.5, 10, 15.5), "lid"),
        # Read-out window on the front: a frame, the dark glass and a few bars of tape
        box((2.5, 2, 0.5), (13.5, 7, 1), "trim"),
        box((3, 2.5, 0.3), (13, 6.5, 0.5), "window"),
    ]
    for i, height in enumerate((1.0, 1.8, 1.2, 2.6, 1.6, 0.8)):
        x = 4 + i * 1.5
        elements.append(box((x, 3, 0.2), (x + 0.8, 3 + height, 0.3), "bar"))
    elements.append(box((4, 5.6, 0.2), (12, 5.8, 0.3), "trace"))
    # Handle across the lid
    elements.append(box((5, 10, 7), (6, 11.5, 9), "trim"))
    elements.append(box((10, 10, 7), (11, 11.5, 9), "trim"))
    elements.append(box((5, 11.5, 7), (11, 12.5, 9), "trim"))
    for x in (1.2, 14.2):
        for z in (1.2, 14.2):
            elements.append(box((x, 10, z), (x + 0.6, 10.4, z + 0.6), "bolt"))
    write("black_box/block", textures, elements)
    write_item("black_box/item", "black_box/block")


def _can(textures, window=None):
    """An exhaust canister along the Y axis: a pipe flange and a short neck at each end of a fat can with a rolled seam
    round each of its ends, so it reads as a can in a pipe run. window is a band of another texture round its middle."""
    elements = [box((3.5, 0, 3.5), (12.5, 1.5, 12.5), "flange"), box((5, 1.5, 5), (11, 2.5, 11), "flange"),
                box((2, 2.5, 2), (14, 4, 14), "seam"), box((2.25, 4, 2.25), (13.75, 12, 13.75), "shell"),
                box((2, 12, 2), (14, 13.5, 14), "seam"), box((5, 13.5, 5), (11, 14.5, 11), "flange"),
                box((3.5, 14.5, 3.5), (12.5, 16, 12.5), "flange")]
    if window:
        elements.append(box((2.1, 5.5, 2.1), (13.9, 10.5, 13.9), window))
    return elements


def _ironed(elements):
    """A can's flange plates laid with flanged()."""
    return [flanged(e) if e["faces"]["up"]["texture"] == "#flange" else e for e in elements]


def intercooler():
    """A charge-air cooler along the Y axis (the block state turns it): a steel finned core between two copper tanks."""
    textures = {"tank": COPPER, "core": "create_engines:block/finned_core", "particle": COPPER}
    elements = [box((2, 0, 2), (14, 3, 14), "tank"), box((3, 3, 3), (13, 13, 13), "core"),
                box((2, 13, 2), (14, 16, 14), "tank")]
    write("intercooler/block", textures, elements)
    write_item("intercooler/item", "intercooler/block")


def air_filter():
    """An air filter along the Y axis (the block state turns it): a pleated paper element between two copper casing
    end plates."""
    textures = {"plate": COPPER_CASING, "element": "create_engines:block/pleats", "particle": COPPER_CASING}
    elements = [box((2, 0, 2), (14, 2, 14), "plate"), box((3, 2, 3), (13, 14, 13), "element"),
                box((2, 14, 2), (14, 16, 14), "plate")]
    write("air_filter/block", textures, elements)
    write_item("air_filter/item", "air_filter/block")


def nitrous_vaporiser():
    """A nitrous vaporiser along the Y axis (the block state turns it): a steel boiling drum between two copper casing end
    plates, held by two brass bands, with a brass fluid inlet on one side where the liquid comes in."""
    textures = {"plate": COPPER_CASING, "drum": IRON_BLOCK, "band": BRASS, "inlet": BRASS, "particle": IRON_BLOCK}
    elements = [box((2, 0, 2), (14, 2, 14), "plate"), box((3, 2, 3), (13, 14, 13), "drum"),
                box((2, 14, 2), (14, 16, 14), "plate"), box((2.5, 4, 2.5), (13.5, 5.5, 13.5), "band"),
                box((2.5, 10.5, 2.5), (13.5, 12, 13.5), "band"), box((13, 6, 6), (16, 10, 10), "inlet")]
    write("nitrous_vaporiser/block", textures, elements)
    write_item("nitrous_vaporiser/item", "nitrous_vaporiser/block")


def compression_condenser():
    """A compression condenser along the Y axis (the block state turns it): a heavy brass chamber between two copper casing
    plates, each a ring round the shaft hole (the shaft itself is drawn turning, by Create's renderer), held by two iron
    bands, with a gas inlet on one side and the liquid's outlet on the opposite one."""
    textures = {"plate": COPPER_CASING, "chamber": BRASS, "band": IRON_BLOCK, "pipe": IRON, "particle": BRASS}
    elements = []
    for lo, hi in ((0, 3), (13, 16)):
        elements += [box((1, lo, 1), (15, hi, 6), "plate"), box((1, lo, 10), (15, hi, 15), "plate"),
                     box((1, lo, 6), (6, hi, 10), "plate"), box((10, lo, 6), (15, hi, 10), "plate")]
    elements += [box((2, 3, 2), (14, 13, 6), "chamber"), box((2, 3, 10), (14, 13, 14), "chamber"),
                 box((2, 3, 6), (6, 13, 10), "chamber"), box((10, 3, 6), (14, 13, 10), "chamber"),
                 box((1.5, 5, 1.5), (14.5, 6.5, 14.5), "band"), box((1.5, 9.5, 1.5), (14.5, 11, 14.5), "band"),
                 box((0, 6.5, 6.5), (2, 9.5, 9.5), "pipe"), box((14, 6.5, 6.5), (16, 9.5, 9.5), "pipe")]
    write("compression_condenser/block", textures, elements)
    write_item("compression_condenser/item", "compression_condenser/block")


def intake_cores():
    """Every core that sits in an intake run: intercooler, air filter and nitrous vaporiser."""
    intercooler()
    air_filter()
    nitrous_vaporiser()


def muffler():
    """A muffler along the Y axis (the block state turns it): a plain cast can in the pipe run."""
    textures = {"flange": EXHAUST_FLANGE, "seam": DARK_METAL, "shell": INDUSTRIAL, "particle": INDUSTRIAL}
    write("muffler/block", textures, _ironed(_can(textures)))
    write_item("muffler/item", "muffler/block")


def soot_trap():
    """A soot trap along the Y axis (the block state turns it): a dark can with brass seams and a mesh window round its
    middle, where the soot is caught."""
    textures = {"flange": EXHAUST_FLANGE, "seam": BRASS, "shell": DARK_METAL, "mesh": "create_engines:block/grille",
                "particle": DARK_METAL}
    write("soot_trap/block", textures, _ironed(_can(textures, "mesh")))
    write_item("soot_trap/item", "soot_trap/block")


def soot():
    """A heap of soot lumps, for the item."""
    textures = {"soot": DARK, "dust": BLACK, "particle": DARK}
    elements = [
        box((3, 0, 4), (9, 4, 10), "soot"),
        box((8, 0, 7), (13, 3, 12), "soot"),
        box((5, 4, 5), (8, 6, 8), "soot"),
        box((6, 0, 1), (10, 2, 4), "soot"),
        box((2, 0, 10), (6, 1.5, 14), "dust"),
    ]
    write("soot/item", textures, elements)


def jerry_can():
    """A jerry can: a chunky red slab with a sloped-in shoulder, one steel strap round its middle, a solid handle and a brass
    spout cap on top. The outline in JerryCanBlock matches (2.75..13.25, 0..15, 5.25..10.75)."""
    textures = {"body": RED, "strap": IRON_BLOCK, "handle": DARK, "cap": BRASS, "particle": RED}
    elements = [
        box((3, 0, 5.5), (13, 10, 10.5), "body"),
        box((4, 10, 6), (12, 11, 10), "body"),
        # Strap: one band all the way round the body
        box((2.75, 3, 5.25), (13.25, 5, 10.75), "strap"),
        # Handle: two posts and a bar, with a hand-sized gap under it
        box((4, 11, 7), (5.5, 13, 9), "handle"),
        box((7.5, 11, 7), (9, 13, 9), "handle"),
        box((4, 13, 7), (9, 15, 9), "handle"),
        # Spout: a brass cap seated on the shoulder
        box((10, 11, 7), (12.5, 13, 9), "cap"),
    ]
    write("jerry_can/item", textures, elements)
