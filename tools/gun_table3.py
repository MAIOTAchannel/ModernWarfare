"""追加の個人火器の表(短機関銃・機関銃・散弾銃・拳銃・発射器)。書き方は gun_table.py と同じ"""
from gun_base import *                                            # noqa: F401,F403

W2, BR = "wood", "brass"


def b(x1, y1, z1, x2, y2, z2, mat, *d):
    return ("b", x1, y1, z1, x2, y2, z2, mat, *d)


def bb(x1, y1, z1, x2, y2, z2, mat, *d):
    return ("bb", x1, y1, z1, x2, y2, z2, mat, *d)


def c(y1, z1, y2, z2, r, mat, x=0.0):
    return ("c", (x, y1, z1), (x, y2, z2), r, mat)


def mm(p1, p2, w, h, mat):
    return ("m", p1, p2, w, h, mat)


# ------------------------------------------------------------ SMG / PDW
gun("mp5k", "smg", "MP5K", "前方握把を持つ切り詰め型。抱えて撃ちやすい", (4.2, 900, 30, 38, 2.6, .52, 8.6),
    R("hk", -.24, .09, .098, col=K, rf=-.15, rb=.075, hg=("round", -.20, K), gr=("hk", K), mg=("curve", .150, G),
      mz="none", br=.0085, ex=[("vg", -.19, .010, K), b(-.014, .016, .06, .014, .060, .09, K)],
      fs=("hood", -.19), rr=("drum", .040)), pitch=1.12)
gun("mp5a2", "smg", "MP5A2", "固定銃床で構えが安定するクローズドボルト式", (4.45, 780, 30, 41, 1.65, .36, 9.4),
    R("hk", -.38, .33, .100, col=K, rf=-.15, hg=("poly", -.28, PG), st=("a2", PG), gr=("hk", PG),
      mg=("curve", .150, G), mz="rings", br=.0085, fs=("hood", -.31), rr=("drum", .045)), pitch=.97)
gun("mp40", "smg", "MP40", "握り前の長い弾倉と折り畳み棒銃床", (4.9, 620, 32, 44, 2.3, .38, 8.6),
    R("smg", -.46, .29, .100, col=G, low=D, rf=-.17, hg=("none", -.17, D), st=("under", G), gr=("straight", "leather"),
      mg=("straight", .190, G), magz=-.125, mz="none", br=.0095,
      ex=[c(.040, -.30, .040, -.17, .019, G), b(-.008, .010, -.40, .008, .030, -.34, K)],
      fs=("hood", -.43), rr=("notch", .02)), pitch=.9)
gun("sten", "smg", "ステン Mk II", "横から弾倉を挿す簡素な鉄管銃", (5.1, 600, 32, 46, 3.1, .50, 8.2),
    R("smg", -.36, .32, .098, col=D, low=D, rf=-.16, hg=("holes", -.25, D), st=("tube", G), gr=("wrist", G),
      mz="none", br=.0095, ex=[b(-.19, .028, -.135, -.02, .050, -.095, G), b(-.035, .022, -.145, -.018, .056, -.085, D)],
      fs=("guard", -.23), rr=("peep", .045)), zoom=.2, pitch=.88, cost=dict(IRON_INGOT=6))
gun("sterling", "smg", "スターリング L2A3", "穴あき筒と湾曲した横弾倉", (4.55, 600, 34, 42, 1.8, .42, 8.4),
    R("smg", -.40, .31, .108, col=K, rf=-.16, hg=("holes", -.34, K), st=("under", K), gr=("hk", K), mz="rings", br=.009,
      ex=[mm((-.02, .040, -.115), (-.09, .040, -.125), .040, .022, G),
          mm((-.09, .040, -.125), (-.17, .040, -.155), .038, .020, G), c(.040, -.19, .040, -.16, .024, D)],
      fs=("ears", -.32), rr=("peep", .048)), pitch=.93)
gun("m3a1", "smg", "M3A1 グリースガン", "太い筒状の胴。遅いが重い弾", (5.55, 600, 30, 48, 2.8, .48, 8),
    R("smg", -.34, .28, .100, col=D, low=D, rf=-.15, hg=("none", -.15, D), st=("wire", S), gr=("straight", D),
      mg=("straight", .170, G), mz="rings", br=.012,
      ex=[c(.040, -.16, .040, .07, .030, D), mm((.028, .03, -.02), (.052, .00, .01), .006, .008, S)],
      fs=("guard", -.14), rr=("peep", .05)), zoom=.2, pitch=.8, cost=dict(IRON_INGOT=7))
gun("pps43", "smg", "PPS-43", "板金製の胴と上に畳む銃床", (4.15, 650, 35, 40, 2.35, .46, 10.4),
    R("smg", -.38, .29, .100, col=G, low=G, rf=-.16, hg=("holes", -.31, G), st=("topfold", D), gr=("ak", "leather"),
      mg=("curve", .180, D), mz="slant", br=.009, fs=("hood", -.29), rr=("notch", -.03)), pitch=1.04)
gun("mat49", "smg", "MAT-49", "前へ畳める弾倉部と伸縮の棒銃床", (5.0, 620, 32, 37, 2.1, .46, 8.3),
    R("smg", -.34, .28, .100, col=D, low=D, rf=-.16, rb=.08, hg=("none", -.16, D), st=("wire", G), gr=("target", D),
      mg=("straight", .165, D), magz=-.118, mz="none", br=.010,
      ex=[c(.040, -.27, .040, -.16, .018, D), b(-.018, -.050, -.145, .018, -.010, -.092, D),
          b(-.006, .012, -.23, .006, .030, -.16, G)], fs=("ears", -.24), rr=("flip", .05)), pitch=.95)
gun("m50", "smg", "マドセン M50", "薄い胴と斜めの筒形銃床", (4.6, 610, 32, 39, 2.45, .41, 8.2),
    R("smg", -.34, .30, .098, col=K, low=D, rf=-.14, hg=("none", -.14, K), st=("skel", G), gr=("straight", D),
      mg=("straight", .175, G), mz="rings", br=.0095,
      ex=[c(.040, -.23, .040, -.14, .016, K), bb(.020, .050, -.06, .030, .070, -.02, S)],
      fs=("guard", -.13), rr=("peep", .05)), pitch=.86)
gun("owen", "smg", "オーエン Mk I", "上から弾倉を挿す頑丈な銃。右へ傾けた形", (5.2, 700, 33, 45, 2.0, .47, 8.1),
    R("smg", -.42, .34, .100, col=PG, low=PG, rf=-.15, hg=("none", -.15, PG), st=("skel", PG), gr=("ar", W),
      mz="brake", br=.010, ex=[mm((.008, .060, -.10), (.080, .185, -.10), .022, .048, G),
                              b(-.012, .060, -.125, .022, .074, -.075, PG), b(-.008, -.004, -.16, .008, .012, -.12, PG), ("vg", -.135, -.002, W),
                              c(.040, -.26, .040, -.15, .014, G)], fs=("guard", -.38), rr=("peep", .046)), pitch=.92)
gun("m12", "smg", "ベレッタ M12", "前後2つの握りで安定する筒形", (4.35, 600, 40, 42, 1.75, .39, 8.9),
    R("smg", -.32, .28, .100, col=K, rf=-.16, hg=("none", -.16, K), st=("wire", K), gr=("target", K),
      mg=("straight", .180, D), magz=-.098, mz="rings", br=.0095,
      ex=[c(.040, -.25, .040, -.16, .022, K), ("vg", -.19, .016, K), b(-.012, -.030, -.070, .012, -.014, .01, K)],
      fs=("ears", -.22), rr=("flip", .048)), pitch=1.03)
gun("mini_uzi", "smg", "ミニ UZI", "UZIを縮めた速射型。跳ねやすい", (4.4, 950, 32, 36, 3.0, .66, 8.4),
    R("smg", -.22, .22, .102, col=K, low=D, rf=-.14, rb=.065, hg=("none", -.14, K), st=("wire", G), gr=("straight", K),
      mg=("straight", .100, G), magz=.028, magy=-.108, mz="bird", br=.009,
      fs=("ears", -.125), rr=("peep", .042)), zoom=.2, pitch=1.14)
