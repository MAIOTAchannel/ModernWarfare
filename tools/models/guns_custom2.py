"""個別設計の追加の銃。関数は (Gun, look) を受け取り取付点を返す(guns_extra.py の rpg7 などと同じ)。
guns_extra の途中から読まれるので、部品の関数は呼ばれた時に `import models.guns_extra as g` で使う"""
import math

from models.firearms import bx, trigger

K, G, S = "black", "gunmetal", "steel"


def _sights(g, m, p, fz, rz, front="guard", rear="notch"):
    g.front_sight(m, front, fz, p["sight"])
    g.rear_sight(m, rear, rz, p["sight"])


def _ret(y, zm, under=None, side=None, optic=None):
    return dict(optic=optic, muzzle=[y, zm], under=under, side=side)


# ------------------------------------------------------------ 拳銃
def derringer(m, p):
    import models.guns_extra as g
    m.tag = "銃身"
    for y in (.043, .022):
        g.tube(m, y, -.095, -.01, .0105, "polished")
        g.tube(m, y, -.097, -.090, .0085, K)
    bx(m, .004, .030, .038, -.092, -.012, S)
    m.tag = "機関部"
    bx(m, .014, .006, .054, -.012, .040, "polished", decal="panel", decal_faces="ew")
    bx(m, .004, .048, .064, .030, .044, S)
    g.both(m, .014, .020, -.006, .017, .032, .008, S)
    m.tag = "グリップ"
    m.beam((0, .012, .026), (0, -.038, .056), .024, .034, "white")
    m.beam((0, -.030, .052), (0, -.060, .050), .025, .032, "white")
    bx(m, .013, -.068, -.058, .032, .070, "brass")
    m.beam((0, .010, .002), (0, -.020, -.004), .006, .008, K)
    m.tag = "機関部"
    _sights(g, m, p, -.085, .020, "flip")
    return _ret(.043, -.097)


def contender(m, p):
    import models.guns_extra as g
    m.tag = "銃身"
    g.tube(m, .044, -.38, -.06, .012, "polished")
    g.tube(m, .044, -.383, -.375, .009, K)
    bx(m, .004, .054, .062, -.34, -.07, G, decal="rail")
    m.tag = "被筒"
    bx(m, .018, .004, .034, -.19, -.055, "wood")
    m.tag = "機関部"
    bx(m, .018, -.004, .060, -.06, .045, G, decal="panel", decal_faces="ew")
    bx(m, .004, .056, .074, .034, .048, S)
    m.tag = "グリップ"
    m.beam((0, .010, .022), (0, -.100, .062), .032, .044, "wood")
    bx(m, .018, -.110, -.098, .038, .088, "rubber")
    bx(m, .0045, -.036, -.031, -.062, .004, G)
    bx(m, .0045, -.033, .000, -.064, -.058, G)
    m.beam((0, .000, -.026), (0, -.022, -.030), .005, .006, S)
    m.tag = "機関部"
    _sights(g, m, p, -.360, .020, "hood", "peep")
    return _ret(.044, -.383, under=[.004, -.12])


# ------------------------------------------------------------ 散弾銃
def coach(m, p):
    """切り詰めた水平二連(拳銃型の握り)"""
    import models.guns_extra as g
    m.tag = "銃身"
    for x in (-.0125, .0125):
        g.tube(m, .040, -.36, -.11, .0125, "burnt", x=x)
        g.tube(m, .040, -.366, -.352, .0135, G, x=x)
    bx(m, .004, .050, .056, -.355, -.12, K)
    m.tag = "被筒"
    bx(m, .027, .004, .034, -.25, -.13, "leather")
    m.tag = "機関部"
    bx(m, .027, -.006, .054, -.12, .02, G, decal="rivets", decal_faces="ew")
    g.extra(m, ("hammers", .006), p, 0)
    m.tag = "グリップ"
    m.beam((0, .016, .006), (0, -.075, .082), .030, .046, "wood")
    m.beam((0, -.070, .078), (0, -.082, .112), .032, .028, "wood")
    trigger(m, -.040, S)
    m.tag = "機関部"
    g.front_sight(m, "bead", -.345, p["sight"])
    return _ret(.040, -.366, under=[.004, -.19])


