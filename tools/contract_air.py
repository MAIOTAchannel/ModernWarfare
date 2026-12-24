"""追加の航空機の契約(形は contract.py の V と同じ。循環参照を避けるためここで辞書を作る)。"""


def _p(name, pivot=(0, 0, 0), role="body", parent=None, muzzle=None, axis=None):
    d = dict(name=name, pivot=list(pivot), role=role)
    if parent:
        d["parent"] = parent
    if muzzle:
        d["muzzle"] = [list(m) for m in muzzle]
    if axis:
        d["axis"] = axis
    return d


SPECS = {}


def _v(id, dims, seat, parts):
    SPECS[id] = dict(kind="vehicle", group="air", dims=list(dims), seat=seat, parts=parts)


def _heli(rotor, gun=None, muzzle=None, tail=None):
    parts = [_p("body"), _p("rotor", rotor, "rotor", axis="y")]
    if tail:
        parts.append(_p("tail_rotor", tail, "rotor", axis="x"))
    if gun:
        parts.append(_p("gun", gun, "aim", muzzle=[muzzle]))
    return parts


_v("f16", (12.55, 8.7, 4.2), 1.9, [_p("body")])
_v("f15", (14.25, 9.9, 4.4), 2.0, [_p("body")])
_v("f35b", (12.7, 9.2, 3.8), 1.85, [_p("body")])
_v("su27", (15.0, 10.3, 4.35), 2.0, [_p("body")])
_v("mig29", (12.75, 8.9, 3.8), 1.85, [_p("body")])
_v("su25", (12.9, 11.8, 4.0), 1.9, [_p("body")])
_v("ac130", (15.0, 20.2, 5.9), 2.2,
   [_p("body"), _p("gun", (0, .52, -2.9), "aim", muzzle=[(.1, -.08, -1.35)])] +
   [_p(f"prop{i + 1}", (x, 2.84, -3.42), "rotor", axis="z") for i, x in enumerate((-5.4, -2.7, 2.7, 5.4))])
_v("ah1z", (12.4, 10.8, 3.85), 1.5, _heli((0, 3.72, -.3), (0, .8, -3.2), (0, -.02, -1.25), (.36, 2.75, 6.1)))
_v("mi24", (13.6, 10.8, 4.25), 1.55, _heli((0, 3.98, -.4), (0, .52, -4.55), (0, -.02, -1.0), (-.4, 3.45, 6.8)))
_v("ka52", (12.75, 9.5, 4.8), 1.5,
   [_p("body"), _p("rotor", (0, 3.4, -.4), "rotor", axis="y"), _p("rotor2", (0, 4.4, -.4), "rotor", axis="y"),
    _p("gun", (1.12, .9, -1.3), "aim", muzzle=[(0, -.02, -1.65)])])
_v("mi8", (15.0, 11.7, 4.55), 1.6, _heli((0, 4.4, -.9), tail=(-.4, 3.75, 7.45)))
_v("mh6", (9.5, 7.0, 3.1), 1.35, _heli((0, 2.92, -.45), tail=(-.28, 1.92, 4.45)))
_v("tb2", (6.0, 9.6, 2.0), .6, [_p("body"), _p("prop", (0, 1.11, 1.4), "rotor", axis="z")])
