"""The forced-induction sounds, for generate_sounds.py: the turbo's whistle, its blow-off valve and the supercharger's
whine.

The two loops are also made live inside an engine's note (BoostWhine.java), to the same recipe: the same tones (whole
hertz, so a one-second loop has no seam), the same bands of noise and the same weights. Change them in both places.
NoteDeliveryTest and BoostSoundsTest hold the recordings and the live voices to each other.
"""
import numpy as np

from sound_dsp import SR, band, finish, highpass, lowpass

TAU = 2 * np.pi


def noise_band(rng, n, centre, width, passes=2):
    """A band of noise that repeats every n samples, at an RMS of 1, with the spread of `passes` band-pass filters in a
    row (each `width` Hz wide at half power), which is what the live voice runs."""
    freqs = np.maximum(np.fft.rfftfreq(n, 1 / SR), 1e-3)
    shape = (1 + (centre / width * (freqs / centre - centre / freqs)) ** 2) ** (-passes / 2)
    spectrum = shape * np.exp(1j * rng.uniform(0, TAU, len(freqs)))
    spectrum[0] = 0
    out = np.fft.irfft(spectrum, n)
    return out / np.sqrt(np.mean(out ** 2))


def wander(rng, n, hz):
    """Slow noise that repeats every n samples, at an RMS of 1, with the spread of two one-pole low-passes at `hz`."""
    freqs = np.fft.rfftfreq(n, 1 / SR)
    spectrum = 1 / (1 + (freqs / hz) ** 2) * np.exp(1j * rng.uniform(0, TAU, len(freqs)))
    spectrum[0] = 0
    out = np.fft.irfft(spectrum, n)
    return out / np.sqrt(np.mean(out ** 2))


def tone(t, hz, turns=0.0):
    return np.sin(TAU * (hz * t + turns))


def loop(mix, drive, peak=0.8):
    """Eased into a soft clip, then to the level the live voice plays at: a peak of about 0.8."""
    return finish(np.tanh(drive * mix), peak)


# The wheel's unsteadiness: how far the whistle's phase strays, in turns, how fast (hertz), and the same of its strength
STRAYS, STRAY_HZ = 0.2, 16
FLICKER, FLICKER_HZ = 0.3, 22
# The orders of the shaft either side of the blades' own: no two blades are quite alike, so the wheel buzzes as it whistles
BUZZ = ((1333, 0.035, 0.12), (1667, 0.07, 0.44), (2333, 0.06, 0.71), (2667, 0.03, 0.27))


def turbo_loop():
    """A turbo on song. Beside recordings of real ones, whose whistle stands only about 10 dB out of the breath round it and
    flickers by a few from one moment to the next, a pure tone is a beep. So the wheel's note strays and flickers, most of
    it is a narrow band of singing air, the shaft's other orders buzz faintly round it, and the rush of air is chopped by the
    blades. Two overtones and that rush are its high end. At the game's pitch 1 the whistle sits at 2 kHz; the wheel
    running up bends it from under half that to above."""
    rng = np.random.default_rng(3)
    n = SR
    t = np.arange(n) / SR
    stray = STRAYS * wander(rng, n, STRAY_HZ)
    flicker = np.maximum(0.1, 1 + FLICKER * wander(rng, n, FLICKER_HZ))
    core = tone(t, 2000, stray) * flicker
    core = core + 0.2 * tone(t, 4000, 2 * stray + 0.2) * flicker
    buzz = sum(level * tone(t, hz, hz / 2000 * stray + turns) for hz, level, turns in BUZZ)
    breath = noise_band(rng, n, 2000, 90)
    second = noise_band(rng, n, 4000, 260)
    under = noise_band(rng, n, 1000, 160)
    # One pass only: its slopes are gentle, so it reaches right to the top
    air = noise_band(rng, n, 4873, 7000, 1) * (1 + 0.45 * tone(t, 2000, stray)) * (1 + 0.2 * wander(rng, n, 9))
    whoosh = noise_band(rng, n, 520, 420)
    mix = 0.3 * core + 0.42 * buzz + 0.3 * breath + 0.1 * second + 0.08 * under + 0.21 * air + 0.13 * whoosh
    return loop(mix, 0.92, 0.77)


