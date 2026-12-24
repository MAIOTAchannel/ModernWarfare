"""装輪車両。三面図 → 本体 の順で作る。"""
from models.ground_vehicles import antenna, glacis, hatch, headlights, smoke, taillights, tools
from mwkit import Model

BLUEPRINTS = {
    "stryker": [
        ("車体", -1.3, .55, -3.5, 1.3, 2.25, 3.5), ("車輪", -1.38, 0, -2.93, 1.38, 1.16, 2.58),
        ("銃塔", -.45, 2.25, -.1, .45, 2.95, .9), ("機銃", -.06, 2.74, -1.0, .06, 2.86, .5),
        ("アンテナ", -1.0, 2.25, 2.7, -.95, 3.2, 2.75)],
    "btr82a": [
        ("車体", -1.3, .6, -3.85, 1.3, 1.9, 3.85), ("車輪", -1.45, 0, -3.22, 1.45, 1.24, 2.77),
        ("砲塔", -.7, 1.9, -1.2, .7, 2.6, .2), ("30mm砲", -.06, 2.16, -3.2, .06, 2.28, -1.0),
        ("アンテナ", -.9, 1.9, 1.8, -.85, 3.0, 1.85)],
    "type96": [
        ("車体", -1.15, .55, -3.45, 1.15, 2.08, 3.45), ("車輪", -1.24, 0, -2.82, 1.24, 1.04, 2.77),
        ("銃架", .2, 2.08, -1.0, .7, 2.6, -.4), ("擲弾銃", .4, 2.36, -1.5, .5, 2.48, -.5),
        ("アンテナ", -.9, 2.08, 2.6, -.85, 2.8, 2.65)],
    "humvee": [
        ("車体", -1.08, .55, -2.4, 1.08, 1.86, 2.4), ("車輪", -1.15, 0, -2.03, 1.15, .96, 2.03),
        ("銃塔", -.55, 1.86, -.3, .55, 2.45, .8), ("機銃", -.06, 2.2, -1.1, .06, 2.32, .5),
        ("アンテナ", -.9, 1.86, 1.8, -.85, 2.6, 1.85)],
    "mrap": [
        ("車体", -1.22, .6, -3.1, 1.22, 2.72, 3.1), ("車輪", -1.31, 0, -2.72, 1.31, 1.24, 2.62),
        ("銃塔", -.45, 2.72, .2, .45, 3.25, 1.2), ("機銃", -.06, 3.08, -.55, .06, 3.2, 1.0),
        ("アンテナ", -1.0, 2.72, 2.5, -.95, 3.4, 2.55)],
    "technical": [
        ("車体", -.92, .4, -2.65, .92, 1.1, 2.65), ("キャビン", -.86, 1.1, -1.05, .86, 1.85, .5),
        ("車輪", -1.0, 0, -2.07, 1.0, .84, 2.02), ("重機関銃", -.07, 1.9, .0, .07, 2.05, 2.0),
        ("アンテナ", -.8, 1.1, .4, -.75, 2.5, .45)],
    "rocket_technical": [
        ("車体", -.92, .4, -2.7, .92, 1.15, 2.7), ("キャビン", -.86, 1.15, -1.25, .86, 1.95, .1),
        ("車輪", -1.0, 0, -2.17, 1.0, .84, 2.12), ("12連装", -.42, 1.45, .8, .42, 2.05, 2.45),
        ("アンテナ", -.8, 1.15, .0, -.75, 2.6, .05)],
    "himars": [
        ("運転室", -1.2, 1.0, -3.5, 1.2, 2.85, -1.45), ("車台", -1.1, .7, -1.45, 1.1, 1.5, 3.5),
        ("車輪", -1.26, 0, -3.12, 1.26, 1.24, 3.02), ("発射機", -1.15, 2.0, -.25, 1.15, 3.1, 3.45),
        ("アンテナ", -1.05, 2.85, -1.7, -1.0, 3.2, -1.65)],
    "caesar": [
        ("運転室", -1.25, .9, -3.8, 1.25, 2.85, -1.7), ("車台", -1.3, .7, -1.7, 1.3, 1.6, 3.7),
        ("車輪", -1.4, 0, -3.35, 1.4, 1.3, 3.05), ("155mm砲", -.18, 2.95, -5.6, .18, 3.35, 3.2),
        ("駐鋤", -1.35, .1, 3.7, 1.35, 1.1, 4.4), ("アンテナ", -1.1, 2.85, -1.9, -1.05, 3.7, -1.85)],
    "pantsir": [
        ("運転室", -1.3, .9, -4.3, 1.3, 2.7, -2.2), ("車台", -1.3, .7, -2.2, 1.3, 1.65, 4.3),
        ("車輪", -1.5, 0, -3.95, 1.5, 1.3, 3.85), ("砲塔", -.7, 1.65, .5, .7, 3.2, 2.7),
        ("ミサイル(左)", -1.45, 2.3, .2, -1.0, 3.0, 2.8), ("ミサイル(右)", 1.0, 2.3, .2, 1.45, 3.0, 2.8),
        ("捜索レーダー", -.8, 3.2, 1.9, .8, 4.4, 2.4)],
    "sam_truck": [
        ("運転室", -1.3, .9, -4.4, 1.3, 2.75, -2.4), ("車台", -1.3, .75, -2.4, 1.3, 1.55, 4.4),
        ("車輪", -1.5, 0, -3.95, 1.5, 1.3, 3.85), ("発射箱", -1.1, 2.15, -.1, 1.1, 3.85, 4.4),
        ("通信マスト", -1.2, 1.55, -2.2, -1.15, 4.0, -2.15)],
    "buggy": [
        ("車台", -.7, .35, -2.1, .7, 1.0, 2.1), ("車輪", -1.05, 0, -1.93, 1.05, .96, 1.93),
        ("ロールケージ", -.8, 1.0, -.6, .8, 1.66, 1.2), ("機銃", -.06, 1.82, -.85, .06, 1.96, .4),
        ("アンテナ", -.7, 1.0, 1.6, -.65, 2.1, 1.65)],
    "recon_bike": [
        ("前輪", -.08, 0, -1.1, .08, .72, -.38), ("後輪", -.08, 0, .38, .08, .72, 1.1),
        ("車体", -.22, .3, -.5, .22, .9, .7), ("ハンドル", -.45, .95, -.55, .45, 1.05, -.4),
        ("風防", -.2, 1.0, -.75, .2, 1.3, -.6), ("荷物箱", -.34, .6, .6, .34, .95, 1.05)],
}


# ---------------------------------------------------------------- 共通部品
def wheels(h, zs, x, r, w, hub="olive_dark", bolts=True):
    """左右の車輪と車軸。x=車輪中心"""
    for z in zs:
        h.cyl((-x, r, z), (x, r, z), r * .13, "gunmetal")
        for s in h.sides():
            h.wheel(s * x, r, z, r, w, hub=hub)
            if bolts:
                for dy, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    bx, by, bz = s * (x + w * .58), r + dy * r * .38, z + dz * r * .38
                    h.box(bx - .015, by - .03, bz - .03, bx + .015, by + .03, bz + .03, "steel")


def arch(h, x1, x2, z, r, mat, t=.07):
    """台形の泥除け。x1..x2 の幅で車輪の上を覆う"""
    y = 2 * r + .1
    for s in h.sides():
        h.box(s * x1, y - t, z - r * .65, s * x2, y, z + r * .65, mat)
        xm = s * (x1 + x2) / 2
        for d in (-1, 1):
            h.beam((xm, y - t / 2, z + d * r * .62), (xm, r + r * .55, z + d * r * 1.12), abs(x2 - x1), t, mat)


def mirrors(h, x, y, z):
    for s in h.sides():
        h.beam((s * (x - .14), y, z + .03), (s * x, y + .05, z), .04, .04, "gunmetal")
        h.box(s * (x - .05), y - .2, z - .04, s * (x + .05), y + .18, z + .04, "black")


def doors(h, x, y1, y2, z1, z2, mat, win=True):
    """側面扉。x=車体側面"""
    ym = y1 + (y2 - y1) * .56
    for s in h.sides():
        h.box(s * (x - .02), y1, z1, s * (x + .025), y2, z2, mat, decal="rivets", decal_faces="ew")
        if win:
            h.box(s * x, ym, z1 + .1, s * (x + .045), y2 - .1, z2 - .1, "glass")
        h.box(s * (x + .02), ym - .14, z2 - .24, s * (x + .06), ym - .08, z2 - .1, "steel")
        for y in (y1 + .1, ym - .05):
            h.box(s * (x + .015), y, z1 - .03, s * (x + .05), y + .1, z1 + .04, "gunmetal")


