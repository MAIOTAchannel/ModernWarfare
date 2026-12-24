"""モデル生成キット: 直方体を組んで Minecraft 26.3 の item model JSON と専用テクスチャ(PNG)を焼く。

m = Model()                              # 単位 m、前=-Z 上=+Y 右=+X
m.box(x1,y1,z1, x2,y2,z2, "olive")       # 直方体
m.box(..., rot=(rx,ry,rz), at=(ox,oy,oz))# at を中心に X→Y→Z の順で回転(度、任意角)。at 省略時は箱の中心
m.beam((x,y,z),(x,y,z), w, h, mat)       # 2点を結ぶ角材(傾斜装甲・支柱・ブレード)。roll=度
m.cyl((x,y,z),(x,y,z), r, mat, r2=None)  # 2点を結ぶ円柱(8角形、箱4個)。r2 で先細り(steps 段)
m.wheel(x,y,z, r, width)                 # 車輪(軸=X)
m.track(x, y, z1, z2, r, width)          # 履帯(前後端が丸い)と転輪
m.wing((x,y,z)付け根前縁, 付け根翼弦, (x,y,z)翼端前縁, 翼端翼弦, 厚み, mat, n) # 後退翼/尾翼
m.sphere(x,y,z, r, mat)
for s in m.sides(): m.box(s*1.0, ...)    # s=-1,+1 で左右対称(x1>x2 は自動で直る)

mat  : MATS のキー。decal: DECALS のキー(面に描く模様)。decal_faces="n" 等で面を限定(省略=全面)
面名 : n=前(-Z) s=後(+Z) e=右(+X) w=左(-X) u=上 d=下
glow=True で暗所でも光る。
"""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
NS = "modernwarfare"
PACK = ROOT / "resourcepack"

# 材質: (基本色, 雑音の強さ, 種別, 追加色)
MATS = {
    "olive": ((88, 94, 62), .07, "plain", None),
    "olive_dark": ((62, 68, 45), .07, "plain", None),
    "camo": ((92, 99, 64), .05, "camo", [(52, 60, 38), (118, 104, 72), (38, 40, 32)]),
    "camo_desert": ((186, 164, 122), .05, "camo", [(150, 122, 82), (206, 188, 150), (118, 98, 70)]),
    "camo_grey": ((126, 134, 142), .04, "camo", [(100, 109, 118), (148, 155, 161), (112, 120, 128)]),
    "camo_digital": ((100, 106, 84), .04, "digital", [(66, 74, 56), (136, 134, 108), (48, 50, 44)]),
    "sand": ((184, 163, 124), .06, "plain", None),
    "tan": ((158, 134, 98), .06, "plain", None),
    "navy_grey": ((116, 124, 132), .04, "plain", None),
    "light_grey": ((168, 174, 178), .04, "plain", None),
    "dark_grey": ((66, 70, 74), .06, "plain", None),
    "gunmetal": ((54, 57, 62), .08, "metal", None),
    "steel": ((132, 137, 142), .08, "metal", None),
    "polished": ((178, 183, 188), .06, "metal", None),
    "black": ((34, 35, 38), .08, "plain", None),
    "polymer_tan": ((150, 128, 94), .05, "plain", None),
    "polymer_green": ((76, 84, 58), .05, "plain", None),
    "wood": ((128, 80, 44), .06, "wood", [(92, 54, 28)]),
    "rubber": ((38, 38, 40), .10, "plain", None),
    "glass": ((58, 92, 112), .02, "glass", [(150, 196, 214)]),
    "canopy": ((92, 84, 48), .02, "glass", [(214, 190, 110)]),
    "lens_red": ((190, 34, 30), .02, "glass", [(255, 150, 130)]),
    "lens_blue": ((40, 110, 210), .02, "glass", [(170, 220, 255)]),
    "lens_green": ((40, 170, 80), .02, "glass", [(190, 255, 190)]),
    "red": ((168, 40, 34), .05, "plain", None),
    "orange": ((206, 112, 32), .05, "plain", None),
    "yellow": ((212, 176, 48), .05, "plain", None),
    "white": ((222, 224, 222), .03, "plain", None),
    "brass": ((190, 150, 66), .07, "metal", None),
    "copper": ((176, 104, 66), .07, "metal", None),
    "canvas": ((104, 102, 74), .09, "canvas", None),
    "canvas_tan": ((156, 138, 102), .09, "canvas", None),
    "leather": ((74, 52, 36), .09, "canvas", None),
    "burnt": ((74, 62, 56), .14, "metal", None),
    "neon_cyan": ((90, 230, 240), .01, "plain", None),
}
# tread=履帯/タイヤ溝 grille=横スリット vents=縦スリット panel=外板の継ぎ目 rivets=リベット
# holes=放熱穴 ribs=縦リブ hazard=警告縞 screen=表示画面 label=文字風の印字 stripe=帯
# rail=ピカティニーレール(Z方向の溝) roundel=円形標識 cross=救急十字
DECALS = {"tread", "grille", "vents", "panel", "rivets", "holes", "ribs", "hazard", "screen",
          "label", "stripe", "rail", "roundel", "cross"}

