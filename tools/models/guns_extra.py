"""追加の個人火器。gun_table.GUNS の諸元(look)から組み立てる。原点=グリップ上端、銃口は -Z。"""
import math

import numpy as np

from gun_table import GUNS
from mwkit import Model
from models.firearms import bipod, bx, chain, frame, trigger

K, G, S = "black", "gunmetal", "steel"
BY = .040                       # 銃身の軸の高さ


class Gun(Model):
    """部品名を覚える Model(三面図と取付点の計算用)"""

    def __init__(self):
        super().__init__()
        self.tags, self.tag = [], "機関部"

    def box(self, *a, **kw):
        b = super().box(*a, **kw)
        self.tags.append(self.tag)
        return b

    def span(self, z, hw=.004, tags=None):
        """z の位置で x=±hw に掛かる部品の (下端, 上端)"""
        lo, hi = 9, -9
        for b, t in zip(self.boxes, self.tags):
            if tags and t not in tags:
                continue
            c = b.corners()
            mn, mx = c.min(0), c.max(0)
            if mn[2] - 1e-6 <= z <= mx[2] + 1e-6 and mn[0] < hw and mx[0] > -hw:
                lo, hi = min(lo, mn[1]), max(hi, mx[1])
        return (lo, hi)


def both(m, x1, y1, z1, x2, y2, z2, mat, **kw):
    for s in (-1, 1):
        m.box(s * x1, y1, z1, s * x2, y2, z2, mat, **kw)


def tube(m, y, z1, z2, r, mat, x=0.0, **kw):
    m.cyl((x, y, z1), (x, y, z2), r, mat, **kw)


# ------------------------------------------------------------ 照準器(照星の先端だけが照準線に触れる)
def front_sight(m, style, z, s, mat=K):
    base = m.span(z)[1]
    if base < -1:
        base = BY
    m.tag = "照準器"
    top = min(base + .012, s - .014)
    if style != "bead":
        bx(m, .009, base - .004, max(top, base + .002), z - .012, z + .012, mat)
    if style == "a":                                    # 三角形の照星
        for dz in (-.028, .022):
            m.beam((0, base - .002, z + dz), (0, s - .018, z), .010, .008, mat)
        bx(m, .006, s - .022, s - .014, z - .007, z + .007, mat)
        both(m, .0055, s - .018, z - .005, .009, s + .006, z + .005, mat)
    elif style == "ears":
        both(m, .006, top - .002, z - .006, .010, s + .008, z + .006, mat)
        bx(m, .008, top - .004, s - .015, z - .005, z + .005, mat)
    elif style == "hood":
        frame(m, z - .007, z + .007, s, .010, .004, mat)
        bx(m, .006, max(top, base) - .004, s - .012, z - .005, z + .005, mat)
    elif style == "guard":                              # 低い左右の板
        both(m, .007, top - .002, z - .008, .010, s - .002, z + .008, mat)
    m.tag = "照星"
    lo = base - .002 if style in ("bead", "flip", "guard", "post") else s - .018
    m.box(-.0016, min(lo, s - .004), z - .0022, .0016, s, z + .0022, "brass" if style == "bead" else mat)
    m.tag = "機関部"


def rear_sight(m, style, z, s, mat=K):
    base = m.span(z)[1]
    if base < -1:
        base = .07
    m.tag = "照準器"
    low = max(base - .004, min(s - .012, base + .014))
    bx(m, .011, base - .004, s - .008 if s - .008 > base else base + .001, z - .011, z + .011, mat)
    if style == "peep":
        both(m, .0035, s - .009, z - .004, .010, s + .004, z + .004, mat)
        bx(m, .0035, s + .004, s + .007, z - .004, z + .004, mat)
    elif style == "notch":
        both(m, .0022, s - .009, z - .004, .010, s, z + .004, mat)
    elif style == "drum":
        both(m, .0045, s - .012, z - .010, .012, s + .006, z + .010, mat, decal="rivets", decal_faces="ew")
    elif style == "wings":
        both(m, .0035, s - .009, z - .003, .0075, s + .003, z + .003, mat)
        both(m, .010, low, z - .008, .014, s + .010, z + .008, mat)
    else:                                               # flip
        both(m, .003, s - .009, z - .003, .008, s + .003, z + .003, mat)
    m.tag = "機関部"


# ------------------------------------------------------------ 消炎器
def muzzle(m, style, zm, r, mat=K, y=BY):
    m.tag = "銃身"
    if style == "bird":
        tube(m, y, zm, zm + .040, r * 1.45, mat)
        bx(m, .0025, y + r, y + r * 1.6, zm + .006, zm + .030, G)
    elif style == "brake":
        bx(m, r * 2.0, y - r * 1.6, y + r * 1.6, zm, zm + .016, mat)
        bx(m, r * 1.2, y - r, y + r, zm + .016, zm + .028, G)
        bx(m, r * 2.0, y - r * 1.6, y + r * 1.6, zm + .028, zm + .046, mat)
    elif style == "slant":
        tube(m, y, zm + .006, zm + .045, r * 1.4, mat)
        m.box(-r, y - r * .2, zm, r, y + r * 1.5, zm + .014, mat, rot=(-25, 0, 0))
    elif style == "supp":
        tube(m, y, zm, zm + .17, r * 2.3, mat)
        for z in (zm + .012, zm + .150):
            tube(m, y, z, z + .008, r * 2.5, G)
    elif style == "can":                                # 太く短い消音器
        tube(m, y, zm, zm + .12, r * 2.8, mat)
        tube(m, y, zm + .115, zm + .135, r * 1.6, G)
    elif style == "cone":
        m.cyl((0, y, zm + .055), (0, y, zm), r * 1.2, mat, r2=r * 2.3, steps=3)
    elif style == "booster":
        tube(m, y, zm, zm + .020, r * 2.0, mat)
        tube(m, y, zm + .020, zm + .065, r * 1.5, G)
    elif style == "arrow":                              # 矢じり形の大型制退器
        bx(m, r * 2.6, y - r * 1.3, y + r * 1.3, zm + .052, zm + .072, mat)
        for s in (-1, 1):
            m.beam((s * r, y, zm + .004), (s * r * 2.4, y, zm + .050), r * 1.2, r * 2.2, mat)
        bx(m, r, y - r, y + r, zm, zm + .058, G)
    elif style == "rings":
        for i in range(3):
            tube(m, y, zm + i * .018, zm + i * .018 + .008, r * 1.6, mat)
    else:
        tube(m, y, zm, zm + .010, r * 1.25, mat)
    m.tag = "機関部"


# ------------------------------------------------------------ 被筒 (z1=前, z2=後)
def handguard(m, style, z1, z2, mat):
    m.tag = "被筒"
    if style == "quad":
        bx(m, .021, .016, .064, z1, z2, mat)
        bx(m, .011, .064, .073, z1, z2, G, decal="rail")
        bx(m, .011, .006, .016, z1 + .01, z2 - .01, G, decal="rail")
        both(m, .021, .031, z1 + .012, .031, .051, z2 - .012, G, decal="rail")
        bx(m, .025, .012, .068, z1 - .008, z1 + .004, K)
    elif style == "mlok":
        bx(m, .019, .016, .066, z1, z2, mat, decal="vents", decal_faces="ew")
        bx(m, .014, .006, .016, z1 + .006, z2, mat)
        bx(m, .011, .066, .073, z1, z2, mat, decal="rail")
        both(m, .019, .030, z1 + .02, .022, .048, z1 + .07, K)
    elif style == "round":                              # 丸い樹脂被筒
        tube(m, .036, z1 + .012, z2 - .008, .027, mat)
        tube(m, .036, z1, z1 + .012, .030, K)
        tube(m, .036, z2 - .012, z2, .031, G)
        both(m, .024, .030, z1 + .03, .028, .042, z2 - .03, K, decal="vents")
    elif style == "tri":
        bx(m, .026, .008, .034, z1, z2, mat, decal="ribs", decal_faces="ew")
        bx(m, .018, .034, .062, z1, z2, mat, decal="vents")
        bx(m, .029, .006, .040, z2 - .012, z2, G)
        bx(m, .021, .012, .058, z1 - .006, z1 + .004, G)
    elif style == "wood":
        bx(m, .022, .002, .038, z1 + .01, z2, mat)
        bx(m, .018, -.006, .004, z1 + .03, z2 - .01, mat)
        bx(m, .017, .046, .070, z1 + .03, z2 - .02, mat, decal="vents", decal_faces="ew")
        for z in (z1, z2 - .012):
            bx(m, .024, .004, .052, z, z + .012, G)
    elif style == "gastube":                            # AK型: 下側の被筒とガス筒
        bx(m, .023, .008, .042, z1, z2, mat, decal="ribs", decal_faces="ew")
        bx(m, .017, .000, .010, z1 + .02, z2 - .01, mat)
        bx(m, .016, .052, .072, z1 + .015, z2 - .01, mat, decal="vents", decal_faces="ew")
        tube(m, .061, z1 - .045, z1 + .02, .009, G)
        bx(m, .011, .030, .072, z1 - .060, z1 - .038, G)
        bx(m, .025, .006, .046, z1 - .004, z1 + .010, G)
    elif style == "poly":
        bx(m, .025, .006, .050, z1 + .02, z2, mat, decal="panel", decal_faces="ew")
        bx(m, .021, .012, .050, z1, z1 + .02, mat)
        bx(m, .018, .050, .068, z1 + .01, z2, mat, decal="vents", decal_faces="ew")
        bx(m, .016, .000, .008, z1 + .04, z2 - .01, mat)
    elif style == "holes":
        bx(m, .022, .018, .066, z1, z2, mat, decal="holes")
        for z in (z1, (z1 + z2) / 2, z2 - .010):
            bx(m, .024, .016, .068, z, z + .010, G)
    elif style == "scar":                               # 上部レール一体の角形
        bx(m, .022, .028, .076, z1, z2, mat, decal="panel", decal_faces="ew")
        bx(m, .019, .006, .028, z1 + .02, z2, K, decal="rail", decal_faces="ewd")
        bx(m, .011, .076, .083, z1, z2, G, decal="rail")
    elif style == "stock":                              # 銃床と一体の先台
        bx(m, .024, .000, .036, z1 + .03, z2, mat, decal="panel", decal_faces="ew")
        bx(m, .019, .006, .032, z1, z1 + .03, mat)
        bx(m, .020, -.008, .002, z1 + .08, z2, mat)
    elif style == "chassis":                            # 狙撃銃の浮き銃身シャーシ
        bx(m, .024, .000, .026, z1, z2, mat, decal="vents", decal_faces="ew")
        both(m, .019, .022, z1, .025, .046, z2, mat, decal="holes", decal_faces="ew")
        bx(m, .011, -.008, .002, z1 + .01, z2 - .02, G, decal="rail")
    elif style == "pump":                               # 下の管に沿う前後動の先台
        bx(m, .026, -.012, .028, z1, z2, mat, decal="vents", decal_faces="ew")
        bx(m, .021, -.019, -.012, z1 + .012, z2 - .012, mat)
        for z in (z1, z2 - .012):
            bx(m, .028, -.014, .030, z, z + .012, "rubber")
    elif style == "slim":
        bx(m, .016, .022, .058, z1, z2, mat)
    m.tag = "機関部"


