"""Records the tutorial video and cuts it.

    python tools/tutorial/record.py [--no-shaders] [--no-copy] [--post-only]

The same machinery as the trailer's (tools/trailer/record.py): the project is copied to a private folder beside it
(create-engines-tutorial-video), the game runs there with `-PshowcaseSet=tutorial`, and ffmpeg and a recording of the speakers
start when the game logs `Showcase tutorial ready` and stop after the turn round the engine and the parts list that follow
the last step. The game goes fullscreen at 1920x1080 for about three and a half minutes: leave the machine alone, keep other
windows off the game, the speakers on and nothing else playing.

The game runs with Iris and the trailer's shader pack, as the trailer does; --no-shaders runs it without them. The
trailer's heavier crank is not used: the engine behaves as it does for a player. The sound is half the lesson, so the run
stops before it starts if this Python cannot record the speakers (pip install soundcard numpy Pillow).

The result is run/tutorial/tutorial.mp4, with a .srt of its words, a video description and a thumbnail, and the raw
recordings beside them. --post-only cuts the last recordings again (after a change to captions.txt) without playing the
game. A step that went wrong in the game is listed at the end: look into it before the video is used.
"""
import argparse
import importlib.util
import json
import shutil
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "tools" / "trailer"))
import record as trailer  # noqa: E402  (tools/trailer/record.py)

OUT = ROOT / "run" / "tutorial"
FRAMES = "tutorial_frames"


def problems(run_dir):
    """The game's complaints about steps that did not do what they say, from its log."""
    log = trailer.PRIVATE / run_dir / "logs" / "latest.log"
    if not log.is_file():
        return []
    return [line.strip() for line in log.read_text(encoding="utf-8", errors="replace").splitlines()
            if "Showcase tutorial step" in line and "went wrong" in line]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--no-shaders", action="store_true", help="run the game without Iris and the shader pack")
    parser.add_argument("--no-copy", action="store_true", help="run in the private copy as it is")
    parser.add_argument("--post-only", action="store_true")
    args = parser.parse_args()

    raw = OUT / "raw.mp4"
    sound = OUT / "game.wav"
    meta = OUT / "meta.json"
    wrong = []
    if not args.post_only:
        missing = [name for name in ("soundcard", "numpy", "PIL") if importlib.util.find_spec(name) is None]
        if missing:
            sys.exit(f"{sys.executable} lacks {', '.join(missing)}: the video would have no sound or no words. "
                     "pip install soundcard numpy Pillow, or run this with a Python that has them.")
        trailer.PRIVATE = ROOT.parent / (ROOT.name + "-tutorial-video")
        if not args.no_copy:
            trailer.sync()
        task, run_dir = ("runShowcase", "run/showcase") if args.no_shaders else ("runShowcaseShaders", "run/showcase-shaders")
        # Recorded in a folder of its own and moved over the last take only when it has worked
        shutil.rmtree(trailer.PRIVATE / run_dir / FRAMES, ignore_errors=True)  # no frames of an earlier run
        new = OUT / "new"
        shutil.rmtree(new, ignore_errors=True)
        new.mkdir(parents=True)
        offset, audio_offset = trailer.record(trailer.find_ffmpeg(), new / raw.name, new / sound.name, task, run_dir,
                                              name="tutorial", config=lambda run: None)
        (new / meta.name).write_text(json.dumps({"offset": offset, "audio_offset": audio_offset}), encoding="utf-8")
        sound.unlink(missing_ok=True)  # a take with no sound must not be cut with the last take's
        # The opening turn as the game saved it, frame by frame, after the screen recording had stopped
        shutil.copytree(trailer.PRIVATE / run_dir / FRAMES, new / FRAMES)
        shutil.rmtree(OUT / FRAMES, ignore_errors=True)
        for made in new.iterdir():
            made.replace(OUT / made.name)
        new.rmdir()
        wrong = problems(run_dir)
    saved = json.loads(meta.read_text(encoding="utf-8"))

    command = [sys.executable, str(HERE / "post.py"), "--raw", str(raw), "--shots", str(OUT / "tutorial_shots.json"),
               "--offset", f"{saved['offset']:.3f}", "--opening-frames", str(OUT / FRAMES),
               "--out", str(OUT / "tutorial.mp4")]
    if sound.is_file() and saved.get("audio_offset") is not None:
        command += ["--audio", str(sound), "--audio-offset", f"{saved['audio_offset']:.3f}"]
    subprocess.run(command, check=True)
    if wrong:
        sys.exit("steps went wrong in the game, so the video shows it wrong:\n" + "\n".join(wrong))


if __name__ == "__main__":
    main()
