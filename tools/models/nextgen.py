"""次世代兵器(ロボット犬・ドローン・UGV・レーザー砲)。三面図 → 本体 の順で作る。"""
from mwkit import Model
from models.aircraft import loft, rod

BLUEPRINTS = {
    "robot_dog": [
        ("胴体", -.17, .47, -.55, .17, .76, .55), ("頭部センサ", -.12, .52, -.65, .12, .72, -.55),
        ("後端", -.12, .52, .55, .12, .72, .65), ("脚(左)", -.3, 0, -.45, -.16, .62, .5),
        ("脚(右)", .16, 0, -.45, .3, .62, .5), ("背中の銃", -.09, .76, -.58, .09, 1.05, .3)],
    "recon_drone": [
        ("胴体", -.14, .1, -.2, .14, .25, .2), ("腕+ローター", -.45, .24, -.45, .45, .29, .45),
        ("カメラ", -.06, .03, -.24, .06, .13, -.12), ("着陸脚", -.18, 0, -.16, .18, .12, .16),
        ("アンテナ", -.02, .25, .08, .02, .32, .12)],
    "kamikaze_drone": [
        ("胴体", -.09, .14, -.22, .09, .24, .22), ("腕+ローター", -.45, .24, -.45, .45, .29, .45),
        ("弾頭", -.08, .02, -.5, .08, .16, .2), ("着陸脚", -.2, 0, -.05, .2, .15, .12),
        ("アンテナ", -.02, .2, .18, .02, .34, .24)],
    "strike_drone": [
        ("胴体", -.4, .65, -3.2, .4, 1.45, 3.1), ("主翼", -4.8, 1.05, -.5, 4.8, 1.2, .45),
        ("V字尾翼", -1.35, 1.1, 2.1, 1.35, 1.9, 3.1), ("プロペラ", -.55, .45, 3.1, .55, 1.55, 3.2),
        ("翼下ミサイル", -2.9, .7, -.8, 2.9, 1.0, .9), ("脚", -1.0, 0, -2.3, 1.0, .75, .5)],
    "ugv": [
        ("車体", -.42, .2, -.95, .42, .72, 1.0), ("履帯(左)", -.65, 0, -1.0, -.42, .46, 1.0),
        ("履帯(右)", .42, 0, -1.0, .65, .46, 1.0), ("銃塔", -.3, .72, -.3, .3, 1.3, .5),
        ("銃身", -.04, 1.08, -1.05, .04, 1.16, -.3), ("センサ", .1, 1.2, .1, .3, 1.5, .35)],
    "laser_turret": [
        ("基部", -.8, 0, -.9, .8, .7, .9), ("旋回架", -.65, .7, -.45, .65, 1.85, .45),
        ("照射器", -.38, 1.3, -.75, .38, 2.05, .6), ("照準センサ", -.18, 2.05, -.2, .18, 2.4, .25)],
}


# ---------------------------------------------------------------- ロボット犬
def dog_leg(side, front):
    """pivot=股関節。足裏は局所 y=-0.58。side=-1 左 / +1 右"""
    m = Model()
    s = side
    hip, knee, foot = (s * .03, -.02, 0), (s * .035, -.27, .10), (s * .035, -.535, -.01)
    m.cyl((s * -.03, 0, 0), (s * .065, 0, 0), .058, "dark_grey")             # 股関節モータ
    rod(m, (s * .06, 0, 0), (s * .08, 0, 0), .028, "polished")
    m.beam(hip, knee, .05, .075, "sand", decal="panel", decal_faces="ew")    # 大腿
    m.beam((s * .03, -.05, .035), (s * .035, -.21, .10), .03, .035, "black")  # 駆動リンク
    rod(m, (s * .005, -.27, .10), (s * .068, -.27, .10), .036, "gunmetal")   # 膝
    m.beam(knee, foot, .032, .045, "dark_grey")                              # 下腿
    m.beam((s * .035, -.30, .11), (s * .035, -.46, .045), .018, .018, "polished")
    m.box(s * .006, -.58, -.045, s * .064, -.525, .025, "rubber")            # 足先
    m.box(s * .012, -.53, -.035, s * .058, -.505, .015, "gunmetal")
    return m