# ------------------------------------------------------------ 銃床 (z1=機関部後端, z2=銃尾)
def stock(m, style, z1, z2, mat):
    m.tag = "銃床"
    butt = z2 - .016
    if style == "m4":
        tube(m, .042, z1, z2 - .05, .012, G)
        bx(m, .020, .022, .064, z2 - .14, butt, mat, decal="panel", decal_faces="ew")
        m.beam((0, -.050, z2 - .022), (0, .022, z2 - .13), .022, .022, mat)
        bx(m, .018, -.050, .024, z2 - .046, butt, mat)
        bx(m, .023, -.066, .066, butt, z2, "rubber", decal="vents")
        bx(m, .006, .012, .024, z2 - .11, z2 - .085, G)
    elif style == "ctr":                                # 軽量の伸縮銃床
        tube(m, .042, z1, z2 - .06, .012, K)
        bx(m, .019, .032, .062, z2 - .12, butt, mat)
        m.beam((0, -.052, butt - .006), (0, .034, z2 - .11), .024, .018, mat)
        bx(m, .019, -.058, .040, butt - .020, butt, mat, decal="ribs", decal_faces="ew")
        bx(m, .022, -.064, .064, butt, z2, "rubber", decal="grille", decal_faces="s")
    elif style == "a2":                                 # 固定の三角銃床
        L = z2 - z1
        bx(m, .020, .016, .060, z1, butt, mat)
        m.beam((0, -.026, z1 + L * .28), (0, -.070, butt - .01), .034, .034, mat)
        bx(m, .019, -.070, .018, z1 + L * .62, butt, mat)
        bx(m, .019, -.028, .018, z1 + L * .25, z1 + L * .65, mat)
        m.beam((0, -.006, z1 + L * .10), (0, -.040, butt - .02), .032, .052, mat)
        bx(m, .022, -.090, .064, butt, z2, "rubber", decal="vents")
    elif style in ("ak", "wood"):                       # 下がり気味の一体銃床
        y0 = .046 if style == "ak" else .030
        m.beam((0, y0 - .012, z1 - .004), (0, -.004, butt), .030, .046, mat)
        m.beam((0, y0 - .030, z1 + .02), (0, -.056, butt - .01), .027, .034, mat)
        bx(m, .016, -.070, .016, butt - .06, butt, mat)
        bx(m, .018, -.078, .022, butt, z2 - .006, mat)
        bx(m, .019, -.082, .026, z2 - .008, z2, S, decal="rivets", decal_faces="s")
        both(m, .016, -.040, butt - .05, .019, -.028, butt - .03, S)
    elif style == "fold":                               # 横折れ式(透かし)
        bx(m, .022, .000, .066, z1, z1 + .03, G)
        tube(m, .033, z1 - .002, z1 + .014, .012, K, x=.020)
        bx(m, .016, .036, .056, z1 + .02, butt, mat)
        m.beam((0, -.040, butt - .006), (0, .006, z1 + .02), .022, .022, mat)
        bx(m, .019, -.056, .060, butt - .022, butt, mat)
        bx(m, .022, -.062, .064, butt, z2, "rubber", decal="vents")
    elif style == "skel":
        m.beam((0, .048, z1), (0, .040, butt), .018, .020, mat)
        m.beam((0, -.004, z1), (0, -.070, butt), .016, .018, mat)
        m.beam((0, -.028, (z1 + butt) / 2), (0, .034, (z1 + butt) / 2 + .03), .012, .012, mat)
        bx(m, .018, -.078, .058, butt - .014, butt, mat)
        bx(m, .021, -.084, .064, butt, z2, "rubber")
    elif style == "tube":                               # 一本棒の銃床
        tube(m, .022, z1, butt, .010, mat)
        bx(m, .016, -.050, .052, butt - .012, butt, mat)
        bx(m, .019, -.058, .056, butt, z2, "rubber", decal="vents")
        m.beam((0, -.046, butt - .008), (0, .016, z1 + .03), .012, .012, mat)
    elif style == "wire":                               # 左右2本の伸縮棒
        for s in (-1, 1):
            tube(m, .034, z1 - .09, butt, .0055, mat, x=s * .024)
        bx(m, .030, -.050, .058, butt, z2, K, decal="grille", decal_faces="s")
        bx(m, .028, .022, .048, butt - .018, butt, mat)
        bx(m, .026, .020, .048, z1 - .012, z1, mat)
    elif style == "under":                              # 下へ畳む金属銃床
        for s in (-1, 1):
            m.beam((s * .018, .010, z1), (s * .018, -.008, butt), .006, .016, mat)
            m.beam((s * .018, -.008, z1 + .02), (s * .018, -.064, butt), .006, .012, mat)
        bx(m, .022, -.078, .008, butt, z2, mat)
        bx(m, .024, -.002, .024, z1 - .004, z1 + .016, G)
        bx(m, .022, -.014, .000, butt - .02, butt, mat)
    elif style == "topfold":                            # 上に畳む銃床(MAC・PP系)
        m.beam((0, .050, z1), (0, .046, butt), .030, .008, mat)
        both(m, .010, -.050, butt - .008, .016, .048, butt, mat)
        bx(m, .020, -.062, -.046, butt - .006, z2, mat)
        bx(m, .022, .036, .056, z1 - .006, z1 + .012, G)
        m.beam((0, .004, z1), (0, -.034, butt), .014, .012, mat)
    elif style == "thumb":
        bx(m, .020, .014, .056, z1, butt, mat, decal="panel", decal_faces="ew")
        m.beam((0, -.094, .060), (0, -.070, butt - .02), .024, .028, mat)
        bx(m, .021, -.096, .020, butt - .06, butt, mat)
        bx(m, .024, -.102, .062, butt, z2, "rubber", decal="vents", decal_faces="ew")
    elif style == "chassis":                            # 調整式の狙撃銃床
        bx(m, .019, .000, .050, z1, z1 + .06, mat)
        bx(m, .017, .018, .046, z1 + .05, butt - .02, mat, decal="vents", decal_faces="ew")
        bx(m, .022, .052, .068, butt - .15, butt - .04, K)
        both(m, .004, .044, butt - .12, .008, .054, butt - .10, S)
        m.beam((0, -.080, butt - .02), (0, .000, z1 + .05), .022, .022, mat)
        bx(m, .022, -.090, .060, butt - .034, butt, mat)
        bx(m, .025, -.096, .066, butt, z2, "rubber", decal="grille", decal_faces="s")
        tube(m, -.110, butt - .025, butt - .005, .006, S)
        bx(m, .004, -.108, -.088, butt - .019, butt - .011, S)
    elif style == "pdw":
        both(m, .016, .014, z1 - .05, .022, .026, butt, G)
        bx(m, .024, -.046, .050, butt, z2, mat, decal="grille", decal_faces="s")
    m.tag = "機関部"


