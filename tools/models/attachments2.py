"""追加の銃の部品。座標の決まりは attachments.py と同じ(原点=取付点)。BUILD2 / SLOT2 を attachments.py が取り込む"""
import math

from models.firearms import bx, dot, frame
from mwkit import Model

BUILD2, SLOT2 = {}, {}


def part(id, slot=None, h=0):
    def reg(f):
        BUILD2[id] = f
        if slot:
            SLOT2[id] = (slot, h)
        return f
    return reg


def add(id, slot, fn, h=0, *a, **kw):
    """共通の形に引数を渡して登録する"""
    def f():
        m = Model()
        fn(m, *a, **kw)
        return m
    BUILD2[id] = f
    if slot:
        SLOT2[id] = (slot, h)


def ring(m, yc, r, z1, z2, mat, t=.0028, n=8, **kw):
    """中が素通しの多角形の筒"""
    w = r * math.tan(math.pi / n) * 1.08
    for i in range(n):
        a = 360 / n * i + 180 / n
        cx, cy = r * math.cos(math.radians(a)), yc + r * math.sin(math.radians(a))
        m.box(cx - w, cy - t / 2, z1, cx + w, cy + t / 2, z2, mat, rot=(0, 0, a + 90), at=(cx, cy, (z1 + z2) / 2), **kw)


def base(m, hw, top, z1, z2, mat="black"):
    bx(m, hw, 0, .008, z1, z2, mat, decal="rail")
    if top > .008:
        bx(m, hw * .6, .008, top, z1 + .006, z2 - .006, "gunmetal")


def brand(m, yc, z, mat="lens_red", s=.0006, pts=()):
    for x, y in pts:
        m.box(x - s, yc + y - s, z, x + s, yc + y + s, z + .0008, mat, glow=True)


# ================================================================ 照準器(素通し)
@part("micro_dot", "optic", .036)
def micro_dot():
    m = Model()
    base(m, .012, .019, -.018, .018)
    ring(m, .036, .0172, -.013, .013, "black", .004)
    bx(m, .005, .054, .060, -.005, .005, "dark_grey", decal="ribs")
    dot(m, -.008, .036)
    return m


@part("tube_dot", "optic", .036)
def tube_dot():
    m = Model()
    base(m, .013, .014, -.04, .04)
    ring(m, .036, .021, -.055, .050, "gunmetal", .003)
    ring(m, .036, .0235, -.060, -.048, "black", .004)
    ring(m, .036, .023, .042, .054, "black", .004)
    for z in (-.03, .024):
        bx(m, .007, .008, .015, z, z + .012, "black")
    m.cyl((.022, .036, 0), (.033, .036, 0), .007, "dark_grey", decal="ribs")
    dot(m, -.02, .036)
    return m


@part("open_reflex", "optic", .037)
def open_reflex():
    m = Model()
    base(m, .016, .012, -.028, .030, "tan")
    bx(m, .019, .012, .018, -.028, .030, "tan")
    for s in (-1, 1):                                   # 上が丸い一枚レンズの枠
        m.box(s * .020, .018, -.026, s * .0232, .048, -.018, "tan")
        m.beam((s * .0216, .047, -.022), (s * .010, .059, -.022), .0035, .008, "tan")
    bx(m, .011, .0575, .0605, -.026, -.018, "tan")
    bx(m, .006, .018, .022, .016, .028, "black")
    dot(m, -.022, .037)
    return m


@part("panorama_holo", "optic", .037)
def panorama_holo():
    m = Model()
    base(m, .022, .012, -.045, .040)
    bx(m, .034, .010, .016, -.040, .036, "gunmetal", decal="panel")
    for s in (-1, 1):
        m.box(s * .032, .016, -.036, s * .037, .058, -.002, "gunmetal")
        m.box(s * .024, .016, .012, s * .034, .024, .034, "black", decal="ribs")
    bx(m, .037, .058, .063, -.036, -.002, "gunmetal")
    dot(m, -.014, .037)
    brand(m, .037, -.012, pts=[(x, 0) for x in (-.016, -.012, -.008, .008, .012, .016)] + [(0, -.008), (0, -.012)])
    return m


@part("boxed_reflex", "optic", .036)
def boxed_reflex():
    m = Model()
    base(m, .018, .014, -.034, .034, "polymer_green")
    frame(m, -.034, .016, .036, .020, .0045, "polymer_green")
    bx(m, .029, .0605, .064, -.046, .022, "black")      # 張り出したひさし
    for s in (-1, 1):
        m.box(s * .025, .022, -.044, s * .029, .064, -.030, "black")
    dot(m, -.01, .036)
    return m


@part("ring_dot", "optic", .037)
def ring_dot():
    m = Model()
    base(m, .015, .010, -.030, .030)
    ring(m, .037, .031, -.022, .016, "black", .0042, 12)
    ring(m, .037, .033, -.008, .002, "red", .0022, 12)
    bx(m, .010, .003, .010, -.022, .016, "black")
    m.box(.028, .020, -.012, .040, .034, .008, "dark_grey", decal="ribs")
    dot(m, -.006, .037)
    brand(m, .037, -.005, pts=[(0, .010), (0, -.010), (.010, 0), (-.010, 0)])
    return m


@part("ghost_ring", "optic", .036)
def ghost_ring():
    m = Model()
    base(m, .025, .012, .020, .056)
    ring(m, .036, .015, .040, .046, "black", .0038, 10)
    bx(m, .0035, .008, .0215, .040, .046, "black")
    for s in (-1, 1):
        m.box(s * .019, .008, .036, s * .025, .050, .052, "gunmetal")
    base(m, .010, .010, -.070, -.046)
    bx(m, .0016, .010, .036, -.060, -.056, "black")
    bx(m, .0018, .0345, .036, -.0561, -.0552, "white", glow=True)
    for s in (-1, 1):
        m.box(s * .010, .008, -.066, s * .013, .044, -.052, "black")
    return m


