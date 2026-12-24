"""撮った場面をつないで紹介動画にする。使い方: python tools/camera/video.py <場面のフォルダ> <出力.mp4> [en|ja]
場面は <名前>.mp4(音なし)と <名前>.snd(撮影中にゲームが鳴らした音の記録)。並び・長さ・字幕は scenes.json。
音は music.py の合成音楽と、パックの自作効果音だけを使う。要 ffmpeg, numpy, Pillow"""
import json
import subprocess
import sys
import wave
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SND = ROOT / "resourcepack/assets/modernwarfare/sounds"
src, out = Path(sys.argv[1]), Path(sys.argv[2])
LANG = sys.argv[3] if len(sys.argv) > 3 else "en"               # 字幕の言語
W, H, FPS = 1920, 1080, 30
BOLD, FONT = "C\\:/Windows/Fonts/BIZ-UDGothicB.ttc", "C\\:/Windows/Fonts/BIZ-UDGothicR.ttc"
BEAT = 60 / 84                                                  # music.py の速さと合わせる
SR = 48000
# clip=場面 from=開始秒 beats=拍数 crop=切り抜き mask=塗りつぶし right=右半分に並べる場面 grid=3×3に並べる場面
# sfx=[効果音, 秒, 音量] burst=[効果音, 始め, 終わり, 音量] engine=[エンジン音, 音量, 左右] gain=記録された音の倍率
SCENES = json.loads((Path(__file__).parent / "scenes.json").read_text(encoding="utf-8"))
for s in SCENES:
    s.update({k: s[k][LANG] for k in ("title", "text") if k in s})
tmp = src / f"cut_{LANG}"
tmp.mkdir(exist_ok=True)
shade = np.zeros((H, W, 4), np.uint8)                           # 字幕の下地: 画面の下へ向けて自然に暗くする
shade[:, :, 3] = (np.clip((np.arange(H) - H * .68) / (H * .32), 0, 1) ** 1.3 * 190)[:, None]
Image.fromarray(shade).save(tmp / "shade.png")


def esc(s):
    return s.replace("\\", "\\\\").replace("'", "’").replace(":", "\\:").replace("%", "\\%")


def text(s, size, x, y, font=BOLD, color="white", a="1"):
    return f"drawtext=fontfile='{font}':text='{esc(s)}':fontsize={size}:fontcolor={color}:alpha='{a}':x={x}:y={y}:shadowcolor=black@0.7:shadowx=3:shadowy=3"


def cut(i):
    s = SCENES[i]
    d = s["beats"] * BEAT
    size = f"scale={W}:{H}:flags=lanczos"
    v = [f"crop={s['crop'][2]}:{s['crop'][3]}:{s['crop'][0]}:{s['crop'][1]}"] if s.get("crop") else []
    v += [] if s.get("grid") or s.get("right") else [size]
    v += [f"fps={FPS}", "setsar=1"]
    if s.get("mask"):
        v.append("drawbox=x={}:y={}:w={}:h={}:color=black:t=fill".format(*s["mask"]))
    a = "min(1\\,t/0.25)"
    if s.get("card"):                                       # 題名と締め: 画面を暗くして中央に大きく
        v.append("eq=brightness=-0.12:saturation=0.8")
        a = "min(1\\,max(0\\,t-0.3)/0.6)"
        v.append(text(s["title"], 150, "(w-tw)/2", "h*0.34", a=a))
        for k, l in enumerate(s["text"].split("\n")):
            v.append(text(l, 50, "(w-tw)/2", f"h*0.56+{k * 74}", FONT, a=a))
    elif s.get("title"):
        v.append(text(s["title"], 64, "(w-tw)/2", "h-176", a=a))
        v.append(text(s["text"], 36, "(w-tw)/2", "h-92", FONT, "0xE8E8E8", a))
    if i == 0:
        v.append("fade=in:st=0:d=0.8")
    if i == len(SCENES) - 1:
        v.append(f"fade=out:st={d - 1.2}:d=1.2")
    o = tmp / f"{i:02}.mp4"
    clips = s.get("grid") or [s["clip"]] + ([s["right"]] if s.get("right") else [])
    inp = [x for k, c in enumerate(clips) for x in ("-ss", str(s.get("from", 0) if k == 0 else 0), "-i", str(src / f"{c}.mp4"))]
    n = len(clips)
    if s.get("grid"):                                       # 同じ所を切り抜いて 3×3 に
        c = s["crop"]
        g = "".join(f"[{k}]crop={c[2]}:{c[3]}:{c[0]}:{c[1]},scale=640:360:flags=lanczos[g{k}];" for k in range(n))
        g += "".join(f"[g{k}]" for k in range(n)) + "xstack=inputs=9:layout=" + "|".join(f"{x * 640}_{y * 360}" for y in range(3) for x in range(3)) + "[b];"
        v = v[1:]
    elif n == 2:                                            # 縦半分ずつ左右に
        g = "".join(f"[{k}]scale={W}:{H}:flags=lanczos,crop={W // 2}:{H}[g{k}];" for k in range(2)) + "[g0][g1]hstack,drawbox=x=iw/2-3:y=0:w=6:h=ih:color=black:t=fill[b];"
    else:
        g = "[0]null[b];"
    first = [x for x in v if not x.startswith(("drawtext", "fade"))]
    rest = [x for x in v if x not in first]
    g += f"[b]{','.join(first)}[c];"
    if s.get("title") and not s.get("card"):
        inp += ["-i", str(tmp / "shade.png")]
        g += f"[c][{n}]overlay[c1];"
    g += f"[{'c1' if s.get('title') and not s.get('card') else 'c'}]{','.join(rest) or 'null'}[v]"
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *inp, "-t", f"{d:.4f}", "-an", "-filter_complex", g, "-map", "[v]",
                    "-c:v", "libx264", "-preset", "slow", "-maxrate", "9M", "-bufsize", "18M", "-crf", "25", "-pix_fmt", "yuv420p", "-r", str(FPS), str(o)], check=True)
    n = float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(o)], capture_output=True, text=True).stdout)
    if n < d - .1:
        print(f"場面 {s['clip']} が短い: {n:.2f} / {d:.2f} 秒")
    return n


