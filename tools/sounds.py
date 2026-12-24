"""効果音をすべて計算で合成し、リソースパックへ ogg と sounds.json を書き出す(外部素材は使わない)。
単体実行: python tools/sounds.py [--sheet]   --sheet は build/preview/_sounds.png に波形一覧を作る"""
import json
import re
import shutil
import subprocess
import sys
import wave
import zlib
from concurrent.futures import ThreadPoolExecutor

import numpy as np

from mwkit import NS, PACK, ROOT

SR = 44100
OUT = PACK / "assets" / NS / "sounds"


# ---- 部品 ----
def t_(dur): return np.arange(int(SR * dur)) / SR
def decay(dur, tau, attack=0.0):
    t = t_(dur)
    e = np.exp(-t / tau)
    return e * np.clip(t / attack, 0, 1) if attack else e


def band(x, lo, hi):
    """周波数領域の緩い帯域通過"""
    n = len(x)
    f = np.fft.rfftfreq(n * 2, 1 / SR)
    g = 1 / np.sqrt(1 + (f / hi) ** 6)
    if lo > 0: g = g * (1 - 1 / np.sqrt(1 + (f / lo) ** 6))
    return np.fft.irfft(np.fft.rfft(x, n * 2) * g)[:n]


def noise(r, dur, lo, hi):
    x = band(r.standard_normal(int(SR * dur)), lo, hi)
    return x / (np.std(x) * 3 + 1e-9)


def sweep(dur, f0, f1, tau):
    t = t_(dur)
    f = f1 + (f0 - f1) * np.exp(-t / tau)
    return np.sin(2 * np.pi * np.cumsum(f) / SR)


def ring(dur, partials, tau):
    """金属の響き(非整数倍音)"""
    t = t_(dur)
    return sum(a * np.sin(2 * np.pi * f * t + i) * np.exp(-t / (tau / (1 + i * .5))) for i, (f, a) in enumerate(partials))


def add(x, y, at=0.0, gain=1.0):
    i = int(at * SR)
    if i + len(y) > len(x): x = np.pad(x, (0, i + len(y) - len(x)))
    x = x.copy()
    x[i:i + len(y)] += y * gain
    return x


def reverb(r, x, size, wet, hi=2500):
    """屋外の反響: 減衰する雑音との畳み込み"""
    ir = noise(r, size * 3, 80, hi) * decay(size * 3, size, .015)
    n = len(x) + len(ir)
    y = np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(ir, n), n)
    y *= np.max(np.abs(x)) / (np.max(np.abs(y)) + 1e-9) * wet
    y[:len(x)] += x
    return y


def finish(x, peak=.9, drive=1.0, fade=.03):
    x = x / (np.max(np.abs(x)) + 1e-9)
    if drive > 1: x = np.tanh(x * drive) / np.tanh(drive)
    x = band(x, 25, 17000)
    n = int(fade * SR)
    x[-n:] *= np.linspace(1, 0, n)
    return x / np.max(np.abs(x)) * peak


def click(r, f=2600, tau=.012, dur=.08):
    """小さな機械音"""
    f, tau = f * .62, tau * 1.25
    return ring(dur, [(f, 1), (f * 1.53, .7), (f * 2.31, .5), (f * .47, .5)], tau) * .6 + noise(r, dur, 500, 5000) * decay(dur, .005) * .9


