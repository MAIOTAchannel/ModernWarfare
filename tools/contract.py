"""全モデルの契約: ID・分類・寸法・可動部の軸・銃口。Java 側の models.json もここから生成する。

座標系(単位 m = ブロック): 前 = -Z / 上 = +Y / 右 = +X。
 乗り物 : 原点 = 接地面の中心。各パーツは自分の pivot を原点として作る。
          pivot は親パーツ(parent 省略時は車体原点)からの相対位置。
 手持ち : 原点 = 握り(グリップ上端)。sight = 照準線の高さ。
 頭装備 : 原点 = 頭の中心。頭は 0.5m の立方体(±0.25)。顔は -Z。
 その他 : 原点 = 物体の中心。
dims = (全長Z, 全幅X, 全高Y)。組み上げた状態の外形で、誤差 8% 以内に収める。
"""


def P(name, pivot=(0, 0, 0), role="body", parent=None, muzzle=None, axis=None):
    d = dict(name=name, pivot=list(pivot), role=role)
    if parent:
        d["parent"] = parent
    if muzzle:
        d["muzzle"] = [list(m) for m in muzzle]
    if axis:
        d["axis"] = axis
    return d


# role: body=固定 / yaw=左右旋回 / pitch=俯仰 / rotor=連続回転(axis) / leg=歩行
V = {}


def vehicle(id, group, dims, seat, parts):
    V[id] = dict(kind="vehicle", group=group, dims=list(dims), seat=seat, parts=parts)


# ---- 地上車両 (group=ground) ----
vehicle("tank", "ground", (9.4, 3.6, 2.9), 2.35, [
    P("hull"), P("turret", (0, 1.45, 0.2), "yaw"),
    P("barrel", (0, 0.42, -1.45), "pitch", "turret", [(0, 0, -4.3)])])
vehicle("mobile_gun", "ground", (8.6, 3.0, 2.9), 2.4, [
    P("hull"), P("turret", (0, 1.75, 0.7), "yaw"),
    P("barrel", (0, 0.36, -1.2), "pitch", "turret", [(0, 0, -4.0)])])
vehicle("ifv", "ground", (6.8, 3.2, 3.0), 2.5, [
    P("hull"), P("turret", (0, 1.95, 0.2), "yaw"),
    P("barrel", (0, 0.32, -0.95), "pitch", "turret", [(0, 0, -2.4)])])
vehicle("aa_missile_vehicle", "ground", (6.6, 2.8, 3.6), 2.2, [
    P("hull"), P("launcher", (0, 2.05, 1.1), "yaw"),
    P("pods", (0, 0.75, 0), "pitch", "launcher",
      [(-0.85, 0.2, -1.3), (0.85, 0.2, -1.3), (-0.85, -0.2, -1.3), (0.85, -0.2, -1.3)])])
vehicle("spaag", "ground", (7.0, 3.4, 3.7), 2.5, [
    P("hull"), P("turret", (0, 1.6, 0.3), "yaw"),
    P("barrels", (0, 0.65, -0.3), "pitch", "turret", [(-1.35, 0, -3.0), (1.35, 0, -3.0)])])
vehicle("mlrs", "ground", (7.0, 3.0, 3.4), 2.3, [
    P("hull"), P("turntable", (0, 1.55, 1.5), "yaw"),
    P("pod", (0, 0.5, 0.9), "pitch", "turntable",
      [(-0.7, 0.75, -2.7), (0.0, 0.75, -2.7), (0.7, 0.75, -2.7),
       (-0.7, 0.25, -2.7), (0.0, 0.25, -2.7), (0.7, 0.25, -2.7)])])
vehicle("sp_howitzer", "ground", (9.6, 3.4, 3.4), 2.6, [
    P("hull"), P("turret", (0, 1.55, 1.2), "yaw"),
    P("barrel", (0, 0.75, -1.6), "pitch", "turret", [(0, 0, -5.2)])])
