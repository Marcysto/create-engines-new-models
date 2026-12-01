"""Cuts the tutorial video from the recordings: an opening turn round the finished engine with the title, the list of parts,
then the run from its first step to its last, with each step's words over it, the part of the video and the step's number
above them, and the outro's words over the end. A thumbnail is made from the opening's picture. There are two cuts of the
same length: the wide one, and a vertical one (9:16) that keeps a square of the picture's middle over a blurred copy of it,
with the words above, and moves the square right while a goggle readout is up.

    python tools/tutorial/post.py --raw RAW.mp4 --shots tutorial_shots.json --offset SECONDS --out tutorial.mp4
        --opening-frames FOLDER
        [--audio GAME.wav --audio-offset SECONDS]

The vertical cut is written beside --out, as NAME_vertical.mp4.

--offset is how many seconds into the recording the first step began (record.py measures it). The words are in
captions.txt, drawn in Minecraft's own font (tools/trailer/mcfont.py). The words stand at the top of the picture, clear
of the hotbar and of the goggle readout. Nothing is sped up and the only thing cut out is the still look at the empty pad
before the first block: the video is the build as it happens.
A .srt of the words, a description with the chapters and thumbnail.jpg are written beside it.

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
TITLE_SECONDS = 3.0  # seconds of the first step's still look that are cut, to make way for the opening
OPENING_SECONDS = 4.5
PARTS_SECONDS = 6.5
OPENING_SKIP = 0.5   # into each recorded piece, past the jump to it
JOIN = 0.3           # the dip between one piece and the next
THUMBNAIL = (1280, 720)
THUMBNAIL_AT = 0.55  # how far through the recorded turn the thumbnail's picture is taken
THUMBNAIL_CROP = 0.8  # the middle share of that picture kept, so the engine fills more of the thumbnail
THUMBNAIL_SCALE = 9   # screen pixels to a font pixel in the thumbnail's title
LAST_WORDS = 6.0     # seconds into the last step at which its caption goes
OUTRO_AFTER = 7.5    # seconds into the last step before the outro's words come in, after a moment with no words
FADE = 0.6

TALL = (1080, 1920)
TALL_TOP = 400       # where the square of the picture begins in the vertical cut
TALL_LINE = 40       # the most characters on a line of the vertical cut's words
SQUARE_X = 420       # where the square is taken from the 1920 wide picture: its middle
# And further right while a goggle readout is up, which stands right of the crosshair: far enough for the whole of each
READOUTS = {"running": 840, "boost": 560, "maf_reading": 690}
PAN = 0.8            # seconds the square takes to move there, and back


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
    """The captions as (start, end, chapter, caption number, text): a `-` step lengthens the one before."""
    out = []
    chapter = ""
    for shot in shots:
        name = shot["name"]
        chapter = words["chapters"].get(name, chapter)
        text = words["steps"].get(name)
        if text is None:
            sys.exit(f"captions.txt has no `step {name}:` line")
        if text == "(none)":
            continue
        if text == "-" and out:
            start, _, was, first, said = out[-1]
            out[-1] = (start, shot["end"], was, first, said)
        else:
            out.append((shot["start"], shot["end"], chapter, len(out) + 1, text))
    return out


def caption_image(chapter, number, total, text, characters=LINE):
    from PIL import Image

    import mcfont
    head = mcfont.render(f"{chapter.upper()}   {number}/{total}", 3, GOLD)
    body = [mcfont.render(line, SCALE) for line in wrap(text, characters)]
    pad, gap = 22, 8
    width = max([head.width] + [line.width for line in body]) + 2 * pad
    height = head.height + gap + sum(line.height + gap for line in body) + 2 * pad - gap
    image = Image.new("RGBA", (width, height), BOX)
    y = pad
    for part in [head] + body:
        image.alpha_composite(part, ((width - part.width) // 2, y))
        y += part.height + gap
    return image


def big_image(title, subtitle, scale=10, characters=None):
    """The title large with the smaller words under it; {characters} wraps the title to that many on a line."""
    from PIL import Image

    import mcfont
    tops = [mcfont.render(line, scale, GOLD) for line in (wrap(title, characters) if characters else [title])]
    under = mcfont.render(subtitle, scale // 2)
    pad, gap = 40, 26
    width = max([under.width] + [top.width for top in tops]) + 2 * pad
    height = sum(top.height + gap for top in tops) + under.height + 2 * pad
    image = Image.new("RGBA", (width, height), BOX)
    y = pad
    for part in tops + [under]:
        image.alpha_composite(part, ((width - part.width) // 2, y))
        y += part.height + gap
    return image


def thumbnail(ffmpeg, raw, at, words, out):
    """The picture {at} seconds into the recording, closer in on its middle, with the title large across the bottom."""
    from PIL import Image

    with tempfile.TemporaryDirectory() as folder:
        still = Path(folder) / "still.png"
        subprocess.run([ffmpeg, "-y", "-hide_banner", "-loglevel", "error", "-ss", f"{at:.3f}", "-i", raw,
                        "-frames:v", "1", str(still)], check=True)
        image = Image.open(still).convert("RGBA")
    width, height = (round(side * THUMBNAIL_CROP) for side in image.size)
    left, top = (image.width - width) // 2, (image.height - height) // 2
    image = image.crop((left, top, left + width, top + height)).resize(THUMBNAIL, Image.LANCZOS)
    words_image = big_image(words["title"], words["outro_sub"], THUMBNAIL_SCALE)
    image.alpha_composite(words_image, ((image.width - words_image.width) // 2, image.height - words_image.height - 24))
    # JPEG: a video site's thumbnail has to be under 2 MB
    image.convert("RGB").save(out, quality=90)


def stamp(seconds):
    ms = int(round(seconds * 1000))
    return f"{ms // 3600000:02}:{ms // 60000 % 60:02}:{ms // 1000 % 60:02},{ms % 1000:03}"


def srt(captions):
    return "".join(f"{i}\n{stamp(start)} --> {stamp(end)}\n{text}\n\n"
                   for i, (start, end, _, _, text) in enumerate(captions, 1))


def description(shots, words, shift):
    lines = [f"{words['title']} - {words['subtitle']}", "", "Chapters:"]
    for shot in shots:
        if shot["name"] in words["chapters"]:
            # The first chapter takes in the opening: a video site wants the list to start at 0:00
            at = int(shot["start"] + shift) if shot["start"] > TITLE_SECONDS else 0
            lines.append(f"{at // 60}:{at % 60:02} {words['chapters'][shot['name']]}")
    return "\n".join(lines) + "\n"


def square_x(shots):
    """Where the vertical cut's square is taken from, as an ffmpeg expression in the run's time."""
    moves = [f"+{READOUTS[shot['name']] - SQUARE_X}*clip((t-{shot['start']:.3f})/{PAN},0,1)"
             f"*clip(({shot['end']:.3f}-t)/{PAN},0,1)" for shot in shots if shot["name"] in READOUTS]
    return str(SQUARE_X) + "".join(moves)


def picture(source, name, tall, x=str(SQUARE_X)):
    """The filters that make {name} from the recording's stream {source}: as it is, or as the vertical cut shows it."""
    shape = f"fps=60,scale={WIDTH}:1080,setsar=1"
    if not tall:
        return [f"[{source}]{shape}[{name}]"]
    width, height = TALL
    small = f"{width // 4}:{height // 4}"
    return [f"[{source}]{shape},split[{name}_all][{name}_mid]",
            f"[{name}_all]scale={small}:force_original_aspect_ratio=increase,crop={small},boxblur=6,"
            f"scale={width}:{height},eq=brightness=-0.18,setsar=1[{name}_back]",
            f"[{name}_mid]crop={width}:{width}:x='{x}':y=0[{name}_square]",
            f"[{name}_back][{name}_square]overlay=0:{TALL_TOP}[{name}]"]


