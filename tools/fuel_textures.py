"""Each fuel's own fluid sprites, so a tank of gasoline and a tank of diesel do not look like the same liquid in two colours.

The sprites are greyscale and the game tints them per fluid (see CEFluids), so each fuel is told apart by how it moves and
catches the light, not by colour:

  gasoline   thin and nervous: quick crossing ripples with bright glints that flare and die
  diesel     heavy and slick: slow horizontal bands with a pale sheen sliding across the top
  kerosene   calm and smooth: long, even waves with fine bright crests
  methanol   a spirit: thin wisps rising off it, with a few cold glints
  ethanol    clear: a slow web of light, like the bottom of a pool
  plant oil  thick and gold: soft slow blobs with impurities drifting in it
  engine oil glossy and smooth: slow blobs with a bright sheen gliding over them
  used oil   sludge: dark clumps, with grit and dirt through it
  coolant    thin and circulating: a lively current, with small bubbles rising in it

Every painter takes (i, j, t, size, flow): a pixel, the point in the loop (0 to 1), the sprite's width (16 still, 32 flowing)
and whether the liquid is running down. Every motion is a whole number of laps of the sprite per loop, so the strip tiles in
time, and every noise repeats within the sprite, so it tiles in space.

Run through tools/generate_textures.py, which calls write_all().
"""
import math


def _lib():
    # generate_textures imports this module, so its helpers are fetched when they are needed, not when this loads
    import generate_textures as g
    return g


