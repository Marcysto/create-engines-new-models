"""Crankshaft, throw, camshaft and cam lobe."""

from models.core import AXIS, AXIS_TOP, BRASS, CASING, DARK, IRON, IRON_BLOCK, box, shaft, write


# --- crank, throw, cam ---------------------------------------------------------------------------------------------

def crankshaft():
    """A main bearing on the crank's line: the journal with a flange at each end, and the split bearing round it."""
    textures = {"axis": AXIS, "end": AXIS_TOP, "journal": IRON, "bearing": CASING, "strap": BRASS, "particle": CASING}
    elements = [
        shaft((6, 0, 6), (10, 16, 10)),
        box((4.5, 2, 4.5), (11.5, 4, 11.5), "journal"),
        box((4.5, 12, 4.5), (11.5, 14, 11.5), "journal"),
        box((5.5, 4, 5.5), (10.5, 12, 10.5), "journal"),
        box((4, 5, 4), (12, 11, 12), "bearing"),
        # The cap's ears, on the two sides the throws leave free
        box((3, 6.5, 6), (13, 9.5, 10), "strap"),
    ]
    write("crankshaft/block", textures, elements)


def crank_throw():
    """Two webs, each an arm out to the pin with a broad counterweight behind it, and the pin between them."""
    textures = {"axis": AXIS, "end": AXIS_TOP, "web": IRON, "pin": IRON_BLOCK, "weight": DARK, "particle": IRON}
    elements = [shaft((6, 0, 6), (10, 3, 10)), shaft((6, 13, 6), (10, 16, 10))]
    for y0 in (3, 11):
        elements.append(box((4.5, y0, 6.5), (11.5, y0 + 2, 15), "web"))
        elements.append(box((2.5, y0, 1), (13.5, y0 + 2, 6.5), "weight"))
    elements.append(box((6, 5, 10), (10, 11, 14), "pin"))
    write("crank_throw/block", textures, elements)


def light_crank_throw():
    """The standard throw pared down: bright slim webs round the pin, and only a short counterweight."""
    textures = {"axis": AXIS, "end": AXIS_TOP, "web": IRON_BLOCK, "pin": IRON_BLOCK, "weight": IRON, "particle": IRON_BLOCK}
    elements = [shaft((6, 0, 6), (10, 3.5, 10)), shaft((6, 12.5, 6), (10, 16, 10))]
    for y0 in (3.5, 11):
        elements.append(box((5.5, y0, 6.5), (10.5, y0 + 1.5, 15), "web"))
        elements.append(box((4.5, y0, 3.5), (11.5, y0 + 1.5, 6.5), "weight"))
    elements.append(box((6.5, 5, 10.5), (9.5, 11, 13.5), "pin"))
    write("light_crank_throw/block", textures, elements)


def heavy_crank_throw():
    """The standard throw built up: thick dark webs and a counterweight as wide as the block allows."""
    textures = {"axis": AXIS, "end": AXIS_TOP, "web": DARK, "pin": IRON_BLOCK, "weight": DARK, "particle": DARK}
    elements = [shaft((6, 0, 6), (10, 3, 10)), shaft((6, 13, 6), (10, 16, 10))]
    for y0 in (3, 10):
        elements.append(box((3.5, y0, 6.5), (12.5, y0 + 3, 15), "web"))
        elements.append(box((1, y0, 1), (15, y0 + 3, 6.5), "weight"))
    elements.append(box((5.5, 6, 9.5), (10.5, 10, 14.5), "pin"))
    write("heavy_crank_throw/block", textures, elements)


def crank_throws():
    """Every kind of crank throw."""
    crank_throw()
    light_crank_throw()
    heavy_crank_throw()


def camshaft():
    """A bearing on the cam line, in the crankshaft's pattern and smaller."""
    textures = {"axis": AXIS, "end": AXIS_TOP, "journal": IRON, "bearing": CASING, "strap": BRASS, "particle": AXIS}
    elements = [
        shaft((6.5, 0, 6.5), (9.5, 16, 9.5)),
        box((5.5, 2, 5.5), (10.5, 4, 10.5), "journal"),
        box((5.5, 12, 5.5), (10.5, 14, 10.5), "journal"),
        box((5, 5.5, 5), (11, 10.5, 11), "bearing"),
        box((4, 7, 6.5), (12, 9, 9.5), "strap"),
    ]
    write("camshaft/block", textures, elements)


# One cam as (z0, z1, half width) about the shaft, nose towards +Z: a body and a nose. It keeps the base radius of 3
# behind and the nose's reach of 5.5, which is what the valve gear is drawn against
CAM_STEPS = ((-3, 2.5, 2.75), (2.5, 5.5, 1.5))


def cam_disc(y0, y1):
    """One cam, lying across the shaft between heights y0 and y1."""
    return [box((8 - w, y0, 8 + z0), (8 + w, y1, 8 + z1), "lobe") for z0, z1, w in CAM_STEPS]


def cam_lobe():
    """The set of lobes on a camshaft: an intake, an exhaust and an injector cam, each with its nose towards +Z at angle
    zero, on the shaft between two bearing collars."""
    textures = {"axis": AXIS, "end": AXIS_TOP, "lobe": IRON, "bearing": CASING, "particle": IRON}
    body = [
        shaft((6.5, 0, 6.5), (9.5, 16, 9.5)),
        box((5.5, 2, 5.5), (10.5, 3, 10.5), "bearing"),
        box((5.5, 13, 5.5), (10.5, 14, 10.5), "bearing"),
    ]
    lobes = (("intake", 4), ("exhaust", 7), ("injector", 10))
    write("cam_lobe/block", textures, body + [e for _, y in lobes for e in cam_disc(y, y + 2)])

    # The same set in pieces, for the renderer: each lobe is turned on its own to the angle its valve needs, so the
    # shaft with its collars and the three lobes are drawn apart (the whole set above is the item)
    write("cam_lobe/shaft", textures, body)
    for name, y in lobes:
        write("cam_lobe/" + name, textures, cam_disc(y, y + 2))
