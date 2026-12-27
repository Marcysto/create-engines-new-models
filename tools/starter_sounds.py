"""The starter motor's sounds, for generate_sounds.py (imported as starter_sounds):

  starter_whir     a steady loop of the motor's whine. Not played: the game streams a starter from StarterSynth (Java),
                   which follows the engine's real compression strokes; this recording only stands behind the event.
  starter_engage   the solenoid throwing the pinion into the ring gear: a click, then one broad clank as the teeth meet.
                   Not played since the streamed voice has its own taking hold; kept, as its sound event is
  starter_release  the pinion backing out: a clack as the solenoid drops, and the pinion stopping behind it

The last two were set beside recordings of real starters (docs/DESIGN.md), none of which ships.
"""
import numpy as np

from sound_dsp import SR, band, finish, struck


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


# How strong a clank on the bell housing is across the range: ten recorded starters throwing in, the middle of the lot
HOUSING = [(180, -17), (300, -13), (600, -6), (1100, 0), (2000, -1), (3500, -7), (6500, -16)]
# The solenoid's own small case
CASE = [(900, -10), (1800, -2), (3500, 0), (7000, -8)]


def starter_engage(seed=41):
    """The solenoid throwing the pinion into the ring gear: its plunger's click, then one broad clank with the teeth
    bouncing into mesh behind it."""
    rng = np.random.default_rng(seed)
    n = int(0.26 * SR)
    t = np.arange(n) / SR
    mix = 0.3 * struck(rng, n, 0.0, CASE, 40, 0.0022)
    for at, level in ((0.013, 1.0), (0.027, 0.4), (0.038, 0.24), (0.047, 0.12)):
        mix += level * struck(rng, n, at, HOUSING, 90, 0.0065)
    # The housing's own weight under the clank: low, soft and gone in a few hundredths
    late = np.maximum(t - 0.013, 0)
    thud = band(rng.standard_normal(n), 110, 320, 2) * (t >= 0.013) * np.minimum(late / 0.003, 1) * np.exp(-late / 0.018)
    mix += 0.16 * np.max(np.abs(mix)) * _unit(thud)
    return finish(mix, 0.85)


def starter_release(seed=43):
    """The motor let go: the solenoid drops, and the pinion slides back off the gear and stops. No motor winding down: in
    the recordings it is gone within a twentieth of a second, and the crank rocking after it is StarterSynth's."""
    rng = np.random.default_rng(seed)
    n = int(0.22 * SR)
    t = np.arange(n) / SR
    mix = 0.7 * struck(rng, n, 0.0, CASE, 60, 0.003)
    slide = band(rng.standard_normal(n), 900, 3800, 2) * np.clip(t / 0.008, 0, 1) * (t < 0.03) * np.exp(-t / 0.02)
    mix += 0.07 * np.max(np.abs(mix)) * _unit(slide)
    mix += 0.8 * struck(rng, n, 0.03, HOUSING, 80, 0.0045) + 0.2 * struck(rng, n, 0.044, HOUSING, 60, 0.004)
    return finish(mix, 0.8)


SOUNDS = {
    "starter_whir": starter_loop,
    "starter_engage": starter_engage,
    "starter_release": starter_release,
}