@part("peep_sight", "optic", .036)
def peep_sight():
    m = Model()
    base(m, .012, .026, .028, .050)
    ring(m, .036, .0085, .036, .042, "gunmetal", .006, 8)
    m.cyl((.012, .018, .039), (.026, .018, .039), .008, "dark_grey", decal="ribs")
    base(m, .012, .021, -.075, -.050)
    ring(m, .036, .016, -.066, -.059, "black", .003, 10)
    bx(m, .0013, .014, .036, -.064, -.061, "steel")
    return m


@part("tritium_irons", "optic", .037)
def tritium_irons():
    m = Model()
    base(m, .013, .010, .024, .048)
    for s in (-1, 1):
        m.box(s * .0045, .010, .032, s * .017, .037, .042, "black")
        m.box(s * .0085, .031, .0418, s * .0115, .034, .043, "lens_green", glow=True)
    bx(m, .017, .010, .024, .032, .042, "black")
    base(m, .008, .010, -.060, -.040)
    bx(m, .003, .010, .037, -.054, -.047, "black")
    bx(m, .0015, .0335, .0365, -.047, -.0462, "lens_green", glow=True)
    return m


@part("bead_rib", "optic", .036)
def bead_rib():
    m = Model()
    bx(m, .007, 0, .006, -.085, .060, "black", decal="rail")
    for z in (-.072, -.042, -.012, .018):
        bx(m, .003, .006, .024, z, z + .007, "steel")
    bx(m, .008, .024, .028, -.085, .040, "steel", decal="vents", decal_faces="u")
    bx(m, .002, .028, .033, -.082, -.076, "steel")
    bx(m, .0038, .0322, .0398, -.0835, -.0765, "brass")
    return m


@part("pistol_mini", "optic", .036)
def pistol_mini():
    m = Model()
    base(m, .012, 0, -.016, .022)
    bx(m, .013, .008, .022, -.002, .022, "black", decal="panel")
    bx(m, .013, .008, .0215, -.016, -.002, "black")
    for s in (-1, 1):
        m.box(s * .0125, .0215, -.016, s * .0155, .047, -.008, "black")
    bx(m, .0155, .047, .050, -.016, -.008, "black")
    dot(m, -.012, .036)
    return m


@part("pistol_closed", "optic", .037)
def pistol_closed():
    m = Model()
    base(m, .014, .022, -.022, .022, "gunmetal")
    frame(m, -.022, .022, .037, .0145, .0042, "gunmetal")
    bx(m, .010, .0558, .0595, -.012, .014, "black", decal="ribs")
    m.box(.0185, .028, -.006, .024, .040, .008, "red")
    dot(m, -.014, .037)
    return m


@part("pistol_target", "optic", .036)
def pistol_target():
    m = Model()
    base(m, .012, .016, .006, .034, "steel")
    for s in (-1, 1):
        m.box(s * .004, .016, .016, s * .022, .036, .024, "black")
        m.box(s * .020, .016, .016, s * .025, .044, .028, "steel")
    bx(m, .022, .016, .025, .016, .028, "black")
    m.cyl((.024, .021, .022), (.034, .021, .022), .006, "brass")
    base(m, .007, .012, -.052, -.032, "steel")
    bx(m, .0022, .012, .036, -.047, -.040, "black")
    bx(m, .0024, .033, .036, -.040, -.0392, "orange", glow=True)
    return m


@part("aa_ring", "optic", .037)
def aa_ring():
    m = Model()
    base(m, .014, .012, -.060, -.030)
    z = -.046
    ring(m, .037, .034, z, z + .004, "steel", .0022, 16)
    ring(m, .037, .017, z, z + .004, "steel", .0016, 12)
    for s in (-1, 1):
        m.box(s * .005, .0366, z + .001, s * .034, .0374, z + .0022, "steel")
    bx(m, .0004, .042, .071, z + .001, z + .0022, "steel")
    bx(m, .0011, .012, .032, z + .001, z + .003, "steel")
    dot(m, z, .037, "orange")
    base(m, .010, .024, .032, .050)
    ring(m, .037, .0095, .038, .043, "black", .0045)
    return m


@part("chevron_reflex", "optic", .036)
def chevron_reflex():
    m = Model()
    base(m, .015, .011, -.032, .032, "dark_grey")
    bx(m, .018, .008, .014, -.032, .012, "dark_grey")
    for s in (-1, 1):                                   # 六角形の窓
        m.beam((s * .012, .0135, -.02), (s * .025, .036, -.02), .004, .016, "dark_grey")
        m.beam((s * .025, .036, -.02), (s * .012, .059, -.02), .004, .016, "dark_grey")
        m.beam((0, .036, -.016), (s * .004, .031, -.016), .0016, .0016, "lens_red", glow=True)
    bx(m, .013, .057, .061, -.028, -.012, "dark_grey")
    return m


@part("solar_dot", "optic", .037)
def solar_dot():
    m = Model()
    base(m, .014, .014, -.030, .034, "polymer_tan")
    frame(m, -.028, .000, .037, .0185, .004, "polymer_tan")
    m.beam((0, .0625, -.028), (0, .0625, -.004), .008, .006, "lens_green", glow=True)    # 集光用の繊維(窓を避けて右側へ下ろす)
    m.beam((0, .0625, -.006), (.0242, .057, -.006), .006, .006, "lens_green", glow=True)
    m.beam((.0242, .059, -.006), (.0242, .016, -.006), .006, .006, "lens_green", glow=True)
    for z in (-.022, -.004):
        bx(m, .007, .0595, .067, z, z + .004, "polymer_tan")
    dot(m, -.012, .037, "lens_green")
    return m


