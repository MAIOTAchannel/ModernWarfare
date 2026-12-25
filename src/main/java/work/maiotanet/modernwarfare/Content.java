package work.maiotanet.modernwarfare;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import work.maiotanet.modernwarfare.api.ContentRegistry;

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
        entries = join(entries, b.entries);
        texts = join(texts, b.texts);
        try {
            plugin.refresh();
            for (Entry e : b.entries) if (!loaded(e)) throw new IllegalArgumentException(e.id + ": rejected, see the server log");
        } catch (RuntimeException e) {
            entries = oldEntries;
            texts = oldTexts;
            plugin.refresh();
            throw e;
        }
        plugin.vehicles().adopt();
        plugin.getLogger().info(owner.getName() + ": +" + b.entries.size());
    }

    void unregister(Plugin owner) {
        if (entries.stream().noneMatch(e -> e.owner == owner) && texts.stream().noneMatch(t -> t.owner == owner)) return;
        entries = entries.stream().filter(e -> e.owner != owner).toList();
        texts = texts.stream().filter(t -> t.owner != owner).toList();
        plugin.refresh();
    }

    private boolean loaded(Entry e) {
        Defs d = plugin.defs();
        return switch (e.file) {
            case "weapons.yml" -> d.weapons.containsKey(e.id);
            case "attachments.yml" -> d.attachments.containsKey(e.id);
            case "vehicles.yml" -> d.vehicles.containsKey(e.id) && d.vehicles.get(e.id).weapons().size() == new YamlConfiguration().createSection("x", e.data).getStringList("weapons").size();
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

        @Override public void translations(String locale, Map<String, String> m) {
            if (closed) throw new IllegalStateException("use the registry only inside register()");
            String l = Lang.normalize(locale);
            if (l == null) throw new IllegalArgumentException("invalid locale: " + locale);
            texts.add(new Text(owner, l, Map.copyOf(m)));
        }

        /** 登録する前に分かる誤り */
        void check() {
            Defs d = plugin.defs();
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (Entry e : entries) {
                if (!seen.add(e.id) || d.weapons.containsKey(e.id) || d.items.containsKey(e.id) || d.attachments.containsKey(e.id) || d.models.containsKey(e.id)) throw new IllegalArgumentException("duplicate id: " + e.id);
                Object base = e.data.get("base-model");
                boolean gun = e.file.equals("guns.yml"), car = e.file.equals("vehicles.yml");
                Defs.ModelInfo m = base == null ? null : d.models.get(base.toString());
                if (base == null && (gun || car)) throw new IllegalArgumentException(e.id + ": base-model is required");
                if ((gun || car) && (m == null || !m.kind().equals(gun ? "gun" : "vehicle"))) throw new IllegalArgumentException(e.id + ": unknown base-model " + base);
                if (base != null && !d.base(base.toString()).equals(base.toString())) throw new IllegalArgumentException(e.id + ": base-model must be a built-in id, not " + base);
                if (e.file.equals("items.yml") && "gun".equals(e.data.get("type"))) throw new IllegalArgumentException(e.id + ": register guns with gun()");
                if (car && "dog".equalsIgnoreCase(String.valueOf(e.data.get("type")))) throw new IllegalArgumentException(e.id + ": type dog cannot be registered");
                Object im = e.data.get("item-model");
                if (im != null && org.bukkit.NamespacedKey.fromString(im.toString(), plugin) == null) throw new IllegalArgumentException(e.id + ": invalid item-model " + im);
            }
        }
    }
}
