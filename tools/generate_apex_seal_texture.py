"""Flat item texture for the wear mode's apex seals: a Wankel rotor's three tip seals, laid out as the corners of a triangle.

Standalone on purpose, like generate_wear_textures.py: generate_textures.py rewrites every texture when it runs, and this one is new. Run
from the repo root with the pure-Python build (C:/Python315/python.exe) so the PNG bytes match the rest:

    C:/Python315/python.exe tools/generate_apex_seal_texture.py
"""
import os
import struct
import zlib

from handmade import may_write

ROOT = "src/main/resources/assets/create_engines/textures/item"


def ramp(*codes):
    return [tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for code in codes]


# The colours of Create's own parts, dark to light: the steel of its propeller and whisk (b to h, and w for the glint)
# and the brass of its precision mechanism (B to G)
COLOURS = {".": (0, 0, 0, 0)}
COLOURS.update(zip("bfghw", ramp("353535", "878787", "b0b0b0", "d7d7d7", "ffffff")))
COLOURS.update(zip("BDEFG", ramp("76462d", "b57849", "d3a155", "fbcc68", "ffeb94")))

# Hand-placed: the three seals bowed round a triangle, as a rotor holds them, with a brass corner piece at each tip
APEX_SEALS = (
    "................",
    "......BBBB......",
    "......BGFB......",
    "......BEDB......",
    ".....bbBBbb.....",
    "....bwhbbhgb....",
    "....bwhb.bgfb...",
    "...bwhb..bgfb...",
    "...bwhb...bgfb..",
    "..bwhb....bgfb..",
    ".BBbbb....bbbBB.",
    "BGFBbbbbbbbbBGFB",
    "BEDBwwhhhhggBEDB",
    "BBBBhggggfffBBBB",
    "....bbbbbbbb....",
    "................",
)


def write_png(name, rows):
    raw = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in rows)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    path = os.path.join(ROOT, name + ".png")
    if not may_write(path):
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as fh:
        fh.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)) +
                 chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    print("wrote", name)


def seals():
    return [[COLOURS[c] for c in row] for row in APEX_SEALS]


write_png("apex_seals", seals())
