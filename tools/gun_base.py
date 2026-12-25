"""銃の表の共通部: 色の略号、分類ごとの既定値、登録の関数。中身は gun_table.py / gun_table2.py / gun_table3.py"""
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