gun("micro_uzi", "smg", "マイクロ UZI", "拳銃並みの超小型。凄まじい連射", (4.1, 1150, 25, 33, 3.6, .78, 8),
    R("smg", -.175, .08, .100, col=K, low=K, rf=-.12, rb=.062, hg=("none", -.12, K), gr=("straight", "rubber"),
      mg=("straight", .160, D), magz=.028, magy=-.108, mz="none", br=.010,
      ex=[mm((0, .066, .06), (0, -.01, .085), .030, .008, S), b(-.004, -.040, -.115, .004, .008, -.10, "canvas")],
      fs=("guard", -.11), rr=("notch", .035)), zoom=.2, pitch=1.22)
gun("tec9", "smg", "TEC-9", "穴あきの放熱筒を持つ軽量な短機関銃", (4.7, 820, 32, 39, 3.4, .60, 8.6),
    R("poly", -.27, .08, .108, col=K, low=K, rf=-.14, rb=.06, hg=("holes", -.235, D), gr=("straight", K),
      mg=("straight", .170, G), magz=-.092, mz="none", br=.011,
      ex=[c(.040, .05, .040, .085, .014, G)], fs=("guard", -.22), rr=("notch", .03)), pitch=.98,
    cost=dict(IRON_INGOT=7))
gun("vz61", "smg", "Vz.61 スコーピオン", "手のひら大。小口径で反動が軽い", (3.6, 850, 25, 34, 1.9, .30, 8),
    R("smg", -.16, .12, .100, col=G, low=G, rf=-.12, rb=.06, hg=("none", -.12, G), st=("topfold", S), gr=("wrist", W),
      mg=("curve", .120, D), magz=-.085, mz="rings", br=.008,
      ex=[bb(.020, .040, -.02, .028, .060, .02, S, "rivets")], fs=("hood", -.11), rr=("notch", .03)), pitch=1.16)
gun("pm63", "smg", "PM-63 RAK", "前に突き出た遊底と小さな前握り", (3.75, 730, 25, 33, 2.5, .48, 8.4),
    R("scar", -.23, .24, .110, col=D, low=K, rf=-.13, rb=.075, hg=("none", -.13, D), st=("wire", S), gr=("straight", "rubber"),
      mg=("straight", .110, D), magz=.028, magy=-.108, mz="slant", br=.009,
      ex=[c(.052, -.20, .052, -.13, .022, G), ("vg", -.115, -.004, K)], fs=("flip", -.18), rr=("flip", .045)), pitch=1.07)
gun("mp18", "smg", "MP18", "横のかたつむり形弾倉を持つ木製の元祖", (5.3, 600, 32, 64, 2.6, .36, 8.6),
    R("smg", -.45, .36, .100, col=G, low=W, rf=-.15, hg=("holes", -.40, G), st=("wood", W), gr=("wrist", W), mz="none", br=.010,
      ex=[b(-.075, .026, -.125, -.020, .052, -.095, G), ("c", (-.11, .040, -.11), (-.075, .040, -.11), .052, D),
          b(-.022, -.012, -.30, .022, .014, .07, W), c(.040, -.40, .040, -.16, .021, D)],
      fs=("guard", -.39), rr=("notch", -.02)), slow=.04, pitch=.84, cost=dict(IRON_INGOT=8, OAK_PLANKS=4))
gun("m1928", "smg", "トンプソン M1928", "丸いドラムと放熱環。前握りが目印", (5.5, 800, 50, 66, 2.4, .56, 8.0),
    R("smg", -.48, .33, .104, col=G, low=G, rf=-.16, hg=("none", -.16, W), st=("wood", W), gr=("ar", W),
      mg=("drum", .02, G), mz="booster", br=.011,
      ex=[c(.040, -.375, .040, -.365, .021, G), c(.040, -.34, .040, -.33, .021, G), c(.040, -.305, .040, -.295, .021, G),
          c(.040, -.27, .040, -.26, .021, G), c(.040, -.235, .040, -.225, .021, G), c(.040, -.20, .040, -.19, .021, G),
          ("vg", -.23, .030, W)], fs=("post", -.42), rr=("wings", .045)), slow=.08, pitch=.82,
    cost=dict(IRON_INGOT=11, OAK_PLANKS=3))
gun("kp31", "smg", "スオミ KP/-31", "大型ドラムと太い放熱筒。精度が高い", (4.25, 900, 71, 70, 1.6, .40, 10.2),
    R("smg", -.52, .36, .100, col=G, low=W, rf=-.16, hg=("none", -.16, W), st=("wood", W), gr=("wrist", W),
      mg=("drum", .055, G), mz="slant", br=.009,
      ex=[("c", (0, .040, -.49), (0, .040, -.16), .025, G), b(-.022, -.014, -.28, .022, .016, .07, W),
          bb(.022, .030, -.45, .027, .050, -.20, K, "holes")], fs=("hood", -.47), rr=("notch", -.01)),
    slow=.14, pitch=1.08, cost=dict(IRON_INGOT=12, OAK_PLANKS=4))
gun("pp2000", "smg", "PP-2000", "用心金が前握りになる一体樹脂の銃", (3.65, 700, 44, 37, 1.85, .48, 11.6),
    R("poly", -.24, .25, .112, col=D, low=D, rf=-.15, rb=.075, hg=("none", -.15, D), st=("skel", D), gr=("straight", D),
      mg=("straight", .160, K), magz=.028, magy=-.108, mz="none", br=.009,
      ex=[mm((0, -.010, -.155), (0, -.075, -.085), .022, .020, D), b(-.010, -.082, -.095, .010, -.068, .01, D),
          b(-.020, .015, -.19, .020, .060, -.14, D, "vents")], fs=("flip", -.17), rr=("flip", .05)), pitch=1.1)
gun("kedr", "smg", "PP-91 ケドル", "小さく軽い治安向け。弾は少なめ", (3.9, 1000, 30, 32, 2.6, .44, 8.2),
    R("smg", -.20, .20, .098, col=K, low=K, rf=-.13, rb=.06, hg=("none", -.13, K), st=("topfold", K), gr=("ak", K),
      mg=("curve", .150, G), magz=-.085, mz="none", br=.010,
      ex=[mm((.024, .030, -.08), (.024, .030, .03), .004, .012, S)], fs=("ears", -.115), rr=("notch", .02)), pitch=1.05,
    cost=dict(IRON_INGOT=7))
gun("sr2", "smg", "SR-2M ヴェレスク", "高初速弾を使う小型。反動は強め", (4.8, 900, 30, 40, 2.2, .72, 11.8),
    R("smg", -.27, .23, .106, col=K, low=D, rf=-.15, rb=.065, hg=("poly", -.215, D), st=("topfold", G), gr=("straight", "rubber"),
      mg=("straight", .100, K), magz=.028, magy=-.108, mz="brake", br=.008, ex=[("vg", -.19, .008, D)],
      fs=("guard", -.20), rr=("flip", .045)), vehicle=2, sound="pdw", pitch=.94, cost=dict(IRON_INGOT=12))
gun("ump9", "smg", "UMP9", "9mm版の樹脂短機関銃。湾曲弾倉", (4.05, 650, 30, 33, 1.75, .34, 9.1),
    R("poly", -.40, .30, .108, col=SD, low=SD, rf=-.17, hg=("poly", -.28, SD), st=("fold", SD), gr=("hk", SD),
      mg=("curve", .165, G), mz="rings", br=.009, fs=("hood", -.27), ex=[("vg", -.23, .016, K)]), pitch=1.04)
gun("apc9", "smg", "B&T APC9", "角張った軽合金胴の現代型", (4.15, 1080, 30, 35, 1.65, .50, 9.4),
    R("scar", -.33, .25, .110, col=K, low=T, rf=-.17, hg=("mlok", -.28, K), st=("skel", T), gr=("ar", T),
      mg=("straight", .160, "canopy"), mz="cone", br=.009, fs=("flip", -.26), ex=[("vg", -.235, .018, T)]), pitch=1.06,
    cost=dict(IRON_INGOT=11, REDSTONE=1))
gun("mx4", "smg", "ベレッタ Mx4", "握りに弾倉を納める流線形", (4.85, 800, 30, 35, 1.85, .51, 9.0),
    R("poly", -.37, .30, .104, col=K, low=SD, rf=-.16, hg=("round", -.28, SD), st=("thumb", SD), gr=("straight", K),
      mg=("straight", .150, D), magz=.028, magy=-.108, mz="bird", br=.0095,
      ex=[bb(.022, .020, -.12, .028, .048, .04, SD, "vents")], fs=("flip", -.26), rr=("flip", .05)), pitch=.96)