@part("leaf_sight", "optic", .037)
def leaf_sight():
    m = Model()
    base(m, .020, .010, -.028, .030, "olive_dark")
    for s in (-1, 1):
        m.box(s * .017, .010, -.012, s * .021, .078, -.007, "olive_dark")
    bx(m, .021, .074, .078, -.012, -.007, "olive_dark")
    for y in (.037, .052, .064):                        # 距離ごとの横線
        bx(m, .017, y - .0007, y + .0007, -.011, -.009, "yellow")
    dot(m, -.010, .037, "orange")
    bx(m, .006, .010, .030, .018, .028, "gunmetal")
    return m


# ================================================================ 照準器(覗き込み)
def scope_body(m, yc, L, rt, ro, re, mat="black", z=0.0, turret=.012, lens="lens_blue", mounts=True, knob=0, shade=0, band=None):
    """長さ L、筒の半径 rt、対物 ro、接眼 re のスコープ"""
    z1, z2 = z - L * .55, z + L * .45
    a, b = z1 + L * .24, z2 - L * .2
    if mounts:
        for zz in (a + .008, b - .022):
            bx(m, .012, 0, yc - rt + .002, zz, zz + .014, "gunmetal")
    m.cyl((0, yc, a), (0, yc, b), rt, mat)
    m.cyl((0, yc, z1), (0, yc, a), ro, mat)
    m.cyl((0, yc, b), (0, yc, z2), re, mat)
    m.cyl((0, yc, z1 - .002), (0, yc, z1 + .002), ro * .8, lens)
    m.cyl((0, yc, z2 - .002), (0, yc, z2 + .0015), re * .75, "glass")
    mid = (a + b) / 2
    if turret:
        m.cyl((0, yc + rt - .002, mid), (0, yc + rt + turret, mid), .009, "dark_grey", decal="ribs")
        m.cyl((rt - .002, yc, mid), (rt + turret, yc, mid), .009, "dark_grey", decal="ribs")
    if knob:
        m.cyl((-rt + .002, yc, mid), (-rt - knob, yc, mid), .011, "gunmetal", decal="ribs")
    if shade:
        m.cyl((0, yc, z1 - shade), (0, yc, z1), ro * 1.07, "gunmetal")
    if band:
        m.cyl((0, yc, b - .012), (0, yc, b - .002), rt * 1.45, band, decal="ribs")


def prism_2x(m):
    base(m, .014, .016, -.028, .028)
    bx(m, .019, .014, .052, -.022, .022, "gunmetal", decal="panel")
    m.cyl((0, .034, -.040), (0, .034, -.020), .0165, "black")
    m.cyl((0, .034, -.042), (0, .034, -.039), .0125, "lens_blue")
    m.cyl((0, .034, .020), (0, .034, .038), .0145, "rubber")
    bx(m, .007, .052, .060, -.014, .012, "black", decal="ribs")


def holo_magnifier(m):                                  # 3倍
    scope_body(m, .036, .115, .0165, .0205, .0195, "dark_grey", turret=.007, band="black")
    bx(m, .013, .008, .022, -.03, .02, "black", decal="rail")


def scope_6x(m):
    scope_body(m, .040, .25, .0155, .023, .020, "black", turret=.014, band="dark_grey")


def scope_10x(m):
    scope_body(m, .044, .33, .0165, .029, .022, "black", turret=.019, knob=.012)


def scope_12x(m):
    scope_body(m, .047, .37, .0185, .033, .022, "sand", turret=.022, shade=.055, knob=.010)


def variable_scope(m):
    scope_body(m, .040, .22, .017, .0195, .022, "gunmetal", turret=.011, band="yellow")
    m.beam((0, .058, .045), (.018, .070, .045), .006, .006, "steel")        # 倍率の切替桿


def scout_scope(m):                                     # 長瞳距離: 細く前寄り
    scope_body(m, .032, .20, .0105, .0165, .015, "black", z=-.07, turret=.008, mounts=False)
    for z in (-.115, -.040):
        bx(m, .009, 0, .024, z, z + .012, "steel")
    bx(m, .011, 0, .006, -.12, -.02, "black", decal="rail")


def wide_scope(m):
    base(m, .014, .014, -.035, .035)
    m.cyl((0, .042, -.055), (0, .042, -.015), .031, "black")
    m.cyl((0, .042, -.057), (0, .042, -.053), .026, "lens_green")
    m.cyl((0, .042, -.015), (0, .042, .045), .0175, "black")
    m.cyl((0, .042, .045), (0, .042, .070), .0215, "rubber")
    m.cyl((0, .042, -.005), (0, .042, .008), .024, "tan", decal="ribs")


def compact_thermal(m):
    base(m, .015, .012, -.03, .03)
    bx(m, .021, .012, .052, -.032, .030, "tan", decal="panel")
    bx(m, .016, .018, .046, -.050, -.032, "black")
    bx(m, .011, .023, .041, -.052, -.049, "lens_red")
    m.cyl((0, .032, .030), (0, .032, .048), .0145, "rubber")
    m.cyl((0, .032, .047), (0, .032, .050), .010, "lens_green")
    for x in (-.010, .004):
        m.box(x, .052, -.008, x + .006, .057, .004, "orange")


def long_thermal(m):
    base(m, .017, .014, -.06, .05)
    bx(m, .027, .014, .060, -.050, .055, "olive_dark", decal="panel")
    m.cyl((0, .040, -.150), (0, .040, -.050), .030, "olive_dark")
    m.cyl((0, .040, -.165), (0, .040, -.150), .034, "black")
    m.cyl((0, .040, -.167), (0, .040, -.164), .026, "lens_red")
    m.cyl((0, .040, .055), (0, .040, .095), .020, "rubber")
    bx(m, .016, .060, .076, -.020, .040, "black", decal="vents")
    m.cyl((.026, .032, .0), (.038, .032, .0), .011, "gunmetal", decal="ribs")


def lmg_scope(m):
    base(m, .020, .014, -.04, .04)
    frame(m, -.055, .020, .040, .017, .010, "olive")
    m.cyl((0, .040, .020), (0, .040, .055), .016, "rubber")
    m.cyl((0, .040, .053), (0, .040, .0565), .012, "glass")
    bx(m, .020, .024, .056, -.052, -.049, "lens_blue")
    bx(m, .008, .067, .082, -.038, .006, "gunmetal")    # 上の予備照門
    for s in (-1, 1):
        m.box(s * .004, .082, -.030, s * .008, .090, -.022, "black")


