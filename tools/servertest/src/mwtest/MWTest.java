package mwtest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.util.*;

/** 実サーバー上の結合テスト。擬似プレイヤーがパケット処理を通して操作する。結果は "MWT PASS/FAIL" で出す */
public final class MWTest extends JavaPlugin {
    /** クライアントの TAB 一覧の写し */
    static final class Slot { boolean listed; int order; String text = "", profile = ""; }

    static int badPackets, infoPackets;

    static final class FakeConnection extends Connection {
        final Map<UUID, Slot> tab = new HashMap<>();
        String header = "", footer = "";
        /** この人に届いたチャットと、右の情報欄の題の書き換え */
        final List<String> got = new ArrayList<>(), titles = new ArrayList<>();

        /** 空の数字の粒 */
        final List<double[]> sparks = new ArrayList<>();

        /** 本人の画面のホットバー(絵の名前か材質。空は "") */
        final String[] bar = {"", "", "", "", "", "", "", "", ""};
        private void bar(int slot, net.minecraft.world.item.ItemStack st) {
            if (slot < 0 || slot > 8) return;
            ItemStack b = org.bukkit.craftbukkit.inventory.CraftItemStack.asBukkitCopy(st);
            bar[slot] = st.isEmpty() ? "" : b.hasItemMeta() && b.getItemMeta().hasItemModel() ? b.getItemMeta().getItemModel().getKey() : b.getType().name();
        }