def robot_dog():
    C = "sand"
    m = Model()                                                              # 全長 -0.65..0.65
    loft(m, [(-.50, .12, .54, .72), (-.40, .16, .49, .755), (.40, .16, .49, .755), (.52, .12, .54, .72)],
         C, t=.02, k=.5, decal="panel")
    m.box(-.165, .57, -.22, .165, .66, .22, "dark_grey", decal="vents", decal_faces="ew")  # 側面吸気
    m.box(-.09, .755, -.36, .09, .775, -.18, "black", decal="grille", decal_faces="u")
    m.box(-.09, .755, .18, .09, .80, .40, "olive_dark", decal="panel")       # 電池ふた
    m.box(-.07, .755, -.08, .07, .80, .12, "gunmetal")                       # 銃座
    m.box(-.06, .46, -.25, .06, .50, .25, "gunmetal")
    for s in m.sides():
        for z in (-.36, .36):
            m.box(s * .12, .52, z - .075, s * .185, .65, z + .075, "dark_grey", decal="rivets", decal_faces="ew")
        m.box(s * .155, .675, -.14, s * .168, .70, .14, "orange")
    # 頭部センサ
    m.box(-.11, .545, -.60, .11, .71, -.49, "dark_grey")
    m.box(-.095, .575, -.625, .095, .685, -.59, "black")
    for x in (-.05, .05):
        m.box(x - .026, .605, -.65, x + .026, .655, -.62, "lens_blue", glow=True)
    m.box(-.02, .555, -.63, .02, .575, -.60, "lens_red", glow=True)
    m.box(-.12, .71, -.60, .12, .725, -.50, C)
    # 後端・ライダー
    m.box(-.10, .55, .51, .10, .70, .60, "dark_grey", decal="grille", decal_faces="s")
    m.box(-.08, .53, .59, -.04, .57, .65, "black")
    m.box(.04, .59, .59, .08, .63, .65, "lens_red", glow=True)
    m.cyl((0, .755, .47), (0, .80, .47), .05, "black")
    rod(m, (0, .80, .47), (0, .835, .47), .038, "lens_green", glow=True)
    rod(m, (-.11, .75, .42), (-.11, 1.0, .46), .006, "black")

    g = Model()                                                              # pivot=(0,.86,.02) 銃口 z=-.6
    rod(g, (0, -.07, 0), (0, -.02, 0), .045, "steel")
    for s in g.sides():
        g.box(s * .045, -.045, -.04, s * .062, .04, .04, "dark_grey")
    g.box(-.044, -.035, -.2, .044, .055, .2, "gunmetal", decal="panel")
    g.box(-.03, .055, -.18, .03, .075, .14, "black", decal="rail", decal_faces="u")
    g.box(-.035, -.02, .2, .035, .04, .27, "black")
    g.box(.05, -.06, -.06, .09, .05, .12, "olive")                           # 弾倉箱
    g.box(.04, .0, -.01, .055, .02, .05, "brass")
    rod(g, (0, .01, -.2), (0, .01, -.58), .017, "black")
    g.box(-.028, -.018, -.36, .028, .038, -.2, "dark_grey", decal="holes")
    g.cyl((0, .01, -.52), (0, .01, -.6), .026, "gunmetal")
    g.box(-.028, .075, -.08, .028, .14, .08, "olive_dark")                   # 照準器
    g.box(-.02, .09, -.095, .02, .128, -.08, "lens_red")
    g.box(-.012, .14, -.02, .012, .19, .03, "black")
    out = {"body": m, "gun": g}
    for n, side, front in (("fl", -1, True), ("fr", 1, True), ("bl", -1, False), ("br", 1, False)):
        out["leg_" + n] = dog_leg(side, front)
    return out


# ---------------------------------------------------------------- 小型4発ドローン
def quad_rotor(blade="black", tip="orange", r=.175):
    m = Model()
    rod(m, (0, -.012, 0), (0, .014, 0), .018, "steel")
    rod(m, (0, .012, 0), (0, .026, 0), .008, "polished")
    for i, a in enumerate((45, 225)):
        m.box(.012, -.003 + i * .001, -.017, r - .028, .005 + i * .001, .017, blade, rot=(0, a, 0), at=(0, 0, 0))
        m.box(r - .028, -.0035, -.016, r, .0055, .016, tip, rot=(0, a, 0), at=(0, 0, 0))
    return m