# The blower's lobe tone and its soft overtones, and the growl: copies of them 48 Hz either side
LOBES = ((520, 1.0, 0.0), (1040, 0.4, 0.31), (1560, 0.17, 0.67), (2080, 0.05, 0.12))
GROWL = ((472, 0.14, 0.55), (568, 0.11, 0.23), (992, 0.05, 0.79), (1088, 0.04, 0.45))
# The drive gears' mesh, which is no multiple of the lobe tone, kept far under it
MESH = ((1361, 0.05, 0.9),)
# How far the shaft strays, in turns of the lobe tone, and how fast; and how hard each lobe chops the air it carries
SHAFT_STRAYS, SHAFT_HZ = 0.03, 8
CHOP = 0.75


def supercharger_loop():
    """A roots blower in the way of a supercharged Hemi's, made to be lived with: it plays as long as its shaft turns. A
    rounded tone at the rate its lobes pass, with little above it; under it a low thrum, and round it the air it moves, let
    go a lobeful at a time, so the whir is chopped at the whine's own rate and the two are heard as one machine, where
    steady hiss beside steady tones was heard as an organ. The belt never pulls quite evenly. At the game's pitch 1 the
    whine sits at 520 Hz."""
    rng = np.random.default_rng(5)
    n = SR
    t = np.arange(n) / SR
    stray = SHAFT_STRAYS * wander(rng, n, SHAFT_HZ)
    whine = sum(level * tone(t, hz, hz / 520 * stray + turns) for hz, level, turns in LOBES + GROWL + MESH)
    whine = whine * (1 + 0.04 * wander(rng, n, 11))
    thrum = tone(t, 87, 0.17 * stray + 0.11) + 0.5 * tone(t, 174, 0.33 * stray + 0.62) + 0.2 * tone(t, 261, 0.5 * stray + 0.35)
    chop = 1 + CHOP * tone(t, 520, stray + 0.1)
    sing = noise_band(rng, n, 520, 90)
    overtone = noise_band(rng, n, 1040, 170)
    whir = noise_band(rng, n, 1500, 1500) * chop
    # The blower breathing in through the throttle body, which a supercharged V8 has under its whine; it swells slowly
    inhale = noise_band(rng, n, 800, 500) * chop * (0.85 + 0.15 * tone(t, 2, 0.4))
    mix = 0.25 * whine + 0.13 * thrum + 0.06 * sing + 0.05 * overtone + 0.105 * whir + 0.09 * inhale
    return loop(mix, 1.35)


# Each take: its noise, how fast the flutter starts and where it slows to (swells a second), and when it sets in
TAKES = (
    dict(seed=19, quick=23.5, slow=11.0, onset=0.035),
    dict(seed=23, quick=27.5, slow=13.0, onset=0.03),
    dict(seed=41, quick=20.0, slow=9.5, onset=0.045),
)
# The blow-off is cut off below this, so that its body never turns into a thud
AIR_FLOOR_HZ = 220
# How much of each part still gets out between one swell and the next: its top all but closes, its body hardly moves
TOP_BETWEEN, AIR_BETWEEN, BODY_BETWEEN = 0.2, 0.27, 0.4
# The note of the compressor's blades going by, in hertz: where it starts, where it is falling to and how fast (seconds)
BLADES_FROM = 4400
BLADES_TO = 2900
BLADES_FALL = 0.4
# How loud the blades are; they are breath and not a tone, and under the air
BLADES = 1.45
# How many of them there are, which sets the shaft's own rate, and how hard its turning tears at the air
BLADE_COUNT = 6
TEAR = 0.5


def flutter(rng, t, quick, slow, onset):
    """How far through each swell the stream is (0 to 1, a whole number at its emptiest) and how strong that swell is.
    They come slower and slower, no two gaps or swells quite alike."""
    turns, sizes = np.zeros(len(t)), np.ones(len(t))
    # The first is already on its way up as the valve opens
    at = onset
    while at < t[-1]:
        gap = jittered(rng, 1 / (slow + (quick - slow) * np.exp(-at / 0.36)), 0.05)
        here = (t >= at) & (t < at + gap)
        turns[here] = (t[here] - at) / gap
        sizes[here] = rng.uniform(0.75, 1.1)
        at += gap
    return turns, sizes


