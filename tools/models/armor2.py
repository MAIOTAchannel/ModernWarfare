"""装軌の戦闘車両12台。車体・履帯・砲塔の平面形・砲身の土台を使い回し、固有の部品で差を出す。"""
import math

from contract_armor import CFG
from models.ground_vehicles import antenna, glacis, hatch, headlights, smoke, taillights
from mwkit import Model


def _masses(id):
    c = CFG[id]
    L, W, H = c["dims"]
    w, d, z0 = W / 2, c["deck"], c["end"] - L
    bx, by, bz = c["bp"]
    return [("車体", -w + .7, .4, c["nose"], w - .7, d, c["end"]),
            ("履帯(左)", -w, 0, c["nose"] + .1, -w + .7, 1.0, c["rear"]),
            ("履帯(右)", w - .7, 0, c["nose"] + .1, w, 1.0, c["rear"]),
            ("砲塔", -w * .75, d, c["tz"] - 1.4, w * .75, d + .75, c["tz"] + 1.6),
            ("砲身", -.12, d + by - .12, z0, .12, d + by + .12, c["tz"] + bz),
            ("アンテナ", .5, d + .7, c["tz"] + 1.0, .56, H, c["tz"] + 1.06)]


BLUEPRINTS = {i: _masses(i) for i in CFG}


# ---------------------------------------------------------------- 共通部品
def wheel_x(m, x, y, z, r, width, hub):
    """転輪(軸=X)。ゴム輪+ハブ"""
    m.cyl((x - width / 2, y, z), (x + width / 2, y, z), r, "rubber")
    for a in (0, 45):
        m.box(x - width * .55, y - r * .48, z - r * .48, x + width * .55, y + r * .48, z + r * .48, hub, rot=(a, 0, 0))
    m.box(x - width * .6, y - r * .15, z - r * .15, x + width * .6, y + r * .15, z + r * .15, "gunmetal")


def tracks(m, c, n, hub, tw=.6, rr=None, top=1.08, inset=.09):
    """履帯: 接地面の転輪 n 個 + 一段高い誘導輪・起動輪"""
    w = c["dims"][1] / 2
    x = w - inset - tw / 2
    z1, z2 = c["nose"] + .42, c["rear"] - .42
    re = .3
    a, b = z1 + .42, z2 - .42                                                   # 接地部
    rr = rr or min(.4, (b - a + .5) / n * .485)
    t = .08
    ye = top - re
    for s in m.sides():
        X = s * x
        m.box(X - tw / 2, 0, a - .2, X + tw / 2, t, b + .2, "gunmetal", decal="tread")
        m.box(X - tw / 2, top - t, z1, X + tw / 2, top, z2, "gunmetal", decal="tread")
        for ze, za, sg in ((z1, a - .18, -1), (z2, b + .18, 1)):
            m.beam((X, t / 2, za), (X, ye - re + .07, ze + sg * .08), tw, t, "gunmetal", decal="tread")
            m.beam((X, ye - re + .06, ze + sg * .08), (X, ye, ze + sg * (re - .02)), tw, t, "gunmetal")
            m.beam((X, ye - .02, ze + sg * (re - .03)), (X, top - t / 2, ze + sg * .05), tw, t, "gunmetal")
            wheel_x(m, X, ye, ze, re - .04, tw * .8, hub)
        for i in range(n):
            z = a - .25 + rr + (b - a + .5 - 2 * rr) * i / (n - 1)
            wheel_x(m, X, rr + t * .6, z, rr, tw * .86, hub)


def hull(m, c, mat, nose_y, top_z, low="olive_dark", inner=None, sponson=1.02):
    """下部車体+張り出し部+前面の傾斜装甲。nose_y=前端の高さ, top_z=傾斜が上面に達するz"""
    w, d, nose, rear = c["dims"][1] / 2, c["deck"], c["nose"], c["rear"]
    inner = inner or w - .72
    m.box(-inner, .42, nose + .75, inner, sponson + .05, rear - .1, low)
    m.box(-w + .1, sponson, top_z, w - .1, d, rear, mat, decal="panel", decal_faces="uews")
    glacis(m, (0, d - .05, top_z + .03), (0, nose_y, nose + .05), 2 * w - .24, .1, mat, depth=max(.1, min(.26, d - nose_y)))
    y0, x = sponson, w - .13                                                  # 傾斜板の下の側面をふさぐ
    z_from = nose + .1
    if nose_y - .08 > y0:
        m.box(-x, y0, z_from, x, nose_y - .08, top_z, mat)
        y0 = nose_y - .1
    for i in range(1, 5):
        z = z_from + (top_z - z_from) * i / 5
        y = nose_y + (d - nose_y) * (z - nose) / (top_z - nose) - .09
        if y > y0 + .03:
            m.box(-x + .004 * i, y0, z, x - .004 * i, y, z_from + (top_z - z_from) * (i + 1) / 5, mat)
    glacis_low = (nose + .85, .45)
    m.beam((0, glacis_low[1], glacis_low[0]), (0, nose_y - .03, nose + .08), 2 * inner, .1, mat)
    m.box(-inner, .5, nose + .5, inner, nose_y - .08, nose + 1.0, low)
    for s in m.sides():
        m.beam((s * .55, nose_y - .1, nose + .1), (s * .55, nose_y - .18, nose - .02), .09, .14, "steel")  # 牽引フック


def fenders(m, c, mat, y=1.08):
    w = c["dims"][1] / 2
    for s in m.sides():
        m.box(s * (w - .75), y, c["nose"] + .02, s * (w - .06), y + .07, c["nose"] + 1.2, mat)
        m.box(s * (w - .75), y - .2, c["nose"], s * (w - .06), y + .07, c["nose"] + .07, "rubber")


