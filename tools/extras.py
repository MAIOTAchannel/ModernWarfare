"""防具の着用レイヤー(64x32 の adult humanoid UV)と HUD 文字を書き出す。build() を呼ぶ。"""
import numpy as np
from PIL import Image, ImageDraw

from mwkit import NS, PACK, ROOT, write_json

A = PACK / "assets" / NS

# 面の左上と大きさ: (u, v, w, h)
BODY = {"top": (20, 16, 8, 4), "right": (16, 20, 4, 12), "front": (20, 20, 8, 12),
        "left": (28, 20, 4, 12), "back": (32, 20, 8, 12)}
ARM = {"top": (44, 16, 4, 4), "outer": (40, 20, 4, 12), "front": (44, 20, 4, 12),
       "inner": (48, 20, 4, 12), "back": (52, 20, 4, 12)}
LEG = {"top": (4, 16, 4, 4), "bottom": (8, 16, 4, 4), "outer": (0, 20, 4, 12), "front": (4, 20, 4, 12),
       "inner": (8, 20, 4, 12), "back": (12, 20, 4, 12)}
SIDES = ("outer", "front", "inner", "back")


class Layer:
    def __init__(self, seed):
        self.a = np.zeros((32, 64, 4), np.uint8)
        self.rng = np.random.default_rng(seed)

    def fill(self, face, x, y, w, h, color, noise=.07):
        """face=(u,v,w,h) の中の矩形を塗る(面からはみ出す分は切る)。color=None で透明に抜く"""
        u, v, fw, fh = face
        x1, y1 = u + max(x, 0), v + max(y, 0)
        x2, y2 = u + min(x + w, fw), v + min(y + h, fh)
        if x2 <= x1 or y2 <= y1:
            return
        if color is None:
            self.a[y1:y2, x1:x2] = 0
            return
        k = 1 + (self.rng.random((y2 - y1, x2 - x1, 1)) - .5) * noise * 2
        self.a[y1:y2, x1:x2, :3] = np.clip(np.array(color, float) * k, 0, 255).astype(np.uint8)
        self.a[y1:y2, x1:x2, 3] = 255

    def pouch(self, face, x, y, w, h, color):
        """ふた・影・留め具のあるポーチ"""
        self.fill(face, x, y, w, h, color)
        self.fill(face, x, y, w, 1, shade(color, 1.22))
        self.fill(face, x, y + h - 1, w, 1, shade(color, .66))
        self.fill(face, x + (w - 1) // 2, y + 1, 1, 1, (32, 32, 34))

    def save(self, folder, name):
        p = A / "textures" / "entity" / "equipment" / folder / f"{name}.png"
        p.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(self.a, "RGBA").save(p)


def shade(c, k):
    return tuple(min(255, int(v * k)) for v in c)


def light_vest():
    L = Layer(101)
    C, D, K = (86, 94, 60), (62, 69, 44), (30, 31, 33)
    f, b = BODY["front"], BODY["back"]
    for face in (f, b):
        L.fill(face, 0, 0, 8, 11, C)
        L.fill(face, 0, 10, 8, 1, K)                                      # 裾の帯
    L.fill(f, 3, 0, 2, 2, None)                                           # V 字の襟
    L.fill(f, 3, 2, 2, 1, D)
    L.fill(f, 3, 3, 1, 7, K)                                              # ファスナー
    L.fill(f, 4, 3, 1, 7, shade(C, .8))
    L.fill(f, 1, 2, 2, 1, (176, 168, 128))                                # 名札
    L.pouch(f, 0, 6, 3, 4, shade(C, 1.08))
    L.pouch(f, 5, 6, 3, 4, shade(C, 1.08))
    L.fill(f, 0, 0, 1, 6, D)
    L.fill(f, 7, 0, 1, 6, D)
    L.fill(b, 1, 2, 6, 1, K)
    L.fill(b, 2, 2, 4, 1, (168, 160, 122))
    L.fill(b, 1, 5, 6, 1, D)
    L.fill(b, 1, 7, 6, 1, D)
    for s in ("right", "left"):
        side = BODY[s]
        L.fill(side, 0, 3, 4, 8, D)
        for y in (5, 7):
            L.fill(side, 0, y, 4, 1, shade(D, .75))
        L.fill(side, 0, 10, 4, 1, K)
        L.pouch(side, 1, 6, 2, 3, shade(C, .92))
    for x in (0, 6):                                                      # 肩帯
        L.fill(BODY["top"], x, 0, 2, 4, D)
        L.fill(BODY["top"], x, 2, 2, 1, shade(D, .7))
    L.save("humanoid", "light_vest")


def plate_carrier():
    L = Layer(102)
    C, D, T, K = (158, 138, 100), (122, 104, 74), (172, 150, 110), (36, 35, 33)
    f, b = BODY["front"], BODY["back"]
    L.fill(f, 1, 1, 6, 10, C)
    L.fill(b, 1, 1, 6, 10, C)
    for face in (f, b):
        for x in (1, 5):                                                  # 肩帯
            L.fill(face, x, 0, 2, 2, D)
            L.fill(face, x, 1, 2, 1, K)
        L.fill(face, 0, 6, 8, 5, D)                                       # 腹帯
    L.fill(f, 1, 2, 6, 4, C)
    for y in (3, 5):                                                      # ウェビング
        L.fill(f, 1, y, 6, 1, D)
        for x in (2, 4, 6):
            L.fill(f, x, y, 1, 1, shade(D, .7))
    for x in (0, 3, 6):                                                   # 弾倉ポーチ
        L.pouch(f, x, 6, 2, 5, T)
    for x in (2, 5):
        L.fill(f, x, 7, 1, 4, shade(D, .62))
    L.pouch(b, 2, 3, 4, 6, T)                                             # 背嚢板
    L.fill(b, 2, 5, 4, 1, D)
    L.fill(b, 3, 2, 2, 1, K)
    for s in ("right", "left"):
        side = BODY[s]
        L.fill(side, 0, 5, 4, 6, D)
        for y in (6, 8):
            L.fill(side, 0, y, 4, 1, shade(D, .72))
        L.pouch(side, 0, 7, 3, 4, shade(C, .95))
    L.fill(BODY["right"], 1, 4, 2, 4, K)                                  # 無線機
    L.fill(BODY["right"], 1, 2, 1, 2, K)
    for x in (1, 5):
        L.fill(BODY["top"], x, 0, 2, 4, D)
        L.fill(BODY["top"], x, 1, 2, 2, T)
    # 肩当て(腕の上部)
    L.fill(ARM["top"], 0, 0, 4, 4, C)
    L.fill(ARM["top"], 1, 1, 2, 2, T)
    for s, h in (("outer", 5), ("front", 4), ("back", 4)):
        face = ARM[s]
        L.fill(face, 0, 0, 4, h, C)
        L.fill(face, 0, 1, 4, 1, D)
        L.fill(face, 0, h - 1, 4, 1, shade(C, .66))
    L.fill(ARM["outer"], 1, 2, 2, 2, (88, 94, 66))                        # 識別パッチ
    L.save("humanoid", "plate_carrier")


def combat_boots():
    L = Layer(103)
    B, D, K, LACE = (82, 58, 40), (58, 42, 30), (28, 27, 28), (176, 152, 108)
    for s in SIDES:
        face = LEG[s]
        L.fill(face, 0, 6, 4, 5, B)
        L.fill(face, 0, 6, 4, 1, K)                                       # 履き口
        L.fill(face, 0, 9, 4, 1, D)
        L.fill(face, 0, 11, 4, 1, K)                                      # 靴底
    f = LEG["front"]
    L.fill(f, 1, 6, 2, 4, K)
    for y in (7, 9):
        L.fill(f, 1, y, 2, 1, LACE)
    L.fill(f, 0, 10, 4, 1, D)                                             # つま先
    L.fill(LEG["back"], 1, 8, 2, 3, D)
    L.fill(LEG["back"], 1, 6, 2, 1, LACE)
    L.fill(LEG["outer"], 0, 8, 4, 1, shade(B, 1.18))
    L.fill(LEG["outer"], 3, 10, 1, 1, K)
    L.fill(LEG["bottom"], 0, 0, 4, 4, K)
    for y in (1, 3):
        L.fill(LEG["bottom"], 0, y, 4, 1, (52, 50, 50))
    L.save("humanoid", "combat_boots")


def tactical_pants():
    L = Layer(104)
    C, D, K = (94, 100, 76), (66, 73, 54), (32, 33, 34)
    camo = [(64, 72, 52), (128, 126, 100), (48, 50, 42)]

    def cloth(face, y, h):
        u, v, w, _ = face
        L.fill(face, 0, y, w, h, C)
        for col in camo:
            for _ in range(int(w * h / 7)):
                L.fill(face, int(L.rng.integers(0, w)), y + int(L.rng.integers(0, h)), 2, 1, col, .04)

    for s in ("front", "back", "right", "left"):                          # 腰まわり
        face = BODY[s]
        cloth(face, 7, 5)
        L.fill(face, 0, 7, face[2], 2, K)                                 # ベルト
        for x in range(0, face[2], 3):
            L.fill(face, x, 7, 1, 2, D)
    L.fill(BODY["front"], 3, 7, 2, 2, (148, 152, 156))                    # バックル
    L.fill(BODY["front"], 3, 9, 1, 3, D)
    L.pouch(BODY["back"], 1, 9, 2, 3, D)
    L.pouch(BODY["back"], 5, 9, 2, 3, D)
    for s in SIDES:
        cloth(LEG[s], 0, 12)
        L.fill(LEG[s], 0, 11, 4, 1, D)
    cloth(LEG["top"], 0, 4)
    f, o = LEG["front"], LEG["outer"]
    L.fill(f, 0, 4, 4, 4, K)                                              # 膝当て
    L.fill(f, 1, 5, 2, 2, (84, 88, 92))
    L.fill(f, 1, 4, 2, 1, (62, 64, 68))
    for s in ("outer", "inner", "back"):
        L.fill(LEG[s], 0, 5, 4, 1, K)                                     # 膝当ての帯
    L.pouch(o, 0, 1, 4, 4, shade(C, .9))                                  # 腿ポケット
    L.fill(f, 0, 1, 4, 1, D)                                              # 縫い目
    for s in ("outer", "inner"):
        L.fill(LEG[s], 2, 6, 1, 5, shade(C, .75))
    L.fill(LEG["back"], 0, 9, 4, 1, shade(C, .75))
    L.save("humanoid_leggings", "tactical_pants")


# ------------------------------------------------------------ HUD
LENS = 62                                                                 # レンズの直径(字の大きさの単位。画面では4倍)
PLATE = (250, 130)                                                        # レンズの外を覆う黒板の幅と、上下それぞれの高さ


def scope_image(line, tint, ring):
    """512x512。line=照準線の RGBA, tint=レンズ内の RGBA, ring=レンズ縁の RGB。4分割して字にする"""
    n, c, R = 512, 256, 250
    y, x = np.mgrid[0:n, 0:n] + .5 - c
    r = np.hypot(x, y)
    img = np.zeros((n, n, 4), np.uint8)
    lens = r <= R
    img[lens] = tint
    w = 34                                                                # 縁のぼかし
    edge = lens & (r > R - w)
    a = np.clip((r - (R - w)) / w, 0, 1) ** 2
    img[edge, :3] = (np.array(tint[:3]) * (1 - a[edge])[:, None]).astype(np.uint8)
    img[edge, 3] = np.maximum(tint[3], (a[edge] * 245).astype(np.uint8))

    def rect(x1, y1, x2, y2, col=line):
        sel = np.zeros((n, n), bool)
        sel[y1:y2, x1:x2] = True
        img[sel & lens] = col

    def four(d1, d2, h):                                                  # 中心から d1〜d2、太さ 2h の線を上下左右に引く
        rect(c - h, c - d2, c + h, c - d1)
        rect(c - h, c + d1, c + h, c + d2)
        rect(c - d2, c - h, c - d1, c + h)
        rect(c + d1, c - h, c + d2, c + h)
    four(10, 150, 1)                                                      # 細い十字。中心は空ける
    four(150, R, 4)                                                       # 太い支柱
    for i in range(1, 7):                                                 # ミル目盛り
        d, h = i * 22, 7 if i % 2 == 0 else 4
        for s in (-1, 1):
            rect(c + s * d - 1, c - h, c + s * d + 1, c + h)
            rect(c - h, c + s * d - 1, c + h, c + s * d + 1)
    img[(r <= 3)] = (255, 40, 30, 255)                                    # 光る中心点
    img[r > R] = (0, 0, 0, 255)
    img[(r > R - 1) & (r <= R + 4)] = (*ring, 255)
    return Image.fromarray(img, "RGBA")


def vehicle_sight(air):
    """車両の照準器 512x512。air=False は砲手の照準器(丸い視界・測距の目盛り)、True は枠だけの照準ポッド"""
    n, c, R = 512, 256, 250
    if air:
        img = np.zeros((n, n, 4), np.uint8)
    else:
        img = np.array(scope_image((0, 0, 0, 0), (40, 70, 40, 26), (30, 34, 30)))
        y, x = np.mgrid[0:n, 0:n] + .5 - c
        img[np.hypot(x, y) <= 4] = (40, 70, 40, 26)                       # 小銃用の中心点は使わない
    im = Image.fromarray(img, "RGBA")
    d = ImageDraw.Draw(im)
    col = (90, 255, 120, 235) if air else (255, 176, 60, 240)
    line = lambda *a: d.line(a, fill=col, width=3)
    if air:
        for sx in (-1, 1):
            for sy in (-1, 1):                                            # 四隅の枠
                line(c + sx * 200, c + sy * 200, c + sx * 140, c + sy * 200)
                line(c + sx * 200, c + sy * 200, c + sx * 200, c + sy * 140)
                line(c + sx * 34, c + sy * 34, c + sx * 16, c + sy * 34)
                line(c + sx * 34, c + sy * 34, c + sx * 34, c + sy * 16)
            line(c + sx * 50, c, c + sx * 118, c)
            line(c, c + sx * 50, c, c + sx * 118)
        d.rectangle((c - 2, c - 2, c + 1, c + 1), fill=col)
    else:
        line(c, c, c - 14, c + 20)                                        # 中心の山形。頂点が狙点
        line(c, c, c + 14, c + 20)
        for sx in (-1, 1):
            line(c + sx * 40, c, c + sx * 190, c)
            for i in range(1, 6): line(c + sx * (40 + i * 28), c - (9 if i % 2 else 5), c + sx * (40 + i * 28), c)
        for i in range(5):                                                # 落差の目盛り
            y0, w = c + 44 + i * 26, 26 - i * 4
            line(c - w, y0, c + w, y0)
        line(c, c + 44, c, c + 170)
        line(c, c - 190, c, c - 60)
    return im


SCOPE_TEXT = "\ue018\ue021\ue019\ue021\ue01a\ue020\ue010\ue020\ue011\ue020\ue024\ue012\ue020\ue013\ue020\ue01a\ue020"


def solid(im, x, y):
    """見えない点を打つ。字の幅は右端の透明でない画素で決まるので、余白のある絵は詰まって左右にずれる"""
    r, g, b, a = im.getpixel((x, y))
    if a == 0:
        im.putpixel((x, y), (255, 255, 255, 1))


HURT = 16                                                             # 撃たれた方向の数。上から時計回り


def hurt_sheet():
    """撃たれた方向を示す赤い弧。1つ 160x160、4x4 に並べる"""
    n = 160
    sheet = Image.new("RGBA", (n * 4, n * 4), (0, 0, 0, 0))
    y, x = np.mgrid[0:n, 0:n] + .5 - n / 2
    r, a = np.hypot(x, y), np.degrees(np.arctan2(x, -y))
    for k in range(HURT):
        d = np.abs((a - k * 360 / HURT + 180) % 360 - 180)
        arc = np.clip((21 - d) / 9, 0, 1) * np.clip((r - 60) / 2, 0, 1) * np.clip((74 - r) / 5, 0, 1)
        tip = np.clip((r - 50 - d * 1.3) / 2, 0, 1) * (r <= 62) * (d < 9)                  # 中心と反対側へ広がる矢じり
        v = np.maximum(arc, tip)
        im = Image.fromarray(np.dstack([np.full((n, n), 255), 40 + 50 * v, 30 + 20 * v, v * 235]).astype(np.uint8), "RGBA")
        solid(im, n - 1, 0)
        sheet.paste(im, (k % 4 * n, k // 4 * n))
    return sheet


def menu_image():
    """54マスの画面の下地 176x222(標準のチェストと同じ配置)"""
    im = Image.new("RGBA", (176, 222), (42, 47, 40, 255))
    d = ImageDraw.Draw(im)
    rng = np.random.default_rng(77)
    a = np.asarray(im).astype(int).copy()
    a[..., :3] += rng.integers(-2, 3, (222, 176, 1))                  # 塗装のむら
    im = Image.fromarray(a.astype(np.uint8), "RGBA")
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 175, 221), outline=(12, 14, 12, 255))
    d.line((1, 1, 174, 1), fill=(92, 100, 84, 255)); d.line((1, 1, 1, 220), fill=(72, 80, 66, 255))
    d.line((1, 220, 174, 220), fill=(24, 27, 23, 255)); d.line((174, 1, 174, 220), fill=(24, 27, 23, 255))
    d.rectangle((2, 2, 173, 15), fill=(24, 28, 24, 255))              # 題の帯
    d.line((2, 15, 173, 15), fill=(226, 142, 44, 255))
    for i in range(4):                                                # 右上の警戒縞
        d.polygon(((150 + i * 6, 14), (154 + i * 6, 3), (157 + i * 6, 3), (153 + i * 6, 14)), fill=(226, 142, 44, 255))
    d.rectangle((2, 126, 173, 137), fill=(140, 146, 126, 255))        # 「インベントリ」の濃い灰色の字が読める明るさ
    d.line((2, 126, 173, 126), fill=(226, 142, 44, 255))
    rows = [17 + 18 * j for j in range(6)] + [139 + 18 * j for j in range(3)] + [197]
    for j, y in enumerate(rows):
        for i in range(9):
            x = 7 + 18 * i
            d.rectangle((x, y, x + 17, y + 17), fill=(66, 73, 61, 255))
            d.rectangle((x, y, x + 16, y + 16), fill=(18, 21, 18, 255))
            d.rectangle((x + 1, y + 1, x + 16, y + 16), fill=(31, 35, 30, 255) if j < 6 else (37, 41, 35, 255))
    for x, y in ((4, 218), (171, 218), (4, 122), (171, 122)):         # 留め具
        d.point((x, y), fill=(150, 156, 138, 255))
    return im


def scope_glyphs(font, name, img, first):
    """レンズの4分割(字4つ)。first=左上の文字"""
    out = []
    top = LENS // 2 - 3                                                   # 題字の行で画面の中央に来る高さ
    for i in range(4):
        x, y = i % 2 * 256, i // 2 * 256
        part = img.crop((x, y, x + 256, y + 256))
        solid(part, 255, 0)
        part.save(font / f"{name}_{i}.png")
        out.append((f"{name}_{i}", chr(first + i), LENS // 2, top - i // 2 * (LENS // 2)))
    return out


def smoke_puffs():
    """発煙弾の煙の塊。中ほどは不透明、縁だけがほどける灰白色の絵を3種類"""
    n = 64
    y, x = np.mgrid[0:n, 0:n] / (n - 1) * 2 - 1
    for k in range(3):
        rng = np.random.default_rng(900 + k)
        tex = np.zeros((n, n))
        for cells, g in ((4, .5), (8, .3), (16, .2)):                     # 大小のむらを重ねる
            im = Image.fromarray((rng.random((cells, cells)) * 255).astype(np.uint8)).resize((n, n), Image.BICUBIC)
            tex += np.asarray(im) / 255 * g
        edge = 1 - np.hypot(x, y) + (tex - .5) * .55
        a = np.clip(edge / .28, 0, 1)
        shade = 176 + (tex - .5) * 90 - y * 16                            # 下ほど暗い
        img = np.dstack([np.clip(shade + d, 0, 255) for d in (0, 1, 3)] + [a * 250]).astype(np.uint8)
        name = f"smoke_puff_{k}"
        Image.fromarray(img, "RGBA").save(A / "textures" / "item" / f"{name}.png")
        face = {"uv": [0, 0, 16, 16], "texture": "#0"}
        write_json(A / "models" / "item" / f"{name}.json", {"textures": {"0": f"{NS}:item/{name}", "particle": f"{NS}:item/{name}"},
                   "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "shade": False, "faces": {"north": face, "south": face}}]})
        write_json(A / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})


def lock_image():
    img = np.zeros((64, 64, 4), np.uint8)
    red, dark = (255, 48, 40, 255), (90, 0, 0, 255)

    def rect(x1, y1, x2, y2, c):
        img[y1:y2, x1:x2] = c

    for fx in (False, True):
        for fy in (False, True):
            for x1, y1, x2, y2, c in ((0, 0, 20, 6, dark), (0, 0, 6, 20, dark), (1, 1, 19, 5, red), (1, 1, 5, 19, red)):
                rect(64 - x2 if fx else x1, 64 - y2 if fy else y1, 64 - x1 if fx else x2, 64 - y1 if fy else y2, c)
    for a in ((30, 8, 34, 18), (30, 46, 34, 56), (8, 30, 18, 34), (46, 30, 56, 34)):
        rect(*a, red)
    y, x = np.mgrid[0:64, 0:64] + .5 - 32
    d = np.abs(x) + np.abs(y)
    img[(d <= 8) & (d > 5)] = red
    return Image.fromarray(img, "RGBA")


CHARTS = ("steppe", "zagros", "strait", "levant", "tundra", "taiga", "alpine", "fjord", "dunes", "oasis", "canyon", "savanna",
          "jungle", "paddy", "atoll", "volcano", "metro", "harbor", "airport", "dam")                       # Maps.all() と同じ順
ZOOM = 30                                                               # 拡大したミニマップの一辺の枚数(Chart.TILES)
MARKS = 24                                                              # 印の種類の数。1つ 7×24 画素(上の7だけ使う)、4倍の解像度


def map_glyph(font, i, id, im):
    """地図1枚の絵(ミニマップ90・出撃画面108・拡大)。i=絵の番号(アドオンは 32〜63)"""
    prov = []
    im = im.convert("RGB")
    c = (im.width - 640) // 2
    full = im.crop((c, c, c + 640, c + 640))
    im = full.resize((256, 256), Image.LANCZOS)
    a = np.asarray(im).astype(float)
    a = (a - 128) * 1.08 + 112                                      # 印が見えるよう少し暗くする
    a[[0, 1, -1, -2]] = 24
    a[:, [0, 1, -1, -2]] = 24
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).convert("RGBA").save(font / f"map_{id}.png")
    for first, h, asc in ((0xEC00, 90, 7), (0xEC40, 108, -4)):
        prov.append({"type": "bitmap", "file": f"{NS}:font/map_{id}.png", "height": h, "ascent": asc, "chars": [chr(first + i)]})
    # 拡大したミニマップ。270 画素の地図を 9 画素角に切り、情報欄の1行に10枚ずつ並べる
    near = np.asarray(full.resize((ZOOM * 16, ZOOM * 16), Image.LANCZOS)).astype(float)
    Image.fromarray(np.clip((near - 128) * 1.08 + 112, 0, 255).astype(np.uint8)).convert("RGBA").quantize(64, method=Image.Quantize.FASTOCTREE, dither=0).save(font / f"near_{id}.png", optimize=True)
    prov.append({"type": "bitmap", "file": f"{NS}:font/near_{id}.png", "height": 9, "ascent": 7,
                 "chars": ["".join(chr(0xF0000 + i * ZOOM * ZOOM + r * ZOOM + c) for c in range(ZOOM)) for r in range(ZOOM)]})
    return prov


def chart_glyphs(font):
    """地図の絵(ミニマップ90・出撃画面108)と、その上に重ねる印。Chart.java と対"""
    prov = []
    for i, id in enumerate(CHARTS):
        prov += map_glyph(font, i, id, Image.open(ROOT / "tools" / "data" / "maps" / f"{id}.png"))
    sheet = Image.new("RGBA", (28 * MARKS, 96), (0, 0, 0, 0))
    ink, white = (16, 16, 16, 255), (255, 255, 255, 255)
    from build import font as ttf
    for k in range(MARKS):
        im = Image.new("RGBA", (28, 28), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        if k == 0:
            d.ellipse((7, 7, 20, 20), fill=ink); d.ellipse((9, 9, 18, 18), fill=white)
        elif k == 1:
            d.polygon(((13, 2), (25, 14), (13, 26), (1, 14)), fill=ink); d.polygon(((13, 6), (21, 14), (13, 22), (5, 14)), fill=white)
        elif k < 10:
            a = np.radians((k - 2) * 45)
            pt = lambda v: [(13.5 + x * np.cos(a) - y * np.sin(a), 13.5 + x * np.sin(a) + y * np.cos(a)) for x, y in v]
            d.polygon(pt(((0, -13.5), (10.5, 11), (0, 6), (-10.5, 11))), fill=ink); d.polygon(pt(((0, -9), (6.8, 7.2), (0, 3), (-6.8, 7.2))), fill=white)
        elif k < 19:
            d.rounded_rectangle((0, 0, 27, 27), 5, fill=ink); d.rounded_rectangle((2, 2, 25, 25), 4, fill=white)
            d.text((14, 14), chr(65 + k - 10), font=ttf(24), fill=ink, anchor="mm", stroke_width=1, stroke_fill=ink)
        elif k == 19:
            for w, c in ((11, ink), (6, white)):
                d.line((5, 5, 22, 22), fill=c, width=w); d.line((22, 5, 5, 22), fill=c, width=w)
        im.putpixel((27, 0), (255, 255, 255, 1) if im.getpixel((27, 0))[3] == 0 else im.getpixel((27, 0)))      # 字の幅を7にそろえる見えない点
        sheet.paste(im, (28 * k, 0))
    sheet.save(font / "marks.png")
    for k in range(9):                                                  # 出撃画面の旗印。色はプラグインが付ける
        n = f"flag_{chr(97 + k)}"
        im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        d.ellipse((1, 1, 30, 30), fill=ink); d.ellipse((3, 3, 28, 28), fill=white)
        d.text((16, 16), chr(65 + k), font=ttf(24), fill=ink, anchor="mm", stroke_width=1, stroke_fill=ink)
        (A / "textures" / "item").mkdir(parents=True, exist_ok=True)
        im.save(A / "textures" / "item" / f"{n}.png")
        write_json(A / "models" / "item" / f"{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{n}"}})
        write_json(A / "items" / f"{n}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{n}", "tints": [{"type": "minecraft:custom_model_data", "index": 0, "default": -1}]}})
    for y in range(90 - 7 + 1):                                         # 下地の次の行に書くので、上へ9ずらして始まる
        prov.append({"type": "bitmap", "file": f"{NS}:font/marks.png", "height": 24, "ascent": 16 - y, "chars": ["".join(chr(0xE200 + y * MARKS + k) for k in range(MARKS))]})
    return prov


