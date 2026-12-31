package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Openable;
import org.bukkit.block.data.type.Switch;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** 銃・ナイフ・双眼鏡の操作 */
public final class Guns implements Listener {
    private static final BlockData BARRIER = Material.BARRIER.createBlockData();
    private static final Particle.DustOptions LASER = new Particle.DustOptions(Color.RED, 0.35f);

    /** 画面を覆うスコープ。並びは tools/extras.py の SCOPE_TEXT と同じ(黒板と、4分割したレンズ) */
    private static final String SCOPE = "\uE018\uE021\uE019\uE021\uE01A\uE020\uE010\uE020\uE011\uE020\uE024\uE012\uE020\uE013\uE020\uE01A\uE020";
    private static final String SCOPE_IR = SCOPE.replace('\uE010', '\uE014').replace('\uE011', '\uE015').replace('\uE012', '\uE016').replace('\uE013', '\uE017');

    private static final class State {
        String gun, reloading;
        int healSlot = -1, healEnd;         // 救急キットで手当て中の枠と、終わる時刻
        final Map<String, Double> cooldowns = new HashMap<>();
        final Map<String, Integer> modes = new HashMap<>();
        int press = -10, holdUntil = -1, lastSwing = -10, lastRight = -10, noSwing = -1, lastShot = -100, burst, stabAt = -1000;
        int reloadEnd = -1, aimSlot = -1, aimEnd = -10, bloom, pose, poseSlot = -1, readyAt;
        double next;
        final Lock lock = new Lock();
        final Set<Location> veil = new HashSet<>();
        Location veilAt, veilEye;
        boolean veilDirty;
    }

    /** 背後からの近接攻撃の倍率。試合中の兵士は一撃で倒れるが、続けては出せない(stab) */
    static final int BACKSTAB = 4;

    static String modeName(String m) {
        return switch (m) {
            case "auto" -> Lang.t("gun.mode.auto");
            case "burst" -> Lang.t("gun.mode.burst");
            case "bolt" -> Lang.t("gun.mode.bolt");
            case "pump" -> Lang.t("gun.mode.pump");
            default -> Lang.t("gun.mode.single");
        };
    }

    private final ModernWarfarePlugin plugin;
    private final Map<UUID, State> states = new HashMap<>();
    /** 車両の照準器。GUNNER=地上車両(丸い視界)、POD=航空機(枠だけで、周りも見える) */
    static final String GUNNER = SCOPE.replace('\uE010', '\uE030').replace('\uE011', '\uE031').replace('\uE012', '\uE032').replace('\uE013', '\uE033');
    static final String POD = "\uE034\uE020\uE035\uE020\uE024\uE036\uE020\uE037\uE020";
    private final NamespacedKey aimKey, holdKey;
    /** 撃たれた方向の弧。上から時計回りに 16 方向(tools/extras.py の hurt_sheet) */
    private static final char HURT = '\uE040';
    private static final int HURTS = 16, HURT_TIME = 24;
    private static final class Sting { Vector from; int at, shown = -1; }
    private final Map<UUID, Sting> stings = new HashMap<>();
    private final Set<UUID> holding = new HashSet<>();
    private boolean relay;

    Guns(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        aimKey = plugin.key("aim");
        holdKey = plugin.key("hold");
    }

    private State state(Player p) { return states.computeIfAbsent(p.getUniqueId(), k -> new State()); }

    private boolean blocked(Player p) { return !p.hasPermission("modernwarfare.use") || plugin.vehicles().controlling(p) != null; }

    /** 撃たれた方向を画面に出す。from=撃ってきた位置 */
    void sting(Player p, Vector from) {
        Sting h = stings.computeIfAbsent(p.getUniqueId(), k -> new Sting());
        h.from = from;
        h.at = plugin.now();
    }

    /** いま示す方向(0=正面、時計回り)。無ければ -1 */
    private int bearing(Player p) {
        Sting h = stings.get(p.getUniqueId());
        if (h == null || plugin.now() - h.at > HURT_TIME || p.getGameMode() == org.bukkit.GameMode.SPECTATOR || plugin.game().fighter(p) instanceof Trooper t && !t.alive) return -1;
        Vector d = h.from.clone().subtract(p.getLocation().toVector());
        return Math.floorMod(Math.round((Math.toDegrees(Math.atan2(-d.getX(), d.getZ())) - p.getLocation().getYaw()) * HURTS / 360), HURTS);
    }

    /** 画面中央の題字を出し直す。base=照準器の字(無ければ null)。撃たれた直後は、その上に方向の弧を重ねる */
    void overlay(Player p, String base, boolean force) {
        Sting h = stings.get(p.getUniqueId());
        int k = bearing(p);
        if (!force && plugin.now() % 10 != 0 && (h == null || h.shown == k)) return;
        if (h != null) { h.shown = k; if (k < 0) stings.remove(p.getUniqueId()); }
        if (k < 0) { if (base != null) Nms.title(p, base); return; }
        String arc = (char) (HURT + k) + "\uE020";                      // 弧の幅は 40、レンズの字の並びの幅は 250(航空機は 62)
        int w = POD.equals(base) ? 62 : 250;
        Nms.title(p, base == null ? arc : base + Chart.shift(-(w / 2 + 20)) + arc + Chart.shift(w / 2 - 20));
    }

