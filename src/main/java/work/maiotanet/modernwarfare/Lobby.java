package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import work.maiotanet.modernwarfare.maps.LobbyWorld;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 試合を待つ専用ワールドと射撃場。元の持ち物は退避してあり、ここで配る銃や車両は外へ持ち出せない */
final class Lobby implements Listener {
    private static final String NAME = "mw_lobby";
    private static final String LAYOUT = "2";                   // 地形を変えたら上げる。古い地形のチャンクは作り直す
    private static final String[] TARGET_CARS = {"truck", "tank", "ifv"};

    /** 撃つと威力と距離が出て、倒れても起き上がる標的 */
    private static final class Dummy {
        Location home;
        Mannequin body;
        double damage, sway;
        int downUntil, hitAt;
    }

    private final ModernWarfarePlugin plugin;
    private final Game game;
    private World world;
    private final List<Dummy> dummies = new ArrayList<>();
    private final Vehicle[] cars = new Vehicle[TARGET_CARS.length];
    private final int[] carAt = new int[TARGET_CARS.length];
    private final Set<UUID> moving = new HashSet<>(), late = new HashSet<>();

    Lobby(ModernWarfarePlugin plugin, Game game) {
        this.plugin = plugin;
        this.game = game;
    }

    boolean enabled() { return plugin.getConfig().getBoolean("lobby.enabled", true); }
    boolean in(Entity e) { return world != null && e.getWorld() == world; }
    /** 持ち物を退避して待機しているか */
    boolean holds(Player p) { return in(p) && game.stored(p); }
    List<Player> players() { return world == null ? List.of() : world.getPlayers().stream().filter(this::holds).toList(); }

    /** サーバー起動時に作っておき、待機中に抜けた人が同じ場所へ戻れるようにする */
    void start() { if (enabled()) open(); }

