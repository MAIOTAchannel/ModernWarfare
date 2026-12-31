package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** /mw コマンドと兵器庫メニュー */
public final class Armory implements Listener, TabExecutor {
    private static final Map<String, String> CATS = new LinkedHashMap<>();
    static {
        CATS.put("guns", "assault_rifle");
        CATS.put("explosives", "frag_grenade");
        CATS.put("supply", "ammo_crate");
        CATS.put("gear", "plate_carrier");
        CATS.put("ground", "tank");
        CATS.put("air", "attack_heli");
        CATS.put("emplacement", "field_gun");
        CATS.put("nextgen", "robot_dog");
    }

    private static final class Menu implements InventoryHolder {
        Inventory inv;
        String cat, cls;
        final Map<Integer, String> slots = new LinkedHashMap<>();
        @Override public Inventory getInventory() { return inv; }
    }

    /** 分類の代表の品 */
    static final Map<String, String> CLASSES = new LinkedHashMap<>();
    static {
        CLASSES.put("assault", "assault_rifle");
        CLASSES.put("battle", "battle_rifle");
        CLASSES.put("marksman", "marksman_rifle");
        CLASSES.put("sniper", "sniper_rifle");
        CLASSES.put("smg", "smg");
        CLASSES.put("lmg", "light_mg");
        CLASSES.put("shotgun", "shotgun");
        CLASSES.put("pistol", "pistol");
        CLASSES.put("launcher", "rocket_launcher");
        CLASSES.put("tank", "tank");
        CLASSES.put("ifv", "ifv");
        CLASSES.put("apc", "armored_car");
        CLASSES.put("recon", "mobile_gun");
        CLASSES.put("aa", "aa_missile_vehicle");
        CLASSES.put("artillery", "mlrs");
        CLASSES.put("light", "utility_vehicle");
        CLASSES.put("truck", "truck");
        CLASSES.put("fighter", "fighter");
        CLASSES.put("attacker", "attack_aircraft");
        CLASSES.put("bomber", "ac130");
        CLASSES.put("heli", "attack_heli");
        CLASSES.put("drone", "strike_drone");
    }

    static String className(String c) { return Lang.or("class." + c, c); }

    private final ModernWarfarePlugin plugin;