def rotors(out, **kw):
    for n in ("fl", "fr", "bl", "br"):
        out["rotor_" + n] = quad_rotor(**kw)


def arms(m, y, mat, motor):
    for sx in (-1, 1):
        for sz in (-1, 1):
            m.beam((sx * .07, y, sz * .09), (sx * .32, y + .02, sz * .32), .03, .024, mat)
            m.cyl((sx * .32, y, sz * .32), (sx * .32, .252, sz * .32), .033, motor)
            rod(m, (sx * .32, .25, sz * .32), (sx * .32, .262, sz * .32), .02, "polished")
            m.box(sx * .30, y - .045, sz * .30, sx * .34, y, sz * .34, "black")


def recon_drone():
    m = Model()
    loft(m, [(-.19, .06, .13, .20), (-.11, .12, .11, .235), (.11, .12, .11, .235), (.19, .07, .13, .21)],
         "navy_grey", t=.012, k=.55)
    m.box(-.07, .232, -.09, .07, .252, .1, "dark_grey", decal="vents", decal_faces="u")   # 電池
    m.box(-.03, .25, -.04, .03, .262, .05, "orange")
    arms(m, .212, "dark_grey", "gunmetal")
    # ジンバルカメラ
    m.box(-.045, .10, -.20, .045, .12, -.13, "black")
    for s in m.sides():
        m.box(s * .046, .045, -.19, s * .06, .11, -.15, "gunmetal")
    m.box(-.046, .03, -.215, .046, .10, -.13, "dark_grey")
    m.cyl((-.012, .065, -.21), (-.012, .065, -.24), .028, "black")
    m.box(-.028, .05, -.248, .004, .08, -.238, "lens_blue", glow=True)
    m.box(.02, .07, -.228, .04, .09, -.213, "lens_red")
    for s in m.sides():
        m.box(s * .045, .17, -.19, s * .09, .19, -.16, "lens_green", glow=True)
        # 着陸脚
        for z in (-.1, .1):
            m.beam((s * .09, .13, z), (s * .17, .012, z * 1.2), .016, .016, "black")
        m.box(s * .16, 0, -.16, s * .18, .018, .16, "rubber")
    rod(m, (0, .23, .11), (0, .32, .13), .006, "black")
    m.box(-.016, .305, .112, .016, .32, .148, "white")
    out = {"body": m}
    rotors(out)
    return out


def kamikaze_drone():
    m = Model()
    m.box(-.075, .17, -.2, .075, .19, .21, "gunmetal", decal="holes", decal_faces="u")    # 下板
    m.box(-.065, .222, -.17, .065, .236, .19, "black")                                     # 上板
    for x in (-.055, .055):
        for z in (-.15, .0, .16):
            m.box(x - .007, .19, z - .007, x + .007, .222, z + .007, "polished")
    m.box(-.045, .19, -.1, .045, .222, .1, "dark_grey", decal="panel")                     # 基板
    m.box(-.05, .236, -.08, .05, .272, .13, "olive", decal="label", decal_faces="u")
    for z in (-.04, .08):
        m.box(-.053, .186, z, .053, .276, z + .018, "black")                               # 固定帯
    arms(m, .2, "black", "dark_grey")
    # 弾頭(下面に吊る)
    y = .09
    m.cyl((0, y, -.34), (0, y, .14), .062, "olive")
    m.cyl((0, y, .14), (0, y, .20), .06, "olive_dark", r2=.03, steps=2)
    m.cyl((0, y, -.43), (0, y, -.34), .03, "copper", r2=.07, steps=3)
    rod(m, (0, y, -.50), (0, y, -.42), .014, "steel")
    m.cyl((0, y, -.29), (0, y, -.25), .067, "yellow")
    m.cyl((0, y, -.05), (0, y, -.02), .066, "black")
    for z in (-.15, .08):
        m.box(-.07, .145, z, .07, .172, z + .025, "gunmetal")
        for s in m.sides():
            m.box(s * .062, .07, z, s * .072, .17, z + .025, "black")
    m.box(-.022, .185, -.245, .022, .228, -.2, "black")                                    # FPV カメラ
    m.box(-.014, .192, -.256, .014, .22, -.245, "lens_red", glow=True)
    for s in m.sides():
        m.beam((s * .06, .175, .04), (s * .19, .012, .05), .014, .014, "black")
        m.box(s * .18, 0, -.05, s * .2, .018, .12, "rubber")
        rod(m, (s * .02, .23, .19), (s * .07, .33, .24), .005, "black")
        m.box(s * .058, .312, .228, s * .082, .34, .252, "red")
    out = {"body": m}
    rotors(out, blade="dark_grey", tip="red")
    return out


