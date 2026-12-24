"""追加の個人火器の表: 見た目の諸元(look)と性能を1丁ずつ持つ。
`python tools/gun_table.py --yml` で src/main/resources/guns.yml を書き出す。
look: a=組み立て方(r=小銃型 b=ブルパップ p=拳銃 v=回転式 他=個別設計), zm=銃口z, zs=銃尾z, 他は models/guns_extra.py
st=(damage, rpm, mag, reload, spread, recoil, speed)
"""
import sys
from pathlib import Path

K, G, S, D, OD, OG, T, SD, W, PG = ("black", "gunmetal", "steel", "dark_grey", "olive", "olive_dark",
                                     "polymer_tan", "sand", "wood", "polymer_green")

# 分類ごとの既定値
CLASS = dict(
    assault=dict(ammo="rifle_mag", zoom=.45, slow=0, modes=["auto", "semi"], vehicle=3, gravity=.012, life=14,
                 sound="rifle", volume=3, cost=dict(IRON_INGOT=12, REDSTONE=2)),
    battle=dict(ammo="rifle_mag", zoom=.45, slow=.05, modes=["auto", "semi"], vehicle=4, gravity=.014, life=15,
                sound="battle_rifle", volume=3, cost=dict(IRON_INGOT=14, OAK_PLANKS=2)),
    marksman=dict(ammo="rifle_mag", zoom=.6, slow=.05, modes=["semi"], vehicle=6, gravity=.010, life=18,
                  sound="marksman", volume=4, cost=dict(IRON_INGOT=15, GLASS=2)),
    sniper=dict(ammo="sniper_mag", zoom=.9, slow=.08, modes=["bolt"], vehicle=10, gravity=.008, life=22,
                sound="sniper", volume=6, scope="optic", cost=dict(IRON_INGOT=18, GLASS=2, DIAMOND=1)),
    smg=dict(ammo="pistol_mag", zoom=.3, slow=0, modes=["auto", "semi"], vehicle=1, gravity=.018, life=11,
             sound="smg", volume=2, cost=dict(IRON_INGOT=9)),
    lmg=dict(ammo="mg_belt", zoom=.35, slow=.15, modes=["auto"], vehicle=4, gravity=.012, life=16,
             sound="lmg", volume=4, cost=dict(IRON_INGOT=22, REDSTONE=4)),
    shotgun=dict(ammo="shotgun_shells", zoom=.2, slow=0, modes=["pump"], vehicle=1, gravity=.030, life=5,
                 sound="shotgun", volume=4, pellets=9, cost=dict(IRON_INGOT=10, OAK_PLANKS=2)),
    pistol=dict(ammo="pistol_mag", zoom=.25, slow=0, modes=["semi"], vehicle=1, gravity=.018, life=10,
                sound="pistol", volume=2, cost=dict(IRON_INGOT=4)),
    launcher=dict(ammo="rocket_ammo", zoom=.45, slow=.15, modes=["semi"], vehicle=250, gravity=.015, life=100,
                  sound="rocket", volume=5, cost=dict(IRON_INGOT=16, OAK_PLANKS=4)),
)

GUNS = {}


def gun(id, cls, name, desc, st, look, **kw):
    assert id not in GUNS, id
    d = dict(CLASS[cls])
    d.update(name=name, cls=cls, desc=desc, look=look, pitch=1.0)
    d.update(zip(("damage", "rpm", "mag", "reload", "spread", "recoil", "speed"), st))
    d.update(kw)
    GUNS[id] = d


def R(rs, zm, zs, sight, **kw):
    return dict(a="r", rs=rs, zm=zm, zs=zs, sight=sight, **kw)


def B(zm, zs, hz, sight, **kw):
    return dict(a="b", zm=zm, zs=zs, hz=hz, sight=sight, **kw)


def P(zm, sight=.052, **kw):
    return dict(a="p", zm=zm, sight=sight, **kw)


def V(zm, sight=.072, **kw):
    return dict(a="v", zm=zm, sight=sight, **kw)


def X(a, zs=0.0, sight=.1, **kw):
    return dict(a=a, zs=zs, sight=sight, **kw)


# ------------------------------------------------------------ アサルトライフル
gun("m4a1", "assault", "M4A1 カービン", "扱いやすい米軍の主力カービン", (5.8, 800, 30, 42, 1.3, .62, 14),
    R("ar", -.55, .29, .120, hg=("quad", -.38, K), st=("m4", K), gr=("ar", K), mg=("stanag", .155, D),
      fs=("a", -.40), rr=("flip", None)), pitch=1.05)
gun("m16a4", "assault", "M16A4 ライフル", "長銃身と下げ手を持つ3点射の小銃", (6.3, 760, 30, 46, 1.0, .58, 15.5),
    R("ar", -.68, .33, .150, hg=("quad", -.40, K), st=("a2", K), gr=("ar", K), mg=("stanag", .155, D),
      ex=[("carry", -.12, .055, .128, K), ("b", -.008, .03, -.56, .008, .052, -.54, K)],
      fs=("a", -.46), rr=("peep", .042)), modes=["burst", "semi"])
gun("hk416", "assault", "HK416", "ガスピストン式で安定した高級小銃", (6.0, 850, 30, 46, 1.2, .68, 14),
    R("ar", -.56, .30, .112, hg=("mlok", -.40, K), st=("ctr", K), gr=("hk", K), mg=("stanag", .155, G),
      mz="brake", ex=[("b", -.011, .066, -.40, .011, .070, -.19, G), ("vg", -.31, .006, K)],
      fs=("post", -.385)), pitch=1.02)
gun("mk18", "assault", "Mk 18 CQBR", "取り回し優先の超短銃身型", (5.4, 880, 30, 40, 1.9, .75, 12.5),
    R("ar", -.43, .27, .114, hg=("quad", -.34, T), col=K, low=K, st=("ctr", T), gr=("ar", T),
      mg=("straight", .14, T), mz="booster", ex=[("afg", -.27, .006, T)], fs=("flip", -.325)), pitch=1.12)
gun("ak74m", "assault", "AK-74M", "黒い樹脂部品の現行型5.45mm小銃", (6.1, 650, 30, 40, 1.4, .60, 14),
    R("ak", -.60, .32, .098, hg=("gastube", -.37, K), st=("ak", K), gr=("ak", K), mg=("ak", .160, D),
      mz="brake", rf=-.17, fs=("ears", -.49), rr=("notch", -.13), oz=-.02), sound="battle_rifle", pitch=1.1)
gun("ak12", "assault", "AK-12", "レール化された新世代AK", (6.2, 700, 30, 45, 1.2, .66, 14.5),
    R("ak", -.60, .31, .110, hg=("mlok", -.40, K), st=("ctr", K), gr=("hk", K), mg=("ak", .150, K),
      mz="cone", ex=[("b", -.011, .062, -.14, .011, .072, .06, G, "rail")], fs=("post", -.39), rr=("peep", .045),
      oz=-.05), pitch=.96)
gun("akm", "assault", "AKM", "木製部品の7.62mm。重い一撃", (7.4, 600, 30, 50, 1.9, .95, 12.5),
    R("ak", -.60, .31, .098, col=G, low=K, hg=("gastube", -.38, W), st=("ak", W), gr=("ak", W),
      mg=("ak", .175, G), mz="slant", rf=-.17, fs=("hood", -.51), rr=("notch", -.13), oz=-.02),
    vehicle=4, sound="battle_rifle", pitch=.92)
gun("aks74u", "assault", "AKS-74U", "折り畳み銃床の超短縮型", (5.3, 720, 30, 35, 2.5, .72, 11),
    R("ak", -.39, .29, .100, col=G, low=K, hg=("gastube", -.28, W), st=("under", G), gr=("ak", T),
      mg=("ak", .150, T), mz="booster", rf=-.17, fs=("ears", -.31), rr=("flip", .045), oz=-.04),
    zoom=.35, pitch=1.15)
gun("type89", "assault", "89式5.56mm小銃", "二脚付きの国産小銃。3点射が使える", (6.0, 750, 30, 48, 1.1, .56, 14.5),
    R("smg", -.60, .32, .108, hg=("poly", -.37, K), st=("skel", K), gr=("hk", K), mg=("straight", .150, G),
      mz="rings", ex=[("folded", -.36, -.004, .16), ("c", (0, .062, -.46), (0, .062, -.36), .007, G),
                      ("b", -.012, .046, -.475, .012, .068, -.455, G)],
      fs=("hood", -.47), rr=("drum", .045)), modes=["auto", "burst", "semi"])
