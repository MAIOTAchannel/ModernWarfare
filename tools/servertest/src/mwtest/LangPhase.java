package mwtest;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import work.maiotanet.modernwarfare.api.ModernWarfareApi;
import work.maiotanet.modernwarfare.api.MwMode;
import work.maiotanet.modernwarfare.api.MwTeam;

import java.lang.reflect.Method;
import java.util.*;
import java.util.function.Supplier;

/** プレイヤーごとの言語の試験。config.yml に language も language-per-player も無い(1.0.3 の設定と同じ)状態で動かす */
final class LangPhase {
    private final MWTest t;
    private ModernWarfareApi api;
    private Player buddy;
    private Class<?> lang;
    private String ammoBefore;
    private ItemStack[] kept;
    private ItemStack ammo;
    private int total;
    private org.bukkit.entity.Item drop;

    LangPhase(MWTest t) { this.t = t; }

    private static boolean jp(String s) { return s != null && s.codePoints().anyMatch(c -> c != 0x30fb && c >= 0x3040 && c <= 0x30ff || c >= 0x4e00 && c <= 0x9fff); }

    private Object lang(String name, Class<?>[] types, Object... a) {
        try { Method m = lang.getDeclaredMethod(name, types); m.setAccessible(true); return m.invoke(null, a); }
        catch (java.lang.reflect.InvocationTargetException e) { throw (RuntimeException) e.getCause(); }
        catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    /** いまの見る人の言語で「戻る」 */
    private String back() { return (String) lang("t", new Class[]{String.class, Object[].class}, "common.back", new Object[0]); }
    private void as(Player p, Runnable r) { lang("as", new Class[]{Player.class, Runnable.class}, p, r); }

    private void locale(Player x, String code) {
        ((org.bukkit.craftbukkit.entity.CraftPlayer) x).getHandle().updateOptions(t.info(code));
    }
    private String of(Player x) { return api.language(x); }

    private static List<String> text(ItemStack st) {
        List<String> l = new ArrayList<>();
        if (st == null || !st.hasItemMeta()) return l;
        if (st.getItemMeta().hasItemName()) l.add(st.getItemMeta().getItemName());
        if (st.getItemMeta().hasLore()) l.addAll(st.getItemMeta().getLore());
        return l;
    }
    /** 開いている画面の題と、すべての物の名前・説明 */
    private static List<String> screen(Player x) {
        List<String> l = new ArrayList<>(List.of(ChatColor.stripColor(x.getOpenInventory().getTitle())));
        for (ItemStack st : x.getOpenInventory().getTopInventory().getContents()) for (String s : text(st)) l.add(ChatColor.stripColor(s));
        return l;
    }
    private static String records(ItemStack st) {
        var c = st.getItemMeta().getPersistentDataContainer();
        StringBuilder b = new StringBuilder();
        for (NamespacedKey k : c.getKeys().stream().sorted(Comparator.comparing(NamespacedKey::toString)).toList()) {
            Object v = c.has(k, PersistentDataType.STRING) ? c.get(k, PersistentDataType.STRING) : c.has(k, PersistentDataType.INTEGER) ? c.get(k, PersistentDataType.INTEGER) : "?";
            b.append(k).append('=').append(v).append(' ');
        }
        return b.toString();
    }
    private ItemStack find(Player x, String id) {
        for (ItemStack st : x.getInventory().getContents()) if (st != null && api.item(st).map(i -> i.id().equals(id)).orElse(false)) return st;
        return null;
    }
    private List<String> got(Player x) { return t.client(x).got; }

    /** x に見えている、世界の空中の文字(空でないもの) */
    private List<String> signs(Player x) {
        List<String> l = new ArrayList<>();
        for (TextDisplay d : x.getWorld().getEntitiesByClass(TextDisplay.class)) if (x.canSee((Entity) d) && !d.getText().isBlank()) l.add(ChatColor.stripColor(d.getText()));
        return l;
    }
    private void signsIn(Player x, boolean japanese, String name) {
        List<String> l = signs(x);
        boolean ok = !l.isEmpty() && (japanese ? l.stream().anyMatch(LangPhase::jp) : l.stream().noneMatch(LangPhase::jp));
        t.check(name, ok, l.size() + " " + l.stream().filter(s -> jp(s) != japanese).limit(4).toList());
    }

    void run() {
        t.locale = "ja_jp";
        t.join();
        t.then(3, () -> {
            api = Bukkit.getServicesManager().load(ModernWarfareApi.class);
            try { lang = t.mw.getClass().getClassLoader().loadClass("work.maiotanet.modernwarfare.Lang"); } catch (ClassNotFoundException e) { throw new RuntimeException(e); }
            var c = ((org.bukkit.plugin.java.JavaPlugin) t.mw).getConfig();
            t.check("項目の無い config.yml でも language-per-player は true", !c.contains("language-per-player", true) && !c.contains("language", true) && c.getBoolean("language-per-player") && "ja_jp".equals(c.getString("language")), c.getString("language") + " " + c.getBoolean("language-per-player"));
            t.locale = "en_us";
            buddy = t.fake("Buddy");
        });
        t.then(3, () -> {
            t.check("クライアントの言語に合わせる", of(t.p).equals("ja_jp") && of(buddy).equals("en_us"), of(t.p) + " " + of(buddy));
            locale(buddy, "en_gb");
        });
        t.then(3, () -> {
            t.check("地域違いは同じ言語の訳を使う", of(buddy).equals("en_us"), of(buddy));
            locale(buddy, "de_de");
        });
        t.then(3, () -> {
            t.check("訳の無い言語はサーバーの言語", of(buddy).equals("ja_jp"), of(buddy));
            got(buddy).clear();
            buddy.performCommand("mw lang EN-gb");
        });
        t.then(3, () -> {
            var key = new NamespacedKey("modernwarfare", "lang");
            t.check("本人が選ぶ(権限の無い人も)", !buddy.isOp() && of(buddy).equals("en_us") && "en_us".equals(buddy.getPersistentDataContainer().get(key, PersistentDataType.STRING))
                    && got(buddy).stream().anyMatch(s -> s.contains("English") && !jp(s)), of(buddy) + " " + got(buddy));
            locale(buddy, "ja_jp");
        });
        t.then(3, () -> {
            t.check("選んだ言語はクライアントの言語より優先", of(buddy).equals("en_us"), of(buddy));
            lang("forget", new Class[]{UUID.class}, buddy.getUniqueId());
            t.check("覚え直しても選択が残る", of(buddy).equals("en_us"), of(buddy));
            got(buddy).clear();
            buddy.performCommand("mw lang xx_yy");
        });
        t.then(3, () -> {
            t.check("訳の無い言語は選べない", of(buddy).equals("en_us") && got(buddy).stream().anyMatch(s -> s.contains("xx_yy")), got(buddy));
            got(buddy).clear();
            buddy.performCommand("mw lang");
        });
        t.then(3, () -> {
            t.check("一覧を出す", got(buddy).stream().anyMatch(s -> s.contains("日本語")) && got(buddy).stream().anyMatch(s -> s.contains("English")), got(buddy));
            buddy.performCommand("mw lang auto");
        });
        t.then(3, () -> {
            t.check("auto で自動へ戻る", of(buddy).equals("ja_jp") && buddy.getPersistentDataContainer().getKeys().stream().noneMatch(k -> k.getKey().equals("lang")), of(buddy));
            locale(buddy, "en_us");
        });
        // 範囲
        t.then(3, () -> {
            String ja = back();
            String[] seen = new String[4];
            as(buddy, () -> {
                seen[0] = back();
                try { as(t.p, () -> { throw new IllegalStateException("test"); }); } catch (IllegalStateException ignored) { }
                seen[1] = back();
                as(t.p, () -> seen[2] = back());
                Thread th = new Thread(() -> seen[3] = back());
                th.start();
                try { th.join(); } catch (InterruptedException e) { throw new RuntimeException(e); }
            });
            t.check("範囲の中は見る人の言語・例外の後も戻る", ja.equals("戻る") && !jp(seen[0]) && seen[1].equals(seen[0]) && seen[2].equals(ja) && back().equals(ja), ja + " " + Arrays.toString(seen));
            t.check("別のスレッドは見る人を拾わない", seen[3].equals(ja), seen[3]);
            // アイテム
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mw give m4a1 Buddy");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mw give medkit Buddy");
        });
        t.then(3, () -> {
            ItemStack gun = find(buddy, "m4a1"), kit = find(buddy, "medkit");
            t.check("渡す相手の言語で作る", gun != null && kit != null && text(gun).stream().noneMatch(LangPhase::jp) && text(kit).stream().noneMatch(LangPhase::jp), text(gun) + " " + text(kit));
            t.check("API の名前はサーバーの言語", api.item("medkit").map(i -> jp(i.name()) || jp(i.description())).orElse(false), api.item("medkit"));
            int slot = buddy.getInventory().first(gun);
            MWTest.call(t.items, "setAmmo", gun, 7);
            buddy.getInventory().setItem(slot, gun);
            ammoBefore = records(buddy.getInventory().getItem(slot));
            buddy.performCommand("mw lang ja_jp");
        });
        t.then(3, () -> {
            ItemStack gun = find(buddy, "m4a1"), kit = find(buddy, "medkit");
            t.check("言語を変えると名前と説明が変わる", text(gun).stream().anyMatch(LangPhase::jp) && text(kit).stream().anyMatch(LangPhase::jp), text(gun) + " " + text(kit));
            t.check("弾数と記録は残る", (int) MWTest.call(t.items, "ammo", gun) == 7 && records(gun).equals(ammoBefore), ammoBefore + " / " + records(gun));
            // 他人から拾う
            buddy.performCommand("mw lang en_us");
        });
        t.then(3, () -> {
            var inv = t.p.getInventory();
            kept = inv.getContents();
            for (int n = 0; n < 36; n++) inv.setItem(n, new ItemStack(Material.STONE, 64));
            t.p.performCommand("mw lang en_us");
            ammo = api.createItem("rifle_mag");          // サーバーの言語(日本語)で作られる
            int max = ammo.getMaxStackSize();
            ItemStack held = ammo.clone();
            held.setAmount(max - 4);
            inv.setItem(5, held);
            ItemStack ground = ammo.clone();
            ground.setAmount(Math.min(10, max));
            total = held.getAmount() + ground.getAmount();
            drop = t.p.getWorld().dropItem(t.p.getLocation(), ground);
            drop.setPickupDelay(0);
            ((net.minecraft.world.entity.item.ItemEntity) ((org.bukkit.craftbukkit.entity.CraftEntity) drop).getHandle()).playerTouch(((org.bukkit.craftbukkit.entity.CraftPlayer) t.p).getHandle());
            drop.setPickupDelay(32767);
        });
        t.then(3, () -> {
            ItemStack st = t.p.getInventory().getItem(5);
            int left = drop.isValid() ? drop.getItemStack().getAmount() : 0;
            t.check("一部だけ拾っても個数が減らない", st.getAmount() == ammo.getMaxStackSize() && st.getAmount() + left == total, st.getAmount() + "+" + left + "/" + total);
            t.check("拾った物は拾った人の言語になる", text(st).stream().noneMatch(LangPhase::jp), text(st));
            drop.remove();
            t.p.getInventory().setContents(kept);
            t.p.performCommand("mw lang auto");
            // 選んだ言語は入り直しても残る。本物の接続と同じ順(ログイン → クライアントの設定 → 保存した記録の読み込み → 参加)で試す
            Player again = t.fake("Again", x -> {
                try { Bukkit.getPluginManager().callEvent(new org.bukkit.event.player.PlayerLoginEvent(x, "localhost", java.net.InetAddress.getLoopbackAddress())); }
                catch (RuntimeException e) { throw new IllegalStateException(e); }
                locale(x, "ja_jp");
                x.getPersistentDataContainer().set(new NamespacedKey("modernwarfare", "lang"), PersistentDataType.STRING, "en_us");
            }, "en_us");
            t.check("選んだ言語は入り直しても残る", of(again).equals("en_us"), of(again));
            again.performCommand("mw lang auto");
            t.check("自動に戻すとクライアントの言語", of(again).equals("ja_jp"), of(again));
            again.kickPlayer("");
        });
        t.then(3, () -> {
            // 2人へ届く文
            got(t.p).clear(); got(buddy).clear();
            Object game = MWTest.call(t.mw, "game");
            MWTest.call(game, "createParty", t.p);
            MWTest.call(game, "joinParty", buddy, MWTest.call(game, "party", t.p.getUniqueId()));
        });
        t.then(3, () -> {
            t.check("分隊の知らせは各自の言語", got(t.p).stream().anyMatch(s -> s.contains("Buddy が分隊に入りました")) && got(buddy).stream().anyMatch(s -> s.contains("Buddy")) && got(buddy).stream().noneMatch(LangPhase::jp), got(t.p) + " " + got(buddy));
            // 待機ワールド
            t.p.performCommand("mw lobby");
            buddy.performCommand("mw lobby");
        });
        t.then(20, () -> {
            t.check("待機ワールドの道具", t.p.getWorld() == buddy.getWorld() && text(t.p.getInventory().getItem(2)).stream().anyMatch(LangPhase::jp) && text(buddy.getInventory().getItem(2)).stream().noneMatch(LangPhase::jp), text(t.p.getInventory().getItem(2)) + " " + text(buddy.getInventory().getItem(2)));
        });
        // 車両の装備。英語の人が先に開いても、日本語の人の画面に英語が残らない
        t.then(3, () -> {
            for (Player x : List.of(buddy, t.p)) {
                MWTest.call(MWTest.call(MWTest.call(t.mw, "game"), "loadouts"), "gear", x.getUniqueId(), "m1a2", "primary", "shell_ap");
                x.performCommand("mw garage m1a2");
            }
        });
        t.then(3, () -> {
            List<String> en = screen(buddy), ja = screen(t.p);
            t.check("車両装備の画面は英語の人には英語", en.size() > 20 && en.stream().noneMatch(LangPhase::jp), en.stream().filter(LangPhase::jp).limit(5).toList() + " " + en.stream().limit(3).toList());
            t.check("装備を付けた武器の名前も英語", en.stream().anyMatch(s -> s.contains("(AP)")), en.stream().filter(s -> s.startsWith("・")).limit(4).toList());
            t.check("日本語の人には日本語", ja.getFirst().startsWith("装備 - ") && ja.stream().anyMatch(s -> s.contains("・徹甲")), ja.stream().limit(12).toList());
            t.p.closeInventory(); buddy.performCommand("mw garage");
        });
        t.then(3, () -> {
            List<String> en = screen(buddy);
            t.check("車両の一覧も英語", en.size() > 20 && en.stream().noneMatch(LangPhase::jp), en.stream().filter(LangPhase::jp).limit(5).toList());
            buddy.closeInventory();
        });
        t.then(40, () -> {
            signsIn(t.p, true, "看板は日本語の人には日本語");
            signsIn(buddy, false, "看板は英語の人には英語");
            buddy.performCommand("mw lang ja_jp");
        });
        t.then(5, () -> {
            signsIn(buddy, true, "言語を変えると看板も変わる");
            t.check("言語を変えると道具も変わる", text(buddy.getInventory().getItem(2)).stream().anyMatch(LangPhase::jp), text(buddy.getInventory().getItem(2)));
            buddy.performCommand("mw lang en_us");
        });
        // 対戦
        t.then(3, () -> {
            got(t.p).clear(); got(buddy).clear(); t.client(t.p).titles.clear(); t.client(buddy).titles.clear();
            t.check("試合を開く", api.startMatch(t.p, "steppe", MwMode.CONQUEST, 4), "");
            api.joinMatch(buddy, api.match().orElseThrow().fighter(t.p.getUniqueId()).orElseThrow().team());
        });
        t.then(1, () -> t.await(() -> api.match().isEmpty() || api.match().get().phase() == work.maiotanet.modernwarfare.api.MwMatch.Phase.PLAYING));
        t.then(60, () -> {
            t.check("開始の知らせは各自の言語", got(t.p).stream().anyMatch(s -> jp(s)) && got(buddy).stream().noneMatch(LangPhase::jp) && !got(buddy).isEmpty(), got(buddy).stream().filter(LangPhase::jp).limit(4).toList());
            signsIn(t.p, true, "旗の文字は日本語の人には日本語");
            signsIn(buddy, false, "旗の文字は英語の人には英語");
            List<String> a = t.client(t.p).titles, b = t.client(buddy).titles;
            t.check("右の情報欄の題は各自の言語", !a.isEmpty() && !b.isEmpty() && jp(a.getLast()) && !jp(b.getLast()), a + " " + b);
            // 出撃させて無線を使う
            Object match = MWTest.call(MWTest.call(t.mw, "game"), "match");
            for (Player x : List.of(t.p, buddy)) {
                Object tr = MWTest.call(match, "fighter", x.getUniqueId());
                if (!(boolean) MWTest.get2(tr, "alive")) MWTest.call(match, "deploy", tr, ((List<?>) MWTest.call(match, "spawns", tr)).getFirst());
            }
        });
        t.then(40, () -> {
            got(t.p).clear(); got(buddy).clear();
            t.p.performCommand("mw radio attack");
        });
        t.then(3, () -> {
            t.check("無線は各自の言語", got(t.p).stream().anyMatch(LangPhase::jp) && !got(buddy).isEmpty() && got(buddy).stream().noneMatch(LangPhase::jp), got(t.p) + " " + got(buddy));
            buddy.performCommand("mw lang ja_jp");
        });
        t.then(30, () -> {
            signsIn(buddy, true, "試合中に言語を変えると旗の文字も変わる");
            t.check("情報欄の題も変わる", jp(t.client(buddy).titles.getLast()), t.client(buddy).titles.getLast());
            buddy.performCommand("mw lang en_us");
            api.stopMatch();
        });
        // 無効にした場合
        t.then(5, () -> {
            var plugin = (org.bukkit.plugin.java.JavaPlugin) t.mw;
            plugin.getConfig().set("language-per-player", false);
            MWTest.call(t.mw, "refresh");
            got(buddy).clear();
            buddy.performCommand("mw lang en_us");
        });
        t.then(3, () -> {
            t.check("language-per-player: false なら全員サーバーの言語", of(buddy).equals("ja_jp") && of(t.p).equals("ja_jp") && got(buddy).stream().anyMatch(s -> s.contains("無効")), of(buddy) + " " + got(buddy));
            ((org.bukkit.plugin.java.JavaPlugin) t.mw).getConfig().set("language-per-player", true);
            MWTest.call(t.mw, "refresh");
            t.check("戻すと選択が生きている", of(buddy).equals("en_us"), of(buddy));
        });
    }
}