# ---------------------------------------------------------------- 無人攻撃機
def strike_drone():
    C, D = "light_grey", "dark_grey"
    m = Model()
    loft(m, [(-3.2, .06, 1.0, 1.14), (-2.8, .28, .80, 1.34), (-2.0, .36, .72, 1.45), (-1.2, .27, .74, 1.34),
             (1.2, .25, .76, 1.28), (2.4, .19, .82, 1.22), (3.08, .11, .90, 1.12)], C, t=.045, decal="panel")
    m.box(-.1, 1.43, -2.5, .1, 1.47, -2.1, D, decal="panel")                 # 衛星通信ふた
    m.sphere(0, .64, -2.3, .19, "white")                                     # 照準ポッド
    m.cyl((0, .74, -2.3), (0, .84, -2.3), .12, D)
    m.box(-.09, .57, -2.52, .02, .69, -2.46, "lens_blue")
    m.box(.04, .6, -2.5, .1, .67, -2.45, "lens_red")
    m.box(-.14, 1.3, -.1, .14, 1.38, .55, D, decal="vents")                  # 冷却吸気
    rod(m, (0, 1.3, -1.0), (0, 1.56, -.85), .012, "black")
    rod(m, (0, .74, .9), (0, .55, 1.0), .012, "black")
    for s in m.sides():
        m.wing((s * .2, 1.12, -.5), .85, (s * 4.75, 1.16, -.15), .34, .11, C, n=5, decal="panel", decal_faces="ud")
        m.beam((s * 1.9, 1.135, .2), (s * 4.3, 1.16, .12), .03, .12, D)      # 動翼の溝
        m.box(s * 4.73, 1.13, -.18, s * 4.8, 1.19, .2, "lens_red" if s < 0 else "lens_green", glow=True)
        m.wing((s * .1, 1.14, 2.25), .75, (s * 1.33, 1.9, 2.75), .4, .07, C, n=4)   # V字尾翼
        m.beam((s * .25, .82, -.4), (s * .2, .82, .35), .06, .14, D)
        for x, ln, r in ((1.25, 1.55, .075), (2.0, 1.55, .075), (2.8, 1.2, .055)):
            m.box(s * x - .03, .94, -.3, s * x + .03, 1.11, .25, D)
            yy = .88 if r > .06 else .9
            m.box(s * x - .05, yy + r, -.35, s * x + .05, yy + r + .04, .3, "gunmetal")
            z0, z1 = -.8 + (1.55 - ln) / 2, -.8 + (1.55 - ln) / 2 + ln
            rod(m, (s * x, yy, z0 + .1), (s * x, yy, z1), r, "olive")
            rod(m, (s * x, yy, z0), (s * x, yy, z0 + .1), r * .65, "black")
            rod(m, (s * x, yy, z0 + .2), (s * x, yy, z0 + .27), r * 1.08, "yellow")
            m.box(s * x - r * 2.2, yy - .008, z1 - .28, s * x + r * 2.2, yy + .008, z1 - .05, "olive")
            m.box(s * x - .008, yy - r * 2.2, z1 - .27, s * x + .008, yy + r * 2.2, z1 - .06, "olive")
        # 主脚
        m.wheel(s * .92, .19, .25, .19, .12, hub=C)
        m.beam((s * .92, .2, .25), (s * .22, .86, .05), .06, .09, D)
    m.wheel(0, .15, -2.15, .15, .09, hub=C)                                  # 前脚
    m.beam((0, .17, -2.15), (0, .8, -2.05), .05, .05, "steel")
    m.wing((0, .9, 2.45), .5, (0, .52, 2.85), .25, .05, C, n=2)              # 下方ひれ
    m.cyl((0, 1.0, 3.04), (0, 1.0, 3.12), .09, D)

    p = Model()                                                              # pivot=(0,1.0,3.15) 軸 z
    p.cyl((0, 0, -.05), (0, 0, .03), .07, "gunmetal")
    rod(p, (0, 0, .03), (0, 0, .05), .04, "polished")
    for s in (-1, 1):
        p.box(s * .05, -.05, -.012, s * .47, .05, .012, "black", rot=(0, 0, 0))
        p.box(s * .47, -.042, -.012, s * .55, .042, .012, "yellow")
    return {"body": m, "prop": p}


