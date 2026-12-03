"""The Nitrous Vaporiser's sounds, for generate_sounds.py: the spray when it opens and the cut-off when it closes.

Real nitrous let out of a bottle into a line is loud and bright: a solenoid ticks, and at once a hard rush of cold gas
through a small jet, mostly the top of the range, with the line it travels down ringing at one note as it fills. It is
harshest in the first moments, while the bottle's pressure is highest, and eases as the flow settles. Shutting it is a
click and the rush dying away in a few tenths of a second.
"""
import numpy as np

from boost_sounds import noise_band, tone
from sound_dsp import SR, band, finish, highpass, lowpass

TAU = 2 * np.pi


def unit(x):
    return x / np.max(np.abs(x))


def click(n, t, at, loud):
    """The solenoid: a tick of bright noise and a short low knock under it."""
    rng = np.random.default_rng(11)
    since = np.maximum(t - at, 0)
    started = (t >= at).astype(float)
    tick = unit(band(rng.standard_normal(n), 1800, 6000, 2)) * np.exp(-since / 0.003) * started
    knock = np.sin(TAU * 190 * since) * np.exp(-since / 0.012) * started
    return loud * (tick + 0.5 * knock)


def nitrous_spray():
    """The gas shooting out of the tank and into the tube: about two seconds, hard at the start and easing."""
    rng = np.random.default_rng(5)
    n = int(2.0 * SR)
    t = np.arange(n) / SR
    onset = 0.012
    rise = np.sin(0.5 * np.pi * np.clip((t - onset) / 0.01, 0, 1)) ** 2
    pressure = 0.55 * np.exp(-t / 0.3) + 0.45 * np.exp(-t / 1.1)
    settled = 0.35 + 0.65 * pressure
    # Turbulence in the jet: the rush swells and eases a little, fast and uneven
    flutter = lowpass(rng.standard_normal(n), 22, 2)
    stream = 1 + 0.18 * flutter / np.std(flutter)

    # The jet's hiss (the top of the range), the rush that carries it, and the body of the flow
    hiss = unit(band(rng.standard_normal(n), 3500, 14000, 2)) * pressure
    rush = unit(band(rng.standard_normal(n), 1200, 5000, 2)) * settled
    body = unit(band(rng.standard_normal(n), 300, 1400, 2)) * settled

    # The tube filling: a narrow band of air that rings, its note rising as the line fills and then holding
    ring_hz = 520 + 330 * (1 - np.exp(-t / 0.18))
    ring_noise = band(rng.standard_normal(n), 480, 900, 2)
    ring = unit(ring_noise) * (0.6 + 0.4 * np.sin(TAU * np.cumsum(ring_hz) / SR * 0.0)) * settled
    turns = np.cumsum(ring_hz) / SR
    whistle = np.sin(TAU * turns) * np.exp(-t / 0.5) * np.clip((t - 0.02) / 0.04, 0, 1)

    mix = (0.75 * hiss + 0.55 * rush + 0.3 * body + 0.22 * ring + 0.05 * whistle) * stream * rise
    mix = mix + click(n, t, 0, 0.9)
    mix = lowpass(highpass(np.tanh(1.2 * mix), 260, 3), 15000, 2)
    mix *= np.clip((n - np.arange(n)) / (0.25 * SR), 0, 1)
    return finish(mix, 0.85)


def nitrous_cutoff():
    """The valve shutting: a click, and the rush gone in a few tenths of a second, the last of it a thin hiss."""
    rng = np.random.default_rng(9)
    n = int(0.45 * SR)
    t = np.arange(n) / SR
    fade = np.exp(-t / 0.07) + 0.15 * np.exp(-t / 0.2)
    hiss = unit(band(rng.standard_normal(n), 3500, 13000, 2)) * fade
    rush = unit(band(rng.standard_normal(n), 1200, 5000, 2)) * fade
    mix = 0.6 * hiss + 0.4 * rush + click(n, t, 0, 0.7)
    mix = lowpass(highpass(np.tanh(1.1 * mix), 260, 3), 15000, 2)
    mix *= np.clip((n - np.arange(n)) / (0.08 * SR), 0, 1)
    return finish(mix, 0.7)


def nitrous_flow():
    """The gas running steadily down the line while the engine takes it: a seamless one-second loop of the settled rush,
    a bright jet hiss over a wide rush and a little body, with the tube's ring held at one note and the flow swelling
    and easing unevenly (whole hertz, so the loop has no seam). Played for as long as the vaporiser is feeding."""
    rng = np.random.default_rng(13)
    n = SR
    t = np.arange(n) / SR
    flutter = 1 + 0.12 * tone(t, 9, 0.2) + 0.07 * tone(t, 23, 0.6) + 0.04 * tone(t, 41, 0.1)
    hiss = noise_band(rng, n, 7000, 7000, 1)
    rush = noise_band(rng, n, 2800, 3000)
    body = noise_band(rng, n, 800, 800)
    ring = noise_band(rng, n, 760, 160)
    mix = (0.75 * hiss + 0.55 * rush + 0.28 * body + 0.2 * ring) * flutter
    return finish(np.tanh(0.7 * mix), 0.5)


SOUNDS = {
    "nitrous_flow": nitrous_flow,
    "nitrous_spray": nitrous_spray,
    "nitrous_cutoff": nitrous_cutoff,
}
