# 開発とリリースの手順

- `develop`: ふだんの開発。変更はここへ入れる(直接の push か、`develop` に向けた Pull Request)
- `main`: 公開中の版。`develop` からの Pull Request だけで更新する。**マージするとリリースされる**

## リリースする

1. `develop` で版を上げる
   - `pom.xml` の `<version>`
   - `README.md`・`README.ja.md` の jar の名前、`docs/API.md`・`docs/API.ja.md` の依存の版、`examples/addon` の版
   - `docs/releases/<版>.md` に説明を書く(英語、続けて日本語。[1.1.0](releases/1.1.0.md) が見本)
2. 手元でビルドして、サーバーで検査する。GitHub では Spigot を動かさないので、ここでしか確かめられない
   ```bash
   python tools/build.py --no-preview
   JAVA_HOME=<JDK 25> mvn -q clean package      # PowerShell なら .\build.cmd
   python tools/lang.py check
   bash tools/servertest/run.sh lang api        # 変えた所に合わせて段階を選ぶ。メモリに合わせて2つずつ
   ```
   ほかの版のサーバーで試すときは、`run/spigot-<版>.jar` を置いて `MW_SERVER=<版>` を付ける(1.21.11、26.1.2、26.2、26.4.1 で確認済み。1.21.11 は `run/1.21.11/remap/` に名前の対応表も要る。Paper は `MW_SERVER=paper-26.2`。置き方は run.sh の中の説明を見る)
3. `develop` から `main` への Pull Request を開く。配布用の jar とリソースパックがビルドできるかが試される(公開はされない)
4. 検査が通ったら、マージコミットでマージする。あとは自動で進む
   - ビルド → タグ `v<版>` と GitHub リリース(jar とリソースパック) → JitPack の API → サイトと Docs の更新
5. 自分のサーバーの jar を差し替える。`resource-pack.url` を使っている場合は、その版の URL に直す

`pom.xml` の版がすでに公開済みなら、マージしてもリリースはされず、サイトだけが更新される。説明だけを直すときはこれでよい。

公開した版のタグは変えられない。間違いがあったら、直して次の版を出す。

## 途中で失敗したとき

- ビルドの失敗: 何も公開されていない。`develop` で直して、もう一度 Pull Request を出す
- 公開の途中の失敗: Actions の画面で失敗した処理だけをやり直す。タグだけが残っていて作り直せないときは、次の版を出す
- サイトだけの失敗: Actions の Pages を `main` で手動実行する
