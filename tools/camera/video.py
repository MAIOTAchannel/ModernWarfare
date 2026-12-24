"""撮った場面をつないで紹介動画にする。使い方: python tools/camera/video.py <場面のフォルダ> <出力.mp4> [en|ja]
場面は <名前>.mp4(音なし)。並び・長さ・字幕は SCENES。音は music.py の合成音楽と、パックの自作効果音だけを使う。要 ffmpeg"""
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SND = ROOT / "resourcepack/assets/modernwarfare/sounds"
src, out = Path(sys.argv[1]), Path(sys.argv[2])
LANG = sys.argv[3] if len(sys.argv) > 3 else "en"               # 字幕の言語
W, H, FPS = 1920, 1080, 30
BOLD, FONT = "C\\:/Windows/Fonts/BIZ-UDGothicB.ttc", "C\\:/Windows/Fonts/BIZ-UDGothicR.ttc"
BEAT = 60 / 112
# (場面, 詳細は scenes.json: from=開始秒 beats=拍数 crop=切り抜き sfx=[効果音, 秒, 音量] burst=[効果音, 始め, 終わり, 音量])
SCENES = __import__("json").loads((Path(__file__).parent / "scenes.json").read_text(encoding="utf-8"))
for s in SCENES:
    s.update({k: s[k][LANG] for k in ("title", "text") if k in s})
tmp = src / f"cut_{LANG}"
tmp.mkdir(exist_ok=True)


def esc(s):
    return s.replace("\\", "\\\\").replace("'", "’").replace(":", "\\:").replace("%", "\\%")


def text(s, size, x, y, font=BOLD, color="white", a="1"):
    return f"drawtext=fontfile='{font}':text='{esc(s)}':fontsize={size}:fontcolor={color}:alpha='{a}':x={x}:y={y}:shadowcolor=black@0.7:shadowx=3:shadowy=3"


def cut(i):
    s = SCENES[i]
    d = s["beats"] * BEAT
    v = [f"crop={s['crop'][2]}:{s['crop'][3]}:{s['crop'][0]}:{s['crop'][1]}"] if s.get("crop") else []
    v += [f"scale={W}:{H}:flags=lanczos,fps={FPS},setsar=1"]
    if s.get("mask"):
        v.append("drawbox=x={}:y={}:w={}:h={}:color=black:t=fill".format(*s["mask"]))
    a = "min(1\\,t/0.25)"
    if s.get("card"):                                       # 題名と締め: 画面を暗くして中央に大きく
        v.append("eq=brightness=-0.12:saturation=0.8")
        a = "min(1\\,max(0\\,t-0.3)/0.6)"
        v.append(text(s["title"], 150, "(w-tw)/2", "h*0.34", a=a))
        v.append(f"drawbox=x=(iw-520)/2:y=ih*0.52:w=520:h=6:color=0xE8B030:t=fill:enable='gte(t,0.5)'")
        for k, l in enumerate(s["text"].split("\n")):
            v.append(text(l, 50, "(w-tw)/2", f"h*0.56+{k * 74}", FONT, a=a))
    elif s.get("title"):
        v.append("drawbox=x=0:y=ih-200:w=960:h=150:color=black@0.5:t=fill")
        v.append("drawbox=x=0:y=ih-200:w=14:h=150:color=0xE8B030:t=fill")
        v.append(text(s["title"], 56, "56", "h-182", a=a))
        v.append(text(s["text"], 34, "58", "h-104", FONT, "0xE0E0E0", a))
    if i == 0:
        v.append("fade=in:st=0:d=0.8")
    if i == len(SCENES) - 1:
        v.append(f"fade=out:st={d - 1.2}:d=1.2")
    o = tmp / f"{i:02}.mp4"
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-ss", str(s.get("from", 0)), "-i", str(src / f"{s['clip']}.mp4"), "-t", f"{d:.4f}", "-an", "-vf", ",".join(v),
                    "-c:v", "libx264", "-preset", "slow", "-maxrate", "9M", "-bufsize", "18M", "-crf", "25", "-pix_fmt", "yuv420p", "-r", str(FPS), str(o)], check=True)
    n = float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(o)], capture_output=True, text=True).stdout)
    if n < d - .1:
        print(f"場面 {s['clip']} が短い: {n:.2f} / {d:.2f} 秒")
    return n


with ThreadPoolExecutor(4) as ex:
    lens = list(ex.map(cut, range(len(SCENES))))
total = sum(lens)
(tmp / "list.txt").write_text("".join(f"file '{i:02}.mp4'\n" for i in range(len(SCENES))), encoding="utf-8")
subprocess.run([sys.executable, str(Path(__file__).parent / "music.py"), str(tmp / "music.wav"), str(total)], check=True)
inp, flt, mix, at = ["-i", str(tmp / "music.wav")], ["[0]volume=0.62[m]"], ["[m]"], 0
for s, n in zip(SCENES, lens):
    shots = list(s.get("sfx", []))
    for f, a, b, v in s.get("burst", []):                   # 連射
        shots += [[f, a + k * .08, v] for k in range(int((b - a) / .08))]
    for j, (f, t, v) in enumerate(shots):
        if not (SND / f"{f}.ogg").exists():                 # 番号違いがある音は順に使う
            f += str(j % len(list(SND.glob(f"{f}[0-9].ogg"))) + 1)
        k = len(inp) // 2
        inp += ["-i", str(SND / f"{f}.ogg")]
        ms = int((at + t) * 1000)
        flt.append(f"[{k}]aresample=48000,aformat=channel_layouts=stereo,atrim=0:{max(.1, n - t):.2f},afade=out:st={max(0, n - t - .15):.2f}:d=0.15,volume={v},adelay={ms}|{ms}[a{k}]")
        mix.append(f"[a{k}]")
    at += n
flt.append(f"{''.join(mix)}amix=inputs={len(mix)}:normalize=0,alimiter=limit=0.9[o]")
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *inp, "-filter_complex", ";".join(flt), "-map", "[o]", "-t", f"{total:.3f}", str(tmp / "mix.wav")], check=True)
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "concat", "-i", str(tmp / "list.txt"), "-i", str(tmp / "mix.wav"), "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart", str(out)], check=True)
print(f"{out} {total:.1f} 秒 {out.stat().st_size / 1e6:.1f} MB")
