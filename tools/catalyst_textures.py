"""Worn plates for the Catalyst Section, derived from copper_panel.png so they follow it if it is redrawn.

Wear 1 darkens the copper a little and spots it; wear 2 grows verdigris over most of it; wear 3 is spent: dull grey-green
and sooty. Deterministic (a fixed hash picks the spots), so running it twice changes nothing.

    python tools/catalyst_textures.py
"""
from pathlib import Path

from PIL import Image

TEX = Path(__file__).resolve().parent.parent / "src/main/resources/assets/create_engines/textures/block"
VERDIGRIS = (96, 150, 128)
SPENT = (92, 98, 90)
SOOT = (40, 36, 34)


def spot(x, y, salt):
    return ((x * 73856093) ^ (y * 19349663) ^ (salt * 83492791)) % 100


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def worn(base, level):
    out = base.copy()
    px = out.load()
    for y in range(base.height):
        for x in range(base.width):
            r, g, b, a = px[x, y]
            c = (r, g, b)
            roll = spot(x, y, level)
            if level == 1:
                c = mix(c, SOOT, 0.12 + (0.18 if roll < 18 else 0))
            elif level == 2:
                c = mix(c, SOOT, 0.15)
                if roll < 55:
                    c = mix(c, VERDIGRIS, 0.65)
            else:
                c = mix(c, SPENT, 0.75)
                if roll < 30:
                    c = mix(c, SOOT, 0.5)
            px[x, y] = (*c, a)
    return out


def main():
    base = Image.open(TEX / "copper_panel.png").convert("RGBA")
    for level in (1, 2, 3):
        worn(base, level).save(TEX / f"catalyst_panel_{level}.png")
        print("catalyst_panel_%d.png" % level)


if __name__ == "__main__":
    main()
