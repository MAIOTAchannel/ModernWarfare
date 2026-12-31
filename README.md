# ModernWarfare

**English** | [日本語](README.ja.md) | [Website and docs](https://maiotachannel.github.io/ModernWarfare/)

https://github.com/user-attachments/assets/92e71649-918e-40f0-a260-de5edc5e0cc2

▶ [Full-quality trailer (1080p, 77 seconds)](https://github.com/MAIOTAchannel/ModernWarfare/releases/download/v1.0.1/ModernWarfare.mp4)

A Spigot plugin for large **64 vs 64** battles that players can join with an unmodified client. NPCs fill the empty slots, so you can start a match on your own.

- Twenty custom 640×640 maps with seven flags each, and two modes: Conquest and Breakthrough
- 64 vehicles, aircraft and emplacements, 342 guns with 111 attachments, and aiming down real iron sights
- Vehicle loadouts: choose ammunition, secondary weapon, armor, engine and support equipment
- A deploy screen where you pick your spawn on the map (a flag, a squadmate or a seat in a vehicle), and a minimap showing allies, squad and flags
- Going prone, sliding, being downed and revived, squads and radio calls

> **The in-game text follows each player's Minecraft language. English and Japanese are included.** Shared text that everyone sees, such as NPC name tags, is Japanese by default. For an English server, set `language: en_us` in `config.yml` and run `/mw reload`.

| Black Earth Steppe | Arid Gorge |
| --- | --- |
| ![Black Earth Steppe](docs/steppe.jpg) | ![Arid Gorge](docs/zagros.jpg) |
| **Strait Island** | **Mediterranean Shore** |
| ![Strait Island](docs/strait.jpg) | ![Mediterranean Shore](docs/levant.jpg) |

---

For Spigot **1.21.11 and 26.1 to 26.4** (Java 21 or later for 1.21.11, Java 25 for 26.1 and later). It also runs on Paper (tested on **26.2**). It adds modern vehicles, aircraft, emplacements, small arms, gear and next-generation weapons, plus a match mode with NPC soldiers.
All 3D models and textures, the 72 sound effects, the soldier skins and the match maps are original work. The resource pack is bundled with the plugin, and no client mods are needed.

## Installation

1. Put `ModernWarfare-1.5.1.jar` from [Releases](../../releases/latest) into your server's `plugins/` folder and start the server.
2. Players are sent the resource pack automatically when they join. The built-in pack server uses **TCP 8163**, so open that port too on a public server.
3. If you cannot open the port, host the pack elsewhere and set its URL as `resource-pack.url` in `plugins/ModernWarfare/config.yml`.
   The pack itself is `ModernWarfare-ResourcePack.zip` in Releases.
4. To see soldiers farther away, players can raise **Options > Video Settings > Entity Distance**. At the default 100%, the client stops drawing NPC soldiers beyond about 64 blocks.
5. Run `/mw` in game to open the armory. Operators can take items for free. Other players craft them from the materials shown.

**If the server also has a normal survival world, set `lobby.on-join: false`.** By default, everyone who joins the server is moved to the lobby world.

## Contents

| Category | Included |
| --- | --- |
| Ground vehicles | Tanks such as the M1A2, Leopard 2, Type 10, T-90M, Merkava and K2, infantry fighting vehicles, wheeled APCs, HIMARS, CAESAR, Pantsir, Humvee, technicals, recon bikes and more. Also generic versions: main battle tank, mobile gun, IFV, SAM vehicle, self-propelled AA gun, rocket artillery, howitzer, light armored vehicle and transport truck |
| Aircraft | F-16, F-15, F-35B, Su-27, MiG-29, Su-25, AC-130, AH-1Z, Mi-24, Ka-52, Mi-8, MH-6 and TB2. Generic stealth fighter, attack aircraft, attack helicopter and transport helicopter |
| Emplacements | Heavy machine gun, field gun, mortar, anti-tank missile launcher, multi-barrel AA gun, SAM launcher, close-in weapon system (automatic) |
| Next-generation weapons | Military robot dog, recon drone, suicide drone, attack UAV, unmanned combat vehicle, laser interceptor (automatic), portable railgun |
| Small arms | 342 in total. Real-world types: 77 assault rifles, 22 battle rifles, 28 marksman rifles, 33 sniper rifles, 46 SMGs and PDWs, 31 light machine guns, 29 shotguns, 42 pistols and 18 launchers, plus 16 generic guns. There are 7 melee weapons: combat knife, karambit, kukri, machete, axe, shovel and crowbar |
| Attachments | 111 in total: 34 optics, 23 muzzle devices including suppressors, 21 underbarrel, 14 side rail (lasers, lights and more), 19 magazines and ammo types. What fits depends on the gun |
| Vehicle equipment | Five slots: main weapon ammunition, secondary weapon, armor, engine, and support (smoke launcher, active protection, automatic repair and more) |
| Throwables and charges | Frag, smoke, flash and incendiary grenades, C4, mines |
| Gear and tools | 3 helmets, gas mask, 2 vests, combat trousers, combat boots, medkit, repair kit, ammo box, binoculars, drone controller |

## Controls

| Situation | Controls |
| --- | --- |
| Guns | Left click (hold for automatic fire): shoot / Right click: aim on or off / F: reload / Sneak+F: fire mode / Sneak+Q: change attachments |
| Vehicle equipment | `/mw garage`, or right click a vehicle in the armory |
| Prone | Tap sneak twice, or `/mw prone` / Sneak or jump to get up. Reduces recoil and spread |
| Slide | Sneak while sprinting (release to stop). Sneak again to go straight to prone |
| Guided missiles | Aim and keep the target in view, then fire when "Locked" appears |
| Grenades | Right click: throw / Sneak + right click: roll it at your feet |
| C4 | Right click: place / Left click: detonate all |
| Placing and boarding vehicles | Right click the ground to place / Right click the vehicle to board / Shift to get out |
| All vehicles | Left click (hold for automatic fire) or Space (ground vehicles and planes): fire / Right click: gun sight on or off (zoom and range to target) / F: switch weapon |
| Ground vehicles | W/S: forward and back / A/D: turn / Look: turret |
| Helicopters and drones | WASD: move / Look: turn / Space: climb / Sprint key: descend |
| Planes | W/S: throttle / Look: steer. Look up once you have enough speed to take off |
| Unmanned vehicles | Right click one with the controller to connect and take control. Shift disconnects and returns you to where you were |
| Healing and maintenance | Medkit, right click: heal over about 4 seconds (switching items cancels it) / Ammo box, right click: refill magazines for you and nearby allies (not vehicles) / Repair kit, right click a vehicle: repair / Repair kit, sneak + right click: pack up |
| Robot dog | Right click: switch between stay and follow |

The first person to board drives and shoots. While sprinting you carry the gun across your body, and firing brings it back up.

Each item in the armory shows its stats as bars and numbers. Open it while holding a gun to see the difference from that gun.

## Matches

Each team has 4 to 64 soldiers (64 by default). With 128 soldiers active, our test machine averaged about 3 ms per tick (the limit is 50 ms). If your server struggles, lower `game.team-size`. A match is designed to last 15 minutes to 1 hour.

Players first enter the **lobby world** `mw_lobby`. Their items and location are saved, and they return with `/mw leave` or the door item.

- Shooting range: 25 targets at 10 to 100 m (some moving) and 3 target vehicles. Hits show damage and distance, and ammo refills automatically.
- Classes and weapons (the smithing table item, or the `/mw play` screen): choose a main weapon and launcher for each class. You can try them on the spot, and they carry over to matches.
- Vehicle equipment (bottom left of the smithing table screen, or `/mw garage`): choose equipment in five slots for each vehicle. It carries over to matches. **Press Q while seated** in the vehicle yard to open the screen for that vehicle. Changes are applied to your placed vehicle at once.
- Squads (the white banner item, `/mw squad`, or the `/mw play` screen): create a squad or join one (up to 4 players). The squad persists across matches and plays on the same team in the same squad. The leader can remove members and choose **whether NPCs fill the empty places**. With filling off, only members are in that squad (team sizes do not change; the NPCs form other squads). Leaving the server removes you from the squad, and if the leader leaves, the next member takes over. Your squad is shown below the Tab list.
- The armory (`/mw menu`) is free here, and you take no damage.
- Vehicle yard (225 × 204 blocks, with hills, earth banks and a runway): take out any vehicle and try it. In the lobby world, vehicles can only be placed inside this yard. To remove your own vehicle, sneak and right-click it, or use the "Remove vehicles" item.
- When a match starts, everyone in the lobby joins automatically, and returns here when it ends.

Open the match screen with `/mw play`. If no match is running, choose a map and mode to host one. Otherwise you join the current match.

| Mode | Rules |
| --- | --- |
| Conquest | Fight over seven flags. Holding more flags drains the other team's tickets, and the team that runs out loses |
| Breakthrough | Blue breaks through three sectors in order (flags A and B, then F, C and G, then D and E) while Red defends. Red wins if Blue runs out of tickets or time |

| Map | Landscape |
| --- | --- |
| Black Earth Steppe | Wide wheat and sunflower fields, trenches and apartment blocks |
| Arid Gorge | Dry mountains and a gorge, with a mud-brick town and bazaar |
| Strait Island | Landing beaches, a container port and a dense city |
| Mediterranean Shore | A seaside city of white apartment buildings, farmland and dry hills |
| Frozen Lake Station | Snowfields, a frozen lake with a trapped ship, and large radar domes |
| Deep Conifer Forest | Dense conifers, a covered wooden bridge, a sawmill and launch silos |
| Snowy Pass | A road tunnel through a snowy ridge, a ski resort and a winding pass |
| Sheer Fjord | A red suspension bridge over the inlet, a shipyard, a lighthouse and rain |
| Dune Oil Field | Sand dunes, oil derricks, tanks and pipelines |
| Oasis City | A spring with radiating canals, a colonnaded square and a walled town |
| Red Rock Canyon | A banded canyon with an iron bridge, an open pit mine and a frontier town |
| Red Earth Mining Town | Red savanna, a smelter, spoil heaps and a dry riverbed |
| Jungle River | Dense jungle, a winding river, stone towers and stilt villages |
| Rice Terraces | Paddies and causeways, rock pillars, a brickworks and bamboo |
| Coral Atoll | Sandbars and causeways around a lagoon, a round fort and a stranded ship |
| Volcano Island | A crater, a geothermal plant and a hot spring town |
| Skyscraper Night | A high-rise city at night, an elevated road, a central park and underpasses |
| Giant Cargo Port | A maze of containers, gantry cranes and large ships |
| International Airport | A runway, a terminal, airliners and a control tower |
| Great Dam Valley | A dam that vehicles can cross, its lake, a power station and terraced fields |

All maps are fictional places. The only sides are the Blue and Red armies.

- Classes are Assault, Engineer, Support, Medic and Recon. In the lobby world or on the deploy screen, choose each class's main weapon, launcher and three gadgets, plus a sidearm and a melee weapon shared by all classes. Attachments carry over to your next deployment. While waiting to deploy, sneak to open the screen.
- The **left side of the deploy screen is the map**, with flags (lettered markers), your base (bed) and squadmates (heads) at their real positions. Select a marker to see the ways to deploy from it on the right. Click the same marker again to deploy on foot.
- The **minimap** on the right of the screen shows your heading (arrow), squadmates (green diamonds), allies (dots), downed allies (×) and flags (letters). Enemies are not shown. It starts zoomed in on you. `/mw map`, or the map button in the radio menu, switches to the whole map.
- The sidebar shows tickets, remaining time and flags, the minimap, and **the names of your squadmates and whether they are alive**. The direction, distance, capture progress and contested state of the nearest (or ordered) flag are on the bar at the top of the screen.
- **Tab** opens the scoreboard: blue on the left and red on the right, NPCs included, with kills/deaths and score. Your squad is pinned on top in green. The mark before a name means ● alive, ✚ downed (allies only), ✖ dead or waiting to deploy. Downed enemies look dead. With 20 or more soldiers per team, the list turns its pages every few seconds to show everyone (your squad always stays visible).
- You can **deploy already seated in a vehicle**, from those parked at your base or from vehicle depots at some flags (while your team holds the flag and it is not contested). The list shows how many are left, the restock time, the team limit and the wait before your next request.
- **Right click** a vehicle in that list to choose its equipment. It is fitted to vehicles you take from a depot, and to vehicles at your base when you are the first to board. NPC vehicles and the empty ones placed at flags stay standard.
- During a match, `/mw menu` lets you collect a vehicle from a depot within 60 m. It needs the `modernwarfare.menu.match` permission (operators by default) and is blocked for 5 seconds after taking damage.
- In **Breakthrough**, both teams deploy from the flags one step behind the ones being fought over. With no flag behind (the attackers' first sector and the defenders' last), you deploy from your base.
- Every flag has a **supply point** (crates with a sign). At a flag your team holds, or at your base, infantry standing nearby slowly get magazines and class gear back. Vehicles parked next to it repair themselves and refill their ammo.
- Vehicles always appear at fixed spots around each flag. Those at your base and at the flags are replaced some time after they are destroyed.
- One empty vehicle is placed at each flag when the match starts. Either team can take it, and it is not replaced. You can also steal enemy vehicles when nobody is inside.
- Only allies' names are visible. Squadmates' names, and those of vehicles with allies inside, show through walls. Kills and deaths are logged in chat.
- When you are hit, a red mark around the center of the screen points to where the shot came from.
- **Melee weapons** kill outright only with a full swing from behind. After that you need 5 seconds before the next one, and until then hits from behind do normal damage. The kill also alerts nearby enemies. From the front it takes several hits. NPCs only hear you behind them if you sprint close by.
- **Outside the combat area** you take damage every second after a 5-second grace period. It grows the longer you stay, and there is no grace period beyond 60 blocks. Aircraft may fly up to 400 blocks outside. While you are in a vehicle, the vehicle takes the damage.
- Leaving an aircraft in flight opens a parachute, which comes off when you land.
- After the match, the best moment is replayed (PLAY OF THE GAME). Only kills made on foot count. A **results board** then shows for 15 seconds, with the top 16 of each team and your own rank.
- When your health runs out you are **downed** instead of dying at once. For 30 seconds, a squadmate or a medic can revive you by staying close while sneaking or prone. A squadmate takes 5 seconds and restores 3 hearts, and a medic takes 2.5 seconds and restores half your health. Direct hits from tank guns, and damage taken inside a vehicle, kill outright. You can give up while downed to go to the deploy screen. NPCs revive each other, and players too.
- Press **Q** in a match to open the radio (quick chat): attack or defend a flag, regroup, enemy spotted, need a medic and more. NPC squadmates follow their leader's orders, and "enemy spotted" marks the enemy you are looking at for your team only.
- Squads have up to 4 members. You can deploy on a squadmate, and the leader can set a target flag with `/mw squad`.
- NPC names start with **(AI)**. Each one has its own skill, which affects aim, reaction time and use of cover.
- NPCs advance while firing and run to nearby cover when they are in danger. After firing from cover they push forward again. They throw grenades at hidden enemies, attack and defend flags, use anti-tank rockets and drive combat vehicles. Right click a vehicle driven by an allied NPC to take the driver's seat.
- Large vehicles climb steps of up to 2 blocks, small ones 1.5. When only one corner catches on something, they steer around it. In a match they also crush leaves, fences, glass panes and similar light objects.
- Moving ground vehicles run over enemies in their path and push allies aside. Direct hits from tank guns kill infantry outright, and the blast is dangerous several blocks away.
- Smoke grenades form a dense cloud that you cannot see through, about 6 blocks in radius.
- Your items, location and health are saved before you join, and restored when the match ends, when you leave or when you reconnect.
- The `mw_<map>` worlds are created for each match and closed without saving afterwards.

## Commands and permissions

| Command | Description |
| --- | --- |
| `/mw play` | Host or join a match, or open the deploy screen |
| `/mw lobby` | Go to the lobby world |
| `/mw join` / `/mw leave` | Join (add `blue` or `red` to choose a team) / Leave |
| `/mw squad` / `/mw s <text>` | Squad screen / Squad chat (outside a match: the squad forming screen and chat to that squad) |
| `/mw radio` | Radio. `/mw radio enemy` sends a call directly (`/mw r` also works) |
| `/mw prone` | Go prone or get up |
| `/mw map` | Switch the minimap between the zoomed view and the whole map |
| `/mw stop` | End the match (admin) |
| `/mw gun` | Change the attachments on the gun you are holding |
| `/mw garage` | Choose vehicle equipment. `/mw garage m1a2` opens that vehicle directly |
| `/mw menu` | Armory. Shift+click a vehicle to place it in front of you, or right click it to choose its equipment. During a match, collects vehicles (needs permission) |
| `/mw give` / `/mw spawn` | Give an item / Spawn a vehicle |
| `/mw pack` | Send the resource pack again |
| `/mw list` / `/mw clear` / `/mw reload` | List / Remove all vehicles / Reload the settings |
| `/mw lang` | Show your language and the ones you can choose |
| `/mw lang <code>` / `/mw lang auto` | Change your own language / Follow your client again |
| `/mw lang export <code>` | Write a language file to translate (admin) |
| `/mw newyear` | Try the New Year countdown and fireworks now (admin) |
| `/mw update` | Replace settings files from an older version, keeping the values you changed (admin) |

| Permission | Default | Description |
| --- | --- | --- |
| `modernwarfare.use` | Everyone | Use weapons and gear |
| `modernwarfare.play` | Everyone | Join matches |
| `modernwarfare.host` | Everyone | Start matches |
| `modernwarfare.menu` | Everyone | Open the armory |
| `modernwarfare.menu.match` | OP | Use `/mw menu` during a match |
| `modernwarfare.free` | OP | Take items without materials |
| `modernwarfare.admin` | OP | give / spawn / clear / reload / newyear / lang export |

## Configuration

Main settings in `config.yml`:

- `language`: the server language. `ja_jp` (Japanese, the default), `en_us` (English) or one you add
- `language-per-player`: whether each player sees their own language (on by default)

A server updated from an older version does not get the `language` and `language-per-player` lines added to its `config.yml`. To change them, write them in yourself (without them the defaults apply).
- `break-blocks`: whether explosions damage terrain (off by default)
- `autonomous.target-players`: whether automatic weapons also target players who are not allies (off by default). Allies are the owner and players on the same scoreboard team
- `remote.range`: how far away you can control unmanned vehicles
- `hold-to-fire`: allow holding left click for automatic fire while aiming at the sky (see Limitations)
- `game.*`: team size, NPC skill and how much it varies (`bot-skill`, `bot-skill-spread`), NPC damage, how long the results show (`result-seconds`), time limit, tickets, capture speed and more
- `lobby.*`: whether to use the lobby world, move everyone there on join, and add them to matches automatically
- `game.kill-log`: combat log in chat (`players` for events involving players, `all` to also include NPC-only events)
- `game.downed`: whether players are downed, how long they last, revive times, restored health and the damage that kills outright
- `game.depots` / `front-depot` / `vehicle-limit` / `vehicle-cooldown`: which flags offer vehicles and how many, team limits and waiting time
- `game.supply-repair`: share of a vehicle's health restored each second at a supply point
- `game.wild-vehicles`: number and types of empty vehicles placed at flags when a match starts
- `new-year.*`: New Year countdown and fireworks: date and time (`time`, `'01-01 00:00'` by default), time zone (`zone`, e.g. `Asia/Tokyo`; empty uses the server clock), length of the countdown and fireworks, whether the new year's number is drawn in the sky (`sky-number`), and whether each player's sky turns to night meanwhile. The fireworks hurt no one
- `vehicles.scale`: size of vehicles and aircraft (1.25 by default)
- `vehicles.max-per-player`: how many vehicles each player can place

Stats such as damage, speed, durability and crafting materials are in `weapons.yml`, `vehicles.yml`, `items.yml`, `guns.yml` (additional guns), `attachments.yml` and `vehicle_gear.yml` (vehicle equipment), created in the same folder. Run `/mw reload` after editing.

Firing sounds are set by `sound`, `pitch` and `volume` in `weapons.yml`. They carry `volume` × 16 blocks.

When you update from an older version, the old yml files in `plugins/ModernWarfare/` stay, so new guns and attachments are not loaded yet. When someone with the `modernwarfare.admin` permission (operators by default) joins, the plugin asks in chat whether to replace them.

- **Replace, keep my values**: values you changed, entries you added and entries you removed are kept. Everything else is updated.
- **Reset to defaults**: your changes are not kept.
- **Leave as is**: it does not ask again for this version. You can still run `/mw update` at any time.

The original files are saved in `backup/<date>/`. Comments you wrote in the files are not carried over. From the console, use `/mw update keep`, `reset` or `skip`. This covers `weapons.yml`, `guns.yml`, `attachments.yml`, `vehicles.yml`, `vehicle_gear.yml` and `items.yml`. `config.yml` is not replaced, because missing settings fall back to their defaults.

## Adding a translation

Each player sees the game in their own language. It is chosen in this order: the language they picked with `/mw lang <code>`, their client's language, then `language` in `config.yml`. A regional variant without its own translation uses the same language (`en_gb` uses `en_us`). With `language-per-player: false`, everyone sees `language`. Japanese and English are included.

Shared text that everyone sees, such as NPC name tags, and names returned by the API are in the server language. **For an English server, set `language: en_us` in `config.yml` and run `/mw reload`.**

1. Run a command such as `/mw lang export fr_fr`. It writes every line in English to `plugins/ModernWarfare/lang/fr_fr.yml`.
2. Translate the text on the right. `{0}` and `{1}` are replaced with values, and `&a` and `&7` are colors. Lines you leave out appear in English.
3. Run `/mw reload`. Players whose client is in that language now see it (for the server language, also set `language: fr_fr` in `config.yml`). Item names in players' inventories are updated; items lying on the ground or in containers are updated when a player picks them up or closes the container.

In any language other than Japanese, names and descriptions of guns, vehicles and items come from the language file. To change one, edit `lang/<code>.yml` instead of `guns.yml` or the other item config files.

When a new version adds text, run the same command again. It keeps your translations and adds only the missing lines. You can also change the included text: write it out with `/mw lang export en_us` and edit it.

To have your translation included in the next version, send a pull request that adds it to `src/main/resources/lang/`.

## API and add-ons

Other plugins can create items and vehicles, start matches, listen to events such as kills, and add guns and vehicles. An add-on is an ordinary plugin that uses this API. For a full example, see [ModernWarfare WW2](https://github.com/MAIOTAchannel/ModernWarfareWW2), which adds eight Second World War maps with period weapons and vehicles. See [docs/API.md](docs/API.md), which includes the Maven and Gradle setup.

## Limitations

- Holding left click is detected from arm swings, which the client only sends while pointing at a block. When you aim at the sky or far away, on foot or in a vehicle, the plugin places an invisible block, seen only by you, in front of your aim. A thin outline may appear there. Set `hold-to-fire: false` to turn this off (you then fire one shot per click at the sky).
- Holding to fire does not work in Adventure mode. Matches use Survival mode.
- NPCs walk only on the ground and ground floors, and do not climb stairs. They do not fly aircraft.
- Prone works by placing a ceiling above you that is hidden from you. You may be unable to climb steps while prone.
- Prone and sliding work only in matches, in the lobby world or while holding a gun.
- Only one match can run at a time.
- Sound effects are heard only by players who accepted the resource pack.
- Everyone in the same vehicle shares one seat position, and their bodies are hidden.
- Bullets hit the vehicle's body, but people on foot can walk through vehicles.
- Planes can only fly through loaded chunks. With a low `view-distance` or `simulation-distance`, they may stop at high speed.

## Development

The resource pack is generated, so it is not in the repository. **Create it with `tools/build.py` before building.**

```powershell
pip install numpy pillow
python tools/build.py --no-preview
.\build.cmd
```

The jar is written to `target/`. You need JDK 25, Maven, Python 3 and ffmpeg. Set the environment variables `MW_JDK` (JDK folder) and `MW_MVN` (path to `mvn.cmd`). Models are in `tools/models/*.py` and sound effects in `tools/sounds.py`. After editing them, run the same steps again.

- `blueprints/`: three-view drawings of every model
- `tools/soldiers.py`: NPC skins (`--sheet` creates an overview image)
- `src/main/java/work/maiotanet/modernwarfare/maps/`: match map generators
- `tools/sounds.py`: sound synthesis (`--sheet` writes waveforms to `build/preview/_sounds.png`)
- `resourcepack/`: contents of the generated resource pack
- `tools/lang.py check`: finds missing lines and mismatched `{0}` in the language files
- `examples/addon/`: example add-on that uses the API
- `tools/camera/`: capture client and scene list for the trailer
- `tools/servertest/run.sh <stage>`: automated tests on a real server. Stages: `ground air guns auto dog`, all guns `arms0` to `arms9`, all vehicles `motor0` to `motor7`, matches `warc_<map>` and `warb_<map>`, lobby `lobby` and `lobby2`, lobby squads and the Tab list `squad`, the public API, example add-on and language files `api`, movement `stance`, map overviews `chart`, 128-soldier load `bigc<map>`, match length `longc0<map>` (run in Git Bash, needs `run/spigot-26.3.jar`)

## License

[MIT License](LICENSE)

---

This is an unofficial plugin. It is not affiliated with Mojang Studios or Microsoft. Names of real weapons are used for description only and do not imply approval by, or any partnership with, their manufacturers.