# ------------------------------------------------------------ 弾倉
def magazine(m, style, L, mat, z=-.103, top=-.012):
    m.tag = "弾倉"
    base = K if mat != K else G
    if style == "straight":
        bx(m, .011, top - L, top, z - .025, z + .025, mat, decal="ribs", decal_faces="ew")
        bx(m, .013, top - L - .012, top - L, z - .029, z + .028, base)
    elif style in ("stanag", "curve", "ak"):
        k = {"stanag": .20, "curve": .42, "ak": .66}[style]
        w = .058 if style != "ak" else .054
        pts = [(z - k * L * t * t, top - L * t * (1 - .10 * k * t)) for t in (0, .33, .66, 1)]
        chain(m, pts, .022, w, mat, decal="ribs")
        zb, yb = pts[-1]
        m.box(-.0135, yb - .010, zb - .033, .0135, yb + .004, zb + .031, base, rot=(k * 52, 0, 0))
    elif style == "clear":                              # 半透明の弾倉
        pts = [(z, top), (z - .012, top - L * .5), (z - .040, top - L)]
        chain(m, pts, .022, .056, "canopy")
        for i in range(5):
            f = (i + .7) / 6
            zz = z - .040 * f * f
            bx(m, .0118, top - L * f - .004, top - L * f + .004, zz - .020, zz + .018, "brass")
        m.box(-.0135, top - L - .012, z - .070, .0135, top - L + .002, z - .012, K, rot=(30, 0, 0))
    elif style == "drum":
        bx(m, .011, top - L * .5, top, z - .024, z + .024, mat)
        y = top - L * .5 - .036
        m.cyl((-.028, y, z), (.028, y, z), .056, mat)
        m.cyl((-.034, y, z), (.034, y, z), .022, base)
        both(m, .029, y - .004, z - .045, .031, y + .004, z + .045, G)
    elif style == "twin":                               # 左右2連ドラム
        bx(m, .012, top - L * .55, top, z - .024, z + .024, mat)
        for s in (-1, 1):
            m.cyl((s * .038, top - L * .62, z - .03), (s * .038, top - L * .62, z + .03), .034, mat)
            tube(m, top - L * .62, z - .034, z + .034, .012, base, x=s * .038)
        bx(m, .02, top - L * .7, top - L * .4, z - .022, z + .022, mat)
    elif style == "boxmag":                             # 短い箱弾倉
        bx(m, .016, top - L, top, z - .034, z + .034, mat, decal="panel", decal_faces="ew")
        bx(m, .018, top - L - .010, top - L, z - .038, z + .038, base)
    elif style == "floor":                              # 固定弾倉の底板だけ
        bx(m, .014, top - .026, top, z - .045, z + .045, mat)
        bx(m, .016, top - .032, top - .026, z - .048, z + .048, base)
    elif style in ("ammobox", "ammobag", "ammodrum"):  # 左下の弾薬箱と弾帯
        if style == "ammodrum":
            m.cyl((-.036, -.085, z - .055), (-.036, -.085, z + .055), .056, mat)
            tube(m, -.085, z - .060, z + .060, .018, base, x=-.036)
            bx(m, .012, -.040, -.004, z - .03, z + .03, G)
        else:
            soft = style == "ammobag"
            mt = "canvas" if soft else mat
            m.box(-.080, -.012 - L, z - .070, -.006, -.026, z + .070, mt, decal="label", decal_faces="w")
            m.box(-.082, -.028, z - .072, -.004, -.016, z + .072, "canvas" if soft else base)
            m.box(-.060, -.018 - L, z - .06, -.030, -.012 - L, z + .06, base)
            bx(m, .014, -.020, .004, z - .03, z + .03, G)
        for i, (x, y) in enumerate(((-.046, -.012), (-.050, .006), (-.050, .024), (-.044, .040), (-.033, .052))):
            m.box(x - .009, y - .006, z - .030, x + .009, y + .006, z + .022, "brass", rot=(0, 0, (80, -88, 80, 55, 30)[i]))
            m.box(x - .006, y - .004, z - .042, x + .006, y + .004, z - .030, "copper")
    elif style == "helix":                              # 銃身下の円筒弾倉
        m.cyl((0, -.012, z - .20), (0, -.012, z + .04), .031, mat)
        tube(m, -.012, z - .212, z - .20, .026, base)
        for i in range(4):
            tube(m, -.012, z - .17 + i * .05, z - .162 + i * .05, .033, base)
    m.tag = "機関部"


# ------------------------------------------------------------ 握把
def grip(m, style, mat):
    m.tag = "グリップ"
    if style == "ar":
        m.beam((0, .004, .010), (0, -.098, .046), .028, .036, mat)
        bx(m, .0155, -.108, -.096, .026, .066, "rubber")
        m.beam((0, -.004, .030), (0, -.020, .050), .022, .012, mat)
    elif style == "ak":
        m.beam((0, .004, .008), (0, -.092, .050), .027, .034, mat)
        bx(m, .0165, -.100, -.088, .032, .070, mat)
        both(m, .0135, -.062, .024, .0150, -.052, .034, S)
    elif style == "hk":
        m.beam((0, .004, .012), (0, -.100, .040), .029, .040, mat)
        bx(m, .0165, -.108, -.096, .020, .062, K)
        both(m, .0145, -.078, .016, .0158, -.028, .040, "rubber")
    elif style == "straight":
        m.beam((0, .002, .016), (0, -.108, .028), .028, .042, mat)
        bx(m, .016, -.114, -.104, .006, .052, K)
        both(m, .014, -.090, .010, .0155, -.020, .038, "rubber", decal="ribs")
    elif style == "wrist":                              # 曲銃床の握り
        m.beam((0, .026, .004), (0, -.052, .085), .028, .040, mat)
        bx(m, .015, -.062, -.046, .070, .104, mat)
    elif style == "target":
        m.beam((0, .002, .010), (0, -.104, .044), .032, .040, mat)
        bx(m, .022, -.114, -.102, .022, .068, K)
        m.box(-.024, -.030, .030, -.012, -.012, .058, mat)
    m.tag = "機関部"


# ------------------------------------------------------------ 機関部
def receiver(m, style, z1, z2, mat, low):
    m.tag = "機関部"
    port = lambda y1, y2, a, b, x=.0205: m.box(x - .001, y1, a, x + .0012, y2, b, S)
    if style == "ar":
        bx(m, .020, .032, .070, z1, z2 - .012, mat, decal="panel", decal_faces="ew")
        bx(m, .011, .070, .077, z1, z2 - .016, G, decal="rail")
        bx(m, .019, -.004, .032, -.135, z2 - .006, low)
        bx(m, .0175, -.032, -.004, -.137, -.066, low)
        port(.040, .058, -.11, -.045)
        m.box(.018, .040, -.030, .029, .056, -.010, mat)
        tube(m, .050, z2 - .05, z2 - .02, .007, G, x=.020)
        bx(m, .015, .060, .070, z2 - .016, z2 + .004, K)
        both(m, .019, .010, -.030, .0212, .022, -.006, S)
        both(m, .019, .008, -.126, .0208, .016, -.116, S)
    elif style == "ak":
        bx(m, .019, -.002, .048, z1, z2, mat, decal="rivets", decal_faces="ew")
        bx(m, .017, .048, .062, z1 + .05, z2 - .008, mat)
        bx(m, .012, .062, .067, z1 + .05, z2 - .012, mat, decal="grille", decal_faces="u")
        bx(m, .015, .048, .066, z1, z1 + .05, G)
        port(.032, .048, -.12, -.03)
        m.cyl((.018, .042, -.05), (.040, .042, -.040), .005, S)
        m.box(.020, .008, -.075, .0235, .018, .035, low, rot=(7, 0, 0))
        bx(m, .016, -.012, -.002, -.135, -.070, G)
        bx(m, .006, .048, .058, z2 - .012, z2 + .004, S)
    elif style == "hk":
        bx(m, .020, .016, .068, z1, z2, mat, decal="panel", decal_faces="ew")
        tube(m, .060, z1 - .12, z1, .011, mat)
        m.cyl((-.008, .064, z1 - .08), (-.034, .074, z1 - .075), .005, S)
        bx(m, .019, -.004, .018, -.135, z2 - .006, low)
        bx(m, .017, -.030, -.004, -.137, -.070, low)
        port(.034, .056, -.11, -.04)
        both(m, .019, .004, -.022, .0225, .014, .006, S)
        both(m, .019, .030, z2 - .03, .0215, .040, z2 - .02, K)
    elif style == "scar":
        bx(m, .022, .028, .076, z1, z2, mat, decal="panel", decal_faces="ew")
        bx(m, .011, .076, .083, z1, z2 - .012, G, decal="rail")
        bx(m, .020, -.006, .030, -.140, z2 - .02, low)
        bx(m, .018, -.034, -.006, -.140, -.068, low)
        port(.042, .060, -.11, -.04, .0225)
        m.cyl((-.022, .058, z1 + .03), (-.040, .058, z1 + .03), .005, S)
        both(m, .020, .008, -.028, .023, .020, -.002, K)
    elif style == "poly":                               # 樹脂一体型(G36系)
        bx(m, .023, .012, .072, z1, z2, mat, decal="panel", decal_faces="ew")
        bx(m, .021, -.006, .014, -.140, z2 - .01, low)
        bx(m, .019, -.032, -.006, -.140, -.068, low)
        bx(m, .009, .072, .078, z1 + .02, z2 - .02, G, decal="rail")
        port(.032, .054, -.11, -.035, .0235)
        both(m, .022, .012, -.026, .025, .022, -.004, K)
        both(m, .022, .045, z2 - .03, .0245, .055, z2 - .016, S)
        m.box(-.030, .056, z1 + .03, -.022, .066, z1 + .06, K)
    elif style == "bolt":                               # ボルトアクション
        tube(m, .046, z1, z2 - .02, .020, mat)
        tube(m, .046, z2 - .02, z2 + .006, .014, S)
        port(.040, .056, -.09, -.02, .019)
        m.cyl((.016, .046, .040), (.040, .018, .056), .0048, S)
        m.box(.033, .002, .046, .049, .022, .068, K)
        bx(m, .022, -.012, .030, z1, z2, low)
        bx(m, .014, -.024, -.012, -.13, -.06, G)
        bx(m, .008, .064, .072, z1 + .02, z2 - .05, G, decal="rail")
    elif style == "smg":                                # 角ばった打ち抜き機関部
        bx(m, .021, .012, .066, z1, z2, mat, decal="panel", decal_faces="ew")
        bx(m, .019, -.014, .014, -.13, z2 - .008, low)
        bx(m, .013, .066, .072, z1 + .01, z2 - .01, G, decal="grille")
        port(.038, .056, -.09, -.03, .0215)
        both(m, .020, .002, -.026, .0225, .014, -.004, S)
        both(m, .020, .030, z1 + .015, .022, .040, z1 + .028, S)
        m.box(-.026, .040, z1 + .04, -.020, .052, z1 + .07, S)
    elif style == "lmg":
        bx(m, .029, -.008, .074, z1, z2, mat, decal="panel", decal_faces="ew")
        bx(m, .025, .074, .087, z1 + .04, z2 - .09, G, decal="rivets", decal_faces="u")
        bx(m, .012, .087, .092, z1 + .05, z2 - .10, K, decal="rail")
        bx(m, .022, -.022, -.008, -.13, z2 - .04, low)
        m.box(.029, .026, -.11, .0315, .048, -.03, S)
        m.cyl((.028, .016, .00), (.052, .016, .00), .006, S)
        both(m, .028, .058, z1 + .03, .032, .068, z1 + .05, K)
        both(m, .028, .004, z2 - .03, .031, .014, z2 - .02, S)
    elif style == "pump":
        bx(m, .022, -.008, .062, z1, z2, mat, decal="panel", decal_faces="ew")
        bx(m, .010, .062, .067, z1 + .01, z2 - .01, low)
        port(.020, .048, -.13, -.05, .0225)
        bx(m, .012, -.016, -.008, -.15, -.085, S)
        both(m, .021, .000, -.020, .0232, .010, .000, S)
        m.box(.0215, .030, -.120, .0228, .040, -.070, K)


