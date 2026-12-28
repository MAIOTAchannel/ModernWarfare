"""モデル定義 → リソースパック / 三面図 / プレビュー / 寸法検査。
使い方: python tools/build.py [--sheets] [--no-preview] [id ...]
 --sheets : 三面図(blueprints/<id>.png)だけ作る(BLUEPRINTS が必要。モデル本体より先に実行)
"""
import functools
import hashlib
import importlib
import json
import re
import shutil
import sys
import zipfile
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
from contract import S, V                                                    # noqa: E402
from mwkit import FACES, MC, NS, PACK, ROOT, Model, bake, fit_scale, rot_zyx, write_json  # noqa: E402

A = PACK / "assets" / NS
ALL = {**V, **S}
CONTEXTS = ("thirdperson_righthand", "firstperson_righthand", "gui", "ground")


def _gun_classes():
    from gun_table import GUNS
    out = {i: g["cls"] for i, g in GUNS.items()}
    for line in (ROOT / "src" / "main" / "resources" / "items.yml").read_text(encoding="utf-8").splitlines():
        i, c = re.match(r"(\w+):", line), re.search(r"class:\s*(\w+)", line)
        if i and c:
            out[i[1]] = c[1]
    return out


GUN_CLASS = _gun_classes()
from models.attachments import SLOT as PART_SLOT                             # noqa: E402


def load():
    bp, build = {}, {}
    for f in sorted((ROOT / "tools" / "models").glob("[a-z]*.py")):
        mod = importlib.import_module(f"models.{f.stem}")
        bp.update(getattr(mod, "BLUEPRINTS", {}))
        build.update(getattr(mod, "BUILD", {}))
    return bp, build


def font(sz):
    for n in ("meiryo.ttc", "YuGothM.ttc", "arial.ttf", "DejaVuSans.ttf"):      # 最後は Linux(GitHub Actions)用。英字の形と位置が meiryo に近い
        try:
            return ImageFont.truetype(n, sz)
        except OSError:
            pass
    return ImageFont.load_default()


# ------------------------------------------------------------ 三面図
VIEWS = (("正面図 FRONT", 0, 1, -1, -1), ("側面図 SIDE (左が前)", 2, 1, 1, -1), ("上面図 TOP (上が前)", 0, 2, 1, 1))