# 面: 法線, u方向, v方向 (Minecraft の標準 UV 向き)
FACES = {
    "n": ((0, 0, -1), (-1, 0, 0), (0, -1, 0)), "s": ((0, 0, 1), (1, 0, 0), (0, -1, 0)),
    "e": ((1, 0, 0), (0, 0, -1), (0, -1, 0)), "w": ((-1, 0, 0), (0, 0, 1), (0, -1, 0)),
    "u": ((0, 1, 0), (1, 0, 0), (0, 0, 1)), "d": ((0, -1, 0), (1, 0, 0), (0, 0, -1)),
}
MC = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}


def rot_zyx(rx, ry, rz):
    """Minecraft の EulerXYZRotation (JOML rotationZYX) と同じ: Rz*Ry*Rx"""
    x, y, z = map(math.radians, (rx, ry, rz))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def euler_of(R):
    sy = max(-1.0, min(1.0, -R[2, 0]))
    ry = math.asin(sy)
    if abs(sy) < 0.99999:
        rx, rz = math.atan2(R[2, 1], R[2, 2]), math.atan2(R[1, 0], R[0, 0])
    else:
        rx, rz = math.atan2(-R[1, 2], R[1, 1]), 0.0
    return tuple(math.degrees(a) for a in (rx, ry, rz))


class Box:
    __slots__ = ("lo", "hi", "R", "euler", "at", "mat", "decal", "decal_faces", "glow", "skip")

    def corners(self):
        c = np.array([[(self.lo, self.hi)[i >> k & 1][k] for k in range(3)] for i in range(8)])
        return c if self.R is None else (c - self.at) @ self.R.T + self.at


