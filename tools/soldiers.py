"""NPC 兵士のスキン 8 種(陣営 2 × 兵科 4)を描く。64×64・標準の腕幅。
単体実行: python tools/soldiers.py --sheet で build/preview/_soldiers.png に正面・背面の一覧を作る"""
import sys

import numpy as np
from PIL import Image

from mwkit import NS, PACK, ROOT

OUT = PACK / "assets" / NS / "textures" / "entity" / "soldier"
CAMO = {"blue": [(104, 112, 96), (82, 92, 78), (126, 128, 106), (62, 70, 62)], "red": [(138, 118, 84), (112, 92, 64), (156, 138, 104), (84, 68, 48)]}
BAND = {"blue": (54, 104, 214), "red": (206, 48, 42)}
VEST = {"blue": (58, 66, 58), "red": (82, 70, 50)}
SKIN, BOOT, GLOVE, BLACK = (196, 152, 120), (40, 34, 28), (44, 46, 44), (26, 28, 30)


def box(x, y, w, h, d):
    """展開図の面。top/bottom/right/front/left/back → (x, y, 幅, 高さ)"""
    return {"top": (x + d, y, w, d), "bottom": (x + d + w, y, w, d), "right": (x, y + d, d, h), "front": (x + d, y + d, w, h),
            "left": (x + d + w, y + d, d, h), "back": (x + 2 * d + w, y + d, w, h)}


HEAD, HAT, BODY, JACKET = box(0, 0, 8, 8, 8), box(32, 0, 8, 8, 8), box(16, 16, 8, 12, 4), box(16, 32, 8, 12, 4)
ARMS = (box(40, 16, 4, 12, 4), box(32, 48, 4, 12, 4))
LEGS = (box(0, 16, 4, 12, 4), box(16, 48, 4, 12, 4))
SIDES = ("right", "front", "left", "back")