# ------------------------------------------------------------ 追加部品
def extra(m, e, p, s):
    k = e[0]
    m.tag = "付属"
    if k == "b":                                        # ("b", x1,y1,z1,x2,y2,z2, mat[, decal])
        m.box(*e[1:8], decal=e[8] if len(e) > 8 else None)
    elif k == "bb":                                     # 左右対称
        both(m, *e[1:8], decal=e[8] if len(e) > 8 else None)
    elif k == "c":
        m.cyl(e[1], e[2], e[3], e[4])
    elif k == "m":
        m.beam(e[1], e[2], e[3], e[4], e[5])
    elif k == "carry":                                  # M16型の下げ手(上が照門の台)
        z1, z2, top, mat = e[1:]
        bx(m, .009, top - .016, top, z1, z2, mat)
        bx(m, .011, top, top + .005, z1 + .02, z2 - .035, mat, decal="rail")
        for z in (z1, z2 - .030):
            bx(m, .010, .068, top - .012, z, z + .030, mat)
    elif k == "rails":                                  # 照準線を挟む長い下げ手(FAMAS等)
        z1, z2, y, top, mat = e[1:]
        both(m, .007, top - .012, z1, .014, top, z2, mat)
        for z in (z1, (z1 + z2) / 2, z2 - .024):
            both(m, .009, y, z, .014, top - .008, z + .024, mat)
    elif k == "vg":                                     # 前方握把
        z, y, mat = e[1:]
        m.beam((0, y + .004, z), (0, y - .068, z + .006), .024, .028, mat)
        bx(m, .014, y - .076, y - .064, z - .012, z + .024, K)
    elif k == "afg":
        z, y, mat = e[1:]
        m.beam((0, y - .002, z - .045), (0, y - .028, z + .025), .022, .016, mat)
        bx(m, .010, y - .026, y + .004, z + .016, z + .030, mat)
    elif k == "bipod":                                  # 開いた二脚
        z, y, yf, spread = e[1:]
        bipod(m, z, y, .016, spread, yf, z - .045)
        bx(m, .022, y - .008, y + .012, z - .012, z + .012, G)
    elif k == "folded":                                 # 前へ畳んだ二脚
        z, y, L = e[1:]
        for q in (-1, 1):
            m.beam((q * .017, y, z), (q * .019, y - .006, z - L), .009, .011, S)
            m.box(q * .012, y - .016, z - L - .02, q * .026, y - .002, z - L + .004, "rubber")
        bx(m, .022, y - .008, y + .014, z - .012, z + .010, G)
    elif k == "rod":                                    # 下の棒(槊杖・ガス筒)
        tube(m, e[3], e[1], e[2], e[4], e[5])
    elif k == "tubemag":
        z1, z2, y, r = e[1:]
        m.tag = "弾倉"
        tube(m, y, z1, z2, r, G)
        tube(m, y, z1 - .016, z1, r * 1.15, S)
        bx(m, r + .004, y - r, BY + .016, z1 + .02, z1 + .036, K)
    elif k == "shells":                                 # 予備弾ホルダー
        x, z, n = e[1:]
        m.box(x, -.004, z - .006, x - .007, .050, z + n * .029, K)
        for i in range(n):
            a = z + i * .029
            m.box(x - .005, .002, a, x - .019, .052, a + .019, "red")
            m.box(x - .0048, -.006, a - .001, x - .0192, .004, a + .020, "brass")
    elif k == "hammers":
        z = e[1]
        both(m, .006, .052, z, .016, .074, z + .016, S)
    m.tag = "機関部"


# ------------------------------------------------------------ 小銃型の共通組み立て
def rifle(m, p):
    s = p["sight"]
    zm, zs = p["zm"], p["zs"]
    rf, rb = p.get("rf", -.19), p.get("rb", .07)
    mat = p.get("col", K)
    low = p.get("low", mat)
    receiver(m, p["rs"], rf, rb, mat, low)
    hs, hz, hc = p.get("hg", ("none", rf, mat))
    br = p.get("br", .009)
    mz = p.get("mz", "bird")
    m.tag = "銃身"
    by = p.get("by", BY)
    bstart = zm + {"supp": .165, "can": .115, "arrow": .05, "booster": .03}.get(mz, .006)
    tube(m, by, bstart, rf + .01, br, G)
    if p.get("heavy"):                                  # 銃身の太い部分
        tube(m, by, hz - p["heavy"], rf + .005, br * 1.45, G)
    muzzle(m, mz, zm, br, y=by)
    if hs != "none":
        handguard(m, hs, hz, rf, hc)
    if "st" in p:
        stock(m, p["st"][0], rb - .012, zs, p["st"][1])
    if "gr" in p:
        grip(m, p["gr"][0], p["gr"][1])
    if "mg" in p:
        magazine(m, p["mg"][0], p["mg"][1], p["mg"][2], p.get("magz", -.103), p.get("magy", -.012))
    m.tag = "グリップ"
    trigger(m, p.get("tz", -.038), K)
    m.tag = "機関部"
    for e in p.get("ex", ()):
        extra(m, e, p, s)
    fs, fz = p.get("fs", ("flip", None))
    front_sight(m, fs, fz if fz is not None else hz + .02, s)
    rs_, rz = p.get("rr", ("flip", None))
    rear_sight(m, rs_, rz if rz is not None else rb - .025, s)
    # 取付点
    oz = p.get("oz", min(rb - .10, -.05))
    mid = p.get("uz", (max(hz, zm + .05) + rf) / 2)
    under, side = None, None
    if hs not in ("none", "slim") or "uz" in p:
        lo = m.span(mid, .008, ("被筒", "銃身", "機関部"))[0]
        under = [round(float(lo), 4), round(mid, 4)]
        x = max((float(b.corners()[:, 0].max()) for b, t in zip(m.boxes, m.tags)
                 if t in ("被筒", "銃身") and b.corners()[:, 2].min() <= mid <= b.corners()[:, 2].max()), default=br)
        side = [round(x, 4), by, round(mid, 4)]
    return dict(optic=oz, muzzle=[by, zm], under=under, side=side)