gun("type20", "assault", "20式5.56mm小銃", "樹脂と軽合金の最新国産小銃", (6.1, 730, 30, 44, 1.15, .60, 14.5),
    R("scar", -.53, .31, .108, col=D, low=K, hg=("mlok", -.37, D), st=("ctr", K), gr=("straight", K),
      mg=("stanag", .150, T), mz="bird", ex=[("b", -.012, -.004, -.36, .012, .006, -.30, K),
      ("bb", .022, .036, -.175, .034, .046, -.16, S)]), pitch=1.08)
gun("t91", "assault", "T91 歩兵銃", "台湾製。独特な角形の被筒と下げ手", (5.9, 780, 30, 44, 1.25, .60, 14),
    R("ar", -.56, .30, .148, hg=("tri", -.36, PG), st=("m4", PG), gr=("ar", PG), mg=("stanag", .150, K),
      ex=[("carry", -.11, .05, .126, PG), ("b", -.006, .045, -.45, .006, .064, -.43, PG)],
      fs=("a", -.42), rr=("peep", .03)), pitch=.97)
gun("x95", "assault", "タボール X95", "イスラエルのブルパップ。室内戦向き", (5.9, 850, 30, 50, 1.6, .64, 13),
    B(-.40, .34, -.30, .112, col=T, low=K, fg="rail", guard="full", mg=("stanag", .155, D), top=.070,
      fs=("flip", -.135), ex=[("bb", .022, .040, -.09, .030, .050, -.06, K)]), zoom=.4, pitch=1.04)
gun("scarl", "assault", "SCAR-L", "上下分割の特殊部隊向けモジュラー小銃", (6.0, 620, 30, 40, 1.05, .52, 14),
    R("scar", -.55, .31, .112, col=T, low=T, hg=("scar", -.37, T), st=("chassis", T), gr=("ar", K),
      mg=("straight", .150, D), mz="brake", fs=("flip", -.35)), pitch=.98)
gun("auga3", "assault", "AUG A3", "緑の曲面胴と半透明弾倉の名銃", (6.1, 700, 30, 46, .95, .66, 14.5),
    B(-.47, .34, -.27, .108, col=PG, low=PG, fg="slope", guard="full", mg=("clear", .150, D), mz="bird",
      br=.010, fs=("flip", -.135), ex=[("vg", -.215, -.002, PG)]), pitch=1.0)
gun("famas", "assault", "FAMAS F1", "長い下げ手と二脚。超高速の連射", (5.6, 1000, 25, 46, 1.5, .70, 14),
    B(-.42, .34, -.27, .132, col=OG, low=K, fg="box", guard="full", mg=("straight", .140, G), handle="none",
      mz="rings", ex=[("rails", -.19, .13, .064, .146, K), ("folded", -.25, .010, -.13),
                      ("m", (.012, .066, -.27), (.012, .140, -.17), .007, .012, K),
                      ("m", (-.012, .066, -.27), (-.012, .140, -.17), .007, .012, K)],
      fs=("post", -.17), rr=("peep", .10), oz=-.02), modes=["auto", "burst", "semi"], sound="pdw", pitch=.9)
gun("g36k", "assault", "G36K", "透明弾倉と折り畳み銃床の樹脂小銃", (5.9, 750, 30, 40, 1.2, .59, 13.8),
    R("poly", -.52, .30, .128, col=K, hg=("poly", -.37, K), st=("fold", K), gr=("hk", K), mg=("clear", .160, D),
      ex=[("b", -.008, .078, -.14, .008, .100, -.11, K), ("b", -.008, .078, .03, .008, .100, .06, K),
          ("b", -.009, .096, -.14, .009, .104, .06, K)], fs=("hood", -.39), rr=("flip", .048)), pitch=1.06)
gun("qbz191", "assault", "QBZ-191", "中国軍の新型。長い上面レールが特徴", (6.3, 720, 30, 45, 1.2, .67, 14.5),
    R("scar", -.55, .29, .114, col=D, low=K, hg=("mlok", -.40, D), st=("skel", K), gr=("straight", K),
      mg=("curve", .155, K), mz="cone", heavy=.05, fs=("post", -.38), rr=("wings", None)), pitch=.94)
gun("qbz95", "assault", "QBZ-95", "高い下げ手を持つ中国のブルパップ", (6.2, 650, 30, 42, 1.6, .60, 13.5),
    B(-.45, .33, -.28, .150, col=K, low=K, fg="slope", guard="full", mg=("curve", .155, D), handle="none",
      mz="brake", ex=[("m", (0, .066, -.16), (0, .134, -.11), .018, .020, K),
                      ("m", (0, .066, .12), (0, .134, .10), .018, .022, K),
                      ("b", -.009, .126, -.125, .009, .134, .115, K)],
      fs=("ears", -.24), rr=("peep", .09)), sound="battle_rifle", pitch=1.16)
gun("ace", "assault", "ガリル ACE 32", "AK系を現代化した7.62mm小銃", (7.2, 620, 35, 52, 1.6, .85, 12.8),
    R("ak", -.57, .31, .108, col=K, hg=("quad", -.38, K), st=("fold", T), gr=("straight", T), mg=("ak", .185, K),
      mz="bird", ex=[("b", -.011, .062, -.14, .011, .073, .04, G, "rail"),
                     ("m", (-.018, .050, -.12), (-.042, .056, -.12), .008, .008, S)],
      fs=("hood", -.39), rr=("flip", .048)), vehicle=4, sound="battle_rifle", pitch=1.04)
gun("sg550", "assault", "SIG SG 550", "精度自慢のスイス小銃。二脚付き", (6.2, 640, 30, 52, .8, .55, 15),
    R("smg", -.62, .31, .112, col=OG, low=OG, hg=("poly", -.34, OG), st=("skel", OG), gr=("straight", K),
      mg=("clear", .150, D), mz="bird", ex=[("folded", -.33, .004, .20), ("c", (0, .062, -.42), (0, .062, -.34), .008, G),
                                           ("b", -.010, .045, -.44, .010, .068, -.42, G)],
      fs=("hood", -.43), rr=("drum", .045)), zoom=.55, pitch=.9)
gun("mcx", "assault", "SIG MCX", "消音器付きの特殊任務カービン", (5.6, 750, 30, 40, 1.25, .48, 12.5),
    R("ar", -.60, .27, .112, col=T, low=T, hg=("mlok", -.36, T), st=("skel", K), gr=("ar", K),
      mg=("stanag", .150, K), mz="supp", fs=("flip", -.34)), sound="smg", pitch=.86, volume=1)
gun("bren2", "assault", "CZ BREN 2", "軽くて軽快なチェコの小銃", (5.8, 850, 30, 38, 1.35, .72, 13.8),
    R("scar", -.49, .29, .110, col=K, hg=("mlok", -.34, K), st=("skel", T), gr=("straight", T),
      mg=("curve", .155, T), mz="cone", fs=("flip", -.32), ex=[("b", -.012, -.004, -.33, .012, .008, -.29, T)]),
    pitch=1.14)
gun("grot", "assault", "MSBS グロット", "ポーランドの左右両用モジュール小銃", (6.0, 800, 30, 43, 1.3, .66, 14),
    R("poly", -.55, .30, .112, col=D, low=K, hg=("mlok", -.39, D), st=("thumb", D), gr=("hk", K),
      mg=("curve", .155, D), mz="brake", fs=("flip", -.37)), pitch=.99)
gun("l85a3", "assault", "L85A3", "英軍の重めで高精度なブルパップ", (6.3, 610, 30, 54, .85, .50, 15),
    B(-.46, .35, -.29, .110, col=T, low=T, fg="box", mg=("straight", .160, G), deep=True, mz="bird", br=.010,
      ex=[("vg", -.24, -.002, K), ("b", -.012, .052, -.24, .012, .072, -.15, T)],
      fs=("ears", -.27), rr=("peep", .10)), zoom=.55, pitch=.95)
gun("arx160", "assault", "ベレッタ ARX160", "丸みのある樹脂外装のイタリア小銃", (5.9, 700, 30, 36, 1.45, .63, 13.5),
    R("poly", -.52, .31, .114, col=SD, low=SD, hg=("round", -.36, SD), st=("fold", SD), gr=("straight", K),
      mg=("curve", .150, K), mz="cone", fs=("flip", -.34), ex=[("bb", .022, .030, -.19, .028, .052, -.06, SD)]),
    pitch=1.1)
