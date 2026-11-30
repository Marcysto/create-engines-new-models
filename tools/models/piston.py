"""Pistons and their rings. The renderers move these, so they keep one envelope and the wrist pin's place.

Every piston is the same shape: a crown as wide as the bore carrying the ring grooves, and under it a skirt cut back on
the two faces the wrist pin comes out of. The sides are laid by height from the top of a flat crown (y 6).
"""

from models.core import BLUE, BRASS, IRON, IRON_BLOCK, RED, box, write


PISTON_TEXTURES = "create_engines:block/piston_"
CROWN_FOOT = 1.5
# Where the rings sit, in the crown's grooves, top ring first
RING_HEIGHTS = (4.3, 3.3, 2.3)


def side_uv(top, bottom):
    """The patch every side face shows for a box from y bottom to y top."""
    patch = [0, 6 - top, 10, 6 - bottom]
    return {face: patch for face in ("north", "south", "east", "west")}


def skirt():
    return [box((3, -2, 4.25), (13, CROWN_FOOT, 11.75), "piston", uv=side_uv(CROWN_FOOT, -2)),
            box((6.5, -1.25, 3.1), (9.5, 1.25, 12.9), "pin")]


def crown(top, face="top"):
    return box((3, CROWN_FOOT, 3), (13, top, 13), "piston", uv=side_uv(top, CROWN_FOOT), up=face)


def band():
    """The variant's colour round the foot of the crown, below the lowest ring."""
    return box((2.9, CROWN_FOOT, 2.9), (13.1, CROWN_FOOT + 0.6, 13.1), "band")


def textures(metal, top, **extra):
    side = PISTON_TEXTURES + metal
    return dict({"piston": side, "top": PISTON_TEXTURES + top, "pin": IRON_BLOCK, "particle": side}, **extra)


def piston():
    write("cylinder/piston", textures("steel", "top"), [crown(6)] + skirt())


def forged_piston():
    write("cylinder/forged_piston", textures("forged", "forged_top", band=BRASS), [crown(6), band()] + skirt())


def compression_pistons():
    """The high and low compression pistons: the forged piston with its band in the variant's colour and a crown that gives
    the shape away: the high one domed in two broad steps, the low one a deep dish inside a lipped rim. Neither reaches
    more than a pixel past the forged piston's crown, which is under the head."""
    write("cylinder/high_compression_piston", textures("forged", "forged_top", band=RED, dome=PISTON_TEXTURES + "dome"),
          [crown(5), band()] + skirt()
          + [box((3.5, 5, 3.5), (12.5, 6, 12.5), "dome"), box((5, 6, 5), (11, 7, 11), "dome")])
    # The rim's walls are the crown's own metal under a machined top face, so the dish reads as hollowed out of the piston
    walls = (((3, 4, 3), (13, 6, 4.5)), ((3, 4, 11.5), (13, 6, 13)),
             ((3, 4, 4.5), (4.5, 6, 11.5)), ((11.5, 4, 4.5), (13, 6, 11.5)))
    write("cylinder/low_compression_piston",
          textures("forged", "forged_top", band=BLUE, dish=PISTON_TEXTURES + "dish", rim=IRON_BLOCK),
          [crown(4, "dish"), band()] + skirt()
          + [box(a, b, "piston", uv=side_uv(6, 4), up="rim") for a, b in walls])


def piston_rings():
    """The rings fitted to a piston, drawn at its pose: thin cast-iron bands standing proud of its crown, one model for each
    number fitted."""
    for count in (1, 2, 3):
        write("cylinder/rings_%d" % count, {"ring": IRON, "particle": IRON},
              [box((2.75, y, 2.75), (13.25, y + 0.5, 13.25), "ring") for y in RING_HEIGHTS[:count]])
