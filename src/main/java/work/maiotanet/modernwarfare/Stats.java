package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.List;

/** 性能を 0〜100 の棒グラフと実数で表す */
final class Stats {
    /** value は棒の長さ(0〜100)、text は実数の表示 */
    record Stat(String name, double value, String text) {}

    private Stats() {}

    static List<Stat> gun(ModernWarfarePlugin plugin, String id, String att) {
        Defs.Weapon w = plugin.defs().weapon(id, att);
        double slow = plugin.defs().items.get(id).data().getDouble("slow"), move = 1;
        for (String a : Items.parse(att).values()) {
            Defs.Attachment x = plugin.defs().attachments.get(a);
            if (x == null) continue;
            slow += x.data().getDouble("slow");
            move *= x.rate("move");
        }
        double dmg = w.damage() * w.pellets();
        List<Stat> l = new ArrayList<>();
        l.add(new Stat(Lang.t("stat.damage"), scale(dmg, 40), n(w.damage()) + (w.pellets() > 1 ? "×" + w.pellets() : "") + (w.explosion() > 0 ? Lang.t("stat.blast", n(w.explosion())) : "")));
        l.add(new Stat(Lang.t("stat.vs-vehicle"), scale(w.vehicle(), 480), n(w.vehicle())));
        l.add(new Stat(Lang.t("stat.rate"), scale(w.rpm(), 1200), Lang.t("stat.rpm", n(w.rpm()))));
        l.add(new Stat(Lang.t("stat.range"), scale(w.range(), 500), Math.round(w.range()) + "m"));
        l.add(new Stat(Lang.t("stat.accuracy"), 100 / (1 + w.spread() * w.aim() * 2), Lang.t("stat.spread", n(w.spread() * w.hip()), n(w.spread() * w.aim()))));
        l.add(new Stat(Lang.t("stat.stability"), 100 / (1 + w.recoil()), Lang.t("stat.recoil", n(w.recoil()))));
        l.add(new Stat(Lang.t("stat.mobility"), clamp(100 - slow * 220) * clamp(move * 80) / 80, slow > 0 ? "-" + Math.round(slow * 100) + "%" : Lang.t("stat.mobility-good")));
        l.add(new Stat(Lang.t("stat.mag"), scale(w.mag(), 200), Lang.t("stat.rounds", w.mag())));
        l.add(new Stat(Lang.t("stat.reload"), 100 / (1 + w.reload() / 60.0) * 1.4, Lang.t("stat.seconds", n(w.reload() / 20.0))));
        return l;
    }

    static List<Stat> vehicle(Defs.VehicleDef v) {
        double anti = 0, tank = 0;
        for (Defs.Weapon w : v.weapons()) {
            double rate = Math.min(w.rpm() / 60, w.mag() / (w.mag() * 60 / w.rpm() + w.reload() / 20.0));       // 装填込みの毎秒
            anti = Math.max(anti, (w.damage() * w.pellets() + w.explosion() * 6) * rate);
            tank = Math.max(tank, w.vehicle() * w.pellets() * rate);
        }
        List<Stat> l = new ArrayList<>();
        l.add(new Stat(Lang.t("stat.durability"), scale(v.health(), 2000), n(v.health())));
        l.add(new Stat(Lang.t("stat.armor"), scale(v.armor(), 30), n(v.armor())));
        if (!v.fixed()) l.add(new Stat(Lang.t("stat.speed"), scale(v.speed(), v.flies() ? 3.2 : 1.4), Math.round(v.speed() * 72) + "km/h"));
        if (v.turn() > 0 && !v.fixed()) l.add(new Stat(Lang.t("stat.turn"), scale(v.turn(), 7), Lang.t("stat.turn-rate", Math.round(v.turn() * 20))));
        l.add(new Stat(Lang.t("stat.vs-infantry"), scale(anti, 160), Lang.t("stat.per-second", n(anti))));
        l.add(new Stat(Lang.t("stat.vs-vehicle"), scale(tank, 400), Lang.t("stat.per-second", n(tank))));
        if (v.seats() > 0) l.add(new Stat(Lang.t("stat.seats"), scale(v.seats(), 11), Lang.t("stat.people", v.seats())));
        return l;
    }

    /** base があれば増減も書く */
    static List<String> lines(List<Stat> s, List<Stat> base) {
        List<String> out = new ArrayList<>();
        for (Stat x : s) {
            String diff = "";
            if (base != null) for (Stat b : base) if (b.name().equals(x.name())) {
                long d = Math.round(x.value() - b.value());
                if (d != 0) diff = d > 0 ? ChatColor.GREEN + " ▲" + d : ChatColor.RED + " ▼" + -d;
            }
            out.add(ChatColor.GRAY + pad(x.name()) + " " + bar(x.value()) + ChatColor.WHITE + " " + x.text() + diff);
        }
        return out;
    }

    static String bar(double v) {
        int n = (int) Math.round(clamp(v) / 5);
        ChatColor c = v >= 66 ? ChatColor.GREEN : v >= 33 ? ChatColor.YELLOW : ChatColor.GOLD;
        return c + "|".repeat(n) + ChatColor.DARK_GRAY + "|".repeat(20 - n);
    }

    private static String pad(String s) { return s + "\u3000".repeat(Math.max(0, 3 - s.length())); }
    private static double clamp(double v) { return Math.max(0, Math.min(100, v)); }
    private static double scale(double v, double max) { return clamp(Math.sqrt(Math.max(0, v) / max) * 100); }
    static String n(double v) { return Items.num(Math.round(v * (v < 10 ? 100 : 1)) / (v < 10 ? 100.0 : 1)); }
}