gun("k2c1", "assault", "K2C1 小銃", "韓国軍のレール被筒型", (6.4, 700, 30, 47, 1.4, .72, 14.2),
    R("ar", -.62, .31, .118, hg=("quad", -.37, K), st=("fold", K), gr=("ak", K), mg=("stanag", .155, G),
      mz="rings", ex=[("b", -.008, .03, -.50, .008, .052, -.48, G)], fs=("a", -.45)), pitch=.93)
gun("an94", "assault", "AN-94", "2点射が高速で集弾する変わり種", (6.5, 600, 30, 55, 1.0, .80, 14.8),
    R("ak", -.64, .32, .100, col=K, hg=("poly", -.40, D), st=("skel", D), gr=("ak", K), mg=("ak", .160, D),
      magz=-.108, mz="arrow", rf=-.18, ex=[("rod", -.60, -.40, .018, .008, G), ("b", -.014, .010, -.585, .014, .050, -.56, G),
      ("b", -.016, -.028, -.165, .016, .004, -.132, D)],
      fs=("ears", -.52), rr=("drum", .045), oz=-.03), modes=["burst", "auto", "semi"], sound="battle_rifle", pitch=1.2)
gun("f2000", "assault", "FN F2000", "前方排莢の流線形ブルパップ", (5.7, 850, 30, 50, 1.3, .58, 13.6),
    B(-.40, .33, -.28, .112, col=OD, low=K, fg="slope", guard="full", top=.074, mg=("stanag", .130, D), magz=.135,
      deep=True, mz="rings", handle="rail", ex=[("b", -.026, .040, -.20, .026, .070, -.08, OD, "panel"),
      ("m", (0, .060, -.24), (0, .076, -.16), .040, .016, OD)], fs=("flip", -.26), rr=("flip", .09)), pitch=1.18)
gun("vhs2", "assault", "VHS-2", "クロアチア製。高い照準橋が目印", (6.2, 800, 30, 49, 1.3, .65, 14.2),
    B(-.44, .34, -.29, .142, col=D, low=K, fg="box", guard="full", mg=("curve", .150, K), handle="none",
      mz="brake", ex=[("m", (0, .066, -.20), (0, .126, -.15), .016, .016, D),
                      ("m", (0, .066, .11), (0, .126, .09), .016, .016, D),
                      ("b", -.010, .118, -.165, .010, .128, .10, D), ("bb", .023, .012, -.20, .026, .030, -.17, S)], fs=("post", -.155), rr=("peep", .085)), pitch=1.07)

# ------------------------------------------------------------ バトルライフル
gun("fal", "battle", "FN FAL", "西側の定番7.62mm。強い反動", (8.6, 600, 20, 52, 1.7, 1.25, 14),
    R("hk", -.70, .34, .108, hg=("holes", -.40, K), st=("a2", K), gr=("ak", K), mg=("straight", .130, G),
      mz="bird", ex=[("c", (0, .062, -.50), (0, .062, -.31), .009, G), ("b", -.008, .068, -.02, .008, .076, .05, G)],
      fs=("ears", -.52)), pitch=.96)
gun("g3a3", "battle", "G3A3", "ローラー遅延式の堅実なライフル", (8.2, 550, 20, 55, 1.3, 1.15, 14),
    R("hk", -.64, .34, .112, col=D, low=PG, hg=("round", -.37, PG), st=("a2", PG), gr=("hk", PG),
      mg=("straight", .125, G), mz="bird", fs=("hood", -.48), rr=("drum", .045)), pitch=1.06)
gun("m14", "battle", "M14", "木製ストックの伝統的な高威力小銃", (9.0, 500, 20, 50, 1.1, 1.3, 15),
    R("ar", -.72, .38, .104, col=G, low=W, hg=("stock", -.45, W), st=("wood", W), gr=("wrist", W),
      mg=("straight", .100, G), mz="bird", br=.010, ex=[("c", (0, .018, -.56), (0, .018, -.45), .007, G),
      ("b", -.022, -.008, -.135, .022, .020, .07, W)], fs=("ears", -.62), rr=("peep", .05)), pitch=.9)
gun("scarh", "battle", "SCAR-H", "大口径版のモジュラー小銃", (8.0, 600, 20, 45, 1.5, 1.05, 13.8),
    R("scar", -.56, .33, .112, col=T, low=K, hg=("scar", -.39, T), st=("chassis", T), gr=("ar", K),
      mg=("boxmag", .120, T), mz="brake", br=.010, fs=("flip", -.37), ex=[("vg", -.31, .006, K)]), pitch=.92)
gun("type64", "battle", "64式7.62mm小銃", "二脚を持つ国産の重小銃。集弾は良好", (7.6, 500, 20, 58, .9, .85, 14.2),
    R("smg", -.70, .36, .106, col=G, hg=("holes", -.40, K), st=("ak", W), gr=("ak", W), mg=("straight", .120, G),
      mz="brake", br=.010, ex=[("folded", -.39, .002, .20), ("b", -.020, -.002, -.40, .020, .018, -.19, W),
                              ("c", (0, .068, -.50), (0, .068, -.30), .008, G)], fs=("ears", -.56), rr=("peep", .042)),
    modes=["semi", "auto"], pitch=1.14)
gun("xm7", "battle", "XM7 (MCX スピア)", "6.8mmの新型。貫通力が高い", (7.8, 750, 20, 46, 1.2, 1.1, 16),
    R("ar", -.62, .31, .116, col=T, low=T, hg=("mlok", -.40, T), st=("fold", T), gr=("ar", T),
      mg=("boxmag", .115, D), mz="can", br=.010, fs=("flip", -.39)), vehicle=6, pitch=.86)
gun("ar10", "battle", "AR-10", "軽量な初期型7.62mm。扱いは軽快", (7.4, 700, 25, 44, 2.0, 1.2, 13.4),
    R("ar", -.66, .34, .152, col=K, hg=("round", -.41, "polymer_green"), st=("a2", PG), gr=("ar", PG),
      mg=("straight", .140, G), mz="rings", ex=[("carry", -.12, .055, .130, K),
      ("b", -.006, .040, -.56, .006, .062, -.54, G)], fs=("a", -.47), rr=("peep", .042)), pitch=1.0, slow=0)

# ------------------------------------------------------------ マークスマン
gun("svd", "marksman", "SVD ドラグノフ", "肉抜き木製銃床の半自動狙撃銃", (12.0, 200, 10, 46, .55, 1.9, 18),
    R("ak", -.78, .42, .102, col=G, low=K, hg=("wood", -.43, W), st=("thumb", W), gr=("wrist", W),
      mg=("curve", .100, K), mz="bird", br=.0095, rf=-.18, fs=("hood", -.66), rr=("notch", -.14), oz=-.02),
    pitch=.94)
gun("mk11", "marksman", "Mk 11 Mod 0", "消音器付きの特殊部隊向け狙撃支援銃", (10.0, 300, 20, 50, .45, 1.3, 16),
    R("ar", -.76, .34, .116, hg=("quad", -.39, K), st=("a2", K), gr=("ar", K), mg=("boxmag", .130, G),
      mz="supp", ex=[("folded", -.37, .008, .15)], fs=("flip", -.37)), pitch=.88, volume=2)
gun("g28", "marksman", "G28", "高精度のドイツ製マークスマン銃", (11.2, 240, 20, 54, .35, 1.5, 17.5),
    R("ar", -.72, .34, .118, col=T, low=T, hg=("mlok", -.40, T), st=("chassis", T), gr=("target", K),
      mg=("boxmag", .125, K), mz="brake", br=.011, heavy=.08, ex=[("bipod", -.38, .006, -.13, .06)],
      fs=("flip", -.38)), slow=.1)
gun("mk14", "marksman", "Mk 14 EBR", "金属シャーシ化したM14。連射も可能", (10.6, 420, 20, 56, .9, 1.8, 16),
    R("ar", -.66, .34, .116, col=G, low=D, hg=("chassis", -.42, D), st=("m4", D), gr=("ar", K),
      mg=("straight", .120, G), mz="brake", br=.011, ex=[("vg", -.33, -.006, K),
      ("b", -.022, -.012, -.19, .022, .006, -.135, D)], fs=("ears", -.56), rr=("peep", .045)),
    modes=["semi", "auto"], pitch=.96)
