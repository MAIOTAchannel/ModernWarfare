"""紹介動画の音楽を合成する。重い戦場の曲: 大太鼓の群・低い金管・低弦の刻み・軍隊の小太鼓・声の持続音。
使い方: python tools/camera/music.py <出力.wav> <秒>"""
import sys
import wave

import numpy as np

SR = 48000
BPM = 84
B = 60 / BPM
rng = np.random.default_rng(11)


def t(d): return np.arange(int(SR * d)) / SR
def hz(m): return 440 * 2 ** ((m - 69) / 12)


def band(x, lo, hi):
    n = len(x)
    f = np.fft.rfftfreq(n * 2, 1 / SR)
    g = 1 / np.sqrt(1 + (f / hi) ** 4)
    if lo:
        g = g * (1 - 1 / np.sqrt(1 + (f / lo) ** 4))
    return np.fft.irfft(np.fft.rfft(x, n * 2) * g)[:n]


def noise(d, lo, hi):
    x = band(rng.normal(size=int(SR * d)), lo, hi)
    return x / (np.std(x) * 3)


class Bus:
    def __init__(self, n): self.a = np.zeros((2, n))

    def put(self, x, at, gain=1.0, pan=0.0):
        i = int(at * SR)
        n = self.a.shape[1]
        if i >= n or i < 0:
            return
        x = x[:n - i] * gain
        self.a[0, i:i + len(x)] += x * np.cos((pan + 1) * np.pi / 4) * 1.41
        self.a[1, i:i + len(x)] += x * np.sin((pan + 1) * np.pi / 4) * 1.41


def taiko(f=52, d=1.6, hard=1.0):
    """大太鼓: 皮の低い響きと、撥の当たり"""
    x = t(d)
    y = np.sin(2 * np.pi * (f * x + f * .045 * (1 - np.exp(-x * 22)))) * np.exp(-x * 3.6)
    y += .5 * np.sin(2 * np.pi * f * 1.59 * x) * np.exp(-x * 7) + .25 * np.sin(2 * np.pi * f * 2.3 * x) * np.exp(-x * 11)
    y += noise(d, 60, 420) * np.exp(-x * 16) * .9 * hard + noise(d, 400, 2200) * np.exp(-x * 70) * .5 * hard
    return np.tanh(y * 1.5)


def snare(d=.28):
    """軍隊の小太鼓(低め・響き線は控えめ)"""
    x = t(d)
    return noise(d, 300, 4200) * np.exp(-x * 20) + np.sin(2 * np.pi * 150 * x) * np.exp(-x * 26) * .7


def brass(m, d, a=.12, r=.35, bright=9.0, det=(.0, .003, -.004), growl=0.0):
    """低い金管: 強く吹くほど倍音が開く"""
    x = t(d + r)
    e = np.clip(x / a, 0, 1) ** 1.4 * np.clip((d + r - x) / r, 0, 1) ** 1.5
    y = np.zeros(len(x))
    for k in det:
        f = hz(m) * (1 + k) * (1 + .0025 * np.sin(2 * np.pi * 4.6 * x + k * 900) * np.clip((x - .5) / .8, 0, 1))
        p = 2 * np.pi * np.cumsum(f) / SR + k * 700
        for h in range(1, 26):
            if hz(m) * h > 5200:
                break
            y += np.sin(p * h) / h ** .75 * np.exp(-h / (1.2 + bright * e))
    y *= e / len(det)
    if growl:
        y = np.tanh(y * (1 + growl)) * (1 + .12 * np.sin(2 * np.pi * 27 * x))
    return y


def bow(m, d=.3):
    """低弦の短い刻み"""
    x = t(d)
    y = sum(np.sin(2 * np.pi * hz(m) * (1 + k) * h * x + h * k * 500) / h for k in (-.003, .002, .005) for h in range(1, 15) if hz(m) * h < 3200)
    return (y / 3 + noise(d, 300, 2000) * .25) * np.clip(x / .012, 0, 1) * np.exp(-x * 8.5)


def voice(m, d, a=1.0, r=1.2):
    """男声のような持続音(「お」の形)"""
    x = t(d + r)
    e = np.clip(x / a, 0, 1) * np.clip((d + r - x) / r, 0, 1)
    y = np.zeros(len(x))
    for k in (-.006, -.002, .003, .007):
        p = 2 * np.pi * np.cumsum(hz(m) * (1 + k) * (1 + .004 * np.sin(2 * np.pi * (4.7 + k * 60) * x + k * 999))) / SR
        for h in range(1, 14):
            f = hz(m) * h
            y += np.sin(p * h + k * h * 300) * (np.exp(-((f - 420) / 170) ** 2) + .5 * np.exp(-((f - 780) / 200) ** 2) + .12 / h)
    return y / 5 * e


def space(a, size, wet, hi):
    """大きな空間の響き"""
    d = size * 2.5
    n = a.shape[1]
    out = a.copy()
    for c in range(2):
        ir = band(rng.normal(size=int(SR * d)), 70, hi) * np.exp(-t(d) / size * 1.9) * np.clip(t(d) / .025, 0, 1)
        ir /= np.sqrt(np.sum(ir ** 2))
        m = n + len(ir)
        out[c] += np.fft.irfft(np.fft.rfft(a[c], m) * np.fft.rfft(ir, m), m)[:n] * wet
    return out


