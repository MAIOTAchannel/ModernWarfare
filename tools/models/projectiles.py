"""飛翔体(原点=中心、前=-Z)。三面図 → 本体 の順で作る。"""
from mwkit import Model
from models.aircraft import rod

BLUEPRINTS = {
    "shell": [("弾体", -.065, -.065, -.2, .065, .065, .3), ("弾頭", -.035, -.035, -.3, .035, .035, -.2)],
    "rocket": [("胴体", -.07, -.07, -.3, .07, .07, .55), ("弾頭", -.11, -.11, -.55, .11, .11, -.3),
               ("尾翼", -.15, -.15, .3, .15, .15, .55)],
    "missile": [("胴体", -.11, -.11, -.95, .11, .11, .95), ("中翼", -.22, -.22, -.3, .22, .22, .1),
                ("尾翼", -.275, -.275, .5, .275, .275, .9)],
    "mortar_bomb": [("弾体", -.07, -.07, -.225, .07, .07, .05), ("尾筒+翼", -.065, -.065, .05, .065, .065, .225)],
    "bomb": [("弾体", -.2, -.2, -.85, .2, .2, .45), ("尾翼", -.275, -.275, .35, .275, .275, .85)],
}


def fins(m, r_in, r_out, z1, z2, t, mat, diag=False):
    """十字の尾翼(後縁側を長くした2段)"""
    for a in (0, 90, 180, 270):
        rot = (0, 0, a + (45 if diag else 0))
        m.box(r_in, -t / 2, z1 + (z2 - z1) * .4, r_out, t / 2, z2, mat, rot=rot, at=(0, 0, 0))
        m.box(r_in, -t / 2 * .98, z1, r_in + (r_out - r_in) * .5, t / 2 * .98, z1 + (z2 - z1) * .41, mat,
              rot=rot, at=(0, 0, 0))


def shell():
    m = Model()
    m.cyl((0, 0, -.13), (0, 0, .27), .06, "olive")
    rod(m, (0, 0, -.26), (0, 0, -.13), .022, "olive", r2=.058)
    rod(m, (0, 0, -.3), (0, 0, -.26), .016, "brass")
    m.cyl((0, 0, -.11), (0, 0, -.08), .063, "yellow")
    m.cyl((0, 0, .17), (0, 0, .21), .065, "copper")
    rod(m, (0, 0, .27), (0, 0, .29), .05, "gunmetal")
    rod(m, (0, 0, .28), (0, 0, .3), .025, "orange", glow=True)
    return m


def rocket():
    m = Model()
    rod(m, (0, 0, -.55), (0, 0, -.44), .012, "steel", r2=.045)
    rod(m, (0, 0, -.44), (0, 0, -.32), .05, "olive", r2=.11)
    m.cyl((0, 0, -.32), (0, 0, -.16), .11, "olive")
    rod(m, (0, 0, -.16), (0, 0, -.08), .105, "olive_dark", r2=.065)
    m.cyl((0, 0, -.27), (0, 0, -.23), .113, "yellow")
    m.cyl((0, 0, -.08), (0, 0, .48), .065, "light_grey", decal="panel")
    m.cyl((0, 0, .06), (0, 0, .09), .069, "red")
    rod(m, (0, 0, .46), (0, 0, .53), .058, "burnt")
    rod(m, (0, 0, .52), (0, 0, .55), .04, "orange", glow=True)
    fins(m, .055, .15, .3, .52, .014, "gunmetal")
    return m


def missile():
    m = Model()
    rod(m, (0, 0, -.95), (0, 0, -.90), .045, "lens_blue")
    rod(m, (0, 0, -.90), (0, 0, -.70), .06, "dark_grey", r2=.105)
    m.cyl((0, 0, -.70), (0, 0, .90), .11, "white", decal="panel")
    for z, mat in ((-.55, "yellow"), (-.48, "black"), (.35, "red")):
        m.cyl((0, 0, z), (0, 0, z + .045), .114, mat)
    rod(m, (0, 0, .89), (0, 0, .93), .09, "burnt")
    rod(m, (0, 0, .92), (0, 0, .95), .06, "orange", glow=True)
    fins(m, .10, .22, -.3, .1, .02, "light_grey")
    fins(m, .10, .275, .55, .9, .022, "light_grey")
    fins(m, .10, .16, -.72, -.6, .016, "gunmetal")
    return m


def mortar_bomb():
    m = Model()
    rod(m, (0, 0, -.225), (0, 0, -.2), .022, "brass")
    rod(m, (0, 0, -.2), (0, 0, -.1), .03, "olive", r2=.068)
    m.cyl((0, 0, -.1), (0, 0, -.02), .07, "olive")
    rod(m, (0, 0, -.02), (0, 0, .09), .064, "olive", r2=.025)
    m.cyl((0, 0, -.075), (0, 0, -.055), .072, "yellow")
    rod(m, (0, 0, .08), (0, 0, .2), .02, "gunmetal")
    rod(m, (0, 0, .11), (0, 0, .14), .027, "canvas_tan")                      # 装薬
    fins(m, .015, .065, .14, .225, .008, "gunmetal")
    fins(m, .015, .065, .14, .225, .008, "gunmetal", diag=True)
    return m


def bomb():
    m = Model()
    rod(m, (0, 0, -.85), (0, 0, -.80), .045, "brass")
    rod(m, (0, 0, -.80), (0, 0, -.45), .06, "olive", r2=.2)
    m.cyl((0, 0, -.45), (0, 0, .2), .2, "olive", decal="panel")
    rod(m, (0, 0, .2), (0, 0, .7), .19, "olive_dark", r2=.08)
    rod(m, (0, 0, .7), (0, 0, .82), .07, "gunmetal")
    m.cyl((0, 0, -.40), (0, 0, -.32), .206, "yellow")
    for z in (-.12, .12):
        m.box(-.025, .19, z - .03, .025, .24, z + .03, "steel")              # 吊り金具
    fins(m, .07, .275, .42, .85, .022, "olive")
    for s in (-1, 1):                                                        # 尾翼の連結枠
        m.box(-.2, s * .185, .68, .2, s * .2, .76, "olive_dark")
        m.box(s * .185, -.185, .68, s * .2, .185, .76, "olive_dark")
    return m


BUILD = {"shell": shell, "rocket": rocket, "missile": missile, "mortar_bomb": mortar_bomb, "bomb": bomb}
