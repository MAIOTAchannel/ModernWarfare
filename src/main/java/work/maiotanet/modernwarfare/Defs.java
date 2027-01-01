package work.maiotanet.modernwarfare;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/** YAML と models.json から読み込む、変更されない定義 */
public final class Defs {
    public enum Homing { NONE, AIR, GROUND }
    public enum Drive { TRACKED, WHEELED, HELI, QUAD, PLANE, STATIC, AUTO, DOG }

    public record Weapon(String id, String key, String name, double damage, double vehicle, double explosion, double speed, double gravity,
                         double spread, double rpm, int mag, int reload, int total, int life, int pellets, String model,
                         double modelScale, boolean trail, String beam, int burn, Homing homing, double lock, double turn,
                         double airburst, boolean drop, boolean flare, boolean suicide, String sound, float pitch, float volume,
                         double recoil, List<String> modes, double hip, double aim, boolean smoke, List<Tag> tags) {
        /** 見る人の言語の名前。key は訳の鍵 */
        @Override public String name() {
            String s = Lang.or(key, name);
            for (Tag t : tags) s = Lang.t("garage.tagged", s, t);
            return s;
        }

        static Weapon of(String id, String key, ConfigurationSection s) {
            return new Weapon(id, key, s.getString("name", id), s.getDouble("damage"), s.getDouble("vehicle"), s.getDouble("explosion"),
                    s.getDouble("speed"), s.getDouble("gravity"), s.getDouble("spread"), Math.max(1, s.getDouble("rpm", 60)),
                    Math.max(1, s.getInt("mag", 1)), s.getInt("reload", 40), s.getInt("total", 0), s.getInt("life", 40),
                    Math.max(1, s.getInt("pellets", 1)), s.getString("model"), s.getDouble("model-scale", 1), s.getBoolean("trail"),
                    s.getString("beam"), s.getInt("burn"), enumOf(Homing.class, s.getString("homing"), Homing.NONE),
                    s.getDouble("lock", 100), s.getDouble("turn", 6), s.getDouble("airburst"), s.getBoolean("drop"),
                    s.getBoolean("flare"), s.getBoolean("suicide"), s.getString("sound", "entity.firework_rocket.blast"),
                    (float) s.getDouble("pitch", 1), (float) s.getDouble("volume", 2),
                    s.getDouble("recoil", 0.6), s.getStringList("modes").isEmpty() ? List.of("auto") : List.copyOf(s.getStringList("modes")),
                    s.getDouble("hip", 1), s.getDouble("aim", 0.35), s.getBoolean("smoke"), List.of());
        }

        double range() { return speed * life; }
        double interval() { return 1200 / rpm; }
    }

    /** モデルの1パーツ。座標は前=-Z 右=+X (m)。station=動かす銃座の番号(0=操縦手)  crew=銃座から身を出す人の大きさ(人でなければ 0) */
    public record Part(String name, String role, String parent, Vector pivot, List<Vector> muzzles, char axis, String model, double scale, int station, double crew) {}

    /** 銃座。facing=正面の方位(車体や砲塔から見て右が正)  lo〜hi=そこから振れる範囲  exposed=体を外に出して撃つ */
    public record Station(String key, List<Weapon> weapons, float facing, float lo, float hi, double pitchMin, double pitchMax, double turret, boolean exposed) {
        String name() { return Lang.t("station." + key); }
    }

    /** 本体にある銃座の名前(station.*) */
    static final List<String> STATIONS = List.of("commander", "loader", "gunner", "hull_mg", "rear_mg", "left_mg", "right_mg", "front_mg", "nose", "dorsal", "ventral", "tail",
            "waist_left", "waist_right", "sponson_left", "sponson_right", "aa_mg");

