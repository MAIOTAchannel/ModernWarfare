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
import java.util.Map;
import java.util.stream.Stream;

/** /mw コマンドと兵器庫メニュー */
public final class Armory implements Listener, TabExecutor {
    private static final Map<String, String[]> CATS = new LinkedHashMap<>();
    static {
        CATS.put("guns", new String[]{"個人火器", "assault_rifle"});
        CATS.put("explosives", new String[]{"投擲物・爆薬", "frag_grenade"});
        CATS.put("supply", new String[]{"弾薬・道具", "ammo_crate"});
        CATS.put("gear", new String[]{"装備", "plate_carrier"});
        CATS.put("ground", new String[]{"地上車両", "tank"});
        CATS.put("air", new String[]{"航空機", "attack_heli"});
        CATS.put("emplacement", new String[]{"固定兵器", "field_gun"});
        CATS.put("nextgen", new String[]{"次世代兵器", "robot_dog"});
    }

    private static final class Menu implements InventoryHolder {
        Inventory inv;
        String cat, cls;
        final Map<Integer, String> slots = new LinkedHashMap<>();
        @Override public Inventory getInventory() { return inv; }
    }

    /** 分類の表示名と代表の品 */
    static final Map<String, String[]> CLASSES = new LinkedHashMap<>();
    static {
        CLASSES.put("assault", new String[]{"アサルトライフル", "assault_rifle"});
        CLASSES.put("battle", new String[]{"バトルライフル", "battle_rifle"});
        CLASSES.put("marksman", new String[]{"マークスマンライフル", "marksman_rifle"});
        CLASSES.put("sniper", new String[]{"狙撃銃", "sniper_rifle"});
        CLASSES.put("smg", new String[]{"サブマシンガン・PDW", "smg"});
        CLASSES.put("lmg", new String[]{"軽機関銃", "light_mg"});
        CLASSES.put("shotgun", new String[]{"散弾銃", "shotgun"});
        CLASSES.put("pistol", new String[]{"拳銃", "pistol"});
        CLASSES.put("launcher", new String[]{"発射器・特殊", "rocket_launcher"});
        CLASSES.put("tank", new String[]{"戦車", "tank"});
        CLASSES.put("ifv", new String[]{"歩兵戦闘車", "ifv"});
        CLASSES.put("apc", new String[]{"装甲兵員輸送車", "armored_car"});
        CLASSES.put("recon", new String[]{"機動戦闘・偵察", "mobile_gun"});
        CLASSES.put("aa", new String[]{"対空車両", "aa_missile_vehicle"});
        CLASSES.put("artillery", new String[]{"砲兵", "mlrs"});
        CLASSES.put("light", new String[]{"軽車両", "utility_vehicle"});
        CLASSES.put("truck", new String[]{"輸送車両", "truck"});
        CLASSES.put("fighter", new String[]{"戦闘機", "fighter"});
        CLASSES.put("attacker", new String[]{"攻撃機", "attack_aircraft"});
        CLASSES.put("bomber", new String[]{"爆撃機・ガンシップ", "ac130"});
        CLASSES.put("heli", new String[]{"ヘリコプター", "attack_heli"});
        CLASSES.put("drone", new String[]{"無人機", "strike_drone"});
    }

    private final ModernWarfarePlugin plugin;

