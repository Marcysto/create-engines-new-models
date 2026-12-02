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


def _seamless_phase(freq):
    """The phase of a tone whose frequency varies over the second, scaled so it ends a whole number of cycles on."""
    phase = 2 * np.pi * np.cumsum(freq) / SR
    cycles = max(1, round(phase[-1] / (2 * np.pi)))
    return phase * (2 * np.pi * cycles / phase[-1])


def starter_loop():
    """One second of a car's starter turning an engine over, that repeats seamlessly. What makes it a car and not a
    machine is the labour: the motor slows against each compression stroke and speeds up between, eight times a
    second, so the whine sags in pitch and loudness in a steady 'rrr-rrr-rrr' over a gruff, low growl."""
    rng = np.random.default_rng(53)
    n = SR
    t = np.arange(n) / SR

    # Compression strokes: a sharp load, then a longer free run. 0 = free, 1 = hardest against compression
    strokes = 8
    load = (0.5 + 0.5 * np.cos(2 * np.pi * strokes * t)) ** 1.6
    load = load * (1 + 0.15 * np.sin(2 * np.pi * 3 * t + 0.7))

    # Armature and gear whine, dragged down in pitch under load
    freq = 230 * (1 - 0.22 * load)
    phase = _seamless_phase(freq)
    whine = sum(np.sin(k * phase + rng.uniform(0, 2 * np.pi)) / k ** 1.3 for k in range(1, 6))
    gear = np.sin(_seamless_phase(freq * 2.75) + 1.3)
    tone = _unit(whine) + 0.25 * gear

    # The growl of the motor straining: low noise that swells with each stroke, and a heavy 55 Hz body
    growl = _periodic_noise(rng, n, lambda f: np.where((f > 50) & (f < 600), 1 / np.sqrt(np.maximum(f, 1)), 0))
    body = np.sin(2 * np.pi * 55 * t) + 0.5 * np.sin(2 * np.pi * 110 * t + 0.6)

    # Brush and pinion grit, only really there as it labours
    grit = _periodic_noise(rng, n, lambda f: np.where((f > 1200) & (f < 4500), 1 / np.maximum(f, 1), 0))

    swell = 0.55 + 0.45 * load
    mix = 0.55 * tone * (1 - 0.35 * load) + 0.5 * _unit(growl) * swell + 0.25 * body * swell + 0.12 * _unit(grit) * load
    return finish(np.tanh(1.25 * mix), 0.8)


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
