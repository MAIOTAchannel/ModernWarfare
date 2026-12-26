# API and add-ons

**English** | [日本語](API.ja.md)

This API lets other plugins use ModernWarfare's guns, vehicles and matches. **An add-on is an ordinary Spigot plugin that uses this API.** There is no separate add-on format or folder: put the jar in `plugins/`.

[`examples/addon`](../examples/addon) is a working example. It adds one gun and one tank, and listens to kills and match results.

## Add the dependency

You need JDK 25 and ModernWarfare 1.1.0 or later. The `api` classifier gives you a small jar with only the public API. The server runs the full plugin, so do not bundle the API in your jar.

### Gradle (Kotlin)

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

### Gradle (Groovy)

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

### From a local build

Run `mvn install` in this repository and use `work.maiotanet:ModernWarfare:1.2.1:api` (with Gradle, add `mavenLocal()`).

### plugin.yml

```yaml
depend: [ModernWarfare]
```

## Use it

Call everything from the main server thread.

```java
ModernWarfareApi api = ModernWarfareApi.get();

player.getInventory().addItem(api.createItem("m4a1"));

MwVehicle tank = api.spawnVehicle("m1a2", player.getLocation(), player.getUniqueId());
tank.repair(200);

String lang = api.language(player);   // "en_us" etc.; api.language() is the server language

api.startMatch(player, "steppe", MwMode.CONQUEST, 32);
api.match().ifPresent(m -> getLogger().info("Blue tickets: " + m.tickets(MwTeam.BLUE)));
```

## Events

They are in `work.maiotanet.modernwarfare.api.event`. Listen with Bukkit's `@EventHandler`.

| Event | Fired when | Cancellable |
| --- | --- | --- |
| `MatchStartEvent` / `MatchEndEvent` | Fighting begins / The match is decided or closed early (in which case `getWinner()` is empty) | |
| `MatchJoinEvent` / `MatchLeaveEvent` | A player joins / leaves, including when the match closes | |
| `FlagCaptureEvent` | A point is captured | |
| `FighterKillEvent` | An enemy is taken down (once, when downed) | |
| `FighterDeathEvent` | A fighter dies, NPCs included | |
| `VehicleBoardEvent` | A player is about to board a vehicle | Yes |
| `VehicleDestroyEvent` | A vehicle is destroyed (it is already gone: `valid()` is false and it has no riders) | |
| `GunFireEvent` | A handheld gun is about to fire one shot | Yes |

Cancellable events fire immediately. **All others arrive on the next tick**, after the game has finished processing, so you can safely call `stopMatch()`, give items or damage vehicles in the handler. Do not remove players from the match or remove vehicles inside a cancellable event; schedule that for the next tick.

## Languages

Each player can see the plugin in their own language. `api.language(player)` returns the one used for that player (their `/mw lang` choice, then their client's language, then the server's), and `api.language()` returns the server language. Names returned by the API and `api.translate(...)` are always in the server language.

## Add guns, vehicles and more

Call `register` from `onEnable`. Each entry uses the same format as an entry in the yml files in `plugins/ModernWarfare/`. New content appears in the armory, `/mw give`, the gunsmith and the class loadouts automatically.

```java
YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(getResource("content.yml"), StandardCharsets.UTF_8));

ModernWarfareApi.get().register(this, c -> {
    c.gun("my_rifle", y.getConfigurationSection("guns.my_rifle"));
    c.vehicle("my_tank", y.getConfigurationSection("vehicles.my_tank"));
    c.translations("en_us", Map.of("item.my_rifle.name", "My Rifle"));
});
```

- `base-model` (required for guns and vehicles): the id of a built-in weapon whose look, size and attachment points are reused. Ids added by add-ons cannot be used.
- `item-model` (optional): the model shown in the inventory and hand, such as `myaddon:my_gun` from your own resource pack. Your model must react to `custom_model_data` itself to show aiming poses and attachments.
- To give a vehicle a new weapon, add it first with `c.weapon(...)`. There are also `c.item(...)` and `c.attachment(...)`.
- If any entry is invalid, `IllegalArgumentException` is thrown and nothing is registered.
- Content is removed when your plugin is disabled. Vehicles already placed keep working until the server stops but cannot be packed up. They stay in the save data and return the next time the type is registered.

**Not supported**: new 3D models for vehicles (they reuse a built-in shape), new maps, new match rules, and new types of robot dog.