def skirts(m, c, mat, n, y1=.6, y2=1.2, z1=None, z2=None, th=.08, gap=.02, decal="rivets", lift=0.0):
    w = c["dims"][1] / 2
    z1 = c["nose"] + .35 if z1 is None else z1
    z2 = c["rear"] - .1 if z2 is None else z2
    step = (z2 - z1) / n
    for s in m.sides():
        for i in range(n):
            z = z1 + i * step
            m.box(s * (w - th), y1 + lift * (i % 2), z, s * w, y2, z + step - gap, mat, decal=decal, decal_faces="ew")


def plan(m, st, y1, y2, mat, **kw):
    """左右対称の平面形。st=[(z, 半幅), ...] 前→後。斜めの縁は角材でふさぐ"""
    for (z0, w0), (z1, w1) in zip(st, st[1:]):
        core = min(w0, w1)
        if core > .01:
            m.box(-core, y1, z0, core, y2, z1, mat, **kw)
        dw, dz = w1 - w0, z1 - z0
        if abs(dw) < .01:
            continue
        L = math.hypot(dw, dz)
        t = abs(dw) * dz / L + .05
        nx, nz = -dz / L, dw / L                                              # 右縁の内向き
        for s in m.sides():
            m.beam((s * (w0 + nx * t / 2), (y1 + y2) / 2, z0 + nz * t / 2),
                   (s * (w1 + nx * t / 2), (y1 + y2) / 2, z1 + nz * t / 2), t, (y2 - y1) - .006, mat, **kw)


def lamps(h, c, y, x=None, zoff=.3):
    w = c["dims"][1] / 2
    headlights(h, x or w - .5, y, c["nose"] + zoff)
    for s in h.sides():                                                       # 灯火の台座
        h.box(s * ((x or w - .5) - .05), y - .35, c["nose"] + zoff, s * ((x or w - .5) + .05), y - .08, c["nose"] + zoff + .06, "gunmetal")
    taillights(h, w - .55, c["deck"] - .25, c["rear"])


def grille(h, c, x, z1, z2, mat):
    h.box(-x, c["deck"] - .02, z1, x, c["deck"] + .04, z2, mat, decal="grille", decal_faces="u")


def cannon(c, mat, mw=.8, mh=.5, r=.115, evac=.45, sleeve=(), mrs=True, brake=False, mantlet_mat=None):
    """戦車砲。evac=排煙器の位置(砲口までの比), sleeve=防熱帯の位置"""
    b = Model()
    ml = c["ml"]
    mm = mantlet_mat or mat
    b.box(-mw / 2, -mh / 2, -.3, mw / 2, mh / 2, .35, mm)
    b.cyl((0, 0, -.25), (0, 0, -.7), r * 1.8, mm)
    b.cyl((0, 0, -.65), (0, 0, -ml + .06), r, mat)
    if evac:
        z = -ml * evac
        b.cyl((0, 0, z + .34), (0, 0, z - .34), r * 1.55, mat)
    for f in sleeve:
        b.cyl((0, 0, -ml * f), (0, 0, -ml * f - .07), r * 1.22, "olive_dark")
    b.cyl((0, 0, -ml + .2), (0, 0, -ml), r * (1.45 if brake else 1.18), "gunmetal")
    if mrs:
        b.box(-.05, r, -ml + .03, .05, r + .09, -ml + .17, "black")           # 照合装置
    b.cyl((mw * .34, .04, -.28), (mw * .34, .04, -.62), .045, "black")        # 同軸機銃
    return b


def mg(t, x, y, z, shield=None):
    """砲塔上の機銃。y=銃身の高さ"""
    t.cyl((x, y - .3, z), (x, y - .05, z), .05, "gunmetal")
    t.box(x - .08, y - .09, z - .22, x + .08, y + .09, z + .25, "gunmetal")
    t.cyl((x, y, z - .2), (x, y, z - .95), .03, "black")
    t.box(x + .09, y - .14, z - .12, x + .25, y + .05, z + .14, "olive_dark")  # 弾薬箱
    if shield:
        for s in (-1, 1):
            t.box(x + s * .09, y - .14, z - .26, x + s * .34, y + .2, z - .21, shield)


def rws(t, x, y, z, mat):
    """遠隔操作銃架。y=台座の底"""
    t.box(x - .17, y, z - .17, x + .17, y + .12, z + .17, "gunmetal")
    t.box(x - .05, y + .1, z - .08, x + .05, y + .3, z + .08, "gunmetal")
    t.box(x - .09, y + .26, z - .2, x + .09, y + .42, z + .22, "black")
    t.cyl((x, y + .35, z - .18), (x, y + .35, z - .95), .03, "black")
    t.box(x + .1, y + .2, z - .1, x + .28, y + .46, z + .14, mat)
    t.box(x + .12, y + .27, z - .13, x + .26, y + .4, z - .09, "lens_blue")


def sight(t, x, y, z, w, h, mat, lens="lens_blue", d=.34):
    """箱形照準器。前面にレンズ"""
    t.box(x - w / 2, y, z - d / 2, x + w / 2, y + h, z + d / 2, mat)
    t.box(x - w * .32, y + h * .25, z - d / 2 - .03, x + w * .32, y + h * .82, z - d / 2 + .01, lens)


def pano(t, x, y, z, h, mat):
    """円筒形の全周照準器"""
    t.cyl((x, y, z), (x, y + h * .45, z), .13, "olive_dark")
    sight(t, x, y + h * .45, z, .3, h * .55, mat, d=.3)


def cupola(t, x, y, z, r, mat, blocks=True):
    t.cyl((x, y - .03, z), (x, y + .13, z), r, mat)
    hatch(t, x, y + .13, z, r * .7, "olive_dark")
    if blocks:
        for a in (-70, -35, 0, 35, 70):
            s, c_ = math.sin(math.radians(a)), math.cos(math.radians(a))
            px, pz = x + s * r, z - c_ * r
            t.box(px - .05, y + .02, pz - .03, px + .05, y + .11, pz + .03, "glass", rot=(0, -a, 0))