# ------------------------------------------------------------ ブルパップ
def bullpup(m, p):
    s = p["sight"]
    zm, zs, hz = p["zm"], p["zs"], p["hz"]
    mat, low = p.get("col", K), p.get("low", p.get("col", K))
    top = p.get("top", .066)
    br = p.get("br", .009)
    m.tag = "機関部"
    bx(m, .025, p.get("by0", -.030), top, .045, zs - .018, mat, decal="panel", decal_faces="ew")   # 後部胴
    bx(m, .022, -.004, top, -.150, .045, mat, decal="panel", decal_faces="ew")
    bx(m, .024, -.020, -.002, .040, .100, low)
    bx(m, .019, -.012, -.002, -.075, .045, low)
    m.box(.0245, .028, .10, .0265, .050, .17, S)                             # 排莢口
    both(m, .0215, .006, -.020, .024, .018, .006, S)
    both(m, .0245, -.012, .185, .0265, .000, .200, G)
    bx(m, .027, -.092 if p.get("deep") else -.074, top + .002, zs - .018, zs, "rubber", decal="grille", decal_faces="s")
    m.tag = "銃床"
    y0 = p.get("by0", -.030)
    m.beam((0, y0 + .006, .15), (0, -.070, zs - .025), .040, .026, low)
    bx(m, .022, -.072, y0 + .002, zs - .065, zs - .018, low)
    m.tag = "銃身"
    tube(m, BY, zm + .006, -.14, br, G)
    muzzle(m, p.get("mz", "bird"), zm, br)
    m.tag = "被筒"
    fg = p.get("fg", "box")
    if fg == "box":
        bx(m, .023, .002, .064, hz, -.150, low, decal="vents", decal_faces="ew")
        bx(m, .019, -.006, .004, hz + .02, -.150, low)
    elif fg == "slope":                                  # 前下がりの曲面
        bx(m, .024, .016, .064, hz, -.150, mat)
        m.beam((0, .020, hz + .01), (0, -.016, -.140), .044, .030, mat)
        bx(m, .026, .030, .050, hz + .02, -.155, K, decal="vents", decal_faces="ew")
    elif fg == "rail":
        bx(m, .019, .016, .064, hz, -.150, mat, decal="vents", decal_faces="ew")
        both(m, .019, .030, hz + .01, .030, .050, -.16, G, decal="rail")
        bx(m, .011, .006, .016, hz + .01, -.150, G, decal="rail")
    elif fg == "slim":
        bx(m, .019, .022, .060, hz, -.150, mat, decal="holes", decal_faces="ew")
    m.tag = "グリップ"
    m.beam((0, .002, .010), (0, -.098, .040), .029, .040, low)
    bx(m, .017, -.108, -.096, .020, .062, "rubber")
    guard = p.get("guard", "small")
    if guard == "full":                                  # 手全体を覆う大型用心金
        bx(m, .010, -.104, -.092, -.090, .030, low)
        m.beam((0, -.098, -.086), (0, -.004, -.108), .020, .014, low)
        m.beam((0, .000, -.038), (0, -.028, -.044), .006, .008, S)
    else:
        trigger(m, -.038)
    mg = p.get("mg", ("stanag", .15, "dark_grey"))
    magazine(m, mg[0], mg[1], mg[2], p.get("magz", .125), -.028)
    m.tag = "機関部"
    h = p.get("handle", "rail")
    if h == "rail":
        bx(m, .011, top, top + .008, -.14, .12, G, decal="rail")
    for e in p.get("ex", ()):
        extra(m, e, p, s)
    fs, fz = p.get("fs", ("flip", None))
    front_sight(m, fs, fz if fz is not None else -.135, s)
    rs_, rz = p.get("rr", ("flip", None))
    rear_sight(m, rs_, rz if rz is not None else .095, s)
    mid = (hz - .15) / 2
    lo = float(m.span(mid, .008, ("被筒", "銃身"))[0])
    x = max(float(b.corners()[:, 0].max()) for b, t in zip(m.boxes, m.tags)
            if t in ("被筒", "銃身") and b.corners()[:, 2].min() <= mid <= b.corners()[:, 2].max())
    return dict(optic=p.get("oz", -.02), muzzle=[BY, zm], under=[round(lo, 4), round(mid, 4)], side=[round(x, 4), BY, round(mid, 4)])


# ------------------------------------------------------------ 自動拳銃
def pistol(m, p):
    s = p["sight"]
    zm = p["zm"]
    mat, low = p.get("col", G), p.get("low", K)
    hw = p.get("hw", .0135)
    top = s - .007
    sl = p.get("slide", "box")
    rb = p.get("rb", .045)
    sf = p.get("sf", zm + .006)                         # スライド前端
    m.tag = "機関部"
    if sl == "open":                                    # 上が開いて銃身が見える
        bx(m, hw, .018, .030, sf, rb, mat)
        both(m, hw * .55, .028, sf, hw, top, -.035, mat)
        bx(m, hw, .028, top, sf, sf + .022, mat)
        bx(m, hw, .028, top, -.035, rb, mat)
        tube(m, .033, sf - .004, -.03, .0062, S)
    elif sl == "round":
        bx(m, hw, .018, top - .008, sf, rb, mat)
        bx(m, hw * .72, top - .008, top, sf, rb - .006, mat)
        bx(m, hw * .9, top - .011, top - .006, sf + .004, rb - .004, mat)
    elif sl == "tt":
        bx(m, hw * .85, .020, top, sf, -.02, mat)
        bx(m, hw, .018, top - .002, -.02, rb, mat, decal="vents", decal_faces="ew")
        tube(m, .031, sf - .006, sf + .004, .007, S)
    elif sl == "deagle":
        bx(m, hw, .020, .038, sf, -.07, mat)
        bx(m, hw * .66, .036, top - .003, sf, -.07, mat)
        bx(m, hw * .42, top - .004, top, sf, -.07, S, decal="rail")
        bx(m, hw + .002, .016, top, -.07, rb, mat, decal="panel", decal_faces="ew")
        bx(m, hw * .75, .012, .020, sf + .004, -.08, S)
    else:
        bx(m, hw, .018, top - .004, sf, rb, mat)
        bx(m, hw - .002, top - .004, top, sf + .002, rb - .002, mat)
    bx(m, .0048, .024, .038, sf - .001, sf + .003, K)
    both(m, hw, .022, rb - .034, hw + .0012, top - .006, rb - .006, K, decal="vents")        # 後部の滑り止め
    for i in range(p.get("serr", 0)):                   # 前部の溝
        z = sf + .012 + i * .007
        both(m, hw, .022, z, hw + .0012, top - .007, z + .0035, K)
    m.box(hw - .0003, top - .012, -.062, hw + .0012, top - .003, -.028, S)                  # 排莢口
    both(m, hw, .030, -.008, hw + .0008, .033, .008, S)
    m.tag = "銃身"
    tube(m, .031, zm, sf + .012, p.get("br", .0052), S)
    mz = p.get("mz")
    if mz == "comp":
        bx(m, .011, .022, top - .004, zm, sf, K, decal="vents")
    elif mz == "weight":
        bx(m, .011, .004, .018, zm + .008, -.10, K)
    m.tag = "機関部"
    fc = p.get("frame", low)
    dust = p.get("dust", -.135)
    bx(m, hw * .93, .000, .018, max(dust, sf + .004), rb - .010, fc)
    bx(m, hw * .93, -.002, .002, -.05, .02, fc)
    if p.get("rail", True) and sf < -.11:
        bx(m, hw * .7, -.007, .001, max(dust, sf + .004) + .004, -.085, fc, decal="rail")
    both(m, hw * .93, .004, -.072, hw * .93 + .0014, .012, -.052, S)        # 分解レバー
    both(m, hw * .93, .006, -.004, hw * .93 + .0016, .013, .006, S)
    m.box(-hw - .005, .010, -.050, -hw + .001, .017, -.012, S)              # スライドストップ
    m.box(hw - .001, .000, -.012, hw + .004, .009, .004, K)                 # 弾倉止め
    bx(m, .008, .000, .018, rb - .016, rb + .004, fc)                       # 尾部の張り出し
    ham = p.get("hammer")
    if ham:
        bx(m, .0035, .022, .040, rb - .002, rb + .010, S)
        if ham == "ring":
            bx(m, .0035, .036, .044, rb + .004, rb + .016, S)
    m.tag = "グリップ"
    gl = p.get("gl", .115)
    ang = p.get("ga", .022)
    gw, gd = p.get("gw", .025), p.get("gd", .040)
    m.beam((0, .006, .006), (0, -gl, .006 + ang), gw, gd, fc)
    pm = p.get("panel", "rubber")
    f = gl / .115
    for sgn in (-1, 1):
        m.beam((sgn * gw / 2, -.018 * f, .0095 + ang * .16), (sgn * gw / 2, -.095 * f, .0095 + ang * .82), .0028, gd * .72, pm)
        m.box(sgn * (gw / 2 + .0014), -.030, .010 + ang * .2, sgn * (gw / 2 + .0028), -.022, .016 + ang * .2, S)
        m.box(sgn * (gw / 2 + .0014), -.084 * f, .010 + ang * .72, sgn * (gw / 2 + .0028), -.076 * f, .016 + ang * .72, S)
    bx(m, gw / 2 + .0015, -gl - .013, -gl + .001, .006 + ang - gd * .55, .006 + ang + gd * .55, p.get("base", K))
    bx(m, .007, -gl - .018, -gl - .012, .006 + ang - gd * .6, .006 + ang - gd * .2, K)
    ext = p.get("ext")
    if ext:                                             # 延長弾倉
        m.tag = "弾倉"
        m.beam((0, -gl - .008, .006 + ang), (0, -gl - ext, .006 + ang + ext * .19), gw * .72, gd * .66, G)
        bx(m, gw / 2 + .002, -gl - ext - .010, -gl - ext + .003, ang + ext * .19 - .016, ang + ext * .19 + .030, K)
    m.tag = "グリップ"
    guard = p.get("guard", "square")
    bx(m, .0045, -.037, -.032, -.070 if guard != "round" else -.056, -.010, fc)
    if guard == "round":
        m.beam((0, -.0345, -.054), (0, -.018, -.070), .009, .005, fc)
        bx(m, .0045, -.020, .002, -.072, -.067, fc)
    else:
        bx(m, .0045, -.035, .002, -.072, -.066, fc)
    if guard == "hook":
        m.beam((0, -.034, -.070), (0, -.024, -.082), .009, .006, fc)
    m.beam((0, .002, -.036), (0, -.022, -.041), .005, .006, S)
    m.tag = "機関部"
    for e in p.get("ex", ()):
        extra(m, e, p, s)
    front_sight(m, "bead" if p.get("bead") else "flip", sf + .010, s, K)
    rear_sight(m, p.get("rr", "notch"), rb - .010, s, K)
    return dict(optic=p.get("oz"), muzzle=[.031, zm], under=[-.007, -.11] if sf < -.14 else None, side=None)


