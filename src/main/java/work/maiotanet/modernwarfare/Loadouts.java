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

    /** 試合の外で装備を選んでいる軍 */
    Roster.Force force(UUID u) { return plugin.content().forces().getOrDefault(y.getString(u + ".force", ""), Roster.MODERN.blue()); }

    /** 前後の軍へ切り替える */
    void turn(UUID u, int step) {
        List<String> l = List.copyOf(plugin.content().forces().keySet());
        set(u + ".force", l.get(Math.floorMod(l.indexOf(force(u).id()) + step, l.size())));
    }

    /** 軍ごとに分けた記録の鍵。現代は分けない */
    private static String key(UUID u, Roster.Force f, String k) { return f.id().isEmpty() ? u + "." + k : u + ".forces." + f.id() + "." + k; }

    private boolean usable(String id, java.util.List<String> classes, Roster.Force f) {
        Defs.ItemDef d = id == null ? null : plugin.defs().items.get(id);
        return d != null && d.type().equals("gun") && f.allows(d) && classes.contains(d.data().getString("class", ""));
    }

    String gun(UUID u, Kit k) { return gun(u, k, force(u)); }

    String gun(UUID u, Kit k, Roster.Force f) {
        String g = y.getString(key(u, f, "gun." + k.name()));
        if (usable(g, k.guns, f)) return g;
        String d = f.first(plugin.defs(), k.guns);
        return d != null ? d : k.gun(plugin.defs());
    }

    String second(UUID u, Kit k) { return second(u, k, force(u)); }

    String second(UUID u, Kit k, Roster.Force f) {
        String g = y.getString(key(u, f, "second." + k.name()));
        if (usable(g, java.util.List.of(k.second), f)) return g;
        String d = f.first(plugin.defs(), java.util.List.of(k.second));
        return d != null ? d : "rocket_launcher";
    }

    void choose(UUID u, Kit k, boolean second, String id, Roster.Force f) { set(key(u, f, (second ? "second." : "gun.") + k.name()), id); }

    /** 拳銃。選んでいなければ軍ごとの標準 */
    String sidearm(UUID u, Side side) { return sidearm(u, side, force(u)); }

    String sidearm(UUID u, Side side, Roster.Force f) {
        String g = y.getString(key(u, f, "sidearm"));
        if (usable(g, List.of("pistol"), f)) return g;
        String own = f.first(plugin.defs(), List.of("pistol"));
        if (own != null) return own;
        String d = side == Side.BLUE ? "glock17" : side == Side.RED ? "makarov" : "pistol";
        return plugin.defs().items.containsKey(d) ? d : "pistol";
    }

    void sidearm(UUID u, String id, Roster.Force f) { set(key(u, f, "sidearm"), id); }

    String melee(UUID u) { return melee(u, force(u)); }

    String melee(UUID u, Roster.Force f) {
        String g = y.getString(key(u, f, "melee"));
        Defs.ItemDef d = g == null ? null : plugin.defs().items.get(g);
        if (d != null && d.type().equals("melee") && f.allows(d)) return g;
        return f.arms().stream().filter(a -> plugin.defs().items.containsKey(a) && plugin.defs().items.get(a).type().equals("melee")).findFirst().orElse("combat_knife");
    }

    void melee(UUID u, String id, Roster.Force f) { set(key(u, f, "melee"), id); }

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