    /** 左クリック。押している間は腕振りが毎tick 届く。途切れた後の1回目を「押した」とみなす */
    @EventHandler
    public void onSwing(PlayerAnimationEvent e) {
        Player p = e.getPlayer();
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null || !d.type().equals("gun") || blocked(p)) return;
        State s = state(p);
        int now = plugin.now();
        if (now <= s.noSwing) return;
        trigger(s, now);
        if (now - s.lastRight <= 6) s.lastRight = now;      // 撃っている間は右クリックが送られないので、押し続けている扱いにする
    }

    private void trigger(State s, int now) {
        if (now == s.lastSwing) return;
        boolean held = now - s.lastSwing <= 2;
        if (!held) s.press = now;
        s.lastSwing = now;
        s.holdUntil = now + (held ? 3 : 1);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() == Action.PHYSICAL) return;
        Player p = e.getPlayer();
        if (e.getClickedBlock() != null && holding.contains(p.getUniqueId())) state(p).veilDirty = true;     // 取り消したクリックで、目印が本来の空気に戻される
        if (plugin.vehicles().controlling(p) != null) return;       // 車両側で処理
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null) return;
        boolean right = e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK;
        switch (d.type()) {
            case "gun" -> {
                State s = state(p);
                Block b = e.getClickedBlock();
                if (b != null) s.veilDirty = true;
                if (right && b != null && e.getHand() == EquipmentSlot.HAND && b.getType().isInteractable()) {
                    s.noSwing = plugin.now() + 1;       // 操作できるブロックへの右クリックは腕振りを伴う
                    boolean near = b.getLocation().add(0.5, 0.5, 0.5).distanceSquared(p.getEyeLocation()) < 12;
                    if (near && s.aimSlot < 0 && door(b)) {
                        s.lastRight = plugin.now();
                        return;                         // 扉やボタンは銃を持ったまま使える
                    }
                }
                e.setCancelled(true);
                if (right && e.getHand() == EquipmentSlot.HAND) rightClick(p, d);
            }
            case "binoculars" -> {
                if (e.getHand() == EquipmentSlot.HAND) { e.setCancelled(true); if (right) rightClick(p, d); }
            }
            case "supply" -> {
                if (!right || e.getHand() != EquipmentSlot.HAND) return;
                e.setCancelled(true);
                if (!blocked(p)) crate(p);
            }
            case "medkit" -> {
                if (!right || e.getHand() != EquipmentSlot.HAND || e.useInteractedBlock() == Event.Result.ALLOW && e.getClickedBlock() != null
                        && e.getClickedBlock().getType().isInteractable() && !e.getPlayer().isSneaking()) return;
                if (!blocked(e.getPlayer())) heal(e.getPlayer(), d);
            }
            default -> { }
        }
    }

    /** 試合中も使えるブロックか(扉・門・スイッチ)。樽も「開く」ブロックだが、中身の画面が出るので除く */
    static boolean door(Block b) { return b.getBlockData() instanceof Openable && b.getType() != Material.BARREL || b.getBlockData() instanceof Switch; }

    /** 押しっぱなしの間は 4tick ごとに届く。間が空いた1回目だけで構えを切り替える */
    private void rightClick(Player p, Defs.ItemDef d) {
        State s = state(p);
        int now = plugin.now();
        boolean fresh = now - s.lastRight > 6;
        s.lastRight = now;
        if (!fresh || blocked(p)) return;
        if (d.type().equals("gun") && s.aimSlot < 0) {       // 銃を持つとクライアントは手前の物を指さないので、乗車などはここで拾う
            Location eye = p.getEyeLocation();
            RayTraceResult r = p.getWorld().rayTraceEntities(eye, eye.getDirection(), 4.5, 0.1,
                    x -> x != p && (plugin.vehicles().byEntity(x) != null || plugin.dogs().isDog(x)));
            if (r != null && r.getHitEntity() != null && plugin.ballistics().sees(eye, r.getHitPosition().clone().subtract(eye.getDirection().multiply(0.3)))) {
                relay = true;
                try { Bukkit.getPluginManager().callEvent(new PlayerInteractEntityEvent(p, r.getHitEntity(), EquipmentSlot.HAND)); } finally { relay = false; }
                return;
            }
        }
        toggleAim(p, d);
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        Defs.ItemDef d = plugin.items().held(e.getPlayer());
        if (relay || d == null || !d.type().equals("gun") || e.getHand() != EquipmentSlot.HAND) return;
        if (plugin.vehicles().byEntity(e.getRightClicked()) != null || plugin.dogs().isDog(e.getRightClicked())) return;     // 乗車を優先
        e.setCancelled(true);
        rightClick(e.getPlayer(), d);
    }

    private void heal(Player p, Defs.ItemDef d) {
        double max = p.getAttribute(Attribute.MAX_HEALTH).getValue();
        State s = state(p);
        if (p.getHealth() >= max || s.healSlot >= 0 || p.hasCooldown(p.getInventory().getItemInMainHand())) return;
        int time = d.data().getInt("time", 80);
        s.healSlot = p.getInventory().getHeldItemSlot();
        s.healEnd = plugin.now() + time;
        p.setCooldown(p.getInventory().getItemInMainHand(), time);      // 枠の白い覆いが、残り時間の目安になる
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, time, 2, false, false, false));
        p.getWorld().playSound(p.getLocation(), "modernwarfare:tool.medkit", SoundCategory.PLAYERS, 1, 1);
    }

    /** 手当てを進める。持ち替える・乗り物に乗る・倒れるとやめる */
    private void treat(Player p, State s, Defs.ItemDef d, int now) {
        if (d == null || !d.type().equals("medkit") || p.getInventory().getHeldItemSlot() != s.healSlot || blocked(p) || p.isDead() || p.getGameMode() == org.bukkit.GameMode.SPECTATOR) {
            s.healSlot = -1;
            p.removePotionEffect(PotionEffectType.SLOWNESS);
            Items.hud(p, ChatColor.GRAY + Lang.t("gun.treat.cancelled"));
            return;
        }
        int time = d.data().getInt("time", 80), left = s.healEnd - now;
        if (left > 0) {
            int n = 10 - left * 10 / time;
            if (now % 4 == 0) Items.hud(p, ChatColor.GREEN + Lang.t("gun.treat.progress", "■".repeat(Math.max(0, Math.min(10, n))) + ChatColor.DARK_GRAY + "■".repeat(Math.max(0, 10 - n))));
            return;
        }
        s.healSlot = -1;
        double max = p.getAttribute(Attribute.MAX_HEALTH).getValue();
        p.setHealth(Math.min(max, p.getHealth() + d.data().getDouble("heal", 10)));
        p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add(0, 1.6, 0), 4, 0.3, 0.3, 0.3);
        Items.hud(p, ChatColor.GREEN + Lang.t("gun.treat.done"));
        Items.consumeHand(p);
    }

    /** 持っている銃の弾倉を n 個まで足す。足したら true */
    boolean stock(Player p, int n) {
        Map<String, Integer> want = new HashMap<>();
        for (ItemStack st : p.getInventory().getContents()) {
            Defs.ItemDef d = plugin.items().def(st);
            if (d == null || !d.type().equals("gun")) continue;
            int max = switch (d.data().getString("class", "")) { case "launcher" -> 5; case "pistol" -> 4; default -> 7; };
            want.merge(d.data().getString("ammo", ""), max, Math::max);
        }
        boolean any = false;
        for (Map.Entry<String, Integer> w : want.entrySet()) {
            for (int add = Math.min(n, w.getValue() - plugin.items().count(p, w.getKey())); add > 0; add--) {
                ItemStack st = plugin.items().create(w.getKey());
                if (st == null) break;
                st.setAmount(1);
                if (!p.getInventory().addItem(st).isEmpty()) break;
                any = true;
            }
        }
        return any;
    }

    /** 弾薬箱: 自分と、対戦では近くの味方の弾倉を満たす。車両には使えない */
    private void crate(Player p) {
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (p.hasCooldown(hand)) return;
        p.setCooldown(hand, 20);
        int n = 0;
        for (Player o : p.getWorld().getPlayers()) {
            boolean mate = o == p || o.getLocation().distanceSquared(p.getLocation()) < 25 && plugin.game().allied(p, o) && plugin.game().fighter(o) instanceof Trooper t && t.present();
            if (!mate || !Lang.as(o, () -> stock(o, 99))) continue;
            n++;
            Lang.as(o, () -> Items.hud(o, ChatColor.GREEN + (o == p ? Lang.t("gun.resupply.done") : Lang.t("gun.resupply.by", p.getName()))));
        }
        if (n == 0) { Items.hud(p, ChatColor.GRAY + Lang.t("gun.resupply.full")); return; }
        p.getWorld().playSound(p.getLocation(), "modernwarfare:tool.supply", SoundCategory.PLAYERS, 1, 1);
        Items.consumeHand(p);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMelee(EntityDamageByEntityEvent e) {
        if (Ballistics.shooting() || !(e.getDamager() instanceof Player p) || e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null) return;
        if (d.type().equals("gun")) {
            e.setCancelled(true);
        } else if (d.type().equals("melee") && e.getEntity() instanceof LivingEntity le) {
            Vector f = le.getLocation().getDirection().setY(0), to = le.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
            // 振りかぶり切っていない連打は、背後からでも普通の一撃。溜めの値は Paper では先に戻っているので、溜め 0.9 のときの威力(0.2 + 0.8 * 0.9²)と比べる
            if (f.lengthSquared() > 0 && to.lengthSquared() > 0 && f.angle(to) < Math.toRadians(50) && e.getDamage() >= p.getAttribute(Attribute.ATTACK_DAMAGE).getValue() * 0.848) stab(p, le, e);
        }
    }

    /** 背後からの一撃。試合中は確殺の代わりに、次まで間が要り、悲鳴で近くの敵に気づかれる */
    private void stab(Player p, LivingEntity le, EntityDamageByEntityEvent e) {
        Fighter me = plugin.game().fighter(p), foe = plugin.game().fighter(le);
        if (me != null && foe != null) {
            State s = state(p);
            int now = plugin.now(), wait = s.stabAt + (int) (plugin.getConfig().getDouble("game.backstab-recharge", 5) * 20) - now;
            if (wait > 0) {
                Items.hud(p, ChatColor.GRAY + Lang.t("gun.stab-wait", (wait + 19) / 20));
                return;
            }
            s.stabAt = me.noiseAt = now;
            e.setDamage(1000);
        } else e.setDamage(e.getDamage() * BACKSTAB);
        p.playSound(p, "entity.player.attack.crit", SoundCategory.PLAYERS, 1, 1);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (plugin.vehicles().controlling(p) != null) return;       // 車両側で処理
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null || !d.type().equals("gun")) return;
        e.setCancelled(true);
        if (p.isSneaking()) nextMode(p, d);
        else reload(p, d);
    }

    private void nextMode(Player p, Defs.ItemDef d) {
        List<String> m = plugin.defs().weapons.get(d.id()).modes();
        State s = state(p);
        int i = (s.modes.getOrDefault(d.id(), 0) + 1) % m.size();
        s.modes.put(d.id(), i);
        s.burst = 0;
        Items.hud(p, ChatColor.YELLOW + Lang.t("gun.mode-changed", modeName(m.get(i))));
        p.playSound(p, "modernwarfare:gun.empty", SoundCategory.PLAYERS, 0.6f, 1.4f);
    }

    private Defs.Weapon weapon(ItemStack st, Defs.ItemDef d) { return plugin.defs().weapon(d.id(), plugin.items().attachments(st)); }

    /** 部品が置き換える項目。optic の zoom / scope は銃本来の値より優先する */
    private Defs.Attachment part(ItemStack st, String slot) {
        String id = Items.parse(plugin.items().attachments(st)).get(slot);
        return id == null ? null : plugin.defs().attachments.get(id);
    }

    /** 照準器を付け替えられる銃か。作り付けの照準器を持つ銃は false */
    private boolean mounted(Defs.ItemDef d) { return d.type().equals("gun") && plugin.defs().models.get(d.id()).mounts().contains("optic"); }

    private String scopeOf(ItemStack st, Defs.ItemDef d) {
        Defs.Attachment o = d.type().equals("gun") ? part(st, "optic") : null;
        if (o != null) return o.data().getString("scope");
        return mounted(d) ? null : d.data().getString("scope");
    }

    private void reload(Player p, Defs.ItemDef d) {
        State s = state(p);
        ItemStack st = p.getInventory().getItemInMainHand();
        Defs.Weapon w = weapon(st, d);
        if (s.reloading != null || plugin.items().ammo(st) >= w.mag()) return;
        String ammo = d.data().getString("ammo", "");
        if (!Items.infinite(p) && plugin.items().count(p, ammo) == 0) {
            Defs.ItemDef ad = plugin.defs().items.get(ammo);
            Items.hud(p, ChatColor.RED + Lang.t("gun.no-ammo", ad == null ? ammo : ad.name()));
            p.playSound(p, "modernwarfare:gun.empty", SoundCategory.PLAYERS, 0.8f, 1);
            s.next = plugin.now() + 10;
            return;
        }
        s.reloading = d.id();
        s.reloadEnd = plugin.now() + w.reload();
        p.getWorld().playSound(p.getLocation(), "modernwarfare:gun.reload_out", SoundCategory.PLAYERS, 1, 1);
    }

    private void toggleAim(Player p, Defs.ItemDef d) {
        State s = state(p);
        if (blocked(p)) return;
        if (s.aimSlot >= 0) { stopAim(p); return; }
        s.aimSlot = p.getInventory().getHeldItemSlot();
        ItemStack st = p.getInventory().getItemInMainHand();
        boolean gun = d.type().equals("gun");
        double zoom = d.data().getDouble("zoom", 0.3), move = 1;
        if (gun) {
            Defs.Attachment o = part(st, "optic");
            if (o == null && mounted(d)) zoom = Math.min(zoom, 0.45);      // 照準器を外した狙撃銃は照門で狙う
            if (o != null) zoom = o.data().getDouble("zoom", zoom);
            for (String a : Items.parse(plugin.items().attachments(st)).values()) if (plugin.defs().attachments.containsKey(a)) move *= plugin.defs().attachments.get(a).rate("move");
        }
        AttributeInstance a = p.getAttribute(Attribute.MOVEMENT_SPEED);
        clearZoom(p);
        a.addModifier(new AttributeModifier(aimKey, -Math.min(0.96, 1 - (1 - zoom) * move), AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
        p.playSound(p, "modernwarfare:gun.aim", SoundCategory.PLAYERS, 0.7f, 1);
    }

    /** 乗り物の照準器の拡大。0 で戻す */
    void zoom(Player p, double z) {
        clearZoom(p);
        if (z > 0) p.getAttribute(Attribute.MOVEMENT_SPEED).addModifier(new AttributeModifier(aimKey, -Math.min(0.96, z), AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
    }

    private void clearZoom(Player p) {
        AttributeInstance a = p.getAttribute(Attribute.MOVEMENT_SPEED);
        if (a != null) for (AttributeModifier m : List.copyOf(a.getModifiers())) if (m.getKey().equals(aimKey)) a.removeModifier(m);
    }

    void stopAim(Player p) {
        State s = states.get(p.getUniqueId());
        clearZoom(p);
        if (s == null || s.aimSlot < 0) return;
        s.aimSlot = -1;
        s.aimEnd = plugin.now();
        s.lock.clear();
        p.resetTitle();
    }

    void tick() {
        int now = plugin.now();
        for (Player p : Bukkit.getOnlinePlayers()) Lang.as(p, () -> tick(p, now));
    }

    private void tick(Player p, int now) {
        Defs.ItemDef d = plugin.items().held(p);
        State s = states.get(p.getUniqueId());
        boolean gun = d != null && d.type().equals("gun"), blocked = blocked(p);
        if (s != null) {
            if (s.aimSlot >= 0 && (d == null || !gun && !d.type().equals("binoculars") || s.aimSlot != p.getInventory().getHeldItemSlot() || blocked)) stopAim(p);
            if (s.reloading != null && (!gun || !s.reloading.equals(d.id()))) s.reloading = null;
            if (s.poseSlot >= 0 && (!gun || blocked || s.poseSlot != p.getInventory().getHeldItemSlot())) pose(p, s, 0);
            if ((!gun || blocked) && !gunner(p)) lift(p, s);
        }
        hold(p);
        if (s != null && s.healSlot >= 0) treat(p, s, d, now);
        Vehicle v = plugin.vehicles().controlling(p);
        boolean scoped = s != null && s.aimSlot >= 0 && d != null && !blocked;
        if (scoped) scope(p, d, now);
        else if (stings.containsKey(p.getUniqueId()) && (v == null || !v.sight(p))) overlay(p, null, false);
        if (d == null || blocked) return;
        if (gun) tickGun(p, d, state(p), now);
    }

    /** 武器のある乗り物を運転しているか */
    private boolean gunner(Player p) {
        Vehicle v = plugin.vehicles().controlling(p);
        return v != null && !v.post(p).arms.isEmpty();
    }

    /** 運転中も銃と同じ目印を置き、持ち物に関係なく届くようにする。これが無いと、空を狙ったときに長押しで連射できない */
    private void hold(Player p) {
        boolean on = gunner(p) && plugin.getConfig().getBoolean("hold-to-fire", true);
        if (on) veil(p, state(p), true);
        if (on == holding.contains(p.getUniqueId())) return;
        release(p);
        if (!on) return;
        holding.add(p.getUniqueId());
        p.getAttribute(Attribute.BLOCK_INTERACTION_RANGE).addModifier(new AttributeModifier(holdKey, 60, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
        p.getAttribute(Attribute.BLOCK_BREAK_SPEED).addModifier(new AttributeModifier(holdKey, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
    }

    private void release(Player p) {
        holding.remove(p.getUniqueId());
        for (Attribute k : List.of(Attribute.BLOCK_INTERACTION_RANGE, Attribute.BLOCK_BREAK_SPEED)) {
            AttributeInstance a = p.getAttribute(k);
            if (a != null) for (AttributeModifier m : List.copyOf(a.getModifiers())) if (m.getKey().equals(holdKey)) a.removeModifier(m);
        }
    }

    /** 手の銃の姿勢を変える。構えとダッシュは見た目だけで、持ち替え・終了時に必ず 0 へ戻す */
    private void pose(Player p, State s, int pose) {
        int slot = p.getInventory().getHeldItemSlot();
        if (s.poseSlot >= 0 && s.poseSlot != slot) {
            ItemStack old = p.getInventory().getItem(s.poseSlot);
            if (isGun(old)) { plugin.items().setPose(old, 0); p.getInventory().setItem(s.poseSlot, old); }
            s.poseSlot = -1;
            s.pose = 0;
        }
        if (s.pose == pose) return;
        ItemStack st = p.getInventory().getItemInMainHand();
        if (isGun(st)) { plugin.items().setPose(st, pose); p.getInventory().setItemInMainHand(st); }
        s.pose = pose;
        s.poseSlot = pose == 0 ? -1 : slot;
    }

    private boolean isGun(ItemStack st) {
        Defs.ItemDef d = plugin.items().def(st);
        return d != null && d.type().equals("gun");
    }

    /**
     * 空や 64m より遠くを狙うと、クライアントは長押しを送らない(ブロックを指している間だけ送る)。
     * 本人にだけ見えるバリアブロックを照準の先の空中に置き、どこを狙っても連射できるようにする。
     * 走りながら砲塔を回すと視線が目印を追い越すため、運転中は大きめに近くへ、ずれを見越して置く
     */
    private void veil(Player p, State s, boolean drive) {
        if (!plugin.getConfig().getBoolean("hold-to-fire", true)) return;
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        boolean open = p.getWorld().rayTraceBlocks(eye, dir, 62, FluidCollisionMode.NEVER, false) == null;
        Location at = null;
        if (open) {
            Location to = eye.clone().add(dir.clone().multiply(drive ? 16 : 36));
            if (drive && s.veilEye != null && s.veilEye.getWorld() == eye.getWorld()) {
                Vector turn = dir.clone().subtract(s.veilEye.getDirection()).multiply(16 * 3), move = eye.toVector().subtract(s.veilEye.toVector()).multiply(3);
                if (turn.length() > 5) turn.normalize().multiply(5);
                to.add(turn);                                       // 視線は本人の画面のほうが先を行き、
                if (move.length() < 20) to.subtract(move);          // 機体は本人の画面のほうが数tick 遅れる。瞬間移動は除く
            }
            at = to.getBlock().getLocation();
        }
        s.veilEye = eye;
        int r = drive ? 2 : 1;
        if (Objects.equals(at, s.veilAt) && !s.veilDirty) return;
        s.veilDirty = false;
        s.veilAt = at;
        Map<Location, BlockData> change = new HashMap<>();
        Set<Location> next = new HashSet<>();
        if (at != null) for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) {
            Location l = at.clone().add(x, y, z);
            if (l.getY() < l.getWorld().getMinHeight() || l.getY() >= l.getWorld().getMaxHeight() || !l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4) || !l.getBlock().getType().isAir()) continue;
            next.add(l);
            change.put(l, BARRIER);
        }
        for (Location l : s.veil) if (!next.contains(l) && l.getWorld() == p.getWorld() && l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) change.put(l, l.getBlock().getBlockData());
        s.veil.clear();
        s.veil.addAll(next);
        change.forEach(p::sendBlockChange);
    }

    /** 置いた目印を消す */
    private void lift(Player p, State s) {
        for (Location l : s.veil) if (l.getWorld() == p.getWorld() && l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) p.sendBlockChange(l, l.getBlock().getBlockData());
        s.veil.clear();
        s.veilAt = s.veilEye = null;
    }

    private void scope(Player p, Defs.ItemDef d, int now) {
        String sc = scopeOf(p.getInventory().getItemInMainHand(), d);
        overlay(p, sc == null ? null : sc.equals("ir") ? SCOPE_IR : SCOPE, false);
        boolean thermal = d.type().equals("gun") && "ir".equals(sc) && part(p.getInventory().getItemInMainHand(), "optic") != null;
        if ((d.type().equals("binoculars") || thermal) && now % 10 == 0) {
            Location eye = p.getEyeLocation();
            for (Entity e : p.getNearbyEntities(96, 64, 96)) {
                if (e instanceof LivingEntity le && !(e instanceof org.bukkit.entity.ArmorStand) && plugin.ballistics().isHostile(le, p.getUniqueId())) {
                    Vector v = e.getLocation().toVector().subtract(eye.toVector());
                    if (v.angle(eye.getDirection()) < 0.3 && plugin.ballistics().sees(eye, e.getBoundingBox().getCenter())) {
                        le.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, thermal ? 15 : 60, 0, true, false));
                    }
                }
            }
        }
    }

    private void tickGun(Player p, Defs.ItemDef d, State s, int now) {
        ItemStack st = p.getInventory().getItemInMainHand();
        Defs.Weapon w = weapon(st, d);
        int ammo = plugin.items().ammo(st);
        boolean aim = s.aimSlot >= 0;
        if (!d.id().equals(s.gun)) {        // 発射間隔は銃ごと。持ち替えた先の銃は待たせない
            if (s.gun != null) s.cooldowns.put(s.gun, s.next);
            s.next = s.cooldowns.getOrDefault(d.id(), 0.0);
            s.gun = d.id();
            s.burst = 0;
            s.press = s.holdUntil = -10;
        }
        veil(p, s, false);
        if (s.bloom > 0 && now % 2 == 0) s.bloom--;
        if (s.reloading != null && now >= s.reloadEnd) {
            s.reloading = null;
            if (plugin.items().take(p, d.data().getString("ammo", ""))) {
                ammo = w.mag();
                st = p.getInventory().getItemInMainHand();
                plugin.items().setAmmo(st, ammo);
                p.getInventory().setItemInMainHand(st);
                p.getWorld().playSound(p.getLocation(), "modernwarfare:gun.reload_in", SoundCategory.PLAYERS, 1, 1);
            }
        }
        String mode = w.modes().get(s.modes.getOrDefault(d.id(), 0) % w.modes().size());
        boolean pressed = now - s.press <= 4;       // 発射間隔の間に押した分も少しだけ待つ
        boolean want = mode.equals("auto") ? now <= s.holdUntil || s.press == now : pressed || s.burst > 0;
        // ダッシュ中は銃を体の前に寄せて走り、撃つときに構え直す
        boolean run = p.isSprinting() && !p.isInsideVehicle() && !aim && s.reloading == null;
        if (want && s.pose == 2) s.readyAt = now + 3;
        pose(p, s, aim ? scopeOf(st, d) == null ? 1 : 3 : run && !want && now - s.lastShot > 8 ? 2 : 0);
        st = p.getInventory().getItemInMainHand();
        light(p, st, now);
        boolean needLock = (plugin.defs().weapons.get(d.id()).homing() != Defs.Homing.NONE);
        if (needLock && aim) s.lock.update(plugin, p, p.getEyeLocation(), p.getEyeLocation().getDirection(), w, p.getUniqueId(), null);
        if (want && s.reloading == null) {
            if (ammo <= 0) {
                s.burst = 0;
                if (now >= s.next) reload(p, d);
            } else if (needLock && !s.lock.locked()) {
                Items.hud(p, ChatColor.YELLOW + Lang.t(aim ? "gun.need-lock" : "gun.need-aim"));
                return;
            } else if (now >= s.readyAt) {
                int shots = 0;
                if (s.next < now - 1) s.next = now;
                if (mode.equals("burst") && s.burst <= 0 && s.next < now + 1) s.burst = 3;
                while (s.next < now + 1 && ammo > 0 && shots < 4) {
                    if (ApiImpl.call(new work.maiotanet.modernwarfare.api.event.GunFireEvent(p, d.id())).isCancelled()) { s.burst = 0; s.press = s.holdUntil = -10; break; }
                    shoot(p, w, s, aim, st);
                    s.next += w.interval();
                    s.lastShot = now;
                    ammo--;
                    shots++;
                    if (mode.equals("burst")) {
                        if (--s.burst <= 0) { s.next += 4; s.press = -10; break; }
                    } else if (!mode.equals("auto")) { s.press = -10; break; }
                }
                if (shots > 0 && !Items.infinite(p)) {
                    plugin.items().setAmmo(st, ammo);
                    p.getInventory().setItemInMainHand(st);
                }
            }
        }
        if (now % 3 == 0) {
            String t = s.reloading != null ? ChatColor.YELLOW + Lang.t("gun.reloading", Math.max(0, 100 - (s.reloadEnd - now) * 100 / w.reload()))
                    : (ammo == 0 ? ChatColor.RED : ChatColor.WHITE) + Lang.t("gun.status", ammo, w.mag(),
                    Items.infinite(p) ? "∞" : plugin.items().count(p, d.data().getString("ammo", "")));
            Items.hud(p, ChatColor.GRAY + d.name() + " [" + modeName(mode) + "]  " + t + (needLock && aim ? "  " + s.lock.text() : ""));
        }
    }

    /** 側面の部品。レーザーは光点、ライトは目の前の敵の視界を奪う */
    private void light(Player p, ItemStack st, int now) {
        Defs.Attachment a = part(st, "side");
        if (a == null || now % 2 != 0) return;
        Location eye = p.getEyeLocation();
        double range = a.data().getDouble("range", 20);
        if (a.id().equals("laser_sight")) {
            RayTraceResult r = p.getWorld().rayTrace(eye, eye.getDirection(), range, FluidCollisionMode.NEVER, true, 0.05, x -> x != p && x instanceof LivingEntity);
            if (r != null) p.getWorld().spawnParticle(Particle.DUST, r.getHitPosition().subtract(eye.getDirection().multiply(0.05)).toLocation(p.getWorld()), 1, 0, 0, 0, 0, LASER);
        } else if (now % 10 == 0) {
            for (Entity e : p.getNearbyEntities(range, range, range)) {
                if (!(e instanceof LivingEntity le) || !plugin.ballistics().isHostile(le, p.getUniqueId())) continue;
                Vector v = le.getEyeLocation().toVector().subtract(eye.toVector());
                if (v.lengthSquared() < range * range && v.angle(eye.getDirection()) < 0.3 && le.getEyeLocation().getDirection().dot(eye.getDirection()) < -0.4
                        && plugin.ballistics().sees(eye, le.getEyeLocation().toVector())) le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 25, 0, true, false));
            }
        }
    }

    private void shoot(Player p, Defs.Weapon w, State s, boolean aim, ItemStack st) {
        boolean prone = plugin.stance().prone(p), low = prone || p.isSneaking();
        boolean rest = low && part(st, "under") != null && part(st, "under").data().getBoolean("bipod");
        double f = (aim ? w.aim() : w.hip()) * (rest ? 0.4 : prone ? 0.5 : low ? 0.7 : 1) * (p.isSprinting() ? 1.6 : 1) * (1 + s.bloom * 0.08);
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        plugin.ballistics().fire(eye, dir, w, f, p, p.getUniqueId(), plugin.vehicles().riding(p), s.lock.get());
        s.bloom = Math.min(14, s.bloom + 2);
        double kick = w.recoil() * (aim ? 0.75 : 0.6) * (rest ? 0.35 : prone ? 0.55 : low ? 0.8 : 1);
        if (kick > 0) Nms.kick(p, (float) ((Math.random() - 0.5) * kick * 0.8), (float) -kick);
        Vector right = dir.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() > 1e-6) right.normalize();
        Location m = eye.clone().add(dir.clone().multiply(1.1)).add(right.multiply(aim ? 0 : 0.28)).subtract(0, aim ? 0.12 : 0.22, 0);
        Defs.Attachment mz = part(st, "muzzle");
        if (plugin.game().fighter(p) instanceof Trooper t) {
            t.shotAt = plugin.now();
            if (mz == null || !mz.data().contains("sound")) t.noiseAt = t.shotAt;
        }
        for (Player o : p.getWorld().getPlayers()) {
            if (o == p && aim || o.getLocation().distanceSquared(m) > 64 * 64) continue;        // 構えている本人には出さない(照準を隠すため)
            if (mz == null || !mz.data().contains("sound")) o.spawnParticle(Particle.SMALL_FLAME, m, 2, 0.02, 0.02, 0.02, 0.01);
            o.spawnParticle(Particle.SMOKE, m, 2, 0.02, 0.02, 0.02, 0.01);
        }
        if ("rocket".equals(w.model()) || w.homing() != Defs.Homing.NONE) {       // 後方噴射
            p.getWorld().spawnParticle(Particle.CLOUD, eye.clone().subtract(dir.clone().multiply(1.3)), 12, 0.2, 0.2, 0.2, 0.08);
        }
    }

    @EventHandler
    public void onHeld(PlayerItemHeldEvent e) {
        stopAim(e.getPlayer());
        State s = states.get(e.getPlayer().getUniqueId());
        if (s != null) pose(e.getPlayer(), s, 0);       // この時点の手はまだ元の銃
    }

    /** 構えた状態のまま捨てると見た目のフラグが残るため戻す */
    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        ItemStack st = e.getItemDrop().getItemStack();
        if (!isGun(st)) return;
        Player p = e.getPlayer();
        State s = state(p);
        s.noSwing = plugin.now() + 1;        // 捨てる動作の腕振りで撃たないようにする
        plugin.items().setPose(st, 0);
        e.getItemDrop().setItemStack(st);
        s.pose = 0;
        s.poseSlot = -1;
        if (p.isSneaking() && p.getOpenInventory().getType() != InventoryType.CHEST && p.hasPermission("modernwarfare.use")) {
            e.setCancelled(true);
            int slot = p.getInventory().getHeldItemSlot();
            Bukkit.getScheduler().runTask(plugin, () -> { if (p.getInventory().getHeldItemSlot() == slot) Lang.as(p, () -> plugin.gunsmith().open(p)); });
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        for (ItemStack st : e.getDrops()) {
            Defs.ItemDef d = plugin.items().def(st);
            if (d != null && d.type().equals("gun")) plugin.items().setPose(st, 0);
        }
        reset(e.getEntity());
    }

    @EventHandler public void onQuit(PlayerQuitEvent e) { reset(e.getPlayer()); }
    @EventHandler public void onWorld(PlayerChangedWorldEvent e) { lower(e.getPlayer()); }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {      // 異常終了で残った構えの掃除
        clearZoom(e.getPlayer());
        release(e.getPlayer());
        for (ItemStack st : e.getPlayer().getInventory().getContents()) {
            Defs.ItemDef d = plugin.items().def(st);
            if (d != null && d.type().equals("gun") && st.getItemMeta().hasCustomModelDataComponent()) plugin.items().setPose(st, 0);
        }
    }

    /** 持ち物を保存・交換する前に、手の銃を元の姿勢へ戻す */
    void lower(Player p) {
        stopAim(p);
        State s = states.get(p.getUniqueId());
        if (s != null) { pose(p, s, 0); lift(p, s); }
    }

    private void reset(Player p) {
        lower(p);
        release(p);
        states.remove(p.getUniqueId());
        stings.remove(p.getUniqueId());
    }

    void resetAll() { Bukkit.getOnlinePlayers().forEach(this::reset); }
    void shutdown() { resetAll(); }
}
