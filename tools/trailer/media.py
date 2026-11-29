"""What the trailer's scripts share: where things are, how ffmpeg is found, and WAV files in and out.

numpy is imported only where it is used, so record.py can load this before it knows that its sound packages are there.
"""
import os
import shutil
import sys
import wave
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
RATE = 48000  # samples a second of the game's recording, the hits and the mix


def find_ffmpeg():
    """ffmpeg on the PATH, else the copy winget installed; stops with how to install it."""
    found = shutil.which("ffmpeg")
    if found:
        return found
    packages = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for candidate in sorted(packages.glob("Gyan.FFmpeg*/**/bin/ffmpeg.exe")):
        return str(candidate)
    sys.exit("ffmpeg not found: winget install Gyan.FFmpeg")


def ffmpeg_command(ffmpeg, *arguments):
    """An ffmpeg command line that overwrites its output and prints only errors."""
    return [ffmpeg, "-y", "-hide_banner", "-loglevel", "error", *arguments]


def read_wav(path):
    """A 16-bit WAV at RATE as floats of (samples, 2); a mono file is doubled."""
    import numpy as np
    with wave.open(str(path), "rb") as f:
        if f.getsampwidth() != 2 or f.getframerate() != RATE:
            sys.exit(f"{path}: expected a 16-bit WAV at {RATE} Hz")
        channels = f.getnchannels()
        data = np.frombuffer(f.readframes(f.getnframes()), dtype="<i2").astype(np.float64) / 32768
    return data.reshape(-1, channels)[:, :2] if channels >= 2 else np.repeat(data[:, None], 2, axis=1)


def write_wav(path, audio, rate=RATE):
    """Writes floats of (samples, 2) in -1..1 (clipped) as a 16-bit stereo WAV."""
    import numpy as np
    with wave.open(str(path), "wb") as f:
        f.setnchannels(2)
        f.setsampwidth(2)
        f.setframerate(rate)
        f.writeframes((np.clip(audio, -1, 1) * 32767).astype("<i2").tobytes())


def convolve(x, impulse):
    """The full convolution of two signals by FFT, in an array of the next power of two: the caller takes the length it wants."""
    import numpy as np
    size = 1
    while size < len(x) + len(impulse):
        size *= 2
    return np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(impulse, size), size)