    public record ModelInfo(String id, String kind, String group, double seat, double scale, double muzzle, double sight, List<Part> parts,
                            Set<String> mounts) {
        /** 部品の位置と大きさを k 倍にした車両 */
        ModelInfo scaled(double k) {
            if (k == 1) return this;
            return new ModelInfo(id, kind, group, seat * k, scale, muzzle, sight, parts.stream().map(p -> new Part(p.name, p.role, p.parent, p.pivot.clone().multiply(k),
                    p.muzzles.stream().map(m -> m.clone().multiply(k)).toList(), p.axis, p.model, p.scale * k, p.station, p.crew * k)).toList(), mounts);
        }
    }

    public record VehicleDef(String id, String name, Drive drive, double health, double armor, double speed, double climb, double stall,
                             double turn, double turret, double pitchMin, double pitchMax, double elevate, int seats, boolean enclosed,
                             boolean remote, boolean traverseBody, boolean intercept, double range, double recon, double len, double wid,
                             double hei, List<Weapon> weapons, List<Vector> muzzles, List<Vector> pods, ModelInfo model,
                             String gear, double regen, double aps, List<Station> stations, float lo, float hi, boolean prop, String era) {
        @Override public String name() { return Lang.or("item." + id + ".name", name); }
        boolean flies() { return drive == Drive.HELI || drive == Drive.QUAD || drive == Drive.PLANE; }
        boolean ground() { return drive == Drive.TRACKED || drive == Drive.WHEELED; }
        boolean fixed() { return drive == Drive.STATIC || drive == Drive.AUTO; }
    }

    public record ItemDef(String id, String name, String type, String category, int stack, int amount, Map<Material, Integer> cost, ConfigurationSection data) {
        @Override public String name() { return Lang.or("item." + id + ".name", name); }
        String desc() { return Lang.or("item." + id + ".desc", data.getString("desc", "")); }
    }

    /** 銃の部品。rates は倍率 */
    public record Attachment(String id, String name, String slot, String desc, List<String> classes, ConfigurationSection data) {
        @Override public String name() { return Lang.or("attachment." + id + ".name", name); }
        @Override public String desc() { return Lang.or("attachment." + id + ".desc", desc); }
        double rate(String k) { return data.getDouble(k, 1); }
    }

    public static final List<String> SLOTS = List.of("optic", "muzzle", "under", "side", "mag");
    static String slot(String s) { return Lang.t("slot." + s); }

    /** 車両の装備。gear は「slot=id,…」で、車両の記録と同じ書き方 */
    public record Gear(String id, String name, String slot, String desc, Material icon, ConfigurationSection data) {
        @Override public String name() { return Lang.or("gear." + id + ".name", name); }
        @Override public String desc() { return Lang.or("gear." + id + ".desc", desc); }
    }

    /** 装備で変わった武器の名前に付ける言葉。見る人の言語で出すため、訳さずに持つ */
    record Tag(String gear, String text) {
        @Override public String toString() { return Lang.or("gear." + gear + ".tag", text); }
    }

    public static final List<String> GEAR = List.of("primary", "second", "armor", "engine", "support");
    static String gearSlot(String s) { return Lang.t("gear-slot." + s); }

    public final Map<String, Attachment> attachments = new LinkedHashMap<>();
    public final Map<String, Gear> gears = new LinkedHashMap<>();
    private final Map<String, VehicleDef> geared = new HashMap<>();
    private final Map<String, Weapon> tuned = new HashMap<>();
    private final Map<String, ConfigurationSection> raw = new HashMap<>();
    public final Map<String, Weapon> weapons = new LinkedHashMap<>();
    public final Map<String, VehicleDef> vehicles = new LinkedHashMap<>();
    public final Map<String, ItemDef> items = new LinkedHashMap<>();
    public final Map<String, ModelInfo> models = new LinkedHashMap<>();
    private final ModernWarfarePlugin plugin;

    Defs(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        load();
    }