# ---- 発射・爆発 ----
def gun(r, crack=.02, body=.06, thump=90, power=1.0, tail=.12, wet=.3, bolt=.055, bright=8000, drive=3.0):
    """銃声: 一瞬の破裂 + 胸に来る低い圧 + 屋外に転がる残響。音程が動く成分は栓を抜く音に聞こえるので入れない"""
    f, long = 30 + thump * .35, .25 + tail * 2.2
    d = body * 6 + long
    t = t_(d)
    x = noise(r, d, 700, bright * .55) * decay(d, crack * .7) * .9                                 # 破裂
    x += noise(r, d, 110, 620) * decay(d, body * 1.1, .0015) * 2.2 * power                        # 圧
    x += noise(r, d, 38, 170) * decay(d, body * 1.8, .003) * 1.9 * power                          # 低い響き
    x += np.sin(2 * np.pi * f * t + .6) * decay(d, body * 1.3, .002) * 1.0 * power
    x[:int(.0015 * SR)] += r.uniform(-1, 1, int(.0015 * SR)) * 1.6
    x = np.tanh(x * drive * .45)
    roll = noise(r, d, 60, 900) * decay(d, long * .3, .03) + noise(r, d, 45, 260) * decay(d, long * .42, .06) * 1.2
    for at, g in ((.07, .5), (.13, .38), (.21, .26)):                                              # 地面や建物からの照り返し
        roll = add(roll, noise(r, .2, 90, 700) * decay(.2, .04, .004), at * r.uniform(.85, 1.15) * (1 + tail), g)[:len(x)]
    x += roll * wet * 1.1
    if bolt: x = add(x, click(r, r.uniform(1000, 1300), .014), bolt, .13)
    return finish(x, .95, 1.5, .08)


def cannon(r, f=45, body=.22, tail=.5, wet=.55, metal=.12):
    d = body * 5
    x = noise(r, d, 500, 4000) * decay(d, .03) * .9 + noise(r, d, 45, 600) * decay(d, body) * 2.0
    x += sweep(d, f * 4, f, .05) * decay(d, body * 1.4) * 1.6
    x = np.tanh(x * 2.2)
    if metal: x = add(x, ring(.5, [(230, 1), (391, .8), (640, .5)], .12), .06, metal)
    return finish(reverb(r, x, tail, wet, 1400), .95, 1.6, .15)


def blast(r, f=38, body=.35, tail=.6, wet=.6):
    d = body * 5
    t = t_(d)
    x = noise(r, d, 600, 4500) * decay(d, .05) * .7 + noise(r, d, 32, 500) * decay(d, body, .004) * 2.3
    x += sweep(d, f * 3.5, f, .09) * decay(d, body * 1.3) * 1.5
    crackle = (r.random(len(t)) > .9992) * r.uniform(-1, 1, len(t))           # 破片・土砂
    x += band(crackle, 600, 6000) * 7 * decay(d, body * 1.5, .08)
    return finish(reverb(r, np.tanh(x * 2), tail, wet, 1100), .95, 1.7, .2)


def launch(r, dur=1.1, hiss=.35, f=70, bang=.7, bright=5000):
    """ロケット・ミサイル: 点火の破裂 + 遠ざかる噴射"""
    t = t_(dur)
    x = noise(r, dur, 250, bright) * decay(dur, hiss, .03) * (1 + .35 * noise(r, dur, 5, 40))
    x += noise(r, dur, 60, 400) * decay(dur, hiss * 1.2, .02) * 1.1
    x += (noise(r, dur, 300, 3000) * decay(dur, .03) + sweep(dur, f * 3, f, .03) * decay(dur, .09)) * bang
    x[-int(.25 * SR):] *= np.linspace(1, 0, int(.25 * SR)) ** 2
    return finish(reverb(r, np.tanh(x * 1.6), .3, .3, 1800), .92, 1.3, .12)


def tube(r):
    """擲弾・迫撃砲の鈍い発射音"""
    d = .6
    x = sweep(d, 150, 70, .04) * decay(d, .1) + noise(r, d, 90, 900) * decay(d, .05) * 1.3
    return finish(reverb(r, x, .16, .3), .9, 1.8)


def mortar(r):
    d = .9
    x = sweep(d, 160, 55, .05) * decay(d, .18) * 1.3 + noise(r, d, 70, 1300) * decay(d, .09) * 1.3
    x = add(x, ring(.6, [(330, 1), (810, .6), (1340, .3)], .16), .01, .2)
    return finish(reverb(r, x, .4, .4, 1500), .93, 2, .1)