vehicle("armored_car", "ground", (4.9, 2.3, 2.7), 1.75, [
    P("hull"), P("ring", (0, 1.95, 0.3), "yaw"),
    P("gun", (0, 0.35, -0.2), "pitch", "ring", [(0, 0, -1.35)])])
vehicle("truck", "ground", (7.0, 2.5, 3.0), 1.7, [P("hull")])

# ---- 固定兵器 (group=emplacement) ----
vehicle("heavy_mg", "emplacement", (1.9, 1.2, 1.4), 0.9, [
    P("base"), P("gun", (0, 1.05, 0), "aim", None, [(0, 0, -1.25)])])
vehicle("field_gun", "emplacement", (6.6, 2.4, 2.0), 1.0, [
    P("base"), P("barrel", (0, 1.15, 0), "pitch", None, [(0, 0, -4.1)])])
vehicle("mortar", "emplacement", (1.2, 0.9, 1.5), 0.7, [
    P("base"), P("tube", (0, 0.12, 0.25), "aim", None, [(0, 0, -1.4)])])
vehicle("atgm_launcher", "emplacement", (1.7, 1.2, 1.5), 0.9, [
    P("base"), P("tube", (0, 1.1, 0), "aim", None, [(0, 0, -0.9)])])
vehicle("aa_gun", "emplacement", (4.4, 2.4, 2.4), 1.35, [
    P("base"), P("mount", (0, 0.65, 0), "yaw"),
    P("barrels", (0, 0.85, -0.2), "pitch", "mount", [(-0.35, 0, -2.5), (0.35, 0, -2.5)])])
vehicle("sam_launcher", "emplacement", (3.4, 2.4, 2.8), 1.2, [
    P("base"), P("mount", (0, 0.7, 0), "yaw"),
    P("rails", (0, 1.1, 0.1), "pitch", "mount",
      [(-0.6, 0.25, -1.6), (0.6, 0.25, -1.6), (-0.6, -0.25, -1.6), (0.6, -0.25, -1.6)])])
vehicle("ciws", "emplacement", (2.6, 1.6, 3.2), 0, [
    P("base"), P("mount", (0, 0.6, 0), "yaw"),
    P("gun", (0, 1.0, -0.2), "pitch", "mount", [(0, 0, -1.8)])])

# ---- 航空機 (group=air) ----
vehicle("fighter", "air", (12.6, 8.8, 3.6), 1.55, [P("body")])
vehicle("attack_aircraft", "air", (12.0, 12.4, 3.6), 1.7, [P("body")])
vehicle("attack_heli", "air", (12.4, 11.0, 3.9), 1.45, [
    P("body"), P("rotor", (0, 3.45, -0.6), "rotor", axis="y"),
    P("tail_rotor", (0.42, 2.85, 6.3), "rotor", axis="x"),
    P("gun", (0, 0.75, -3.3), "aim", None, [(0, 0, -1.2)])])
vehicle("transport_heli", "air", (13.4, 12.0, 4.0), 1.5, [
    P("body"), P("rotor", (0, 3.7, -0.8), "rotor", axis="y"),
    P("tail_rotor", (0.42, 3.1, 6.6), "rotor", axis="x")])

# ---- 次世代兵器 (group=nextgen) ----
vehicle("robot_dog", "nextgen", (1.3, 0.6, 1.05), 0, [
    P("body"),
    P("leg_fl", (-0.22, 0.58, -0.36), "leg"), P("leg_fr", (0.22, 0.58, -0.36), "leg"),
    P("leg_bl", (-0.22, 0.58, 0.36), "leg"), P("leg_br", (0.22, 0.58, 0.36), "leg"),
    P("gun", (0, 0.86, 0.02), "aim", None, [(0, 0, -0.6)])])
vehicle("recon_drone", "nextgen", (0.9, 0.9, 0.32), 0.2, [
    P("body")] + [P("rotor_" + n, (x, 0.27, z), "rotor", axis="y") for n, x, z in
                  (("fl", -.32, -.32), ("fr", .32, -.32), ("bl", -.32, .32), ("br", .32, .32))])
