package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 手に持った銃の性能表示と部品の付け替え */
public final class Gunsmith implements Listener {
    /** 1画面に並べる部品の数(2〜5段目)。6段目は頁送り */
    private static final int PAGE = 36;

    private static final class Menu implements InventoryHolder {
        Inventory inv;
        String gun, slot;                       // slot=開いている取付位置
        int hand, page;                         // hand=-1 なら手の銃ではなく、装備の記録を直す
        Runnable back;
        final Map<Integer, Runnable> act = new HashMap<>();
        @Override public Inventory getInventory() { return inv; }
    }

    private final ModernWarfarePlugin plugin;

    Gunsmith(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    void open(Player p) {
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null || !d.type().equals("gun")) { Items.hud(p, ChatColor.RED + Lang.t("gunsmith.hold-gun")); return; }
        plugin.guns().lower(p);
        Menu m = new Menu();
        m.gun = d.id();
        m.slot = Defs.SLOTS.stream().filter(k -> !fit(d.id(), k).isEmpty()).findFirst().orElse("optic");
        m.hand = p.getInventory().getHeldItemSlot();
        m.inv = Bukkit.createInventory(m, 54, Chart.menu(Lang.t("gunsmith.title", d.name())));
        fill(p, m);
        p.openInventory(m.inv);
    }

    /** 装備の画面から開く。持っていない銃の部品も、次に受け取る分として記録する */
    void open(Player p, String gun, Runnable back) {
        Defs.ItemDef d = plugin.defs().items.get(gun);
        if (d == null || !d.type().equals("gun")) return;
        Menu m = new Menu();
        m.gun = gun;
        m.slot = Defs.SLOTS.stream().filter(k -> !fit(gun, k).isEmpty()).findFirst().orElse("optic");
        m.hand = -1;
        m.back = back;
        m.inv = Bukkit.createInventory(m, 54, Chart.menu(Lang.t("gunsmith.title", d.name())));
        fill(p, m);
        p.openInventory(m.inv);
    }

    private ItemStack gun(Player p, Menu m) { return m.hand < 0 ? plugin.game().loadouts().build(p.getUniqueId(), m.gun) : p.getInventory().getItem(m.hand); }

    private List<Defs.Attachment> fit(String gun, String slot) {
        return plugin.defs().attachments.values().stream().filter(a -> a.slot().equals(slot) && plugin.defs().fits(gun, a)).toList();
    }