def overunder(m, p):
    import models.guns_extra as g
    m.tag = "銃身"
    for y in (.047, .019):
        g.tube(m, y, -.66, -.11, .0115, "gunmetal")
        g.tube(m, y, -.665, -.652, .0125, K)
    bx(m, .004, .058, .063, -.655, -.12, S, decal="vents")
    bx(m, .003, .028, .038, -.65, -.40, K)
    m.tag = "被筒"
    bx(m, .022, -.008, .028, -.37, -.13, "wood", decal="panel", decal_faces="ew")
    m.tag = "機関部"
    bx(m, .021, -.010, .064, -.12, .035, "polished", decal="panel", decal_faces="ew")
    bx(m, .008, .064, .070, -.02, .03, G)
    g.stock(m, "wood", .030, p["zs"], "wood")
    g.grip(m, "wrist", "wood")
    m.tag = "グリップ"
    trigger(m, -.040, "brass")
    m.tag = "機関部"
    g.front_sight(m, "bead", -.64, p["sight"])
    return _ret(.047, -.665, under=[-.008, -.27])


def mts255(m, p):
    """回転弾倉の散弾銃"""
    import models.guns_extra as g
    m.tag = "銃身"
    g.tube(m, .050, -.62, -.16, .014, G)
    g.muzzle(m, "rings", -.625, .013, y=.050)
    m.tag = "弾倉"
    g.tube(m, .022, -.155, -.045, .042, "gunmetal")
    for i in range(5):
        a = math.radians(18 + i * 72)
        x, y = .036 * math.cos(a), .022 + .036 * math.sin(a)
        g.tube(m, y, -.150, -.050, .010, K, x=x)
    m.tag = "機関部"
    bx(m, .012, .064, .074, -.19, .03, K)
    bx(m, .015, -.028, .064, -.045, .07, K, decal="panel", decal_faces="ew")
    bx(m, .014, -.028, .064, -.19, -.155, K)
    bx(m, .012, -.028, -.018, -.17, -.04, K)
    m.tag = "被筒"
    bx(m, .022, .004, .040, -.40, -.19, "polymer_green", decal="vents", decal_faces="ew")
    g.stock(m, "thumb", .058, p["zs"], "polymer_green")
    g.grip(m, "target", K)
    m.tag = "グリップ"
    trigger(m, -.030, K, .046)
    m.tag = "機関部"
    _sights(g, m, p, -.55, .045, "ears", "peep")
    return _ret(.050, -.625, under=[.004, -.30], side=[.022, .022, -.30], optic=[.074, -.07])


def neostead(m, p):
    """上に2本の弾倉管を持つ前後動式ブルパップ"""
    import models.guns_extra as g
    m.tag = "弾倉"
    for x in (-.016, .016):
        g.tube(m, .072, -.30, .24, .0135, G, x=x)
        g.tube(m, .072, -.31, -.295, .0145, K, x=x)
    m.tag = "銃身"
    g.tube(m, .032, -.42, -.10, .013, G)
    g.muzzle(m, "none", -.425, .013, y=.032)
    m.tag = "被筒"
    bx(m, .028, -.012, .046, -.33, -.16, "dark_grey", decal="ribs", decal_faces="ew")
    m.tag = "機関部"
    bx(m, .027, -.010, .058, -.11, .10, K, decal="panel", decal_faces="ew")
    bx(m, .029, -.040, .064, .10, .27, K)
    bx(m, .030, -.090, .086, .27, .29, "rubber", decal="grille", decal_faces="s")
    bx(m, .010, .082, .098, -.20, .10, K, decal="rail")
    for z in (-.19, .08):
        bx(m, .006, .058, .086, z, z + .02, K)
    g.grip(m, "straight", K)
    bx(m, .010, -.104, -.092, -.080, .030, K)
    m.beam((0, -.098, -.076), (0, -.008, -.098), .020, .014, K)
    m.tag = "グリップ"
    m.beam((0, .000, -.038), (0, -.026, -.044), .006, .008, S)
    m.tag = "機関部"
    _sights(g, m, p, -.175, .07, "flip", "peep")
    return _ret(.032, -.425, under=[-.012, -.25], side=[.028, .030, -.25])