def rack(t, x, y1, y2, z1, z2):
    """砲塔後部のかご"""
    for y in (y1, y2):
        t.box(-x, y, z2 - .05, x, y + .05, z2, "gunmetal")
        for s in t.sides():
            t.box(s * (x - .05), y, z1, s * x, y + .05, z2, "gunmetal")
    for i in range(5):
        px = -x + .02 + (2 * x - .08) * i / 4
        t.box(px, y1, z2 - .045, px + .04, y2, z2 - .005, "gunmetal")
    t.box(-x * .8, y1, z1 + .02, -x * .15, y2 - .02, z2 - .08, "canvas")


def drum(h, z, y, x1, x2, r, mat):
    h.cyl((x1, y, z), (x2, y, z), r, mat)
    for f in (.2, .8):
        x = x1 + (x2 - x1) * f
        h.cyl((x - .03, y, z), (x + .03, y, z), r * 1.07, "gunmetal")


def whip(t, c, x, z, y1):
    """アンテナ。先端を全高に合わせる"""
    antenna(t, x, y1, z, c["dims"][2] - c["deck"])


def result(h, t, b):
    return {"hull": h, "turret": t, "barrel": b}


# ---------------------------------------------------------------- 主力戦車
def m1a2():
    c, M = CFG["m1a2"], "camo_desert"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 7, "sand", inset=.12)
    hull(h, c, M, .92, -1.9)
    fenders(h, c, M)
    skirts(h, c, M, 7, .55, 1.2)
    lamps(h, c, 1.22, zoff=.5)
    hatch(h, 0, d - .03, -2.05, .28, M)                                       # 中央の操縦手ハッチ
    for x in (-.18, .02, .22):
        h.box(x - .07, d, -2.45, x + .03, d + .08, -2.35, "glass")
    grille(h, c, 1.45, 2.0, 3.75, M)
    h.box(-.95, .75, rear - .06, .95, 1.36, rear + .1, "gunmetal", decal="grille")  # ガスタービン排気口
    for s in h.sides():
        h.box(s * 1.05, .9, rear - .02, s * 1.6, 1.3, rear + .05, M, decal="vents")
    plan(t, [(-1.75, .55), (-1.0, 1.55), (.9, 1.55), (1.55, 1.4)], .06, .66, M, decal="panel", decal_faces="u")
    t.box(-1.2, .1, 1.55, 1.2, .6, 2.05, M, decal="vents")                    # バスル
    t.cyl((0, 0, 0), (0, .07, 0), 1.2, "gunmetal")
    rack(t, 1.38, .18, .55, 1.5, 2.45)
    for s in t.sides():
        smoke(t, s * 1.58, .48, -.75, s, 4)
        t.box(s * 1.55, .12, .2, s * 1.72, .45, 1.2, M, decal="rivets", decal_faces="ew")
    sight(t, .7, .66, -.75, .55, .3, M, d=.6)                                 # 砲手照準器の箱
    pano(t, -.72, .66, -.72, .62, M)                                          # 車長用熱線照準器(左前)
    cupola(t, .62, .66, .35, .38, M)
    mg(t, .62, 1.12, .15)
    hatch(t, -.6, .66, .4, .32, M)
    mg(t, -.95, .98, .4)
    t.cyl((0, .66, 1.3), (0, 1.02, 1.3), .05, "steel")                        # 横風センサー
    whip(t, c, -1.1, 1.4, .66)
    whip(t, c, 1.1, 1.4, .66)
    return result(h, t, cannon(c, "sand", mw=1.0, mh=.48, evac=.52, sleeve=(.22, .75), mantlet_mat=M))


def leopard2():
    c, M = CFG["leopard2"], "camo"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 7, "olive", inset=.12)
    hull(h, c, M, 1.02, -2.45)
    fenders(h, c, M)
    skirts(h, c, M, 3, .48, 1.3, z2=-.55, th=.11, gap=.05)                    # 前半の重装甲スカート
    skirts(h, c, M, 6, .66, 1.2, z1=-.55, decal=None)
    lamps(h, c, 1.27, zoff=.55)
    hatch(h, .65, d - .02, -1.95, .28, M)
    for s in h.sides():                                                       # 後部の円形冷却ファン
        h.cyl((s * .72, d - .02, 2.75), (s * .72, d + .06, 2.75), .55, "gunmetal")
        h.cyl((s * .72, d + .05, 2.75), (s * .72, d + .075, 2.75), .42, "black")
        for a in (0, 90):
            h.box(s * .72 - .43, d + .07, 2.71, s * .72 + .43, d + .1, 2.79, "olive_dark", rot=(0, a, 0))
        h.box(s * .5, .8, rear - .02, s * 1.55, 1.35, rear + .06, "olive_dark", decal="grille")
    t.cyl((0, 0, 0), (0, .07, 0), 1.2, "gunmetal")
    t.box(-1.25, .06, -.95, 1.25, .72, 1.45, M, decal="panel", decal_faces="u")
    for s in t.sides():                                                       # 矢じり形の増加装甲
        t.beam((s * .34, .39, -1.93), (s * 1.34, .39, -.72), .34, .6, M, decal="rivets", decal_faces="ew")
        t.beam((s * .42, .38, -1.45), (s * 1.05, .38, -.75), .55, .54, M)
        t.box(s * 1.25, .08, -.75, s * 1.55, .68, 1.1, M, decal="panel", decal_faces="ew")
        smoke(t, s * 1.6, .48, .95, s, 4)
    t.box(-1.3, .1, 1.45, 1.3, .66, 2.2, M, decal="vents")                    # 大型バスル
    rack(t, 1.3, .16, .56, 2.15, 2.55)
    sight(t, .55, .72, -.7, .42, .2, M, d=.4)                                 # EMES 照準器
    pano(t, .38, .72, .08, .62, M)                                            # PERI
    cupola(t, .68, .72, .6, .34, M)
    hatch(t, -.62, .72, .45, .32, M)
    rws(t, -.62, .72, -.25, M)
    whip(t, c, -1.1, 1.85, .66)
    whip(t, c, 1.1, 1.85, .66)
    return result(h, t, cannon(c, "olive", mw=.62, mh=.56, evac=.5, sleeve=(.2, .32, .72)))


