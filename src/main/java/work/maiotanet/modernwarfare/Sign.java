package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** 皆で見る空中の文字。サーバーの言語のものを1つ置き、ほかの言語の人がいれば言語ごとに足して出し分ける */
final class Sign {
    private static final List<Sign> all = new ArrayList<>();

    private final ModernWarfarePlugin plugin;
    private final Consumer<TextDisplay> style;
    private final Predicate<Player> who;          // null なら全員に見える
    private final Map<String, TextDisplay> others = new HashMap<>();
    private final TextDisplay base;
    private Supplier<String> text;
    private Location at;

    private Sign(ModernWarfarePlugin plugin, Location at, Consumer<TextDisplay> style, Supplier<String> text, Predicate<Player> who) {
        this.plugin = plugin;
        this.at = at.clone();
        this.style = style;
        this.text = text;
        this.who = who;
        base = make(Lang.code(), who == null);
    }

    static Sign spawn(ModernWarfarePlugin plugin, Location at, Consumer<TextDisplay> style, Supplier<String> text, Predicate<Player> who) {
        Sign s = new Sign(plugin, at, style, text, who);
        all.add(s);
        s.update();
        return s;
    }

    private TextDisplay make(String code, boolean visible) {
        return at.getWorld().spawn(at, TextDisplay.class, t -> {
            t.setPersistent(false);
            style.accept(t);
            t.setVisibleByDefault(visible);
            t.setText(Lang.in(code, text));
        });
    }

    void text(Supplier<String> s) {
        text = s;
        refresh();
    }

    /** いまの内容を各言語で書き直す */
    void refresh() {
        if (base.isValid()) base.setText(Lang.in(Lang.code(), text));
        others.forEach((code, d) -> { if (d.isValid()) d.setText(Lang.in(code, text)); });
    }

    void update() {
        for (Player p : base.getWorld().getPlayers()) update(p);
    }

    private void update(Player p) {
        TextDisplay want = null;
        if (who == null || who.test(p)) {
            String code = Lang.of(p);
            if (code.equals(Lang.code())) want = base;
            else {
                want = others.get(code);
                if (want == null || !want.isValid()) others.put(code, want = make(code, false));
            }
        }
        show(p, base, base == want);
        for (TextDisplay d : others.values()) show(p, d, d == want);
    }

    private void show(Player p, TextDisplay d, boolean on) {
        if (!d.isValid()) return;
        if (on) p.showEntity(plugin, d); else p.hideEntity(plugin, d);
    }

    void teleport(Location l) {
        at = l.clone();
        base.teleport(l);
        others.values().forEach(d -> d.teleport(l));
    }

    void remove() {
        discard();
        all.remove(this);
    }

    private void discard() {
        base.remove();
        others.values().forEach(TextDisplay::remove);
        others.clear();
    }

    /** 途中参加・移動・言語の切り替えを反映する(1秒ごと) */
    static void tick() {
        all.removeIf(s -> {
            if (s.base.isDead()) { s.discard(); return true; }
            return false;
        });
        all.forEach(Sign::update);
    }

    /** 1人分をすぐに切り替える */
    static void sync(Player p) {
        for (Sign s : all) if (s.base.getWorld() == p.getWorld()) s.update(p);
    }

    /** 言語や訳が変わったときに作り直す */
    static void reload() {
        for (Sign s : all) {
            s.others.values().forEach(TextDisplay::remove);
            s.others.clear();
            s.refresh();
            s.update();
        }
    }

    static void clear(World w) {
        all.removeIf(s -> {
            if (s.base.getWorld() != w) return false;
            s.discard();
            return true;
        });
    }
}
