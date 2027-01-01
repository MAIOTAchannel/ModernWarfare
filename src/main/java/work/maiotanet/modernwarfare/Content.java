package work.maiotanet.modernwarfare;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import work.maiotanet.modernwarfare.api.ContentRegistry;
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.Maps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** 他のプラグインが API で登録した兵器と訳。性能データを読み直すたびに Defs が足し込む */
final class Content {
    record Entry(Plugin owner, String file, String id, Map<String, Object> data) {}
    private record Text(Plugin owner, String locale, Map<String, String> entries) {}

    private final ModernWarfarePlugin plugin;
    private List<Entry> entries = List.of();
    private List<Text> texts = List.of();
    private List<Model> models = List.of();
    private List<Ground> grounds = List.of();

    private record Model(Plugin owner, com.google.gson.JsonObject json) {}
    private record Ground(Plugin owner, Maps.Entry map, Roster roster) {}

    List<com.google.gson.JsonObject> models() { return models.stream().map(Model::json).toList(); }

    /** 地図の編成。同梱の地図は現代 */
    Roster roster(MapDef d) { return grounds.stream().filter(g -> g.map.def().id().equals(d.id())).map(Ground::roster).findFirst().orElse(Roster.MODERN); }

    /** 試合の前に装備を選べる軍。先頭は現代。地図ごとに武器が違う軍は、1つにまとめる */
    Map<String, Roster.Force> forces() {
        Map<String, Roster.Force> out = new java.util.LinkedHashMap<>();
        out.put("", Roster.MODERN.blue());
        for (Ground g : grounds) for (Roster.Force f : List.of(g.roster.blue(), g.roster.red())) if (!f.id().isEmpty()) out.merge(f.id(), f, Roster.Force::join);
        return out;
    }

