"""The starter motor's sounds, for generate_sounds.py (imported as starter_sounds):

  starter_whir     a seamless loop of a geared starter motor turning an engine over: a smooth armature whine, a soft
                   commutator hum, the reduction gears' low growl and the pinion's irregular rattle on the ring gear.
                   The game bends its pitch with the crank's speed.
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


def starter_loop():
    """One second of starter motor that repeats seamlessly: every component is a whole number of cycles long."""
    rng = np.random.default_rng(31)
    n = SR
    t = np.arange(n) / SR

    # Armature whine: a few soft harmonics, the upper ones fading fast so it hums more than it buzzes
    f0 = 148
    whine = sum(np.sin(2 * np.pi * k * f0 * t + rng.uniform(0, 2 * np.pi)) / k ** 1.6 for k in range(1, 7))
    # Commutator: twelve segments' worth of fine hum above it, wavering slowly as the brushes ride
    wander = 1 + 0.12 * np.sin(2 * np.pi * 3 * t)
    hum = np.sin(2 * np.pi * 12 * f0 * t) * wander

    # The reduction gears: a low growl at the mesh rate, wider and rounder than the old tooth buzz
    mesh = 0.55 + 0.45 * np.cos(2 * np.pi * 14 * t)
    growl = _periodic_noise(rng, n, lambda f: np.where((f > 40) & (f < 420), 1 / np.sqrt(np.maximum(f, 1)), 0))
    growl = _unit(growl) * mesh

    # The pinion on the ring gear: sparse, uneven rattles, not a steady buzz
    rattle = _periodic_noise(rng, n, lambda f: np.where((f > 900) & (f < 4200), 1 / np.maximum(f, 1), 0))
    gate = np.clip(np.sin(2 * np.pi * 7 * t) * np.sin(2 * np.pi * 11 * t + 0.8), 0, None)
    rattle = _unit(rattle) * gate

    mix = 0.5 * _unit(whine) + 0.08 * hum + 0.42 * growl + 0.2 * rattle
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