def type10():
    c, M = CFG["type10"], "camo"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 5, "olive", tw=.55, rr=.42)
    hull(h, c, M, .86, -1.95)
    fenders(h, c, M, 1.04)
    skirts(h, c, M, 5, .72, 1.18, decal="rivets")
    for s in h.sides():                                                       # 下端のゴムスカート
        h.box(s * 1.55, .55, -2.9, s * 1.6, .74, 3.2, "rubber", decal="ribs", decal_faces="ew")
    lamps(h, c, 1.16, zoff=.45)
    hatch(h, 0, d - .02, -1.7, .26, M)
    grille(h, c, 1.2, 1.85, 3.2, M)
    h.box(-1.0, .7, rear - .02, -.3, 1.2, rear + .06, "olive_dark", decal="grille")
    h.box(.5, .8, rear - .02, 1.2, 1.1, rear + .06, "gunmetal", decal="vents")
    t.cyl((0, 0, 0), (0, .07, 0), 1.05, "gunmetal")
    plan(t, [(-1.55, .5), (-.95, 1.36), (.2, 1.42), (1.45, 1.42)], .06, .66, M)
    t.box(-1.2, .1, 1.45, 1.2, .62, 2.05, M, decal="vents")
    for s in t.sides():                                                       # 側面のモジュール装甲
        for i in range(3):
            z = -.85 + i * .62
            t.box(s * 1.4, .12, z, s * 1.56, .62, z + .58, M, decal="rivets", decal_faces="ew")
        smoke(t, s * 1.4, .6, 1.2, s, 3)
        t.box(s * .95, .66, -.95, s * 1.15, .8, -.75, "black")                # レーザー検知器
        t.box(s * .99, .7, -.98, s * 1.11, .77, -.94, "lens_red", glow=True)
    sight(t, .58, .66, -.68, .46, .34, M, d=.5)
    pano(t, -.55, .66, .0, .66, M)
    cupola(t, -.55, .66, .65, .32, M)
    hatch(t, .55, .66, .5, .3, M)
    mg(t, .55, 1.04, .05)
    t.cyl((0, .66, 1.25), (0, .95, 1.25), .04, "steel")
    whip(t, c, -1.1, 1.75, .62)
    whip(t, c, 1.1, 1.75, .62)
    return result(h, t, cannon(c, "olive", mw=.7, mh=.44, r=.105, evac=.48, sleeve=(.25, .72)))


def _soviet_hull(h, c, M, hub):
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 6, hub, rr=.4, top=1.04)
    hull(h, c, M, .84, -2.1, sponson=.98)
    fenders(h, c, M, 1.03)
    lamps(h, c, 1.12, zoff=.5)
    hatch(h, 0, d - .02, -1.9, .24, M)
    grille(h, c, 1.25, 1.75, 3.15, M)
    for i in range(3):                                                        # 前面の爆発反応装甲(くの字)
        for s in h.sides():
            y, z = .9 + i * .105, c["nose"] + .28 + i * .36
            h.box(s * .03, y, z, s * .82, y + .09, z + .32, M, rot=(16, -s * 12, 0), decal="rivets", decal_faces="u")
    for s in h.sides():
        h.box(s * 1.18, d - .02, -1.4, s * 1.75, d + .16, .1, M, decal="panel")   # 雑具箱兼燃料槽
        h.box(s * 1.18, d - .02, .3, s * 1.75, d + .12, 1.5, "olive_dark", decal="ribs")


def t90m():
    c, M = CFG["t90m"], "camo"
    h, t = Model(), Model()
    rear, w = c["rear"], c["dims"][1] / 2
    _soviet_hull(h, c, M, "olive")
    skirts(h, c, M, 3, .55, 1.16, z2=-.2, th=.11, gap=.04)
    skirts(h, c, M, 4, .66, 1.12, z1=-.2, decal=None)
    for y in (.62, .82, 1.02, 1.22):                                          # 後部の格子装甲
        h.box(-1.2, y, rear + .28, 1.2, y + .05, rear + .35, "gunmetal")
    for x in (-1.2, -.6, 0, .55, 1.15):
        h.box(x, .6, rear + .29, x + .05, 1.27, rear + .34, "gunmetal")
    for s in h.sides():
        h.box(s * 1.0, 1.0, rear - .05, s * 1.06, 1.06, rear + .32, "gunmetal")
    drum(h, rear + .1, .95, -.95, .95, .15, "wood")                           # 脱出用丸太
    t.cyl((0, 0, 0), (0, .07, 0), 1.1, "gunmetal")
    plan(t, [(-1.5, .42), (-.9, 1.2), (.3, 1.3), (1.1, 1.0)], .06, .6, M)
    t.box(-1.15, .12, 1.05, 1.15, .62, 2.05, M, decal="panel")                # 箱形の後部弾薬庫
    for s in t.sides():
        for i in range(3):                                                    # レリクト反応装甲
            f = i / 3
            t.box(s * (.32 + f * .9), .13, -1.66 + f * .8, s * (.62 + f * .9), .57, -1.4 + f * .8, M,
                  rot=(-12, -s * 40, 0), decal="rivets", decal_faces="nu")
        t.box(s * 1.26, .1, -.55, s * 1.52, .5, .5, M, decal="panel", decal_faces="ew")
        smoke(t, s * 1.4, .58, .65, s, 4)
        for y in (.15, .35, .55):                                             # 後部の格子
            t.box(s * 1.28, y, 1.1, s * 1.32, y + .04, 2.3, "gunmetal")
    for y in (.15, .35, .55):
        t.box(-1.32, y, 2.26, 1.32, y + .04, 2.3, "gunmetal")
    for x in (-1.32, -.7, -.02, .66, 1.28):
        t.box(x, .15, 2.265, x + .04, .59, 2.295, "gunmetal")
    for s in t.sides():
        t.box(s * 1.1, .3, 1.9, s * 1.3, .34, 1.94, "gunmetal")
    sight(t, -.55, .6, -.62, .42, .34, M, d=.46)                              # 砲手照準器
    pano(t, .2, .6, .55, .56, M)
    cupola(t, .55, .6, .25, .32, M)
    hatch(t, -.55, .6, .2, .3, M)
    rws(t, .72, .66, -.1, M)
    t.cyl((-.2, .6, .9), (-.2, .92, .9), .04, "steel")
    whip(t, c, -.95, 1.6, .6)
    return result(h, t, cannon(c, "olive", mw=.5, mh=.4, r=.11, evac=.46, sleeve=(.22, .34, .62, .76)))


