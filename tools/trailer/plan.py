"""What goes into a cut, before anything is drawn: the words of captions.txt, the edits of edit.txt and vertical.txt, the shots
of the recording (and its pickups), and from those the pieces of the cut in order, each with its place, mix and caption.
"""
import json
import sys
from dataclasses import dataclass, replace
from pathlib import Path
from typing import Optional

from media import HERE, ROOT

BAR = 3.0  # seconds of one bar at the music's tempo (music.py: 80 beats a minute)
HALF_BAR = BAR / 2  # every piece of an edit is a whole number of these, so the cuts fall on the beat
TITLE_SHOT = "title_sequence"  # the shot the title lies over
END_OVER = 5.0  # seconds before the full cut's end that its end card comes in over the last shot
SHORT_SHOT = BAR  # seconds of each teaser shot
SHORT_LAST = BAR * 1.5  # the teaser's last shot, which the links and the AI notice come in over
SHORT_END_AT = HALF_BAR  # when they come in, after the last shot's own words


# ---------------------------------------------------------------------------------------------------------------- the words

def read_captions():
    """captions.txt as a dict; its `caption`, `short_caption` and `chapter` lines are gathered by shot under "captions",
    "short_captions" and "chapters"."""
    words = {"captions": {}, "short_captions": {}, "chapters": {}}
    grouped = (("caption ", "captions"), ("short_caption ", "short_captions"), ("chapter ", "chapters"))
    for line in (HERE / "captions.txt").read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        key, _, text = line.partition(":")
        key, text = key.strip(), text.strip()
        for prefix, group in grouped:
            if key.startswith(prefix):
                words[group][key[len(prefix):]] = text
                break
        else:
            words[key] = text
    return words


def versions():
    """The line on the end card, from gradle.properties: the mod, Minecraft, NeoForge and Create versions."""
    props = {}
    for line in (ROOT / "gradle.properties").read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.startswith("#"):
            key, _, value = line.partition("=")
            props[key.strip()] = value.strip()
    create = props.get("create_version", "").split("-")[0]
    return f"v{props.get('mod_version', '?')}  |  Minecraft {props.get('minecraft_version', '?')}  |  NeoForge  |  Create {create}"


# ---------------------------------------------------------------------------------------------------------------- the edits

@dataclass(frozen=True)
class EditLine:
    """One line of edit.txt or vertical.txt (each file says what its options do)."""
    name: str
    dur: float
    words: Optional[str] = None
    at: Optional[float] = None
    speed: float = 1.0
    lift: float = 0.0
    x: float = 0.5
    zoom: float = 1.0
    engine: bool = False
    quiet: bool = False
    cold: bool = False
    fit: bool = False
    punch: bool = False
    end: bool = False

    @property
    def mix(self):
        return "cold" if self.cold else "engine" if self.engine else "music"


# The options each file takes: those with a value, and the bare flags
EDIT_OPTIONS = {
    "edit.txt": (("at", "speed", "lift"), ("engine", "quiet", "cold", "end")),
    "vertical.txt": (("at", "speed", "lift", "x", "zoom"), ("fit", "punch", "engine", "cold", "end")),
}
OPTION_RANGES = {"lift": (0, 1), "x": (0, 1), "zoom": (1, 3)}


def read_edit(file="edit.txt"):
    """The lines of an edit: shot, seconds, its options, and for the vertical cut the words after a `|`."""
    numbers, flags = EDIT_OPTIONS[file]
    lines = []
    for number, line in enumerate((HERE / file).read_text(encoding="utf-8").splitlines(), 1):
        line = line.split("#", 1)[0].strip()
        if not line:
            continue
        line, _, said = line.partition("|")
        name, seconds, *options = line.split()
        chosen = {}
        for option in options:
            key, _, value = option.partition("=")
            if key in numbers and value:
                chosen[key] = float(value)
            elif key in flags and not value:
                chosen[key] = True
            else:
                sys.exit(f"{file} line {number}: unknown option {option!r}")
        entry = EditLine(name, float(seconds), words=said.strip() or None, **chosen)
        half_bars = entry.dur / HALF_BAR
        if abs(half_bars - round(half_bars)) > 1e-6:
            sys.exit(f"{file} line {number}: {seconds} s is not a whole number of half bars ({HALF_BAR} s)")
        for key, (low, high) in OPTION_RANGES.items():
            value = getattr(entry, key)
            if not low <= value <= high:
                sys.exit(f"{file} line {number}: {key}={value} is not between {low} and {high}")
        lines.append(entry)
    return lines


# ---------------------------------------------------------------------------------------------------------------- the shots

@dataclass(frozen=True)
class Take:
    """One recording of the game: its picture and sound, and how far into each its first shot begins."""
    raw: str
    offset: float
    audio: Optional[str]
    audio_offset: float


