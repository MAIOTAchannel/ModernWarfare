"""開いたパラシュート(軍用ラムエア型)。原点=下端中央(装着者の肩の高さ)、上へ伸びる。前=-Z。
kind は projectile(アイテムではなく、ItemDisplay で頭上に出すだけ)。"""
import math

from mwkit import Model

BLUEPRINTS = {
    "parachute": [("翼(中央)", -1.0, 3.95, -1.3, 1.0, 4.4, 1.3), ("翼(左端)", -2.8, 3.1, -1.3, -1.0, 4.29, 1.3),
                  ("翼(右端)", 1.0, 3.1, -1.3, 2.8, 4.29, 1.3), ("吊り索", -2.55, 1.1, -.8, 2.55, 3.95, .6),
                  ("ライザー", -.25, 0, -.06, .25, 1.1, .06)],
}

R, YC, CELLS = 5.6, -1.2, 9                       # 翼の弧: 上面の半径、中心の高さ、セル数
HALF = 30.0                                       # 中央から翼端までの角度(度)
RISER_X, RISER_Y = .225, 1.1


def under(deg, r):
    a = math.radians(deg)
    return r * math.sin(a), YC + r * math.cos(a)


def canopy(m):
    step = 2 * HALF / CELLS
    w = R * math.radians(step)
    mats = ("olive", "canvas", "olive", "tan", "olive", "tan", "olive", "canvas", "olive")
    for i in range(CELLS):
        rot = (0, 0, -(i - CELLS // 2) * step)    # 右(+X)側ほど時計回りに倒れる

        def part(x1, x2, r1, r2, z1, z2, mat):
            m.box(x1, YC + r1, z1, x2, YC + r2, z2, mat, rot=rot, at=(0, YC, 0))

        h = w / 2
        part(-h, h, 5.285, 5.600, -1.19, -.35, mats[i])          # 前の厚い部分
        part(-h, h, 5.300, 5.560, -.36, .50, mats[i])
        part(-h, h, 5.345, 5.470, .49, 1.30, mats[i])            # 後縁へ薄く
        part(-h, h, 5.515, 5.585, -1.30, -1.18, mats[i])         # 開口の上唇
        part(-h, h, 5.285, 5.330, -1.27, -1.18, "olive_dark")    # 下唇
        part(-h + .04, h - .04, 5.320, 5.525, -1.215, -1.185, "black")   # 空気取入口
    for i in range(CELLS + 1):                                   # 開口を仕切るリブ
        m.box(-.026, YC + 5.29, -1.28, .026, YC + 5.575, -1.18, "olive_dark",
              rot=(0, 0, -(i * step - HALF)), at=(0, YC, 0))
    for s in m.sides():                                          # 翼端の安定板
        rot, at = (0, 0, -s * (HALF - .25)), (0, YC, 0)
        m.box(-.014, YC + 4.98, -.75, .014, YC + 5.33, .75, "olive_dark", rot=rot, at=at)
        m.box(-.015, YC + 5.09, -1.05, .015, YC + 5.32, -.74, "olive_dark", rot=rot, at=at)


def lines(m):
    """左右 × 前後の4群。各4本が、左右のライザーの上端へ集まる"""
    for s in m.sides():
        for z, r, rz in ((-.80, 5.30, -.05), (.62, 5.36, .05)):
            for deg in (3.5, 11.5, 19.5, 27.5):
                x, y = under(deg, r)
                m.beam((s * RISER_X, RISER_Y, rz), (s * x, y, z), .022, .022, "black")


def risers(m):
    for s in m.sides():
        for z in (-.05, .05):                                    # 前後のライザー(下で1本にまとまる)
            m.beam((s * .2, .42, 0), (s * RISER_X, RISER_Y, z), .045, .022, "olive_dark")
        m.box(s * .2 - .025, 0, -.014, s * .2 + .025, .44, .014, "olive_dark")
        m.box(s * RISER_X - .03, RISER_Y - .035, -.07, s * RISER_X + .03, RISER_Y + .025, .07, "gunmetal")   # 金具


def parachute():
    m = Model()
    canopy(m)
    lines(m)
    risers(m)
    return m


BUILD = {"parachute": parachute}