class Skin:
    def __init__(self, seed):
        self.a = np.zeros((64, 64, 4), np.uint8)
        self.r = np.random.default_rng(seed)

    def fill(self, f, c, x0=0, y0=0, x1=None, y1=None, noise=7):
        x, y, w, h = f
        x1, y1 = w if x1 is None else x1, h if y1 is None else y1
        n = self.r.integers(-noise, noise + 1, (y1 - y0, x1 - x0, 1))
        self.a[y + y0:y + y1, x + x0:x + x1, :3] = np.clip(np.array(c) + n, 0, 255)
        self.a[y + y0:y + y1, x + x0:x + x1, 3] = 255

    def camo(self, f, pal):
        x, y, w, h = f
        v = self.r.random((h // 2 + 2, w // 2 + 2)).repeat(2, 0).repeat(2, 1)
        o = self.r.integers(0, 2, 2)
        v = v[o[0]:o[0] + h, o[1]:o[1] + w]
        k = np.digitize(v, [.45, .7, .88])
        self.a[y:y + h, x:x + w, :3] = np.clip(np.array(pal)[k] + self.r.integers(-5, 6, (h, w, 1)), 0, 255)
        self.a[y:y + h, x:x + w, 3] = 255


def draw(side, kit):
    pal, band, vest = CAMO[side], BAND[side], VEST[side]
    s = Skin(sum(map(ord, side + kit)))
    for f in HEAD.values(): s.fill(f, SKIN, noise=4)
    for b in (BODY, *ARMS, *LEGS):
        for f in b.values(): s.camo(f, pal)
    fr = HEAD["front"]
    for k in SIDES: s.fill(HEAD[k], (58, 42, 30), y1=2 if k == "front" else 4)
    s.fill(HEAD["top"], (58, 42, 30))
    s.fill(fr, (240, 240, 240), 1, 4, 3, 5, 0); s.fill(fr, (240, 240, 240), 5, 4, 7, 5, 0)
    s.fill(fr, (52, 60, 72), 2, 4, 3, 5, 0); s.fill(fr, (52, 60, 72), 5, 4, 6, 5, 0)
    s.fill(fr, (168, 120, 96), 3, 6, 5, 7, 2)
    if kit in ("assault", "recon"):                  # 目出し帽
        for k in SIDES: s.fill(HEAD[k], BLACK if kit == "assault" else pal[3], y0=5)
        s.fill(HEAD["bottom"], BLACK)
    if kit == "engineer":                            # ゴーグル
        for k in SIDES: s.fill(HAT[k], BLACK, y0=3, y1=5, noise=3)
        s.fill(HAT["front"], (90, 150, 170), 1, 3, 7, 5, 6)
        s.fill(HAT["front"], BLACK, 3, 3, 5, 5, 3)
    if kit == "support":                             # ひげと首の布
        s.fill(fr, (70, 50, 36), 1, 6, 7, 8); s.fill(fr, (150, 104, 84), 3, 6, 5, 7, 2)
    if kit == "recon":                               # 偽装の布片
        for k in ("top", *SIDES):
            x, y, w, h = HAT[k]
            for _ in range(9):
                i, j = s.r.integers(0, w), s.r.integers(0, h if k == "top" else 3)
                s.a[y + j, x + i] = (*np.array(pal[s.r.integers(0, 4)]), 255)
        for k in SIDES:
            x, y, w, h = JACKET[k]
            for i in range(w):
                for j in range(s.r.integers(2, 7)):
                    if s.r.random() < .7: s.a[y + j, x + i] = (*np.array(pal[s.r.integers(0, 4)]), 255)
    for k in ("front", "back"):                      # プレートキャリア
        s.fill(BODY[k], vest, 1, 1, 7, 9)
        s.fill(BODY[k], tuple(int(c * .7) for c in vest), 1, 5, 7, 6, 3)
        s.fill(BODY[k], BLACK, 0, 10, 8, 11, 3)
    for k in ("right", "left"):
        s.fill(BODY[k], vest, 0, 4, 4, 8); s.fill(BODY[k], BLACK, 0, 10, 4, 11, 3)
    jf, jb = JACKET["front"], JACKET["back"]
    pouch = tuple(min(255, int(c * 1.25)) for c in vest)
    n = {"assault": (1, 3, 5), "engineer": (1, 5), "support": (0, 4), "recon": (2,), "medic": (0, 5)}[kit]
    for x in n: s.fill(jf, pouch, x, 6, min(8, x + (3 if kit == "support" else 2)), 9, 5)
    s.fill(jf, band, 5, 2, 7, 4, 4)                  # 胸の識別章
    s.fill(jb, band, 2, 2, 6, 4, 4)
    if kit == "medic":                               # 白地に緑の十字(腕と背中とヘルメット)
        white, green = (232, 232, 226), (40, 140, 70)
        s.fill(jb, white, 1, 4, 7, 10, 4); s.fill(jb, green, 3, 5, 5, 9, 3); s.fill(jb, green, 2, 6, 6, 8, 3)
        for k in SIDES: s.fill(HAT[k], white, 2, 1, 6, 5, 3); s.fill(HAT[k], green, 3, 1, 5, 5, 3); s.fill(HAT[k], green, 2, 2, 6, 4, 3)
    if kit in ("engineer", "support"): s.fill(jb, pouch, 1, 4, 7, 11, 6); s.fill(jb, BLACK, 1, 7, 7, 8, 3)
    for a in ARMS:
        for k in SIDES:
            s.fill(a[k], band, y0=3, y1=5, noise=5)  # 腕章
            s.fill(a[k], GLOVE, y0=10)
        s.fill(a["bottom"], GLOVE)
        if kit == "medic":
            for k in SIDES: s.fill(a[k], (232, 232, 226), y0=5, y1=8, noise=4)
            for k in SIDES: s.fill(a[k], (40, 140, 70), 1, 5, 2, 8, 3)
    for l in LEGS:
        for k in SIDES: s.fill(l[k], BOOT, y0=9)
        s.fill(l["front"], tuple(int(c * .8) for c in vest), 0, 4, 4, 6, 4)       # 膝当て
        s.fill(l["bottom"], BLACK)
    return Image.fromarray(s.a, "RGBA")


def build():
    OUT.mkdir(parents=True, exist_ok=True)
    return {(a, b): (im := draw(a, b), im.save(OUT / f"{a}_{b}.png"))[0] for a in ("blue", "red") for b in ("assault", "engineer", "support", "recon", "medic")}


def sheet(skins):
    im = Image.new("RGB", (10 * 180, 330), (120, 130, 140))
    for i, sk in enumerate(skins.values()):
        for j, k in enumerate(("front", "back")):
            v = Image.new("RGBA", (16, 32))
            for lo, hi, at in ((HEAD, HAT, (4, 0)), (BODY, JACKET, (4, 8)), (ARMS[0], None, (0, 8) if j == 0 else (12, 8)), (ARMS[1], None, (12, 8) if j == 0 else (0, 8)),
                               (LEGS[0], None, (4, 20) if j == 0 else (8, 20)), (LEGS[1], None, (8, 20) if j == 0 else (4, 20))):
                for b in (lo, hi):
                    if b:
                        x, y, w, h = b[k]
                        v.alpha_composite(sk.crop((x, y, x + w, y + h)), at)
            v = v.resize((80, 160), 0)
            im.paste(v, (i * 180 + 5 + j * 85, 80), v)
    im.save(ROOT / "build" / "preview" / "_soldiers.png")


if __name__ == "__main__":
    r = build()
    if "--sheet" in sys.argv: sheet(r)
