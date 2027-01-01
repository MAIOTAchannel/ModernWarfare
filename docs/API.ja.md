# API とアドオン

[English](API.md) | **日本語**

ModernWarfare の銃・車両・対戦を、ほかのプラグインから使うための API です。**アドオンは、この API を使う普通の Spigot プラグイン**として作ります。専用の形式や置き場所はなく、`plugins/` に入れるだけで動きます。

すぐ試せる見本が [`examples/addon`](../examples/addon) にあります（銃と戦車を1つずつ足し、撃破と決着を受け取る）。

## 依存に加える

必要なもの: JDK 25、ModernWarfare 1.1.0 以降。`api` を付けると、公開 API だけの小さな jar が入ります。サーバーには ModernWarfare 本体を入れるので、自分の jar には含めません。

### Gradle（Kotlin）

```kotlin
repositories {
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:1.21.11-R0.2-SNAPSHOT")
    compileOnly("com.github.MAIOTAchannel:ModernWarfare:v1.6.0:api")
}
```

### Gradle（Groovy）

```groovy
repositories {
    mavenCentral()
    maven { url = 'https://hub.spigotmc.org/nexus/content/repositories/snapshots/' }
    maven { url = 'https://jitpack.io' }
}

dependencies {
    compileOnly 'org.spigotmc:spigot-api:1.21.11-R0.2-SNAPSHOT'
    compileOnly 'com.github.MAIOTAchannel:ModernWarfare:v1.6.0:api'
}
```

### Maven

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.MAIOTAchannel</groupId>
        <artifactId>ModernWarfare</artifactId>
        <version>v1.6.0</version>
        <classifier>api</classifier>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

### 手元でビルドして使う

このリポジトリで `mvn install` を実行し、`work.maiotanet:ModernWarfare:1.6.0:api` を使います（Gradle では `mavenLocal()` を加える）。

### plugin.yml

```yaml
depend: [ModernWarfare]
```

## 使う

すべてサーバーのメインスレッドから呼びます。

```java
ModernWarfareApi api = ModernWarfareApi.get();

player.getInventory().addItem(api.createItem("m4a1"));

MwVehicle tank = api.spawnVehicle("m1a2", player.getLocation(), player.getUniqueId());
tank.repair(200);

String lang = api.language(player);   // "en_us" など。api.language() はサーバーの言語

api.startMatch(player, "steppe", MwMode.CONQUEST, 32);
api.match().ifPresent(m -> getLogger().info("青軍の戦力 " + m.tickets(MwTeam.BLUE)));
```

## イベント

`work.maiotanet.modernwarfare.api.event` にあり、Bukkit の `@EventHandler` で受け取ります。

| イベント | 起きるとき | 取り消し |
| --- | --- | --- |
| `MatchStartEvent` / `MatchEndEvent` | 戦闘が始まった ／ 決着がついたか途中で閉じられた（途中なら `getWinner()` は空） | |
| `MatchJoinEvent` / `MatchLeaveEvent` | プレイヤーが参加した ／ 抜けた（試合の終了時も） | |
| `FlagCaptureEvent` | 拠点が制圧された | |
| `FighterKillEvent` | 敵を倒した（仮死にした時点で1回） | |
| `FighterDeathEvent` | 参加者が戦死した（NPC も） | |
| `VehicleBoardEvent` | プレイヤーが車両に乗ろうとした | できる |
| `VehicleDestroyEvent` | 車両が壊された（届いた時点で車両はもう無く、`valid()` は false、乗員は空） | |
| `GunFireEvent` | 手持ちの銃を1発撃とうとした | できる |

取り消せるイベントはその場で起きます。**ほかのイベントは、処理が終わった次の tick に届きます**。そのため、イベントハンドラ内で `stopMatch()` を呼ぶ、アイテムを渡す、車両にダメージを与えるといった操作をしても安全です。取り消せるイベントの中では、試合から抜けさせたり車両を消したりせず、次の tick に行ってください。

## 言語

プレイヤーごとに自分の言語で表示できます。`api.language(player)` はその人に使っている言語（`/mw lang` で選んだもの、クライアントの言語、サーバーの言語の順）、`api.language()` はサーバーの言語を返します。API が返す名前と `api.translate(...)` は、いつもサーバーの言語です。

## 銃・車両などを足す

`onEnable` で `register` を呼びます。書式は `plugins/ModernWarfare/` の yml の1項目と同じです。兵器庫、`/mw give`、部品の付け替え、兵科の武器選択に自動で並びます。