gun("sks", "marksman", "SKS", "固定弾倉の古参カービン。軽くて安価", (9.4, 260, 10, 58, .8, 1.4, 15),
    R("ak", -.68, .38, .098, col=G, low=W, hg=("wood", -.43, W), st=("wood", W), gr=("wrist", W),
      mg=("floor", .03, G), mz="none", br=.0085, rf=-.17, ex=[("b", -.021, -.014, -.17, .021, .006, .07, W),
      ("rod", -.66, -.43, .020, .004, S)], fs=("hood", -.60), rr=("notch", -.13), oz=-.02),
    zoom=.45, slow=0, cost=dict(IRON_INGOT=9, OAK_PLANKS=4), sound="battle_rifle", pitch=.86)
gun("vss", "marksman", "VSS ヴィントレス", "消音一体型。静かな近中距離狙撃", (9.0, 700, 10, 40, .7, 1.0, 11),
    R("ak", -.55, .34, .098, col=K, hg=("poly", -.27, W), st=("thumb", W), gr=("wrist", W), mg=("curve", .100, K),
      mz="none", br=.012, rf=-.16, ex=[("c", (0, .04, -.55), (0, .04, -.27), .024, K),
      ("b", -.026, .016, -.30, .026, .064, -.27, G)], fs=("guard", -.50), rr=("notch", -.13), oz=-.02),
    modes=["semi", "auto"], sound="smg", pitch=.85, volume=1, gravity=.016)
gun("svch", "marksman", "SVCh チュカビン", "レールと調整銃床の新型狙撃支援銃", (11.6, 220, 10, 44, .42, 1.65, 17.8),
    R("scar", -.72, .36, .112, col=D, low=K, hg=("mlok", -.40, D), st=("chassis", D), gr=("ar", K),
      mg=("boxmag", .100, K), mz="brake", br=.0095, fs=("flip", -.38)), pitch=1.05)
gun("qbu88", "marksman", "QBU-88", "中国のブルパップ式狙撃支援銃", (10.4, 280, 10, 52, .6, 1.2, 17),
    B(-.68, .36, -.33, .112, col=OG, low=K, fg="slim", mg=("boxmag", .120, K), magz=.14, handle="rail", mz="bird",
      br=.010, ex=[("folded", -.32, .020, .20), ("b", -.020, .010, -.34, .020, .030, -.15, OG)],
      fs=("hood", -.55), rr=("peep", .10)), zoom=.65)

# ------------------------------------------------------------ 狙撃銃
gun("m24", "sniper", "M24 SWS", "米陸軍の堅実なボルト式", (18.0, 44, 5, 62, .16, 2.8, 21),
    R("bolt", -.80, .40, .100, col=G, low=OG, hg=("stock", -.44, OG), st=("ak", OG), gr=("target", OG),
      mg=("floor", .03, OG), mz="none", br=.011, ex=[("folded", -.42, -.004, .18)], fs=("hood", -.73), rr=("peep", .055)))
gun("l96a1", "sniper", "L96A1", "緑の親指穴銃床。速いボルト操作", (17.5, 52, 10, 70, .18, 2.7, 21),
    R("bolt", -.82, .40, .100, col=G, low=PG, hg=("stock", -.42, PG), st=("thumb", PG), gr=("target", PG),
      mg=("boxmag", .075, K), mz="brake", br=.010, ex=[("bipod", -.40, .004, -.15, .07)],
      fs=("guard", -.73), rr=("flip", .055)), pitch=1.08)
gun("m82a1", "sniper", "M82A1", "大型対物ライフル。車両も撃ち抜く", (30.0, 45, 10, 90, .35, 4.0, 23),
    R("smg", -.93, .48, .134, col=K, low=D, rf=-.25, hg=("holes", -.55, D), st=("skel", D), gr=("hk", K),
      mg=("boxmag", .140, D), magz=-.14, mz="arrow", br=.017, ex=[("bipod", -.50, .012, -.17, .085), ("b", -.022, -.018, -.19, .022, .014, -.09, D),
      ("b", -.010, .066, -.25, .010, .092, -.21, K), ("bb", .020, .030, -.54, .030, .052, -.26, D),
      ("m", (0, .072, -.34), (0, .098, -.27), .012, .012, G), ("b", -.008, -.11, .36, .008, -.02, .38, S)],
      fs=("flip", -.53), rr=("flip", .045)), vehicle=62, slow=.22, modes=["semi"], sound="anti_material",
    cost=dict(IRON_INGOT=28, GLASS=2, DIAMOND=2))
gun("m40a5", "sniper", "M40A5", "海兵隊仕様。消炎器付きの精密銃", (18.5, 40, 5, 58, .12, 3.0, 21.5),
    R("bolt", -.83, .40, .100, col=K, low=T, hg=("stock", -.43, T), st=("chassis", T), gr=("target", T),
      mg=("boxmag", .060, G), mz="can", br=.0105, fs=("hood", -.69), rr=("peep", .055)), pitch=.92, volume=4)
gun("l115a3", "sniper", "L115A3", "長射程の.338。高い弾道安定", (24.0, 34, 5, 72, .10, 3.5, 24),
    R("bolt", -.90, .46, .102, col=K, low=SD, hg=("stock", -.45, SD), st=("thumb", SD), gr=("target", SD),
      mg=("boxmag", .085, K), mz="can", br=.012, ex=[("bipod", -.43, .004, -.17, .08)],
      fs=("guard", -.77), rr=("flip", .058)), slow=.12, vehicle=16, pitch=.9)
gun("mk22", "sniper", "Mk 22 MSR", "折り畳みシャーシの多口径狙撃銃", (21.0, 46, 7, 68, .14, 3.2, 22.5),
    R("bolt", -.84, .42, .104, col=D, low=T, hg=("chassis", -.42, T), st=("fold", T), gr=("ar", K),
      mg=("boxmag", .080, K), mz="brake", br=.011, ex=[("folded", -.40, -.012, .17),
      ("b", -.010, .072, -.40, .010, .078, -.13, G, "rail")], fs=("flip", -.40)), vehicle=13, pitch=1.04)
gun("mosin", "sniper", "モシン・ナガン M91/30", "長い木製銃床の旧式。安価で高威力", (19.5, 30, 5, 84, .28, 3.3, 20),
    R("bolt", -.90, .44, .096, col=G, low=W, hg=("wood", -.55, W), st=("wood", W), gr=("wrist", W),
      mg=("floor", .03, G), mz="none", br=.009, ex=[("b", -.022, -.016, -.19, .022, .020, .07, W),
      ("rod", -.86, -.55, .020, .0035, S), ("b", -.019, .020, -.76, .019, .050, -.745, G)],
      fs=("hood", -.83), rr=("notch", -.15)), scope=None, zoom=.6, slow=.05,
    cost=dict(IRON_INGOT=10, OAK_PLANKS=8), pitch=.86)
gun("kar98k", "sniper", "Kar98k", "短めの古典的ボルト銃。素早い取り回し", (17.0, 48, 5, 76, .24, 2.6, 19.5),
    R("bolt", -.78, .42, .096, col=D, low=W, hg=("wood", -.52, W), st=("wood", W), gr=("wrist", W),
      mg=("floor", .03, W), mz="rings", br=.0095, ex=[("b", -.022, -.016, -.19, .022, .018, .07, W),
      ("b", -.014, -.022, -.19, .014, -.012, .02, W), ("b", -.018, .018, -.68, .018, .048, -.655, G)],
      fs=("guard", -.72), rr=("notch", -.16)), scope=None, zoom=.6, slow=0,
    cost=dict(IRON_INGOT=10, OAK_PLANKS=6), pitch=1.14)
gun("trg42", "sniper", "サコー TRG-42", "フィンランド製の競技級精密銃", (22.0, 38, 5, 64, .08, 3.4, 23),
    R("bolt", -.88, .45, .104, col=K, low=OG, hg=("stock", -.40, OG), st=("chassis", OG), gr=("target", K),
      mg=("boxmag", .065, K), mz="arrow", br=.012, ex=[("bipod", -.38, .002, -.16, .065),
      ("b", -.010, .068, -.40, .010, .074, -.13, G, "rail")], fs=("flip", -.38)), vehicle=14, slow=.1, pitch=.96)
gun("m200", "sniper", "M200 インターベンション", "超長射程。重く装填が遅い", (27.0, 28, 7, 92, .06, 4.2, 26),
    R("bolt", -.95, .50, .108, col=D, low=K, hg=("holes", -.46, D), st=("wire", S), gr=("ar", K),
      mg=("boxmag", .120, D), mz="arrow", br=.013, ex=[("bipod", -.42, .016, -.17, .095),
      ("c", (0, -.09, .36), (0, -.14, .36), .008, S), ("b", -.024, -.10, .345, .024, .05, .375, D),
      ("m", (0, .066, -.30), (0, .094, -.18), .010, .010, K)], fs=("flip", -.44), rr=("flip", .055)),
    vehicle=30, slow=.18, sound="anti_material", pitch=1.1)
