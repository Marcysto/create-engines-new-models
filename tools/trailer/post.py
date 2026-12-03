"""Cuts the trailer from the recordings: the shots in the order and at the lengths of edit.txt, graded and letterboxed, a
caption under each with its chapter's name over it, a punch-in and a hit where a chapter starts, the title over the title shot,
the calls to action over the last shot, and the game's sound mixed with the music, which drops when an engine is the point of a shot.

    python tools/trailer/post.py --raw RAW.mp4 --shots trailer_shots.json --offset SECONDS --out trailer.mp4
        [--cut full|teaser|vertical] [--audio GAME.wav --audio-offset SECONDS] [--music FILE] [--no-music]
        [--thumbnail thumbnail.png]   (with --cut full: the 16:9 still; with --cut vertical: the 9:16 one for Shorts)

RAW.mp4 is the screen recording and --offset is how many seconds into it the first shot began (record.py measures that, and
the same for the recording of the game's sound, GAME.wav). The words are in tools/trailer/captions.txt and the edit in
tools/trailer/edit.txt. The music is, in order: --music, the first file in tools/trailer/music/, or a backing track that
tools/trailer/music.py makes; the hits come from sfx.py.

--cut full is the whole trailer. teaser is the `short_shots` of captions.txt, three seconds each, with no card and no fade, so
it loops: the title over the first from its first frame, a few big words over each after it, and the links and the AI
notice over the last. vertical is the 9:16 cut for Shorts, with its own edit (tools/trailer/vertical.txt): no
title card, words from the first frame, and an end piece over footage with the title, the AI notice, where to read how AI is
used (docs/AI.md) and an arrow down to the Short's related video; it loops. Every piece of an edit lasts a whole number of half bars of the music (80 beats a
minute), so the cuts fall on the beat. A .srt of the captions is written beside the video; the full cut also writes the video
description, and the vertical cut the Shorts description.

Every piece of the cut is rendered on its own, the pieces are joined, and the sound is mixed and laid under them. The stages:
plan.py (what goes in), cards.py (what is drawn), render.py (each piece), soundtrack.py (the sound), export.py (.srt,
descriptions, thumbnails).

Needs ffmpeg (winget install Gyan.FFmpeg), Pillow, numpy and scipy (for the music).
"""
import argparse
import shutil
import subprocess
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import export
from cards import card_image, pointer
from media import ffmpeg_command, find_ffmpeg
from plan import (TITLE_SHOT, Take, captions_of, load_shots, place, plan_full, plan_short, plan_vertical, read_captions,
                  read_edit, versions)
from render import render_piece
from soundtrack import mix_sound

RENDERERS = 3  # pieces rendered at once; each ffmpeg already uses several cores


def parse_arguments():
    parser = argparse.ArgumentParser(description="Cuts a trailer from a recording of the showcase run.")
    parser.add_argument("--raw", required=True, help="the screen recording")
    parser.add_argument("--shots", required=True, help="the trailer_shots.json the game wrote for it")
    parser.add_argument("--offset", type=float, required=True, help="seconds into the recording the first shot began")
    parser.add_argument("--out", required=True, help="the video to write")
    parser.add_argument("--cut", choices=("full", "teaser", "vertical"), default="full", help="which cut (default: full)")
    parser.add_argument("--audio", help="the recording of the game's sound")
    parser.add_argument("--audio-offset", type=float, default=0.0, help="seconds into --audio the first shot began")
    parser.add_argument("--music", help="a music file to use")
    parser.add_argument("--no-music", action="store_true", help="the game's sound and the hits only")
    parser.add_argument("--thumbnail", help="also write the full or vertical cut's thumbnail here")
    return parser.parse_args()


def make_cards(cut, layout, words, work):
    """Draws the cards this cut shows into `work` and returns their paths by name."""
    paths = {}

    def draw(name, line, **options):
        paths[name] = work / f"{name}.png"
        card_image(line, layout, paths[name], **options)

    subtitle = words.get("subtitle", "")
    closing = dict(footer=versions(), links=words.get("outro_links"))
    if cut == "teaser":
        # The title over the first shot, its short_caption the line under it
        first = words["short_shots"].split()[0]
        draw("title", words["short_captions"].get(first, subtitle), overlay=True)
        ending = dict(shade=165)
    elif cut == "full":
        draw("title", words["captions"].get(TITLE_SHOT, subtitle), overlay=True)
        ending = dict(shade=165)
    else:
        # A Short points at its related video (the full trailer) instead of at a description few open
        ending = dict(shade=185, docs=words["ai_docs"])
        closing["links"] = None
        paths["pointer"] = work / "pointer.png"
        pointer(words["vertical_pointer"], paths["pointer"])
    draw("end", words.get("outro_sub", ""), notice=words["outro_notice"], overlay=True, **closing, **ending)
    return paths


def join(ffmpeg, files, sound, length, out, work):
    """The rendered pieces end to end with the sound under them, encoded for upload."""
    listing = work / "pieces.txt"
    listing.write_text("".join(f"file '{f.as_posix()}'\n" for f in files), encoding="utf-8")
    command = ffmpeg_command(ffmpeg, "-f", "concat", "-safe", "0", "-i", str(listing))
    if sound:
        command += ["-i", str(sound.path), "-map", "0:v", "-map", "1:a", "-c:a", "aac", "-b:a", "256k"]
    command += ["-t", f"{length:.3f}", "-c:v", "libx264", "-preset", "slow", "-crf", "17", "-pix_fmt", "yuv420p",
                "-movflags", "+faststart", str(out.resolve())]
    out.resolve().parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(command, check=True)


def main():
    args = parse_arguments()
    ffmpeg = find_ffmpeg()
    words = read_captions()
    take = Take(str(Path(args.raw).resolve()), args.offset, args.audio, args.audio_offset)
    shots = load_shots(Path(args.shots), take)
    layout = "tall" if args.cut == "vertical" else "wide"
    if args.cut == "full":
        pieces = plan_full(shots, words, read_edit())
    elif args.cut == "vertical":
        pieces = plan_vertical(shots, words, read_edit("vertical.txt"))
    else:
        pieces = plan_short(shots, words)
    length = place(pieces)
    captions = captions_of(pieces)
    out = Path(args.out)

    work = Path(tempfile.mkdtemp(prefix="trailer_post_"))
    try:
        cards = make_cards(args.cut, layout, words, work)
        with ThreadPoolExecutor(max_workers=RENDERERS) as pool:
            files = list(pool.map(lambda job: render_piece(ffmpeg, layout, job[1], job[0], work, cards), enumerate(pieces)))
        sound = mix_sound(ffmpeg, pieces, length, work, args.audio, args.music, args.no_music)
        join(ffmpeg, files, sound, length, out, work)

        export.write_srt(out.with_suffix(".srt"), captions)
        if args.cut == "full":
            export.write_description(out.with_name("description.txt"), pieces, words)
            if args.thumbnail:
                export.thumbnail(ffmpeg, words, shots, work, Path(args.thumbnail))
        if args.cut == "vertical":
            export.write_vertical_description(out.with_name("description_vertical.txt"), words)
            if args.thumbnail:
                export.vertical_thumbnail(ffmpeg, words, shots, work, Path(args.thumbnail))
        print(f"trailer: {args.out} ({length:.1f} s, {args.cut}{', with game sound' if sound and sound.has_game else ''})")
    finally:
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    main()