    void load() {
        weapons.clear();
        vehicles.clear();
        items.clear();
        models.clear();
        attachments.clear();
        gears.clear();
        geared.clear();
        tuned.clear();
        raw.clear();
        loadModels();
        YamlConfiguration at = yaml("attachments.yml");
        for (String id : at.getKeys(false)) {
            ConfigurationSection s = section(at, id);
            if (!SLOTS.contains(s.getString("slot", ""))) plugin.getLogger().warning(Lang.t("log.core.bad-slot", id));
            else attachments.put(id, new Attachment(id, s.getString("name", id), s.getString("slot"), s.getString("desc", ""), s.getStringList("classes"), s));
        }
        YamlConfiguration w = yaml("weapons.yml");
        for (String id : w.getKeys(false)) {
            weapons.put(id, Weapon.of(id, "weapon." + id + ".name", section(w, id)));
            raw.put(id, section(w, id));
        }
        YamlConfiguration g = yaml("guns.yml");         // 性能と品目を1行で書いた銃
        for (String id : g.getKeys(false)) {
            weapons.put(id, Weapon.of(id, "item." + id + ".name", section(g, id)));
            raw.put(id, section(g, id));
        }
        YamlConfiguration v = yaml("vehicles.yml");
        for (String id : v.getKeys(false)) {
            ConfigurationSection s = section(v, id);
            ModelInfo mi = models.get(id);
            if (mi == null) {
                plugin.getLogger().warning(Lang.t("log.core.vehicle-no-model", id));
                continue;
            }
            List<Weapon> ws = new ArrayList<>();
            for (String wid : s.getStringList("weapons")) {
                if (weapons.containsKey(wid)) ws.add(weapons.get(wid));
                else plugin.getLogger().warning(Lang.t("log.core.vehicle-bad-weapon", id, wid));
            }
            List<Double> hb = s.getDoubleList("hitbox");
            if (hb.size() < 3) hb = List.of(1.0, 1.0, 1.0);
            Drive drive = enumOf(Drive.class, s.getString("type"), Drive.STATIC);
            double k = switch (drive) { case TRACKED, WHEELED, HELI, PLANE -> Math.max(0.5, Math.min(2, plugin.getConfig().getDouble("vehicles.scale", 1.25))); default -> 1; };
            mi = mi.scaled(k);
            List<Double> p = s.getDoubleList("pitch");
            if (p.size() < 2) p = List.of(-90.0, 90.0);
            vehicles.put(id, new VehicleDef(id, s.getString("name", id), drive,
                    s.getDouble("health", 100), s.getDouble("armor"), s.getDouble("speed"), s.getDouble("climb", 0.4), s.getDouble("stall", 0.5),
                    s.getDouble("turn", 4), s.getDouble("turret", 6), p.get(0), p.get(1), s.getDouble("elevate"), Math.max(s.getInt("seats"), s.getMapList("stations").isEmpty() ? 0 : s.getMapList("stations").size() + 1),
                    s.getBoolean("enclosed"), s.getBoolean("remote"), s.getBoolean("traverse-body"), s.getBoolean("intercept"),
                    s.getDouble("range", 32), s.getDouble("recon"), hb.get(0) * k, hb.get(1) * k, hb.get(2) * k, List.copyOf(ws),
                    scale(vectors(s.getList("muzzles")), k), scale(vectors(s.getList("pods")), k), mi, "", 0, 0,
                    stations(id, s, mi), arc(s.getDoubleList("arc"), 0), arc(s.getDoubleList("arc"), 1), "prop".equals(s.getString("engine")), s.getString("era", "")));
            String cat = mi.group();
            items.put(id, new ItemDef(id, s.getString("name", id), "vehicle", cat, 1, 1, cost(s, id), s));
        }
        YamlConfiguration vg = yaml("vehicle_gear.yml");
        for (String id : vg.getKeys(false)) {
            ConfigurationSection s = section(vg, id);
            String add = s.getString("add");
            Material icon = Material.matchMaterial(s.getString("icon", "PAPER"));
            if (!GEAR.contains(s.getString("slot", ""))) plugin.getLogger().warning(Lang.t("log.core.gear-bad-slot", id));
            else if (add != null && !weapons.containsKey(add)) plugin.getLogger().warning(Lang.t("log.core.gear-bad-weapon", id, add));
            else gears.put(id, new Gear(id, s.getString("name", id), s.getString("slot"), s.getString("desc", ""), icon == null || !icon.isItem() ? Material.PAPER : icon, s));
        }
        YamlConfiguration it = yaml("items.yml");
        for (String id : it.getKeys(false)) {
            ConfigurationSection s = section(it, id);
            String type = s.getString("type", "ammo");
            if (type.equals("gun") && !weapons.containsKey(id)) {
                plugin.getLogger().warning(Lang.t("log.core.gun-no-stats", id));
                continue;
            }
            String cat = switch (type) {
                case "gun", "melee" -> "guns";
                case "throwable", "mine" -> "explosives";
                case "gear" -> "gear";
                default -> "supply";
            };
            items.put(id, new ItemDef(id, s.getString("name", id), type, cat, Math.max(1, Math.min(99, s.getInt("stack", 1))),
                    Math.max(1, s.getInt("amount", 1)), cost(s, id), s));
        }
        for (String id : g.getKeys(false)) {
            ConfigurationSection s = section(g, id);
            if (models.containsKey(id)) items.put(id, new ItemDef(id, s.getString("name", id), "gun", "guns", 1, 1, cost(s, id), s));
            else plugin.getLogger().warning(Lang.t("log.core.gun-no-model", id));
        }
    }

