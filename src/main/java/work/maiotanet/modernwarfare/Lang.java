package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.Maps;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.logging.Level;

/**
 * 表示する文。lang/&lt;言語&gt;.yml から読む。
 * 探す順は、サーバーの plugins/ModernWarfare/lang → 同梱 → アドオンが登録した訳 → 英語 → 日本語。
 * 兵器・地図など性能データにある名前は、訳が無ければデータの名前をそのまま使う
 */
public final class Lang {
    private static final String JA = "ja_jp", EN = "en_us";
    private static volatile Map<String, String> text = Map.of();
    private static volatile String code = JA;
    /** 性能データから来る文(鍵 → 元の文)。訳の雛形を書き出すときに使う */
    private static final Map<String, String> data = new LinkedHashMap<>();

    private Lang() {}

    static String code() { return code; }

    /** ja / ja-JP / JA_JP などの書き方をそろえる。ファイル名に使えない文字は通さない */
    static String normalize(String s) {
        String c = s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (!c.matches("[a-z0-9_]{2,16}")) return null;
        return c.equals("ja") ? JA : c.equals("en") ? EN : c;
    }

    static void load(ModernWarfarePlugin plugin) {
        String set = plugin.getConfig().getString("language", JA), c = normalize(set);
        if (c == null) {
            plugin.getLogger().warning("config.yml: language: " + set);
            c = JA;
        }
        Map<String, String> m = new HashMap<>();
        for (String l : c.equals(JA) ? List.of(JA) : c.equals(EN) ? List.of(JA, EN) : List.of(JA, EN, c)) {
            m.putAll(plugin.content().translations(l));
            m.putAll(bundled(plugin, l));
        }
        boolean known = c.equals(JA) || plugin.getResource("lang/" + c + ".yml") != null || !plugin.content().translations(c).isEmpty();
        File f = file(plugin, c);
        if (f.exists()) {
            YamlConfiguration y = new YamlConfiguration();
            try {
                y.load(f);
                m.putAll(flat(y));
            } catch (IOException | InvalidConfigurationException e) {        // 書き間違いのあるファイルは使わず、同梱の文で動かす
                plugin.getLogger().log(Level.SEVERE, f.getPath(), e);
            }
        } else if (!known) plugin.getLogger().warning("lang/" + c + ".yml not found; using English");
        text = m;
        code = c;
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

    /** 鍵の文。{0} {1} … に値を入れる。文の中の &amp;a などは色 */
    static String t(String key, Object... a) {
        String s = text.get(key);
        return s == null ? key : fill(s, a);
    }

    /** 性能データの名前や説明。訳が無ければ def */
    static String or(String key, String def) {
        if (def != null && !def.isEmpty()) data.put(key, def);
        String s = text.get(key);
        return s == null ? def : ChatColor.translateAlternateColorCodes('&', s);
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
            map(d);
            desc(d);
            d.flags().forEach(f -> flag(d, f));
            for (int i = 0; i < d.sectors().size(); i++) sector(d, i);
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
