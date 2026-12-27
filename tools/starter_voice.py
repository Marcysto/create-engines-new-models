"""Makes the table the starter is synthesized from (StarterSynth), by measuring recordings of real starters. No audio from
them is written: the table holds how loud each of 40 frequency bands is, through the first second as a starter takes hold
and through one compression stroke, and the filters the game plays those on its own gear teeth and noise with.

    python tools/starter_voice.py CHEVY PEUGEOT      writes src/main/resources/assets/create_engines/starter_voice.bin

CHEVY is a truck's starter heard from inside the cab, https://www.youtube.com/shorts/fnBBfkDAfLo (its sound, as any audio
file): the rhythm, the gear and the take-hold are its. PEUGEOT is https://bigsoundbank.com/car-difficult-start-s0872.html
(CC0), recorded outdoors, used only to judge how much brightness the cab took away. Neither is kept in the repository.

The author picked this by ear (2026-12-27): the strokes exaggerated, 0.42 of the cab's muffling undone, the thud as the
starter took hold taken out. Needs numpy, scipy and ffmpeg.
"""
import struct
import subprocess
import sys
from pathlib import Path

import numpy as np
from scipy import signal

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/create_engines/starter_voice.bin"
SR = 32000
BANDS = 40
STEP = 160  # table rows 5 ms apart
ONSET = (5.55, 6.55)  # the Chevy's starter taking hold, in seconds into the clip
STEADY = (6.45, 9.35)  # and turning the engine over
TOOTH_HZ = 151.0
TOOTH_SHARE = 0.05  # of the carrier, the rest noise: what brings the whine's lines out as far as the recording's
TOOTH_CUT = 2500  # how hard a tooth strikes: a one-pole low pass
BEND = 0.14  # how far each stroke drags the gear's pitch
DEPTH = 2.4  # the strokes' rise and fall, against what was measured
BRIGHTEN = 0.42  # of what the cab takes away
SMALL_BOOST = 0.8  # of 180 to 700 Hz, for small speakers
# The loudness, A-weighted, of the take the author picked: the table is scaled to play at it
LOUDNESS = 0.0658
SECONDS = 3.8

edges = np.geomspace(50, 6000, BANDS + 1)
centres = np.sqrt(edges[:-1] * edges[1:])
bank = [signal.butter(2, [edges[k], edges[k + 1]], "bandpass", fs=SR, output="sos") for k in range(BANDS)]
tooth_filter = signal.butter(1, TOOTH_CUT, fs=SR, output="sos")
small_high = signal.butter(2, 100, "highpass", fs=SR, output="sos")
small_body = signal.butter(2, [180, 700], "bandpass", fs=SR, output="sos")


def decode(path, start, seconds):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(start), "-t", str(seconds), "-i", str(path), "-ac", "1", "-ar", str(SR),
                          "-f", "f32le", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, "<f4").astype(float)


def split(x):
    return np.array([signal.sosfilt(s, x) for s in bank])


def envelopes(x):
    lp = signal.butter(2, 35, fs=SR, output="sos")
    return np.sqrt(np.maximum(signal.sosfiltfilt(lp, split(x) ** 2, axis=1), 0))


def band_db(x):
    return 10 * np.log10((split(x) ** 2).mean(1) + 1e-20)


def average_stroke(clip, env):
    """Each compression found where the gear's clatter peaks, stretched to one length, and all of them averaged."""
    clatter = signal.sosfiltfilt(signal.butter(4, [400, 1000], "bandpass", fs=SR, output="sos"), clip)
    clatter = np.sqrt(np.maximum(signal.sosfiltfilt(signal.butter(2, 25, fs=SR, output="sos"), clatter ** 2), 0))
    first, last = int(STEADY[0] * SR), int(STEADY[1] * SR)
    beats, _ = signal.find_peaks(clatter[first:last], distance=int(0.065 * SR), prominence=0.2 * clatter[first:last].std())
    beats += first
    kept = [(a, b) for a, b in zip(beats[:-1], beats[1:]) if 0.065 <= (b - a) / SR <= 0.125]
    period = float(np.median([(b - a) / SR for a, b in kept]))
    points = int(round(period * SR / STEP))
    table = np.array([env[:, np.linspace(a, b, points, endpoint=False).astype(int)] for a, b in kept]).mean(0)
    return np.roll(table, -int(np.argmin(np.sqrt((table ** 2).sum(0)))), axis=1), period


def cab_takes(outdoors, reference):
    """How far short of a starter heard outdoors each band falls, in dB: nothing below 300 Hz, all of it above 600."""
    short = band_db(outdoors) - band_db(reference)
    short -= short[(centres > 180) & (centres < 450)].mean()
    short = np.convolve(np.pad(short, 2, mode="edge"), np.ones(5) / 5, "valid")
    short *= np.clip(np.log2(centres) - np.log2(300), 0, 1)
    return np.clip(short, 0, 36)


