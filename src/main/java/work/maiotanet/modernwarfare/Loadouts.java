package work.maiotanet.modernwarfare;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** プレイヤーごとの兵科・主武器・部品の記録(loadouts.yml) */
final class Loadouts {
    private final ModernWarfarePlugin plugin;
    private final File file;
    private final YamlConfiguration y;
    private boolean dirty;

    Loadouts(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "loadouts.yml");
        y = YamlConfiguration.loadConfiguration(file);
    }

    private void set(String k, Object v) { y.set(k, v); dirty = true; }

    void save() {
        if (!dirty) return;
        dirty = false;
        try { y.save(file); } catch (IOException e) { plugin.getLogger().log(Level.WARNING, "loadouts.yml を保存できません", e); }
    }

    Kit kit(UUID u) {
        try { return Kit.valueOf(y.getString(u + ".kit", "ASSAULT")); } catch (IllegalArgumentException e) { return Kit.ASSAULT; }
    }

    void kit(UUID u, Kit k) { set(u + ".kit", k.name()); }

    private boolean usable(String id, java.util.List<String> classes) {
        Defs.ItemDef d = id == null ? null : plugin.defs().items.get(id);
        return d != null && d.type().equals("gun") && classes.contains(d.data().getString("class", ""));
    }

    String gun(UUID u, Kit k) {
        String g = y.getString(u + ".gun." + k.name());
        return usable(g, k.guns) ? g : k.gun(plugin.defs());
    }

    String second(UUID u, Kit k) {
        String g = y.getString(u + ".second." + k.name());
        return usable(g, java.util.List.of(k.second)) ? g : "rocket_launcher";
    }

    void choose(UUID u, Kit k, boolean second, String id) { set(u + (second ? ".second." : ".gun.") + k.name(), id); }

    /** 部品を記録どおりに付けた銃 */
    ItemStack build(UUID u, String gun) {
        ItemStack st = plugin.items().create(gun);
        String att = y.getString(u + ".parts." + gun);
        if (att == null) return st;
        Map<String, String> want = Items.parse(att);
        for (String slot : new LinkedHashMap<>(Defs.SLOTS).keySet()) {
            Defs.Attachment a = plugin.defs().attachments.get(want.getOrDefault(slot, ""));
            plugin.items().attach(st, slot, a != null && a.slot().equals(slot) && plugin.defs().fits(gun, a) ? a.id() : null);
        }
        plugin.items().setAmmo(st, plugin.defs().weapon(gun, plugin.items().attachments(st)).mag());
        return st;
    }

    /** 車両の装備「slot=id,…」。いまの設定で積めるものだけ */
    String gear(UUID u, String vehicle) { return plugin.defs().gear(vehicle, y.getString(u + ".gear." + vehicle, "")); }

    /** id が null なら外す */
    void gear(UUID u, String vehicle, String slot, String id) {
        Map<String, String> m = new LinkedHashMap<>(Items.parse(gear(u, vehicle)));
        if (id == null) m.remove(slot); else m.put(slot, id);
        set(u + ".gear." + vehicle, m.isEmpty() ? null : String.join(",", m.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).toList()));
    }

    void parts(UUID u, String gun, String att) { set(u + ".parts." + gun, att); }
}
