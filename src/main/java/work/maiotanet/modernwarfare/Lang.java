package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventException;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.persistence.PersistentDataType;
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.Maps;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * 表示する文。lang/&lt;言語&gt;.yml から読む。言語はプレイヤーごとに決まる(本人の選択 → クライアントの言語 → config.yml の language)。
 * 1つの言語の中で探す順は、サーバーの plugins/ModernWarfare/lang → 同梱 → アドオンが登録した訳 → 英語 → 日本語。
 * 兵器・地図など性能データにある名前は、訳が無ければデータの名前をそのまま使う。
 * <p>{@link #t} は「今の見る人」の言語で返す。見る人は {@link #as} の中だけ。外はサーバーの言語
 */
public final class Lang {
    private static final String JA = "ja_jp", EN = "en_us";
    private static volatile Map<String, Map<String, String>> tables = Map.of();
    private static volatile Map<String, String> text = Map.of();      // サーバーの言語の表
    private static volatile Map<String, String> names = Map.of();     // 言語の名前
    private static volatile Set<String> known = Set.of();             // 訳の元がある言語
    private static volatile String code = JA;
    private static volatile boolean personal = true;
    private static NamespacedKey key;
    /** 見る人の言語。スレッドごとなので、非同期の処理はメインスレッドの見る人を拾わない */
    private static final ThreadLocal<String> viewer = new ThreadLocal<>();
    private static final Map<UUID, String> players = new HashMap<>();  // メインスレッドだけ
    /** 性能データから来る文(鍵 → 元の文)。訳の雛形を書き出すときに使う */
    private static final Map<String, String> data = new LinkedHashMap<>();

    private Lang() {}

    static String code() { return code; }
    static boolean personal() { return personal; }
    /** 選べる言語 */
    static Set<String> available() { return known; }
    static String name(String c) { return names.getOrDefault(c, c); }

    /** ja / ja-JP / JA_JP などの書き方をそろえる。ファイル名に使えない文字は通さない */
    static String normalize(String s) {
        String c = s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (!c.matches("[a-z0-9_]{2,16}")) return null;
        return c.equals("ja") ? JA : c.equals("en") ? EN : c;
    }

    /** c に合う、使える言語。完全一致が無ければ同じ言語部分(en_gb なら en_*)。無ければ null */
    static String match(String c) {
        c = normalize(c);
        if (c == null) return null;
        Set<String> k = known;
        if (k.contains(c)) return c;
        int i = c.indexOf('_');
        String base = i < 0 ? c : c.substring(0, i), pre = base + "_";
        for (String x : new String[]{code, base.equals("en") ? EN : null, pre + base}) if (x != null && x.startsWith(pre) && k.contains(x)) return x;
        return k.stream().filter(x -> x.startsWith(pre)).findFirst().orElse(null);
    }

    // ------------------------------------------------------------ プレイヤーの言語
    static String of(Player p) {
        if (!personal) return code;
        String c = players.get(p.getUniqueId());
        if (c != null) return c;
        c = pick(p, p.getLocale());
        if (p.isOnline()) players.put(p.getUniqueId(), c);      // 入る途中はクライアントの言語も本人の選択もまだ読めないので、覚えない
        return c;
    }

    private static String pick(Player p, String locale) {
        String c = match(chosen(p));
        if (c == null) c = match(locale);
        return c == null ? code : c;
    }

    /** 本人が選んだ言語。自動なら null */
    static String chosen(Player p) { return p.getPersistentDataContainer().get(key, PersistentDataType.STRING); }

    /** c が null なら自動へ戻す */
    static void choose(Player p, String c) {
        if (c == null) p.getPersistentDataContainer().remove(key);
        else p.getPersistentDataContainer().set(key, PersistentDataType.STRING, c);
        players.remove(p.getUniqueId());
    }

    /** クライアントの言語が変わる。このイベントの間、getLocale() はまだ古い。言語が変わったら true */
    static boolean locale(Player p, String locale) {
        if (!personal || !p.isOnline()) return false;
        String old = of(p), now = pick(p, locale);
        players.put(p.getUniqueId(), now);
        return !old.equals(now);
    }

    static void forget(UUID id) { players.remove(id); }

    // ------------------------------------------------------------ 見る人の範囲
    /** r の間、文を p の言語にする。p が null なら今のまま */
    static void as(Player p, Runnable r) {
        if (p == null) r.run(); else in(of(p), r);
    }

    static <T> T as(Player p, Supplier<T> s) { return p == null ? s.get() : in(of(p), s); }

    /** サーバーの言語にする(何人もが見る名前や、API が返す名前) */
    static <T> T server(Supplier<T> s) { return in((String) null, s); }
    static void server(Runnable r) { in((String) null, r); }

    static void in(String c, Runnable r) { in(c, () -> { r.run(); return null; }); }

    static <T> T in(String c, Supplier<T> s) {
        String old = viewer.get();
        if (c == null) viewer.remove(); else viewer.set(c);
        try {
            return s.get();
        } finally {
            if (old == null) viewer.remove(); else viewer.set(old);
        }
    }

    /** p の言語で作って送る */
    static void send(org.bukkit.command.CommandSender to, Supplier<String> s) {
        if (to instanceof Player p) as(p, () -> p.sendMessage(s.get()));
        else to.sendMessage(server(s));
    }

    /** 全員へ、それぞれの言語で。コンソールはサーバーの言語 */
    static void broadcast(Supplier<String> s) {
        for (Player p : Bukkit.getOnlinePlayers()) send(p, s);
        send(Bukkit.getConsoleSender(), s);
    }

    /** registerEvents と同じ。各イベントは、操作した本人の言語を範囲にして呼ぶ */
    static void listen(ModernWarfarePlugin plugin, Listener l) {
        for (Method m : l.getClass().getDeclaredMethods()) {
            EventHandler h = m.getAnnotation(EventHandler.class);
            if (h == null) continue;
            Class<? extends Event> type = m.getParameterTypes()[0].asSubclass(Event.class);
            m.setAccessible(true);
            Bukkit.getPluginManager().registerEvent(type, l, h.priority(), (x, e) -> {
                if (!type.isInstance(e)) return;
                EventException[] failed = {null};
                as(actor(e), () -> {
                    try {
                        m.invoke(l, e);
                    } catch (InvocationTargetException t) {
                        failed[0] = new EventException(t.getCause());
                    } catch (IllegalAccessException t) {
                        failed[0] = new EventException(t);
                    }
                });
                if (failed[0] != null) throw failed[0];
            }, plugin, h.ignoreCancelled());
        }
    }

    private static Player actor(Event e) {
        if (e instanceof PlayerEvent x) return x.getPlayer();
        if (e instanceof BlockBreakEvent x) return x.getPlayer();
        if (e instanceof BlockPlaceEvent x) return x.getPlayer();
        HumanEntity h = e instanceof InventoryInteractEvent x ? x.getWhoClicked() : e instanceof InventoryCloseEvent x ? x.getPlayer() : null;
        if (h instanceof Player p) return p;
        Entity who = e instanceof EntityEvent x ? x.getEntity() : null;
        return who instanceof Player p ? p : null;
    }

    // ------------------------------------------------------------ 読み込み
    static void load(ModernWarfarePlugin plugin) {
        key = plugin.key("lang");
        String set = plugin.getConfig().getString("language", JA), c = normalize(set);
        if (c == null) {
            plugin.getLogger().warning("config.yml: language: " + set);
            c = JA;
        }
        personal = plugin.getConfig().getBoolean("language-per-player", true);
        Set<String> codes = new TreeSet<>(List.of(JA, EN, c));
        codes.addAll(plugin.content().locales());
        String[] files = new File(plugin.getDataFolder(), "lang").list();
        if (files != null) for (String f : files) {
            String x = f.endsWith(".yml") ? f.substring(0, f.length() - 4) : null;
            if (x != null && x.equals(normalize(x))) codes.add(x);
        }
        Map<String, Map<String, String>> all = new HashMap<>();
        Map<String, String> title = new HashMap<>();
        Set<String> has = new TreeSet<>();
        for (String x : codes) {
            Map<String, String> own = new HashMap<>(plugin.content().translations(x));
            own.putAll(bundled(plugin, x));
            File f = file(plugin, x);
            if (f.exists()) {
                YamlConfiguration y = new YamlConfiguration();
                try {
                    y.load(f);
                    own.putAll(flat(y));
                } catch (IOException | InvalidConfigurationException e) {        // 書き間違いのあるファイルは使わず、同梱の文で動かす
                    plugin.getLogger().log(Level.SEVERE, f.getPath(), e);
                }
            }
            Map<String, String> m = new HashMap<>();
            for (String l : x.equals(JA) ? List.<String>of() : x.equals(EN) ? List.of(JA) : List.of(JA, EN)) {
                m.putAll(plugin.content().translations(l));
                m.putAll(bundled(plugin, l));
            }
            m.putAll(own);
            all.put(x, m);
            if (own.containsKey("language.name")) title.put(x, own.get("language.name"));
            if (f.exists() || plugin.getResource("lang/" + x + ".yml") != null || !plugin.content().translations(x).isEmpty()) has.add(x);
        }
        if (!has.contains(c)) plugin.getLogger().warning("lang/" + c + ".yml not found; using English");
        tables = all;
        text = all.get(c);
        names = title;
        known = has;
        code = c;
        players.clear();
        data.clear();
    }

    private static File file(ModernWarfarePlugin plugin, String c) { return new File(plugin.getDataFolder(), "lang/" + c + ".yml"); }

    private static Map<String, String> bundled(ModernWarfarePlugin plugin, String c) {
        try (InputStream in = plugin.getResource("lang/" + c + ".yml")) {
            if (in == null) return Map.of();
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) { return flat(YamlConfiguration.loadConfiguration(r)); }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "lang/" + c + ".yml", e);
            return Map.of();
        }
    }

    static Map<String, String> flat(org.bukkit.configuration.ConfigurationSection y) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String k : y.getKeys(true)) if (!y.isConfigurationSection(k) && y.get(k) != null) out.put(k, String.valueOf(y.get(k)));
        return out;
    }

    private static Map<String, String> table(String key) {
        String v = viewer.get();
        return v == null || key.startsWith("log.") ? text : tables.getOrDefault(v, text);       // 記録はサーバーの言語
    }

    /** 鍵の文。{0} {1} … に値を入れる。文の中の &amp;a などは色 */
    static String t(String key, Object... a) {
        String s = table(key).get(key);
        return s == null ? key : fill(s, a);
    }

    /** 性能データの名前や説明。訳が無ければ def */
    static String or(String key, String def) {
        String s = table(key).get(key);
        return s == null ? def : ChatColor.translateAlternateColorCodes('&', s);
    }

    /** 性能データの文を、訳の雛形に載せる */
    static void data(String key, String def) {
        if (def != null && !def.isEmpty()) data.put(key, def);
    }

    /** 値の中の {1} や &amp;a は文字のまま残す(プレイヤーの発言などが入るため) */
    static String fill(String s, Object... a) {
        s = ChatColor.translateAlternateColorCodes('&', s);
        if (a.length == 0) return s;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int e = c == '{' ? s.indexOf('}', i) : -1;
            if (e == i + 2 && Character.isDigit(s.charAt(i + 1)) && s.charAt(i + 1) - '0' < a.length) {
                b.append(a[s.charAt(i + 1) - '0']);
                i = e;
            } else b.append(c);
        }
        return b.toString();
    }

    // ------------------------------------------------------------ 地図
    static String map(MapDef d) { return or("map." + d.id() + ".name", d.name()); }
    static String desc(MapDef d) { return or("map." + d.id() + ".desc", d.desc()); }
    static String flag(MapDef d, MapDef.Flag f) { return or("map." + d.id() + ".flag." + f.key(), f.name()); }
    static String sector(MapDef d, int n) { return or("map." + d.id() + ".sector." + (n + 1), d.sectors().get(n).name()); }

    // ------------------------------------------------------------ 訳の雛形
    /**
     * 訳すための lang/&lt;言語&gt;.yml を書き出す。すでにある訳は残し、足りない文だけを英語(無ければ元の文)で足す。
     * @return 足した数。書けなければ -1
     */
    static int export(ModernWarfarePlugin plugin, String c) {
        for (MapDef d : Maps.all()) {
            data("map." + d.id() + ".name", d.name());
            data("map." + d.id() + ".desc", d.desc());
            d.flags().forEach(f -> data("map." + d.id() + ".flag." + f.key(), f.name()));
            for (int i = 0; i < d.sectors().size(); i++) data("map." + d.id() + ".sector." + (i + 1), d.sectors().get(i).name());
        }
        Map<String, String> base = new LinkedHashMap<>(data);
        for (String l : List.of(JA, EN, c)) {
            if (c.equals(JA) && l.equals(EN)) continue;
            base.putAll(plugin.content().translations(l));
            base.putAll(bundled(plugin, l));
        }
        File f = file(plugin, c);
        YamlConfiguration y = new YamlConfiguration();
        try {
            if (f.exists()) y.load(f);
            int n = 0;
            for (String k : new TreeSet<>(base.keySet())) if (!y.contains(k)) { y.set(k, base.get(k)); n++; }
            y.options().width(4096);
            y.options().setHeader(List.of("ModernWarfare " + plugin.getDescription().getVersion() + " / " + c,
                    "{0} {1} ... are replaced with values. &a &7 ... are colors. Untranslated lines may be deleted.",
                    "{0} {1} … には値が入る。&a &7 … は色。訳さない行は消してよい",   // lang:ok
                    "config.yml: language: " + c + "  ->  /mw reload"));
            f.getParentFile().mkdirs();
            y.save(f);
            return n;
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.SEVERE, f.getPath(), e);
            return -1;
        }
    }
}
