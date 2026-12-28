"""The two-stroke's Ported Cylinders: a Cylinder, and a Precision Cylinder, with intake ports sawn low in the barrel."""

from models.core import BLACK, BRASS, BRASS_CASING, CASING, GLASS, IRON, IRON_BLOCK, box, write, write_item
from models.cylinder import glass_panels


# Where the ports stand along the bore, just above the lower rim: the piston uncovers them at the bottom of its stroke
BAND = (3, 7)
RAIL = 0.75
# The bridges between the ports, along the face: four ports of one width
BRIDGES = ((4.75, 5.75), (7.5, 8.5), (10.25, 11.25))


def port_band(tex):
    """On each of the four faces, a belt between the posts: two rails and the bridges between them, with the dark of the
    ports behind the gaps. The dark plate stops inside the rails' depth, so no two faces lie in one plane."""
    low, high = BAND
    pieces = [((3, 13), (low, low + RAIL)), ((3, 13), (high - RAIL, high))]
    pieces += [(across, (low + RAIL, high - RAIL)) for across in BRIDGES]
    elements = []
    # How deep each piece sits in from its face, and the dark plate behind them
    for near, far, (x0, x1), (y0, y1), name in (
            [(0.4, 1.0, across, up, tex) for across, up in pieces]
            + [(0.75, 0.95, (3, 13), (low + 0.5, high - 0.5), "port")]):
        elements += [box((x0, y0, near), (x1, y1, far), name), box((x0, y0, 16 - far), (x1, y1, 16 - near), name),
                     box((near, y0, x0), (far, y1, x1), name), box((16 - far, y0, x0), (16 - near, y1, x1), name)]
    return elements


def frame(rim="rim"):
    """The Cylinder's four corner posts and a rim at each end."""
    elements = []
    for x in (0, 13):
        for z in (0, 13):
            elements.append(box((x, 0, z), (x + 3, 16, z + 3), "frame"))
    for y0, y1 in ((0, 2), (14, 16)):
        elements += [box((3, y0, 0), (13, y1, 3), rim), box((3, y0, 13), (13, y1, 16), rim),
                     box((0, y0, 3), (3, y1, 13), rim), box((13, y0, 3), (16, y1, 13), rim)]
    return elements


def ported_cylinder():
    textures = {"frame": CASING, "rim": IRON, "port": BLACK, "glass": GLASS, "particle": CASING}
    elements = frame() + port_band("rim") + glass_panels()
    write("ported_cylinder/block", textures, elements, render_type="minecraft:cutout")
    write_item("ported_cylinder/item", "ported_cylinder/block")


def precision_ported_cylinder():
    """The brass one keeps the honing rings of its sleeve, above the ports."""
    textures = {"frame": BRASS_CASING, "rim": BRASS, "sleeve": IRON_BLOCK, "port": BLACK, "glass": GLASS,
                "particle": BRASS_CASING}
    elements = frame() + port_band("rim")
    for y in (9, 11.5):
        elements.append(box((2.2, y, 2.2), (2.7, y + 0.6, 13.8), "sleeve"))
        elements.append(box((13.3, y, 2.2), (13.8, y + 0.6, 13.8), "sleeve"))
    elements += glass_panels()
    write("precision_ported_cylinder/block", textures, elements, render_type="minecraft:cutout")
    write_item("precision_ported_cylinder/item", "precision_ported_cylinder/block")
