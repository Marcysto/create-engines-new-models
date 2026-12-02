"""The starter motor's sounds, for generate_sounds.py (imported as starter_sounds):

  starter_whir     a seamless loop of a geared starter motor turning an engine over: a smooth armature whine, a soft
                   commutator hum, the reduction gears' low growl and the pinion's irregular rattle on the ring gear.
                   Steady: the game bends its pitch with the crank's speed and dips it with every stroke.
  starter_chug1..3 one compression stroke against the motor: a gruff, sagging 'rrup'; the game plays one per stroke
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
    """One second of the motor's own whine under the labouring, that repeats seamlessly. It is steady: the game dips its
    pitch and loudness with every compression stroke (the engine's real ones) and plays a starter_chug on each."""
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


def starter_chug(seed, pitch):
    """One compression stroke against the motor: the pinion lurching as the piston climbs, a gruff, falling 'rrup'."""
    rng = np.random.default_rng(seed)
    n = int(0.22 * SR)
    t = np.arange(n) / SR

    # The armature slows as it takes the load: a tone sagging in pitch, rough with the teeth's lash
    freq = pitch * (210 - 95 * (1 - np.exp(-t / 0.05)))
    phase = 2 * np.pi * np.cumsum(freq) / SR
    tone = sum(np.sin(k * phase) / k for k in range(1, 5))
    lash = 0.7 + 0.3 * np.sin(2 * np.pi * 45 * t)
    growl = lowpass(rng.standard_normal(n), 520 * pitch) * np.exp(-t / 0.07)
    thud = np.sin(2 * np.pi * (60 + 40 * np.exp(-t / 0.02)) * pitch * t) * np.exp(-t / 0.05)
    tick = band(rng.standard_normal(n), 1500, 5000, 2) * np.exp(-t / 0.006)

    env = np.minimum(t / 0.006, 1) * np.exp(-t / 0.09)
    mix = 0.6 * _unit(tone) * lash * env + 0.7 * _unit(growl) + 0.6 * thud + 0.25 * _unit(tick)
    return finish(np.tanh(1.3 * mix), 0.8)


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
    "starter_chug1": lambda: starter_chug(61, 1.0),
    "starter_chug2": lambda: starter_chug(67, 0.92),
    "starter_chug3": lambda: starter_chug(71, 1.08),
    "starter_engage": starter_engage,
    "starter_release": starter_release,
}