    private static float arc(List<Double> l, int i) { return l.size() < 2 ? i == 0 ? -180 : 180 : (float) (i == 0 ? Math.max(-180, l.get(0)) : Math.min(180, l.get(1))); }

    /** 銃座。動かす部品がモデルに無いものは、番号がずれないよう武器を外して席だけ残す */
    private List<Station> stations(String id, ConfigurationSection s, ModelInfo mi) {
        List<Station> out = new ArrayList<>();
        for (Map<?, ?> m : s.getMapList("stations")) {
            ConfigurationSection o = new YamlConfiguration().createSection("s", m);
            int n = out.size() + 1;
            List<Weapon> ws = new ArrayList<>();
            boolean gun = mi.parts().stream().anyMatch(p -> p.station() == n && !p.muzzles().isEmpty());
            if (!gun) plugin.getLogger().warning(Lang.t("log.core.station-no-part", id, n));
            else for (String w : o.getStringList("weapons")) {
                if (weapons.containsKey(w)) ws.add(weapons.get(w));
                else plugin.getLogger().warning(Lang.t("log.core.vehicle-bad-weapon", id, w));
            }
            List<Double> p = o.getDoubleList("pitch");
            if (p.size() < 2) p = List.of(-10.0, 45.0);
            String key = o.getString("key", "gunner");
            out.add(new Station(STATIONS.contains(key) ? key : "gunner", List.copyOf(ws), (float) o.getDouble("facing"), arc(o.getDoubleList("arc"), 0), arc(o.getDoubleList("arc"), 1),
                    p.get(0), p.get(1), o.getDouble("turret", 8), o.getBoolean("exposed")));
        }
        return List.copyOf(out);
    }

