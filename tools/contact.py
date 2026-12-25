"""書き出した display 変換を適用して一覧画像を作る: build/preview/_icons.png, _hands.png(腰だめ/ADS/三人称)"""
import json
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build import A, ALL, ROOT, font, quads, render, rx, ry   # noqa: E402
from mwkit import rot_zyx                                       # noqa: E402


def rz(a):
    return rot_zyx(0, 0, a)


def disp(id, ctx, ads=False):
    d = json.loads((A / "models/item" / f"{id}.json").read_text(encoding="utf-8"))["display"][ctx]
    a, b, c = d["rotation"]
    return rx(a) @ ry(b) @ rz(c), np.array(d["translation"]), d["scale"][0]


def trans(t):
    """item 定義の transformation → 4x4"""
    M = np.eye(4)
    if t:
        x, y, z, w = t["left_rotation"]
        R = np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)], [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                      [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])
        M[:3, :3], M[:3, 3] = R * t["scale"][0], t["translation"]
    return M


def resolve(node, ctx, flags, strings, T):
    """item 定義をたどり、描く (モデル, 変換) を返す"""
    k = node["type"].split(":")[1]
    if k == "empty":
        return []
    if k == "select":
        T = T @ trans(node.get("transformation"))
        v = ctx if node["property"].endswith("display_context") else strings[node["index"]]
        for c in node["cases"]:
            if v == c["when"] or isinstance(c["when"], list) and v in c["when"]:
                return resolve(c["model"], ctx, flags, strings, T)
        return resolve(node["fallback"], ctx, flags, strings, T)
    if k == "condition":
        return resolve(node["on_true" if flags[node["index"]] else "on_false"], ctx, flags, strings, T)
    T = T @ trans(node.get("transformation"))
    if k == "composite":
        return [r for m in node["models"] for r in resolve(m, ctx, flags, strings, T)]
    return [(node["model"].split(":item/")[1], T)]


def item_quads(id, ctx, pose=0, parts=("", "", "", "")):
    """手に持った状態の面(display 適用後、px)"""
    C = np.eye(4)
    C[:3, 3] = -.5
    for n, T in resolve(json.loads((A / "items" / f"{id}.json").read_text(encoding="utf-8"))["model"], ctx, (pose == 1, pose == 2, pose == 3), parts, np.eye(4)):
        f = A / "models/item" / f"{n}.json"
        j = json.loads(f.read_text(encoding="utf-8"))
        par, D = j.get("parent"), np.eye(4)
        if ctx in j.get("display", {}):                                 # 表示の変換はモデルごとに自分の物を使う
            M, t, s = disp(n, ctx)
            D[:3, :3], D[:3, 3] = M * s, t / 16
        if par:
            f = A / "models/item" / f"{par.split(':item/')[1]}.json"
        X = D @ C @ T
        L = X[:3, :3]
        q = np.cbrt(np.linalg.det(L))
        for c, u, v, nn, uv, tex in quads(f):
            yield (L @ (c / 16 + .5) + X[:3, 3]) * 16, L @ u, L @ v, L @ nn / q, uv, tex


def icon(id):
    M, t, s = disp(id, "gui")
    qs = list(quads(A / "models/item" / f"{id}.json"))
    return id, render(qs, M, 150)[0]


