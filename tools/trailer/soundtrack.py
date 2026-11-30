"""The cut's sound: the game's own under each piece, the music, and the hits (sfx.py), mixed in numpy and brought to YouTube's
loudness (-14 LUFS, true peak -2 dB, which leaves the AAC encoder room) by ffmpeg's loudnorm in two passes.
"""
import json
import re
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from typing import NamedTuple

import numpy as np

import sfx
from media import HERE, RATE, ffmpeg_command, read_wav, write_wav
from plan import BAR

# Levels in dBFS, each measured where the track is sounding (active_rms)
GAME_LEVEL = -21  # the engines
MUSIC_LEVEL = -22
MIX_LEVEL = -17  # the sum, before the ceiling and loudnorm
MOST_GAIN = 30  # dB: the most a faint game recording is raised
# The gain on each track under a piece, by the piece's mix
GAME_UNDER = dict(cold=1.25, engine=1.25, music=0.8, card=0.0)
MUSIC_UNDER = dict(cold=0.0, engine=0.4, music=1.0, card=1.0)
CEILING = 0.85  # a soft ceiling for the hits' peaks
LOUDNORM = "loudnorm=I=-14:TP=-2.0:LRA=11"


class Soundtrack(NamedTuple):
    path: Path
    has_game: bool


def db(level):
    """A level in dB as a gain."""
    return 10 ** (level / 20)


def pick_music(music, no_music, length, work):
    """The music file: `music` if given, else the first in tools/trailer/music/, else one that music.py makes; None for none."""
    if no_music:
        return None
    if music:
        return Path(music)
    folder = HERE / "music"
    if folder.is_dir():
        for file in sorted(folder.iterdir()):
            if file.suffix.lower() in (".mp3", ".wav", ".ogg", ".flac", ".m4a"):
                return file
    out = work / "music_synth.wav"
    subprocess.run([sys.executable, str(HERE / "music.py"), str(out), f"{length + 2:.2f}"], check=True)
    return out


def decode(ffmpeg, source, out, start=0.0, seconds=None, speed=1.0):
    """A stretch of any file's sound as floats at RATE, through the WAV `out`; a changed speed keeps the pitch."""
    command = ffmpeg_command(ffmpeg)
    if start > 0:
        command += ["-ss", f"{start:.3f}"]
    if seconds:
        command += ["-t", f"{seconds:.3f}"]
    command += ["-i", str(source), "-vn"]
    if speed != 1.0:
        command += ["-af", f"atempo={speed}"]
    subprocess.run(command + ["-ar", str(RATE), "-ac", "2", "-c:a", "pcm_s16le", str(out)], check=True)
    return read_wav(out)