    /** 部品を反映した銃の性能。att は「slot=id,…」 */
    Weapon weapon(String gun, String att) {
        if (att == null || att.isEmpty()) return weapons.get(gun);
        return tuned.computeIfAbsent(gun + "|" + att, k -> {
            ConfigurationSection base = raw.get(gun), out = new YamlConfiguration();
            if (base == null) return weapons.get(gun);
            base.getValues(false).forEach(out::set);
            Weapon w = weapons.get(gun);
            Map<String, Double> v = new HashMap<>(Map.of("spread", w.spread(), "recoil", w.recoil(), "damage", w.damage(), "vehicle", w.vehicle(),
                    "speed", w.speed(), "volume", (double) w.volume(), "hip", w.hip(), "aim", w.aim()));
            v.put("mag", (double) w.mag());
            v.put("reload", (double) w.reload());
            for (String id : Items.parse(att).values()) {
                Attachment a = attachments.get(id);
                if (a != null) v.replaceAll((n, x) -> x * a.rate(n));
            }
            v.put("mag", Math.max(w.mag(), Math.ceil(v.get("mag"))));
            v.forEach((n, x) -> out.set(n, n.equals("mag") || n.equals("reload") ? (Object) (int) Math.round(x) : x));
            for (String id : Items.parse(att).values()) {
                Attachment a = attachments.get(id);
                if (a != null && a.data().contains("sound")) out.set("sound", a.data().getString("sound"));
            }
            return Weapon.of(gun, w.key(), out);
        });
    }

    /** 武器の種類。車両の装備が合うかどうかに使う */
    static String kind(Weapon w) {
        if (w.flare()) return "flare";
        if (w.suicide()) return "warhead";
        if (w.drop()) return "bomb";
        if (w.homing() != Homing.NONE) return "missile";
        if (w.beam() != null) return "beam";
        if ("rocket".equals(w.model())) return "rocket";
        if (w.model() != null) return w.rpm() >= 200 ? "grenade" : "cannon";
        return w.explosion() > 0 ? "autocannon" : "mg";
    }

    /** 装備が効く武器。引用符の無い on は、YAML では true という鍵になる */
    private static String on(ConfigurationSection s) { return s.getString("on", s.getString("true", "primary")); }

    /** 車両 d(装備なし)に積めるか */
    boolean fits(VehicleDef d, Gear g) {
        ConfigurationSection s = g.data();
        List<String> cls = s.getStringList("classes"), types = s.getStringList("types"), pri = s.getStringList("primary"), has = s.getStringList("has");
        ItemDef it = items.get(d.id());
        if (!d.era().equals(s.getString("era", ""))) return false;            // 時代の違う装備は積めない
        if (d.drive() == Drive.DOG || !cls.isEmpty() && !cls.contains(it == null ? "other" : it.data().getString("class", "other"))) return false;
        if (!types.isEmpty() && !types.contains(d.drive().name().toLowerCase())) return false;
        if (!pri.isEmpty() && (d.weapons().isEmpty() || !pri.contains(kind(d.weapons().getFirst())))) return false;
        if (!has.isEmpty() && d.weapons().stream().noneMatch(w -> has.contains(kind(w)))) return false;
        List<String> only = s.getStringList("vehicles");
        if (!only.isEmpty() && !only.contains(d.id())) return false;
        if (on(s).equals("station") && d.stations().stream().allMatch(x -> x.weapons().isEmpty())) return false;
        String add = s.getString("add");
        return add == null || d.weapons().stream().noneMatch(w -> w.id().equals(add));
    }

    /** 積めるものだけを残した「slot=id,…」 */
    String gear(String vehicle, String gear) {
        VehicleDef d = vehicles.get(vehicle);
        if (d == null || gear == null || gear.isEmpty()) return "";
        Map<String, String> m = Items.parse(gear);
        StringBuilder s = new StringBuilder();
        for (String slot : GEAR) {
            Gear g = gears.get(m.getOrDefault(slot, ""));
            if (g != null && g.slot().equals(slot) && fits(d, g)) s.append(s.isEmpty() ? "" : ",").append(slot).append('=').append(g.id());
        }
        return s.toString();
    }

    String gearNames(String gear) { return String.join(" / ", Items.parse(gear).values().stream().map(gears::get).filter(java.util.Objects::nonNull).map(Gear::name).toList()); }