    Armory(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    void open(Player p, String cat, String wish) { open(p, cat, wish, 0); }

    private void open(Player p, String cat, String wish, int page) {
        Menu m = new Menu();
        List<String> tabs = CLASSES.keySet().stream().filter(c -> plugin.defs().items.values().stream().anyMatch(d -> d.category().equals(cat) && c.equals(d.data().getString("class")))).toList();
        if (tabs.size() < 2) tabs = List.of();
        m.cat = cat;
        m.cls = tabs.isEmpty() ? null : tabs.contains(wish) ? wish : tabs.getFirst();
        m.inv = Bukkit.createInventory(m, 54, "兵器庫 - " + CATS.get(cat)[0]);
        int i = 0;
        for (Map.Entry<String, String[]> c : CATS.entrySet()) {
            ItemStack st = plugin.items().create(c.getValue()[1]);
            if (st == null) { i++; continue; }
            ItemMeta im = st.getItemMeta();
            im.setItemName((c.getKey().equals(cat) ? ChatColor.GREEN + "▶ " : ChatColor.WHITE) + c.getValue()[0]);
            im.setLore(null);
            if (c.getKey().equals(cat)) im.setEnchantmentGlintOverride(true);
            st.setItemMeta(im);
            m.slots.put(i, "#" + c.getKey());
            m.inv.setItem(i++, st);
        }
        for (int k = 0; k < Math.min(9, tabs.size()); k++) {
            String c = tabs.get(k);
            String[] n = CLASSES.get(c);
            ItemStack st = plugin.items().create(n[1]);
            if (st == null) st = new ItemStack(Material.PAPER);
            ItemMeta im = st.getItemMeta();
            im.setItemName((c.equals(m.cls) ? ChatColor.GREEN + "▶ " : ChatColor.WHITE) + n[0]);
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
            if (now > 0) turn(m, 45, "前へ", now - 1, last);
            if (now < last) turn(m, 53, "次へ", now + 1, last);
            all = all.subList(now * per, Math.min(all.size(), (now + 1) * per));
        }
        for (Defs.ItemDef d : all) {
            ItemStack st = plugin.items().create(d.id());
            st.setAmount(Math.min(d.amount(), st.getMaxStackSize()));
            ItemMeta im = st.getItemMeta();
            List<String> lore = new ArrayList<>(im.getLore() == null ? List.of() : im.getLore());
            if (d.type().equals("gun") && base != null && !held.id().equals(d.id())) {
                lore.removeIf(x -> x.contains("|||"));
                lore.addAll(d.data().getString("desc", "").isEmpty() ? 0 : 1, Stats.lines(Stats.gun(plugin, d.id(), ""), base));
                lore.add(ChatColor.DARK_GRAY + "▲▼ は手に持っている " + held.name() + " との差");
            }
            lore.add("");
            if (free) lore.add(ChatColor.GREEN + "クリックで受け取る");
            else {
                lore.add(ChatColor.WHITE + "必要な素材:");
                d.cost().forEach((k, n) -> lore.add((p.getInventory().containsAtLeast(new ItemStack(k), n) ? ChatColor.GREEN : ChatColor.RED) + "・" + materialName(k) + " ×" + n));
                lore.add(ChatColor.YELLOW + "クリックで製造");
            }
            if (d.type().equals("vehicle")) {
                lore.add(ChatColor.AQUA + "Shift+クリックで目の前に出す");
                if (plugin.defs().vehicles.get(d.id()).drive() != Defs.Drive.DOG) lore.add(ChatColor.AQUA + "右クリックで装備を選ぶ");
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
        im.setLore(List.of(ChatColor.GRAY + "" + (to + 1) + " / " + (last + 1) + " 頁"));
        st.setItemMeta(im);
        m.slots.put(slot, "%" + to);
        m.inv.setItem(slot, st);
    }

    private static String materialName(Material m) {
        return switch (m) {
            case IRON_INGOT -> "鉄インゴット";
            case IRON_BLOCK -> "鉄ブロック";
            case DIAMOND -> "ダイヤモンド";
            case REDSTONE -> "レッドストーン";
            case REDSTONE_BLOCK -> "レッドストーンブロック";
            case GUNPOWDER -> "火薬";
            case GLASS -> "ガラス";
            case TNT -> "TNT";
            case STRING -> "糸";
            case LEATHER -> "革";
            case COAL -> "石炭";
            case STICK -> "棒";
            case OAK_PLANKS -> "オークの板材";
            case COPPER_INGOT -> "銅インゴット";
            case GLOWSTONE_DUST -> "グロウストーンダスト";
            case BLAZE_POWDER -> "ブレイズパウダー";
            case WHITE_WOOL -> "白色の羊毛";
            case GOLDEN_APPLE -> "金のリンゴ";
            default -> m.name().toLowerCase();
        };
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
            Bukkit.getScheduler().runTask(plugin, () -> plugin.game().menu().outfit(p, id, null));
            return;
        }
        if (!free(p)) {
            for (Map.Entry<Material, Integer> c : d.cost().entrySet()) {
                if (!p.getInventory().containsAtLeast(new ItemStack(c.getKey()), c.getValue())) {
                    p.sendMessage(ChatColor.RED + "素材が足りません: " + materialName(c.getKey()) + " ×" + c.getValue());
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
        String sub = a.length == 0 ? "menu" : a[0].toLowerCase();
        boolean admin = s.hasPermission("modernwarfare.admin");
        switch (sub) {
            case "menu" -> {
                if (!(s instanceof Player p)) return msg(s, "ゲーム内で使ってください");
                if (!p.hasPermission("modernwarfare.menu")) return msg(s, "権限がありません");
                if (plugin.game().fighter(p) instanceof Trooper t && t.entered) {          // 対戦中は、権限のある人だけが車両を受け取れる
                    if (!p.hasPermission("modernwarfare.menu.match")) return msg(s, "試合中は使えません。出撃画面は /mw play で開けます");
                    plugin.game().menu().motorpool(p);
                    return true;
                }
                open(p, "guns", null);
            }
            case "play", "join", "leave", "squad", "s", "lobby", "prone", "radio", "r" -> {
                if (!(s instanceof Player p)) return msg(s, "ゲーム内で使ってください");
                if (!p.hasPermission("modernwarfare.play")) return msg(s, "権限がありません");
                switch (sub) {
                    case "join" -> plugin.game().join(p, a.length > 1 && a[1].equalsIgnoreCase("blue") ? Side.BLUE : a.length > 1 && a[1].equalsIgnoreCase("red") ? Side.RED : null);
                    case "leave" -> { if (!plugin.game().leave(p) && !plugin.game().lobby().leave(p)) return msg(s, "試合にも待機ワールドにもいません"); }
                    case "lobby" -> { if (plugin.game().fighter(p) != null) return msg(s, "試合中です。/mw leave で抜けてください"); if (!plugin.game().lobby().enter(p)) return msg(s, "待機ワールドへ移れません"); }
                    case "prone" -> plugin.stance().toggle(p);
                    case "radio", "r" -> {
                        if (!(plugin.game().fighter(p) instanceof Trooper t) || !t.entered) return msg(s, "試合に参加していません");
                        Radio.Call call = a.length > 1 ? Radio.find(a[1]) : null;
                        if (a.length > 1 && call == null) return msg(s, "使える合図: " + String.join(" ", Stream.of(Radio.Call.values()).map(x -> x.name().toLowerCase()).toList()));
                        if (call == null) plugin.game().menu().radio(p); else Radio.send(plugin, plugin.game().match(), t, call);
                    }
                    case "squad" -> { if (plugin.game().fighter(p) == null) plugin.game().menu().party(p); else plugin.game().menu().squads(p); }
                    case "s" -> plugin.game().chat(p, String.join(" ", java.util.Arrays.copyOfRange(a, 1, a.length)));
                    default -> plugin.game().menu().main(p);
                }
            }
            case "stop" -> {
                if (!admin) return msg(s, "権限がありません");
                if (plugin.game().match() == null) return msg(s, "開かれている試合はありません");
                plugin.game().close();
                return msg(s, "試合を終了しました");
            }
            case "gun" -> {
                if (!(s instanceof Player p)) return msg(s, "ゲーム内で使ってください");
                if (!p.hasPermission("modernwarfare.use")) return msg(s, "権限がありません");
                plugin.gunsmith().open(p);
            }
            case "garage" -> {
                if (!(s instanceof Player p)) return msg(s, "ゲーム内で使ってください");
                if (!p.hasPermission("modernwarfare.use")) return msg(s, "権限がありません");
                Vehicle v = plugin.vehicles().controlling(p);
                String want = a.length > 1 ? a[1] : v == null ? null : v.def().id();
                if (want != null && !plugin.defs().vehicles.containsKey(want)) return msg(s, "その車両はありません: " + want);
                if (want == null) plugin.game().menu().garage(p, null); else plugin.game().menu().outfit(p, want, null);
            }
            case "pack" -> {
                if (!(s instanceof Player p)) return msg(s, "ゲーム内で使ってください");
                if (!plugin.packServer().send(p)) return msg(s, "リソースパックの配布が無効です");
            }
            case "update" -> {
                if (!admin) return msg(s, "権限がありません");
                plugin.upgrade().command(s, a.length > 1 ? a[1].toLowerCase() : "");
            }
            case "give", "spawn", "list", "clear", "reload" -> {
                if (!admin) return msg(s, "権限がありません");
                return admin(s, sub, a);
            }
            default -> { return false; }
        }
        return true;
    }

    private boolean admin(CommandSender s, String sub, String[] a) {
        switch (sub) {
            case "give" -> {
                if (a.length < 2) return msg(s, "/mw give <ID> [プレイヤー] [個数]");
                Player t = a.length > 2 ? Bukkit.getPlayerExact(a[2]) : s instanceof Player p ? p : null;
                if (t == null) return msg(s, "プレイヤーが見つかりません");
                if (!plugin.defs().items.containsKey(a[1])) return msg(s, "そのIDはありません: " + a[1]);
                int n = a.length > 3 ? number(a[3]) : 1;
                if (n < 1 || n > 999) return msg(s, "個数は 1〜999 です");
                while (n > 0) {
                    ItemStack st = plugin.items().create(a[1]);
                    st.setAmount(Math.min(n, st.getMaxStackSize()));
                    n -= st.getAmount();
                    Items.giveOrDrop(t, st);
                }
                return msg(s, t.getName() + " に " + plugin.defs().items.get(a[1]).name() + " を渡しました");
            }
            case "spawn" -> {
                if (a.length < 2 || !plugin.defs().vehicles.containsKey(a[1])) return msg(s, "/mw spawn <車両ID> [ワールド x y z [向き]]");
                Location l;
                if (a.length >= 6) {
                    if (Bukkit.getWorld(a[2]) == null) return msg(s, "ワールドがありません: " + a[2]);
                    try {
                        l = new Location(Bukkit.getWorld(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4]), Double.parseDouble(a[5]), a.length > 6 ? Float.parseFloat(a[6]) : 0, 0);
                    } catch (NumberFormatException e) { return msg(s, "座標が数字ではありません"); }
                } else if (s instanceof Player p) {
                    Vector f = p.getLocation().getDirection().setY(0);
                    if (f.lengthSquared() < 1e-6) f = new Vector(0, 0, 1);
                    l = p.getLocation().add(f.normalize().multiply(plugin.defs().vehicles.get(a[1]).len() / 2 + 2));
                    l.setPitch(0);
                    if (!plugin.game().lobby().allows(p, l, plugin.defs().vehicles.get(a[1]))) return true;
                } else return msg(s, "座標を指定してください");
                Player o = s instanceof Player p ? p : null;
                if (plugin.defs().vehicles.get(a[1]).drive() == Defs.Drive.DOG) plugin.dogs().create(l, o, null);
                else plugin.vehicles().create(a[1], l, o == null ? null : o.getUniqueId(), null);
                return msg(s, plugin.defs().vehicles.get(a[1]).name() + " を配置しました");
            }
            case "list" -> {
                for (Vehicle v : plugin.vehicles().all()) {
                    Location l = v.location();
                    s.sendMessage(ChatColor.GRAY + "・" + v.def().name() + "  " + (l.getWorld() == null ? "?" : l.getWorld().getName()) + " " + l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ() + "  耐久 " + Math.round(v.health()));
                }
                return msg(s, "車両 " + plugin.vehicles().size() + " 台 / ロボット犬 " + plugin.dogs().count() + " 台(読み込み中のみ)");
            }
            case "clear" -> {
                if (a.length < 2 || !a[1].equals("confirm")) return msg(s, "すべての車両・ロボット犬・地雷を消します。実行するには /mw clear confirm");
                return msg(s, "車両 " + plugin.vehicles().clear() + " / ロボット犬 " + plugin.dogs().clear() + " / 地雷 " + plugin.throwables().clearMines() + " を消しました");
            }
            default -> {
                plugin.reloadAll();
                return msg(s, "設定を読み直しました(設置済みの車両は置き直すと新しい値になります。配布ポートの変更は再起動が必要です)");
            }
        }
    }

    private static int number(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return -1; }
    }

    private static boolean msg(CommandSender s, String m) {
        s.sendMessage(ChatColor.GREEN + "[MW] " + ChatColor.RESET + m);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        boolean admin = s.hasPermission("modernwarfare.admin");
        Stream<String> o = switch (a.length) {
            case 1 -> admin ? Stream.of("menu", "play", "join", "leave", "lobby", "squad", "radio", "prone", "gun", "garage", "stop", "pack", "give", "spawn", "list", "clear", "reload", "update") : Stream.of("menu", "play", "join", "leave", "lobby", "squad", "radio", "prone", "gun", "garage", "pack");
            case 2 -> a[0].equals("garage") ? plugin.defs().vehicles.keySet().stream() : a[0].equals("join") ? Stream.of("blue", "red") : !admin ? Stream.empty() : a[0].equals("update") ? Stream.of("keep", "reset", "skip") : a[0].equals("give") ? plugin.defs().items.keySet().stream() : a[0].equals("spawn") ? plugin.defs().vehicles.keySet().stream() : Stream.empty();
            case 3 -> admin && a[0].equals("give") ? Bukkit.getOnlinePlayers().stream().map(Player::getName) : Stream.empty();
            default -> Stream.empty();
        };
        String pre = a[a.length - 1].toLowerCase();
        return o.filter(x -> x.toLowerCase().startsWith(pre)).toList();
    }
}