def active_rms(audio, floor_db=-65):
    """The level of a track where it is sounding: the power of its tenth-of-a-second blocks above the floor."""
    mono = audio.mean(axis=1)
    block = RATE // 10
    blocks = mono[: len(mono) // block * block].reshape(-1, block)
    power = (blocks ** 2).mean(axis=1)
    loud = power[power > 10 ** (floor_db / 10)]
    return float(np.sqrt(loud.mean())) if len(loud) else 0.0


def envelope(pieces, values, total, ramp=0.25):
    """A gain that steps per piece, smoothed over `ramp` seconds so a change never clicks."""
    env = np.zeros(total)
    for piece in pieces:
        a = int(piece.start * RATE)
        env[a:a + int(piece.dur * RATE)] = values[piece.mix]
    width = max(1, int(ramp * RATE))
    padded = np.concatenate([np.full(width, env[0]), env, np.full(width, env[-1])])
    cumulative = np.cumsum(padded)
    smooth = (cumulative[width:] - cumulative[:-width]) / width
    return smooth[width // 2: width // 2 + total]


def add(track, at, sound, gain):
    """Mixes `sound` into `track` from `at` seconds; what runs past the end is dropped."""
    a = int(at * RATE)
    if a >= len(track):
        return
    end = min(len(track), a + len(sound))
    track[a:end] += sound[: end - a] * gain


def _game_under(ffmpeg, piece, wav):
    """The game's sound of one piece, faded a few milliseconds at each end so a cut does not click."""
    take = piece.take
    heard = decode(ffmpeg, Path(take.audio).resolve(), wav, max(0.0, take.audio_offset + piece.src),
                   piece.source_seconds + 0.1, piece.speed)
    n = min(len(heard), int(piece.dur * RATE))
    fade = min(n, int(0.03 * RATE))
    heard = heard[:n].copy()
    heard[:fade] *= np.linspace(0, 1, fade)[:, None]
    heard[n - fade:] *= np.linspace(1, 0, fade)[:, None]
    return heard


def _game_track(pool, ffmpeg, pieces, total, work):
    """The game's sound along the cut. Each piece is its own ffmpeg run, so they are decoded side by side."""
    heard = [(i, piece) for i, piece in enumerate(pieces) if piece.kind == "shot" and piece.take.audio]
    parts = pool.map(lambda job: _game_under(ffmpeg, job[1], work / f"game_{job[0]:03d}.wav"), heard)
    track = np.zeros((total, 2))
    for (_, piece), part in zip(heard, parts):
        add(track, piece.start, part, 1.0)
    level = active_rms(track)
    if level > 0:
        track *= min(db(MOST_GAIN), db(GAME_LEVEL) / level)
    track *= envelope(pieces, GAME_UNDER, total)[:, None]
    return track


def _music_track(ffmpeg, source, pieces, first, total, work):
    """The music from `first` seconds on, faded out at the end of the cut."""
    track = np.zeros((total, 2))
    played = decode(ffmpeg, Path(source).resolve(), work / "music.wav")
    level = active_rms(played)
    if level > 0:
        played = played * (db(MUSIC_LEVEL) / level)
    add(track, first, played, 1.0)
    tail = min(total, int(2.5 * RATE))
    track[total - tail:] *= np.linspace(1, 0, tail)[:, None]
    track *= envelope(pieces, MUSIC_UNDER, total)[:, None]
    return track


def _hit_track(pieces, total):
    track = np.zeros((total, 2))
    for piece in pieces:
        if piece.hit:
            add(track, piece.start, sfx.impact(piece.hit), 0.55 * piece.hit + 0.1)
        if piece.riser:
            add(track, piece.start - BAR, sfx.riser(BAR), 0.22)
        if piece.sting:
            add(track, piece.start + (piece.end_at or 0.0), sfx.sting(), 0.55)
    return track


def _normalise(ffmpeg, raw, final):
    """Two-pass loudnorm: measure, then bring the mix to -14 LUFS with one gain, so the mix is kept as it is."""
    probe = subprocess.run([ffmpeg, "-hide_banner", "-i", str(raw), "-af", f"{LOUDNORM}:print_format=json", "-f", "null", "-"],
                           capture_output=True, text=True, check=True).stderr
    m = json.loads(re.search(r"\{[^{}]*\"input_i\"[^{}]*\}", probe, re.S).group(0))
    measured = (f"{LOUDNORM}:measured_I={m['input_i']}:measured_TP={m['input_tp']}:measured_LRA={m['input_lra']}:"
                f"measured_thresh={m['input_thresh']}:offset={m['target_offset']}:linear=true,aresample={RATE}")
    subprocess.run(ffmpeg_command(ffmpeg, "-i", str(raw), "-af", measured, "-c:a", "pcm_s16le", str(final)), check=True)


def mix_sound(ffmpeg, pieces, length, work, game_audio=None, music=None, no_music=False):
    """Mixes the cut's sound into a file in `work`; the game's sound is used when its main recording (`game_audio`) is there,
    and the music starts with the first piece that is not cold. Returns the Soundtrack, or None when there is nothing to hear."""
    total = int(length * RATE)
    has_game = bool(game_audio) and Path(game_audio).is_file()
    first = next((p.start for p in pieces if p.mix != "cold"), 0.0)
    with ThreadPoolExecutor(max_workers=4) as pool:
        # Making the music takes a while, so it is under way while the game's sound is decoded
        chosen = pool.submit(pick_music, music, no_music, length - first, work)
        game = _game_track(pool, ffmpeg, pieces, total, work) if has_game else np.zeros((total, 2))
        source = chosen.result()
    if not has_game and not source:
        return None
    song = _music_track(ffmpeg, source, pieces, first, total, work) if source else np.zeros((total, 2))
    mixed = game + song + _hit_track(pieces, total)
    level = active_rms(mixed)
    if level > 0:
        mixed *= db(MIX_LEVEL) / level
    mixed = CEILING * np.tanh(mixed / CEILING)
    write_wav(work / "mix_raw.wav", mixed)
    _normalise(ffmpeg, work / "mix_raw.wav", work / "mix.wav")
    return Soundtrack(work / "mix.wav", has_game)
