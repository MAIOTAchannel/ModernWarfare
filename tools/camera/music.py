"""紹介動画の音楽を合成する。使い方: python tools/camera/music.py <出力.wav> <秒>"""
import sys
import wave

import numpy as np

SR = 48000
rng = np.random.default_rng(7)
BPM = 112
B = 60 / BPM
out, secs = sys.argv[1], float(sys.argv[2])
n = int(SR * secs)
L, R = np.zeros(n), np.zeros(n)


def put(x, at, gain=1.0, pan=0.0):
    i = int(at * SR)
    if i >= n:
        return
    x = x[: n - i] * gain
    L[i:i + len(x)] += x * (1 - max(0, pan))
    R[i:i + len(x)] += x * (1 + min(0, pan))


def t(d):
    return np.arange(int(SR * d)) / SR


def lp(x, k):
    """なめらかにする(移動平均を2回)"""
    w = np.ones(k) / k
    return np.convolve(np.convolve(x, w, "same"), w, "same")


def hz(m):
    return 440 * 2 ** ((m - 69) / 12)


def kick():
    x = t(.45)
    return np.sin(2 * np.pi * (45 * x + 22 * (1 - np.exp(-x * 28)) / 6)) * np.exp(-x * 8)


def tom(f):
    x = t(.6)
    return (np.sin(2 * np.pi * (f * x + 3 * (1 - np.exp(-x * 20)))) + lp(rng.normal(size=len(x)), 40) * .8) * np.exp(-x * 7)


def snare():
    x = t(.3)
    return (rng.normal(size=len(x)) * .5 * np.exp(-x * 18) + np.sin(2 * np.pi * 185 * x) * .5 * np.exp(-x * 22))


def hat():
    x = t(.06)
    y = rng.normal(size=len(x))
    return (y - lp(y, 6)) * np.exp(-x * 70)


def saw(m, d, det=.004, cut=14, a=.02, r=.1):
    x = t(d)
    y = sum(((hz(m) * (1 + k * det) * x + k * .31) % 1) * 2 - 1 for k in (-1, 0, 1)) / 3
    e = np.minimum(1, x / a) * np.minimum(1, (d - x) / r)
    return lp(y, cut) * e


def hit():
    x = t(3)
    return (np.sin(2 * np.pi * (36 * x + 5 * (1 - np.exp(-x * 9)))) + lp(rng.normal(size=len(x)), 90) * 2.2) * np.exp(-x * 1.9)


def rise(d):
    x = t(d)
    y = rng.normal(size=len(x))
    return (y - lp(y, 24)) * (x / d) ** 2.5 * .5


chords = [(50, 57, 62, 65), (46, 53, 58, 65), (48, 55, 60, 64), (45, 52, 57, 61)]          # Dm B♭ C A
bars = int(secs / (4 * B)) + 1
intro, tail = 4, bars - 4
for b in range(bars):
    at, c = b * 4 * B, chords[(b // 2) % 4]
    for k, m in enumerate(c):
        put(saw(m, 4 * B + .1, cut=40 if b < intro else 22, a=.5, r=.4), at, .085, (-.4, .4, -.2, .2)[k])
    if b % 8 == 0:
        put(hit(), at, .55)
    if intro <= b < tail or b >= tail and b < bars - 1 and b % 2 == 0:
        for q in range(8):
            put(saw(c[0] - 12, B / 2 * .9, cut=26), at + q * B / 2, .3)
        for q in range(16):
            put(hat(), at + q * B / 4, .10 if q % 4 == 2 else .05, .3)
        for q in (0, 1.5, 2, 3.5):
            put(kick(), at + q * B, .75)
        for q in (1, 3):
            put(snare(), at + q * B, .35)
        if b % 4 == 3:
            for q, f in enumerate((130, 130, 100, 100, 80, 80, 62, 62)):
                put(tom(f), at + (2 + q / 4) * B, .4, (q - 4) / 8)
        if b >= intro + 8:                                                  # 旋律
            for q, m in ((0, 12), (1.5, 15 if b % 4 < 2 else 14), (2, 19), (3, 17)):
                put(saw(c[0] + m + 12, B * .95, cut=10, a=.01, r=.2), at + q * B, .10, -.15)
    else:
        for q in (0, 2):
            put(tom(60), at + q * B, .35)
    if b == intro - 1:
        put(rise(4 * B), at, .5)
s = np.stack([L, R], 1)
s *= np.minimum(1, np.arange(n) / SR / .4)[:, None] * np.minimum(1, (n - np.arange(n)) / SR / 3)[:, None]
s = np.tanh(s * 1.1) / np.abs(np.tanh(s * 1.1)).max() * .85
with wave.open(out, "wb") as w:
    w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((s * 32767).astype("<i2").tobytes())