        /** 届いた一覧のパケットを反映する。実際に符号化して、壊れた行も見つける */
        void record(Packet<?> packet) {
            if (packet instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket c && !c.overlay()) got.add(c.content().getString());
            if (packet instanceof net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket l && Compat.particle(l).getType() == net.minecraft.core.particles.ParticleTypes.END_ROD) sparks.add(Compat.at(l));
            if (packet instanceof net.minecraft.network.protocol.game.ClientboundSetObjectivePacket o) titles.add(o.getDisplayName().getString());
            if (packet instanceof ClientboundPlayerInfoUpdatePacket u) {
                infoPackets++;
                try {
                    var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), MinecraftServer.getServer().registryAccess());
                    ClientboundPlayerInfoUpdatePacket.STREAM_CODEC.encode(buf, u);
                } catch (RuntimeException e) { badPackets++; e.printStackTrace(); }
                for (var e : u.entries()) {
                    boolean add = u.actions().contains(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER);
                    Slot s = add ? tab.computeIfAbsent(e.profileId(), k -> new Slot()) : tab.get(e.profileId());
                    if (s == null) continue;
                    if (add) s.profile = e.profile().name();
                    for (var a : u.actions()) switch (a) {
                        case UPDATE_LISTED -> s.listed = e.listed();
                        case UPDATE_LIST_ORDER -> s.order = e.listOrder();
                        case UPDATE_DISPLAY_NAME -> s.text = e.displayName() == null ? "" : org.bukkit.craftbukkit.util.CraftChatMessage.fromComponent(e.displayName());
                        default -> {}
                    }
                }
            }
            if (packet instanceof net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket s) bar(s.slot(), s.contents());
            if (packet instanceof net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket s && s.containerId() == 0) for (int i = 0; i < 9; i++) bar(i, s.items().get(36 + i));
            if (packet instanceof net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket s && s.getContainerId() == 0) bar(s.getSlot() - 36, s.getItem());
            if (packet instanceof ClientboundPlayerInfoRemovePacket r) r.profileIds().forEach(tab::remove);
            if (packet instanceof ClientboundTabListPacket t) { header = t.header().getString(); footer = t.footer().getString(); }
        }

        /** 一覧に出る行。上から */
        List<Slot> listed() { return tab.values().stream().filter(s -> s.listed).sorted(Comparator.comparingInt(s -> -s.order)).toList(); }

        FakeConnection() {
            super(PacketFlow.SERVERBOUND);
            channel = new EmbeddedChannel();
            address = new InetSocketAddress("127.0.0.1", 1);
        }
        @Override public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> p, T l) {}
        @Override public void setupOutboundProtocol(ProtocolInfo<?> p) {}
        @Override public void send(Packet<?> p) { record(p); hear(p); }
        @Override public void send(Packet<?> p, ChannelFutureListener l) { record(p); hear(p); }
        @Override public void send(Packet<?> p, ChannelFutureListener l, boolean f) { record(p); hear(p); }
        @Override public void flushChannel() {}
        @Override public boolean isConnected() { return true; }
    }

    /** 届いた効果音: 名前 -> 届いた tick */
    static final Map<String, List<Integer>> heard = new TreeMap<>();
    static int blocks, roofs, pushes;
    static final List<String> chat = new ArrayList<>(), called = new ArrayList<>();
    static void hear(Packet<?> p) {
        if (p instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket c) { (c.overlay() ? called : chat).add(c.content().getString()); if (c.content().toString().contains("/mw update keep")) clicks++; }
        if (p instanceof ClientboundBlockUpdatePacket u) { blocks++; if (u.getBlockState().is(net.minecraft.world.level.block.Blocks.BARRIER)) roofs++; }
        if (p instanceof net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket) pushes++;
        var h = p instanceof ClientboundSoundPacket a ? a.getSound() : p instanceof ClientboundSoundEntityPacket b ? b.getSound() : null;
        if (h != null && h.value().location().getNamespace().equals("modernwarfare")) heard.computeIfAbsent(h.value().location().getPath(), k -> new ArrayList<>()).add(MinecraftServer.currentTick);
    }
    void sounds(String... want) {
        then(1, () -> {
            for (String n : want) check("音 " + n, heard.containsKey(n), heard.getOrDefault(n, List.of()).size() + "回");
            heard.forEach((k, v) -> {
                if (!k.startsWith("engine.")) return;
                int gap = 0; for (int i = 1; i < v.size(); i++) { int g = v.get(i) - v.get(i - 1); if (g < 40) gap = Math.max(gap, g); }
                getLogger().info("音の間隔 " + k + " 最大 " + gap + "tick " + v.size() + "回");
            });
            getLogger().info("届いた音 " + heard.keySet());
        });
    }

    record Step(int delay, Runnable run) {}
    final Deque<Step> steps = new ArrayDeque<>();
    java.util.function.BooleanSupplier until;
    int waiting;
    void await(java.util.function.BooleanSupplier c) { until = c; waiting = 1500; }
    int firing;      // 左クリックを押し続ける残り tick
    int wait, pass, fail, tick;
    Object mw, vehicles, items, dogs, ballistics, throwables;
    World w;
    Player p;
    ServerPlayer sp;
    double y;

    // ---- 反射の補助(本体は package-private が多い)
    static Object call(Object o, String name, Object... a) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) for (Method m : c.getDeclaredMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != a.length) continue;
            try { m.setAccessible(true); return m.invoke(o, a); }
            catch (IllegalArgumentException e) { /* 別の多重定義 */ }
            catch (InvocationTargetException e) { throw new RuntimeException(e.getCause()); }
            catch (IllegalAccessException e) { throw new RuntimeException(e); }
        }
        throw new IllegalStateException(o.getClass().getSimpleName() + "." + name + " が無い");
    }
    static Object get(Object o, String f) {
        try { Field x = o.getClass().getDeclaredField(f); x.setAccessible(true); return x.get(o); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    static double num(Object o) { return ((Number) o).doubleValue(); }

    void check(String n, boolean ok, Object info) {
        if (ok) pass++; else fail++;
        getLogger().info("MWT " + (ok ? "PASS " : "FAIL ") + n + "  [" + info + "]");
    }
    void then(int t, Runnable r) { steps.add(new Step(t, r)); }

    @Override public void onEnable() {
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            tick++;
            if (p != null && p.isOnline()) sp = ((org.bukkit.craftbukkit.entity.CraftPlayer) p).getHandle();      // 復帰すると実体が替わる
            if (sp != null && p.isOnline()) try { ackTeleport(); if (p.isInsideVehicle()) sp.connection.handleMovePlayer(new ServerboundMovePlayerPacket.Rot(sp.getYRot(), sp.getXRot(), false, false)); sp.doTick(); } catch (Throwable t) { getLogger().log(java.util.logging.Level.SEVERE, "doTick", t); }
            for (ServerPlayer o : others) if (!o.hasDisconnected()) try { ackTeleport(o); o.doTick(); } catch (Throwable t) { getLogger().log(java.util.logging.Level.SEVERE, "doTick", t); }
            if (firing > 0 && sp != null) { firing--; punch(); }
            if (until != null) { if (!until.getAsBoolean() && --waiting > 0) return; until = null; }
            if (wait-- > 0) return;
            Step s = steps.poll();
            if (s == null) return;
            try { s.run.run(); } catch (Throwable t) { check("例外", false, t); getLogger().log(java.util.logging.Level.SEVERE, "step", t); }
            wait = steps.isEmpty() ? 0 : steps.peek().delay;
        }, 40, 1);
        w = Bukkit.getWorlds().getFirst();
        Bukkit.getServerTickManager().setTickRate(60);      // 判定はすべて tick 数で行うので、3倍速で回す
        w.setGameRule((GameRule<Boolean>) org.bukkit.Registry.GAME_RULE.get(NamespacedKey.minecraft("spawn_mobs")), false);         // 定数の名前は Paper と違う
        w.setTime(18000);
        mw = Bukkit.getPluginManager().getPlugin("ModernWarfare");
        for (String s : new String[]{"vehicles", "items", "dogs", "ballistics", "throwables"}) try { getClass().getDeclaredField(s).set(this, call(mw, s)); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        y = w.getHighestBlockYAt(0, 0) + 1;
        String phase = System.getProperty("mwtest", "main");
        switch (phase) {
            case "reload" -> phaseReload();
            case "ground" -> { join(); ground(); sounds("engine.tracked", "gun.tank", "vehicle.reload", "explosion.large", "hit.metal"); }
            case "air" -> { join(); air(); sounds("engine.heli", "engine.jet", "engine.quad", "engine.tracked", "gun.rocket", "gun.release", "vehicle.switch", "lock.on", "lock.search", "remote.link", "remote.unlink", "explosion.small"); }
            case "guns" -> { join(); guns(); sounds("gun.rifle", "gun.suppressed", "gun.missile", "gun.reload_out", "gun.reload_in", "gun.aim", "hit.marker", "grenade.throw", "grenade.flash", "grenade.smoke", "grenade.detonator", "mine.place", "tool.medkit", "explosion.large"); }
            case "ww2" -> { join(); new Ww2Phase(this).run(); }
            case "dog" -> { join(); dogFollow(); }
            case "api" -> new ApiPhase(this).run();
            case "lang" -> new LangPhase(this).run();
            case "gear" -> { join(); gear(); sounds("grenade.smoke"); }
            case "extra" -> { join(); extra(); }
            case "update" -> { join(); update(); }
            case "newyear" -> { join(); newYear(); }
            case "auto" -> { join(); auto(); sounds("gun.smg", "gun.gatling", "gun.laser", "dog.command", "explosion.small"); }
            default -> {
                if (phase.equals("stance")) { stance(); water(); }
                if (phase.equals("lobby")) lobby();
                if (phase.equals("lobby2")) lobby2();
                if (phase.equals("squad")) squad();
                if (phase.startsWith("arms")) { join(); arsenal(phase.charAt(4) - '0'); }
                if (phase.startsWith("motor")) { join(); motor(phase.charAt(5) - '0'); }
                if (phase.startsWith("chart")) charts(phase.substring(5));
                if (phase.startsWith("cam")) { join(); cam(phase.substring(4), phase.charAt(3) == 'b'); }
                if (phase.startsWith("big")) { join(); big(phase.substring(4), phase.charAt(3) == 'b'); }
                if (phase.startsWith("long")) { join(); longGame(phase.substring(6), phase.charAt(4) == 'b', phase.charAt(5)); }
                if (phase.startsWith("flow")) { join(); flow(phase.substring(4)); }
                if (phase.startsWith("war")) { join(); war(phase.substring(5), phase.charAt(3) == 'b'); }
            }
        }
        then(5, () -> { getLogger().info("MWT DONE pass=" + pass + " fail=" + fail); Bukkit.shutdown(); });
    }

    // ---- 以前の版の設定ファイルの置き換え
    java.io.File conf(String n) { return new java.io.File((java.io.File) call(mw, "getDataFolder"), n); }
    String read(java.io.File f) { try { return java.nio.file.Files.readString(f.toPath()); } catch (java.io.IOException e) { return ""; } }
    org.bukkit.configuration.ConfigurationSection yml(String f, String id) { return org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(conf(f)).getConfigurationSection(id); }
    void rejoin() { chat.clear(); call(call(mw, "upgrade"), "onJoin", new org.bukkit.event.player.PlayerJoinEvent(p, "")); }
    static int clicks;
    boolean asked() { return chat.stream().anyMatch(c -> c.contains("[値を引き継いで置き換える]")); }
    void update() {
        String[] was = new String[1];
        then(3, () -> { p.setOp(false); was[0] = read(conf("guns.yml")); rejoin(); });
        then(80, () -> { check("権限の無い人には尋ねない", !asked(), chat); Bukkit.dispatchCommand(p, "mw update keep"); });
        then(3, () -> { check("権限の無い人は置き換えられない", read(conf("guns.yml")).equals(was[0]), chat); p.setOp(true); rejoin(); });
        then(80, () -> {
            check("権限のある人に尋ねる", asked() && clicks == 1, clicks + " " + chat);
            check("置き換える前は新しい銃が無い", !((Map<?, ?>) get(defs(), "items")).containsKey("ak74"), "");
            Bukkit.dispatchCommand(p, "mw update skip"); rejoin();
        });
        then(80, () -> { check("このままにすると、もう尋ねない", !asked(), chat); chat.clear(); Bukkit.dispatchCommand(p, "mw update"); });
        then(3, () -> {
            check("コマンドではいつでも尋ねられる", asked(), "");
            long t = System.nanoTime(); chat.clear(); Bukkit.dispatchCommand(p, "mw update keep"); getLogger().info("置き換え " + (System.nanoTime() - t) / 1000000 + "ms");
        });
        then(3, () -> {
            check("置き換えの報告", chat.stream().anyMatch(c -> c.contains("引き継いだ変更 6 件")), chat);
            Object m4 = ((Map<?, ?>) get(defs(), "weapons")).get("m4a1"), ar = ((Map<?, ?>) get(defs(), "weapons")).get("assault_rifle");
            check("変えた威力を引き継ぐ", num(call(m4, "damage")) == 7.7 && num(call(ar, "damage")) == 9, call(m4, "damage") + " " + call(ar, "damage"));
            check("変えていない値は新しい初期値", yml("items.yml", "smoke_grenade").getDouble("power") == 6 && yml("items.yml", "medkit").getInt("time") == 80, yml("items.yml", "medkit").getValues(true));
            check("入れ子の値を引き継ぐ", yml("items.yml", "medkit").getInt("heal") == 20 && yml("items.yml", "medkit").getInt("cost.WHITE_WOOL") == 5 && yml("items.yml", "medkit").getInt("cost.GOLDEN_APPLE") == 1, "");
            check("消した銃は消えたまま", yml("guns.yml", "hk416") == null, "");
            check("独自の武器を引き継ぐ", yml("weapons.yml", "my_cannon") != null && "うちの砲: 改".equals(yml("weapons.yml", "my_cannon").getString("name")), "");
            check("新しい銃と部品が加わる", ((Map<?, ?>) get(defs(), "items")).containsKey("ak74") && ((Map<?, ?>) get(defs(), "attachments")).size() >= 100 && ((Map<?, ?>) get(defs(), "weapons")).containsKey("smoke_launcher"), "");
            check("説明書きが残る", read(conf("weapons.yml")).startsWith("# damage=") && read(conf("weapons.yml")).contains("# ---- 個人火器"), "");
            java.io.File[] b = conf("backup").listFiles();
            check("元のファイルを残す", b != null && b.length == 1 && read(new java.io.File(b[0], "guns.yml")).equals(was[0]), b == null ? 0 : b.length);
            org.bukkit.configuration.file.FileConfiguration c = (org.bukkit.configuration.file.FileConfiguration) call(mw, "getConfig");
            check("古い config.yml に無い項目は初期値で補い、変えた値は残る", !c.getStringList("game.depots.dam.A").isEmpty() && !c.contains("game.depots.dam", true) && c.getInt("game.team-size") == 40 && read(conf("config.yml")).contains("team-size: 40"), c.getStringList("game.depots.dam.A") + " " + c.getInt("game.team-size"));
            check("置き換えた後は古くない", ((List<?>) call(call(mw, "upgrade"), "plans")).isEmpty(), "");
            // 書き間違いで読めないファイル
            try { java.nio.file.Files.writeString(conf("vehicles.yml").toPath(), "tank: {name: [}"); } catch (java.io.IOException e) { throw new RuntimeException(e); }
            chat.clear(); Bukkit.dispatchCommand(p, "mw update keep");
        });
        then(3, () -> { check("読めないファイルは勝手に消さない", read(conf("vehicles.yml")).equals("tank: {name: [}"), chat); Bukkit.dispatchCommand(p, "mw update reset"); });
        then(3, () -> check("初期値に戻せる", yml("vehicles.yml", "tank") != null && ((Map<?, ?>) get(defs(), "vehicles")).size() >= 60 && num(call(((Map<?, ?>) get(defs(), "weapons")).get("m4a1"), "damage")) == 7.7, ""));
    }

    /** 年越し: 設定の日時に始まるか、花火と夜空、けがをしないこと、終わりの片付け、/mw newyear、読めない日時 */
    void newYear() {
        org.bukkit.configuration.file.FileConfiguration[] c = new org.bukkit.configuration.file.FileConfiguration[1];
        Object[] ny = new Object[1];
        java.util.function.Supplier<List<org.bukkit.entity.Firework>> rockets = () -> w.getEntitiesByClass(org.bukkit.entity.Firework.class).stream().filter(f -> f.getScoreboardTags().contains("mw_new_year")).toList();
        int[] seen = {0}; double[] low = {20};
        then(3, () -> {
            c[0] = (org.bukkit.configuration.file.FileConfiguration) call(mw, "getConfig"); ny[0] = call(mw, "newYear");
            java.time.ZonedDateTime at = java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Tokyo")).plusSeconds(6).withNano(0);
            var next = java.time.Instant.ofEpochMilli((Long) get(ny[0], "target")).atZone(java.time.ZoneId.systemDefault());
            check("書いていない設定は次の元日の0時", next.getMonthValue() == 1 && next.getDayOfMonth() == 1 && next.getHour() == 0 && next.getMinute() == 0, next);
            c[0].set("new-year.time", at.format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm:ss"))); c[0].set("new-year.zone", "Asia/Tokyo");
            c[0].set("new-year.countdown", 3); c[0].set("new-year.duration", 5);
            call(ny[0], "load");
            check("指定した時間帯の時刻を待つ", Math.abs((Long) get(ny[0], "target") - at.toInstant().toEpochMilli()) < 1000, at);
            chat.clear(); p.setHealth(20);
            until = () -> { seen[0] = Math.max(seen[0], rockets.get().size()); return seen[0] > 0; }; waiting = 1200;
        });
        then(1, () -> {
            check("時刻になると祝い、花火が上がる", seen[0] > 0 && chat.stream().anyMatch(x -> x.contains("あけまして")), seen[0] + " " + chat);
            org.bukkit.entity.Firework f = rockets.get().getFirst();
            f.teleport(p.getLocation().add(0, 1, 0)); f.detonate();
            try { Field s = ny[0].getClass().getDeclaredField("shown"); s.setAccessible(true); s.set(ny[0], 2027); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            ((Map<?, ?>) get(ny[0], "skies")).clear(); client(p).sparks.clear();
            until = () -> !p.isPlayerTimeRelative() && !client(p).sparks.isEmpty(); waiting = 200;
        });
        then(0, () -> {
            // 届いた粒を、本人から見た左右と上下に並べ直して読む
            Location eye = p.getEyeLocation(); org.bukkit.util.Vector ahead = eye.clone().getDirection().setY(0).normalize(), right = ahead.clone().crossProduct(new org.bukkit.util.Vector(0, 1, 0));
            char[][] g = new char[7][23]; for (char[] r : g) java.util.Arrays.fill(r, '.');
            double near = 1e9;
            for (double[] s : client(p).sparks) {
                org.bukkit.util.Vector v = new org.bukkit.util.Vector(s[0] - eye.getX(), s[1] - eye.getY(), s[2] - eye.getZ());
                near = Math.min(near, v.dot(ahead)); g[(int) Math.round(3 - (v.getY() - 22) / 1.5)][(int) Math.round(v.dot(right) / 1.5 + 11)] = '#';
            }
            String got = String.join("\n", java.util.Arrays.stream(g).map(String::new).toList());
            check("空に新しい年の数字が、本人から正しく読める向きで出る", near > 40 && got.equals(String.join("\n",
                    ".###...###...###..#####", "#...#.#...#.#...#.....#", "....#.#..##.....#....#.", "...#..#.#.#....#....#..", "..#...##..#...#....#...", ".#....#...#..#.....#...", "#####..###..#####..#...")), near + "\n" + got);
        });
        then(20, () -> {
            check("花火の間は本人の画面だけ夜", !p.isPlayerTimeRelative() && p.getPlayerTime() == 18000, p.getPlayerTime());
            check("花火でけがをしない", p.getHealth() == 20, p.getHealth());
            org.bukkit.entity.Firework f = rockets.get().getLast();        // 対照: 印の無い花火ならけがをする
            f.removeScoreboardTag("mw_new_year"); f.teleport(p.getLocation().add(0, 1, 0)); f.detonate();
            until = () -> { low[0] = Math.min(low[0], p.getHealth()); return p.isPlayerTimeRelative(); }; waiting = 1200;
        });
        then(1, () -> {
            check("普通の花火ではけがをする(上の検査の対照)", low[0] < 20, low[0]);
            check("終わると空の時刻が戻る", p.isPlayerTimeRelative() && p.getPlayerTimeOffset() == 0, p.getPlayerTimeOffset());
            chat.clear(); p.setOp(false); Bukkit.dispatchCommand(p, "mw newyear");
            check("権限の無い人は試せない", !(Boolean) get(ny[0], "trial"), chat);
            p.setOp(true); Bukkit.dispatchCommand(p, "mw newyear");
            check("コマンドで秒読みが始まる", (Boolean) get(ny[0], "trial"), chat);
            until = () -> chat.stream().anyMatch(x -> x.contains("あけまして")); waiting = 1200;
        });
        then(1, () -> {
            long left = (Long) get(ny[0], "target") - System.currentTimeMillis();
            check("お試しの後は、設定の日時を待つ", !(Boolean) get(ny[0], "trial") && chat.stream().anyMatch(x -> x.contains("あけまして")) && left > 300L * 86400000, left / 86400000 + "日後");
            c[0].set("new-year.time", "正月"); call(ny[0], "load");
            check("読めない日時では止まる", (Long) get(ny[0], "target") == Long.MAX_VALUE, "");
        });
    }

    // ---- 擬似プレイヤー
    /** これから入る偽プレイヤーのクライアントの言語 */
    String locale = "ja_jp";
    ClientInformation info(String language) {
        ClientInformation d = ClientInformation.createDefault();
        return new ClientInformation(language, d.viewDistance(), d.chatVisibility(), d.chatColors(), d.modelCustomisation(), d.mainHand(), d.textFilteringEnabled(), d.allowsListing(), d.particleStatus());
    }
    void join() { join(true); }
    /** 退出させる。Paper は偽の接続を閉じても退出の処理を呼ばないので、残っていれば自分で呼ぶ */
    static void quit(Player x) {
        x.kickPlayer("bye");
        if (Bukkit.getPlayer(x.getUniqueId()) == x) ((org.bukkit.craftbukkit.entity.CraftPlayer) x).getHandle().connection.onDisconnect(new net.minecraft.network.DisconnectionDetails(net.minecraft.network.chat.Component.literal("bye")));
    }

    void join(boolean field) {
        then(1, () -> {
            MinecraftServer srv = MinecraftServer.getServer();
            GameProfile gp = new GameProfile(UUID.nameUUIDFromBytes("mwtest".getBytes()), "Tester");
            sp = new ServerPlayer(srv, ((org.bukkit.craftbukkit.CraftWorld) w).getHandle(), gp, info(locale));
            srv.getPlayerList().placeNewPlayer(new FakeConnection(), sp, CommonListenerCookie.createInitial(gp, false));
            p = sp.getBukkitEntity();
            sp.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            if (!field) return;
            p.setGameMode(GameMode.SURVIVAL);
            p.setInvulnerable(false);
            p.teleport(at(0, 0));
            p.getInventory().clear();
            for (int cx = -7; cx <= 7; cx++) for (int cz = -5; cz <= 12; cz++) w.addPluginChunkTicket(cx, cz, this);
            check("参加", p.isOnline(), p.getName());
        });
    }
    Location at(double x, double z) { return new Location(w, x + .5, y, z + .5); }
    void look(Location t) {
        Vector d = t.toVector().subtract(p.getEyeLocation().toVector());
        look((float) Math.toDegrees(Math.atan2(-d.getX(), d.getZ())), (float) -Math.toDegrees(Math.atan2(d.getY(), Math.hypot(d.getX(), d.getZ()))));
    }
    void look(float yaw, float pitch) { sp.absSnapRotationTo(yaw, pitch); }
    /** 本物のクライアントと同じく、サーバーからの位置変更に応答する */
    void ackTeleport() throws ReflectiveOperationException { ackTeleport(sp); }
    void ackTeleport(ServerPlayer sp) throws ReflectiveOperationException {
        Field pos = ServerGamePacketListenerImpl.class.getDeclaredField(Compat.AWAITING_POSITION), id = ServerGamePacketListenerImpl.class.getDeclaredField(Compat.AWAITING_TELEPORT);
        pos.setAccessible(true); id.setAccessible(true);
        Vec3 v = (Vec3) pos.get(sp.connection);
        if (v != null) Compat.ackTeleport(sp, id.getInt(sp.connection), v);
    }
    int ammo() { return (int) call(items, "ammo", p.getInventory().getItemInMainHand()); }
    int pose(int slot) {
        ItemStack st = p.getInventory().getItem(slot);
        if (st == null || !st.getItemMeta().hasCustomModelDataComponent()) return 0;
        List<Boolean> f = st.getItemMeta().getCustomModelDataComponent().getFlags();
        return f.size() > 2 && f.get(2) ? 3 : f.size() > 1 && f.get(1) ? 2 : !f.isEmpty() && f.get(0) ? 1 : 0;
    }
    int seq;
    void use() { sp.connection.handleUseItem(Compat.use(new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, ++seq, sp.getYRot(), sp.getXRot()))); }
    void punch() { Compat.punch(sp); }
    void drop() { sp.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.DROP_ITEM, BlockPos.ZERO, Direction.DOWN)); }
    /** 本人の画面のホットバー */
    String bar() { return String.join(",", client(p).bar); }
    void interact(Entity e) { Compat.interact(sp, ((org.bukkit.craftbukkit.entity.CraftEntity) e).getHandle(), p.isSneaking()); }
    void slot(int n) { sp.connection.handleSetCarriedItem(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(n)); }
    void swap() { sp.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN)); }
    void keys(String k) {
        sp.connection.handlePlayerInput(new ServerboundPlayerInputPacket(new Input(k.contains("w"), k.contains("s"), k.contains("a"), k.contains("d"), k.contains("_"), k.contains("^"), k.contains("+"))));
    }
    void hold(String id, int n) { ItemStack s = (ItemStack) call(items, "create", id); s.setAmount(n); p.getInventory().setItemInMainHand(s); }
    Object spawn(String id, Location l, float yaw) { l.setYaw(yaw); return call(vehicles, "create", id, l, p == null ? null : p.getUniqueId(), null); }
    double hp(Object v) { return num(call(v, "health")); }
    Location loc(Object v) { return (Location) call(v, "location"); }
    Entity box(Object v) { return (Entity) get(v, "box"); }
    void clear() { call(vehicles, "clear"); call(dogs, "clear"); for (Entity e : w.getEntities()) if (e instanceof Mob) e.remove(); }
    Zombie zombie(Location l) { return w.spawn(l, Zombie.class, z -> { z.setAI(false); z.setAdult(); z.setRemoveWhenFarAway(false); z.setPersistent(true); z.getEquipment().clear(); }); }

    // ---- 地上車両・固定兵器
    Object a, b;
    Location l0;
    double h0;
    void ground() {
        then(2, () -> {
            int n = 0, bad = 0;
            Map<?, ?> defs = (Map<?, ?>) get(call(mw, "defs"), "items");
            for (Object k : defs.keySet()) {
                n++;
                ItemStack s = (ItemStack) call(items, "create", k);
                org.bukkit.configuration.file.YamlConfiguration yc = new org.bukkit.configuration.file.YamlConfiguration();
                yc.set("i", s);
                try { yc.loadFromString(yc.saveToString()); } catch (Exception e) { throw new RuntimeException(e); }
                org.bukkit.configuration.file.YamlConfiguration again = new org.bukkit.configuration.file.YamlConfiguration(); again.set("i", yc.getItemStack("i"));       // 26.1 までの振り方の部品は equals を持たないので、保存した中身で比べる
                if (!yc.saveToString().equals(again.saveToString()) || yc.getItemStack("i") == null) { if (bad++ < 3) getLogger().info("往復不一致 " + k + "\n" + s + "\n" + yc.getItemStack("i")); }
                Item d = w.dropItem(at(3, 3), s);
                if (!k.equals(call(items, "id", d.getItemStack()))) bad++;
                d.remove();
            }
            check("全アイテムの生成・保存往復", bad == 0 && n > 60, n);
            ItemStack gun = (ItemStack) call(items, "create", "m4a1"); call(items, "setAmmo", gun, 3); String parts = gun.getItemMeta().getAsComponentString();
            check("弾数を変えても銃の部品が残る", parts.contains("attack_range") && (parts.contains("swing_animation={type: \"none\"") || parts.contains("attack_animation={type: \"none\"")) /* 26.3 で名前が変わった */ && parts.contains("can_destroy_blocks_in_creative"), parts.length());
        });
        List<Object> vs = new ArrayList<>();
        then(100, () -> {
            int i = 0;
            for (Object id : ((Map<?, ?>) get(call(mw, "defs"), "vehicles")).keySet()) {
                if (id.equals("robot_dog")) continue;
                vs.add(spawn((String) id, at(-90 + (i % 10) * 20, i < 100 ? 25 + (i / 10) * 20 : -25 - (i - 100) / 10 * 20), 0));
                i++;
            }
        });
        then(20, () -> await(() -> vs.stream().allMatch(v -> ((ArmorStand) call(v, "root")).isOnGround())));
        then(5, () -> {
            for (Object v : vs) {
                Object def = call(v, "def");
                String id = (String) call(def, "id");
                ArmorStand r = (ArmorStand) call(v, "root");
                Map<?, ?> ds = (Map<?, ?>) call(v, "displays");
                int parts = ((List<?>) call(call(def, "model"), "parts")).size();
                boolean ok = r.isValid() && r.isOnGround() && ds.size() == parts && r.getPassengers().size() == parts;
                double worst = 0;
                Map<?, ?> poses = (Map<?, ?>) get(v, "poses");
                for (Object k : ds.keySet()) {       // 表示の実位置 + 変形 = 車体座標での位置
                    ItemDisplay d = (ItemDisplay) ds.get(k);
                    org.joml.Vector3f want = (org.joml.Vector3f) get(poses.get(k), "pos");
                    double got = d.getLocation().getY() - r.getLocation().getY() + d.getTransformation().getTranslation().y;
                    worst = Math.max(worst, Math.abs(got - want.y));
                }
                check("配置 " + id, ok && worst < .02, "接地=" + r.isOnGround() + " 部品=" + ds.size() + "/" + parts + " 高さ誤差=" + String.format("%.3f", worst));
            }
            clear();
        });
        // 戦車
        then(5, () -> { a = spawn("tank", at(0, 0), 0); b = spawn("truck", at(0, 60), 90); p.teleport(at(4, 0)); });
        then(5, () -> { look(loc(a).add(0, 1, 0)); interact(box(a)); });
        then(3, () -> { check("戦車に乗る", p.getVehicle() == call(a, "root") && call(vehicles, "controlling", p) == a, p.getVehicle()); l0 = loc(a); keys("w"); });
        then(40, () -> { Location l = loc(a); check("前進", l.getZ() - l0.getZ() > 8 && Math.abs(l.getX() - l0.getX()) < .5, l.toVector().subtract(l0.toVector())); check("目の高さ", Math.abs(p.getEyeLocation().getY() - l.getY() - 4.1) < .5, p.getEyeLocation().getY() - l.getY()); keys("d"); });
        then(20, () -> { float yw = (float) call(a, "yaw"); check("右旋回", yw > 15 && yw < 120, yw); keys(""); });
        then(30, () -> look(loc(b).add(0, 1.3, 0)));
        then(50, () -> { look(loc(b).add(0, 1.3, 0)); h0 = hp(b); });
        then(10, () -> { getLogger().info("砲塔 " + call(a, "turretYaw") + " 俯仰 " + call(a, "gunPitch") + " 車体 " + call(a, "yaw")); punch(); });
        then(25, () -> check("主砲がトラックに命中", hp(b) < h0 - 100, h0 + " -> " + hp(b)));
        then(1, () -> { swap(); h0 = hp(b); if ((boolean) call(b, "removed")) { b = spawn("truck", at(0, 60), 90); h0 = hp(b); } keys("_"); });
        then(40, () -> { keys(""); check("同軸機銃を連射(Space)", hp(b) < h0, h0 + " -> " + hp(b)); });
        then(3, () -> { // 壁で止まる
            l0 = loc(a);
            Vector f = l0.getDirection();
            for (int i = -4; i <= 4; i++) for (int h = 0; h < 4; h++) l0.clone().add(f.clone().multiply(9)).add(-f.getZ() * i, h, f.getX() * i).getBlock().setType(Material.OBSIDIAN);
            keys("w");
        });
        then(60, () -> { double d = loc(a).distance(l0); check("壁の手前で停止", d > 1 && d < 7, d); keys("^"); p.setSneaking(true); });
        then(5, () -> { keys(""); p.setSneaking(false); check("降車", !p.isInsideVehicle() && call(vehicles, "controlling", p) == null, p.getLocation().distance(loc(a))); check("降車位置は車外", p.getLocation().distance(loc(a)) > 1.7 && Math.abs(p.getLocation().getY() - y) < 2.1, p.getLocation().toVector()); });
        then(2, () -> { hold("repair_kit", 3); call(a, "damageRaw", 500.0, null); h0 = hp(a); p.teleport(loc(a).add(4, 0, 0)); });
        then(8, () -> { interact(box(a)); });
        then(8, () -> { check("修理", hp(a) > h0 && p.getInventory().getItemInMainHand().getAmount() == 2, h0 + " -> " + hp(a)); p.setSneaking(true); interact(box(a)); });
        then(8, () -> {
            p.setSneaking(false);
            ItemStack got = null;
            for (ItemStack s : p.getInventory().getContents()) if ("tank".equals(call(items, "id", s))) got = s;
            check("収納してアイテム化(損傷も保持)", (boolean) call(a, "removed") && got != null && Math.abs((Double) call(items, "storedHealth", got) - 1250) < 1, got == null ? null : call(items, "storedHealth", got));
            p.getInventory().clear();
        });
        // 迫撃砲
        then(3, () -> { clear(); a = spawn("mortar", at(0, 0), 0); b = null; p.teleport(at(2, 0)); });
        then(5, () -> interact(box(a)));
        then(5, () -> look(0f, 0f));
        then(20, () -> { check("迫撃砲の仰角", num(call(a, "gunPitch")) < -39, call(a, "gunPitch")); punch(); });
        then(6, () -> { List<?> s = (List<?>) call(ballistics, "shots"); check("砲弾が上へ飛ぶ", s.size() == 1 && ((Vector) get(s.getFirst(), "pos")).getY() > y + 5, s.size()); });
        // 乗ったまま退出
        then(3, () -> { p.leaveVehicle(); clear(); a = spawn("armored_car", at(0, 0), 0); p.teleport(at(3, 0)); });
        then(6, () -> interact(box(a)));
        then(5, () -> { check("装甲車に乗る", p.isInsideVehicle(), ""); int n = w.getEntitiesByClass(ArmorStand.class).size(); quit(p); check("退出後も車両は1台だけ残る", (boolean) call(a, "spawned") && w.getEntitiesByClass(ArmorStand.class).size() == n, n); sp = null; });
    }

    long chutes() { return w.getEntitiesByClass(ItemDisplay.class).stream().filter(d -> d.getScoreboardTags().contains("mw_parachute")).count(); }
    // ---- 航空機・無人機
    void air() {
        then(3, () -> { a = spawn("attack_heli", at(0, 0), 0); p.teleport(at(4, 0)); });
        then(5, () -> interact(box(a)));
        then(3, () -> { check("ヘリに乗る", p.isInsideVehicle(), ""); look(0f, 0f); keys("_"); });
        then(100, () -> { Location l = loc(a); check("ヘリ上昇", l.getY() > y + 15 && (boolean) call(a, "airborne"), l.getY() - y); l0 = l; keys("w"); });
        then(60, () -> { Location l = loc(a); check("ヘリ前進(+Z)", l.getZ() - l0.getZ() > 25 && Math.abs(l.getY() - l0.getY()) < 6, l.toVector().subtract(l0.toVector())); look(90f, 20f); });
        then(40, () -> { float yw = (float) call(a, "yaw"); check("視線へ旋回", Math.abs(yw - 90) < 12, yw); keys(""); swap(); punch(); });
        then(3, () -> check("ロケット発射", !((List<?>) call(ballistics, "shots")).isEmpty(), ((List<?>) call(ballistics, "shots")).size()));
        then(40, () -> { l0 = loc(a); keys("^"); p.setSneaking(true); });
        then(4, () -> { keys(""); p.setSneaking(false); check("空中脱出で落下傘", !p.isInsideVehicle() && p.hasPotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING), p.getLocation().getY() - y); });
        then(20, () -> { check("落下傘が見え、効果が続く", chutes() == 1 && p.hasPotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING), chutes()); p.teleport(at(8, 8)); });
        then(3, () -> check("着地するとすぐ外れる", chutes() == 0 && !p.hasPotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING), chutes()));
        then(140, () -> { check("無人ヘリは自動降下", loc(a).getY() < l0.getY() - 10 && !(boolean) call(a, "removed"), l0.getY() + " -> " + loc(a).getY()); clear(); p.teleport(at(0, 0)); p.setFallDistance(0); });
        // 固定翼
        then(5, () -> { a = spawn("fighter", at(0, 0), 0); });
        then(5, () -> { p.teleport(at(4, 0)); interact(box(a)); });
        then(3, () -> { check("戦闘機に乗る", p.isInsideVehicle(), ""); look(0f, 0f); keys("w"); });
        then(60, () -> { l0 = loc(a); getLogger().info("滑走 速度 " + call(a, "velocity")); look(0f, -25f); });
        then(50, () -> { Location l = loc(a); check("離陸", l.getY() > y + 8 && (boolean) call(a, "airborne") && l.getZ() > l0.getZ() + 30, l.toVector().subtract(l0.toVector())); look(0f, 0f); swap(); b = call(vehicles, "create", "transport_heli", loc(a).add(0, 0, 90), null, null); });
        then(2, () -> look(loc(b).add(0, 1.5, 0)));
        // 目標はすぐ降下するので毎 tick 視線を合わせる
        for (int i = 0; i < 30; i++) { int n = i; then(1, () -> { if (!(boolean) call(b, "removed")) look(loc(b).add(0, 1.5, 0)); if (lockAt == 0 && (boolean) call(get(get(a, "main"), "lock"), "locked")) lockAt = n + 1; }); }
        then(1, () -> { Object lk = get(get(a, "main"), "lock"); check("戦闘機は約0.5秒で捕捉する", lockAt > 0 && lockAt <= 14, lockAt + " tick " + call(lk, "text") + " 目標まで " + loc(a).distance(loc(b))); keys(""); });
        then(3, () -> { look(0f, 60f); });
        for (int i = 0; i < 12; i++) then(10, () -> { if (!(boolean) call(a, "removed")) getLogger().info("急降下 y=" + loc(a).getY() + " z=" + loc(a).getZ() + " v=" + call(a, "velocity") + " 体=" + get(a, "pitch") + " 実体=" + call(a, "spawned") + " 乗=" + p.isInsideVehicle() + " 視線=" + p.getLocation().getPitch()); });
        then(1, () -> { check("墜落で大破", (boolean) call(a, "removed"), hp(a)); check("墜落後の乗員", !p.isInsideVehicle(), p.getHealth()); clear(); if (p.isDead()) p.spigot().respawn(); });
        // 乗車中のテレポートは引き戻されない
        then(20, () -> { p.setGameMode(GameMode.SURVIVAL); p.setHealth(20); p.teleport(at(0, 0)); a = spawn("truck", at(3, 0), 0); });
        then(5, () -> interact(box(a)));
        then(10, () -> { check("トラックに乗る", p.isInsideVehicle(), ""); p.teleport(at(40, 40)); });
        then(5, () -> { check("乗車中のテレポートが有効", p.getLocation().distance(at(40, 40)) < 3, p.getLocation()); clear(); p.teleport(at(0, 0)); });
        // 無人機を撃墜されても操縦者は無傷
        then(5, () -> { p.setHealth(20); a = spawn("recon_drone", at(2, 0), 0); hold("drone_controller", 1); });
        then(5, () -> interact(box(a)));
        for (int i = 0; i < 4; i++) then(4, this::use);
        then(1, () -> { check("右クリック保持では投下しない", p.isInsideVehicle() && ((List<?>) call(ballistics, "shots")).isEmpty(), ""); p.setNoDamageTicks(0); call(a, "damageRaw", 9999.0, null); });
        then(5, () -> { check("撃墜されても操縦者は無傷で戻る", (boolean) call(a, "removed") && p.getHealth() == 20 && p.getLocation().distance(at(0, 0)) < 2 && !p.isInvisible(), p.getHealth()); clear(); });
        // 収納しても残弾は戻らない
        then(5, () -> { a = spawn("tank", at(4, 0), 0); Object arm = ((List<?>) call(a, "arms")).get(0); try { Field f = arm.getClass().getDeclaredField("reserve"); f.setAccessible(true); f.set(arm, 7); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            ItemStack k = (ItemStack) call(items, "packed", "tank", 100.0, 1000.0, call(a, "ammo")); check("収納時の残弾を保持", String.valueOf(call(items, "storedAmmo", k)).contains("+7"), call(items, "storedAmmo", k)); clear(); });
        // 遠隔操縦
        then(30, () -> { p.setGameMode(GameMode.SURVIVAL); p.setHealth(20); p.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING); p.setFallDistance(0); p.teleport(at(0, 0)); a = spawn("recon_drone", at(2, 0), 0); hold("drone_controller", 1); });
        then(5, () -> { l0 = p.getLocation(); interact(box(a)); });
        then(5, () -> { check("ドローン接続", p.isInsideVehicle() && p.isInvisible() && w.getEntitiesByClass(Mannequin.class).size() == 1, w.getEntitiesByClass(Mannequin.class).size()); look(0f, 0f); keys("_"); });
        then(40, () -> { check("ドローン上昇", loc(a).getY() > y + 6, loc(a).getY() - y); keys(""); punch(); });
        then(3, () -> check("擲弾を投下", ((List<?>) call(ballistics, "shots")).size() == 1, ""));
        then(20, () -> { keys("^"); p.setSneaking(true); });
        then(5, () -> { keys(""); p.setSneaking(false); check("切断で元の場所へ戻る", p.getLocation().distance(l0) < 1 && !p.isInvisible() && w.getEntitiesByClass(Mannequin.class).isEmpty(), p.getLocation().distance(l0)); });
        then(5, () -> use());
        then(5, () -> { check("コントローラーで再接続", p.isInsideVehicle(), ""); Mannequin m = w.getEntitiesByClass(Mannequin.class).iterator().next(); h0 = p.getHealth(); m.damage(4); });
        then(5, () -> { check("身代わりへの攻撃で切断され本人が受ける", !p.isInsideVehicle() && p.getHealth() < h0 && p.getLocation().distance(l0) < 2, h0 + " -> " + p.getHealth()); clear(); a = spawn("kamikaze_drone", at(2, 0), 0); b = spawn("truck", at(0, 25), 0); });
        then(5, () -> interact(box(a)));
        then(5, () -> { check("自爆ドローン接続", p.isInsideVehicle(), ""); look(0f, 0f); keys("_"); });
        then(15, () -> { keys("w"); h0 = hp(b); });
        for (int i = 0; i < 40; i++) then(1, () -> { if (!(boolean) call(a, "removed")) { look(loc(b).add(0, 1, 0)); if (loc(a).distance(loc(b)) < 5) { keys(""); punch(); } } });
        then(5, () -> { check("自爆して目標に損害、操縦者は無傷で戻る", (boolean) call(a, "removed") && hp(b) < h0 && p.getLocation().distance(l0) < 2 && !p.isInvisible(), h0 + " -> " + hp(b)); clear(); });
        // 操縦中の退出
        then(5, () -> { a = spawn("ugv", at(3, 0), 0); });
        then(5, () -> interact(box(a)));
        then(5, () -> { check("無人車接続", p.isInsideVehicle(), ""); keys("w"); });
        then(40, () -> { check("無人車が前進", loc(a).getZ() > 8, loc(a).getZ()); quit(p); check("操縦中に退出しても元の場所", p.getLocation().distance(l0) < 2 && w.getEntitiesByClass(Mannequin.class).isEmpty() && (boolean) call(a, "spawned"), p.getLocation().distance(l0)); sp = null; clear(); });
    }

    // ---- 個人火器
    Zombie z;
    void guns() {
        // 連射: 同じ相手へ続けて当てた弾が、直前の被弾の無敵時間で消えない(26.3 から別の変数になった)
        LivingEntity[] golem = {null}; double[] hp0 = {0};
        then(3, () -> { golem[0] = w.spawn(at(20, 20), org.bukkit.entity.IronGolem.class, g -> g.setAI(false)); });
        then(3, () -> hp0[0] = golem[0].getHealth());
        for (int i = 0; i < 8; i++) then(1, () -> call(ballistics, "damage", golem[0], 5.0, null));
        then(1, () -> { check("続けて当てた弾がすべて効く", Math.abs(hp0[0] - golem[0].getHealth() - 40) < 0.01, hp0[0] + " -> " + golem[0].getHealth()); hp0[0] = golem[0].getHealth(); for (int i = 0; i < 6; i++) call(ballistics, "damage", golem[0], 4.0, null); });
        then(1, () -> { check("同時に当たった散弾もすべて効く", Math.abs(hp0[0] - golem[0].getHealth() - 24) < 0.01, hp0[0] + " -> " + golem[0].getHealth()); golem[0].remove(); });
        then(3, () -> { hold("assault_rifle", 1); p.getInventory().addItem((ItemStack) call(items, "create", "rifle_mag")); z = zombie(at(0, 15)); });
        then(5, () -> { look(z.getLocation().add(0, 1.2, 0)); });
        then(1, () -> firing = 1);
        then(12, () -> { int am = ammo(); check("1回クリックで1〜2発", am == 29 || am == 28, am); firing = 20; });
        then(28, () -> { int am = ammo(); check("左クリック長押しで連射(20tick で約13発)", am < 20 && am > 9, am); firing = 14; });
        then(22, () -> { check("ゾンビを撃破", z.isDead(), z.getHealth()); swap(); });
        then(50, () -> { int am = (int) call(items, "ammo", p.getInventory().getItemInMainHand()); check("装填して予備を消費", am == 30 && (int) call(items, "count", p, "rifle_mag") == 0, am); use(); });
        then(3, () -> { check("構える(モデル切替・ズーム)", pose(p.getInventory().getHeldItemSlot()) == 1 && p.getAttribute(org.bukkit.attribute.Attribute.MOVEMENT_SPEED).getModifiers().size() == 1, p.getAttribute(org.bukkit.attribute.Attribute.MOVEMENT_SPEED).getValue()); sp.connection.handleSetCarriedItem(new ServerboundSetCarriedItemPacket(5)); });
        then(3, () -> { check("持ち替えで構え解除", pose(0) == 0 && p.getAttribute(org.bukkit.attribute.Attribute.MOVEMENT_SPEED).getModifiers().isEmpty(), ""); sp.connection.handleSetCarriedItem(new ServerboundSetCarriedItemPacket(0)); });
        // ダッシュの姿勢: 走ると銃を体の前へ、撃つと戻る
        then(3, () -> { hold("assault_rifle", 1); look(0f, 0f); p.setFoodLevel(20); p.setSprinting(true); });
        then(12, () -> { check("ダッシュで銃を前に寄せる", pose(0) == 2, pose(0)); firing = 10; });
        then(8, () -> { check("撃つと構え直す", pose(0) == 0 && ammo() < 30, pose(0) + " 残弾 " + ammo()); p.setSprinting(false); });
        // 射撃モード
        then(12, () -> { p.setSneaking(true); swap(); });
        then(2, () -> { p.setSneaking(false); hold("assault_rifle", 1); firing = 15; });
        then(20, () -> { check("モード切替で長押しでも1発(または3点射)", ammo() >= 27 && ammo() < 30, ammo()); p.setSneaking(true); swap(); });
        then(2, () -> { swap(); p.setSneaking(false); });
        // 空を狙っている間だけ、本人にだけ見えるバリアを置く
        then(3, () -> { blocks = 0; look(30f, -50f); });
        then(5, () -> { check("空を狙うと照準用の目印を送る", blocks > 0, blocks); blocks = 0; p.getInventory().setItemInMainHand(null); });
        then(5, () -> { check("持ち替えると目印を消す", blocks > 0, blocks); check("実際のブロックは置かない", w.getHighestBlockYAt(0, 0) + 1 == (int) y, w.getHighestBlockYAt(0, 0)); });
        // 銃と部品の組み合わせ
        then(3, () -> {
            Map<?, ?> at = (Map<?, ?>) get(defs(), "attachments"), it = (Map<?, ?>) get(defs(), "items");
            java.util.Set<Object> used = new java.util.HashSet<>();
            List<Object> bare = new ArrayList<>();
            for (Object d : it.values()) {
                if (!"gun".equals(call(d, "type"))) continue;
                Object g = call(d, "id");
                boolean any = false;
                for (Object x : at.values()) if ((boolean) call(defs(), "fits", g, x)) {
                    any = true;
                    used.add(call(x, "id"));
                    Object t = call(defs(), "weapon", g, call(x, "slot") + "=" + call(x, "id"));
                    if (num(call(t, "mag")) < 1 || num(call(t, "damage")) < 0) bare.add(g + "+" + call(x, "id"));
                }
                if (!any && !"launcher".equals(((org.bukkit.configuration.ConfigurationSection) call(d, "data")).getString("class"))) bare.add(g);
            }
            check("部品は100種以上で、どれも付く銃がある", at.size() >= 100 && used.size() == at.size(), at.size() + " 付かない " + at.keySet().stream().filter(k -> !used.contains(k)).toList());
            getLogger().info("部品の付かない銃 " + bare);
            check("地図は20枚", work().size() == 20, work().size());
        });
        // 部品の組み替えと性能
        then(3, () -> { p.getInventory().clear(); hold("assault_rifle", 1); p.setOp(true); Bukkit.dispatchCommand(p, "mw gun"); });
        then(3, () -> {
            check("部品の画面が開く", p.getOpenInventory().getTopInventory().getSize() == 54, p.getOpenInventory().getTopInventory().getSize());
            p.closeInventory();
            ItemStack st = p.getInventory().getItemInMainHand();
            int before = (int) call(call(call(mw, "defs"), "weapon", "assault_rifle", ""), "mag");
            for (String[] q : new String[][]{{"optic", "red_dot"}, {"muzzle", "suppressor"}, {"under", "vertical_grip"}, {"side", "laser_sight"}, {"mag", "extended_mag"}}) call(items, "attach", st, q[0], q[1]);
            p.getInventory().setItemInMainHand(st);
            String att = (String) call(items, "attachments", st);
            check("部品5種を取り付け", att.contains("red_dot") && att.contains("suppressor") && att.contains("extended_mag"), att);
            check("延長弾倉で装弾数が増える", (int) call(call(call(mw, "defs"), "weapon", "assault_rifle", att), "mag") > before, before);
            check("性能が説明文に出る", String.join("", st.getItemMeta().getLore()).contains("威力"), st.getItemMeta().getLore().size());
            check("モデルに部品が付く", st.getItemMeta().getCustomModelDataComponent().getStrings().contains("red_dot"), st.getItemMeta().getCustomModelDataComponent().getStrings());
            heard.remove("gun.suppressed"); look(0f, 0f); firing = 6;
        });
        then(8, () -> check("消音器で銃声が変わる", heard.containsKey("gun.suppressed"), heard.keySet().size()));
        // 対戦車誘導弾: 捕捉して命中
        then(4, () -> { a = call(vehicles, "create", "tank", at(6, 70), null, null); hold("guided_launcher", 1); });
        then(5, () -> { look(loc(a).add(0, 1.2, 0)); punch(); });
        then(5, () -> { check("捕捉前は撃てない", (int) call(items, "ammo", p.getInventory().getItemInMainHand()) == 1, ""); use(); });
        then(35, () -> { h0 = hp(a); look(sp.getYRot() + 4, sp.getXRot()); punch(); });
        then(50, () -> { check("誘導弾が戦車に命中", hp(a) <= h0 - 400, h0 + " -> " + hp(a)); clear(); });
        // 投擲物
        for (String g : new String[]{"frag_grenade", "incendiary_grenade", "flashbang", "smoke_grenade"}) {
            then(15, () -> { hold(g, 2); z = zombie(at(0, 12)); look(0f, 10f); h0 = z.getHealth(); use(); });
            then(90, () -> {
                boolean eff = z.isDead() || z.getHealth() < h0 || !z.getActivePotionEffects().isEmpty();
                check("投擲 " + g, eff && p.getInventory().getItemInMainHand().getAmount() == 1, z.getHealth() + " " + z.getActivePotionEffects().size());
                z.remove();
            });
        }
        then(15, () -> { hold("c4", 2); z = zombie(at(0, 5)); look(0f, 25f); use(); });
        then(30, () -> { check("C4 は自動では爆発しない", !z.isDead(), z.getHealth()); look(0f, -60f); punch(); });
        then(10, () -> check("C4 起爆", z.isDead() || z.getHealth() < 20, z.getHealth()));
        then(5, () -> { call(throwables, "placeMine", p.getUniqueId(), at(0, 12)); z = zombie(at(0, 12)); });
        then(10, () -> check("地雷", z.isDead() || z.getHealth() < 20, z.getHealth()));
        // 装備
        then(5, () -> { for (String g : new String[]{"heavy_helmet", "plate_carrier", "tactical_pants", "combat_boots"}) { hold(g, 1); look(0f, -80f); use(); } });
        then(10, () -> check("装備を右クリックで着る", "heavy_helmet".equals(call(items, "id", p.getInventory().getHelmet())) && "plate_carrier".equals(call(items, "id", p.getInventory().getChestplate())) && p.getAttribute(org.bukkit.attribute.Attribute.ARMOR).getValue() >= 18, p.getAttribute(org.bukkit.attribute.Attribute.ARMOR).getValue()));
        then(2, () -> { p.setHealth(6); hold("medkit", 2); use(); });
        then(3, () -> check("救急キットはすぐには治らない", p.getHealth() < 7, p.getHealth()));
        then(85, () -> { check("救急キット", p.getHealth() >= 17 && p.getInventory().getItemInMainHand().getAmount() == 1, p.getHealth()); });
        // 製造メニュー
        then(3, () -> { p.getInventory().clear(); p.getInventory().addItem(new ItemStack(Material.IRON_INGOT, 5)); p.setOp(false); Bukkit.dispatchCommand(p, "mw menu"); });
        then(2, () -> click(16));     // 拳銃の分類へ
        then(3, () -> {
            org.bukkit.inventory.InventoryView v = p.getOpenInventory();
            int slot = -1;
            for (int i = 18; i < 54; i++) if ("pistol".equals(call(items, "id", v.getTopInventory().getItem(i)))) slot = i;
            Bukkit.getPluginManager().callEvent(new org.bukkit.event.inventory.InventoryClickEvent(v, org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER, slot, org.bukkit.event.inventory.ClickType.LEFT, org.bukkit.event.inventory.InventoryAction.PICKUP_ALL));
            check("素材で製造", (int) call(items, "count", p, "pistol") == 1 && p.getInventory().containsAtLeast(new ItemStack(Material.IRON_INGOT), 1) && !p.getInventory().containsAtLeast(new ItemStack(Material.IRON_INGOT), 2), slot);
            Bukkit.getPluginManager().callEvent(new org.bukkit.event.inventory.InventoryClickEvent(v, org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER, slot, org.bukkit.event.inventory.ClickType.LEFT, org.bukkit.event.inventory.InventoryAction.PICKUP_ALL));
            check("素材不足では作れない", (int) call(items, "count", p, "pistol") == 1, "");
            p.closeInventory();
        });
        // 配置
        then(3, () -> { p.getInventory().clear(); hold("truck", 1); p.teleport(at(0, 0)); look(0f, 50f); use(); });
        then(5, () -> { check("車両アイテムの設置と消費", (int) call(vehicles, "size") == 1 && p.getInventory().getItemInMainHand().getType().isAir(), call(vehicles, "size")); clear(); });
    }

    // ---- 全銃: 発砲して当たる。3つに分けて並列に
    void arsenal(int part) {
        List<String> ids = new ArrayList<>();
        Map<?, ?> defs = (Map<?, ?>) get(call(mw, "defs"), "items");
        for (Object d : defs.values()) if ("gun".equals(call(d, "type"))) ids.add((String) call(d, "id"));
        then(2, () -> { p.setInvulnerable(true); check("個人火器の数", ids.size() >= 300, ids.size()); });
        for (int i = part; i < ids.size(); i += 10) {
            String g = ids.get(i);
            Object w0 = ((Map<?, ?>) get(call(mw, "defs"), "weapons")).get(g);
            if (!"NONE".equals(call(w0, "homing").toString())) continue;
            then(2, () -> { p.getInventory().clear(); hold(g, 1); p.teleport(at(0, 0)); z = zombie(at(0, 9)); look(z.getLocation().add(0, 1.1, 0)); h0 = z.getHealth(); heard.clear(); });
            then(2, () -> firing = 1);
            then(9, () -> { if (!z.isDead() && z.getHealth() >= h0) { look(z.getLocation().add(0, 1.1, 0)); firing = 12; } });
            then(12, () -> {
                ItemStack st = p.getInventory().getItemInMainHand();
                boolean lore = String.join("", st.getItemMeta().getLore()).contains("威力");
                check("銃 " + g, (z.isDead() || z.getHealth() < h0) && ammo() < num(call(w0, "mag")) && lore && heard.keySet().stream().anyMatch(k -> k.startsWith("gun.") && !k.contains("reload")), h0 + " -> " + z.getHealth() + " 残弾 " + ammo());
                z.remove();
            });
        }
    }

    // ---- 全車両: 乗って動かし、全武器を撃つ
    void motor(int part) {
        List<Object> defs = new ArrayList<>(((Map<?, ?>) get(call(mw, "defs"), "vehicles")).values());
        then(2, () -> { p.setInvulnerable(true); check("車両の数", defs.size() >= 50, defs.size()); });
        for (int i = part; i < defs.size(); i += 8) {
            Object d = defs.get(i);
            String id = (String) call(d, "id"), drive = call(d, "drive").toString();
            if (id.equals("robot_dog") || drive.equals("AUTO") || (boolean) call(d, "remote")) continue;
            boolean air = (boolean) call(d, "flies");
            then(3, () -> { clear(); p.setFallDistance(0); p.teleport(at(8, 0)); a = spawn(id, at(0, 0), 0); });
            then(4, () -> { call(vehicles, "enter", p, a); });
            then(3, () -> { l0 = loc(a); check("乗車 " + id, p.isInsideVehicle(), drive); look(0f, 0f); keys(drive.equals("HELI") ? "_" : "w"); });
            then(air ? 70 : 30, () -> {
                double m = loc(a).distance(l0);
                if (drive.equals("TRACKED") || drive.equals("WHEELED") || air) check("移動 " + id, m > (air ? 6 : 2.5), String.format("%.1f", m));
                keys("");
            });
            List<?> arms = (List<?>) call(d, "weapons");
            for (int k = 0; k < arms.size(); k++) {
                then(2, () -> { h0 = rounds(a); keys(drive.equals("PLANE") ? "w" : ""); firing = 6; });
                then(8, () -> { double now = rounds(a); Object lk = get(get(a, "main"), "lock"); Object arm = ((List<?>) call(a, "arms")).get((int) call(a, "selected"));
                    boolean lock = !"NONE".equals(call(get(arm, "w"), "homing").toString());
                    check("武器 " + id + "/" + call(get(arm, "w"), "id"), now < h0 || lock, h0 + " -> " + now + (lock ? " 誘導" : "")); keys(""); swap(); });
            }
        }
        then(3, this::clear);
    }
    double rounds(Object v) { double n = 0; for (Object x : (List<?>) call(v, "arms")) n += num(get(x, "mag")) + num(get(x, "reserve")); return n; }

    // ---- 対戦: 開催 → 出撃 → NPC の戦い → 終了 → 復元
    Object game, match;
    static long replay(World m) { return m.getEntitiesByClass(Mannequin.class).stream().filter(x -> x.getScoreboardTags().contains("mw_replay")).count(); }
    boolean near(boolean want) { return (boolean) call(call(game, "loadouts"), "near", p.getUniqueId()) == want; }
    String stabbed = "";
    /** 後ろに回って近接武器で切る。返すのは切った相手 */
    Object stab(int behind) {
        Object foe = fighters().stream().filter(f -> f != trooper() && alive(f) && get2(f, "side") != get2(trooper(), "side") && get2(f, "vehicle") == null).findFirst().orElse(null);
        if (foe == null) return null;
        LivingEntity e = (LivingEntity) call(foe, "entity");
        Location l = e.getLocation(); l.setPitch(0);
        p.teleport(l.clone().subtract(l.getDirection().multiply(behind)));
        e.setNoDamageTicks(0); e.setHealth(20);
        stabbed = "溜め " + p.getAttackCooldown();
        org.bukkit.event.Listener seen = new org.bukkit.event.Listener() {};
        Bukkit.getPluginManager().registerEvent(org.bukkit.event.entity.EntityDamageByEntityEvent.class, seen, org.bukkit.event.EventPriority.LOWEST, (x, ev) -> {
            var d = (org.bukkit.event.entity.EntityDamageByEntityEvent) ev;
            if (d.getDamager() == p) stabbed += " 判定時 " + p.getAttackCooldown() + " 向き " + Math.round(Math.toDegrees(e.getLocation().getDirection().setY(0).angle(e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0)))) + " 威力 " + d.getDamage() + " 済 " + d.isCancelled();
        }, this);
        p.attack(e);
        org.bukkit.event.HandlerList.unregisterAll(seen);
        stabbed += " 体力 " + e.getHealth() + " " + e.getName();
        return foe;
    }
    Object trooper() { return call(match, "fighter", p.getUniqueId()); }
    double[] cost = new double[2];
    /** 地図の俯瞰図(1ブロック1画素、±400、北が上)を run/chart_<地図>.png に書き、青軍の本拠地から歩いて届くかを調べる */
    void charts(String only) {
        for (Object d : work()) if (only.isEmpty() || call(d, "id").equals(only)) then(1, () -> {
            try {
                String id = (String) call(d, "id");
                ClassLoader l = mw.getClass().getClassLoader();
                long t0 = System.nanoTime();
                Object g = Class.forName("work.maiotanet.modernwarfare.maps.MapGenerator", true, l).getConstructors()[0].newInstance(d), plan = get(g, "plan");
                Method render = null, data = null, get = null;
                for (Class<?> c = plan.getClass(); c != null; c = c.getSuperclass()) for (Method m : c.getDeclaredMethods()) if (m.getName().equals("render")) render = m;
                for (Method m : Class.forName("work.maiotanet.modernwarfare.maps.Pal", true, l).getDeclaredMethods()) if (m.getName().equals("data")) data = m;
                for (Method m : Class.forName("work.maiotanet.modernwarfare.maps.Canvas", true, l).getDeclaredMethods()) if (m.getName().equals("get")) get = m;
                render.setAccessible(true); data.setAccessible(true); get.setAccessible(true);
                int R = 400; int[][] col = new int[R * 2][R * 2], top = new int[R * 2][R * 2];
                Map<Short, Integer> rgb = new HashMap<>();
                for (int cx = -R / 16; cx < R / 16; cx++) for (int cz = -R / 16; cz < R / 16; cz++) {
                    Object c = render.invoke(plan, cx, cz);
                    for (int x = cx * 16; x < cx * 16 + 16; x++) for (int z = cz * 16; z < cz * 16 + 16; z++) for (int y = 206; y > 33; y--) {
                        short b = (short) get.invoke(c, x, y, z);
                        if (b == 0) continue;
                        Integer k = rgb.get(b);
                        if (k == null) { org.bukkit.block.data.BlockData bd = (org.bukkit.block.data.BlockData) data.invoke(null, b); Color q = bd.getMaterial().isAir() ? null : bd.getMapColor(); rgb.put(b, k = q == null || q.getAlpha() == 0 || q.asRGB() == 0 ? -1 : q.asRGB()); }
                        if (k < 0) continue;
                        col[x + R][z + R] = k; top[x + R][z + R] = y; break;
                    }
                }
                java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(R * 2, R * 2, java.awt.image.BufferedImage.TYPE_INT_RGB);
                for (int x = 0; x < R * 2; x++) for (int z = 0; z < R * 2; z++) {
                    double f = 0.86 + Math.clamp((top[x][z] - top[Math.max(0, x - 1)][Math.max(0, z - 1)]) * 0.07, -0.3, 0.14);
                    int c = col[x][z]; im.setRGB(x, z, (int) ((c >> 16 & 255) * f) << 16 | (int) ((c >> 8 & 255) * f) << 8 | (int) ((c & 255) * f));
                }
                javax.imageio.ImageIO.write(im, "png", new java.io.File("../chart_" + id + ".png"));
                getLogger().info("MWCHART " + id + " 生成 " + (System.nanoTime() - t0) / 1000000 + "ms 置けなかった物 " + get2(plan, "skipped"));
                // 歩いて届くか(登り1、降り3まで。水は不可)
                int H = 332, W = H * 2, sea = (int) get2(plan, "sea"); int[] dist = new int[W * W], ys = new int[W * W]; Arrays.fill(dist, -1);
                for (int i = 0; i < W * W; i++) ys[i] = (int) call(g, "surfaceY", i % W - H, i / W - H);
                Object blue = call(d, "blue"); ArrayDeque<Integer> q = new ArrayDeque<>();
                int s = ((int) call(blue, "z") + H) * W + (int) call(blue, "x") + H; dist[s] = 0; q.add(s);
                while (!q.isEmpty()) { int c = q.poll(), x = c % W, z = c / W; for (int[] a : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int nx = x + a[0], nz = z + a[1], n = nz * W + nx; if (nx < 0 || nz < 0 || nx >= W || nz >= W || dist[n] >= 0 || ys[n] - ys[c] > 1 || ys[c] - ys[n] > 3 || ys[n] <= sea && col[nx - H + R][nz - H + R] == Color.fromRGB(64, 64, 255).asRGB()) continue; dist[n] = dist[c] + 1; q.add(n); } }
                Map<String, Object> goals = new LinkedHashMap<>();
                for (Object f : (List<?>) call(d, "flags")) goals.put("旗" + call(f, "key"), f);
                int n = 0; for (Object f : (List<?>) call(d, "sectors")) { goals.put("攻撃側" + ++n, call(f, "attack")); goals.put("防衛側" + n, call(f, "defend")); }
                goals.put("赤本拠地", call(d, "red"));
                for (Map.Entry<String, Object> e : goals.entrySet()) { int x = (int) call(e.getValue(), "x"), z = (int) call(e.getValue(), "z"), v = dist[(z + H) * W + x + H]; check(id + " " + e.getKey() + " へ歩いて届く", v >= 0, "(" + x + "," + z + ") " + v + "歩 高さ " + ys[(z + H) * W + x + H]); }
            } catch (ReflectiveOperationException | java.io.IOException e) { throw new RuntimeException(e); }
        });
    }

    /** 撮影用: 64対64の試合を開いたままにする。MWCam という名前で入った人を OP にする */
    void cam(String map, boolean breakthrough) {
        Bukkit.getServerTickManager().setTickRate(20); Bukkit.setWhitelist(false); Bukkit.setWhitelistEnforced(false);
        Bukkit.getPluginManager().registerEvents(new org.bukkit.event.Listener() {
            /** /cam near|watch|foot: 交戦中の味方 NPC の隣(watch は斜め後ろの上空、foot は隣で敵を見ずに)へ移り、その敵を向く */
            @org.bukkit.event.EventHandler public void on(org.bukkit.event.player.PlayerCommandPreprocessEvent e) {
                if (!e.getMessage().startsWith("/cam")) return;
                e.setCancelled(true);
                if (e.getMessage().contains("guns")) { wall(e.getPlayer()); return; }
                if (e.getMessage().contains("charge")) { charge(e.getPlayer()); return; }
                if (e.getMessage().contains("crowd")) { crowd(e.getPlayer(), e.getMessage().contains("fight")); return; }
                boolean watch = e.getMessage().contains("watch");
                int[] n = {0};
                Bukkit.getScheduler().runTaskTimer(MWTest.this, k -> { tries = n[0]; if (look(e.getPlayer(), watch) || ++n[0] > 400) k.cancel(); }, 0, 2);
            }
            /** 全種類の銃を灰色の壁に並べる。/cam guns の後、(0,200,0) から見る */
            private void wall(Player to) {
                org.bukkit.World w = to.getWorld(); int cols = 20, i = 0;
                List<String> ids = new ArrayList<>();
                for (Object d : ((Map<?, ?>) get2(call(mw, "defs"), "items")).values()) if (call(d, "type").toString().equalsIgnoreCase("gun")) ids.add((String) call(d, "id"));
                int rows = (ids.size() + cols - 1) / cols;
                for (int x = -46; x <= 46; x++) for (int y = -26; y <= 26; y++) w.getBlockAt(x, 200 + y, 14).setType(Material.LIGHT_GRAY_CONCRETE, false);
                for (String id : ids) {
                    int c = i % cols, row = i / cols; i++;
                    Location l = new Location(w, (cols - 1) * 1.45 - c * 2.9 + .5, 200 + (rows - 1) * 1.1 - row * 2.2, 13.2);
                    ItemDisplay d = w.spawn(l, ItemDisplay.class);
                    d.setItemStack((ItemStack) call(call(mw, "items"), "create", id));
                    d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED); d.setBrightness(new Display.Brightness(15, 15)); d.setViewRange(8);
                    d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(2.6f), new org.joml.Quaternionf()));
                }
                getLogger().info("MWCAM guns " + ids.size());
            }
            /** 走っている青軍の一団の行く手に立ち、向かってくる兵士を正面から見る */
            private void charge(Player to) {
                List<LivingEntity> run = new ArrayList<>(); List<Vector> go = new ArrayList<>();
                for (Object f : fighters()) if (alive(f) && f.getClass().getSimpleName().equals("Bot") && get2(f, "side") == side(0) && get2(f, "vehicle") == null) {
                    Vector v = ((Vector) get2(f, "vel")).clone().setY(0);
                    if (v.length() > .08) { run.add((LivingEntity) call(f, "entity")); go.add(v.normalize()); }
                }
                Location best = null; int bn = 0;
                for (int i = 0; i < run.size(); i++) for (int back = 10; back <= 26; back += 4) for (double up = 1.6; up < 5; up += 1.1) {
                    Location l = run.get(i).getLocation().add(go.get(i).clone().multiply(back)).add(0, up, 0);
                    if (!l.getBlock().isPassable()) continue;
                    l.setDirection(go.get(i).clone().multiply(-1).setY(-.12)); int n = 0;
                    if (!open(l, 7, .5) || !open(l.clone().add(go.get(i).clone().multiply(6)), 5, .5)) continue;
                    for (int j = 0; j < run.size(); j++) {
                        Vector d = run.get(j).getEyeLocation().toVector().subtract(l.toVector()); double len = d.length();
                        if (len > 5 && len < 45 && d.angle(l.getDirection()) < .6 && go.get(j).dot(go.get(i)) > .5 && l.getWorld().rayTraceBlocks(l, d, len, FluidCollisionMode.NEVER, true) == null) n++;
                    }
                    if (n > bn) { bn = n; best = l; }
                }
                getLogger().info("MWCAM charge " + bn + " / " + run.size());
                if (best != null) to.teleport(best);
            }
            /** 兵士が最も多く見える低空の場所へ移る。fight: 両軍がぶつかっている所だけ */
            private void crowd(Player to, boolean fight) {
                List<LivingEntity> all = new ArrayList<>(), blue = new ArrayList<>();
                for (Object f : fighters()) if (alive(f) && f.getClass().getSimpleName().equals("Bot")) { all.add((LivingEntity) call(f, "entity")); if (get2(f, "side") == side(0)) blue.add((LivingEntity) call(f, "entity")); }
                Location best = null; int bn = 0;
                for (int k = 0; k < 500; k++) {
                    LivingEntity c = all.get((int) (Math.random() * all.size()));
                    double a = Math.random() * 6.283, far = 9 + Math.random() * 9, up = 2.5 + Math.random() * 4.5;
                    Location l = c.getLocation().add(Math.cos(a) * far, up, Math.sin(a) * far);
                    if (!l.getBlock().isPassable()) continue;
                    l.setDirection(c.getLocation().toVector().subtract(l.toVector()));
                    if (!open(l, 6, .5)) continue;
                    Vector see = l.getDirection(); int n = 0, bl = 0;
                    for (LivingEntity o : all) {
                        Vector d = o.getEyeLocation().toVector().subtract(l.toVector()); double len = d.length();
                        if (len < 48 && d.angle(see) < .65 && l.getWorld().rayTraceBlocks(l, d, len, FluidCollisionMode.NEVER, true) == null) { n++; if (blue.contains(o)) bl++; }
                    }
                    if (fight) n = Math.min(bl, n - bl) * 3 + n / 3;
                    if (n > bn) { bn = n; best = l; }
                }
                getLogger().info("MWCAM crowd " + bn + " / " + all.size());
                if (best != null) to.teleport(best);
            }
            private int tries;
            /** カメラの前 dist ブロックに、草や葉も含めて何も無いか */
            private boolean open(Location eye, double dist, double wide) {
                for (double a = -wide; a <= wide + .01; a += wide / 2) for (double b = -.15; b <= .16; b += .15) {
                    Vector v = eye.getDirection().rotateAroundY(a).add(new Vector(0, b, 0)).normalize();
                    for (double t = 0; t < dist; t += .5) if (!eye.clone().add(v.clone().multiply(t)).getBlock().getType().isAir()) return false;
                }
                return true;
            }
            private boolean look(Player to, boolean watch) {
                Location best = null; double bs = 1e9;
                for (int again = 0; again < 6; again++) for (Object f : fighters()) {
                    if (!f.getClass().getSimpleName().equals("Bot") || !alive(f) || get2(f, "side") != side(0) || get2(f, "vehicle") != null) continue;
                    Object t = get2(f, "target");
                    if (t == null || !alive(t) || get2(t, "vehicle") != null) continue;
                    LivingEntity me = (LivingEntity) call(f, "entity"), foe = (LivingEntity) call(t, "entity");
                    Vector d = foe.getEyeLocation().toVector().subtract(me.getEyeLocation().toVector());
                    double len = d.length(), q = Math.abs(len - (watch ? 22 : 16)) + Math.random() * 8;
                    if (len < 6 || len > 45 || q > bs) continue;
                    Vector n = d.clone().setY(0).normalize(), r = new Vector(-n.getZ(), 0, n.getX());
                    Location l = watch ? me.getEyeLocation().subtract(n.clone().multiply(6)).add(r.multiply(2.5)).add(0, 2.5, 0) : me.getLocation().add(r.multiply(Math.random() * 7 - 3.5)).subtract(n.clone().multiply(1 + Math.random() * 5));
                    if (!watch && l.clone().subtract(0, .3, 0).getBlock().isPassable()) continue;
                    if (!l.getBlock().isPassable() || !l.clone().add(0, 1, 0).getBlock().isPassable()) continue;
                    l.setDirection(foe.getEyeLocation().subtract(0, 0.4, 0).toVector().subtract(watch ? l.toVector() : l.toVector().add(new Vector(0, 1.62, 0))));
                    Location eye = l.clone().add(0, watch ? 0 : 1.62, 0);           // 目の前が塞がらず、敵まで射線が通る所だけ
                    Vector to2 = foe.getEyeLocation().toVector().subtract(eye.toVector());
                    if (l.getWorld().rayTraceBlocks(eye, to2, to2.length(), FluidCollisionMode.NEVER, true) != null) continue;
                    if (!open(eye.clone().setDirection(to2), 4, .3)) continue;
                    int seen = 0, pals = 0;                                                    // 周りにも敵が見える所を優先
                    for (Object o : fighters()) if (alive(o) && o.getClass().getSimpleName().equals("Bot") && get2(o, "vehicle") == null) {
                        Vector v = ((LivingEntity) call(o, "entity")).getEyeLocation().toVector().subtract(eye.toVector()); double z = v.length();
                        if (z < 50 && v.angle(to2) < .6 && l.getWorld().rayTraceBlocks(eye, v, z, FluidCollisionMode.NEVER, true) == null) { if (get2(o, "side") != side(0)) seen++; else if (z > 2.5) pals++; }
                    }
                    if (seen < 3 && tries < 60) continue;
                    q -= seen * 6 + Math.min(4, pals) * 4; if (q > bs) continue;
                    bs = q; best = l;
                }
                if (best == null) return false;
                getLogger().info("MWCAM " + best);
                return to.teleport(best);
            }
            @org.bukkit.event.EventHandler public void on(org.bukkit.event.player.PlayerJoinEvent e) { if (e.getPlayer().getName().equals("MWCam")) e.getPlayer().setOp(true); }
        }, this);
        then(3, () -> {
            p.setOp(true); game = call(mw, "game");
            Object md = work().stream().filter(m -> call(m, "id").equals(map)).findFirst().orElseThrow();
            call(game, "start", p, md, get(mw.getClass().getClassLoader(), "work.maiotanet.modernwarfare.Match$Mode", breakthrough ? 1 : 0), 64);
            match = call(game, "match");
        });
        then(1, () -> { until = () -> { waiting = 1500; return false; }; });
    }

    /** 64対64を等速で2分動かし、1 tick の時間を測る */
    void big(String map, boolean breakthrough) {
        List<Double> ms = new ArrayList<>(); long[] t = {0};
        then(3, () -> {
            p.setOp(true); game = call(mw, "game"); t[0] = System.nanoTime();
            Object md = work().stream().filter(m -> call(m, "id").equals(map)).findFirst().orElseThrow();
            call(game, "start", p, md, get(mw.getClass().getClassLoader(), "work.maiotanet.modernwarfare.Match$Mode", breakthrough ? 1 : 0), 64);
            match = call(game, "match");
        });
        then(1, () -> await(() -> get(match, "phase").toString().equals("PLAYING")));
        then(1, () -> { check("準備の時間", true, String.format("%.1f秒", (System.nanoTime() - t[0]) / 1e9)); long[] seen = {-1}; until = () -> {
            waiting = 1500; int k = MinecraftServer.getServer().getTickCount() - 1; long v = MinecraftServer.getServer().getTickTimesNanos()[Math.floorMod(k, 100)];
            if (k != seen[0]) { seen[0] = k; ms.add(v / 1e6); }
            return ms.size() > 2400; }; });
        then(1, () -> {
            List<Double> l = ms.subList(200, ms.size()).stream().sorted().toList(); double avg = l.stream().mapToDouble(d -> d).average().orElse(0);
            long bots = fighters().stream().filter(f -> alive(f)).count();
            int kills = 0, caps = 0; for (Object f : fighters()) { kills += (int) get2(f, "kills"); caps += (int) get2(f, "captures"); }
            check("128人で 1 tick 50ms に収まる " + map, avg < 25 && l.get(l.size() * 99 / 100) < 50, String.format("平均 %.1f 中央 %.1f 99%% %.1f 最大 %.1f ms 生存 %d 撃破 %d 制圧 %d", avg, l.get(l.size() / 2), l.get(l.size() * 99 / 100), l.getLast(), bots, kills, caps));
        });
    }

    /** 試合を最後まで早回しして長さを測る。lean: 0=互角 1=青が圧倒 2=赤が圧倒 */
    private final Map<Object, Integer> hurtSince = new HashMap<>();
    private final Map<Object, Boolean> wasUp = new HashMap<>();
    private final List<Integer> fallTimes = new ArrayList<>();
    void longGame(String map, boolean breakthrough, char lean) {
        int[] t0 = {0, 0};
        then(3, () -> {
            p.setOp(true);
            game = call(mw, "game");
            Object md = null;
            for (Object m : work()) if (call(m, "id").equals(map)) md = m;
            call(game, "start", p, md, get(mw.getClass().getClassLoader(), "work.maiotanet.modernwarfare.Match$Mode", breakthrough ? 1 : 0), 64);
            match = call(game, "match");
        });
        then(1, () -> await(() -> get(match, "phase").toString().equals("PLAYING")));
        then(1, () -> { t0[0] = (int) call(mw, "now"); Bukkit.getServerTickManager().setTickRate(1000); until = () -> {
            waiting = 1500;
            int now = (int) call(mw, "now");
            if (lean != '0' && now % 5 == 0) for (Object f : fighters()) if (f.getClass().getSimpleName().equals("Bot") && alive(f) && get2(f, "side") == side(lean == '1' ? 1 : 0)) { LivingEntity e = (LivingEntity) call(f, "entity"); if (e.getHealth() > 5) e.setHealth(5); }
            if (now % 5 == 0) falls();
            for (Object f : fighters()) {           // 最初の被弾から倒れるまでの時間
                if (!f.getClass().getSimpleName().equals("Bot")) continue;
                boolean up = alive(f) && !(boolean) get2(f, "down");
                double hp = up ? ((LivingEntity) call(f, "entity")).getHealth() : 0;
                if (up && hp >= 20) hurtSince.remove(f);
                else if (up) hurtSince.putIfAbsent(f, now);
                else if (wasUp.getOrDefault(f, false)) { Integer h = hurtSince.remove(f); fallTimes.add(h == null ? 0 : now - h); }
                wasUp.put(f, up);
            }
            if ((now - t0[0]) % 6000 == 0) getLogger().info("MWLONG " + (now - t0[0]) / 1200 + "分 " + get(match, "tickets") + " 区画 " + get(match, "sector") + " 戦死 " + deaths(0) + "/" + deaths(1) + " 拠点 " + ((List<?>) get(match, "flags")).stream().map(g -> String.valueOf(get(g, "owner")).charAt(0)).toList());
            if ((now - t0[0]) % 6000 == 0) {              // 同じ所に固まっていないか
                Map<String, Integer> at = new HashMap<>();
                for (Object f : fighters()) if (f.getClass().getSimpleName().equals("Bot") && alive(f) && get2(f, "vehicle") == null) { Location l = ((Entity) call(f, "entity")).getLocation(); at.merge(String.valueOf(get2(f, "side")).charAt(0) + " " + l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ() + " " + get2(f, "state"), 1, Integer::sum); }
                getLogger().info("MWCROWD " + at.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(8).map(e -> e.getValue() + "人 " + e.getKey()).toList());
            }
            return get(match, "phase").toString().equals("ENDED");
        }; });
        then(1, () -> {
            double min = ((int) call(mw, "now") - t0[0]) / 1200.0;
            check("試合の長さ " + map + (breakthrough ? " ブレークスルー" : " コンクエスト") + " 片寄り" + lean, min >= 14 && min <= 60.1, String.format("%.1f分 勝者 %s 戦力 %s 区画 %s 戦死 %d/%d", min, get(match, "winner"), get(match, "tickets"), get(match, "sector"), deaths(0), deaths(1)));
            fallTimes.sort(null);
            int n = fallTimes.size();
            if (n > 0) getLogger().info(String.format("MWTTK 倒れた数 %d 即死 %.0f%% 中央値 %.1f秒 25%% %.1f秒 75%% %.1f秒", n, 100.0 * fallTimes.stream().filter(x -> x <= 1).count() / n, fallTimes.get(n / 2) / 20.0, fallTimes.get(n / 4) / 20.0, fallTimes.get(n * 3 / 4) / 20.0));
            fell.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(24).forEach(e -> getLogger().info("MWFALL " + e.getValue() + " " + e.getKey()));
            Bukkit.getServerTickManager().setTickRate(60);
        });
    }

    /** 地図のあちこちから全拠点へ、NPC と同じ歩き方を模擬し、同じ所を往復して進めなくなる場所を探す */
    void flow(String map) {
        then(3, () -> {
            p.setOp(true); game = call(mw, "game");
            Object md = work().stream().filter(m -> call(m, "id").equals(map)).findFirst().orElseThrow();
            call(game, "start", p, md, get(mw.getClass().getClassLoader(), "work.maiotanet.modernwarfare.Match$Mode", 0), 2);
            match = call(game, "match");
        });
        then(1, () -> await(() -> get(match, "phase").toString().equals("PLAYING")));
        then(1, () -> {
            Object nav = get(match, "nav");
            Class<?> n = nav.getClass();
            int walks = 0, bad = 0;
            Map<String, Integer> where = new HashMap<>();
            try {
                Method field = n.getDeclaredMethod("field", int.class, boolean.class, int.class), aim = n.getDeclaredMethod("aim", int[].class, int.class);
                Method slide = n.getDeclaredMethod("slide", int[].class, int.class, double.class, double.class, double.class, double.class), cell = n.getDeclaredMethod("cell", double.class, double.class), nx = n.getDeclaredMethod("x", int.class), nz = n.getDeclaredMethod("z", int.class), ny = n.getDeclaredMethod("y", int.class);
                for (Method m : List.of(field, aim, slide, cell, nx, nz, ny)) m.setAccessible(true);
                Random r = new Random(7);
                int size = (int) get(nav, "w") * (int) get(nav, "h"), lane = 0;
                for (Object g : (List<?>) get(match, "flags")) {
                    Location to = (Location) get(g, "at");
                    int[] f = (int[]) field.invoke(nav, cell.invoke(nav, to.getX(), to.getZ()), false, lane++ % 3);
                    for (int i = 0; i < 1500; i++) {
                        int c = r.nextInt(size);
                        if (f[c] == Integer.MAX_VALUE) continue;
                        walks++;
                        double x = (int) nx.invoke(nav, c) + .5, z = (int) nz.invoke(nav, c) + .5, vx = 0, vz = 0;
                        int best = f[c], since = 0;
                        for (int t = 0; t < 6000 && best > 25; t++) {
                            int k = (int) aim.invoke(nav, f, c);
                            double dx = (int) nx.invoke(nav, k) + .5 - x, dz = (int) nz.invoke(nav, k) + .5 - z, d = Math.hypot(dx, dz);
                            if (k == c) dx = dz = 0; else { dx *= .23 / d; dz *= .23 / d; }
                            vx = vx * .6 + dx * .4; vz = vz * .6 + dz * .4;
                            double[] q = (double[]) slide.invoke(nav, f, c, x, z, vx, vz);
                            x = q[0]; z = q[1]; c = (int) cell.invoke(nav, x, z);
                            if (f[c] < best) { best = f[c]; since = t; }
                            if (t - since > 200) {
                                bad++;
                                where.merge((int) nx.invoke(nav, c) + "," + (int) ny.invoke(nav, c) + "," + (int) nz.invoke(nav, c) + (f[c] == Integer.MAX_VALUE ? " 経路なし" : k == c ? " 進む先なし" : " 往復"), 1, Integer::sum);
                                break;
                            }
                        }
                    }
                }
            } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            where.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(20).forEach(e -> getLogger().info("MWFLOW " + e.getValue() + " " + e.getKey()));
            check("どこからでも拠点まで歩ける " + map, walks > 1000 && bad == 0, bad + "/" + walks + " 場所 " + where.size());
        });
    }

    void war(String map, boolean breakthrough) {
        then(3, () -> {
            p.setOp(true);
            game = call(mw, "game");
            p.getInventory().clear();
            hold("assault_rifle", 1);
            p.getInventory().addItem(new ItemStack(Material.DIAMOND, 7));
            p.setSprinting(true);
            p.teleport(at(5, 5));
            Object md = null;
            for (Object m : work()) if (call(m, "id").equals(map)) md = m;
            Object mode = get(call(mw, "game").getClass().getClassLoader(), "work.maiotanet.modernwarfare.Match$Mode", breakthrough ? 1 : 0);
            call(game, "start", p, md, mode, 12);
            match = call(game, "match");
            w.setGameRule(GameRule.KEEP_INVENTORY, true);
            check("準備中は持ち物がそのまま", p.getInventory().contains(Material.DIAMOND, 7), "");
            if (breakthrough) p.setHealth(0);       // 準備中に死亡画面のまま待つ
            check("開催", match != null && trooper() != null, map);
        });
        then(1, () -> await(() -> get(match, "phase").toString().equals("PLAYING")));
        then(1, () -> {
            check("準備が終わる", get(match, "phase").toString().equals("PLAYING"), get(match, "phase"));
            check("出撃待ちは観戦状態", p.getGameMode() == GameMode.SPECTATOR && p.getWorld().getName().equals("mw_" + map), p.getGameMode() + " " + p.getWorld().getName());
            check("出撃メニュー", p.getOpenInventory().getTopInventory().getSize() == 54, "");
            var sb = ((org.bukkit.craftbukkit.scoreboard.CraftScoreboard) p.getScoreboard()).getHandle();
            check("敵の名前だけを隠す", !sb.getPlayerTeams().isEmpty() && sb.getPlayerTeams().stream().allMatch(t -> t.getNameTagVisibility() == net.minecraft.world.scores.Team.Visibility.HIDE_FOR_OTHER_TEAMS), sb.getPlayerTeams().stream().map(t -> t.getNameTagVisibility()).toList());
            check("両軍12人", (long) call(match, "count", side(0)) == 12 && (long) call(match, "count", side(1)) == 12, call(match, "count", side(0)) + "/" + call(match, "count", side(1)));
            click(15);
        });
        then(5, () -> {
            check("出撃", p.getGameMode() == GameMode.SURVIVAL && (boolean) get2(trooper(), "alive"), p.getLocation().toVector());
            check("兵科の装備", !p.getInventory().getItem(0).getType().isAir() && p.getInventory().getLeggings() != null && !p.getInventory().contains(Material.DIAMOND), p.getInventory().getItem(0).getItemMeta().getItemName());
            check("足場の上", p.getLocation().getBlock().isPassable() && !p.getLocation().subtract(0, 1, 0).getBlock().isPassable(), p.getLocation().getBlock().getType());
        });
        for (int i = 0; i < 6; i++) then(10, () -> { for (Object f : fighters()) if (alive(f)) start.putIfAbsent(f, ((Entity) call(f, "entity")).getLocation()); });
        then(300, () -> {
            int moved = 0, n = 0;
            for (Object f : fighters()) {
                if (!alive(f) || !f.getClass().getSimpleName().equals("Bot")) continue;
                Location l = ((Entity) call(f, "entity")).getLocation();
                if (start.containsKey(f)) { n++; if (start.get(f).distance(l) > 12) moved++; }
                if (get2(f, "vehicle") == null && !l.clone().add(0, 1, 0).getBlock().isPassable()) stuck.put(f, l);
            }
            check("NPC の名前が重ならない", fighters().stream().map(f -> get2(f, "name")).distinct().count() == fighters().size(), fighters().stream().map(f -> (String) get2(f, "name")).limit(12).toList());
            check("NPC が前進する", n > 5 && moved >= n / 2, moved + "/" + n);
            for (var x : stuck.entrySet()) getLogger().info("MWBURY " + get2(x.getKey(), "name") + " " + x.getValue().toVector() + " " + x.getValue().getBlock().getType() + "/" + x.getValue().clone().add(0, 1, 0).getBlock().getType() + " 状態 " + get2(x.getKey(), "state"));
            cars = 0;
            for (Object v : (Iterable<?>) call(vehicles, "all")) { cars++; cabs.put(v, loc(v)); }
            check("車両が配置される", cars > 6, cars); check("無人の車両は拠点ごとに1台", ((List<?>) get(match, "wild")).size() >= 6, ((List<?>) get(match, "wild")).size());
            p.setGameMode(GameMode.SURVIVAL);
        });
        then(40, () -> {      // 段を上がる一瞬は数えず、2秒たっても同じ場所で埋まったままの人を調べる
            long still = stuck.entrySet().stream().filter(x -> alive(x.getKey()) && get2(x.getKey(), "vehicle") == null).filter(x -> { Location l = ((Entity) call(x.getKey(), "entity")).getLocation(); getLogger().info("MWBURY 2秒後 " + l.toVector()); return !l.add(0, 1, 0).getBlock().isPassable(); }).count();
            check("NPC が壁に埋まらない", still == 0 && stuck.size() < 3, still + "/" + stuck.size());
        });
        for (int i = 0; i < 60; i++) then(25, this::sample);
        then(1, () -> { check("最初は付近を拡大した地図", near(true), ""); });
        then(25, () -> { check("拡大した地図が出る", ((List<?>) get2(trooper(), "hud")).stream().anyMatch(l -> l.toString().codePoints().anyMatch(c -> c >= 0xF0000)), ""); call(call(game, "loadouts"), "near", p.getUniqueId(), false); });
        // 両軍が別々の拠点へ向かうと出会うまで時間がかかるので、交戦が始まるまで(最長5000tick)待つ
        then(1, () -> { waiting = 5000; until = () -> { if (tick % 25 == 0) sample(); return hides > (breakthrough ? 20 : 70) && fighters().stream().mapToInt(f -> (int) get2(f, "kills")).sum() > 3; }; });
        then(1, () -> {
            check("遮蔽を使うが、隠れすぎない", using * 5 > danger && states.getOrDefault("HIDE", 0) < danger * (danger > 140 ? .27 : .35), using + "/" + danger + " 状態 " + states);
            check("隠れた NPC は敵の射線を切っている", hidden * 100 > hides * (hides > 45 ? 70 : 50), hidden + "/" + hides);
            check("無人の車両が開始時に置かれる", ((List<?>) get(match, "wild")).size() > 0 && (boolean) get(match, "wildDone"), ((List<?>) get(match, "wild")).size());
            double far = drove; int crewed = 0;
            for (Object v : (Iterable<?>) call(vehicles, "all")) if (cabs.containsKey(v)) { if (get(v, "crew") != null) crewed++; far = Math.max(far, cabs.get(v).distance(loc(v))); }
            check("NPC が車両を操縦して進む", far > 25, "最大 " + Math.round(far) + "m 操縦中 " + crewed);
            double ms = MinecraftServer.getServer().getAverageTickTimeNanos() / 1e6;
            int kills = 0, caps = 0;
            for (Object f : fighters()) { kills += (int) get2(f, "kills"); caps += (int) get2(f, "captures"); }
            Map<Side3, int[]> kd = new java.util.TreeMap<>();
            for (Object f : fighters()) if (!(f.getClass().getSimpleName().equals("Trooper"))) {
                double s = (double) get2(f, "skill");
                int[] a = kd.computeIfAbsent(s < 0.3 ? Side3.下手 : s < 0.6 ? Side3.並 : Side3.上手, k -> new int[3]);
                a[0]++; a[1] += (int) get2(f, "kills"); a[2] += (int) get2(f, "deaths");
            }
            StringBuilder sb = new StringBuilder();
            kd.forEach((k, a) -> sb.append(k).append(' ').append(a[0]).append("人 ").append(a[1]).append("撃破/").append(a[2]).append("戦死  "));
            check("NPC に腕前の差がある", kd.size() == 3, sb);
            check("NPC どうしが戦う", kills > 3, kills + "撃破  青の戦死 " + deaths(0) + " 赤の戦死 " + deaths(1));
            check("拠点が動く", caps > 0 || breakthrough, caps + "制圧");
            check("戦力が減る", num(((Map<?, ?>) get(match, "tickets")).get(side(0))) < (breakthrough ? 68 : 810) || deaths(0) == 0 || (int) get(match, "sector") > 0, get(match, "tickets"));
            if (breakthrough) ((Map<Object, Double>) get(match, "tickets")).merge(side(0), 500.0, Double::sum);      // 残りの試験の間に、戦力切れで終わらないように
            check("処理が遅れない(平均 25ms/tick 未満)", ms < 25, String.format("%.1f", ms));
            check("画面表示", p.getScoreboard().getObjective("mw") != null, "");
            call(match, "hud", trooper(), (int) call(mw, "now"));      // 情報欄は5tickごとの更新なので、今の状態にそろえてから数える
            List<?> hud = (List<?>) get2(trooper(), "hud");
            getLogger().info("MWHUD " + String.join("|", hud.stream().map(String::valueOf).toList()));
            check("ミニマップに拠点と味方が出る", hud.size() == 15 && hud.get(3).toString().chars().filter(c -> c >= 0xE200 && c < 0xEC00).count() >= 7 + fighters().stream().filter(f -> f != trooper() && alive(f) && get2(f, "side") == get2(trooper(), "side")).count(), hud.size() + "行");
        });
        // 被弾して戦死 → 出撃待ち → 再出撃
        then(5, () -> { if (!alive(trooper())) call(match, "deploy", trooper(), ((List<?>) call(match, "spawns", trooper())).getFirst()); });
        then(140, () -> { if (!alive(trooper())) call(match, "deploy", trooper(), ((List<?>) call(match, "spawns", trooper())).getFirst()); });
        then(70, () -> { sp.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket()); boolean up = alive(trooper()); p.setNoDamageTicks(0); if (up) p.damage(100); check("戦死で死亡画面を出さず出撃待ちへ", !p.isDead() && !alive(trooper()) && p.getGameMode() == GameMode.SPECTATOR, up + " " + p.getGameMode()); });
        then(130, () -> { call(call(game, "menu"), "deploy", p); click(15); });
        then(3, () -> { check("再出撃", alive(trooper()), p.getGameMode()); call(call(game, "menu"), "squads", p); for (int k = 19; k < 24 && get(get2(trooper(), "squad"), "order") == null; k++) { click(k); Bukkit.getScheduler().runTask(this, () -> { }); } });
        then(3, () -> { Object sq = get2(trooper(), "squad"); check("分隊長が拠点を指示", get(sq, "order") != null || breakthrough, ((List<?>) get(sq, "members")).size()); p.closeInventory(); });
        // 味方の弾は当たらない、敵には当たる
        then(3, () -> {
            Object mate = null, foe = null;
            for (Object f : fighters()) if (f != trooper() && alive(f)) { if (get2(f, "side") == get2(trooper(), "side")) mate = f; else foe = f; }
            check("味方の判定", mate != null && (boolean) call(game, "allied", p, call(mate, "entity")), "");
            check("敵の判定", foe != null && (boolean) call(game, "hostile", call(foe, "entity"), p.getUniqueId()), "");
        });
        // 近接武器: 正面は普通の威力、背後から振り切ると確殺、続けては出せない
        then(3, () -> { p.setInvulnerable(true); p.setHealth(20); hold("combat_knife", 1); });
        then(25, () -> { Object f = stab(-1); check("正面からのナイフでは倒れない", f != null && alive(f), f == null ? "相手なし" : ((LivingEntity) call(f, "entity")).getHealth()); });
        then(25, () -> { p.setHealth(20); p.setNoDamageTicks(200); Object f = stab(1); check("背後からのナイフは確殺", f != null && !alive(f) && !(boolean) get2(f, "down"), stabbed); });
        then(25, () -> { p.setHealth(20); p.setNoDamageTicks(200); Object f = stab(1); check("確殺は続けて出せない", f != null && alive(f), f == null ? "相手なし" : ((LivingEntity) call(f, "entity")).getHealth()); });
        // 区域の外: 猶予の後でダメージ
        then(3, () -> {
            p.setInvulnerable(false); p.setNoDamageTicks(0); p.setHealth(20);
            setf(trooper(), "outside", 0); call(match, "outside", trooper(), p, null, 10.0);
            double a0 = p.getHealth(); setf(trooper(), "outside", 100); p.setNoDamageTicks(0); call(match, "outside", trooper(), p, null, 10.0);
            check("区域外は猶予の後にダメージ", a0 == 20 && p.getHealth() < 20, a0 + " -> " + p.getHealth()); setf(trooper(), "outside", 0); p.setHealth(20); p.setInvulnerable(true);
        });
        // 置いてある樽は開かず、扉は使える
        then(3, () -> {
            org.bukkit.block.Block k = p.getLocation().add(0, 3, 0).getBlock(); org.bukkit.block.data.BlockData was = k.getBlockData(); List<String> r = new ArrayList<>();
            for (Material m : List.of(Material.BARREL, Material.CRAFTING_TABLE, Material.OAK_DOOR)) {
                k.setBlockData(m.createBlockData(), false);
                var e = new org.bukkit.event.player.PlayerInteractEvent(p, org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK, p.getInventory().getItemInMainHand(), k, org.bukkit.block.BlockFace.NORTH, org.bukkit.inventory.EquipmentSlot.HAND);
                Bukkit.getPluginManager().callEvent(e); r.add(m + "=" + e.useInteractedBlock());
            }
            k.setBlockData(was, false);
            check("樽と作業台は開かない", r.get(0).endsWith("DENY") && r.get(1).endsWith("DENY") && !r.get(2).endsWith("DENY"), r);
        });
        then(3, () -> { p.teleport(at(0, 0)); check("試合場の外へは移れない", p.getWorld().getName().equals("mw_" + map), p.getWorld().getName()); });
        // 空の敵車両は奪える。乗員がいれば乗れない
        then(3, () -> {
            p.setHealth(20); p.setNoDamageTicks(200);
            if (!alive(trooper())) { check("車両の試験の前提", false, "戦死中"); return; }
            Object v = call(vehicles, "create", "truck", p.getLocation(), null, null);
            try { Field f = v.getClass().getDeclaredField("side"); f.setAccessible(true); f.set(v, side(get2(trooper(), "side") == side(0) ? 1 : 0)); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            Object bot = fighters().stream().filter(f -> f != trooper() && alive(f)).findFirst().orElse(null);
            try { Field f = v.getClass().getDeclaredField("crew"); f.setAccessible(true); f.set(v, bot); check("乗員のいる敵車両には乗れない", !(boolean) call(vehicles, "enter", p, v), ""); f.set(v, null); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            check("空の敵車両を奪う", (boolean) call(vehicles, "enter", p, v) && get(v, "side") == get2(trooper(), "side"), get(v, "side"));
            p.leaveVehicle();
        });
        // 待つ間は上空の定位置から離れられない・陣営は続けて替えられない
        then(3, () -> { p.setInvulnerable(false); if (alive(trooper())) call(match, "kill", trooper(), null); p.closeInventory(); });
        then(12, () -> p.teleport(p.getLocation().add(90, 0, 40)));
        then(12, () -> {
            Location o = (Location) call(match, "overlook", trooper());
            check("出撃待ちの間は敵陣へ飛べない", p.getLocation().distance(o) < 5, p.getLocation().distance(o));
            Object was = get2(trooper(), "side"); call(match, "switchSide", trooper());
            Object now = get2(trooper(), "side"); call(match, "switchSide", trooper());
            check("陣営は続けて替えられない", was != now && get2(trooper(), "side") == now, was + " " + now + " " + get2(trooper(), "side"));
            ((Map<?, ?>) get(match, "sideAt")).clear(); call(match, "switchSide", trooper()); ((Map<?, ?>) get(match, "sideAt")).clear();
        });
        // 車両に乗って出撃する
        then(3, () -> { if (alive(trooper())) call(match, "kill", trooper(), null); call(call(game, "menu"), "deploy", p); });
        then(130, () -> {
            String key = null; List<String> all = new ArrayList<>();
            for (Object r : (List<?>) call(match, "rides", trooper())) { all.add(call(r, "key") + "=" + call(r, "left") + "/" + call(r, "max") + (call(r, "block") == null ? "" : "(" + call(r, "block") + ")")); if (key == null && call(r, "block") == null) key = (String) call(r, "key"); }
            check("車両出撃の一覧", key != null, all);
            org.bukkit.inventory.Inventory top = p.getOpenInventory().getTopInventory();
            StringBuilder ic = new StringBuilder();
            for (int k = 0; k < 54; k++) if (top.getItem(k) != null) ic.append('|').append(k).append('=').append(top.getItem(k).getType());
            getLogger().info("MWTITLE " + p.getOpenInventory().getTitle() + ic);
            int flags = 0, mates = 0;
            for (int k = 0; k < 54; k++) if (k % 9 < 6 && top.getItem(k) != null) { String nm = top.getItem(k).getItemMeta().getItemName(); if (nm.contains("拠点 ")) flags++; if (nm.contains("分隊員")) mates++; }
            check("出撃の地図に拠点と分隊員が並ぶ", flags == 7 && mates > 0 || breakthrough && flags == 7, flags + " " + mates);
            Object mate = ((List<?>) call(match, "spawns", trooper())).stream().filter(z -> call(z, "mate") != null).findFirst().orElse(null);
            if (mate != null) {
                setf(trooper(), "pick", "base"); call(call(game, "menu"), "refresh", p);
                String nm = (String) call(mate, "name");
                for (int k = 0; k < 54; k++) if (k % 9 < 6 && top.getItem(k) != null && top.getItem(k).getItemMeta().getItemName().contains(nm)) { ((Runnable) ((Map<?, ?>) get(top.getHolder(), "act")).get(k)).run(); break; }
                check("地図で分隊員を選べる", get(trooper(), "pick").equals(call(mate, "key")) && !alive(trooper()), get(trooper(), "pick"));
                setf(trooper(), "pick", "base");
            }
            for (Object id : ((Map<?, ?>) get(defs(), "vehicles")).keySet()) for (String g : new String[]{"armor_light", "armor_airlight"}) if ((boolean) call(defs(), "fits", ((Map<?, ?>) get(defs(), "vehicles")).get(id), ((Map<?, ?>) get(defs(), "gears")).get(g))) wear((String) id, g);
            Object no = key == null ? "無し" : call(match, "ride", trooper(), key);
            Object v = call(vehicles, "riding", p);
            check("車両に乗って出撃", no == null && alive(trooper()) && v != null && get(v, "side") == get2(trooper(), "side"), key + " " + no);
            check("出撃した車両に選んだ装備が付く", v != null && (map.startsWith("ww2_") /* 大戦の車両に付く装備は無い */ || call(call(v, "def"), "gear").toString().startsWith("armor=")), v == null ? "" : call(call(v, "def"), "id") + " " + call(call(v, "def"), "gear"));
            p.closeInventory();
        });
        then(3, () -> { p.setOp(false); chat.clear(); p.performCommand("mw menu"); });
        then(3, () -> { check("権限が無ければ試合中の /mw menu は開かない", p.getOpenInventory().getTopInventory().getSize() != 54 && chat.stream().anyMatch(c -> c.contains("試合中は使えません")), chat); p.setOp(true); });
        then(5, () -> { check("対戦中の /mw menu", p.performCommand("mw menu") && p.getOpenInventory().getTopInventory().getSize() == 54, p.getOpenInventory().getTitle()); p.closeInventory(); p.leaveVehicle(); });
        // 仮死と蘇生
        then(3, () -> {
            p.setGameMode(GameMode.SURVIVAL); keys("");
            if (!alive(trooper())) { check("仮死の試験の前提", false, "戦死中"); return; }
            p.teleport((Location) call(match, "scatter", ((List<?>) call(match, "spawns", trooper())).getFirst()));
            p.setNoDamageTicks(0); setf(trooper(), "protectUntil", 0); p.setHealth(4);
            before = p.getInventory().getItem(0).getType();
            p.damage(10);
        });
        then(15, () -> {
            check("倒れて仮死になる", (boolean) get2(trooper(), "down") && !alive(trooper()) && p.getPose() == Pose.SWIMMING && p.getGameMode() == GameMode.SURVIVAL, p.getPose() + " " + p.getHealth());
            check("仮死中は銃を持てない", call(items, "held", p) == null && p.getInventory().getItem(0).getType() == Material.BELL, "");
            Object mate = null, other = null, foe = null;
            for (Object f : fighters()) if (f != trooper()) { if (get2(f, "side") != get2(trooper(), "side")) foe = f; else if (get2(f, "squad") != get2(trooper(), "squad") && !get(f, "kit").toString().equals("MEDIC")) other = f; }
            Class<?> rc = get(match, "rescue").getClass();
            try { Method ok = rc.getDeclaredMethod("allowed", get2class(), get2class()); ok.setAccessible(true); check("別の分隊と敵は起こせない", !(boolean) ok.invoke(null, other, trooper()) && !(boolean) ok.invoke(null, foe, trooper()), ""); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            chat.clear();
            p.performCommand("mw radio medic");
        });
        then(3, () -> {
            check("仮死中も無線を送れる", chat.stream().anyMatch(c -> c.contains("衛生兵!")), chat);
            for (Object f : fighters()) if (f != trooper() && alive(f) && get2(f, "vehicle") == null && get2(f, "squad") == get2(trooper(), "squad")) { ((Entity) call(f, "entity")).teleport(p.getLocation().add(1, 0, 0)); setf(f, "helpAt", 0); }
            setf(trooper(), "downUntil", (int) call(mw, "now") + 1200);
        });
        then(1, () -> await(() -> {
            if (waiting % 40 == 0) for (Object f : fighters()) if (f != trooper() && alive(f) && get2(f, "vehicle") == null && get2(f, "squad") == get2(trooper(), "squad") && get2(f, "help") == null) { ((Entity) call(f, "entity")).teleport(p.getLocation().add(1, 0, 0)); setf(f, "helpAt", 0); }
            if (waiting % 100 == 0) { StringBuilder b = new StringBuilder(); for (Object f : fighters()) if (f != trooper() && get2(f, "side") == get2(trooper(), "side") && get2(f, "squad") == get2(trooper(), "squad")) b.append(alive(f) ? "生" : (boolean) get2(f, "down") ? "倒" : "死").append(get2(f, "vehicle") != null ? "車" : "").append(get2(f, "help") == trooper() ? "救" : "").append(get2(f, "target") != null ? "敵" : "").append(alive(f) ? Math.round(((Entity) call(f, "entity")).getLocation().distance(p.getLocation())) : ""); trace.add(b.toString()); }
            return !(boolean) get2(trooper(), "down");
        }));
        then(2, () -> { check("NPC が起こしてくれる", alive(trooper()) && p.getInventory().getItem(0).getType() == before && p.getPose() != Pose.SWIMMING && p.getHealth() >= 6 && p.getHealth() <= 11, "体力 " + p.getHealth() + " " + p.getPose() + " " + trace); });
        then(1, () -> {
            mateBot = fighters().stream().filter(f -> f != trooper() && alive(f) && get2(f, "vehicle") == null && get2(f, "side") == get2(trooper(), "side")).findFirst().orElseThrow();
            Object sq = get2(mateBot, "squad"); setf(mateBot, "squad", get2(trooper(), "squad"));
            for (Object f : fighters()) if (f != mateBot && f != trooper()) { setf2(f, "helpAt", Integer.MAX_VALUE); setf2(f, "help", null); }
            call(get(match, "rescue"), "down", mateBot, null);
            kitWas = get(trooper(), "kit"); setf(trooper(), "kit", kitOf(0));
            p.setNoDamageTicks(400); setf(trooper(), "protectUntil", Integer.MAX_VALUE);
        });
        for (int i = 0; i < 9; i++) then(10, () -> { if ((boolean) get2(mateBot, "down")) { p.teleport(((Entity) call(mateBot, "entity")).getLocation()); keys("^"); } });
        then(1, () -> check("5秒より前には起きない", (boolean) get2(mateBot, "down"), get2(mateBot, "revive")));
        then(25, () -> { check("仲間を起こすと体力はハート3個", alive(mateBot) && Math.abs(((LivingEntity) call(mateBot, "entity")).getHealth() - 6) < 3, alive(mateBot) ? ((LivingEntity) call(mateBot, "entity")).getHealth() : "起きない"); keys(""); });
        then(2, () -> { if (alive(mateBot)) call(get(match, "rescue"), "down", mateBot, null); setf(trooper(), "kit", kitOf(3)); });
        for (int i = 0; i < 6; i++) then(10, () -> { if ((boolean) get2(mateBot, "down")) { p.teleport(((Entity) call(mateBot, "entity")).getLocation()); keys("^"); } });
        then(5, () -> { check("衛生兵は早く、半分まで戻す", alive(mateBot) && Math.abs(((LivingEntity) call(mateBot, "entity")).getHealth() - 10) < 3, alive(mateBot) ? ((LivingEntity) call(mateBot, "entity")).getHealth() : "起きない 進み " + get2(mateBot, "revive") + " down " + get2(mateBot, "down") + " 自分 " + alive(trooper()) + p.isSneaking() + prone() + get(trooper(), "kit") + " 距離 " + (get2(mateBot, "body") == null ? "体なし" : ((Entity) get2(mateBot, "body")).getLocation().distance(p.getLocation()))); keys(""); setf(trooper(), "kit", kitWas); chat.clear(); p.performCommand("mw radio attack"); });
        then(3, () -> { check("無線で拠点を指示", chat.stream().anyMatch(c -> c.contains("拠点を攻撃")) && get(get2(trooper(), "squad"), "order") != null, chat); p.performCommand("mw radio"); });
        then(2, () -> { check("無線の画面", p.getOpenInventory().getTopInventory().getSize() == 27, p.getOpenInventory().getTitle()); p.closeInventory(); setf(trooper(), "protectUntil", 0); call(get(match, "rescue"), "down", trooper(), null); });
        then(5, () -> { p.getInventory().setHeldItemSlot(8); use(); });
        then(5, () -> check("あきらめると出撃待ちへ", !(boolean) get2(trooper(), "down") && p.getGameMode() == GameMode.SPECTATOR && !prone() && p.getInventory().isEmpty(), p.getGameMode()));
        then(130, () -> { call(call(game, "menu"), "deploy", p); click(15); });
        then(3, () -> check("その後も出撃できる", alive(trooper()) && p.getPose() == Pose.STANDING, p.getPose()));
        // 拠点の置き場と補給地点
        then(3, () -> {
            Map<?, ?> bays = (Map<?, ?>) get(match, "bays");
            check("どの拠点にも決まった置き場がある", bays.size() == 7 && bays.values().stream().allMatch(l -> ((List<?>) l).size() >= 4), bays.values().stream().map(l -> ((List<?>) l).size()).toList());
            Location home = (Location) call(match, "base", call(get2(match, "map"), get2(trooper(), "side") == side(0) ? "blue" : "red"));
            p.teleport(home.clone().add(2, 0, 0)); setf(trooper(), "protectUntil", (int) call(mw, "now") + 100000);
            String am = ((org.bukkit.configuration.ConfigurationSection) call(call(items, "def", p.getInventory().getItem(0)), "data")).getString("ammo");
            while ((int) call(items, "count", p, am) > 1) call(items, "take", p, am);
            mags = am;
        });
        then(90, () -> {
            check("補給地点で歩兵の弾が増える", (int) call(items, "count", p, mags) >= 2, call(items, "count", p, mags));
            left = call(vehicles, "deploy", "m1a2", p.getLocation().add(0, 1, 0), get2(trooper(), "side"));
            setf(left, "health", 400.0); Object arm = ((List<?>) call(left, "arms")).getFirst(); setf(arm, "reserve", 0);
            check("補給の試験の車両に乗る", (boolean) call(vehicles, "enter", p, left), "");
        });
        then(200, () -> {
            check("補給地点で車両が自力で直る", num(call(left, "health")) > 700, call(left, "health"));
            check("補給地点で車両の弾が戻る", !(boolean) call(left, "needsAmmo"), call(left, "ammo"));
            p.leaveVehicle(); call(vehicles, "discard", left); setf(trooper(), "protectUntil", 0);
        });
        // 拠点の置き場の車両は、乗り捨てると枠が戻る
        then(3, () -> {
            check("拠点に車両の置き場がある", ((List<?>) get(match, "depots")).size() >= 7, ((List<?>) get(match, "depots")).size());
            depot = ((List<?>) get(match, "depots")).getFirst();
            Location far = p.getLocation().add(70, 0, 0); far.setY(far.getWorld().getHighestBlockYAt(far) + 1);
            Object v = call(vehicles, "create", "truck", far, null, null);
            @SuppressWarnings("unchecked") Map<Object, Object> out = (Map<Object, Object>) get(depot, "out");
            out.put(v, (int) call(mw, "now") - 1900);
            left = v;
        });
        then(25, () -> check("乗り捨てた車両の枠が戻る", !((Map<?, ?>) get(depot, "out")).containsKey(left) && (boolean) call(left, "removed"), ((Map<?, ?>) get(depot, "out")).size()));
        then(3, () -> check("戦闘記録がチャットに出る", chat.stream().anyMatch(c -> c.contains("戦死") || c.contains("»")), chat.size()));
        if (breakthrough) {
            then(3, () -> {
                List<?> fl = (List<?>) get(match, "flags");
                for (Object f : fl) if ("FCGDE".contains((String) get(f, "key"))) setf(f, "owner", side(1));      // 試合中に取られていても、始めの状態から見る
                call(match, "sector", 0); check("最初の区画の出撃地点", rear(0).equals("base") && rear(1).equals("flagF flagC flagG"), rear(0) + " / " + rear(1));
                for (Object f : fl) if ("AB".contains((String) get(f, "key"))) setf(f, "owner", side(0));
                call(match, "sector", 1); check("次の区画の出撃地点", rear(0).equals("flagA flagB") && rear(1).equals("flagD flagE"), rear(0) + " / " + rear(1));
                call(match, "sector", 2); check("最後の区画は防衛側が本拠地から", rear(1).equals("base"), rear(1));
                call(match, "sector", 0);
            });
            then(3, () -> { p.setSprinting(false); p.damage(1000); if (alive(trooper())) call(match, "kill", trooper(), null); });
            then(130, () -> { call(call(game, "menu"), "deploy", p); click(53); click(15); });      // 退出と出撃を同じ tick に押す
            then(10, () -> {
                check("退出と出撃の同時操作でも持ち物が戻る", p.getInventory().contains(Material.DIAMOND, 7) && p.getWorld() == w, p.getWorld().getName());
                check("最後の1人が抜けると閉じる", call(game, "match") == null && Bukkit.getWorld("mw_" + map) == null && (int) call(vehicles, "size") == 0, "");
                check("退避ファイルが残らない", !new java.io.File(((org.bukkit.plugin.Plugin) mw).getDataFolder(), "players/" + p.getUniqueId() + ".yml").exists(), "");
            });
            return;
        }
        then(3, () -> { p.setSprinting(false); call(match, "finish", side(0)); check("決着", get(match, "phase").toString().equals("ENDED"), get(match, "winner")); });
        then(1, () -> { World m = p.getWorld(); await(() -> replay(m) > 0 || call(game, "match") == null); });
        then(1, () -> check("いちばんの場面を流す", replay(p.getWorld()) > 0 && p.getSpectatorTarget() instanceof ItemDisplay, replay(p.getWorld()) + "人 " + p.getSpectatorTarget()));
        then(1, () -> { World m = p.getWorld(); await(() -> board(m).size() > 0 || call(game, "match") == null); });
        then(15, () -> {
            List<String> b = board(p.getWorld());
            String name = b.stream().filter(s -> s.contains("(AI) ")).findFirst().orElse("");
            check("成績表を見せる", p.getSpectatorTarget() instanceof ItemDisplay && p.getLocation().getY() > 200 && b.stream().filter(s -> s.split("\n", -1).length == 17).count() >= 12, b.size() + "個 " + p.getLocation().getY());
            check("成績表に AI の印が付く", !name.isEmpty(), name.lines().limit(4).toList());
        });
        then(1, () -> await(() -> call(game, "match") == null));       // いちばんの場面を流す分だけ延びる
        then(5, () -> {
            check("終了後に試合が閉じる", call(game, "match") == null && Bukkit.getWorld("mw_" + map) == null, "");
            check("持ち物と場所が戻る", p.getInventory().contains(Material.DIAMOND, 7) && "assault_rifle".equals(call(items, "id", p.getInventory().getItemInMainHand())) && p.getWorld() == w && p.getLocation().distance(at(5, 5)) < 3 && p.getGameMode() == GameMode.SURVIVAL,
                    p.getLocation().toVector() + " " + p.getGameMode());
            check("ダッシュ姿勢が残らない", pose(p.getInventory().getHeldItemSlot()) == 0, "");
            check("車両が残らない", (int) call(vehicles, "size") == 0, call(vehicles, "size"));
        });
    }
    enum Side3 { 下手, 並, 上手 }
    /** 上空の成績表の文字 */
    static List<String> board(World w) { return w.getEntitiesByClass(org.bukkit.entity.TextDisplay.class).stream().filter(d -> d.getLocation().getY() > w.getMaxHeight() - 30).map(d -> org.bukkit.ChatColor.stripColor(d.getText())).toList(); }
    int deaths(int i) { return fighters().stream().filter(f -> get2(f, "side") == side(i)).mapToInt(f -> (int) get2(f, "deaths")).sum(); }
    final Map<Object, Object[]> stood = new HashMap<>();
    final Map<String, Integer> fell = new HashMap<>();
    /** 倒れた・戦死した場所(32マス単位)と原因を数える */
    void falls() {
        for (Object f : fighters()) {
            Object[] o = stood.get(f);
            if (o != null && !alive(f)) {
                org.bukkit.event.entity.EntityDamageEvent d = ((LivingEntity) o[0]).getLastDamageCause();
                Location l = (Location) o[1], k = d instanceof org.bukkit.event.entity.EntityDamageByEntityEvent b ? b.getDamager().getLocation() : null;
                String at = String.valueOf(get2(f, "side")).charAt(0) + " ", far = k == null ? "" : k.distance(l) < 30 ? " 近" : k.distance(l) < 70 ? " 中" : " 遠";
                fell.merge("場所 " + at + Math.floorDiv(l.getBlockX() + 16, 32) * 32 + "," + Math.floorDiv(l.getBlockZ() + 16, 32) * 32, 1, Integer::sum);
                fell.merge("原因 " + at + (d == null ? "?" : d.getCause()) + (k == null ? "" : ((org.bukkit.event.entity.EntityDamageByEntityEvent) d).getDamager().isInsideVehicle() ? " 車両" : " 歩兵") + far, 1, Integer::sum);
                stood.remove(f);
            } else if (alive(f) && call(f, "entity") instanceof LivingEntity e) stood.put(f, new Object[]{e, e.getLocation()});
        }
    }

    int danger, using, hides, hidden;
    String mags;
    /** その軍の NPC が出撃できる場所(分隊員を除く) */
    String rear(int s) {
        Object b = fighters().stream().filter(f -> get2(f, "side") == side(s) && f.getClass().getSimpleName().equals("Bot")).findFirst().get();
        return String.join(" ", ((List<?>) call(match, "spawns", b)).stream().map(x -> (String) call(x, "key")).filter(k -> !k.startsWith("mate")).toList());
    }
    double walk() { return p.getAttribute(org.bukkit.attribute.Attribute.MOVEMENT_SPEED).getValue(); }
    void extra() {
        // 弾薬箱は歩兵専用
        then(3, () -> { p.getInventory().clear(); p.getInventory().setHeldItemSlot(0); p.getInventory().setItem(3, (ItemStack) call(items, "create", "assault_rifle")); hold("ammo_crate", 2); use(); });
        then(3, () -> check("弾薬箱で銃の弾が増える", (int) call(items, "count", p, "rifle_mag") >= 5 && p.getInventory().getItemInMainHand().getAmount() == 1 && java.util.Arrays.stream(p.getInventory().getContents()).filter(java.util.Objects::nonNull).count() >= 3, java.util.Arrays.stream(p.getInventory().getContents()).filter(java.util.Objects::nonNull).map(s -> call(items, "id", s) + "x" + s.getAmount()).toList()));
        // 手当ては持ち替えると中止
        then(3, () -> { p.getInventory().clear(); p.setHealth(6); hold("medkit", 2); use(); });
        then(20, () -> p.getInventory().setHeldItemSlot(1));
        then(80, () -> { check("持ち替えると手当てを中止", p.getHealth() < 12 && p.getInventory().getItem(0).getAmount() == 2, p.getHealth()); p.setHealth(20); });
        // 発煙弾の煙の塊
        then(3, () -> { p.getInventory().clear(); p.teleport(at(0, 0)); hold("smoke_grenade", 1); look(0f, 20f); use(); });
        then(80, () -> check("煙の塊が並ぶ", puffs() == 26, puffs()));
        then(330, () -> check("時間がたつと煙が消える", puffs() == 0, puffs()));
        // 車両の照準器
        then(3, () -> { p.getInventory().clear(); h0 = walk(); a = spawn("m1a2", at(0, 0), 0); p.teleport(at(5, 0)); hold("binoculars", 1); });
        then(5, () -> interact(box(a)));
        then(12, () -> { check("戦車に乗る", p.isInsideVehicle() && !(boolean) call(a, "sight", p), ""); use(); });
        then(5, () -> check("右クリックで照準器を覗く", (boolean) call(a, "sight", p) && walk() < h0 * .2 && ((List<?>) call(ballistics, "shots")).isEmpty(), walk()));
        then(5, () -> { double n = rounds(a); punch(); setf(this, "h0b", n); });
        then(5, () -> { check("覗いたまま左クリックで撃てる", rounds(a) < h0b && (boolean) call(a, "sight", p), h0b + " -> " + rounds(a)); use(); });
        then(5, () -> check("もう一度で戻る", !(boolean) call(a, "sight", p) && Math.abs(walk() - h0) < 1e-6, walk()));
        then(12, this::use);
        then(5, () -> { check("また覗ける", (boolean) call(a, "sight", p), ""); p.leaveVehicle(); });
        then(5, () -> { check("降りると拡大が戻る", !(boolean) call(a, "sight", p) && Math.abs(walk() - h0) < 1e-6, walk()); clear(); });
        // 戦車砲の至近弾と、車両で轢く・押し出す
        then(5, () -> { p.teleport(at(40, 0)); z = zombie(at(4, 20)); z2 = zombie(at(0, 26)); Object wp = ((Map<?, ?>) get(call(mw, "defs"), "weapons")).get("tank_cannon");
            for (Entity e : new Entity[]{z, z2}) { ((LivingEntity) e).setAI(false); ((LivingEntity) e).getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).setBaseValue(200); ((LivingEntity) e).setHealth(200); ((LivingEntity) e).getEquipment().setHelmet((ItemStack) call(items, "create", "combat_helmet")); ((LivingEntity) e).getEquipment().setChestplate((ItemStack) call(items, "create", "light_vest")); }
            call(ballistics, "fire", at(0, 5).add(0, 3, 0), at(0, 20).toVector().subtract(at(0, 5).add(0, 3, 0).toVector()).normalize(), wp, 0.0, null, UUID.randomUUID(), null, null); });
        then(10, () -> { check("戦車砲の4m横の歩兵は倒れる威力", 200 - z.getHealth() > 25, 200 - z.getHealth()); z.setHealth(200); Object wp = ((Map<?, ?>) get(call(mw, "defs"), "weapons")).get("tank_cannon"); Location f = at(4, 8).add(0, 1, 0);
            call(ballistics, "fire", f, z.getLocation().add(0, 1, 0).toVector().subtract(f.toVector()).normalize(), wp, 0.0, null, UUID.randomUUID(), null, null); });
        then(10, () -> { check("戦車砲の直撃は即死", 200 - z.getHealth() > 60, 200 - z.getHealth()); z.remove(); ((Entity) z2).remove(); });
        then(5, () -> { a = spawn("m1a2", at(0, 0), 0); z = zombie(at(0, 14)); z.setAI(false); z.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).setBaseValue(200); z.setHealth(200); p.teleport(at(5, 0)); hold("binoculars", 1); });
        then(5, () -> interact(box(a)));
        then(12, () -> { look(0f, 0f); keys("w"); });
        then(60, () -> { check("走る戦車で轢ける", z.getHealth() < 185, 200 - z.getHealth()); keys("s"); });
        then(40, () -> { keys(""); z.remove(); });
        then(20, () -> { Location l = loc(a); z3 = w.spawn(l.clone().add(1, 0, 0), org.bukkit.entity.Cow.class); });
        then(30, () -> { check("止まった車体の中の相手を押し出す", (double) call(a, "distance", z3.getLocation().toVector()) > 0 && z3.getHealth() == 10, call(a, "distance", z3.getLocation().toVector()) + " " + z3.getHealth()); z3.remove(); p.leaveVehicle(); });
        // 走破性: 2ブロックの段差を越え、角の引っかかりは擦り抜ける
        then(5, () -> { clear(); a = spawn("m1a2", at(0, 0), 0); for (int i = -4; i <= 4; i++) for (int k = 10; k < 24; k++) for (int h = 0; h < 2; h++) at(i, k).add(0, h, 0).getBlock().setType(Material.STONE); p.teleport(at(5, 0)); });
        then(5, () -> interact(box(a)));
        then(12, () -> { look(0f, 0f); keys("w"); });
        then(50, () -> { check("戦車が2ブロックの段差を越える", loc(a).getZ() - at(0, 0).getZ() > 14 && loc(a).getY() > y + 1.5, loc(a).toVector().subtract(at(0, 0).toVector())); keys(""); p.leaveVehicle(); });
        then(5, () -> { clear(); for (int i = -4; i <= 4; i++) for (int k = 10; k < 24; k++) for (int h = 0; h < 2; h++) at(i, k).add(0, h, 0).getBlock().setType(Material.AIR);
            for (int h = 0; h < 4; h++) for (int k = 10; k < 12; k++) at(2, k).add(0, h, 0).getBlock().setType(Material.OBSIDIAN); a = spawn("m1a2", at(0, 0), 0); p.teleport(at(5, 0)); });
        then(5, () -> interact(box(a)));
        then(12, () -> { look(0f, 0f); keys("w"); });
        then(110, () -> { check("角の引っかかりを擦り抜ける", loc(a).getZ() - at(0, 0).getZ() > 16 && Math.abs(loc(a).getX() - at(0, 0).getX()) > .3, loc(a).toVector().subtract(at(0, 0).toVector())); keys(""); p.leaveVehicle(); for (int h = 0; h < 4; h++) for (int k = 10; k < 12; k++) at(2, k).add(0, h, 0).getBlock().setType(Material.AIR); });
        then(5, this::clear);
        // 無人機の操縦中、ロボット犬はついて来ない
        then(5, () -> { p.teleport(at(0, 0)); dog = (Wolf) call(dogs, "create", at(3, 0), p, null); a = spawn("kamikaze_drone", at(0, 4), 0); });
        then(20, () -> { l0 = dog.getLocation(); call(call(vehicles, "remote"), "start", p, a); });
        then(3, () -> keys("_"));
        then(60, () -> { look(0f, 0f); keys("w"); });
        then(80, () -> { check("操縦中は犬が待つ", (boolean) call(call(vehicles, "remote"), "active", p) && loc(a).distance(l0) > 25 && dog.getLocation().distance(l0) < 4, "機体 " + loc(a).distance(l0) + " 犬 " + dog.getLocation().distance(l0)); keys(""); call(call(vehicles, "remote"), "end", p); });
        then(10, () -> { check("操縦が終わると犬はまた従う", !dog.isSitting(), ""); clear(); });
        then(3, () -> { try { Class<?> n = Class.forName("work.maiotanet.modernwarfare.Nms", true, mw.getClass().getClassLoader()); java.lang.reflect.Method m = n.getDeclaredMethod("supine", Player.class, Iterable.class); m.setAccessible(true); m.invoke(null, p, List.of()); Field f = n.getDeclaredField("noPose"); f.setAccessible(true); check("倒れた人をあおむけに見せる通信を作れる", !f.getBoolean(null), ""); } catch (ReflectiveOperationException e) { check("倒れた人をあおむけに見せる通信を作れる", false, e); } });
    }
    double h0b;
    final Map<Object, Location> stuck = new HashMap<>();
    int puffs() { return (int) w.getEntitiesByClass(ItemDisplay.class).stream().filter(d -> { var k = d.getItemStack().getItemMeta().getItemModel(); return d.isValid() && k != null && k.getKey().startsWith("smoke_puff"); }).count(); }
    org.bukkit.entity.Cow z3;
    final Map<String, Integer> states = new TreeMap<>();
    /** 脅威を感じている歩兵 NPC の動きを数える */
    void sample() {
        cabs.forEach((v, l) -> { if (get(v, "crew") != null && l.getWorld() == loc(v).getWorld()) drove = Math.max(drove, l.distance(loc(v))); });
        int now = (int) call(mw, "now");
        for (Object f : fighters()) {
            if (!alive(f) || !f.getClass().getSimpleName().equals("Bot") || get2(f, "vehicle") != null) continue;
            Object st = get2(f, "state");
            boolean seen = get2(f, "target") != null || now - (int) get2(f, "hurtAt") < 60;
            if (seen) { danger++; if (!st.toString().equals("ADVANCE")) using++; states.merge(st.toString(), 1, Integer::sum); }
            Object foe = get2(f, "memory");
            if (!st.toString().equals("HIDE") || foe == null || !alive(foe) || now - (int) get2(f, "seenAt") > 100) continue;
            Location eye = ((LivingEntity) call(foe, "entity")).getEyeLocation(), me = ((Entity) call(f, "entity")).getLocation().add(0, .4, 0);
            Vector d = me.toVector().subtract(eye.toVector());
            hides++;
            if (d.length() < 1 || eye.getWorld().rayTraceBlocks(eye, d, d.length(), FluidCollisionMode.NEVER, true) != null) hidden++;
        }
    }

    // ---- 匍匐とスライディング
    void stance() {
        join();
        then(5, () -> { hold("assault_rifle", 1); ground(true); keys("^"); });
        then(2, () -> keys(""));
        then(5, () -> { check("1回のしゃがみでは伏せない", !prone(), p.getPose()); });
        then(20, () -> { roofs = 0; ground(true); keys("^"); });
        then(1, () -> keys(""));
        then(1, () -> { ground(true); keys("^"); });
        then(1, () -> keys(""));
        then(30, () -> check("しゃがみ2回で伏せる", prone() && p.getPose() == Pose.SWIMMING && p.getEyeHeight() < .6 && roofs > 0, p.getPose() + " 目 " + p.getEyeHeight() + " 天井 " + roofs));
        then(1, () -> {
            for (int i = -1; i < 2; i++) for (int j = -1; j < 2; j++) { org.bukkit.block.Block g = p.getLocation().add(3 + i, 0, j).getBlock(); for (int h = 0; h < 2; h++) { org.bukkit.block.data.Bisected d = (org.bukkit.block.data.Bisected) Material.TALL_GRASS.createBlockData(); d.setHalf(h == 0 ? org.bukkit.block.data.Bisected.Half.BOTTOM : org.bukkit.block.data.Bisected.Half.TOP); g.getRelative(0, h, 0).setBlockData(d, false); } }
            p.teleport(p.getLocation().add(3, 0, 0)); roofs = 0;
        });
        then(5, () -> { check("背の高い草の中でも天井が付いて移る", roofs >= 9, roofs); use(); firing = 5; });
        then(10, () -> { check("伏せたまま構えて撃てる", prone() && pose(p.getInventory().getHeldItemSlot()) == 1, p.getPose()); keys("_"); });
        then(4, () -> { check("ジャンプで起きる", !prone() && p.getPose() == Pose.STANDING, p.getPose()); keys(""); });
        then(40, () -> { p.setSprinting(true); });
        then(3, () -> { pushes = 0; ground(true); keys("^"); });
        then(6, () -> check("ダッシュ中のしゃがみで滑る", (boolean) call(call(mw, "stance"), "sliding", p) && pushes > 2, pushes));
        then(20, () -> { check("滑りが止まる", !(boolean) call(call(mw, "stance"), "sliding", p), ""); keys(""); p.setSprinting(false); p.getInventory().clear(); });
        then(20, () -> { ground(true); keys("^"); });
        then(1, () -> keys(""));
        then(1, () -> { ground(true); keys("^"); });
        then(1, () -> keys(""));
        then(3, () -> check("銃が無い普段の操作は変えない", !prone(), p.getPose()));
    }
    void ground(boolean on) { sp.connection.handleMovePlayer(new ServerboundMovePlayerPacket.StatusOnly(on, false)); }
    void water() {
        then(5, () -> { for (int i = 0; i < 3; i++) for (int h = 0; h < 2; h++) at(20 + i, 0).add(0, h, 0).getBlock().setType(Material.WATER, false); p.teleport(at(21, 0)); call(call(mw, "stance"), "lie", p, true); });
        then(20, () -> { check("水の中でも仮死の姿勢が解けない", prone(), p.getPose() + " 水 " + p.isInWater()); call(call(mw, "stance"), "stand", p); });
        then(5, () -> check("解除で立つ", !prone(), p.getPose()));
    }
    boolean prone() { return (boolean) call(call(mw, "stance"), "prone", p); }

    // ---- ロビーの分隊と TAB の成績表
    final List<ServerPlayer> others = new ArrayList<>();
    Player buddy, rival;
    Object party, mine, foe;

    Player fake(String name) { return fake(name, x -> {}, locale); }
    /** before は参加の前に行うこと */
    Player fake(String name, java.util.function.Consumer<Player> before, String locale) {
        MinecraftServer srv = MinecraftServer.getServer();
        GameProfile gp = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name);
        ServerPlayer o = new ServerPlayer(srv, ((org.bukkit.craftbukkit.CraftWorld) w).getHandle(), gp, info(locale));
        before.accept(o.getBukkitEntity());
        srv.getPlayerList().placeNewPlayer(new FakeConnection(), o, CommonListenerCookie.createInitial(gp, false));
        o.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        others.add(o);
        return o.getBukkitEntity();
    }
    FakeConnection client(Player x) {
        try {
            Field f = net.minecraft.server.network.ServerCommonPacketListenerImpl.class.getDeclaredField(Compat.CONNECTION);
            f.setAccessible(true);
            return (FakeConnection) f.get(((org.bukkit.craftbukkit.entity.CraftPlayer) x).getHandle().connection);
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    void click(Player x, int slot) {
        Bukkit.getPluginManager().callEvent(new org.bukkit.event.inventory.InventoryClickEvent(x.getOpenInventory(), org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER, slot, org.bukkit.event.inventory.ClickType.LEFT, org.bukkit.event.inventory.InventoryAction.PICKUP_ALL));
    }
    String item(Player x, int slot) {
        ItemStack st = x.getOpenInventory().getTopInventory().getItem(slot);
        return st == null ? "" : ChatColor.stripColor(st.getItemMeta().getItemName() + " " + String.join(" ", Objects.requireNonNullElse(st.getItemMeta().getLore(), List.of())));
    }
    Object partyOf(Player x) { return call(game, "party", x.getUniqueId()); }
    List<?> members(Object q) { return (List<?>) get(q, "members"); }
    Object of(Player x) { return call(match, "fighter", x.getUniqueId()); }
    Object squadOf(Object f) { return get2(f, "squad"); }
    List<?> inSquad(Object q) { return (List<?>) get(q, "members"); }
    long bots(Object q) { return inSquad(q).stream().filter(f -> f.getClass().getSimpleName().equals("Bot")).count(); }
    long count(int i) { return (long) call(match, "count", side(i)); }
    static String plain(String s) { return ChatColor.stripColor(s); }
    /** x の TAB で、その名前の行(印と色つき) */
    String row(Player x, String name) {
        return client(x).listed().stream().map(s -> s.text).filter(s -> (" " + plain(s) + " ").contains(" " + name + " ")).findFirst().orElse("");
    }
    static String markOf(String row) { return row.isEmpty() ? "" : plain(row).substring(0, 1); }
    String nameOf(Object f) { return (String) get2(f, "name"); }
    List<String> sidebar(Player x) { return ((List<?>) get2(of(x), "hud")).stream().map(String::valueOf).toList(); }
    static final List<String> SQUADS = List.of("アルファ", "ブラボー", "チャーリー", "デルタ", "エコー", "フォックス", "ゴルフ", "ホテル");
    boolean noSquadName(String s) { return SQUADS.stream().noneMatch(s::contains); }
    /** TAB に出ている本物のプレイヤーの行がなく、足した行が slots 本 */
    final Set<String> paged = new HashSet<>();
    boolean pinned = true;
    void table(String n, Player x, int slots) {
        List<Slot> l = client(x).listed();
        boolean real = Bukkit.getOnlinePlayers().stream().anyMatch(o -> client(x).tab.containsKey(o.getUniqueId()) && client(x).tab.get(o.getUniqueId()).listed);
        check(n, l.size() == slots && !real && l.stream().allMatch(s -> s.profile.length() <= 16) && l.stream().map(s -> s.profile).distinct().count() == slots, l.size() + "行 本物が出ている=" + real);
    }
    /** 成績表が残らず、本物のプレイヤーが一覧に戻る */
    void restored(String n, Player x) {
        Map<UUID, Slot> t = client(x).tab;
        boolean ok = t.keySet().stream().allMatch(u -> Bukkit.getPlayer(u) != null) && Bukkit.getOnlinePlayers().stream().allMatch(o -> t.containsKey(o.getUniqueId()) && t.get(o.getUniqueId()).listed);
        check(n, ok, t.size() + "行 / " + Bukkit.getOnlinePlayers().size() + "人");
    }
    void deployAll() {
        for (Player x : List.of(p, buddy, rival)) {
            Object t = of(x);
            if (!(boolean) get2(t, "alive")) call(match, "deploy", t, ((List<?>) call(match, "spawns", t)).getFirst());
            setf(t, "protectUntil", Integer.MAX_VALUE);
        }
    }
    void startMatch(int size) {
        Object md = work().getFirst();
        call(game, "start", p, md, get(mw.getClass().getClassLoader(), "work.maiotanet.modernwarfare.Match$Mode", 0), size);
        match = call(game, "match");
    }

    void squad() {
        join(false);
        then(5, () -> { p.setOp(true); game = call(mw, "game"); buddy = fake("Buddy"); rival = fake("Rival"); });
        then(5, () -> { for (Player x : List.of(p, buddy, rival)) Bukkit.dispatchCommand(x, "mw lobby"); });
        then(30, () -> {
            ItemStack flag = p.getInventory().getItem(2);
            check("ホットバーに分隊の道具", flag != null && flag.getType() == Material.WHITE_BANNER, flag);
            check("分隊なしの表示", client(p).footer.contains("分隊なし"), client(p).footer);
            p.getInventory().setHeldItemSlot(2);
            Bukkit.getPluginManager().callEvent(new org.bukkit.event.player.PlayerInteractEvent(p, org.bukkit.event.block.Action.RIGHT_CLICK_AIR, flag, null, BlockFace.SELF, org.bukkit.inventory.EquipmentSlot.HAND));
        });
        then(3, () -> { check("道具で分隊の画面が開く", item(p, 4).contains("分隊を作る"), item(p, 4)); Bukkit.dispatchCommand(buddy, "mw squad"); click(p, 4); });
        then(3, () -> {
            party = partyOf(p);
            check("分隊を作る", party != null && members(party).size() == 1 && (boolean) get(party, "fill"), "");
            check("ほかの人の画面も更新される", item(buddy, 9).contains("Tester の分隊"), item(buddy, 9));
            click(buddy, 9);
        });
        then(3, () -> {
            check("分隊に入る", partyOf(buddy) == party && members(party).size() == 2 && item(p, 11).contains("Buddy"), members(party));
            check("分隊員へ知らせる", chat.stream().anyMatch(s -> s.contains("Buddy が分隊に入りました")), "");
            click(buddy, 22); click(buddy, 10);
            call(game, "toggleFill", buddy); call(game, "kick", buddy, p.getUniqueId());
        });
        then(3, () -> { check("分隊長以外は切り替えも外すこともできない", (boolean) get(party, "fill") && members(party).size() == 2 && partyOf(p) == party, ""); click(p, 11); });
        then(3, () -> { check("分隊長がメンバーを外す", partyOf(buddy) == null && members(party).size() == 1, members(party)); click(buddy, 9); });
        then(3, () -> click(p, 22));
        then(3, () -> {
            check("分隊長が NPC 補充を切る", !(boolean) get(party, "fill") && partyOf(buddy) == party && item(buddy, 22).contains("NPC で補わない"), item(buddy, 22));
            chat.clear();
            Bukkit.dispatchCommand(buddy, "mw s hello");
            check("試合の外の分隊チャット", chat.stream().filter(s -> s.contains("Buddy: hello")).count() == 2, chat);
        });
        then(30, () -> check("待機ワールドに分隊を表示", client(buddy).footer.contains("Tester") && client(buddy).footer.contains("Buddy") && client(buddy).listed().size() == 3, client(buddy).footer + " " + client(buddy).listed().size()));
        then(3, () -> startMatch(12));
        then(1, () -> {
            check("参加した直後に成績表", client(p).listed().size() == 40, client(p).listed().size());
            check("準備中は灰色の印", row(p, "Tester").startsWith(ChatColor.GRAY + "●"), row(p, "Tester"));
            await(() -> get(match, "phase").toString().equals("PLAYING"));
        });
        then(100, () -> {
            mine = squadOf(of(p));
            foe = of(rival);
            check("分隊は同じ陣営の同じ分隊", get2(of(p), "side") == get2(of(buddy), "side") && squadOf(of(buddy)) == mine && get(mine, "party") == party, "");
            check("相手は反対の陣営", get2(foe, "side") != get2(of(p), "side"), "");
            check("NPC なしの分隊", (boolean) get(mine, "closed") && bots(mine) == 0 && inSquad(mine).size() == 2, inSquad(mine).size() + "人");
            check("チームの人数は変わらない", count(0) == 12 && count(1) == 12, count(0) + "/" + count(1));
            Object bot = fighters().stream().filter(f -> f.getClass().getSimpleName().equals("Bot") && get2(f, "side") == side(0)).findFirst().get();
            check("NPC は NPC なしの分隊へ入れない", !(boolean) call(match, "assign", bot, mine) && bots(mine) == 0, "");
            deployAll();
        });
        then(40, () -> {
            deployAll();
            table("成績表は40行", p, 40);
            table("相手の成績表も40行", rival, 40);
            List<Slot> l = client(p).listed();
            for (int i : new int[]{0, 20}) {
                long n = l.subList(i + 1, i + 20).stream().filter(s -> plain(s.text).matches("[●✚✖] .*\\d+/\\d+ +\\d+")).count();
                check((i == 0 ? "青" : "赤") + "側は12人", n == 12 && plain(l.get(i).text).contains(i == 0 ? "青軍" : "赤軍") && plain(l.get(i).text).contains("/12"), n + " " + plain(l.get(i).text));
            }
            List<Object> npc = fighters().stream().filter(f -> f.getClass().getSimpleName().equals("Bot")).toList();
            check("NPC も載る", npc.size() == 21 && npc.stream().allMatch(f -> plain(row(p, nameOf(f))).contains("(AI) ") && nameOf(f).startsWith("(AI) ")), npc.size());
            check("自分の分隊が上で緑", Set.of(plain(l.get(1).text).split(" ")[1], plain(l.get(2).text).split(" ")[1]).equals(Set.of("Tester", "Buddy")) && row(p, "Buddy").contains(ChatColor.GREEN + "Buddy"), plain(l.get(1).text) + " | " + plain(l.get(2).text));
            check("自分は太字", row(p, "Tester").contains(ChatColor.BOLD + "Tester"), row(p, "Tester"));
            check("分隊名を出さない", l.stream().allMatch(s -> noSquadName(s.text)) && noSquadName(client(p).header + client(p).footer), "");
            check("見出しと足元", client(p).header.contains("残り") && client(p).footer.contains("撃破/戦死") && client(p).footer.contains("仮死"), client(p).header + " / " + client(p).footer);
            check("出撃後は生存の印", row(p, "Buddy").startsWith(ChatColor.GREEN + "●") && row(p, "Rival").startsWith(ChatColor.GREEN + "●"), row(p, "Buddy"));
            List<String> h = sidebar(p);
            check("右の欄は15行", h.size() == 15, h.size() + " " + h);
            check("分隊員の行は名前を全部出す。空席は空行", plain(h.get(12)).equals("● Buddy") && h.get(13).isEmpty() && h.get(14).isEmpty() && noSquadName(String.join("", h)), h.subList(12, 15));
            List<String> r = sidebar(rival);
            check("NPC の分隊員も名前を全部出す", r.size() == 15 && inSquad(squadOf(foe)).stream().filter(f -> f != foe).allMatch(f -> r.subList(12, 15).stream().anyMatch(s -> plain(s).endsWith(" " + nameOf(f)))), r.subList(12, 15));
            call(get(match, "rescue"), "down", of(buddy), null);
            call(get(match, "rescue"), "down", foe, null);
        });
        then(30, () -> {
            check("味方の仮死は黄色の十字", row(p, "Buddy").startsWith(ChatColor.YELLOW + "✚") && sidebar(p).get(12).startsWith(ChatColor.YELLOW + "✚") && sidebar(p).get(12).contains(ChatColor.YELLOW + "Buddy"), row(p, "Buddy") + " " + sidebar(p).get(12));
            check("敵の仮死は戦死に見せる", markOf(row(p, "Rival")).equals("✖") && row(p, "Rival").contains(ChatColor.GRAY + "Rival") && markOf(row(rival, "Rival")).equals("✚"), row(p, "Rival") + " / " + row(rival, "Rival"));
            call(match, "kill", of(buddy), null);
        });
        then(30, () -> {
            check("戦死の印", row(p, "Buddy").startsWith(ChatColor.DARK_GRAY + "✖") && row(p, "Buddy").contains(ChatColor.GRAY + "Buddy") && plain(sidebar(p).get(12)).equals("✖ Buddy"), row(p, "Buddy") + " " + sidebar(p).get(12));
            call(match, "kill", foe, null);
        });
        then(200, () -> deployAll());
        then(30, () -> {
            check("再出撃で生存に戻る", markOf(row(p, "Buddy")).equals("●") && row(p, "Buddy").startsWith(ChatColor.GREEN.toString()) && plain(sidebar(p).get(12)).equals("● Buddy"), row(p, "Buddy") + " " + sidebar(p).get(12));
            check("何度補充しても NPC は入らない", bots(mine) == 0 && count(0) == 12 && count(1) == 12, inSquad(mine).size() + " " + count(0) + "/" + count(1));
            Bukkit.dispatchCommand(p, "mw squad");
        });
        then(3, () -> {
            var inv = p.getOpenInventory().getTopInventory();
            String closed = "";
            for (int i = 0; i < 54; i++) if (inv.getItem(i) != null && item(p, i).contains("NPCなし")) closed = item(p, i);
            check("分隊の画面に NPCなし と生死", closed.contains("● Buddy") && !closed.contains("NPC と交代"), closed);
            p.closeInventory();
            Bukkit.dispatchCommand(buddy, "mw leave");
        });
        then(30, () -> {
            restored("抜けると元の一覧に戻る", buddy);
            check("NPC なしの分隊で1人なら分隊員の行は空", sidebar(p).size() == 15 && sidebar(p).subList(12, 15).stream().allMatch(String::isEmpty), sidebar(p).subList(12, 15));
            check("抜けた人は本物の行も成績表も出さない", row(p, "Buddy").isEmpty() && !client(p).tab.get(buddy.getUniqueId()).listed, row(p, "Buddy"));
            Bukkit.dispatchCommand(buddy, "mw join red");
        });
        then(30, () -> {
            check("反対の陣営を指定すればそちらへ", get2(of(buddy), "side") != get2(of(p), "side") && squadOf(of(buddy)) != mine, get2(of(buddy), "side"));
            Object other = ((List<?>) ((Map<?, ?>) get(match, "squads")).get(get2(of(p), "side"))).stream().filter(q -> q != mine && inSquad(q).size() > 0).findFirst().get();
            check("分隊を手で移る", (boolean) call(match, "assign", of(p), other) && get(mine, "party") == null && !(boolean) get(mine, "closed"), "");
            call(game, "close");
        });
        then(30, () -> {
            for (Player x : List.of(p, buddy, rival)) restored("終了後は元の一覧 " + x.getName(), x);
            check("終了後は分隊の表示に戻る", client(p).header.contains("待機ワールド") && client(p).footer.contains("Buddy"), client(p).header + " / " + client(p).footer);
            Bukkit.dispatchCommand(p, "mw squad");
        });
        then(3, () -> click(p, 22));
        then(3, () -> { check("分隊は試合をまたいで残る", partyOf(p) == party && members(party).size() == 2 && (boolean) get(party, "fill"), ""); p.closeInventory(); });
        then(10, () -> startMatch(64));
        then(1, () -> await(() -> get(match, "phase").toString().equals("PLAYING")));
        then(100, () -> {
            mine = squadOf(of(p));
            check("補う分隊は4人になる", get(mine, "party") == party && squadOf(of(buddy)) == mine && !(boolean) get(mine, "closed") && inSquad(mine).size() == 4 && bots(mine) == 2, inSquad(mine).size() + "人 NPC " + bots(mine));
            table("64対64でも40行", p, 40);
            List<Slot> l = client(p).listed();
            check("入りきらないときはページを出す", plain(l.get(19).text).startsWith("ページ ") && plain(l.get(39).text).startsWith("ページ ") && plain(l.get(20).text).contains("赤軍"), plain(l.get(19).text) + " " + plain(l.get(39).text));
            check("分隊員の行は3本とも埋まる", sidebar(p).size() == 15 && sidebar(p).subList(12, 15).stream().noneMatch(String::isEmpty) && plain(sidebar(p).get(12)).endsWith(" Buddy"), sidebar(p).subList(12, 15));
            paged.clear();
        });
        // ページが替わるうちに、NPC も含めて全員が一度は出る。自分の分隊はどのページにもいる
        then(1, () -> await(() -> {
            List<String> l = client(p).listed().stream().map(x -> plain(x.text)).toList();
            for (Object f : fighters()) { String n = " " + get2(f, "name") + " "; if (l.stream().anyMatch(x -> (x + " ").contains(n))) paged.add((String) get2(f, "name")); }
            for (Object f : inSquad(mine)) if (l.stream().noneMatch(x -> (x + " ").contains(" " + get2(f, "name") + " "))) pinned = false;
            return paged.size() >= 128;
        }));
        then(1, () -> {
            check("ページを替えて全員が出る", paged.size() >= 128, paged.size() + "人");
            check("自分の分隊はどのページにも出る", pinned, "");
            Bukkit.dispatchCommand(buddy, "mw leave");
        });
        then(60, () -> {
            check("仲間が抜けた席を NPC が埋める", inSquad(mine).size() == 4 && bots(mine) == 3, inSquad(mine).size() + "人 NPC " + bots(mine));
            Bukkit.dispatchCommand(buddy, "mw join");
        });
        then(100, () -> {
            check("遅れて入っても同じ分隊で4人のまま", squadOf(of(buddy)) == mine && inSquad(mine).size() == 4 && bots(mine) == 2, inSquad(mine).size() + "人 NPC " + bots(mine));
            check("1チームの人数は変わらない", num(call(match, "count", side(0))) == 64 && num(call(match, "count", side(1))) == 64, call(match, "count", side(0)) + ":" + call(match, "count", side(1)));
            call(game, "close");
        });
        then(20, () -> {
            restored("大人数の後も元の一覧", p);
            call(game, "leaveParty", buddy);
            call(game, "createParty", buddy);
            call(game, "joinParty", rival, partyOf(buddy));
            quit(buddy);
        });
        then(10, () -> {
            check("抜けた分隊長の次の人が分隊長", partyOf(rival) != null && members(partyOf(rival)).equals(List.of(rival.getUniqueId())) && ((List<?>) get(game, "parties")).size() == 2, get(game, "parties"));
            check("TAB のパケットを符号化できる", infoPackets > 0 && badPackets == 0, infoPackets + "個中 失敗 " + badPackets);
        });
    }

    // ---- 待機ワールド(参加時に移さない設定)
    boolean saved() { return new java.io.File(((org.bukkit.plugin.Plugin) mw).getDataFolder(), "players/" + UUID.nameUUIDFromBytes("mwtest".getBytes()) + ".yml").exists(); }
    String was0;
    void lobby2() {
        join();
        then(5, () -> {
            check("参加しても移さない", p.getWorld() == w, p.getWorld().getName());
            p.getInventory().addItem(new ItemStack(Material.DIAMOND, 7));
            Bukkit.dispatchCommand(p, "mw lobby");
        });
        then(5, () -> { check("待機中に抜ける", p.getWorld().getName().equals("mw_lobby") && saved(), ""); quit(p); sp = null; });
        then(10, () -> { });
        join(false);
        then(10, () -> {
            check("再参加で元の場所と持ち物へ戻る", p.getWorld() == w && p.getInventory().contains(Material.DIAMOND, 7) && !saved(), p.getWorld().getName());
            a = spawn("recon_drone", at(5, 0), 0);
            p.teleport(at(0, 0)); keep = p.getLocation();
            call(call(vehicles, "remote"), "start", p, a);
        });
        then(3, () -> keys("_"));
        then(40, () -> { check("無人機を操縦中", (boolean) call(call(vehicles, "remote"), "active", p), p.getLocation().getY() - y); keys(""); Bukkit.dispatchCommand(p, "mw lobby"); });
        then(20, () -> {
            check("操縦を終えて待機ワールドへ", p.getWorld().getName().equals("mw_lobby") && !(boolean) call(call(vehicles, "remote"), "active", p) && !p.isInvisible(), p.getWorld().getName());
            call(vehicles, "create", "recon_drone", p.getLocation().add(3, 0, 0), p.getUniqueId(), null);
            for (Object v : (Iterable<?>) call(vehicles, "all")) if (loc(v).getWorld() == p.getWorld() && p.getUniqueId().equals(call(v, "owner"))) call(call(vehicles, "remote"), "start", p, v);
            call(dogs, "create", p.getLocation().add(-3, 0, 0), p, null);
        });
        then(15, () -> { check("待機ワールドで無人機を操縦", (boolean) call(call(vehicles, "remote"), "active", p), ""); Bukkit.dispatchCommand(p, "mw leave"); });
        then(25, () -> check("操縦を始めた地上へ戻る", p.getWorld() == w && p.getLocation().distance(keep) < 2 && p.getInventory().contains(Material.DIAMOND, 7) && !saved() && (int) call(dogs, "count") == 0, p.getLocation().toVector() + " 犬 " + call(dogs, "count")));
        then(3, () -> Bukkit.dispatchCommand(p, "mw lobby"));
        then(10, () -> check("待機中のままサーバーを止める", p.getWorld().getName().equals("mw_lobby") && saved(), ""));
    }
    Location keep;
    @Override public void onDisable() {
        if ("lobby2".equals(System.getProperty("mwtest"))) getLogger().info("STOP 退避 " + saved() + " 本体 " + ((org.bukkit.plugin.Plugin) mw).isEnabled() + " " + p.getWorld().getName());
    }

    // ---- 待機ワールド
    void lobby() {
        join(false);
        then(10, () -> {
            check("参加した人は待機ワールドへ", p.getWorld().getName().equals("mw_lobby"), p.getWorld().getName());
            Bukkit.dispatchCommand(p, "mw leave");
        });
        then(5, () -> {
            check("元の場所へ戻る", p.getWorld() == w && p.getInventory().isEmpty(), p.getWorld().getName());
            p.setGameMode(GameMode.SURVIVAL);
            p.getInventory().addItem(new ItemStack(Material.DIAMOND, 7));
            Bukkit.dispatchCommand(p, "mw lobby");
        });
        then(60, () -> {
            check("待機ワールドで銃を配る", p.getWorld().getName().equals("mw_lobby") && !p.getInventory().contains(Material.DIAMOND) && call(items, "id", p.getInventory().getItem(0)) != null, p.getLocation().toVector());
            check("待機ワールドの足場", p.getLocation().getBlock().isPassable() && !p.getLocation().subtract(0, 1, 0).getBlock().isPassable(), p.getLocation().subtract(0, 1, 0).getBlock().getType());
            check("標的が並ぶ", p.getWorld().getEntitiesByClass(Mannequin.class).size() == 25, p.getWorld().getEntitiesByClass(Mannequin.class).size());
            check("標的車両", (int) call(vehicles, "size") == 3, call(vehicles, "size"));
            p.damage(5);
            check("待機中は傷つかない", p.getHealth() == 20, p.getHealth());
            p.teleport(w.getSpawnLocation());
            check("持ち出しの移動を止める", p.getWorld().getName().equals("mw_lobby"), "");
            Entity t = p.getWorld().getEntitiesByClass(Mannequin.class).stream().min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation()))).get();
            p.teleport(t.getLocation().add(0, 0, -5));
            z2 = t;
        });
        then(5, () -> { look(z2.getLocation().add(0, 1.1, 0)); p.getInventory().setHeldItemSlot(0); firing = 40; });
        then(50, () -> check("標的を撃つと倒れる", z2.isValid() && called.stream().anyMatch(s -> s.contains("威力")), called.stream().filter(s -> s.contains("威力")).toList().size() + "回 " + ((LivingEntity) z2).getPose()));
        then(100, () -> { check("標的が起き上がる", ((LivingEntity) z2).getPose() == Pose.STANDING, ((LivingEntity) z2).getPose()); Bukkit.dispatchCommand(p, "mw menu"); });
        then(3, () -> { p.closeInventory(); p.getInventory().setHeldItemSlot(4); use(); });
        then(5, () -> { check("待機場で兵科の武器の画面が開く", p.getOpenInventory().getTopInventory().getSize() == 54 && p.getOpenInventory().getTopInventory().getItem(20) != null, p.getOpenInventory().getTitle()); click(2); });
        then(5, () -> { check("兵科を替えると武器と発射器を持ち替える", p.getInventory().getItem(3) != null && "mp5a5".equals(call(items, "id", p.getInventory().getItem(0))), call(items, "id", p.getInventory().getItem(0))); click(11); });
        then(5, () -> { was0 = (String) call(items, "id", p.getInventory().getItem(0)); click(3); });
        then(5, () -> { check("主武器を選ぶと持ち替える", !was0.equals(call(items, "id", p.getInventory().getItem(0))) && p.getOpenInventory().getTopInventory().getItem(8) != null, was0 + " -> " + call(items, "id", p.getInventory().getItem(0))); click(0); });
        then(5, () -> { check("発射器の無い兵科では外れる", p.getInventory().getItem(3) == null, ""); had = List.copyOf(gadgets()); click(27); });
        then(5, () -> { check("ガジェットの画面", p.getOpenInventory().getTopInventory().getItem(3) != null, p.getOpenInventory().getTitle()); for (int i = 0; i < 45; i++) { ItemStack g = p.getOpenInventory().getTopInventory().getItem(i); String id = g == null ? null : (String) call(items, "id", g); if (id != null && had.stream().noneMatch(h -> h.toString().split(" ")[0].equals(id))) { click(i); return; } } });
        then(5, () -> { check("ガジェットを替えられる", !gadgets().equals(had) && Set.copyOf(gadgets()).size() == had.size(), had + " -> " + gadgets()); was0 = (String) call(items, "id", p.getInventory().getItem(1)); click(47); });
        then(5, () -> { int n = 0; while (was0.equals(call(items, "id", p.getOpenInventory().getTopInventory().getItem(n)))) n++; click(n); });
        then(5, () -> { check("拳銃を替えると持ち替える", !was0.equals(call(items, "id", p.getInventory().getItem(1))), was0 + " -> " + call(items, "id", p.getInventory().getItem(1))); click(49); });
        then(5, () -> { check("近接武器の画面に7種", p.getOpenInventory().getTopInventory().getItem(6) != null && p.getOpenInventory().getTopInventory().getItem(7) == null, p.getOpenInventory().getTitle()); p.closeInventory(); Bukkit.dispatchCommand(p, "mw menu"); });
        then(3, () -> { check("兵器庫が開く", p.getOpenInventory().getTopInventory().getSize() == 54, p.getOpenInventory().getTitle()); p.closeInventory(); });
        then(3, () -> {
            int n = (int) call(vehicles, "size");
            World lw = p.getWorld();
            Object tank = ((Map<?, ?>) get(call(mw, "defs"), "items")).get("m1a2");
            p.teleport(new Location(lw, 0.5, 65, -13.5, 0, 0));
            check("待機所では車両を出せない", !(boolean) call(vehicles, "summon", p, tank) && (int) call(vehicles, "size") == n, call(vehicles, "size"));
            Bukkit.dispatchCommand(p, "mw spawn m1a2");
            check("コマンドでも待機所には出せない", (int) call(vehicles, "size") == n, call(vehicles, "size"));
            p.teleport(new Location(lw, 0.5, 65, 40.5, 0, 0));
            check("射撃場では車両を出せない", !(boolean) call(vehicles, "summon", p, tank) && (int) call(vehicles, "size") == n, call(vehicles, "size"));
            p.teleport(new Location(lw, 40.5, 65, 20.5, -90, 0));
            check("車両区画では出せる", (boolean) call(vehicles, "summon", p, tank) && (int) call(vehicles, "size") == n + 1, call(vehicles, "size"));
            for (Object v : (Iterable<?>) call(vehicles, "all")) if (p.getUniqueId().equals(call(v, "owner"))) a = v;
            check("車両に乗る", (boolean) call(vehicles, "enter", p, a), "");
        });
        then(5, () -> {
            check("運転中は手の物に関係なく遠くへ届く", p.getAttribute(Attribute.BLOCK_INTERACTION_RANGE).getModifiers().stream().anyMatch(m -> m.getKey().getKey().equals("hold")), p.getAttribute(Attribute.BLOCK_INTERACTION_RANGE).getValue());
            p.getInventory().setHeldItemSlot(0);
            sp.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.DROP_ITEM, BlockPos.ZERO, Direction.DOWN));
        });
        then(5, () -> {
            check("乗ったまま Q で装備の画面が開く", p.getOpenInventory().getTitle().contains("装備 - ") && call(items, "id", p.getInventory().getItem(0)) != null, p.getOpenInventory().getTitle());
            click(4);
        });
        then(5, () -> { h0 = hp(a); click(19); });
        then(5, () -> {
            check("待機ワールドの車両へすぐ付く", call(call(a, "def"), "gear").toString().startsWith("armor=") && hp(a) != h0 && call(vehicles, "controlling", p) == a, call(call(a, "def"), "gear") + " 耐久 " + h0 + " -> " + hp(a));
            click(18);
        });
        then(5, () -> {
            check("標準に戻せる", call(call(a, "def"), "gear").equals("") && hp(a) == h0, hp(a));
            p.closeInventory();
            p.getInventory().setHeldItemSlot(4);
            p.leaveVehicle();
        });
        then(5, () -> { use(); });
        then(5, () -> { check("兵科の画面に車両の装備の入口がある", p.getOpenInventory().getTopInventory().getItem(45) != null, p.getOpenInventory().getTitle()); click(45); });
        then(5, () -> { check("車両の一覧が開く", p.getOpenInventory().getTitle().contains("車両を選ぶ") && p.getOpenInventory().getTopInventory().getItem(18) != null, p.getOpenInventory().getTitle()); p.closeInventory(); p.getInventory().setHeldItemSlot(0); });
        then(5, () -> {
            check("降りると元に戻る", p.getAttribute(Attribute.BLOCK_INTERACTION_RANGE).getModifiers().stream().noneMatch(m -> m.getKey().getKey().equals("hold")), "");
            p.setSneaking(true);
            Entity box = p.getWorld().getNearbyEntities(loc(a), 1, 4, 1).stream().filter(x -> x instanceof Interaction).findFirst().get();
            Bukkit.getPluginManager().callEvent(new org.bukkit.event.player.PlayerInteractEntityEvent(p, box, org.bukkit.inventory.EquipmentSlot.HAND));
            p.setSneaking(false);
            check("しゃがみ+右クリックで消える", (int) call(vehicles, "size") == 3, call(vehicles, "size"));
            p.teleport(new Location(p.getWorld(), 40.5, 65, 20.5, -90, 0));
            call(vehicles, "summon", p, ((Map<?, ?>) get(call(mw, "defs"), "items")).get("m1a2"));
            p.getInventory().setHeldItemSlot(5);
            Bukkit.getPluginManager().callEvent(new org.bukkit.event.player.PlayerInteractEvent(p, org.bukkit.event.block.Action.RIGHT_CLICK_AIR, p.getInventory().getItem(5), null, org.bukkit.block.BlockFace.SELF, org.bukkit.inventory.EquipmentSlot.HAND));
        });
        then(5, () -> { check("片付ける道具で全部消える", (int) call(vehicles, "size") == 3, call(vehicles, "size")); p.getInventory().setHeldItemSlot(0); });
        then(3, () -> {
            game = call(mw, "game");
            Object md = work().getFirst();
            map0 = "mw_" + call(md, "id");
            call(game, "start", p, md, get(mw.getClass().getClassLoader(), "work.maiotanet.modernwarfare.Match$Mode", 0), 12);
            match = call(game, "match");
        });
        then(1, () -> await(() -> get(match, "phase").toString().equals("PLAYING")));
        then(5, () -> { check("待機中の人が試合へ入る", p.getWorld().getName().equals(map0), p.getWorld().getName()); call(match, "finish", side(0)); });
        then(1, () -> await(() -> call(game, "match") == null));
        then(5, () -> { check("終了後は待機ワールドへ戻る", p.getWorld().getName().equals("mw_lobby") && call(game, "match") == null, p.getWorld().getName()); Bukkit.dispatchCommand(p, "mw leave"); });
        then(5, () -> check("最初の持ち物が戻る", p.getWorld() == w && p.getInventory().contains(Material.DIAMOND, 7) && p.getInventory().getItem(8) == null, p.getWorld().getName()));
    }
    Entity z2;
    Material before;
    final List<String> trace = new ArrayList<>();
    Object mateBot, kitWas;
    Object kitOf(int i) { return kitWas.getClass().getEnumConstants()[i]; }
    Class<?> get2class() { return trooper().getClass().getSuperclass(); }
    static void setf(Object o, String f, Object v) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field x = c.getDeclaredField(f); x.setAccessible(true); x.set(o, v); return; } catch (NoSuchFieldException e) { } catch (IllegalAccessException e) { throw new RuntimeException(e); }
        throw new IllegalStateException(f);
    }
    static void setf2(Object o, String f, Object v) { try { setf(o, f, v); } catch (IllegalStateException e) { } }
    Object depot, left;
    String map0;
    final Map<Object, Location> start = new HashMap<>(), cabs = new HashMap<>();
    double drove;      // NPC の車両が動いた最大の距離。判定の前に壊れた物も数える
    int cars;
    List<Object> fighters() { return new ArrayList<>(((Map<?, ?>) get(match, "fighters")).values()); }
    boolean alive(Object f) { return (boolean) call(f, "present"); }
    static Object get2(Object o, String f) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field x = c.getDeclaredField(f); x.setAccessible(true); return x.get(o); } catch (NoSuchFieldException e) { } catch (IllegalAccessException e) { throw new RuntimeException(e); }
        throw new IllegalStateException(f);
    }
    Object get(ClassLoader l, String c, int i) { try { return Class.forName(c, true, l).getEnumConstants()[i]; } catch (ClassNotFoundException e) { throw new RuntimeException(e); } }
    Object side(int i) { return get(mw.getClass().getClassLoader(), "work.maiotanet.modernwarfare.Side", i); }
    List<?> work() { try { return (List<?>) Class.forName("work.maiotanet.modernwarfare.maps.Maps", true, mw.getClass().getClassLoader()).getMethod("all").invoke(null); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } }
    List<?> had;
    List<?> gadgets() { Object l = call(call(mw, "game"), "loadouts"); return (List<?>) call(l, "gadgets", p.getUniqueId(), get(mw.getClass().getClassLoader(), "work.maiotanet.modernwarfare.Kit", 0)); }
    void click(int slot) {
        Bukkit.getPluginManager().callEvent(new org.bukkit.event.inventory.InventoryClickEvent(p.getOpenInventory(), org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER, slot, org.bukkit.event.inventory.ClickType.LEFT, org.bukkit.event.inventory.InventoryAction.PICKUP_ALL));
    }

    // ---- 車両の装備
    Object defs() { return call(mw, "defs"); }
    Object loadouts() { return call(call(mw, "game"), "loadouts"); }
    void wear(String car, String... gear) {
        for (String s : new String[]{"primary", "second", "armor", "engine", "support"}) call(loadouts(), "gear", p.getUniqueId(), car, s, null);
        for (String g : gear) call(loadouts(), "gear", p.getUniqueId(), car, call(((Map<?, ?>) get(defs(), "gears")).get(g), "slot"), g);
    }
    void missile(Object at, String weapon) {
        Location f = loc(at).add(0, 6, 60);
        call(ballistics, "fire", f, loc(at).add(0, 1, 0).toVector().subtract(f.toVector()).normalize(), ((Map<?, ?>) get(defs(), "weapons")).get(weapon), 0.0, null, UUID.randomUUID(), null, null);
    }
    void gear() {
        then(3, () -> {
            Map<?, ?> gears = (Map<?, ?>) get(defs(), "gears"), cars = (Map<?, ?>) get(defs(), "vehicles");
            java.util.Set<Object> used = new java.util.HashSet<>();
            List<String> bad = new ArrayList<>(), few = new ArrayList<>();
            int pairs = 0;
            for (Object v : cars.values()) {
                Map<Object, Integer> n = new TreeMap<>();
                for (Object g : gears.values()) {
                    if (!(boolean) call(defs(), "fits", v, g)) continue;
                    pairs++;
                    used.add(call(g, "id"));
                    n.merge(call(g, "slot"), 1, Integer::sum);
                    Object d = call(defs(), "vehicle", call(v, "id"), call(g, "slot") + "=" + call(g, "id"));
                    if (d.equals(v) || num(call(d, "health")) <= 0 || ((List<?>) call(d, "weapons")).isEmpty() && !((List<?>) call(v, "weapons")).isEmpty()) bad.add(call(v, "id") + "+" + call(g, "id"));
                    if (n.get(call(g, "slot")) > 26) bad.add("画面に入らない " + call(v, "id"));
                }
                if (!call(v, "drive").toString().equals("DOG") && n.size() < 3) few.add(call(v, "id") + " " + n);
                getLogger().info("装備 " + call(v, "id") + " " + n);
            }
            check("装備の組み合わせがすべて作れる", bad.isEmpty() && pairs > 400, pairs + "通り " + bad);
            check("使われない装備が無い", used.size() == gears.size(), gears.size() + "種 " + gears.keySet().stream().filter(k -> !used.contains(k)).toList());
            check("どの車両も3枠以上選べる", few.isEmpty(), few);
            check("合わない装備は無視する", call(defs(), "gear", "f16", "primary=shell_ap,armor=armor_era,x=y").equals(""), "");
            List<?> w0 = (List<?>) call(cars.get("m1a2"), "weapons"), w1 = (List<?>) call(call(defs(), "vehicle", "m1a2", "support=sup_ammo"), "weapons");
            boolean more = w0.size() > 1;
            for (int i = 0; i < w0.size(); i++) if (num(call(w0.get(i), "total")) > 0) more &= num(call(w1.get(i), "total")) > num(call(w0.get(i), "total"));
            check("予備弾薬庫は副武装にも効く", more, w0.stream().map(w -> call(w, "total")).toList() + " -> " + w1.stream().map(w -> call(w, "total")).toList());
            Bukkit.dispatchCommand(p, "mw garage");
        });
        then(3, () -> { check("一覧が開く", p.getOpenInventory().getTitle().contains("車両を選ぶ"), p.getOpenInventory().getTitle()); Bukkit.dispatchCommand(p, "mw garage m1a2"); });
        then(3, () -> { check("1台の画面が開く", p.getOpenInventory().getTitle().contains("装備 - "), p.getOpenInventory().getTitle()); click(19); });
        then(3, () -> click(3));
        then(3, () -> click(20));
        then(3, () -> {
            String on = (String) call(loadouts(), "gear", p.getUniqueId(), "m1a2");
            check("画面で選んだ装備を覚える", on.contains("primary=") && on.contains("second="), on);
            p.closeInventory();
            for (Object v : ((Map<?, ?>) get(defs(), "vehicles")).keySet()) call(call(call(mw, "game"), "menu"), "outfit", p, v, null);
            p.closeInventory();
            a = spawn("m1a2", at(0, 12), 0);
            check("出した車両に付いている", call(call(a, "def"), "gear").equals(on), call(call(a, "def"), "gear"));
            call(vehicles, "save");
            check("保存される", org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(new java.io.File(((org.bukkit.plugin.Plugin) mw).getDataFolder(), "data/vehicles.yml")).saveToString().contains(on), "");
            clear();
        });
        // 積み替えた副武装が撃てる(誘導しない物)
        for (String[] q : new String[][]{{"m1a2", "sub_minigun", "minigun_762"}, {"m1a2", "sub_gmg", "gmg_40"}, {"stryker", "sub_minigun", "minigun_762"}, {"sam_truck", "sub_autocannon", "aa_autocannon"}, {"mlrs", "sub_hmg", "hmg"}, {"f16", "wing_rocket", "heli_rocket"}, {"transport_heli", "pylon_rocket", "heli_rocket"}, {"humvee", "sup_smoke", "smoke_launcher"}}) {
            then(3, () -> { wear(q[0], q[1]); a = spawn(q[0], at(0, 12), 0); });
            then(8, () -> { call(vehicles, "enter", p, a); });
            then(10, () -> {
                List<?> arms = (List<?>) call(a, "arms");
                for (int i = 0; i < arms.size() && !call(get(arms.get((int) call(a, "selected")), "w"), "id").equals(q[2]); i++) call(a, "cycle", p);
                b = arms.get((int) call(a, "selected"));
                h0 = num(get(b, "mag"));
                call(a, "press", p, 12);
            });
            then(6, () -> {
                check(q[0] + " の " + q[1] + " が撃てる", call(get(b, "w"), "id").equals(q[2]) && num(get(b, "mag")) < h0, call(get(b, "w"), "name") + " " + h0 + " -> " + get(b, "mag"));
                if (q[1].equals("sup_smoke")) check("煙が出て追尾を外す", puffs() > 0 && (boolean) call(a, "flareActive"), puffs());
                p.leaveVehicle();
            });
            then(3, () -> { clear(); p.teleport(at(0, 0)); });
        }
        // 防護システム・自動修理・付け替え
        then(3, () -> { wear("m1a2", "sup_aps"); a = spawn("m1a2", at(0, 12), 0); });
        then(10, () -> { h0 = hp(a); missile(a, "vehicle_atgm"); });
        then(45, () -> { check("防護システムが誘導弾を落とす", hp(a) > h0 - 100, h0 + " -> " + hp(a)); h0 = hp(a); missile(a, "vehicle_atgm"); });
        then(45, () -> { check("続けて来た弾は落とせない", hp(a) < h0 - 200, h0 + " -> " + hp(a)); clear(); wear("m1a2", "sup_repair"); a = spawn("m1a2", at(0, 12), 0); });
        then(5, () -> { call(a, "damageRaw", 500.0, null); h0 = hp(a); });
        then(80, () -> check("被弾してすぐは直らない", hp(a) == h0, hp(a)));
        then(100, () -> {
            check("しばらくすると直る", hp(a) > h0 + 10, h0 + " -> " + hp(a));
            Object arm = ((List<?>) call(a, "arms")).get(1);
            setf(arm, "mag", 7);
            double k = hp(a) / num(call(call(a, "def"), "health"));
            call(a, "refit", "armor=armor_era,second=sub_atgm");
            check("付け替えても耐久の割合と残弾は同じ", Math.abs(hp(a) / num(call(call(a, "def"), "health")) - k) < 0.01 && num(get(((List<?>) call(a, "arms")).get(1), "mag")) == 7 && ((List<?>) call(a, "arms")).size() == 3, call(a, "ammo"));
            clear();
        });
    }

    // ---- ロボット犬の追従を向きを変えて繰り返す
    int lockAt;
    void dogFollow() {
        then(3, () -> { dog = (Wolf) call(dogs, "create", at(3, 0), p, null); });
        for (int k = 0; k < 16; k++) {
            int n = k; StringBuilder log = new StringBuilder();
            then(k == 0 ? 20 : 1, () -> { double r = n * Math.PI / 4; Location l = dog.getLocation().add(Math.sin(r) * 16, 0, Math.cos(r) * 16); l.setY(y); p.teleport(l); });
            for (int i = 0; i < 6; i++) then(10, () -> log.append(String.format("%.1f ", dog.getLocation().distance(p.getLocation()))));
            then(1, () -> check("追従 " + n, dog.getLocation().distance(p.getLocation()) < 13, log + " 標的=" + dog.getTarget() + " 座=" + dog.isSitting()));
        }
    }

    // ---- 自動兵器
    Wolf dog;
    void auto() {
        then(3, () -> { dog = (Wolf) call(dogs, "create", at(3, 0), p, null); });
        then(20, () -> { check("ロボット犬の部品", dog.getPassengers().size() == 6 && dog.isInvisible(), dog.getPassengers().size()); z = zombie(at(3, 15)); });
        then(80, () -> { check("ロボット犬がゾンビを攻撃", z.isDead() || z.getHealth() < 20, z.getHealth()); z.remove(); p.teleport(dog.getLocation().add(0, 0, -16)); });
        then(60, () -> { check("ロボット犬が追従", dog.getLocation().distance(p.getLocation()) < 13, dog.getLocation().distance(p.getLocation())); p.teleport(dog.getLocation().add(1, 0, 0)); p.getInventory().clear(); });
        then(3, () -> interact(dog));
        then(5, () -> { check("待機の指示", dog.isSitting(), ""); clear(); check("犬の撤去で部品も消える", w.getEntitiesByClass(ItemDisplay.class).stream().noneMatch(Entity::isValid), ""); p.teleport(at(0, 0)); });
        for (String t : new String[]{"ciws", "laser_turret"}) {
            then(5, () -> { a = spawn(t, at(0, 10), 0); z = zombie(at(20, 20)); });
            then(60, () -> { check(t + " がゾンビを攻撃", z.isDead() || z.getHealth() < 20, z.getHealth()); z.remove(); h0 = hp(a); });
            // 敵(所有者なし)のミサイルを6発。迎撃は確率なので、半分以上を落とせば合格
            then(1, () -> { try { Field f = a.getClass().getDeclaredField("health"); f.setAccessible(true); f.set(a, 1e6); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } });
            for (int i = 0; i < 6; i++) then(15, () -> {
                Object wp = ((Map<?, ?>) get(call(mw, "defs"), "weapons")).get("guided_launcher");
                Location f = at(0, 85).add(0, 25, 0);
                Vector d = loc(a).add(0, 1, 0).toVector().subtract(f.toVector()).normalize();
                call(ballistics, "fire", f, d, wp, 1.0, null, UUID.randomUUID(), null, null);
            });
            then(50, () -> { long hits = Math.round((1e6 - hp(a)) / 480); check(t + " が6発中3発以上を迎撃", hits <= 3, "被弾 " + hits); clear(); });
        }
        // 再起動の準備: 損傷した戦車と犬と地雷を残す
        then(5, () -> { a = spawn("tank", at(-20, 0), 45); call(a, "damageRaw", 300.0, null); dog = (Wolf) call(dogs, "create", at(-10, 5), p, null); dog.setSitting(true); call(throwables, "placeMine", p.getUniqueId(), at(-14, 12)); });
        then(10, () -> { quit(p); sp = null; check("保存前", (int) call(vehicles, "size") == 1, ""); });
    }

    void phaseReload() {
        then(20, () -> { for (int x = -3; x <= 1; x++) for (int c = -2; c <= 2; c++) w.addPluginChunkTicket(x, c, this); });
        then(60, () -> {
            List<Object> l = new ArrayList<>();
            ((Iterable<?>) call(vehicles, "all")).forEach(l::add);
            Object v = l.isEmpty() ? null : l.getFirst();
            check("再起動後に戦車が復元", l.size() == 1 && (boolean) call(v, "spawned") && Math.abs(hp(v) - 1200) < 1 && Math.abs(num(call(v, "yaw")) - 45) < 1, v == null ? 0 : hp(v));
            check("表示の重複なし", w.getEntitiesByClass(ArmorStand.class).size() == 1, w.getEntitiesByClass(ArmorStand.class).size());
            check("ロボット犬が復元", (int) call(dogs, "count") == 1 && w.getEntitiesByClass(Wolf.class).iterator().next().getPassengers().size() == 6, call(dogs, "count"));
            check("地雷が残る", (int) call(throwables, "clearMines") == 1, "");
            clear();
        });
    }
}