def bumper(h, x, y, z, front=True):
    d = -1 if front else 1
    h.box(-x, y - .13, z - d * .2, x, y + .1, z, "gunmetal")
    for s in h.sides():
        h.box(s * (x * .55 - .06), y - .09, z - d * .02, s * (x * .55 + .06), y + .05, z + d * .08, "steel")


def jerry(h, x, y, z, mat="olive_dark"):
    h.box(x - .09, y, z - .17, x + .09, y + .45, z + .17, mat, decal="panel")
    h.box(x - .04, y + .45, z - .11, x + .04, y + .5, z + .11, "gunmetal")


def hmg_gun(belt=True, shield=False):
    """12.7mm 重機関銃。原点=銃耳、銃口 z=-1.2"""
    g = Model()
    g.box(-.08, -.09, -.28, .08, .09, .34, "gunmetal", decal="rivets", decal_faces="ew")
    g.cyl((0, 0, -.26), (0, 0, -.64), .045, "black", decal="holes")
    g.cyl((0, 0, -.62), (0, 0, -1.14), .023, "gunmetal")
    g.cyl((0, 0, -1.1), (0, 0, -1.2), .036, "black")
    for s in g.sides():
        g.box(s * .035, -.07, .32, s * .065, .05, .45, "black")
    g.cyl((-.11, 0, -.2), (.11, 0, -.2), .022, "steel")
    g.box(-.012, .08, -.2, .012, .14, -.16, "black")
    g.box(-.05, .08, .22, .05, .13, .26, "black")
    if belt:
        g.box(-.29, -.13, -.16, -.09, .08, .14, "olive", decal="label", decal_faces="nsw")
        g.box(-.14, .06, -.14, -.02, .11, -.06, "brass", decal="ribs")
    return g


def rws(C, D):
    """遠隔銃塔の旋回部(銃耳は y=.55)"""
    r = Model()
    r.cyl((0, -.01, 0), (0, .12, 0), .45, D)
    r.box(-.25, .1, -.2, .25, .3, .42, C, decal="panel", decal_faces="u")
    for s in r.sides():
        r.box(s * .12, .28, -.2, s * .2, .66, .14, D, decal="rivets", decal_faces="ew")
    r.box(.21, .34, -.3, .45, .68, .1, C, decal="rivets", decal_faces="ew")           # 照準装置
    r.box(.25, .5, -.33, .41, .63, -.29, "lens_blue")
    r.box(.27, .38, -.33, .39, .46, -.29, "lens_red")
    r.box(-.46, .3, -.14, -.21, .56, .22, "olive", decal="label", decal_faces="nsw")  # 弾薬箱
    r.box(-.2, .2, .38, .2, .44, .48, D, decal="vents", decal_faces="s")
    return r


# ---------------------------------------------------------------- ストライカー
def stryker():
    C, D = "tan", "olive_dark"
    h = Model()
    h.box(-.88, .55, -2.95, .88, 1.3, 3.35, "gunmetal")
    h.box(-1.3, 1.16, -2.5, 1.3, 1.75, 3.45, C, decal="panel", decal_faces="ew")
    h.box(-1.2, 1.72, -1.55, 1.2, 2.25, 3.42, C, decal="panel", decal_faces="uews")
    glacis(h, (0, 2.19, -1.52), (0, 1.45, -3.42), 2.4, .12, C, .4)
    h.beam((0, .7, -2.85), (0, 1.36, -3.44), 2.2, .12, C)
    h.box(-1.1, 1.0, -3.05, 1.1, 1.45, -2.45, C)
    wheels(h, (-2.35, -1.07, .72, 2.0), 1.12, .58, .45, hub=C)
    for s in h.sides():
        h.box(s * .9, 1.19, -3.0, s * 1.36, 1.27, 2.7, D)
        for i in range(5):                                                     # 増加装甲板
            z = -1.45 + i * .97
            h.box(s * 1.29, 1.3, z, s * 1.37, 1.74, z + .9, C, decal="rivets", decal_faces="ew")
            h.box(s * 1.2, 1.8, z + .05, s * 1.24, 2.16, z + .85, C, decal="rivets", decal_faces="ew")
        h.box(s * .75, 1.45, -3.0, s * 1.12, 1.62, -2.6, D)
        smoke(h, s * 1.05, 2.33, -1.2, s, 4)
        h.beam((s * .55, 1.1, -3.3), (s * .55, 1.02, -3.5), .1, .14, "steel")
        jerry(h, s * 1.15, 1.75, 3.55 - .15)
    headlights(h, .92, 1.56, -2.98)
    taillights(h, 1.1, 1.4, 3.45)
    h.box(-.85, .75, 3.33, .85, 2.0, 3.43, D, decal="rivets", decal_faces="s")   # 後部ランプ
    h.box(-.35, .95, 3.42, .35, 1.8, 3.5, C, decal="panel")
    h.box(.15, 1.35, 3.49, .25, 1.42, 3.52, "steel")
    hatch(h, -.6, 2.25, -1.05, .34, D)                                         # 操縦手
    for i in range(3):
        h.box(-.85 + i * .18, 2.25, -1.5, -.71 + i * .18, 2.34, -1.4, "glass")
    h.box(.2, 2.23, -1.45, 1.05, 2.29, -.6, D, decal="grille", decal_faces="u")
    h.cyl((.62, 2.22, .1), (.62, 2.42, .1), .36, C)                            # 車長キューポラ
    hatch(h, .62, 2.42, .1, .27, D)
    for x in (-.55, .55):
        h.box(x - .38, 2.23, 1.7, x + .38, 2.29, 3.0, D, decal="panel", decal_faces="u")
    antenna(h, -.98, 2.25, 2.72, 3.2)
    antenna(h, .98, 2.25, 2.72, 3.0)
    return {"hull": h, "ring": rws(C, D), "gun": hmg_gun()}


# ---------------------------------------------------------------- BTR-82A
def btr82a():
    C, D = "camo", "olive_dark"
    h = Model()
    h.box(-.9, .6, -3.1, .9, 1.25, 3.6, D)
    h.box(-1.28, 1.18, -2.6, 1.28, 1.55, 3.6, C, decal="panel", decal_faces="ew")
    h.box(-1.05, 1.5, -2.3, 1.05, 1.9, 3.55, C, decal="panel", decal_faces="uews")
    for s in h.sides():                                                        # 傾斜側面
        h.box(s * 1.0, 1.5, -2.45, s * 1.12, 1.74, 3.55, C, rot=(0, 0, s * 28), at=(s * 1.14, 1.54, 0))
    # 舟形の艇首
    glacis(h, (0, 1.85, -2.25), (0, 1.3, -3.82), 2.1, .12, C, .4)
    h.beam((0, .68, -2.9), (0, 1.28, -3.82), 1.9, .12, C)
    h.box(-.95, .95, -3.3, .95, 1.4, -2.6, C)
    for s in h.sides():
        h.beam((s * .8, 1.3, -3.75), (s * 1.24, 1.38, -2.55), .12, .34, C)
    h.beam((0, 1.5, -3.42), (0, 1.72, -2.86), 1.7, .05, D)                     # 波切り板
    h.box(-.2, 1.2, -3.85, .2, 1.34, -3.74, "gunmetal")
    wheels(h, (-2.6, -1.3, .85, 2.15), 1.2, .62, .44)
    for s in h.sides():
        h.box(s * .95, 1.25, -3.0, s * 1.44, 1.32, 3.4, D)
        h.box(s * 1.25, .65, -.6, s * 1.3, 1.25, .15, C, decal="rivets", decal_faces="ew")   # 側面乗降口
        h.box(s * 1.28, .95, -.1, s * 1.33, 1.02, .05, "steel")
        h.box(s * 1.2, .55, -.65, s * 1.42, .62, .2, "steel", decal="ribs")
        h.cyl((s * 1.02, 1.62, 2.5), (s * 1.02, 1.62, 3.75), .13, "burnt")     # 排気管
        h.box(s * .9, 1.45, 2.45, s * 1.18, 1.8, 2.65, D)
        for i in range(4):
            h.box(s * 1.09, 1.68, -1.4 + i * .9, s * 1.14, 1.76, -1.18 + i * .9, "black")   # 銃眼
    headlights(h, .82, 1.45, -3.22)
    taillights(h, 1.05, 1.35, 3.6)
    h.box(-.75, .75, 3.58, .75, 1.7, 3.68, D, decal="vents", decal_faces="s")
    h.box(-.5, .9, 3.66, .5, 1.3, 3.85, C, decal="rivets", decal_faces="s")    # 水上推進口
    for x in (-.5, .5):
        h.box(x - .35, 1.86, -2.2, x + .35, 1.96, -1.6, C, decal="rivets")
        h.box(x - .22, 1.92, -2.28, x + .22, 2.02, -2.19, "glass")
        hatch(h, x, 1.9, .8, .34, D)
    h.box(-.85, 1.88, 1.6, .85, 1.95, 3.3, D, decal="grille", decal_faces="u")
    h.beam((-1.15, 1.95, -.2), (-1.15, 1.95, 1.5), .14, .14, "wood")           # 丸太
    antenna(h, -.88, 1.9, 1.82, 3.0)
    t = Model()
    t.cyl((0, -.01, 0), (0, .12, 0), .78, "gunmetal")
    t.cyl((0, .1, 0), (0, .55, 0), .72, C, r2=.5)
    t.cyl((0, .54, 0), (0, .62, 0), .48, D)
    for s in t.sides():
        t.box(s * .45, .2, -.55, s * .62, .55, .1, C, decal="rivets", decal_faces="ew")
        smoke(t, s * .62, .42, .2, s, 3)
    t.box(.2, .55, -.3, .52, .88, .1, D)                                       # 照準器
    t.box(.25, .66, -.33, .47, .82, -.29, "lens_blue")
    hatch(t, -.22, .62, .2, .23, C)
    t.box(-.3, .18, .66, .3, .48, .86, D, decal="vents", decal_faces="s")
    b = Model()
    b.box(-.24, -.2, -.15, .24, .2, .25, D, decal="rivets", decal_faces="n")
    b.cyl((0, 0, -.1), (0, 0, -.6), .12, "gunmetal")
    b.cyl((0, 0, -.55), (0, 0, -2.15), .045, "gunmetal")
    b.cyl((0, 0, -.58), (0, 0, -1.2), .075, D)
    for z in (-1.35, -1.55, -1.75):
        b.cyl((0, 0, z), (0, 0, z - .06), .06, "black")
    b.cyl((0, 0, -2.05), (0, 0, -2.2), .07, "black")
    b.cyl((.17, -.02, -.1), (.17, -.02, -.65), .03, "black")
    return {"hull": h, "turret": t, "barrel": b}