def t72b3():
    c, M = CFG["t72b3"], "olive"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    _soviet_hull(h, c, M, "olive_dark")
    skirts(h, c, M, 3, .62, 1.14, z2=-.6, th=.11, gap=.05)                    # 前部の反応装甲
    skirts(h, c, "rubber", 6, .68, 1.1, z1=-.6, decal="ribs")
    for s in h.sides():                                                       # 後部の燃料ドラム2本
        drum(h, rear + .24, 1.18, s * .08, s * 1.12, .31, "olive_dark")
        h.box(s * .5, .9, rear - .05, s * .58, .98, rear + .3, "gunmetal")
    drum(h, rear + .02, .7, -1.15, 1.15, .13, "wood")
    t.cyl((0, 0, 0), (0, .07, 0), 1.1, "gunmetal")
    t.cyl((0, .05, .05), (0, .34, .05), 1.28, M)                              # 丸い鋳造砲塔
    t.cyl((0, .33, .08), (0, .49, .08), 1.1, M)
    t.cyl((0, .48, .1), (0, .6, .1), .86, M)
    for s in t.sides():                                                       # くさび形の反応装甲
        for x, z, a in ((.36, -1.3, 14), (.72, -1.1, 34), (1.04, -.78, 52)):
            t.box(s * x - .19, .1, z - .16, s * x + .19, .3, z + .16, M, rot=(22, -s * a, 0), decal="rivets", decal_faces="nu")
            t.box(s * x - .19, .3, z - .12, s * x + .19, .5, z + .2, M, rot=(-24, -s * a, 0), decal="rivets", decal_faces="nu")
        smoke(t, s * 1.27, .45, .05, s, 4 if s < 0 else 3)
    t.box(-.95, .12, 1.0, .95, .46, 1.6, "olive_dark", decal="ribs")          # 雑具箱
    t.cyl((-.9, .34, 1.75), (.9, .34, 1.75), .14, "olive_dark")               # 潜水渡渉筒
    for x in (-.65, .6):
        t.box(x, .3, 1.55, x + .07, .38, 1.72, "gunmetal")
    sight(t, -.52, .55, -.55, .4, .36, "olive_dark", d=.42)                   # ソスナU
    t.cyl((.48, .42, -1.0), (.48, .42, -1.22), .17, "gunmetal")               # 赤外線投光器
    t.cyl((.48, .42, -1.22), (.48, .42, -1.245), .13, "lens_red")
    cupola(t, .5, .6, .25, .34, M)
    mg(t, .5, 1.04, -.05)
    hatch(t, -.5, .6, .25, .3, M)
    whip(t, c, -.7, 1.1, .46)
    return result(h, t, cannon(c, "olive", mw=.46, mh=.34, r=.11, evac=.44, sleeve=(.2, .3, .6, .78), mrs=False))


def merkava4():
    c, M = CFG["merkava4"], "tan"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 6, "tan", rr=.43, top=1.12, inset=.12)
    hull(h, c, M, 1.12, -1.35, sponson=1.04)                                  # 前方機関室の長い傾斜
    fenders(h, c, M, 1.1)
    for i in range(7):                                                        # 波形の裾をもつスカート
        z = c["nose"] + .4 + i * 1.02
        skirts(h, c, M, 1, .66, 1.28, z1=z, z2=z + 1.02)
        for s in h.sides():
            h.box(s * 1.78, .52, z + .22, s * 1.86, .68, z + .78, M)
    lamps(h, c, 1.32, zoff=.55)
    h.box(.25, 1.33, -2.95, 1.45, 1.4, -1.85, "olive_dark", rot=(-10, 0, 0), decal="grille", decal_faces="u")  # 右前の吸気口
    hatch(h, -.72, d - .02, -1.15, .28, M)                                    # 左の操縦手
    for s in h.sides():
        h.box(s * .75, d - .02, 2.4, s * 1.7, d + .18, rear - .1, M, decal="panel")
    h.box(-.5, .65, rear - .02, .5, 1.45, rear + .07, "olive_dark", decal="panel")  # 後部乗降扉
    h.box(.3, 1.0, rear + .06, .4, 1.14, rear + .1, "steel")
    for s in h.sides():
        h.box(s * .65, .8, rear - .02, s * 1.6, 1.3, rear + .06, M, decal="vents")
    t.cyl((0, 0, 0), (0, .07, 0), 1.2, "gunmetal")
    plan(t, [(-2.05, .2), (-.85, 1.2), (.3, 1.55), (1.7, 1.45), (2.1, 1.1)], .06, .58, M)
    plan(t, [(-1.25, .3), (-.5, .95), (1.7, 1.15)], .56, .76, M, decal="panel", decal_faces="u")
    for s in t.sides():
        t.box(s * 1.5, .14, .2, s * 1.7, .72, 1.05, "olive_dark", decal="panel")  # トロフィー迎撃装置
        t.box(s * 1.66, .28, .35, s * 1.74, .58, .9, "dark_grey", decal="rivets", decal_faces="ew")
        smoke(t, s * 1.15, .66, -.55, s, 3)
        t.box(s * 1.2, .2, 2.0, s * 1.26, .26, 2.2, "gunmetal")
    t.box(-1.2, .24, 2.15, 1.2, .3, 2.21, "gunmetal")
    for i in range(11):                                                       # 鎖と鉄球のすだれ
        x = -1.15 + i * .2255
        t.box(x, -.06, 2.165, x + .025, .25, 2.19, "gunmetal")
        for a in (0, 45):
            t.box(x - .045, -.15, 2.12, x + .07, -.035, 2.235, "steel", rot=(0, a, 0))
    sight(t, .62, .76, -.35, .46, .26, M, d=.42)
    pano(t, -.55, .76, .1, .58, M)
    cupola(t, -.62, .76, .75, .34, M)
    hatch(t, .65, .76, .7, .3, M)
    mg(t, .65, 1.14, .4)
    mg(t, -.1, .97, -.55)                                                     # 砲の上の12.7mm
    whip(t, c, -1.0, 1.7, .72)
    whip(t, c, 1.0, 1.7, .72)
    return result(h, t, cannon(c, "tan", mw=.6, mh=.44, evac=.48, sleeve=(.2, .66, .8)))


