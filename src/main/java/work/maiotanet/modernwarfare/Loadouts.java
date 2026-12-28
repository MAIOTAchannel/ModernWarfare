package work.maiotanet.modernwarfare;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
        try { y.save(file); } catch (IOException e) { plugin.getLogger().log(Level.WARNING, Lang.t("log.core.loadouts-save"), e); }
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

    /** 拳銃。選んでいなければ軍ごとの標準 */
    String sidearm(UUID u, Side side) {
        String g = y.getString(u + ".sidearm");
        if (usable(g, List.of("pistol"))) return g;
        String d = side == Side.BLUE ? "glock17" : side == Side.RED ? "makarov" : "pistol";
        return plugin.defs().items.containsKey(d) ? d : "pistol";
    }

    void sidearm(UUID u, String id) { set(u + ".sidearm", id); }

    String melee(UUID u) {
        String g = y.getString(u + ".melee");
        Defs.ItemDef d = g == null ? null : plugin.defs().items.get(g);
        return d != null && d.type().equals("melee") ? g : "combat_knife";
    }

    void melee(UUID u, String id) { set(u + ".melee", id); }

    /** 持っていくガジェット「ID 個数」。選んでいない枠は兵科の初期品で、同じ物は重ならない */
    List<String> gadgets(UUID u, Kit k) {
        List<String> all = k.gadgets(), out = new ArrayList<>();
        for (int i = 0; i < k.items.size(); i++) {
            String want = y.getString(u + ".gadget." + k.name() + "." + i), first = k.items.get(i);
            out.add(all.stream().filter(g -> Kit.id(g).equals(want) && !out.contains(g)).findFirst()
                    .orElseGet(() -> !out.contains(first) ? first : all.stream().filter(g -> !out.contains(g)).findFirst().orElse(first)));
        }
        return out;
    }

    void gadget(UUID u, Kit k, int slot, String id) { set(u + ".gadget." + k.name() + "." + slot, id); }

    /** ミニマップで自分の付近を拡大するか */
    boolean near(UUID u) { return y.getBoolean(u + ".near-map", true); }
    void near(UUID u, boolean on) { set(u + ".near-map", on); }

    /** 部品を記録どおりに付けた銃 */
    ItemStack build(UUID u, String gun) {
        ItemStack st = plugin.items().create(gun);
        String att = y.getString(u + ".parts." + gun);
        if (att == null) return st;
        Map<String, String> want = Items.parse(att);
        for (String slot : Defs.SLOTS) {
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