# ---------------------------------------------------------------- 96式
def type96():
    C, D = "camo", "olive_dark"
    h = Model()
    h.box(-.8, .55, -2.9, .8, 1.15, 3.3, "gunmetal")
    h.box(-1.15, 1.1, -2.55, 1.15, 2.08, 3.35, C, decal="panel", decal_faces="uew")
    glacis(h, (0, 2.02, -2.45), (0, 1.5, -3.38), 2.3, .12, C, .4)
    h.beam((0, .75, -2.85), (0, 1.46, -3.4), 2.3, .12, C)
    h.box(-1.1, .95, -3.05, 1.1, 1.52, -2.45, C)
    wheels(h, (-2.3, -1.05, .95, 2.25), 1.0, .52, .42)
    for s in h.sides():
        h.box(s * .8, 1.1, -3.05, s * 1.23, 1.18, 2.85, D)
        h.box(s * 1.14, 1.2, -2.4, s * 1.19, 1.55, -1.7, C, decal="vents", decal_faces="ew")
        for i in range(4):                                                     # 側面の雑具箱
            z = -.9 + i * .98
            h.box(s * 1.12, 1.25, z, s * 1.2, 1.65, z + .9, C, decal="rivets", decal_faces="ew")
            h.box(s * 1.14, 1.8, z + .3, s * 1.18, 1.94, z + .58, "glass")
        smoke(h, s * .98, 2.14, -2.1, s, 4)
        h.beam((s * .55, 1.15, -3.3), (s * .55, 1.1, -3.45), .1, .14, "steel")
        h.box(s * 1.05, 1.8, -2.7, s * 1.22, 1.85, -2.66, "gunmetal")
        h.box(s * 1.15, 1.72, -2.73, s * 1.24, 2.02, -2.67, "black")
    headlights(h, .9, 1.56, -3.05)
    taillights(h, .98, 1.35, 3.38)
    h.box(-.8, .7, 3.3, .8, 1.95, 3.4, D, decal="rivets", decal_faces="s")     # 後部扉
    h.box(-.45, 1.0, 3.39, .45, 1.8, 3.45, C, decal="panel")
    h.box(-.3, 1.55, 3.44, .3, 1.72, 3.47, "glass")
    h.box(-.9, 2.06, -2.3, -.3, 2.18, -1.7, C, decal="rivets")                 # 操縦手
    for i in range(3):
        h.box(-.85 + i * .18, 2.15, -2.36, -.71 + i * .18, 2.25, -2.27, "glass")
    h.box(.1, 2.06, -2.3, 1.0, 2.13, -1.4, D, decal="grille", decal_faces="u")
    for x in (-.55, .55):
        for z in (.5, 1.9):
            h.box(x - .4, 2.06, z, x + .4, 2.13, z + 1.1, D, decal="panel", decal_faces="u")
    hatch(h, -.45, 2.08, -.6, .3, C)
    tools(h, 1.02, 2.08, -.9)
    antenna(h, -.88, 2.08, 2.62, 2.8)
    r = Model()
    r.cyl((0, -.01, 0), (0, .12, 0), .42, C)
    r.cyl((0, .1, 0), (0, .15, 0), .3, "black")
    for s in r.sides():
        r.box(s * .14, .12, -.1, s * .2, .42, .08, "gunmetal")
        r.box(s * .2, .15, -.34, s * .4, .5, -.28, C, decal="rivets", decal_faces="n")
    r.box(-.3, .1, .3, .3, .3, .44, D)
    g = Model()                                                                # 96式40mm自動擲弾銃
    g.box(-.12, -.11, -.3, .12, .11, .35, "gunmetal", decal="rivets", decal_faces="ew")
    g.cyl((0, 0, -.28), (0, 0, -.74), .06, "gunmetal")
    g.cyl((0, 0, -.7), (0, 0, -.8), .075, "black")
    g.box(-.32, -.14, -.14, -.13, .1, .24, "olive", decal="label", decal_faces="nsw")
    g.box(.13, .0, -.1, .22, .18, .1, D)
    g.box(.15, .05, -.12, .2, .13, -.09, "lens_green")
    for s in g.sides():
        g.box(s * .05, -.06, .33, s * .09, .08, .46, "black")
    return {"hull": h, "ring": r, "gun": g}


# ---------------------------------------------------------------- ハンヴィー
def humvee():
    C, D = "camo_desert", "tan"
    h = Model()
    h.box(-.62, .55, -2.15, .62, .95, 2.15, "gunmetal")
    wheels(h, (-1.55, 1.55), .95, .48, .36, hub=D)
    arch(h, .68, 1.12, -1.55, .48, C)
    arch(h, .68, 1.12, 1.55, .48, C)
    h.box(-.72, .8, -2.25, .72, 1.28, -.85, C)                                 # エンジン部
    h.beam((0, 1.3, -2.24), (0, 1.37, -.82), 1.6, .09, C)
    h.box(-.45, 1.34, -1.8, .45, 1.4, -1.25, D, decal="grille", decal_faces="u")
    for s in h.sides():
        h.box(s * .7, 1.07, -2.15, s * 1.08, 1.22, -.85, C, decal="panel", decal_faces="u")
        h.box(s * .66, .72, -.92, s * 1.08, 1.36, .95, C)                      # ロッカー
        h.box(s * .9, .55, -.95, s * 1.14, .65, .95, "gunmetal", decal="ribs")
    h.box(-.56, .86, -2.3, .56, 1.24, -2.23, "black", decal="vents")           # 縦スリット
    bumper(h, 1.0, .75, -2.4)
    headlights(h, .82, 1.1, -2.23)
    h.box(-1.04, .95, -.85, 1.04, 1.3, 2.25, C, decal="panel", decal_faces="s")
    h.box(-1.0, 1.28, -.72, 1.0, 1.82, 1.25, C)
    h.box(-1.02, 1.8, -.72, 1.02, 1.86, 1.28, C, decal="panel", decal_faces="u")
    h.beam((0, 1.32, -.86), (0, 1.82, -.72), 1.96, .07, C)
    for s in h.sides():                                                        # 分割風防
        h.beam((s * .46, 1.42, -.875), (s * .46, 1.74, -.785), .76, .05, "glass")
        h.beam((s * .2, 1.42, -.92), (s * .58, 1.66, -.85), .025, .025, "black")
    doors(h, 1.04, .98, 1.78, -.68, .18, D)
    doors(h, 1.04, .98, 1.78, .3, 1.14, D)
    h.beam((0, 1.8, 1.26), (0, 1.32, 2.2), 1.9, .08, C)                        # 後部の傾斜ハッチ
    h.beam((0, 1.75, 1.45), (0, 1.53, 1.88), 1.3, .09, "glass")
    mirrors(h, 1.13, 1.45, -.95)
    bumper(h, 1.0, .75, 2.4, False)
    taillights(h, .84, 1.12, 2.25)
    jerry(h, -.75, .82, 2.33, C)
    h.cyl((.35, 1.1, 2.24), (.35, 1.1, 2.4), .34, "rubber", decal="tread", decal_faces="ud")
    h.cyl((.35, 1.1, 2.25), (.35, 1.1, 2.42), .16, D)
    h.cyl((1.02, 1.3, -.82), (1.02, 2.0, -.8), .05, "gunmetal")                # 吸気筒
    h.box(.96, 1.98, -.87, 1.08, 2.06, -.73, "black")
    antenna(h, -.88, 1.84, 1.2, 2.6)
    r = Model()
    r.cyl((0, -.01, 0), (0, .07, 0), .52, D)
    r.cyl((0, .06, 0), (0, .09, 0), .38, "black")
    for s in r.sides():                                                        # 装甲防楯
        r.box(s * .09, .08, -.52, s * .5, .5, -.45, C, decal="rivets", decal_faces="n")
        r.box(s * .14, .42, -.53, s * .42, .59, -.47, "glass")
        r.box(s * .12, .57, -.53, s * .46, .61, -.46, D)
        r.beam((s * .5, .29, -.48), (s * .6, .29, -.02), .06, .44, C)
        r.box(s * .56, .1, -.02, s * .62, .46, .42, C)
        r.box(s * .09, .06, -.22, s * .15, .38, -.14, "gunmetal")
    r.box(-.48, .08, .42, .48, .3, .5, D)
    return {"hull": h, "ring": r, "gun": hmg_gun()}