vehicle("kamikaze_drone", "nextgen", (0.95, 0.9, 0.34), 0.2, [
    P("body")] + [P("rotor_" + n, (x, 0.27, z), "rotor", axis="y") for n, x, z in
                  (("fl", -.32, -.32), ("fr", .32, -.32), ("bl", -.32, .32), ("br", .32, .32))])
vehicle("strike_drone", "nextgen", (6.4, 9.6, 1.9), 0.6, [
    P("body"), P("prop", (0, 1.0, 3.15), "rotor", axis="z")])
vehicle("ugv", "nextgen", (2.0, 1.3, 1.5), 0.7, [
    P("hull"), P("mount", (0, 0.72, 0.1), "yaw"),
    P("gun", (0, 0.4, -0.1), "pitch", "mount", [(0, 0, -1.05)])])
vehicle("laser_turret", "nextgen", (1.8, 1.6, 2.4), 0, [
    P("base"), P("mount", (0, 0.7, 0), "yaw"),
    P("emitter", (0, 0.95, 0), "pitch", "mount", [(0, 0, -0.75)])])

# ---- 手持ち・装備・弾薬・飛翔体 (1パーツ) ----
S = {}


def simple(kind, id, dims, **kw):
    S[id] = dict(kind=kind, dims=list(dims), **kw)


for id, dims, sight, muzzle in [
    ("assault_rifle", (0.86, 0.08, 0.30), 0.105, 0.56),   # カービン型
    ("battle_rifle", (0.92, 0.08, 0.31), 0.095, 0.62),    # 木製銃床・湾曲弾倉
    ("marksman_rifle", (1.05, 0.08, 0.31), 0.125, 0.68),
    ("sniper_rifle", (1.18, 0.09, 0.30), 0.125, 0.78),    # ボルトアクション
    ("anti_material_rifle", (1.42, 0.12, 0.36), 0.140, 0.92),
    ("smg", (0.62, 0.07, 0.29), 0.090, 0.36),
    ("pdw", (0.52, 0.08, 0.27), 0.100, 0.26),             # ブルパップ
    ("pistol", (0.21, 0.04, 0.18), 0.052, 0.16),
    ("heavy_pistol", (0.28, 0.05, 0.20), 0.058, 0.22),
    ("shotgun", (1.00, 0.07, 0.24), 0.075, 0.68),
    ("light_mg", (1.08, 0.15, 0.34), 0.105, 0.72),
    ("grenade_launcher", (0.80, 0.12, 0.30), 0.100, 0.42), # 6連回転弾倉
    ("rocket_launcher", (1.35, 0.14, 0.38), 0.130, 0.85),  # 弾頭が露出した使い捨て弾型
    ("guided_launcher", (1.15, 0.24, 0.40), 0.120, 0.60),  # 対戦車誘導弾
    ("aa_launcher", (1.50, 0.14, 0.36), 0.120, 0.85),      # 携帯対空誘導弾
    ("railgun", (1.10, 0.13, 0.32), 0.120, 0.68),          # 次世代: 電磁砲
]:
    simple("gun", id, dims, sight=sight, muzzle=muzzle)

simple("melee", "combat_knife", (0.32, 0.03, 0.07))
for id, dims in [("karambit", (0.24, 0.024, 0.095)), ("kukri", (0.43, 0.030, 0.12)), ("machete", (0.58, 0.032, 0.085)),
                 ("tactical_axe", (0.40, 0.036, 0.19)), ("folding_shovel", (0.58, 0.044, 0.145)), ("crowbar", (0.60, 0.035, 0.12))]:
    simple("melee", id, dims)
for id, dims in [("frag_grenade", (.075, .075, .115)), ("smoke_grenade", (.07, .07, .15)),
                 ("flashbang", (.065, .065, .145)), ("incendiary_grenade", (.07, .07, .15)),
                 ("c4", (.12, .20, .28))]:
    simple("throwable", id, dims)