    Armory(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    void open(Player p, String cat, String wish) { open(p, cat, wish, 0); }

    private void open(Player p, String cat, String wish, int page) {
        Menu m = new Menu();
        List<String> tabs = CLASSES.keySet().stream().filter(c -> plugin.defs().items.values().stream().anyMatch(d -> d.category().equals(cat) && c.equals(d.data().getString("class")))).toList();
        if (tabs.size() < 2) tabs = List.of();
        m.cat = cat;
        m.cls = tabs.isEmpty() ? null : tabs.contains(wish) ? wish : tabs.getFirst();
        m.inv = Bukkit.createInventory(m, 54, Chart.menu(Lang.t("armory.title", Lang.t("category." + cat))));
        int i = 0;
        for (Map.Entry<String, String> c : CATS.entrySet()) {
            ItemStack st = plugin.items().create(c.getValue());
            if (st == null) { i++; continue; }
            ItemMeta im = st.getItemMeta();
            im.setItemName((c.getKey().equals(cat) ? ChatColor.GREEN + "▶ " : ChatColor.WHITE) + Lang.t("category." + c.getKey()));
            im.setLore(null);
            if (c.getKey().equals(cat)) im.setEnchantmentGlintOverride(true);
            st.setItemMeta(im);
            m.slots.put(i, "#" + c.getKey());
            m.inv.setItem(i++, st);
        }
        for (int k = 0; k < Math.min(9, tabs.size()); k++) {
            String c = tabs.get(k);
            ItemStack st = plugin.items().create(CLASSES.get(c));
            if (st == null) st = new ItemStack(Material.PAPER);
            ItemMeta im = st.getItemMeta();
            im.setItemName((c.equals(m.cls) ? ChatColor.GREEN + "▶ " : ChatColor.WHITE) + className(c));
            im.setLore(null);
            if (c.equals(m.cls)) im.setEnchantmentGlintOverride(true);
            st.setItemMeta(im);
            m.slots.put(9 + k, "@" + c);
            m.inv.setItem(9 + k, st);
        }
        boolean free = free(p);
        Defs.ItemDef held = plugin.items().held(p);
        List<Stats.Stat> base = held != null && held.type().equals("gun") ? Stats.gun(plugin, held.id(), plugin.items().attachments(p.getInventory().getItemInMainHand())) : null;
        int s = tabs.isEmpty() ? 9 : 18;
        List<Defs.ItemDef> all = plugin.defs().items.values().stream().filter(d -> d.category().equals(cat) && (m.cls == null || m.cls.equals(d.data().getString("class", CLASSES.keySet().iterator().next())))).toList();
        if (all.size() > 54 - s) {                  // 入り切らないときは、最下段を頁送りに使う
            int per = 45 - s, last = (all.size() - 1) / per, now = Math.max(0, Math.min(last, page));
            if (now > 0) turn(m, 45, Lang.t("common.prev"), now - 1, last);
            if (now < last) turn(m, 53, Lang.t("common.next"), now + 1, last);
            all = all.subList(now * per, Math.min(all.size(), (now + 1) * per));
        }
        for (Defs.ItemDef d : all) {
            ItemStack st = plugin.items().create(d.id());
            st.setAmount(Math.min(d.amount(), st.getMaxStackSize()));
            ItemMeta im = st.getItemMeta();
            List<String> lore = new ArrayList<>(im.getLore() == null ? List.of() : im.getLore());
            if (d.type().equals("gun") && base != null && !held.id().equals(d.id())) {
                lore.removeIf(x -> x.contains("|||"));
                lore.addAll(d.desc().isEmpty() ? 0 : 1, Stats.lines(Stats.gun(plugin, d.id(), ""), base));
                lore.add(ChatColor.DARK_GRAY + Lang.t("armory.diff-held", held.name()));
            }
            lore.add("");
            if (free) lore.add(ChatColor.GREEN + Lang.t("armory.take"));
            else {
                lore.add(ChatColor.WHITE + Lang.t("armory.materials"));
                d.cost().forEach((k, n) -> lore.add((p.getInventory().containsAtLeast(new ItemStack(k), n) ? ChatColor.GREEN : ChatColor.RED) + Lang.t("armory.material-line", materialName(k), n)));
                lore.add(ChatColor.YELLOW + Lang.t("armory.craft"));
            }
            if (d.type().equals("vehicle")) {
                lore.add(ChatColor.AQUA + Lang.t("armory.summon"));
                if (plugin.defs().vehicles.get(d.id()).drive() != Defs.Drive.DOG) lore.add(ChatColor.AQUA + Lang.t("garage.right-click"));
            }
            im.setLore(lore);
            st.setItemMeta(im);
            m.slots.put(s, d.id());
            m.inv.setItem(s++, st);
        }
        p.openInventory(m.inv);
    }

    private static void turn(Menu m, int slot, String name, int to, int last) {
        ItemStack st = new ItemStack(Material.ARROW);
        ItemMeta im = st.getItemMeta();
        im.setItemName(ChatColor.WHITE + name);
        im.setLore(List.of(ChatColor.GRAY + Lang.t("armory.page", to + 1, last + 1)));
        st.setItemMeta(im);
        m.slots.put(slot, "%" + to);
        m.inv.setItem(slot, st);
    }

    private static String materialName(Material m) {
        return Lang.or("material." + m.name().toLowerCase(Locale.ROOT), m.name().toLowerCase());
    }

    private boolean free(Player p) { return p.hasPermission("modernwarfare.free") || Items.infinite(p) || plugin.game().lobby().holds(p); }

    @EventHandler
    public void onDrag(InventoryDragEvent e) { if (e.getInventory().getHolder() instanceof Menu) e.setCancelled(true); }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != m.inv) return;
        String id = m.slots.get(e.getSlot());
        if (id == null) return;
        if (id.startsWith("#")) { open(p, id.substring(1), null); return; }
        if (id.startsWith("%")) { open(p, m.cat, m.cls, Integer.parseInt(id.substring(1))); return; }
        if (id.startsWith("@")) { open(p, m.cat, id.substring(1)); return; }
        Defs.ItemDef d = plugin.defs().items.get(id);
        if (d == null) return;
        if (e.isRightClick() && !e.isShiftClick() && d.type().equals("vehicle") && plugin.defs().vehicles.get(id).drive() != Defs.Drive.DOG) {
            Bukkit.getScheduler().runTask(plugin, () -> Lang.as(p, () -> plugin.game().menu().outfit(p, id, null)));
            return;
        }
        if (!free(p)) {
            for (Map.Entry<Material, Integer> c : d.cost().entrySet()) {
                if (!p.getInventory().containsAtLeast(new ItemStack(c.getKey()), c.getValue())) {
                    p.sendMessage(ChatColor.RED + Lang.t("armory.short", materialName(c.getKey()), c.getValue()));
                    p.playSound(p, "entity.villager.no", SoundCategory.PLAYERS, 0.6f, 1);
                    return;
                }
            }
        }
        if (e.isShiftClick() && d.type().equals("vehicle")) {
            if (!plugin.vehicles().summon(p, d)) return;
            pay(p, d);
            p.closeInventory();
            return;
        }
        pay(p, d);
        ItemStack st = plugin.items().create(id);
        st.setAmount(d.amount());
        Items.giveOrDrop(p, st);
        p.playSound(p, "block.smithing_table.use", SoundCategory.PLAYERS, 0.6f, 1.2f);
    }

    private void pay(Player p, Defs.ItemDef d) { if (!free(p)) d.cost().forEach((k, n) -> p.getInventory().removeItem(new ItemStack(k, n))); }

    // ------------------------------------------------------------ コマンド
    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        return Lang.as(s instanceof Player p ? p : null, () -> command(s, a));
    }

    private boolean command(CommandSender s, String[] a) {
        String sub = a.length == 0 ? "menu" : a[0].toLowerCase();
        boolean admin = s.hasPermission("modernwarfare.admin");
        switch (sub) {
            case "menu" -> {
                if (!(s instanceof Player p)) return msg(s, Lang.t("common.in-game-only"));
                if (!p.hasPermission("modernwarfare.menu")) return msg(s, Lang.t("common.no-permission"));
                if (plugin.game().fighter(p) instanceof Trooper t && t.entered) {          // 対戦中は、権限のある人だけが車両を受け取れる
                    if (!p.hasPermission("modernwarfare.menu.match")) return msg(s, Lang.t("command.menu-in-match"));
                    plugin.game().menu().motorpool(p);
                    return true;
                }
                open(p, "guns", null);
            }
            case "play", "join", "leave", "squad", "s", "lobby", "prone", "radio", "r", "map" -> {
                if (!(s instanceof Player p)) return msg(s, Lang.t("common.in-game-only"));
                if (!p.hasPermission("modernwarfare.play")) return msg(s, Lang.t("common.no-permission"));
                switch (sub) {
                    case "join" -> plugin.game().join(p, a.length > 1 && a[1].equalsIgnoreCase("blue") ? Side.BLUE : a.length > 1 && a[1].equalsIgnoreCase("red") ? Side.RED : null);
                    case "leave" -> { if (!plugin.game().leave(p) && !plugin.game().lobby().leave(p)) return msg(s, Lang.t("command.not-in-match-or-lobby")); }
                    case "lobby" -> { if (plugin.game().fighter(p) != null) return msg(s, Lang.t("command.lobby-in-match")); if (!plugin.game().lobby().enter(p)) return msg(s, Lang.t("command.lobby-failed")); }
                    case "prone" -> plugin.stance().toggle(p);
                    case "map" -> plugin.game().menu().zoomMap(p);
                    case "radio", "r" -> {
                        if (!(plugin.game().fighter(p) instanceof Trooper t) || !t.entered) return msg(s, Lang.t("command.not-joined"));
                        Radio.Call call = a.length > 1 ? Radio.find(a[1]) : null;
                        if (a.length > 1 && call == null) return msg(s, Lang.t("command.radio-calls", String.join(" ", Stream.of(Radio.Call.values()).map(x -> x.name().toLowerCase()).toList())));
                        if (call == null) plugin.game().menu().radio(p); else Radio.send(plugin, plugin.game().match(), t, call);
                    }
                    case "squad" -> { if (plugin.game().fighter(p) == null) plugin.game().menu().party(p); else plugin.game().menu().squads(p); }
                    case "s" -> plugin.game().chat(p, String.join(" ", java.util.Arrays.copyOfRange(a, 1, a.length)));
                    default -> plugin.game().menu().main(p);
                }
            }
            case "stop" -> {
                if (!admin) return msg(s, Lang.t("common.no-permission"));
                if (plugin.game().match() == null) return msg(s, Lang.t("command.no-match"));
                plugin.game().close();
                return msg(s, Lang.t("command.match-stopped"));
            }
            case "newyear" -> {
                if (!admin) return msg(s, Lang.t("common.no-permission"));
                plugin.newYear().start();
                return msg(s, Lang.t("command.new-year"));
            }
            case "gun" -> {
                if (!(s instanceof Player p)) return msg(s, Lang.t("common.in-game-only"));
                if (!p.hasPermission("modernwarfare.use")) return msg(s, Lang.t("common.no-permission"));
                plugin.gunsmith().open(p);
            }
            case "garage" -> {
                if (!(s instanceof Player p)) return msg(s, Lang.t("common.in-game-only"));
                if (!p.hasPermission("modernwarfare.use")) return msg(s, Lang.t("common.no-permission"));
                Vehicle v = plugin.vehicles().controlling(p);
                String want = a.length > 1 ? a[1] : v == null ? null : v.def().id();
                if (want != null && !plugin.defs().vehicles.containsKey(want)) return msg(s, Lang.t("garage.unknown", want));
                if (want == null) plugin.game().menu().garage(p, null); else plugin.game().menu().outfit(p, want, null);
            }
            case "pack" -> {
                if (!(s instanceof Player p)) return msg(s, Lang.t("common.in-game-only"));
                if (!plugin.packServer().send(p)) return msg(s, Lang.t("command.pack-disabled"));
            }
            case "lang" -> plugin.languages().command(s, a);
            case "update" -> {
                if (!admin) return msg(s, Lang.t("common.no-permission"));
                plugin.upgrade().command(s, a.length > 1 ? a[1].toLowerCase() : "");
            }
            case "give", "spawn", "list", "clear", "reload" -> {
                if (!admin) return msg(s, Lang.t("common.no-permission"));
                return admin(s, sub, a);
            }
            default -> { return false; }
        }
        return true;
    }

    private boolean admin(CommandSender s, String sub, String[] a) {
        switch (sub) {
            case "give" -> {
                if (a.length < 2) return msg(s, Lang.t("command.give-usage"));
                Player t = a.length > 2 ? Bukkit.getPlayerExact(a[2]) : s instanceof Player p ? p : null;
                if (t == null) return msg(s, Lang.t("command.player-not-found"));
                if (!plugin.defs().items.containsKey(a[1])) return msg(s, Lang.t("command.unknown-id", a[1]));
                int n = a.length > 3 ? number(a[3]) : 1;
                if (n < 1 || n > 999) return msg(s, Lang.t("command.bad-amount"));
                int left = n;
                Lang.as(t, () -> {
                    for (int rest = left; rest > 0; ) {
                        ItemStack st = plugin.items().create(a[1]);
                        st.setAmount(Math.min(rest, st.getMaxStackSize()));
                        rest -= st.getAmount();
                        Items.giveOrDrop(t, st);
                    }
                });
                return msg(s, Lang.t("command.given", t.getName(), plugin.defs().items.get(a[1]).name()));
            }
            case "spawn" -> {
                if (a.length < 2 || !plugin.defs().vehicles.containsKey(a[1])) return msg(s, Lang.t("command.spawn-usage"));
                Location l;
                if (a.length >= 6) {
                    if (Bukkit.getWorld(a[2]) == null) return msg(s, Lang.t("command.no-world", a[2]));
                    try {
                        l = new Location(Bukkit.getWorld(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4]), Double.parseDouble(a[5]), a.length > 6 ? Float.parseFloat(a[6]) : 0, 0);
                    } catch (NumberFormatException e) { return msg(s, Lang.t("command.bad-coords")); }
                } else if (s instanceof Player p) {
                    Vector f = p.getLocation().getDirection().setY(0);
                    if (f.lengthSquared() < 1e-6) f = new Vector(0, 0, 1);
                    l = p.getLocation().add(f.normalize().multiply(plugin.defs().vehicles.get(a[1]).len() / 2 + 2));
                    l.setPitch(0);
                    if (!plugin.game().lobby().allows(p, l, plugin.defs().vehicles.get(a[1]))) return true;
                } else return msg(s, Lang.t("command.need-coords"));
                Player o = s instanceof Player p ? p : null;
                if (plugin.defs().vehicles.get(a[1]).drive() == Defs.Drive.DOG) plugin.dogs().create(l, o, null);
                else plugin.vehicles().create(a[1], l, o == null ? null : o.getUniqueId(), null);
                return msg(s, Lang.t("command.spawned", plugin.defs().vehicles.get(a[1]).name()));
            }
            case "list" -> {
                for (Vehicle v : plugin.vehicles().all()) {
                    Location l = v.location();
                    s.sendMessage(ChatColor.GRAY + Lang.t("command.list-line", v.def().name(), l.getWorld() == null ? "?" : l.getWorld().getName(), l.getBlockX(), l.getBlockY(), l.getBlockZ(), Math.round(v.health())));
                }
                return msg(s, Lang.t("command.list-total", plugin.vehicles().size(), plugin.dogs().count()));
            }
            case "clear" -> {
                if (a.length < 2 || !a[1].equals("confirm")) return msg(s, Lang.t("command.clear-confirm"));
                return msg(s, Lang.t("command.cleared", plugin.vehicles().clear(), plugin.dogs().clear(), plugin.throwables().clearMines()));
            }
            default -> {
                plugin.reloadAll();
                return msg(s, Lang.t("command.reloaded"));
            }
        }
    }

    private static int number(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return -1; }
    }

    static boolean msg(CommandSender s, String m) {
        s.sendMessage(ChatColor.GREEN + "[MW] " + ChatColor.RESET + m);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        boolean admin = s.hasPermission("modernwarfare.admin");
        Stream<String> o = switch (a.length) {
            case 1 -> admin ? Stream.of("menu", "play", "join", "leave", "lobby", "squad", "radio", "prone", "map", "gun", "garage", "stop", "pack", "give", "spawn", "list", "clear", "reload", "update", "newyear", "lang") : Stream.of("menu", "play", "join", "leave", "lobby", "squad", "radio", "prone", "map", "gun", "garage", "pack", "lang");
            case 2 -> a[0].equals("lang") ? Stream.concat(Stream.concat(Lang.available().stream(), Stream.of("auto")), admin ? Stream.of("export") : Stream.empty()) : a[0].equals("garage") ? plugin.defs().vehicles.keySet().stream() : a[0].equals("join") ? Stream.of("blue", "red") : !admin ? Stream.empty() : a[0].equals("update") ? Stream.of("keep", "reset", "skip") : a[0].equals("give") ? plugin.defs().items.keySet().stream() : a[0].equals("spawn") ? plugin.defs().vehicles.keySet().stream() : Stream.empty();
            case 3 -> admin && a[0].equals("lang") && a[1].equals("export") ? Lang.available().stream() : admin && a[0].equals("give") ? Bukkit.getOnlinePlayers().stream().map(Player::getName) : Stream.empty();
            default -> Stream.empty();
        };
        String pre = a[a.length - 1].toLowerCase();
        return o.filter(x -> x.toLowerCase().startsWith(pre)).toList();
    }
}