def railgun(r):
    d = .9
    t = t_(d)
    x = sweep(d, 5200, 180, .05) * decay(d, .11) * .7 + noise(r, d, 1800, 12000) * decay(d, .035)
    x += np.sin(2 * np.pi * 58 * t) * decay(d, .2) * .9
    arc = band((r.random(len(t)) > .996) * r.uniform(-1, 1, len(t)), 2000, 11000) * 4 * decay(d, .22)
    return finish(reverb(r, np.tanh((x + arc) * 2), .35, .35, 4000), .92, 1.4, .1)


def laser(r):
    d = .38
    t = t_(d)
    x = sum(np.sin(2 * np.pi * f * t + 1.5 * np.sin(2 * np.pi * 97 * t)) * a for f, a in [(1240, 1), (1861, .6), (3105, .3)])
    x = x * decay(d, .12, .004) + noise(r, d, 3000, 12000) * decay(d, .05) * .6
    return finish(x, .7)


def flare(r):
    d = .9
    x = noise(r, d, 900, 9000) * decay(d, .28, .01) + sweep(d, 260, 120, .03) * decay(d, .05) * 1.2
    return finish(x, .8, 1.3, .1)


def war(r, hits, tail, f0=88, f1=40):
    """戦場の知らせ: 低い太鼓のような砲声と、無線の雑音。旋律は付けない"""
    x = np.zeros(int((hits[-1][0] + .9) * SR))
    for at, g in hits:
        hit = sweep(.8, f0, f1, .07) * decay(.8, .2, .002) + noise(r, .8, 40, 420) * decay(.8, .1) * .8 + noise(r, .8, 700, 3200) * decay(.8, .012) * .35
        x = add(x, hit, at, g)
    x = reverb(r, x, tail, .4, 900)
    end = hits[-1][0]
    for at, d, g in [(end + .3, .05, .5), (end + .36, .3, .22), (end + .68, .04, .4)]:          # 無線の送信ボタンと雑音
        x = add(x, noise(r, d, 700, 3000) * decay(d, d * .7, .002), at, g)
    return finish(x, .85, 1.5, .15)


# ---- 機械・道具 ----
def seq(r, dur, parts):
    x = np.zeros(int(dur * SR))
    for at, y, g in parts: x = add(x, y, at, g)
    return x


def slide(r, dur, lo=700, hi=5200):
    t = t_(dur)
    return noise(r, dur, lo, hi) * np.sin(np.pi * t / dur) ** 1.5 * (1 + .4 * np.sign(np.sin(2 * np.pi * 85 * t)))


def mag_out(r): return finish(seq(r, .5, [(0, click(r, 1900), .8), (.05, slide(r, .16), .5), (.24, click(r, 900, .03, .15), .5)]), .7)
def mag_in(r): return finish(seq(r, .6, [(0, slide(r, .1), .4), (.09, click(r, 1200, .02, .12), 1), (.3, slide(r, .07), .6), (.38, click(r, 2100, .016, .1), 1.1)]), .75)
def empty(r): return finish(seq(r, .12, [(0, click(r, 3100, .007), 1)]), .6)
def aim(r): return finish(seq(r, .25, [(0, slide(r, .16, 300, 2500), .6), (.13, click(r, 2400, .006), .35)]), .4)
def switch(r): return finish(seq(r, .22, [(0, click(r, 2000, .009), 1), (.09, click(r, 1500, .012), .7)]), .6)


def breech(r):
    """砲の装填: 弾を押し込み、閉鎖機が閉まる"""
    clank = ring(.5, [(310, 1), (547, .8), (905, .6), (1630, .4)], .09) + noise(r, .5, 200, 3500) * decay(.5, .025)
    return finish(reverb(r, seq(r, 1.5, [(0, clank, .6), (.28, slide(r, .45, 250, 2600), .55), (.85, clank, 1.1), (1.0, click(r, 1300, .02), .5)]), .12, .2), .8, 1.3)


def ricochet(r):
    d = .5
    t = t_(d)
    f = 1700 * np.exp(-t * r.uniform(1.6, 2.6)) + 220
    x = np.sin(2 * np.pi * np.cumsum(f) / SR + 2 * np.sin(2 * np.pi * 31 * t)) * decay(d, .13) * .6
    return finish(x + ring(d, [(1100, 1), (1750, .7), (2700, .3)], .05) + noise(r, d, 900, 6000) * decay(d, .008), .75)