gun("tmp", "smg", "ステアー TMP", "前握りが一体の小型樹脂銃", (3.7, 920, 30, 32, 2.0, .53, 9.0),
    R("poly", -.20, .09, .106, col=D, low=D, rf=-.15, rb=.085, hg=("none", -.15, D), gr=("straight", D),
      mg=("straight", .130, K), magz=.028, magy=-.108, mz="rings", br=.009,
      ex=[("vg", -.12, -.006, D), b(-.018, .010, .06, .018, .070, .09, D), b(-.022, .010, -.175, .022, .062, -.14, D)],
      fs=("flip", -.14), rr=("flip", .06)), pitch=1.17)
gun("augpara", "smg", "AUG パラ", "9mm弾のブルパップ。扱いやすい", (4.55, 700, 25, 40, 1.6, .40, 9.3),
    B(-.34, .34, -.22, .108, col=PG, low=K, fg="slope", guard="full", mg=("straight", .160, K), mz="none",
      br=.011, fs=("flip", -.135), ex=[("vg", -.19, .000, K), b(-.028, .000, .10, .028, .066, .13, PG)]), zoom=.35)
gun("calico", "smg", "キャリコ M960", "上の大きな円筒に100発を込める変種", (3.6, 750, 71, 72, 2.9, .34, 9.6),
    R("poly", -.27, .26, .158, col=K, low=K, rf=-.15, hg=("holes", -.24, K), st=("wire", K), gr=("straight", K),
      mz="none", br=.009, ex=[("c", (0, .112, -.08), (0, .112, .20), .036, K), c(.112, -.10, .112, -.08, .030, G),
                              b(-.012, .070, .02, .012, .085, .08, G)],
      fs=("guard", -.21), rr=("peep", -.11)), pitch=1.12, cost=dict(IRON_INGOT=12, REDSTONE=2))
gun("cbj", "smg", "CBJ-MS", "4倍の速さの細い弾を撃つ試作PDW", (3.8, 700, 30, 36, 2.1, .50, 12.0),
    R("ar", -.29, .22, .114, col=T, low=K, rf=-.15, rb=.06, hg=("quad", -.23, T), st=("pdw", K), gr=("straight", T),
      mg=("straight", .100, D), magz=.028, magy=-.108, mz="cone", br=.007,
      ex=[("vg", -.19, .012, K)], fs=("flip", -.21), rr=("flip", .04)), vehicle=2, sound="pdw", pitch=1.2,
    cost=dict(IRON_INGOT=12, REDSTONE=2))
gun("qcw05", "smg", "QCW-05", "消音筒と高い握把を持つブルパップ", (3.85, 900, 50, 52, 2.0, .33, 8.2),
    B(-.46, .30, -.17, .128, col=K, low=K, fg="slim", guard="full", mg=("straight", .120, D), handle="none", mz="none",
      br=.008, ex=[c(.040, -.46, .040, -.19, .026, K), mm((0, .064, -.12), (0, .112, -.09), .014, .016, K),
                   mm((0, .064, .11), (0, .112, .09), .014, .016, K), b(-.008, .106, -.10, .008, .114, .10, K)],
      fs=("flip", -.09), rr=("peep", .085)), sound="smg", pitch=.83, volume=1)
gun("am180", "smg", "アメリカン180", "上の円盤弾倉。超軽反動の小口径", (3.6, 1150, 71, 74, 1.9, .25, 8.1),
    R("smg", -.50, .34, .140, col=G, low=W, rf=-.14, hg=("wood", -.28, W), st=("wood", W), gr=("wrist", W),
      mz="none", br=.008, ex=[("c", (0, .072, -.05), (0, .104, -.05), .085, D), ("c", (0, .104, -.05), (0, .114, -.05), .026, S)],
      fs=("guard", -.47), rr=("peep", -.14)), slow=.05, sound="pdw", pitch=1.22, cost=dict(IRON_INGOT=9, OAK_PLANKS=3))

# ------------------------------------------------------------ 機関銃
gun("mg42", "lmg", "MG42", "四角い穴あき筒の高速機銃。跳ねが強い", (7.3, 1180, 50, 92, 3.1, .92, 14.0),
    R("lmg", -.80, .40, .124, col=G, low=K, rf=-.20, rb=.09, hg=("none", -.20, G), st=("wood", W), gr=("hk", W),
      mg=("ammodrum", .10, D), mz="cone", br=.011, ex=[b(-.028, .010, -.70, .028, .068, -.20, G, "holes"),
      ("bipod", -.66, .012, -.17, .085)], fs=("guard", -.68), rr=("notch", -.10)), slow=.18, vehicle=5, sound="hmg",
    pitch=1.2)
gun("mg34", "lmg", "MG34", "丸い穴あき筒の汎用機銃", (7.5, 900, 50, 84, 2.2, .78, 14.4),
    R("lmg", -.82, .40, .120, col=K, low=G, rf=-.18, rb=.07, hg=("none", -.18, K), st=("a2", W), gr=("wrist", W),
      mg=("ammodrum", .10, K), mz="booster", br=.010, ex=[("c", (0, .040, -.74), (0, .040, -.18), .027, G),
      bb(.025, .030, -.70, .030, .050, -.24, K, "holes"), ("bipod", -.72, .016, -.17, .075)],
      fs=("hood", -.73), rr=("notch", -.08)), slow=.16, vehicle=5, sound="battle_rifle", pitch=1.06)
gun("bren", "lmg", "ブレン Mk III", "上へ伸びる湾曲弾倉。非常に正確", (7.9, 550, 45, 62, .95, .60, 14.6),
    R("lmg", -.74, .38, .112, col=G, low=K, rf=-.19, rb=.08, hg=("wood", -.32, W), st=("wood", W), gr=("wrist", W),
      mz="cone", br=.010, ex=[mm((.012, .072, -.11), (.040, .150, -.12), .024, .060, K),
      mm((.040, .150, -.12), (.078, .212, -.15), .022, .058, K), ("bipod", -.60, .022, -.17, .075),
      c(.024, -.62, .024, -.20, .010, G), mm((0, .074, -.02), (0, .118, -.02), .010, .030, W)],
      fs=("guard", -.66), rr=("peep", .07)), ammo="rifle_mag", slow=.11, modes=["auto", "semi"], vehicle=5,
    sound="battle_rifle", pitch=.88, cost=dict(IRON_INGOT=18, OAK_PLANKS=4, REDSTONE=2))
gun("lewis", "lmg", "ルイス軽機関銃", "太い冷却筒と上の円盤弾倉", (7.7, 560, 47, 80, 2.0, .68, 13.6),
    R("lmg", -.78, .40, .146, col=G, low=K, rf=-.16, rb=.08, hg=("none", -.16, G), st=("wood", W), gr=("wrist", W),
      mz="none", br=.010, ex=[("c", (0, .040, -.68), (0, .040, -.18), .044, D), c(.040, -.70, .040, -.68, .036, G),
      ("c", (0, .086, -.09), (0, .114, -.09), .095, G), ("c", (0, .114, -.09), (0, .122, -.09), .030, K),
      ("bipod", -.64, .000, -.17, .075)], fs=("ears", -.66), rr=("peep", .08)), slow=.18, vehicle=5,
    sound="battle_rifle", pitch=.82, cost=dict(IRON_INGOT=18, OAK_PLANKS=4))
gun("bar", "lmg", "M1918A2 BAR", "20発の箱弾倉。重い単発の力", (8.8, 550, 45, 70, 1.7, .94, 15.2),
    R("smg", -.82, .40, .106, col=G, low=K, rf=-.18, rb=.09, hg=("stock", -.42, W), st=("wood", W), gr=("wrist", W),
      mg=("boxmag", .100, G), mz="bird", br=.0105, ex=[("bipod", -.70, .030, -.17, .08),
      b(-.022, -.016, -.19, .022, .014, .08, W), c(.024, -.62, .024, -.42, .010, G)],
      fs=("guard", -.72), rr=("peep", .05)), ammo="rifle_mag", slow=.13, modes=["auto", "semi"], vehicle=6,
    sound="battle_rifle", pitch=.8, cost=dict(IRON_INGOT=18, OAK_PLANKS=4, REDSTONE=2))
