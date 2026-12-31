package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.MapGenerator;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;

/** 対戦の窓口: 開催・参加・陣営の判定・持ち物の退避 */
public final class Game implements Listener {
    private static final String WORLD = "mw_";

    private final ModernWarfarePlugin plugin;
    private final Loadouts loadouts;
    private final GameMenu menu;
    private final java.util.Map<String, MapGenerator> generators = new java.util.HashMap<>();
    private final Lobby lobby;
    private Match match;
    private boolean stopping;
    private final Tab tab;
    final List<Party> parties = new java.util.ArrayList<>();

    Game(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        loadouts = new Loadouts(plugin);
        menu = new GameMenu(plugin, this);
        lobby = new Lobby(plugin, this);
        tab = new Tab(this);
        Lang.listen(plugin, menu);
        Lang.listen(plugin, lobby);
    }

    Match match() { return match; }
    Loadouts loadouts() { return loadouts; }
    GameMenu menu() { return menu; }
    Lobby lobby() { return lobby; }
    Tab tab() { return tab; }
    int now() { return plugin.now(); }
    /** 保存しない専用ワールド(試合場・待機ワールド)か */
    static boolean temporary(World w) { return w.getName().startsWith(WORLD); }

    void tick() {
        lobby.tick(plugin.now());
        if (match != null) match.tick(plugin.now());
        if (plugin.now() % 20 == 0) { tab.tick(); Sign.tick(); }
        if (plugin.now() % 600 == 0) loadouts.save();
    }

    // ------------------------------------------------------------ 陣営
    Fighter fighter(UUID id) { return match == null ? null : match.fighter(id); }
    Fighter fighter(Entity e) { return e == null ? null : fighter(e.getUniqueId()); }
    Side side(UUID id) { Fighter f = fighter(id); return f == null ? null : f.side; }
    Side side(Entity e) { return e == null ? null : side(e.getUniqueId()); }

    boolean allied(Entity a, Entity b) {
        if (match == null || a == b) return false;
        Side s = origin(a);
        return s != null && s == side(b);
    }

    /** 攻撃した者の陣営。倒れた NPC や退出した人も、撃った時の陣営で答える */
    Side origin(Entity e) { Fighter f = source(e); return f == null ? null : f.side; }

    private Fighter source(Entity e) {
        if (match == null || e == null) return null;
        Fighter f = fighter(e);
        return f != null ? f : match.past.get(e.getUniqueId());
    }

    /** 対戦中の持ち主から見て敵か。対戦と無関係なら null */
    Boolean hostile(Entity e, UUID owner) {
        if (match == null || e.getWorld() != match.world) return null;       // 試合場の外では普段どおりに扱う
        Side s = side(owner);
        if (s == null) return null;
        Fighter f = fighter(e);
        return f != null && f.present() && f.side != s;
    }

    void kill(Bot b, Entity by) { if (match != null) match.kill(b, source(by)); }

    void wrecked(Vehicle v, Entity by) {
        Fighter f = fighter(by);
        if (v.side == null || f == null || f.side == v.side) return;
        match.reward(f, 150, () -> Lang.t("game.wrecked-reward", v.def().name()));
        Side was = v.side;
        if (f instanceof Trooper) match.log(() -> Lang.t("game.wrecked", f.side.chat + f.name, was.chat, was.label(), v.def().name()));
    }

    // ------------------------------------------------------------ 開催と参加
    /** 登録が外れた地図の地形を捨てる */
    void forget(String map) { generators.remove(map); }

    void start(Player host, MapDef map, Match.Mode mode, int size) { Lang.as(host, () -> open(host, map, mode, size)); }