def k2():
    c, M = CFG["k2"], "camo_digital"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 6, "olive", rr=.43)
    hull(h, c, M, .9, -2.0)
    fenders(h, c, M)
    skirts(h, c, M, 3, .6, 1.22, z2=-.85, th=.12, gap=.06)                    # 前部の反応装甲ブロック
    skirts(h, c, M, 4, .7, 1.2, z1=-.85)
    lamps(h, c, 1.2, zoff=.45)
    hatch(h, -.5, d - .02, -1.75, .27, M)
    for i in range(3):
        for s in h.sides():
            h.box(s * .06, 1.02 + i * .11, -3.1 + i * .34, s * .85, 1.08 + i * .11, -2.8 + i * .34, M, rot=(18, 0, 0))
    grille(h, c, 1.35, 1.9, 3.45, M)
    for s in h.sides():
        h.box(s * .35, .72, rear - .02, s * 1.45, 1.28, rear + .07, "olive_dark", decal="grille")
    t.cyl((0, 0, 0), (0, .07, 0), 1.15, "gunmetal")
    plan(t, [(-1.75, .48), (-1.05, 1.3), (.6, 1.42), (1.3, 1.3)], .06, .5, M)
    plan(t, [(-1.3, .42), (-.7, 1.05), (1.3, 1.1)], .48, .68, M, decal="panel", decal_faces="u")
    t.box(-1.22, .08, 1.3, 1.22, .64, 2.35, M, decal="vents")                 # 自動装填装置の張り出し
    for s in t.sides():
        t.box(s * .64, .15, -1.62, s * 1.02, .44, -1.55, "dark_grey", rot=(0, -s * 50, 0))  # ミリ波レーダー
        t.box(s * 1.3, .1, -.25, s * 1.6, .55, .55, M, decal="panel", decal_faces="ew")     # 発煙弾の箱
        for i in range(3):
            t.box(s * 1.58, .34, -.15 + i * .24, s * 1.68, .5, .02 + i * .24, "black", rot=(0, 0, s * 25))
        t.box(s * 1.28, .1, .7, s * 1.45, .5, 2.1, M, decal="rivets", decal_faces="ew")
    sight(t, .6, .68, -.6, .44, .3, M, d=.46)
    pano(t, -.4, .68, .25, .68, M)
    cupola(t, -.62, .68, .8, .3, M)
    hatch(t, .6, .68, .4, .3, M)
    mg(t, .6, 1.06, .05)
    t.cyl((.1, .68, 1.6), (.1, .95, 1.6), .04, "steel")
    whip(t, c, -1.05, 2.1, .62)
    whip(t, c, 1.05, 2.1, .62)
    return result(h, t, cannon(c, "olive", mw=.66, mh=.46, evac=.5, sleeve=(.18, .3, .68, .82)))


def challenger2():
    c, M = CFG["challenger2"], "camo"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 6, "olive_dark", rr=.43)
    hull(h, c, M, .98, -2.05)
    fenders(h, c, M)
    skirts(h, c, M, 5, .5, 1.22, th=.1, gap=.03, decal="panel")
    lamps(h, c, 1.22, zoff=.5)
    h.box(-1.0, 1.02, -3.55, 1.0, 1.2, -3.0, M, rot=(17, 0, 0), decal="rivets", decal_faces="u")  # 下面増加装甲
    hatch(h, 0, d - .02, -1.85, .28, M)
    grille(h, c, 1.45, 1.9, 3.7, M)
    for s in h.sides():                                                       # 後部の角張った燃料缶
        drum(h, rear + .08, 1.2, s * .15, s * 1.25, .27, "olive_dark")
        h.box(s * .6, .9, rear - .03, s * .7, 1.0, rear + .15, "gunmetal")
    t.cyl((0, 0, 0), (0, .07, 0), 1.2, "gunmetal")
    plan(t, [(-1.72, .5), (-.75, 1.4), (.9, 1.45), (1.7, 1.15)], .06, .56, M)
    plan(t, [(-1.3, .42), (-.5, 1.1), (1.7, 1.1)], .54, .8, M, decal="panel", decal_faces="u")
    t.box(-1.1, .12, 1.65, 1.1, .7, 2.2, M, decal="panel")
    rack(t, 1.28, .14, .6, 1.8, 2.6)
    t.box(-.32, .7, -1.4, .32, .98, -.75, M, decal="panel")                   # 砲の上の熱線照準装置(TOGS)
    t.box(-.24, .74, -1.44, .24, .94, -1.39, "black")
    t.box(-.18, .78, -1.46, .18, .9, -1.43, "lens_green")
    for s in t.sides():
        smoke(t, s * 1.18, .52, -.95, s, 5)
        t.box(s * 1.4, .1, -.1, s * 1.62, .52, 1.3, M, decal="rivets", decal_faces="ew")
    pano(t, .68, .8, .15, .55, M)
    cupola(t, .6, .8, .72, .36, M)
    mg(t, .6, 1.2, .5)
    hatch(t, -.55, .8, .35, .32, M)
    sight(t, -.55, .8, -.3, .34, .22, M)
    whip(t, c, -.95, 1.95, .7)
    whip(t, c, .95, 1.95, .7)
    return result(h, t, cannon(c, "olive", mw=.74, mh=.46, r=.12, evac=.54, sleeve=(.14, .26, .4, .72, .86)))


