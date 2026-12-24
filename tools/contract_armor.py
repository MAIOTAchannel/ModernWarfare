"""装軌の戦闘車両12台の契約。

CFG: dims=(全長,全幅,全高) / deck=車体上面(=砲塔の高さ) / nose=車体の前端z / rear=車体の後端z / end=最後端z
     tz=砲塔の旋回軸z / tx=砲塔の左右ずれ / bp=砲耳(砲塔から) 。銃口zは end - 全長 になる。
"""


def _P(name, pivot=(0, 0, 0), role="body", parent=None, muzzle=None):
    d = dict(name=name, pivot=list(pivot), role=role)
    if parent:
        d["parent"] = parent
    if muzzle:
        d["muzzle"] = [list(m) for m in muzzle]
    return d


def _c(dims, deck, nose, rear, end, tz, bp, seat, tx=0.0, gun=None):
    return dict(dims=dims, deck=deck, nose=nose, rear=rear, end=end, tz=tz, tx=tx, bp=bp, seat=seat, gun=gun)


CFG = {
    "m1a2":        _c((9.8, 3.7, 3.0),  1.42, -3.9, 3.9, 4.0, .1,  (0, .38, -1.5), 2.35),
    "leopard2":    _c((10.6, 3.75, 3.05), 1.48, -3.8, 3.8, 3.9, .15, (0, .40, -1.35), 2.4),
    "type10":      _c((9.1, 3.24, 2.8),  1.34, -3.35, 3.35, 3.42, .2, (0, .36, -1.25), 2.2),
    "t90m":        _c((9.6, 3.7, 2.75),  1.22, -3.4, 3.4, 3.75, .1,  (0, .34, -1.2), 2.05),
    "t72b3":       _c((9.5, 3.6, 2.7),   1.20, -3.35, 3.35, 3.9, .05, (0, .32, -1.1), 2.0),
    "merkava4":    _c((9.3, 3.72, 3.15), 1.55, -3.85, 3.75, 3.85, .75, (0, .38, -1.55), 2.5),
    "k2":          _c((10.0, 3.6, 2.85), 1.38, -3.6, 3.65, 3.72, .15, (0, .37, -1.35), 2.25),
    "challenger2": _c((10.7, 3.6, 3.1),  1.46, -3.9, 3.9, 4.25, .1,  (0, .40, -1.3), 2.4),
    "m2bradley":   _c((6.6, 3.3, 3.25),  1.92, -3.25, 3.25, 3.3, .2,  (.05, .36, -.85), 2.5, tx=.18),
    "bmp2":        _c((6.7, 3.2, 2.5),   1.36, -3.35, 3.25, 3.35, .1, (0, .25, -.6), 1.75),
    "puma":        _c((7.4, 3.7, 3.45),  1.95, -3.65, 3.6, 3.7, .35,  (.1, .42, -.85), 2.55, tx=-.2),
    "m113":        _c((4.9, 2.7, 2.6),   1.82, -2.4, 2.4, 2.5, .3,   (0, .3, -.2), 2.0),
}

SPECS = {}
for _id, _v in CFG.items():
    _ring = _id == "m113"
    _bx, _by, _bz = _v["bp"]
    _ml = 1.1 if _ring else _v["tz"] + _bz - (_v["end"] - _v["dims"][0])
    _v["ml"] = round(_ml, 3)
    _t, _g = ("ring", "gun") if _ring else ("turret", "barrel")
    SPECS[_id] = dict(kind="vehicle", group="ground", dims=list(_v["dims"]), seat=_v["seat"], parts=[
        _P("hull"), _P(_t, (_v["tx"], _v["deck"], _v["tz"]), "yaw"),
        _P(_g, _v["bp"], "pitch", _t, [(0, 0, -_v["ml"])])])