    Content(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    List<Entry> of(String file) { return entries.stream().filter(e -> e.file.equals(file)).toList(); }

    Map<String, String> translations(String locale) {
        Map<String, String> out = new HashMap<>();
        for (Text t : texts) if (t.locale.equals(locale)) out.putAll(t.entries);
        return out;
    }

    java.util.Set<String> locales() { return texts.stream().map(Text::locale).collect(java.util.stream.Collectors.toSet()); }

    void register(Plugin owner, Consumer<ContentRegistry> content) {
        if (owner == null || !owner.isEnabled()) throw new IllegalArgumentException("owner must be an enabled plugin");
        Batch b = new Batch(owner);
        content.accept(b);
        b.closed = true;
        b.check();
        List<Entry> oldEntries = entries;
        List<Text> oldTexts = texts;
        List<Model> oldModels = models;
        List<Ground> oldGrounds = grounds;
        entries = join(entries, b.entries);
        texts = join(texts, b.texts);
        models = join(models, b.models);
        grounds = join(grounds, b.grounds);
        try {
            survey();
            plugin.refresh();
            for (Entry e : b.entries) if (!loaded(e)) throw new IllegalArgumentException(e.id + ": rejected, see the server log");
        } catch (RuntimeException e) {
            entries = oldEntries;
            texts = oldTexts;
            models = oldModels;
            grounds = oldGrounds;
            survey();
            plugin.refresh();
            throw e;
        }
        for (byte[] z : b.packs) plugin.packServer().add(owner, z);
        plugin.vehicles().adopt();
        plugin.getLogger().info(owner.getName() + ": +" + b.entries.size() + (b.grounds.isEmpty() ? "" : ", maps +" + b.grounds.size()));
    }

    private void survey() { Maps.extra(grounds.stream().map(Ground::map).toList()); }

    void unregister(Plugin owner) {
        plugin.packServer().remove(owner);
        if (entries.stream().noneMatch(e -> e.owner == owner) && texts.stream().noneMatch(t -> t.owner == owner)
                && models.stream().noneMatch(m -> m.owner == owner) && grounds.stream().noneMatch(g -> g.owner == owner)) return;
        Match m = plugin.game().match();
        if (m != null && grounds.stream().anyMatch(g -> g.owner == owner && g.map.def().id().equals(m.map.id()))) plugin.game().close();      // 地図が無くなる前に試合を閉じる
        for (Ground g : grounds) if (g.owner == owner) work.maiotanet.modernwarfare.maps.MapGenerator.forget(g.map.def().id());
        for (Ground g : grounds) if (g.owner == owner) plugin.game().forget(g.map.def().id());
        models = models.stream().filter(x -> x.owner != owner).toList();
        grounds = grounds.stream().filter(g -> g.owner != owner).toList();
        survey();
        entries = entries.stream().filter(e -> e.owner != owner).toList();
        texts = texts.stream().filter(t -> t.owner != owner).toList();
        plugin.refresh();
    }

    private boolean loaded(Entry e) {
        Defs d = plugin.defs();
        return switch (e.file) {
            case "weapons.yml" -> d.weapons.containsKey(e.id);
            case "attachments.yml" -> d.attachments.containsKey(e.id);
            case "vehicle_gear.yml" -> d.gears.containsKey(e.id);
            case "vehicles.yml" -> d.vehicles.containsKey(e.id) && d.vehicles.get(e.id).weapons().size() == new YamlConfiguration().createSection("x", e.data).getStringList("weapons").size()
                    && d.vehicles.get(e.id).stations().stream().noneMatch(s -> s.weapons().isEmpty());
            default -> d.items.containsKey(e.id);
        };
    }

    private static <T> List<T> join(List<T> a, List<T> b) {
        List<T> l = new ArrayList<>(a);
        l.addAll(b);
        return List.copyOf(l);
    }

    private final class Batch implements ContentRegistry {
        final Plugin owner;
        final List<Entry> entries = new ArrayList<>();
        final List<Text> texts = new ArrayList<>();
        final List<Model> models = new ArrayList<>();
        final List<Ground> grounds = new ArrayList<>();
        final List<byte[]> packs = new ArrayList<>();
        boolean closed;

        Batch(Plugin owner) { this.owner = owner; }

        private void add(String file, String id, ConfigurationSection s) {
            if (closed) throw new IllegalStateException("use the registry only inside register()");
            if (id == null || !id.matches("[a-z0-9_]+")) throw new IllegalArgumentException("invalid id: " + id);
            if (s == null) throw new IllegalArgumentException(id + ": no data");
            entries.add(new Entry(owner, file, id, s.getValues(false)));
        }

        @Override public void gun(String id, ConfigurationSection s) { add("guns.yml", id, s); }
        @Override public void weapon(String id, ConfigurationSection s) { add("weapons.yml", id, s); }
        @Override public void vehicle(String id, ConfigurationSection s) { add("vehicles.yml", id, s); }
        @Override public void item(String id, ConfigurationSection s) { add("items.yml", id, s); }
        @Override public void attachment(String id, ConfigurationSection s) { add("attachments.yml", id, s); }
        @Override public void gear(String id, ConfigurationSection s) { add("vehicle_gear.yml", id, s); }

        @Override public void translations(String locale, Map<String, String> m) {
            if (closed) throw new IllegalStateException("use the registry only inside register()");
            String l = Lang.normalize(locale);
            if (l == null) throw new IllegalArgumentException("invalid locale: " + locale);
            texts.add(new Text(owner, l, Map.copyOf(m)));
        }

        private void open() { if (closed) throw new IllegalStateException("use the registry only inside register()"); }

        @Override public void models(String json) {
            open();
            models.add(new Model(owner, new com.google.gson.Gson().fromJson(json, com.google.gson.JsonObject.class)));
        }

        @Override public void resourcePack(byte[] zip) {
            open();
            if (zip == null || zip.length < 4 || zip[0] != 'P' || zip[1] != 'K') throw new IllegalArgumentException("resource pack is not a zip");
            packs.add(zip.clone());
        }

        @Override public void map(MapDef def, java.util.function.Function<MapDef, work.maiotanet.modernwarfare.maps.Plan> plan, ConfigurationSection rules) {
            open();
            if (def == null || plan == null || !def.id().matches("[a-z0-9_]+")) throw new IllegalArgumentException("invalid map");
            int chart = rules == null ? -1 : rules.getInt("chart", -1);
            if (chart < 32 || chart > 63) throw new IllegalArgumentException(def.id() + ": chart must be 32 to 63");
            if (Maps.get(def.id()) != null || grounds.stream().anyMatch(g -> g.map.def().id().equals(def.id()))) throw new IllegalArgumentException("duplicate map: " + def.id());
            for (Ground g : join(Content.this.grounds, grounds)) if (g.map.chart() == chart) throw new IllegalArgumentException(def.id() + ": chart " + chart + " is used by " + g.map.def().id());
            grounds.add(new Ground(owner, new Maps.Entry(def, plan, rules.getString("biome", "plains"), chart), Roster.of(rules)));
        }

        /** 登録する前に分かる誤り */
        void check() {
            Defs d = plugin.defs();
            java.util.Map<String, String> own = new HashMap<>();                    // 自分で持ってきたモデル
            for (Model m : models) for (var o : m.json.entrySet()) {
                if (d.models.containsKey(o.getKey()) || own.put(o.getKey(), o.getValue().getAsJsonObject().get("kind").getAsString()) != null) throw new IllegalArgumentException("duplicate model: " + o.getKey());
            }
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (Entry e : entries) {
                if (!seen.add(e.id) || d.weapons.containsKey(e.id) || d.items.containsKey(e.id) || d.attachments.containsKey(e.id) || d.gears.containsKey(e.id) || d.models.containsKey(e.id)) throw new IllegalArgumentException("duplicate id: " + e.id);
                Object base = e.data.get("base-model");
                boolean gun = e.file.equals("guns.yml"), car = e.file.equals("vehicles.yml");
                Defs.ModelInfo m = base == null ? null : d.models.get(base.toString());
                boolean made = (gun ? "gun" : "vehicle").equals(own.get(e.id));
                if (made && base != null) throw new IllegalArgumentException(e.id + ": has its own model, base-model is not allowed");
                if (made) base = null;
                if (base == null && (gun || car) && !made) throw new IllegalArgumentException(e.id + ": base-model is required");
                if ((gun || car) && !made && (m == null || !m.kind().equals(gun ? "gun" : "vehicle"))) throw new IllegalArgumentException(e.id + ": unknown base-model " + base);
                if (base != null && !d.base(base.toString()).equals(base.toString())) throw new IllegalArgumentException(e.id + ": base-model must be a built-in id, not " + base);
                if (e.file.equals("items.yml") && "gun".equals(e.data.get("type"))) throw new IllegalArgumentException(e.id + ": register guns with gun()");
                if (car && "dog".equalsIgnoreCase(String.valueOf(e.data.get("type")))) throw new IllegalArgumentException(e.id + ": type dog cannot be registered");
                Object im = e.data.get("item-model");
                if (im != null && org.bukkit.NamespacedKey.fromString(im.toString(), plugin) == null) throw new IllegalArgumentException(e.id + ": invalid item-model " + im);
            }
        }
    }
}