# ------------------------------------------------------------ 回転式拳銃
def revolver(m, p):
    s = p["sight"]
    zm = p["zm"]
    mat = p.get("col", S)
    r = p.get("cyl", .023)
    br = p.get("br", .009)
    y = .034
    m.tag = "機関部"
    bx(m, .012, .054, .062, -.085, .035, mat)                              # 上枠
    bx(m, .011, .000, .014, -.090, .040, mat)
    bx(m, .012, .000, .058, .002, .034, mat)
    bx(m, .011, .000, .060, -.092, -.076, mat)
    m.tag = "弾倉"
    tube(m, .034, -.074, .000, r, p.get("cc", mat))
    for i in range(6):
        a = math.radians(30 + i * 60)
        x, yy = r * .93 * math.cos(a), .034 + r * .93 * math.sin(a)
        if yy > .048 and abs(x) < .006:
            continue
        m.box(x - .0035, yy - .0035, -.064, x + .0035, yy + .0035, -.012, G, rot=(0, 0, math.degrees(a)))
    tube(m, .034, -.078, -.072, .007, K)
    m.tag = "銃身"
    by = .045
    tube(m, by, zm + .004, -.085, br, mat)
    tube(m, by, zm, zm + .006, br * .8, K)
    bx(m, .006, by + br - .002, by + br + .006, zm, -.088, mat, decal=p.get("rib"))
    lug = p.get("lug", "half")
    if lug == "full":
        bx(m, .0085, by - br - .012, by, zm + .002, -.090, mat)
    elif lug == "half":
        tube(m, by - br - .006, zm + (-.09 - zm) * .45, -.085, .0045, mat)
    else:
        tube(m, by - br - .006, zm + .02, -.085, .0038, G)
    if p.get("comp"):
        bx(m, br + .004, by - br - .004, by + br + .004, zm, zm + .035, mat, decal="vents")
    m.tag = "グリップ"
    gc = p.get("gc", "wood")
    m.beam((0, .014, .022), (0, -.056, .052), .026, .038, gc)
    m.beam((0, -.040, .046), (0, -.101, .062), .029, .042, gc)
    both(m, .0150, -.050, .040, .0162, -.040, .052, "brass")
    bx(m, .017, -.108, -.098, .036, .086, p.get("cap", gc))
    bx(m, .0045, -.038, -.033, -.056, .002, mat)
    bx(m, .0045, -.035, .002, -.058, -.052, mat)
    bx(m, .0045, -.035, -.010, -.002, .006, mat)
    m.beam((0, .002, -.020), (0, -.024, -.026), .005, .006, K)
    m.tag = "機関部"
    bx(m, .004, .040, .056, .034, .050, K)                                 # 撃鉄
    bx(m, .004, .052, .062, .046, .064, K)
    m.box(-.017, .026, .004, -.012, .040, .024, K)
    both(m, .011, .006, .012, .0132, .012, .018, K)
    both(m, .011, .046, .008, .0132, .052, .014, K)
    for e in p.get("ex", ()):
        extra(m, e, p, s)
    front_sight(m, "flip", zm + .016, s)
    rear_sight(m, "notch", .022, s)
    return dict(optic=None, muzzle=[by, zm], under=None, side=None)


# ------------------------------------------------------------ 個別設計
def p90(m, p):
    s = p["sight"]
    C = "dark_grey"
    m.tag = "機関部"
    bx(m, .028, .004, .056, -.175, .02, K, decal="panel", decal_faces="ew")
    bx(m, .029, -.050, .056, .050, .235, K, decal="panel", decal_faces="ew")
    bx(m, .028, -.095, -.048, .105, .235, K)
    m.beam((0, -.040, .050), (0, -.090, .110), .054, .028, K)
    bx(m, .028, -.004, .056, .018, .052, K)
    bx(m, .022, .056, .062, -.15, .20, K)
    m.tag = "弾倉"
    bx(m, .020, .062, .080, -.135, .175, "canopy")
    for i in range(9):
        bx(m, .0206, .065, .071, -.118 + i * .031, -.108 + i * .031, "brass")
    bx(m, .024, .056, .082, .173, .208, K)
    m.tag = "グリップ"
    m.beam((0, .004, -.080), (0, -.118, -.072), .032, .028, K)
    m.beam((0, .006, .012), (0, -.118, .030), .034, .034, K)
    bx(m, .0175, -.136, -.114, -.088, .050, K)
    bx(m, .020, -.055, .004, -.165, -.134, K)
    m.beam((0, -.046, -.150), (0, .008, -.176), .030, .016, K)
    m.beam((0, .004, -.034), (0, -.026, -.040), .008, .010, S)
    m.tag = "銃身"
    tube(m, .030, -.232, -.17, .0075, G)
    muzzle(m, "bird", -.24, .0075, y=.030)
    m.tag = "機関部"
    bx(m, .030, -.096, .058, .235, .256, "rubber", decal="grille", decal_faces="s")
    both(m, .028, .026, -.11, .040, .042, -.086, C, decal="ribs")
    both(m, .0285, -.030, .09, .031, -.008, .18, C, decal="vents")
    both(m, .027, .012, -.165, .0305, .026, -.06, G, decal="rail")
    m.box(.0165, -.028, .008, .0215, -.014, .030, S)
    bx(m, .013, .074, .090, -.160, -.128, C)
    bx(m, .013, .080, .092, .150, .172, C)
    front_sight(m, "guard", -.15, s)
    rear_sight(m, "peep", .16, s)
    return dict(optic=[.082, .02], muzzle=[.030, -.24], under=[.004, -.10], side=[.028, .030, -.12])


def aa12(m, p):
    s = p["sight"]
    m.tag = "機関部"
    bx(m, .030, -.006, .080, -.22, .14, "dark_grey", decal="panel", decal_faces="ew")
    bx(m, .024, .080, .090, -.20, .12, K)
    m.box(.030, .040, -.14, .0325, .068, -.02, S)
    both(m, .030, .010, -.020, .033, .022, .004, S)
    m.tag = "被筒"
    bx(m, .034, .004, .072, -.40, -.22, K, decal="vents", decal_faces="ew")
    bx(m, .028, -.008, .006, -.38, -.24, "rubber")
    m.tag = "銃身"
    tube(m, .046, -.572, -.39, .015, G)
    muzzle(m, "rings", -.575, .014, y=.046)
    stock(m, "a2", .14, p["zs"], K)
    grip(m, "ar", K)
    magazine(m, "drum", .11, K, -.125, -.006)
    m.tag = "グリップ"
    trigger(m, -.038)
    m.tag = "機関部"
    for z in (-.20, .09):                               # 長い下げ手
        bx(m, .008, .088, .128, z, z + .024, K)
    bx(m, .010, .116, .130, -.20, .114, K)
    bx(m, .012, .130, .136, -.15, .06, G, decal="rail")
    front_sight(m, "ears", -.37, .162)
    rear_sight(m, "peep", .095, .162)
    return dict(optic=[.136, -.05], muzzle=[.046, -.575], under=[-.008, -.31], side=[.034, .046, -.31])


def dbarrel(m, p):
    s = p["sight"]
    m.tag = "銃身"
    for x in (-.0115, .0115):
        tube(m, .040, -.62, -.12, .0115, G, x=x)
        tube(m, .040, -.625, -.612, .0125, K, x=x)
    bx(m, .004, .050, .056, -.615, -.13, G)
    bx(m, .026, .026, .056, -.14, -.115, S)
    m.tag = "被筒"
    bx(m, .024, .008, .032, -.36, -.17, "wood")
    bx(m, .018, .000, .010, -.33, -.20, "wood")
    bx(m, .026, .012, .030, -.37, -.358, S)
    m.tag = "機関部"
    bx(m, .025, -.006, .054, -.12, .03, S, decal="panel", decal_faces="ew")
    bx(m, .022, -.012, .000, -.16, -.02, S)
    bx(m, .012, .054, .062, -.02, .03, G)
    m.box(-.004, .060, .000, .004, .066, .022, K)
    both(m, .025, .012, -.090, .027, .030, -.060, G)
    stock(m, "wood", .03, p["zs"], "wood")
    grip(m, "wrist", "wood")
    m.tag = "グリップ"
    trigger(m, -.040, G)
    m.beam((0, -.002, -.016), (0, -.028, -.022), .006, .007, S)
    m.tag = "機関部"
    extra(m, ("hammers", .016), p, s)
    front_sight(m, "bead", -.605, s)
    return dict(optic=None, muzzle=[.040, -.625], under=[.000, -.27], side=None)


