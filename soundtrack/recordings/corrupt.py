#!/usr/bin/env python3
"""Makes the "corrupted" takes of the ambience, like the End's music in Minecraft: worn tape, stutters, lag, static.

Every fault is made out of the recording itself. The static is no noise laid on top: it is the recording's
own samples in the wrong order, so it swells and dies with the sound, and silence stays silent.

    corrupt.py take  in.wav out.wav SEED                 a damaged copy of the same length
    corrupt.py piece in.wav out.wav SEED START SPEED     six slow, bass-heavy seconds of a song from START

Needs numpy and scipy. Files are 44100 Hz wav (32 bit float out). The loudness is set afterwards.
"""
import sys
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, fftconvolve, sosfilt, sosfiltfilt

SR = 44100


def load(path):
    rate, x = wavfile.read(path)
    assert rate == SR, rate
    if x.dtype != np.float32 and x.dtype != np.float64:
        x = x / np.iinfo(x.dtype).max
    return (x if x.ndim == 2 else x[:, None]).astype(np.float64)


def low(x, hz, order=2):
    return sosfiltfilt(butter(order, hz, "low", fs=SR, output="sos"), x, axis=0)


def band(x, a, b):
    return sosfilt(butter(2, [a, b], "band", fs=SR, output="sos"), x, axis=0)


def read_at(x, where):
    """The samples at these places, which need not be whole."""
    where = np.clip(where, 0, len(x) - 1)
    return np.stack([np.interp(where, np.arange(len(x)), x[:, c]) for c in range(x.shape[1])], axis=1)