# ------------------------------------------------------------ 発射器
def bazooka(m, p):
    import models.guns_extra as g
    y, C = .052, "olive"
    m.tag = "銃身"
    g.tube(m, y, -.62, .46, .036, C)
    m.cyl((0, y, -.60), (0, y, -.66), .037, C, r2=.050, steps=3)
    g.tube(m, y, -.665, -.66, .040, K)
    g.tube(m, y, .44, .47, .044, "olive_dark")
    for z in (-.34, -.02, .30):
        g.tube(m, y, z, z + .022, .040, "olive_dark")
    m.tag = "機関部"
    bx(m, .012, -.008, .018, -.10, .10, C)
    m.box(-.046, .060, .14, -.034, .090, .18, "yellow")
    m.tag = "グリップ"
    g.grip(m, "wrist", "wood")
    trigger(m, -.040, G)
    m.beam((0, .016, -.26), (0, -.075, -.25), .026, .032, "wood")
    m.tag = "銃床"
    m.beam((0, .016, .12), (0, -.070, .22), .022, .030, "wood")
    bx(m, .022, -.086, -.060, .19, .29, "wood")
    _sights(g, m, p, -.40, .06, "guard", "peep")
    return _ret(y, -.665)


def rpg26(m, p):
    import models.guns_extra as g
    y, C = .048, "olive_dark"
    m.tag = "銃身"
    g.tube(m, y, -.34, .34, .030, C)
    g.tube(m, y, -.40, -.32, .040, "tan")
    g.tube(m, y, .32, .40, .040, "tan")
    g.tube(m, y, -.403, -.398, .030, "rubber")
    g.tube(m, y, .398, .403, .030, "rubber")
    g.tube(m, y, -.18, -.155, .033, "red")
    m.tag = "機関部"
    bx(m, .008, .076, .090, -.10, .06, K)
    m.box(.028, .030, -.10, .033, .066, .10, "white", decal="label", decal_faces="e")
    m.tag = "グリップ"
    bx(m, .012, -.006, .020, -.05, .03, K)
    bx(m, .005, -.026, -.006, -.026, -.014, S)
    m.tag = "銃床"
    m.beam((0, .016, -.30), (0, .016, .30), .006, .008, "canvas_tan")
    for z in (-.30, .28):
        bx(m, .006, .014, .022, z, z + .02, S)
    _sights(g, m, p, -.28, .03, "hood", "peep")
    return _ret(y, -.403)


def rpg29(m, p):
    import models.guns_extra as g
    y, C = .052, "polymer_green"
    m.tag = "銃身"
    g.tube(m, y, -.66, .40, .040, C)
    g.tube(m, y, -.68, -.65, .048, K)
    g.tube(m, y, -.683, -.678, .036, "burnt")
    g.tube(m, y, .40, .62, .046, "olive_dark")
    m.cyl((0, y, .60), (0, y, .68), .046, G, r2=.064, steps=3)
    for z in (-.42, .16, .39):
        g.tube(m, y, z, z + .028, .050, G)
    m.tag = "機関部"
    m.box(-.082, .064, -.14, -.038, .112, -.02, "dark_grey", decal="panel", decal_faces="w")
    m.box(-.072, .072, -.150, -.048, .104, -.138, "lens_red")
    m.tag = "グリップ"
    bx(m, .014, -.004, .016, -.08, .05, G)
    g.grip(m, "hk", K)
    trigger(m, -.038, K)
    m.tag = "銃床"
    bx(m, .012, -.060, .016, .20, .23, G)
    bx(m, .040, -.072, -.056, .18, .26, "rubber")
    for s in (-1, 1):
        m.beam((s * .012, .018, -.46), (s * .020, .010, -.26), .008, .010, S)
    _sights(g, m, p, -.50, .06, "ears", "notch")
    return _ret(y, -.683, side=[.040, y, -.28])