gun("dp27", "lmg", "DP-27", "上の薄い円盤弾倉と二脚の軽い機銃", (7.6, 580, 47, 76, 1.8, .74, 14.8),
    R("smg", -.80, .39, .132, col=G, low=K, rf=-.18, hg=("holes", -.55, G), st=("thumb", W), gr=("wrist", W),
      mz="cone", br=.010, ex=[("c", (0, .070, -.10), (0, .092, -.10), .110, D), c(.092, -.10, .10, -.10, .035, G),
      ("bipod", -.68, .024, -.17, .09), c(.040, -.55, .040, -.19, .018, K)],
      fs=("hood", -.74), rr=("notch", -.24)), ammo="mg_belt", slow=.1, vehicle=4, sound="battle_rifle", pitch=.98,
    cost=dict(IRON_INGOT=17, OAK_PLANKS=4))
gun("rpk16", "lmg", "RPK-16", "黒い樹脂とレールの新型分隊火器", (6.1, 700, 95, 74, 1.55, .50, 14.0),
    R("ak", -.66, .32, .112, col=K, low=K, hg=("mlok", -.42, K), st=("fold", K), gr=("hk", K), mg=("drum", .09, D),
      mz="can", br=.010, rf=-.17, ex=[b(-.011, .062, -.14, .011, .072, .05, G, "rail"), ("bipod", -.39, .012, -.15, .06)],
      fs=("post", -.40), rr=("flip", .045)), ammo="rifle_mag", slow=.07, modes=["auto", "semi"], vehicle=3,
    sound="rifle", pitch=.87, volume=3, cost=dict(IRON_INGOT=18, REDSTONE=3))
gun("m1919", "lmg", "M1919A6", "穴あき筒と肩当てを足した車載機銃", (8.4, 550, 150, 146, 2.0, .66, 13.2),
    R("lmg", -.74, .42, .118, col=D, low=D, rf=-.22, rb=.06, hg=("none", -.22, D), st=("skel", G), gr=("straight", W),
      mg=("ammobox", .140, OD), mz="cone", br=.012, ex=[("c", (0, .040, -.64), (0, .040, -.22), .030, D),
      bb(.028, .030, -.62, .033, .050, -.26, K, "holes"), ("bipod", -.66, .016, -.17, .09),
      mm((0, .088, -.02), (0, .130, -.02), .010, .010, G), b(-.008, .126, -.10, .008, .136, .02, W)],
      fs=("guard", -.62), rr=("peep", .07)), slow=.24, vehicle=6, sound="hmg", pitch=.86,
    cost=dict(IRON_INGOT=24, REDSTONE=3))
gun("type99lmg", "lmg", "99式軽機関銃", "上の湾曲弾倉と提げ手を持つ機銃", (7.8, 800, 45, 64, 1.5, .76, 14.3),
    R("smg", -.77, .36, .112, col=G, low=K, rf=-.18, hg=("none", -.18, G), st=("thumb", W), gr=("wrist", W),
      mz="cone", br=.011, ex=[c(.040, -.56, .040, -.20, .022, G), c(.040, -.52, .040, -.50, .028, D),
      c(.040, -.45, .040, -.43, .028, D), c(.040, -.38, .040, -.36, .028, D), c(.040, -.31, .040, -.29, .028, D),
      mm((.012, .064, -.10), (.040, .150, -.11), .022, .055, D), mm((.040, .150, -.11), (.070, .200, -.13), .020, .052, D),
      mm((0, .060, -.34), (0, .140, -.27), .008, .010, S), b(-.010, .136, -.29, .010, .152, -.21, W),
      ("bipod", -.64, .020, -.17, .07)], fs=("guard", -.70), rr=("drum", .045)), ammo="rifle_mag", slow=.1,
    modes=["auto"], vehicle=5, sound="battle_rifle", pitch=1.1, cost=dict(IRON_INGOT=18, OAK_PLANKS=4, REDSTONE=2))
gun("type62", "lmg", "62式機関銃", "弾帯給弾の軽めの汎用機銃", (7.4, 620, 100, 122, 2.5, .72, 14.1),
    R("lmg", -.76, .37, .124, col=K, low=K, rf=-.20, rb=.08, hg=("wood", -.36, W), st=("a2", W), gr=("ar", W),
      mg=("ammobag", .095, OG), mz="slant", br=.010, ex=[("bipod", -.62, .020, -.17, .07),
      c(.040, -.56, .040, -.38, .014, G), mm((0, .086, -.08), (0, .122, -.08), .010, .010, G),
      b(-.008, .118, -.14, .008, .128, -.02, K)], fs=("hood", -.64), rr=("peep", .05)), slow=.16, vehicle=5,
    sound="battle_rifle", pitch=1.04)
gun("mk48", "lmg", "Mk 48", "軽量化した7.62mm分隊機銃", (7.7, 730, 100, 120, 2.2, .90, 15.0),
    R("lmg", -.65, .34, .128, col=T, low=K, rf=-.22, rb=.09, hg=("quad", -.42, T), st=("m4", T), gr=("ar", T),
      mg=("ammobag", .110, T), mz="bird", br=.012, ex=[("folded", -.45, .024, .15), c(.040, -.56, .040, -.44, .018, D),
      mm((0, .06, -.46), (0, .10, -.42), .010, .010, K), b(-.008, .096, -.43, .008, .106, -.33, K)],
      fs=("post", -.53), rr=("flip", .06)), slow=.15, vehicle=6, sound="hmg", pitch=1.08, cost=dict(IRON_INGOT=24, REDSTONE=4))
gun("m250", "lmg", "M250", "6.8mm弾の新型機銃。貫通力が高い", (8.1, 700, 100, 112, 1.6, .86, 15.4),
    R("lmg", -.70, .32, .130, col=T, low=T, rf=-.22, rb=.08, hg=("mlok", -.46, T), st=("fold", T), gr=("ar", T),
      mg=("ammobag", .095, SD), mz="can", br=.012, ex=[("folded", -.44, .024, .16), ("vg", -.36, .012, T)],
      fs=("flip", -.44), rr=("flip", .06)), slow=.17, vehicle=6, sound="lmg", pitch=.83, volume=3,
    cost=dict(IRON_INGOT=26, REDSTONE=4, DIAMOND=1))
gun("mg5", "lmg", "HK121 (MG5)", "高い提げ手を持つ重めの汎用機銃", (8.2, 770, 120, 134, 1.9, .82, 14.7),
    R("lmg", -.77, .40, .136, col=D, low=K, rf=-.23, rb=.10, hg=("holes", -.44, D), st=("thumb", D), gr=("hk", K),
      mg=("ammobox", .125, K), mz="brake", br=.012, ex=[("folded", -.48, .024, -.16),
      mm((0, .086, -.20), (0, .150, -.17), .012, .014, K), mm((0, .086, -.04), (0, .150, -.07), .012, .014, K),
      b(-.008, .146, -.18, .008, .156, -.06, K), c(.040, -.64, .040, -.44, .016, K)],
      fs=("post", -.60), rr=("drum", .06)), slow=.22, vehicle=6, sound="hmg", pitch=.95, cost=dict(IRON_INGOT=25, REDSTONE=4))
gun("hk21", "lmg", "HK21E", "G3を基にしたローラー式の機銃", (7.1, 800, 100, 118, 1.45, .80, 14.6),
    R("hk", -.72, .36, .112, col=K, low=K, rf=-.19, hg=("round", -.45, K), st=("a2", K), gr=("hk", K),
      mg=("ammobox", .115, D), mz="bird", br=.0115, ex=[("bipod", -.47, .012, -.16, .07), c(.040, -.62, .040, -.45, .015, G)],
      fs=("hood", -.60), rr=("drum", .045)), slow=.13, vehicle=5, sound="battle_rifle", pitch=1.0)
