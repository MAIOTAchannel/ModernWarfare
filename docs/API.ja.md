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
    compileOnly("com.github.MAIOTAchannel:ModernWarfare:v1.2.1:api")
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
    compileOnly 'com.github.MAIOTAchannel:ModernWarfare:v1.2.1:api'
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
        <version>v1.2.1</version>
        <classifier>api</classifier>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

### 手元でビルドして使う

このリポジトリで `mvn install` を実行し、`work.maiotanet:ModernWarfare:1.2.1:api` を使います（Gradle では `mavenLocal()` を加える）。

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
- 車両に新しい武器を積むときは `c.weapon(...)` で先に足します。ほかに `c.item(...)`、`c.attachment(...)` があります。
- 誤りが1つでもあれば `IllegalArgumentException` になり、何も登録されません。
- プラグインが無効になると自動で外れます。設置済みの車両はサーバーを止めるまで使えますが、収納はできません。保存データには残り、次に登録されたときに戻ります。

**できないこと**: 車両の新しい3Dモデル（同梱の形を借りるだけ）、新しい地図、対戦の新しいルール、自動で追うロボット犬の種類の追加。
