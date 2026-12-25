package mwtest;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import work.maiotanet.modernwarfare.api.*;
import work.maiotanet.modernwarfare.api.event.*;

import java.io.File;
import java.util.*;

/** 公開 API・見本のアドオン・言語ファイルの試験。言語は、同梱の訳が無い fr_fr で動かす(run.sh) */
final class ApiPhase implements Listener {
    private final MWTest t;
    private final Map<String, Integer> seen = new TreeMap<>();
    private ModernWarfareApi api;
    private MwVehicle tank;
    private MwFighter victim;
    private boolean deny;
    private Object winner = "未";
    private boolean stopOnKill;

    ApiPhase(MWTest t) { this.t = t; }

    private static boolean jp(String s) { return s != null && s.codePoints().anyMatch(c -> c != 0x30fb && c >= 0x3040 && c <= 0x30ff || c >= 0x4e00 && c <= 0x9fff); }
    private static List<String> text(ItemStack st) {
        List<String> l = new ArrayList<>();
        if (st == null || !st.hasItemMeta()) return l;
        if (st.getItemMeta().hasItemName()) l.add(st.getItemMeta().getItemName());
        if (st.getItemMeta().hasDisplayName()) l.add(st.getItemMeta().getDisplayName());
        if (st.getItemMeta().hasLore()) l.addAll(st.getItemMeta().getLore());
        return l;
    }

    private void count(Event e) { seen.merge(e.getEventName(), 1, Integer::sum); }
    @EventHandler public void on(MatchStartEvent e) { count(e); }
    @EventHandler public void on(MatchEndEvent e) { count(e); winner = e.getWinner(); }
    @EventHandler public void on(MatchJoinEvent e) { count(e); }
    @EventHandler public void on(MatchLeaveEvent e) { count(e); if (stopOnKill) e.getPlayer().orElseThrow().getInventory().addItem(new ItemStack(Material.EMERALD)); }
    @EventHandler public void on(FlagCaptureEvent e) { count(e); }
    @EventHandler public void on(FighterDeathEvent e) { count(e); }
    @EventHandler public void on(FighterKillEvent e) { if (stopOnKill) api.stopMatch(); if (e.getVictim().equals(victim)) count(e); }
    @EventHandler public void on(VehicleDestroyEvent e) { if (e.getVehicle().equals(tank)) { count(e); e.getVehicle().damage(99999, null); } }
    @EventHandler public void on(VehicleBoardEvent e) { count(e); e.setCancelled(deny); }
    @EventHandler public void on(GunFireEvent e) { count(e); e.setCancelled(deny); }
    private int n(Class<?> c) { return seen.getOrDefault(c.getSimpleName(), 0); }

    private void screen(String name) {
        Inventory i = t.p.getOpenInventory().getTopInventory();
        List<String> all = new ArrayList<>(List.of(t.p.getOpenInventory().getTitle()));
        for (ItemStack st : i.getContents()) all.addAll(text(st));
        t.check("画面に日本語が残らない " + name, i.getSize() >= 27 && all.stream().noneMatch(ApiPhase::jp), i.getSize() + " " + all.stream().filter(ApiPhase::jp).limit(6).toList());
    }

    private String fails(java.util.function.Consumer<ContentRegistry> c) {
        try { api.register(t, c); return null; } catch (IllegalArgumentException e) { return e.getMessage(); }
    }

    private static YamlConfiguration yml(String s) {
        YamlConfiguration y = new YamlConfiguration();
        try { y.loadFromString(s); } catch (Exception e) { throw new RuntimeException(e); }
        return y;
    }