def launcher_computer(m):
    base(m, .016, .016, -.035, .035)
    bx(m, .030, .016, .074, -.040, .030, "sand", decal="panel")
    m.cyl((-.012, .050, -.062), (-.012, .050, -.040), .013, "black")
    m.cyl((-.012, .050, -.064), (-.012, .050, -.061), .010, "lens_blue")
    bx(m, .007, .040, .060, -.046, -.039, "lens_red", .016)
    bx(m, .022, .040, .068, .030, .033, "black", decal="screen", decal_faces="s")
    m.cyl((0, .046, .030), (0, .046, .058), .012, "rubber")
    m.cyl((.030, .046, .0), (.042, .046, .0), .010, "dark_grey", decal="ribs")


for _id, _f in (("prism_scope", prism_2x), ("compact_3x", holo_magnifier), ("scope_6x", scope_6x), ("scope_10x", scope_10x),
                ("scope_12x", scope_12x), ("variable_scope", variable_scope), ("scout_scope", scout_scope), ("wide_scope", wide_scope),
                ("compact_thermal", compact_thermal), ("long_thermal", long_thermal), ("lmg_scope", lmg_scope), ("launcher_computer", launcher_computer)):
    add(_id, "optic", _f)


# ================================================================ 銃口
def joint(m, r=.0125, z=-.008, mat="steel"):
    m.cyl((0, 0, .008), (0, 0, z), r, mat)


def mouth(m, z, r=.005):
    m.cyl((0, 0, z - .001), (0, 0, z + .0005), r, "dark_grey")


def can(m, L, r, mat, cap="gunmetal", bands=(), decal=None):
    joint(m, min(.0135, r * .8), -.006, "gunmetal")
    m.cyl((0, 0, -.006), (0, 0, -L), r, mat, decal=decal)
    m.cyl((0, 0, -L), (0, 0, -L - .006), r * .82, cap)
    mouth(m, -L - .006)
    for z, c in bands:
        m.cyl((0, 0, -z), (0, 0, -z - .007), r * 1.07, c)


def square_can(m):
    joint(m)
    bx(m, .0165, -.0165, .0165, -.135, -.006, "tan", decal="panel")
    for z in (-.014, -.138):
        bx(m, .0185, -.0185, .0185, z, z + .008, "black")
    mouth(m, -.1385)


def wrapped_can(m):
    can(m, .15, .0175, "gunmetal")
    m.cyl((0, 0, -.022), (0, 0, -.128), .023, "canvas")
    for z in (-.034, -.075, -.116):
        m.cyl((0, 0, z), (0, 0, z - .006), .0243, "leather")


def pistol_can(m):
    can(m, .12, .0125, "black", "steel", ((.012, "steel"),))


def heavy_can(m):
    joint(m, .0135, -.02, "gunmetal")
    m.cyl((0, 0, -.02), (0, 0, -.07), .019, "sand", decal="ribs")
    m.cyl((0, 0, -.07), (0, 0, -.23), .0265, "sand")
    m.cyl((0, 0, -.23), (0, 0, -.245), .022, "black")
    mouth(m, -.245, .008)


def side_brake(m):
    joint(m)
    bx(m, .013, -.011, .011, -.060, -.008, "gunmetal")
    for z in (-.026, -.046):
        for s in (-1, 1):
            m.box(s * .010, -.008, z, s * .024, .008, z - .007, "black")
    mouth(m, -.061, .006)


def big_brake(m):
    joint(m, .014, -.022)
    for z in (-.022, -.058):
        bx(m, .032, -.013, .013, z - .022, z, "black")
        for s in (-1, 1):
            m.box(s * .030, -.015, z - .022, s * .038, .015, z - .012, "black")
        bx(m, .009, -.008, .008, z - .036, z - .022, "gunmetal")
    mouth(m, -.095, .007)


def port_comp(m):
    joint(m, .011)
    bx(m, .0115, -.012, .013, -.050, -.008, "polished", decal="holes", decal_faces="ewu")
    bx(m, .0125, -.014, -.012, -.050, -.008, "black")
    mouth(m, -.051)


def linear_comp(m):
    joint(m)
    m.cyl((0, 0, -.008), (0, 0, -.030), .016, "gunmetal")
    m.cyl((0, 0, -.030), (0, 0, -.085), .016, "gunmetal", r2=.025, steps=4)
    m.cyl((0, 0, -.0855), (0, 0, -.084), .018, "dark_grey")


def birdcage(m):
    joint(m, .0125, -.012)
    for i in range(6):
        a = math.radians(60 * i + 30)
        x, y = .0105 * math.cos(a), .0105 * math.sin(a)
        m.beam((x, y, -.012), (x, y, -.050), .0042, .0042, "black")
    ring(m, 0, .0105, -.058, -.050, "black", .0055)


def prongs(m):
    joint(m, .013, -.022, "gunmetal")
    for a in (90, 210, 330):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        m.beam((.0095 * c, .0095 * s, -.022), (.0125 * c, .0125 * s, -.082), .0055, .0055, "black")


def cone_hider(m):
    joint(m)
    m.cyl((0, 0, -.008), (0, 0, -.062), .0105, "black", r2=.022, steps=5)
    m.cyl((0, 0, -.062), (0, 0, -.067), .0235, "steel")
    mouth(m, -.067, .015)


def weight(m):
    joint(m)
    for i, z in enumerate((-.008, -.024, -.040)):
        m.cyl((0, 0, z), (0, 0, z - .012), .022, "brass" if i == 1 else "dark_grey")
        m.cyl((0, 0, z - .012), (0, 0, z - .016), .012, "steel")
    mouth(m, -.057)


