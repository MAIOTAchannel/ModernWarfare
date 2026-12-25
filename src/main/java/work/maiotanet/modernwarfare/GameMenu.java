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
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.Maps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 対戦のメニュー: 開催・参加・出撃・分隊 */
final class GameMenu implements Listener {
    private static final class Menu implements InventoryHolder {
        Inventory inv;
        final Map<Integer, Runnable> act = new HashMap<>(), alt = new HashMap<>();       // alt = 右クリックのときだけ別の動き
        Match match;            // 対戦中の画面なら、その試合と本人
        Trooper trooper;
        boolean chart;          // 出撃画面(開いている間、中身を更新する)
        boolean party;          // ロビーの分隊の画面(同上)
        @Override public Inventory getInventory() { return inv; }
    }

    private final ModernWarfarePlugin plugin;
    private final Game game;
    private Match.Mode mode = Match.Mode.CONQUEST;
    private int size;

    GameMenu(ModernWarfarePlugin plugin, Game game) {
        this.plugin = plugin;
        this.game = game;
    }

    private Menu menu(String title) {
        Menu m = new Menu();
        m.inv = Bukkit.createInventory(m, 54, title);
        return m;
    }

    private void put(Menu m, int slot, ItemStack st, Runnable act) {
        m.inv.setItem(slot, st);
        m.alt.remove(slot);
        if (act != null) m.act.put(slot, act);
    }

    private ItemStack icon(Object what, String name, boolean on, String... lore) {
        ItemStack st = what instanceof ItemStack s ? s : what instanceof Material mat ? new ItemStack(mat) : plugin.items().create((String) what);
        if (st == null) st = new ItemStack(Material.PAPER);
        ItemMeta im = st.getItemMeta();
        im.setItemName((on ? ChatColor.GREEN : ChatColor.WHITE) + name);
        List<String> l = new ArrayList<>();
        for (String s : lore) if (s != null) l.add(ChatColor.GRAY + s);
        im.setLore(l);
        if (on) im.setEnchantmentGlintOverride(true);
        st.setItemMeta(im);
        return st;
    }

    /** 試合が無ければ開催、あれば参加または出撃 */
    void main(Player p) {
        Match m = game.match();
        if (m == null) host(p);
        else if (m.fighter(p.getUniqueId()) instanceof Trooper t) { if (t.alive || t.down || m.phase != Match.Phase.PLAYING) squads(p); else deploy(p); }
        else lobby(p);
    }

    private void host(Player p) {
        if (size == 0) size = Math.max(4, Math.min(64, plugin.getConfig().getInt("game.team-size", 64)));
        Menu m = menu("対戦を始める");
        boolean ok = p.hasPermission("modernwarfare.host");
        int i = 10;
        for (Match.Mode q : Match.Mode.values()) {
            put(m, i, icon(q == Match.Mode.CONQUEST ? Material.WHITE_BANNER : Material.IRON_SWORD, q.label, q == mode, q.desc, q == mode ? "選択中" : "クリックで選択"), () -> { mode = q; host(p); });
            i += 2;
        }
        put(m, 15, icon(Material.RED_DYE, "人数を減らす", false, "1チーム " + size + " 人(足りない分は NPC)"), () -> { size = Math.max(4, size - 4); host(p); });
        put(m, 16, icon(Material.PLAYER_HEAD, "1チーム " + size + " 人", false, "参加者が少なくても NPC が埋めます"), null);
        put(m, 17, icon(Material.LIME_DYE, "人数を増やす", false, "1チーム " + size + " 人"), () -> { size = Math.min(64, size + 4); host(p); });
        put(m, 49, icon(Material.SMITHING_TABLE, "兵科と武器を選ぶ", false, "兵科ごとに主武器と発射器を決める"), () -> armory(p));
        i = 18;
        for (MapDef d : Maps.all()) {
            if (i > 44) break;
            Material mat = Material.matchMaterial(d.icon());
            put(m, i, icon(mat == null || !mat.isItem() ? Material.MAP : mat, d.name(), false, d.desc(), "", ok ? ChatColor.YELLOW + "クリックで「" + mode.label + "」を開始" : ChatColor.RED + "開催する権限がありません"),
                    ok ? () -> { p.closeInventory(); game.start(p, d, mode, size); } : null);
            i++;
        }
        put(m, 45, garageIcon(), () -> garage(p, null));
        put(m, 53, icon(Material.WHITE_BANNER, "分隊を組む", false, "仲間と同じ分隊で試合に出る"), () -> party(p));
        p.openInventory(m.inv);
    }