def metal(r):
    d = .4
    k = r.uniform(.9, 1.1)
    return finish(ring(d, [(240 * k, 1), (450 * k, .8), (820 * k, .6), (1500 * k, .35)], .08) + noise(r, d, 150, 3000) * decay(d, .015) * 1.3, .8, 1.6)


def marker(r): return finish(ring(.09, [(950, 1), (1420, .5)], .02) + noise(r, .09, 800, 5000) * decay(.09, .003), .55)
def head(r): return finish(seq(r, .3, [(0, ring(.25, [(1350, 1), (2030, .6), (3380, .2)], .06), 1), (.05, ring(.25, [(1800, 1), (2700, .4)], .06), .7)]), .6)


def crash(r):
    x = noise(r, 1.2, 80, 3500) * decay(1.2, .12)
    for i in range(9): x = add(x, metal(r)[:int(.3 * SR)], r.uniform(0, .35), r.uniform(.25, .7))
    return finish(reverb(r, x, .2, .25), .92, 2, .1)


def tones(notes, wave_="sq", gap=0.0, vol=.45):
    out = []
    for f, d in notes:
        t = t_(d)
        x = np.sin(2 * np.pi * f * t)
        if wave_ == "sq": x = np.tanh(x * 2.5)
        n = int(.004 * SR)
        x[:n] *= np.linspace(0, 1, n)
        x[-n:] *= np.linspace(1, 0, n)
        out += [x, np.zeros(int(gap * SR))]
    return finish(np.concatenate(out), vol, fade=.004)


def suppressed(r):
    """消音器付き: 高域の破裂音を落とし、こもったガスの音と遊底の音だけを残す"""
    d = .32
    x = noise(r, d, 140, 1500) * decay(d, .03, .002) + noise(r, d, 50, 300) * decay(d, .06) * 1.4
    x = add(x, click(r, 1900, .01, .07), .035, .35)
    return finish(reverb(r, x, .08, .12), .7, 1.3, .05)


def throw(r):
    pin = ring(.2, [(3900, 1), (5800, .7), (7300, .4)], .035)
    return finish(seq(r, .45, [(0, pin, .5), (.12, slide(r, .3, 250, 1800), .8)]), .6)


def bounce(r): return finish(ring(.22, [(620, 1), (1050, .6), (1700, .3)], .03) + noise(r, .22, 150, 2000) * decay(.22, .008), .6)
def smoke(r): return finish(noise(r, 2.2, 1300, 9000) * decay(2.2, .8, .06) + noise(r, 2.2, 200, 900) * decay(2.2, .05), .7, fade=.3)


def fire(r):
    d = 1.8
    t = t_(d)
    x = noise(r, d, 60, 900) * decay(d, .5, .05) * 1.4 + noise(r, d, 800, 5000) * decay(d, .3, .03) * .6
    return finish(x + band((r.random(len(t)) > .9988) * r.uniform(-1, 1, len(t)), 900, 7000) * 6 * decay(d, .8), .85, 1.5, .3)


def flash(r):
    x = noise(r, .8, 900, 14000) * decay(.8, .035) * 1.4 + sweep(.8, 500, 110, .02) * decay(.8, .08)
    return finish(reverb(r, np.tanh(x * 3), .25, .3, 5000), .95, 1.8, .1)


def tinnitus(r):
    t = t_(3.5)
    x = np.sin(2 * np.pi * 5200 * t) + .5 * np.sin(2 * np.pi * 5236 * t)
    return finish(x * np.exp(-t / 1.3) * np.clip(t / .05, 0, 1), .3, fade=.4)


def repair(r):
    parts = []
    for i in range(3): parts.append((i * .17, ring(.3, [(980, 1), (1720, .7), (2890, .5), (4300, .3)], .05) + noise(r, .3, 800, 6000) * decay(.3, .006), 1 - i * .12))
    return finish(seq(r, .8, parts), .7)