# ---------------------------------------------------------------- MRAP
def mrap():
    C, D = "sand", "tan"
    h = Model()
    h.box(-.55, .7, -2.9, .55, 1.15, 2.95, "gunmetal")
    for s in h.sides():                                                        # V字の底板
        h.box(s * 0, .66, -1.0, s * .95, .76, 2.85, D, rot=(0, 0, s * 32), at=(0, .71, 0))
    wheels(h, (-2.1, 2.0), 1.07, .62, .45, hub=D)
    arch(h, .78, 1.3, -2.1, .62, D, .09)
    arch(h, .78, 1.3, 2.0, .62, D, .09)
    # 長いボンネット
    h.box(-.72, 1.1, -2.9, .72, 1.75, -1.35, C, decal="panel", decal_faces="ew")
    h.beam((0, 1.78, -2.9), (0, 1.9, -1.35), 1.46, .1, C)
    for s in h.sides():
        h.box(s * .7, 1.2, -2.75, s * .76, 1.68, -1.6, D, decal="vents", decal_faces="ew")
    h.box(-.55, 1.15, -2.97, .55, 1.72, -2.89, "black", decal="grille")
    bumper(h, 1.2, 1.0, -3.1)
    headlights(h, .95, 1.4, -2.9)
    for s in h.sides():
        h.box(s * .72, 1.25, -2.92, s * 1.14, 1.55, -2.72, D)
    # 装甲カプセル
    h.box(-1.18, 1.25, -1.4, 1.18, 2.65, 2.9, C, decal="panel", decal_faces="ews")
    h.box(-1.1, 2.63, -1.2, 1.1, 2.72, 2.85, D, decal="panel", decal_faces="u")
    for s in h.sides():
        h.box(s * .9, 1.05, -1.35, s * 1.18, 1.32, 2.85, D, rot=(0, 0, s * 20), at=(s * 1.04, 1.2, 0))
        h.beam((s * .5, 2.02, -1.43), (s * .5, 2.48, -1.43), .82, .06, "black")
        h.box(s * .15, 2.07, -1.48, s * .85, 2.43, -1.44, "glass")
        for z in (-1.15, .15, 1.05, 1.95):                                     # 厚い角窓
            h.box(s * 1.17, 1.95, z, s * 1.2, 2.45, z + .65, "black")
            h.box(s * 1.19, 2.01, z + .07, s * 1.22, 2.39, z + .58, "glass")
        h.box(s * 1.17, 1.35, -1.2, s * 1.21, 1.9, -.45, D, decal="rivets", decal_faces="ew")
        h.box(s * 1.2, 1.68, -.62, s * 1.24, 1.76, -.5, "steel")
        h.box(s * 1.0, .72, -1.3, s * 1.24, .8, -.4, "steel", decal="ribs")
        h.box(s * .75, .75, -.2, s * 1.14, 1.2, 1.1, D, decal="rivets", decal_faces="ew")   # 燃料・収納
    mirrors(h, 1.26, 2.1, -1.55)
    h.box(-.6, 1.3, 2.88, .6, 2.55, 2.98, D, decal="rivets", decal_faces="s")
    h.box(-.25, 2.05, 2.97, .25, 2.4, 3.0, "glass")
    for i in range(3):                                                         # 後部の階段
        h.box(-.45, .65 + i * .22, 3.04 - i * .02, .45, .71 + i * .22, 3.1 - i * .02, "steel")
    for s in h.sides():
        h.box(s * .46, .6, 3.0, s * .52, 1.3, 3.08, "gunmetal")
    taillights(h, .95, 1.45, 2.9)
    h.cyl((.95, 1.3, -1.48), (.95, 2.6, -1.48), .09, "burnt")
    for x, z in ((-.55, -.6), (.55, 2.0)):
        hatch(h, x, 2.72, z, .3, D)
    h.box(-.85, 2.7, -1.15, -.55, 2.82, -.95, "orange", glow=True)
    antenna(h, -.98, 2.72, 2.52, 3.4)
    return {"hull": h, "ring": _lower(rws(C, D)), "gun": hmg_gun()}


def _lower(r):
    """遠隔銃塔を銃耳 y=.42 の低い形に縮める"""
    for b in r.boxes:
        if b.R is None:
            b.lo[1] *= .76
            b.hi[1] *= .76
    return r


# ---------------------------------------------------------------- ピックアップ共通
def pickup(C, D, front, rear, cab_back, top):
    """front/rear=車体端、cab_back=運転室後端、top=屋根の高さ"""
    h = Model()
    zf, zr = front + .9, rear - .9
    cf = cab_back - (1.55 if top < 1.9 else 1.35)
    h.box(-.5, .45, front + .2, .5, .68, rear - .15, "gunmetal")
    wheels(h, (zf, zr), .82, .42, .32, hub="light_grey", bolts=top < 1.9)
    arch(h, .66, .94, zf, .42, D, .08)
    arch(h, .66, .94, zr, .42, D, .08)
    h.box(-.68, .6, front + .1, .68, 1.06, cf, C)                              # ボンネット
    h.beam((0, 1.08, front + .12), (0, 1.15, cf), 1.72, .07, C)
    for s in h.sides():
        h.box(s * .66, .92, front + .12, s * .9, 1.09, cf, C)
        h.box(s * .84, .5, front + .12, s * .9, .95, zf - .5, C)
        h.box(s * .84, .5, zf + .5, s * .91, 1.1, zr - .5, C, decal="panel", decal_faces="ew")
        h.box(s * .8, .42, zf + .48, s * .98, .5, zr - .48, "gunmetal", decal="ribs")
    h.box(-.5, .72, front + .04, .5, 1.02, front + .11, "black", decal="grille")
    bumper(h, .9, .6, front)
    headlights(h, .7, .92, front + .12)
    h.box(-.86, .65, cf, .86, 1.16, cab_back, C, decal="panel", decal_faces="ew")
    # 運転室
    h.beam((0, 1.14, cf + .04), (0, top - .05, cf + .42), 1.66, .06, C)
    h.beam((0, 1.2, cf + .045), (0, top - .14, cf + .38), 1.48, .07, "glass")
    h.box(-.82, top - .08, cf + .38, .82, top, cab_back, C, decal="panel", decal_faces="u")
    h.box(-.82, 1.14, cab_back - .1, .82, top - .05, cab_back, C)
    h.box(-.6, 1.3, cab_back - .02, .6, top - .18, cab_back + .02, "glass")
    mid = (cf + .4 + cab_back) / 2
    for s in h.sides():
        h.box(s * .76, 1.16, cf + .42, s * .82, top - .08, cab_back - .1, "glass")
        for z in (cf + .42, mid, cab_back - .13):
            h.box(s * .78, 1.14, z, s * .84, top - .06, z + .08, C)
        h.beam((s * .81, 1.14, cf + .08), (s * .81, top - .06, cf + .44), .06, .07, C)
        for z in (mid - .2, cab_back - .3):
            h.box(s * .85, 1.0, z, s * .88, 1.05, z + .14, "steel")
        for z in (cf + .1, mid):
            h.box(s * .855, .68, z, s * .87, 1.12, z + .02, "black")
    mirrors(h, .98, 1.3, cf + .12)
    # 荷台
    bz = cab_back + .06
    h.box(-.86, .68, bz, .86, .86, rear - .06, D, decal="panel", decal_faces="u")
    for s in h.sides():
        h.box(s * .82, .84, bz, s * .92, 1.3, rear - .06, C, decal="panel", decal_faces="ew")
        h.box(s * .8, 1.28, bz, s * .93, 1.34, rear - .06, "gunmetal")
    h.box(-.86, .84, bz, .86, 1.3, bz + .07, C)
    h.box(-.88, .82, rear - .1, .88, 1.3, rear - .02, C, decal="rivets", decal_faces="s")
    h.box(-.15, 1.16, rear - .03, .15, 1.22, rear, "black")
    bumper(h, .86, .58, rear, False)
    taillights(h, .72, .98, rear - .03)
    return h


