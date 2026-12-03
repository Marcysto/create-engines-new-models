"""Synthesises an original backing track for the trailer, so there is music with nothing to license.

    python tools/trailer/music.py OUT.wav SECONDS [SEED]

A driving, mechanical groove in A minor at 80 beats a minute, built up in layers as the trailer goes on: a sub and a pumping
sixteenth-note bass under a dark pad, metal ticks like a workshop's, then a kick and hats, a backbeat, and a plucked arpeggio
over the top. The chords go Am, F, Dm, E, so every fourth bar leans back into the first. A track the author prefers goes in
tools/trailer/music/ (post.py uses the first file there) or is passed to post.py with --music.
"""
import sys

import numpy as np
from scipy import signal

from media import convolve, write_wav

SR = 44100
BPM = 80  # a bar is three seconds: the cuts fall on whole half bars (plan.py's BAR)
BEAT = 60.0 / BPM
STEP = BEAT / 4  # a sixteenth
BAR = 16 * STEP
# Am, F, Dm, E: the bass root (MIDI) and the chord's notes for the pad and the arpeggio
CHORDS = [(33, (57, 60, 64)), (29, (53, 57, 60)), (38, (50, 53, 57)), (28, (52, 56, 59))]
# Where each layer comes in, as a share of the track
DRUMS_FROM, BACKBEAT_FROM, ARP_FROM = 0.1, 0.28, 0.42


def hz(midi):
    return 440.0 * 2 ** ((midi - 69) / 12.0)


def times(seconds):
    return np.arange(int(seconds * SR)) / SR


def saw(freq, seconds, bright, rng, detune=0.0):
    """A saw made of its harmonics, each fading faster the higher it is: `bright` (0 to 1) is how open the filter starts."""
    t = times(seconds)
    out = np.zeros_like(t)
    f = freq * (1 + detune)
    phase = rng.uniform(0, 2 * np.pi)
    top = max(2, int(min(24, 12000 / f)))
    for h in range(1, top + 1):
        # The filter closes over the note: high harmonics die first
        decay = np.exp(-t * (h - 1) * (2.5 + 14 * (1 - bright)))
        out += np.sin(2 * np.pi * f * h * t + phase * h) / h * decay
    return out


def envelope(seconds, attack, release):
    t = times(seconds)
    n = len(t)
    env = np.minimum(1, t / max(attack, 1e-4))
    tail = int(release * SR)
    if tail:
        env[n - tail:] *= np.linspace(1, 0, tail)
    return env


def kick():
    t = times(0.42)
    sweep = 46 + 120 * np.exp(-t * 28)
    body = np.sin(2 * np.pi * np.cumsum(sweep) / SR) * np.exp(-t * 7.5)
    click = np.exp(-t * 400) * 0.6
    return np.tanh(1.6 * (body + click))


def snare(rng):
    t = times(0.35)
    noise = signal.sosfilt(signal.butter(2, [1500, 8000], "bandpass", fs=SR, output="sos"), rng.standard_normal(len(t)))
    noise *= np.exp(-t * 16)
    tone = np.sin(2 * np.pi * 185 * t) * np.exp(-t * 30) * 0.8
    return (noise * 2.2 + tone) / 2


def hat(rng, open_=False):
    t = times(0.32 if open_ else 0.06)
    noise = signal.sosfilt(signal.butter(2, 7000, "highpass", fs=SR, output="sos"), rng.standard_normal(len(t)))
    return noise * np.exp(-t * (11 if open_ else 70))


def tick(rng):
    """A short metal clink: noise rung through two high, unrelated resonances, like a ratchet or a valve spring."""
    t = times(0.12)
    burst = rng.standard_normal(len(t)) * np.exp(-t * 90)
    out = np.zeros_like(t)
    for centre, q in ((2350, 30), (3720, 40)):
        b, a = signal.iirpeak(centre, q, fs=SR)
        out += signal.lfilter(b, a, burst)
    return out * np.exp(-t * 28)


def pluck(freq, seconds, rng):
    """A bright, hollow pluck: odd harmonics, quickly fading."""
    t = times(seconds)
    out = np.zeros_like(t)
    for h in (1, 3, 5, 7, 9):
        out += np.sin(2 * np.pi * freq * h * t + rng.uniform(0, 6.28)) / h * np.exp(-t * (6 + 3 * h))
    return out * np.minimum(1, t / 0.003)


def reverb(x, rng, seconds=1.8, decay=0.4):
    n = int(seconds * SR)
    ir = rng.standard_normal(n) * np.exp(-np.arange(n) / (decay * SR))
    wet = convolve(x, ir)[: len(x)]
    return wet / max(1e-9, np.abs(wet).max()) * np.abs(x).max()


