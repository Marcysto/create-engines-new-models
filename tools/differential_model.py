"""Writes models/block/differential/block.json and summing_differential/block.json (run with `summing` for the second).

An open gear assembly, no casing: a toothed ring gear (the carrier) round the middle, a side gear on each output with
its hub, two planet gears on a spider pin that pokes out of the ring, and the input's bevel pinion housing at the
input side. Rings are 16 segments, each a box turned about the x axis in steps of 22.5 degrees.

Create's shaft halves end exactly on the block edge, so nothing else may end there. Boxes that overlap in the same plane
are offset by a few hundredths so no two faces share a plane (that was the z-fighting).
"""
import json, math, os, sys

SUMMING = len(sys.argv) > 1 and sys.argv[1] == "summing"
ROOT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/create_engines/models/block")
OUT = os.path.join(ROOT, "summing_differential" if SUMMING else "differential", "block.json")
els = []
FACES = ["north", "south", "east", "west", "up", "down"]
n = 0


def box(name, a, b, tex, rot=None):
    e = {"name": name, "from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b],
         "faces": {f: {"texture": "#" + tex} for f in FACES}}
    if rot:
        e["rotation"] = rot
    els.append(e)


def turned(name, x0, x1, cy, cz, along_y, along_z, theta, tex):
    """A box in the yz plane centred on (cy, cz), `along_y` by `along_z` before turning by theta (degrees, steps of 22.5)."""
    global n
    n += 1
    x0 += 0.02 * (n % 3)  # no two faces in one plane
    m = math.floor((theta + 45) / 90)
    a = theta - 90 * m
    if m % 2:
        along_y, along_z = along_z, along_y
    rot = None if abs(a) < 1e-6 else {"origin": [8, cy, cz], "axis": "x", "angle": a}
    box(name, [x0, cy - along_y / 2, cz - along_z / 2], [x1, cy + along_y / 2, cz + along_z / 2], tex, rot)


def ring(name, xc, thick, r_in, r_out, teeth, tooth, skip, tex, tex_teeth, y0=8, z0=8):
    """A 16-sided ring from r_in to r_out about the x axis through (y0, z0), with `teeth` teeth standing `tooth` outside it."""
    r_mid = (r_in + r_out) / 2
    length = 2 * r_mid * math.tan(math.pi / 16) + 0.5
    for k in range(16):
        th = k * 22.5
        if skip(th):
            continue
        c, s = math.cos(math.radians(th)), math.sin(math.radians(th))
        turned(name, xc - thick / 2, xc + thick / 2, y0 + r_mid * c, z0 + r_mid * s, r_out - r_in, length, th, tex)
    for k in range(teeth):
        th = k * 360 / teeth
        if skip(th):
            continue
        # teeth at multiples of 22.5 only (teeth = 16): radial boxes
        c, s = math.cos(math.radians(th)), math.sin(math.radians(th))
        rt = r_out + tooth / 2 - 0.1
        turned(name + " tooth", xc - thick / 2 + 0.2, xc + thick / 2 - 0.2, y0 + rt * c, z0 + rt * s, tooth, 1.3, th, tex_teeth)


def disc(name, xc, thick, radius, tex):
    """A solid 16-sided disc: four boxes turned 0, 22.5, 45 and 67.5 degrees."""
    for th in (0, 22.5, 45, 67.5):
        turned(name, xc - thick / 2, xc + thick / 2, 8, 8, 2 * radius, 1.5 * radius, th, tex)

if SUMMING:
    textures = {"carrier": "create_engines:block/steel", "gear": "create_engines:block/brass",
                "pin": "create_engines:block/black_oxide", "hub": "create_engines:block/cast_iron",
                "particle": "create:block/brass_casing"}
else:
    textures = {"carrier": "create_engines:block/cast_iron", "gear": "create_engines:block/brass",
                "pin": "create_engines:block/steel", "hub": "create_engines:block/black_oxide",
                "particle": "create:block/andesite_casing"}

# The carrier: a toothed ring round the middle, open where the input pinion housing is (at +z, 90 degrees).
ring("Carrier ring", 8, 2.2, 5.0, 6.4, 16, 1.2, lambda th: abs(th - 90) < 30, "carrier", "gear")
# Spider pin along y, through the planets, its ends standing out of the ring.
box("Spider pin", [7.2, 1.4, 7.2], [8.8, 14.6, 8.8], "pin")
box("Pin cap low", [6.6, 0.9, 6.6], [9.4, 1.6, 9.4], "hub")
box("Pin cap high", [6.6, 14.4, 6.6], [9.4, 15.1, 9.4], "hub")
# Planets: small gears on the pin between the side gears.
for i, y in enumerate((4.6, 11.4)):
    box("Planet %d" % i, [6.3, y - 1.1, 6.3], [9.7, y + 1.1, 9.7], "gear")
    box("Planet %d teeth" % i, [6.6, y - 0.7, 5.9], [9.4, y + 0.7, 10.1], "gear")
# Side gears: toothed, one on each output, each with a hub the shaft leaves through.
for side, xc in (("Left", 3.6), ("Right", 12.4)):
    ring(side + " side gear", xc, 2.0, 2.0, 4.0, 16, 1.0, lambda th: False, "gear", "gear")
    disc(side + " side gear web", xc, 1.0, 2.2, "gear")
    hx = (1.6, 3.0) if side == "Left" else (13.0, 14.4)
    box(side + " hub", [hx[0], 5.5, 5.5], [hx[1], 10.5, 10.5], "hub")
# Input side: the bevel pinion's housing and a pair of tapered gear rings, the shaft leaves at z = 16.
box("Input housing", [5.4, 5.4, 12.2], [10.6, 10.6, 14.2], "hub")
box("Input pinion", [6.0, 6.0, 10.6], [10.0, 10.0, 12.2], "gear")
box("Input pinion rim", [6.4, 6.4, 9.8], [9.6, 9.6, 10.6], "gear")
model = {"parent": "block/block", "textures": textures, "elements": els}
with open(OUT, "w", newline=chr(10)) as f:
    json.dump(model, f, indent=2)
print(OUT, len(els), "elements")