    private void open(Player host, MapDef map, Match.Mode mode, int size) {
        if (!host.hasPermission("modernwarfare.host") || !host.hasPermission("modernwarfare.play")) { host.sendMessage(ChatColor.RED + Lang.t("common.no-permission")); return; }
        if (match != null) { host.sendMessage(ChatColor.RED + Lang.t("game.already")); return; }
        if (work.maiotanet.modernwarfare.maps.Maps.get(map.id()) != map) { host.sendMessage(ChatColor.RED + Lang.t("game.world-failed")); return; }      // 画面を開いている間に、アドオンが外れた
        String name = WORLD + map.id();
        World old = Bukkit.getWorld(name);
        if (old != null && (!old.getPlayers().isEmpty() || !Bukkit.unloadWorld(old, false))) { host.sendMessage(ChatColor.RED + Lang.t("game.cleaning")); return; }
        MapGenerator g = generators.computeIfAbsent(map.id(), k -> new MapGenerator(map));
        World w = new WorldCreator(name).environment(World.Environment.NORMAL).generator(g).generateStructures(false).seed(1).createWorld();
        if (w == null) { host.sendMessage(ChatColor.RED + Lang.t("game.world-failed")); return; }
        w.setAutoSave(false);
        Nms.tracking(w, 160);
        Platform.off(w, "spawn_mobs", "advance_time", "advance_weather", "natural_health_regeneration", "locator_bar", "show_advancement_messages", "raids", "mob_griefing", "spawn_wandering_traders", "spawn_patrols", "spawn_phantoms");
        Platform.rule(w, "immediate_respawn", true);
        Platform.rule(w, "keep_inventory", true);
        Platform.rule(w, "random_tick_speed", 0);
        Platform.rule(w, "max_entity_cramming", 0);        // 味方が密集しても押しつぶされない
        w.setTime(map.time());
        w.setStorm(map.storm());
        match = new Match(plugin, this, map, mode, size, w, g);
        Lang.broadcast(() -> ChatColor.GOLD + "[MW] " + ChatColor.WHITE + Lang.t("game.started", host.getName(), Lang.map(map), mode.label()));
        join(host, null);
        if (match != null && plugin.getConfig().getBoolean("lobby.auto-join", true)) {
            Party own = party(host.getUniqueId());          // 主催者の分隊、ほかの分隊(人数の多い順)、残りの順に入れる
            List<Player> wait = new java.util.ArrayList<>(lobby.players());
            wait.sort(java.util.Comparator.comparingInt((Player p) -> { Party q = party(p.getUniqueId()); return q == null ? 2 : q == own ? 0 : 1; })
                    .thenComparingInt(p -> { Party q = party(p.getUniqueId()); return q == null ? 0 : -q.members.size(); })
                    .thenComparingInt(p -> parties.indexOf(party(p.getUniqueId()))));
            for (Player p : wait) if (p != host && p.hasPermission("modernwarfare.play")) join(p, null);
        }
        if (match != null && match.troopers().isEmpty()) close();
    }

    void join(Player p, Side side) { Lang.as(p, () -> admit(p, side)); }

    private void admit(Player p, Side side) {
        if (match == null || match.phase == Match.Phase.ENDED) { p.sendMessage(ChatColor.RED + Lang.t("game.none")); return; }
        if (match.fighter(p.getUniqueId()) != null) return;
        if (!p.hasPermission("modernwarfare.play")) { p.sendMessage(ChatColor.RED + Lang.t("common.no-permission")); return; }
        if (stored(p) && !lobby.holds(p)) { p.sendMessage(ChatColor.RED + Lang.t("game.not-restored")); return; }
        Trooper t = match.join(p, side);
        if (match == null || match.fighter(p.getUniqueId()) != t) return;        // 試合場へ移れず取りやめた
        if (!t.entered && lobby.enabled() && !lobby.holds(p)) lobby.enter(p);       // 準備の間は待機ワールドで待つ
        p.sendMessage(Lang.t("game.joined", t.side.text(), t.squad.name()));
        t.joined = true;
        ApiImpl.later(new work.maiotanet.modernwarfare.api.event.MatchJoinEvent(match.view(), p, ApiImpl.team(t.side)));
    }

