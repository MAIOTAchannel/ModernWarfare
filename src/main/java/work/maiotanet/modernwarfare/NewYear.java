package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.meta.FireworkMeta;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** 年越し。決めた日時に合わせて秒読みし、年が明けたら全員の頭上に花火を上げる。時刻は tick ではなく実時間で計る */
final class NewYear implements Listener {
    private static final String TAG = "mw_new_year";
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MM-dd HH:mm[:ss]");
    private static final int[] COLORS = {0xFF4040, 0xFFB020, 0xFFF060, 0x50E070, 0x40C0FF, 0x6070FF, 0xD060FF, 0xFFFFFF};
    private static final int WAVE = 24;         // 1回に上げる花火の上限。人数が多いサーバーで増えすぎないように

    /** 空の数字の形。1行5マスを7行、上から */
    private static final String[] DIGITS = {
            ".###.#...##..###.#.###..##...#.###.", "..#...##....#....#....#....#...###.", ".###.#...#....#...#...#...#...#####", "####.....#....#.###.....#....#####.", "...#...##..#.#.#..#.#####...#....#.",
            "######....####.....#....##...#.###.", ".###.#....#....####.#...##...#.###.", "#####....#...#...#...#....#....#...", ".###.#...##...#.###.#...##...#.###.", ".###.#...##...#.####....#....#.###."};
    private static final double CELL = 1.5, FAR = 45, UP = 22;      // マスの間隔、見ている人からの距離と高さ(ブロック)

    private final ModernWarfarePlugin plugin;
    private final Random random = new Random();
    private final Set<UUID> dark = new HashSet<>();     // 夜空を見せている人
    private long target = Long.MAX_VALUE;               // 年が明ける時刻(ミリ秒)
    private long until;                                 // 花火を上げ終える時刻
    private long said = -1;                             // 最後に読んだ秒
    private boolean trial;                              // /mw newyear で始めたもの
    private int year;
    private int shown;                                  // 花火の間、空に出す年
    private final Map<UUID, Location> skies = new HashMap<>();      // 空の数字を出す向きと、見ている人の場所

    NewYear(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        load();
    }

    /** 設定を読み、次の年明けの時刻を決める。花火の途中なら続ける */
    void load() {
        trial = false;
        schedule();
    }

    private void schedule() {
        said = -1;
        target = Long.MAX_VALUE;
        var c = plugin.getConfig();
        if (!c.getBoolean("new-year.enabled", true)) return;
        String time = c.getString("new-year.time", "01-01 00:00"), zone = c.getString("new-year.zone", "");
        try {
            var at = FORMAT.parse(time.trim());
            ZonedDateTime now = ZonedDateTime.now(zone.isBlank() ? ZoneId.systemDefault() : ZoneId.of(zone.trim()));
            ZonedDateTime next = MonthDay.from(at).atYear(now.getYear()).atTime(LocalTime.from(at)).atZone(now.getZone());
            if (!next.isAfter(now)) next = MonthDay.from(at).atYear(now.getYear() + 1).atTime(LocalTime.from(at)).atZone(now.getZone());
            aim(next);
        } catch (DateTimeException e) {
            plugin.getLogger().warning(Lang.t("log.core.new-year-bad", time, zone));
        }
    }

    private void aim(ZonedDateTime at) {
        target = at.toInstant().toEpochMilli();
        year = at.plusMonths(6).getYear();      // 12-31 23:59 のように少し早めても、明ける年を出す
    }

    /** 今すぐ秒読みから試す。終わると、設定の日時を待つ状態に戻る */
    void start() {
        trial = true;
        said = -1;
        until = 0;
        aim(Instant.now().plusSeconds(countdown() + 1).atZone(ZoneId.systemDefault()));
    }

    private int countdown() { return Math.clamp(plugin.getConfig().getInt("new-year.countdown", 10), 0, 60); }
    private long duration() { return Math.clamp(plugin.getConfig().getInt("new-year.duration", 60), 0, 600) * 1000L; }

    void tick() {
        long now = System.currentTimeMillis();
        if (now >= target) {
            boolean late = now - target > 10_000;       // サーバーが止まっていて過ぎた分は祝わない
            if (!late) {
                until = target + duration();
                shown = year;
                skies.clear();
                celebrate();
            }
            trial = false;
            schedule();
        } else if (target != Long.MAX_VALUE) count((target - now + 999) / 1000);
        if (now < until) {
            if (plugin.now() % 20 == 0) night();
            if (plugin.now() % 12 == 0) launch();
            if (plugin.now() % 20 == 10) digits();
        } else if (!dark.isEmpty()) day();
    }