def extension(m):
    joint(m, .013, -.016, "gunmetal")
    m.cyl((0, 0, -.016), (0, 0, -.210), .0085, "steel")
    m.cyl((0, 0, -.196), (0, 0, -.214), .0115, "gunmetal")
    mouth(m, -.214, .004)


def choke(m, L, r, teeth, mat):
    joint(m, .014, -.01, "gunmetal")
    m.cyl((0, 0, -.01), (0, 0, -L), .0165, mat, r2=r, steps=3)
    m.cyl((0, 0, -.014), (0, 0, -.024), .019, "steel", decal="ribs")
    for i in range(teeth):
        a = math.radians(360 / teeth * i + 90)
        x, y = (r - .002) * math.cos(a), (r - .002) * math.sin(a)
        m.beam((x, y, -L + .002), (x, y, -L - .014), .005, .004, "steel")
    mouth(m, -L, r * .65)


def duckbill(m):
    joint(m, .014, -.012, "gunmetal")
    bx(m, .014, -.013, .013, -.030, -.012, "black")
    for s in (-1, 1):
        for i in range(3):
            z = -.030 - i * .018
            bx(m, .017 + i * .008, s * .013 - .0025 - s * i * .0028, s * .013 + .0025 - s * i * .0028, z - .019, z, "black")
    for s in (-1, 1):
        m.box(s * .028, -.009, -.080, s * .033, .009, -.066, "black")


def breacher(m):
    joint(m, .014, -.014, "gunmetal")
    m.cyl((0, 0, -.014), (0, 0, -.040), .020, "black", decal="holes")
    for i in range(8):
        a = math.radians(45 * i + 22.5)
        x, y = .0175 * math.cos(a), .0175 * math.sin(a)
        m.beam((x, y, -.038), (x * 1.25, y * 1.25, -.068), .007, .007, "steel")
    mouth(m, -.041, .010)


def booster(m):
    joint(m, .014, -.012, "gunmetal")
    m.cyl((0, 0, -.012), (0, 0, -.050), .024, "burnt")
    m.cyl((0, 0, -.050), (0, 0, -.064), .015, "steel")
    m.cyl((0, 0, -.064), (0, 0, -.100), .021, "burnt", r2=.031, steps=3)
    mouth(m, -.101, .020)


for _id, _f, _a in (
        ("short_suppressor", can, (.082, .020, "dark_grey", "black", ((.020, "steel"),))),
        ("long_suppressor", can, (.245, .017, "black", "steel", ((.06, "dark_grey"), (.13, "dark_grey"), (.20, "dark_grey")))),
        ("square_suppressor", square_can, ()), ("wrapped_suppressor", wrapped_can, ()), ("pistol_suppressor", pistol_can, ()),
        ("heavy_suppressor", heavy_can, ()), ("side_brake", side_brake, ()), ("twin_brake", big_brake, ()), ("port_comp", port_comp, ()),
        ("linear_comp", linear_comp, ()), ("birdcage", birdcage, ()), ("prong_hider", prongs, ()), ("cone_hider", cone_hider, ()),
        ("muzzle_weight", weight, ()), ("barrel_extension", extension, ()), ("full_choke", choke, (.085, .0105, 0, "black")),
        ("half_choke", choke, (.048, .0140, 6, "polished")), ("duckbill", duckbill, ()), ("breacher", breacher, ()), ("recoil_booster", booster, ())):
    add(_id, "muzzle", _f, 0, *_a)


# ================================================================ 下部
def clamp(m, z1, z2, mat="black"):
    bx(m, .013, -.010, 0, z1, z2, mat, decal="rail")


def short_vgrip(m):
    clamp(m, -.02, .02, "tan")
    bx(m, .0145, -.046, -.010, -.0145, .0145, "tan", decal="ribs")
    bx(m, .016, -.052, -.046, -.016, .016, "black")


def long_vgrip(m):
    clamp(m, -.02, .02)
    m.cyl((0, -.010, 0), (0, -.135, .006), .0135, "rubber", decal="ribs")
    m.cyl((0, -.135, .006), (0, -.146, .007), .017, "steel")


def thumb_stop(m):
    clamp(m, -.045, .030, "gunmetal")
    for s in (-1, 1):
        m.box(s * .013, -.014, -.030, s * .026, .006, -.014, "orange")
    bx(m, .010, -.017, -.010, -.040, .020, "black")


def hand_stop(m):
    clamp(m, -.028, .028)
    for i in range(4):
        bx(m, .011, -.012 - (i + 1) * .008, -.010 - i * .008, -.020 + i * .002, -.004 + i * .009 - i * i * .001, "dark_grey")


def canted_grip(m):
    clamp(m, -.02, .025)
    m.beam((0, -.006, .006), (0, -.076, -.034), .026, .028, "polymer_green", decal="ribs")
    m.beam((0, -.070, -.031), (0, -.082, -.037), .031, .034, "black")


def skeleton_grip(m):
    clamp(m, -.04, .04, "steel")
    for z in (-.032, .022):
        bx(m, .008, -.072, -.010, z, z + .010, "steel")
    bx(m, .010, -.082, -.072, -.034, .034, "black")
    m.beam((0, -.014, -.022), (0, -.070, .022), .007, .008, "steel")


def ball_grip(m):
    clamp(m, -.02, .02)
    m.cyl((0, -.008, 0), (0, -.030, 0), .008, "steel")
    m.sphere(0, -.052, 0, .027, "red")


def wide_grip(m):
    clamp(m, -.05, .05, "polymer_tan")
    for i, (hw, z) in enumerate(((.020, .048), (.022, .040), (.018, .030))):
        bx(m, hw, -.010 - (i + 1) * .011, -.010 - i * .011, -z, z, "polymer_tan", decal="panel")


def weight_rail(m):
    clamp(m, -.07, .07, "gunmetal")
    for z in (-.062, -.020, .022):
        bx(m, .019, -.034, -.010, z, z + .036, "dark_grey", decal="rivets")


