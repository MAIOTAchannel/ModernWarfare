package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** プレイ・オブ・ザ・ゲーム。歩兵の動きを録っておき、短い間にいちばん多く倒した場面を試合の後に流す */
final class Highlight {
    /** 何 tick ごとに録るか、録画を残す長さ、撃破の前後に含める長さ、続けて倒したとみなす間隔 */
    private static final int STEP = 2, KEEP = 260, LEAD = 60, TAIL = 24, CHAIN = 160;
    /** 終了から場所の移動、再生の開始まで */
    private static final int CUT = 70, ROLL = 90;
    private static final int CAST = 40, FAR = 60;

    private record Snap(double x, double y, double z, float yaw, float pitch, Pose pose, String item, boolean shot) {
        double distance(Snap o) { return Math.sqrt((x - o.x) * (x - o.x) + (y - o.y) * (y - o.y) + (z - o.z) * (z - o.z)); }
    }

    private record Frame(int at, Map<Fighter, Snap> who) {}

    private final ModernWarfarePlugin plugin;
    private final Match match;
    private final Deque<Frame> tape = new ArrayDeque<>();
    private final Map<Fighter, List<Integer>> kills = new HashMap<>();
    // いちばん良い場面
    private Fighter star;
    private double score;
    private int count, from, to;
    private boolean pending;
    private List<Frame> clip = List.of();
    // 再生
    private final Map<Fighter, Mannequin> actors = new HashMap<>();
    private final Map<Fighter, String> held = new HashMap<>();
    private Set<Fighter> cast;
    private ItemDisplay camera;

    Highlight(ModernWarfarePlugin plugin, Match match) {
        this.plugin = plugin;
        this.match = match;
    }

    private boolean enabled() { return plugin.getConfig().getBoolean("game.play-of-the-game", true); }

    // ------------------------------------------------------------ 録画
    void tick(int now) {
        if (now % STEP != 0 || !enabled()) return;
        Map<Fighter, Snap> who = new HashMap<>();
        for (Fighter f : match.fighters.values()) {
            if (!f.present() || riding(f)) continue;
            LivingEntity e = f.entity();
            Location l = e.getLocation();
            Pose pose = switch (e.getPose()) { case SNEAKING -> Pose.SNEAKING; case SWIMMING -> Pose.SWIMMING; default -> Pose.STANDING; };
            who.put(f, new Snap(l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch(), pose,
                    f instanceof Bot b ? b.gun() : plugin.items().id(((Player) e).getInventory().getItemInMainHand()), now - f.shotAt < STEP));
        }
        tape.add(new Frame(now, who));
        while (tape.getFirst().at < now - KEEP) tape.removeFirst();
        if (pending && now >= to) keep();
    }

    private void keep() {
        pending = false;
        clip = tape.stream().filter(f -> f.at >= from).toList();
    }

    private boolean riding(Fighter f) { return f instanceof Bot b ? b.vehicle != null : plugin.vehicles().controlling((Player) f.entity()) != null || plugin.vehicles().riding(f.entity()) != null; }

    /** 徒歩での撃破を数える */
    void kill(Fighter by, int now) {
        if (!enabled() || !by.present() || riding(by)) return;
        List<Integer> l = kills.computeIfAbsent(by, k -> new ArrayList<>());
        l.removeIf(at -> now - at > CHAIN);
        l.add(now);
        double s = l.size() * l.size() * (by instanceof Trooper ? 1.5 : 1);          // 同じくらいなら人の場面を選ぶ
        if (s <= score) return;
        score = s;
        star = by;
        count = l.size();
        from = l.getFirst() - LEAD;
        to = now + TAIL;
        pending = true;
    }

    // ------------------------------------------------------------ 再生
    /** 試合の終了後、毎 tick。流し終えるまで true */
    boolean play(int now) {
        if (pending) keep();
        if (clip.isEmpty() || !enabled()) return false;
        int t = now - match.endedAt;
        if (t < CUT) return true;
        if (camera == null) open();
        int i = (t - ROLL) / STEP;
        if (i >= clip.size() + 10) return false;
        if (t >= ROLL) for (Trooper v : match.troopers()) watch(v.player());
        if (t == ROLL) for (Trooper v : match.troopers()) if (v.player() != null) Lang.as(v.player(), () -> v.player().sendTitle(ChatColor.GOLD + "" + ChatColor.BOLD + Lang.t("match.potg.title"), star.side.chat + star.name + ChatColor.WHITE + "  " + Lang.t("match.potg.kills", count), 5, 60, 15));
        if (t >= ROLL && (t - ROLL) % STEP == 0 && i < clip.size()) show(clip.get(i));
        return true;
    }

