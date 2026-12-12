"""Writes models/block/differential/block.json, summing_differential/block.json (run with `summing`) and
torsen_differential/block.json (run with `torsen`: the differential's shape in dark railway casing with brass rims), and
center_differential (run with `center`: a copper drum for the planetary transfer case, and its ring, carrier and hub).

A hollow casing with a window on top, bottom and back; the gear train inside is drawn by client/DifferentialGears from Create's
cogwheel models. Casing: side walls (x 2..3 and 13..14), top and bottom walls with an opening, a back wall with an opening
and a solid front wall carrying the input boss. Cavity x 3..13, y and z 2.2..13.8 (z to 14.2 at the front).

Create's shaft halves end exactly on the block edge (x = 0 and 16, and z = 16 at the input), so nothing ends there: flanges and
the boss stop short. Walls only abut, so no two faces share a plane.
"""
import json, os, sys

MODE = sys.argv[1] if len(sys.argv) > 1 else ""
SUMMING = MODE == "summing"
TORSEN = MODE == "torsen"
CENTER = MODE == "center"
ROOT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/create_engines/models/block")
NAME = MODE + "_differential" if MODE else "differential"
OUT = os.path.join(ROOT, NAME, "block.json")
FACES = ["north", "south", "east", "west", "up", "down"]
els = []


def box(name, a, b, tex):
    els.append({"name": name, "from": a, "to": b, "faces": {f: {"texture": "#" + tex} for f in FACES}})




def write(path, textures, elements):
    with open(path, "w", newline=chr(10)) as f:
        json.dump({"parent": "block/block", "textures": textures, "elements": elements}, f, indent=2)
    print(path, len(elements), "elements")