    /** 持ち物を退避して試合場へ移す。準備中は元のワールドで普段どおり動けるので、移る直前に行う */
    boolean enter(Trooper t, Location to) {
        Player p = t.player();
        p.closeInventory();
        plugin.vehicles().remote().cut(p);
        p.leaveVehicle();
        plugin.guns().lower(p);
        boolean kept = stored(p);               // 待機ワールドにいた人は退避済み
        if (p.isDead() || !kept && !store(p)) return false;
        lobby.depart(p);
        t.entered = true;
        if (!p.teleport(to)) {
            t.entered = false;
            if (!kept && !file(p).delete()) plugin.getLogger().warning(Lang.t("log.game.temp-delete", file(p)));
            return false;
        }
        p.getInventory().clear();
        p.setItemOnCursor(null);
        return true;
    }

    private void out(Trooper t, Player p) {
        p.closeInventory();
        p.leaveVehicle();
        plugin.guns().lower(p);
        boolean in = t.entered;
        brace(p, false);
        match.leave(t);
        t.entered = false;
        if (in) { p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard()); if (stopping || !lobby.enter(p)) restore(p); }
        else p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    boolean leave(Player p) {
        if (match == null || !(match.fighter(p.getUniqueId()) instanceof Trooper t)) return false;
        out(t, p);
        if (match.troopers().isEmpty()) close();        // 誰もいなければ終える
        return true;
    }

    void close() {
        if (match == null) return;
        Match m = match;
        if (closing) return;            // 片付けの途中で、もう一度閉じようとした
        closing = true;
        try { shut(m); } finally { closing = false; }
    }

    private boolean closing;

    private void shut(Match m) {
        if (m.phase == Match.Phase.PLAYING) ApiImpl.later(new work.maiotanet.modernwarfare.api.event.MatchEndEvent(m.view(), null));
        for (Trooper t : m.troopers()) {
            Player p = t.player();
            if (p != null) out(t, p); else m.leave(t);
        }
        World main = Bukkit.getWorlds().getFirst();
        for (Player p : m.world.getPlayers()) p.teleport(main.getSpawnLocation());     // 観戦などで残っている人
        m.dispose();
        plugin.throwables().clearWorld(m.world);
        match = null;
        m.phase = Match.Phase.ENDED;        // 後から届くイベントで、終わった試合だと分かるように
        loadouts.save();
        if (!Bukkit.unloadWorld(m.world, false)) plugin.getLogger().warning(Lang.t("log.game.world-close", m.world.getName()));
    }

    void shutdown() {
        stopping = true;                // 停止するときは待機ワールドではなく元の場所と持ち物へ戻す
        close();
        tab.shutdown();
        lobby.shutdown();
        loadouts.save();
    }

    // ------------------------------------------------------------ 持ち物の退避(異常終了しても次の参加時に戻る)
    private File file(Player p) { return new File(plugin.getDataFolder(), "players/" + p.getUniqueId() + ".yml"); }

    boolean stored(Player p) { return file(p).exists(); }

    /** 戻る場所。航空機から降りた直後などで宙にいるなら、真下の地面 */
    private static Location footing(Player p) {
        Location l = p.getLocation();
        if (p.isFlying() || p.getGameMode() == GameMode.SPECTATOR) return l;
        Location d = l.clone();
        while (d.getY() > l.getWorld().getMinHeight()) {
            org.bukkit.block.Block b = d.clone().subtract(0, 1, 0).getBlock();
            if (!b.isPassable() || b.isLiquid()) return l.getY() - d.getY() < 2 ? l : d;
            d.subtract(0, 1, 0);
        }
        return l;
    }

    boolean store(Player p) {
        File f = file(p);
        if (f.exists()) return false;       // 前回の退避を上書きしない
        YamlConfiguration y = new YamlConfiguration();
        Location l = footing(p);
        y.set("world", l.getWorld().getName());
        y.set("at", List.of(l.getX(), l.getY(), l.getZ(), (double) l.getYaw(), (double) l.getPitch()));
        y.set("mode", p.getGameMode().name());
        y.set("health", p.getHealth());
        y.set("food", p.getFoodLevel());
        y.set("saturation", (double) p.getSaturation());
        y.set("level", p.getLevel());
        y.set("exp", (double) p.getExp());
        y.set("flying", p.isFlying());
        y.set("slot", p.getInventory().getHeldItemSlot());
        y.set("effects", List.copyOf(p.getActivePotionEffects()));
        ItemStack[] c = p.getInventory().getContents();
        for (int i = 0; i < c.length; i++) if (c[i] != null) y.set("items." + i, c[i]);
        ItemStack cursor = p.getItemOnCursor();
        if (cursor != null && !cursor.getType().isAir()) y.set("cursor", cursor);
        File tmp = new File(f.getPath() + ".tmp");
        try {
            f.getParentFile().mkdirs();
            y.save(tmp);
            java.nio.file.Files.move(tmp.toPath(), f.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, Lang.t("log.game.store-failed", p.getName()), e);
            return false;
        }
    }