class Model:
    def __init__(self):
        self.boxes = []

    @staticmethod
    def sides():
        return (-1, 1)

    def box(self, x1, y1, z1, x2, y2, z2, mat, rot=None, at=None, decal=None, decal_faces=None, glow=False, skip=""):
        if mat not in MATS:
            raise KeyError(f"unknown material {mat}")
        if decal and decal not in DECALS:
            raise KeyError(f"unknown decal {decal}")
        b = Box()
        b.lo = np.minimum((x1, y1, z1), (x2, y2, z2)).astype(float)
        b.hi = np.maximum((x1, y1, z1), (x2, y2, z2)).astype(float)
        if rot and any(abs(a) > 1e-6 for a in rot):
            b.euler, b.R = tuple(rot), rot_zyx(*rot)
            b.at = np.array(at, float) if at is not None else (b.lo + b.hi) / 2
        else:
            b.euler = b.R = b.at = None
        b.mat, b.decal, b.decal_faces, b.glow, b.skip = mat, decal, decal_faces, glow, skip
        self.boxes.append(b)
        return b

    def _frame(self, a, b, roll=0):
        a, b = np.array(a, float), np.array(b, float)
        d = b - a
        L = float(np.linalg.norm(d))
        f = d / L
        up = np.array([0, 1., 0]) if abs(f[1]) < .999 else np.array([0, 0, 1.])
        r = np.cross(f, up)
        r /= np.linalg.norm(r)
        R = np.column_stack([r, np.cross(r, f), -f])   # 局所 -Z が f を向く
        return (a + b) / 2, L, R @ rot_zyx(0, 0, roll)

    def beam(self, a, b, w, h, mat, roll=0, **kw):
        c, L, R = self._frame(a, b, roll)
        return self.box(c[0] - w / 2, c[1] - h / 2, c[2] - L / 2, c[0] + w / 2, c[1] + h / 2, c[2] + L / 2,
                        mat, rot=euler_of(R), at=c, **kw)

    def cyl(self, a, b, r, mat, r2=None, steps=4, **kw):
        if r2 is not None and abs(r2 - r) > 1e-9:
            a, b = np.array(a, float), np.array(b, float)
            for i in range(steps):
                self.cyl(a + (b - a) * i / steps, a + (b - a) * (i + 1) / steps,
                         r + (r2 - r) * (i + .5) / steps, mat, **kw)
            return
        side = r * math.tan(math.pi / 8)
        for k in range(4):
            self.beam(a, b, 2 * side, 2 * r, mat, roll=45 * k, **kw)

    def sphere(self, x, y, z, r, mat, **kw):
        for f, q in ((.38, .92), (.71, .71), (.92, .38)):
            self.cyl((x, y - r * q, z), (x, y + r * q, z), r * f, mat, **kw)

    def wheel(self, x, y, z, r, width, tire="rubber", hub="olive_dark"):
        h = width / 2
        self.cyl((x - h, y, z), (x + h, y, z), r, tire, decal="tread", decal_faces="ud")
        self.cyl((x - h * 1.06, y, z), (x + h * 1.06, y, z), r * .58, hub)
        self.cyl((x - h * 1.14, y, z), (x + h * 1.14, y, z), r * .2, "steel")

    def track(self, x, y, z1, z2, r, width, n=6, hub="olive_dark"):
        """x=中心, y=車輪中心の高さ, z1(前)..z2(後)=前後端の車輪中心, r=履帯の外半径"""
        h, t = width / 2, r * .16
        self.box(x - h, y + r - t, z1, x + h, y + r, z2, "gunmetal", decal="tread")
        self.box(x - h, y - r, z1, x + h, y - r + t, z2, "gunmetal", decal="tread")
        for z in (z1, z2):
            self.cyl((x - h, y, z), (x + h, y, z), r, "gunmetal", decal="tread", decal_faces="ud")
            self.cyl((x - h * 1.05, y, z), (x + h * 1.05, y, z), r * .6, hub)
        for i in range(n):
            z = z1 + (z2 - z1) * (i + .5) / n
            rr = min(r * .82, (z2 - z1) / n * .49)
            self.cyl((x - h * .9, y - (r - t - rr), z), (x + h * .9, y - (r - t - rr), z), rr, "rubber")
            self.cyl((x - h * 1.02, y - (r - t - rr), z), (x + h * 1.02, y - (r - t - rr), z), rr * .62, hub)

    def wing(self, root, root_chord, tip, tip_chord, thick, mat, n=6, **kw):
        """翼幅方向に n 分割した帯 + 前縁/後縁の斜め材。root/tip は前縁の座標。垂直尾翼にも使える"""
        root, tip = np.array(root, float), np.array(tip, float)
        te0, te1 = root + (0, 0, root_chord), tip + (0, 0, tip_chord)
        span = tip - root
        vertical = abs(span[1]) > abs(span[0])
        ang = math.degrees(math.atan2(span[1], span[0]))
        w = math.hypot(span[0], span[1]) / n
        for i in range(n):
            f = (i + .5) / n
            c = root + span * f
            ch = root_chord + (tip_chord - root_chord) * f
            t = thick * (1 - .45 * f)
            self.box(c[0] - w / 2, c[1] - t / 2, c[2] + ch * .02, c[0] + w / 2, c[1] + t / 2, c[2] + ch * .98, mat,
                     rot=(0, 0, ang), at=(c[0], c[1], c[2]), **kw)
        t = thick * .62
        q = min(root_chord, tip_chord) * .3
        roll = 90 if vertical else 0
        for p, e, sgn in ((root, tip, 1), (te0, te1, -1)):
            d = np.array([0, 0, sgn * q / 2])
            self.beam(p + d, e + d, q, t, mat, roll=roll, **kw)

    def add(self, other, offset=(0, 0, 0)):
        o = np.array(offset, float)
        for b in other.boxes:
            n = Box()
            for k in Box.__slots__:
                setattr(n, k, getattr(b, k))
            n.lo, n.hi = b.lo + o, b.hi + o
            n.at = None if b.at is None else b.at + o
            self.boxes.append(n)

    def bounds(self):
        c = np.concatenate([b.corners() for b in self.boxes])
        return c.min(0), c.max(0)


