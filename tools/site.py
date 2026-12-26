"""GitHub Pages のサイトを組み立てる: python tools/site.py [出力先(既定 build/site)]
Docs の本文は README と docs/API*.md から作る(説明を二重に持たない)。見た目と地図の絵は docs/site/ にある"""
import html, json, posixpath, re, shutil, sys
from pathlib import Path

import markdown

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "docs/site"
REPO = "https://github.com/MAIOTAchannel/ModernWarfare"
VERSION = re.search(r"<version>([^<]+)</version>", (ROOT / "pom.xml").read_text(encoding="utf8")).group(1)
JAR = f"{REPO}/releases/download/v{VERSION}/ModernWarfare-{VERSION}.jar"
FONTS = "https://fonts.googleapis.com/css2?family=M+PLUS+1+Code:wght@400;500&family=M+PLUS+1p:wght@400;500;800&display=swap"

# ページの名前 → README の「## 」の順番(英語と日本語で同じ並び)。None は docs/API*.md
PAGES = [("install", [0]), ("contents", [1]), ("controls", [2]), ("matches", [3]), ("commands", [4]), ("configuration", [5]),
         ("translation", [6]), ("api", None), ("limitations", [8]), ("development", [9, 10])]
GROUPS = {"en": [("Get started", 2), ("Play", 2), ("Run a server", 3), ("Build on it", 1), ("Reference", 2)],
          "ja": [("はじめに", 2), ("遊ぶ", 2), ("サーバーを運営する", 3), ("開発に使う", 1), ("資料", 2)]}