def first(id, pose, W=420, H=236, parts=("", "", "", "")):
    """一人称: applyItemArmTransform (0.56,-0.52,-0.72) → display。FOV 70"""
    base = np.array([.56, -.52, -.72]) * 16
    f = H / 2 / np.tan(np.radians(35))
    im, zb = np.ones((H, W, 3)) * (170, 196, 224), np.full((H, W), -1e9)
    for c, u, v, n, uv, tex in item_quads(id, "firstperson_righthand", int(pose), parts):
        c = c + base
        if n @ c >= 0:
            continue
        d = max(1, abs(c[2]))
        nu, nv = (min(400, int(np.linalg.norm(q) * f / d * 2) + 2) for q in (u, v))
        a, b = np.meshgrid((np.arange(nu) + .5) / nu, (np.arange(nv) + .5) / nv)
        p = (c + (a - .5)[..., None] * u + (b - .5)[..., None] * v).reshape(-1, 3)
        S = tex.shape[0] / 16
        col = tex[np.clip((uv[1] + (uv[3] - uv[1]) * b) * S, 0, tex.shape[0] - 1).astype(int), np.clip((uv[0] + (uv[2] - uv[0]) * a) * S, 0, tex.shape[1] - 1).astype(int)].reshape(-1, 3) * (.65 + .35 * max(0, n[1]))
        k = p[:, 2] < -.8
        p, col = p[k], col[k]
        x, y = (W / 2 - p[:, 0] / p[:, 2] * f).astype(int), (H / 2 + p[:, 1] / p[:, 2] * f).astype(int)
        k = (x >= 0) & (x < W) & (y >= 0) & (y < H)
        x, y, z, col = x[k], y[k], p[k, 2], col[k]
        o = np.argsort(z)
        x, y, z, col = x[o], y[o], z[o], col[o]
        m = z > zb[y, x]
        im[y[m], x[m]], zb[y[m], x[m]] = col[m], z[m]
    im[H // 2, W // 2 - 4:W // 2 + 5] = im[H // 2 - 4:H // 2 + 5, W // 2] = (255, 0, 0)
    return Image.fromarray(im.clip(0, 255).astype(np.uint8))


def third(id, n=236, pose=0, parts=("", "", "", "")):
    """三人称: 右腕(18度前へ上げた状態)に持たせ、右横から見る。座標は px、上=+Y 前=-Z"""
    arm = rx(18)                                     # 手先が前へ
    H = arm @ rx(-90)                                # 腕の座標系(ItemInHandLayer)を上=+Y に直したもの
    qs = []
    hand = np.array([0, 22, 0]) + arm @ np.array([0, -10, -2])
    for c, u, v, nn, uv, tex in item_quads(id, "thirdperson_righthand", pose, parts):
        qs.append((H @ c * .9375 + hand, H @ u, H @ v, H @ nn, uv, tex))
    skin = np.ones((16, 16, 3)) * (96, 130, 176)
    for lo, hi, R, o in (((-14, 24, -4), (-6, 32, 4), np.eye(3), 0), ((-12, 12, -2), (-4, 24, 2), np.eye(3), 0), ((-12, 0, -2), (-4, 12, 2), np.eye(3), 0),
                         ((-2, 12, -2), (2, 24, 2), arm, np.array([0, 22, 0]))):
        lo, hi = np.array(lo, float), np.array(hi, float)
        for ax in range(3):
            for sg in (-1, 1):
                N = np.eye(3)[ax] * sg
                U, V = np.eye(3)[(ax + 1) % 3], np.eye(3)[(ax + 2) % 3]
                c = (lo + hi) / 2 + N * (hi - lo) / 2
                qs.append((R @ (c - o) + o, R @ (U * (hi - lo)), R @ (V * (hi - lo)), R @ N, [0, 0, 16, 16], skin))
    return render(qs, ry(-90) if False else rot_zyx(0, 90, 0) @ np.diag([1, 1, 1]), n)[0]


def hands(id):
    a, b, c = first(id, False), first(id, True), third(id)
    im = Image.new("RGB", (420 * 2 + 236, 236))
    im.paste(a, (0, 0)); im.paste(b, (420, 0)); im.paste(c, (840, 0))
    ImageDraw.Draw(im).text((6, 4), id, fill="black", font=font(14))
    return id, im


if __name__ == "__main__":
    with ProcessPoolExecutor(8) as ex:
        ic = list(ex.map(icon, ALL))
        hd = list(ex.map(hands, [i for i in ALL if ALL[i]["kind"] == "gun"]))
    n = 12
    im = Image.new("RGB", (150 * n, 168 * -(-len(ic) // n)), "white")
    for i, (id, p) in enumerate(ic):
        x, y = i % n * 150, i // n * 168
        im.paste(p, (x, y))
        ImageDraw.Draw(im).text((x + 3, y + 150), id, fill="black", font=font(12))
    im.save(ROOT / "build/preview/_icons.png")
    im = Image.new("RGB", (1076 * 2, 236 * -(-len(hd) // 2)))
    for i, (id, p) in enumerate(hd):
        im.paste(p, (i % 2 * 1076, i // 2 * 236))
    im.save(ROOT / "build/preview/_hands.png")