    /** 上段=銃の性能と取付位置、2〜5段目=その位置に付く部品、下段=頁送り */
    private void fill(Player p, Menu m) {
        m.inv.clear();
        m.act.clear();
        ItemStack gun = gun(p, m);
        String att = plugin.items().attachments(gun);
        Map<String, String> cur = Items.parse(att);
        List<Stats.Stat> now = Stats.gun(plugin, m.gun, att), base = Stats.gun(plugin, m.gun, "");
        ItemStack show = gun.clone();
        ItemMeta sm = show.getItemMeta();
        List<String> lore = new ArrayList<>(Stats.lines(now, cur.isEmpty() ? null : base));
        if (!cur.isEmpty()) lore.add(ChatColor.DARK_GRAY + Lang.t("gunsmith.diff-bare"));
        sm.setLore(lore);
        show.setItemMeta(sm);
        m.inv.setItem(0, show);
        int at = 2;
        for (String slot : Defs.SLOTS) {
            Defs.Attachment on = plugin.defs().attachments.get(cur.getOrDefault(slot, ""));
            int n = fit(m.gun, slot).size();
            boolean open = slot.equals(m.slot);
            ItemStack tab = icon(on != null ? Material.PAPER : n == 0 ? Material.GRAY_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE, on == null ? null : on.id(), (open ? ChatColor.GREEN + "▶ " : ChatColor.YELLOW) + Defs.slot(slot),
                    List.of(ChatColor.GRAY + (n == 0 ? Lang.t("gunsmith.cannot-fit") : on == null ? Lang.t("common.none") : Lang.t("gunsmith.fitted", on.name())), ChatColor.DARK_GRAY + Lang.t("gunsmith.choices", n)));
            if (open) glint(tab);
            m.inv.setItem(at, tab);
            if (n > 0) m.act.put(at, () -> { m.slot = slot; m.page = 0; fill(p, m); });
            at++;
        }
        if (cur.containsKey(m.slot)) {
            m.inv.setItem(8, icon(Material.BARRIER, null, ChatColor.RED + Lang.t("gunsmith.remove", Defs.slot(m.slot)), List.of()));
            m.act.put(8, () -> put(p, m, null));
        }
        List<Defs.Attachment> all = fit(m.gun, m.slot);
        for (int i = 0; i < PAGE && m.page * PAGE + i < all.size(); i++) {
            Defs.Attachment a = all.get(m.page * PAGE + i);
            boolean on = a.id().equals(cur.get(m.slot));
            Map<String, String> with = new HashMap<>(cur);
            with.put(m.slot, a.id());
            List<String> l = new ArrayList<>();
            l.add(ChatColor.GRAY + a.desc());
            if (a.data().contains("zoom")) l.add(ChatColor.GRAY + Lang.t("gunsmith.zoom", Math.round(10 / Math.max(0.1, 1 - a.data().getDouble("zoom")) / 1.5) / 10.0));
            l.addAll(Stats.lines(Stats.gun(plugin, m.gun, join(with)), now).stream().filter(x -> x.contains("▲") || x.contains("▼")).toList());
            l.add(on ? ChatColor.GREEN + Lang.t("gunsmith.click-remove") : ChatColor.YELLOW + Lang.t("gunsmith.click-fit"));
            ItemStack st = icon(Material.PAPER, a.id(), (on ? ChatColor.GREEN : ChatColor.WHITE) + a.name(), l);
            if (on) glint(st);
            m.inv.setItem(9 + i, st);
            m.act.put(9 + i, () -> put(p, m, on ? null : a.id()));
        }
        int pages = Math.max(1, (all.size() + PAGE - 1) / PAGE);
        if (m.page > 0) page(p, m, 45, Lang.t("common.prev"), -1);
        if (m.page + 1 < pages) page(p, m, 53, Lang.t("common.next"), 1);
        if (m.back != null) { m.inv.setItem(48, icon(Material.BARRIER, null, ChatColor.WHITE + Lang.t("common.back"), List.of())); m.act.put(48, m.back); }
        if (pages > 1) m.inv.setItem(49, icon(Material.PAPER, null, ChatColor.WHITE + "" + (m.page + 1) + " / " + pages, List.of()));
    }

    private void page(Player p, Menu m, int slot, String name, int step) {
        m.inv.setItem(slot, icon(Material.ARROW, null, ChatColor.WHITE + name, List.of()));
        m.act.put(slot, () -> { m.page += step; fill(p, m); });
    }

    private static void glint(ItemStack st) {
        ItemMeta im = st.getItemMeta();
        im.setEnchantmentGlintOverride(true);
        st.setItemMeta(im);
    }

    /** 開いている取付位置へ部品を付ける。null なら外す */
    private void put(Player p, Menu m, String id) {
        ItemStack gun = gun(p, m);
        plugin.items().attach(gun, m.slot, id);
        if (m.hand >= 0) p.getInventory().setItem(m.hand, gun);
        if (m.hand < 0 || plugin.game().fighter(p) != null || plugin.game().lobby().holds(p)) plugin.game().loadouts().parts(p.getUniqueId(), m.gun, plugin.items().attachments(gun));
        p.playSound(p, "modernwarfare:gun.reload_in", SoundCategory.PLAYERS, 0.7f, 1.3f);
        fill(p, m);
    }

    private static String join(Map<String, String> m) { return String.join(",", Defs.SLOTS.stream().filter(m::containsKey).map(k -> k + "=" + m.get(k)).toList()); }

    private ItemStack icon(Material mat, String model, String name, List<String> lore) {
        ItemStack st = new ItemStack(mat);
        ItemMeta m = st.getItemMeta();
        m.setItemName(name);
        m.setLore(lore);
        if (model != null) m.setItemModel(plugin.defs().look(model));
        st.setItemMeta(m);
        return st;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) { if (e.getInventory().getHolder() instanceof Menu) e.setCancelled(true); }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != m.inv) return;
        Runnable r = m.act.get(e.getSlot());
        if (r == null) return;
        if (m.hand < 0) { Lang.as(p, r); return; }
        Defs.ItemDef d = plugin.items().def(p.getInventory().getItem(m.hand));
        if (d == null || !d.id().equals(m.gun) || p.getInventory().getHeldItemSlot() != m.hand) { p.closeInventory(); return; }
        r.run();
    }
}