@dataclass(frozen=True)
class Shot:
    """A shot as the game filmed it: its stretch of a take, in seconds from that take's first shot."""
    name: str
    start: float
    end: float
    take: Take

    @property
    def length(self):
        return self.end - self.start


def _shots_in(file, take):
    """The shots listed in a trailer_shots.json the game wrote."""
    listed = json.loads(file.read_text(encoding="utf-8-sig"))["shots"]
    return [Shot(s["name"], s["start"], s["end"], take) for s in listed]


def load_shots(file, main_take):
    """The shots of the main recording by name, with the pickups beside it (record.py --pickup: later recordings of a few
    shots) laid over them, oldest first, so each shot comes from its latest take."""
    shots = {shot.name: shot for shot in _shots_in(file, main_take)}
    pickups = file.resolve().parent / "pickups"
    for meta in sorted(pickups.glob("*/meta.json"), key=lambda p: p.stat().st_mtime):
        saved = json.loads(meta.read_text(encoding="utf-8"))
        sound = meta.with_name("game.wav")
        heard = sound.is_file() and saved.get("audio_offset") is not None
        take = Take(raw=str(meta.with_name("raw.mp4").resolve()), offset=saved["offset"],
                    audio=str(sound.resolve()) if heard else None, audio_offset=saved.get("audio_offset") or 0.0)
        for shot in _shots_in(meta.with_name("trailer_shots.json"), take):
            shots[shot.name] = shot
            print(f"post: {shot.name} comes from the pickup {meta.parent.name}")
    return shots


# ---------------------------------------------------------------------------------------------------------------- the pieces

@dataclass
class Caption:
    """The stretch of a caption one piece shows, in the piece's own time."""
    text: str
    kicker: Optional[str]
    start: float
    end: float
    enter: bool  # slides in on this piece
    leave: bool  # fades out on this piece


@dataclass
class Piece:
    """One piece of a cut: a stretch of a recording, or a card (`kind`), with how it looks and sounds."""
    kind: str  # "shot" or "card"
    name: str
    dur: float
    mix: str  # "cold", "engine", "music" or "card": which levels the sound has under it
    take: Optional[Take] = None
    src: float = 0.0  # where in the take the piece starts, in seconds from its first shot
    speed: float = 1.0
    lift: float = 0.0
    focus: float = 0.5  # tall cut: where across the shot its window sits
    fit: bool = False
    zoom: float = 1.0
    text: Optional[str] = None  # its own caption
    kicker: Optional[str] = None  # the chapter's name over the caption
    quiet: bool = False  # keeps the caption before it
    big: Optional[str] = None  # the few big words over it
    hook: bool = False  # its big words are there on the first frame
    punch: bool = False  # comes in pushed in, on a hit
    title: bool = False
    hit: float = 0.0  # strength of the hit under its first frame
    riser: bool = False
    sting: bool = False
    end: bool = False  # carries the end card
    end_at: Optional[float] = None  # when the end card comes in over it
    pointer: bool = False  # the tall cut's end piece: the pointer to the related video comes in over it
    fade_in: float = 0.0
    fade_out: float = 0.0
    start: float = 0.0  # where in the cut it begins (place)
    caption: Optional[Caption] = None  # what it shows of a caption (captions_of)

    @property
    def source_seconds(self):
        """How much of the recording it uses."""
        return self.dur * self.speed


def shot_named(shots, name, key):
    """The shot a `key:` line of captions.txt names; stops the run, saying which, if the recording lacks it."""
    shot = shots.get(name)
    if shot is None:
        sys.exit(f"captions.txt: {key} names {name}, which is not in this recording")
    return shot


def _filmed(edit, shots, file):
    """Each line of an edit with its shot and the options every cut shares as a Piece's fields. A shot the recording lacks is
    left out; a line asking for more than its shot holds stops the run."""
    for entry in edit:
        shot = shots.get(entry.name)
        if shot is None:
            print(f"post: {entry.name} is not in this recording, left out")
            continue
        raw = entry.dur * entry.speed
        if raw > shot.length + 1e-6:
            sys.exit(f"{file}: {entry.name} needs {raw:.2f} s of a {shot.length:.2f} s shot (shorten it or speed it up)")
        at = (shot.length - raw) / 2 if entry.at is None else min(entry.at, shot.length - raw)
        yield entry, dict(kind="shot", name=entry.name, take=shot.take, src=shot.start + at, dur=entry.dur,
                          speed=entry.speed, lift=entry.lift, mix=entry.mix)