def center():
    """The center differential. The casing is a drum the same on all four sides of the drive (only its input face turns
    it): input plate south, open north end on the planetary set, a window on each of the four flats. The ring, carrier and
    hub lie flat (axis along y) about the block's middle, to be drawn like Create's cogwheels."""
    def turned(name, a, b, tex, axis, angle, origin=(8, 8, 8)):
        box(name, a, b, tex)
        els[-1]["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle}

    # The four flats, each with a window: walls 1..2.2 and 13.8..15, across 4.5..11.5, opening 5.5..10.5 by z 2.5..11.5
    for tag, lo, hi in (("low", 1, 2.2), ("high", 13.8, 15)):
        for axis in (0, 1):
            def wall(part, across, z):
                a, b = [across[0], across[0], z[0]], [across[1], across[1], z[1]]
                a[axis], b[axis] = lo, hi
                box("Wall %s %s %s" % ("xy"[axis], tag, part), a, b, "casing")
            wall("near", (4.5, 5.5), (1, 15))
            wall("far", (10.5, 11.5), (1, 15))
            wall("back", (5.5, 10.5), (1, 2.5))
            wall("front", (5.5, 10.5), (11.5, 15))
            # A brass lip round the window and a band on the open end
            out = (0.7, 1) if tag == "low" else (15, 15.3)
            def trim(part, across, z):
                a, b = [across[0], across[0], z[0]], [across[1], across[1], z[1]]
                a[axis], b[axis] = out
                box("Rim %s %s %s" % ("xy"[axis], tag, part), a, b, "band")
            trim("near", (5, 5.5), (2, 12))
            trim("far", (10.5, 11), (2, 12))
            trim("back", (5.5, 10.5), (2, 2.5))
            trim("front", (5.5, 10.5), (11.5, 12))
    # The chamfers between the flats, turned about their own middles
    for x, y, angle in ((3.17, 3.17, 45), (12.83, 12.83, 45), (3.17, 12.83, -45), (12.83, 3.17, -45)):
        turned("Chamfer %s %s" % (x, y), [x - 0.6, y - 2.47, 1.02], [x + 0.6, y + 2.47, 14.98], "casing", "z", angle,
               (x, y, 8))
    # The input plate, a cross with the corners filled, and its boss
    box("Plate middle", [4.5, 2.2, 13.8], [11.5, 13.8, 15], "casing")
    for x0, x1 in ((2.2, 4.5), (11.5, 13.8)):
        box("Plate side %s" % x0, [x0, 4.5, 13.8], [x1, 11.5, 15], "casing")
    for x0 in (3.6, 11.5):
        for y0 in (3.6, 11.5):
            box("Plate corner %s %s" % (x0, y0), [x0, y0, 13.8], [x0 + 0.9, y0 + 0.9, 15], "casing")
    box("Input boss", [5.5, 5.5, 15], [10.5, 10.5, 15.3], "flange")
    # Bolts on the open end
    for x0 in (1.1, 13.9):
        for y0 in (5.5, 9.5):
            box("Bolt x %s %s" % (x0, y0), [x0, y0, 0.6], [x0 + 1, y0 + 1, 1], "bolt")
            box("Bolt y %s %s" % (y0, x0), [y0, x0, 0.6], [y0 + 1, x0 + 1, 1], "bolt")
    folder = os.path.join(ROOT, "center_differential")
    write(os.path.join(folder, "block.json"),
          {"casing": "create:block/copper_casing", "band": "create_engines:block/brass",
           "flange": "create_engines:block/cast_iron", "bolt": "create_engines:block/brass",
           "particle": "create:block/copper_casing"}, list(els))

    gear = {"gear": "create_engines:block/brass", "particle": "create_engines:block/brass"}
    els.clear()
    # Ring: an eight sided band 4.6 to 5.4 from the middle with sixteen inward teeth; heights differ so no faces share a plane
    for tag, a, b in (("N", [5.8, 7.2, 2.6], [10.2, 8.8, 3.4]), ("S", [5.8, 7.2, 12.6], [10.2, 8.8, 13.4]),
                      ("W", [2.6, 7.2, 5.8], [3.4, 8.8, 10.2]), ("E", [12.6, 7.2, 5.8], [13.4, 8.8, 10.2])):
        box("Band " + tag, a, b, "gear")
        turned("Band " + tag + " 45", [a[0], 7.25, a[2]], [b[0], 8.75, b[2]], "gear", "y", 45)
    for tag, a, b in (("N", [7.6, 7.3, 3.4], [8.4, 8.7, 3.8]), ("S", [7.6, 7.3, 12.2], [8.4, 8.7, 12.6]),
                      ("W", [3.4, 7.3, 7.6], [3.8, 8.7, 8.4]), ("E", [12.2, 7.3, 7.6], [12.6, 8.7, 8.4])):
        box("Tooth " + tag, a, b, "gear")
        for angle in (22.5, -22.5, 45):
            turned("Tooth %s %s" % (tag, angle), a, b, "gear", "y", angle)
    write(os.path.join(folder, "ring.json"), gear, list(els))
    steel = {"gear": "create_engines:block/steel", "particle": "create_engines:block/steel"}
    els.clear()
    box("Arm x", [4.4, 7.6, 7.4], [11.6, 8.4, 8.6], "gear")
    box("Arm z", [7.4, 7.62, 4.4], [8.6, 8.38, 11.6], "gear")
    for x, z in ((4.9, 8), (11.1, 8), (8, 4.9), (8, 11.1)):
        box("Pin %s %s" % (x, z), [x - 0.45, 6.4, z - 0.45], [x + 0.45, 9.6, z + 0.45], "gear")
    write(os.path.join(folder, "carrier.json"), steel, list(els))
    els.clear()
    box("Spoke x", [3, 7.7, 7.5], [13, 8.3, 8.5], "gear")
    box("Spoke z", [7.5, 7.72, 3], [8.5, 8.28, 13], "gear")
    box("Hub", [6.6, 7.5, 6.6], [9.4, 8.5, 9.4], "gear")
    write(os.path.join(folder, "hub.json"), gear, list(els))


if CENTER:
    center()
    sys.exit()

O0, O1 = 4.5, 11.5  # the openings
# Side walls, full height and depth.
box("Left wall", [2, 1, 1], [3, 15, 15], "casing")
box("Right wall", [13, 1, 1], [14, 15, 15], "casing")
# Top and bottom walls (x 3..13, z 1..15) with an opening O0..O1 in x and z.
for tag, y0, y1 in (("top", 13.8, 15), ("bottom", 1, 2.2)):
    box("Wall %s W" % tag, [3, y0, 1], [O0, y1, 15], "casing")
    box("Wall %s E" % tag, [O1, y0, 1], [13, y1, 15], "casing")
    box("Wall %s N" % tag, [O0, y0, 1], [O1, y1, O0], "casing")
    box("Wall %s S" % tag, [O0, y0, O1], [O1, y1, 15], "casing")
# Back wall (z 1..2.2) between top and bottom, opening in x and y.
box("Back W", [3, 2.2, 1], [O0, 13.8, 2.2], "casing")
box("Back E", [O1, 2.2, 1], [13, 13.8, 2.2], "casing")
box("Back N", [O0, 2.2, 1], [O1, O0, 2.2], "casing")
box("Back S", [O0, O1, 1], [O1, 13.8, 2.2], "casing")
# Front wall and the input boss (the shaft leaves at z = 16).
box("Front wall", [3, 2.2, 14.2], [13, 13.8, 15], "casing")
box("Input boss", [5.5, 5.5, 15], [10.5, 10.5, 15.3], "flange")
if SUMMING:
    # Crank sockets: a collar round a dark port, one pixel off the edge; no shaft leaves here, the cranks plug in.
    for side, (x0, x1, px) in {"Left": (1, 2, 1.4), "Right": (14, 15, 14.6)}.items():
        box(side + " collar N", [x0, 3, 3], [x1, 13, 4.5], "flange")
        box(side + " collar S", [x0, 3, 11.5], [x1, 13, 13], "flange")
        box(side + " collar D", [x0, 3, 4.5], [x1, 4.5, 11.5], "flange")
        box(side + " collar U", [x0, 11.5, 4.5], [x1, 13, 11.5], "flange")
        box(side + " port", [px, 4.5, 4.5], [px + 0.01, 11.5, 11.5], "port")
else:
    # Thin output flanges well off the edge, with bolts in front of them, so the shaft stands clear of the casing.
    for side, (x0, x1, bx0, bx1) in {"Left": (1.6, 2, 1.2, 1.6), "Right": (14, 14.4, 14.4, 14.8)}.items():
        box(side + " flange", [x0, 3, 3], [x1, 13, 13], "flange")
        for y in (4, 11):
            for z in (4, 11):
                box(side + " bolt", [bx0, y, z], [bx1, y + 1, z + 1], "bolt")
# Window rims: a thin steel lip round each opening.
for tag, y0, y1 in (("top", 15, 15.3), ("bottom", 0.7, 1)):
    box("Rim %s W" % tag, [4, y0, 4], [O0, y1, 12], "band")
    box("Rim %s E" % tag, [O1, y0, 4], [12, y1, 12], "band")
    box("Rim %s N" % tag, [O0, y0, 4], [O1, y1, O0], "band")
    box("Rim %s S" % tag, [O0, y0, O1], [O1, y1, 12], "band")
if SUMMING:
    textures = {"casing": "create:block/brass_casing", "band": "create_engines:block/steel",
                "flange": "create_engines:block/cast_iron", "bolt": "create_engines:block/brass", "port": "create_engines:block/black_oxide",
                "particle": "create:block/brass_casing"}
elif TORSEN:
    textures = {"casing": "create:block/railway_casing", "band": "create_engines:block/brass",
                "flange": "create_engines:block/cast_iron", "bolt": "create_engines:block/brass",
                "particle": "create:block/railway_casing"}
else:
    textures = {"casing": "create:block/andesite_casing", "band": "create_engines:block/brass",
                "flange": "create_engines:block/cast_iron", "bolt": "create_engines:block/steel",
                "particle": "create:block/andesite_casing"}
write(OUT, textures, els)