gun("mg36", "lmg", "MG36", "100連の双子ドラムを持つG36型", (5.7, 750, 100, 82, 1.45, .46, 13.8),
    R("poly", -.66, .31, .128, col=K, hg=("poly", -.38, K), st=("fold", K), gr=("hk", K), mg=("twin", .120, "canopy"),
      mz="bird", heavy=.12, ex=[("bipod", -.42, .012, -.16, .065), b(-.008, .078, -.14, .008, .100, -.11, K),
      b(-.008, .078, .03, .008, .100, .06, K), b(-.009, .096, -.14, .009, .104, .06, K)],
      fs=("hood", -.40), rr=("flip", .048)), ammo="rifle_mag", slow=.09, modes=["auto", "semi"], vehicle=3,
    sound="rifle", pitch=1.01, cost=dict(IRON_INGOT=19, REDSTONE=4))
gun("l86a2", "lmg", "L86A2 LSW", "長銃身と二脚のブルパップ支援銃", (6.4, 650, 45, 58, .95, .55, 15.3),
    B(-.68, .35, -.30, .110, col=OG, low=K, fg="box", mg=("straight", .170, G), deep=True, mz="bird", br=.0105,
      ex=[c(.024, -.56, .024, -.28, .009, K), ("bipod", -.52, .012, -.17, .08), ("vg", .16, -.026, OG),
          b(-.012, .052, -.24, .012, .072, -.15, K)], fs=("ears", -.29), rr=("peep", .10)),
    ammo="rifle_mag", zoom=.55, slow=.08, modes=["auto", "semi"], vehicle=3, sound="rifle", pitch=.91,
    cost=dict(IRON_INGOT=18, GLASS=2))
gun("stoner63", "lmg", "ストーナー 63A", "右に弾箱を抱える組み替え式の軽機銃", (5.4, 900, 150, 110, 2.1, .50, 13.9),
    R("smg", -.62, .31, .112, col=K, low=K, rf=-.18, hg=("holes", -.34, K), st=("a2", K), gr=("ar", K),
      mz="rings", br=.010, ex=[b(.020, -.14, -.17, .085, -.02, -.03, OD, "label"), b(.018, -.02, -.14, .05, .02, -.06, G),
      ("bipod", -.48, .024, -.16, .065), c(.066, -.40, .066, -.20, .008, G), b(-.008, .060, -.42, .008, .075, -.39, K)],
      fs=("guard", -.44), rr=("peep", .048)), slow=.1, pitch=1.16)
gun("qjb95", "lmg", "QJB-95", "ドラムを積んだブルパップ支援銃", (6.3, 650, 75, 68, 1.65, .52, 13.7),
    B(-.62, .33, -.28, .150, col=K, low=K, fg="slope", guard="full", mg=("drum", .04, D), magz=.14, handle="none",
      mz="brake", br=.0105, ex=[mm((0, .066, -.16), (0, .134, -.11), .018, .020, K),
      mm((0, .066, .12), (0, .134, .10), .018, .022, K), b(-.009, .126, -.125, .009, .134, .115, K),
      ("bipod", -.48, .030, -.17, .075)], fs=("ears", -.24), rr=("peep", .09)), ammo="rifle_mag", slow=.09,
    modes=["auto", "semi"], vehicle=3, sound="battle_rifle", pitch=1.13, cost=dict(IRON_INGOT=18, REDSTONE=3))
gun("chauchat", "lmg", "ショーシャ M1915", "半月形の弾倉。安いが扱いにくい", (8.0, 1000, 45, 68, 3.2, .95, 13.0),
    R("smg", -.72, .36, .112, col=D, low=D, rf=-.20, hg=("none", -.20, D), st=("wood", W), gr=("wrist", W),
      mz="cone", br=.011, ex=[c(.040, -.46, .040, -.20, .032, G), b(-.015, -.060, -.185, .015, -.010, -.115, G), b(-.0145, -.098, -.180, .0145, -.055, -.100, G),
      b(-.014, -.124, -.160, .014, -.093, -.075, G), b(-.0135, -.136, -.130, .0135, -.118, -.060, G),
      ("vg", -.27, .016, W), ("bipod", -.56, .024, -.19, .09)], fs=("guard", -.66), rr=("notch", .03)),
    ammo="rifle_mag", slow=.15, vehicle=4, sound="battle_rifle", pitch=.76, cost=dict(IRON_INGOT=12, OAK_PLANKS=4))

# ------------------------------------------------------------ 散弾銃
def tube_(z1, z2, r=.012):
    return ("tubemag", z1, z2, .008, r)


gun("m1887", "shotgun", "ウィンチェスター M1887", "下の輪を引いて装填するレバー式", (4.0, 75, 5, 56, 4.9, 3.6, 7.7),
    R("pump", -.60, .34, .092, col=G, low=G, rf=-.15, hg=("wood", -.34, W), st=("wood", W), gr=("wrist", W), mz="none",
      br=.014, ex=[b(-.005, .050, -.59, .005, .078, -.57, G), tube_(-.54, -.15), b(-.006, -.085, -.02, .006, -.075, .08, G), b(-.006, -.080, -.03, .006, -.010, -.018, G),
                   mm((0, -.080, .075), (0, -.020, .095), .012, .012, G), ("hammers", .055)],
      fs=("bead", -.58), rr=("notch", .02)), pellets=9, pitch=.82, cost=dict(IRON_INGOT=8, OAK_PLANKS=4))
gun("auto5", "shotgun", "ブローニング オート5", "角張った背を持つ半自動の古参", (3.3, 190, 5, 62, 5.3, 3.2, 8.1),
    R("pump", -.66, .34, .098, col=G, low=G, rf=-.19, hg=("stock", -.40, W), st=("wood", W), gr=("wrist", W), mz="none",
      br=.012, ex=[b(-.005, .048, -.65, .005, .084, -.63, G), tube_(-.52, -.19, .013), b(-.022, .060, -.02, .022, .080, .07, G)], fs=("bead", -.64),
      rr=("notch", .045)), modes=["semi"], pitch=.93, cost=dict(IRON_INGOT=12, OAK_PLANKS=3))
gun("ithaca37", "shotgun", "イサカ M37", "下から排莢する軽いポンプ式", (3.5, 100, 4, 46, 4.7, 3.4, 8.2),
    R("pump", -.58, .33, .086, col=K, low=K, rf=-.17, hg=("pump", -.38, T), st=("wood", T), gr=("wrist", T), mz="none",
      br=.012, ex=[b(-.005, .048, -.57, .005, .072, -.55, G), tube_(-.54, -.17), b(-.014, -.020, -.12, .014, -.007, -.04, S)], fs=("bead", -.56), rr=("notch", .02)),
    pitch=1.08, cost=dict(IRON_INGOT=7, OAK_PLANKS=3))
gun("trenchgun", "shotgun", "ウィンチェスター M12", "放熱覆いと着剣座を持つ戦闘型", (3.75, 95, 6, 70, 5.1, 3.0, 7.9),
    R("pump", -.57, .34, .096, col=D, low=D, rf=-.18, hg=("pump", -.36, W), st=("wood", W), gr=("ar", W), mz="none",
      br=.012, ex=[tube_(-.49, -.18, .011), b(-.022, .022, -.52, .022, .068, -.20, D, "holes"),
                   b(-.012, -.012, -.55, .012, .030, -.515, G), c(-.016, -.56, -.016, -.50, .006, S)],
      fs=("post", -.53), rr=("notch", .035)), pitch=.87)
gun("nova", "shotgun", "ベネリ Nova", "銃床まで一体の樹脂製ポンプ式", (3.2, 85, 5, 44, 4.3, 2.7, 8.2),
    R("poly", -.66, .33, .104, col=OD, low=OD, rf=-.18, hg=("pump", -.43, OD), st=("thumb", OD), gr=("wrist", OD), mz="none",
      br=.012, ex=[b(-.005, .048, -.65, .005, .090, -.63, G), tube_(-.56, -.18), mm((0, .040, .05), (0, .020, .14), .036, .050, OD)], fs=("bead", -.64),
      rr=("peep", .04)), modes=["pump"], pitch=1.02)
gun("m3super90", "shotgun", "ベネリ M3", "手動と自動を切り替えられる両用式", (3.3, 130, 8, 76, 4.6, 2.9, 7.8),
    R("pump", -.62, .31, .100, col=K, low=K, rf=-.18, hg=("pump", -.45, K), st=("skel", K), gr=("target", K), mz="rings",
      br=.012, ex=[tube_(-.57, -.18, .0125), b(-.010, .067, -.16, .010, .074, .05, G, "rail")], fs=("ears", -.57),
      rr=("drum", .045)), modes=["pump", "semi"], pitch=.98, cost=dict(IRON_INGOT=13, REDSTONE=1))