def opened(table, short):
    """What the cab left of the high bands is mostly its own hiss, so they take the clatter's rise and fall, at their level."""
    mid = (centres > 380) & (centres < 1100)
    clatter = np.sqrt((table[mid] ** 2).sum(0))
    clatter /= np.sqrt((clatter ** 2).mean())
    out = table.copy()
    for k in np.where(centres > 700)[0]:
        out[k] = clatter * np.sqrt((table[k] ** 2).mean())
    return out * 10 ** (BRIGHTEN * short[:, None] / 20)


def carrier_of(stroke, period, rng):
    """The gear teeth and noise the table is played on, as the game makes them, for measuring how loud each band of it is."""
    n = int(SECONDS * SR)
    total = np.sqrt((stroke ** 2).sum(0))
    points = stroke.shape[1]
    at = (np.arange(n) / SR / period % 1) * points
    load = np.interp(at, np.arange(points + 1), np.append(total, total[0]))
    load = (load - total.min()) / (total.max() - total.min())
    weights = 1 + 0.12 * rng.uniform(-1, 1, 9)
    pulses = np.zeros(n)
    hits = np.where(np.diff(np.floor(np.cumsum(TOOTH_HZ * (1 - BEND * (load - 0.5) * 2)) / SR)) > 0)[0]
    pulses[hits] = weights[np.arange(len(hits)) % 9] * (1 + 0.08 * rng.uniform(-1, 1, len(hits)))
    pulses = signal.sosfilt(tooth_filter, pulses)
    scale = 1 / pulses.std()
    return np.sqrt(TOOTH_SHARE) * pulses * scale + np.sqrt(1 - TOOTH_SHARE) * rng.standard_normal(n), float(scale), at


def loud(x):
    f2 = np.fft.rfftfreq(len(x), 1 / SR) ** 2
    a = (12194.0 ** 2 * f2 ** 2) / ((f2 + 20.6 ** 2) * np.sqrt((f2 + 107.7 ** 2) * (f2 + 737.9 ** 2)) * (f2 + 12194.0 ** 2))
    return np.sqrt(np.mean(np.fft.irfft(np.fft.rfft(x) * a * 1.2589, len(x)) ** 2))


def small_speaker(x):
    x = signal.sosfilt(small_high, x)
    return x + SMALL_BOOST * signal.sosfilt(small_body, x)


def main(chevy, peugeot):
    clip = signal.sosfiltfilt(signal.butter(2, 50, "highpass", fs=SR, output="sos"), decode(chevy, 0, 12))
    env = envelopes(clip)
    stroke, period = average_stroke(clip, env)
    onset = env[:, int(ONSET[0] * SR):int(ONSET[1] * SR):STEP]
    short = cab_takes(decode(peugeot, 0.6, 2.3), clip[int(STEADY[0] * SR):int(STEADY[1] * SR)])
    stroke, onset = opened(stroke, short), opened(onset, short)
    # The opening's low end no louder than the cranking after it
    low = centres < 500
    onset[low] = np.minimum(onset[low], np.percentile(stroke[low], 60, axis=1)[:, None])
    mean = np.exp(np.log(stroke + 1e-7).mean(1, keepdims=True))
    stroke = mean * (stroke / mean) ** DEPTH

    # How far into its squeeze each row of the stroke is, 0 to 1: the gear is dragged by it, and the fullest row is a rock's
    total = np.sqrt((stroke ** 2).sum(0))
    load = (total - total.min()) / (total.max() - total.min())

    rng = np.random.default_rng(7)
    carrier, tooth_scale, at = carrier_of(stroke, period, rng)
    bands = split(carrier)
    heard = 1 / np.sqrt((bands ** 2).mean(1))
    stroke, onset = stroke * heard[:, None], onset * heard[:, None]
    # Play it once, to scale it to the loudness that was picked
    t = np.arange(len(carrier)) / SR
    into = np.clip((t - (onset.shape[1] * STEP / SR - 0.2)) / 0.2, 0, 1)
    out = np.zeros(len(carrier))
    for k in range(BANDS):
        turning = np.interp(at, np.arange(stroke.shape[1] + 1), np.append(stroke[k], stroke[k, 0]))
        taking = np.interp(t, np.arange(onset.shape[1]) * STEP / SR, onset[k])
        out += bands[k] * (taking * (1 - into) + turning * into)
    scale = LOUDNESS / loud(small_speaker(out * np.minimum(1, (SECONDS - t) / 0.05)))
    stroke, onset = stroke * scale, onset * scale

    def sections(sos):
        return b"".join(struct.pack(">5d", s[0], s[1], s[2], s[4], s[5]) for s in sos)

    data = [struct.pack(">4s3i6f", b"CESV", BANDS, onset.shape[1], stroke.shape[1], STEP / SR, period, TOOTH_HZ, TOOTH_SHARE,
                        tooth_scale, BEND),
            struct.pack(">f", SMALL_BOOST), *(sections(b) for b in bank), sections(tooth_filter), sections(small_high),
            sections(small_body), load.astype(">f4").tobytes(), onset.astype(">f4").tobytes(), stroke.astype(">f4").tobytes()]
    OUT.write_bytes(b"".join(data))
    print(f"{OUT.name}: {OUT.stat().st_size} bytes, a stroke every {period * 1000:.1f} ms in {stroke.shape[1]} rows, "
          f"{onset.shape[1]} rows of taking hold")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