def ratchet(r): return finish(seq(r, .8, [(i * .045, click(r, 1700 + i * 25, .006, .04), .5) for i in range(9)] + [(.48, click(r, 700, .04, .25), 1.2)]), .7)
def crate(r): return finish(seq(r, .8, [(0, click(r, 600, .03, .2), 1), (.12, slide(r, .25, 300, 3000), .5), (.42, ring(.3, [(260, 1), (510, .7), (1150, .4)], .05), .9)]), .75)
def cloth(r): return finish(seq(r, .7, [(0, slide(r, .22, 900, 7000), .7), (.25, slide(r, .3, 500, 5000), 1)]), .5)
def thud(r): return finish(reverb(r, sweep(.5, 160, 55, .03) * decay(.5, .08) + noise(r, .5, 100, 2500) * decay(.5, .03) + ring(.5, [(340, .5), (620, .3)], .08), .08, .2), .85, 1.6)
def servo_yelp(r): return finish(sweep(.3, 900, 260, .08) * decay(.3, .1) * .6 + metal(r)[:int(.3 * SR)], .7)


# ---- エンジン(3 秒の音を 1 秒ごとに重ね、常に 3 つが鳴る。山形の音量なので、間隔が多少ずれても谷ができない) ----
HOP, VOICES = 1.0, 3


def looped(make, r, peak=.62, drive=1.3):
    d = HOP * VOICES
    t = t_(d)
    x = make(r, t)
    x = np.tanh(x / (np.std(x) * 3) * drive)
    x = band(x, 25, 9000)
    x = x / np.max(np.abs(x)) * peak * np.sin(np.pi * t / d) ** 2
    return np.concatenate([x, np.zeros(64)])


def harm(t, f, amps, r):
    """基本周波数 f は整数にして、1 秒後に重ねたとき位相が揃うようにする"""
    return sum(a * np.sin(2 * np.pi * f * (i + 1) * t + (i * 2.4) % 6.28) for i, a in enumerate(amps))


def nz(r, t, lo, hi): return noise(r, len(t) / SR, lo, hi)


def eng_tracked(r, t):
    clatter = np.abs(np.sin(np.pi * 11 * t)) ** 10
    return harm(t, 27, [.9, 1, .9, .7, .5, .4, .3, .2, .15], r) * (1 + .2 * np.sin(2 * np.pi * 9 * t)) + nz(r, t, 130, 1100) * clatter * 1.7 + nz(r, t, 35, 260) * 1.5


def eng_wheeled(r, t):
    return harm(t, 38, [1, .9, .8, .5, .4, .25, .15, .1], r) * (1 + .15 * np.sin(2 * np.pi * 19 * t)) + nz(r, t, 50, 550) * 1.2 + nz(r, t, 600, 2200) * .22


def eng_heli(r, t):
    chop = np.maximum(0, np.sin(2 * np.pi * 11 * t)) ** 4
    return nz(r, t, 35, 420) * chop * 4.8 + np.sin(2 * np.pi * 33 * t) * chop * 2.6 + nz(r, t, 60, 500) * .7 + nz(r, t, 500, 2600) * (.12 + chop * .3) + .10 * np.sin(2 * np.pi * 430 * t)


def eng_quad(r, t):
    return sum(harm(t, f, [1, .6, .45, .25, .12], r) for f in (128, 133, 139, 144)) * .45 + nz(r, t, 500, 3500) * .4


def eng_jet(r, t):
    return nz(r, t, 32, 260) * 2.6 * (1 + .3 * nz(r, t, 3, 14)) + nz(r, t, 200, 1500) * 1.2 + nz(r, t, 1500, 5000) * .22 + .10 * np.sin(2 * np.pi * 1130 * t)


def eng_prop(r, t):
    return harm(t, 52, [1, .9, .7, .5, .35, .2, .12], r) * (1 + .2 * np.sin(2 * np.pi * 26 * t)) + nz(r, t, 80, 1100) * .7


def eng(make): return lambda r: looped(make, r)


