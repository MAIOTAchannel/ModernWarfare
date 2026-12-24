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
    private static final class Menu implements InventoryHolder {
        Inventory inv;
        String gun;
        int hand;
        final Map<Integer, String[]> slots = new HashMap<>();       // [取付位置, 部品ID または null]
        @Override public Inventory getInventory() { return inv; }
    }

    private final ModernWarfarePlugin plugin;

    Gunsmith(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    void open(Player p) {
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null || !d.type().equals("gun")) { Items.hud(p, ChatColor.RED + "銃を手に持ってください"); return; }
        plugin.guns().lower(p);
        Menu m = new Menu();
        m.gun = d.id();
        m.hand = p.getInventory().getHeldItemSlot();
        m.inv = Bukkit.createInventory(m, 54, "銃の部品と性能 - " + d.name());
        fill(p, m);
        p.openInventory(m.inv);
    }

    private void fill(Player p, Menu m) {
        m.inv.clear();
        m.slots.clear();
        ItemStack gun = p.getInventory().getItem(m.hand);
        String att = plugin.items().attachments(gun);
        Map<String, String> cur = Items.parse(att);
        List<Stats.Stat> now = Stats.gun(plugin, m.gun, att), base = Stats.gun(plugin, m.gun, "");
        ItemStack show = gun.clone();
        ItemMeta sm = show.getItemMeta();
        List<String> lore = new ArrayList<>(Stats.lines(now, cur.isEmpty() ? null : base));
        if (!cur.isEmpty()) lore.add(ChatColor.DARK_GRAY + "▲▼ は部品なしとの差");
        sm.setLore(lore);
        show.setItemMeta(sm);
        m.inv.setItem(4, show);
        int row = 1;
        for (Map.Entry<String, String> slot : Defs.SLOTS.entrySet()) {
            int at = row++ * 9;
            List<Defs.Attachment> fit = plugin.defs().attachments.values().stream().filter(a -> a.slot().equals(slot.getKey()) && plugin.defs().fits(m.gun, a)).toList();
            ItemStack label = icon(Material.GRAY_STAINED_GLASS_PANE, null, ChatColor.YELLOW + slot.getValue(),
                    List.of(ChatColor.GRAY + (fit.isEmpty() ? "この銃には付けられません" : cur.containsKey(slot.getKey()) ? "クリックで外す" : "なし")));
            m.inv.setItem(at, label);
            m.slots.put(at, new String[]{slot.getKey(), null});
            for (Defs.Attachment a : fit) {
                boolean on = a.id().equals(cur.get(slot.getKey()));
                Map<String, String> with = new HashMap<>(cur);
                with.put(slot.getKey(), a.id());
                List<String> l = new ArrayList<>();
                l.add(ChatColor.GRAY + a.desc());
                if (a.data().contains("zoom")) l.add(ChatColor.GRAY + "倍率 " + Math.round(10 / Math.max(0.1, 1 - a.data().getDouble("zoom")) / 1.5) / 10.0 + "倍相当");
                l.addAll(Stats.lines(Stats.gun(plugin, m.gun, join(with)), now).stream().filter(x -> x.contains("▲") || x.contains("▼")).toList());
                l.add(on ? ChatColor.GREEN + "装着中" : ChatColor.YELLOW + "クリックで装着");
                ItemStack st = icon(Material.PAPER, a.id(), (on ? ChatColor.GREEN : ChatColor.WHITE) + a.name(), l);
                if (on) {
                    ItemMeta im = st.getItemMeta();
                    im.setEnchantmentGlintOverride(true);
                    st.setItemMeta(im);
                }
                m.inv.setItem(++at, st);
                m.slots.put(at, new String[]{slot.getKey(), a.id()});
            }
        }
    }

    private static String join(Map<String, String> m) { return String.join(",", Defs.SLOTS.keySet().stream().filter(m::containsKey).map(k -> k + "=" + m.get(k)).toList()); }

    private ItemStack icon(Material mat, String model, String name, List<String> lore) {
        ItemStack st = new ItemStack(mat);
        ItemMeta m = st.getItemMeta();
        m.setItemName(name);
        m.setLore(lore);
        if (model != null) m.setItemModel(plugin.key(model));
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
        String[] s = m.slots.get(e.getSlot());
        ItemStack gun = p.getInventory().getItem(m.hand);
        Defs.ItemDef d = plugin.items().def(gun);
        if (s == null) return;
        if (d == null || !d.id().equals(m.gun) || p.getInventory().getHeldItemSlot() != m.hand) { p.closeInventory(); return; }
        if (s[1] != null && s[1].equals(Items.parse(plugin.items().attachments(gun)).get(s[0]))) s = new String[]{s[0], null};
        plugin.items().attach(gun, s[0], s[1]);
        p.getInventory().setItem(m.hand, gun);
        if (plugin.game().fighter(p) != null || plugin.game().lobby().holds(p)) plugin.game().loadouts().parts(p.getUniqueId(), m.gun, plugin.items().attachments(gun));
        p.playSound(p, "modernwarfare:gun.reload_in", SoundCategory.PLAYERS, 0.7f, 1.3f);
        fill(p, m);
    }
}
