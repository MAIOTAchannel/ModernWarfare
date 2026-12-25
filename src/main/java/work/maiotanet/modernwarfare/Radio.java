package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** 簡易チャット。決まった文を送り、敵や集合場所には目印を出す。分隊長の指示は NPC の分隊員も従う */
final class Radio {
    /** side=true なら自軍の全員へ、false なら分隊へ */
    enum Call {
        ATTACK(Material.IRON_SWORD, false, 0, true),
        DEFEND(Material.SHIELD, false, 1, true),
        FOLLOW(Material.LEAD, false, 2, true),
        HERE(Material.BEACON, false, 3, true),
        ENEMY(Material.SPYGLASS, true, 9, true),
        ARMOR(Material.MINECART, true, 10, true),
        DANGER(Material.TNT, true, 11, false),
        MEDIC(Material.GOLDEN_APPLE, true, 12, true),
        BACKUP(Material.CROSSBOW, true, 13, true),
        AMMO(Material.ARROW, true, 14, false),
        RIDE(Material.SADDLE, true, 15, false),
        YES(Material.LIME_DYE, false, 18, false),
        NO(Material.RED_DYE, false, 19, false),
        WAIT(Material.CLOCK, false, 20, false),
        THANKS(Material.POPPY, true, 21, false),
        SORRY(Material.PAPER, true, 22, false),
        NICE(Material.FIREWORK_ROCKET, true, 23, false);

        final Material icon;
        final boolean side;
        final int slot;
        private final boolean described;

        Call(Material icon, boolean side, int slot, boolean described) {
            this.icon = icon;
            this.side = side;
            this.slot = slot;
            this.described = described;
        }

        String text() { return Lang.t("radio.call-" + name().toLowerCase(java.util.Locale.ROOT) + ".text"); }
        /** 説明の無い合図は null */
        String desc() { return described ? Lang.t("radio.call-" + name().toLowerCase(java.util.Locale.ROOT) + ".desc") : null; }
    }

    private Radio() {}

    static void send(ModernWarfarePlugin plugin, Match x, Trooper t, Call c) {
        Player p = t.player();
        int now = plugin.now();
        if (p == null || t.squad == null || x.phase != Match.Phase.PLAYING || !t.alive && !t.down) return;
        if (now < t.radioAt) { Lang.as(p, () -> Items.notice(p, ChatColor.GRAY + Lang.t("radio.wait"))); return; }
        t.radioAt = now + 20;
        boolean lead = t.squad.leader() == t;
        Supplier<String> extra = () -> "";
        Location mark = null;
        switch (c) {
            case ATTACK, DEFEND -> {
                Flag g = look(x, p, c == Call.DEFEND ? f -> f.owner == t.side : f -> f.owner != t.side);
                if (g == null) g = look(x, p, f -> true);
                if (g == null) { Lang.as(p, () -> Items.notice(p, ChatColor.RED + Lang.t("radio.no-flag"))); return; }
                Flag to = g;
                extra = () -> " " + to.key + " (" + to.name() + ")";
                if (lead) t.squad.order = g;
            }
            case FOLLOW -> { if (lead) { t.squad.order = null; t.squad.goal = null; t.squad.rethink = 0; } }
            case HERE -> mark = ground(p);
            case ENEMY, ARMOR -> {
                Location at = c == Call.ENEMY ? enemy(plugin, x, t, p) : armor(plugin, x, t, p);
                mark = at != null ? at : ground(p);
                if (at == null && mark == null) extra = () -> " " + Lang.t("radio.bearing", compass(p));
                if (mark != null) { long far = Math.round(mark.distance(p.getLocation())); extra = () -> "  " + compass(p) + " " + far + "m"; }
                if (at != null) for (Squad q : x.squads.get(t.side)) if (q == t.squad || q.members.stream().anyMatch(f -> f.present() && f.location().distanceSquared(at) < 70 * 70)) { q.contact = at.toVector(); q.contactAt = now; }
            }
            case MEDIC, BACKUP -> mark = p.getLocation().add(0, 2.4, 0);
            default -> { }
        }
        Flag near = x.flags.stream().filter(g -> g.open).min(Comparator.comparingDouble(g -> g.at.distanceSquared(p.getLocation()))).orElse(null);
        if ((c == Call.MEDIC || c == Call.BACKUP || c == Call.RIDE || c == Call.AMMO) && near != null) extra = () -> "  " + Lang.t("radio.near", near.key);
        Collection<Trooper> to = x.troopers().stream().filter(o -> o.side == t.side && (c.side || o.squad == t.squad)).toList();
        Supplier<String> more = extra;
        Squad squad = t.squad;
        for (Trooper o : to) if (o.player() != null) {
            Lang.send(o.player(), () -> (c.side ? t.side.chat + Lang.t("radio.tag-side") + " " : ChatColor.GREEN + Lang.t("radio.tag-squad", squad.name()) + " ") + ChatColor.WHITE + t.name + ": " + ChatColor.YELLOW + c.text() + ChatColor.WHITE + more.get());
            o.player().playSound(o.player(), "modernwarfare:remote.link", SoundCategory.MASTER, 0.5f, 1.5f);
        }
        if (mark == null) return;
        Set<UUID> ids = to.stream().map(o -> o.id).collect(Collectors.toSet());
        Sign d = x.rescue.sign(mark, () -> (c == Call.ENEMY || c == Call.ARMOR ? ChatColor.RED + "▼ " : ChatColor.YELLOW + "◆ ") + c.text(), o -> ids.contains(o.getUniqueId()));
        Bukkit.getScheduler().runTaskLater(plugin, d::remove, c == Call.HERE ? 400 : 160);
    }

