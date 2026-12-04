"""Writes the dull ember texture a hot exhaust pipe glows with (2.8): the kindled heat texture, darkened and pulled
toward red, same animation. Run: python tools/generate_ember.py"""
import os
import shutil
from PIL import Image

BLOCK = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "create_engines", "textures", "block")


def main():
    image = Image.open(os.path.join(BLOCK, "heat_kindled.png")).convert("RGBA")
    pixels = image.load()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = pixels[x, y]
            pixels[x, y] = (int(r * 0.62), int(g * 0.34), int(b * 0.5), a)
    image.save(os.path.join(BLOCK, "exhaust_ember.png"))
    shutil.copyfile(os.path.join(BLOCK, "heat_kindled.png.mcmeta"), os.path.join(BLOCK, "exhaust_ember.png.mcmeta"))


if __name__ == "__main__":
    main()
