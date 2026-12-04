"""Writes models/block/differential/block.json and summing_differential/block.json: a casing with windows onto the planetary gears (top, bottom, back).

The shaft halves Create draws end exactly on the block boundary, so nothing may end there (that was the z-fighting):
flanges stop one pixel short and the shafts poke out of them.
"""
import json, os

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/create_engines/models/block/differential/block.json")
els = []


def box(name, a, b, tex, faces=None):
    els.append({"name": name, "from": a, "to": b,
                "faces": {f: {"texture": "#" + tex} for f in (faces or ["north", "south", "east", "west", "up", "down"])}})


# Casing: a lower slab, and frames around each window. Window opening is 8x8 (4..12).
def window_frame(axis, lo, hi, name):
    """Frame of four bars on the face where `axis` is lo..hi (3 deep), opening 4..12 on the other two axes."""
    def b(u0, u1, v0, v1):
        pts = {"x": None}
        return pts
    # axis 'y' only; other faces are made by the same code through remapping below
    return None


def remap(axis, p):
    x, y, z = p
    return {"y": [x, y, z], "z": [x, z, y]}[axis]


def window(axis, flip):
    """A window on the +axis side (flip mirrors to the -axis side) of the casing, in 'y' terms then remapped."""
    def m(y):
        return 16 - y if flip else y
    def bx(name, x0, x1, y0, y1, z0, z1, tex):
        a = remap(axis, [x0, min(m(y0), m(y1)), z0]); c = remap(axis, [x1, max(m(y0), m(y1)), z1])
        lo = [min(a[i], c[i]) for i in range(3)]; hi = [max(a[i], c[i]) for i in range(3)]
        box(name, lo, hi, tex)
    t = "window"
    # frame, 3 px deep (y 11..14), around the opening 4..12
    bx("Window frame W", 2, 4, 11, 14, 2, 14, "casing")
    bx("Window frame E", 12, 14, 11, 14, 2, 14, "casing")
    bx("Window frame N", 4, 12, 11, 14, 2, 4, "casing")
    bx("Window frame S", 4, 12, 11, 14, 12, 14, "casing")
    bx("Window floor", 4, 12, 11, 11.3, 4, 12, t)
    # ring gear (cast iron), carrier cross (brass), planets (steel), sun (brass); tops all at different depths
    bx("Ring W", 4.5, 5, 11.3, 12.3, 4.5, 11.5, "flange")
    bx("Ring E", 11, 11.5, 11.3, 12.3, 4.5, 11.5, "flange")
    bx("Ring N", 5, 11, 11.3, 12.3, 4.5, 5, "flange")
    bx("Ring S", 5, 11, 11.3, 12.3, 11, 11.5, "flange")
    bx("Carrier X", 5.5, 10.5, 11.3, 11.7, 7.6, 8.4, "band")
    bx("Carrier Z", 7.6, 8.4, 11.3, 11.7, 5.5, 10.5, "band")
    for i, (cx, cz) in enumerate([(6.2, 8), (9.8, 8), (8, 6.2), (8, 9.8)]):
        bx("Planet %d" % i, cx - 0.9, cx + 0.9, 11.3, 12.6, cz - 0.9, cz + 0.9, "bolt")
    bx("Sun", 6.9, 9.1, 11.3, 12.9, 6.9, 9.1, "band")


# Body: 2..14, but the window sides are carved out of it, so it is only 11 deep at each window (y 2..14 -> 5..11 core).
box("Core", [2, 5, 2], [14, 11, 14], "casing")
# Side walls the windows' frames do not cover: fill y 5..11 only; the frames carry the rest. Bottom window mirrors the top.
window("y", False)
window("y", True)
# back window (on -z): frame in z 2..5 around an opening in x and y
els_before = len(els)
window("z", True)
# the back window's casing core must reach it: core covers z 2..14 already, y 5..11, so it meets the frame at z 5 -> 2..5 is inside the frame
import sys
SUMMING = len(sys.argv) > 1 and sys.argv[1] == "summing"
if SUMMING:
    # Two crank sockets at the sides (no shaft drawn there), the output boss on the facing side.
    box("Socket A", [0, 4, 4], [2, 12, 12], "flange")
    box("Socket B", [14, 4, 4], [16, 12, 12], "flange")
    box("Output boss", [3, 3, 13], [13, 13, 15], "flange")
    textures = {"casing": "create:block/brass_casing", "band": "create_engines:block/steel",
                "flange": "create_engines:block/cast_iron", "window": "create_engines:block/black_oxide",
                "bolt": "create_engines:block/brass", "particle": "create:block/brass_casing"}
    OUT = OUT.replace("/differential/", "/summing_differential/")
else:
    # Flanges one pixel in from the block edge, with bolts in front of them, so the shaft ends (x = 0 and 16) are alone.
    for side, (x0, x1, bx0, bx1) in {"Left": (1, 2, 0.5, 1), "Right": (14, 15, 15, 15.5)}.items():
        box(side + " flange", [x0, 3, 3], [x1, 13, 13], "flange")
        for y in (4, 11):
            for z in (4, 11):
                box(side + " bolt", [bx0, y, z], [bx1, y + 1, z + 1], "bolt")
    box("Input boss", [3, 3, 14], [13, 13, 15], "flange")
    els.append  # noqa
    textures = {"casing": "create:block/andesite_casing", "band": "create_engines:block/brass",
                "flange": "create_engines:block/cast_iron", "window": "create_engines:block/black_oxide",
                "bolt": "create_engines:block/steel", "particle": "create:block/andesite_casing"}
model = {"parent": "block/block", "textures": textures, "elements": els}
with open(OUT, "w", newline=chr(10)) as f:
    json.dump(model, f, indent=2)
print(OUT, len(els), "elements")