def ui_icons():
    """画面のボタンと待機ワールドの道具の絵 32x32。形を描くと、まわりに黒い縁取りを付ける"""
    from PIL import ImageFilter
    khaki, dark, orange, red = (202, 194, 156), (112, 110, 82), (240, 152, 46), (222, 72, 56)

    def tank(d, y=0):
        d.rectangle((6, 19 + y, 26, 22 + y), fill=khaki); d.rounded_rectangle((3, 22 + y, 28, 27 + y), 2, fill=dark)
        for x in range(6, 27, 5):
            d.rectangle((x, 24 + y, x + 1, 25 + y), fill=khaki)
        d.rectangle((10, 14 + y, 20, 18 + y), fill=khaki); d.line((20, 16 + y, 29, 16 + y), fill=khaki, width=2)

    def man(d, x, y, c):
        d.pieslice((x - 5, y - 6, x + 5, y + 5), 180, 360, fill=c); d.rectangle((x - 6, y - 1, x + 6, y), fill=c)     # ヘルメット
        d.rectangle((x - 3, y + 1, x + 3, y + 4), fill=(224, 184, 148)); d.rounded_rectangle((x - 7, y + 6, x + 7, y + 15), 3, fill=c)

    def party(d):
        man(d, 8, 11, dark); man(d, 23, 11, dark); man(d, 15, 14, orange)

    def kit(d):                                                       # プレートキャリア
        d.rectangle((8, 3, 11, 12), fill=dark); d.rectangle((20, 3, 23, 12), fill=dark)
        d.polygon(((8, 9), (23, 9), (27, 14), (27, 28), (4, 28), (4, 14)), fill=khaki)
        for x in (6, 13, 20):
            d.rectangle((x, 19, x + 5, 26), fill=dark); d.rectangle((x, 19, x + 5, 20), fill=orange)
        d.rectangle((11, 12, 20, 15), fill=dark)

    def tidy(d):
        tank(d, 1); d.line((19, 3, 28, 12), fill=red, width=3); d.line((28, 3, 19, 12), fill=red, width=3)

    def garage(d):
        tank(d, 1); d.ellipse((3, 2, 11, 10), fill=orange); d.rectangle((6, 0, 8, 5), fill=(0, 0, 0, 0)); d.line((9, 8, 15, 12), fill=orange, width=3)

    def armory(d):                                                    # 弾薬と木箱
        for x in (6, 13, 20):
            d.pieslice((x, 2, x + 5, 12), 180, 360, fill=(206, 120, 66)); d.rectangle((x, 7, x + 5, 15), fill=(226, 186, 84))
        d.rectangle((3, 14, 28, 28), fill=dark); d.rectangle((3, 14, 28, 17), fill=khaki)
        d.rectangle((13, 16, 18, 21), fill=orange); d.rectangle((5, 24, 26, 25), fill=khaki)

    def play(d):                                                      # 照準と、出撃の三角
        d.ellipse((4, 4, 27, 27), outline=orange, width=3)
        for b in ((15, 1, 16, 7), (15, 24, 16, 30), (1, 15, 7, 16), (24, 15, 30, 16)):
            d.rectangle(b, fill=orange)
        d.polygon(((12, 10), (22, 15.5), (12, 21)), fill=(246, 240, 222))

    def leave(d):
        d.rectangle((4, 3, 18, 28), fill=dark); d.rectangle((7, 6, 15, 28), fill=(40, 42, 34)); d.rectangle((13, 16, 14, 18), fill=orange)
        d.rectangle((15, 14, 23, 17), fill=red); d.polygon(((22, 9), (29, 15.5), (22, 22)), fill=red)

    def back(d):
        d.polygon(((3, 13), (13, 4), (13, 22)), fill=khaki); d.rectangle((13, 10, 22, 16), fill=khaki)
        d.pieslice((14, 10, 28, 27), 270, 90, fill=khaki); d.pieslice((17, 17, 21, 20), 270, 90, fill=(0, 0, 0, 0)); d.rectangle((12, 21, 21, 27), fill=khaki)

    def arrow(flip):
        def draw(d):
            p = [(5, 12), (16, 12), (16, 5), (27, 15.5), (16, 26), (16, 19), (5, 19)]
            d.polygon([(31 - x if flip else x, y) for x, y in p], fill=khaki)
        return draw

    def chart(d):
        d.polygon(((3, 7), (11, 4), (11, 25), (3, 28)), fill=khaki); d.polygon(((11, 4), (20, 7), (20, 28), (11, 25)), fill=(176, 168, 130)); d.polygon(((20, 7), (28, 4), (28, 25), (20, 28)), fill=khaki)
        d.line((5, 22, 10, 17, 15, 20, 19, 14), fill=dark, width=2); d.ellipse((18, 5, 26, 13), fill=red); d.polygon(((19, 11), (25, 11), (22, 18)), fill=red); d.rectangle((21, 8, 23, 10), fill=(246, 240, 222))

    for name, draw in {"party": party, "kit": kit, "tidy": tidy, "armory": armory, "play": play, "leave": leave, "garage": garage, "back": back, "prev": arrow(True), "next": arrow(False), "map": chart}.items():
        im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        draw(ImageDraw.Draw(im))
        a = np.asarray(im).astype(float)
        a[..., :3] *= np.linspace(1.12, .82, 32)[:, None, None]         # 上から光
        im = Image.fromarray(a.clip(0, 255).astype(np.uint8), "RGBA")
        rim = im.getchannel("A").filter(ImageFilter.MaxFilter(3))
        out = Image.new("RGBA", (32, 32), (14, 16, 13, 255))
        out.putalpha(rim)
        out.alpha_composite(im)
        n = f"ui_{name}"
        (A / "textures" / "item").mkdir(parents=True, exist_ok=True)
        out.save(A / "textures" / "item" / f"{n}.png")
        write_json(A / "models" / "item" / f"{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{n}"}})
        write_json(A / "items" / f"{n}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{n}"}})
    seat_icons()