def render(seconds, seed=7):
    rng = np.random.default_rng(seed)
    total = int(seconds * SR)
    dry = np.zeros((total, 2))
    send = np.zeros((total, 2))  # what goes to the room
    duck = np.ones(total)  # the kick pushes the bass and the pad down

    def mix(at, sound, gain, pan=0.0, room=0.0):
        start = int(at * SR)
        end = min(total, start + len(sound))
        if end <= start or start < 0:
            return
        s = sound[: end - start] * gain
        left, right = s * (1 - max(0.0, pan)), s * (1 + min(0.0, pan))
        dry[start:end, 0] += left
        dry[start:end, 1] += right
        if room:
            send[start:end, 0] += left * room
            send[start:end, 1] += right * room

    bass_bus = np.zeros(total)
    pad_bus = np.zeros((total, 2))
    kick_sound, bars = kick(), int(seconds / BAR) + 1
    for b in range(bars):
        root, chord = CHORDS[b % len(CHORDS)]
        start = b * BAR
        progress = start / seconds
        drums = progress >= DRUMS_FROM
        backbeat = progress >= BACKBEAT_FROM
        arp = progress >= ARP_FROM

        # The pad: detuned saws, filtered dark, swelling into the bar
        length = BAR + 0.8
        env = envelope(length, 0.6, 0.8)
        for i, note in enumerate(chord):
            for side, d in ((-1, -0.006), (1, 0.006)):
                voice = saw(hz(note - 12), length, 0.05, rng, d) * env
                s = int(start * SR)
                e = min(total, s + len(voice))
                if e > s:
                    pad_bus[s:e, 0 if side < 0 else 1] += voice[: e - s] * 0.05

        # The sub holds the root under the bar
        sub = np.sin(2 * np.pi * hz(root - 12) * times(BAR)) * envelope(BAR, 0.02, 0.05)
        s = int(start * SR)
        e = min(total, s + len(sub))
        if e > s:
            bass_bus[s:e] += sub[: e - s] * 0.45

        # The pumping bass: every sixteenth, an octave up on the last of each beat, opening up as the track goes on
        bright = 0.25 + 0.55 * min(1.0, progress / BACKBEAT_FROM)
        for step in range(16):
            note = root + (12 if step % 4 == 3 else 0)
            voice = saw(hz(note), STEP * 0.92, bright, rng) * envelope(STEP * 0.92, 0.003, 0.02)
            at = int((start + step * STEP) * SR)
            e = min(total, at + len(voice))
            if e > at:
                bass_bus[at:e] += voice[: e - at] * (0.32 if step % 4 == 0 else 0.24)

        # Metal ticks, from the start: the workshop
        for step in (2, 6, 11, 14):
            mix(start + step * STEP, tick(rng), 0.10 if step % 2 else 0.07, pan=rng.uniform(-0.6, 0.6), room=0.3)

        if drums:
            kicks = (0, 7, 10) if backbeat else (0, 10)
            for step in kicks:
                at = start + step * STEP
                mix(at, kick_sound, 0.75)
                a = int(at * SR)
                n = min(total - a, int(0.3 * SR))
                if n > 0:
                    duck[a:a + n] = np.minimum(duck[a:a + n], 1 - 0.55 * np.exp(-np.arange(n) / (0.07 * SR)))
            for step in range(0, 16, 1 if backbeat else 2):
                accent = 1.0 if step % 2 == 0 else 0.55
                mix(start + step * STEP, hat(rng, open_=backbeat and step == 14), 0.09 * accent, pan=0.25)
        if backbeat:
            for step in (4, 12):
                mix(start + step * STEP, snare(rng), 0.42, room=0.35)

        # The arpeggio: the chord climbing in dotted eighths, ping-ponged, high over everything
        if arp:
            gain = 0.13 * min(1.0, (progress - ARP_FROM) / 0.08)
            line = [chord[0] + 12, chord[1] + 12, chord[2] + 12, chord[0] + 24, chord[2] + 12, chord[1] + 12]
            for i, step in enumerate((0, 3, 6, 9, 12, 14)):
                mix(start + step * STEP, pluck(hz(line[i]), 0.6, rng), gain, pan=0.45 if i % 2 else -0.45, room=0.4)

    bass = bass_bus * duck
    dry[:, 0] += bass
    dry[:, 1] += bass
    pad = pad_bus * duck[:, None]
    dry += pad
    send += pad * 0.5
    room = np.stack([reverb(send[:, 0], rng), reverb(send[:, 1], rng)], axis=1)
    # The whole builds: the opening layers sit lower, and it reaches full level as the backbeat comes in
    build = 0.5 + 0.5 * np.minimum(1, np.arange(total) / (BACKBEAT_FROM * seconds * SR))
    stereo = np.tanh(1.2 * (dry + 0.45 * room) * build[:, None])
    stereo = stereo / max(1e-9, np.abs(stereo).max()) * 0.8
    fade_in = np.minimum(1, np.arange(total) / (0.8 * SR))
    fade_out = np.minimum(1, (total - np.arange(total)) / (2.5 * SR))
    return stereo * (fade_in * fade_out)[:, None]


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    write_wav(sys.argv[1], render(float(sys.argv[2]), int(sys.argv[3]) if len(sys.argv) > 3 else 7), SR)
