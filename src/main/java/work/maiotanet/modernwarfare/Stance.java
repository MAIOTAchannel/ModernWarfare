package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleSwimEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 匍匐とスライディング。
 * 体を低くする姿勢は「泳ぎ」と同じもの。クライアントは自分の姿勢を自分で決めるので、本人にだけ見えない天井を頭上に置いて立てなくする。
 */
final class Stance implements Listener {
    private static final int DOUBLE = 8, SLIDE = 14, REST = 30;

    private static final class State {
        boolean prone, forced;
        int tap = -100, sprint = -100, slideAt = -100, slideEnd = -1;
        Vector dir;
        Map<Location, BlockData> roof = Map.of();
    }

    private final ModernWarfarePlugin plugin;
    private final Map<UUID, State> states = new HashMap<>();
    private final BlockData barrier = Material.BARRIER.createBlockData(), thin;

    Stance(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        TrapDoor t = (TrapDoor) Material.IRON_TRAPDOOR.createBlockData();
        t.setHalf(Bisected.Half.TOP);
        thin = t;
    }

    private State state(Player p) { return states.computeIfAbsent(p.getUniqueId(), k -> new State()); }
    boolean prone(Player p) { State s = states.get(p.getUniqueId()); return s != null && s.prone; }
    boolean sliding(Player p) { State s = states.get(p.getUniqueId()); return s != null && s.slideEnd >= plugin.now(); }