    private boolean open() {
        if (world != null) return true;
        java.io.File main = Bukkit.getWorlds().getFirst().getWorldFolder();
        java.io.File dir = new java.io.File(main.getName().equals("overworld") ? main.getParentFile() : Bukkit.getWorldContainer(), NAME);       // Paper の 26.1 以降は world/dimensions/minecraft/ に並べて置く
        renew(dir);
        world = new WorldCreator(NAME).environment(World.Environment.NORMAL).generator(new LobbyWorld()).generateStructures(false).seed(1).createWorld();
        if (world == null) return false;
        try { java.nio.file.Files.writeString(new java.io.File(dir, "mw_layout.txt").toPath(), LAYOUT); } catch (java.io.IOException e) { plugin.getLogger().warning(Lang.t("log.game.lobby-version", e.getMessage())); }
        world.setAutoSave(false);
        Platform.off(world, "spawn_mobs", "advance_time", "advance_weather", "locator_bar", "show_advancement_messages", "raids", "mob_griefing", "spawn_wandering_traders", "spawn_patrols", "spawn_phantoms");
        Platform.rule(world, "keep_inventory", true);
        Platform.rule(world, "immediate_respawn", true);
        Platform.rule(world, "random_tick_speed", 0);
        world.setTime(5000);
        world.setStorm(false);
        for (int x = -28; x <= 76; x += 16) for (int z = -32; z <= 120; z += 16) world.addPluginChunkTicket(x >> 4, z >> 4, plugin);      // 標的が消えないよう読み込んだままにする
        text(0.5, 3.6, -0.5, 1.6f, () -> Lang.t("lobby.sign.range"));
        text(0.5, 3.4, -20.5, 1.4f, () -> Lang.t("lobby.sign.world"));
        text(26.5, 3.6, 5.5, 1.4f, () -> Lang.t("lobby.sign.yard"));
        for (Location l : LobbyWorld.vehicleTargets(world)) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) world.addPluginChunkTicket((l.getBlockX() >> 4) + x, (l.getBlockZ() >> 4) + z, plugin);
        for (int r : LobbyWorld.RANGES) text(-19.0, 1.4, r + 0.5, 2.2f, () -> ChatColor.YELLOW + "" + r + "m");
        for (int i = 0; i < LobbyWorld.LANES.length; i++) for (int j = 0; j < LobbyWorld.RANGES.length; j++) {
            Dummy d = new Dummy();
            d.home = new Location(world, LobbyWorld.LANES[i] + 0.5 + (j - 2) * 1.3, LobbyWorld.FLOOR, LobbyWorld.RANGES[j] + 0.5, 180, 0);
            d.sway = i % 2 == 1 && (j == 1 || j == 2) ? 2.2 : 0;           // 2・4番レーンの中距離は左右に動く
            dummies.add(d);
        }
        return true;
    }

    /** 前の版の地形で保存されたチャンクを消し、新しい地形で作り直させる(この世界は保存しないので、失われる変更はない) */
    private void renew(java.io.File dir) {
        if (!dir.isDirectory()) return;
        try {
            java.nio.file.Path mark = dir.toPath().resolve("mw_layout.txt");
            if (java.nio.file.Files.exists(mark) && java.nio.file.Files.readString(mark).trim().equals(LAYOUT)) return;
            List<java.nio.file.Path> old;
            try (java.util.stream.Stream<java.nio.file.Path> s = java.nio.file.Files.walk(dir.toPath())) {
                old = s.filter(f -> f.getFileName().toString().matches("r\\.-?\\d+\\.-?\\d+\\.mca")).toList();
            }
            for (java.nio.file.Path f : old) java.nio.file.Files.delete(f);
            if (!old.isEmpty()) plugin.getLogger().info(Lang.t("log.game.lobby-renew"));
        } catch (java.io.IOException e) { plugin.getLogger().warning(Lang.t("log.game.lobby-renew-failed", e.getMessage())); }
    }

    private void text(double x, double y, double z, float size, java.util.function.Supplier<String> s) {
        Sign.spawn(plugin, new Location(world, x, LobbyWorld.FLOOR + y, z), t -> {
            t.setBillboard(Display.Billboard.VERTICAL);
            t.setShadowed(true);
            t.setLineWidth(400);
            t.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
            t.setBrightness(new Display.Brightness(15, 15));
            t.setViewRange(3);
            t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size), new Quaternionf()));
        }, s, null);
    }

    // ------------------------------------------------------------ 出入り
    /** サーバーへ参加した人を待機ワールドへ移す。移したら true */
    boolean joined(Player p) {
        if (!enabled() || !plugin.getConfig().getBoolean("lobby.on-join", true)) return false;
        if (p.isDead()) { late.add(p.getUniqueId()); return true; }      // 死亡画面のまま参加した人は、復帰してから移す
        return enter(p);
    }

    /** 持ち物を退避して待機ワールドへ。すでに退避済みならそのまま移す */
    boolean enter(Player p) { return Lang.as(p, () -> admit(p)); }

    private boolean admit(Player p) {
        if (!enabled() || !open() || p.isDead()) return false;
        p.closeInventory();
        plugin.vehicles().remote().cut(p);
        p.leaveVehicle();
        plugin.guns().lower(p);
        boolean kept = game.stored(p);
        if (!kept && !game.store(p)) return false;
        moving.add(p.getUniqueId());
        boolean ok;
        try { ok = p.teleport(LobbyWorld.spawn(world)); } finally { moving.remove(p.getUniqueId()); }
        if (!ok) { if (!kept) game.restore(p); return false; }
        for (PotionEffect e : p.getActivePotionEffects()) p.removePotionEffect(e.getType());
        p.setGameMode(GameMode.SURVIVAL);
        p.setInvulnerable(false);
        p.setFireTicks(0);
        p.setFallDistance(0);
        p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
        p.setFoodLevel(20);
        p.setSaturation(20);
        equip(p);
        boolean playing = game.match() != null && game.match().phase != Match.Phase.ENDED;
        p.sendMessage(ChatColor.GOLD + "[MW] " + ChatColor.WHITE + Lang.t(playing ? "lobby.welcome-playing" : "lobby.welcome"));
        return true;
    }

    /** 元の場所と持ち物へ戻す */
    boolean leave(Player p) {
        if (!in(p)) return false;
        depart(p);
        p.closeInventory();
        moving.add(p.getUniqueId());
        try {
            if (game.stored(p)) game.restore(p);
            else p.teleport(Bukkit.getWorlds().getFirst().getSpawnLocation());
        } finally { moving.remove(p.getUniqueId()); }
        return true;
    }

    /** 待機ワールドを出る前の片付け: 降ろして、試乗用に出した車両を消す */
    void depart(Player p) {
        if (!in(p)) return;
        plugin.vehicles().remote().cut(p);
        p.leaveVehicle();
        plugin.guns().lower(p);
        sweep(p.getUniqueId());
        if (!plugin.isEnabled()) return;            // 停止処理の中では予約できない。移動は leave が許す
        moving.add(p.getUniqueId());                // 直後の移動だけを許す
        Bukkit.getScheduler().runTask(plugin, () -> moving.remove(p.getUniqueId()));
    }

    private int sweep(UUID owner) {
        int n = 0;
        for (Vehicle v : plugin.vehicles().all()) if (v.world() == world && owner.equals(v.owner())) { plugin.vehicles().discard(v); n++; }
        return n + plugin.dogs().clearOwned(world, owner);
    }

    /** 待機ワールドでは車両区画の中にだけ車両を出せる。出せなければ知らせて false */
    boolean allows(Player p, Location at, Defs.VehicleDef d) {
        if (world == null || at.getWorld() != world || LobbyWorld.yard(at, Math.min(d.len(), d.wid()) / 2 + 1)) return true;
        Lang.send(p, () -> ChatColor.RED + Lang.t("lobby.yard-only"));
        return false;
    }

    /** 待機ワールドで、しゃがみ+右クリックした自分の車両を消す。消したら true */
    boolean tidy(Player p, Vehicle v) {
        if (!in(p) || !p.isSneaking() || v.target) return false;
        if (!p.getUniqueId().equals(v.owner()) && !p.hasPermission("modernwarfare.admin")) return false;
        if (!v.riders().isEmpty()) { Lang.as(p, () -> Items.hud(p, ChatColor.RED + Lang.t("lobby.occupied"))); return true; }
        plugin.vehicles().discard(v);
        p.playSound(p, "modernwarfare:vehicle.pack", SoundCategory.PLAYERS, 1, 1);
        Lang.as(p, () -> Items.hud(p, ChatColor.GREEN + Lang.t("lobby.removed", v.def().name())));
        return true;
    }

    private void equip(Player p) {
        PlayerInventory inv = p.getInventory();
        inv.clear();
        p.setItemOnCursor(null);
        Kit kit = game.loadouts().kit(p.getUniqueId());
        inv.setItem(0, game.loadouts().build(p.getUniqueId(), game.loadouts().gun(p.getUniqueId(), kit)));
        inv.setItem(1, game.loadouts().build(p.getUniqueId(), game.loadouts().sidearm(p.getUniqueId(), (Side) null)));
        inv.setItem(2, tool(Material.WHITE_BANNER, "party"));
        inv.setItem(4, tool(Material.SMITHING_TABLE, "kit"));
        second(p, kit);
        inv.setItem(5, tool(Material.BARRIER, "tidy"));
        inv.setItem(6, tool(Material.CHEST, "armory"));
        inv.setItem(7, tool(Material.NETHER_STAR, "play"));
        inv.setItem(8, tool(Material.OAK_DOOR, "leave"));
        inv.setHeldItemSlot(0);
        supply(p);
    }

    /** 選んだ兵科の武器に持ち替える(待機場にいるときだけ) */
    void refit(Player p) {
        if (!holds(p)) return;
        Lang.as(p, () -> {
            Kit kit = game.loadouts().kit(p.getUniqueId());
            plugin.guns().lower(p);
            p.getInventory().setItem(0, game.loadouts().build(p.getUniqueId(), game.loadouts().gun(p.getUniqueId(), kit)));
            p.getInventory().setItem(1, game.loadouts().build(p.getUniqueId(), game.loadouts().sidearm(p.getUniqueId(), (Side) null)));
            second(p, kit);
            supply(p);
        });
    }

    /** 3番の枠: 兵科の発射器 */
    private void second(Player p, Kit kit) {
        PlayerInventory inv = p.getInventory();
        if (kit.second != null) { inv.setItem(3, game.loadouts().build(p.getUniqueId(), game.loadouts().second(p.getUniqueId(), kit))); return; }
        Defs.ItemDef d = plugin.items().def(inv.getItem(3));
        if (d != null && d.type().equals("gun") && d.data().getString("class", "").equals("launcher")) inv.setItem(3, null);
    }

    static boolean tool(ModernWarfarePlugin plugin, ItemStack st) { return st.hasItemMeta() && st.getItemMeta().getPersistentDataContainer().has(plugin.key("lobby"), PersistentDataType.STRING); }

    private ItemStack tool(Material m, String id) {
        ItemStack st = new ItemStack(m);
        ItemMeta im = st.getItemMeta();
        im.getPersistentDataContainer().set(plugin.key("lobby"), PersistentDataType.STRING, id);
        label(im, id);
        im.setItemModel(plugin.key("ui_" + id));
        st.setItemMeta(im);
        return st;
    }

    /** 道具の名前と説明。言語を変えたときにも使う */
    static void label(ItemMeta im, String id) {
        String name = switch (id) {
            case "party" -> Lang.t("party.name");
            case "kit" -> Lang.t("lobby.tool.kit");
            case "tidy" -> Lang.t("lobby.tool.tidy");
            case "armory" -> Lang.t("lobby.tool.armory");
            case "play" -> Lang.t("lobby.tool.play");
            default -> Lang.t("lobby.tool.leave");
        };
        String desc = switch (id) {
            case "party" -> Lang.t("lobby.tool.party-desc");
            case "kit" -> Lang.t("lobby.tool.kit-desc");
            case "tidy" -> Lang.t("lobby.tool.tidy-desc");
            case "armory" -> Lang.t("lobby.tool.armory-desc");
            case "play" -> Lang.t("menu.open.desc");
            default -> Lang.t("lobby.tool.leave-desc");
        };
        im.setItemName(ChatColor.YELLOW + Lang.t("lobby.tool.label", name));
        im.setLore(List.of(ChatColor.GRAY + desc));
    }

    /** 手に持った銃の弾を切らさない */
    private void supply(Player p) {
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null || !d.type().equals("gun")) return;
        String a = d.data().getString("ammo", "");
        ItemStack st = plugin.items().count(p, a) < 3 ? plugin.items().create(a) : null;
        if (st == null) return;
        st.setAmount(Math.min(8, st.getMaxStackSize()));
        p.getInventory().addItem(st);
    }

    // ------------------------------------------------------------ 毎 tick
    void tick(int now) {
        if (world == null || world.getPlayers().isEmpty()) return;
        for (Dummy d : dummies) target(d, now);
        if (now % 20 != 0) return;
        Location[] at = LobbyWorld.vehicleTargets(world);
        for (int i = 0; i < cars.length; i++) {
            if (cars[i] != null && !cars[i].removed()) { carAt[i] = now + 100; continue; }
            if (now < carAt[i]) continue;
            cars[i] = plugin.vehicles().create(TARGET_CARS[i], at[i], null, null);
            if (cars[i] != null) cars[i].target = true;
        }
        for (Player p : world.getPlayers()) {
            if (now % 40 == 0 && holds(p)) Lang.as(p, () -> supply(p));
            Location l = p.getLocation();
            if (p.getGameMode() == GameMode.SPECTATOR || LobbyWorld.inside(l)) continue;
            if (plugin.vehicles().riding(p) != null && l.distanceSquared(LobbyWorld.spawn(world)) < 800 * 800 && l.getY() > 0) continue;       // 航空機の試乗
            p.leaveVehicle();
            p.setFallDistance(0);
            p.teleport(LobbyWorld.spawn(world));
        }
    }

    private void target(Dummy d, int now) {
        if (d.body == null || !d.body.isValid()) {
            if (now < d.downUntil) return;
            d.damage = 0;
            d.body = world.spawn(d.home, Mannequin.class, m -> {
                m.setPersistent(false);
                m.setGravity(false);
                m.setImmovable(true);
                Platform.hideDescription(m);
                m.setCustomNameVisible(false);
                Platform.skin(m, UUID.randomUUID(), "mw_target", plugin.key("entity/soldier/red_assault"));
                m.addScoreboardTag("mw_target");
            });
        }
        if (d.downUntil > now) return;
        if (d.body.getPose() != Pose.STANDING) { d.body.setPose(Pose.STANDING); d.damage = 0; }
        if (d.damage > 0 && now - d.hitAt > 100) d.damage = 0;
        if (d.sway > 0) {
            Location l = d.home.clone().add(Math.sin(now * 0.035 + d.home.getX()) * d.sway, 0, 0);
            d.body.teleport(l);
        }
    }

    // ------------------------------------------------------------ イベント
    @EventHandler(priority = EventPriority.LOW)
    public void onDamage(EntityDamageEvent e) {
        if (!in(e.getEntity())) return;
        if (e.getEntity() instanceof Player) { if (e.getCause() != EntityDamageEvent.DamageCause.KILL) e.setCancelled(true); return; }
        if (!e.getEntity().getScoreboardTags().contains("mw_target")) return;
        e.setCancelled(true);
        Dummy d = dummies.stream().filter(x -> e.getEntity().equals(x.body)).findFirst().orElse(null);
        int now = plugin.now();
        if (d == null || d.downUntil > now) return;
        d.damage += e.getDamage();
        d.hitAt = now;
        Entity by = e.getDamageSource().getCausingEntity() != null ? e.getDamageSource().getCausingEntity() : Ballistics.culprit();
        boolean down = d.damage >= 20;
        if (by instanceof Player p) {
            Lang.as(p, () -> Items.notice(p, ChatColor.YELLOW + Lang.t(down ? "lobby.hit-down" : "lobby.hit", String.format("%.1f", e.getDamage()), Math.round(p.getLocation().distance(d.body.getLocation())))));
            if (down) p.playSound(p, "modernwarfare:hit.head", SoundCategory.MASTER, 0.8f, 1);
        }
        if (down) {
            d.body.setPose(Pose.SLEEPING);
            d.downUntil = now + 40;
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (!in(p) || e.getItem() == null || !e.getItem().hasItemMeta() || e.getAction() == Action.PHYSICAL) return;
        String id = e.getItem().getItemMeta().getPersistentDataContainer().get(plugin.key("lobby"), PersistentDataType.STRING);
        if (id == null || plugin.vehicles().controlling(p) != null) return;         // 乗っている間は席の一覧が見えているので、道具は使わない
        e.setUseItemInHand(Event.Result.DENY);
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Bukkit.getScheduler().runTask(plugin, () -> Lang.as(p, () -> {
            if (in(p) && id.equals("tidy")) {
                plugin.vehicles().remote().cut(p);
                int n = sweep(p.getUniqueId());
                Items.hud(p, n == 0 ? ChatColor.GRAY + Lang.t("lobby.nothing") : ChatColor.GREEN + Lang.t("lobby.removed-count", n));
                if (n > 0) p.playSound(p, "modernwarfare:vehicle.pack", SoundCategory.PLAYERS, 1, 1);
            } else if (in(p) && id.equals("kit")) game.menu().armory(p);
            else if (in(p) && id.equals("party")) game.menu().party(p);
            else if (in(p)) p.performCommand(switch (id) { case "armory" -> "mw menu"; case "play" -> "mw play"; default -> "mw leave"; });
        }));
    }

    /** 配った物を持ったまま、ほかのワールドへ移れないようにする */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        if (e.getTo() == null || e.getTo().getWorld() == world || moving.contains(p.getUniqueId()) || !holds(p)) return;
        e.setCancelled(true);
        p.sendMessage(ChatColor.RED + Lang.t("lobby.use-leave"));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        if (holds(p)) e.setRespawnLocation(LobbyWorld.spawn(world));
        else if (late.remove(p.getUniqueId())) Bukkit.getScheduler().runTask(plugin, () -> { if (p.isOnline() && game.fighter(p) == null) enter(p); });
        else if (game.stored(p) && game.fighter(p) == null) Bukkit.getScheduler().runTask(plugin, () -> { if (p.isOnline() && !holds(p) && game.stored(p)) game.restore(p); });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        late.remove(e.getPlayer().getUniqueId());
        Items.forget(e.getPlayer());
        if (in(e.getPlayer())) sweep(e.getPlayer().getUniqueId());
    }

    @EventHandler public void onExplode(EntityExplodeEvent e) { if (in(e.getEntity())) e.blockList().clear(); }
    @EventHandler public void onBlockExplode(BlockExplodeEvent e) { if (e.getBlock().getWorld() == world) e.blockList().clear(); }
    @EventHandler public void onChange(EntityChangeBlockEvent e) { if (in(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void onSpawn(CreatureSpawnEvent e) { if (in(e.getEntity()) && e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL) e.setCancelled(true); }

    void shutdown() {
        if (world == null) return;
        for (Player p : world.getPlayers()) leave(p);
        for (Vehicle v : plugin.vehicles().all()) if (v.world() == world) plugin.vehicles().discard(v);
        plugin.dogs().clearWorld(world);
        for (Dummy d : dummies) if (d.body != null) d.body.remove();
        dummies.clear();
        world.removePluginChunkTickets(plugin);
        Sign.clear(world);
        Bukkit.unloadWorld(world, false);
        world = null;
    }
}
