package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/** 車両の登録・保存・搭乗・操作の受付 */
public final class Vehicles implements Listener {
    private final ModernWarfarePlugin plugin;
    private final Map<UUID, Vehicle> all = new LinkedHashMap<>();
    /** 今回の版で読めなかった保存データ。消さずに書き戻す */
    private final Map<String, Map<String, Object>> unreadable = new LinkedHashMap<>();
    private List<Vehicle> active = List.of();
    private final Map<UUID, Vehicle> riding = new HashMap<>();
    private final Map<UUID, Integer> clicked = new HashMap<>();
    private final Map<UUID, Integer> boarding = new HashMap<>();
    private final Set<UUID> shielded = new HashSet<>();
    private final Set<UUID> hidden = new HashSet<>();
    private final NamespacedKey hiddenKey;
    private final Remote remote;
    private boolean dirty;

    private final Parachute chutes;

    Vehicles(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        hiddenKey = plugin.key("hidden");
        remote = new Remote(plugin, this);
        chutes = new Parachute(plugin);
    }

    Remote remote() { return remote; }

    // ------------------------------------------------------------ 登録
    public Vehicle create(String type, Location at, UUID owner, Double health) {
        Defs.VehicleDef d = plugin.defs().vehicles.get(type);
        if (d == null || d.drive() == Defs.Drive.DOG) return null;
        if (owner != null) d = plugin.defs().vehicle(type, plugin.game().loadouts().gear(owner, type));       // 持ち主が選んだ装備で出す
        Vehicle v = new Vehicle(plugin, d, UUID.randomUUID(), owner, at, health == null ? d.health() : Math.max(1, Math.min(d.health(), health)));
        all.put(v.id(), v);
        v.spawn();
        refresh();
        dirty = true;
        return v;
    }

    /** 対戦用の車両。保存も所有者もなく、同じ陣営だけが乗れる */
    Vehicle deploy(String type, Location at, Side side) {
        Vehicle v = create(type, at, null, null);
        if (v != null) v.side = side;
        return v;
    }

    void discard(Vehicle v) {
        if (v.health() > 0) v.bots().forEach(Bot::leaveVehicle);
        v.remove();
        all.remove(v.id());
        refresh();
        dirty = true;
    }

    private void refresh() { active = all.values().stream().filter(Vehicle::spawned).toList(); }

    /** 実体がある車両(反復中に変化しない写し) */
    List<Vehicle> active() { return active; }
    public Iterable<Vehicle> all() { return List.copyOf(all.values()); }
    public int size() { return all.size(); }
    Vehicle byId(UUID id) { return all.get(id); }

    Vehicle byEntity(Entity e) {
        if (e == null || !e.getScoreboardTags().contains("modernwarfare")) return null;
        for (Vehicle v : active) if (v.owns(e)) return v;
        return null;
    }

    Vehicle riding(Entity e) { return e == null ? null : riding.get(e.getUniqueId()); }

    /** 操縦手か銃座の射手として、武器や舵を握っている車両 */
    Vehicle controlling(Player p) {
        Vehicle v = riding(p);
        return v != null && v.post(p) != null ? v : null;
    }

    /** 車体に守られているか(乗っていなければ false) */
    boolean sheltered(Entity e) {
        Vehicle v = riding(e);
        if (v != null) return v.sheltered(v.seat(e));
        return plugin.game().fighter(e) instanceof Bot b && b.vehicle != null && b.vehicle.sheltered(b.seat);
    }

    /** e が乗っている車両(NPC も含む) */
    Vehicle aboard(Entity e) {
        Vehicle v = riding(e);
        return v != null ? v : plugin.game().fighter(e) instanceof Bot b ? b.vehicle : null;
    }

    int clear() {
        int n = all.size();
        for (Vehicle v : all()) discard(v);
        return n;
    }

