package work.maiotanet.modernwarfare;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.representer.Representer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.regex.Pattern;

/** 以前の版が作った性能データの yml を見つけ、管理者の了解を得て新しい内容に置き換える。
 * 「作られたときの初期値」「今のファイル」「新しい初期値」の3つを比べ、サーバーで変えた値だけを引き継ぐ */
final class Upgrade implements Listener {
    static final List<String> FILES = List.of("weapons.yml", "guns.yml", "attachments.yml", "vehicles.yml", "vehicle_gear.yml", "items.yml");
    /** 初期値の控えを残していなかった版の初期値(同梱の old/<版>/)。以後の版は data/defaults の控えで分かるので、足さなくてよい */
    private static final List<String> OLD = List.of("1.0.2", "1.0.0");
    private static final String PERM = "modernwarfare.admin";

    /** 1ファイルの置き換えの案。text=引き継いだ後の中身(読めないファイルでは null) added=新しく加わる項目の数 kept=引き継ぐ変更 */
    record Plan(String name, String text, int added, List<String> kept) {}

    private final ModernWarfarePlugin plugin;
    private final Path dir, defaults, skip;

    Upgrade(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        dir = plugin.getDataFolder().toPath();
        defaults = dir.resolve("data/defaults");
        skip = defaults.resolve("skip.txt");
    }

