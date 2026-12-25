# Contributing

Issues and pull requests are welcome in English or Japanese. **Send pull requests to the `develop` branch.** `main` holds the released version, and merging into it publishes a release ([how to release](docs/RELEASING.md)).

- **Translations**: follow [Adding a translation](https://maiotachannel.github.io/ModernWarfare/docs/translation.html) and send the file as `src/main/resources/lang/<code>.yml`.
- **Code**: see [Development](https://maiotachannel.github.io/ModernWarfare/docs/development.html) for the build. Put new in-game text in both `ja_jp.yml` and `en_us.yml`, then run `python tools/lang.py check`.
- **Docs**: the website is built from `README.md`, `README.ja.md` and `docs/API*.md`. Change both languages. Preview with `pip install markdown` and `python tools/site.py`, which writes to `build/site`.
- **Models, sounds and maps** are original work. Do not add files taken from other games or resource packs.

Contributions are released under the [MIT License](LICENSE).

## 日本語

Issue と Pull Request は、日本語でも英語でも歓迎します。**Pull Request は `develop` に向けてください。** `main` は公開中の版で、マージするとリリースされます（[リリースの手順](docs/RELEASING.md)）。

- **翻訳**: [翻訳を足す](https://maiotachannel.github.io/ModernWarfare/ja/docs/translation.html)の手順で作り、`src/main/resources/lang/<言語>.yml` として送ってください。
- **コード**: ビルド手順は[開発](https://maiotachannel.github.io/ModernWarfare/ja/docs/development.html)にあります。ゲームに出る文は `ja_jp.yml` と `en_us.yml` の両方へ入れ、`python tools/lang.py check` を実行してください。
- **ドキュメント**: サイトは `README.md`・`README.ja.md`・`docs/API*.md` から作ります。両方の言語を直してください。`pip install markdown` のあと `python tools/site.py` を実行すると、`build/site` で確かめられます。
- **モデル・音・マップ**はすべて自作です。ほかのゲームやリソースパックのファイルは加えないでください。

送られたものは [MIT License](LICENSE) で公開されます。
