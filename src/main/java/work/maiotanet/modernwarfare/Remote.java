package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 無人機の遠隔操縦。プレイヤー本人を隠して機体に乗せ、元の場所には身代わり(Mannequin)を立てる。
 * 戻る場所はプレイヤー自身のデータにも書くので、異常終了しても次の参加時に元の場所へ戻る。
 */
final class Remote implements Listener {
    private record Session(Player player, Vehicle vehicle, Location home, Mannequin body, Chunk chunk) {}

    private final ModernWarfarePlugin plugin;
    private final Vehicles vehicles;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final NamespacedKey homeKey, linkKey;

    Remote(ModernWarfarePlugin plugin, Vehicles vehicles) {
        this.plugin = plugin;
        this.vehicles = vehicles;
        homeKey = plugin.key("remote_home");
        linkKey = plugin.key("link");
    }

    void link(Player p, Vehicle v) {
        if (v.owner() != null && !plugin.ballistics().friendly(p, v.owner())) { Items.hud(p, ChatColor.RED + Lang.t("remote.not-yours")); return; }
        ItemStack st = p.getInventory().getItemInMainHand();
        ItemMeta m = st.getItemMeta();
        m.getPersistentDataContainer().set(linkKey, PersistentDataType.STRING, v.id().toString());
        st.setItemMeta(m);
        p.getInventory().setItemInMainHand(st);
        p.playSound(p, "modernwarfare:remote.link", SoundCategory.PLAYERS, 0.8f, 1);
        start(p, v);
    }

    void connect(Player p) {
        String s = p.getInventory().getItemInMainHand().getItemMeta().getPersistentDataContainer().get(linkKey, PersistentDataType.STRING);
        Vehicle v = s == null ? null : vehicles.byId(UUID.fromString(s));
        if (v == null || !v.alive()) { Items.hud(p, ChatColor.RED + Lang.t("remote.no-drone")); return; }
        start(p, v);
    }

    void start(Player p, Vehicle v) {
        if (sessions.containsKey(p.getUniqueId()) || p.isInsideVehicle()) return;
        if (v.full()) { Items.hud(p, ChatColor.RED + Lang.t("remote.busy")); return; }
        Location home = p.getLocation();
        double range = plugin.getConfig().getDouble("remote.range", 400);
        if (v.world() != home.getWorld() || v.location().distanceSquared(home) > range * range) { Items.hud(p, ChatColor.RED + Lang.t("remote.out-of-range")); return; }
        writeHome(p, home);
        Mannequin body = home.getWorld().spawn(home, Mannequin.class, m -> {
            m.setPersistent(false);
            m.setPlayerProfile(p.getPlayerProfile());
            m.setCustomName(p.getName());
            m.setCustomNameVisible(true);
            m.setHideDescription(true);
            m.getEquipment().setArmorContents(p.getInventory().getArmorContents());
            m.getEquipment().setItemInMainHand(p.getInventory().getItemInMainHand());
            m.setHealth(Math.min(m.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue(), Math.max(1, p.getHealth())));
        });
        Chunk c = home.getChunk();
        c.addPluginChunkTicket(plugin);
        sessions.put(p.getUniqueId(), new Session(p, v, home, body, c));
        p.teleport(v.location());
        if (!vehicles.enter(p, v)) { end(p); return; }
        p.sendMessage(ChatColor.GREEN + "[" + v.def().name() + "] " + ChatColor.GRAY + Lang.t("remote.piloting"));
    }

    /** 降車・破壊で呼ばれる。遠隔操縦中だったら true */
    boolean dismounted(Player p, Location at) {
        Session s = sessions.get(p.getUniqueId());
        if (s == null) return false;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (sessions.get(p.getUniqueId()) == s) end(p, !Vehicles.moved(p, at, s.vehicle));     // 他所へテレポートされたなら引き戻さない
        });
        return true;
    }

    /** 操縦中に死んだら、リスポーン先から引き戻さない */
    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (!active(e.getEntity())) return;
        end(e.getEntity(), false);
    }

    void end(Player p) { end(p, true); }

    private void end(Player p, boolean back) {
        Session s = sessions.remove(p.getUniqueId());
        if (s == null) return;
        if (s.body.isValid()) s.body.remove();
        release(s.chunk);
        p.leaveVehicle();
        vehicles.setHidden(p, false);
        p.setFallDistance(0);
        // 戻せなかったときは記録を残し、次の参加時に戻す
        if (!back || p.teleport(s.home)) p.getPersistentDataContainer().remove(homeKey);
        p.playSound(p, "modernwarfare:remote.unlink", SoundCategory.PLAYERS, 0.8f, 1);
    }

    private void release(Chunk c) {
        if (sessions.values().stream().noneMatch(o -> o.chunk.getX() == c.getX() && o.chunk.getZ() == c.getZ() && o.chunk.getWorld() == c.getWorld())) c.removePluginChunkTicket(plugin);
    }

    void tick() {
        double range = plugin.getConfig().getDouble("remote.range", 400);
        for (Session s : List.copyOf(sessions.values())) {
            Player p = s.player;
            if (!s.body.isValid()) { p.leaveVehicle(); end(p); continue; }
            if (plugin.now() % 10 != 0) continue;
            double d = p.getWorld() == s.home.getWorld() ? p.getLocation().distance(s.home) : Double.MAX_VALUE;
            if (d > range) {
                Lang.as(p, () -> Items.hud(p, ChatColor.RED + Lang.t("remote.lost")));
                p.leaveVehicle();
                end(p);
            } else if (d > range * 0.85) Lang.as(p, () -> p.sendTitle("", ChatColor.RED + Lang.t("remote.weak"), 0, 15, 5));
        }
    }

    /** 身代わりへの攻撃は操縦を切って本人が受ける */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBody(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Mannequin m)) return;
        for (Session s : List.copyOf(sessions.values())) {
            if (!s.body.equals(m)) continue;
            e.setCancelled(true);
            double dmg = e.getDamage();
            var by = e instanceof EntityDamageByEntityEvent b ? b.getDamager() : null;
            Bukkit.getScheduler().runTask(plugin, () -> {
                s.player.leaveVehicle();
                end(s.player);
                if (s.player.isOnline()) { if (by != null) Ballistics.damage(s.player, dmg, by); else s.player.damage(dmg); }
            });
            return;
        }
    }

    private void writeHome(Player p, Location l) {
        p.getPersistentDataContainer().set(homeKey, PersistentDataType.STRING,
                l.getWorld().getUID() + ";" + l.getX() + ";" + l.getY() + ";" + l.getZ() + ";" + l.getYaw() + ";" + l.getPitch());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onJoin(PlayerJoinEvent e) {
        PersistentDataContainer c = e.getPlayer().getPersistentDataContainer();
        String s = c.get(homeKey, PersistentDataType.STRING);
        if (s == null) return;
        c.remove(homeKey);
        String[] a = s.split(";");
        World w = Bukkit.getWorld(UUID.fromString(a[0]));
        if (w != null) e.getPlayer().teleport(new Location(w, Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]), Float.parseFloat(a[4]), Float.parseFloat(a[5])));
    }

    boolean active(Player p) { return sessions.containsKey(p.getUniqueId()); }
    /** 待機ワールドや試合へ移る前に、その場で操縦を終えて元の場所へ戻す */
    void cut(Player p) { if (active(p)) { p.leaveVehicle(); end(p); } }
    void quit(Player p) { end(p); }
    void shutdown() { for (Session s : List.copyOf(sessions.values())) { s.player.leaveVehicle(); end(s.player); } }
}