DIGITS = ["", "010110010010111", "111001111100111", "111001011001111", "101101111001001", "111100111001111", "111100111101111", "111001001010010", "111101111101111", "111101111001111"]


def seat_icons():
    """乗車中のホットバーに出す席の絵。右下に数字キーの番号。手に持つ姿では何も描かない"""
    from PIL import ImageFilter
    khaki, dark, orange, red, pale = (206, 198, 160), (58, 60, 46), (255, 152, 44), (224, 72, 58), (246, 240, 222)

    def drive(d):
        d.ellipse((2, 2, 25, 25), outline=orange, width=4); d.ellipse((10, 10, 17, 17), fill=orange)
        d.rectangle((4, 12, 23, 15), fill=orange); d.rectangle((12, 14, 15, 23), fill=orange)

    def mg(d, y=0):
        d.rectangle((1, 9 + y, 14, 11 + y), fill=khaki); d.rectangle((9, 7 + y, 24, 13 + y), fill=khaki); d.rectangle((24, 9 + y, 28, 11 + y), fill=dark)
        d.rectangle((13, 13 + y, 19, 18 + y), fill=orange); d.polygon(((9, 14 + y), (12, 14 + y), (6, 25), (3, 25)), fill=dark)

    def gun(d): mg(d)

    def open_(d):
        mg(d, 5); d.ellipse((18, 1, 26, 9), fill=red); d.rectangle((16, 7, 28, 9), fill=red)

    def sit(d):
        d.rectangle((5, 2, 10, 20), fill=khaki); d.rectangle((5, 16, 21, 21), fill=khaki); d.rectangle((6, 21, 9, 27), fill=dark); d.rectangle((17, 21, 20, 27), fill=dark)

    def taken(d):
        d.ellipse((8, 2, 18, 12), fill=(122, 122, 112)); d.pieslice((3, 13, 23, 37), 180, 360, fill=(122, 122, 112))

    for name, draw in {"drive": drive, "gun": gun, "open": open_, "sit": sit, "taken": taken}.items():
        for k in range(10):
            if k == 0 and name != "drive":
                continue
            im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
            draw(ImageDraw.Draw(im))
            if k:
                num = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
                nd = ImageDraw.Draw(num)
                for i, c in enumerate(DIGITS[k]):
                    if c == "1":
                        x, y = 22 + i % 3 * 3, 16 + i // 3 * 3
                        nd.rectangle((x, y, x + 2, y + 2), fill=pale)
                back = Image.new("RGBA", (32, 32), (14, 16, 13, 255))
                back.putalpha(num.getchannel("A").filter(ImageFilter.MaxFilter(5)))
                im.alpha_composite(back)
                im.alpha_composite(num)
            out = Image.new("RGBA", (32, 32), (14, 16, 13, 255))
            out.putalpha(im.getchannel("A").filter(ImageFilter.MaxFilter(3)))
            out.alpha_composite(im)
            n = f"ui_seat_{name}" + (f"_{k}" if k else "")
            out.save(A / "textures" / "item" / f"{n}.png")
            write_json(A / "models" / "item" / f"{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{n}"}})
            write_json(A / "items" / f"{n}.json", {"model": {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [
                {"when": "gui", "model": {"type": "minecraft:model", "model": f"{NS}:item/{n}"}}], "fallback": {"type": "minecraft:empty"}}})