def layer(i, j, t, size, cell_x, cell_y, dx, dy, seed):
    """Value noise with cells cell_x by cell_y pixels, carried dx and dy laps of the sprite round the loop."""
    g = _lib()
    return g.periodic_noise((i + dx * t * size) / cell_x, (j + dy * t * size) / cell_y,
                            max(1, size // cell_x), max(1, size // cell_y), seed)


def glints(i, j, t, size, flow, seed, density, power):
    """Single pixels that flare once a loop at their own moment: a few cells of the sprite, each with its own phase.
    Running liquid carries them down a row a frame."""
    g = _lib()
    row = (j - round(t * size)) % size if flow else j
    if g.hashed(i, row, seed) >= density:
        return 0.0
    return max(0.0, math.cos((t + g.hashed(i, row, seed + 1)) * math.tau)) ** power


def specks(i, j, t, size, count, seed, dx, dy, length):
    """Little flecks (length pixels wide), each in its own row or column, drifting dx and dy laps of the sprite per loop."""
    g = _lib()
    for n in range(count):
        column = g.hashed(n, 0, seed) * size
        row = g.hashed(n, 1, seed) * size
        x = int(column + dx * t * size) % size
        y = int(row + dy * t * size) % size
        if y == j and (i - x) % size < length:
            return 1.0
    return 0.0


def gasoline(i, j, t, size, flow):
    fall = -1 if flow else 0
    a = layer(i, j, t, size, 2, 2, 2, fall, 21)
    b = layer(i, j, t, size, 4, 4, 0, fall - 2, 22)
    return 0.1 + a * 0.35 + b * 0.35 + glints(i, j, t, size, flow, 23, 0.1, 6) * 0.55


def diesel(i, j, t, size, flow):
    band = layer(i, j, t, size, 8, 2, 1, -1 if flow else 0, 31)
    fine = layer(i, j, t, size, 4, 4, -1, 0, 32)
    sheen = max(0.0, math.sin(((i + j) / size - t) * math.tau)) ** 5
    return 0.2 + band * 0.5 + (fine - 0.5) * 0.15 + sheen * 0.32


def kerosene(i, j, t, size, flow):
    slow = 0.5 + 0.5 * math.sin(math.tau * (2 * i / size + j / size - t))
    cross = 0.5 + 0.5 * math.sin(math.tau * (2 * j / size + i / size - (2 * t if flow else -t)))
    crest = 0.22 if slow > 0.92 else 0.0
    return 0.28 + slow * 0.3 + cross * 0.22 + layer(i, j, t, size, 8, 8, 1, 0, 41) * 0.1 + crest


def methanol(i, j, t, size, flow):
    wisp = layer(i, j, t, size, 2, 8, 1, -1 if flow else 2, 42)
    drift = layer(i, j, t, size, 4, 4, -1, 0, 43)
    return 0.0 + wisp * 0.75 + drift * 0.25 + glints(i, j, t, size, flow, 44, 0.07, 8) * 0.7


def ethanol(i, j, t, size, flow):
    a = layer(i, j, t, size, 4, 4, 1, 1, 51)
    b = layer(i, j, t, size, 8, 4, 0, -1 if flow else 1, 52)
    web = max(0.0, 1 - abs(a - b) * 5) ** 2
    return 0.1 + (a + b) * 0.15 + web * 0.65


def plant_oil(i, j, t, size, flow):
    blobs = layer(i, j, t, size, 8, 8, 1, 0, 61)
    soft = layer(i, j, t, size, 4, 4, 0, -1 if flow else 1, 62)
    seeds = specks(i, j, t, size, size // 3, 63, 0 if flow else 1, 1 if flow else 0, 2)
    return 0.34 + blobs * 0.42 + (soft - 0.5) * 0.14 - seeds * 0.3


def engine_oil(i, j, t, size, flow):
    blobs = layer(i, j, t, size, 8, 8, 1, -1 if flow else 0, 71)
    soft = layer(i, j, t, size, 4, 4, 0, 0, 72)
    sheen = max(0.0, math.sin(((i + 2 * j) / size - t) * math.tau)) ** 3
    return 0.3 + blobs * 0.4 + (soft - 0.5) * 0.08 + sheen * 0.35


def used_oil(i, j, t, size, flow):
    lumps = layer(i, j, t, size, 4, 4, 1, -1 if flow else 0, 73)
    mud = layer(i, j, t, size, 2, 2, -1, 0, 74)
    dirt = specks(i, j, t, size, size // 2, 75, 0 if flow else 1, 1 if flow else 0, 1)
    grit = specks(i, j, t, size, size // 4, 76, 0 if flow else -1, 1 if flow else 0, 1)
    return 0.25 + lumps * 0.5 + mud * 0.2 - dirt * 0.35 + grit * 0.4


def coolant(i, j, t, size, flow):
    wobble = math.sin(math.tau * (i / size + t)) * 0.15
    current = 0.5 + 0.5 * math.sin(math.tau * (2 * j / size + wobble - (2 if flow else 1) * t))
    bubbles = specks(i, j, t, size, size // 4, 81, 0, 1 if flow else -1, 1)
    return 0.12 + current ** 2 * 0.35 + layer(i, j, t, size, 4, 4, 2, 0, 82) * 0.3 + bubbles * 0.6


def write_all():
    g = _lib()
    thin = lambda low, high, alpha: g.grey_levels(low, high, 12, alpha)
    # painter, still and flowing frame times, the greys it ranges over and how see-through it is
    fuels = (
        ("gasoline", gasoline, 2, 2, thin(160, 255, 170)),
        ("diesel", diesel, 3, 3, g.grey_levels(120, 225, 10, 225)),
        ("kerosene", kerosene, 3, 3, thin(150, 245, 190)),
        ("methanol", methanol, 2, 2, thin(150, 255, 180)),
        ("ethanol", ethanol, 3, 3, thin(180, 255, 165)),
        ("plant_oil", plant_oil, 5, 4, g.grey_levels(135, 230, 10, 245)),
        ("engine_oil", engine_oil, 5, 4, g.grey_levels(125, 235, 10, 245)),
        ("used_oil", used_oil, 5, 4, g.grey_levels(95, 200, 10, 250)),
        ("coolant", coolant, 2, 2, thin(150, 255, 185)),
    )
    for name, painter, still_time, flow_time, levels in fuels:
        g.fluid(name + "_still", lambda i, j, t, p=painter: p(i, j, t, 16, False), 16, 32, still_time, levels)
        g.fluid(name + "_flow", lambda i, j, t, p=painter: p(i, j, t, 32, True), 32, 32, flow_time, levels)