    private void count(long left) {
        if (left == said) return;
        said = left;
        if (left == 60 && !trial) Lang.broadcast(() -> ChatColor.GOLD + Lang.t("new-year.soon", year));
        if (left > countdown()) return;
        for (Player p : Bukkit.getOnlinePlayers()) Lang.as(p, () -> {
            String n = (left <= 3 ? ChatColor.RED : ChatColor.GOLD) + "" + ChatColor.BOLD + left;
            // 試合中は照準をふさがないよう、小さい字で出す
            if (plugin.game().fighter(p) != null) p.sendTitle("", ChatColor.YELLOW + Lang.t("new-year.count", year) + "  " + n, 0, 25, 5);
            else p.sendTitle(n, ChatColor.YELLOW + Lang.t("new-year.count", year), 0, 25, 5);
            p.playSound(p, "minecraft:block.note_block.pling", SoundCategory.MASTER, 0.7f, left <= 3 ? 1.5f : 1);
        });
    }

    private void celebrate() {
        for (Player p : Bukkit.getOnlinePlayers()) Lang.as(p, () -> {
            p.sendTitle(ChatColor.GOLD + "" + ChatColor.BOLD + Lang.t("new-year.title"), ChatColor.YELLOW + Lang.t("new-year.sub", year), 5, 80, 20);
            p.playSound(p, "minecraft:block.bell.use", SoundCategory.MASTER, 1, 0.8f);
            p.playSound(p, "minecraft:ui.toast.challenge_complete", SoundCategory.MASTER, 0.8f, 1);
        });
        Lang.broadcast(() -> ChatColor.GOLD + Lang.t("new-year.chat", year));
    }

    /** 花火が見えるように、本人の画面だけ夜にする。ほかのプラグインが時刻を変えている人には触らない */
    private void night() {
        if (!plugin.getConfig().getBoolean("new-year.night", true)) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (dark.contains(p.getUniqueId()) || !p.isPlayerTimeRelative() || p.getPlayerTimeOffset() != 0) continue;
            p.setPlayerTime(18000, false);
            dark.add(p.getUniqueId());
        }
    }

    private void day() {
        for (UUID id : dark) if (Bukkit.getPlayer(id) instanceof Player p) p.resetPlayerTime();
        dark.clear();
    }

    private void launch() {
        List<Player> all = new ArrayList<>(Bukkit.getOnlinePlayers());
        Collections.shuffle(all, random);
        for (Player p : all.subList(0, Math.min(WAVE, all.size()))) {
            double a = random.nextDouble() * Math.PI * 2, r = 14 + random.nextDouble() * 22;
            Location l = p.getLocation().add(Math.cos(a) * r, 16 + random.nextDouble() * 10, Math.sin(a) * r);
            if (!l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) continue;
            l.getWorld().spawn(l, Firework.class, f -> {
                f.addScoreboardTag(TAG);
                f.setPersistent(false);
                FireworkMeta m = f.getFireworkMeta();
                m.setPower(0);
                m.addEffect(FireworkEffect.builder()
                        .with(random.nextInt(3) == 0 ? FireworkEffect.Type.STAR : random.nextBoolean() ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.BURST)
                        .withColor(color(), color()).withFade(color()).trail(random.nextBoolean()).flicker(random.nextBoolean()).build());
                f.setFireworkMeta(m);
            });
        }
    }

    /** 新しい年の数字を、光の粒で空に描く。どこからでも正しく読めるよう、各自の向いている側へ、本人だけに見せる。8秒ごとに今の向きへ出し直す */
    private void digits() {
        if (!plugin.getConfig().getBoolean("new-year.sky-number", true)) return;
        String n = Integer.toString(shown);
        boolean turn = plugin.now() % 160 == 10;
        for (Player p : Bukkit.getOnlinePlayers()) {
            Location at = skies.get(p.getUniqueId());
            if (turn || at == null || at.getWorld() != p.getWorld() || at.distanceSquared(p.getLocation()) > 400) skies.put(p.getUniqueId(), at = p.getEyeLocation());
            double yaw = Math.toRadians(at.getYaw()), rx = -Math.cos(yaw), rz = -Math.sin(yaw);      // 見ている人の右
            double x = at.getX() - Math.sin(yaw) * FAR, z = at.getZ() + Math.cos(yaw) * FAR, left = -(n.length() * 6 - 2) / 2.0;
            for (int i = 0; i < n.length(); i++) {
                String d = DIGITS[n.charAt(i) - '0'];
                for (int k = 0; k < d.length(); k++) {
                    if (d.charAt(k) != '#') continue;
                    double side = (left + i * 6 + k % 5) * CELL, up = UP + (3 - k / 5) * CELL;
                    p.spawnParticle(Particle.END_ROD, new Location(at.getWorld(), x + rx * side, at.getY() + up, z + rz * side), 5, 0.2, 0.2, 0.2, 0, null, true);
                }
            }
        }
    }

    private Color color() { return Color.fromRGB(COLORS[random.nextInt(COLORS.length)]); }

    /** お祝いの花火では、だれも(飛んでいる人や NPC も)傷つかない */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (e.getDamager().getScoreboardTags().contains(TAG)) e.setCancelled(true);
    }

    /** 入り直すと、画面の時刻は元に戻っている */
    @EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent e) { dark.remove(e.getPlayer().getUniqueId()); skies.remove(e.getPlayer().getUniqueId()); }

    void shutdown() { day(); }
}