    private void open() {
        Map<Fighter, Double> near = new HashMap<>();
        Snap first = null;
        for (Frame f : clip) {
            Snap s = f.who.get(star);
            if (s == null) continue;
            if (first == null) first = s;
            f.who.forEach((k, v) -> near.merge(k, v.distance(s), Math::min));
        }
        cast = new HashSet<>(near.entrySet().stream().filter(e -> e.getValue() < FAR).sorted(Map.Entry.comparingByValue(Comparator.naturalOrder())).limit(CAST).map(Map.Entry::getKey).toList());
        Location at = first == null ? match.bases.get(star.side) : view(first);
        camera = match.world.spawn(at, ItemDisplay.class, d -> { d.setPersistent(false); d.setTeleportDuration(STEP + 1); });
        for (Trooper v : match.troopers()) if (v.player() != null && v.player().getGameMode() == GameMode.SPECTATOR) v.player().teleport(at);       // 先に移して、地形を読み込ませる
    }

    /** 肩越しに見る位置。壁があれば手前へ寄せる */
    private Location view(Snap s) {
        double eye = s.pose == Pose.SWIMMING ? 0.5 : s.pose == Pose.SNEAKING ? 1.3 : 1.62;
        Location e = new Location(match.world, s.x, s.y + eye, s.z, s.yaw, s.pitch);
        Vector d = e.getDirection(), right = new Vector(-Math.cos(Math.toRadians(s.yaw)), 0, -Math.sin(Math.toRadians(s.yaw)));
        Vector back = d.multiply(-2.8).add(right.multiply(0.8)).add(new Vector(0, 0.35, 0));
        double n = back.length();
        back.multiply(1 / n);
        RayTraceResult r = match.world.rayTraceBlocks(e, back, n + 0.3, FluidCollisionMode.NEVER, true);
        if (r != null) n = Math.max(0, r.getHitPosition().distance(e.toVector()) - 0.3);
        return e.add(back.multiply(n));
    }

    private void watch(Player p) {
        if (p == null || p.getGameMode() != GameMode.SPECTATOR || p.getWorld() != match.world || !camera.isValid() || camera.equals(p.getSpectatorTarget())) return;
        p.setSpectatorTarget(camera);           // しゃがんで外れても掛け直す
    }

    private void show(Frame f) {
        for (Fighter k : cast) {
            Snap s = f.who.get(k);
            Mannequin m = actors.get(k);
            if (s == null) {                    // 倒れた
                if (m != null && m.getPose() != Pose.SLEEPING) { m.getEquipment().setItemInMainHand(null); held.remove(k); m.setPose(Pose.SLEEPING); }
                continue;
            }
            Location l = new Location(match.world, s.x, s.y, s.z, s.yaw, s.pitch);
            if (m == null) actors.put(k, m = actor(k, l));
            m.teleport(l);
            m.setRotation(s.yaw, s.pitch);
            if (m.getPose() != s.pose) m.setPose(s.pose);
            String item = s.item == null ? "" : s.item;
            if (!item.equals(held.put(k, item))) m.getEquipment().setItemInMainHand(item.isEmpty() ? null : plugin.items().create(item));
            Defs.Weapon w = plugin.defs().weapons.get(item);
            if (s.shot && w != null) {
                Location muzzle = m.getEyeLocation().add(l.getDirection().multiply(1.1)).subtract(0, 0.2, 0);
                match.world.playSound(muzzle, w.sound(), SoundCategory.PLAYERS, w.volume(), w.pitch());
                match.world.spawnParticle(Particle.SMALL_FLAME, muzzle, 3, 0.02, 0.02, 0.02, 0.01);
            }
        }
        Snap s = f.who.get(star);
        if (s != null) camera.teleport(view(s));
    }

    private Mannequin actor(Fighter f, Location l) {
        return match.world.spawn(l, Mannequin.class, m -> {
            m.setPersistent(false);
            m.setGravity(false);
            m.setImmovable(true);
            m.setInvulnerable(true);
            m.addScoreboardTag("mw_replay");
            Bot.dress(plugin, m, f);
            if (f == star) { m.setCustomName(ChatColor.GOLD + "★ " + f.side.chat + f.name); m.setCustomNameVisible(true); }
        });
    }

    /** 試合から抜ける人の視点を戻す */
    void release(Player p) {
        if (p != null && camera != null && p.getGameMode() == GameMode.SPECTATOR && p.getSpectatorTarget() != null) p.setSpectatorTarget(null);
    }

    void clear() {
        actors.values().forEach(Entity::remove);
        actors.clear();
        if (camera != null) camera.remove();
        tape.clear();
    }
}