# 名前: (合成, 種類数, 字幕, 音量(省略時1), 届く距離(省略時16×再生音量))
S = {
    "gun.rifle": (lambda r: gun(r, .018, .05, 105, 1, .10, .28), 3, "ライフルの銃声"),
    "gun.battle_rifle": (lambda r: gun(r, .022, .065, 85, 1.2, .13, .3, .07), 3, "ライフルの銃声"),
    "gun.marksman": (lambda r: gun(r, .025, .08, 80, 1.2, .2, .4, .08), 2, "ライフルの銃声"),
    "gun.sniper": (lambda r: gun(r, .032, .11, 66, 1.4, .36, .5, 0, 9500), 2, "狙撃銃の銃声"),
    "gun.anti_material": (lambda r: gun(r, .04, .17, 48, 1.8, .45, .55, 0, 8000, 4), 2, "対物ライフルの銃声"),
    "gun.smg": (lambda r: gun(r, .012, .032, 150, .8, .06, .2, .04), 3, "短機関銃の銃声"),
    "gun.pdw": (lambda r: gun(r, .01, .026, 175, .7, .05, .18, .035, 10000), 3, "短機関銃の銃声"),
    "gun.pistol": (lambda r: gun(r, .015, .04, 140, .85, .08, .25, .05), 3, "拳銃の銃声"),
    "gun.magnum": (lambda r: gun(r, .022, .08, 88, 1.3, .16, .35, .07), 2, "大口径拳銃の銃声"),
    "gun.shotgun": (lambda r: gun(r, .035, .12, 62, 1.6, .2, .38, 0, 5500, 4), 2, "散弾銃の銃声"),
    "gun.lmg": (lambda r: gun(r, .018, .058, 92, 1.1, .09, .26, .045), 3, "機関銃の銃声"),
    "gun.hmg": (lambda r: gun(r, .024, .085, 64, 1.5, .13, .32, .06, 6500, 4), 3, "重機関銃の銃声"),
    "gun.autocannon": (lambda r: gun(r, .03, .12, 52, 1.8, .2, .4, .08, 5000, 4.5), 3, "機関砲の発射音"),
    "gun.gatling": (lambda r: gun(r, .014, .05, 72, 1.5, .06, .2, 0, 5000, 5), 4, "ガトリング砲の発射音"),
    "gun.tank": (lambda r: cannon(r, 42, .26, .55), 2, "戦車砲の発射音"),
    "gun.howitzer": (lambda r: cannon(r, 33, .36, .75, .65, .08), 2, "榴弾砲の発射音"),
    "gun.mortar": (mortar, 2, "迫撃砲の発射音"),
    "gun.grenade": (tube, 2, "擲弾の発射音"),
    "gun.rocket": (lambda r: launch(r, 1.1, .3, 70, 1.1), 2, "ロケットの発射音"),
    "gun.missile": (lambda r: launch(r, 1.6, .55, 55, .7, 4000), 2, "ミサイルの発射音"),
    "gun.railgun": (railgun, 2, "レールガンの発射音"),
    "gun.laser": (laser, 2, "レーザーの照射音"),
    "gun.flare": (flare, 2, "フレアの放出音"),
    "gun.release": (lambda r: finish(seq(r, .4, [(0, click(r, 800, .03, .2), 1), (.06, slide(r, .25, 200, 1500), .5)]), .75), 2, "投下音"),
    "gun.suppressed": (suppressed, 3, "消音された銃声"),
    "game.start": (lambda r: war(r, [(0, 1), (.42, .8), (.62, .9), (1.0, 1.2)], .5), 1, "作戦開始・区画突破の合図(遠い砲声と太鼓)"),
    "game.deploy": (lambda r: tones([(523, .07), (784, .13)], "sin", .02), 1, "出撃の合図"),
    "game.captured": (lambda r: war(r, [(0, .8), (.2, 1.1)], .3), 1, "拠点を制圧(太鼓2打と無線)"),
    "game.lost": (lambda r: war(r, [(0, 1.1)], .45, 62, 30), 1, "拠点を喪失(遠い砲声と無線)"),
    "game.death": (lambda r: finish(sweep(.7, 160, 45, .2) * decay(.7, .2) + noise(r, .7, 60, 500) * decay(.7, .09), .8, 1.4, .1), 1, "戦死"),
    "game.win": (lambda r: tones([(523, .15), (523, .08), (659, .15), (784, .15), (1047, .6)], "sin", .02), 1, "勝利の合図"),
    "game.lose": (lambda r: tones([(440, .22), (392, .22), (349, .22), (294, .6)], "sin", .02), 1, "敗北の合図"),
    "gun.arm": (lambda r: tones([(1300, .05), (1750, .09)], gap=.02), 1, "起爆信号"),
    "gun.reload_out": (mag_out, 2, "弾倉を外す音"),
    "gun.reload_in": (mag_in, 2, "弾倉を入れる音"),
    "gun.empty": (empty, 1, "空撃ちの音"),
    "gun.aim": (aim, 1, "銃を構える音"),
    "explosion.small": (lambda r: blast(r, 55, .2, .35, .45), 3, "爆発"),
    "explosion.large": (lambda r: blast(r, 36, .42, .8, .65), 3, "大きな爆発"),
    "hit.marker": (marker, 1, "命中"),
    "hit.head": (head, 1, "頭部に命中"),
    "hit.metal": (metal, 3, "装甲に命中"),
    "hit.ricochet": (ricochet, 3, "跳弾"),
    "vehicle.crash": (crash, 2, "車両の衝突音"),
    "vehicle.reload": (breech, 1, "砲弾の装填音"),
    "vehicle.switch": (switch, 1, "武器の切替音"),
    "vehicle.place": (thud, 1, "車両を置く音"),
    "vehicle.pack": (ratchet, 1, "車両をしまう音"),
    "lock.search": (lambda r: tones([(900, .06)]), 1, "捕捉中"),
    "lock.on": (lambda r: tones([(1350, .16)]), 1, "捕捉完了"),
    "lock.warning": (lambda r: tones([(1200, .07), (850, .07)] * 2, vol=.55), 1, "ミサイル警報"),
    "remote.link": (lambda r: tones([(700, .07), (1050, .07), (1570, .13)], "sin", .02), 1, "無人機に接続"),
    "remote.unlink": (lambda r: tones([(1570, .07), (1050, .07), (600, .15)], "sin", .02), 1, "無人機から切断"),
    "dog.command": (lambda r: tones([(1500, .05), (1900, .07)], "sin", .03), 1, "ロボット犬の応答音"),
    "dog.hurt": (servo_yelp, 2, "ロボット犬の損傷音"),
    "grenade.throw": (throw, 2, "手りゅう弾を投げる音"),
    "grenade.bounce": (bounce, 3, "手りゅう弾が跳ねる音"),
    "grenade.smoke": (smoke, 1, "煙の噴出音"),
    "grenade.fire": (fire, 1, "炎が広がる音"),
    "grenade.flash": (flash, 1, "閃光弾の破裂音"),
    "grenade.tinnitus": (tinnitus, 1, "耳鳴り"),
    "grenade.detonator": (lambda r: finish(seq(r, .2, [(0, click(r, 1900, .01), 1), (.07, click(r, 2500, .008), .8)]), .7), 1, "起爆スイッチ"),
    "mine.place": (lambda r: finish(seq(r, .5, [(0, thud(r)[:int(.2 * SR)], .7), (.25, click(r, 1600, .015), .7)]), .75), 1, "地雷を設置する音"),
    "tool.repair": (repair, 2, "修理の音"),
    "tool.supply": (crate, 1, "弾薬の補給音"),
    "tool.medkit": (cloth, 1, "手当ての音"),
    # エンジンは再生音量 = 届く距離/16 で送る(本体は音量 1 につき 16 ブロックまでしか送信しない)
    "engine.tracked": (eng(eng_tracked), 1, "装軌車両の走行音", .5 / 5, 80),
    "engine.wheeled": (eng(eng_wheeled), 1, "車両の走行音", .45 / 4, 64),
    "engine.heli": (eng(eng_heli), 1, "ヘリコプターの飛行音", .6 / 8, 128),
    "engine.quad": (eng(eng_quad), 1, "ドローンの飛行音", .35 / 2, 32),
    "engine.jet": (eng(eng_jet), 1, "ジェットエンジンの音", .6 / 10, 160),
    "engine.prop": (eng(eng_prop), 1, "無人機のプロペラ音", .45 / 6, 96),
}


