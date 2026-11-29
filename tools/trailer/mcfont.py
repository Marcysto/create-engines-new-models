"""Draws text in Minecraft's own font, from the game's font bitmap, so the trailer's words look like the game's.

The glyph sheet (textures/font/ascii.png) and the character table (font/include/default.json) are read from the Minecraft
resources jar that the Gradle build already unpacked (build/moddev/artifacts/*client-extra*.jar). Only the plain ASCII glyphs
are drawn; anything else is skipped with a warning. A glyph's width is its rightmost lit column, and the advance one more
than that, as the game works it out; a space advances four.
"""
import json
import sys
import zipfile
from functools import lru_cache

from PIL import Image

from media import ROOT

SHEET = "assets/minecraft/textures/font/ascii.png"
TABLE = "assets/minecraft/font/include/default.json"


def _find_jar():
    jars = sorted((ROOT / "build" / "moddev" / "artifacts").glob("*client-extra*.jar"), key=lambda p: p.stat().st_mtime)
    if not jars:
        sys.exit("no Minecraft resources jar under build/moddev/artifacts: run a Gradle build once (./gradlew classes)")
    return jars[-1]


@lru_cache(maxsize=None)
def _load():
    """Maps each character to (image, advance): the glyph cropped to its width, and how far the pen moves."""
    with zipfile.ZipFile(_find_jar()) as jar:
        table = json.loads(jar.read(TABLE).decode("utf-8"))
        with jar.open(SHEET) as handle:
            sheet = Image.open(handle).convert("RGBA")
            sheet.load()
    rows = next(p["chars"] for p in table["providers"] if p.get("file", "").endswith("font/ascii.png"))
    cell_w = sheet.width // len(rows[0])
    cell_h = sheet.height // len(rows)
    glyphs = {}
    for row, line in enumerate(rows):
        for col, char in enumerate(line):
            if char in ("\u0000", " "):
                continue
            cell = sheet.crop((col * cell_w, row * cell_h, (col + 1) * cell_w, (row + 1) * cell_h))
            lit = cell.getchannel("A").getbbox()
            glyphs[char] = (cell, (lit[2] if lit else 0) + 1)
    glyphs[" "] = (None, 4)
    return glyphs


def width(text):
    glyphs = _load()
    return sum(glyphs[c][1] for c in text if c in glyphs)


def _stamp(base, cell, color, at):
    """Draws a glyph's shape in one colour."""
    clear = Image.new("RGBA", cell.size, (0, 0, 0, 0))
    base.alpha_composite(Image.composite(Image.new("RGBA", cell.size, color), clear, cell.getchannel("A")), at)


def render(text, scale=4, color=(255, 255, 255), shadow=True):
    """Returns an RGBA image of the text, enlarged by an integer scale with hard pixels. `shadow` draws the game's dark copy one
    pixel down and right."""
    glyphs = _load()
    unknown = sorted({c for c in text if c not in glyphs})
    if unknown:
        print(f"mcfont: no glyph for {unknown} in {text!r}", file=sys.stderr)
    w, h = width(text) + 1, 9  # one extra pixel each way for the shadow
    base = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    dark = (color[0] // 4, color[1] // 4, color[2] // 4, 255)
    x = 0
    for char in text:
        if char not in glyphs:
            continue
        cell, advance = glyphs[char]
        if cell is not None:
            if shadow:
                _stamp(base, cell, dark, (x + 1, 1))
            _stamp(base, cell, color + (255,), (x, 0))
        x += advance
    return base.resize((w * scale, h * scale), Image.NEAREST)


if __name__ == "__main__":
    render(" ".join(sys.argv[2:]) or "Create: Engine Engineer", 6).save(sys.argv[1])