def jittered(rng, value, share):
    return value * (1 + share * rng.uniform(-1, 1))


def turbo_blowoff(seed, quick, slow, onset):
    """The throttle shut on a turbo still spinning: the charge has nowhere to go, so it bursts back out through the
    compressor, again and again, "tu-tu-tu-tu". Set beside a recording of one: soft pulses some 20 a second and slowing,
    in which the top of the sound opens and shuts by 13 to 18 dB, its middle by about half that and its body hardly, and
    with the blades heard in every pulse as a breathy note stepping down as the wheel slows. It is one stream of air
    swelling and easing, soft at both ends and never shut off, so that it does not sound like things striking each other."""
    rng = np.random.default_rng(seed)
    n = int(1.05 * SR)
    t = np.arange(n) / SR
    rise = np.sin(0.5 * np.pi * np.clip(t / 0.01, 0, 1)) ** 2

    turns, sizes = flutter(rng, t, quick, slow, onset)
    # A raised cosine, leant forward so that each swell comes a little quicker than it goes
    swell = 0.5 - 0.5 * np.cos(TAU * turns ** 0.85)
    # How far the stream has started to flutter, from not at all to wholly
    broken = np.clip((t - onset) / 0.03, 0, 1)

    def stream(between, narrow):
        return 1 + broken * (between + (1.35 - between) * sizes * swell ** narrow - 1)

    def unit(x):
        return x / np.std(x)

    # The wheel runs down, and each swell loads it and lets it go: its note sags and springs back a little every time
    unsteady = lowpass(rng.standard_normal(n), 25, 2)
    blades = (BLADES_TO + (BLADES_FROM - BLADES_TO) * np.exp(-t / BLADES_FALL)) * (1 + 0.004 * unit(unsteady))
    blades = blades * (1 + 0.012 * broken * (swell - 0.5))
    turned = np.cumsum(blades) / SR
    # Breath at the blades' note: slow noise carried up to it, some 120 Hz wide, with only a little of the note itself
    breath = (0.8 + unit(lowpass(rng.standard_normal(n), 55, 1))) * np.sin(TAU * turned)
    breath = breath + 0.9 * unit(lowpass(rng.standard_normal(n), 55, 1)) * np.cos(TAU * turned)
    breath = breath + 0.12 * unit(lowpass(rng.standard_normal(n), 160, 1)) * np.sin(2 * TAU * turned)
    # The stalled wheel tears the air once a turn
    torn = 1 + broken * TEAR * np.sin(TAU * turned / BLADE_COUNT)

    pressure = 0.55 * np.exp(-t / 0.3) + 0.45 * np.exp(-t / 0.07)
    lasting = 0.35 * pressure + 0.65 * np.exp(-t / 0.3)
    hiss = unit(band(rng.standard_normal(n), 3000, 10000, 2)) * pressure
    air = unit(band(rng.standard_normal(n), 1100, 3600, 2)) * lasting * torn
    body = unit(band(rng.standard_normal(n), 360, 1300, 2)) * lasting * torn
    # The hollow voice of the pipe it is shoved back up
    pipe = unit(band(rng.standard_normal(n), 520, 760, 1)) * lasting

    mix = (0.115 * hiss + BLADES * 0.1 * breath * lasting) * stream(TOP_BETWEEN, 1.7)
    mix = mix + 0.15 * air * stream(AIR_BETWEEN, 1.4) + (0.2 * body + 0.08 * pipe) * stream(BODY_BETWEEN, 1.2)
    mix = lowpass(highpass(np.tanh(1.1 * mix * rise), AIR_FLOOR_HZ, 4), 12000, 2)
    mix *= np.clip((n - np.arange(n)) / (0.12 * SR), 0, 1)
    return finish(mix)


SOUNDS = {
    "turbo_whistle": turbo_loop,
    "supercharger_whine": supercharger_loop,
    **{"turbo_blowoff" + (str(i + 1) if i else ""): (lambda take=take: turbo_blowoff(**take))
       for i, take in enumerate(TAKES)},
}