    void tick() {
        remote.tick();
        chutes.tick();
        if (plugin.now() % 20 == 0) {
            for (Vehicle v : all()) {
                if (v.spawned()) continue;
                if (v.root() != null) v.despawn();          // チャンクごと消えた
                Location l = v.location();
                if (l.getWorld() != null && l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)
                        && l.getWorld().getChunkAt(l).isEntitiesLoaded()) v.spawn();
            }
            refresh();
        }
        for (Vehicle v : active) {
            if (v.removed()) continue;
            if (!v.spawned()) continue;
            v.tick();
        }
        if (plugin.now() % 1200 == 0 && (dirty || !active.isEmpty())) save();
    }

    /** 待機ワールドに出してある本人の車両へ、選び直した装備をすぐ付ける。付けた台数を返す */
    int refit(Player p, String type) {
        int n = 0;
        for (Vehicle v : active) {
            if (!v.def().id().equals(type) || v.target || !p.getUniqueId().equals(v.owner()) || !plugin.game().lobby().in(v.root())) continue;
            v.refit(plugin.game().loadouts().gear(p.getUniqueId(), type));
            v.refill();
            n++;
        }
        return n;
    }

    // ------------------------------------------------------------ 搭乗
    boolean enter(Player p, Vehicle v) {
        if (v.def().fixed() && v.def().seats() == 0) return false;
        if (plugin.game().fighter(p) instanceof Trooper t && t.down) return false;
        if (v.target) { Items.hud(p, ChatColor.GRAY + Lang.t("vehicle.target")); return false; }
        Side mine = plugin.game().side(p), was = v.side;
        if (v.side != null || plugin.game().arena(v.world())) {
            if (mine == null) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.match-only")); return false; }
            if (v.side != mine && v.manned()) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.enemy-aboard")); return false; }
        }
        if (v.full()) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.full")); return false; }
        if (ApiImpl.call(new work.maiotanet.modernwarfare.api.event.VehicleBoardEvent(plugin.api().view(v), p)).isCancelled() || v.removed()) return false;
        if (mine != null && (v.side != null || plugin.game().arena(v.world())) && v.side != mine) {        // 敵軍や中立の車両も、誰も乗っていなければ奪える
            v.side = mine;
            if (was != null) p.sendMessage(ChatColor.GREEN + Lang.t("vehicle.captured", v.def().name()));
        }
        if (v.riders().isEmpty() && plugin.game().match() != null) plugin.game().match().outfit(p, v);
        plugin.guns().stopAim(p);
        riding.put(p.getUniqueId(), v);
        if (!v.mount(p)) { riding.remove(p.getUniqueId()); v.side = was; return false; }
        strip(p);
        align(p, v);
        boarding.put(p.getUniqueId(), plugin.now());
        return true;
    }

    // ---- 席替え。数字キーの番号と席の番号を揃えるため、武器を扱う席では手の位置も席に合わせる
    private final Map<UUID, Integer> hands = new HashMap<>();

    private void align(Player p, Vehicle v) {
        int seat = v == null || !v.stationed() || v.post(p) == null ? -1 : v.seat(p);
        if (seat >= 0) {
            hands.putIfAbsent(p.getUniqueId(), p.getInventory().getHeldItemSlot());
            p.getInventory().setHeldItemSlot(Math.min(8, seat));
        } else {
            Integer was = hands.remove(p.getUniqueId());
            if (was != null) p.getInventory().setHeldItemSlot(was);
        }
    }

    /** 席を移る。移れなければ false */
    private boolean move(Player p, Vehicle v, int seat) {
        if (seat == v.seat(p) || !v.move(p, seat)) return false;
        boarding.put(p.getUniqueId(), plugin.now());
        p.playSound(p, "modernwarfare:vehicle.switch", SoundCategory.PLAYERS, 0.8f, 0.8f);
        Items.notice(p, ChatColor.YELLOW + "[" + (seat + 1) + "/" + v.def().seats() + "] " + ChatColor.WHITE + seatName(v.def(), seat)
                + (v.exposed(seat) ? ChatColor.RED + "  " + Lang.t("vehicle.seat.exposed") : ""));
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (riding(p) != v) return;
            align(p, v);
            if (p.getGameMode() != org.bukkit.GameMode.CREATIVE) p.updateInventory();          // 手の物の見た目を戻してから、要る分だけ消す
            strip(p);
        });
        return true;
    }

    static String seatName(Defs.VehicleDef d, int seat) {
        return seat == 0 ? Lang.t("vehicle.seat.driver") : seat <= d.stations().size() ? d.stations().get(seat - 1).name() : Lang.t("vehicle.seat.passenger");
    }

    /** 数字キー: その番号の席へ。武器の無い席にいる間は、ふつうに手の物を選ぶ */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSlot(org.bukkit.event.player.PlayerItemHeldEvent e) {
        Player p = e.getPlayer();
        Vehicle v = riding(p);
        if (v == null || !v.stationed() || v.post(p) == null) return;
        if (Lang.as(p, () -> move(p, v, e.getNewSlot()))) return;
        e.setCancelled(true);
    }

    private void help(Player p, Vehicle v) {
        String s = switch (v.def().drive()) {
            case TRACKED, WHEELED -> Lang.t("vehicle.help.ground");
            case HELI, QUAD -> Lang.t("vehicle.help.rotor");
            case PLANE -> Lang.t("vehicle.help.plane");
            default -> Lang.t("vehicle.help.gun");
        };
        p.sendMessage(ChatColor.GREEN + "[" + v.def().name() + "] " + ChatColor.GRAY + s + "  " + Lang.t("vehicle.help.exit") + (plugin.game().lobby().in(p) ? "  " + Lang.t("vehicle.help.gear") : ""));
        if (v.stationed()) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < v.def().seats(); i++) b.append(i == 0 ? "" : ChatColor.GRAY + " / ").append(ChatColor.YELLOW).append(i + 1).append(ChatColor.WHITE).append(' ').append(seatName(v.def(), i)).append(v.exposed(i) ? ChatColor.RED + "*" : "");
            p.sendMessage(ChatColor.GRAY + Lang.t("vehicle.help.seats") + " " + b);
        }
        if (!v.def().gear().isEmpty()) p.sendMessage(ChatColor.GRAY + Lang.t("vehicle.gear", plugin.defs().gearNames(v.def().gear())));
    }

    void setHidden(Player p, boolean on) {
        if (on == hidden.contains(p.getUniqueId())) return;
        if (on) {
            hidden.add(p.getUniqueId());
            p.getPersistentDataContainer().set(hiddenKey, PersistentDataType.BYTE, (byte) 1);
        } else {
            hidden.remove(p.getUniqueId());
            p.getPersistentDataContainer().remove(hiddenKey);
        }
        p.setInvisible(on);
        if (!on && p.getGameMode() != org.bukkit.GameMode.CREATIVE) p.updateInventory();     // strip で消した見た目を戻す
        for (Player o : Bukkit.getOnlinePlayers()) if (o != p) { if (on) o.hidePlayer(plugin, p); else o.showPlayer(plugin, p); }
    }

    /**
     * 透明にしても防具と手の物は本人の F5 視点に残るため、本人の画面からだけ消す。
     * クリエイティブは画面側の持ち物がそのまま正になり、本当に消えるおそれがあるので触らない
     */
    void strip(Player p) {
        boolean shown = hotbar(p);
        if (!hidden.contains(p.getUniqueId()) || p.getGameMode() == org.bukkit.GameMode.CREATIVE) return;
        ItemStack none = new ItemStack(org.bukkit.Material.AIR);
        Map<EquipmentSlot, ItemStack> m = new java.util.EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot s : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) m.put(s, none);
        if (controlling(p) != null) { if (!shown) m.put(EquipmentSlot.HAND, none); m.put(EquipmentSlot.OFF_HAND, none); }
        p.sendEquipmentChange(p, m);
    }

    /**
     * 武器を扱う席では持ち物を使えないので、本人の画面のホットバーを席の一覧に替える。数字キーの番号と席が揃う。
     * 席を移れない車両では、選んでいる枠にだけ印を出す(手が空だと、空へ向けた右クリックがクライアントから届かない)
     */
    private boolean hotbar(Player p) {
        Vehicle v = controlling(p);
        if (v == null || p.getGameMode() == org.bukkit.GameMode.CREATIVE) return false;
        ItemStack[] l = new ItemStack[9];
        Lang.as(p, () -> {
            if (!v.stationed()) { l[p.getInventory().getHeldItemSlot()] = seatIcon("drive", 0, v.def().name()); return; }
            for (int i = 0, n = Math.min(l.length, v.def().seats()), mine = v.seat(p); i < n; i++) {
                boolean taken = i != mine && v.taken(i);
                String kind = taken ? "taken" : i == 0 ? "drive" : v.exposed(i) ? "open" : i <= v.def().stations().size() ? "gun" : "sit";
                l[i] = seatIcon(kind, i + 1, seatName(v.def(), i) + (taken ? ChatColor.GRAY + " " + Lang.t("vehicle.seat.taken") : ""));
            }
        });
        return Nms.hotbar(p, l);
    }

    /** 絵は tools/extras.py の seat_icons。number が 0 なら番号なし */
    private ItemStack seatIcon(String kind, int number, String name) {
        ItemStack st = new ItemStack(org.bukkit.Material.PAPER);
        org.bukkit.inventory.meta.ItemMeta im = st.getItemMeta();
        im.setItemModel(plugin.key("ui_seat_" + kind + (number == 0 ? "" : "_" + number)));
        im.setItemName(ChatColor.WHITE + name);
        st.setItemMeta(im);
        return st;
    }

    /** 本体が持ち物を送り直した後(次の tick の終わり)に、席の一覧へ戻す */
    private void restrip(Player p) { Bukkit.getScheduler().runTaskLater(plugin, () -> { if (controlling(p) != null) strip(p); }, 2); }

    /** 席の一覧に見えている枠から、本当の持ち物を落とさない */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrop(org.bukkit.event.player.PlayerDropItemEvent e) {
        if (controlling(e.getPlayer()) == null) return;
        e.setCancelled(true);
        restrip(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(org.bukkit.event.player.PlayerItemHeldEvent e) { if (controlling(e.getPlayer()) != null) restrip(e.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(org.bukkit.event.inventory.InventoryClickEvent e) { if (e.getWhoClicked() instanceof Player p && controlling(p) != null) restrip(p); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDismount(EntityDismountEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Vehicle v = riding.remove(p.getUniqueId());
        if (v == null) return;
        v.unmounted(p);
        align(p, null);
        if (p.getGameMode() != org.bukkit.GameMode.CREATIVE) p.updateInventory();        // 席の一覧を、本当の持ち物へ戻す
        boolean air = v.airborne();
        Location at = v.location();
        if (remote.dismounted(p, at)) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline() || p.isDead() || p.isInsideVehicle() || moved(p, at, v)) return;
            if (air) {
                Lang.as(p, () -> chutes.open(p));
                return;
            }
            Location side = beside(v, at);
            if (side != null) {
                side.setYaw(p.getLocation().getYaw());
                side.setPitch(p.getLocation().getPitch());
                p.teleport(side);
            }
        });
    }

    /** 降車と同時に別の場所へ移った(テレポート・リスポーン)か */
    static boolean moved(Player p, Location at, Vehicle v) {
        double far = v.def().len() + 8;
        return p.getWorld() != at.getWorld() || p.getLocation().distanceSquared(at) > far * far;
    }

    /** 車体の横で立てる場所 */
    private Location beside(Vehicle v, Location at) {
        double y = Math.toRadians(v.yaw()), off = v.def().wid() / 2 + 0.7, len = v.def().len() / 2 + 0.7;
        Vector f = new Vector(-Math.sin(y), 0, Math.cos(y)), r = new Vector(-f.getZ(), 0, f.getX());
        for (Vector o : new Vector[]{r.clone().multiply(-off), r.clone().multiply(off), f.clone().multiply(-len), f.clone().multiply(len)}) {
            for (double h : new double[]{0, 1, -1, 2}) {
                Block b = at.clone().add(o).add(0, h + 0.05, 0).getBlock();
                if (b.isPassable() && b.getRelative(BlockFace.UP).isPassable() && !b.getRelative(BlockFace.DOWN).isPassable()) {
                    return b.getLocation().add(0.5, 0, 0.5);
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------ 操作イベント
    @EventHandler public void onEntity(PlayerInteractEntityEvent e) { if (click(e.getPlayer(), e.getRightClicked(), e.getHand())) e.setCancelled(true); }
    @EventHandler public void onAtEntity(PlayerInteractAtEntityEvent e) { if (click(e.getPlayer(), e.getRightClicked(), e.getHand())) e.setCancelled(true); }

    /** 乗り込んだ右クリックを押し続けている間(4tick ごとに再送される)は撃たず、いったん離してから有効にする */
    private void rightPress(Player p, Vehicle v) {
        int now = plugin.now();
        if (now - boarding.getOrDefault(p.getUniqueId(), -100) < 8) { boarding.put(p.getUniqueId(), now); return; }
        if (!plugin.getConfig().getBoolean("hold-to-fire", true)) { v.press(p, 5); return; }       // 長押し連射を切った設定では、右クリックの押し続けを射撃に使う
        boarding.put(p.getUniqueId(), now);                 // 押し続けても1回と数える
        v.sight(p, !v.sight(p));
    }

    /** 爆発の間、乗員への爆発ダメージだけを無効にする */
    void shield(List<Player> crew, Runnable explosion) {
        for (Player p : crew) shielded.add(p.getUniqueId());
        try { explosion.run(); } finally { shielded.clear(); }
    }

    private boolean click(Player p, Entity target, EquipmentSlot hand) {
        Vehicle v = byEntity(target);
        if (v == null) return false;
        if (hand != EquipmentSlot.HAND) return true;
        Vehicle mine = controlling(p);
        int now = plugin.now();
        if (mine == null && plugin.game().lobby().tidy(p, v)) return true;
        if (mine != null) {
            rightPress(p, mine);
            return true;
        }
        if (riding(p) != null) return true;
        if (now - clicked.getOrDefault(p.getUniqueId(), -100) < 6) return true;     // 1回の右クリックで複数回届く
        clicked.put(p.getUniqueId(), now);
        if (!p.hasPermission("modernwarfare.use")) return true;
        Defs.ItemDef d = plugin.items().held(p);
        String type = d == null ? "" : d.type();
        switch (type) {
            case "repair" -> {
                if (p.isSneaking()) pack(p, v);
                else if (v.repair(d.data().getDouble("heal", 200))) {
                    Items.consumeHand(p);
                    p.getWorld().playSound(v.location(), "modernwarfare:tool.repair", SoundCategory.PLAYERS, 1, 1);
                    Items.hud(p, ChatColor.GREEN + Lang.t("vehicle.repaired", Math.round(v.health()), Items.num(v.def().health())));
                } else Items.hud(p, ChatColor.GRAY + Lang.t("vehicle.undamaged"));
            }
            case "supply" -> {
                p.setCooldown(p.getInventory().getItemInMainHand(), 20);
                Items.hud(p, ChatColor.YELLOW + Lang.t(plugin.game().arena(p.getWorld()) ? "vehicle.ammo-infantry-arena" : "vehicle.ammo-infantry"));
            }
            case "controller" -> {
                if (!v.def().remote()) Items.hud(p, ChatColor.RED + Lang.t("vehicle.not-drone"));
                else remote.link(p, v);
            }
            default -> {
                if (v.def().remote()) Items.hud(p, ChatColor.YELLOW + Lang.t("vehicle.use-controller"));
                else if (v.def().drive() == Defs.Drive.AUTO) Items.hud(p, ChatColor.GRAY + Lang.t("vehicle.auto-status", v.def().name(), Math.round(v.health())));
                else if (enter(p, v) && (controlling(p) == v || v.stationed())) help(p, v);
            }
        }
        return true;
    }

    private void pack(Player p, Vehicle v) {
        if (v.side != null || v.target || plugin.game().arena(v.world())) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.no-pack-match")); return; }
        if (!p.getUniqueId().equals(v.owner()) && !p.hasPermission("modernwarfare.admin")) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.owner-only")); return; }
        if (v.manned()) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.occupied")); return; }
        if (v.airborne()) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.land-first")); return; }
        ItemStack st = plugin.items().packed(v.def().id(), v.health(), v.def().health(), v.needsAmmo() ? v.ammo() : null);
        if (st == null) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.type-gone")); return; }        // 登録したアドオンが止まっている
        discard(v);
        Items.giveOrDrop(p, st);
        p.playSound(p, "modernwarfare:vehicle.pack", SoundCategory.PLAYERS, 1, 1);
    }

    @EventHandler
    public void onSwing(PlayerAnimationEvent e) {
        Vehicle v = controlling(e.getPlayer());
        if (v != null) v.click(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() == Action.PHYSICAL) return;
        Player p = e.getPlayer();
        Vehicle v = controlling(p);
        boolean right = e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK;
        if (v != null) {                    // 運転中は手の物やブロックを使わない
            e.setCancelled(true);
            // 取り消すと本体が持ち物を送り直し、席の一覧が一瞬消える。使っても何も起きない物なら、取り消さずに素通りさせる
            ItemStack st = e.getItem();
            if (e.getAction() == Action.RIGHT_CLICK_AIR && st != null && (st.getType() == org.bukkit.Material.PAPER ? !(st.hasItemMeta() && st.getItemMeta().hasEquippable()) : Lobby.tool(plugin, st))) e.setUseItemInHand(org.bukkit.event.Event.Result.DEFAULT);
            else if (right) restrip(p);
            if (right && e.getHand() == EquipmentSlot.HAND) rightPress(p, v);
            return;
        }
        if (!right || e.getHand() != EquipmentSlot.HAND || !p.hasPermission("modernwarfare.use")) return;
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null) return;
        if (d.type().equals("controller")) {
            e.setCancelled(true);
            if (plugin.now() - clicked.getOrDefault(p.getUniqueId(), -100) >= 6) {
                clicked.put(p.getUniqueId(), plugin.now());
                remote.connect(p);
            }
        } else if (d.type().equals("vehicle") && e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            e.setCancelled(true);
            place(p, d, e.getClickedBlock(), e.getBlockFace());
        }
    }

    /** これ以上置けないなら知らせて true */
    private boolean limited(Player p) {
        int max = plugin.getConfig().getInt("vehicles.max-per-player");
        long own = all.values().stream().filter(x -> p.getUniqueId().equals(x.owner())).count() + plugin.dogs().owned(p.getUniqueId());
        if (max <= 0 || own < max || p.hasPermission("modernwarfare.admin")) return false;
        Items.hud(p, ChatColor.RED + Lang.t("vehicle.max", max));
        return true;
    }

    /** 兵器庫から目の前へ直接出す。置けたら true */
    boolean summon(Player p, Defs.ItemDef d) {
        if (limited(p)) return false;
        Defs.VehicleDef vd = plugin.defs().vehicles.get(d.id());
        Vector f = p.getLocation().getDirection().setY(0);
        if (f.lengthSquared() < 1e-6) f = new Vector(0, 0, 1);
        Location at = p.getLocation().add(f.normalize().multiply(vd.len() / 2 + 2.5));
        at.setPitch(0);
        if (!plugin.game().lobby().allows(p, at, vd)) return false;
        double[] y = {at.getY() + 2};
        while (y[0] > at.getY() - 4 && new Location(at.getWorld(), at.getX(), y[0] - 0.1, at.getZ()).getBlock().isPassable()) y[0] -= 0.5;
        at.setY(Math.ceil(y[0] - 0.01));
        double r = Math.min(vd.len(), vd.wid()) / 2;
        boolean clear = !at.clone().subtract(0, 0.1, 0).getBlock().isPassable();
        for (double a = -r; clear && a <= r; a += Math.max(0.5, r)) for (double b = -r; b <= r; b += Math.max(0.5, r)) for (double h = 1.2; h < Math.max(1.3, vd.hei()); h++)
            if (!at.clone().add(a, h, b).getBlock().isPassable()) clear = false;
        if (!clear || active.stream().anyMatch(v -> v.world() == at.getWorld() && v.distance(at.toVector()) < r)) { p.sendMessage(ChatColor.RED + Lang.t("vehicle.no-room")); return false; }
        if (vd.drive() == Defs.Drive.DOG) plugin.dogs().create(at, p, null);
        else create(d.id(), at, p.getUniqueId(), null);
        p.getWorld().playSound(at, "modernwarfare:vehicle.place", SoundCategory.PLAYERS, 1, 1);
        return true;
    }

    private void place(Player p, Defs.ItemDef d, Block b, BlockFace face) {
        if (plugin.game().arena(p.getWorld())) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.no-place-match")); return; }
        if (limited(p)) return;
        Location at = b.isPassable() ? b.getLocation().add(0.5, 0, 0.5) : b.getRelative(face).getLocation().add(0.5, face == BlockFace.UP ? b.getBoundingBox().getMaxY() - b.getY() - 1 : 0, 0.5);
        at.setYaw(p.getLocation().getYaw());
        Defs.VehicleDef vd = plugin.defs().vehicles.get(d.id());
        if (!plugin.game().lobby().allows(p, at, vd)) return;
        for (double h = 0.2; h < Math.max(1, vd.hei()); h++) {
            if (!at.clone().add(0, h, 0).getBlock().isPassable()) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.too-tight")); return; }
        }
        ItemStack hand = p.getInventory().getItemInMainHand();
        Double hp = plugin.items().storedHealth(hand);
        if (vd.drive() == Defs.Drive.DOG) plugin.dogs().create(at, p, hp);
        else {
            Vehicle v = create(d.id(), at, p.getUniqueId(), hp);
            if (v != null) v.loadAmmo(plugin.items().storedAmmo(hand));
        }
        Items.consumeHand(p);
        p.getWorld().playSound(at, "modernwarfare:vehicle.place", SoundCategory.PLAYERS, 1, 1);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        Vehicle v = riding(p);
        if (v == null) return;
        Vehicle.Mount m = v.post(p);
        if (m == null && !v.stationed()) return;
        e.setCancelled(true);
        if (m != null && (m.arms.size() > 1 || m.seat == 0)) { v.cycle(p); return; }
        for (int i = 1, n = v.def().seats(), at = v.seat(p); i < n; i++) { int to = (at + i) % n; if (Lang.as(p, () -> move(p, v, to))) return; }      // 武器が1つ以下の席では、次の空席へ
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageEvent e) {
        if (byEntity(e.getEntity()) != null) { e.setCancelled(true); return; }
        EntityDamageEvent.DamageCause c = e.getCause();
        if (plugin.game().fighter(e.getEntity()) instanceof Bot b && b.vehicle != null && b.seat > 0 && b.vehicle.sheltered(b.seat)) { e.setCancelled(true); return; }
        if (shielded.contains(e.getEntity().getUniqueId()) && Platform.explosion(e)) { e.setCancelled(true); return; }
        Vehicle v = riding(e.getEntity());
        if (v == null) return;
        if (c == EntityDamageEvent.DamageCause.VOID || c == EntityDamageEvent.DamageCause.KILL) return;
        if (v.sheltered(v.seat(e.getEntity())) || c == EntityDamageEvent.DamageCause.SUFFOCATION || c == EntityDamageEvent.DamageCause.FALL) e.setCancelled(true);
    }

    /** 操縦席から当たり判定(Interaction)や他人を素手で殴らない */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onAttack(EntityDamageByEntityEvent e) {
        if (!Ballistics.shooting() && e.getDamager() instanceof Player p && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK && controlling(p) != null) e.setCancelled(true);
    }

    @EventHandler public void onStand(PlayerArmorStandManipulateEvent e) { if (byEntity(e.getRightClicked()) != null) e.setCancelled(true); }
    @EventHandler public void onPortal(EntityPortalEvent e) { if (byEntity(e.getEntity()) != null) e.setCancelled(true); }

    /** 乗ったまま退出すると、本体が車両ごとプレイヤーデータに保存してしまうため先に降ろす */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (riding(p) != null) p.leaveVehicle();
        remote.quit(p);
        setHidden(p, false);
        clicked.remove(p.getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (p.getPersistentDataContainer().has(hiddenKey, PersistentDataType.BYTE)) {     // 異常終了の後始末
            p.getPersistentDataContainer().remove(hiddenKey);
            p.setInvisible(false);
        }
        for (UUID u : hidden) { Player h = Bukkit.getPlayer(u); if (h != null) p.hidePlayer(plugin, h); }
    }

    // ------------------------------------------------------------ 保存
    private File file() { return new File(plugin.getDataFolder(), "data/vehicles.yml"); }

    void load() {
        read(YamlConfiguration.loadConfiguration(file()));
        if (!unreadable.isEmpty()) plugin.getLogger().warning(Lang.t("log.vehicle.unreadable", unreadable.size()));
    }

    /** 種類が後から登録されたら、読み飛ばしていた車両を戻す */
    void adopt() {
        if (unreadable.isEmpty()) return;
        YamlConfiguration y = new YamlConfiguration();
        unreadable.forEach((k, m) -> y.createSection(k, m));
        unreadable.clear();
        read(y);
    }

    private void read(YamlConfiguration y) {
        for (String k : y.getKeys(false)) {
            ConfigurationSection s = y.getConfigurationSection(k);
            if (s == null) continue;
            World w = Bukkit.getWorld(s.getString("world", ""));
            Defs.VehicleDef d = plugin.defs().vehicle(s.getString("type", ""), s.getString("gear", ""));
            if (w == null || d == null) {
                unreadable.put(k, s.getValues(false));
                continue;
            }
            String o = s.getString("owner");
            Vehicle v = new Vehicle(plugin, d, UUID.fromString(k), o == null ? null : UUID.fromString(o),
                    new Location(w, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"), (float) s.getDouble("yaw"), 0), Math.max(1, s.getDouble("health", d.health())));
            v.loadAmmo(s.getString("ammo"));
            all.put(v.id(), v);
        }
    }

    void save() {
        dirty = false;
        YamlConfiguration y = new YamlConfiguration();
        unreadable.forEach((k, m) -> y.createSection(k, m));
        for (Vehicle v : all.values()) {
            Location l = v.location();
            if (l.getWorld() == null || v.side != null || v.target || Game.temporary(l.getWorld())) continue;
            ConfigurationSection s = y.createSection(v.id().toString());
            s.set("type", v.def().id());
            s.set("world", l.getWorld().getName());
            s.set("x", l.getX());
            s.set("y", l.getY());
            s.set("z", l.getZ());
            s.set("yaw", (double) v.yaw());
            s.set("health", v.health());
            if (v.owner() != null) s.set("owner", v.owner().toString());
            s.set("ammo", v.ammo());
            if (!v.def().gear().isEmpty()) s.set("gear", v.def().gear());
        }
        try {
            File f = file();
            f.getParentFile().mkdirs();
            y.save(f);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, Lang.t("log.vehicle.save-failed"), e);
        }
    }

    void shutdown() {
        remote.shutdown();
        chutes.clear();
        for (Vehicle v : all()) for (Player p : v.riders()) p.leaveVehicle();
        save();
        for (Vehicle v : all()) v.despawn();
        for (UUID u : Set.copyOf(hidden)) { Player p = Bukkit.getPlayer(u); if (p != null) setHidden(p, false); }
    }
}