def technical():
    C, D = "white", "light_grey"
    h = pickup(C, D, -2.65, 2.65, .5, 1.85)
    for s in h.sides():                                                        # ロールバー
        h.cyl((s * .8, 1.3, .68), (s * .7, 1.98, .68), .045, "black")
        h.box(s * .9, .9, -.55, s * .925, 1.0, .35, "sand")                    # 砂汚れの帯
        h.box(s * .915, .92, .9, s * .935, 1.08, 2.3, "sand")
    h.cyl((-.72, 1.96, .68), (.72, 1.96, .68), .045, "black")
    for x in (-.45, -.15, .15, .45):
        h.box(x - .09, 1.98, .63, x + .09, 2.1, .73, "black")
        h.box(x - .07, 2.0, .6, x + .07, 2.08, .64, "yellow", glow=True)
    h.box(-.25, .86, 1.35, .25, .98, 1.75, "gunmetal")                          # 銃架の台座
    for x, z in ((-.6, .8), (-.6, 1.15), (.62, 2.25)):
        h.box(x - .14, .86, z - .12, x + .14, 1.06, z + .12, "olive", decal="label")
    jerry(h, .7, .86, .85, "red")
    h.cyl((.62, .95, 1.5), (.8, .95, 1.5), .3, "rubber", decal="tread", decal_faces="ud")
    antenna(h, -.78, 1.3, .4, 2.5)
    m = Model()                                                                # pivot=(0,1.0,1.55)
    m.cyl((0, -.05, 0), (0, .08, 0), .24, "gunmetal")
    m.cyl((0, .05, 0), (0, .85, 0), .07, "olive_dark")
    for s in m.sides():
        m.beam((s * .3, .0, .28), (0, .55, 0), .06, .06, "gunmetal")
        m.box(s * .08, .82, -.08, s * .14, 1.05, .08, "gunmetal")
        m.box(s * .12, .72, -.3, s * .46, 1.16, -.25, "olive", decal="rivets", decal_faces="ns")  # 防楯
    m.box(-.14, .8, -.1, .14, .87, .1, "gunmetal")
    g = hmg_gun()                                                              # DShK: 放熱フィンと大型制退器
    for i in range(6):
        z = -.34 - i * .07
        g.cyl((0, 0, z), (0, 0, z - .025), .068, "gunmetal")
    g.cyl((0, 0, -1.18), (0, 0, -1.55), .022, "gunmetal")
    g.cyl((0, 0, -1.42), (0, 0, -1.55), .055, "black")
    g.cyl((0, -.01, .42), (0, -.01, .5), .05, "wood")
    return {"hull": h, "mount": m, "gun": g}


def rocket_technical():
    C, D = "sand", "tan"
    h = pickup(C, D, -2.7, 2.7, .1, 1.95)
    for s in h.sides():
        for z in (.55, 2.35):                                                  # 安定脚
            h.box(s * .9, .72, z - .06, s * .98, .86, z + .06, "gunmetal")
            h.cyl((s * .95, .28, z), (s * .95, .76, z), .04, "steel")
            h.box(s * .86, .22, z - .12, s * 1.0, .29, z + .12, "gunmetal")
        for i in range(2):                                                     # 予備弾
            x, z = s * .66, .35 + i * .01
            h.cyl((x, .93 + i * .12, z), (x, .93 + i * .12, z + .8), .055, "olive_dark")
            h.cyl((x, .93 + i * .12, z - .12), (x, .93 + i * .12, z), .02, "steel", r2=.05)
    for x in (-.5, -.17, .17, .5):                                             # 土嚢
        h.box(x - .16, 1.95, -.85, x + .16, 2.07, -.5, "canvas_tan")
    h.box(-.45, .86, 1.15, .45, 1.0, 1.95, "gunmetal", decal="rivets")
    h.cyl((-.55, 1.25, .2), (.55, 1.25, .2), .1, "canvas")                     # 巻いた偽装網
    antenna(h, -.78, 1.3, .25, 2.6)
    m = Model()                                                                # pivot=(0,1.05,1.55)
    m.cyl((0, -.08, 0), (0, .1, 0), .42, "olive_dark")
    for s in m.sides():
        m.box(s * .44, .05, -.2, s * .52, .82, .2, "olive", decal="rivets", decal_faces="ew")
        m.beam((s * .42, .08, -.35), (s * .48, .6, 0), .07, .07, "gunmetal")
        m.cyl((s * .42, .7, 0), (s * .56, .7, 0), .07, "steel")
    m.box(-.46, .05, -.2, .46, .14, .2, "olive_dark")
    p = Model()                                                                # pivot=耳軸
    for y in (.2, 0, -.2):
        for x in (-.3, -.1, .1, .3):
            p.cyl((x, y, -.73), (x, y, .85), .085, "olive")
            p.box(x - .048, y - .048, -.752, x + .048, y + .048, -.73, "black")
    for z in (-.62, .1, .7):
        p.box(-.42, -.31, z, .42, -.28, z + .09, "gunmetal")
        p.box(-.42, .28, z, .42, .31, z + .09, "gunmetal")
        for s in p.sides():
            p.box(s * .39, -.31, z, s * .43, .31, z + .09, "gunmetal")
    return {"hull": h, "mount": m, "pod": p}


# ---------------------------------------------------------------- 大型トラック共通
def cab(h, w, y0, sill, top, front, back, C, D, panes=2):
    """箱型の装甲運転室。w=半幅"""
    h.box(-w, y0, front + .06, w, sill, back, C, decal="panel", decal_faces="ews")
    h.box(-w + .04, sill - .02, front + .3, w - .04, top, back, C, decal="panel", decal_faces="uews")
    h.beam((0, sill, front + .11), (0, top - .05, front + .33), w * 2 - .08, .08, C)
    pw = (w * 2 - .2) / panes
    for i in range(panes):
        x = -w + .1 + pw * (i + .5)
        h.beam((x, sill + .1, front + .12), (x, top - .15, front + .29), pw - .08, .06, "black")
        h.beam((x, sill + .15, front + .105), (x, top - .2, front + .265), pw - .18, .06, "glass")
    mid = front + .4 + (back - front - .4) * .5
    doors(h, w - .02, y0 + .08, top - .12, front + .42, mid + .25, D)
    for s in h.sides():
        h.box(s * (w - .05), sill + .15, mid + .42, s * (w - .01), top - .2, back - .15, "glass")
        h.box(s * (w - .3), y0 - .35, front + .5, s * (w + .02), y0 - .27, front + 1.2, "steel", decal="ribs")
        h.box(s * (w - .3), y0 - .27, front + .55, s * (w - .25), y0, front + .6, "gunmetal")
    h.box(-w * .55, y0 + .1, front, w * .55, sill - .12, front + .08, "black", decal="grille")
    bumper(h, w, y0 - .05, front - .02)
    headlights(h, w * .78, y0 + .22, front + .06)
    mirrors(h, w + .14, sill + .3, front + .15)


def frame(h, z1, z2, y1=.75, y2=1.05):
    for s in h.sides():
        h.box(s * .4, y1, z1, s * .6, y2, z2, "gunmetal", decal="rivets", decal_faces="ew")
    for i in range(5):
        z = z1 + (z2 - z1 - .12) * i / 4
        h.box(-.42, y1 + .05, z, .42, y2 - .08, z + .12, "gunmetal")


def jack(h, x, z, top, mat):
    """左右の接地ジャッキ"""
    for s in h.sides():
        h.box(s * .55, top - .2, z - .11, s * (x + .08), top, z + .11, mat)
        h.cyl((s * x, .12, z), (s * x, top - .1, z), .07, "steel")
        h.cyl((s * x, .45, z), (s * x, top - .15, z), .1, mat)
        h.box(s * (x - .17), .05, z - .17, s * (x + .17), .14, z + .17, "gunmetal")


