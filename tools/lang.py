"""翻訳の道具。
  python tools/lang.py merge   build/lang/*.json の {"ja": {鍵: 文}, "en": {鍵: 文}} を src/main/resources/lang/ の yml へ足す
  python tools/lang.py check   コードで使う鍵が ja_jp と en_us の両方にあるか、{0} などがそろっているか、コードに文が残っていないかを調べる
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
LANG = os.path.join(ROOT, "src/main/resources/lang")
JAVA = os.path.join(ROOT, "src/main/java/work/maiotanet/modernwarfare")
DATA = {"weapons.yml": "weapon", "attachments.yml": "attachment", "guns.yml": "item", "items.yml": "item", "vehicles.yml": "item", "vehicle_gear.yml": "gear"}
JP = re.compile(r"[\u3040-\u30fa\u30fc-\u30ff\u4e00-\u9fff]")
STR = re.compile(r'"(?:[^"\\\n]|\\.)*"')


def read(code):
    """このスクリプトが書く形(入れ子の鍵と、JSON と同じ引用符の文)だけを読む"""
    out, path = {}, []
    for n, line in enumerate(open(os.path.join(LANG, code + ".yml"), encoding="utf-8"), 1):
        if not line.strip() or line.lstrip().startswith("#"):
            continue
        m = re.match(r"( *)([\w-]+):(?: (.*))?$", line.rstrip("\n"))
        if not m or len(m[1]) % 2:
            sys.exit(f"{code}.yml:{n}: 読めない行")
        path = path[:len(m[1]) // 2] + [m[2]]
        if m[3]:
            k = ".".join(path)
            if k in out:
                sys.exit(f"{code}.yml:{n}: 鍵の重複 {k}")
            out[k] = json.loads(m[3])
    return out


def write(code, d, head):
    keys, lines, last = sorted(d, key=lambda k: k.split(".")), [head], []
    for k in keys:
        p = k.split(".")
        same = 0
        while same < min(len(p), len(last)) - 1 and p[same] == last[same]:
            same += 1
        for i in range(same, len(p) - 1):
            lines.append("  " * i + p[i] + ":")
        lines.append("  " * (len(p) - 1) + p[-1] + ": " + json.dumps(d[k], ensure_ascii=False))
        last = p
    open(os.path.join(LANG, code + ".yml"), "w", encoding="utf-8", newline="\n").write("\n".join(lines) + "\n")


def merge():
    os.makedirs(LANG, exist_ok=True)
    for code, short, head in (("ja_jp", "ja", "# 日本語。{0} {1} には値が入る。&a &7 などは色"), ("en_us", "en", "# English. {0} {1} are replaced with values. &a &7 are colors")):
        d = read(code) if os.path.exists(os.path.join(LANG, code + ".yml")) else {}
        for f in sorted(glob.glob(os.path.join(ROOT, "build/lang/*.json"))):
            d.update(json.load(open(f, encoding="utf-8")).get(short, {}))
        write(code, d, head)
        print(code, len(d))


def data_keys():
    """性能データにある名前と説明の鍵"""
    out = set()
    for f, kind in DATA.items():
        for line in open(os.path.join(ROOT, "src/main/resources", f), encoding="utf-8"):
            m = re.match(r"(\w+):\s*\{", line)
            if m:
                out |= {f"{kind}.{m[1]}.{k}" for k in ("name", "desc") + (("tag",) if kind == "gear" else ()) if re.search(r"[{,]\s*" + k + r":\s*\S", line)}
    return out


def check():
    ja, en, bad = read("ja_jp"), read("en_us"), []
    holes = lambda s: sorted(set(re.findall(r"\{\d\}", s)))
    used, prefix = {"language.name"}, set()        # language.name は Lang が言語の表から直接読む
    for f in glob.glob(JAVA + "/*.java"):
        for n, line in enumerate(open(f, encoding="utf-8"), 1):
            code = re.sub(r"//(?=[^\"]*$).*|^\s*/?\*.*", "", line)
            for m in re.finditer(r'Lang\.(?:t|or)\("([\w.-]+)"(\s*\+)?', code):
                (prefix if m[2] else used).add(m[1])
            # 条件で鍵を選ぶ形: Lang.t(x ? "a.b" : "a.c", ...)
            for m in re.finditer(r'Lang\.(?:t|or)\([^"]*\?([^,]*)', code):
                used |= {k for k in re.findall(r'"([\w-]+(?:\.[\w-]+)+)"', m[1])}
            for s in STR.findall(code):
                if JP.search(s) and "lang:ok" not in line:
                    bad.append(f"{os.path.basename(f)}:{n}: 文が残っている {s}")
    for k in sorted(used):
        bad += [f"{c} に無い: {k}" for c, d in (("ja_jp", ja), ("en_us", en)) if k not in d]
    for k in sorted(ja):
        if k not in en:
            bad.append("en_us に無い: " + k)
        elif holes(ja[k]) != holes(en[k]):
            bad.append("{} の数が違う: " + k)
        if k not in used and not any(k.startswith(p) for p in prefix):
            bad.append("使われていない: " + k)
    bad += ["en_us に無い(性能データ): " + k for k in sorted(data_keys()) if k not in en]
    bad += ["英語に日本語が残っている: " + k for k, s in sorted(en.items()) if JP.search(s)]
    print("\n".join(bad))
    print(f"鍵 {len(ja)} / 英語 {len(en)} / 問題 {len(bad)}")
    return bool(bad)


if __name__ == "__main__":
    sys.exit(check() if sys.argv[1:] == ["check"] else merge() if sys.argv[1:] == ["merge"] else print(__doc__))