gun("dsr1", "sniper", "DSR-1", "前方に予備弾倉を持つブルパップ狙撃銃", (19.0, 46, 5, 56, .11, 2.9, 22),
    B(-.62, .40, -.30, .112, col=D, low=K, fg="slim", mg=("boxmag", .100, K), magz=.16, mz="can", br=.011,
      ex=[("b", -.016, -.11, -.23, .016, -.008, -.17, K), ("b", -.018, -.012, -.24, .018, .024, -.16, D),
          ("bipod", -.28, .070, -.14, .085)], fs=("flip", -.29), rr=("flip", .11)), slow=.12, pitch=1.2)

# ------------------------------------------------------------ SMG / PDW
gun("mp5a5", "smg", "MP5A5", "定番の高精度サブマシンガン", (4.4, 800, 30, 40, 1.6, .38, 9.5),
    R("hk", -.38, .28, .100, col=K, rf=-.15, hg=("round", -.28, K), st=("wire", S), gr=("hk", K),
      mg=("curve", .150, G), mz="rings", br=.0085, fs=("hood", -.31), rr=("drum", .045)))
gun("mp5sd", "smg", "MP5SD6", "消音器一体型。静かで低反動", (3.9, 750, 30, 42, 1.7, .28, 8),
    R("hk", -.48, .28, .112, col=K, rf=-.15, hg=("none", -.15, K), st=("wire", S), gr=("hk", K),
      mg=("curve", .150, G), mz="none", br=.008, ex=[("c", (0, .04, -.48), (0, .04, -.15), .028, K),
      ("c", (0, .04, -.30), (0, .04, -.285), .030, G), ("b", -.008, .060, -.42, .008, .072, -.39, G)],
      fs=("hood", -.405), rr=("drum", .045)), pitch=.85, volume=1)
gun("mp7a1", "smg", "MP7A1", "4.6mmの小型PDW。貫通力がある", (3.7, 950, 40, 44, 1.9, .42, 12),
    R("poly", -.31, .22, .104, col=K, rf=-.14, rb=.06, hg=("poly", -.22, K), st=("pdw", K), gr=("straight", K),
      mg=("straight", .110, D), magz=.028, magy=-.100, mz="bird", br=.007, ex=[("vg", -.175, .008, K)],
      fs=("flip", -.20), oz=-.045), vehicle=2, sound="pdw", pitch=1.1)
gun("p90", "smg", "P90", "上面50連弾倉の人間工学PDW", (3.8, 900, 50, 56, 2.0, .34, 11),
    X("p90", sight=.116), vehicle=2, sound="pdw")
gun("ump45", "smg", "UMP45", "大口径の樹脂製。遅いが重い弾", (5.4, 600, 25, 36, 2.0, .62, 8.5),
    R("poly", -.40, .30, .108, col=K, rf=-.17, hg=("poly", -.28, K), st=("fold", K), gr=("hk", K),
      mg=("straight", .160, D), mz="none", br=.011, fs=("hood", -.27)), pitch=.88)
gun("uzi", "smg", "UZI", "握りに弾倉を収める古典的な傑作", (4.6, 600, 32, 42, 2.4, .40, 8.5),
    R("smg", -.33, .27, .104, col=G, low=K, rf=-.16, hg=("poly", -.17, K), st=("under", G), gr=("straight", K),
      mg=("straight", .110, D), magz=.028, magy=-.108, mz="rings", br=.010,
      fs=("ears", -.14), rr=("peep", .048)), pitch=.94)
gun("pp19", "smg", "PP-19 ビゾン", "円筒形の64連らせん弾倉", (3.9, 680, 64, 62, 2.2, .36, 9),
    R("ak", -.39, .29, .098, col=K, rf=-.15, hg=("none", -.15, K), st=("fold", K), gr=("ak", K),
      mg=("helix", .06, D), mz="booster", ex=[("b", -.008, .012, -.35, .008, .036, -.31, G)],
      fs=("hood", -.32), rr=("notch", -.11), oz=-.02), pitch=.92)
gun("vector", "smg", "KRISS ベクター", "反動を下へ逃がす独特の機構", (4.3, 1150, 25, 34, 2.1, .25, 9),
    R("poly", -.33, .29, .102, col=D, low=K, rf=-.16, hg=("poly", -.23, K), st=("skel", K), gr=("straight", K),
      mg=("straight", .200, K), magz=-.090, mz="bird", br=.010, ex=[("b", -.023, -.082, -.145, .023, .010, -.055, D, "panel"),
      ("m", (0, -.08, -.14), (0, -.02, -.20), .030, .020, K), ("vg", -.195, .006, K)], fs=("flip", -.215)),
    pitch=1.18, cost=dict(IRON_INGOT=12, REDSTONE=3))
gun("mpx", "smg", "SIG MPX", "AR型操作の速射9mm", (4.1, 900, 30, 34, 1.7, .39, 9.5),
    R("ar", -.38, .25, .108, col=K, hg=("mlok", -.30, K), st=("ctr", D), gr=("ar", D), mg=("curve", .160, D),
      mz="cone", br=.009, fs=("flip", -.285)), pitch=1.08)
gun("evo3", "smg", "スコーピオン EVO 3", "軽量な樹脂製。非常に速い連射", (3.6, 1100, 30, 32, 2.3, .41, 9),
    R("poly", -.37, .27, .100, col=T, low=T, rf=-.16, hg=("holes", -.27, T), st=("fold", K), gr=("target", T),
      mg=("curve", .160, D), magz=-.108, mz="brake", br=.008, fs=("flip", -.25)), pitch=1.14)
gun("mac10", "smg", "MAC-10", "箱型の超小型。近距離で弾をばらまく", (4.7, 1090, 30, 34, 3.6, .80, 8),
    R("smg", -.21, .23, .096, col=G, low=D, rf=-.13, hg=("none", -.13, G), st=("wire", S), gr=("straight", G),
      mg=("straight", .120, D), magz=.028, magy=-.108, mz="can", br=.009,
      ex=[("b", -.004, -.04, -.125, .004, .012, -.11, "canvas"), ("b", -.006, .072, -.05, .006, .082, -.035, S)],
      fs=("guard", -.12), rr=("peep", .048)), zoom=.2, pitch=.9)
gun("ppsh41", "smg", "PPSh-41", "71連ドラムの古参。重く騒がしい", (4.0, 950, 71, 74, 3.0, .45, 10),
    R("smg", -.50, .34, .100, col=G, low=W, rf=-.16, hg=("holes", -.40, G), st=("ak", W), gr=("wrist", W),
      mg=("drum", .07, D), mz="slant", br=.009, ex=[("b", -.021, -.014, -.26, .021, .014, .07, W)],
      fs=("hood", -.38), rr=("notch", .03)), slow=.06, cost=dict(IRON_INGOT=8, OAK_PLANKS=4), pitch=1.2)
gun("thompson", "smg", "トンプソン M1A1", "木と鋼の.45口径。重く安定", (5.6, 700, 30, 50, 2.1, .50, 8),
    R("smg", -.46, .35, .102, col=G, low=G, rf=-.16, hg=("wood", -.30, W), st=("wood", W), gr=("ar", W),
      mg=("straight", .150, G), mz="rings", br=.011, ex=[("b", -.006, -.001, -.30, .006, .012, -.16, W)],
      fs=("post", -.43), rr=("peep", .045)), slow=.06, pitch=.86)
gun("mp9", "smg", "B&T MP9", "手のひら級の樹脂製。連射が鋭い", (3.8, 1150, 30, 32, 2.8, .55, 8.8),
    R("poly", -.27, .25, .102, col=K, rf=-.14, rb=.065, hg=("none", -.14, K), st=("fold", T), gr=("straight", K),
      mg=("straight", .120, "canopy"), magz=.028, magy=-.108, mz="rings", br=.010,
      ex=[("vg", -.115, .004, K), ("b", -.020, .010, -.19, .020, .060, -.14, K)], fs=("flip", -.165), oz=-.045),
    zoom=.25, pitch=1.2)