    /** 装備を反映した車両の性能 */
    VehicleDef vehicle(String id, String gear) {
        VehicleDef d = vehicles.get(id);
        String ok = gear(id, gear);
        return ok.isEmpty() ? d : geared.computeIfAbsent(id + "|" + ok, k -> equip(d, ok));
    }

    private VehicleDef equip(VehicleDef d, String gear) {
        List<Gear> on = Items.parse(gear).values().stream().map(gears::get).toList();
        List<Weapon> ws = new ArrayList<>(d.weapons());
        for (Gear g : on) {                                     // 先に武器を入れ替え、その後で倍率を掛ける
            String add = g.data().getString("add");
            if (add == null) continue;
            int at = -1;
            for (String kind : g.data().getStringList("swap")) {
                for (int i = ws.size() - 1; at < 0 && i > 0; i--) if (kind(ws.get(i)).equals(kind)) at = i;
                if (at >= 0) break;
            }
            if (at >= 0) ws.set(at, weapons.get(add));
            else {
                int end = ws.size();
                while (end > 0 && ws.get(end - 1).flare()) end--;       // フレアは最後に置いたままにする
                ws.add(end, weapons.get(add));
            }
        }
        Map<String, Double> b = new HashMap<>();
        double recon = d.recon(), regen = 0, aps = 0;
        List<Station> st = d.stations();
        for (Gear g : on) {
            ConfigurationSection s = g.data(), body = s.getConfigurationSection("body");
            if (body != null) for (String k : body.getKeys(false)) b.merge(k, body.getDouble(k, 1), (x, y) -> x * y);
            recon = Math.max(recon, s.getDouble("recon"));
            regen += s.getDouble("regen");
            aps = Math.max(aps, s.getDouble("aps"));
            String to = on(s);
            if (to.equals("station")) {                         // 銃座の武器すべて
                st = st.stream().map(x -> new Station(x.key(), x.weapons().stream().map(w -> tune(w, g)).toList(), x.facing(), x.lo(), x.hi(), x.pitchMin(), x.pitchMax(), x.turret(), x.exposed())).toList();
                continue;
            }
            if (s.contains("weapon") || s.contains("set")) for (int i = 0; i < ws.size(); i++)
                if (to.equals("all") || to.equals("primary") && i == 0 || to.equals(kind(ws.get(i)))) ws.set(i, tune(ws.get(i), g));
        }
        java.util.function.ToDoubleFunction<String> r = k -> b.getOrDefault(k, 1.0);
        return new VehicleDef(d.id(), d.name, d.drive(), Math.round(d.health() * r.applyAsDouble("health")), d.armor() * r.applyAsDouble("armor"), d.speed() * r.applyAsDouble("speed"),
                d.climb() * r.applyAsDouble("climb"), d.stall() * r.applyAsDouble("stall"), d.turn() * r.applyAsDouble("turn"), d.turret() * r.applyAsDouble("turret"),
                d.pitchMin(), d.pitchMax(), d.elevate(), d.seats(), d.enclosed(), d.remote(), d.traverseBody(), d.intercept(), d.range(), recon, d.len(), d.wid(), d.hei(),
                List.copyOf(ws), d.muzzles(), d.pods(), d.model(), gear, regen, aps, st, d.lo(), d.hi(), d.prop(), d.era());
    }