def build():
    for fn in (light_vest, plate_carrier, combat_boots, tactical_pants):
        fn()
    for id, layer in (("light_vest", "humanoid"), ("plate_carrier", "humanoid"),
                      ("combat_boots", "humanoid"), ("tactical_pants", "humanoid_leggings")):
        write_json(A / "equipment" / f"{id}.json", {"layers": {layer: [{"texture": f"{NS}:{id}"}]}})
    font = A / "textures" / "font"
    font.mkdir(parents=True, exist_ok=True)
    glyphs = scope_glyphs(font, "scope", scope_image((8, 8, 8, 255), (0, 0, 0, 0), (38, 40, 44)), 0xE010)
    glyphs += scope_glyphs(font, "scope_ir", scope_image((10, 40, 16, 255), (60, 220, 90, 60), (30, 62, 36)), 0xE014)
    glyphs += scope_glyphs(font, "sight_gunner", vehicle_sight(False), 0xE030) + scope_glyphs(font, "sight_pod", vehicle_sight(True), 0xE034)
    # レンズの外の黒板。上は「レンズ中心より上」、下は「レンズ下端より下」、左右はレンズの高さだけ
    top, (w, h) = LENS // 2 - 3, PLATE
    clear = LENS                                                          # 上の黒板の字は下にレンズ分の透明部を持つ(ascent <= height の制約)
    im = np.zeros((h + clear, w, 4), np.uint8)
    im[:h + 1, :, 3] = 255                                                # 1段重ねて継ぎ目を出さない
    Image.fromarray(im, "RGBA").save(font / "plate_top.png")
    Image.new("RGBA", (w, h), (0, 0, 0, 255)).save(font / "plate_bottom.png")
    side = (w - LENS) // 2
    Image.new("RGBA", (side, LENS), (0, 0, 0, 255)).save(font / "plate_side.png")
    glyphs += [("plate_top", chr(0xE018), h + clear, h + top), ("plate_bottom", chr(0xE019), h, top - LENS), ("plate_side", chr(0xE01A), LENS, top), ("lock", chr(0xE003), 16, 5)]
    lock_image().save(font / "lock.png")
    menu_image().save(font / "menu.png")
    ui_icons()
    glyphs += [("menu", chr(0xEC80), 222, 13)]
    hurt_sheet().save(font / "hurt.png")
    hurt = {"type": "bitmap", "file": f"{NS}:font/hurt.png", "height": 40, "ascent": 17, "chars": ["".join(chr(0xE040 + r * 4 + c) for c in range(4)) for r in range(4)]}
    smoke_puffs()
    for old in ("scope.png", "scope_ir.png"):
        (font / old).unlink(missing_ok=True)
    side_adv = {chr(0xE020): -1, chr(0xE021): -(w + 1), chr(0xE024): -LENS}
    side_adv.update({chr(0xE100 + k): 1 << k for k in range(8)} | {chr(0xE108 + k): -(1 << k) for k in range(8)})
    write_json(A / "font" / "hud.json", {"providers": [{"type": "space", "advances": side_adv}] + [
        {"type": "bitmap", "file": f"{NS}:font/{name}.png", "height": h_, "ascent": a, "chars": [ch]} for name, ch, h_, a in glyphs] + [hurt] + chart_glyphs(font)})
    # スコープの文字列(Guns.scopeText と同じ並び): 上板 下板 左板 レンズ 右板。全体の幅は w
    adv = {chr(0xE018): w + 1, chr(0xE019): w + 1, chr(0xE01A): side + 1, **{chr(0xE010 + i): LENS // 2 + 1 for i in range(8)}, **side_adv}
    text = SCOPE_TEXT
    assert sum(adv[c] for c in text) == w, sum(adv[c] for c in text)
