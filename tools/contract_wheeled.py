"""装輪車両の契約(contract.py の V と同じ形)。"""


def P(name, pivot=(0, 0, 0), role="body", parent=None, muzzle=None):
    d = dict(name=name, pivot=list(pivot), role=role)
    if parent:
        d["parent"] = parent
    if muzzle:
        d["muzzle"] = [list(m) for m in muzzle]
    return d


SPECS = {}


def vehicle(id, dims, seat, parts):
    SPECS[id] = dict(kind="vehicle", group="ground", dims=list(dims), seat=seat, parts=parts)


def gun(mount, pivot, gun_pivot, muzzle, yaw="ring", pitch="gun"):
    return [P("hull"), P(yaw, pivot, "yaw"), P(pitch, gun_pivot, "pitch", yaw, muzzle)]


vehicle("stryker", (7.0, 2.8, 3.2), 2.35, gun("ring", (0, 2.25, .4), (0, .55, -.1), [(0, 0, -1.3)]))
vehicle("btr82a", (7.7, 2.9, 3.0), 2.1, gun("turret", (0, 1.9, -.5), (0, .32, -.5), [(0, 0, -2.2)], "turret", "barrel"))
vehicle("type96", (6.9, 2.5, 2.8), 2.2, gun("ring", (.45, 2.08, -.7), (0, .34, 0), [(0, 0, -.8)]))
vehicle("humvee", (4.8, 2.3, 2.6), 1.65, gun("ring", (0, 1.86, .25), (0, .4, -.15), [(0, 0, -1.2)]))
vehicle("mrap", (6.2, 2.6, 3.4), 2.5, gun("ring", (0, 2.72, .7), (0, .42, 0), [(0, 0, -1.25)]))
vehicle("technical", (5.3, 2.0, 2.5), 1.5, gun("mount", (0, 1.0, 1.55), (0, .98, 0), [(0, 0, -1.55)], "mount"))
vehicle("rocket_technical", (5.4, 2.0, 2.6), 1.5, gun(
    "mount", (0, 1.05, 1.55), (0, .7, 0),
    [(x, y, -.75) for y in (.2, 0, -.2) for x in (-.3, -.1, .1, .3)], "mount", "pod"))
vehicle("himars", (7.0, 2.5, 3.2), 2.3, gun(
    "turntable", (0, 1.5, 1.75), (0, .5, .9),
    [(x, y, -2.95) for y in (.74, .26) for x in (-.68, 0, .68)], "turntable", "pod"))
vehicle("caesar", (10.0, 2.8, 3.7), 2.2, gun("mount", (0, 1.5, 2.4), (0, 1.65, 0), [(0, 0, -8.0)], "mount", "barrel"))
vehicle("pantsir", (8.6, 3.0, 4.4), 2.4, gun(
    "turret", (0, 1.65, 1.6), (0, .95, 0),
    [(-.93, .06, -2.35), (.93, .06, -2.35), (-.93, -.14, -2.35), (.93, -.14, -2.35)], "turret", "guns"))
vehicle("sam_truck", (8.8, 3.0, 4.0), 2.3, gun(
    "turntable", (0, 1.55, 1.9), (0, .65, 1.1),
    [(x, y, -3.05) for y in (1.2, .34) for x in (-.55, .55)], "turntable", "pods"))
vehicle("buggy", (4.2, 2.1, 2.1), 1.1, gun("ring", (0, 1.66, .15), (0, .22, 0), [(0, 0, -1.0)]))
vehicle("recon_bike", (2.2, .9, 1.3), .95, [P("hull")])