def m79(m, p):
    m.tag = "銃身"
    tube(m, .046, -.40, -.09, .027, "gunmetal")
    tube(m, .046, -.405, -.39, .030, K)
    bx(m, .012, .034, .058, -.4055, -.404, K)
    bx(m, .006, .072, .080, -.30, -.14, G)
    m.tag = "被筒"
    bx(m, .030, -.006, .026, -.27, -.09, "wood")
    bx(m, .022, -.016, -.004, -.25, -.11, "wood")
    bx(m, .032, -.008, .030, -.285, -.27, G)
    m.tag = "機関部"
    bx(m, .030, -.004, .076, -.09, .03, G, decal="panel", decal_faces="ew")
    bx(m, .010, .076, .086, -.04, .03, K)
    bx(m, .005, .086, .094, -.005, .03, S)
    both(m, .030, .040, -.07, .033, .052, -.05, S)
    stock(m, "wood", .03, p["zs"], "wood")
    grip(m, "wrist", "wood")
    m.tag = "グリップ"
    trigger(m, -.035, G, .050)
    m.tag = "機関部"
    front_sight(m, "guard", -.375, p["sight"])
    rear_sight(m, "peep", -.035, p["sight"])                  # 起こした梯子型照門
    both(m, .010, .086, -.040, .013, .150, -.032, K)
    return dict(optic=None, muzzle=[.046, -.405], under=None, side=[.030, .046, -.20])


def m320(m, p):
    T = "polymer_tan"
    m.tag = "銃身"
    tube(m, .050, -.215, .01, .028, "dark_grey")
    tube(m, .050, -.23, -.212, .031, G)
    bx(m, .012, .038, .062, -.2305, -.229, K)
    m.tag = "機関部"
    bx(m, .022, .000, .030, -.14, .07, T, decal="panel", decal_faces="ew")
    bx(m, .026, .024, .074, .01, .075, T)
    bx(m, .012, .078, .086, -.16, .05, K, decal="rail")
    bx(m, .016, .074, .080, -.02, .05, T)
    both(m, .026, .032, .025, .030, .058, .055, G)
    both(m, .022, .004, -.02, .025, .016, .004, K)
    grip(m, "straight", T)
    m.tag = "グリップ"
    trigger(m, -.038, K, .046)
    m.tag = "銃床"
    for s in (-1, 1):
        m.cyl((s * .019, .040, .07), (s * .019, .040, .24), .0055, S)
    bx(m, .026, .024, .056, .075, .095, T)
    bx(m, .028, -.040, .066, .235, .255, "rubber", decal="grille", decal_faces="s")
    m.tag = "被筒"
    bx(m, .014, .004, .024, -.18, -.13, K)
    m.tag = "機関部"
    bx(m, .010, .050, .056, -.215, -.16, G)
    front_sight(m, "flip", -.19, p["sight"])
    rear_sight(m, "notch", .035, p["sight"])
    m.box(-.040, .040, -.07, -.030, .085, -.02, "dark_grey", decal="ribs")   # 側面の照準目盛
    return dict(optic=None, muzzle=[.050, -.23], under=None, side=None)


def m32(m, p):
    D = "dark_grey"
    m.tag = "銃身"
    tube(m, .052, -.44, -.23, .023, K)
    tube(m, .052, -.445, -.43, .028, G)
    bx(m, .012, .040, .064, -.4455, -.444, K)
    m.tag = "弾倉"
    tube(m, .008, -.225, -.075, .046, G)
    for i in range(6):
        a = math.radians(i * 60)
        x, y = .052 * math.cos(a), .008 + .052 * math.sin(a)
        if y > .05:
            continue
        m.cyl((x, y, -.215), (x, y, -.085), .017, D)
    tube(m, .008, -.245, -.225, .014, S)
    m.tag = "機関部"
    bx(m, .016, .066, .082, -.29, .07, K)
    bx(m, .012, .082, .090, -.29, .06, G, decal="rail")
    bx(m, .022, .040, .080, -.25, -.228, K)
    bx(m, .026, -.030, .068, -.066, .08, K, decal="panel", decal_faces="ew")
    m.tag = "被筒"
    bx(m, .018, -.064, -.050, -.28, -.07, K)
    bx(m, .014, -.052, .032, -.29, -.262, K)
    both(m, .016, .030, -.30, .030, .048, -.25, G, decal="rail")
    extra(m, ("vg", -.262, -.064, K), p, 0)
    grip(m, "ar", K)
    m.tag = "グリップ"
    trigger(m, -.030, K, .050)
    stock(m, "m4", .08, p["zs"], K)
    front_sight(m, "guard", -.27, p["sight"])
    rear_sight(m, "peep", .05, p["sight"])
    return dict(optic=[.090, -.08], muzzle=[.052, -.445], under=[-.064, -.16], side=None)


def ksg(m, p):
    T = "black"
    m.tag = "銃身"
    tube(m, .046, -.422, -.12, .0125, G)
    muzzle(m, "rings", -.425, .012, y=.046)
    m.tag = "弾倉"
    for x in (-.014, .014):
        tube(m, .014, -.39, .06, .0125, G, x=x)
        tube(m, .014, -.40, -.385, .0135, K, x=x)
    m.tag = "機関部"
    bx(m, .028, -.022, .068, -.04, .292, T, decal="panel", decal_faces="ew")
    bx(m, .024, .040, .068, -.20, -.04, T)
    bx(m, .012, .068, .076, -.22, .20, G, decal="rail")
    m.box(.028, -.004, .09, .0305, .030, .16, S)
    both(m, .028, .006, .00, .031, .018, .022, S)
    bx(m, .031, -.092, .070, .292, .312, "rubber", decal="grille", decal_faces="s")
    bx(m, .024, -.084, -.020, .23, .292, T)
    m.beam((0, -.022, .10), (0, -.078, .26), .040, .024, T)
    m.tag = "被筒"
    bx(m, .031, -.010, .032, -.31, -.14, T, decal="vents", decal_faces="ew")
    extra(m, ("vg", -.23, -.010, K), p, 0)
    m.tag = "グリップ"
    m.beam((0, -.016, .012), (0, -.108, .044), .029, .038, T)
    bx(m, .017, -.118, -.106, .024, .066, "rubber")
    trigger(m, -.038, K, .046)
    m.tag = "機関部"
    front_sight(m, "flip", -.19, p["sight"])
    rear_sight(m, "peep", .17, p["sight"])
    return dict(optic=[.076, -.04], muzzle=[.046, -.425], under=[-.010, -.20], side=[.031, .014, -.20])


def rpg7(m, p):
    y = .048
    m.tag = "銃身"
    tube(m, y, -.46, .36, .025, "gunmetal")
    tube(m, y, -.47, -.445, .031, G)
    m.tag = "被筒"
    tube(m, y, -.20, -.05, .034, K)
    tube(m, y, .07, .30, .034, "wood")
    for z in (-.21, -.05, .06, .29):
        tube(m, y, z, z + .014, .037, G)
    m.tag = "銃身"
    m.cyl((0, y, .36), (0, y, .52), .026, G, r2=.056, steps=4)
    tube(m, y, .515, .53, .060, K)
    m.tag = "弾倉"                                      # タンデム弾頭
    tube(m, y, -.56, -.46, .024, "steel")
    tube(m, y, -.66, -.56, .042, "olive_dark")
    tube(m, y, -.72, -.66, .026, G)
    tube(m, y, -.81, -.72, .046, "olive")
    m.cyl((0, y, -.81), (0, y, -.90), .044, "olive_dark", r2=.012, steps=3)
    tube(m, y, -.93, -.90, .007, "brass")
    m.tag = "グリップ"
    bx(m, .014, .000, .026, -.07, .05, G)
    m.beam((0, .010, .010), (0, -.115, .040), .030, .040, "wood")
    trigger(m, -.040, G)
    m.beam((0, .024, -.17), (0, -.095, -.16), .027, .032, K)
    m.tag = "機関部"
    front_sight(m, "guard", -.34, .140)
    rear_sight(m, "notch", -.02, .140)
    m.box(-.038, .060, -.10, -.028, .090, -.04, G)
    m.box(-.068, .070, -.15, -.032, .122, -.01, "dark_grey", decal="panel", decal_faces="w")
    m.box(-.062, .078, -.168, -.038, .114, -.148, "lens_blue")
    m.box(-.062, .080, -.012, -.040, .112, .030, "rubber")
    return dict(optic=None, muzzle=[y, -.93], under=None, side=None)


def at4(m, p):
    y, O = .050, "olive"
    m.tag = "銃身"
    tube(m, y, -.58, .36, .044, O)
    tube(m, y, -.60, -.55, .052, "olive_dark")
    tube(m, y, -.603, -.598, .040, K)
    m.cyl((0, y, .34), (0, y, .42), .046, "olive_dark", r2=.060, steps=2)
    tube(m, y, .415, .422, .044, K)
    for z, c in ((-.45, "yellow"), (-.41, "black"), (.28, G)):
        tube(m, y, z, z + .018, .046, c)
    m.tag = "機関部"
    m.box(.040, .030, -.30, .046, .072, -.05, "sand", decal="label", decal_faces="e")
    bx(m, .012, .092, .104, -.14, -.02, "red")               # 安全装置
    for z in (-.34, .16):
        bx(m, .012, .090, .100, z - .03, z + .03, K)
    m.tag = "グリップ"
    m.beam((0, .010, .012), (0, -.085, .030), .028, .038, "olive_dark")
    trigger(m, -.038, K)
    bx(m, .012, -.004, .012, -.07, .04, "olive_dark")
    m.tag = "銃床"
    bx(m, .026, -.050, .008, .13, .24, "rubber")
    m.beam((0, .008, -.20), (0, -.060, -.21), .026, .030, K)
    bx(m, .006, -.008, .010, .26, .30, G)
    front_sight(m, "hood", -.34, .132)
    rear_sight(m, "peep", .16, .132)
    both(m, .046, .044, -.20, .050, .056, -.17, S)
    return dict(optic=None, muzzle=[y, -.603], under=None, side=None)


