"""Writes models/block/differential/block.json, summing_differential/block.json (run with `summing`) and
torsen_differential/block.json (run with `torsen`: the differential's shape in dark railway casing with brass rims), and
center_differential (run with `center`: a square copper casing for the planetary transfer case, and its ring, carrier and hub).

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
    """The center differential. A square casing in the same frame as the others (input plate south, outputs east and
    west), with a window in the other three faces onto the planetary set and the bevels. The ring, carrier and hub lie flat
    (axis along y) about the block's middle, to be drawn like Create's cogwheels."""
    def turned(name, a, b, tex, axis, angle, origin=(8, 8, 8)):
        box(name, a, b, tex)
        els[-1]["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle}

    # The two output walls, a hub each for the shaft to leave by
    for side, (x0, x1, hx0, hx1, bx0, bx1) in {"Left": (1, 2.2, 0.7, 1, 0.6, 1), "Right": (13.8, 15, 15, 15.3, 15, 15.4)}.items():
        box(side + " wall", [x0, 1, 1], [x1, 15, 15], "casing")
        box(side + " hub", [hx0, 5, 5], [hx1, 11, 11], "flange")
        for y in (2, 13):
            for z in (2, 13):
                box(side + " bolt", [bx0, y, z], [bx1, y + 1, z + 1], "bolt")
    # The other three faces, each with a window between the output walls
    for tag, y0, y1, r0, r1 in (("top", 13.8, 15, 15, 15.3), ("bottom", 1, 2.2, 0.7, 1)):
        box("Wall %s W" % tag, [2.2, y0, 1], [4.5, y1, 15], "casing")
        box("Wall %s E" % tag, [11.5, y0, 1], [13.8, y1, 15], "casing")
        box("Wall %s N" % tag, [4.5, y0, 1], [11.5, y1, 4.5], "casing")
        box("Wall %s S" % tag, [4.5, y0, 11.5], [11.5, y1, 15], "casing")
        box("Rim %s W" % tag, [4, r0, 4], [4.5, r1, 12], "band")
        box("Rim %s E" % tag, [11.5, r0, 4], [12, r1, 12], "band")
        box("Rim %s N" % tag, [4.5, r0, 4], [11.5, r1, 4.5], "band")
        box("Rim %s S" % tag, [4.5, r0, 11.5], [11.5, r1, 12], "band")
    box("Back W", [2.2, 2.2, 1], [4.5, 13.8, 2.2], "casing")
    box("Back E", [11.5, 2.2, 1], [13.8, 13.8, 2.2], "casing")
    box("Back N", [4.5, 2.2, 1], [11.5, 4.5, 2.2], "casing")
    box("Back S", [4.5, 11.5, 1], [11.5, 13.8, 2.2], "casing")
    box("Back rim W", [4, 4, 0.7], [4.5, 12, 1], "band")
    box("Back rim E", [11.5, 4, 0.7], [12, 12, 1], "band")
    box("Back rim N", [4.5, 4, 0.7], [11.5, 4.5, 1], "band")
    box("Back rim S", [4.5, 11.5, 0.7], [11.5, 12, 1], "band")
    box("Input plate", [2.2, 2.2, 13.8], [13.8, 13.8, 15], "casing")
    box("Input boss", [5.5, 5.5, 15], [10.5, 10.5, 15.3], "flange")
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


def torsen_gears():
    """Eight-toothed gears, axis up, tip radius 8, 4 px long like Create's cogwheels: big teeth stay readable when the
    renderer shrinks them. Heights differ a hair so no faces share a plane."""
    for name, tex in (("side_gear", "create_engines:block/brass"), ("element_gear", "create_engines:block/steel")):
        els.clear()
        box("Core", [3, 6.04, 3], [13, 9.96, 13], "gear")
        box("Core 45", [3, 6.06, 3], [13, 9.94, 13], "gear")
        els[-1]["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": 45}
        for i, (a, b) in enumerate((([6.3, 6, 0], [9.7, 10, 16]), ([0, 6.01, 6.3], [16, 9.99, 9.7]))):
            box("Teeth %d" % i, a, b, "gear")
            box("Teeth %d 45" % i, [a[0], a[1] + 0.02, a[2]], [b[0], b[1] - 0.02, b[2]], "gear")
            els[-1]["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": 45}
        write(os.path.join(ROOT, "torsen_differential", name + ".json"), {"gear": tex, "particle": tex}, list(els))
    els.clear()


if CENTER:
    center()
    sys.exit()
if TORSEN:
    torsen_gears()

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