    private static Weapon tune(Weapon w, Gear gear) {
        ConfigurationSection g = gear.data();
        ConfigurationSection m = g.getConfigurationSection("weapon"), set = g.getConfigurationSection("set");
        java.util.function.ToDoubleBiFunction<String, Double> v = (k, x) -> set != null && set.contains(k) ? set.getDouble(k) : m == null ? x : x * m.getDouble(k, 1);
        java.util.function.ToDoubleBiFunction<String, Integer> n = (k, x) -> Math.round(v.applyAsDouble(k, (double) x));
        List<Tag> tags = new ArrayList<>(w.tags());
        if (g.getString("tag") != null) tags.add(new Tag(gear.id(), g.getString("tag")));
        int mag = (int) Math.max(1, n.applyAsDouble("mag", w.mag()));
        return new Weapon(w.id(), w.key(), w.name, v.applyAsDouble("damage", w.damage()), v.applyAsDouble("vehicle", w.vehicle()), v.applyAsDouble("explosion", w.explosion()),
                v.applyAsDouble("speed", w.speed()), w.gravity(), v.applyAsDouble("spread", w.spread()), Math.max(1, v.applyAsDouble("rpm", w.rpm())), mag, (int) n.applyAsDouble("reload", w.reload()),
                (int) n.applyAsDouble("total", w.total()), (int) Math.max(1, n.applyAsDouble("life", w.life())), (int) Math.max(1, n.applyAsDouble("pellets", w.pellets())), w.model(), w.modelScale(), w.trail(), w.beam(),
                (int) n.applyAsDouble("burn", w.burn()), w.homing(), v.applyAsDouble("lock", w.lock()), v.applyAsDouble("turn", w.turn()), v.applyAsDouble("airburst", w.airburst()), w.drop(), w.flare(), w.suicide(),
                w.sound(), w.pitch(), w.volume(), w.recoil(), w.modes(), w.hip(), w.aim(), w.smoke(), List.copyOf(tags));
    }

    /** 取り付けられるか。見た目のある部品は取付点が要る */
    boolean fits(String gun, Attachment a) {
        ModelInfo m = models.get(gun);
        ItemDef d = items.get(gun);
        if (m == null || d == null || !Roster.era(d).equals(a.data().getString("era", ""))) return false;       // 時代の違う部品は付かない
        List<String> only = a.data().getStringList("guns");
        if (!only.isEmpty() && !only.contains(gun) || !a.classes().isEmpty() && !a.classes().contains(d.data().getString("class", ""))) return false;
        Weapon w = weapons.get(gun);
        if (a.slot().equals("mag")) return w.homing() == Homing.NONE && w.beam() == null && w.explosion() == 0
                && (w.mag() > 2 || !a.data().contains("mag"));
        return m.mounts().contains(a.slot());
    }

    private Map<Material, Integer> cost(ConfigurationSection s, String id) {
        Map<Material, Integer> out = new LinkedHashMap<>();
        ConfigurationSection c = s.getConfigurationSection("cost");
        if (c != null) for (String k : c.getKeys(false)) {
            Material m = Material.matchMaterial(k);
            if (m == null) plugin.getLogger().warning(Lang.t("log.core.bad-material", id, k));
            else out.put(m, c.getInt(k));
        }
        return out;
    }

    /** 見た目を借りている兵器の ID。借りていなければ自分の ID */
    String base(String id) {
        ItemDef d = items.get(id);
        Attachment a = d == null ? attachments.get(id) : null;
        ConfigurationSection s = d != null ? d.data() : a != null ? a.data() : null;
        return s == null ? id : s.getString("base-model", id);
    }

    /** 持ち物に出るモデル */
    NamespacedKey look(String id) {
        ItemDef d = items.get(id);
        String m = d == null ? null : d.data().getString("item-model");
        NamespacedKey k = m == null ? null : NamespacedKey.fromString(m, plugin);
        return k != null ? k : plugin.key(base(id));
    }

    /** ファイルの内容に、API で登録されたものを重ねる。同じ ID はファイルが優先。名前は表示のときに訳す */
    private YamlConfiguration yaml(String name) {
        YamlConfiguration y = file(name);
        for (Content.Entry e : plugin.content().of(name)) if (!y.contains(e.id())) y.createSection(e.id(), e.data());
        String kind = name.equals("weapons.yml") ? "weapon." : name.equals("attachments.yml") ? "attachment." : name.equals("vehicle_gear.yml") ? "gear." : "item.";
        for (String id : y.getKeys(false)) {
            ConfigurationSection s = section(y, id);
            for (String k : kind.equals("gear.") ? List.of("name", "desc", "tag") : List.of("name", "desc")) Lang.data(kind + id + "." + k, s.getString(k));
            ModelInfo m = models.get(s.getString("base-model", ""));
            if (m != null && !models.containsKey(id)) models.put(id, new ModelInfo(id, m.kind, m.group, m.seat, m.scale, m.muzzle, m.sight, m.parts, m.mounts));
        }
        return y;
    }