gun("vityaz", "smg", "PP-19-01 ヴィーチャシ", "AK操作の9mm。素直な性能", (4.5, 750, 30, 38, 1.8, .44, 9.2),
    R("ak", -.41, .28, .100, col=K, rf=-.16, hg=("poly", -.29, K), st=("wire", G), gr=("hk", K),
      mg=("curve", .165, D), mz="brake", br=.009, fs=("ears", -.34), rr=("notch", -.12), oz=-.02), pitch=1.04)

# ------------------------------------------------------------ 軽機関銃
gun("m249", "lmg", "M249 MINIMI", "分隊支援の定番。200連の弾箱", (5.8, 850, 200, 150, 2.3, .55, 14),
    R("lmg", -.67, .34, .126, col=K, rf=-.22, rb=.10, hg=("poly", -.40, K), st=("skel", K), gr=("ar", K),
      mg=("ammobox", .120, OD), mz="bird", br=.011, ex=[("bipod", -.45, .034, -.15, .075),
      ("m", (.012, .070, -.28), (.05, .10, -.28), .010, .010, G), ("b", .040, .094, -.33, .060, .108, -.23, K)],
      fs=("hood", -.56), rr=("drum", .075)), slow=.14)
gun("m240b", "lmg", "M240B", "重い7.62mm汎用機銃", (8.0, 650, 100, 130, 2.1, .85, 15),
    R("lmg", -.76, .40, .128, col=G, low=K, rf=-.22, rb=.11, hg=("holes", -.41, K), st=("a2", K), gr=("ak", K),
      mg=("ammobag", .110, OD), mz="bird", br=.014, ex=[("folded", -.50, .000, -.15), ("c", (0, .014, -.60), (0, .014, -.22), .010, G),
      ("m", (.010, .072, -.36), (.055, .105, -.36), .010, .010, G), ("b", .046, .098, -.42, .064, .112, -.31, K)],
      fs=("ears", -.62), rr=("drum", .08)), slow=.2, vehicle=6, sound="hmg", pitch=1.14)
gun("pkm", "lmg", "PKM", "右下に緑の弾箱を吊る露系機銃", (8.3, 700, 100, 135, 2.6, .95, 15),
    R("lmg", -.79, .39, .126, col=G, low=K, rf=-.18, rb=.09, hg=("wood", -.34, W), st=("thumb", W), gr=("ak", K),
      mg=("ammobox", .135, OG), mz="slant", br=.011, ex=[("folded", -.46, .012, -.17), ("c", (0, .014, -.54), (0, .014, -.18), .010, G),
      ("m", (0, .040, -.34), (0, .108, -.27), .010, .010, G), ("b", -.008, .104, -.30, .008, .118, -.22, W)],
      fs=("hood", -.68), rr=("notch", .055)), slow=.15, vehicle=6, sound="battle_rifle", pitch=.86)
gun("mg3", "lmg", "MG3", "毎分1200発の轟音。跳ねも大きい", (7.2, 1200, 120, 140, 3.2, .90, 14.5),
    R("lmg", -.78, .38, .124, col=D, low=K, rf=-.22, rb=.09, hg=("none", -.22, D), st=("a2", K), gr=("hk", K),
      mg=("ammodrum", .10, OG), mz="cone", br=.012, ex=[("b", -.026, .008, -.66, .026, .072, -.22, D, "vents"),
      ("bipod", -.62, .012, -.16, .08)], fs=("flip", -.63), rr=("notch", .06)), slow=.17, vehicle=5, pitch=1.18)
gun("negev", "lmg", "ネゲヴ NG-7", "イスラエル製。腰だめでも制御しやすい", (7.0, 700, 100, 105, 1.9, .72, 14.2),
    R("lmg", -.66, .34, .126, col=T, low=K, rf=-.20, rb=.09, hg=("quad", -.40, T), st=("fold", T), gr=("ar", K),
      mg=("ammobag", .105, T), mz="brake", br=.012, ex=[("vg", -.33, .006, K), ("folded", -.40, .008, .14)],
      fs=("post", -.55), rr=("peep", .065)), sound="hmg", pitch=1.2)
gun("rpk74", "lmg", "RPK-74", "長銃身と二脚のAK系分隊支援銃", (6.2, 600, 45, 58, 1.3, .48, 15),
    R("ak", -.76, .38, .100, col=G, low=K, hg=("gastube", -.38, T), st=("ak", T), gr=("ak", T), mg=("ak", .215, T),
      mz="bird", br=.0105, rf=-.17, ex=[("bipod", -.62, .024, -.17, .06)], fs=("ears", -.66), rr=("notch", -.13),
      oz=-.02), ammo="rifle_mag", slow=.08, modes=["auto", "semi"], vehicle=3, sound="battle_rifle", pitch=1.06)
gun("m60", "lmg", "M60", "戦史に残る汎用機銃。一撃が重い", (8.8, 550, 100, 145, 2.4, .88, 14),
    R("lmg", -.74, .39, .132, col=G, low=OG, rf=-.18, rb=.08, hg=("stock", -.42, OG), st=("a2", OG), gr=("hk", OG),
      mg=("ammobag", .105, OD), mz="bird", br=.013, ex=[("bipod", -.58, .018, -.17, .07), ("c", (0, .012, -.58), (0, .012, -.40), .013, G),
      ("m", (.004, .044, -.34), (.06, .10, -.34), .010, .010, G)], fs=("ears", -.66), rr=("peep", .055)),
    slow=.18, vehicle=6, sound="hmg", pitch=.92)
gun("mg4", "lmg", "HK MG4", "軽くて当てやすい5.56mm機銃", (5.6, 820, 150, 115, 1.6, .42, 14.5),
    R("lmg", -.63, .33, .126, col=K, rf=-.18, rb=.08, hg=("poly", -.34, PG), st=("skel", K), gr=("hk", K),
      mg=("ammobag", .095, PG), mz="bird", br=.010, ex=[("folded", -.34, .006, .16),
      ("b", -.008, .082, -.20, .008, .100, -.175, K), ("b", -.008, .082, -.03, .008, .100, -.005, K),
      ("b", -.009, .096, -.20, .009, .103, -.005, K)], fs=("hood", -.53), rr=("flip", .055)), slow=.12, pitch=1.1)
gun("ultimax", "lmg", "ウルティマックス 100", "100連ドラムの超低反動機銃", (5.2, 550, 100, 90, 1.7, .30, 13),
    R("smg", -.66, .34, .112, col=G, low=K, rf=-.18, hg=("holes", -.34, K), st=("ak", K), gr=("ar", K),
      mg=("drum", .10, K), mz="bird", br=.010, ex=[("bipod", -.46, .020, -.16, .065), ("vg", -.27, .016, K),
      ("c", (0, .062, -.46), (0, .062, -.28), .008, G)], fs=("ears", -.53), rr=("peep", .048)), slow=.1, ammo="rifle_mag")
gun("rpd", "lmg", "RPD", "下の円形弾倉を持つ古典機銃", (6.8, 650, 100, 120, 2.7, .66, 13.5),
    R("ak", -.74, .38, .102, col=G, low=K, hg=("wood", -.40, W), st=("wood", W), gr=("wrist", W),
      mg=("drum", .075, OG), mz="none", br=.011, rf=-.19, ex=[("bipod", -.64, .022, -.17, .065),
      ("b", -.020, -.012, -.19, .020, .006, .07, G)], fs=("hood", -.67), rr=("notch", -.13), oz=-.02),
    sound="battle_rifle", pitch=.94, slow=.12, cost=dict(IRON_INGOT=16, OAK_PLANKS=4, REDSTONE=2))
gun("pkp", "lmg", "PKP ペチェネグ", "太い放熱筒と下げ手の改良型PK", (8.5, 650, 100, 140, 1.8, .80, 15.5),
    R("lmg", -.77, .39, .124, col=K, low=D, rf=-.18, rb=.09, hg=("none", -.18, K), st=("thumb", K), gr=("ak", K),
      mg=("ammobox", .135, OD), mz="bird", br=.010, ex=[("c", (0, .04, -.66), (0, .04, -.18), .025, D),
      ("m", (0, .06, -.42), (0, .100, -.37), .010, .010, G), ("m", (0, .06, -.24), (0, .100, -.29), .010, .010, G),
      ("b", -.009, .096, -.38, .009, .108, -.28, K), ("bipod", -.68, .022, -.17, .075)],
      fs=("guard", -.70), rr=("notch", .055)), slow=.19, vehicle=6, sound="hmg", pitch=1.04)