gun("mossberg500", "shotgun", "モスバーグ 500", "軽快な家庭防衛向けポンプ式", (3.0, 110, 6, 50, 5.2, 2.5, 8.3),
    R("pump", -.52, .30, .088, col=K, low=K, rf=-.17, hg=("pump", -.36, K), st=("fold", K), gr=("target", K), mz="none",
      br=.012, ex=[b(-.005, .048, -.51, .005, .074, -.49, G), tube_(-.44, -.17), ("shells", -.022, -.11, 4)], fs=("bead", -.50), rr=("notch", .03)), pitch=1.12,
    cost=dict(IRON_INGOT=8, OAK_PLANKS=2))
gun("ks23", "shotgun", "KS-23", "極太の砲身。一撃は重いが弾が少ない", (4.2, 70, 3, 52, 4.0, 4.4, 7.6),
    R("ak", -.55, .32, .104, col=G, low=K, rf=-.18, hg=("pump", -.40, W), st=("ak", W), gr=("wrist", W), mz="rings",
      br=.019, ex=[tube_(-.44, -.18, .016)], fs=("hood", -.49), rr=("notch", -.12), oz=-.02), slow=.07, pellets=11,
    pitch=.74, volume=5, cost=dict(IRON_INGOT=13, OAK_PLANKS=4))
gun("mts255", "shotgun", "MTs-255", "回転弾倉を持つ5連の散弾銃", (3.45, 120, 5, 68, 4.2, 3.5, 8.0),
    X("mts255", zs=.36, sight=.110), modes=["semi"], pitch=.91, cost=dict(IRON_INGOT=13, OAK_PLANKS=2))
gun("striker", "shotgun", "ストライカー", "大きな回転ドラムの12連", (2.5, 200, 12, 90, 6.3, 2.4, 7.5),
    R("smg", -.42, .26, .118, col=D, low=K, rf=-.14, hg=("holes", -.34, K), st=("topfold", G), gr=("hk", K), mz="none",
      br=.013, ex=[("c", (0, -.012, -.155), (0, -.012, -.04), .070, D), c(-.012, -.17, -.012, -.155, .030, S),
                   ("vg", -.27, .016, K)], fs=("guard", -.32), rr=("peep", .045)), modes=["semi"], slow=.08, pitch=.94,
    cost=dict(IRON_INGOT=17, REDSTONE=3))
gun("usas12", "shotgun", "USAS-12", "提げ手とドラムの重い全自動", (2.6, 290, 20, 92, 5.6, 2.2, 7.6),
    R("poly", -.60, .36, .150, col=K, low=K, rf=-.20, hg=("round", -.40, K), st=("a2", K), gr=("ar", K),
      mg=("drum", .09, D), mz="cone", br=.014, ex=[("carry", -.12, .06, .130, K)], fs=("a", -.46), rr=("peep", .04)),
    modes=["auto", "semi"], slow=.14, pitch=.84, cost=dict(IRON_INGOT=22, REDSTONE=4))
gun("jackhammer", "shotgun", "パンコア ジャックハンマー", "回転筒を後ろに置く試作全自動", (2.4, 240, 10, 74, 6.0, 2.0, 7.7),
    B(-.48, .33, -.30, .136, col=OG, low=K, fg="box", mg=("drum", .02, K), magz=.13, mz="cone", br=.014, handle="none",
      ex=[mm((0, .064, -.20), (0, .112, -.12), .018, .020, OG), mm((0, .064, .09), (0, .112, .04), .018, .020, OG),
          b(-.010, .106, -.13, .010, .118, .05, OG)], fs=("a", -.245), rr=("peep", .15)), modes=["auto"], slow=.09,
    pitch=1.04, cost=dict(IRON_INGOT=20, REDSTONE=4))
gun("vepr12", "shotgun", "Vepr-12", "角箱弾倉とレールを持つAK型", (2.9, 260, 10, 48, 5.0, 2.9, 7.7),
    R("ak", -.62, .31, .112, col=K, low=K, rf=-.19, hg=("mlok", -.40, K), st=("ctr", K), gr=("hk", K),
      mg=("boxmag", .150, K), mz="booster", br=.014, ex=[b(-.011, .062, -.14, .011, .074, .05, G, "rail")],
      fs=("flip", -.38), rr=("flip", .045)), modes=["semi"], pellets=8, pitch=1.04, cost=dict(IRON_INGOT=15, REDSTONE=2))
gun("uts15", "shotgun", "UTS-15", "上に二本の弾倉管を持つ樹脂ブルパップ", (2.9, 90, 14, 86, 4.5, 3.0, 8.0),
    B(-.40, .33, -.28, .142, col=T, low=K, fg="slope", guard="full", mg=("floor", .0, K), mz="none", br=.013, handle="none",
      ex=[c(.076, -.26, .076, .24, .014, K, x=-.017), c(.076, -.26, .076, .24, .014, K, x=.017),
          b(-.008, .088, -.20, .008, .104, .14, T), ("vg", -.23, .000, K)], fs=("flip", -.18), rr=("peep", .11)),
    modes=["pump"], slow=.04, pitch=1.06, cost=dict(IRON_INGOT=16, REDSTONE=1))
gun("neostead", "shotgun", "ネオステッド", "銃身の上の弾倉管から交互に給弾", (3.1, 80, 12, 82, 4.1, 2.8, 7.9),
    X("neostead", sight=.122), pitch=1.14, cost=dict(IRON_INGOT=15, OAK_PLANKS=1))
gun("spas15", "shotgun", "SPAS-15", "提げ手と箱弾倉の切替式散弾銃", (3.15, 160, 8, 50, 5.4, 3.1, 7.5),
    R("poly", -.58, .31, .156, col=D, low=K, rf=-.19, hg=("pump", -.42, K), st=("skel", G), gr=("hk", K),
      mg=("boxmag", .130, G), mz="rings", br=.013, ex=[("carry", -.12, .05, .134, K)], fs=("a", -.45), rr=("peep", .03)),
    modes=["pump", "semi"], slow=.06, pitch=.9, cost=dict(IRON_INGOT=16, REDSTONE=2))
gun("mka1919", "shotgun", "MKA 1919", "AR型の操作を持つ自動散弾銃", (2.55, 280, 5, 36, 4.8, 2.3, 8.0),
    R("ar", -.60, .30, .118, col=SD, low=SD, rf=-.19, hg=("quad", -.40, SD), st=("m4", SD), gr=("ar", SD),
      mg=("boxmag", .070, SD), mz="brake", br=.014, fs=("flip", -.38)), modes=["semi"], pitch=1.16,
    cost=dict(IRON_INGOT=14, REDSTONE=1))
gun("dp12", "shotgun", "DP-12", "二連の銃身と二連弾倉のブルパップ", (4.1, 80, 14, 90, 4.6, 4.1, 7.5),
    B(-.44, .34, -.31, .110, col=K, low=K, fg="rail", guard="full", mg=("floor", .0, K), mz="none", br=.012,
      ex=[c(.040, -.43, .040, -.14, .013, G, x=-.022), c(.040, -.43, .040, -.14, .013, G, x=.022),
          b(-.036, .022, -.43, .036, .058, -.41, K), ("vg", -.23, .000, K)], fs=("flip", -.19), rr=("peep", .08)),
    slow=.08, pellets=12, pitch=.86, cost=dict(IRON_INGOT=18, REDSTONE=2))
gun("coachgun", "shotgun", "ソードオフ二連銃", "切り詰めた水平二連。至近距離専用", (3.9, 300, 2, 40, 6.5, 4.5, 7.5),
    X("coach", sight=.072), modes=["semi"], pellets=10, pitch=.97, cost=dict(IRON_INGOT=5, OAK_PLANKS=3))
gun("overunder", "shotgun", "上下二連散弾銃", "長い銃身でまとまる競技用の二連", (3.8, 210, 2, 38, 4.0, 3.8, 8.5),
    X("overunder", zs=.38, sight=.080), modes=["semi"], pellets=10, zoom=.3, pitch=.95,
    cost=dict(IRON_INGOT=7, OAK_PLANKS=5))

