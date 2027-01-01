package work.maiotanet.modernwarfare;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 地図ごとの編成。両軍の車両・使える武器・装備の置き換え。era が空なら現代(同梱の地図) */
record Roster(String era, Force blue, Force red, ConfigurationSection depots) {
    /**
     * 1つの軍。id=装備の記録を分ける名前(現代は空)  skin=NPC の服  arms=使える銃と近接武器(空なら時代の合う物すべて)
     * name=画面に出す名前  era=装備の時代
     * swap=現代の品をこの軍の品に置き換える表
     */
    record Force(String id, String skin, Map<String, List<String>> vehicles, List<String> arms, Map<String, String> swap, String name, String era) {
        String label() { return Lang.or("force." + (id.isEmpty() ? "modern" : id), name); }

        Force join(Force f) {
            List<String> l = new ArrayList<>(arms);
            for (String a : f.arms) if (!l.contains(a)) l.add(a);
            return new Force(id, skin, vehicles, List.copyOf(l), swap, name, era);
        }

        List<String> motors(String kind) { return vehicles.getOrDefault(kind, List.of()); }

        /** この軍での品の ID */
        String item(Defs defs, String id) {
            String to = swap.get(id);
            return to != null && defs.items.containsKey(to) ? to : id;
        }

        /** 使ってよい銃・近接武器か */
        boolean allows(Defs.ItemDef d) { return arms.isEmpty() ? Roster.era(d).isEmpty() : arms.contains(d.id()); }

        /** 分類の順、同じ分類の中では書いた順で最初に使える銃。無ければ null */
        String first(Defs defs, List<String> classes) {
            for (String c : classes) for (String a : arms) {
                Defs.ItemDef d = defs.items.get(a);
                if (d != null && d.type().equals("gun") && c.equals(d.data().getString("class"))) return a;
            }
            return null;
        }
    }

    static String era(Defs.ItemDef d) { return d.data().getString("era", ""); }

    Force of(Side s) { return s == Side.RED ? red : blue; }

    static final Roster MODERN = new Roster("", new Force("", "blue", Map.of(
            "tank", List.of("m1a2", "leopard2", "type10", "k2", "merkava4", "challenger2"), "ifv", List.of("m2bradley", "puma", "ifv", "stryker", "mobile_gun"),
            "light", List.of("humvee", "mrap", "buggy", "recon_bike"), "aa", List.of("spaag", "aa_missile_vehicle"), "artillery", List.of("himars", "caesar", "sp_howitzer"),
            "heli", List.of("ah1z", "mh6", "attack_heli", "transport_heli"), "jet", List.of("f16", "f15", "f35b", "fighter"), "static", List.of("heavy_mg", "atgm_launcher", "aa_gun", "mortar")), List.of(), Map.of(), "modern", ""),
            new Force("", "red", Map.of(
            "tank", List.of("t90m", "t72b3"), "ifv", List.of("bmp2", "btr82a", "type96"),
            "light", List.of("technical", "buggy", "recon_bike", "armored_car"), "aa", List.of("pantsir", "spaag"), "artillery", List.of("mlrs", "rocket_technical"),
            "heli", List.of("mi24", "ka52", "mi8"), "jet", List.of("su27", "mig29", "su25"), "static", List.of("heavy_mg", "atgm_launcher", "aa_gun", "mortar")), List.of(), Map.of(), "modern", ""), null);

    /** 登録された地図の rules から読む。書いていない軍や車種は現代のものを使う */
    static Roster of(ConfigurationSection s) {
        if (s == null) return MODERN;
        return new Roster(s.getString("era", ""), force(s.getConfigurationSection("blue"), MODERN.blue, s.getString("era", "")), force(s.getConfigurationSection("red"), MODERN.red, s.getString("era", "")), s.getConfigurationSection("depots"));
    }

    private static Force force(ConfigurationSection s, Force base, String era) {
        if (s == null) return base;
        Map<String, List<String>> v = new LinkedHashMap<>(base.vehicles);
        ConfigurationSection m = s.getConfigurationSection("vehicles");
        if (m != null) for (String k : m.getKeys(false)) v.put(k, List.copyOf(m.getStringList(k)));
        Map<String, String> swap = new LinkedHashMap<>();
        ConfigurationSection w = s.getConfigurationSection("items");
        if (w != null) for (String k : w.getKeys(false)) swap.put(k, w.getString(k));
        return new Force(s.getString("id", ""), s.getString("skin", base.skin), v, List.copyOf(new ArrayList<>(s.getStringList("arms"))), swap, s.getString("name", s.getString("id", "")), era);
    }
}