# ---------------------------------------------------------------- UGV
def ugv():
    C = "camo_desert"
    h = Model()
    h.box(-.4, .2, -.8, .4, .5, .88, "olive_dark")
    h.box(-.46, .46, -.72, .46, .68, .9, C, decal="panel")
    h.beam((0, .66, -.70), (0, .47, -.96), .9, .06, C)                       # 前面傾斜
    h.beam((0, .24, -.78), (0, .46, -.95), .78, .05, "olive_dark")
    h.box(-.34, .68, .5, .34, .72, .84, "dark_grey", decal="grille", decal_faces="u")
    h.box(-.35, .28, .88, .35, .55, .93, "dark_grey", decal="grille", decal_faces="s")
    h.box(-.16, .68, -.6, .16, .73, -.32, C, decal="rivets")
    for s in h.sides():
        h.track(s * .535, .23, -.77, .77, .23, .22, n=3, hub="tan")
        h.box(s * .40, .47, -.98, s * .655, .505, 1.0, C)                    # フェンダー
        h.box(s * .645, .36, -.6, s * .66, .47, .7, C, decal="rivets", decal_faces="ew")
        h.box(s * .46, .505, .2, s * .62, .64, .85, "olive_dark", decal="ribs")   # 雑具箱
        h.box(s * .24, .54, -.91, s * .38, .62, -.82, "black")
        h.box(s * .26, .555, -.93, s * .36, .605, -.91, "white", glow=True)
        h.box(s * .28, .38, .92, s * .34, .44, .95, "lens_red", glow=True)
    h.box(-.07, .56, -.93, .07, .63, -.87, "black")
    h.box(-.04, .575, -.95, .04, .615, -.93, "lens_blue")
    rod(h, (-.38, .68, .8), (-.38, 1.35, .84), .01, "black")

    t = Model()                                                              # pivot=(0,.72,.1)
    t.cyl((0, -.04, 0), (0, .06, 0), .26, "gunmetal")
    t.box(-.19, .05, -.2, .19, .14, .26, C, decal="rivets")
    for s in t.sides():
        t.box(s * .09, .12, -.19, s * .15, .5, .04, C, decal="panel", decal_faces="ew")
        rod(t, (s * .09, .4, -.1), (s * .17, .4, -.1), .045, "steel")
    t.box(-.2, .12, .12, .2, .34, .36, "olive_dark", decal="vents", decal_faces="sew")   # 後部箱
    t.box(.16, .13, -.02, .28, .48, .14, "olive_dark")                        # センサ支柱
    t.box(.13, .48, -.02, .30, .70, .18, C)
    t.box(.15, .52, -.045, .235, .66, -.02, "lens_blue")
    t.box(.245, .55, -.04, .29, .62, -.02, "lens_red")
    t.box(.19, .70, .06, .24, .78, .11, "black")
    for i in range(3):
        rod(t, (-.2, .2, .02 + i * .08), (-.29, .28, -.02 + i * .08), .025, "gunmetal")  # 発煙弾

    g = Model()                                                              # pivot=(0,.4,-.1) 銃口 z=-1.05
    g.box(-.085, -.075, -.22, .085, .075, .26, "gunmetal", decal="panel")
    g.box(-.05, .075, -.12, .05, .1, .2, "black", decal="rail", decal_faces="u")
    g.box(-.2, -.1, -.08, -.085, .08, .18, "olive")                           # 弾薬箱
    g.box(-.12, .03, -.02, -.07, .06, .1, "brass")
    rod(g, (0, 0, -.22), (0, 0, -.95), .024, "black")
    g.box(-.038, -.038, -.55, .038, .038, -.22, "dark_grey", decal="holes")
    g.cyl((0, 0, -.93), (0, 0, -1.05), .036, "gunmetal")
    g.box(-.04, -.05, .26, .04, .05, .34, "black")
    return {"hull": h, "mount": t, "gun": g}