def legs(m, x0, x1, y, z, t, mat, foot):
    for s in (-1, 1):
        m.beam((s * x0, -.018, 0), (s * x1, y, z), t, t, mat)
        m.box(s * (x1 - .008), y - .007, z - .010, s * (x1 + .008), y + .002, z + .010, foot)


def bipod_grip(m):
    clamp(m, -.022, .022, "polymer_green")
    bx(m, .014, -.062, -.010, -.016, .016, "polymer_green", decal="ribs")
    legs(m, .007, .026, -.118, 0, .008, "steel", "black")


def short_bipod(m):
    clamp(m, -.02, .02, "tan")
    bx(m, .022, -.024, -.010, -.012, .012, "tan")
    legs(m, .018, .058, -.092, -.006, .013, "tan", "rubber")


def heavy_bipod(m):
    clamp(m, -.035, .035, "gunmetal")
    bx(m, .030, -.034, -.010, -.022, .022, "gunmetal", decal="rivets")
    legs(m, .026, .085, -.185, -.02, .017, "gunmetal", "steel")
    bx(m, .052, -.078, -.070, -.012, -.004, "steel")


def lmg_pad(m):                                         # 低い三脚風の支え
    clamp(m, -.03, .03, "olive_dark")
    bx(m, .012, -.050, -.010, -.010, .010, "steel")
    for dx, dz in ((-.06, -.04), (.06, -.04), (0, .075)):
        m.beam((0, -.046, 0), (dx, -.110, dz), .010, .010, "olive_dark")
        m.box(dx - .009, -.117, dz - .009, dx + .009, -.108, dz + .009, "rubber")


def monopod(m):
    clamp(m, -.022, .022)
    m.cyl((0, -.010, 0), (0, -.060, 0), .011, "black")
    m.cyl((0, -.060, 0), (0, -.150, 0), .0065, "polished")
    for y in (-.064, -.086):
        m.cyl((0, y, 0), (0, y - .008, 0), .014, "brass", decal="ribs")
    bx(m, .022, -.162, -.150, -.022, .022, "rubber")


def sandbag(m):
    clamp(m, -.03, .03)
    bx(m, .034, -.038, -.010, -.050, .050, "canvas_tan")
    bx(m, .044, -.066, -.036, -.060, .060, "canvas_tan")
    bx(m, .034, -.076, -.066, -.048, .048, "canvas_tan")
    for z in (-.028, .022):
        bx(m, .046, -.068, -.008, z, z + .008, "leather")


def pistol_weight(m):
    clamp(m, -.025, .025, "steel")
    bx(m, .012, -.026, -.010, -.040, .022, "steel")
    bx(m, .012, -.022, -.010, -.052, -.040, "steel")
    bx(m, .0125, -.021, -.016, -.030, .012, "black")


def forend(m):
    bx(m, .016, -.012, 0, -.075, .065, "black", decal="rail")
    bx(m, .023, -.042, -.012, -.070, .060, "wood")
    for z in (-.056, -.030, -.004, .022):
        bx(m, .0248, -.044, -.014, z, z + .011, "wood")


def shoulder_grip(m):
    clamp(m, -.035, .035, "olive")
    bx(m, .012, -.085, -.010, -.028, -.008, "olive", decal="ribs")
    bx(m, .012, -.040, -.010, .020, .034, "olive")
    m.beam((0, -.078, -.018), (0, -.036, .030), .010, .010, "black")
    bx(m, .022, -.094, -.085, -.036, .004, "rubber")


for _id, _f in (("short_vgrip", short_vgrip), ("long_vgrip", long_vgrip), ("thumb_stop", thumb_stop), ("hand_stop", hand_stop),
                ("canted_grip", canted_grip), ("skeleton_grip", skeleton_grip), ("ball_grip", ball_grip), ("wide_grip", wide_grip),
                ("weight_rail", weight_rail), ("bipod_grip", bipod_grip), ("short_bipod", short_bipod), ("heavy_bipod", heavy_bipod),
                ("low_tripod", lmg_pad), ("monopod", monopod), ("sandbag_rest", sandbag), ("pistol_weight", pistol_weight),
                ("wood_forend", forend), ("launcher_grip", shoulder_grip)):
    add(_id, "under", _f)


# ================================================================ 側面
def plate(m, hz, mat="gunmetal", hy=.010):
    m.box(0, -hy, -hz, .007, hy, hz, mat, decal="rail")


def lens(m, x, y, z, r, mat, glow=False):
    m.cyl((x, y, z), (x, y, z - .006), r * 1.3, "dark_grey")
    m.cyl((x, y, z - .006), (x, y, z - .0075), r, mat, glow=glow)


def ir_laser(m):
    plate(m, .018, "tan")
    m.box(.006, -.011, -.030, .026, .011, .028, "tan", decal="panel")
    lens(m, .016, 0, -.030, .0055, "lens_blue")
    m.box(.010, .011, -.012, .022, .016, .004, "black")


def ir_illuminator(m):
    plate(m, .030)
    m.box(.006, -.022, -.040, .046, .022, .034, "olive_dark", decal="panel")
    lens(m, .018, .006, -.040, .0085, "lens_green")
    lens(m, .036, -.008, -.040, .0055, "lens_blue")
    m.cyl((.046, 0, .006), (.056, 0, .006), .010, "black", decal="ribs")


def torch(m, x, r, z1, z2, mat, head, glass="white", cap="red"):
    plate(m, .012)
    m.box(.006, -.006, -.009, x, .006, .009, "gunmetal")
    m.cyl((x, 0, z1 + .016), (x, 0, z2), r, mat, decal="ribs")
    m.cyl((x, 0, z1), (x, 0, z1 + .018), head, mat)
    m.cyl((x, 0, z1 - .002), (x, 0, z1), head * .8, glass, glow=True)
    m.cyl((x, 0, z2), (x, 0, z2 + .006), r * .8, cap)