    void run() {
        Bukkit.getPluginManager().registerEvents(this, t);
        t.locale = "fr_fr";      // 同梱の訳が無い言語。サーバーの言語で表示される
        t.join();
        t.then(3, () -> {
            api = ModernWarfareApi.get();
            t.p.setOp(true);
            t.check("言語", api.language().equals("fr_fr"), api.language());
            List<String> left = new ArrayList<>();
            for (MwItem i : api.items()) {
                if (jp(i.name()) || jp(i.description())) left.add(i.id());
                for (String s : text(api.createItem(i.id()))) if (jp(s)) left.add(i.id() + ": " + s);
            }
            t.check("訳の無い言語は英語になる", api.items().size() > 200 && left.isEmpty(), api.items().size() + " " + left.stream().limit(12).toList());
            t.check("地図も英語", api.maps().size() >= 4 && api.maps().stream().noneMatch(m -> jp(m.name()) || jp(m.description())), api.maps());
            t.check("アドオンの銃と戦車が入る", api.item("example_rifle").isPresent() && api.vehicleTypes().contains("example_tank") && api.item("example_rifle").get().name().equals("Prototype Rifle"), api.item("example_rifle"));
            ItemStack st = api.createItem("example_rifle");
            t.check("見た目は借りたモデル", "hk416".equals(st.getItemMeta().getItemModel().getKey()) && api.item(st).map(MwItem::id).orElse("").equals("example_rifle"), st.getItemMeta().getItemModel());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mw lang export fr_fr");
        });
        File f = new File("plugins/ModernWarfare/lang/fr_fr.yml");
        t.then(3, () -> {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            t.check("訳の雛形を書き出す", f.exists() && y.getKeys(true).size() > 700 && y.contains("item.m4a1.name") && y.contains("map.steppe.flag.A") && y.contains("item.example_rifle.name")
                    && y.contains("gear.shell_ap.name") && y.contains("gear.shell_ap.desc") && y.contains("gear.shell_ap.tag") && y.contains("map.dam.flag.G") && y.contains("item.ak74.name") && y.getKeys(true).stream().map(y::getString).noneMatch(ApiPhase::jp), y.getKeys(true).size());
            y.set("item.m4a1.name", "Carabine M4A1 {0} 100%");
            y.set("side.blue", null);
            try { y.save(f); } catch (java.io.IOException e) { throw new RuntimeException(e); }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mw reload");
            t.check("訳を足して reload すると変わる", api.item("m4a1").get().name().equals("Carabine M4A1 {0} 100%"), api.item("m4a1"));
            t.check("訳に無い行は英語で補う", api.translate("side.blue").equals("Blue Army"), api.translate("side.blue"));
            t.check("reload の後もアドオンの銃が残る", api.item("example_rifle").isPresent(), "");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mw lang export fr_fr");
            y = YamlConfiguration.loadConfiguration(f);
            t.check("書き出し直しても訳を消さず、欠けた行だけ足す", y.getString("item.m4a1.name").startsWith("Carabine") && y.contains("side.blue"), y.getString("side.blue"));
            try { java.nio.file.Files.writeString(f.toPath(), "a: [broken\n  : :"); } catch (java.io.IOException e) { throw new RuntimeException(e); }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mw reload");
            t.check("壊れた訳のファイルでも動く", api.translate("side.blue").equals("Blue Army"), "");
            f.delete();
        });
        t.then(1, () -> {
            int before = api.items().size();
            var gun = yml("{name: x, class: assault, ammo: rifle_mag}");
            var ok = yml("{base-model: m4a1, name: x, class: assault, ammo: rifle_mag, damage: 5, speed: 10, item-model: 'other:thing'}");
            List<String> why = java.util.Arrays.asList(fails(c -> c.gun("m4a1", ok)), fails(c -> c.gun("aa_new", gun)), fails(c -> { c.gun("aa_new", ok); c.vehicle("bb_new", ok); }), fails(c -> c.gun("Bad-ID", ok)), fails(c -> { c.gun("aa_new", ok); c.gun("aa_new", ok); }));
            t.check("誤った登録は断り、途中まで入れない", !why.contains(null) && api.items().size() == before && api.item("aa_new").isEmpty(), why);
            t.check("正しい登録", fails(c -> c.gun("aa_new", ok)) == null && api.createItem("aa_new").getItemMeta().getItemModel().toString().equals("other:thing"), "");
            api.unregister(t);
            t.check("外す", api.item("aa_new").isEmpty() && api.items().size() == before, api.items().size());
        });
        // 発砲
        t.then(3, () -> { t.hold("example_rifle", 1); t.look(0f, -30f); deny = true; });
        t.then(3, () -> t.firing = 6);
        t.then(12, () -> { t.check("発砲を取り消すと弾が減らない", n(GunFireEvent.class) > 0 && t.ammo() == 40, seen + " " + t.ammo()); deny = false; t.firing = 6; });
        t.then(12, () -> t.check("アドオンの銃で撃てる", t.ammo() < 40, t.ammo()));
        // 車両
        t.then(3, () -> { t.p.getInventory().clear(); tank = api.spawnVehicle("example_tank", t.at(8, 0), t.p.getUniqueId()); });
        t.then(10, () -> {
            t.check("車両を置く", tank.valid() && tank.maxHealth() == 1800 && api.vehicles().contains(tank) && tank.owner().get().equals(t.p.getUniqueId()), tank.name());
            Object v = MWTest.call(t.vehicles, "byId", tank.id());
            deny = true;
            boolean a = (boolean) MWTest.call(t.vehicles, "enter", t.p, v);
            deny = false;
            boolean b = (boolean) MWTest.call(t.vehicles, "enter", t.p, v);
            t.check("乗車を取り消せる", !a && b && tank.riders().equals(List.of(t.p)) && api.vehicle(t.p).get().equals(tank), a + " " + b);
            tank.damage(20, null);
            boolean armor = tank.health() == 1800;
            tank.damage(500, null);
            double hurt = tank.health();
            tank.repair(100);
            t.check("被害と修理", armor && hurt < 1800 && tank.health() == hurt + 100, hurt + " " + tank.health());
            t.p.leaveVehicle();
        });
        t.then(10, () -> { t.p.teleport(t.at(-60, 0)); tank.damage(99999, null); });
        t.then(3, () -> t.check("破壊のイベント(受け取った側が同じ車両を攻撃しても1回)", n(VehicleDestroyEvent.class) == 1 && !tank.valid() && tank.location().getWorld() != null, seen));
        for (String c : new String[]{"menu", "gun", "play", "squad"}) {
            t.then(3, () -> { if (c.equals("gun")) t.hold("m4a1", 1); t.p.performCommand("mw " + c); });
            t.then(3, () -> { screen("/mw " + c); t.p.closeInventory(); });
        }
        // 対戦
        t.then(3, () -> {
            MWTest.chat.clear();
            MWTest.called.clear();
            t.check("試合を開く", api.startMatch(t.p, "steppe", MwMode.CONQUEST, 8) && api.match().get().phase() == MwMatch.Phase.LOADING, seen);
        });
        t.then(1, () -> t.await(() -> api.match().isEmpty() || api.match().get().phase() == MwMatch.Phase.PLAYING));
        t.then(5, () -> {
            MwMatch m = api.match().orElseThrow();
            t.check("試合の中身", n(MatchJoinEvent.class) == 1 && n(MatchStartEvent.class) == 1 && m.flags().size() == 7 && m.fighters().size() == 16 && m.teamSize() == 8 && m.tickets(MwTeam.BLUE) > 0 && m.secondsLeft() > 0 && m.fighter(t.p.getUniqueId()).isPresent(), m.fighters().size() + " " + m.flags().size() + " " + seen);
            screen("出撃");
        });
        t.then(150, () -> t.p.performCommand("mw radio"));
        t.then(1, () -> {
            MwMatch m = api.match().orElseThrow();
            MwTeam mine = m.fighter(t.p.getUniqueId()).orElseThrow().team();
            victim = m.fighters().stream().filter(x -> x.bot() && x.team() != mine && x.alive() && x.entity().isPresent()).findFirst().orElseThrow();
            LivingEntity e = victim.entity().get();
            Object game = MWTest.call(t.mw, "game"), match = MWTest.call(game, "match");
            MWTest.call(match, "kill", MWTest.call(match, "fighter", e.getUniqueId()), MWTest.call(match, "fighter", t.p.getUniqueId()));
        });
        t.then(2, () -> {
            MwMatch m = api.match().orElseThrow();
            t.check("撃破と戦死のイベント", n(FighterKillEvent.class) == 1 && n(FighterDeathEvent.class) >= 1 && m.fighter(t.p.getUniqueId()).get().kills() == 1, seen);
            for (String c : new String[]{"menu", "squad"}) { t.p.performCommand("mw " + c); screen("試合中 /mw " + c); }
            t.p.closeInventory();
        });
        t.then(1, () -> { t.waiting = 0; t.await(() -> n(FlagCaptureEvent.class) > 0); });
        t.then(5, () -> {
            t.check("制圧のイベント", n(FlagCaptureEvent.class) > 0, seen);
            List<String> side = new ArrayList<>();
            t.p.getScoreboard().getEntries().forEach(side::add);
            for (var o : t.p.getScoreboard().getObjectives()) side.add(o.getDisplayName());
            for (var o : t.p.getScoreboard().getTeams()) { side.add(o.getPrefix()); side.add(o.getSuffix()); }
            t.check("右の情報欄に日本語が残らない", side.stream().noneMatch(ApiPhase::jp), side.stream().filter(ApiPhase::jp).limit(5).toList());
            t.check("試合を閉じる", api.stopMatch() && api.match().isEmpty(), seen);
        });
        t.then(3, () -> {
            t.check("終了と退出のイベント", n(MatchEndEvent.class) == 1 && winner.equals(Optional.empty()) && n(MatchLeaveEvent.class) == 1, seen + " " + winner);
        });
        t.then(5, () -> {
            Set<String> l = new LinkedHashSet<>();
            for (List<String> x : List.of(MWTest.chat, MWTest.called)) for (String s : x) if (jp(s)) l.add(s);
            t.check("チャットと知らせに日本語が残らない", l.isEmpty() && !MWTest.chat.isEmpty(), l.stream().limit(10).toList());
            // 倒された知らせの中で試合を閉じられても、本来の持ち物が戻る
            t.p.getInventory().clear();
            t.p.getInventory().addItem(new ItemStack(Material.DIAMOND, 7));
            t.check("もう一度開く", api.startMatch(t.p, "steppe", MwMode.CONQUEST, 8), "");
        });
        t.then(1, () -> { t.waiting = 0; t.await(() -> api.match().isEmpty() || api.match().get().phase() == MwMatch.Phase.PLAYING); });
        t.then(5, () -> {
            Object match = MWTest.call(MWTest.call(t.mw, "game"), "match"), me = MWTest.call(match, "fighter", t.p.getUniqueId());
            MWTest.call(match, "deploy", me, ((List<?>) MWTest.call(match, "spawns", me)).getFirst());
        });
        t.then(20, () -> {
            stopOnKill = true;
            MwMatch m = api.match().orElseThrow();
            MwFighter me = m.fighter(t.p.getUniqueId()).orElseThrow(), foe = m.fighters().stream().filter(x -> x.bot() && x.team() != me.team() && x.entity().isPresent()).findFirst().orElseThrow();
            t.check("出撃して自分の持ち物は退避中", me.alive() && !t.p.getInventory().contains(Material.DIAMOND), me.alive());
            Object match = MWTest.call(MWTest.call(t.mw, "game"), "match");
            MWTest.call(MWTest.get(match, "rescue"), "down", MWTest.call(match, "fighter", t.p.getUniqueId()), MWTest.call(match, "fighter", foe.entity().get().getUniqueId()));
        });
        t.then(5, () -> {
            t.check("撃破の知らせの中で試合を閉じても持ち物が戻る", api.match().isEmpty() && t.p.getInventory().contains(Material.DIAMOND, 7) && !t.p.getInventory().contains(Material.BELL), Arrays.toString(t.p.getInventory().getContents()));
            t.check("退出の知らせで渡した物が残る", t.p.getInventory().contains(Material.EMERALD), seen);
            Plugin a = Bukkit.getPluginManager().getPlugin("ExampleAddon");
            Bukkit.getPluginManager().disablePlugin(a);
            t.check("アドオンが止まると外れる", api.item("example_rifle").isEmpty() && !api.vehicleTypes().contains("example_tank"), "");
        });
    }
}
