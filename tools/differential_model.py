"""Writes models/block/differential/block.json, summing_differential/block.json (run with `summing`) and
torsen_differential/block.json (run with `torsen`: the differential's shape in dark railway casing with brass rims), and
centre_differential and steering_differential (run with `centre`, `steering`: copper casing, and industrial iron).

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
CENTRE = MODE == "centre"
STEERING = MODE == "steering"
ROOT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/create_engines/models/block")
NAME = MODE + "_differential" if MODE else "differential"
OUT = os.path.join(ROOT, NAME, "block.json")
FACES = ["north", "south", "east", "west", "up", "down"]
els = []


def box(name, a, b, tex):
    els.append({"name": name, "from": a, "to": b, "faces": {f: {"texture": "#" + tex} for f in FACES}})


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
elif CENTRE or STEERING:
    casing = "create:block/copper_casing" if CENTRE else "create:block/industrial_iron_block"
    textures = {"casing": casing, "band": "create_engines:block/brass" if CENTRE else "create_engines:block/black_oxide",
                "flange": "create_engines:block/cast_iron", "bolt": "create_engines:block/brass",
                "particle": casing}
else:
    textures = {"casing": "create:block/andesite_casing", "band": "create_engines:block/brass",
                "flange": "create_engines:block/cast_iron", "bolt": "create_engines:block/steel",
                "particle": "create:block/andesite_casing"}
with open(OUT, "w", newline=chr(10)) as f:
    json.dump({"parent": "block/block", "textures": textures, "elements": els}, f, indent=2)
print(OUT, len(els), "elements")