def sheet(id, masses):
    L, W, H = ALL[id]["dims"]
    pts = np.array([m[1:4] for m in masses] + [m[4:7] for m in masses], float)
    lo, hi = pts.min(0), pts.max(0)
    got = (hi - lo)[[2, 0, 1]]
    bad = [f"{n}: 図 {g:.2f} / 契約 {c:.2f}" for n, g, c in zip(("全長", "全幅", "全高"), got, (L, W, H)) if abs(g - c) > .04 * c + .005]
    im = Image.new("RGB", (1200, 900), (18, 44, 82))
    d = ImageDraw.Draw(im)
    f, fb = font(14), font(24)
    sc = min(1040 / (W + L), 640 / (H + L))
    x0, y0 = 70, 110
    cols = [(150, 200, 255), (255, 220, 140), (170, 255, 190), (255, 170, 170), (220, 180, 255), (160, 240, 240)]
    d.text((30, 24), f"{id}  三面図   全長 {L} m / 全幅 {W} m / 全高 {H} m", font=fb, fill="white")
    origins = ((x0, y0), (x0 + W * sc + 80, y0), (x0, y0 + H * sc + 90))
    for (title, ax, ay, sx, sy), (ox, oy) in zip(VIEWS, origins):
        a = sorted((lo[ax] * sx, hi[ax] * sx))
        b = sorted((lo[ay] * sy, hi[ay] * sy))
        d.text((ox, oy - 24), title, font=f, fill="white")
        for i, m in enumerate(masses):
            xs = sorted((m[1 + ax] * sx, m[4 + ax] * sx))
            ys = sorted((m[1 + ay] * sy, m[4 + ay] * sy))
            d.rectangle((ox + (xs[0] - a[0]) * sc, oy + (ys[0] - b[0]) * sc, ox + (xs[1] - a[0]) * sc, oy + (ys[1] - b[0]) * sc),
                        outline=cols[i % 6], width=2)
        w, h = (a[1] - a[0]) * sc, (b[1] - b[0]) * sc
        d.line((ox, oy + h + 10, ox + w, oy + h + 10), fill="white")
        d.text((ox + w / 2 - 20, oy + h + 12), f"{a[1] - a[0]:.2f} m", font=f, fill="white")
        d.line((ox - 10, oy, ox - 10, oy + h), fill="white")
        d.text((ox - 60, oy + h / 2 - 8), f"{b[1] - b[0]:.2f}", font=f, fill="white")
    for i, m in enumerate(masses):
        d.text((x0 + W * sc + 100 + (i % 2) * 260, y0 + H * sc + 100 + (i // 2) * 20), f"■ {m[0]}", font=f, fill=cols[i % 6])
    p = ROOT / "blueprints" / f"{id}.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)
    return bad


# ------------------------------------------------------------ プレビュー(書き出した JSON/PNG を読む)
def quads(path):
    j = json.loads(path.read_text(encoding="utf-8"))
    tex = {k: np.array(Image.open(PACK / "assets" / v.split(":")[0] / "textures" / (v.split(":")[1] + ".png")).convert("RGB"))
           for k, v in j["textures"].items() if k != "particle"}
    inv = {v: k for k, v in MC.items()}
    for e in j["elements"]:
        lo, hi = np.array(e["from"]), np.array(e["to"])
        r = e.get("rotation")
        R = rot_zyx(*(r.get(a, 0) for a in "xyz")) if r else np.eye(3)
        o = np.array(r["origin"]) if r else np.zeros(3)
        for name, fc in e["faces"].items():
            n, U, Vv = (np.array(v, float) for v in FACES[inv[name]])
            s, c = hi - lo, (lo + hi) / 2
            c = c + n * s / 2
            yield (R @ (c - o) + o - 8, R @ (U * s), R @ (Vv * s), R @ n, fc["uv"], tex[fc["texture"][1:]])


def render(qs, M, size, scale=None, bg=(200, 206, 212)):
    """M: 視点回転(列=世界→視点)。視点 +Z が手前"""
    P, C, Zs = [], [], []
    ext = np.array([[M @ (c + u * a / 2 + v * b / 2)] for c, u, v, *_ in qs for a in (-1, 1) for b in (-1, 1)])[:, 0]
    lo, hi = ext.min(0), ext.max(0)
    sc = scale or size * .9 / max((hi - lo)[:2])
    mid = (lo + hi) / 2
    light = np.array([.35, .8, .5])
    light /= np.linalg.norm(light)
    for c, u, v, n, uv, t in qs:
        vn = M @ n
        if vn[2] <= 1e-4:
            continue
        nu, nv = (max(2, int(np.linalg.norm(q) * sc * 1.5) + 1) for q in (u, v))
        a, b = np.meshgrid((np.arange(nu) + .5) / nu, (np.arange(nv) + .5) / nv)
        p = c + (a - .5)[..., None] * u + (b - .5)[..., None] * v
        p = (p.reshape(-1, 3) @ M.T - mid) * sc
        S_ = t.shape[0] / 16
        tx = np.clip(((uv[0] + (uv[2] - uv[0]) * a) * S_).astype(int), 0, t.shape[1] - 1)
        ty = np.clip(((uv[1] + (uv[3] - uv[1]) * b) * S_).astype(int), 0, t.shape[0] - 1)
        P.append(p)
        C.append(t[ty, tx].reshape(-1, 3) * (.62 + .45 * max(0, float(vn @ light))))
    P, C = np.concatenate(P), np.concatenate(C)
    x, y = (P[:, 0] + size / 2).astype(int), (size / 2 - P[:, 1]).astype(int)
    k = (x >= 0) & (x < size) & (y >= 0) & (y < size)
    x, y, z, C = x[k], y[k], P[k, 2], C[k]
    o = np.argsort(z, kind="stable")
    im = np.ones((size, size, 3)) * bg
    im[y[o], x[o]] = C[o]
    return Image.fromarray(np.clip(im, 0, 255).astype(np.uint8)), sc


def ry(a):
    return rot_zyx(0, a, 0)


def rx(a):
    return rot_zyx(a, 0, 0)


def preview(id):
    qs = list(quads(A / "models" / "item" / f"{id}.json"))
    n = 460
    im = Image.new("RGB", (n * 3, n * 2), "white")
    # 斜め前 / 斜め後 / 正面 / 側面(左が前) / 上面(上が前) / 下から
    for i, M in enumerate((rx(24) @ ry(145), rx(24) @ ry(-40), ry(180), ry(90), rx(90), rx(-30) @ ry(145))):
        im.paste(render(qs, M, n)[0], (n * (i % 3), n * (i // 3)))
    p = ROOT / "build" / "preview" / f"{id}.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)


# ------------------------------------------------------------ 書き出し
def euler_xyz(M):
    """item display の回転(rotationXYZ = Rx*Ry*Rz)へ分解"""
    b = float(np.arcsin(np.clip(M[0, 2], -1, 1)))
    if abs(M[0, 2]) < .9999:
        a, c = np.arctan2(-M[1, 2], M[2, 2]), np.arctan2(-M[0, 1], M[0, 0])
    else:
        a, c = np.arctan2(M[2, 1], M[1, 1]), 0
    return [round(float(np.degrees(v)), 3) for v in (a, b, c)]


def tr(rot, t=(0, 0, 0), s=1.0):
    assert s <= 4.0001, f"display scale {s}"
    return {"rotation": rot, "translation": [round(float(max(-80, min(80, v))), 3) for v in t], "scale": [round(float(s), 4)] * 3}


def fitted(m, k, M, px):
    c = np.concatenate([b.corners() for b in m.boxes]) * k @ M.T
    lo, hi = c.min(0), c.max(0)
    s = min(4, px / max((hi - lo)[:2]))
    t = -(lo + hi) / 2 * s
    return tr(euler_xyz(M), (t[0], t[1], 0), s)


# 一人称の銃。目の位置を原点(m)とした握把の場所で決める。銃床は目より後ろに来て画面に入らない
VIEW = 1.12                                                          # 一人称での拡大率
ARM = np.array((.56, -.52, -.72))                                    # クライアントが手の物を置く位置
RAIL_EYE = .125                                                      # 覗いたときの目から照準器までの距離
STEADY = 8                                                           # 構えた銃を、目を中心にこの倍率で大きく・遠くへ置く


def view(at, rot, hs):
    return tr(list(rot), (np.array(at) - ARM) * 16, hs)


def aim_view(spec, hs, optic=None, h=0.0):
    """照準線を画面の中心に合わせる。optic=取付点 [y, z], h=照準器の中心の高さ。
    クライアントは歩くと手の物を最大 0.1 ブロックほど揺らす。目のすぐ前の照準器では大きなずれになるので、
    見た目が変わらないよう目を中心に拡大して遠ざけ、揺れの見える角度を 1/倍率 にする"""
    if optic:
        at = (0, -(optic[0] + h) * VIEW, -RAIL_EYE - optic[1] * VIEW)
    else:
        at = (0, -spec["sight"] * VIEW, -.36 if max(spec["dims"]) < .4 else spec.get("eye", -.20))
    # 1.21.11 用の display は 4 倍・5 ブロックまで。銃口の部品がその先へ出ない倍率にする
    q = min(STEADY, 3.9 / hs, 5.3 / (abs(at[2]) + spec["muzzle"] * VIEW))
    return view(np.array(at) * q, (0, 0, 0), hs * q)


def displays(id, spec, m, k):
    kind = spec["kind"]
    s = 16 / k                                                       # 1m = 1ブロック
    if kind == "gun":
        gui = rx(8) @ rot_zyx(0, 0, -32) @ ry(76)
        small, hs = max(spec["dims"]) < .4, s * VIEW
        hip = view((.15, -.150, -.40), (1, 4, 0), hs) if small else view((.165, -.185, -.27), (1, 2.5, 0), hs)
        base = {"thirdperson_righthand": tr([72, 0, 0], (0, .6, .4), s * .95), "firstperson_righthand": hip}
        return base, {**base, "firstperson_righthand": aim_view(spec, hs)}, gui
    if kind == "head":
        return {"head": tr([0, 0, 0], (0, 0, 0), 25.6 / k), "thirdperson_righthand": tr([72, 0, 0], (0, 3, 0), s * .6),
                "firstperson_righthand": tr([0, 150, 0], (0, 3, -2), s * .6)}, None, rx(20) @ ry(150)
    size = max(spec["dims"])
    hand = min(1.0, .42 / size) if kind in ("vehicle", "projectile", "placed", "wear", "ammo", "tool", "attach") else 1.25
    if kind == "melee":
        hand = 1.3
    gui = rx(25) @ ry(145) if kind != "melee" else rot_zyx(0, 0, -40) @ ry(80)
    if kind in ("wear", "tool", "attach"):
        gui = rx(15) @ ry(158)
    return {"thirdperson_righthand": tr([72, 0, 0], (0, 2, 0), min(4, s * hand)),
            "firstperson_righthand": tr([0, 12, 0], (-1, 3.4, -1), min(4, s * hand))}, None, gui


# ------------------------------------------------------------ 銃の姿勢と部品
def mat4(d):
    """display 変換 → 行列(ItemTransform.apply と同じ順)"""
    a, b, c = d["rotation"]
    M, C = np.eye(4), np.eye(4)
    M[:3, :3] = rx(a) @ ry(b) @ rot_zyx(0, 0, c) * d["scale"][0]
    M[:3, 3] = np.array(d["translation"]) / 16
    C[:3, 3] = -.5
    return M @ C


def local(base, pose, dy=0.0):
    """base の表示を pose の表示に変える、モデル空間側の変換。dy=先に縦へずらす量"""
    T = np.linalg.inv(mat4(base)) @ mat4(pose)
    T[:3, 3] += T[:3, :3] @ np.array([0, dy, 0])
    s = np.cbrt(np.linalg.det(T[:3, :3]))
    R = T[:3, :3] / s
    w = np.sqrt(max(0, 1 + R[0, 0] + R[1, 1] + R[2, 2])) / 2
    assert w > .05, "回転が大きすぎる"
    q = [(R[2, 1] - R[1, 2]) / 4 / w, (R[0, 2] - R[2, 0]) / 4 / w, (R[1, 0] - R[0, 1]) / 4 / w, w]
    return {"translation": [round(float(v), 5) for v in T[:3, 3]], "left_rotation": [round(float(v), 6) for v in q],
            "scale": [round(float(s), 5)] * 3, "right_rotation": [0, 0, 0, 1]}


def left_hand(m, spec):
    """左手を添える点 [x, y, z]。下部の取付点があればそこ、無ければ銃身の下面を探す"""
    if max(spec["dims"]) < .4:
        return (-.004, -.045, .0)
    u = spec.get("mounts", {}).get("under")
    z = u[1] if u else -spec["muzzle"] * .5
    ys = [c[:, 1].min() for c in (b.corners() for b in m.boxes) if c[:, 2].min() <= z <= c[:, 2].max() and c[:, 0].min() < .012 and c[:, 0].max() > -.012]
    return (0, u[0] if u else min(ys, default=0), z)


IDENT = {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}


@functools.lru_cache(None)
def part_classes():
    """attachments.yml: 部品 → 付けられる分類(空=すべて)"""
    out = {}
    for line in (ROOT / "src" / "main" / "resources" / "attachments.yml").read_text(encoding="utf-8").splitlines():
        i = re.match(r"(\w+):", line)
        if i:
            c = re.search(r"classes:\s*\[([^\]]*)\]", line)
            out[i[1]] = {v.strip() for v in c[1].split(",")} if c else set()
    return out


@functools.lru_cache(None)
def slot_scale(slot):
    """同じ取付位置の部品は同じ縮尺で書き出す。銃の側の変換が部品によらず1つで済む"""
    from models.attachments import BUILD as PARTS, SLOT
    return min(fit_scale(PARTS[n]()) for n, (sl, _) in SLOT.items() if sl == slot)


def model_json(els, tex, disp=None):
    j = {"gui_light": "side", "textures": {**tex, "particle": next(iter(tex.values()))}, "elements": els}
    if disp:
        j["display"] = disp
    return j


NEAR = .05                                                           # クライアントが描かない、目の前の距離


def cleared(elements, k, eye, q):
    """目の前すぎて描かれなかった部分(元の照門など)を除いた要素。aim_view が q 倍に遠ざけると見えてしまうため。
    eye=(0, y, z) は銃の座標での目の位置。変わらなければ None"""
    out, changed = [], False
    for e in elements:
        lo, hi = (np.array(e[c], float) for c in ("from", "to"))
        g = np.stack(np.meshgrid(*[np.linspace(a, b, 6) for a, b in zip(lo, hi)], indexing="ij"), -1).reshape(-1, 3)
        p = ((g - 8) / k - eye) * VIEW
        d = -p[:, 2]
        seen = (d > NEAR / q) & (d < NEAR) & (abs(p[:, 1]) < d * .8) & (abs(p[:, 0]) < d * 1.5)
        if not seen.any():
            out.append(e)
            continue
        changed = True
        cut = (eye[2] - NEAR / VIEW) * k + 8                          # これより手前(+z)は描かれない
        if lo[2] < cut - .01:
            e = json.loads(json.dumps(e))
            e["to"][2] = round(float(min(hi[2], cut)), 4)
            out.append(e)
    return out if changed else None


def gun_item(id, spec, k, disp, ads, m, shape):
    """腰だめ/構え/ダッシュ と 部品(照準器・銃口・下部・側面)を custom_model_data で切り替える。
    部品と両手のモデルは全部の銃で共用し(表示の変換を持たない)、銃ごとの違いはここの transformation だけで表す"""
    from models.arms import BUILD_ARMS
    from models.attachments import SLOT
    cls = GUN_CLASS.get(id, "")
    can = part_classes()
    model = lambda n, t=None: {"type": "minecraft:model", "model": f"{NS}:item/{n}", **({"transformation": t} if t else {})}   # noqa: E731

    def place(at, q):
        return {"translation": [round(float(c * k / 16 + .5 - .5 * q), 5) for c in at], "left_rotation": [0, 0, 0, 1], "scale": [round(q, 5)] * 3, "right_rotation": [0, 0, 0, 1]}

    arms = [model(n, place(at, k / fit_scale(BUILD_ARMS[n]()))) for n, at in (("hand_r", (0, 0, 0)), ("hand_l", left_hand(m, spec)))]
    mounts = {a: v for a, v in spec.get("mounts", {}).items() if v}

    def parts(height=None):
        """height を渡すと、その高さで覗く照準器だけを入れる"""
        out = []
        for i, slot in enumerate(("optic", "muzzle", "under", "side")):
            if slot not in mounts:
                continue
            names = [n for n, (sl, h) in SLOT.items() if sl == slot and (not can.get(n) or cls in can[n]) and (slot != "optic" or height is None or h == height)]
            if names:
                at = ([0] + list(mounts[slot])) if len(mounts[slot]) == 2 else mounts[slot]
                out.append({"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": i, "transformation": place(at, k / slot_scale(slot)),
                            "cases": [{"when": n, "model": model(f"fit/{n}")} for n in names], "fallback": {"type": "minecraft:empty"}})
        return out

    def near(name, d, height=0.0):
        """構えた姿勢 d で使う銃のモデル。目の前の部分を除く必要があれば作る"""
        q = d["scale"][0] / hs
        eye = np.array((0, spec["mounts"]["optic"][0] + height, RAIL_EYE / VIEW + spec["mounts"]["optic"][1]) if height else
                       (0, spec["sight"], (.36 if max(spec["dims"]) < .4 else -spec.get("eye", -.20)) / VIEW))
        els = cleared(shape[0], k, eye, q)
        if els is None:
            return id
        write_json(A / "models" / "item" / name / f"{id}.json", model_json(els, *shape[1:]))
        return f"{name}/{id}"

    def pose(ctx, d=None, hands=False, height=None, body=None):
        """d=この姿勢の表示変換(無ければ ctx の既定) body=銃のモデル(無ければ id)"""
        kids = parts(height) + (arms if hands else [])
        gun = model(body or id, local(disp[ctx], d) if d else None)
        if not kids:
            return gun
        return {"type": "minecraft:composite", "models": [gun, {"type": "minecraft:composite", "models": kids, "transformation": local(IDENT, d or disp[ctx])}]}

    fp, tp = "firstperson_righthand", "thirdperson_righthand"
    small, hs = max(spec["dims"]) < .4, disp[fp]["scale"][0]
    run = view((.17, -.21, -.34), (28, 24, 6), hs) if small else view((.20, -.235, -.25), (16, 38, 14), hs)
    run3 = tr([72, 0, 58] if not small else [50, 0, 20], (0, 1.2, -.4), disp[tp]["scale"][0])
    aim = pose(fp, ads[fp], True, 0, near("aim", ads[fp]))
    if "optic" in mounts:
        cases = []
        for h in sorted({h for sl, h in SLOT.values() if h}):           # 覗く高さが同じ照準器は1つの姿勢にまとめる
            names = [n for n, (sl, v) in SLOT.items() if v == h and (not can.get(n) or cls in can[n])]
            if names:
                d = aim_view(spec, hs, mounts["optic"], h)
                cases.append({"when": names, "model": pose(fp, d, True, h, near(f"aim{round(h * 1000)}", d, h))})
        aim = {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0, "fallback": aim, "cases": cases}
    flag = lambda i, a, b: {"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": i, "on_true": a, "on_false": b}     # noqa: E731
    return {"type": "minecraft:select", "property": "minecraft:display_context", "fallback": model(id), "cases": [
        # 旗: 0=構え 1=ダッシュ 2=スコープを覗いている(銃は描かない)
        {"when": fp, "model": flag(2, {"type": "minecraft:empty"}, flag(0, aim, flag(1, pose(fp, run, True), pose(fp, None, True))))},
        {"when": tp, "model": flag(1, pose(tp, run3), pose(tp))},
        {"when": "gui", "model": pose("gui")}, {"when": "ground", "model": pose("ground")}]}


def export_one(args):
    id, do_preview = args
    _, build = load()
    spec, res = ALL[id], build[id]()
    multi = spec["kind"] == "vehicle"
    info = {"kind": spec["kind"], "dims": spec["dims"]}
    whole, elements, textures = Model(), [], {}
    if multi:
        names = [p["name"] for p in spec["parts"]]
        assert set(names) == set(res), f"{id}: パーツ不一致 契約={names} 実装={list(res)}"
        piv = {}
        for p in spec["parts"]:
            piv[p["name"]] = np.array(p["pivot"], float) + (piv[p["parent"]] if "parent" in p else 0)
            whole.add(res[p["name"]], piv[p["name"]])
    else:
        whole = res
    lo, hi = whole.bounds()
    center = (lo + hi) / 2 if multi else np.zeros(3)
    K = fit_scale(whole, center)
    big = max(spec["dims"])
    dens = {"gun": 150, "melee": 220, "throwable": 300, "head": 90, "wear": 90, "tool": 130, "ammo": 200, "attach": 320}.get(spec["kind"], min(90, 200 / big))

    def save_tex(img, name):
        p = A / "textures" / "item" / f"{name}.png"
        p.parent.mkdir(parents=True, exist_ok=True)
        img.save(p, optimize=True)
        return f"{NS}:item/{name}"

    count = 0
    if multi:
        info.update(group=spec["group"], seat=spec["seat"], parts=[])
        for i, p in enumerate(spec["parts"]):
            m, n = res[p["name"]], f"{id}_{p['name']}"
            k = fit_scale(m)
            els, img = bake(m, n, k, dens, 512 if p["role"] == "body" and big > 3 else 256)
            t = save_tex(img, n)
            write_json(A / "models" / "item" / "part" / f"{n}.json", model_json(els, {"0": t}))
            write_json(A / "items" / "part" / f"{n}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/part/{n}"}})
            info["parts"].append({**p, "model": f"part/{n}", "scale": round(16 / k, 6)})
            # アイコン用に同じ要素を車体座標へ移す(テクスチャは共用)
            off, q = (piv[p["name"]] - center) * K + 8, K / k
            for e in els:
                e = json.loads(json.dumps(e))
                for key in ("from", "to"):
                    e[key] = [round((v - 8) * q + o, 4) for v, o in zip(e[key], off)]
                if "rotation" in e:
                    e["rotation"]["origin"] = [round((v - 8) * q + o, 4) for v, o in zip(e["rotation"]["origin"], off)]
                for f in e["faces"].values():
                    f["texture"] = f"#{i}"
                elements.append(e)
            textures[str(i)] = t
            count += len(els)
        k = K
    else:
        k = K = slot_scale(PART_SLOT[id][0]) if id in PART_SLOT else K
        els, img = bake(whole, id, k, dens, 256)
        elements, textures, count = els, {"0": save_tex(img, id)}, len(els)
        info["scale"] = round(16 / k, 6)
    if multi:
        shifted = Model()
        shifted.add(whole, -center)
    else:
        shifted = whole
    disp, ads, gui = displays(id, spec, shifted, k)
    for d in (disp, ads):
        if d:
            d["gui"] = fitted(shifted, k, gui, 15.4)
            d["ground"] = tr([0, 0, 0], (0, 3, 0), min(4, 16 / k * min(1, .7 / big)))
            d["fixed"] = fitted(shifted, k, ry(90) if spec["kind"] in ("gun", "melee") else ry(180), 15)
    write_json(A / "models" / "item" / f"{id}.json", model_json(elements, textures, disp))
    if id in PART_SLOT:                                              # 銃に付けて描く時に使う、表示の変換が無い写し
        write_json(A / "models" / "item" / "fit" / f"{id}.json", {"parent": f"{NS}:item/{id}", "display": {c: IDENT for c in CONTEXTS}})
    item = {"model": {"type": "minecraft:model", "model": f"{NS}:item/{id}"}, "hand_animation_on_swap": False}
    if ads:
        item["model"] = gun_item(id, spec, k, disp, ads, whole, (elements, textures, disp))
        info["mounts"] = {a: v for a, v in spec.get("mounts", {}).items() if v}
        info["muzzle"], info["sight"] = spec["muzzle"], spec["sight"]
    write_json(A / "items" / f"{id}.json", item)
    got = (hi - lo)[[2, 0, 1]]
    warn = [f"{n} 実測 {g:.3f} / 契約 {c:.3f}" for n, g, c in zip(("全長", "全幅", "全高"), got, spec["dims"]) if abs(g - c) > .08 * c + .004]
    if multi and abs(lo[1]) > .06 and id not in ():
        warn.append(f"底面が y={lo[1]:.2f} (0 であるべき)")
    for e in elements:
        if min(e["from"] + e["to"]) < -16 or max(e["from"] + e["to"]) > 32:
            warn.append("要素が -16..32 を超過")
            break
    if do_preview:
        preview(id)
    return id, info, count, warn


def export_arms():
    """銃の item 定義から参照する両手のモデル"""
    from models.arms import BUILD_ARMS
    for n, fn in BUILD_ARMS.items():
        m = fn()
        els, img = bake(m, n, fit_scale(m), 260, 256)
        p = A / "textures" / "item" / f"{n}.png"
        p.parent.mkdir(parents=True, exist_ok=True)
        img.save(p, optimize=True)
        write_json(A / "models" / "item" / f"{n}.json", {"gui_light": "side", "textures": {"0": f"{NS}:item/{n}", "particle": f"{NS}:item/{n}"}, "elements": els})


def finalize(infos):
    """パック共通ファイル・models.json・zip。"""
    p = ROOT / "src" / "main" / "resources" / "models.json"
    old = json.loads(p.read_text(encoding="utf-8")) if p.exists() else {}
    old.update(infos)
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps({k: old[k] for k in ALL if k in old}, ensure_ascii=False, indent=1), encoding="utf-8")
    # 形式の番号: 1.21.11=75 / 26.1=84 / 26.2=88 / 26.3=97 / 26.4=104。最大は、確かめた一番新しい版(26.4.1)に合わせる
    (PACK / "pack.mcmeta").write_text(json.dumps({
        "pack": {"description": "ModernWarfare - 1.21.11 - 26.4", "min_format": 75, "max_format": 104},
        "overlays": {"entries": [{"directory": "mc1_21_11", "min_format": 75, "max_format": 83}]}}, ensure_ascii=False, indent=2), encoding="utf-8")
    importlib.import_module("legacy").build()
    try:
        importlib.import_module("extras").build()
    except ModuleNotFoundError:
        print("(extras.py 未作成: 防具レイヤー・HUD は省略)")
    importlib.import_module("soldiers").build()
    importlib.import_module("sounds").build()
    hud = A / "font" / "hud.json"          # プラグインは通常の文字列で送るため、既定フォントへ追加合成する
    if hud.exists():
        write_json(PACK / "assets" / "minecraft" / "font" / "default.json", json.loads(hud.read_text(encoding="utf-8")))
    out = ROOT / "src" / "main" / "resources" / "ModernWarfare-ResourcePack.zip"
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        for f in sorted(PACK.rglob("*")):
            if f.is_file():
                zi = zipfile.ZipInfo(f.relative_to(PACK).as_posix(), (2026, 1, 1, 0, 0, 0))   # 内容が同じなら同じハッシュ
                zi.compress_type = zipfile.ZIP_DEFLATED
                z.writestr(zi, f.read_bytes())
    print(f"pack: {out.stat().st_size // 1024} KB sha1={hashlib.sha1(out.read_bytes()).hexdigest()}")


def main():
    args = sys.argv[1:]
    ids = [a for a in args if not a.startswith("--")]
    bp, build = load()
    if "--sheets" in args:
        for id in ids or [i for i in ALL if i in bp]:
            bad = sheet(id, bp[id])
            print(f"{id}: 三面図 " + ("OK" if not bad else "寸法不一致 " + ", ".join(bad)))
        return
    unknown = [i for i in ids if i not in ALL]
    assert not unknown, f"契約に無い ID: {unknown}"
    todo = ids or [i for i in ALL if i in build]
    missing = [i for i in ALL if i not in build]
    nosheet = [i for i in todo if not (ROOT / "blueprints" / f"{i}.png").exists()]
    export_arms()
    if not ids:
        shutil.rmtree(A / "models" / "item" / "gun", ignore_errors=True)       # 以前の版が書いた、銃×部品ごとの写し
    infos, ng = {}, 0
    with ProcessPoolExecutor(max_workers=min(8, len(todo))) as ex:
        for id, info, n, warn in ex.map(export_one, [(i, "--no-preview" not in args) for i in todo]):
            infos[id] = info
            ng += bool(warn)
            print(f"{id}: 要素 {n}" + ("" if not warn else "  !! " + " / ".join(warn)))
    if nosheet:
        print("三面図が無い:", nosheet)
    if not ids:
        if missing:
            print("未実装:", missing)
        finalize(infos)
    print(f"{len(todo)} 件, 警告 {ng} 件")


if __name__ == "__main__":
    main()