with ThreadPoolExecutor(4) as ex:
    lens = list(ex.map(cut, range(len(SCENES))))
total = sum(lens)
(tmp / "list.txt").write_text("".join(f"file '{i:02}.mp4'\n" for i in range(len(SCENES))), encoding="utf-8")
song, code = src / f"music_{total:.2f}.wav", Path(__file__).parent / "music.py"
if not song.exists() or song.stat().st_mtime < code.stat().st_mtime:           # 長さと曲が同じなら作り直さない
    subprocess.run([sys.executable, str(code), str(song), str(total)], check=True)
with wave.open(str(song)) as w:
    mix = np.frombuffer(w.readframes(w.getnframes()), "<i2").reshape(-1, 2).T.astype(float) / 32768 * .95
fx, cache = np.zeros_like(mix), {}


def load(f):
    if f not in cache:
        o = SND / f"{f}.ogg"
        cache[f] = np.frombuffer(subprocess.run(["ffmpeg", "-loglevel", "error", "-i", str(o), "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"], capture_output=True).stdout, "<f4").astype(float) if o.exists() else None
    return cache[f]


def put(f, at, end, vol, pitch=1.0, pan=0.0):
    """at 秒に音を置き、場面の終わり end で短く消す。at が場面の前なら途中から鳴る"""
    x = load(f)
    if x is None or vol <= .003:
        return
    if pitch != 1:
        x = np.interp(np.arange(int(len(x) / pitch)) * pitch, np.arange(len(x)), x)
    i, e = int(at[0] * SR), min(int(end * SR), fx.shape[1])
    a = max(0, int(at[1] * SR) - i)                         # 場面の始まりより前は捨てる
    x = x[a:max(a, e - i)].copy()
    if len(x) < 100:
        return
    k = min(len(x), int(.12 * SR))
    if len(x) + a + i >= e:
        x[-k:] *= np.linspace(1, 0, k)
    if a:
        x[:480] *= np.linspace(0, 1, 480)[:len(x)]
    i += a
    for c, g in enumerate((np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4))):
        fx[c, i:i + len(x)] += x * vol * g * 1.2


at = 0
for s, n in zip(SCENES, lens):
    shots = list(s.get("sfx", []))
    for f, a, b, v in s.get("burst", []):                   # 連射
        shots += [[f, a + k * .08, v] for k in range(int((b - a) / .08))]
    for j, (f, t, v) in enumerate(shots):
        if not (SND / f"{f}.ogg").exists():                 # 番号違いがある音は順に使う
            f += str(j % len(list(SND.glob(f"{f}[0-9].ogg"))) + 1)
        put(f, (at + t, at), at + n, v)
    for f, v, p in s.get("engine", []):                     # ゲームと同じく、3秒の音を1秒ごとに重ねる
        assert load(f"engine/{f}") is not None, f
        for k in range(-2, int(n) + 1):
            put(f"engine/{f}", (at + k, at), at + n, v, 1, p)
    for c in s.get("grid") or [s["clip"]]:                  # 撮影中に実際に鳴った音。距離で小さくなるのもゲームと同じ
        rec = src / f"{c}.snd"
        for l in rec.read_text().splitlines() if rec.exists() else []:
            ms, f, vol, pitch, right, _, dist, reach = l.split()
            if not f.startswith("modernwarfare:"):
                continue
            vol, dist = float(vol), float(dist)
            near = 1 if reach == "0" else max(0, 1 - dist / (float(reach) * max(1, vol)))
            put(f.split(":")[1], (at + int(ms) / 1000 - s.get("from", 0), at), at + n, min(1, vol) * near * s.get("gain", .32), float(pitch), max(-.8, min(.8, float(right) / max(4, dist))))
    at += n
music = 1 - .25 * np.minimum(1, np.convolve(np.abs(fx).mean(0)[::480], np.ones(40) / 40, "same") * 8)   # 効果音が鳴る間は音楽を少し下げる
mix *= np.interp(np.arange(mix.shape[1]), np.arange(len(music)) * 480, music)
mix = np.tanh((mix + fx) * 1.05)
with wave.open(str(tmp / "mix.wav"), "wb") as w:
    w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((mix.T * .92 * 32767).astype("<i2").tobytes())
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "concat", "-i", str(tmp / "list.txt"), "-i", str(tmp / "mix.wav"), "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart", str(out)], check=True)
print(f"{out} {total:.1f} 秒 {out.stat().st_size / 1e6:.1f} MB")