T = {
    "en": dict(
        other="ja", other_name="日本語", readme="README.md", api="docs/API.md", skip="Skip to content",
        docs="Docs", download="Download", maps="Maps", source="GitHub", nav="Main", docnav="Documentation pages", toc="On this page", prev="Previous", next="Next", menu="All docs pages",
        title="ModernWarfare: 64 vs 64 battles for Spigot", meta="A Spigot plugin (1.21.11, 26.1 to 26.4) for 64 vs 64 battles with 20 maps, 342 guns and 64 vehicles. Players join with an unmodified client.",
        head="64 vs 64 on your Spigot server", lead="Tanks, jets, 342 guns and seven flags to fight over. Players join with an unmodified client, and NPC soldiers fill the empty slots, so you can start a match alone.",
        get=f"Download {VERSION}", start="Read the install guide", need="Spigot 1.21.11 (Java 21) or 26.1 to 26.4 (Java 25). Free and open source (MIT).",
        pick="Choose a map", flags="Flags", blue="Blue base", red="Red base",
        trailer="Watch it in action", trailer_text="77 seconds, recorded in the game. The guns, vehicles, sounds and maps are original work, sent to players as a server resource pack.", video="ModernWarfare.mp4", video_link="Download the 1080p trailer",
        play_head="How a match plays out", play=[
            ("Pick where you deploy", "The deploy screen shows the map. Spawn at a flag your team holds, next to a squadmate, or straight into a seat in a vehicle."),
            ("Take ground", "In Conquest, holding more of the seven flags drains the other team's tickets. In Breakthrough, Blue pushes through three sectors while Red holds them."),
            ("Fight as a squad", "Form a squad of up to four in the lobby. Revive each other, mark targets over the radio, and choose whether NPCs fill the empty slots."),
            ("Bring your own loadout", "Customize your guns with 111 attachments, and set ammunition, armor and support equipment for each vehicle.")],
        shot1="Apartment blocks and trenches on Black Earth Steppe", shot2="The harbor market on Mediterranean Shore",
        run_head="Run it on your server", run=[
            ("Put the jar in <code>plugins/</code>", f'<a href="{JAR}">ModernWarfare-{VERSION}.jar</a> includes the resource pack and all 20 maps.'),
            ("Open TCP port 8163", "Players receive the resource pack from the plugin when they join. You can host the pack elsewhere instead."),
            ("Run <code>/mw play</code>", "Choose a map and a mode. Everyone in the lobby joins the match.")],
        run_more='Do you also run a survival world on this server? <a href="docs/">Read the install guide first</a>: by default, everyone who joins is moved to the lobby.',
        dev_head="Add your own guns and vehicles", dev='Other plugins can use the API to start matches, hand out items, listen to kills, and register new guns and vehicles. It is available for Maven and Gradle through JitPack.', dev_link="Read the API guide",
        lang_head="Everyone reads it in their own language", lang='The game text follows each player\'s Minecraft language, and they can change it with <code>/mw lang</code>. English and Japanese are included. To add another, export one file and translate it.', lang_link="Add a translation",
        foot="This is an unofficial plugin. It is not affiliated with Mojang Studios or Microsoft. Names of real weapons are used for description only."),
    "ja": dict(
        other="en", other_name="English", readme="README.ja.md", api="docs/API.ja.md", skip="本文へ移動",
        docs="Docs", download="ダウンロード", maps="マップ", source="GitHub", nav="メイン", docnav="Docs のページ", toc="このページの内容", prev="前へ", next="次へ", menu="Docs のページ一覧",
        title="ModernWarfare: Spigot で遊ぶ64対64の近代戦", meta="64対64で戦う Spigot 用プラグイン（1.21.11、26.1〜26.4）。マップ20枚、銃342種、車両64種。クライアントの改造は要りません。",
        head="Spigot で、64対64の近代戦", lead="戦車、戦闘機、342種の銃で、7つの拠点を奪い合います。参加する人のクライアントに改造は要りません。空いた枠は NPC が埋めるので、1人でも試合を始められます。",
        get=f"{VERSION} をダウンロード", start="導入のしかたを読む", need="Spigot 1.21.11（Java 21）、または 26.1〜26.4（Java 25）。無料で使えます（MIT ライセンス）。",
        pick="マップを選ぶ", flags="拠点", blue="青軍の本拠地", red="赤軍の本拠地",
        trailer="動画で見る", trailer_text="ゲーム内で撮影した77秒の映像です。銃・車両・音・マップはすべて自作で、サーバーのリソースパックとして配られます。", video="ModernWarfare-ja.mp4", video_link="1080p の動画をダウンロード",
        play_head="試合の流れ", play=[
            ("出撃する場所を選ぶ", "出撃画面には地図が出ます。味方の拠点、分隊員のそば、車両の座席から選んで出撃します。"),
            ("拠点を奪う", "コンクエストでは、7つの拠点を多く持つほど相手の戦力が減ります。ブレークスルーでは、青軍が3つの区域を順に突破し、赤軍が守ります。"),
            ("分隊で戦う", "待機ワールドで最大4人の分隊を組めます。互いに蘇生し、無線で目標を知らせます。空いた枠を NPC で補うかも選べます。"),
            ("装備を整える", "銃には111種の部品を付けられます。車両ごとに、弾薬・装甲・補助装置なども選べます。")],
        shot1="「黒土の平原」の団地と塹壕", shot2="「地中海の岸辺」の港の市場",
        run_head="サーバーに入れる", run=[
            ("jar を <code>plugins/</code> に置く", f'<a href="{JAR}">ModernWarfare-{VERSION}.jar</a> に、リソースパックと20枚のマップが入っています。'),
            ("TCP 8163 番を開ける", "参加した人に、プラグインがリソースパックを配ります。別の場所に置いて配ることもできます。"),
            ("<code>/mw play</code> を実行する", "マップとモードを選びます。待機ワールドにいる全員が参加します。")],
        run_more='生活用のワールドも動かしているサーバーでは、<a href="docs/">先に導入の説明を読んでください</a>。既定では、参加した全員が待機ワールドへ移ります。',
        dev_head="銃や車両を足す", dev="ほかのプラグインから API を使って、試合を開く、アイテムを渡す、撃破の知らせを受け取る、新しい銃や車両を登録する、といったことができます。JitPack を通して Maven と Gradle から使えます。", dev_link="API の説明を読む",
        lang_head="それぞれの言語で読める", lang="ゲーム内の表示は、各自の Minecraft の言語に合わせて出ます。<code>/mw lang</code> で変えることもできます。英語と日本語が入っていて、ファイルを1つ書き出して訳せば、ほかの言語も足せます。", lang_link="翻訳を足す",
        foot="非公式のプラグインです。Mojang Studios、Microsoft とは関係ありません。実在する兵器の名前は、説明のためだけに使っています。"),
}