```java
YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(getResource("content.yml"), StandardCharsets.UTF_8));

ModernWarfareApi.get().register(this, c -> {
    c.gun("my_rifle", y.getConfigurationSection("guns.my_rifle"));
    c.vehicle("my_tank", y.getConfigurationSection("vehicles.my_tank"));
    c.translations("en_us", Map.of("item.my_rifle.name", "My Rifle"));
});
```

- `base-model`（銃と車両では必須）: 見た目・大きさ・部品の取付位置を借りる、同梱の兵器のID。アドオンが足したIDは指せません。
- `item-model`（任意）: 持ち物や手に出るモデル。`myaddon:my_gun` のように、自分のリソースパックのものを指せます。銃を構えた姿勢や部品の見た目は、自分のモデル側で `custom_model_data` に応じて切り替えます。
- 車両に新しい武器を積むときは `c.weapon(...)` で先に足します。ほかに `c.item(...)`、`c.attachment(...)`、`c.gear(...)`（1.6.0 から）があります。
- `c.gear(...)` は車両の装備です。`vehicle_gear.yml` と同じ書式で、`vehicles: [my_tank]` を書くとその車両だけに付き、`on: station` は銃座の武器すべてに効きます。
- 銃・部品・車両・装備に `era` を書くと、同じ `era` どうしだけが組み合わさります。部品に `guns: [my_rifle]` を書くと、その銃だけに付きます。銃の `optic` は、最初から付けておく照準器です。
- 誤りが1つでもあれば `IllegalArgumentException` になり、何も登録されません。
- プラグインが無効になると自動で外れます。設置済みの車両はサーバーを止めるまで使えますが、収納はできません。保存データには残り、次に登録されたときに戻ります。

### 銃座と射界（車両）

車両の設定に `stations` を書くと、同乗者が受け持つ銃座になります。操縦席が撃てるのは車両本体の `weapons` だけで、残りの機銃は乗員が要ります。

```yaml
my_tank:
  weapons: [my_cannon, my_coax]
  arc: [-12, 12]            # 主砲が左右に向く範囲（省略すると全周）。突撃砲など
  era: ww2                  # 時代。装備（gear）と、対戦に出る地図を分ける
  seats: 5
  stations:
    - {key: commander, weapons: [my_mg], turret: true, exposed: true, pitch: [-8, 45]}
    - {key: hull_mg, weapons: [my_mg], arc: [-14, 14], pitch: [-8, 14]}
    - {key: rear_mg, weapons: [my_mg], facing: 180, arc: [-55, 55], exposed: true}
```

- `facing`: 銃座の正面（車体の前から右へ何度か）。`arc`: 正面から左右に動く範囲。`pitch`: 俯仰の範囲。`turret: true` なら砲塔と一緒に回ります。
- `exposed: true`: 撃つ人の体が外に出ます。外から撃たれるとその人が傷つきます。`false` の席は装甲に守られます。
- モデルには、銃座の番号（1から）を `station` に書いた、発射口のある部品が要ります。体が出る席は、撃つ人の部品に `crew` を書くと、人が乗っている間だけ表示します。
- 乗員は数字キーで席を移ります。F は武器の切り替え、武器が1つなら次の空席です。
- `engine: prop`: 音をプロペラ機にします。

### 自分のモデル・リソースパック・地図

```java
c.models(json);                       // models.json と同じ書式。ここに書いた ID は base-model が要らない
c.resourcePack(zipBytes);             // 本体のパックの後に送る
c.map(MyMap.def(), MyMap::new, rules); // Plan を継いだ地図
```

- 地図は `work.maiotanet.modernwarfare.maps` の `Plan` を継いで書きます。`rules` の `chart` は地図の絵の番号で、32〜63 のうちほかのアドオンと重ならない値です。
- `rules` の `blue` / `red` に、`id`（装備の記録を分ける名前）、`skin`（NPC の服）、`vehicles`（車種ごとの車両）、`arms`（使える銃と近接武器）、`items`（現代の品の置き換え）を書くと、その地図だけの編成になります。
- 本体の `resource-pack.url` で外部から配る場合は、`resource-pack.addons.<プラグイン名>` にアドオンのパックの URL を書きます。パックの写しは `plugins/ModernWarfare/<プラグイン名>-ResourcePack.zip` に出ます。
- 実例は [ModernWarfare WW2](https://github.com/MAIOTAchannel/ModernWarfareWW2) です。

**できないこと**：新しい対戦のルールと、新しい種類のロボット犬。
