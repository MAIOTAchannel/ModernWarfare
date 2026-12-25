"""銃の部品。原点=取付点: 照準器はレール面の上、銃口は銃口先端(前へ伸びる)、下部は被筒の下面(下へ伸びる)、側面は右側面(右へ張り出す)"""
import math

from models.firearms import bx, dot, frame
from mwkit import Model


def red_dot():
    m = Model()
    bx(m, .014, 0, .009, -.03, .03, "black", decal="rail")
    bx(m, .012, .009, .016, -.022, .022, "gunmetal")
    for i in range(8):                                  # 筒(中は素通し)。覗いたときに視界を狭めないよう薄く短くする
        a = math.radians(45 * i + 22.5)
        c = (.0245 * math.cos(a), .036 + .0245 * math.sin(a))
        m.box(c[0] - .0106, c[1] - .0013, -.020, c[0] + .0106, c[1] + .0013, .020, "black", rot=(0, 0, 45 * i + 112.5), at=(c[0], c[1], 0))
    m.box(.024, .029, -.006, .034, .041, .006, "dark_grey", decal="ribs")
    bx(m, .005, .061, .066, -.005, .005, "dark_grey")
    dot(m, -.01, .036)
    return m


def holo():
    m = Model()
    bx(m, .017, 0, .009, -.040, .030, "black", decal="rail")
    bx(m, .024, .009, .013, -.040, .030, "black")
    m.box(-.030, .003, -.005, -.022, .012, .022, "gunmetal")
    for s in m.sides():                                 # 薄い枠の広い窓
        m.box(s * .0265, .013, -.034, s * .030, .060, -.004, "black")
    bx(m, .030, .060, .0632, -.034, -.004, "black")
    dot(m, -.012, .037)
    for a in range(0, 360, 30):                         # 照準環
        x, y = .0100 * math.cos(math.radians(a)), .037 + .0100 * math.sin(math.radians(a))
        m.box(x - .0006, y - .0006, -.012, x + .0006, y + .0006, -.0112, "lens_red", glow=True)
    return m


def acog():
    m = Model()
    bx(m, .013, 0, .011, -.035, .03, "black", decal="rail")
    bx(m, .009, .011, .022, -.028, .02, "gunmetal")
    m.cyl((0, .037, -.075), (0, .037, -.04), .021, "black")
    m.cyl((0, .037, -.04), (0, .037, .035), .016, "black")
    m.cyl((0, .037, .035), (0, .037, .062), .0185, "black")
    m.cyl((0, .037, -.0765), (0, .037, -.0745), .0165, "lens_blue")
    m.cyl((0, .037, .0605), (0, .037, .0635), .0145, "glass")
    bx(m, .004, .053, .058, -.05, .03, "red")
    m.cyl((.014, .037, 0), (.025, .037, 0), .007, "dark_grey")
    return m


def sniper_scope():
    m = Model()
    for z in (-.055, .04):
        bx(m, .013, 0, .030, z - .009, z + .009, "gunmetal")
        m.box(.010, .010, z - .006, .021, .018, z + .006, "steel")
    m.cyl((0, .042, -.17), (0, .042, -.10), .0265, "black")
    m.cyl((0, .042, -.10), (0, .042, -.08), .0265, "black", r2=.0155, steps=3)
    m.cyl((0, .042, -.08), (0, .042, .075), .0155, "black")
    m.cyl((0, .042, .075), (0, .042, .14), .021, "black")
    m.cyl((0, .042, -.172), (0, .042, -.168), .0215, "lens_blue")
    m.cyl((0, .042, .138), (0, .042, .1415), .0165, "glass")
    m.cyl((0, .055, -.005), (0, .073, -.005), .011, "dark_grey", decal="ribs")
    m.cyl((.013, .042, -.005), (.032, .042, -.005), .011, "dark_grey")
    m.cyl((0, .042, .085), (0, .042, .097), .0235, "dark_grey", decal="ribs")
    return m


def thermal_scope():
    m = Model()
    bx(m, .017, 0, .012, -.05, .045, "black", decal="rail")
    bx(m, .025, .012, .064, -.065, .035, "dark_grey", decal="panel")
    m.cyl((0, .038, -.105), (0, .038, -.065), .0235, "black")
    m.cyl((0, .038, -.107), (0, .038, -.104), .019, "lens_red")
    m.cyl((0, .038, .035), (0, .038, .075), .018, "rubber")
    m.cyl((0, .038, .073), (0, .038, .0765), .0135, "lens_green")
    for i in range(3):
        bx(m, .005, .064, .069, -.04 + i * .022, -.028 + i * .022, "steel" if i else "red")
    m.box(-.032, .02, -.045, -.025, .052, .01, "black", decal="vents")
    return m


def suppressor():
    m = Model()
    m.cyl((0, 0, .012), (0, 0, -.006), .0135, "gunmetal", decal="ribs")
    m.cyl((0, 0, -.006), (0, 0, -.165), .0185, "black")
    m.cyl((0, 0, -.165), (0, 0, -.172), .0155, "gunmetal")
    m.cyl((0, 0, -.1725), (0, 0, -.1715), .005, "dark_grey")
    for z in (-.03, -.145):
        m.cyl((0, 0, z), (0, 0, z - .005), .0194, "gunmetal")
    return m


def compensator():
    m = Model()
    m.cyl((0, 0, .008), (0, 0, -.006), .0125, "gunmetal")
    bx(m, .0145, -.0145, -.004, -.055, -.006, "black")
    for s in (-1, 1):
        m.box(s * .0085, -.004, -.055, s * .0145, .0145, -.006, "black")
    for i in range(4):                                  # 上へ抜ける切り欠き
        bx(m, .0145, .008, .0145, -.0165 - i * .0125, -.0105 - i * .0125, "gunmetal")
    return m