    private YamlConfiguration file(String name) {
        File f = new File(plugin.getDataFolder(), name);
        if (!f.exists()) {
            plugin.saveResource(name, false);
            plugin.upgrade().record(name);
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        if (y.getKeys(false).isEmpty()) {     // 書き間違いで読めない場合は同梱の値で動かす
            plugin.getLogger().severe(Lang.t("log.core.unreadable", name));
            try (Reader r = new InputStreamReader(plugin.getResource(name), StandardCharsets.UTF_8)) {
                return YamlConfiguration.loadConfiguration(r);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, name, e);
            }
        }
        return y;
    }

    private static ConfigurationSection section(YamlConfiguration y, String id) {
        ConfigurationSection s = y.getConfigurationSection(id);
        return s != null ? s : new YamlConfiguration();
    }

    private void loadModels() {
        try (Reader r = new InputStreamReader(plugin.getResource("models.json"), StandardCharsets.UTF_8)) {
            readModels(new Gson().fromJson(r, JsonObject.class));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read models.json", e);
        }
        for (JsonObject o : plugin.content().models()) readModels(o);
    }

    private void readModels(JsonObject root) {
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            JsonObject o = e.getValue().getAsJsonObject();
            List<Part> parts = new ArrayList<>();
            if (o.has("parts")) for (JsonElement pe : o.getAsJsonArray("parts")) {
                JsonObject p = pe.getAsJsonObject();
                List<Vector> mz = new ArrayList<>();
                if (p.has("muzzle")) for (JsonElement m : p.getAsJsonArray("muzzle")) mz.add(vec(m.getAsJsonArray()));
                parts.add(new Part(p.get("name").getAsString(), p.get("role").getAsString(), p.has("parent") ? p.get("parent").getAsString() : null,
                        vec(p.getAsJsonArray("pivot")), List.copyOf(mz), p.has("axis") ? p.get("axis").getAsString().charAt(0) : 'y',
                        p.get("model").getAsString(), p.get("scale").getAsDouble(), (int) num(p, "station"), num(p, "crew")));
            }
            models.put(e.getKey(), new ModelInfo(e.getKey(), o.get("kind").getAsString(), o.has("group") ? o.get("group").getAsString() : "",
                    num(o, "seat"), num(o, "scale"), num(o, "muzzle"), num(o, "sight"), List.copyOf(parts),
                    o.has("mounts") ? Set.copyOf(o.getAsJsonObject("mounts").keySet()) : Set.of()));
        }
    }

    private static List<Vector> scale(List<Vector> l, double k) { return l.stream().map(v -> v.clone().multiply(k)).toList(); }

    private static double num(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsDouble() : 0; }

    private static Vector vec(JsonArray a) { return new Vector(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()); }

    private static List<Vector> vectors(List<?> l) {
        List<Vector> out = new ArrayList<>();
        if (l != null) for (Object o : l) {
            if (o instanceof List<?> a && a.size() == 3 && a.stream().allMatch(n -> n instanceof Number)) {
                out.add(new Vector(((Number) a.get(0)).doubleValue(), ((Number) a.get(1)).doubleValue(), ((Number) a.get(2)).doubleValue()));
            }
        }
        return List.copyOf(out);
    }

    private static <E extends Enum<E>> E enumOf(Class<E> c, String s, E def) {
        if (s != null) for (E e : c.getEnumConstants()) if (e.name().equalsIgnoreCase(s)) return e;
        return def;
    }
}