def nlaw(m, p):
    y, O = .052, "olive_dark"
    m.tag = "銃身"
    tube(m, y, -.50, .34, .056, O)
    tube(m, y, -.56, -.48, .082, "olive")
    tube(m, y, -.563, -.558, .062, K)
    tube(m, y, .32, .40, .074, "olive")
    tube(m, y, .398, .403, .056, K)
    for z in (-.36, .22):
        tube(m, y, z, z + .02, .060, K)
    m.tag = "機関部"
    bx(m, .030, -.030, .004, -.20, .12, "dark_grey", decal="panel", decal_faces="ew")
    bx(m, .008, .108, .120, -.14, .06, O)
    m.box(-.100, .040, -.20, -.050, .120, .02, "dark_grey", decal="panel", decal_faces="w")   # 照準装置
    m.box(-.092, .058, -.208, -.060, .105, -.198, "lens_red")
    m.box(-.092, .058, .018, -.060, .105, .040, "rubber")
    m.box(.054, .030, -.26, .060, .075, -.04, "sand", decal="label", decal_faces="e")
    m.tag = "グリップ"
    m.beam((0, -.012, .014), (0, -.120, .042), .030, .040, K)
    bx(m, .017, -.130, -.118, .022, .064, "rubber")
    trigger(m, -.038, K)
    m.tag = "銃床"
    bx(m, .030, -.090, .000, .14, .20, "rubber")
    m.beam((0, .006, -.235), (0, -.11, -.27), .028, .032, K)
    front_sight(m, "guard", -.30, .142)
    rear_sight(m, "peep", .04, .142)
    return dict(optic=None, muzzle=[y, -.563], under=None, side=None)


def carlg(m, p):
    y, C = .052, "olive"
    m.tag = "銃身"
    tube(m, y, -.56, .30, .046, C)
    tube(m, y, -.58, -.55, .056, G)
    tube(m, y, -.583, -.578, .042, K)
    m.cyl((0, y, .28), (0, y, .44), .048, G, r2=.082, steps=4)    # 大きく広がる後方噴射口
    tube(m, y, .436, .442, .070, K)
    for z in (-.40, -.10, .18):
        tube(m, y, z, z + .030, .051, "dark_grey")
    m.tag = "機関部"
    m.box(.040, .020, .26, .068, .060, .31, G)
    bx(m, .010, .096, .104, -.30, .10, G, decal="rail")
    both(m, .044, .040, -.20, .049, .066, -.12, S)
    m.tag = "グリップ"
    m.beam((0, .012, .012), (0, -.105, .036), .030, .040, K)
    trigger(m, -.038, K)
    bx(m, .014, -.004, .012, -.07, .04, G)
    m.beam((0, .012, -.19), (0, -.100, -.175), .030, .034, K)
    m.tag = "銃床"                                      # 肩当てと支え脚
    bx(m, .026, -.050, .008, .09, .15, "rubber")
    m.beam((0, .006, .11), (0, -.020, .06), .020, .020, G)
    bx(m, .006, -.110, .006, -.26, -.248, S)
    front_sight(m, "hood", -.34, .142)
    rear_sight(m, "peep", .07, .142)
    m.box(-.075, .070, -.14, -.044, .120, -.04, "dark_grey", decal="panel", decal_faces="w")
    m.box(-.068, .080, -.150, -.052, .110, -.138, "lens_blue")
    return dict(optic=None, muzzle=[y, -.583], under=None, side=None)


def pzf3(m, p):
    y, C = .052, "olive_dark"
    m.tag = "銃身"
    tube(m, y, -.36, .40, .032, C)
    m.cyl((0, y, .36), (0, y, .46), .034, G, r2=.052, steps=3)
    tube(m, y, .455, .462, .044, K)
    m.tag = "弾倉"                                      # 太い弾頭と信管の突き出し棒
    tube(m, y, -.60, -.36, .068, "olive")
    m.cyl((0, y, -.60), (0, y, -.70), .068, "olive", r2=.026, steps=3)
    tube(m, y, -.86, -.70, .013, G)
    tube(m, y, -.89, -.86, .018, K)
    tube(m, y, -.46, -.44, .071, "black")
    tube(m, y, -.38, -.355, .044, K)
    m.tag = "機関部"
    bx(m, .022, -.012, .024, -.14, .09, "dark_grey", decal="panel", decal_faces="ew")
    m.box(-.082, .040, -.17, -.030, .115, -.01, "dark_grey", decal="panel", decal_faces="w")
    m.box(-.072, .060, -.180, -.040, .100, -.168, "lens_blue")
    m.box(-.070, .065, -.012, -.042, .095, .016, "rubber")
    both(m, .030, .040, .20, .036, .060, .24, S)
    m.tag = "グリップ"
    m.beam((0, -.006, .014), (0, -.120, .046), .030, .040, K)
    trigger(m, -.038, K)
    m.beam((0, -.006, -.14), (0, -.120, -.14), .030, .034, K)
    bx(m, .017, -.130, -.118, -.162, -.118, "rubber")
    m.tag = "銃床"
    bx(m, .028, -.070, .024, .16, .25, "rubber")
    front_sight(m, "guard", -.30, .134)
    rear_sight(m, "notch", .06, .134)
    return dict(optic=None, muzzle=[y, -.89], under=None, side=None)


def m72(m, p):
    y, O = .046, "olive"
    m.tag = "銃身"
    tube(m, y, -.44, .06, .036, O)                          # 外筒(前)
    tube(m, y, .04, .38, .031, "olive_dark")                # 引き出した内筒
    tube(m, y, -.455, -.43, .041, K)
    tube(m, y, .36, .385, .036, K)
    for z, c in ((-.37, "yellow"), (-.02, G), (.05, K)):
        tube(m, y, z, z + .016, .038, c)
    m.tag = "機関部"
    bx(m, .012, .074, .090, -.12, .03, "olive_dark")
    bx(m, .007, .090, .096, -.08, -.04, K)                  # 上面の押し込み引き金
    m.box(.033, .030, -.30, .037, .062, -.10, "sand", decal="label", decal_faces="e")
    m.tag = "銃床"
    for z in (-.32, .26):
        bx(m, .008, .006, .016, z, z + .03, S)
    m.beam((0, .010, -.30), (0, .010, .27), .008, .006, "canvas")
    m.tag = "グリップ"
    bx(m, .016, -.004, .012, -.06, .04, "olive_dark")
    bx(m, .012, -.016, -.002, -.04, .02, "rubber")
    front_sight(m, "hood", -.25, .122)
    rear_sight(m, "peep", .02, .122)
    both(m, .034, .040, -.20, .040, .052, -.17, S)
    both(m, .030, .040, .20, .035, .052, .23, S)
    return dict(optic=None, muzzle=[y, -.455], under=None, side=None)


CUSTOM = dict(p90=p90, aa12=aa12, dbarrel=dbarrel, m79=m79, m320=m320, m32=m32, ksg=ksg,
              rpg7=rpg7, at4=at4, nlaw=nlaw, carlg=carlg, pzf3=pzf3, m72=m72)
from models.guns_custom2 import CUSTOM as _MORE  # noqa: E402  (このファイルの Gun や部品を使うため、ここで読む)
CUSTOM.update(_MORE)
ARCH = dict(r=rifle, b=bullpup, p=pistol, v=revolver)


def make(id):
    """(モデル, 取付点, 照準線の高さ)"""
    p = GUNS[id]["look"]
    m = Gun()
    a = p["a"]
    mounts = (ARCH.get(a) or CUSTOM[a])(m, p)
    o = mounts.get("optic")
    if isinstance(o, (int, float)):                     # z だけ指定 → 台座面の高さを測る
        hi = max(m.span(o + d, .02, ("機関部", "被筒", "付属", "照準器", "弾倉", "銃身"))[1] for d in (-.045, -.02, 0, .02, .045))
        mounts["optic"] = [round(float(hi), 4), round(o, 4)]
    return m, mounts, sight_of(m, p)


def sight_of(m, p):
    """照星の先端の高さ"""
    tips = [b.hi[1] for b, t in zip(m.boxes, m.tags) if t == "照星"]
    return round(float(max(tips)), 4)


def masses(id):
    """三面図用: 部品ごとの外形"""
    m = make(id)[0]
    group = {}
    for b, t in zip(m.boxes, m.tags):
        group.setdefault("照準器" if t == "照星" else t, []).append(b.corners())
    out = []
    for name, c in group.items():
        c = np.concatenate(c)
        out.append((name, *map(float, c.min(0)), *map(float, c.max(0))))
    return out



BUILD = {id: (lambda id=id: make(id)[0]) for id in GUNS}
BLUEPRINTS = {id: masses(id) for id in GUNS}