# ---------------------------------------------------------------- HIMARS
def himars():
    C, D = "camo_desert", "tan"
    h = Model()
    frame(h, -3.2, 3.45)
    wheels(h, (-2.5, 1.05, 2.4), 1.0, .62, .45, hub=D)
    cab(h, 1.08, 1.3, 2.12, 2.85, -3.42, -1.45, C, D, 3)
    hatch(h, .45, 2.85, -2.1, .32, D)
    h.box(-.7, 2.83, -2.75, -.3, 2.93, -2.45, D)
    h.box(-1.15, 2.0, -1.47, 1.15, 2.7, -1.4, D, decal="vents", decal_faces="s")
    antenna(h, -1.02, 2.85, -1.68, 3.2)
    for s in h.sides():
        h.box(s * .9, 1.28, -3.2, s * 1.24, 1.36, -1.9, D)
        h.box(s * .85, 1.32, .35, s * 1.24, 1.42, 3.1, D)                      # 後輪の泥除け
        h.box(s * .62, .72, -1.25, s * 1.12, 1.28, -.2, C, decal="panel", decal_faces="ew")
        h.box(s * .8, .55, 3.0, s * 1.2, 1.1, 3.06, "rubber")
    h.cyl((-.95, 1.3, -.98), (-.95, 1.3, -.02), .2, D)                         # 燃料タンク
    h.box(-1.05, 1.28, -1.38, 1.05, 1.65, -.7, D, decal="grille", decal_faces="uew")
    h.box(-.95, 1.05, -.35, .95, 1.42, 3.45, C, decal="panel", decal_faces="u")
    h.cyl((0, 1.4, 1.75), (0, 1.5, 1.75), 1.0, "gunmetal")
    jack(h, 1.05, 3.3, 1.2, D)
    taillights(h, .85, 1.2, 3.45)
    t = Model()                                                                # pivot=(0,1.5,1.75)
    t.cyl((0, -.01, 0), (0, .12, 0), .92, D)
    t.box(-.85, .1, -.8, .85, .3, 1.2, C, decal="panel", decal_faces="u")
    for s in t.sides():
        t.box(s * .6, .28, .65, s * .86, .62, 1.15, D, decal="rivets", decal_faces="ew")
        t.cyl((s * .55, .5, .9), (s * .92, .5, .9), .09, "steel")
        t.beam((s * .45, .2, -.6), (s * .45, .5, -.1), .12, .12, "polished")
    p = Model()                                                                # pivot=耳軸
    p.box(-1.05, -.02, -2.85, 1.05, 1.02, .75, C, decal="panel", decal_faces="uews")
    for z in (-2.9, -1.95, -1.0, -.1, .68):
        p.box(-1.12, -.06, z, 1.12, .06, z + .12, D)
        p.box(-1.12, .96, z, 1.12, 1.08, z + .12, D)
        for s in p.sides():
            p.box(s * 1.04, .04, z, s * 1.12, .98, z + .12, D)
    for y in (.26, .74):
        for x in (-.68, 0, .68):
            p.cyl((x, y, -2.93), (x, y, -2.84), .23, "gunmetal")
            p.cyl((x, y, -2.95), (x, y, -2.92), .16, "black")
            p.box(x - .06, y - .06, .74, x + .06, y + .06, .8, "burnt")
    for s in p.sides():
        p.box(s * .8, 1.06, -1.6, s * .9, 1.1, .4, "gunmetal")
    return {"hull": h, "turntable": t, "pod": p}


# ---------------------------------------------------------------- カエサル
def caesar():
    C, D = "camo", "olive_dark"
    h = Model()
    frame(h, -3.4, 3.7)
    wheels(h, (-2.7, .9, 2.4), 1.1, .65, .5)
    cab(h, 1.22, 1.3, 2.15, 2.85, -3.76, -1.7, C, D, 2)
    hatch(h, .6, 2.85, -2.2, .3, D)
    antenna(h, -1.08, 2.85, -1.88, 3.7)
    for s in h.sides():
        h.box(s * .95, 1.34, -3.45, s * 1.4, 1.42, -2.0, D)
        h.box(s * .9, 1.35, .15, s * 1.38, 1.45, 3.1, D)
        h.box(s * 1.0, 1.43, -.3, s * 1.34, 2.0, .75, C, decal="rivets", decal_faces="ew")    # 弾薬庫
        h.box(s * 1.0, 1.43, .85, s * 1.34, 1.85, 1.55, C, decal="vents", decal_faces="ew")
        h.box(s * .65, .7, -1.35, s * 1.25, 1.3, -.1, D, decal="panel", decal_faces="ew")
        h.box(s * 1.33, 1.45, 3.1, s * 1.39, 1.5, 3.65, "steel")
        h.beam((s * .8, 1.3, 3.4), (s * 1.0, .45, 4.15), .16, .2, D)           # 駐鋤の腕
        h.cyl((s * .6, 1.35, 3.3), (s * .85, .75, 4.0), .06, "polished")
    h.box(-1.35, .1, 4.1, 1.35, .7, 4.28, "gunmetal", decal="rivets", decal_faces="s")   # 駐鋤板
    h.box(-1.35, .1, 4.2, 1.35, .2, 4.4, "gunmetal", decal="ribs")
    h.box(-1.1, 1.05, -.4, 1.1, 1.45, 3.7, C, decal="panel", decal_faces="u")
    h.box(-.8, 1.43, -1.55, .8, 2.3, -.55, D, decal="vents", decal_faces="ew")  # 弾薬コンテナ
    h.cyl((0, 1.43, 2.4), (0, 1.5, 2.4), 1.0, "gunmetal")
    for s in h.sides():                                                        # 砲身受け
        h.beam((s * .45, 2.8, -1.85), (s * .2, 3.0, -1.85), .08, .08, "steel")
    h.box(-.5, 2.83, -1.95, .5, 2.9, -1.75, "gunmetal")
    taillights(h, .95, 1.2, 3.7)
    m = Model()                                                                # pivot=(0,1.5,2.4)
    m.cyl((0, -.01, 0), (0, .16, 0), .9, D)
    for s in m.sides():
        m.beam((s * .55, .12, .5), (s * .42, 1.72, 0), .16, .4, C, decal="rivets")
        m.beam((s * .55, .12, -.7), (s * .42, 1.55, -.1), .12, .14, D)
        m.cyl((s * .28, 1.65, 0), (s * .56, 1.65, 0), .14, "steel")
    m.beam((0, .15, -.7), (0, 1.35, -1.3), .18, .18, "polished")               # 俯仰シリンダ
    m.box(-1.0, .5, -.2, -.6, .95, .5, C, decal="rivets", decal_faces="ew")    # 操砲盤
    m.box(-.95, .65, -.23, -.65, .88, -.19, "lens_green")
    m.box(.6, .1, .1, 1.15, .25, 1.0, "steel", decal="ribs")                   # 装填手の足場
    b = Model()                                                                # pivot=耳軸
    b.box(-.3, -.28, -.7, .3, .28, .55, C, decal="rivets", decal_faces="ew")   # 揺架
    b.box(-.24, -.22, .55, .24, .22, .95, "gunmetal")                          # 閉鎖機
    b.box(.2, -.15, .65, .32, .05, .85, "steel")
    b.cyl((0, 0, -.6), (0, 0, -2.4), .18, D)
    b.cyl((0, 0, -2.35), (0, 0, -7.6), .115, "olive")
    b.cyl((0, .24, -.4), (0, .24, -2.2), .08, "steel")
    b.cyl((0, -.22, -.4), (0, -.22, -1.6), .065, "polished")
    for z in (-3.4, -5.0, -6.6):
        b.cyl((0, 0, z), (0, 0, z - .1), .14, D)
    b.cyl((0, 0, -7.55), (0, 0, -7.7), .13, "gunmetal")
    b.box(-.19, -.11, -7.94, .19, .11, -7.68, "gunmetal")
    b.box(-.2, -.055, -7.86, .2, .055, -7.75, "black")
    b.cyl((0, 0, -7.92), (0, 0, -8.0), .14, "gunmetal")
    return {"hull": h, "mount": m, "barrel": b}