def shift():
    """How much later everything in the run comes out than it was recorded."""
    return OPENING_SECONDS + PARTS_SECONDS - TITLE_SECONDS


def words_end(last, end):
    """When a caption goes: the last one before the run ends, which leaves a moment before the outro's words."""
    return min(end, last["start"] + LAST_WORDS)


def cut(ffmpeg, args, words, taken, out, tall):
    """Writes one cut to {out} and returns its length."""
    import record as trailer_record  # tools/trailer/record.py, for which encoder it has

    shots, total = taken["shots"], taken["total"]
    # The pieces recorded after the run that the video begins with, as (where in the recording, how long)
    pieces = [(taken["opening"]["start"] + OPENING_SKIP, OPENING_SECONDS),
              (taken["parts_narrow" if tall else "parts"]["start"] + OPENING_SKIP, PARTS_SECONDS)]
    length = total + shift()
    captions = cards(shots, words)
    bottom = TALL_TOP + TALL[0]  # of the picture, in the vertical cut

    with tempfile.TemporaryDirectory() as folder:
        folder = Path(folder)
        # (image, from, to, y), in the run's own time: each step's words, then the outro's over the end
        layers = []
        last = shots[-1]
        for start, end, chapter, number, text in captions:
            begin, end = max(start, TITLE_SECONDS), words_end(last, end)
            if end > begin:
                image = caption_image(chapter, number, len(captions), text, TALL_LINE if tall else LINE)
                layers.append((image, begin, end, f"{TALL_TOP - 20}-h" if tall else str(TOP)))
        outro = (big_image(words["outro"], words["outro_sub"], 8, 18) if tall
                 else big_image(words["outro"], words["outro_sub"]))
        layers.append((outro, min(last["start"] + OUTRO_AFTER, total), total, f"{bottom - 60}-h" if tall else "H-h-190"))

        # Input 0 is the run, 1 and 2 the pieces ahead of it from the same recording, 3 the title, 4 onwards the other words
        command = [ffmpeg, "-y", "-hide_banner", "-loglevel", "error",
                   "-ss", f"{args.offset:.3f}", "-t", f"{total:.3f}", "-i", args.raw]
        # The opening's picture is the frames the game saved, which move evenly
        command += ["-framerate", "60", "-start_number", str(round(OPENING_SKIP * 60)), "-t", f"{OPENING_SECONDS:.3f}",
                    "-i", str(Path(args.opening_frames) / "%04d.png")]
        at, seconds = pieces[1]
        command += ["-ss", f"{args.offset + at:.3f}", "-t", f"{seconds:.3f}", "-i", args.raw]
        title = folder / "title.png"
        big_image(words["title"], words["subtitle"], 8 if tall else 10).save(title)
        command += ["-i", str(title)]
        title_y = f"{bottom - 60}-h" if tall else "H-h-110"
        turn = "[1:v]scale=out_color_matrix=bt709:out_range=tv,format=yuv420p[turn]"
        filters = [turn] + picture("turn", "o0", tall) + [
            f"[o0][3:v]overlay=(W-w)/2:{title_y}[o1]",
            f"[o1]fade=t=in:d={FADE},fade=t=out:st={OPENING_SECONDS - JOIN:.3f}:d={JOIN}[opening]"]
        filters += picture("2:v", "p0", tall)
        filters.append(f"[p0]fade=t=in:d={JOIN},fade=t=out:st={PARTS_SECONDS - JOIN:.3f}:d={JOIN}[parts]")
        filters += picture("0:v", "v0", tall, square_x(shots))
        for index, (image, start, end, y) in enumerate(layers, 1):
            path = folder / f"{index}.png"
            image.save(path)
            command += ["-i", str(path)]
            filters.append(f"[v{index - 1}][{index + 3}:v]overlay=(W-w)/2:{y}:"
                           f"enable='between(t,{start:.3f},{end - 0.001:.3f})'[v{index}]")
        filters.append(f"[v{len(layers)}]trim=start={TITLE_SECONDS},setpts=PTS-STARTPTS,fade=t=in:d={JOIN}[run]")
        filters.append("[opening][parts][run]concat=n=3:v=1:a=0,"
                       f"fade=t=out:st={length - FADE:.3f}:d={FADE},format=yuv420p[video]")
        maps = ["-map", "[video]"]
        if args.audio and args.audio_offset is not None:
            first = len(layers) + 4
            command += ["-ss", f"{args.audio_offset:.3f}", "-t", f"{total:.3f}", "-i", args.audio]
            for at, seconds in pieces:
                command += ["-ss", f"{args.audio_offset + at:.3f}", "-t", f"{seconds:.3f}", "-i", args.audio]
            filters.append(f"[{first + 1}:a]afade=t=out:st={OPENING_SECONDS - JOIN:.3f}:d={JOIN}[sound_opening]")
            filters.append(f"[{first + 2}:a]afade=t=in:d={JOIN},afade=t=out:st={PARTS_SECONDS - JOIN:.3f}:d={JOIN}[sound_parts]")
            filters.append(f"[{first}:a]atrim=start={TITLE_SECONDS},asetpts=PTS-STARTPTS,afade=t=in:d={JOIN}[sound_run]")
            filters.append("[sound_opening][sound_parts][sound_run]concat=n=3:v=0:a=1,loudnorm=I=-16:TP=-2:LRA=11,"
                           f"aresample=48000,afade=t=out:st={length - FADE:.3f}:d={FADE}[audio]")
            maps += ["-map", "[audio]", "-c:a", "aac", "-b:a", "192k"]
        script = folder / "filters.txt"
        script.write_text(";\n".join(filters), encoding="utf-8")
        command += ["-/filter_complex", str(script), *maps, *trailer_record.encoder_args(ffmpeg), "-movflags", "+faststart",
                    "-t", f"{length:.3f}", str(out)]
        subprocess.run(command, check=True)
    return length


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--raw", required=True)
    parser.add_argument("--shots", required=True)
    parser.add_argument("--offset", type=float, required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--opening-frames", required=True)
    parser.add_argument("--audio")
    parser.add_argument("--audio-offset", type=float)
    args = parser.parse_args()

    import media  # tools/trailer/media.py, for where ffmpeg is

    words = read_captions()
    taken = json.loads(Path(args.shots).read_text(encoding="utf-8"))
    shots = taken["shots"]
    if any(piece not in taken for piece in ("opening", "parts", "parts_narrow")):
        sys.exit(f"{args.shots} is from a recording with no opening turn or parts lists: record again")
    if not (Path(args.opening_frames) / f"{round((OPENING_SKIP + OPENING_SECONDS) * 60) - 1:04d}.png").is_file():
        sys.exit(f"{args.opening_frames} does not hold the opening's frames: record again")
    ffmpeg = media.find_ffmpeg()
    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    for path, tall in ((out, False), (out.with_name(f"{out.stem}_vertical{out.suffix}"), True)):
        length = cut(ffmpeg, args, words, taken, path, tall)
        print(f"cut {length:.1f} s of {len(shots)} steps to {path}")

    captions = cards(shots, words)
    timed = [(max(start, TITLE_SECONDS) + shift(), words_end(shots[-1], end) + shift(), chapter, number, text)
             for start, end, chapter, number, text in captions]
    turn = taken["opening"]
    thumbnail(ffmpeg, args.raw, args.offset + turn["start"] + THUMBNAIL_AT * (turn["end"] - turn["start"]), words,
              out.parent / "thumbnail.jpg")
    out.with_suffix(".srt").write_text(srt(timed), encoding="utf-8")
    (out.parent / "description.txt").write_text(description(shots, words, shift()), encoding="utf-8")


if __name__ == "__main__":
    main()
