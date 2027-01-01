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
        m.inv = Bukkit.createInventory(m, 54, title.startsWith(ChatColor.WHITE + "") ? title : Chart.menu(title));       // 出撃画面の題には、下地と地図がもう入っている
        return m;
    }

    private void put(Menu m, int slot, ItemStack st, Runnable act) {
        m.inv.setItem(slot, st);
        m.alt.remove(slot);
        if (act != null) m.act.put(slot, act);
    }

    /** 専用の絵(tools/extras.py の ui_icons)を使うボタン */
    private static final Map<Material, String> PICTURES = Map.ofEntries(Map.entry(Material.SMITHING_TABLE, "ui_kit"), Map.entry(Material.WHITE_BANNER, "ui_party"), Map.entry(Material.ANVIL, "ui_garage"),
            Map.entry(Material.NETHER_STAR, "ui_play"), Map.entry(Material.OAK_DOOR, "ui_leave"), Map.entry(Material.BARRIER, "ui_back"), Map.entry(Material.RECOVERY_COMPASS, "ui_map"));

    private ItemStack picture(ItemStack st, String model) {
        ItemMeta im = st.getItemMeta();
        im.setItemModel(plugin.key(model));
        st.setItemMeta(im);
        return st;
    }

    private ItemStack icon(Object what, String name, boolean on, String... lore) {
        ItemStack st = what instanceof ItemStack s ? s : what instanceof Material mat ? new ItemStack(mat) : plugin.items().create((String) what);
        if (st == null) st = new ItemStack(Material.PAPER);
        if (what instanceof Material mat && PICTURES.containsKey(mat)) picture(st, PICTURES.get(mat));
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

    private int maps;                        // 地図の一覧の、開いているページ

    /** 1枚目は同梱の地図、アドオンの地図はその後のページ。1ページ27枚 */
    private static List<List<MapDef>> pages() {
        List<List<MapDef>> out = new ArrayList<>();
        List<MapDef> all = Maps.all();
        for (int[] r : new int[][]{{0, Maps.builtin()}, {Maps.builtin(), all.size()}})
            for (int a = r[0]; a < r[1]; a += 27) out.add(all.subList(a, Math.min(r[1], a + 27)));
        return out;
    }

    private void host(Player p) {
        if (size == 0) size = Math.max(4, Math.min(64, plugin.getConfig().getInt("game.team-size", 64)));
        Menu m = menu(Lang.t("menu.host.title"));
        boolean ok = p.hasPermission("modernwarfare.host");
        int i = 10;
        for (Match.Mode q : Match.Mode.values()) {
            put(m, i, icon(q == Match.Mode.CONQUEST ? Material.WHITE_BANNER : Material.IRON_SWORD, q.label(), q == mode, q.desc(), q == mode ? Lang.t("common.selected") : Lang.t("common.click-select")), () -> { mode = q; host(p); });
            i += 2;
        }
        put(m, 15, icon(Material.RED_DYE, Lang.t("menu.host.fewer"), false, Lang.t("menu.host.size-npc", size)), () -> { size = Math.max(4, size - 4); host(p); });
        put(m, 16, icon(Material.PLAYER_HEAD, Lang.t("menu.host.size", size), false, Lang.t("menu.host.npc-fill")), null);
        put(m, 17, icon(Material.LIME_DYE, Lang.t("menu.host.more"), false, Lang.t("menu.host.size", size)), () -> { size = Math.min(64, size + 4); host(p); });
        put(m, 49, icon(Material.SMITHING_TABLE, Lang.t("menu.kit.name"), false, Lang.t("menu.kit.desc")), () -> armory(p));
        List<List<MapDef>> pages = pages();
        maps = Math.floorMod(maps, pages.size());
        if (pages.size() > 1) {
            put(m, 47, picture(icon(Material.ARROW, Lang.t("common.prev"), false, Lang.t("menu.host.page", maps + 1, pages.size())), "ui_prev"), () -> { maps--; host(p); });
            put(m, 51, picture(icon(Material.ARROW, Lang.t("common.next"), false, Lang.t("menu.host.page", maps + 1, pages.size())), "ui_next"), () -> { maps++; host(p); });
        }
        i = 18;
        for (MapDef d : pages.get(maps)) {
            Material mat = Material.matchMaterial(d.icon());
            put(m, i, icon(mat == null || !mat.isItem() ? Material.MAP : mat, Lang.map(d), false, Lang.desc(d), "", ok ? ChatColor.YELLOW + Lang.t("menu.host.start", mode.label()) : ChatColor.RED + Lang.t("menu.host.denied")),
                    ok ? () -> { p.closeInventory(); game.start(p, d, mode, size); } : null);
            i++;
        }
        put(m, 45, garageIcon(), () -> garage(p, null));
        put(m, 53, icon(Material.WHITE_BANNER, Lang.t("party.name"), false, Lang.t("party.desc")), () -> party(p));
        p.openInventory(m.inv);
    }

    private void lobby(Player p) {
        Match x = game.match();
        Menu m = menu(Lang.t("menu.join.title", Lang.map(x.map), x.mode.label()));
        int i = 20;
        for (Side s : Side.values()) {
            long n = x.troopers().stream().filter(t -> t.side == s).count();
            put(m, i, icon(s.wool, Lang.t("menu.join.side", s.label()), false, Lang.t("menu.join.players", n), x.mode == Match.Mode.BREAKTHROUGH ? s == Side.BLUE ? Lang.t("menu.join.attack") : Lang.t("menu.join.defend") : null), () -> { p.closeInventory(); game.join(p, s); });
            i += 4;
        }
        put(m, 22, icon(Material.COMPASS, Lang.t("menu.join.auto"), false, Lang.t("menu.join.auto-desc")), () -> { p.closeInventory(); game.join(p, null); });
        put(m, 49, icon(Material.SMITHING_TABLE, Lang.t("menu.kit.name"), false, Lang.t("menu.kit.desc")), () -> armory(p));
        put(m, 53, icon(Material.WHITE_BANNER, Lang.t("party.name"), false, Lang.t("party.desc")), () -> party(p));
        put(m, 45, garageIcon(), () -> garage(p, null));
        p.openInventory(m.inv);
    }

    // ------------------------------------------------------------ ロビーの分隊
    void party(Player p) {
        if (!game.outside(p)) return;
        Menu m = menu(Lang.t("party.name"));
        m.party = true;
        partyFill(m, p);
        p.openInventory(m.inv);
    }

    /** 開いている分隊の画面を、今の状況に合わせる */
    void refreshParties() {
        for (Player p : Bukkit.getOnlinePlayers()) if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu m && m.party && game.fighter(p.getUniqueId()) == null) Lang.as(p, () -> partyFill(m, p));
    }

    private void partyFill(Menu m, Player p) {
        m.inv.clear();
        m.act.clear();
        Party own = game.party(p.getUniqueId());
        if (own == null) {
            put(m, 4, icon(Material.LIME_BANNER, Lang.t("party.create"), false, Lang.t("party.create-desc")), () -> { game.createParty(p); refreshParties(); });
            int i = 9;
            for (Party q : game.parties) {
                List<String> l = new ArrayList<>();
                for (java.util.UUID u : q.members) l.add((u.equals(q.leader()) ? "★ " : "・") + Bukkit.getOfflinePlayer(u).getName());
                l.add(q.fill ? Lang.t("party.fill") : Lang.t("party.no-fill"));
                l.add(q.full() ? Lang.t("menu.squad.full") : ChatColor.YELLOW + Lang.t("menu.squad.join"));
                put(m, i++, icon(Material.WHITE_BANNER, Lang.t("party.of", Bukkit.getOfflinePlayer(q.leader()).getName(), q.members.size(), Squad.SIZE), false, l.toArray(String[]::new)),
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
            put(m, i++, icon(head, Bukkit.getOfflinePlayer(u).getName(), false, u.equals(own.leader()) ? Lang.t("party.leader-role") : Lang.t("party.member-role"), can ? ChatColor.YELLOW + Lang.t("party.kick") : null),
                    can ? () -> { game.kick(p, u); refreshParties(); } : null);
        }
        put(m, 22, icon(own.fill ? Material.LIME_DYE : Material.GRAY_DYE, own.fill ? Lang.t("party.fill-button") : Lang.t("party.no-fill"), own.fill,
                Lang.t("party.help.fill"), Lang.t("party.help.no-fill"),
                Lang.t("party.help.scope"), Lang.t("party.help.team"),
                lead ? ChatColor.YELLOW + Lang.t("party.toggle") : Lang.t("party.leader-only")), lead ? () -> { game.toggleFill(p); refreshParties(); } : null);
        put(m, 40, icon(Material.OAK_DOOR, Lang.t("party.leave"), false), () -> { game.leaveParty(p); refreshParties(); });
    }

    // ------------------------------------------------------------ 出撃
    void deploy(Player p) {
        Match x = game.match();
        if (x == null || !(x.fighter(p.getUniqueId()) instanceof Trooper t) || t.alive || t.down || x.phase != Match.Phase.PLAYING) return;
        Menu m = menu(Chart.title(x.map, Lang.t("menu.deploy.title", t.side.label(), t.squad.name())));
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
            String key = "flag" + g.key, no = !g.open ? Lang.t("menu.deploy.flag-closed") : g.owner == null ? Lang.t("menu.deploy.flag-neutral") : g.owner != t.side ? Lang.t("menu.deploy.flag-enemy") : g.contested() ? Lang.t("menu.deploy.flag-contested") : null;
            boolean ok = spawns.stream().anyMatch(s -> s.key().equals(key));
            pin(m, p, t, Chart.slot(x.map, g.at), badge(g), Lang.t("menu.deploy.flag", g.key, g.name()), key, ok, no == null && !ok ? Lang.t("menu.deploy.flag-blocked") : no);
        }
        for (Match.Spawn s : spawns) if (s.key().equals("base")) pin(m, p, t, Chart.slot(x.map, s.at()), Material.RED_BED, s.name(), "base", true, null);
        for (Fighter f : t.squad.members) {
            if (f == t || !f.present() && !f.down) continue;
            boolean ok = spawns.stream().anyMatch(s -> s.key().equals("mate" + f.id));
            pin(m, p, t, Chart.slot(x.map, f.location()), ok ? Material.PLAYER_HEAD : Material.SKELETON_SKULL, f.mark(true, true) + ChatColor.WHITE + " " + Lang.t("menu.deploy.mate", f.name), "mate" + f.id, ok, ok ? null : f.down ? Lang.t("menu.deploy.mate-down") : Lang.t("menu.deploy.mate-busy"));
        }
        put(m, 6, icon(game.loadouts().gun(p.getUniqueId(), t.kit, force(p, t)), Lang.t("menu.deploy.kit", t.kit.label()), false, t.kit.desc(), ChatColor.YELLOW + Lang.t("menu.deploy.change")), () -> kits(p, t));
        Runnable back = () -> deploy(p);
        gun(m, 7, p, t, t.kit, "main", back);
        gun(m, 8, p, t, t.kit, t.kit.second != null ? "launcher" : "sidearm", back);
        int wait = (t.readyAt - plugin.now() + 19) / 20;
        if (pick == null) put(m, 15, icon(Material.RED_DYE, Lang.t("menu.deploy.gone"), false, Lang.t("menu.deploy.gone-desc")), null);
        else put(m, 15, icon(wait > 0 ? Material.YELLOW_DYE : Material.LIME_DYE, wait > 0 ? Lang.t("menu.deploy.wait", wait) : Lang.t("menu.deploy.here"), wait <= 0, pick.name(), Lang.t("menu.deploy.again")), () -> walk(p, t, pick.key()));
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
        mates.add(Lang.t("menu.squad.count", t.squad.name(), t.squad.members.size()));
        for (Fighter f : t.squad.members) if (f != t) mates.add(f.label(x.phase == Match.Phase.PLAYING));
        mates.add(Lang.t("menu.squad.hint"));
        put(m, 51, icon(Material.WHITE_BANNER, Lang.t("menu.squad.button"), false, mates.toArray(String[]::new)), () -> squads(p));
        put(m, 52, icon(Material.ANVIL, Lang.t("garage.name"), false, Lang.t("garage.deploy1"), Lang.t("garage.deploy2"), "", Lang.t("menu.help.name"), Lang.t("menu.help.line1"), Lang.t("menu.help.line2"), Lang.t("menu.help.line3")), () -> garage(p, null));
        put(m, 53, icon(Material.OAK_DOOR, Lang.t("menu.leave.name"), false, Lang.t("menu.leave.desc")), () -> { p.closeInventory(); game.leave(p); });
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
        put(m, slot, icon(what, name, on, ok ? on ? ChatColor.GREEN + Lang.t("menu.deploy.selected") : ChatColor.YELLOW + Lang.t("menu.deploy.pick") : ChatColor.RED + no), !ok ? null : () -> {
            if (t.pick.equals(key)) { walk(p, t, key); return; }
            t.pick = key;
            p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 0.7f, 1.3f);
            refresh(p);
        });
    }

    private boolean waiting(Player p, Trooper t) {
        if (plugin.now() >= t.readyAt) return false;
        Items.hud(p, ChatColor.YELLOW + Lang.t("menu.deploy.wait", (t.readyAt - plugin.now() + 19) / 20));
        return true;
    }

    private void walk(Player p, Trooper t, String key) {
        Match x = game.match();
        if (waiting(p, t)) return;
        x.spawns(t).stream().filter(q -> q.key().equals(key)).findFirst().ifPresentOrElse(s -> x.deploy(t, s), () -> { p.sendMessage(ChatColor.RED + Lang.t("menu.deploy.lost")); refresh(p); });
    }

    /** 出撃前の装備の画面。上段=兵科、中段=銃と近接武器、下段=ガジェット */
    private void kits(Player p, Trooper t) {
        Menu m = menu(Lang.t("menu.kits.title"));
        m.match = game.match();
        m.trooper = t;
        int i = 9;
        for (Kit k : Kit.values()) {
            put(m, i, icon(game.loadouts().gun(p.getUniqueId(), k, force(p, t)), k.label(), t.kit == k, k.desc(), t.kit == k ? Lang.t("common.selected") : Lang.t("common.click-select")), () -> { t.kit = k; game.loadouts().kit(p.getUniqueId(), k); kits(p, t); });
            i += 2;
        }
        Runnable back = () -> kits(p, t);
        gun(m, 28, p, t, t.kit, "main", back);
        if (t.kit.second != null) gun(m, 30, p, t, t.kit, "launcher", back);
        gun(m, 32, p, t, t.kit, "sidearm", back);
        gun(m, 34, p, t, t.kit, "melee", back);
        for (int n = 0; n < t.kit.items.size(); n++) gadget(m, 38 + n * 2, p, t, t.kit, n, back);
        put(m, 49, icon(Material.LIME_DYE, Lang.t("menu.deploy.back"), false), () -> deploy(p));
        p.openInventory(m.inv);
    }

    private ItemStack mapIcon(Player p) {
        return icon(Material.RECOVERY_COMPASS, Lang.t("menu.map.name"), false, Lang.t(game.loadouts().near(p.getUniqueId()) ? "menu.map.near" : "menu.map.whole"), ChatColor.YELLOW + Lang.t("menu.map.toggle"));
    }

    /** ミニマップを、自分の付近の拡大と全体で切り替える */
    void zoomMap(Player p) {
        boolean near = !game.loadouts().near(p.getUniqueId());
        game.loadouts().near(p.getUniqueId(), near);
        p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 0.7f, 1.3f);
        Items.notice(p, ChatColor.GREEN + Lang.t(near ? "menu.map.near" : "menu.map.whole"));
    }

    /** 車両1種の見出し: 場所・残り・使えない理由 */
    private ItemStack ride(Match.Ride r) {
        String name = r.type() == null ? "" : " " + plugin.defs().vehicles.get(r.type()).name();
        ItemStack st = icon(r.block() != null || r.type() == null ? Material.GRAY_DYE : r.type(), r.where() + " - " + Match.kind(r.kind()) + name, false,
                Lang.t("menu.ride.left", r.left(), r.max()), r.block() != null ? ChatColor.RED + r.block() : ChatColor.YELLOW + Lang.t("menu.ride.click"), r.type() == null ? null : ChatColor.AQUA + Lang.t("garage.right-click"));
        st.setAmount(Math.max(1, r.left()));
        return st;
    }

    /** 対戦中の /mw menu: 出撃待ちなら出撃画面、戦場では近くの置き場から車両を受け取る */
    void motorpool(Player p) {
        Match x = game.match();
        if (x == null || !(x.fighter(p.getUniqueId()) instanceof Trooper t) || x.phase != Match.Phase.PLAYING) return;
        if (!t.alive) { deploy(p); return; }
        Menu m = menu(Lang.t("menu.motorpool.title"));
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
        put(m, 45, icon(Material.WHITE_BANNER, Lang.t("menu.squad.button"), false, Lang.t("menu.squad.hint")), () -> squads(p));
        put(m, 49, icon(Material.CLOCK, Lang.t("menu.motorpool.refresh"), false), () -> motorpool(p));
        p.openInventory(m.inv);
    }

    /** 試合の外で、兵科ごとの武器を選ぶ。1列が1兵科 */
    void armory(Player p) {
        java.util.UUID u = p.getUniqueId();
        Kit now = game.loadouts().kit(u);
        Menu m = menu(Lang.t("menu.armory.title"));
        int c = 0;
        for (Kit k : Kit.values()) {
            put(m, c, icon(k == now ? Material.LIME_DYE : Material.GRAY_DYE, k.label(), k == now, k.desc(), k == now ? Lang.t("menu.armory.current") : ChatColor.YELLOW + Lang.t("menu.armory.use")), () -> {
                game.loadouts().kit(u, k);
                plugin.game().lobby().refit(p);
                p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 0.7f, 1.3f);
                armory(p);
            });
            Runnable back = () -> armory(p);
            gun(m, 9 + c, p, null, k, "main", back);
            if (k.second != null) gun(m, 18 + c, p, null, k, "launcher", back);
            int[] at = k.second != null ? new int[]{27, 36, 37} : new int[]{18, 27, 36};      // 発射器を持つ兵科は、3つ目を隣へ
            for (int i = 0; i < k.items.size(); i++) gadget(m, at[i] + c, p, null, k, i, back);
            c += 2;
        }
        gun(m, 47, p, null, now, "sidearm", () -> armory(p));
        gun(m, 49, p, null, now, "melee", () -> armory(p));
        put(m, 51, mapIcon(p), () -> { zoomMap(p); armory(p); });
        put(m, 45, garageIcon(), () -> garage(p, null));
        Map<String, Roster.Force> forces = plugin.content().forces();
        if (forces.size() > 1) {                                // アドオンの軍がある時だけ
            Roster.Force f = game.loadouts().force(u);
            List<String> l = new ArrayList<>(List.of(Lang.t("menu.armory.force-desc")));
            for (Roster.Force x : forces.values()) l.add((x.id().equals(f.id()) ? ChatColor.GREEN + "▶ " : ChatColor.GRAY + "・") + x.label());
            l.add(ChatColor.YELLOW + Lang.t("menu.armory.force-turn"));
            java.util.function.IntConsumer turn = n -> { game.loadouts().turn(u, n); plugin.game().lobby().refit(p); p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 0.7f, 1.3f); armory(p); };
            put(m, 46, icon(Material.FILLED_MAP, Lang.t("menu.armory.force", f.label()), !f.id().isEmpty(), l.toArray(String[]::new)), () -> turn.accept(1));
            m.alt.put(46, () -> turn.accept(-1));
        }
        if (game.match() == null || game.match().fighter(u) == null) put(m, 53, icon(Material.NETHER_STAR, Lang.t("menu.open.name"), false, Lang.t("menu.open.desc")), () -> main(p));
        p.openInventory(m.inv);
    }

    /** いま選んでいる武器。what = main(主武器) / second(発射器) / sidearm(拳銃) / melee(近接武器)。拳銃と近接武器は全部の兵科で共通 */
    private String chosen(Player p, Trooper t, Kit k, String what) {
        Loadouts l = game.loadouts();
        Roster.Force f = force(p, t);
        return switch (what) {
            case "launcher" -> l.second(p.getUniqueId(), k, f);
            case "sidearm" -> l.sidearm(p.getUniqueId(), t == null ? null : t.side, f);
            case "melee" -> l.melee(p.getUniqueId(), f);
            default -> l.gun(p.getUniqueId(), k, f);
        };
    }

    /** 装備を選ぶ軍。試合の外では本人が選んだ軍 */
    private Roster.Force force(Player p, Trooper t) { return t == null || game.match() == null ? game.loadouts().force(p.getUniqueId()) : game.match().roster.of(t.side); }

    private void choose(Player p, Trooper t, Kit k, String what, String id) {
        Loadouts l = game.loadouts();
        Roster.Force f = force(p, t);
        switch (what) {
            case "sidearm" -> l.sidearm(p.getUniqueId(), id, f);
            case "melee" -> l.melee(p.getUniqueId(), id, f);
            default -> l.choose(p.getUniqueId(), k, what.equals("launcher"), id, f);
        }
    }

    private void gun(Menu m, int slot, Player p, Trooper t, Kit k, String what, Runnable back) {
        ItemStack st = game.loadouts().build(p.getUniqueId(), chosen(p, t, k, what));
        List<String> l = new ArrayList<>(List.of("", ChatColor.YELLOW + Lang.t("menu.gun.pick-" + what)));
        if (!what.equals("melee")) l.add(ChatColor.GRAY + Lang.t("menu.gun.parts"));
        put(m, slot, note(st, l), () -> guns(p, t, k, what, 0, back));
        if (!what.equals("melee")) m.alt.put(slot, () -> plugin.gunsmith().open(p, chosen(p, t, k, what), () -> { if (t == null) plugin.game().lobby().refit(p); back.run(); }));
    }

    /** 説明の後ろに行を足す */
    private static ItemStack note(ItemStack st, List<String> more) {
        ItemMeta im = st.getItemMeta();
        List<String> l = im.hasLore() ? new ArrayList<>(im.getLore()) : new ArrayList<>();
        l.addAll(more);
        im.setLore(l);
        st.setItemMeta(im);
        return st;
    }

    private void guns(Player p, Trooper t, Kit k, String what, int page, Runnable back) {
        boolean melee = what.equals("melee");
        List<String> cls = switch (what) { case "launcher" -> List.of(k.second); case "sidearm" -> List.of("pistol"); default -> k.guns; };
        List<Defs.ItemDef> all = plugin.defs().items.values().stream().filter(d -> force(p, t).allows(d) && (melee ? d.type().equals("melee") : d.type().equals("gun") && cls.contains(d.data().getString("class", ""))))
                .sorted(java.util.Comparator.comparingInt(d -> cls.indexOf(d.data().getString("class", "")))).toList();
        Menu m = menu(Lang.t("menu.gun.title-" + what, k.label(), page + 1, (all.size() - 1) / 45 + 1));
        if (t != null) m.match = game.match();
        m.trooper = t;
        String cur = chosen(p, t, k, what);
        List<Stats.Stat> base = melee ? null : Stats.gun(plugin, cur, "");
        for (int i = 0; i < 45 && page * 45 + i < all.size(); i++) {
            Defs.ItemDef d = all.get(page * 45 + i);
            ItemStack st = game.loadouts().build(p.getUniqueId(), d.id());
            ItemMeta im = st.getItemMeta();
            List<String> l = new ArrayList<>();
            if (melee) {
                l.addAll(im.getLore());
                l.add(ChatColor.GRAY + Lang.t("menu.gun.swing", Items.num(d.data().getDouble("speed", 2))));
            } else {
                l.add(ChatColor.GRAY + Armory.className(d.data().getString("class")) + "  " + d.desc());
                l.addAll(Stats.lines(Stats.gun(plugin, d.id(), ""), d.id().equals(cur) ? null : base));
            }
            l.add(d.id().equals(cur) ? ChatColor.GREEN + Lang.t("common.selected") : ChatColor.YELLOW + Lang.t("common.click-select"));
            if (!melee) l.add(ChatColor.GRAY + Lang.t("menu.gun.parts"));
            im.setLore(l);
            if (d.id().equals(cur)) im.setEnchantmentGlintOverride(true);
            st.setItemMeta(im);
            put(m, i, st, () -> { choose(p, t, k, what, d.id()); if (t == null) plugin.game().lobby().refit(p); back.run(); });
            if (!melee) m.alt.put(i, () -> plugin.gunsmith().open(p, d.id(), () -> guns(p, t, k, what, page, back)));
        }
        if (page > 0) put(m, 45, picture(icon(Material.ARROW, Lang.t("common.prev"), false), "ui_prev"), () -> guns(p, t, k, what, page - 1, back));
        if ((page + 1) * 45 < all.size()) put(m, 53, picture(icon(Material.ARROW, Lang.t("common.next"), false), "ui_next"), () -> guns(p, t, k, what, page + 1, back));
        put(m, 49, icon(Material.BARRIER, Lang.t("common.back"), false), back);
        p.openInventory(m.inv);
    }

    // ---- ガジェット
    private ItemStack gadget(Player p, String g, List<String> more, Trooper t) {
        ItemStack st = plugin.items().create(force(p, t).item(plugin.defs(), Kit.id(g)));
        if (st == null) return null;
        st.setAmount(Kit.count(g));
        return note(st, more);
    }

    private void gadget(Menu m, int slot, Player p, Trooper t, Kit k, int no, Runnable back) {
        ItemStack st = gadget(p, game.loadouts().gadgets(p.getUniqueId(), k).get(no), List.of("", ChatColor.YELLOW + Lang.t("menu.gadget.pick")), t);
        if (st != null) put(m, slot, st, () -> gadgets(p, t, k, no, back));
    }

    /** ガジェット1枠の選択。ほかの枠に入れた物は選べない */
    private void gadgets(Player p, Trooper t, Kit k, int no, Runnable back) {
        Menu m = menu(Lang.t("menu.gadget.title", k.label(), no + 1));
        if (t != null) m.match = game.match();
        m.trooper = t;
        List<String> on = game.loadouts().gadgets(p.getUniqueId(), k);
        int i = 0;
        for (String g : k.gadgets()) {
            boolean cur = g.equals(on.get(no)), used = !cur && on.contains(g);
            ItemStack st = gadget(p, g, List.of("", cur ? ChatColor.GREEN + Lang.t("common.selected") : used ? ChatColor.RED + Lang.t("menu.gadget.used") : ChatColor.YELLOW + Lang.t("common.click-select")), t);
            if (st == null) continue;
            if (cur) { ItemMeta im = st.getItemMeta(); im.setEnchantmentGlintOverride(true); st.setItemMeta(im); }
            put(m, i++, st, used ? null : () -> { game.loadouts().gadget(p.getUniqueId(), k, no, Kit.id(g)); back.run(); });
        }
        put(m, 49, icon(Material.BARRIER, Lang.t("common.back"), false), back);
        p.openInventory(m.inv);
    }

    // ------------------------------------------------------------ 車両の装備
    private ItemStack garageIcon() { return icon(Material.ANVIL, Lang.t("garage.name"), false, Lang.t("garage.desc1"), Lang.t("garage.desc2")); }

    private Trooper tie(Menu m, Player p) {
        if (!(game.fighter(p) instanceof Trooper t)) return null;
        m.match = game.match();
        m.trooper = t;
        return t;
    }

    private static String type(Defs.ItemDef d) { return d.data().getString("class", "other"); }

    /** 車両の一覧。上2段が分類 */
    void garage(Player p, String wish) {
        Match now = game.match();
        String era = now != null && now.fighter(p.getUniqueId()) != null ? now.roster.era() : game.loadouts().force(p.getUniqueId()).era();
        List<Defs.ItemDef> all = plugin.defs().vehicles.values().stream().filter(v -> v.drive() != Defs.Drive.DOG && v.era().equals(era)).map(v -> plugin.defs().items.get(v.id())).toList();
        List<String> tabs = new ArrayList<>(Armory.CLASSES.keySet().stream().filter(c -> all.stream().anyMatch(d -> type(d).equals(c))).toList());
        if (all.stream().anyMatch(d -> type(d).equals("other"))) tabs.add("other");
        if (tabs.isEmpty()) return;
        String cls = tabs.contains(wish) ? wish : tabs.getFirst();
        Menu m = menu(Lang.t("garage.title"));
        Trooper t = tie(m, p);
        for (int i = 0; i < Math.min(18, tabs.size()); i++) {
            String c = tabs.get(i);
            boolean other = c.equals("other");
            String look = other ? "field_gun" : Armory.CLASSES.get(c);
            put(m, i, icon(plugin.defs().items.containsKey(look) ? look : Material.PAPER, other ? Lang.t("garage.other") : Armory.className(c), c.equals(cls)), () -> garage(p, c));
        }
        int i = 18;
        for (Defs.ItemDef d : all) {
            if (!type(d).equals(cls)) continue;
            if (i == 45) break;
            String on = game.loadouts().gear(p.getUniqueId(), d.id());
            List<String> l = new ArrayList<>(List.of(d.desc()));
            for (String g : Items.parse(on).values()) l.add(ChatColor.GREEN + "・" + plugin.defs().gears.get(g).name());
            l.add(ChatColor.YELLOW + Lang.t("garage.open"));
            put(m, i++, icon(d.id(), d.name(), !on.isEmpty(), l.toArray(String[]::new)), () -> outfit(p, d.id(), null));
        }
        put(m, 49, icon(Material.BARRIER, Lang.t("common.back"), false), () -> { if (t == null) armory(p); else if (t.alive || t.down) p.closeInventory(); else deploy(p); });
        p.openInventory(m.inv);
    }

    /** 1台の装備。上段が枠、下が選べる物 */
    void outfit(Player p, String id, String wish) {
        Defs defs = plugin.defs();
        Defs.VehicleDef base = defs.vehicles.get(id);
        if (base == null || base.drive() == Defs.Drive.DOG) return;
        java.util.UUID u = p.getUniqueId();
        Map<String, List<Defs.Gear>> can = new java.util.LinkedHashMap<>();
        for (String s : Defs.GEAR) can.put(s, defs.gears.values().stream().filter(g -> g.slot().equals(s) && defs.fits(base, g)).toList());
        String slot = wish != null && can.containsKey(wish) ? wish : can.keySet().stream().filter(s -> !can.get(s).isEmpty()).findFirst().orElse("primary");
        String on = game.loadouts().gear(u, id);
        Map<String, String> now = Items.parse(on);
        Defs.VehicleDef cur = defs.vehicle(id, on);
        Menu m = menu(Lang.t("garage.outfit", base.name()));
        tie(m, p);
        List<String> l = new ArrayList<>(Stats.lines(Stats.vehicle(cur), Stats.vehicle(base)));
        for (Defs.Weapon w : cur.weapons()) l.add("・" + w.name());
        put(m, 0, icon(id, base.name(), false, l.toArray(String[]::new)), null);
        int c = 2;
        for (Map.Entry<String, List<Defs.Gear>> e : can.entrySet()) {
            Defs.Gear g = defs.gears.get(now.getOrDefault(e.getKey(), ""));
            boolean none = e.getValue().isEmpty();
            put(m, c++, icon(none ? Material.GRAY_DYE : g == null ? Material.LIGHT_GRAY_DYE : g.icon(), Defs.gearSlot(e.getKey()), e.getKey().equals(slot),
                    none ? Lang.t("garage.cannot") : g == null ? Lang.t("garage.standard") : ChatColor.GREEN + g.name(), none ? null : Lang.t("garage.choices", e.getValue().size())), none ? null : () -> outfit(p, id, e.getKey()));
        }
        if (!on.isEmpty()) put(m, 8, icon(Material.WATER_BUCKET, Lang.t("garage.reset"), false), () -> {
            for (String s : Defs.GEAR) game.loadouts().gear(u, id, s, null);
            fitted(p, id);
            outfit(p, id, slot);
        });
        put(m, 18, icon(Material.LIGHT_GRAY_DYE, Lang.t("garage.standard"), !now.containsKey(slot), Lang.t("garage.nothing"), now.containsKey(slot) ? ChatColor.YELLOW + Lang.t("garage.click-remove") : Lang.t("common.selected")), () -> pick(p, id, slot, null));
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
            t.add(sel ? ChatColor.GREEN + Lang.t("common.selected") : ChatColor.YELLOW + Lang.t("menu.deploy.pick"));
            put(m, i++, icon(g.icon(), g.name(), sel, t.toArray(String[]::new)), () -> pick(p, id, slot, g.id()));
        }
        put(m, 49, icon(Material.BARRIER, Lang.t("garage.back"), false), () -> garage(p, type(defs.items.get(id))));
        p.openInventory(m.inv);
    }

    private void pick(Player p, String id, String slot, String gear) {
        game.loadouts().gear(p.getUniqueId(), id, slot, gear);
        fitted(p, id);
        outfit(p, id, slot);
    }

    private void fitted(Player p, String id) {
        p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 0.7f, 1.3f);
        if (plugin.vehicles().refit(p, id) > 0) Items.hud(p, ChatColor.GREEN + Lang.t("garage.fitted", plugin.defs().vehicles.get(id).name()));
    }

    // ------------------------------------------------------------ 無線
    /** 簡易チャット。上段=分隊への指示、中段=自軍への報告、下段=返事 */
    void radio(Player p) {
        Match x = game.match();
        if (x == null || !(x.fighter(p.getUniqueId()) instanceof Trooper t) || x.phase != Match.Phase.PLAYING || !t.alive && !t.down) return;
        Menu m = new Menu();
        m.inv = Bukkit.createInventory(m, 27, Lang.t(t.squad.leader() == t ? "menu.radio.title-leader" : "menu.radio.title"));
        m.match = x;
        m.trooper = t;
        for (Radio.Call c : Radio.Call.values()) put(m, c.slot, icon(c.icon, c.text(), false, c.desc(), c.side ? Lang.t("menu.radio.to-side") : Lang.t("menu.radio.to-squad")), () -> { p.closeInventory(); Radio.send(plugin, x, t, c); });
        put(m, 8, icon(Material.WHITE_BANNER, Lang.t("menu.radio.squads"), false), () -> squads(p));
        put(m, 26, mapIcon(p), () -> { zoomMap(p); radio(p); });
        p.openInventory(m.inv);
    }

    // ------------------------------------------------------------ 分隊
    void squads(Player p) {
        Match x = game.match();
        if (x == null || !(x.fighter(p.getUniqueId()) instanceof Trooper t)) return;
        Menu m = menu(Lang.t("menu.squad.title", t.side.label()));
        m.match = x;
        m.trooper = t;
        int i = 0;
        for (Squad q : x.squads.get(t.side)) {
            List<String> l = new ArrayList<>();
            for (Fighter f : q.members) l.add((f == q.leader() ? "★ " : "・") + f.label(x.phase == Match.Phase.PLAYING) + ChatColor.GRAY + (f instanceof Bot ? " (NPC)" : "") + "  " + Lang.t("menu.squad.score", f.score));
            if (q.closed) l.add(Lang.t("menu.squad.no-npc"));
            Flag g = q.order != null ? q.order : q.goal;
            if (g != null) l.add(Lang.t(q.order != null ? "menu.squad.order" : "menu.squad.goal", g.key, g.name()));
            l.add(t.squad == q ? Lang.t("menu.squad.member") : q.members.stream().allMatch(f -> f instanceof Trooper) && q.full() ? Lang.t("menu.squad.full") : ChatColor.YELLOW + (q.closed ? Lang.t("menu.squad.join") : Lang.t("menu.squad.join-swap")));
            if (i == 18) i = 27;            // 18〜26 は指示の段
            if (i > 44) break;
            put(m, i++, icon(t.side.wool, Lang.t("menu.squad.name", q.name()), t.squad == q, l.toArray(String[]::new)), () -> {
                if (t.down) { p.sendMessage(ChatColor.RED + Lang.t("menu.squad.downed")); return; }
                if (x.assign(t, q)) p.playSound(p, "modernwarfare:gun.aim", SoundCategory.MASTER, 1, 1.2f); else p.sendMessage(ChatColor.RED + Lang.t("party.full"));
                squads(p);
            });
        }
        if (t.squad != null && t.squad.leader() == t) {
            i = 18;
            put(m, i++, icon(Material.BARRIER, Lang.t("menu.squad.cancel"), t.squad.order == null, Lang.t("menu.squad.follow")), () -> { t.squad.order = null; t.squad.rethink = 0; squads(p); });
            for (Flag g : x.flags) if (g.open) put(m, i++, icon(g.owner == null ? Material.WHITE_WOOL : g.owner.wool, Lang.t("menu.squad.go", g.key, g.name()), t.squad.order == g,
                    g.owner == t.side ? Lang.t("menu.squad.defend") : Lang.t("menu.squad.attack")), () -> {
                t.squad.order = g;
                for (Fighter f : t.squad.members) if (f instanceof Trooper o && o.player() != null) Lang.send(o.player(), () -> ChatColor.GREEN + Lang.t("menu.squad.ordered", g.key, g.name()));
                squads(p);
            });
        } else put(m, 18, icon(Material.BOOK, Lang.t("menu.squad.leader-only"), false), null);
        put(m, 45, icon(t.side.other().wool, Lang.t("menu.squad.switch-side", t.side.other().label()), false, Lang.t("menu.squad.switch-warn")), () -> { p.closeInventory(); if (x.phase == Match.Phase.PLAYING) x.switchSide(t); });
        if (!t.alive && !t.down) put(m, 49, icon(Material.RED_BED, Lang.t("menu.deploy.back"), false), () -> deploy(p));
        put(m, 53, icon(Material.OAK_DOOR, Lang.t("menu.leave.name"), false, Lang.t("menu.leave.desc")), () -> { p.closeInventory(); game.leave(p); });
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
            if (m.trooper == null || game.match() == m.match && m.match.fighter(id) == m.trooper) Lang.as(Bukkit.getPlayer(id), r);
        });
    }
}