# ---------------------------------------------------------------- 歩兵戦闘車・装甲兵員輸送車
def auto_gun(c, mat, r, mw, mh, jacket, brake=True):
    """機関砲。jacket=根元の太い部分の長さ"""
    b = Model()
    ml = c["ml"]
    b.box(-mw / 2, -mh / 2, -.2, mw / 2, mh / 2, .3, mat)
    b.cyl((0, 0, -.18), (0, 0, -jacket), r * 2.0, "gunmetal")
    b.cyl((0, 0, -jacket + .04), (0, 0, -ml + .05), r, "gunmetal")
    if brake:
        b.cyl((0, 0, -ml + .2), (0, 0, -ml), r * 1.7, "black")
    b.cyl((mw * .32, -.04, -.18), (mw * .32, -.04, -.55), .035, "black")
    return b


def m2bradley():
    c, M = CFG["m2bradley"], "camo_desert"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 6, "sand", tw=.55, rr=.34, top=1.04)
    hull(h, c, M, 1.22, -1.55, sponson=1.0)
    fenders(h, c, M, 1.08)
    skirts(h, c, M, 6, .66, 1.2)
    for s in h.sides():                                                       # 側面の反応装甲タイル
        for i in range(8):
            z = -2.0 + i * .63
            h.box(s * 1.54, 1.25, z, s * 1.64, 1.84, z + .57, M, decal="rivets", decal_faces="ew")
    lamps(h, c, 1.42, zoff=.45)
    h.box(-1.3, 1.45, -2.9, 1.3, 1.5, -2.35, M, rot=(-22, 0, 0), decal="panel", decal_faces="u")  # 波切板
    h.box(.2, d - .03, -1.45, 1.3, d + .04, -.55, "olive_dark", decal="grille", decal_faces="u")  # 右前の機関室
    hatch(h, -.85, d - .02, -1.15, .28, M)
    h.box(-.95, .6, rear - .02, .95, 1.82, rear + .05, M, decal="panel")      # 後部ランプ
    h.box(-.3, .8, rear + .04, .3, 1.55, rear + .07, "olive_dark", decal="rivets")
    hatch(h, 0, d - .02, 2.2, .5, M)
    t.cyl((0, 0, 0), (0, .06, 0), .95, "gunmetal")
    plan(t, [(-1.0, .5), (-.55, .9), (.8, .95), (1.15, .75)], .04, .64, M, decal="panel", decal_faces="u")
    rack(t, .8, .12, .5, 1.1, 1.55)
    t.box(-1.38, .12, -.7, -.93, .62, .65, M, decal="panel")                  # 左のTOW2連装発射機
    for x in (-1.265, -1.045):
        t.cyl((x, .37, -.73), (x, .37, -.69), .095, "black")
    sight(t, .5, .64, -.45, .38, .32, M, d=.42)
    pano(t, -.5, .64, -.2, .42, M)
    cupola(t, .42, .64, .3, .32, M)
    hatch(t, -.42, .64, .45, .26, M)
    for s in t.sides():
        smoke(t, s * .72, .58, -.82, s, 2)
    whip(t, c, -.7, .9, .62)
    whip(t, c, .7, .9, .62)
    return result(h, t, auto_gun(c, M, .055, .62, .34, .9))


def bmp2():
    c, M = CFG["bmp2"], "camo"
    h, t = Model(), Model()
    d, rear = c["deck"], c["rear"]
    tracks(h, c, 6, "olive", tw=.45, rr=.33, top=.98, inset=.08)
    hull(h, c, M, .92, -.9, sponson=.94)                                      # 舟形の長い機首
    fenders(h, c, M, 1.0)
    for i in range(4):                                                        # 前面の波形リブ
        z = c["nose"] + .55 + i * .46
        y = .92 + (d - .97) * (z - c["nose"]) / (-.9 - c["nose"])
        h.box(-1.2, y + .03, z, 1.2, y + .08, z + .08, M)
    skirts(h, c, M, 6, .78, 1.08, z1=-2.6, decal="ribs")
    lamps(h, c, 1.2, zoff=.6)
    hatch(h, -.7, d - .08, -.8, .25, M)
    hatch(h, -.7, d - .02, -.15, .25, M)
    for s in h.sides():
        h.box(s * .08, .55, rear - .15, s * .95, 1.3, rear + .1, "olive_dark", decal="panel")  # 燃料槽を兼ねる後扉
        h.box(s * .45, .95, rear + .09, s * .58, 1.05, rear + .12, "steel")
        for i in range(3):                                                    # 銃眼と視察口
            z = .8 + i * .65
            h.cyl((s * 1.48, 1.17, z), (s * 1.53, 1.17, z), .075, "black")
            h.box(s * 1.2, d, z - .08, s * 1.36, d + .07, z + .08, "glass")
        hatch(h, s * .55, d - .02, 1.9, .34, M)
    t.cyl((0, 0, 0), (0, .12, 0), 1.0, M)                                     # 低い円錐砲塔
    t.cyl((0, .11, 0), (0, .3, 0), .86, M)
    t.cyl((0, .29, 0), (0, .46, .02), .7, M)
    cupola(t, .3, .46, .18, .27, M)
    hatch(t, -.33, .46, .15, .24, M)
    sight(t, -.38, .42, -.45, .3, .24, M, d=.3)
    t.box(-.08, .46, .28, .08, .62, .44, "gunmetal")                          # 砲塔上のコンクールス
    t.cyl((0, .73, -.45), (0, .73, .85), .11, "olive_dark")
    for z in (-.45, .8):
        t.cyl((0, .73, z), (0, .73, z + .07), .135, "olive")
    t.box(-.05, .6, .25, .05, .66, .45, "gunmetal")
    for s in t.sides():
        smoke(t, s * .8, .28, .15, s, 3)
    t.cyl((.62, .34, -.5), (.62, .34, -.68), .1, "gunmetal")                  # 投光器
    t.cyl((.62, .34, -.68), (.62, .34, -.7), .08, "lens_red")
    whip(t, c, -.55, .65, .3)
    return result(h, t, auto_gun(c, M, .05, .36, .24, 1.0))