# ---------------------------------------------------------------- パーンツィリ
def pantsir():
    C, D = "olive", "olive_dark"
    h = Model()
    frame(h, -4.0, 4.3)
    wheels(h, (-3.3, -1.75, 1.6, 3.2), 1.2, .65, .48, bolts=False)
    cab(h, 1.26, 1.3, 2.05, 2.7, -4.27, -2.35, C, D, 2)
    hatch(h, .6, 2.7, -3.0, .3, D)
    h.box(-.9, 2.68, -3.95, -.6, 2.8, -3.75, "orange", glow=True)
    for s in h.sides():
        h.box(s * .95, 1.34, -4.0, s * 1.46, 1.42, -1.1, D)
        h.box(s * .95, 1.34, .9, s * 1.46, 1.42, 3.9, D)
        h.box(s * .65, .72, -.9, s * 1.3, 1.3, .5, C, decal="panel", decal_faces="ew")
    h.box(-1.25, 1.35, -2.2, 1.25, 2.3, -.5, C, decal="panel", decal_faces="uews")   # 電源区画
    for s in h.sides():
        h.box(s * 1.24, 1.5, -2.05, s * 1.28, 2.15, -1.4, D, decal="vents", decal_faces="ew")
    h.box(-1.2, 1.05, -.5, 1.2, 1.55, 4.3, C, decal="panel", decal_faces="u")
    h.cyl((0, 1.53, 1.6), (0, 1.65, 1.6), 1.05, "gunmetal")
    jack(h, 1.33, .2, 1.25, D)
    jack(h, 1.33, 4.15, 1.25, D)
    taillights(h, .9, 1.2, 4.3)
    t = Model()                                                                # pivot=(0,1.65,1.6)
    t.cyl((0, -.01, 0), (0, .16, 0), .9, D)
    t.box(-.68, .14, -.85, .68, 1.45, 1.05, C, decal="panel", decal_faces="uews")
    t.box(-.55, 1.43, -.5, .55, 1.58, .85, D)
    t.box(-.38, .55, -1.02, .38, 1.35, -.86, "light_grey", decal="panel", decal_faces="n")   # 追尾レーダー
    t.box(-.3, .62, -1.05, .3, 1.28, -1.01, "dark_grey", decal="holes", decal_faces="n")
    t.box(.18, .22, -1.05, .5, .5, -.85, D)                                    # 光学照準
    t.box(.22, .27, -1.08, .34, .45, -1.04, "lens_blue")
    t.box(.37, .29, -1.08, .47, .43, -1.04, "lens_red")
    t.box(-.14, 1.55, .3, .14, 2.05, .62, D, decal="vents", decal_faces="ew")   # 捜索レーダー支柱
    t.box(-.8, 2.0, .42, .8, 2.72, .62, "light_grey", decal="panel", decal_faces="ns")
    t.box(-.72, 2.07, .38, .72, 2.65, .43, "dark_grey", decal="holes", decal_faces="n")
    t.box(-.6, 2.7, .46, .6, 2.75, .58, "white")
    for s in t.sides():
        t.cyl((s * .65, .95, 0), (s * .95, .95, 0), .14, "steel")
    antenna(t, -.55, 1.45, .95, 2.3)
    g = Model()                                                                # pivot=耳軸
    g.cyl((-1.05, 0, 0), (1.05, 0, 0), .09, "gunmetal")
    for s in g.sides():
        g.box(s * .76, -.26, -.45, s * 1.08, .18, .65, C, decal="rivets", decal_faces="ew")   # 機関砲架
        for y in (.06, -.14):
            g.cyl((s * .93, y, -.4), (s * .93, y, -2.25), .045, "gunmetal")
            g.cyl((s * .93, y, -.4), (s * .93, y, -1.0), .075, D)
            g.cyl((s * .93, y, -2.2), (s * .93, y, -2.35), .06, "black")
        for x in (1.13, 1.33):                                                 # ミサイル筒 6本
            for y in (-.04, .18, .4):
                g.cyl((s * x, y, -1.3), (s * x, y, 1.15), .095, D if y == .18 else C)
                g.box(s * x - .06, y - .06, -1.34, s * x + .06, y + .06, -1.3, "black")
        for z in (-.8, .75):
            g.box(s * 1.05, -.16, z, s * 1.4, -.12, z + .12, "gunmetal")
    return {"hull": h, "turret": t, "guns": g}


# ---------------------------------------------------------------- 地対空ミサイル発射車両
def sam_truck():
    C, D = "sand", "tan"
    h = Model()
    frame(h, -4.1, 4.35)
    wheels(h, (-3.3, -1.75, 1.6, 3.2), 1.2, .65, .48, hub=D)
    cab(h, 1.26, 1.3, 2.05, 2.75, -4.37, -2.45, C, D, 4)
    hatch(h, .5, 2.75, -3.1, .3, D)
    for s in h.sides():
        h.box(s * .95, 1.34, -4.1, s * 1.46, 1.42, -1.1, D)
        h.box(s * .95, 1.34, .9, s * 1.46, 1.42, 3.9, D)
        h.box(s * .65, .72, -.9, s * 1.32, 1.3, .5, C, decal="rivets", decal_faces="ew")
    h.box(-1.15, 1.35, -2.25, 1.15, 2.35, -.9, C, decal="panel", decal_faces="uews")   # 発電機
    for s in h.sides():
        h.box(s * 1.14, 1.5, -2.1, s * 1.18, 2.2, -1.05, D, decal="vents", decal_faces="ew")
    h.box(-1.2, 1.05, -.9, 1.2, 1.45, 4.35, C, decal="panel", decal_faces="u")
    h.cyl((0, 1.43, 1.9), (0, 1.55, 1.9), 1.1, "gunmetal")
    jack(h, 1.35, .15, 1.25, D)
    jack(h, 1.35, 4.2, 1.25, D)
    h.cyl((-1.17, 1.55, -2.17), (-1.17, 3.95, -2.17), .045, "gunmetal")        # 通信マスト
    h.box(-1.3, 3.55, -2.22, -1.04, 3.9, -2.15, "light_grey")
    h.box(-1.19, 3.93, -2.19, -1.15, 4.0, -2.15, "red", glow=True)
    taillights(h, .9, 1.2, 4.35)
    t = Model()                                                                # pivot=(0,1.55,1.9)
    t.cyl((0, -.01, 0), (0, .14, 0), 1.05, D)
    t.box(-.95, .12, -1.0, .95, .35, 1.6, C, decal="panel", decal_faces="u")
    for s in t.sides():
        t.beam((s * .75, .3, .5), (s * .75, .66, 1.1), .18, .4, C)
        t.cyl((s * .6, .65, 1.1), (s * .98, .65, 1.1), .12, "steel")
        t.beam((s * .55, .3, -.7), (s * .55, .68, .1), .13, .13, "polished")
    p = Model()                                                                # pivot=耳軸
    p.box(-1.0, -.12, -2.2, 1.0, -.02, 1.35, "gunmetal", decal="rivets")
    for x in (-.55, .55):
        for y in (.34, 1.2):
            p.box(x - .5, y - .38, -2.9, x + .5, y + .38, 1.35, C, decal="panel", decal_faces="uews")
            for z in (-3.0, -1.7, -.45, .75, 1.3):                              # 補強リブ
                p.box(x - .53, y - .41, z, x + .53, y + .41, z + .1, D)
            p.box(x - .4, y - .28, -3.05, x + .4, y + .28, -2.99, "light_grey", decal="panel", decal_faces="n")
            p.box(x - .14, y - .14, 1.39, x + .14, y + .14, 1.43, "burnt")
    return {"hull": h, "turntable": t, "pods": p}