def strong_light(m):
    torch(m, .030, .0145, -.085, .050, "gunmetal", .025, "white", "black")
    ring(m, 0, .024, -.096, -.085, "steel", .004)
    for b in m.boxes[-8:]:
        b.lo[0] += .030
        b.hi[0] += .030
        b.at[0] += .030


def strobe_light(m):
    plate(m, .022)
    m.box(.006, -.018, -.036, .040, .018, .030, "black", decal="vents")
    for y in (-.008, .008):
        for x in (.015, .031):
            lens(m, x, y, -.036, .0048, "lens_blue", True)
    m.box(.016, .018, -.008, .030, .024, .010, "yellow")


def pistol_light(m):
    plate(m, .014, "black")
    m.box(.006, -.012, -.022, .030, .012, .020, "dark_grey")
    m.box(.008, -.014, -.036, .028, .014, -.022, "black")
    m.box(.011, -.010, -.038, .025, .010, -.036, "white", glow=True)
    m.box(.012, -.008, .020, .022, .008, .030, "orange")


def rangefinder(m):
    plate(m, .026)
    m.box(.006, -.020, -.030, .050, .020, .030, "sand", decal="panel")
    for x in (.018, .038):
        lens(m, x, 0, -.030, .007, "lens_red")
    m.box(.012, .020, -.010, .044, .024, .022, "black", decal="screen", decal_faces="u")


def ballistic_unit(m):
    plate(m, .022)
    m.box(.006, -.006, -.014, .016, .006, .014, "steel")
    m.box(.014, -.028, -.022, .026, .030, .040, "black")
    m.box(.026, -.022, -.016, .0275, .024, .034, "black", decal="screen", decal_faces="e")
    m.cyl((.020, .028, -.012), (.020, .052, -.012), .003, "steel")


def side_weight(m):
    plate(m, .040)
    for z in (-.036, .002):
        m.box(.006, -.016, z, .022, .016, z + .034, "steel", decal="rivets")


def shell_holder(m):
    plate(m, .042, "black", .012)
    for i in range(4):
        z = -.033 + i * .022
        m.cyl((.016, -.026, z), (.016, .020, z), .0095, "red")
        m.cyl((.016, .020, z), (.016, .030, z), .010, "brass")
    m.box(.004, -.010, -.046, .028, .004, .046, "leather")


def sling_loop(m):
    plate(m, .016, "steel")
    for z in (-.014, .010):
        m.box(.006, -.006, z, .022, .006, z + .004, "steel")
    m.box(.018, -.006, -.014, .022, .006, .014, "steel")
    m.box(.015, -.052, -.009, .025, .004, .009, "canvas")


def palm_plate(m):
    plate(m, .045, "polymer_green")
    m.box(.006, -.016, -.050, .016, .016, .040, "polymer_green", decal="ribs")
    m.beam((.014, 0, .020), (.030, 0, .052), .010, .030, "rubber")


for _id, _f, _a in (("ir_laser", ir_laser, ()), ("ir_illuminator", ir_illuminator, ()),
                    ("mini_light", torch, (.015, .0085, -.028, .022, "tan", .011, "white", "black")),
                    ("strong_light", strong_light, ()), ("strobe_light", strobe_light, ()), ("pistol_light", pistol_light, ()),
                    ("rangefinder", rangefinder, ()), ("ballistic_unit", ballistic_unit, ()), ("side_weight", side_weight, ()),
                    ("shell_holder", shell_holder, ()), ("sling_loop", sling_loop, ()), ("palm_plate", palm_plate, ())):
    add(_id, "side", _f, 0, *_a)


# ================================================================ 弾倉・弾薬
def round_(m, x, y, z, r, h, case="brass", tip="copper", th=.022, flat=False):
    """立てた実包"""
    m.cyl((x, y, z), (x, y + h, z), r, case)
    if flat:
        m.cyl((x, y + h, z), (x, y + h + th, z), r * .85, tip)
    else:
        m.cyl((x, y + h, z), (x, y + h + th, z), r * .9, tip, r2=r * .15, steps=3)


def drum_mag(m):
    bx(m, .014, .030, .110, -.030, .026, "gunmetal", decal="ribs")
    m.cyl((-.030, -.040, -.004), (.030, -.040, -.004), .078, "black")
    for s in (-1, 1):
        m.cyl((s * .030, -.040, -.004), (s * .036, -.040, -.004), .050, "gunmetal")
        m.cyl((s * .036, -.040, -.004), (s * .041, -.040, -.004), .012, "steel")
    round_(m, 0, .108, -.006, .007, .012)


def box_mag(m):
    bx(m, .055, -.085, .050, -.060, .060, "olive", decal="panel")
    bx(m, .058, .050, .062, -.063, .063, "olive_dark")
    for i in range(6):                                  # はみ出した弾帯
        x, y = -.045 + i * .018, .069
        m.cyl((x, y, -.030), (x, y, .016), .0075, "brass")
        m.cyl((x, y, -.030), (x, y, -.048), .006, "copper", r2=.0015, steps=3)
        bx(m, .006, y - .009, y + .009, -.004, .006, "gunmetal", x)


def coupled_mag(m):
    for s, dy in ((-1, 0), (1, -.055)):
        x = s * .020
        bx(m, .012, -.085 + dy, .075 + dy, -.030, .030, "polymer_tan", x, decal="ribs", decal_faces="ew")
        bx(m, .014, -.093 + dy, -.085 + dy, -.034, .034, "black", x)
        round_(m, x, .070 + dy, -.004, .0065, .010)
    bx(m, .036, -.050, -.020, -.033, .033, "gunmetal")


def pull_mag(m):
    bx(m, .014, -.075, .075, -.032, .032, "black", decal="panel")
    bx(m, .017, -.092, -.075, -.038, .038, "tan")
    for s in (-1, 1):
        m.box(s * .006, -.150, -.006, s * .010, -.090, .006, "orange")
    bx(m, .010, -.158, -.148, -.007, .007, "orange")
    round_(m, 0, .072, 0, .007, .012)


