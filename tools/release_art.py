"""Retakes every picture a release shows: the mod page gallery (Modrinth, CurseForge) and the listing art.

    python tools/release_art.py [--apply] [--sets engines,accessories,ponder] [--skip-game]

1. tools/gallery.py plays the showcase sets in a private copy (engine stills with the trailer's shader pack, and every Ponder
   page, scene by scene, in the plain game) and picks the stills tools/gallery_shots.txt names. With --apply the picks replace
   the files in docs/images; without it they stay in run/gallery/pick for a look.
2. tools/listing_art.py draws the golden listing tile (docs/images/listing_gold.png) again from the wordmark and icon.
3. Every picture docs/images/gallery.txt lists is checked: it exists and is under the sites' 2 MB. The pictures that changed are
   listed, so the git diff of docs/images is the review. CurseForge has no gallery API: upload the same set by hand (STABILITY.md).

--skip-game does steps 2 and 3 only (no window opens). The game opens a real window for several minutes: do not run it
while recording the trailer or using the screen for anything else. Run it once per release, after the gate and before the tag.
"""
import argparse
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
IMAGES = ROOT / "docs" / "images"
LIMIT = 2_000_000


def run(*command):
    print("$", " ".join(command), flush=True)
    result = subprocess.run([sys.executable, *command], cwd=ROOT)
    if result.returncode != 0:
        sys.exit(f"{command[0]} failed ({result.returncode})")


def gallery_files():
    return [line.split("\t")[0] for line in (IMAGES / "gallery.txt").read_text(encoding="utf-8").splitlines()
            if line.strip() and not line.startswith("#")]


def check():
    problems = []
    for name in gallery_files():
        picture = IMAGES / name
        if not picture.exists():
            problems.append(f"{name} is listed in docs/images/gallery.txt but missing")
        elif picture.stat().st_size >= LIMIT:
            problems.append(f"{name} is {picture.stat().st_size} bytes, over the 2 MB the sites take")
    return problems


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--apply", action="store_true", help="put the picks in docs/images")
    parser.add_argument("--sets", default="engines,accessories,ponder")
    parser.add_argument("--skip-game", action="store_true", help="only redraw the listing art and check the gallery")
    args = parser.parse_args()

    if not args.skip_game:
        run("tools/gallery.py", "--sets", args.sets, *(["--apply"] if args.apply else []))
    run("tools/listing_art.py")
    problems = check()
    changed = subprocess.run(["git", "status", "--short", "docs/images"], cwd=ROOT, capture_output=True, text=True).stdout
    print("changed pictures:\n" + (changed or "  none"))
    if problems:
        sys.exit("\n".join(problems))
    print(f"{len(gallery_files())} gallery pictures present and under 2 MB")


if __name__ == "__main__":
    main()