    /** 専用ワールドの中か、銃を手にしている間だけ使える(普段の生活の操作を邪魔しない) */
    private boolean usable(Player p) {
        if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE || !p.hasPermission("modernwarfare.use")) return false;
        Defs.ItemDef d = plugin.items().held(p);
        return Game.temporary(p.getWorld()) || d != null && d.type().equals("gun");
    }

    private boolean able(Player p) { return !p.isDead() && !p.isInsideVehicle() && !p.isFlying() && !p.isGliding() && !p.isInWater() && !p.isSleeping(); }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent e) {
        if (!e.isSneaking()) return;
        Player p = e.getPlayer();
        State s = state(p);
        int now = plugin.now();
        if (s.forced) return;
        if (s.prone) { stand(p); s.tap = -100; return; }
        if (!usable(p) || !able(p) || !grounded(p)) return;
        if (now - s.tap <= DOUBLE) { s.tap = -100; lie(p, false); return; }
        s.tap = now;
        if (now - s.sprint <= 3 && now - s.slideAt >= REST) slide(p, s, now);
    }

    @SuppressWarnings("deprecation")
    private static boolean grounded(Player p) { return p.isOnGround(); }

    private void slide(Player p, State s, int now) {
        double r = Math.toRadians(p.getLocation().getYaw());
        s.dir = new Vector(-Math.sin(r), 0, Math.cos(r));
        s.slideAt = now;
        s.slideEnd = now + SLIDE;
        p.getWorld().playSound(p.getLocation(), "block.gravel.step", SoundCategory.PLAYERS, 0.9f, 0.7f);
    }

    /** 伏せる。forced なら自分では起き上がれない(仮死) */
    void lie(Player p, boolean forced) {
        State s = state(p);
        s.prone = true;
        s.forced = forced;
        s.slideEnd = -1;
        p.setSprinting(false);
        p.setSwimming(true);
        roof(p, s, true);
        if (!forced) Items.notice(p, "匍匐  (しゃがむ・ジャンプ: 起き上がる)");
    }

    /** 自分の操作で伏せる・起きる(/mw prone) */
    void toggle(Player p) {
        State s = state(p);
        if (s.forced) return;
        if (s.prone) stand(p); else if (usable(p) && able(p) && grounded(p)) lie(p, false);
    }

    void stand(Player p) {
        State s = states.get(p.getUniqueId());
        if (s == null || !s.prone) return;
        s.prone = s.forced = false;
        clear(p, s);
        p.setSwimming(false);
    }

    void tick() {
        int now = plugin.now();
        for (Player p : Bukkit.getOnlinePlayers()) {
            State s = states.get(p.getUniqueId());
            if (s == null) { if (!p.isSprinting()) continue; s = state(p); }
            if (p.isSprinting()) s.sprint = now;
            if (s.slideEnd >= now) push(p, s, now);
            if (!s.prone) continue;
            if (s.forced ? p.isDead() : !able(p) || !usable(p) || p.getCurrentInput().isJump()) { stand(p); continue; }
            if (!p.isSwimming()) p.setSwimming(true);
            roof(p, s, now % 10 == 0);
        }
    }

    private void push(Player p, State s, int now) {
        if (!able(p) || !p.isSneaking() && now - s.slideAt > 2) { s.slideEnd = -1; return; }       // しゃがみを離すと止まる
        double v = 0.62 - 0.38 * (now - s.slideAt) / SLIDE;
        p.setVelocity(s.dir.clone().multiply(v).setY(grounded(p) ? -0.08 : Math.min(0, p.getVelocity().getY())));
        if (now % 2 == 0 && grounded(p)) {
            Block b = p.getLocation().subtract(0, 0.2, 0).getBlock();
            if (!b.isPassable()) p.getWorld().spawnParticle(Particle.BLOCK, p.getLocation().add(0, 0.05, 0), 6, 0.2, 0.02, 0.2, 0, b.getBlockData());
        }
    }

    /** 頭上の見えない天井。本人の周りだけに置き、動いたら移す */
    private void roof(Player p, State s, boolean all) {
        Location l = p.getLocation();
        double y = l.getY();
        int by = (int) Math.ceil(y + 0.6 - 1e-4);
        BlockData d = barrier;
        if (by > y + 1.45) { by--; d = thin; }                 // 半ブロックの上では、薄い天井を使う
        Map<Location, BlockData> want = new HashMap<>();
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            Block b = l.getWorld().getBlockAt(l.getBlockX() + i, by, l.getBlockZ() + j);
            if (!b.isPassable() || b.isLiquid()) continue;          // 背の高い草などは、本人の画面でだけ天井に置き換える
            // 隣が段差なら空けておき、段の上へ這い上がれるようにする
            if ((i != 0 || j != 0) && !l.getWorld().getBlockAt(l.getBlockX() + i, (int) Math.floor(y + 0.05), l.getBlockZ() + j).isPassable()) continue;
            want.put(b.getLocation(), d);
        }
        for (Location o : s.roof.keySet()) if (!want.containsKey(o)) real(p, o);
        for (Map.Entry<Location, BlockData> e : want.entrySet()) if (all || !e.getValue().equals(s.roof.get(e.getKey()))) p.sendBlockChange(e.getKey(), e.getValue());
        s.roof = want;
    }

    private void clear(Player p, State s) {
        for (Location o : s.roof.keySet()) real(p, o);
        s.roof = Map.of();
    }

    private static void real(Player p, Location o) {
        if (o.getWorld() == p.getWorld() && o.getWorld().isChunkLoaded(o.getBlockX() >> 4, o.getBlockZ() >> 4)) p.sendBlockChange(o, o.getBlock().getBlockData());
    }

    /** 泳ぎの姿勢はサーバーが毎 tick 解こうとするので、伏せている間は止める */
    @EventHandler
    public void onSwim(EntityToggleSwimEvent e) { if (!e.isSwimming() && e.getEntity() instanceof Player p && prone(p)) e.setCancelled(true); }

    /** 天井を指してクリックすると、サーバーが実物(空気)を送り返して穴が空くので、すぐ置き直す */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onTouch(org.bukkit.event.player.PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (!prone(p)) return;
        Bukkit.getScheduler().runTask(plugin, () -> { State s = states.get(p.getUniqueId()); if (s != null && s.prone && p.isOnline()) roof(p, s, true); });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        stand(e.getPlayer());
        states.remove(e.getPlayer().getUniqueId());
    }

    void shutdown() { for (Player p : Bukkit.getOnlinePlayers()) stand(p); }
}
