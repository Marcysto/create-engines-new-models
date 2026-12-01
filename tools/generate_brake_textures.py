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


def ramp(*codes):
    return [tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) for code in codes]


# Dark to light: Create's iron, and its brass
IRON = ramp("1a1f22", "2a3136", "3c4c52", "4f5f66", "63777e", "7a8f96", "93a7ad", "b0c0c4")
BRASS = ramp("592424", "724731", "9e6947", "af794f", "bf8e55", "c79758", "cea05a", "d7aa5e", "e4b763", "eec168")

# Iron: k outline, h lit, m mid, s shade. Brass: K outline, H lit, M mid, S shade
COLOURS = {".": (0, 0, 0, 0),
           "k": IRON[1] + (255,), "h": IRON[7] + (255,), "m": IRON[5] + (255,), "s": IRON[3] + (255,),
           "K": BRASS[1] + (255,), "H": BRASS[9] + (255,), "M": BRASS[6] + (255,), "S": BRASS[3] + (255,)}

# Hand-placed: a rocker arm lying corner to corner on its brass pivot, the pad for the valve at the top right and the
# foot that is pushed at the bottom left
ROCKER = (
    "................",
    "................",
    "..........kkkk..",
    ".........khhhhk.",
    "........khhmmmk.",
    "......KKKhmmssk.",
    ".....KHHHKmsskk.",
    "....KHHHHHKkk...",
    "....KHHkkMMK....",
    "....KHkhmkMK....",
    "...kKMkmskSK....",
    "..khmKMkkSK.....",
    ".khmmsKKKK......",
    ".khmsk..........",
    ".kmssk..........",
    "..kkk...........",
)

# Hand-placed: the round plate seen face on, its spindle running corner to corner through it, and a brass lever on top
BUTTERFLY = (
    "................",
    "............KK..",
    "...........KHHK.",
    ".....kkkkkkkKHMK",
    "...kkhhmmmkhmKSK",
    "...khhmmmkhmk.K.",
    "..khhmmmkhmksk..",
    "..khmmmkhmkssk..",
    "..kmmmkhmksssk..",
    "..kmmkhmkssssk..",
    "..kmkhmksssssk..",
    "...khmksssssk...",
    "..khmkssssskk...",
    ".khmkkkkkkk.....",
    ".kmk............",
    "..k.............",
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
