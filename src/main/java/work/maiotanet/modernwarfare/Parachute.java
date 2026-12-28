package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** 空中で脱出した人の落下傘。地面か水に着いたらすぐに外す */
final class Parachute {
    /** 肩の高さ。傘の下端をここに合わせる */
    private static final double SHOULDER = 1.35;

    private final ModernWarfarePlugin plugin;
    private final Map<UUID, ItemDisplay> open = new HashMap<>();

    Parachute(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    void open(Player p) {
        if (open.containsKey(p.getUniqueId())) return;
        ItemDisplay d = plugin.ballistics().display(at(p), "parachute", new Vector(0, 0, 1), 1);
        d.setTeleportDuration(2);
        d.addScoreboardTag("mw_parachute");
        open.put(p.getUniqueId(), d);
        slow(p);
        p.getWorld().playSound(p.getLocation(), "item.armor.equip_elytra", SoundCategory.PLAYERS, 1.2f, 0.7f);
        Items.hud(p, ChatColor.GREEN + Lang.t("vehicle.eject"));
    }

    /** 効果は短く付けて掛け直す。途中でサーバーを抜けても長く残らない */
    private static void slow(Player p) { p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 30, 0, false, false, false)); }

    private static Location at(Player p) {
        Location l = p.getLocation().add(0, SHOULDER, 0);
        l.setPitch(0);
        return l;
    }

    private static boolean landed(Player p) {
        Location l = p.getLocation();
        if (l.getBlock().isLiquid()) return true;
        for (double[] o : new double[][]{{0, 0}, {0.29, 0.29}, {0.29, -0.29}, {-0.29, 0.29}, {-0.29, -0.29}})
            if (l.getWorld().rayTraceBlocks(l.clone().add(o[0], 0.1, o[1]), new Vector(0, -1, 0), 0.35, FluidCollisionMode.ALWAYS, true) != null) return true;
        return false;
    }

    void tick() {
        for (Iterator<Map.Entry<UUID, ItemDisplay>> i = open.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<UUID, ItemDisplay> e = i.next();
            Player p = Bukkit.getPlayer(e.getKey());
            ItemDisplay d = e.getValue();
            if (p != null && d.isValid() && !p.isDead() && !p.isInsideVehicle() && !p.isFlying() && p.getGameMode() != GameMode.SPECTATOR && p.getWorld() == d.getWorld() && !landed(p)) {
                d.teleport(at(p));
                if (plugin.now() % 10 == 0) slow(p);
                continue;
            }
            d.remove();
            i.remove();
            if (p == null) continue;
            p.removePotionEffect(PotionEffectType.SLOW_FALLING);
            p.setFallDistance(0);
        }
    }

    void clear() {
        open.forEach((u, d) -> { d.remove(); if (Bukkit.getPlayer(u) instanceof Player p) p.removePotionEffect(PotionEffectType.SLOW_FALLING); });
        open.clear();
    }
}
