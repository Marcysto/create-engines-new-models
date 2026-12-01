"""Flat item textures for the parts the brakes are made from: the Brake Rocker and the Butterfly Valve.

Standalone on purpose, like generate_wear_textures.py: generate_textures.py rewrites every texture when it runs, and these two
are new. Run from the repo root with the pure-Python build (C:/Python315/python.exe) so the PNG bytes match the rest:

    C:/Python315/python.exe tools/generate_brake_textures.py
"""
import os
import struct
import zlib

from handmade import may_write

ROOT = "src/main/resources/assets/create_engines/textures/item"


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# The colours of Create's own parts, dark to light: the steel of its propeller and whisk (a to h, and w for the glint)
# and the brass of its precision mechanism (A to H)
COLOURS = {".": (0, 0, 0, 0)}
COLOURS.update(zip("abcdefghw", map(rgb, ("2c323a", "353535", "484a4a", "5c6060", "6a6c6c", "878787", "b0b0b0",
                                          "d7d7d7", "ffffff"))))
COLOURS.update(zip("ABCDEFGH", map(rgb, ("602f24", "76462d", "995a3d", "b57849", "d3a155", "fbcc68", "ffeb94",
                                         "fff9c7"))))

# Hand-placed: a rocker arm from the side. The adjusting screw stands through its left end under a brass head, it turns
# on the brass pivot in the middle, and its right end curves down to the foot that presses the valve
ROCKER = (
    "................",
    "................",
    ".AAAAA..........",
    ".AGFDA..........",
    ".AAAAA..........",
    "...hc..dddd.....",
    ".dddddddwwwdd...",
    ".dwwwwwAAAwwwdd.",
    ".dhhhhAGHEAhhhwd",
    ".bgggfAHbDAggghd",
    "..bbbbAEDBAbfggb",
    "...hc.bAAAb.beeb",
    "...hc..bbb..bffb",
    "...bb........bb.",
    "................",
    "................",
)

# Hand-placed: a butterfly valve seen down its pipe. A steel ring, the brass plate turned part open inside it, and the
# spindle through both with its lever across the top
BUTTERFLY = (
    "................",
    "......bbbbbbbb..",
    "......bwhhggffb.",
    "....ddbbbbbbbb..",
    "...dhhhheggfc...",
    "..dhhaDheBaffc..",
    "..dhaDGheCBafc..",
    ".dhhaDGheCBaeeb.",
    ".dhaaDFheCBaaeb.",
    ".dgaaDFheCBaadb.",
    ".dggaDFheCBaddb.",
    "..dgaDFheCBadb..",
    "..dffaDheBaddb..",
    "...cffehedddb...",
    "....ccehedbb....",
    "......bgeb......",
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


def placed(art):
    assert len(art) == 16 and all(len(row) == 16 for row in art), "an item is 16 by 16"
    return [[COLOURS[c] for c in row] for row in art]


write_png("brake_rocker", placed(ROCKER))
write_png("butterfly_valve", placed(BUTTERFLY))