    private void lobby(Player p) {
        Match x = game.match();
        Menu m = menu("対戦に参加 - " + x.map.name() + " / " + x.mode.label);
        int i = 20;
        for (Side s : Side.values()) {
            long n = x.troopers().stream().filter(t -> t.side == s).count();
            put(m, i, icon(s.wool, s.label + "で参加", false, "プレイヤー " + n + " 人", x.mode == Match.Mode.BREAKTHROUGH ? s == Side.BLUE ? "攻撃側" : "防衛側" : null), () -> { p.closeInventory(); game.join(p, s); });
            i += 4;
        }
        put(m, 22, icon(Material.COMPASS, "おまかせで参加", false, "人数の少ない側に入ります"), () -> { p.closeInventory(); game.join(p, null); });
        put(m, 49, icon(Material.SMITHING_TABLE, "兵科と武器を選ぶ", false, "兵科ごとに主武器と発射器を決める"), () -> armory(p));
        put(m, 45, garageIcon(), () -> garage(p, null));
        put(m, 53, icon(Material.WHITE_BANNER, "分隊を組む", false, "仲間と同じ分隊で試合に出る"), () -> party(p));
        p.openInventory(m.inv);
    }

    // ------------------------------------------------------------ ロビーの分隊
    void party(Player p) {
        if (!game.outside(p)) return;
        Menu m = menu("分隊を組む");
        m.party = true;
        partyFill(m, p);
        p.openInventory(m.inv);
    }

