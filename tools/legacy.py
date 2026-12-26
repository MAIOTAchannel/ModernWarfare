"""1.21.11 のクライアント向けの差し替え(オーバーレイ mc1_21_11)を作る。
アイテム定義の transformation は 26.1 からの書式で、1.21.11 では黙って無視され、部品と手の位置が崩れる。
変換を display に焼き込んだ小さなモデル(親の形を借りるだけ)を作り、定義からはそちらを指す。
display は見る場面ごとに別なので、1つのモデルに一人称・三人称・画面・地面の変換を1つずつ相乗りさせて数を減らす。
部品の位置は、同じ物を使い回すために少し丸める。"""
import collections
import json
import shutil

import numpy as np

from mwkit import NS, PACK

OUT = PACK / "mc1_21_11" / "assets" / NS
CI = np.eye(4)
CI[:3, 3] = .5
IDENT = {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}
STEP = {"firstperson_righthand": .25, "thirdperson_righthand": 1, "gui": 1, "ground": 2}     # 部品の位置を丸める幅(1/16 ブロック)


def euler(R):
    """R = rx(a) ry(b) rz(c) となる角度(度)"""
    b = np.arcsin(np.clip(R[0, 2], -1, 1))
    if abs(R[0, 2]) > .99999:
        return [float(np.degrees(np.arctan2(R[1, 0], R[1, 1]))), float(np.degrees(b)), 0.0]
    return [float(np.degrees(v)) for v in (np.arctan2(-R[1, 2], R[2, 2]), b, np.arctan2(-R[0, 1], R[0, 0]))]


def build():
    from build import mat4
    from contact import trans
    shutil.rmtree(PACK / "mc1_21_11", ignore_errors=True)
    src = PACK / "assets" / NS
    disp = {}

    def base(name, ctx):
        if name not in disp:
            disp[name] = json.loads((src / "models" / "item" / f"{name}.json").read_text(encoding="utf-8")).get("display", {})
        return mat4(disp[name].get(ctx, IDENT))

    slots = collections.defaultdict(dict)       # (モデル, 場面) → {display: 番号}

    def bake(name, ctx, T, exact):
        X = base(name, ctx) @ T @ CI
        s = float(np.cbrt(np.linalg.det(X[:3, :3])))
        R, t = X[:3, :3] / s, X[:3, 3] * 16
        if name.startswith("fit/"):
            g = np.array([.02, .02, .1]) if exact else np.full(3, .1 if ctx.startswith("first") and optic(name) else STEP[ctx])
            t = np.round(t / g) * g
            if ctx in ("gui", "ground"):        # アイコンの縮尺は銃ごとに違う。8% 刻みにそろえる
                s = float(np.exp(np.round(np.log(s) / .08) * .08))
        elif name.startswith("hand"):
            t = np.round(t / .25) * .25
        assert s <= 4 and abs(t).max() <= 80, f"{name}: display の範囲を超える"
        d = json.dumps({"rotation": [round(v, 1) + 0.0 for v in euler(R)], "translation": [round(float(v), 2) + 0.0 for v in t], "scale": [round(s, 3)] * 3})
        k = slots[name, ctx]
        return f"{NS}:item/z/{name.replace('/', '_')}_{k.setdefault(d, len(k))}"

    def walk(n, T, ctx, ads):
        n = dict(n)
        T = T @ trans(n.pop("transformation", None))
        k = n["type"].split(":")[1]
        if k == "model":
            if ctx and not np.allclose(T, np.eye(4), atol=1e-6):
                name = n["model"].split(":item/")[1]
                n["model"] = bake(name, ctx, T, ads and optic(name))
        elif k == "composite":
            n["models"] = [walk(m, T, ctx, ads) for m in n["models"]]
        elif k == "condition":
            n["on_true"], n["on_false"] = walk(n["on_true"], T, ctx, ads or n["index"] == 0), walk(n["on_false"], T, ctx, ads)
        elif k == "select":
            sw = n["property"].endswith("display_context")
            n["cases"] = [{**c, "model": walk(c["model"], T, c["when"] if sw else ctx, ads)} for c in n["cases"]]
            if "fallback" in n:
                n["fallback"] = walk(n["fallback"], T, ctx, ads)
        return n

    from models.attachments import SLOT
    optic = lambda name: name.startswith("fit/") and SLOT[name[4:]][0] == "optic"       # noqa: E731  照準器は目のすぐ前に来て、わずかなずれも大きさと中心の違いに見えるので、細かく合わせる
    for f in sorted((src / "items").glob("*.json")):
        text = f.read_text(encoding="utf-8")
        if '"transformation"' in text:
            j = json.loads(text)
            j["model"] = walk(j["model"], np.eye(4), None, False)
            p = OUT / "items" / f.name
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text(json.dumps(j, separators=(",", ":")), encoding="utf-8")
    z, count = OUT / "models" / "item" / "z", 0
    z.mkdir(parents=True, exist_ok=True)
    names = collections.defaultdict(dict)
    for (name, ctx), k in slots.items():
        for d, i in k.items():
            names[name, i][ctx] = json.loads(d)
    for (name, i), d in names.items():
        (z / f"{name.replace('/', '_')}_{i}.json").write_text(json.dumps({"parent": f"{NS}:item/{name}", "display": d}, separators=(",", ":")), encoding="utf-8")
        count += 1
    print(f"1.21.11 用: モデル {count}")


if __name__ == "__main__":
    build()