    void restore(Player p) { Lang.as(p, () -> giveBack(p)); }

    private void giveBack(Player p) {
        File f = file(p);
        if (!f.exists()) return;
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(f);
        } catch (Exception e) {
            File keep = new File(f.getPath() + ".broken-" + System.currentTimeMillis());
            plugin.getLogger().log(Level.SEVERE, Lang.t("log.game.load-broken", keep), e);
            f.renameTo(keep);
            return;
        }
        p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        World w = Bukkit.getWorld(y.getString("world", ""));
        List<Double> at = y.getDoubleList("at");
        if (w == null) w = Bukkit.getWorlds().getFirst();
        boolean back = p.teleport(at.size() == 5 && w.getName().equals(y.getString("world")) ? new Location(w, at.get(0), at.get(1), at.get(2), at.get(3).floatValue(), at.get(4).floatValue()) : w.getSpawnLocation());
        if (!back) { plugin.getLogger().warning(Lang.t("log.game.restore-blocked", p.getName())); return; }
        for (PotionEffect e : p.getActivePotionEffects()) p.removePotionEffect(e.getType());
        p.setGameMode(GameMode.valueOf(y.getString("mode", "SURVIVAL")));
        ItemStack[] c = new ItemStack[p.getInventory().getContents().length];
        if (y.isConfigurationSection("items")) for (String k : y.getConfigurationSection("items").getKeys(false)) c[Integer.parseInt(k)] = y.getItemStack("items." + k);
        p.getInventory().setContents(c);
        p.getInventory().setHeldItemSlot(y.getInt("slot"));
        if (y.contains("cursor")) Items.giveOrDrop(p, y.getItemStack("cursor"));
        plugin.items().localize(p);                 // 退避した後に言語が変わっていることがある
        p.setHealth(Math.max(1, Math.min(p.getAttribute(Attribute.MAX_HEALTH).getValue(), y.getDouble("health", 20))));
        p.setFoodLevel(y.getInt("food", 20));
        p.setSaturation((float) y.getDouble("saturation"));
        p.setLevel(y.getInt("level"));
        p.setExp((float) y.getDouble("exp"));
        p.setFireTicks(0);
        p.setFallDistance(0);
        for (Object e : y.getList("effects", List.of())) if (e instanceof PotionEffect x) p.addPotionEffect(x);
        if (p.getAllowFlight() && y.getBoolean("flying")) p.setFlying(true);
        p.saveData();           // 戻した状態を先に保存し、直後に異常終了しても失わないようにする
        if (!f.delete()) plugin.getLogger().warning(Lang.t("log.game.temp-delete", f));
    }

    // ------------------------------------------------------------ イベント
    boolean arena(World w) { return match != null && match.world == w; }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        Fighter f = fighter(e.getEntity());
        if (f == null || f instanceof Trooper t && !t.entered) return;       // 開始前は元の場所にいる
        Entity cause = e.getDamageSource().getCausingEntity();
        Fighter by = source(cause != null ? cause : Ballistics.culprit());
        if (!f.alive || match.phase != Match.Phase.PLAYING || plugin.now() < f.protectUntil || by != null && by != f && by.side == f.side) { e.setCancelled(true); return; }
        if (f instanceof Bot b && (b.vehicle != null || e.getCause() == EntityDamageEvent.DamageCause.SUFFOCATION)) { e.setCancelled(true); return; }
        if (by instanceof Bot && f instanceof Trooper) e.setDamage(e.getDamage() * plugin.getConfig().getDouble("game.bot-damage", 0.45));
        if (by != null && by.down && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) { e.setCancelled(true); return; }      // 倒れたまま殴れない
        f.hurtAt = plugin.now();
        if (by != null && by != f && by.present()) {
            f.hurtFrom = by.location().toVector();
            if (f instanceof Trooper t && t.player() != null) plugin.guns().sting(t.player(), f.hurtFrom);
        }
        double health = ((LivingEntity) e.getEntity()).getHealth();
        if (e.getFinalDamage() >= health && match.rescue.can(f, e, health)) {
            e.setCancelled(true);
            match.rescue.down(f, by);
            return;
        }
        if (e.getFinalDamage() >= health) {
            e.setCancelled(true);               // 死亡画面や倒れる動きを出さず、出撃待ちへ。体はあおむけで少し残す
            match.kill(f, by);
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        Fighter f = fighter(e.getEntity());
        if (!(f instanceof Bot b)) return;
        e.getDrops().clear();
        e.setDroppedExp(0);
        Entity cause = e.getDamageSource().getCausingEntity();
        match.kill(b, source(cause != null ? cause : Ballistics.culprit()));
    }

    /** /kill などで実際に死んだ場合も戦死として扱う */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent e) {
        if (!(fighter(e.getEntity()) instanceof Trooper t) || !t.entered) return;
        e.setKeepInventory(true);
        e.getDrops().clear();
        e.setDeathMessage(null);
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player p = t.player();
            if (p == null || match == null) return;
            if (p.isDead()) Nms.respawn(p);
            if (match.fighter(t.id) == t) match.kill(t, null);
        });
    }

    private void deny(Player p, Cancellable e) {
        if (fighter(p) instanceof Trooper t && t.entered || lobby.in(p)) e.setCancelled(true);
    }

    /** 試合中は試合場の外や、観戦メニューからほかの人の所へ移れない */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(org.bukkit.event.player.PlayerTeleportEvent e) {
        if (!(fighter(e.getPlayer()) instanceof Trooper t) || !t.entered || e.getTo() == null) return;
        boolean spectate = e.getCause() == org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.SPECTATE;
        if (e.getTo().getWorld() == match.world && (!spectate || match.phase == Match.Phase.ENDED)) return;       // 終了後の再生では、カメラを追わせる
        e.setCancelled(true);
        if (!spectate) e.getPlayer().sendMessage(ChatColor.RED + Lang.t("game.no-teleport"));
    }

    @EventHandler(priority = EventPriority.HIGH) public void onBreak(BlockBreakEvent e) { deny(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.HIGH) public void onPlace(BlockPlaceEvent e) { deny(e.getPlayer(), e); }
    private final java.util.Map<UUID, Integer> dragged = new java.util.HashMap<>();
    /** 持ち物画面から捨てようとしたときは、無線を開かない */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(org.bukkit.event.inventory.InventoryClickEvent e) { if (e.getAction().name().startsWith("DROP")) dragged.put(e.getWhoClicked().getUniqueId(), plugin.now()); }

    /** 対戦中は物を捨てられないので、捨てるキー(Q)で無線を開く。しゃがみ+Q は銃の部品 */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        deny(p, e);
        Vehicle v = lobby.holds(p) ? plugin.vehicles().controlling(p) : null;
        if (v != null) {                    // 待機ワールドの車両の上では、捨てるキーで装備の画面を開く
            e.setCancelled(true);
            Bukkit.getScheduler().runTask(plugin, () -> Lang.as(p, () -> menu.outfit(p, v.def().id(), null)));
            return;
        }
        if (fighter(p) instanceof Trooper t && (t.alive || t.down) && !p.isSneaking() && dragged.getOrDefault(t.id, -10) < plugin.now() - 1) Bukkit.getScheduler().runTask(plugin, () -> Lang.as(p, () -> menu.radio(p)));
    }

    /** 倒れている間の道具: 無線と、あきらめる */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onTool(org.bukkit.event.player.PlayerInteractEvent e) {
        if (!(fighter(e.getPlayer()) instanceof Trooper t) || !t.down) return;
        e.setCancelled(true);
        if (e.getItem() == null || !e.getItem().hasItemMeta() || e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND
                || e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR && e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        String id = e.getItem().getItemMeta().getPersistentDataContainer().get(plugin.key("downed"), org.bukkit.persistence.PersistentDataType.STRING);
        if (id == null) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!t.down || match == null || match.fighter(t.id) != t) return;
            if (id.equals("radio")) Lang.as(t.player(), () -> menu.radio(t.player())); else match.kill(t, null);
        });
    }
    /** 試合と待機ワールドでは、扉とスイッチのほかのブロックを使わない(作業台や樽の画面が構えの邪魔になる) */
    @EventHandler(priority = EventPriority.LOW)
    public void onBlock(org.bukkit.event.player.PlayerInteractEvent e) {
        org.bukkit.block.Block b = e.getClickedBlock();
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK || b == null || !b.getType().isInteractable() || Guns.door(b)) return;
        if (fighter(e.getPlayer()) instanceof Trooper t && t.entered || lobby.in(e.getPlayer())) e.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
    }

    /** 試合中だけ、撃たれたときに押される強さを弱める */
    void brace(Player p, boolean on) {
        double hold = on ? 1 - Math.clamp(plugin.getConfig().getDouble("game.knockback", 0.3), 0, 1) : 0;
        for (Attribute k : List.of(Attribute.KNOCKBACK_RESISTANCE, Attribute.EXPLOSION_KNOCKBACK_RESISTANCE)) {
            org.bukkit.attribute.AttributeInstance a = p.getAttribute(k);
            if (a == null) continue;
            for (org.bukkit.attribute.AttributeModifier m : List.copyOf(a.getModifiers())) if (m.getKey().equals(plugin.key("brace"))) a.removeModifier(m);
            if (hold > 0) a.addModifier(new org.bukkit.attribute.AttributeModifier(plugin.key("brace"), hold, org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, org.bukkit.inventory.EquipmentSlotGroup.ANY));
        }
    }

    @EventHandler public void onFood(FoodLevelChangeEvent e) { if (e.getEntity() instanceof Player p) deny(p, e); }
    @EventHandler public void onChunk(ChunkUnloadEvent e) { if (e.getWorld().getName().startsWith(WORLD)) e.setSaveChunk(false); }

    @EventHandler
    public void onHeal(EntityRegainHealthEvent e) {
        if (e.getRegainReason() == EntityRegainHealthEvent.RegainReason.SATIATED && e.getEntity() instanceof Player p) deny(p, e);
    }

    /** 畑を踏み荒らさない */
    @EventHandler
    public void onTrample(org.bukkit.event.player.PlayerInteractEvent e) {
        if (e.getAction() == org.bukkit.event.block.Action.PHYSICAL && e.getClickedBlock() != null && e.getClickedBlock().getType() == org.bukkit.Material.FARMLAND) deny(e.getPlayer(), e);
    }

    @EventHandler
    public void onChange(org.bukkit.event.entity.EntityChangeBlockEvent e) { if (arena(e.getBlock().getWorld())) e.setCancelled(true); }

    @EventHandler
    public void onSpawn(CreatureSpawnEvent e) {
        if (arena(e.getEntity().getWorld()) && e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL) e.setCancelled(true);
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent e) {
        if (e.isSneaking() && fighter(e.getPlayer()) instanceof Trooper t && !t.alive && !t.down && match.phase == Match.Phase.PLAYING) menu.deploy(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        boolean squad = party(p.getUniqueId()) != null;
        if (squad) { drop(p.getUniqueId(), () -> Lang.t("party.left", p.getName())); Bukkit.getScheduler().runTask(plugin, menu::refreshParties); }
        if (!(fighter(p) instanceof Trooper t)) { tab.forget(p.getUniqueId()); return; }
        match.leave(t);         // 持ち物は次に参加したときに戻す
        tab.forget(t.id);
        Bukkit.getScheduler().runTask(plugin, () -> { if (match != null && match.troopers().isEmpty()) close(); });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline() || fighter(p) != null) return;
            brace(p, false);                // 異常終了で残った分
            if (lobby.joined(p)) return;
            if (stored(p) && !p.isDead() && !lobby.leave(p)) restore(p);
        });
        if (match != null && match.phase != Match.Phase.ENDED) p.sendMessage(ChatColor.GOLD + "[MW] " + ChatColor.WHITE + Lang.t("game.running", Lang.map(match.map)));
    }

    // ------------------------------------------------------------ ロビーの分隊
    Party party(UUID id) {
        for (Party q : parties) if (q.members.contains(id)) return q;
        return null;
    }

    private void tell(Party q, Supplier<String> text) {
        for (UUID u : q.members) if (Bukkit.getPlayer(u) instanceof Player p) Lang.send(p, () -> ChatColor.GREEN + Lang.t("party.prefix") + ChatColor.WHITE + text.get());
    }

    /** 試合に出ていなければ true。出ていれば知らせる */
    boolean outside(Player p) {
        if (fighter(p) != null) { p.sendMessage(ChatColor.RED + Lang.t("party.busy")); return false; }
        if (!p.hasPermission("modernwarfare.play")) { p.sendMessage(ChatColor.RED + Lang.t("common.no-permission")); return false; }
        return true;
    }

    void createParty(Player p) {
        if (!outside(p) || party(p.getUniqueId()) != null) return;
        parties.add(new Party(p.getUniqueId()));
        p.sendMessage(ChatColor.GREEN + Lang.t("party.prefix") + ChatColor.WHITE + Lang.t("party.created"));
    }

    void joinParty(Player p, Party q) {
        if (!outside(p) || party(p.getUniqueId()) != null) return;
        if (!parties.contains(q)) { p.sendMessage(ChatColor.RED + Lang.t("party.disbanded")); return; }
        if (q.full()) { p.sendMessage(ChatColor.RED + Lang.t("party.full")); return; }
        q.members.add(p.getUniqueId());
        tell(q, () -> Lang.t("party.joined", p.getName()));
    }

    void leaveParty(Player p) {
        if (!outside(p) || party(p.getUniqueId()) == null) return;
        drop(p.getUniqueId(), () -> Lang.t("party.left", p.getName()));
        p.sendMessage(ChatColor.GREEN + Lang.t("party.prefix") + ChatColor.WHITE + Lang.t("party.left-self"));
    }

    /** 分隊長がメンバーを外す */
    void kick(Player p, UUID target) {
        Party q = party(p.getUniqueId());
        if (!outside(p) || q == null || !p.getUniqueId().equals(q.leader()) || target.equals(q.leader()) || !q.members.contains(target)) return;
        String name = Bukkit.getOfflinePlayer(target).getName();
        tell(q, () -> Lang.t("party.removed", name));
        q.members.remove(target);
    }

    void toggleFill(Player p) {
        Party q = party(p.getUniqueId());
        if (!outside(p) || q == null || !p.getUniqueId().equals(q.leader())) return;
        q.fill = !q.fill;
        boolean fill = q.fill;
        tell(q, () -> Lang.t(fill ? "party.filling" : "party.not-filling"));
    }

    /** 分隊から外す。分隊長なら次の人が分隊長。空になれば解散 */
    private void drop(UUID id, Supplier<String> text) {
        Party q = party(id);
        if (q == null) return;
        boolean led = id.equals(q.leader());
        q.members.remove(id);
        if (q.members.isEmpty()) parties.remove(q);
        else {
            tell(q, text);
            String next = Bukkit.getOfflinePlayer(q.leader()).getName();
            if (led) tell(q, () -> Lang.t("party.promoted", next));
        }
    }

    // ------------------------------------------------------------ コマンド
    /** 分隊チャット */
    void chat(Player p, String text) {
        Fighter f = fighter(p);
        if (f == null) {
            Party q = party(p.getUniqueId());
            if (q != null && !text.isBlank()) tell(q, () -> p.getName() + ": " + text);
            return;
        }
        if (f.squad == null || text.isBlank()) return;
        for (Fighter m : f.squad.members) if (m instanceof Trooper t && t.player() != null) Lang.send(t.player(), () -> ChatColor.GREEN + Lang.t("party.prefix-named", f.squad.name()) + ChatColor.WHITE + p.getName() + ": " + text);
    }
}