gun("m27", "lmg", "M27 IAR", "小銃型の支援火器。正確な制圧射撃", (6.0, 750, 60, 62, .9, .52, 14.6),
    R("ar", -.65, .31, .118, col=T, low=T, hg=("quad", -.39, T), st=("m4", T), gr=("ar", T), mg=("drum", .09, K),
      mz="bird", br=.010, heavy=.06, ex=[("bipod", -.37, .004, -.14, .055)], fs=("flip", -.37)),
    ammo="rifle_mag", slow=.07, modes=["auto", "semi"], sound="rifle", pitch=.95)

# ------------------------------------------------------------ 散弾銃
gun("m870", "shotgun", "レミントン M870", "信頼性抜群のポンプ式", (3.4, 75, 7, 58, 4.6, 3.0, 8),
    R("pump", -.62, .33, .088, col=G, low=K, rf=-.20, hg=("pump", -.44, W), st=("wood", W), gr=("wrist", W),
      mz="none", br=.012, ex=[("tubemag", -.52, -.20, .008, .012)], fs=("bead", -.60), rr=("notch", .04)),
    cost=dict(IRON_INGOT=8, OAK_PLANKS=4))
gun("m1014", "shotgun", "M4 スーパー90", "速射できる半自動散弾銃", (3.1, 180, 7, 66, 5.2, 2.6, 8),
    R("pump", -.62, .34, .092, col=K, rf=-.18, hg=("round", -.40, K), st=("m4", K), gr=("target", K),
      mz="none", br=.012, ex=[("tubemag", -.58, -.18, .008, .012), ("b", -.010, .067, -.18, .010, .073, .06, G, "rail")],
      fs=("ears", -.59), rr=("peep", .045)), modes=["semi"])
gun("aa12", "shotgun", "AA-12", "ドラム弾倉のフルオート散弾銃", (2.3, 300, 20, 90, 6.5, 1.8, 7.5),
    X("aa12", zs=.36, sight=.162), modes=["auto", "semi"], slow=.12, pitch=.9, cost=dict(IRON_INGOT=20, REDSTONE=4))
gun("saiga12", "shotgun", "サイガ12", "AK型の箱弾倉散弾銃。装填が速い", (2.8, 220, 8, 36, 5.6, 3.2, 8),
    R("ak", -.60, .32, .100, col=K, rf=-.19, hg=("gastube", -.37, K), st=("fold", K), gr=("ak", K),
      mg=("curve", .160, D), mz="brake", br=.014, fs=("ears", -.50), rr=("notch", -.14), oz=-.02),
    modes=["semi"], pellets=8, pitch=1.12)
gun("spas12", "shotgun", "SPAS-12", "放熱筒と上折れ銃床の戦闘散弾銃", (3.6, 90, 8, 72, 4.2, 3.3, 8.2),
    R("pump", -.58, .30, .096, col=D, low=K, rf=-.19, hg=("pump", -.43, K), st=("topfold", G), gr=("hk", K),
      mz="rings", br=.012, ex=[("tubemag", -.53, -.19, .008, .013), ("b", -.020, .040, -.50, .020, .074, -.20, G, "holes")],
      fs=("post", -.50), rr=("peep", .045)), slow=.05, pitch=.88)
gun("m590", "shotgun", "モスバーグ M590", "長い弾倉管の軍用ポンプ式", (3.2, 70, 9, 70, 4.0, 2.8, 8.5),
    R("pump", -.66, .34, .092, col=K, rf=-.18, hg=("pump", -.42, T), st=("a2", T), gr=("ar", T),
      mz="none", br=.012, ex=[("tubemag", -.64, -.18, .008, .012), ("b", -.016, .040, -.56, .016, .064, -.26, K, "holes"),
      ("b", -.012, .000, -.645, .012, .046, -.625, G)], fs=("bead", -.64), rr=("peep", .045)), pitch=1.05)
gun("ksg", "shotgun", "KSG", "二連弾倉管を持つブルパップ式", (3.0, 85, 14, 92, 4.8, 3.1, 7.8),
    X("ksg", sight=.110), pitch=.95)
gun("dbarrel", "shotgun", "水平二連散弾銃", "2発を一気に放つ中折れ式", (4.2, 260, 2, 44, 4.4, 4.5, 8.5),
    X("dbarrel", zs=.38, sight=.078), modes=["semi"], pellets=10, sound="shotgun", pitch=.85,
    cost=dict(IRON_INGOT=6, OAK_PLANKS=5))
gun("m1897", "shotgun", "ウィンチェスター M1897", "撃鉄のある塹壕戦の古典", (3.5, 100, 5, 54, 5.0, 3.4, 7.6),
    R("pump", -.56, .34, .090, col=G, low=W, rf=-.17, hg=("pump", -.38, W), st=("wood", W), gr=("wrist", W),
      mz="none", br=.012, ex=[("tubemag", -.50, -.17, .008, .011), ("hammers", .055),
      ("b", -.014, .046, -.50, .014, .068, -.24, G, "holes"), ("b", -.010, -.006, -.53, .010, .050, -.505, G)],
      fs=("bead", -.54), rr=("notch", .03)), pitch=1.18, cost=dict(IRON_INGOT=7, OAK_PLANKS=4))

# ------------------------------------------------------------ 拳銃
gun("glock17", "pistol", "グロック17", "軽量で多弾数の樹脂拳銃", (4.8, 360, 17, 26, 1.6, 1.1, 9),
    P(-.150, col=K, low=K, serr=3, ga=.032, hw=.0148, guard="hook"))
gun("glock18", "pistol", "グロック18C", "連射できる拳銃。跳ねが激しい", (4.0, 1100, 33, 36, 3.6, 1.7, 8.5),
    P(-.160, col=K, low=D, mz="comp", ga=.030, ext=.072, serr=2), modes=["auto", "semi"], pitch=1.12)
gun("m9a3", "pistol", "ベレッタ M9A3", "開いた遊底が目印の軍用拳銃", (5.0, 320, 17, 28, 1.3, 1.0, 9.5),
    P(-.170, col=T, low=T, slide="open", hammer="ring", panel=K, base=T), pitch=.96)
gun("sfp9", "pistol", "SFP9", "自衛隊も採用した現代拳銃", (4.9, 340, 15, 24, 1.45, .95, 9.2),
    P(-.158, col=D, low=K, serr=3, ga=.026, gd=.043, guard="round",
      ex=[("bb", .0135, .026, .030, .0185, .040, .048, K), ("b", -.008, -.004, .042, .008, .014, .062, K),
          ("bb", .006, -.040, -.022, .012, -.030, .000, K)]), pitch=1.04)
gun("p220", "pistol", "9mm拳銃 (P220)", "単列弾倉の握りやすい旧制式", (5.6, 260, 9, 24, 1.3, 1.2, 9),
    P(-.160, col=K, low=K, hammer="ring", gw=.022, panel=D, gd=.042, serr=0, slide="tt", guard="round", ga=.018), pitch=.9)
gun("makarov", "pistol", "マカロフ PM", "小型で単純な護身拳銃", (4.6, 300, 8, 20, 2.0, .9, 8),
    P(-.118, .050, col=G, low=G, slide="round", rb=.042, sf=-.11, hammer="ring", gl=.092, hw=.0125, panel=W,
      rail=False, dust=-.09), pitch=1.15, cost=dict(IRON_INGOT=3))
gun("fiveseven", "pistol", "Five-seveN", "5.7mmの20連。反動が小さい", (4.3, 400, 20, 30, 1.2, .8, 12),
    P(-.170, col=D, low=K, gd=.047, gl=.122, serr=4, br=.004), vehicle=2, sound="pdw", pitch=1.1)
gun("deagle", "pistol", "デザートイーグル .50AE", "巨大な三角銃身。一撃必殺級", (13.0, 110, 7, 38, 1.9, 4.0, 11),
    P(-.225, .062, col=D, low=K, slide="deagle", hw=.0165, hammer=True, gw=.031, gd=.050, gl=.128, br=.0072,
      rb=.055, oz=-.02), vehicle=4, sound="magnum", pitch=.9, volume=3, zoom=.3, cost=dict(IRON_INGOT=8))
gun("magnum357", "pistol", ".357 マグナム", "6連の回転式。精度と威力", (9.5, 140, 6, 58, .9, 2.2, 11.5),
    V(-.21, col="polished", lug="full", cyl=.022), sound="magnum", pitch=1.06, cost=dict(IRON_INGOT=6, OAK_PLANKS=1))