def plan_full(shots, words, edit):
    """The pieces of the full cut, in order."""
    if not edit or not edit[-1].end or any(entry.end for entry in edit[:-1]):
        sys.exit("edit.txt: the last piece, and only the last, must be the `end` piece")
    pieces, kicker = [], None
    for entry, common in _filmed(edit, shots, "edit.txt"):
        title = entry.name == TITLE_SHOT
        chapter = words["chapters"].get(entry.name)
        if chapter:
            kicker = None if title else chapter
        # A chapter starts with a punch-in and a hit, but not on the first piece or a cold one
        opens_chapter = bool(chapter) and bool(pieces) and not entry.cold
        pieces.append(Piece(**common, text=None if title else words["captions"].get(entry.name), quiet=entry.quiet,
                            kicker=kicker, title=title, punch=title or opens_chapter,
                            hit=1.0 if title else 0.5 if opens_chapter else 0.0, fade_in=0.0 if pieces else 0.6))
    if not pieces or pieces[-1].name != edit[-1].name:
        sys.exit("edit.txt: the recording lacks the `end` piece's shot")
    # The last shot carries the calls to action: they come in over it, with a sting, and it goes to black at the very end.
    # A riser climbs into it from the piece before
    last = pieces[-1]
    last.end, last.end_at = True, max(0.0, last.dur - END_OVER)
    last.sting, last.riser, last.fade_out = True, True, 0.75
    return pieces


def plan_short(shots, words):
    """The pieces of the teaser, which a Shorts player loops: the `short_shots`, three seconds each and the last a bar and a
    half, with no card and no fade at either end (a dark title card lost viewers in its first frame, and a still end card was
    read as the end and swiped past before the loop). The title lies over the first shot from its first frame, its
    short_caption as the line under it; big words over the ones between; the last, the strongest, shows its words and then
    the links and the AI notice over its own footage, and cuts straight back to the first."""
    names = words["short_shots"].split()
    pieces = []
    for i, name in enumerate(names):
        shot = shot_named(shots, name, "short_shots")
        first, last = i == 0, i == len(names) - 1
        dur = SHORT_LAST if last else SHORT_SHOT
        # The middle of the shot: the camera is under way and has not finished
        piece = Piece(kind="shot", name=name, take=shot.take, src=shot.start + (shot.length - dur) / 2, dur=dur, mix="music",
                      big=None if first else words["short_captions"].get(name), title=first, hook=first, punch=not first,
                      hit=0.9 if first else 0.6)
        if last:
            piece.end, piece.end_at, piece.sting = True, SHORT_END_AT, True
        pieces.append(piece)
    return pieces


def plan_vertical(shots, words, edit):
    """The pieces of the vertical cut, from vertical.txt: a hit under the first frame and a light one at every cut after, the
    end piece (title, AI notice, and the pointer down to the related video) over its footage, with a sting. No fade at either end, so the loop a Shorts player
    makes is seamless."""
    pieces = []
    for entry, common in _filmed(edit, shots, "vertical.txt"):
        first = not pieces
        pieces.append(Piece(**common, big=None if entry.end else entry.words, focus=entry.x, fit=entry.fit,
                            zoom=entry.zoom, punch=entry.punch, hook=first, end=entry.end, sting=entry.end, pointer=entry.end,
                            hit=0.9 if first else 0.0 if entry.end else 0.6 if entry.punch else 0.3))
    if not pieces or not pieces[-1].end:
        sys.exit("vertical.txt: the last piece must be the `end` piece")
    return pieces


def place(pieces):
    """Gives every piece its start in the cut and returns the cut's length."""
    at = 0.0
    for piece in pieces:
        piece.start = at
        at += piece.dur
    return at


def captions_of(pieces):
    """Gives every piece the stretch of caption it shows, in its own time, and returns the captions' times for the .srt. A
    caption comes in a little after its piece starts and leaves a little before the last `quiet` piece after it ends."""
    srt, i = [], 0
    while i < len(pieces):
        piece = pieces[i]
        if piece.kind != "shot" or not piece.text or piece.quiet:
            i += 1
            continue
        j = i
        while j + 1 < len(pieces) and pieces[j + 1].kind == "shot" and pieces[j + 1].quiet:
            j += 1
        last = pieces[j]
        start, end = piece.start + 0.35, last.start + last.dur - 0.3
        if last.fade_out:
            end -= last.fade_out
        if last.end_at is not None:  # the caption is gone before the end card comes over its piece
            end = last.start + last.end_at - 0.1
        srt.append((start, end, piece.text))
        shown = Caption(piece.text, piece.kicker, start, end, enter=False, leave=False)
        for k in range(i, j + 1):
            pieces[k].caption = replace(shown, start=max(0.0, start - pieces[k].start),
                                        end=min(pieces[k].dur, end - pieces[k].start), enter=k == i, leave=k == j)
        i = j + 1
    for piece in pieces:
        if piece.big:
            srt.append((piece.start + 0.1, piece.start + piece.dur - 0.2, piece.big))
    return sorted(srt)