def puma():
    c, M = CFG["puma"], "camo"
    h, t = Model(), Model()
    d, rear, w = c["deck"], c["rear"], c["dims"][1] / 2
    tracks(h, c, 6, "olive_dark", tw=.55, rr=.4, top=1.08, inset=.2)
    hull(h, c, M, 1.15, -1.75, inner=1.05)
    fenders(h, c, M, 1.1)
    z = c["nose"] + .55
    for i, L in enumerate((1.25, 1.15, 1.15, 1.15, 1.15, .8)):                # 分厚いモジュール式側面装甲
        for s in h.sides():
            y2 = 1.55 if i == 0 else d - .03
            h.box(s * (w - .24), .62, z, s * w, y2, z + L - .06, M, decal="panel", decal_faces="ew")
            h.box(s * (w - .2), .52, z + .1, s * (w - .08), .64, z + L - .16, "rubber")
        z += L
    lamps(h, c, 1.42, zoff=.5)
    hatch(h, -.75, d - .02, -1.35, .28, M)
    h.box(.25, d - .03, -1.65, 1.4, d + .04, -.6, "olive_dark", decal="grille", decal_faces="u")
    h.box(-.8, .65, rear - .02, .8, 1.85, rear + .08, M, decal="panel")       # 後部ランプ
    for s in h.sides():
        h.box(s * .95, 1.0, rear - .02, s * 1.55, 1.8, rear + .1, "olive_dark", decal="vents")
        hatch(h, s * .55, d - .02, 2.5, .34, M)
    t.cyl((0, 0, 0), (0, .12, 0), .85, "gunmetal")                            # 無人砲塔
    plan(t, [(-1.05, .34), (-.55, .66), (.7, .72), (1.45, .55)], .1, .74, M, decal="panel", decal_faces="u")
    t.box(-1.18, .2, -.55, -.7, .68, .6, M, decal="panel")                    # 左のMELLS発射機
    for x in (-1.06, -.84):
        t.cyl((x, .44, -.58), (x, .44, -.54), .09, "black")
    sight(t, -.35, .74, -.45, .34, .3, M, d=.4)
    pano(t, .2, .74, .25, .76, M)                                             # 車長用全周照準器
    rws(t, -.3, .74, .55, M)
    for s in t.sides():
        smoke(t, s * .66, .62, .85, s, 3)
    t.box(.72, .14, -.15, .9, .6, .9, M, decal="rivets", decal_faces="e")
    whip(t, c, .4, 1.2, .72)
    return result(h, t, auto_gun(c, M, .065, .5, .38, 1.25, brake=True))


def m113():
    c, M = CFG["m113"], "olive"
    h, t, b = Model(), Model(), Model()
    d, rear, nose, w = c["deck"], c["rear"], c["nose"], c["dims"][1] / 2
    tracks(h, c, 5, "olive_dark", tw=.4, rr=.3, top=.86, inset=.02)
    hull(h, c, M, 1.22, -1.4, inner=w - .46, sponson=.9)                      # 箱形のアルミ車体
    skirts(h, c, "rubber", 4, .76, .95, decal=None, th=.04, gap=.0)
    h.box(-w + .14, 1.3, -2.22, w - .14, 1.36, -1.72, "olive_dark", rot=(-44, 0, 0), decal="ribs", decal_faces="u")  # 波切板
    headlights(h, .95, 1.22, nose + .28)
    taillights(h, .98, 1.55, rear)
    h.box(.15, d - .03, -1.3, 1.15, d + .04, -.45, "olive_dark", decal="grille", decal_faces="u")  # 右前の機関室
    hatch(h, -.72, d - .01, -.95, .27, M)
    for x in (-.92, -.72, -.52):
        h.box(x - .06, d, -1.33, x + .06, d + .08, -1.25, "glass")
    hatch(h, 0, d - .01, 1.5, .6, M)                                          # 荷室の大型ハッチ
    h.box(-.9, .5, rear - .02, .9, 1.72, rear + .07, M, decal="panel")        # 後部ランプ
    h.box(.2, .75, rear + .06, .7, 1.5, rear + .09, "olive_dark", decal="rivets")
    for s in h.sides():
        h.box(s * (w - .1), 1.35, .2, s * (w - .04), 1.65, 1.5, "olive_dark", decal="ribs")   # 携行缶と荷物
        h.box(s * 1.0, 1.72, 2.36, s * 1.1, 1.84, 2.45, "gunmetal")
    h.box(w - .14, 1.3, -1.2, w - .02, 1.5, -.5, "gunmetal", decal="vents")   # 排気
    antenna(h, -1.05, d, 1.9, c["dims"][2])
    t.cyl((0, 0, 0), (0, .14, 0), .52, M)                                     # 車長キューポラ
    t.cyl((0, .13, 0), (0, .17, 0), .36, "black")
    for s in t.sides():
        t.box(s * .1, .12, -.46, s * .48, .52, -.4, M, rot=(0, -s * 15, 0))   # 防盾
        t.box(s * .44, .12, -.4, s * .5, .42, .15, M)
    t.box(-.07, .1, -.3, .07, .25, -.12, "gunmetal")
    b.box(-.09, -.09, -.2, .09, .1, .34, "gunmetal")                          # M2重機関銃
    b.cyl((0, 0, -.18), (0, 0, -.62), .048, "gunmetal", decal="holes")
    b.cyl((0, 0, -.6), (0, 0, -c["ml"]), .028, "black")
    b.box(-.29, -.18, -.12, -.09, .04, .14, "olive_dark")
    for s in b.sides():
        b.cyl((s * .05, 0, .34), (s * .05, 0, .46), .02, "black")
    return {"hull": h, "ring": t, "gun": b}


BUILD = {f.__name__: f for f in (m1a2, leopard2, type10, t90m, t72b3, merkava4, k2, challenger2,
                                 m2bradley, bmp2, puma, m113)}