    /** 視線に最も近い方角の、争える拠点 */
    private static Flag look(Match x, Player p, java.util.function.Predicate<Flag> ok) {
        Location eye = p.getEyeLocation();
        Vector v = eye.getDirection().setY(0);
        return x.flags.stream().filter(g -> g.open && ok.test(g)).min(Comparator.comparingDouble(g -> {
            Vector d = g.at.toVector().subtract(eye.toVector()).setY(0);
            return g.inside(p.getLocation()) ? 0.3 : v.lengthSquared() < 1e-6 ? d.length() : d.angle(v) + d.length() * 0.0005;
        })).orElse(null);
    }

    private static Location enemy(ModernWarfarePlugin plugin, Match x, Trooper t, Player p) {
        Location eye = p.getEyeLocation(), best = null;
        double ba = Math.toRadians(9);
        for (Fighter f : x.enemies(t.side, eye, 180)) {
            Vector to = f.entity().getEyeLocation().toVector().subtract(eye.toVector());
            double a = to.angle(eye.getDirection());
            if (a < ba && plugin.ballistics().sees(eye, f.entity().getEyeLocation().toVector())) { ba = a; best = f.entity().getEyeLocation().add(0, 0.8, 0); }
        }
        return best;
    }

    private static Location armor(ModernWarfarePlugin plugin, Match x, Trooper t, Player p) {
        Location eye = p.getEyeLocation(), best = null;
        double ba = Math.toRadians(12);
        for (Vehicle v : plugin.vehicles().active()) {
            if (v.world() != x.world || v.side == t.side || v.side == null) continue;
            Vector top = v.center().add(new Vector(0, v.def().hei() / 2 + 0.3, 0)), to = top.clone().subtract(eye.toVector());
            double a = to.angle(eye.getDirection());
            if (to.length() < 250 && a < ba && plugin.ballistics().sees(eye, top)) { ba = a; best = top.toLocation(x.world).add(0, 1, 0); }
        }
        return best;
    }

    private static Location ground(Player p) {
        RayTraceResult r = p.getWorld().rayTraceBlocks(p.getEyeLocation(), p.getEyeLocation().getDirection(), 150, FluidCollisionMode.NEVER, true);
        return r == null ? null : r.getHitPosition().toLocation(p.getWorld()).add(0, 1.5, 0);
    }

    private static String compass(Player p) { return Lang.t("radio.dir." + List.of("south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast").get(Math.floorMod(Math.round(p.getLocation().getYaw() / 45), 8))); }

    static Call find(String s) {
        for (Call c : Call.values()) if (c.name().equalsIgnoreCase(s) || c.text().equals(s) || Lang.server(c::text).equals(s)) return c;
        return null;
    }
}