def make(secs):
    n = int(SR * secs)
    drums, low, high = Bus(n), Bus(n), Bus(n)
    bar = 4 * B
    bars = int(np.ceil(secs / bar))
    roots = (38, 38, 34, 31, 38, 36, 34, 33)                                   # D D B♭ G / D C B♭ A
    thirds = (3, 3, 4, 3, 3, 4, 4, 4)
    tune = ((62, 4), (65, 2), (64, 2), (62, 3), (60, 1), (58, 4), (57, 2), (58, 2), (62, 4), (65, 2), (67, 2), (69, 4), (68, 2), (69, 2))
    big = bars - 9                                                              # 山場の始まり
    for b in range(bars):
        at, r = b * bar, roots[b % 8]
        last = b >= bars - 2
        heat = 0 if b < 3 else 1 if b < 7 else 2 if b < big else 3             # 盛り上がりの段階
        # 地鳴り
        x = t(bar + .6)
        e = np.clip(x / .3, 0, 1) * np.clip((bar + .6 - x) / .6, 0, 1)
        low.put((np.sin(2 * np.pi * hz(r) * x) + .5 * np.sin(2 * np.pi * hz(r - 12) * x) + noise(bar + .6, 30, 130) * .35) * e, at, .20)
        for m, p in ((r + 12, -.5), (r + 19, .5), (r + 24 + thirds[b % 8] - 12 * (b % 8 in (0, 1, 4)), 0)):
            high.put(voice(m, bar), at, .07 + .025 * heat, p)
        # 金管のうなり
        if b % 4 == 0 or heat == 3 and b % 2 == 0 or last:
            for m, g in ((r - 12, .30), (r, .34), (r + 7, .16)):
                low.put(brass(m, 1.9 if not last else 3.4, .05, 1.2, 11, (0, .006, -.007), 2.2), at, g * (.62 + .13 * heat))
            drums.put(taiko(38, 3.0), at, .85)
            drums.put(noise(2.4, 35, 220) * np.exp(-t(2.4) * 1.7), at, .55)
        if last:
            continue
        # 大太鼓の群
        hits = {0: ((0, 1.),), 1: ((0, 1.), (2.5, .6), (3, .75)), 2: ((0, 1.), (.75, .55), (1.5, .8), (2.5, .6), (3, .9), (3.5, .6)),
                3: ((0, 1.), (.5, .5), (.75, .6), (1.5, .85), (2, .8), (2.5, .6), (2.75, .6), (3, .95), (3.5, .7), (3.75, .6))}[heat]
        for q, g in hits:
            for k, p in ((0, -.35), (1, .35), (2, 0)):                         # 3人でわずかにずれる
                drums.put(taiko((50, 56, 44)[k] * rng.uniform(.98, 1.02)), at + q * B + rng.uniform(0, .014), g * .36, p)
        # 低弦の刻み
        if heat:
            seq = (0, 0, 12, 0, 1, 0, 12, 0) if b % 2 == 0 else (0, 0, 12, 0, 3, 1, 0, -1)
            for q in range(16 if heat > 1 else 8):
                s = 4 if heat > 1 else 2
                low.put(bow(r + (12 if r < 36 else 0) + seq[q % 8]), at + q * B / s, (.30 if q % 4 == 0 else .17) * (.75 + .12 * heat), -.25 if q % 2 else .15)
        # 小太鼓
        if heat > 1:
            for q in (0, .75, 1, 1.5, 1.75, 2, 2.75, 3, 3.25, 3.5, 3.75):
                drums.put(snare(), at + q * B + rng.uniform(0, .006), .13 if q % 1 else .2, .3)
            if b % 4 == 3:
                for q in range(16):                                            # 次の小節へ膨らむ連打
                    drums.put(snare(.16), at + 2 * B + q * B / 8, .04 + .016 * q, .3)
        # 主題(金管の斉奏)
        if b == 1:
            high.put(brass(50, 2 * bar - B, .5, 1.2, 4), at, .20, -.2)
    q, k = 3 * 4, 0
    while q < (bars - 3) * 4:
        m, d = tune[k % len(tune)]
        g = .15 if q < 7 * 4 else .24 if q < big * 4 else .32
        for o, h in ((-12, 1), (0, .55), (-24, .5)) if q >= 7 * 4 else ((-12, 1),):
            high.put(brass(m + o, d * B * .96, .09, .3, 6 if q < 7 * 4 else 9), q * B, g * h, .2 if o else -.2)
        q, k = q + d, k + 1
    s = space(drums.a, 1.5, .34, 1600) + space(low.a, 1.2, .18, 1200) * .95 + space(high.a, 2.2, .5, 2600)
    s *= np.minimum(1, np.arange(n) / SR / .25) * np.minimum(1, (n - np.arange(n)) / SR / 2.6)
    s = s / np.percentile(np.abs(s), 99.7)
    s = np.tanh(s * .95)
    return s / np.abs(s).max() * .88


if __name__ == "__main__":
    s = make(float(sys.argv[2]))
    with wave.open(sys.argv[1], "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((s.T * 32767).astype("<i2").tobytes())
