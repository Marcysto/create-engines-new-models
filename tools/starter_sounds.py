"""The starter motor's sounds, for generate_sounds.py (imported as starter_sounds):

  starter_whir     a steady loop of the motor's whine. Not played: the game streams a starter from StarterSynth (Java),
                   which follows the engine's real compression strokes; this recording only stands behind the event.
  starter_engage   the solenoid throwing the pinion into the ring gear: a heavy clunk, a short metallic crunch of teeth
                   meeting, and the motor surging up under it
  starter_release  the pinion backing out: a clack as the solenoid drops, then the motor's whine falling away
"""
import numpy as np

from sound_dsp import SR, band, finish, lowpass


def _periodic_noise(rng, n, shape):
    """Noise that repeats exactly every n samples, with a magnitude spectrum given by shape(frequency_hz)."""
    freqs = np.fft.rfftfreq(n, 1 / SR)
    spectrum = shape(freqs) * np.exp(1j * rng.uniform(0, 2 * np.pi, len(freqs)))
    spectrum[0] = 0
    return np.fft.irfft(spectrum, n)


def _unit(x):
    return x / np.max(np.abs(x))


def _seamless_phase(freq):
    """The phase of a tone whose frequency varies over the second, scaled so it ends a whole number of cycles on."""
    phase = 2 * np.pi * np.cumsum(freq) / SR
    cycles = max(1, round(phase[-1] / (2 * np.pi)))
    return phase * (2 * np.pi * cycles / phase[-1])


def starter_loop():
    """One second of the motor's own whine under the labouring, that repeats seamlessly. The game no longer plays it: a
    starter is streamed from StarterSynth, which follows the engine's real strokes. This stays behind the sound event."""
    rng = np.random.default_rng(59)
    n = SR
    t = np.arange(n) / SR

    f0 = 210
    whine = sum(np.sin(2 * np.pi * k * f0 * t + rng.uniform(0, 2 * np.pi)) / k ** 1.4 for k in range(1, 6))
    gear = np.sin(2 * np.pi * 3 * 211 * t + 0.4) + 0.5 * np.sin(2 * np.pi * 5 * 211 * t)
    growl = _periodic_noise(rng, n, lambda f: np.where((f > 50) & (f < 500), 1 / np.sqrt(np.maximum(f, 1)), 0))
    grit = _periodic_noise(rng, n, lambda f: np.where((f > 1200) & (f < 4200), 1 / np.maximum(f, 1), 0))
    body = np.sin(2 * np.pi * 52 * t) + 0.5 * np.sin(2 * np.pi * 104 * t + 0.6)

    mix = 0.5 * _unit(whine) + 0.08 * gear + 0.3 * _unit(growl) + 0.18 * body + 0.08 * _unit(grit)
    return finish(np.tanh(1.2 * mix), 0.8)


def starter_engage(seed=41):
    """The solenoid slamming the pinion forward: clunk, a crunch of teeth, the motor surging up."""
    rng = np.random.default_rng(seed)
    n = int(0.42 * SR)
    t = np.arange(n) / SR

    # The plunger hitting its stop: a low thud and a hard, short click
    thud = np.sin(2 * np.pi * (70 + 90 * np.exp(-t / 0.012)) * t) * np.exp(-t / 0.03)
    click = band(rng.standard_normal(n), 1800, 7500, 2) * np.exp(-t / 0.003)
    clunk = np.tanh(1.6 * thud) + 0.7 * _unit(click)

    # The pinion's teeth meeting the ring gear a moment later: a few quick, rough grinds
    late = np.maximum(t - 0.018, 0)
    crunch = band(rng.standard_normal(n), 600, 3800, 2) * (t >= 0.018) * np.exp(-late / 0.025)
    crunch *= 0.6 + 0.4 * np.sin(2 * np.pi * 90 * t) ** 2

    # The motor taking the load: a whine climbing from low, swelling as it bites
    ramp = np.clip((t - 0.03) / 0.3, 0, 1)
    phase = 2 * np.pi * np.cumsum(70 + 90 * ramp ** 0.8) / SR
    motor = (np.sin(phase) + 0.5 * np.sin(2 * phase) + 0.25 * np.sin(3 * phase)) * ramp * 0.5
    motor *= np.clip((n - np.arange(n)) / (0.12 * SR), 0, 1)

    mix = 1.0 * clunk + 0.55 * _unit(crunch) + 0.5 * motor
    return finish(np.tanh(1.3 * mix), 0.85)


def starter_release(seed=43):
    """The motor let go: the solenoid's clack, the pinion sliding off, the whine winding down."""
    rng = np.random.default_rng(seed)
    n = int(0.5 * SR)
    t = np.arange(n) / SR

    clack = band(rng.standard_normal(n), 1200, 6000, 2) * np.exp(-t / 0.004)
    tock = np.sin(2 * np.pi * 180 * t) * np.exp(-t / 0.018)
    slide = lowpass(rng.standard_normal(n), 1800) * np.exp(-t / 0.05) * (t > 0.01)

    fall = np.exp(-t / 0.16)
    phase = 2 * np.pi * np.cumsum(40 + 130 * fall) / SR
    motor = (np.sin(phase) + 0.4 * np.sin(2 * phase)) * fall * np.minimum(t / 0.01, 1)
    motor *= np.clip((n - np.arange(n)) / (0.1 * SR), 0, 1)

    mix = 0.9 * _unit(clack) + 0.6 * tock + 0.25 * _unit(slide) + 0.45 * motor
    return finish(np.tanh(1.2 * mix), 0.8)


SOUNDS = {
    "starter_whir": starter_loop,
    "starter_engage": starter_engage,
    "starter_release": starter_release,
}