# ---------------------------------------------------------------- テクスチャ
def _hash(ix, iy, iz, seed):
    h = (ix.astype(np.int64) * 374761393 + iy.astype(np.int64) * 668265263 + iz.astype(np.int64) * 2147483647 + seed * 144665) & 0xffffffff
    h = ((h ^ (h >> 13)) * 1274126177) & 0xffffffff
    return ((h ^ (h >> 16)) & 0xffff) / 65535.0


def _noise(p, seed):
    f = np.floor(p).astype(int)
    t = p - f
    t = t * t * (3 - 2 * t)
    out = 0
    for i in range(8):
        d = [(i >> k) & 1 for k in range(3)]
        w = np.prod([t[..., k] if d[k] else 1 - t[..., k] for k in range(3)], axis=0)
        out = out + w * _hash(f[..., 0] + d[0], f[..., 1] + d[1], f[..., 2] + d[2], seed)
    return out


def _bake(b, face, w, h, W, H, size, seed):
    """1面を焼く。w,h=px / W,H=m / size=モデル全体の大きさ(迷彩の尺度)"""
    n, U, Vv = (np.array(v, float) for v in FACES[face])
    uu, vv = np.meshgrid((np.arange(w) + .5) / w, (np.arange(h) + .5) / h)
    c = (b.lo + b.hi) / 2 + n * (b.hi - b.lo) / 2
    pos = c + U * ((uu - .5) * W)[..., None] + Vv * ((vv - .5) * H)[..., None]
    if b.R is not None:
        pos = (pos - b.at) @ b.R.T + b.at
        n = b.R @ n
    base, amp, kind, extra = MATS[b.mat]
    col = np.ones((h, w, 3)) * np.array(base, float)
    if kind in ("camo", "digital"):
        s = max(size / 9, .02)
        q = pos / s
        if kind == "digital":
            q = np.floor(q * 3.2) / 3.2
        for i, e in enumerate(extra):
            k = _noise(q * (1, 1.25, 1) + i * 17.3, 31 + i) * .7 + _noise(q * 2.3 + i * 5.1, 47 + i) * .3
            col[k > (.58, .62, .66)[i]] = e
    elif kind == "wood":
        k = _noise(pos / max(size, .01) * (90, 70, 7), 5)
        col += (np.array(extra[0], float) - col) * (k[..., None] * .8)
    elif kind == "glass":
        band = ((uu * w + vv * h) / max(w + h, 1) * 2.0) % 1
        k = np.where((band > .22) & (band < .34), .75, np.where((band > .4) & (band < .45), .45, 0)) * (1 - vv * .5)
        col += (np.array(extra[0], float) - col) * k[..., None]
        col *= (1.12 - .3 * vv)[..., None]
    elif kind == "canvas":
        col *= (1 + .07 * (((np.arange(w)[None, :] + np.arange(h)[:, None]) % 2) * 2 - 1))[..., None]
    rng = np.random.default_rng(seed)
    grain = rng.random((h, w)) - .5
    if kind == "metal":
        grain = grain * .5 + (rng.random((h, 1)) - .5) * .9
    col *= (1 + grain * amp * 2)[..., None]
    # 汚れ(大きな濃淡)
    if kind != "glass" and not b.glow:
        col *= (.93 + .14 * _noise(pos / max(size / 5, .01), 77))[..., None]
    if b.decal and (not b.decal_faces or face in b.decal_faces):
        col = _decal(b.decal, col, uu, vv, w, h, W, H, face)
    # 縁: 上と左を明るく、下と右を暗く
    if not b.glow and min(w, h) >= 3:
        m = np.ones((h, w))
        m[0, :] *= 1.16
        m[:, 0] *= 1.08
        m[-1, :] *= .80
        m[:, -1] *= .88
        col *= m[..., None]
    if n[1] < -.5:
        col *= .78
    elif n[1] > .5:
        col *= 1.05
    return np.clip(col, 0, 255).astype(np.uint8)