gun("m1911", "pistol", "M1911A1", ".45口径の古豪。重い弾", (7.0, 260, 7, 26, 1.6, 1.6, 8),
    P(-.168, col=G, low=G, hammer="ring", panel=W, gw=.023, ga=.030, rail=False, dust=-.11,
      ex=[("b", -.008, -.02, .040, .008, .004, .052, G)]), pitch=.86)
gun("p226", "pistol", "SIG P226", "特殊部隊に愛された高精度拳銃", (5.2, 300, 15, 27, 1.0, 1.05, 9.4),
    P(-.165, col=S, low=K, hammer=True, serr=0, gd=.044, panel=D, dust=-.14, hw=.0145, guard="hook",
      ex=[("b", -.0165, .000, -.008, -.013, .012, .012, S)]), pitch=.95)
gun("m17", "pistol", "M17 MHS", "米軍の新制式モジュラー拳銃", (5.1, 340, 17, 26, 1.35, 1.15, 9.3),
    P(-.166, col=T, low=T, serr=3, gd=.043, panel=D, base=K, guard="round"), pitch=1.08)
gun("cz75", "pistol", "CZ75 オート", "延長弾倉のフルオート拳銃", (4.4, 1000, 26, 38, 3.2, 1.55, 8.8),
    P(-.170, col=D, low=D, hammer=True, ext=.055, hw=.0125, panel=W, serr=2,
      ex=[("b", -.006, -.040, -.115, .006, -.006, -.098, K)]), modes=["auto", "semi"], pitch=1.0)
gun("tt33", "pistol", "トカレフ TT-33", "高初速の7.62mm。貫通力重視", (6.2, 280, 8, 25, 1.8, 1.45, 11.5),
    P(-.165, col=G, low=G, slide="tt", hammer="ring", gw=.021, ga=.018, gd=.040, panel=K, rail=False, dust=-.105),
    vehicle=2, pitch=1.2, cost=dict(IRON_INGOT=3))
gun("mp443", "pistol", "MP-443 グラッチ", "露軍制式の18連拳銃", (5.0, 320, 18, 30, 1.7, 1.0, 9.6),
    P(-.170, col=D, low=K, hammer=True, slide="round", gd=.045, panel=T, sf=-.155, guard="hook"), pitch=.92)
gun("usp45", "pistol", "USP45", "大型で静かな.45。消音器型", (6.6, 240, 12, 30, 1.25, 1.3, 7.8),
    P(-.158, col=K, low=K, hammer=True, hw=.015, gw=.029, gd=.046, ga=.028,
      ex=[("c", (0, .031, -.285), (0, .031, -.155), .017, K), ("c", (0, .031, -.17), (0, .031, -.158), .019, G)],
      ), sound="smg", pitch=.85, volume=1)
gun("m500", "pistol", "S&W M500", "最大級の回転式。凄まじい反動", (15.0, 70, 5, 66, 1.3, 5.5, 12),
    V(-.26, .076, col=S, cyl=.027, br=.012, lug="full", comp=True, gc="rubber"), vehicle=6, sound="magnum",
    pitch=.85, volume=4, zoom=.3, cost=dict(IRON_INGOT=10))

# ------------------------------------------------------------ 発射器
BOOM = dict(explosion=3.0, model="rocket", trail=True)
gun("m320", "launcher", "M320 グレネード", "単発の擲弾発射器。素早く再装填", (6, 60, 1, 34, .9, 2.6, 2.6),
    X("m320", sight=.108), ammo="grenade_rounds", vehicle=45, explosion=2.2, gravity=.05, life=120, model="shell",
    sound="grenade", volume=3, slow=.03, zoom=.25, cost=dict(IRON_INGOT=10))
gun("m79", "launcher", "M79 擲弾銃", "中折れ式の古典。長射程の曲射", (7, 40, 1, 40, .6, 2.4, 3.1),
    X("m79", zs=.34, sight=.118), ammo="grenade_rounds", vehicle=50, explosion=2.4, gravity=.05, life=140,
    model="shell", sound="grenade", volume=3, slow=.05, zoom=.3, pitch=.92, cost=dict(IRON_INGOT=9, OAK_PLANKS=4))
gun("m32", "launcher", "M32 MGL", "レール化した6連擲弾。制圧力が高い", (5, 150, 6, 120, 1.6, 2.0, 2.4),
    X("m32", zs=.33, sight=.112), ammo="grenade_rounds", vehicle=40, explosion=2.0, gravity=.05, life=120,
    model="shell", sound="grenade", volume=3, slow=.14, zoom=.25, pitch=1.14, cost=dict(IRON_INGOT=20, REDSTONE=4))
gun("rpg7", "launcher", "RPG-7V2", "二段弾頭。装甲に強いが弾が落ちる", (22, 40, 1, 78, 1.2, 3.0, 3.0),
    X("rpg7", sight=.140), vehicle=300, **BOOM, gravity=.022, pitch=.92)
gun("at4", "launcher", "AT4", "直進性の良い使い捨て型", (20, 45, 1, 90, .5, 2.8, 4.2),
    X("at4", sight=.132), vehicle=290, **BOOM, gravity=.012, slow=.12, pitch=1.08)
gun("nlaw", "launcher", "NLAW", "ロックして追尾する対戦車弾", (24, 30, 1, 120, 0, 2.2, 2.6),
    X("nlaw", sight=.142), ammo="missile_ammo", vehicle=420, explosion=3.4, model="missile", trail=True, gravity=0,
    life=150, homing="ground", lock=110, turn=5, sound="missile", slow=.2, zoom=.6, scope="ir",
    cost=dict(IRON_INGOT=22, DIAMOND=1, REDSTONE=14))
gun("carlg", "launcher", "カールグスタフ M4", "再装填できる84mm無反動砲", (20, 50, 1, 64, .7, 3.5, 3.6),
    X("carlg", sight=.142), vehicle=240, explosion=3.8, model="rocket", trail=True, slow=.22, pitch=.85,
    cost=dict(IRON_INGOT=24, REDSTONE=4))
gun("pzf3", "launcher", "パンツァーファウスト3", "太い弾頭で重装甲を砕く", (26, 30, 1, 100, 1.0, 3.2, 2.7),
    X("pzf3", sight=.134), vehicle=360, explosion=3.4, model="rocket", trail=True, gravity=.02, slow=.18, pitch=.8,
    cost=dict(IRON_INGOT=22, REDSTONE=2))
gun("m72", "launcher", "M72 LAW", "軽量な使い捨て。威力は控えめ", (16, 75, 1, 56, .9, 2.0, 3.8),
    X("m72", sight=.122), vehicle=180, explosion=2.6, model="rocket", trail=True, slow=.05, pitch=1.2,
    cost=dict(IRON_INGOT=10, OAK_PLANKS=2))

# ------------------------------------------------------------ 書き出し
ORDER = ("name", "class", "desc", "ammo", "zoom", "slow", "modes", "damage", "vehicle", "explosion", "speed", "gravity",
         "spread", "recoil", "rpm", "mag", "reload", "life", "pellets", "model", "model-scale", "trail", "homing",
         "lock", "turn", "scope", "sound", "pitch", "volume", "cost")


def _v(v):
    if isinstance(v, bool):
        return "true" if v else "false"
    if isinstance(v, str):
        return "'" + v.replace("'", "''") + "'"
    if isinstance(v, list):
        return "[" + ", ".join(v) + "]"
    if isinstance(v, dict):
        return "{" + ", ".join(f"{k}: {n}" for k, n in v.items()) + "}"
    return f"{v:g}"


def write_yml():
    lines = ["# 追加の個人火器(tools/gun_table.py から生成。直接編集しない)。キーの意味は weapons.yml / items.yml の先頭を参照",
             "# recoil=1発ごとの跳ね上がり(度)  class=分類  modes=射撃方式(左端が初期値)"]
    for id, g in GUNS.items():
        d = {**g, "class": g["cls"], "sound": "modernwarfare:gun." + g["sound"]}
        if d["cls"] == "launcher" and d.get("model") == "rocket":
            d.setdefault("trail", True)
        lines.append(f"{id}: {{" + ", ".join(f"{k}: {_v(d[k])}" for k in ORDER if d.get(k) is not None) + "}")
    p = Path(__file__).resolve().parent.parent / "src" / "main" / "resources" / "guns.yml"
    p.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    print(f"{p.name}: {len(GUNS)} 丁")


if __name__ == "__main__":
    if "--yml" in sys.argv:
        write_yml()