def smaw(m, p):
    import models.guns_extra as g
    y, C = .056, "camo_desert"
    m.tag = "銃身"
    g.tube(m, y, -.40, .26, .048, C)
    g.tube(m, y, -.43, -.40, .056, "tan")
    g.tube(m, y, -.433, -.428, .042, K)
    g.tube(m, y, .26, .56, .058, "tan")                  # 後ろに継ぐ弾筒
    g.tube(m, y, .54, .57, .068, "olive_dark")
    g.tube(m, .056, -.32, .04, .011, G, x=.062)          # 測距用の小銃
    m.box(.044, .048, -.24, .056, .064, -.20, G)
    m.box(.044, .048, -.02, .056, .064, .02, G)
    m.tag = "機関部"
    m.box(-.086, .060, -.16, -.046, .118, .00, "dark_grey", decal="panel", decal_faces="w")
    m.box(-.078, .072, -.170, -.054, .106, -.158, "lens_blue")
    bx(m, .014, -.010, .012, -.20, .08, K)
    m.tag = "グリップ"
    g.grip(m, "ar", K)
    trigger(m, -.038, K)
    m.beam((0, -.006, -.17), (0, -.105, -.19), .028, .034, K)
    m.tag = "銃床"
    bx(m, .028, -.050, .010, .14, .22, "rubber")
    _sights(g, m, p, -.30, .05, "guard", "peep")
    return _ret(y, -.433)


def javelin(m, p):
    import models.guns_extra as g
    y = .068
    m.tag = "銃身"
    g.tube(m, y, -.46, .42, .072, "tan")
    g.tube(m, y, -.54, -.45, .098, "olive_dark")
    g.tube(m, y, -.545, -.538, .070, "lens_blue")
    g.tube(m, y, .40, .50, .094, "olive_dark")
    g.tube(m, y, .498, .505, .060, K)
    for z in (-.30, .24):
        g.tube(m, y, z, z + .03, .078, G)
    m.tag = "機関部"                                     # 左の大きな指揮装置
    m.box(-.200, -.020, -.20, -.078, .100, .03, "sand", decal="panel", decal_faces="w")
    m.box(-.180, .006, -.232, -.100, .076, -.20, "dark_grey")
    m.box(-.170, .016, -.240, -.110, .066, -.232, "lens_red")
    m.box(-.170, .030, .030, -.110, .070, .075, "rubber")
    for x in (-.214, -.090):
        m.box(x, -.060, -.12, x + .014, .030, -.07, K)
    bx(m, .018, -.014, .004, -.14, .08, G)
    m.tag = "グリップ"
    m.beam((0, -.008, .014), (0, -.112, .040), .030, .040, K)
    trigger(m, -.038, K)
    m.tag = "銃床"
    bx(m, .034, -.075, .002, .18, .26, "rubber")
    _sights(g, m, p, -.36, .06, "guard", "notch")
    return _ret(y, -.545)


def gm94(m, p):
    """上の弾倉管を持つ前後動式の擲弾銃"""
    import models.guns_extra as g
    m.tag = "銃身"
    g.tube(m, .030, -.36, -.08, .025, "gunmetal")
    g.tube(m, .030, -.372, -.355, .029, K)
    m.tag = "弾倉"
    g.tube(m, .084, -.30, .08, .023, "dark_grey")
    g.tube(m, .084, -.312, -.30, .026, G)
    m.tag = "被筒"
    bx(m, .030, -.006, .056, -.25, -.12, K, decal="ribs", decal_faces="ew")
    m.tag = "機関部"
    bx(m, .024, .000, .068, -.08, .08, "olive_dark", decal="panel", decal_faces="ew")
    bx(m, .020, .068, .100, .02, .08, "olive_dark")
    m.tag = "銃床"
    for s in (-1, 1):
        m.beam((s * .020, .050, .08), (s * .020, .030, .27), .007, .014, S)
    bx(m, .026, -.050, .056, .265, .285, "rubber")
    g.grip(m, "ar", K)
    m.tag = "グリップ"
    trigger(m, -.036, K, .048)
    m.tag = "機関部"
    _sights(g, m, p, -.33, .055, "ears", "notch")
    return _ret(.030, -.372, under=[-.006, -.18], side=[.030, .030, -.18])