def pistol_ext(m):
    m.beam((0, -.105, .022), (0, .075, -.012), .022, .038, "steel")
    m.beam((0, -.140, .029), (0, -.095, .020), .028, .046, "black")
    for y in (-.060, -.030, .000, .030):
        bx(m, .012, y, y + .005, -.004 - y * .19, .004 - y * .19, "brass")
    round_(m, 0, .070, -.012, .0062, .010)


def tracer(m):                                          # 弾薬箱と光る弾頭
    bx(m, .060, -.050, 0, -.030, .030, "olive_dark", decal="label")
    for i in range(5):
        x = -.044 + i * .022
        round_(m, x, 0, 0, .0085, .045, tip="lens_red", th=.030)
        bx(m, .0035, .074, .080, -.0035, .0035, "orange", x, glow=True)


def subsonic(m):                                        # 太く短い弾頭
    bx(m, .050, -.035, 0, -.050, .050, "dark_grey", decal="stripe")
    for x in (-.026, .026):
        for z in (-.026, .026):
            round_(m, x, 0, z, .016, .030, tip="navy_grey", th=.040, flat=True)


def high_velocity(m):                                   # 長いくびれた薬莢
    bx(m, .048, -.020, .006, -.022, .022, "black")
    for x in (-.030, 0, .030):
        m.cyl((x, 0, 0), (x, .082, 0), .0125, "brass")
        m.cyl((x, .082, 0), (x, .094, 0), .0125, "brass", r2=.006, steps=3)
        m.cyl((x, .094, 0), (x, .106, 0), .006, "brass")
        m.cyl((x, .106, 0), (x, .150, 0), .0058, "polished", r2=.001, steps=4)


def light_load(m):                                      # 紙箱に寝かせた細い弾
    bx(m, .062, -.022, -.012, -.055, .055, "canvas_tan")
    for x in (-.064, .060):
        m.box(x, -.012, -.055, x + .004, .006, .055, "canvas_tan")
    for i in range(6):
        x = -.050 + i * .020
        m.cyl((x, -.003, .045), (x, -.003, -.010), .0085, "steel")
        m.cyl((x, -.003, -.010), (x, -.003, -.042), .0075, "copper", r2=.002, steps=3)


def heavy_load(m):                                      # 赤帯の太い実包
    bx(m, .052, -.026, .012, -.030, .030, "black", decal="hazard")
    for x in (-.028, .028):
        round_(m, x, .012, 0, .021, .075, tip="copper", th=.048)
        m.cyl((x, .030, 0), (x, .042, 0), .0225, "red")


def match_ammo(m):                                      # 仕切りつきの木箱
    bx(m, .070, -.040, -.008, -.036, .036, "wood")
    for z in (-.040, .036):
        bx(m, .070, -.040, .012, z, z + .004, "wood")
    for x in (-.074, .070):
        m.box(x, -.040, -.040, x + .004, .012, .040, "wood")
    bx(m, .070, .012, .100, .040, .046, "wood")
    for i in range(5):
        x = -.048 + i * .024
        round_(m, x, -.008, 0, .0075, .042, tip="polished", th=.026)


def frangible(m):                                       # 弾頭が割れ目で分かれる
    m.cyl((0, -.060, 0), (0, -.045, 0), .058, "steel")
    for a in (90, 210, 330):
        x, z = .028 * math.cos(math.radians(a)), .028 * math.sin(math.radians(a))
        m.cyl((x, -.045, z), (x, .015, z), .0185, "brass")
        for k in range(3):
            y = .019 + k * .014
            m.cyl((x, y, z), (x, y + .009, z), .0165 - k * .004, "dark_grey")


def shells(m, n, r, h, hull, head, tip, holder, spread):
    bx(m, n * spread / 2 + .006, -.022, 0, -r - .006, r + .006, holder, decal="panel")
    for i in range(n):
        x = (i - (n - 1) / 2) * spread
        m.cyl((x, 0, 0), (x, .022, 0), r * 1.08, head)
        m.cyl((x, .022, 0), (x, .022 + h, 0), r, hull, decal="ribs")
        if tip == "slug":
            m.cyl((x, .022 + h, 0), (x, .036 + h, 0), r * .72, "steel")
            m.cyl((x, .036 + h, 0), (x, .046 + h, 0), r * .72, "steel", r2=r * .2, steps=3)
        elif tip == "buck":
            for k, (dx, dz) in enumerate(((-.5, 0), (.5, .1), (0, -.55), (0, .5))):
                m.sphere(x + dx * r, .028 + h + (k % 2) * .006, dz * r, r * .48, "polished")
        else:
            for dx, dz in ((-.45, 0), (.45, 0), (0, .45), (0, -.45)):
                m.cyl((x + dx * r, .022 + h, dz * r), (x + dx * r, .070 + h, dz * r), .0022, "steel")
                m.box(x + dx * r - .004, .026 + h, dz * r - .001, x + dx * r + .004, .040 + h, dz * r + .001, "gunmetal")


for _id, _f, _a in (("drum_mag", drum_mag, ()), ("box_mag", box_mag, ()), ("coupled_mag", coupled_mag, ()), ("pull_mag", pull_mag, ()),
                    ("pistol_ext_mag", pistol_ext, ()), ("tracer_ammo", tracer, ()), ("subsonic_ammo", subsonic, ()),
                    ("velocity_ammo", high_velocity, ()), ("light_ammo", light_load, ()), ("heavy_ammo", heavy_load, ()),
                    ("match_ammo", match_ammo, ()), ("frangible_ammo", frangible, ()),
                    ("slug_shell", shells, (3, .017, .058, "olive", "brass", "slug", "black", .042)),
                    ("buck_shell", shells, (2, .025, .070, "red", "brass", "buck", "wood", .062)),
                    ("flechette_shell", shells, (4, .0135, .050, "navy_grey", "steel", "dart", "canvas", .033))):
    add(_id, None, _f, 0, *_a)