# ---------------------------------------------------------------- バギー
def buggy():
    C, D, F = "tan", "olive_dark", "black"
    h = Model()
    wheels(h, (-1.45, 1.45), .87, .48, .34, hub=C)
    h.box(-.62, .42, -1.2, .62, .52, 1.2, D, decal="panel", decal_faces="u")   # 床板
    for s in h.sides():
        h.cyl((s * .66, .48, -1.9), (s * .66, .48, 1.9), .05, F)
        h.cyl((s * .66, .48, -1.9), (s * .45, .85, -1.95), .05, F)
        h.cyl((s * .72, .98, -.7), (s * .66, .48, -.7), .045, F)
        h.cyl((s * .72, .98, -.7), (s * .72, .98, .75), .045, F)
        h.cyl((s * .72, .98, .75), (s * .66, .48, 1.0), .045, F)
        h.cyl((s * .72, .98, -.7), (s * .66, .48, .2), .04, F)
        h.cyl((s * .72, .98, -.7), (s * .5, .92, -1.85), .045, F)
        h.cyl((s * .72, .98, -.7), (s * .6, 1.62, -.25), .045, F)              # ロールケージ
        h.cyl((s * .6, 1.62, -.25), (s * .6, 1.62, .65), .045, F)
        h.cyl((s * .6, 1.62, .65), (s * .72, .98, .75), .045, F)
        h.cyl((s * .6, 1.62, .65), (s * .6, .7, 1.75), .045, F)
        h.cyl((s * .72, .98, .75), (s * .6, .7, 1.9), .045, F)
        for z in (-1.45, 1.45):                                                # 懸架と泥除け
            h.cyl((s * .75, .48, z), (s * .5, .95, z), .055, "yellow")
            h.cyl((s * .76, .42, z), (s * .4, .52, z - .2), .03, "steel")
            h.box(s * .68, 1.02, z - .34, s * 1.04, 1.07, z + .34, C)
            h.beam((s * .86, 1.04, z - .32), (s * .86, .85, z - .52), .36, .05, C)
            h.beam((s * .86, 1.04, z + .32), (s * .86, .85, z + .52), .36, .05, C)
            h.cyl((s * .55, .95, z), (s * .72, 1.03, z), .025, F)
        h.box(s * .58, .55, -.55, s * .68, .92, .65, C, decal="rivets", decal_faces="ew")    # 側板
    for a, z in ((.66, -1.9), (.72, -.7), (.6, -.25), (.6, .65), (.6, 1.75), (.66, 1.9)):
        y = {-1.9: .48, -.7: .98, -.25: 1.62, .65: 1.62, 1.75: .7, 1.9: .48}[z]
        h.cyl((-a, y, z), (a, y, z), .045, F)
    h.beam((0, .9, -1.9), (0, 1.05, -.75), 1.0, .08, C)                        # 鼻先
    h.box(-.5, .6, -1.85, .5, .9, -1.2, C, decal="panel")
    h.box(-.55, .78, -.82, .55, 1.04, -.68, D)
    h.box(-.3, .9, -.7, .3, 1.0, -.66, "dark_grey")
    h.cyl((-.32, .95, -.68), (-.32, .95, -.48), .025, F)                       # ハンドル
    for x1, y1, x2, y2 in ((-.48, .95, -.16, .95), (-.48, .95, -.32, 1.1), (-.32, 1.1, -.16, .95)):
        h.cyl((x1, y1, -.47), (x2, y2, -.47), .022, F)
    for x in (-.32, .32):
        h.box(x - .22, .52, -.2, x + .22, .66, .3, "canvas")
        h.beam((x, .62, .25), (x, 1.22, .45), .42, .1, "canvas")
    h.box(-.45, .52, .95, .45, 1.0, 1.55, "gunmetal", decal="vents")           # 後部エンジン
    for x in (-.25, .25):
        h.cyl((x, .9, 1.55), (x, .9, 1.98), .07, "burnt")
    bumper(h, .66, .62, -2.1)
    headlights(h, .42, .84, -1.92)
    taillights(h, .5, .8, 1.9)
    for x in (-.45, -.15, .15, .45):
        h.box(x - .08, 1.66, -.3, x + .08, 1.76, -.2, F)
        h.box(x - .06, 1.68, -.33, x + .06, 1.74, -.29, "white", glow=True)
    jerry(h, -.72, 1.0, 1.0)
    jerry(h, .72, 1.0, 1.0, "tan")
    h.cyl((0, 1.15, 1.6), (0, 1.3, 1.75), .34, "rubber", decal="tread", decal_faces="ud")
    antenna(h, -.62, .95, 1.7, 2.1)
    r = Model()                                                                # pivot=(0,1.66,.15)
    r.cyl((0, -.04, 0), (0, .05, 0), .3, D)
    r.cyl((0, .03, 0), (0, .18, 0), .05, "gunmetal")
    g = Model()
    g.box(-.05, -.07, -.22, .05, .07, .24, "gunmetal", decal="rivets", decal_faces="ew")
    g.cyl((0, 0, -.2), (0, 0, -.62), .035, "black", decal="holes")
    g.cyl((0, 0, -.6), (0, 0, -.94), .018, "gunmetal")
    g.cyl((0, 0, -.92), (0, 0, -1.0), .028, "black")
    g.box(-.035, -.1, .22, .035, .04, .42, "black")
    g.box(.05, -.14, -.12, .18, .04, .1, "olive", decal="label", decal_faces="nse")
    return {"hull": h, "ring": r, "gun": g}


# ---------------------------------------------------------------- 偵察オートバイ
def recon_bike():
    C, D = "olive", "olive_dark"
    h = Model()
    for z in (-.74, .74):
        h.wheel(0, .36, z, .36, .13, hub="gunmetal")
        for k in range(4):                                                     # スポーク
            for s in h.sides():
                h.box(s * .074, .2, z - .012, s * .086, .52, z + .012, "steel", rot=(45 * k, 0, 0), at=(s * .08, .36, z))
    for s in h.sides():
        h.cyl((s * .11, .36, -.74), (s * .11, .98, -.5), .032, "polished")     # 前フォーク
        h.cyl((s * .11, .68, -.62), (s * .11, .98, -.5), .045, "black")
        h.cyl((s * .11, .36, .74), (s * .11, .52, .12), .032, "gunmetal")      # スイングアーム
        h.cyl((s * .13, .46, .66), (s * .15, .78, .46), .035, "steel")
        h.cyl((0, .9, -.46), (s * .16, .45, -.12), .028, "black")
        h.cyl((s * .16, .45, -.12), (s * .14, .45, .3), .028, "black")
        h.cyl((s * .14, .45, .3), (s * .1, .76, .55), .028, "black")
        h.box(s * .14, .34, .02, s * .3, .38, .12, "rubber", decal="ribs")     # ステップ
        h.box(s * .2, .34, .5, s * .3, .38, .58, "rubber")
        h.cyl((s * .05, 1.0, -.48), (s * .34, 1.04, -.44), .022, "black")      # ハンドル
        h.cyl((s * .34, 1.04, -.44), (s * .44, 1.03, -.42), .03, "rubber")
        h.box(s * .26, 1.0, -.53, s * .42, 1.02, -.51, "steel")
        h.box(s * .33, 1.04, -.53, s * .45, 1.13, -.5, "black")                # ミラー
        h.box(s * .12, .66, -.38, s * .2, .9, .02, C, decal="panel")           # タンク横の覆い
        h.box(s * .16, .46, .58, s * .34, .76, .98, "canvas", decal="rivets", decal_faces="ew")   # 側面鞄
        h.box(s * .22, .7, .6, s * .35, .75, .96, "leather")
        h.box(s * .24, .98, -.63, s * .3, 1.02, -.6, "orange", glow=True)
    h.box(-.13, .34, -.3, .13, .62, .16, "gunmetal", decal="vents", decal_faces="ew")   # エンジン
    h.cyl((-.17, .44, -.05), (.17, .44, -.05), .11, "steel")
    h.cyl((0, .55, -.2), (0, .72, -.3), .09, "dark_grey")
    h.box(-.14, .26, -.32, .14, .32, .18, D, decal="ribs")                      # アンダーガード
    h.box(-.15, .7, -.4, .15, .9, .0, C, decal="panel", decal_faces="u")        # 燃料タンク
    h.cyl((0, .9, -.22), (0, .94, -.22), .05, "steel")
    h.box(-.11, .76, -.02, .11, .86, .42, "leather")                            # 前席
    h.box(-.11, .82, .4, .11, .92, .66, "leather")                              # 後席
    h.box(-.13, .66, .0, .13, .76, .66, D)
    h.beam((0, .76, .66), (0, .9, 1.02), .2, .05, C)                            # 後フェンダー
    h.box(-.22, .86, .68, .22, .9, 1.04, "gunmetal", decal="ribs")              # 荷台
    h.box(-.2, .89, .72, .2, 1.06, 1.02, C, decal="rivets")
    for z, y in ((-.9, .76), (-.74, .8), (-.58, .76)):
        h.box(-.09, y - .02, z - .1, .09, y + .02, z + .1, C)                   # 前フェンダー
    h.box(-.14, .86, -.66, .14, 1.04, -.54, C)                                  # ライトカウル
    h.box(-.08, .9, -.69, .08, 1.0, -.65, "white", glow=True)
    h.beam((0, 1.04, -.66), (0, 1.29, -.57), .3, .025, "glass")                 # 風防
    h.box(-.08, 1.0, -.52, .08, 1.09, -.42, "black")
    h.box(-.06, 1.085, -.5, .06, 1.1, -.44, "lens_green")
    h.box(-.07, .56, 1.01, .07, .64, 1.07, "black")
    h.box(-.05, .7, 1.04, .05, .77, 1.09, "lens_red", glow=True)
    h.cyl((.17, .42, -.2), (.19, .44, .35), .03, "burnt")                       # 排気管
    h.cyl((.19, .44, .35), (.2, .6, 1.02), .055, "steel")
    h.cyl((-.27, .8, .4), (-.27, .82, .86), .035, "black")                    # 小銃入れ
    h.cyl((-.27, .8, .08), (-.27, .8, .42), .016, "gunmetal")
    h.cyl((-.26, 1.1, .86), (.26, 1.1, .86), .08, "canvas_tan")                 # 巻いた寝袋
    for x in (-.14, .14):
        h.box(x - .025, 1.01, .77, x + .025, 1.19, .95, "leather")
    h.cyl((-.18, .9, .98), (-.18, 1.3, 1.02), .012, "black")
    return {"hull": h}


BUILD = {f.__name__: f for f in (stryker, btr82a, type96, humvee, mrap, technical, rocket_technical, himars,
                                 caesar, pantsir, sam_truck, buggy, recon_bike)}