def hk69(m, p):
    import models.guns_extra as g
    m.tag = "銃身"
    g.tube(m, .048, -.30, -.04, .026, K)
    g.tube(m, .048, -.306, -.295, .029, G)
    m.tag = "被筒"
    bx(m, .022, .002, .028, -.17, -.05, "polymer_green")
    m.tag = "機関部"
    bx(m, .022, -.004, .062, -.04, .07, G, decal="rivets", decal_faces="ew")
    bx(m, .004, .060, .082, .050, .064, S)
    m.tag = "銃床"
    for s in (-1, 1):
        g.tube(m, .030, .07, .27, .0045, S, x=s * .022)
    bx(m, .028, -.048, .052, .27, .285, K)
    g.grip(m, "hk", "polymer_green")
    m.tag = "グリップ"
    trigger(m, -.038, K, .046)
    m.tag = "機関部"
    _sights(g, m, p, -.27, .02, "hood", "wings")
    return _ret(.048, -.306, under=[.002, -.11])


def rg6(m, p):
    import models.guns_extra as g
    m.tag = "銃身"
    g.tube(m, .062, -.34, -.19, .023, "olive_dark")
    g.tube(m, .062, -.348, -.335, .026, K)
    m.tag = "弾倉"
    for i in range(6):
        a = math.radians(90 + i * 60)
        x, y = .046 * math.cos(a), .016 + .046 * math.sin(a)
        g.tube(m, y, -.19, -.055, .021, G, x=x)
    g.tube(m, .016, -.20, -.045, .026, K)
    m.tag = "機関部"
    bx(m, .018, -.030, .062, -.045, .05, "dark_grey", decal="panel", decal_faces="ew")
    bx(m, .010, .086, .094, -.19, .03, K)
    bx(m, .010, .050, .090, .00, .03, K)
    m.tag = "銃床"
    m.beam((0, .040, .05), (0, .040, .26), .016, .018, S)
    bx(m, .022, -.052, .064, .26, .28, "rubber")
    g.grip(m, "straight", "wood")
    m.tag = "グリップ"
    trigger(m, -.030, G, .046)
    m.beam((0, -.028, -.17), (0, -.100, -.165), .026, .030, "wood")
    m.tag = "機関部"
    _sights(g, m, p, -.30, .015, "guard", "peep")
    return _ret(.062, -.348)


def pzf60(m, p):
    import models.guns_extra as g
    y = .050
    m.tag = "銃身"
    g.tube(m, y, -.30, .42, .022, "tan")
    g.tube(m, y, .41, .43, .027, G)
    m.tag = "弾倉"                                       # 前に差した大きな弾頭
    g.tube(m, y, -.36, -.30, .030, G)
    m.cyl((0, y, -.36), (0, y, -.48), .030, "olive_dark", r2=.076, steps=4)
    g.tube(m, y, -.52, -.48, .076, "olive_dark")
    m.cyl((0, y, -.52), (0, y, -.66), .076, "olive_dark", r2=.010, steps=5)
    m.tag = "機関部"
    bx(m, .006, .070, .120, -.20, -.19, K)               # 起こした照門板
    bx(m, .012, .068, .082, -.10, -.02, G)
    m.tag = "グリップ"
    bx(m, .012, -.004, .030, -.05, .03, "tan")
    bx(m, .005, -.030, -.004, -.032, -.018, S)
    m.tag = "銃床"
    bx(m, .024, .022, .030, .08, .30, "leather")
    _sights(g, m, p, -.28, -.02, "guard", "notch")
    return _ret(y, -.66)


CUSTOM = dict(derringer=derringer, contender=contender, coach=coach, overunder=overunder, mts255=mts255,
              neostead=neostead, bazooka=bazooka, rpg26=rpg26, rpg29=rpg29, smaw=smaw, javelin=javelin,
              gm94=gm94, hk69=hk69, rg6=rg6, pzf60=pzf60)