    /** 開いている分隊の画面を、今の状況に合わせる */
    void refreshParties() {
        for (Player p : Bukkit.getOnlinePlayers()) if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu m && m.party && game.fighter(p.getUniqueId()) == null) partyFill(m, p);
    }

    private void partyFill(Menu m, Player p) {
        m.inv.clear();
        m.act.clear();
        Party own = game.party(p.getUniqueId());
        if (own == null) {
            put(m, 4, icon(Material.LIME_BANNER, "分隊を作る", false, "あなたが分隊長になります"), () -> { game.createParty(p); refreshParties(); });
            int i = 9;
            for (Party q : game.parties) {
                List<String> l = new ArrayList<>();
                for (java.util.UUID u : q.members) l.add((u.equals(q.leader()) ? "★ " : "・") + Bukkit.getOfflinePlayer(u).getName());
                l.add(q.fill ? "足りない分は NPC で補う" : "NPC で補わない");
                l.add(q.full() ? "満員" : ChatColor.YELLOW + "クリックで入る");
                put(m, i++, icon(Material.WHITE_BANNER, Bukkit.getOfflinePlayer(q.leader()).getName() + " の分隊 (" + q.members.size() + "/" + Squad.SIZE + ")", false, l.toArray(String[]::new)),
                        () -> { game.joinParty(p, q); refreshParties(); });
                if (i >= 54) break;
            }
            return;
        }
        boolean lead = p.getUniqueId().equals(own.leader());
        int i = 10;
        for (java.util.UUID u : own.members) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            if (head.getItemMeta() instanceof org.bukkit.inventory.meta.SkullMeta s) { s.setOwningPlayer(Bukkit.getOfflinePlayer(u)); head.setItemMeta(s); }
            boolean can = lead && !u.equals(own.leader());
            put(m, i++, icon(head, Bukkit.getOfflinePlayer(u).getName(), false, u.equals(own.leader()) ? "★ 分隊長" : "分隊員", can ? ChatColor.YELLOW + "クリックで分隊から外す" : null),
                    can ? () -> { game.kick(p, u); refreshParties(); } : null);
        }
        put(m, 22, icon(own.fill ? Material.LIME_DYE : Material.GRAY_DYE, own.fill ? "足りない分を NPC で補う" : "NPC で補わない", own.fill,
                "補う: 4人に足りない分の席に NPC が入ります", "補わない: この分隊はメンバーだけで組みます",
                "NPC を入れないのはこの分隊だけです。", "チームの人数は変わらず、NPC は別の分隊を作ります",
                lead ? ChatColor.YELLOW + "クリックで切り替え" : "変えられるのは分隊長だけです"), lead ? () -> { game.toggleFill(p); refreshParties(); } : null);
        put(m, 40, icon(Material.OAK_DOOR, "分隊を抜ける", false), () -> { game.leaveParty(p); refreshParties(); });
    }

    // ------------------------------------------------------------ 出撃
    void deploy(Player p) {
        Match x = game.match();
        if (x == null || !(x.fighter(p.getUniqueId()) instanceof Trooper t) || t.alive || t.down || x.phase != Match.Phase.PLAYING) return;
        Menu m = menu(Chart.title(x.map, "出撃 - " + t.side.label + " " + t.squad.name + "分隊"));
        m.match = x;
        m.trooper = t;
        m.chart = true;
        fill(m, p);
        p.openInventory(m.inv);
    }

    static boolean open(Player p) { return p.getOpenInventory().getTopInventory().getHolder() instanceof Menu; }

    /** 開いている出撃画面の中身を今の状況に合わせる */
    void refresh(Player p) {
        if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu m && m.chart && game.match() == m.match) fill(m, p);
    }

    /** 左 6×6 = 地図(拠点・本拠地・分隊員)、右 3 列 = 装備と、選んだ地点から出る方法 */
    private void fill(Menu m, Player p) {
        Match x = m.match;
        Trooper t = m.trooper;
        List<Match.Spawn> spawns = x.spawns(t);
        if (x.mode == Match.Mode.BREAKTHROUGH && !spawns.isEmpty() && spawns.stream().noneMatch(s -> s.key().equals(t.pick))) t.pick = spawns.getFirst().key();     // 区画が移ると出撃地点も替わる
        Match.Spawn pick = spawns.stream().filter(s -> s.key().equals(t.pick)).findFirst().orElse(null);          // null = 選んだ地点が交戦中などで今は使えない
        m.inv.clear();
        m.act.clear();
        m.alt.clear();
        for (Flag g : x.flags) {
            String key = "flag" + g.key, no = !g.open ? "いまは争われていません" : g.owner == null ? "どちらの軍も持っていません" : g.owner != t.side ? "敵の拠点です" : g.contested() ? "交戦中なので出撃できません" : null;
            boolean ok = spawns.stream().anyMatch(s -> s.key().equals(key));
            pin(m, p, t, Chart.slot(x.map, g.at), badge(g), "拠点 " + g.key + " " + g.name, key, ok, no == null && !ok ? "争っている拠点からは出撃できません" : no);
        }
        for (Match.Spawn s : spawns) if (s.key().equals("base")) pin(m, p, t, Chart.slot(x.map, s.at()), Material.RED_BED, s.name(), "base", true, null);
        for (Fighter f : t.squad.members) {
            if (f == t || !f.present() && !f.down) continue;
            boolean ok = spawns.stream().anyMatch(s -> s.key().equals("mate" + f.id));
            pin(m, p, t, Chart.slot(x.map, f.location()), ok ? Material.PLAYER_HEAD : Material.SKELETON_SKULL, f.mark(true, true) + ChatColor.WHITE + " 分隊員 " + f.name, "mate" + f.id, ok, ok ? null : f.down ? "倒れています" : "交戦中か、空にいます");
        }
        put(m, 6, icon(game.loadouts().gun(p.getUniqueId(), t.kit), "兵科: " + t.kit.label, false, t.kit.desc, ChatColor.YELLOW + "クリックで変更"), () -> kits(p, t));
        gun(m, 7, p, t, t.kit, false);
        if (t.kit.second != null) gun(m, 8, p, t, t.kit, true);
        int wait = (t.readyAt - plugin.now() + 19) / 20;
        if (pick == null) put(m, 15, icon(Material.RED_DYE, "選んだ地点は今は使えません", false, "空くのを待つか、地図で別の印を選んでください"), null);
        else put(m, 15, icon(wait > 0 ? Material.YELLOW_DYE : Material.LIME_DYE, wait > 0 ? "出撃まで " + wait + " 秒" : "ここから出撃", wait <= 0, pick.name(), "地図の印でも、もう一度押すと出撃します"), () -> walk(p, t, pick.key()));
        if (pick != null) {
        String place = pick.key().startsWith("flag") ? pick.key().substring(4) + ":" : "";
        int i = 16;
        for (Match.Ride r : x.rides(t)) {
            if (place.isEmpty() ? !pick.key().equals("base") || !r.key().startsWith("base:") : !r.key().startsWith(place) && !(x.mode == Match.Mode.BREAKTHROUGH && r.key().startsWith("base:"))) continue;
            put(m, i, ride(r), () -> {
                if (waiting(p, t)) return;
                String no = x.ride(t, r.key());
                if (no != null) { p.sendMessage(ChatColor.RED + no); refresh(p); }
            });
            if (r.type() != null) m.alt.put(i, () -> outfit(p, r.type(), null));
            i += i % 9 == 8 ? 7 : 1;
            if (i > 44) break;
        }
        }
        List<String> mates = new ArrayList<>();
        mates.add(t.squad.name + "分隊 " + t.squad.members.size() + "/4");
        for (Fighter f : t.squad.members) if (f != t) mates.add(f.label(x.phase == Match.Phase.PLAYING));
        mates.add("移動・分隊長の指示");
        put(m, 51, icon(Material.WHITE_BANNER, "分隊", false, mates.toArray(String[]::new)), () -> squads(p));
        put(m, 52, icon(Material.ANVIL, "車両の装備を選ぶ", false, "弾薬・副武装・装甲などを車両ごとに決める", "右に並んだ車両を右クリックしても選べます", "", "[画面の使い方]", "地図の印を選ぶと、右にその場所から", "出る方法(徒歩・車両)が並びます", "旗=拠点  頭=分隊員  ベッド=本拠地"), () -> garage(p, null));
        put(m, 53, icon(Material.OAK_DOOR, "試合から抜ける", false, "元の場所と持ち物に戻ります"), () -> { p.closeInventory(); game.leave(p); });
    }

    /** 拠点の文字の入った旗印。色は持ち主 */
    private ItemStack badge(Flag g) {
        ItemStack st = new ItemStack(Material.PAPER);
        ItemMeta im = st.getItemMeta();
        im.setItemModel(new org.bukkit.NamespacedKey("modernwarfare", "flag_" + g.key.toLowerCase()));
        var c = im.getCustomModelDataComponent();
        c.setColors(List.of(!g.open && !(game.match() != null && (game.match().rear(Side.BLUE).contains(g) || game.match().rear(Side.RED).contains(g))) ? org.bukkit.Color.fromRGB(0x707070) : g.contested() ? org.bukkit.Color.fromRGB(0xFFE040) : g.owner == null ? org.bukkit.Color.WHITE : g.owner == Side.BLUE ? org.bukkit.Color.fromRGB(0x6090FF) : org.bukkit.Color.fromRGB(0xFF6058)));
        im.setCustomModelDataComponent(c);
        st.setItemMeta(im);
        return st;
    }

    /** 地図に印を置く。同じマスが埋まっていれば、いちばん近い空きマスへずらす */
    private void pin(Menu m, Player p, Trooper t, int want, Object what, String name, String key, boolean ok, String no) {
        int slot = -1;
        double best = Double.MAX_VALUE;
        for (int s = 0; s < 54; s++) {
            if (s % 9 > 5 || m.inv.getItem(s) != null) continue;
            double d = Math.hypot(s % 9 - want % 9, s / 9 - want / 9);
            if (d < best) { best = d; slot = s; }
        }
        if (slot < 0) return;
        boolean on = ok && t.pick.equals(key);
        put(m, slot, icon(what, name, on, ok ? on ? ChatColor.GREEN + "選択中 - もう一度押すと出撃" : ChatColor.YELLOW + "クリックで選ぶ" : ChatColor.RED + no), !ok ? null : () -> {
            if (t.pick.equals(key)) { walk(p, t, key); return; }
            t.pick = key;
            p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 0.7f, 1.3f);
            refresh(p);
        });
    }

    private boolean waiting(Player p, Trooper t) {
        if (plugin.now() >= t.readyAt) return false;
        Items.hud(p, ChatColor.YELLOW + "出撃まで " + (t.readyAt - plugin.now() + 19) / 20 + " 秒");
        return true;
    }

    private void walk(Player p, Trooper t, String key) {
        Match x = game.match();
        if (waiting(p, t)) return;
        x.spawns(t).stream().filter(q -> q.key().equals(key)).findFirst().ifPresentOrElse(s -> x.deploy(t, s), () -> { p.sendMessage(ChatColor.RED + "その地点からは出撃できなくなりました"); refresh(p); });
    }

    private void kits(Player p, Trooper t) {
        Menu m = new Menu();
        m.inv = Bukkit.createInventory(m, 27, "兵科を選ぶ");
        m.match = game.match();
        m.trooper = t;
        int i = 9;
        for (Kit k : Kit.values()) {
            put(m, i, icon(game.loadouts().gun(p.getUniqueId(), k), k.label, t.kit == k, k.desc, t.kit == k ? "選択中" : "クリックで選択"), () -> { t.kit = k; game.loadouts().kit(p.getUniqueId(), k); deploy(p); });
            i += 2;
        }
        put(m, 22, icon(Material.BARRIER, "戻る", false), () -> deploy(p));
        p.openInventory(m.inv);
    }

    /** 車両1種の見出し: 場所・残り・使えない理由 */
    private ItemStack ride(Match.Ride r) {
        String name = r.type() == null ? "" : " " + plugin.defs().vehicles.get(r.type()).name();
        ItemStack st = icon(r.block() != null || r.type() == null ? Material.GRAY_DYE : r.type(), r.where() + " - " + Match.KINDS.get(r.kind()) + name, false,
                "残り " + r.left() + " / " + r.max() + " 台", r.block() != null ? ChatColor.RED + r.block() : ChatColor.YELLOW + "クリックで乗って出撃", r.type() == null ? null : ChatColor.AQUA + "右クリックで装備を選ぶ");
        st.setAmount(Math.max(1, r.left()));
        return st;
    }

    /** 対戦中の /mw menu: 出撃待ちなら出撃画面、戦場では近くの置き場から車両を受け取る */
    void motorpool(Player p) {
        Match x = game.match();
        if (x == null || !(x.fighter(p.getUniqueId()) instanceof Trooper t) || x.phase != Match.Phase.PLAYING) return;
        if (!t.alive) { deploy(p); return; }
        Menu m = menu("車両を受け取る(60m以内の置き場)");
        m.match = x;
        m.trooper = t;
        int i = 0;
        for (Match.Ride r : x.rides(t)) {
            if (i >= 45) break;
            put(m, i++, ride(r), () -> {
                String no = x.ride(t, r.key());
                if (no != null) p.sendMessage(ChatColor.RED + no); else p.closeInventory();
            });
            if (r.type() != null) m.alt.put(i - 1, () -> outfit(p, r.type(), null));
        }
        put(m, 45, icon(Material.WHITE_BANNER, "分隊", false, "移動・分隊長の指示"), () -> squads(p));
        put(m, 49, icon(Material.CLOCK, "表示を更新", false), () -> motorpool(p));
        p.openInventory(m.inv);
    }

    /** 試合の外で、兵科ごとの武器を選ぶ。1列が1兵科 */
    void armory(Player p) {
        java.util.UUID u = p.getUniqueId();
        Kit now = game.loadouts().kit(u);
        Menu m = menu("兵科ごとの武器を選ぶ");
        int c = 0;
        for (Kit k : Kit.values()) {
            put(m, c, icon(k == now ? Material.LIME_DYE : Material.GRAY_DYE, k.label, k == now, k.desc, k == now ? "この兵科で出撃します" : ChatColor.YELLOW + "クリックでこの兵科にする"), () -> {
                game.loadouts().kit(u, k);
                plugin.game().lobby().refit(p);
                p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 0.7f, 1.3f);
                armory(p);
            });
            gun(m, 9 + c, p, null, k, false);
            if (k.second != null) gun(m, 18 + c, p, null, k, true);
            int row = 27;
            for (String e : k.items) {
                String[] a = e.split(" ");
                ItemStack st = plugin.items().create(a[0]);
                if (st == null) continue;
                st.setAmount(Integer.parseInt(a[1]));
                put(m, row + c, st, null);
                row += 9;
            }
            c += 2;
        }
        put(m, 45, garageIcon(), () -> garage(p, null));
        if (game.match() == null || game.match().fighter(u) == null) put(m, 53, icon(Material.NETHER_STAR, "対戦の画面へ", false, "開催・参加する"), () -> main(p));
        p.openInventory(m.inv);
    }

    private void gun(Menu m, int slot, Player p, Trooper t, Kit k, boolean second) {
        String id = second ? game.loadouts().second(p.getUniqueId(), k) : game.loadouts().gun(p.getUniqueId(), k);
        ItemStack st = game.loadouts().build(p.getUniqueId(), id);
        ItemMeta im = st.getItemMeta();
        List<String> l = new ArrayList<>(im.getLore());
        l.add("");
        l.add(ChatColor.YELLOW + "クリックで" + (second ? "発射器" : "主武器") + "を選ぶ");
        l.add(ChatColor.GRAY + "部品は銃を持って しゃがみ+Q で変えられ、次からも引き継がれます");
        im.setLore(l);
        st.setItemMeta(im);
        put(m, slot, st, () -> guns(p, t, k, second, 0));
    }

    private void guns(Player p, Trooper t, Kit k, boolean second, int page) {
        List<String> cls = second ? List.of(k.second) : k.guns;
        List<Defs.ItemDef> all = plugin.defs().items.values().stream().filter(d -> d.type().equals("gun") && cls.contains(d.data().getString("class", "")))
                .sorted(java.util.Comparator.comparingInt(d -> cls.indexOf(d.data().getString("class", "")))).toList();
        Menu m = menu(k.label + "の" + (second ? "発射器" : "主武器") + "  " + (page + 1) + "/" + ((all.size() - 1) / 45 + 1));
        if (t != null) m.match = game.match();
        m.trooper = t;
        String cur = second ? game.loadouts().second(p.getUniqueId(), k) : game.loadouts().gun(p.getUniqueId(), k);
        List<Stats.Stat> base = Stats.gun(plugin, cur, "");
        for (int i = 0; i < 45 && page * 45 + i < all.size(); i++) {
            Defs.ItemDef d = all.get(page * 45 + i);
            ItemStack st = game.loadouts().build(p.getUniqueId(), d.id());
            ItemMeta im = st.getItemMeta();
            List<String> l = new ArrayList<>();
            l.add(ChatColor.GRAY + Armory.CLASSES.get(d.data().getString("class"))[0] + "  " + d.data().getString("desc", ""));
            l.addAll(Stats.lines(Stats.gun(plugin, d.id(), ""), d.id().equals(cur) ? null : base));
            l.add(d.id().equals(cur) ? ChatColor.GREEN + "選択中" : ChatColor.YELLOW + "クリックで選択");
            im.setLore(l);
            if (d.id().equals(cur)) im.setEnchantmentGlintOverride(true);
            st.setItemMeta(im);
            put(m, i, st, () -> { game.loadouts().choose(p.getUniqueId(), k, second, d.id()); if (t == null) plugin.game().lobby().refit(p); back(p, t); });
        }
        if (page > 0) put(m, 45, icon(Material.ARROW, "前へ", false), () -> guns(p, t, k, second, page - 1));
        if ((page + 1) * 45 < all.size()) put(m, 53, icon(Material.ARROW, "次へ", false), () -> guns(p, t, k, second, page + 1));
        put(m, 49, icon(Material.BARRIER, "戻る", false), () -> back(p, t));
        p.openInventory(m.inv);
    }

    // ------------------------------------------------------------ 車両の装備
    private ItemStack garageIcon() { return icon(Material.ANVIL, "車両の装備を選ぶ", false, "弾薬・副武装・装甲・機関・補助装置を", "車両ごとに決める。対戦に引き継がれます"); }

    private Trooper tie(Menu m, Player p) {
        if (!(game.fighter(p) instanceof Trooper t)) return null;
        m.match = game.match();
        m.trooper = t;
        return t;
    }

    private static String type(Defs.ItemDef d) { return d.data().getString("class", "other"); }

    /** 車両の一覧。上2段が分類 */
    void garage(Player p, String wish) {
        List<Defs.ItemDef> all = plugin.defs().vehicles.values().stream().filter(v -> v.drive() != Defs.Drive.DOG).map(v -> plugin.defs().items.get(v.id())).toList();
        List<String> tabs = new ArrayList<>(Armory.CLASSES.keySet().stream().filter(c -> all.stream().anyMatch(d -> type(d).equals(c))).toList());
        if (all.stream().anyMatch(d -> type(d).equals("other"))) tabs.add("other");
        if (tabs.isEmpty()) return;
        String cls = tabs.contains(wish) ? wish : tabs.getFirst();
        Menu m = menu("車両の装備 - 車両を選ぶ");
        Trooper t = tie(m, p);
        for (int i = 0; i < Math.min(18, tabs.size()); i++) {
            String c = tabs.get(i);
            String[] n = c.equals("other") ? new String[]{"固定兵器・その他", "field_gun"} : Armory.CLASSES.get(c);
            put(m, i, icon(plugin.defs().items.containsKey(n[1]) ? n[1] : Material.PAPER, n[0], c.equals(cls)), () -> garage(p, c));
        }
        int i = 18;
        for (Defs.ItemDef d : all) {
            if (!type(d).equals(cls)) continue;
            if (i == 45) break;
            String on = game.loadouts().gear(p.getUniqueId(), d.id());
            List<String> l = new ArrayList<>(List.of(d.data().getString("desc", "")));
            for (String g : Items.parse(on).values()) l.add(ChatColor.GREEN + "・" + plugin.defs().gears.get(g).name());
            l.add(ChatColor.YELLOW + "クリックで装備を選ぶ");
            put(m, i++, icon(d.id(), d.name(), !on.isEmpty(), l.toArray(String[]::new)), () -> outfit(p, d.id(), null));
        }
        put(m, 49, icon(Material.BARRIER, "戻る", false), () -> { if (t == null) armory(p); else if (t.alive || t.down) p.closeInventory(); else deploy(p); });
        p.openInventory(m.inv);
    }

    /** 1台の装備。上段が枠、下が選べる物 */
    void outfit(Player p, String id, String wish) {
        Defs defs = plugin.defs();
        Defs.VehicleDef base = defs.vehicles.get(id);
        if (base == null || base.drive() == Defs.Drive.DOG) return;
        java.util.UUID u = p.getUniqueId();
        Map<String, List<Defs.Gear>> can = new java.util.LinkedHashMap<>();
        for (String s : Defs.GEAR.keySet()) can.put(s, defs.gears.values().stream().filter(g -> g.slot().equals(s) && defs.fits(base, g)).toList());
        String slot = wish != null && can.containsKey(wish) ? wish : can.keySet().stream().filter(s -> !can.get(s).isEmpty()).findFirst().orElse("primary");
        String on = game.loadouts().gear(u, id);
        Map<String, String> now = Items.parse(on);
        Defs.VehicleDef cur = defs.vehicle(id, on);
        Menu m = menu("装備 - " + base.name());
        tie(m, p);
        List<String> l = new ArrayList<>(Stats.lines(Stats.vehicle(cur), Stats.vehicle(base)));
        for (Defs.Weapon w : cur.weapons()) l.add("・" + w.name());
        put(m, 0, icon(id, base.name(), false, l.toArray(String[]::new)), null);
        int c = 2;
        for (Map.Entry<String, List<Defs.Gear>> e : can.entrySet()) {
            Defs.Gear g = defs.gears.get(now.getOrDefault(e.getKey(), ""));
            boolean none = e.getValue().isEmpty();
            put(m, c++, icon(none ? Material.GRAY_DYE : g == null ? Material.LIGHT_GRAY_DYE : g.icon(), Defs.GEAR.get(e.getKey()), e.getKey().equals(slot),
                    none ? "この車両では選べません" : g == null ? "標準" : ChatColor.GREEN + g.name(), none ? null : e.getValue().size() + " 種類から選べます"), none ? null : () -> outfit(p, id, e.getKey()));
        }
        if (!on.isEmpty()) put(m, 8, icon(Material.WATER_BUCKET, "すべて標準に戻す", false), () -> {
            for (String s : Defs.GEAR.keySet()) game.loadouts().gear(u, id, s, null);
            fitted(p, id);
            outfit(p, id, slot);
        });
        put(m, 18, icon(Material.LIGHT_GRAY_DYE, "標準", !now.containsKey(slot), "何も付けない", now.containsKey(slot) ? ChatColor.YELLOW + "クリックで外す" : "選択中"), () -> pick(p, id, slot, null));
        int i = 19;
        for (Defs.Gear g : can.get(slot)) {
            if (i == 45) break;
            boolean sel = g.id().equals(now.get(slot));
            Map<String, String> next = new java.util.LinkedHashMap<>(now);
            next.put(slot, g.id());
            Defs.VehicleDef v = defs.vehicle(id, String.join(",", next.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).toList()));
            List<String> t = new ArrayList<>(List.of(g.desc()));
            t.addAll(Stats.lines(Stats.vehicle(v), sel ? null : Stats.vehicle(cur)));
            for (Defs.Weapon w : v.weapons()) t.add((cur.weapons().contains(w) ? "・" : ChatColor.GREEN + "＋") + w.name());
            if (!sel) for (Defs.Weapon w : cur.weapons()) if (v.weapons().stream().noneMatch(x -> x.id().equals(w.id()))) t.add(ChatColor.RED + "－" + w.name());
            t.add(sel ? ChatColor.GREEN + "選択中" : ChatColor.YELLOW + "クリックで選ぶ");
            put(m, i++, icon(g.icon(), g.name(), sel, t.toArray(String[]::new)), () -> pick(p, id, slot, g.id()));
        }
        put(m, 49, icon(Material.BARRIER, "車両の一覧へ", false), () -> garage(p, type(defs.items.get(id))));
        p.openInventory(m.inv);
    }

    private void pick(Player p, String id, String slot, String gear) {
        game.loadouts().gear(p.getUniqueId(), id, slot, gear);
        fitted(p, id);
        outfit(p, id, slot);
    }

    private void fitted(Player p, String id) {
        p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 0.7f, 1.3f);
        if (plugin.vehicles().refit(p, id) > 0) Items.hud(p, ChatColor.GREEN + "出してある " + plugin.defs().vehicles.get(id).name() + " に付けました");
    }

    private void back(Player p, Trooper t) { if (t == null) armory(p); else deploy(p); }

    // ------------------------------------------------------------ 無線
    /** 簡易チャット。上段=分隊への指示、中段=自軍への報告、下段=返事 */
    void radio(Player p) {
        Match x = game.match();
        if (x == null || !(x.fighter(p.getUniqueId()) instanceof Trooper t) || x.phase != Match.Phase.PLAYING || !t.alive && !t.down) return;
        Menu m = new Menu();
        m.inv = Bukkit.createInventory(m, 27, "無線" + (t.squad.leader() == t ? " (分隊長)" : ""));
        m.match = x;
        m.trooper = t;
        for (Radio.Call c : Radio.Call.values()) put(m, c.slot, icon(c.icon, c.text, false, c.desc, c.side ? "自軍の全員へ" : "分隊へ"), () -> { p.closeInventory(); Radio.send(plugin, x, t, c); });
        put(m, 8, icon(Material.WHITE_BANNER, "分隊の画面", false), () -> squads(p));
        p.openInventory(m.inv);
    }

    // ------------------------------------------------------------ 分隊
    void squads(Player p) {
        Match x = game.match();
        if (x == null || !(x.fighter(p.getUniqueId()) instanceof Trooper t)) return;
        Menu m = menu("分隊 - " + t.side.label);
        m.match = x;
        m.trooper = t;
        int i = 0;
        for (Squad q : x.squads.get(t.side)) {
            List<String> l = new ArrayList<>();
            for (Fighter f : q.members) l.add((f == q.leader() ? "★ " : "・") + f.label(x.phase == Match.Phase.PLAYING) + ChatColor.GRAY + (f instanceof Bot ? " (NPC)" : "") + "  " + f.score + "点");
            if (q.closed) l.add("NPCなし");
            Flag g = q.order != null ? q.order : q.goal;
            if (g != null) l.add((q.order != null ? "指示: " : "目標: ") + g.key + " " + g.name);
            l.add(t.squad == q ? "所属中" : q.members.stream().allMatch(f -> f instanceof Trooper) && q.full() ? "満員" : ChatColor.YELLOW + (q.closed ? "クリックで入る" : "クリックで入る(NPC と交代)"));
            if (i == 18) i = 27;            // 18〜26 は指示の段
            if (i > 44) break;
            put(m, i++, icon(t.side.wool, q.name + "分隊", t.squad == q, l.toArray(String[]::new)), () -> {
                if (t.down) { p.sendMessage(ChatColor.RED + "倒れている間は分隊を移れません"); return; }
                if (x.assign(t, q)) p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 1, 1.2f); else p.sendMessage(ChatColor.RED + "その分隊は満員です");
                squads(p);
            });
        }
        if (t.squad != null && t.squad.leader() == t) {
            i = 18;
            put(m, i++, icon(Material.BARRIER, "指示を取り消す", t.squad.order == null, "NPC の分隊員はあなたについて来ます"), () -> { t.squad.order = null; t.squad.rethink = 0; squads(p); });
            for (Flag g : x.flags) if (g.open) put(m, i++, icon(g.owner == null ? Material.WHITE_WOOL : g.owner.wool, "拠点 " + g.key + " " + g.name + " へ", t.squad.order == g,
                    g.owner == t.side ? "防衛を指示" : "攻撃を指示"), () -> {
                t.squad.order = g;
                for (Fighter f : t.squad.members) if (f instanceof Trooper o && o.player() != null) o.player().sendMessage(ChatColor.GREEN + "[分隊] 分隊長の指示: 拠点 " + g.key + " " + g.name);
                squads(p);
            });
        } else put(m, 18, icon(Material.BOOK, "指示は分隊長だけが出せます", false), null);
        put(m, 45, icon(t.side.other().wool, t.side.other().label + "へ移る", false, "いま出撃中なら戦死扱いになります"), () -> { p.closeInventory(); if (x.phase == Match.Phase.PLAYING) x.switchSide(t); });
        if (!t.alive && !t.down) put(m, 49, icon(Material.RED_BED, "出撃メニューへ", false), () -> deploy(p));
        put(m, 53, icon(Material.OAK_DOOR, "試合から抜ける", false, "元の場所と持ち物に戻ります"), () -> { p.closeInventory(); game.leave(p); });
        p.openInventory(m.inv);
    }

    // ------------------------------------------------------------ 操作
    @EventHandler
    public void onDrag(InventoryDragEvent e) { if (e.getInventory().getHolder() instanceof Menu) e.setCancelled(true); }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() != m.inv) return;
        Runnable r = e.isRightClick() && m.alt.containsKey(e.getSlot()) ? m.alt.get(e.getSlot()) : m.act.get(e.getSlot());
        if (r == null) return;
        java.util.UUID id = e.getWhoClicked().getUniqueId();
        Bukkit.getScheduler().runTask(plugin, () -> {       // 退出や終了の後に、古い画面の操作を実行しない
            if (m.trooper == null || game.match() == m.match && m.match.fighter(id) == m.trooper) r.run();
        });
    }
}
