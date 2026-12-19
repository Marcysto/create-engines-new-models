"""Writes the textures of the pistons, the Wankel rotor, the oil filter and the plasma coil, drawn the way tools/generate_textures.py draws the metals.

Run from the repository root: python tools/part_textures.py
"""
from generate_textures import BLUE, BRASS, CERAMIC, OXIDE, RED, SIZE, STEEL, hashed, pick, write_png

# Rows of a piston's side, counted down from the top of its crown (y 6): one pixel to a row
GROOVES = (1, 3)


def piston_side(ramp, base):
    """A piston from the side: a lit crown edge, two ring grooves between their lands, then a calm skirt. Laid by height."""

    def pixel(x, y):
        if y == 0:
            level = base + 3
        elif y in GROOVES:
            level = base - 5
        elif y - 1 in GROOVES:
            level = base + 1.5
        elif y >= 7:
            level = base - 2.5
        else:
            level = base
        if x == 0:
            level += 1
        elif x >= 9:
            level -= 1.5
        return pick(ramp, level + 0.5 * (hashed(x // 3, y, 41) - 0.5))

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def piston_crown(ramp, shades):
    """A piston crown seen from above, laid on the models by position: square turnings about the centre, one shade to a
    pixel of distance from it, lit a little from the top left. shades runs from the centre out."""

    def pixel(x, y):
        ring = int(max(abs(x - 7.5), abs(y - 7.5)))
        light = 0.8 if x + y < 15 else -0.4
        return pick(ramp, shades[ring] + light + 0.5 * (hashed(x // 2, y // 2, 31) - 0.5))

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def triangle_half(z):
    """The rotor's half width at depth z, matching rotor_rows in tools/models/rotor.py."""
    rows = ((3.4, 4.9, 1.0), (4.9, 6.4, 2.0), (6.4, 7.9, 3.0), (7.9, 9.4, 3.75), (9.4, 10.3, 4.25))
    return next((half for z0, z1, half in rows if z0 <= z < z1), 0.0)


def rotor_inside(x, y):
    return abs(x + 0.5 - 8) < triangle_half(y + 0.5)


def rotor_face():
    """The rotor's end face, laid by position: the side seal's groove round the edge, a bright land inside it, and in the
    middle the dark ring gear round the bore the eccentric turns in."""

    def pixel(x, y):
        edge = not all(rotor_inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        gear = max(abs(x - 7.5), abs(y - 7.5))
        if gear < 1:
            return pick(STEEL, 13)
        if gear < 2:
            corner = abs(x - 7.5) == abs(y - 7.5)
            return pick(OXIDE, 6 if corner else 2)
        if edge:
            return pick(STEEL, 5)
        return pick(STEEL, 11 + (1.0 if x + y < 14 else -0.5) + 0.6 * (hashed(x // 3, y, 43) - 0.5))

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def rotor_flank():
    """A rotor's flank, laid by height with no frame, so its steps read as one curved face rather than a row of boxes."""
    levels = {5: 13, 6: 11, 7: 10.5, 8: 10, 9: 9.5, 10: 8}

    def pixel(x, y):
        return pick(STEEL, levels.get(y, 10) + 0.5 * (hashed(x // 4, y, 47) - 0.5))

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def oil_filter_can():
    """The can from the side, eight pixels wide and nine high: gloss red under a lit shoulder, with a cream label round it."""

    def pixel(x, y):
        edge = 1.0 if x == 0 else -1.2 if x >= 7 else 0.0
        if 3 <= y <= 5:
            return pick(CERAMIC, (5.5 if y == 3 else 4.5 if y == 4 else 3.5) + edge)
        level = {0: 6.0, 1: 4.8, 8: 2.0}.get(y, 3.8)
        return pick(RED, level + edge + 0.4 * (hashed(x // 2, y, 53) - 0.5))

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def oil_filter_base():
    """The base plate from above, laid by position: steel, the black gasket ring, and four inlet holes round the spigot."""
    holes = {(6, 6), (9, 6), (6, 9), (9, 9)}

    def pixel(x, y):
        ring = int(max(abs(x - 7.5), abs(y - 7.5)))
        if ring == 3:
            return pick(OXIDE, 5 if x + y < 15 else 2)
        if (x, y) in holes:
            return pick(STEEL, 0)
        return pick(STEEL, (11 if ring >= 4 else 8) + (1.0 if x + y < 15 else -0.5))

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def plasma_coil():
    """The Plasma Injection System's coil body, the way coil_can draws a wound can. The models show a three-pixel patch of it:
    rows 0 to 2 are the side, a lit brass lid, the blue winding and a shaded foot, and rows 3 to 5 the plain brass end."""
    winding = (6, 5, 4)

    def pixel(x, y):
        if y == 1:
            return pick(BLUE, winding[x % 3])
        if y < 3:
            return pick(BRASS, 9 if y == 0 else 5.5 - 0.8 * (x % 3 == 2))
        return pick(BRASS, 7 - (x % 3) * 0.7 - (y % 3) * 0.7)

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def main():
    for name, rows in (
            ("piston_steel", piston_side(STEEL, 7.5)), ("piston_forged", piston_side(OXIDE, 5.0)),
            ("piston_top", piston_crown(STEEL, (9.0, 9.0, 9.5, 6.0, 9.0, 10.0, 7.0, 5.0))),
            ("piston_forged_top", piston_crown(OXIDE, (5.0, 5.0, 5.5, 2.0, 5.0, 6.5, 4.0, 3.0))),
            # Bright at the crest, darkening down the shoulders
            ("piston_dome", piston_crown(STEEL, (12.0, 11.0, 9.5, 6.0, 8.5, 5.0, 4.0, 3.0))),
            # Dark under the walls, a soft shine in the bottom of the bowl
            ("piston_dish", piston_crown(STEEL, (7.0, 6.0, 3.5, 1.5, 1.0, 1.0, 1.0, 1.0))),
            ("rotor_face", rotor_face()), ("rotor_flank", rotor_flank()),
            ("oil_filter_can", oil_filter_can()), ("plasma_coil", plasma_coil()), ("oil_filter_base", oil_filter_base())):
        write_png("block/" + name, rows)


if __name__ == "__main__":
    main()