def _decal(d, col, uu, vv, w, h, W, H, face):
    X, Y = np.arange(w)[None, :] * np.ones((h, 1), int), np.arange(h)[:, None] * np.ones((1, w), int)
    dk, lt = .55, 1.22
    if d in ("tread", "rail"):
        # Z 方向に並ぶ溝。側面(e/w)は u=Z、上下面は v=Z、前後面は v
        along = X if face in "ew" else Y
        n = w if face in "ew" else h
        p = max(3, round(n / max(3, n // 4)))
        col = col * np.where(along % p == 0, dk, np.where(along % p == 1, lt, 1))[..., None]
    elif d == "grille":
        col = col * np.where(((Y % 3 == 1) & (X > 0) & (X < w - 1)), .42, 1)[..., None]
    elif d in ("vents", "ribs"):
        col = col * np.where(((X % 3 == 1) & (Y > 0) & (Y < h - 1)), .42 if d == "vents" else .72, 1)[..., None]
    elif d == "panel":
        px, py = max(5, w // max(1, round(w / 13))), max(5, h // max(1, round(h / 13)))
        line = ((X % px == px - 1) & (w > 7)) | ((Y % py == py - 1) & (h > 7))
        col = col * np.where(line, .7, 1)[..., None]
        col = col * np.where(~line & (X % px == 1) & (Y % py == 1), .6, 1)[..., None]
    elif d == "rivets":
        e = ((X == 1) | (X == w - 2) | (Y == 1) | (Y == h - 2)) & ((X + Y) % 4 == 2)
        col = col * np.where(e, .55, 1)[..., None]
    elif d == "holes":
        col = col * np.where((X % 4 == 2) & (Y % 4 == 2) | ((X % 4 == 3) & (Y % 4 == 2)), .3, 1)[..., None]
    elif d == "hazard":
        k = ((X + Y) // 3) % 2 == 0
        col = np.where(k[..., None], (224, 180, 32), (36, 36, 38)).astype(float)
    elif d == "screen":
        col = np.ones_like(col) * (18, 34, 28)
        col = np.where(((Y % 3 == 1) & (np.sin(X * 1.9 + Y * 2.7) > -.2) & (X > 0) & (X < w - 1))[..., None], (90, 232, 140), col)
    elif d == "label":
        cy = abs(vv - .5) * h < max(1.2, h * .14)
        k = cy & (np.sin(X * 2.3) + np.sin(X * 5.1 + 1) > -.4) & (uu > .2) & (uu < .8)
        col = np.where(k[..., None], (226, 214, 160), col)
    elif d == "stripe":
        col = np.where((abs(uu - .5) < .12)[..., None], (232, 226, 208), col)
    elif d == "roundel":
        r = np.hypot((uu - .5) * W, (vv - .5) * H) / (min(W, H) * .5)
        col = np.where((r < .82)[..., None], (228, 230, 228), col)
        col = np.where((r < .5)[..., None], (70, 84, 120), col)
    elif d == "cross":
        a, b_ = abs(uu - .5) * W / min(W, H), abs(vv - .5) * H / min(W, H)
        k = ((a < .12) & (b_ < .36)) | ((b_ < .12) & (a < .36))
        col = np.where(k[..., None], (204, 38, 34), col)
    return col


# ---------------------------------------------------------------- 書き出し
def _visible(m, b, face):
    if face in b.skip:
        return False
    n, U, Vv = (np.array(v, float) for v in FACES[face])
    s, c = b.hi - b.lo, (b.lo + b.hi) / 2
    pts = np.array([c + n * (s / 2 + 1e-4) + U * s * a * .49 + Vv * s * d * .49
                    for a, d in ((0, 0), (-1, -1), (1, -1), (-1, 1), (1, 1))])
    if b.R is not None:
        pts = (pts - b.at) @ b.R.T + b.at
    for o in m.boxes:
        if o is b:
            continue
        q = pts if o.R is None else (pts - o.at) @ o.R + o.at
        if np.all((q > o.lo) & (q < o.hi)):
            return False
    return True


def _pack(sizes, S):
    x = y = row = 0
    out = [None] * len(sizes)
    for i in sorted(range(len(sizes)), key=lambda i: (-sizes[i][1], -sizes[i][0])):
        w, h = sizes[i]
        if x + w > S:
            x, y, row = 0, y + row, 0
        if w > S or y + h > S:
            return None
        out[i] = (x, y)
        x, row = x + w, max(row, h)
    return out


def bake(m, name, k, density, maxtex, origin=(0, 0, 0)):
    """m を model 空間(origin → 8,8,8, k=単位/m)へ変換し、elements とテクスチャを返す"""
    lo, hi = m.bounds()
    size = float(max(hi - lo))
    faces = [(b, f) for b in m.boxes for f in FACES if _visible(m, b, f)]

    def wh(b, f):
        s = b.hi - b.lo
        _, U, Vv = FACES[f]
        return float(abs(np.dot(U, s))), float(abs(np.dot(Vv, s)))
    dims = [wh(b, f) for b, f in faces]
    while True:
        px = [(max(1, min(maxtex, round(W * density))), max(1, min(maxtex, round(H * density)))) for W, H in dims]
        S = next((s for s in (32, 64, 128, 256, 512) if s <= maxtex and _pack(px, s)), None)
        if S:
            break
        density *= .92
    img = np.zeros((S, S, 4), np.uint8)
    img[..., 3] = 255
    img[..., :3] = MATS[m.boxes[0].mat][0]
    uv = {}
    seed0 = sum(map(ord, name))
    for i, ((b, f), (w, h), (W, H), (x, y)) in enumerate(zip(faces, px, dims, _pack(px, S))):
        img[y:y + h, x:x + w, :3] = _bake(b, f, w, h, W, H, size, seed0 + i)
        e = 16 / S
        g = .02 * e
        uv[id(b), f] = [round(v, 5) for v in (x * e + g, y * e + g, (x + w) * e - g, (y + h) * e - g)]
    o = np.array(origin, float)
    els = []
    for i, b in enumerate(m.boxes):
        fs = {MC[f]: {"uv": uv[id(b), f], "texture": "#0"} for f in FACES if (id(b), f) in uv}
        if not fs:
            continue
        inf = .003 * (i % 9)                      # 重なった面のちらつき防止
        frm, to = (b.lo - o) * k + 8 - inf, (b.hi - o) * k + 8 + inf
        el = {"from": [round(v, 4) for v in frm], "to": [round(v, 4) for v in to], "faces": fs}
        if b.R is not None:
            el["rotation"] = {"origin": [round(v, 4) for v in (b.at - o) * k + 8],
                              **{a: round(v, 4) for a, v in zip("xyz", b.euler)}}
        if b.glow:
            el["light_emission"] = 15
        els.append(el)
    return els, Image.fromarray(img)


def fit_scale(m, origin=(0, 0, 0), limit=23.0):
    """-16..32 に収まる最大の 単位/m (回転前の from/to も範囲内にする)"""
    o = np.array(origin, float)
    ext = max(np.abs(np.concatenate([b.corners() for b in m.boxes]) - o).max(),
              max(max(np.abs(b.lo - o).max(), np.abs(b.hi - o).max()) for b in m.boxes))
    return limit / float(ext)


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
