"""Cuts the tutorial video from the recordings: the whole run from its first step to its last, with each step's words over
it, the part of the video and the step's number above them, the title over the opening and the outro's words over the end.

    python tools/tutorial/post.py --raw RAW.mp4 --shots tutorial_shots.json --offset SECONDS --out tutorial.mp4
        [--audio GAME.wav --audio-offset SECONDS]

--offset is how many seconds into the recording the first step began (record.py measures it). The words are in
captions.txt, drawn in Minecraft's own font (tools/trailer/mcfont.py). The words stand at the top of the picture, clear
of the hotbar and of the goggle readout. Nothing is cut out and nothing is sped up: the video is the build as it happens.
A .srt of the words and a description with the chapters are written beside it.

Needs ffmpeg (winget install Gyan.FFmpeg) and Pillow.
"""
import argparse
import json
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "tools" / "trailer"))

WIDTH = 1920
SCALE = 4            # screen pixels to a font pixel, for the words
LINE = 58            # the most characters on a line before the words wrap
TOP = 36             # where the words' box begins, from the top of the picture
GOLD = (255, 170, 0)
BOX = (12, 12, 15, 185)
TITLE_SECONDS = 4.0
OUTRO_AFTER = 2.0    # seconds into the last step before the outro's words come in
FADE = 0.6


def read_captions(path=HERE / "captions.txt"):
    words = {"steps": {}, "chapters": {}}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        key, _, text = line.partition(":")
        key, text = key.strip(), text.strip()
        if key.startswith("step "):
            words["steps"][key[len("step "):]] = text
        elif key.startswith("chapter "):
            words["chapters"][key[len("chapter "):]] = text
        else:
            words[key] = text
    return words


def wrap(text, width=LINE):
    lines = [""]
    for word in text.split():
        if lines[-1] and len(lines[-1]) + 1 + len(word) > width:
            lines.append(word)
        else:
            lines[-1] = (lines[-1] + " " + word).strip()
    return lines


def cards(shots, words):
    """The captions as (start, end, chapter, step number, text): a `-` step lengthens the one before."""
    out = []
    chapter = ""
    for number, shot in enumerate(shots, 1):
        name = shot["name"]
        chapter = words["chapters"].get(name, chapter)
        text = words["steps"].get(name)
        if text is None:
            sys.exit(f"captions.txt has no `step {name}:` line")
        if text == "-" and out:
            start, _, was, first, said = out[-1]
            out[-1] = (start, shot["end"], was, first, said)
        else:
            out.append((shot["start"], shot["end"], chapter, number, text))
    return out


def caption_image(chapter, number, total, text):
    from PIL import Image

    import mcfont
    head = mcfont.render(f"{chapter.upper()}   {number}/{total}", 3, GOLD)
    body = [mcfont.render(line, SCALE) for line in wrap(text)]
    pad, gap = 22, 8
    width = max([head.width] + [line.width for line in body]) + 2 * pad
    height = head.height + gap + sum(line.height + gap for line in body) + 2 * pad - gap
    image = Image.new("RGBA", (width, height), BOX)
    y = pad
    for part in [head] + body:
        image.alpha_composite(part, ((width - part.width) // 2, y))
        y += part.height + gap
    return image


def big_image(title, subtitle):
    from PIL import Image

    import mcfont
    top = mcfont.render(title, 10, GOLD)
    under = mcfont.render(subtitle, 5)
    pad, gap = 40, 26
    width = max(top.width, under.width) + 2 * pad
    image = Image.new("RGBA", (width, top.height + under.height + gap + 2 * pad), BOX)
    image.alpha_composite(top, ((width - top.width) // 2, pad))
    image.alpha_composite(under, ((width - under.width) // 2, pad + top.height + gap))
    return image


def stamp(seconds):
    ms = int(round(seconds * 1000))
    return f"{ms // 3600000:02}:{ms // 60000 % 60:02}:{ms // 1000 % 60:02},{ms % 1000:03}"


def srt(captions):
    return "".join(f"{i}\n{stamp(start)} --> {stamp(end)}\n{text}\n\n"
                   for i, (start, end, _, _, text) in enumerate(captions, 1))


def description(shots, words):
    lines = [f"{words['title']} - {words['subtitle']}", "", "Chapters:"]
    for shot in shots:
        if shot["name"] in words["chapters"]:
            at = int(shot["start"])
            lines.append(f"{at // 60}:{at % 60:02} {words['chapters'][shot['name']]}")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--raw", required=True)
    parser.add_argument("--shots", required=True)
    parser.add_argument("--offset", type=float, required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--audio")
    parser.add_argument("--audio-offset", type=float)
    args = parser.parse_args()

    import media  # tools/trailer/media.py, for where ffmpeg is
    import record as trailer_record  # tools/trailer/record.py, for which encoder it has

    words = read_captions()
    taken = json.loads(Path(args.shots).read_text(encoding="utf-8"))
    shots, total = taken["shots"], taken["total"]
    captions = cards(shots, words)
    ffmpeg = media.find_ffmpeg()
    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory() as folder:
        folder = Path(folder)
        # (image, from, to, y): the title over the opening, then each step's words, then the outro's over the end
        layers = []
        last = shots[-1]
        outro_from = min(last["start"] + OUTRO_AFTER, total)
        for start, end, chapter, number, text in captions:
            begin = max(start, TITLE_SECONDS)
            if end > begin:
                layers.append((caption_image(chapter, number, len(shots), text), begin, end, str(TOP)))
        layers.append((big_image(words["title"], words["subtitle"]), 0, TITLE_SECONDS, "(H-h)/3"))
        layers.append((big_image(words["outro"], words["outro_sub"]), outro_from, total, "H-h-190"))

        command = [ffmpeg, "-y", "-hide_banner", "-loglevel", "error", "-ss", f"{args.offset:.3f}", "-t", f"{total:.3f}",
                   "-i", args.raw]
        filters = [f"[0:v]fps=60,scale={WIDTH}:1080[v0]"]
        for index, (image, start, end, y) in enumerate(layers, 1):
            path = folder / f"{index}.png"
            image.save(path)
            command += ["-i", str(path)]
            filters.append(f"[v{index - 1}][{index}:v]overlay=(W-w)/2:{y}:enable='between(t,{start:.3f},{end - 0.001:.3f})'"
                           f"[v{index}]")
        filters.append(f"[v{len(layers)}]fade=t=in:d={FADE},fade=t=out:st={total - FADE:.3f}:d={FADE},format=yuv420p[video]")
        maps = ["-map", "[video]"]
        if args.audio and args.audio_offset is not None:
            audio_input = len(layers) + 1
            command += ["-ss", f"{args.audio_offset:.3f}", "-t", f"{total:.3f}", "-i", args.audio]
            filters.append(f"[{audio_input}:a]loudnorm=I=-16:TP=-2:LRA=11,aresample=48000,"
                           f"afade=t=out:st={total - FADE:.3f}:d={FADE}[audio]")
            maps += ["-map", "[audio]", "-c:a", "aac", "-b:a", "192k"]
        script = folder / "filters.txt"
        script.write_text(";\n".join(filters), encoding="utf-8")
        command += ["-/filter_complex", str(script), *maps, *trailer_record.encoder_args(ffmpeg), "-movflags", "+faststart",
                    "-t", f"{total:.3f}", str(out)]
        subprocess.run(command, check=True)

    out.with_suffix(".srt").write_text(srt(captions), encoding="utf-8")
    (out.parent / "description.txt").write_text(description(shots, words), encoding="utf-8")
    print(f"cut {total:.1f} s of {len(shots)} steps to {out}")


if __name__ == "__main__":
    main()