# ------------------------------------------------------------ 拳銃
gun("glock26", "pistol", "グロック26", "手に隠れる小型版。取り回しが軽い", (4.7, 380, 10, 22, 2.1, 1.3, 8.6),
    P(-.122, col=K, low=K, serr=2, gl=.080, ga=.020, hw=.015, guard="square", base=K, rb=.042), pitch=1.14,
    cost=dict(IRON_INGOT=3, REDSTONE=1))
gun("luger", "pistol", "ルガー P08", "尺取り虫のように動く尾部と細い銃身", (5.3, 240, 8, 30, 1.0, 1.25, 10.0),
    P(-.185, col=G, low=G, slide="tt", ga=.046, gw=.022, gd=.036, panel=W, rail=False, dust=-.09, sf=-.09, guard="round",
      ex=[("c", (-.022, .047, .022), (.022, .047, .022), .011, G), b(-.008, .044, .004, .008, .056, .036, G)]), pitch=1.06)
gun("p38", "pistol", "ワルサー P38", "露出した銃身と初期のダブルアクション機構", (5.4, 260, 8, 24, 1.25, 1.3, 9.2),
    P(-.170, col=D, low=D, slide="open", hammer=True, ga=.030, panel="leather", rail=False, dust=-.12, serr=0,
      base=D, guard="round", ex=[b(-.009, .022, -.13, .009, .040, -.115, D)]), pitch=1.02)
gun("ppk", "pistol", "ワルサー PPK", "薄く小さい護身用。軽い反動", (4.3, 320, 7, 20, 1.9, .82, 7.9),
    P(-.108, .048, col=D, low=D, slide="round", hammer=True, rb=.040, sf=-.103, gl=.084, hw=.0118, panel=K, rail=False,
      dust=-.085, guard="round", br=.0045, ga=.024, gd=.036, base=D), pitch=1.2, sound="smg", volume=2,
    cost=dict(IRON_INGOT=3))
gun("c96", "pistol", "モーゼル C96", "引き金前の箱弾倉と箒の柄の握り", (6.0, 250, 10, 46, 1.15, 1.45, 11.8),
    P(-.245, col=G, low=G, slide="box", hammer="ring", sf=-.13, br=.0065, ga=.040, gl=.096, gw=.026, gd=.032, panel=W,
      rail=False, dust=-.12, base=W, guard="round", ex=[b(-.014, -.070, -.12, .014, .004, -.076, G, "panel"),
      c(.031, -.19, .031, -.13, .009, G)]), vehicle=2, pitch=1.04, cost=dict(IRON_INGOT=6, OAK_PLANKS=2))
gun("hipower", "pistol", "ブローニング ハイパワー", "13発を収める息の長い名銃", (5.05, 290, 13, 25, 1.4, 1.1, 9.1),
    P(-.163, col=G, low=G, hammer="ring", panel=W, gw=.027, rail=False, dust=-.12, slide="round", ga=.028, serr=2,
      guard="square", base=S), pitch=.98)
gun("saa", "pistol", "コルト SAA", "撃鉄を起こして撃つ古風な回転式", (10.5, 85, 6, 66, 1.4, 2.4, 10.4),
    V(-.24, col=G, cyl=.022, br=.0085, lug="none", gc="white", cap="white"), sound="magnum", pitch=.94, volume=3,
    cost=dict(IRON_INGOT=5, OAK_PLANKS=2))
gun("python", "pistol", "コルト パイソン", "通気帯と重い銃身下。精度抜群", (9.2, 130, 6, 56, .92, 2.0, 11.8),
    V(-.245, col="gunmetal", cyl=.023, lug="full", rib="vents", gc="wood", cap="brass"), sound="magnum", pitch=1.1,
    volume=3, zoom=.3, cost=dict(IRON_INGOT=7, OAK_PLANKS=2))
gun("m29", "pistol", "S&W M29 .44", "大口径の黒い回転式。反動が重い", (12.5, 90, 6, 62, 1.15, 3.8, 11.4),
    V(-.255, .074, col=K, cc=D, cyl=.025, br=.011, lug="half", gc="wood"), vehicle=3, sound="magnum", pitch=.86,
    volume=3, zoom=.3, cost=dict(IRON_INGOT=8, OAK_PLANKS=1))
gun("webley", "pistol", "ウェブリー Mk VI", "中折れして素早く込める回転式", (8.6, 110, 6, 40, 1.8, 2.1, 7.9),
    V(-.19, col=D, cc=G, cyl=.026, br=.0105, lug="half", rib="rivets", gc="wood", cap="steel",
      ex=[b(-.014, .044, .030, .014, .066, .050, D), ("c", (0, -.108, .066), (0, -.124, .070), .005, S)]),
    sound="magnum", pitch=.8, volume=3, cost=dict(IRON_INGOT=6))
gun("nagant", "pistol", "ナガン M1895", "7連で静かめの回転式。装填は遅い", (7.2, 150, 7, 60, 1.05, 1.5, 9.0),
    V(-.23, col=G, cyl=.020, br=.0062, lug="none", gc="wood", cap="wood",
      ex=[c(.032, -.13, .032, -.085, .010, G)]), sound="pistol", pitch=1.12, cost=dict(IRON_INGOT=4, OAK_PLANKS=1))
gun("type14", "pistol", "十四年式拳銃", "丸い槓桿と細い銃身の旧式", (4.6, 270, 8, 29, 1.2, .9, 9.0),
    P(-.190, col=G, low=G, slide="round", sf=-.08, br=.0058, ga=.036, gl=.108, gw=.020, gd=.038, panel=W, rail=False,
      dust=-.09, guard="round", ex=[c(.032, .044, .032, .068, .012, G), c(.032, .066, .032, .074, .015, D),
      c(.031, -.19, .031, -.175, .009, G)]), pitch=1.18, cost=dict(IRON_INGOT=3, OAK_PLANKS=1))
gun("welrod", "pistol", "ウェルロッド", "筒型の消音単発拳銃。極めて静か", (9.8, 70, 5, 52, .9, 1.0, 7.8),
    P(-.270, .056, col=D, low=D, slide="round", sf=-.07, ga=.014, gl=.100, gw=.022, gd=.034, panel="rubber", rail=False,
      dust=-.06, serr=0, guard="round", rr="notch",
      ex=[c(.031, -.27, .031, -.05, .017, K), c(.031, -.275, .031, -.262, .019, G), c(.031, .040, .031, .066, .013, S)]),
    modes=["semi"], sound="smg", pitch=.7, volume=1, cost=dict(IRON_INGOT=5))
gun("mk23", "pistol", "Mk 23", "下の照明装置を持つ大型の特殊拳銃", (6.9, 220, 12, 34, .95, 1.35, 8.4),
    P(-.185, col=K, low=D, hammer=True, hw=.0165, gw=.031, gd=.050, ga=.028, serr=4, guard="hook",
      ex=[b(-.013, -.038, -.150, .013, -.006, -.082, K, "panel"), c(-.022, -.156, -.022, -.150, .009, "lens_red"),
          c(.031, -.20, .031, -.175, .009, S)]), pitch=.9, cost=dict(IRON_INGOT=7, REDSTONE=1))
gun("p7m13", "pistol", "HK P7M13", "握り込んで撃つ安全装置を持つ", (5.15, 330, 13, 30, .98, 1.2, 9.35),
    P(-.152, col=D, low=D, serr=4, gd=.046, ga=.034, panel=K, dust=-.10, hw=.0125, guard="square", slide="box",
      ex=[mm((0, -.012, -.014), (0, -.090, .010), .012, .010, K), b(-.0135, -.006, -.075, .0135, .010, -.052, D, "vents")]), pitch=1.13,
    cost=dict(IRON_INGOT=5))
gun("aps", "pistol", "スチェッキン APS", "20連で連射もできる大型拳銃", (4.45, 750, 20, 33, 2.4, 1.2, 9.4),
    P(-.195, col=G, low=G, slide="box", hammer="ring", panel=W, gl=.134, gw=.028, serr=0, rail=False, dust=-.14,
      ex=[b(-.012, -.150, .014, .012, -.134, .070, W), c(.031, -.215, .031, -.19, .008, G)]), modes=["auto", "semi"],
    pitch=.94, cost=dict(IRON_INGOT=6, OAK_PLANKS=1))