def sections(text):
    parts = re.split(r"^## (.+)$", text, flags=re.M)
    return list(zip(parts[1::2], parts[2::2]))


def slug(value, sep="-"):
    return re.sub(r"[\s]+", sep, re.sub(r"[^\w\s-]", "", html.unescape(value)).strip().lower())


def anchors(lang):
    """README の見出し(## と ###)→ それが載るページ"""
    out = {}
    secs = sections((ROOT / T[lang]["readme"]).read_text(encoding="utf8"))
    for page, idx in PAGES:
        for i in idx or [7]:
            out[slug(secs[i][0])] = (page, not idx or i == idx[0])
            for h in re.findall(r"^###+ (.+)$", secs[i][1], flags=re.M):
                out[slug(h)] = (page, False)
    return out


def link(url, lang, base, known):
    """README や API.md の中のリンクを、サイトの中のページか GitHub へ向ける"""
    if re.match(r"[a-z]+:", url):
        return url
    path, _, frag = url.partition("#")
    if not path:
        if base == "" and frag in known:
            page, top = known[frag]
            return href(page) + ("" if top else "#" + frag)
        return url
    if path.startswith("../../releases"):
        return REPO + path[5:]
    full = posixpath.normpath(posixpath.join(base, path))
    if full in ("docs/API.md", "docs/API.ja.md"):
        return href("api") + ("#" + frag if frag else "")
    if full in ("README.md", "README.ja.md"):
        return href("install") if not frag or frag not in known else href(known[frag][0])
    if not (ROOT / full).exists():
        raise SystemExit(f"リンク先が無い: {url} ({lang})")
    return f"{REPO}/{'tree' if (ROOT / full).is_dir() else 'blob'}/main/{full}" + ("#" + frag if frag else "")


def href(page):
    return "./" if page == "install" else page + ".html"


def render(text, lang, base, known):
    md = markdown.Markdown(extensions=["tables", "fenced_code", "toc", "sane_lists"], extension_configs={"toc": {"slugify": slug, "toc_depth": "2-3"}})
    body = md.convert(text)
    body = re.sub(r'href="([^"]+)"', lambda m: f'href="{html.escape(link(html.unescape(m[1]), lang, base, known))}"', body)
    body = re.sub(r"<table>(.*?)</table>", r'<div class="table" tabindex="0"><table>\1</table></div>', body, flags=re.S)
    return body.replace("<pre>", '<pre tabindex="0">'), [x for t in md.toc_tokens for x in ([t] if t["level"] > 1 else t["children"])]


def shell(lang, title, desc, root, here, other, body, cls, script=""):
    t = T[lang]
    home = root + ("ja/" if lang == "ja" else "")
    cur = ' aria-current="page"' if cls == "doc" else ""
    return f"""<!doctype html>
<html lang="{lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{html.escape(title)}</title>
<meta name="description" content="{html.escape(desc)}">
<meta property="og:title" content="{html.escape(title)}">
<meta property="og:description" content="{html.escape(desc)}">
<meta property="og:image" content="https://maiotachannel.github.io/ModernWarfare/img/steppe.jpg">
<link rel="alternate" hreflang="{t['other']}" href="{other}">
<link rel="icon" href="{root}icon.svg" type="image/svg+xml">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link rel="stylesheet" href="{html.escape(FONTS)}">
<link rel="stylesheet" href="{root}style.css">
</head>
<body class="{cls}">
<a class="skip" href="#main">{t['skip']}</a>
<header class="top">
<a class="name" href="{home or './'}">ModernWarfare</a>
<nav aria-label="{t['nav']}"><a href="{home}docs/"{cur}>{t['docs']}</a><a href="{REPO}/releases/latest">{t['download']}</a><a href="{REPO}">{t['source']}</a><a href="{other}" lang="{t['other']}" hreflang="{t['other']}">{t['other_name']}</a></nav>
</header>
{body}
<footer><p>{t['foot']}</p></footer>
{script}</body>
</html>
"""


