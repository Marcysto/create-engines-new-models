"""Crankshaft, throw, camshaft and cam lobe."""

from models.core import AXIS, AXIS_TOP, BRASS, CASING, DARK, IRON, IRON_BLOCK, ZINC, box, shaft, write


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


def balanced_crank_throw():
    """The standard throw with its counterweights cast as deep zinc-coloured drums opposite the pin, on slim webs."""
    textures = {"axis": AXIS, "end": AXIS_TOP, "web": IRON, "pin": IRON_BLOCK, "weight": ZINC, "particle": ZINC}
    elements = [shaft((6, 0, 6), (10, 3, 10)), shaft((6, 13, 6), (10, 16, 10))]
    for y0 in (3, 11):
        elements.append(box((5, y0, 6.5), (11, y0 + 2, 15), "web"))
    # Each drum reaches further in towards the pin than the standard throw's, which is what balances the swing
    for y0, y1 in ((3, 6), (10, 13)):
        elements.append(box((2, y0, 1), (14, y1, 6.5), "weight"))
    elements.append(box((6, 5, 10), (10, 11, 14), "pin"))
    write("balanced_crank_throw/block", textures, elements)


# The four throws, as the parts a split pin takes apart: the shaft stubs and counterweights that stay turned to the throw
# angle, then one web and half of the pin for each of the two pins, which turn half the split angle either side of it.
# name: (textures, shaft ends, web box, web y starts and height, weight boxes, pin box, particle)
SPLIT_THROWS = {
    "crank_throw": ({"web": IRON, "pin": IRON_BLOCK, "weight": DARK}, ((3, 13)), ((4.5, 11.5), 2, (3, 11)),
                    [((2.5, 1, 13.5, 6.5), (3, 2)), ((2.5, 1, 13.5, 6.5), (11, 2))], ((6, 10), (5, 11), (10, 14))),
    "light_crank_throw": ({"web": IRON_BLOCK, "pin": IRON_BLOCK, "weight": IRON}, ((3.5, 12.5)), ((5.5, 10.5), 1.5, (3.5, 11)),
                          [((4.5, 3.5, 11.5, 6.5), (3.5, 1.5)), ((4.5, 3.5, 11.5, 6.5), (11, 1.5))],
                          ((6.5, 9.5), (5, 11), (10.5, 13.5))),
    "heavy_crank_throw": ({"web": DARK, "pin": IRON_BLOCK, "weight": DARK}, ((3, 13)), ((3.5, 12.5), 3, (3, 10)),
                          [((1, 1, 15, 6.5), (3, 3)), ((1, 1, 15, 6.5), (10, 3))], ((5.5, 9.5), (6, 10), (10.5, 14.5))),
    "balanced_crank_throw": ({"web": IRON, "pin": IRON_BLOCK, "weight": ZINC}, ((3, 13)), ((5, 11), 2, (3, 11)),
                             [((2, 1, 14, 6.5), (3, 3)), ((2, 1, 14, 6.5), (10, 3))], ((6, 10), (5, 11), (10, 14))),
}


def split_throw(name):
    """A throw a split pin is fitted to: its hub (shaft stubs and counterweights) and the low and high halves of its pin."""
    textures, ends, (web_x, web_h, web_ys), weights, (pin_x, pin_y, pin_z) = SPLIT_THROWS[name]
    textures = dict(textures, axis=AXIS, end=AXIS_TOP, particle=textures["web"])
    low_end, high_start = ends
    hub = [shaft((6, 0, 6), (10, low_end, 10)), shaft((6, high_start, 6), (10, 16, 10))]
    for (x0, z0, x1, z1), (y0, height) in weights:
        hub.append(box((x0, y0, z0), (x1, y0 + height, z1), "weight"))
    write(name + "/split_hub", textures, hub)
    middle = (pin_y[0] + pin_y[1]) / 2
    for half, web_y, pin_from, pin_to in (("low", web_ys[0], pin_y[0], middle), ("high", web_ys[1], middle, pin_y[1])):
        write(name + "/split_" + half, textures,
              [box((web_x[0], web_y, 6.5), (web_x[1], web_y + web_h, 15), "web"),
               box((pin_x[0], pin_from, pin_z[0]), (pin_x[1], pin_to, pin_z[1]), "pin")])


def crank_throws():
    """Every kind of crank throw."""
    crank_throw()
    light_crank_throw()
    heavy_crank_throw()
    balanced_crank_throw()
    for name in SPLIT_THROWS:
        split_throw(name)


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