gun("m93r", "pistol", "ベレッタ 93R", "前握りを起こす3点射の拳銃", (4.2, 1100, 20, 34, 2.0, 1.4, 9.0),
    P(-.200, col=D, low=D, slide="open", hammer="ring", mz="comp", ext=.050, gw=.027, panel=W, rail=False, dust=-.13,
      sf=-.165, ex=[mm((0, .008, -.125), (0, -.062, -.108), .016, .014, K)]), modes=["burst", "semi"], pitch=1.05,
    cost=dict(IRON_INGOT=7, REDSTONE=1))
gun("rhino", "pistol", "キアッパ ライノ", "下側の薬室から撃つ跳ねない回転式", (8.4, 150, 6, 62, 1.3, 1.6, 10.6),
    V(-.20, col=K, cc=D, cyl=.022, br=.007, lug="full", gc="rubber",
      ex=[b(-.010, .000, -.195, .010, .030, -.085, K, "panel"), c(.018, -.200, .018, -.192, .007, S),
          b(-.013, .052, -.070, .013, .070, .050, K)]), sound="magnum", pitch=1.18, volume=3,
    cost=dict(IRON_INGOT=7, REDSTONE=1))
gun("gsh18", "pistol", "GSh-18", "軽い枠で18発。貫通弾を使える", (5.0, 350, 18, 32, 1.75, 1.45, 10.8),
    P(-.146, col=S, low=OD, serr=2, hw=.0158, gw=.028, gd=.044, guard="hook", panel=OD, br=.006, ga=.024,
      ex=[c(.031, -.156, .031, -.140, .010, K)]), vehicle=2, pitch=1.07, cost=dict(IRON_INGOT=5))
gun("sr1", "pistol", "SR-1 ヴェクトル", "防弾衣を抜く強装弾の拳銃", (7.4, 230, 18, 40, 1.55, 1.9, 11.9),
    P(-.168, col=K, low=K, hammer=True, serr=3, gd=.048, gw=.029, gl=.124, guard="hook", panel=K, base=K, br=.007,
      ex=[mm((0, -.010, .030), (0, -.062, .039), .012, .010, K), bb(.0138, .030, -.10, .0158, .040, -.02, D)]),
    vehicle=2, pitch=.93, cost=dict(IRON_INGOT=6, REDSTONE=1))
gun("qsz92", "pistol", "QSZ-92", "滑り止めの深い角張った軍用拳銃", (4.45, 310, 20, 27, 1.5, .84, 11.0),
    P(-.160, col=D, low=D, serr=5, gd=.042, gw=.027, guard="hook", panel="rubber", slide="box", hw=.0148,
      ex=[b(-.009, -.012, -.125, .009, -.004, -.082, K, "rail"), bb(.0145, .044, .006, .016, .050, .030, S)]),
    pitch=1.01, sound="pistol")
gun("jericho", "pistol", "ジェリコ 941", "重い全鋼の胴で抑えの効く拳銃", (5.45, 270, 16, 31, 1.45, .88, 8.9),
    P(-.172, col="steel", low="dark_grey", hammer="ring", panel="rubber", gd=.047, gw=.028, hw=.0138, serr=2,
      slide="round", guard="square", base=K, ex=[b(-.010, .018, -.170, .010, .030, -.10, "steel")]), pitch=.9,
    cost=dict(IRON_INGOT=6))
gun("ragingbull", "pistol", "トーラス レイジングブル", "赤い背当てと制退孔の巨大な回転式", (14.0, 75, 5, 58, 1.6, 4.9, 10.9),
    V(-.285, .080, col="polished", cyl=.028, br=.0125, lug="full", comp=True, rib="vents", gc="rubber",
      ex=[mm((0, -.012, .052), (0, -.096, .084), .009, .012, "red")]), vehicle=5, sound="magnum", pitch=.78, volume=4, zoom=.35,
    cost=dict(IRON_INGOT=11))
gun("derringer", "pistol", "レミントン デリンジャー", "上下二連の超小型。隠し持つ最後の手", (10.8, 160, 5, 48, 3.4, 3.0, 7.8),
    X("derringer", sight=.064), zoom=.25, sound="magnum", pitch=1.16, volume=3, cost=dict(IRON_INGOT=3))
gun("contender", "pistol", "T/C コンテンダー", "中折れ単発の長銃身。遠くまで届く", (14.6, 70, 5, 66, .9, 4.2, 12.0),
    X("contender", sight=.086), vehicle=5, sound="magnum", pitch=1.0, volume=4, zoom=.4, life=14,
    cost=dict(IRON_INGOT=8, OAK_PLANKS=2))

# ------------------------------------------------------------ 発射器
_B = dict(model="rocket", trail=True)
_GL = dict(ammo="grenade_rounds", model="shell", sound="grenade", volume=3, gravity=.05)
gun("bazooka", "launcher", "M9A1 バズーカ", "長い筒の古典砲。何度でも装填できる", (18, 55, 1, 70, 1.4, 2.4, 2.8),
    X("bazooka", sight=.140), vehicle=200, explosion=3.0, gravity=.02, slow=.14, pitch=.9,
    cost=dict(IRON_INGOT=16, REDSTONE=2), **_B)
gun("rpg26", "launcher", "RPG-26", "細身の使い捨て。軽く素早く構える", (17, 70, 1, 58, 1.1, 2.3, 3.6),
    X("rpg26", sight=.120), vehicle=220, explosion=2.7, gravity=.018, slow=.06, pitch=1.14,
    cost=dict(IRON_INGOT=11, REDSTONE=2), **_B)
gun("rpg29", "launcher", "RPG-29", "後ろから込める長大な対装甲砲", (25, 30, 1, 112, .8, 3.4, 3.5),
    X("rpg29", sight=.140), vehicle=380, explosion=3.2, gravity=.016, slow=.22, pitch=.78,
    cost=dict(IRON_INGOT=26, REDSTONE=6), **_B)
gun("smaw", "launcher", "Mk 153 SMAW", "測距銃を添えた肩撃ち砲", (21, 48, 1, 84, .3, 3.0, 3.3),
    X("smaw", sight=.142), vehicle=260, explosion=3.7, gravity=.017, slow=.2, pitch=.96, zoom=.55,
    cost=dict(IRON_INGOT=23, REDSTONE=5, GLASS=2), **_B)
gun("javelin", "launcher", "FGM-148 ジャベリン", "撃ち放しで追う重誘導弾。装填が長い", (26, 30, 1, 120, 0, 2.6, 2.4),
    X("javelin", sight=.166), ammo="missile_ammo", vehicle=450, explosion=3.6, model="missile", trail=True, gravity=0,
    life=170, homing="ground", lock=110, turn=6, sound="missile", slow=.24, zoom=.7, scope="ir", pitch=.9,
    cost=dict(IRON_INGOT=28, DIAMOND=2, REDSTONE=16))
gun("gm94", "launcher", "GM-94", "筒弾倉の手動連発。近距離の制圧向き", (6, 100, 4, 90, 1.5, 2.1, 2.5),
    X("gm94", sight=.126), vehicle=36, explosion=2.3, life=100, slow=.08, zoom=.25, pitch=.88,
    cost=dict(IRON_INGOT=16, REDSTONE=2), **_GL)
gun("hk69", "launcher", "HK69A1", "伸縮銃床を持つ小型の単発擲弾銃", (5, 70, 1, 36, .7, 2.0, 2.9),
    X("hk69", zs=.29, sight=.106), vehicle=44, explosion=2.1, life=125, slow=.02, zoom=.35, pitch=1.08,
    cost=dict(IRON_INGOT=9), **_GL)
gun("rg6", "launcher", "RG-6", "6本の薬室が回る重い擲弾銃", (6, 130, 6, 118, 1.6, 2.5, 2.6),
    X("rg6", sight=.128), vehicle=42, explosion=2.1, life=110, slow=.15, zoom=.25, pitch=1.0,
    cost=dict(IRON_INGOT=19, REDSTONE=3), **_GL)
gun("pzf60", "launcher", "パンツァーファウスト60", "大きな弾頭を差した使い捨て。射程は短い", (23, 35, 1, 80, 1.6, 2.7, 2.4),
    X("pzf60", sight=.132), vehicle=250, explosion=3.3, gravity=.022, slow=.1, pitch=1.0, life=60,
    cost=dict(IRON_INGOT=13, OAK_PLANKS=2, REDSTONE=3), **_B)
