package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** 簡易チャット。決まった文を送り、敵や集合場所には目印を出す。分隊長の指示は NPC の分隊員も従う */
final class Radio {
    /** side=true なら自軍の全員へ、false なら分隊へ */
    enum Call {
        ATTACK("拠点を攻撃", Material.IRON_SWORD, false, 0, "視線の先の拠点へ向かわせる(分隊長)"),
        DEFEND("拠点を防衛", Material.SHIELD, false, 1, "視線の先の拠点を守らせる(分隊長)"),
        FOLLOW("ついて来て", Material.LEAD, false, 2, "NPC の分隊員があなたについて来る(分隊長)"),
        HERE("ここに集合", Material.BEACON, false, 3, "視線の先に目印を出す"),
        ENEMY("敵を発見", Material.SPYGLASS, true, 9, "視線の先の敵に目印を付ける。NPC も警戒する"),
        ARMOR("敵の車両がいる", Material.MINECART, true, 10, "視線の先の敵車両に目印を付ける"),
        DANGER("危険、下がれ", Material.TNT, true, 11, null),
        MEDIC("衛生兵!", Material.GOLDEN_APPLE, true, 12, "自分の場所に目印を出す"),
        BACKUP("援護して", Material.CROSSBOW, true, 13, "自分の場所に目印を出す"),
        AMMO("弾薬が欲しい", Material.ARROW, true, 14, null),
        RIDE("乗せて", Material.SADDLE, true, 15, null),
        YES("了解", Material.LIME_DYE, false, 18, null),
        NO("できない", Material.RED_DYE, false, 19, null),
        WAIT("待って", Material.CLOCK, false, 20, null),
        THANKS("ありがとう", Material.POPPY, true, 21, null),
        SORRY("ごめん", Material.PAPER, true, 22, null),
        NICE("ナイス", Material.FIREWORK_ROCKET, true, 23, null);

        final String text, desc;
        final Material icon;
        final boolean side;
        final int slot;

        Call(String text, Material icon, boolean side, int slot, String desc) {
            this.text = text;
            this.icon = icon;
            this.side = side;
            this.slot = slot;
            this.desc = desc;
        }
    }

    private Radio() {}

    static void send(ModernWarfarePlugin plugin, Match x, Trooper t, Call c) {
        Player p = t.player();
        int now = plugin.now();
        if (p == null || t.squad == null || x.phase != Match.Phase.PLAYING || !t.alive && !t.down) return;
        if (now < t.radioAt) { Items.notice(p, ChatColor.GRAY + "少し待ってから送ってください"); return; }
        t.radioAt = now + 20;
        boolean lead = t.squad.leader() == t;
        String extra = "";
        Location mark = null;
        switch (c) {
            case ATTACK, DEFEND -> {
                Flag g = look(x, p, c == Call.DEFEND ? f -> f.owner == t.side : f -> f.owner != t.side);
                if (g == null) g = look(x, p, f -> true);
                if (g == null) { Items.notice(p, ChatColor.RED + "争っている拠点がありません"); return; }
                extra = " " + g.key + " (" + g.name + ")";
                if (lead) t.squad.order = g;
            }
            case FOLLOW -> { if (lead) { t.squad.order = null; t.squad.goal = null; t.squad.rethink = 0; } }
            case HERE -> mark = ground(p);
            case ENEMY, ARMOR -> {
                Location at = c == Call.ENEMY ? enemy(plugin, x, t, p) : armor(plugin, x, t, p);
                mark = at != null ? at : ground(p);
                if (at == null && mark == null) extra = " (方角 " + compass(p) + ")";
                if (mark != null) extra = "  " + compass(p) + " " + Math.round(mark.distance(p.getLocation())) + "m";
                if (at != null) for (Squad q : x.squads.get(t.side)) if (q == t.squad || q.members.stream().anyMatch(f -> f.present() && f.location().distanceSquared(at) < 70 * 70)) { q.contact = at.toVector(); q.contactAt = now; }
            }
            case MEDIC, BACKUP -> mark = p.getLocation().add(0, 2.4, 0);
            default -> { }
        }
        Flag near = x.flags.stream().filter(g -> g.open).min(Comparator.comparingDouble(g -> g.at.distanceSquared(p.getLocation()))).orElse(null);
        if ((c == Call.MEDIC || c == Call.BACKUP || c == Call.RIDE || c == Call.AMMO) && near != null) extra = "  (拠点 " + near.key + " 付近)";
        Collection<Trooper> to = x.troopers().stream().filter(o -> o.side == t.side && (c.side || o.squad == t.squad)).toList();
        for (Trooper o : to) if (o.player() != null) {
            o.player().sendMessage((c.side ? t.side.chat + "[無線] " : ChatColor.GREEN + "[" + t.squad.name + "分隊] ") + ChatColor.WHITE + t.name + ": " + ChatColor.YELLOW + c.text + ChatColor.WHITE + extra);
            o.player().playSound(o.player(), "modernwarfare:remote.link", SoundCategory.MASTER, 0.5f, 1.5f);
        }
        if (mark == null) return;
        TextDisplay d = x.rescue.sign(mark, (c == Call.ENEMY || c == Call.ARMOR ? ChatColor.RED + "▼ " : ChatColor.YELLOW + "◆ ") + c.text, to);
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

    private static String compass(Player p) { return List.of("南", "南西", "西", "北西", "北", "北東", "東", "南東").get(Math.floorMod(Math.round(p.getLocation().getYaw() / 45), 8)); }

    static Call find(String s) {
        for (Call c : Call.values()) if (c.name().equalsIgnoreCase(s) || c.text.equals(s)) return c;
        return null;
    }
}