# ---------------------------------------------------------------- レーザー迎撃砲
def laser_turret():
    C, D = "navy_grey", "dark_grey"
    b = Model()
    b.box(-.62, .08, -.72, .62, .42, .72, C, decal="panel")
    b.box(-.5, .42, -.58, .5, .52, .58, D, decal="vents", decal_faces="ew")
    b.cyl((0, .52, 0), (0, .64, 0), .5, "gunmetal")
    b.cyl((0, .64, 0), (0, .70, 0), .42, "steel")
    for s in b.sides():
        for z in (-1, 1):
            b.beam((s * .55, .3, z * .62), (s * .72, .08, z * .80), .14, .12, D)   # 張り出し脚
            b.box(s * .62, 0, z * .72, s * .80, .08, z * .90, "gunmetal", decal="rivets")
        b.box(s * .62, .14, -.42, s * .68, .36, .1, D, decal="grille", decal_faces="ew")
        b.box(s * .62, .2, .25, s * .66, .34, .5, "black", decal="screen", decal_faces="ew")
        b.box(s * .36, .28, -.75, s * .48, .36, -.72, "lens_green", glow=True)
    b.box(-.3, .1, -.76, .3, .34, -.72, "yellow", decal="hazard", decal_faces="n")
    b.box(-.4, .12, .72, .4, .38, .84, D, decal="grille", decal_faces="s")
    rod(b, (-.3, .3, .8), (-.45, .06, .86), .035, "black")

    t = Model()                                                              # pivot=(0,.7,0)
    t.cyl((0, 0, 0), (0, .14, 0), .46, C)
    t.box(-.46, .12, -.3, .46, .3, .36, C, decal="panel")
    for s in t.sides():
        t.box(s * .42, .28, -.24, s * .62, 1.12, .24, C, decal="panel", decal_faces="ew")  # ヨーク
        t.beam((s * .52, .28, .38), (s * .52, .9, .2), .16, .12, D)
        t.cyl((s * .40, .95, 0), (s * .66, .95, 0), .14, "gunmetal")
        rod(t, (s * .66, .95, 0), (s * .69, .95, 0), .065, "polished")
        t.box(s * .62, .4, -.18, s * .65, .7, .16, D, decal="vents", decal_faces="ew")
    t.box(-.4, .14, .3, .4, .5, .46, D, decal="grille", decal_faces="s")     # 冷却器
    t.box(-.3, .3, -.34, -.1, .36, -.3, "neon_cyan", glow=True)

    e = Model()                                                              # pivot=(0,.95,0) 銃口 z=-.75
    e.box(-.36, -.3, -.3, .36, .3, .34, "light_grey", decal="panel")
    e.cyl((0, 0, -.3), (0, 0, -.64), .28, C)
    e.cyl((0, 0, -.62), (0, 0, -.73), .31, D)
    e.cyl((0, 0, -.70), (0, 0, -.745), .21, "lens_blue", glow=True)
    e.cyl((0, 0, -.73), (0, 0, -.752), .08, "neon_cyan", glow=True)
    for z in (-.40, -.50):
        e.cyl((0, 0, z), (0, 0, z - .04), .305, "gunmetal")
    e.box(-.3, -.25, .34, .3, .25, .52, D, decal="ribs")
    e.box(-.22, -.18, .52, .22, .18, .6, "gunmetal", decal="grille", decal_faces="s")
    for s in e.sides():
        e.box(s * .355, -.08, -.22, s * .38, -.02, .28, "neon_cyan", glow=True)
        e.beam((s * .24, -.24, .4), (s * .27, -.27, -.45), .05, .05, "black")
    # 照準センサ(上部)
    e.box(-.08, .3, -.1, .08, .46, .14, D)
    e.box(-.18, .44, -.2, .18, .75, .22, C, decal="panel", decal_faces="ew")
    e.box(-.14, .5, -.23, .0, .68, -.2, "lens_blue")
    e.box(.04, .52, -.22, .13, .62, -.2, "lens_red")
    rod(e, (.12, .5, .2), (.12, .75, .25), .012, "black")
    return {"base": b, "mount": t, "emitter": e}


BUILD = {"robot_dog": robot_dog, "recon_drone": recon_drone, "kamikaze_drone": kamikaze_drone,
         "strike_drone": strike_drone, "ugv": ugv, "laser_turret": laser_turret}