def render(name):
    make, n = S[name][:2]
    return [(f"{name.replace('.', '/')}{i + 1 if n > 1 else ''}", make(np.random.default_rng(zlib.crc32(f"{name}#{i}".encode())))) for i in range(n)]


def encode(job):
    path, x = job
    assert np.all(np.isfinite(x)) and .2 < np.max(np.abs(x)) <= 1, path
    f = OUT / (path + ".ogg")
    f.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-c:a", "libvorbis",
                    "-q:a", "4", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-serial_offset", "1", str(f)], input=(x * 32767).astype("<i2").tobytes(), check=True)
    return f


def check():
    """プラグインと設定が使う音の名前が、すべて定義されているか"""
    used = set()
    for f in [*(ROOT / "src" / "main" / "java").rglob("*.java"), *(ROOT / "src" / "main" / "resources").glob("*.yml")]:
        used |= set(re.findall(NS + r":((?:gun|explosion|hit|vehicle|lock|remote|dog|grenade|mine|tool|game)\.[a-z_]+)", f.read_text(encoding="utf-8")))
    used |= {k for k in S if k.startswith("engine.")}
    assert not used - set(S), f"未定義の音: {used - set(S)}"
    if set(S) - used: print("使われていない音:", sorted(set(S) - used))


def build(sheet=False):
    check()
    if OUT.exists(): shutil.rmtree(OUT)
    clips, index = {}, {}
    for name in S:
        c = render(name)
        clips[name] = c
        vol, dist = (S[name] + (None, None))[3:5] if len(S[name]) > 3 else (None, None)
        e = [{"name": f"{NS}:{p}"} | ({"volume": round(vol, 4), "attenuation_distance": dist} if vol else {}) for p, _ in c]
        index[name] = {"subtitle": S[name][2], "sounds": e}
    jobs = [j for c in clips.values() for j in c]
    with ThreadPoolExecutor(8) as ex: files = list(ex.map(encode, jobs))
    (OUT.parent / "sounds.json").write_text(json.dumps(index, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"効果音: {len(S)} 種 {len(files)} 本 {sum(f.stat().st_size for f in files) // 1024} KB")
    if sheet: preview(clips)
    return clips


def preview(clips):
    """波形(上)とスペクトログラム(下)の一覧"""
    from PIL import Image, ImageDraw, ImageFont
    font = ImageFont.load_default()
    W, H, cols = 250, 120, 8
    im = Image.new("RGB", (W * cols, H * -(-len(clips) // cols)), "white")
    dr = ImageDraw.Draw(im)
    for k, (name, c) in enumerate(clips.items()):
        x = c[0][1]
        ox, oy = k % cols * W, k // cols * H
        dr.text((ox + 4, oy + 2), f"{name}  {len(x) / SR:.2f}s rms{np.sqrt(np.mean(x ** 2)):.2f}", fill="black", font=font)
        b = np.array_split(x, W - 10)
        for i, s in enumerate(b): dr.line((ox + 5 + i, oy + 38 - s.max() * 20, ox + 5 + i, oy + 38 - s.min() * 20), fill=(30, 80, 160))
        n = 1024
        y = np.pad(x, (0, n))
        st = np.linspace(0, len(x) - 1, W - 10).astype(int)
        sp = np.abs(np.fft.rfft(np.stack([y[s:s + n] for s in st]) * np.hanning(n), axis=1))
        rows = np.geomspace(1, 400, 52).astype(int)
        g = np.clip(255 + 20 * np.log10(sp[:, rows] / sp.max() + 1e-6) * 3.6, 0, 255).astype("uint8")
        im.paste(Image.fromarray(g.T[::-1]).convert("RGB"), (ox + 5, oy + 62))
    out = ROOT / "build" / "preview" / "_sounds.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    im.save(out)


if __name__ == "__main__":
    build("--sheet" in sys.argv)