def home(lang, maps):
    t, root = T[lang], "../" if lang == "ja" else ""
    first = next(m for m in maps if m["id"] == "atoll")
    pos = lambda p: f"left:{(p[0] + 330) / 6.6:.2f}%;top:{(p[1] + 330) / 6.6:.2f}%"
    pins = "".join(f'<span class="flag" style="{pos(f[1:])}">{f[0]}</span>' for f in first["flags"])
    keys = "".join(f"<li><b>{f[0]}</b>{html.escape(n)}</li>" for f, n in zip(first["flags"], first[lang]["flags"]))
    thumbs = "".join(f'<button type="button" data-map="{m["id"]}" aria-pressed="{str(m is first).lower()}" style="--i:{i % 5};--j:{i // 5}"><span>{html.escape(m[lang]["name"])}</span></button>' for i, m in enumerate(maps))
    data = json.dumps([{"id": m["id"], "bg": m["bg"], "blue": m["blue"], "red": m["red"], "flags": m["flags"], "name": m[lang]["name"], "desc": m[lang]["desc"], "names": m[lang]["flags"]} for m in maps], ensure_ascii=False).replace("<", "\\u003c")
    play = "".join(f"<div><h3>{a}</h3><p>{b}</p></div>" for a, b in t["play"])
    run = "".join(f"<li><h3>{a}</h3><p>{b}</p></li>" for a, b in t["run"])
    body = f"""<main id="main">
<section class="table-top" style="--ground:{first['bg']}">
<div class="pitch">
<h1>{t['head']}</h1>
<p>{t['lead']}</p>
<p class="acts"><a class="button" href="{JAR}">{t['get']}</a><a href="docs/">{t['start']}</a></p>
<p class="need">{t['need']}</p>
</div>
<div class="board">
<div class="sheet"><img id="map" src="{root}maps/atoll.webp" alt="" width="660" height="660" fetchpriority="high"><div id="pins" aria-hidden="true"><i class="base blue" style="{pos(first['blue'])}"></i><i class="base red" style="{pos(first['red'])}"></i>{pins}</div></div>
<div class="legend" aria-live="polite"><h2 id="map-name">{html.escape(first[lang]['name'])}</h2><p id="map-desc">{html.escape(first[lang]['desc'])}</p><ul id="map-flags" aria-label="{t['flags']}">{keys}</ul><p class="bases"><i class="base blue"></i>{t['blue']}<i class="base red"></i>{t['red']}</p></div>
</div>
<div class="maps" role="group" aria-label="{t['pick']}">{thumbs}</div>
</section>
<section class="wide film"><div><h2>{t['trailer']}</h2><p>{t['trailer_text']}</p><p><a href="{REPO}/releases/download/v1.0.1/{t['video']}">{t['video_link']}</a></p></div>
<video controls preload="none" poster="{root}img/zagros.jpg" width="1280" height="720" src="{REPO}/releases/download/v1.0.1/{t['video']}"></video></section>
<section class="wide"><h2>{t['play_head']}</h2><div class="play">{play}</div>
<div class="shots"><figure><img src="{root}img/steppe.jpg" alt="" width="1280" height="720" loading="lazy"><figcaption>{t['shot1']}</figcaption></figure><figure><img src="{root}img/levant.jpg" alt="" width="1280" height="720" loading="lazy"><figcaption>{t['shot2']}</figcaption></figure></div></section>
<section class="wide"><h2>{t['run_head']}</h2><ol class="run">{run}</ol><p class="note">{t['run_more']}</p></section>
<section class="wide pair"><div><h2>{t['lang_head']}</h2><p>{t['lang']}</p><p><a href="docs/translation.html">{t['lang_link']}</a></p></div><div><h2>{t['dev_head']}</h2><p>{t['dev']}</p><p><a href="docs/api.html">{t['dev_link']}</a></p></div></section>
</main>"""
    script = f'<script type="application/json" id="maps">{data}</script>\n<script src="{root}map.js" defer></script>\n'
    return shell(lang, t["title"], t["meta"], root, home, "../" if lang == "ja" else "ja/", body, "home", script)