    // ---- 控え
    /** 初期値で作ったファイルについて、その初期値を控える */
    void record(String name) {
        try {
            Files.createDirectories(defaults);
            Files.writeString(defaults.resolve(name), shipped(name));
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, name + " の初期値を控えられません", e);
        }
    }

    private String shipped(String res) throws IOException {
        try (InputStream in = plugin.getResource(res)) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** このファイルが作られたときの初期値。控えが無ければ、違いが最も少ない版のもの */
    private Map<Object, Object> base(String name, Map<Object, Object> now, Map<Object, Object> next) throws IOException {
        Path f = defaults.resolve(name);
        if (Files.exists(f)) {
            try { return parse(Files.readString(f)); } catch (IOException | RuntimeException e) { plugin.getLogger().warning("data/defaults/" + name + " を読めません。同梱の初期値と比べます"); }
        }
        Map<Object, Object> best = next;
        int least = distance(now, next);
        for (String v : OLD) {
            String s = shipped("old/" + v + "/" + name);
            if (s.isEmpty()) continue;
            Map<Object, Object> m = parse(s);
            int d = distance(now, m);
            if (d < least) { least = d; best = m; }
        }
        return best;
    }

    // ---- 比較と引き継ぎ
    /** 置き換えが要るファイルの案。すべて今の版のものなら空 */
    List<Plan> plans() {
        List<Plan> out = new ArrayList<>();
        for (String name : FILES) try {
            Path f = dir.resolve(name);
            if (!Files.exists(f)) continue;
            String text = shipped(name);
            Map<Object, Object> next = parse(text), now;
            try {
                now = parse(Files.readString(f));
            } catch (IOException | RuntimeException e) {
                now = Map.of();
            }
            if (now.isEmpty()) { out.add(new Plan(name, null, next.size(), List.of())); continue; }
            Map<Object, Object> base = base(name, now, next);
            if (same(base, next)) continue;
            List<String> kept = new ArrayList<>();
            Map<Object, Object> to = merge(base, now, next, "", kept);
            Set<Object> fresh = new LinkedHashSet<>(to.keySet());
            fresh.removeAll(now.keySet());
            out.add(new Plan(name, write(text, next, to), fresh.size(), kept));
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, name + " が古いかどうかを調べられません", e);
        }
        return out;
    }

    private static Map<Object, Object> merge(Map<?, ?> base, Map<?, ?> now, Map<?, ?> next, String path, List<String> kept) {
        Map<Object, Object> out = new LinkedHashMap<>();
        Set<Object> keys = new LinkedHashSet<>(next.keySet());
        keys.addAll(now.keySet());
        for (Object k : keys) {
            Object b = base.get(k), u = now.get(k), n = next.get(k), v;
            String at = path.isEmpty() ? "" + k : path + "." + k;
            if (same(b, u)) v = n;                                       // 変えていない値は新しい初期値に
            else if (u instanceof Map<?, ?> um && n instanceof Map<?, ?> nm) v = merge(b instanceof Map<?, ?> bm ? bm : Map.of(), um, nm, at, kept);
            else {
                v = u;
                if (!same(u, n)) kept.add(u == null ? at + " を削除" : u instanceof Map ? at + " (独自の項目)" : at + ": " + (n == null ? "なし" : n) + " → " + u);
            }
            if (v != null) out.put(k, v);
        }
        return out;
    }

    private static boolean same(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) return x.doubleValue() == y.doubleValue();
        if (a instanceof Map<?, ?> x && b instanceof Map<?, ?> y) return x.keySet().equals(y.keySet()) && x.keySet().stream().allMatch(k -> same(x.get(k), y.get(k)));
        if (a instanceof List<?> x && b instanceof List<?> y) {
            if (x.size() != y.size()) return false;
            for (int i = 0; i < x.size(); i++) if (!same(x.get(i), y.get(i))) return false;
            return true;
        }
        return a == null ? b == null : a.equals(b);
    }

    /** 違う値の数 */
    private static int distance(Object a, Object b) {
        if (same(a, b)) return 0;
        if (!(a instanceof Map<?, ?> x) || !(b instanceof Map<?, ?> y)) return 1;
        Set<Object> keys = new LinkedHashSet<>(x.keySet());
        keys.addAll(y.keySet());
        return keys.stream().mapToInt(k -> distance(x.get(k), y.get(k))).sum();
    }

    /** 新しいファイルの説明書きと並びを残し、引き継いだ項目の行だけを書き直す */
    private static String write(String text, Map<Object, Object> next, Map<Object, Object> to) {
        List<String> out = new ArrayList<>();
        Set<Object> left = new LinkedHashSet<>(to.keySet());
        Object in = null;                       // 書き直した項目の途中。続きの行は捨てる
        for (String line : text.split("\r?\n", -1)) {
            boolean head = !line.isEmpty() && !Character.isWhitespace(line.charAt(0)) && line.charAt(0) != '#';
            if (!head) {
                if (in == null || line.isBlank() || line.charAt(0) == '#') { in = null; out.add(line); }
                continue;
            }
            in = null;
            Object key = next.keySet().stream().filter(k -> Pattern.matches("(['\"]?)" + Pattern.quote("" + k) + "\\1\\s*:(\\s.*)?", line)).findFirst().orElseThrow();
            left.remove(key);
            if (same(next.get(key), to.get(key))) { out.add(line); continue; }
            in = key;
            if (to.containsKey(key)) out.add(entry(key, to.get(key)));
        }
        if (!left.isEmpty()) {
            while (!out.isEmpty() && out.getLast().isBlank()) out.removeLast();
            out.add("");
            out.add("# ---- 以前のファイルから引き継いだ独自の項目");
            for (Object k : left) out.add(entry(k, to.get(k)));
            out.add("");
        }
        String s = String.join("\n", out);
        if (!same(parse(s), to)) throw new IllegalStateException("引き継いだ結果を書き出せません");
        return s;
    }

    private static String entry(Object key, Object value) {
        DumperOptions o = new DumperOptions();
        o.setDefaultFlowStyle(DumperOptions.FlowStyle.FLOW);
        o.setAllowUnicode(true);
        o.setSplitLines(false);
        o.setWidth(Integer.MAX_VALUE);
        String s = new Yaml(new Representer(o), o).dump(Map.of(key, value)).trim();      // {key: 値}
        return s.substring(1, s.length() - 1);
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> parse(String s) {
        Object o = new Yaml(new SafeConstructor(new LoaderOptions())).load(s.startsWith("\uFEFF") ? s.substring(1) : s);
        return o instanceof Map ? (Map<Object, Object>) o : Map.of();
    }

    // ---- 確認と置き換え
    /** 起動時: 今の版のファイルは控えを残し、古いものがあれば知らせる */
    void start() {
        List<Plan> old = plans();
        for (String name : FILES) if (Files.exists(dir.resolve(name)) && !Files.exists(defaults.resolve(name)) && old.stream().noneMatch(p -> p.name().equals(name))) record(name);
        if (old.isEmpty()) return;
        plugin.getLogger().warning("以前の版の設定ファイルがあり、新しい銃や部品などが読み込まれていません: " + String.join(", ", old.stream().map(Plan::name).toList()));
        plugin.getLogger().warning("/mw update keep で、変えた値を引き継いで置き換えます(元のファイルは backup に残します)");
        for (Player p : Bukkit.getOnlinePlayers()) later(p);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) { later(e.getPlayer()); }

    private void later(Player p) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (p.isOnline() && p.hasPermission(PERM) && !skipped()) ask(p, false); }, 60);
    }

    /** この版では置き換えないと決めたか。次に初期値が変わったら、また尋ねる */
    private boolean skipped() {
        try { return Files.exists(skip) && Files.readString(skip).equals(mark()); } catch (IOException e) { return false; }
    }

    private String mark() throws IOException {
        StringBuilder b = new StringBuilder();
        for (String f : FILES) b.append(f).append(' ').append(shipped(f).hashCode()).append('\n');
        return b.toString();
    }

    /** 何が変わるかを見せて、置き換えてよいかを尋ねる */
    void ask(CommandSender to, boolean told) {
        List<Plan> old = plans();
        if (old.isEmpty()) {
            if (told) say(to, "設定ファイルはすべて今の版のものです");
            return;
        }
        say(to, ChatColor.YELLOW + "以前の版の設定ファイルがあり、新しい銃や部品などが読み込まれていません。置き換えてよいですか?");
        for (Plan p : old) {
            String s = ChatColor.GRAY + "- " + ChatColor.WHITE + p.name() + ChatColor.GRAY + (p.text() == null ? "  書き間違いなどで読めないため、値を引き継げません"
                    : "  新しい項目 " + p.added() + " / 引き継ぐ変更 " + p.kept().size());
            if (p.kept().isEmpty() || !(to instanceof Player)) { to.sendMessage(s); for (String k : p.kept()) to.sendMessage("    " + k); continue; }
            List<String> l = new ArrayList<>(p.kept().subList(0, Math.min(15, p.kept().size())));
            if (p.kept().size() > l.size()) l.add("ほか " + (p.kept().size() - l.size()) + " 件");
            TextComponent c = text(s + ChatColor.AQUA + " [一覧]");
            c.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(String.join("\n", l.stream().map(x -> x.length() > 70 ? x.substring(0, 70) + "…" : x).toList()))));
            ((Player) to).spigot().sendMessage(c);
        }
        if (!(to instanceof Player p)) { to.sendMessage("/mw update keep=変えた値を引き継いで置き換える  reset=すべて初期値にする  skip=このままにする"); return; }
        p.spigot().sendMessage(button(ChatColor.GREEN + "[値を引き継いで置き換える]", "keep", "サーバーで変えた値を残し、新しい項目を加えます"), text("  "),
                button(ChatColor.GOLD + "[すべて初期値にする]", "reset", "サーバーで変えた値は残りません"), text("  "),
                button(ChatColor.GRAY + "[このままにする]", "skip", "この版ではもう尋ねません。/mw update で後からでも置き換えられます"));
        p.sendMessage(ChatColor.GRAY + "元のファイルは backup フォルダーに残します");
    }

    private static TextComponent text(String s) {
        TextComponent t = new TextComponent();
        for (BaseComponent c : TextComponent.fromLegacyText(s)) t.addExtra(c);
        return t;
    }

    private static TextComponent button(String s, String act, String tip) {
        TextComponent t = text(s);
        t.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/mw update " + act));
        t.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(tip)));
        return t;
    }

    private static void say(CommandSender to, String s) { to.sendMessage(ChatColor.GREEN + "[MW] " + ChatColor.RESET + s); }

    /** /mw update [keep|reset|skip] */
    void command(CommandSender s, String act) {
        switch (act) {
            case "keep", "reset" -> replace(s, act.equals("keep"));
            case "skip" -> {
                try {
                    Files.createDirectories(defaults);
                    Files.writeString(skip, mark());
                    say(s, "この版では、このままにします。/mw update で、いつでも置き換えられます");
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "記録できません", e);
                    say(s, ChatColor.RED + "記録できませんでした。サーバーのログを見てください");
                }
            }
            default -> ask(s, true);
        }
    }

    private void replace(CommandSender s, boolean keep) {
        List<Plan> old = plans();              // 尋ねた後に編集されていても、今の中身から引き継ぐ
        if (old.isEmpty()) { say(s, "設定ファイルはすべて今の版のものです"); return; }
        if (keep && old.stream().anyMatch(p -> p.text() == null)) {
            say(s, ChatColor.RED + String.join(", ", old.stream().filter(p -> p.text() == null).map(Plan::name).toList()) + " は読めないため、そのまま残します。書き間違いを直すか、/mw update reset で初期値にしてください");
            old = old.stream().filter(p -> p.text() != null).toList();
            if (old.isEmpty()) return;
        }
        Path backup = dir.resolve("backup").resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")));
        List<String> done = new ArrayList<>();
        try {
            Files.createDirectories(backup);
            for (Plan p : old) Files.copy(dir.resolve(p.name()), backup.resolve(p.name()));
            for (Plan p : old) {
                Path tmp = dir.resolve(p.name() + ".tmp");
                Files.writeString(tmp, keep ? p.text() : shipped(p.name()));
                Files.move(tmp, dir.resolve(p.name()), StandardCopyOption.REPLACE_EXISTING);
                done.add(p.name());
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "設定ファイルを置き換えられません", e);
            for (String n : done) try {           // 途中で失敗したら、置き換えた分も戻す
                Files.copy(backup.resolve(n), dir.resolve(n), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException x) {
                plugin.getLogger().log(Level.SEVERE, n + " を戻せません。" + backup + " にあります", x);
            }
            say(s, ChatColor.RED + "置き換えられませんでした。サーバーのログを見てください");
            return;
        }
        for (Plan p : old) record(p.name());
        plugin.reloadAll();
        int kept = keep ? old.stream().mapToInt(p -> p.kept().size()).sum() : 0;
        say(s, "設定ファイルを置き換えました: " + String.join(", ", done) + (keep ? "  引き継いだ変更 " + kept + " 件" : ""));
        say(s, ChatColor.GRAY + "元のファイル: plugins/" + dir.getFileName() + "/backup/" + backup.getFileName());
        plugin.getLogger().info(s.getName() + " が設定ファイルを置き換えました: " + String.join(", ", done));
    }
}