def hump(n, edge):
    """1 in the middle, and down to 0 at both ends, so that nothing clicks."""
    edge = max(1, min(edge, n // 2))
    w = np.ones(n)
    ramp = 0.5 - 0.5 * np.cos(np.pi * (np.arange(edge) + 0.5) / edge)
    w[:edge], w[n - edge:] = ramp, ramp[::-1]
    return w[:, None]


def patch(x, at, new, edge=200):
    """Puts something else over a stretch of the recording."""
    new = new[:len(x) - at]
    w = hump(len(new), edge)
    x[at:at + len(new)] = x[at:at + len(new)] * (1 - w) + new * w


def tape(x, rng, wow=0.004, lags=0):
    """Runs unevenly. Now and then it all but stops, and then hurries to catch up."""
    t = np.arange(len(x)) / SR
    off = np.zeros(len(x))
    for hz in (0.31, 0.57, 6.3):
        depth = wow if hz < 1 else wow / 40
        off += depth * np.sin(2 * np.pi * hz * rng.uniform(0.85, 1.15) * t + rng.uniform(0, 7))
    for _ in range(lags):
        slow, fast, behind = rng.uniform(0.25, 0.5), rng.uniform(0.7, 1.2), rng.uniform(0.12, 0.28)
        at = rng.uniform(0.3, max(0.4, t[-1] - slow - fast))
        off -= behind * np.interp(t, [at, at + slow, at + slow + fast], [0, 1, 0])
    k = np.hanning(1323)
    off = np.convolve(np.pad(off, 661, "edge"), k / k.sum(), "valid")
    return read_at(x, (t + off) * SR)


def stutter(x, at, rng):
    """Hangs on one moment, a little weaker each time."""
    n = int(rng.uniform(0.06, 0.17) * SR)
    grain = x[at:at + n].copy()
    if len(grain) < n:
        return
    grain *= hump(n, 180)
    fade = rng.uniform(0.8, 0.95)
    patch(x, at, np.concatenate([grain * fade ** k for k in range(rng.integers(3, 8))]))


def static(x, at, rng):
    """The recording's own samples, shuffled within a few thousandths of a second."""
    n = min(int(rng.uniform(0.35, 1.4) * SR), len(x) - at)
    size = int(rng.integers(90, 260))
    n -= n % size
    if n < size:
        return
    order = (np.arange(n).reshape(-1, size))
    order = rng.permuted(order, axis=1).ravel()
    noise = band(x[at:at + n][order], 500, 6500)
    # Held samples of uneven length: the crackle of a bad connection.
    hold = np.repeat(np.arange(0, n, 9), 9)[:n] - rng.integers(0, 7, n // 9 + 1).repeat(9)[:n]
    crackle = x[at:at + n][np.clip(hold, 0, n - 1)]
    flicker = np.interp(np.arange(n), np.linspace(0, n, 14), rng.uniform(0.25, 1, 14))[:, None]
    much = rng.uniform(0.45, 0.8) * flicker
    patch(x, at, x[at:at + n] * (1 - 0.6 * much) + 0.35 * crackle * much + 1.1 * noise * much, n // 4)


def gaps(x, at, rng):
    """Drops out for an instant, several times."""
    for _ in range(rng.integers(2, 6)):
        n = int(rng.uniform(0.012, 0.055) * SR)
        if at + n >= len(x):
            return
        x[at:at + n] *= 1 - 0.95 * hump(n, 130)
        at += n + int(rng.uniform(0.02, 0.12) * SR)


def backwards(x, at, rng):
    n = min(int(rng.uniform(0.25, 0.7) * SR), len(x) - at)
    patch(x, at, x[at:at + n][::-1].copy(), n // 5)


def sink(x, at, rng):
    """Its pitch slides down and comes back."""
    n = min(int(rng.uniform(0.6, 1.3) * SR), len(x) - at)
    speed = 1 - rng.uniform(0.2, 0.45) * np.hanning(n)
    patch(x, at, read_at(x[at:at + n], np.cumsum(speed)), n // 6)


def ghost(x, rng, much):
    """A dark, slow echo of itself an octave down, far away."""
    slow = read_at(x, np.arange(len(x)) * 0.5 + len(x) * rng.uniform(0, 0.4))
    n = int(1.6 * SR)
    room = rng.standard_normal((n, 1)) * np.exp(-np.arange(n) / SR / 0.35)[:, None]
    wet = low(np.stack([fftconvolve(slow[:, c] * 0.6 + x[:, c] * 0.6, room[:, 0])[:len(x)] for c in range(x.shape[1])], axis=1), 900)
    level = np.sqrt(np.mean(wet ** 2)) or 1
    return x + wet * much * np.sqrt(np.mean(x ** 2)) / level


FAULTS = ((stutter, 0.27), (static, 0.27), (gaps, 0.14), (backwards, 0.12), (sink, 0.2))


def damage(x, rng, between):
    """Something goes wrong every few seconds; for the rest it plays on."""
    x = x.copy()
    at = rng.uniform(0.3, 0.3 + between[0])
    while at < len(x) / SR - 0.4:
        fault = FAULTS[rng.choice(len(FAULTS), p=[p for _, p in FAULTS])][0]
        fault(x, int(at * SR), rng)
        at += rng.uniform(*between)
    return x


def ends(x, first, last):
    x[:int(first * SR)] *= np.linspace(0, 1, int(first * SR))[:, None]
    x[-int(last * SR):] *= np.linspace(1, 0, int(last * SR))[:, None]
    return x


def take(x, rng):
    seconds = len(x) / SR
    x = tape(x, rng, lags=max(1, round(seconds / 9)))
    x = damage(x, rng, (1.2, 3.2))
    x = low(ghost(x, rng, 0.35), 7000, 1)
    return ends(x, 0.05, 0.25)


def piece(x, rng, start, speed):
    n = 6 * SR
    x = read_at(x, start * SR + np.arange(n) * speed)
    # Cut into short bits, some of which come back in the wrong place.
    bit = int(SR * rng.uniform(0.28, 0.42))
    for k in range(1, n // bit):
        if rng.random() < 0.3:
            other = rng.integers(0, k) * bit
            patch(x, k * bit, x[other:other + bit].copy(), 600)
    x = low(x, 1500) + 1.6 * low(x, 130)
    x = np.tanh(1.5 * x / np.max(np.abs(x))) / 1.5
    x = tape(x, rng, wow=0.006, lags=1)
    x = damage(x, rng, (0.6, 1.5))
    x = low(ghost(x, rng, 0.8), 3500, 1)
    return ends(x, 0.5, 1.6)


def main(a):
    x, rng = load(a[2]), np.random.default_rng(int(a[4]))
    x = take(x, rng) if a[1] == "take" else piece(x, rng, float(a[5]), float(a[6]))
    x -= x.mean(axis=0)
    wavfile.write(a[3], SR, (x / max(1, np.max(np.abs(x)))).astype(np.float32))


if __name__ == "__main__":
    main(sys.argv)