def docs(lang, out):
    t, known = T[lang], anchors(lang)
    secs = sections((ROOT / t["readme"]).read_text(encoding="utf8"))
    root = "../../" if lang == "ja" else "../"
    pages = []
    for page, idx in PAGES:
        if idx is None:
            text = (ROOT / t["api"]).read_text(encoding="utf8")
            title, text = re.match(r"# (.+)\n([\s\S]*)", text).groups()
            text = re.sub(r"^.*\[(?:日本語|English)\]\(API.*$\n?", "", text, count=1, flags=re.M)
            base = "docs"
        else:
            title, base = secs[idx[0]][0], ""
            text = secs[idx[0]][1] + "".join(f"\n## {secs[i][0]}\n{secs[i][1]}" for i in idx[1:])
        pages.append((page, title, *render(text, lang, base, known)))
    for n, (page, title, body, toc) in enumerate(pages):
        nav, k = "", 0
        for name, count in GROUPS[lang]:
            nav += f"<h2>{name}</h2><ul>" + "".join(f'<li><a href="{href(p[0])}"{" aria-current=" + chr(34) + "page" + chr(34) if p[0] == page else ""}>{html.escape(p[1])}</a></li>' for p in pages[k:k + count]) + "</ul>"
            k += count
        side = f'<nav class="toc" aria-label="{t["toc"]}"><h2>{t["toc"]}</h2><ul>' + "".join(f'<li><a href="#{x["id"]}">{x["name"]}</a></li>' for x in toc) + "</ul></nav>" if len(toc) > 1 else ""
        turn = "".join(f'<a class="{c}" href="{href(pages[i][0])}"><small>{t[c]}</small>{html.escape(pages[i][1])}</a>' for c, i in (("prev", n - 1), ("next", n + 1)) if 0 <= i < len(pages))
        other = ("../../docs/" if lang == "ja" else "../ja/docs/") + ("" if page == "install" else page + ".html")
        plain = re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", body))).strip()
        main = f"""<div class="frame">
<details class="pages" open><summary>{t['menu']}</summary><nav aria-label="{t['docnav']}">{nav}</nav></details>
<main id="main"><article><h1>{html.escape(title)}</h1>{body}</article><nav class="turn" aria-label="{t['prev']} / {t['next']}">{turn}</nav></main>
{side}</div>"""
        script = "<script>if(matchMedia('(max-width:55rem)').matches)document.querySelector('.pages').open=false</script>\n"
        f = out / ("index.html" if page == "install" else page + ".html")
        f.parent.mkdir(parents=True, exist_ok=True)
        f.write_text(shell(lang, f"{title} | ModernWarfare", plain[:150], root, page, other, main, "doc", script), encoding="utf8", newline="\n")


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else ROOT / "build/site")
    if out.exists():
        shutil.rmtree(out)
    shutil.copytree(SRC, out, ignore=shutil.ignore_patterns("maps.json"))
    (out / "img").mkdir()
    for n in ("steppe", "levant", "zagros"):
        shutil.copy(ROOT / f"docs/{n}.jpg", out / "img")
    maps = json.loads((SRC / "maps.json").read_text(encoding="utf8"))
    for lang, d in (("en", out), ("ja", out / "ja")):
        d.mkdir(exist_ok=True)
        (d / "index.html").write_text(home(lang, maps), encoding="utf8", newline="\n")
        docs(lang, d / "docs")
    # サイトの中のリンクと見出しが全部あるか
    bad = []
    for f in out.rglob("*.html"):
        s = f.read_text(encoding="utf8")
        for u in re.findall(r'(?:href|src)="([^"]+)"', s):
            if re.match(r"[a-z]+:", u):
                continue
            path, _, frag = u.partition("#")
            to = (f.parent / path).resolve() if path else f
            to = to / "index.html" if to.is_dir() else to
            if not to.exists() or frag and f'id="{frag}"' not in to.read_text(encoding="utf8"):
                bad.append(f"{f.relative_to(out)}: {u}")
    print(f"{out}: {len(list(out.rglob('*.html')))} ページ / 切れたリンク {len(bad)}")
    if bad:
        raise SystemExit("\n".join(bad))


main()