def flash_hider():
    m = Model()
    m.cyl((0, 0, .008), (0, 0, -.012), .0125, "steel")
    for i in range(3):
        z = -.012 - i * .022
        bx(m, .025, -.014, .014, z - .009, z, "gunmetal")
        bx(m, .009, -.0095, .0095, z - .022, z - .009, "black")
    bx(m, .021, -.012, .012, -.084, -.078, "gunmetal")
    return m


def vertical_grip():
    m = Model()
    bx(m, .013, -.010, 0, -.022, .022, "black", decal="rail")
    bx(m, .0125, -.082, -.010, -.0125, .0125, "black", decal="ribs")
    bx(m, .0145, -.088, -.082, -.0145, .0145, "dark_grey")
    return m


def angled_grip():
    m = Model()
    bx(m, .013, -.009, 0, -.065, .05, "black", decal="rail")
    m.beam((0, -.012, -.055), (0, -.036, .035), .024, .022, "black", decal="ribs")
    bx(m, .012, -.045, -.009, .026, .046, "black")
    return m


def bipod():
    m = Model()
    bx(m, .014, -.012, 0, -.02, .02, "black", decal="rail")
    bx(m, .020, -.024, -.012, -.009, .009, "gunmetal")
    for s in (-1, 1):
        m.beam((s * .016, -.02, 0), (s * .052, -.125, -.018), .010, .010, "black")
        m.beam((s * .052, -.125, -.018), (s * .068, -.170, -.026), .0075, .0075, "steel")
        m.box(s * .060, -.177, -.036, s * .078, -.168, -.016, "rubber")
    return m


def laser_sight():
    m = Model()
    m.box(0, -.010, -.02, .006, .010, .02, "gunmetal", decal="rail")
    m.box(.006, -.013, -.036, .030, .013, .030, "black", decal="panel")
    m.cyl((.018, .002, -.041), (.018, .002, -.036), .0075, "dark_grey")
    m.cyl((.018, .002, -.0425), (.018, .002, -.0405), .004, "lens_red", glow=True)
    m.box(.012, .013, -.01, .024, .017, .008, "red")
    return m


def flashlight():
    m = Model()
    m.box(0, -.008, -.012, .009, .008, .012, "gunmetal", decal="rail")
    m.cyl((.021, 0, -.02), (.021, 0, .042), .0115, "black", decal="ribs")
    m.cyl((.021, 0, -.05), (.021, 0, -.02), .0165, "black")
    m.cyl((.021, 0, -.0515), (.021, 0, -.0495), .013, "white", glow=True)
    m.cyl((.021, 0, .042), (.021, 0, .048), .009, "red")
    return m


def _mag(h, body, tip=None, tape=False, n=1):
    def f():
        m = Model()
        for k in range(n):
            x = (k - (n - 1) / 2) * .034
            y0 = -h / 2
            for i in range(4):                          # 少しずつ前へ曲がる弾倉
                z = -.012 * (3 - i) ** 1.4 / 3
                m.box(x - .013, y0 + h * i / 4, -.032 + z, x + .013, y0 + h * (i + 1) / 4 + .002, .032 + z, body, decal="ribs", decal_faces="ew")
            bx(m, .016, y0 - .008, y0, -.054, .016, "black", x)
            m.cyl((x, h / 2 + .010, .024), (x, h / 2 + .010, -.012), .006, "brass")
            m.cyl((x, h / 2 + .010, -.012), (x, h / 2 + .010, -.030), .005, tip or "copper", r2=.0015, steps=3)
        if tape:
            bx(m, .019 * n, -.012, .012, -.052, .034, "yellow")
        return m
    return f


BUILD = {f.__name__: f for f in (red_dot, holo, acog, sniper_scope, thermal_scope, suppressor, compensator, flash_hider,
                                 vertical_grip, angled_grip, bipod, laser_sight, flashlight)}
BUILD.update(extended_mag=_mag(.24, "gunmetal"), quick_mag=_mag(.15, "black", tape=True, n=2),
             ap_ammo=_mag(.15, "dark_grey", "black"), hollow_point=_mag(.15, "olive_dark", "steel"))

from models.attachments2 import BUILD2, SLOT2                     # noqa: E402
BUILD.update(BUILD2)

_N = {"optic": ("台座", "本体"), "muzzle": ("接合部", "本体"), "under": ("台座", "本体"), "side": ("台座", "本体"), "mag": ("本体", "弾")}


def _sheet(b):
    """三面図用の塊: 全体の外形と、取付側の台座"""
    lo, hi = b().bounds()
    mid = lo + (hi - lo) * .25
    return [("外形", *lo, *hi), ("取付部", lo[0], lo[1], lo[2], hi[0], mid[1], hi[2])]


BLUEPRINTS = {k: _sheet(v) for k, v in BUILD.items()}
# 部品名 → (取付位置, 覗く高さ)
SLOT = {"red_dot": ("optic", .036), "holo": ("optic", .037), "acog": ("optic", 0), "sniper_scope": ("optic", 0), "thermal_scope": ("optic", 0),
        "suppressor": ("muzzle", 0), "compensator": ("muzzle", 0), "flash_hider": ("muzzle", 0),
        "vertical_grip": ("under", 0), "angled_grip": ("under", 0), "bipod": ("under", 0),
        "laser_sight": ("side", 0), "flashlight": ("side", 0)}
SLOT.update(SLOT2)