simple("placed", "landmine", (0.62, 0.62, 0.16))   # 原点 = 接地面の中心
for id, dims in [("rifle_mag", (.07, .03, .20)), ("pistol_mag", (.04, .025, .13)),
                 ("sniper_mag", (.09, .035, .10)), ("shotgun_shells", (.10, .14, .08)),
                 ("mg_belt", (.14, .20, .18)), ("grenade_rounds", (.10, .16, .12)),
                 ("rocket_ammo", (.75, .12, .12)), ("missile_ammo", (.90, .16, .16)),
                 ("battery_cell", (.10, .14, .18)), ("ammo_crate", (.45, .70, .42))]:
    simple("ammo", id, dims)
for id, dims in [("combat_helmet", (.66, .62, .44)), ("heavy_helmet", (.68, .66, .62)),
                 ("night_vision", (.80, .60, .42)), ("gas_mask", (.70, .62, .62))]:
    simple("head", id, dims)
for id, dims in [("light_vest", (.30, .50, .56)), ("plate_carrier", (.36, .56, .62)),
                 ("tactical_pants", (.28, .44, .68)), ("combat_boots", (.32, .32, .32))]:
    simple("wear", id, dims)
for id, dims in [("medkit", (.16, .40, .30)), ("repair_kit", (.24, .50, .32)),
                 ("drone_controller", (.18, .36, .16)), ("binoculars", (.18, .20, .10))]:
    simple("tool", id, dims)
for id, dims in [("shell", (.60, .13, .13)), ("rocket", (1.1, .30, .30)), ("missile", (1.9, .55, .55)),
                 ("mortar_bomb", (.45, .14, .14)), ("bomb", (1.7, .55, .55))]:
    simple("projectile", id, dims)
simple("projectile", "parachute", (2.6, 5.6, 4.4))   # 開傘。原点 = 下端中央 (装着者の肩)

# ---- 追加分。各ファイルは SPECS = {id: {...}} を持つ(V/S と同じ形) ----
import importlib  # noqa: E402

for _m in ("contract_guns", "contract_armor", "contract_wheeled", "contract_air"):
    try:
        _s = importlib.import_module(_m).SPECS
    except ModuleNotFoundError as e:
        if e.name != _m:
            raise
        continue
    for _id, _d in _s.items():
        assert _id not in V and _id not in S, f"ID重複: {_id}"
        (V if _d["kind"] == "vehicle" else S)[_id] = _d

# ---- 既存の銃の取付点 [y, z](側面は [x, y, z])。光学照準器を作り付けた銃は optic なし ----
_MOUNTS = {
    "assault_rifle": (None, (.04, -.56), (.01, -.25), (.025, .04, -.27)),
    "battle_rifle": ((.072, -.02), (.045, -.62), (.012, -.36), (.03, .045, -.36)),
    "marksman_rifle": (None, (.043, -.68), (.01, -.30), (.03, .045, -.32)),
    "sniper_rifle": (None, (.048, -.78), (-.02, -.36), None),
    "anti_material_rifle": (None, None, None, None),
    "smg": ((.07, -.04), (.04, -.36), (.0, -.21), (.024, .035, -.21)),
    "pdw": (None, (.035, -.26), None, None),
    "pistol": (None, (.025, -.16), None, (.012, .01, -.11)),
    "heavy_pistol": (None, None, None, (.014, .005, -.15)),
    "shotgun": ((.066, -.06), (.045, -.68), None, (.022, .03, -.16)),
    "light_mg": ((.086, -.10), (.045, -.72), (-.01, -.27), (.03, .035, -.27)),
    "grenade_launcher": (None, None, (-.02, -.27), None),
}
for _id, _v in _MOUNTS.items():
    S[_id]["mounts"] = dict(zip(("optic", "muzzle", "under", "side"), _v))

# ---- 銃の部品(寸法はモデルの実測) ----
from models.attachments import BUILD as _PARTS  # noqa: E402

for _id, _f in _PARTS.items():
    _lo, _hi = _f().bounds()
    S[_id] = dict(kind="attach", dims=[round(float(v), 3) for v in (_hi - _lo)[[2, 0, 1]]])
