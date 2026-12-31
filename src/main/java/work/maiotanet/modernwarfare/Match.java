package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import work.maiotanet.modernwarfare.api.event.FighterDeathEvent;
import work.maiotanet.modernwarfare.api.event.FighterKillEvent;
import work.maiotanet.modernwarfare.api.event.FlagCaptureEvent;
import work.maiotanet.modernwarfare.api.event.MatchEndEvent;
import work.maiotanet.modernwarfare.api.event.MatchLeaveEvent;
import work.maiotanet.modernwarfare.api.event.MatchStartEvent;
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.MapGenerator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** 1試合。準備(地形の読み込み)→ 戦闘 → 結果発表 */
final class Match {
    enum Mode {
        CONQUEST,
        BREAKTHROUGH;

        String label() { return Lang.t("mode." + name().toLowerCase(java.util.Locale.ROOT) + ".name"); }
        String desc() { return Lang.t("mode." + name().toLowerCase(java.util.Locale.ROOT) + ".desc"); }
    }

    enum Phase { LOADING, PLAYING, ENDED }

    /** 車両の置き場 */
    private static final class Garage {
        MapDef.Pad pad;
        Side side;
        Vehicle vehicle;
        int next, idle;
    }

    /** 拠点の車両置き場。数に限りがあり、壊れてから次が届くまで待つ */
    private static final class Depot {
        String key, kind, type;
        Flag flag;
        int max, next;
        int bay;                    // 拠点の決まった置き場の、何番目から使うか
        final Map<Vehicle, Integer> out = new LinkedHashMap<>();      // 出した車両と、最後に使われた時刻
    }

    /** 一定の間隔で戦場に現れる、早い者勝ちの車両 */
    private static final class Wild {
        Vehicle vehicle;
        int idle;
    }

    /** 乗ったまま出撃できる車両。block が null でなければ、今は使えない理由 */
    record Ride(String key, String where, String kind, String type, int left, int max, String block, Location at, Vehicle parked, Object depot) {}

    static final List<String> KINDS = List.of("tank", "ifv", "light", "aa", "artillery", "heli", "jet");
    static String kind(String k) { return Lang.t("kind." + k); }

    record Spawn(String key, String name, Location at, Fighter mate) {}

    final ModernWarfarePlugin plugin;
    final Game game;
    final MapDef map;
    final Roster roster;
    final Mode mode;
    final World world;
    final MapGenerator generator;
    final Nav nav;
    final Scoreboard board;
    final Map<UUID, Fighter> fighters = new LinkedHashMap<>();
    final Map<UUID, Fighter> past = new HashMap<>();        // 倒れた NPC の体や退出者。飛んでいる弾の陣営を調べるのに使う
    final Map<Side, List<Squad>> squads = new EnumMap<>(Side.class);
    final Map<Side, Double> tickets = new EnumMap<>(Side.class);
    final List<Flag> flags = new ArrayList<>();
    final Map<Side, Location> bases = new EnumMap<>(Side.class);
    Phase phase = Phase.LOADING;
    int sector, startedAt, endedAt;
    Side winner;

    private final Random random = new Random();
    private final Deque<int[]> load = new ArrayDeque<>();
    private final int chunks;
    final int perSide;
    private final List<Garage> garages = new ArrayList<>();
    private final List<Depot> depots = new ArrayList<>();
    private final List<Wild> wild = new ArrayList<>();
    private boolean wildDone;
    final List<String> names = Bot.names(new Random());
    private final Map<Side, List<Double>> talents = new java.util.EnumMap<>(Side.class);

    /** NPC の腕前の差。10人に 新兵3・並4・熟練2・精鋭1 の割合で配り、陣営で偏らないようにする */
    double talent(Side s) {
        List<Double> l = talents.computeIfAbsent(s, k -> new ArrayList<>());
        if (l.isEmpty()) {
            l.addAll(List.of(-0.35, -0.35, -0.35, 0.0, 0.0, 0.0, 0.0, 0.2, 0.2, 0.4));
            java.util.Collections.shuffle(l, random);
        }
        return l.removeLast();
    }
    final Rescue rescue;
    private final Tags tags;
    private final Highlight film;
    private Result result;          // 試合後の成績表
    private static final int SWITCH = 3600;
    private final Map<UUID, Integer> sideAt = new HashMap<>(), backAt = new HashMap<>();      // 次に陣営を替えられる時刻、抜けた人が次に出撃できる時刻
    private final Map<UUID, Integer> rideAt = new HashMap<>();      // 次に車両を要請できる時刻。抜けて入り直しても残す
    private final Map<String, int[]> routes = new HashMap<>();
    private final Map<String, CompletableFuture<int[]>> pending = new HashMap<>();
    private final Map<Squad, int[]> chase = new HashMap<>();
    private final Map<Squad, Integer> chaseAt = new HashMap<>();
    private final Objective side;
    private int botNo;

    Match(ModernWarfarePlugin plugin, Game game, MapDef map, Mode mode, int perSide, World world, MapGenerator generator) {
        this.plugin = plugin;
        rescue = new Rescue(plugin, this);
        tags = new Tags(plugin, this);
        film = new Highlight(plugin, this);
        this.game = game;
        this.map = map;
        roster = plugin.content().roster(map);
        this.mode = mode;
        this.world = world;
        this.generator = generator;
        this.perSide = perSide;
        nav = new Nav(map.minX() - 12, map.minZ() - 12, map.maxX() + 12, map.maxZ() + 12);
        for (int x = nav.x0 >> 4; x <= nav.x0 + nav.w - 1 >> 4; x++) for (int z = nav.z0 >> 4; z <= nav.z0 + nav.h - 1 >> 4; z++) load.add(new int[]{x, z});
        for (MapDef.Pad p : map.pads()) {       // 滑走路など区域の外にある置き場も読み込む
            int[] c = {p.x() >> 4, p.z() >> 4};
            if (load.stream().noneMatch(a -> a[0] == c[0] && a[1] == c[1])) load.add(c);
        }
        chunks = load.size();
        board = Bukkit.getScoreboardManager().getNewScoreboard();
        side = board.registerNewObjective("mw", Criteria.DUMMY, Lang.server(this::title));
        side.setDisplaySlot(DisplaySlot.SIDEBAR);
        for (Side s : Side.values()) {
            Team t = board.registerNewTeam(s.name());
            t.setColor(s.chat);
            t.setPrefix(s.chat + "");
            t.setAllowFriendlyFire(false);
            // 名前は「FOR_OTHER_TEAMS=ほかの陣営から隠す」。FOR_OWN_TEAM は逆に味方から隠す
            t.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.FOR_OTHER_TEAMS);
            t.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
            List<Squad> l = new ArrayList<>();
            for (int i = 0; i < Math.min(Squad.CODES.size(), (perSide + 3) / 4); i++) l.add(new Squad(i, s));
            squads.put(s, l);
        }
    }

    /** 右の情報欄の題。共有のスコアボードにはサーバーの言語で持たせ、別の言語の人には送り直す */
    private String title() { return ChatColor.GOLD + "" + ChatColor.BOLD + mode.label() + ChatColor.RESET + ChatColor.WHITE + "  " + Lang.map(map); }

    /** 成績表に重なる、右の情報欄と上の棒を消す */
    void closeHud() {
        side.setDisplaySlot(null);
        troopers().forEach(t -> t.bar.setVisible(false));
    }

    /** 言語が変わった人の右の情報欄を作り直す */
    void retitle(Trooper t) {
        Player p = t.player();
        if (p == null) return;
        Lang.as(p, () -> Nms.sidebarTitle(p, "mw", title()));
        t.hud = List.of();
    }

    // ------------------------------------------------------------ 進行
    void tick(int now) {
        switch (phase) {
            case LOADING -> {
                long until = System.nanoTime() + 30_000_000L;
                while (!load.isEmpty() && System.nanoTime() < until) {
                    int[] c = load.poll();
                    Chunk k = world.getChunkAt(c[0], c[1]);
                    k.addPluginChunkTicket(plugin);
                    nav.scan(k, generator);
                }
                if (now % 5 == 0) troopers().forEach(t -> Lang.as(t.player(), () -> {
                    t.bar.setTitle(ChatColor.YELLOW + Lang.t("match.preparing-bar", Lang.map(map)));
                    t.bar.setProgress(1 - load.size() / (double) chunks);
                }));
                if (load.isEmpty()) begin(now);
            }
            case PLAYING -> play(now);
            case ENDED -> {
                if (film.play(now) || now - endedAt < 100 || result != null && result.play(now)) return;
                if (now - endedAt > 240) game.close();
            }
        }
    }

    private double conf(String k, double d) { return plugin.getConfig().getDouble("game." + k, d); }

    private void begin(int now) {
        nav.finish();
        phase = Phase.PLAYING;
        startedAt = now;
        // 戦死で減る分は人数に比例するので、1チーム64人を基準に戦力を合わせる
        double crowd = perSide / 64.0, full = mode == Mode.CONQUEST ? conf("conquest-tickets", 900) * (0.6 + 0.4 * crowd) : conf("breakthrough-tickets", 360) * Math.max(0.15, crowd);
        full = Math.round(full);
        tickets.put(Side.BLUE, full);
        tickets.put(Side.RED, mode == Mode.CONQUEST ? full : 0);
        if (mode == Mode.CONQUEST) for (MapDef.Flag f : map.flags()) add(f);
        else for (MapDef.Sector s : map.sectors()) for (MapDef.Flag f : s.points()) {
            Flag g = add(f);
            g.owner = Side.RED;
            g.progress = -100;
        }
        sector(0);
        for (MapDef.Pad p : map.pads()) {
            Garage g = new Garage();
            g.pad = p;
            g.side = p.side().equals("blue") ? Side.BLUE : Side.RED;
            garages.add(g);
        }
        bays();
        depots();
        fill();
        for (Trooper t : troopers()) stage(t, 0);
        announce(() -> ChatColor.GOLD + mode.label(), () -> ChatColor.WHITE + Lang.map(map), "modernwarfare:game.start");
        ApiImpl.later(new MatchStartEvent(view()));
    }

    ApiImpl.MatchView view() { return new ApiImpl.MatchView(this); }

    private Flag add(MapDef.Flag f) {
        Flag g = new Flag(f.key(), () -> Lang.flag(map, f), ground(f.x(), f.z()), f.radius());
        flags.add(g);
        g.label = Sign.spawn(plugin, g.at.clone().add(0, 9.5, 0), t -> {
            t.setBillboard(Display.Billboard.CENTER);
            t.setSeeThrough(true);
            t.setShadowed(true);
            t.setBackgroundColor(Color.fromARGB(90, 0, 0, 0));
            t.setBrightness(new Display.Brightness(15, 15));
            t.setViewRange(8);
            t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(5), new Quaternionf()));
        }, () -> !g.open ? "" : g.chat() + "" + ChatColor.BOLD + g.key + "\n" + ChatColor.RESET + ChatColor.WHITE + g.name(), null);
        g.pole = block(g.at.clone().add(-0.08, 0, -0.08), Material.IRON_BLOCK, new Vector3f(0.16f, 8.5f, 0.16f));
        g.cloth = block(g.at.clone().add(0.08, 6.6, -0.03), Material.WHITE_WOOL, new Vector3f(2.6f, 1.6f, 0.06f));
        return g;
    }

    private BlockDisplay block(Location l, Material m, Vector3f scale) {
        return world.spawn(l, BlockDisplay.class, d -> {
            d.setPersistent(false);
            d.setBlock(m.createBlockData());
            d.setViewRange(4);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), scale, new Quaternionf()));
        });
    }

    /** 出撃地点と、争う拠点を区画に合わせる */
    private void sector(int n) {
        sector = n;
        if (mode == Mode.CONQUEST) {
            bases.put(Side.BLUE, base(map.blue()));
            bases.put(Side.RED, base(map.red()));
            return;
        }
        sectorAt = plugin.now();
        MapDef.Sector s = map.sectors().get(n);
        for (Side a : Side.values()) bases.put(a, rear(a).isEmpty() ? base(a == Side.BLUE ? map.blue() : map.red()) : rear(a).getFirst().at.clone());
        List<String> keys = new ArrayList<>();
        int i = 0;
        for (MapDef.Sector q : map.sectors()) for (MapDef.Flag ignored : q.points()) flags.get(i++).open = q == s;
        squads.values().forEach(l -> l.forEach(q -> { q.goal = null; q.order = null; q.rethink = 0; }));
    }

    /** 区画 n の拠点 */
    private List<Flag> points(int n) {
        int from = 0;
        for (int i = 0; i < n; i++) from += map.sectors().get(i).points().size();
        return flags.subList(from, from + map.sectors().get(n).points().size());
    }

    /** ブレークスルーの出撃地点: 争っている拠点の1つ後ろの拠点。無ければ(本拠地から出るなら)空 */
    List<Flag> rear(Side s) {
        int n = s == Side.BLUE ? sector - 1 : sector + 1;
        return mode != Mode.BREAKTHROUGH || n < 0 || n >= map.sectors().size() ? List.of() : points(n);
    }

    private Location base(MapDef.Base b) {
        Location l = ground(b.x(), b.z());
        l.setYaw(b.yaw());
        return l;
    }

    Location ground(int x, int z) { return new Location(world, x + 0.5, generator.surfaceY(x, z) + 1, z + 0.5); }

    private void play(int now) {
        for (Fighter f : List.copyOf(fighters.values())) {
            if (f.down) rescue.tick(f, now);
            else if (f instanceof Bot b) {
                if (b.present()) b.tick(now);
                else if (b.alive) kill(b, null);                // 実体が消えた
                else if (now >= b.respawnAt && phase == Phase.PLAYING) b.spawn(botSpawn(b));
            } else if (f instanceof Trooper t) Lang.as(t.player(), () -> trooper(t, now));
            if (phase != Phase.PLAYING) return;
        }
        film.tick(now);
        if (now % 2 == 0) tags.tick();
        if (now % 5 == 0) for (Trooper t : troopers()) Lang.as(t.player(), () -> hud(t, now));
        if (now % 10 == 0) {
            for (Trooper t : troopers()) if (!t.alive && !t.down && t.player() != null) Lang.as(t.player(), () -> game.menu().refresh(t.player()));
            capture();
            command(now);
            if (phase == Phase.PLAYING) { garage(now); gunners(); resupply(now); wild(now); }
            if (now % 20 == 0) for (Trooper t : troopers()) if (t.present()) Lang.as(t.player(), () -> load(t, now));
        }
        if (now % 20 == 0) {
            fill();
            display();
            int limit = plugin.getConfig().getInt("game.time-limit", 60) * 1200;
            if (phase == Phase.PLAYING && now - startedAt > limit) {
                finish(mode == Mode.BREAKTHROUGH ? Side.RED : tickets.get(Side.BLUE) >= tickets.get(Side.RED) ? Side.BLUE : Side.RED);
            }
        }
    }

    // ------------------------------------------------------------ 拠点
    private void capture() {
        double speed = mode == Mode.CONQUEST ? conf("conquest-capture-speed", 0.75) : conf("breakthrough-capture-speed", 0.11);
        for (Flag g : flags) {
            g.blue = g.red = 0;
            if (!g.open) continue;
            for (Fighter f : fighters.values()) {
                if (!f.present() || !g.inside(f.location())) continue;
                if (f.entity() instanceof Player p && plugin.vehicles().riding(p) != null && plugin.vehicles().riding(p).airborne()) continue;
                if (f.side == Side.BLUE) g.blue++; else g.red++;
            }
            int d = Math.max(-4, Math.min(4, g.blue - g.red));
            if (d == 0 || d > 0 && g.progress >= 100 || d < 0 && g.progress <= -100) continue;
            double before = g.progress;
            g.progress = Math.max(-100, Math.min(100, g.progress + Math.signum(d) * (2.6 + Math.abs(d) * 1.1) * speed * (mode == Mode.BREAKTHROUGH && d < 0 ? 0.4 : 1)));
            if (plugin.now() % 100 == 0) for (Fighter f : fighters.values()) if (f.side == (d > 0 ? Side.BLUE : Side.RED) && f.present() && g.inside(f.location())) reward(f, 20, () -> Lang.t("match.capturing-reward", g.key));
            Side by = d > 0 ? Side.BLUE : Side.RED;
            if (g.owner != null && g.owner != by && before * g.progress <= 0) {
                g.owner = null;
                say(by.other(), () -> ChatColor.YELLOW + Lang.t("match.flag-lost", g.key, g.name()), "modernwarfare:game.lost");
            }
            if (Math.abs(g.progress) >= 100 && g.owner != by) {
                g.owner = by;
                for (Fighter f : fighters.values()) if (f.side == by && f.present() && g.inside(f.location())) { f.captures++; reward(f, 200, () -> Lang.t("match.capture-reward", g.key)); }
                say(by, () -> ChatColor.GREEN + Lang.t("match.flag-taken", g.key, g.name()), "modernwarfare:game.captured");
                say(by.other(), () -> ChatColor.RED + Lang.t("match.enemy-took", g.key, g.name()), "modernwarfare:game.lost");
                squads.values().forEach(l -> l.forEach(q -> { if (q.goal == g) q.rethink = 0; }));
                ApiImpl.later(new FlagCaptureEvent(view(), new ApiImpl.FlagView(g), ApiImpl.team(by)));
            }
        }
        if (mode == Mode.CONQUEST) {
            int b = 0, r = 0;
            for (Flag g : flags) { if (g.owner == Side.BLUE) b++; if (g.owner == Side.RED) r++; }
            if (b != r) lose(b > r ? Side.RED : Side.BLUE, Math.abs(b - r) * conf("conquest-drain", 0.12) / 2);
        } else if (flags.stream().filter(g -> g.open).allMatch(g -> g.owner == Side.BLUE)) {
            if (sector + 1 >= map.sectors().size()) { finish(Side.BLUE); return; }
            tickets.merge(Side.BLUE, (double) Math.round(conf("sector-bonus", 70) * Math.max(0.15, perSide / 64.0)), Double::sum);
            sector(sector + 1);
            announce(() -> ChatColor.GOLD + Lang.t("match.breakthrough"), () -> ChatColor.WHITE + Lang.t("match.next-sector", Lang.sector(map, sector)), "modernwarfare:game.start");
        }
    }

    private void lose(Side s, double n) {
        if (mode == Mode.BREAKTHROUGH && s == Side.RED || phase != Phase.PLAYING) return;      // 防衛側の戦力は減らない
        double t = Math.max(0, tickets.get(s) - n);
        tickets.put(s, t);
        if (t <= 0) finish(s.other());
    }

    private void finish(Side win) {
        if (phase == Phase.ENDED) return;
        phase = Phase.ENDED;
        winner = win;
        endedAt = plugin.now();
        tags.clear();
        result = new Result(plugin, this);
        List<Fighter> top = fighters.values().stream().sorted(Comparator.comparingInt((Fighter f) -> -f.score)).limit(5).toList();
        for (Trooper t : troopers()) {
            Player p = t.player();
            if (p == null) continue;
            Lang.as(p, () -> {
            p.closeInventory();
            rescue.drop(t);
            plugin.stance().stand(p);
            p.leaveVehicle();
            p.setGameMode(GameMode.SPECTATOR);
            p.sendTitle(t.side == win ? ChatColor.GOLD + Lang.t("match.victory") : ChatColor.GRAY + Lang.t("match.defeat"), Lang.t("match.winner", win.text()), 10, 100, 20);
            p.playSound(p, t.side == win ? "modernwarfare:game.win" : "modernwarfare:game.lose", SoundCategory.MASTER, 1, 1);
            p.sendMessage(ChatColor.GOLD + Lang.t("match.result-title", Lang.map(map), mode.label()));
            for (int i = 0; i < top.size(); i++) {
                Fighter f = top.get(i);
                p.sendMessage(ChatColor.YELLOW + "" + (i + 1) + ". " + f.side.chat + f.name + ChatColor.WHITE + "  " + Lang.t("match.stats", f.score, f.kills, f.deaths, f.captures));
            }
            p.sendMessage(ChatColor.GRAY + Lang.t("match.result-own", t.score, t.kills, t.deaths, t.captures));
            });
        }
        for (Fighter f : List.copyOf(fighters.values())) if (f instanceof Bot b) { rescue.drop(b); b.remove(); }
        ApiImpl.later(new MatchEndEvent(view(), ApiImpl.team(win)));
    }

    // ------------------------------------------------------------ NPC への指示と経路
    private void command(int now) {
        if (mode == Mode.BREAKTHROUGH && (now > thrustEnd || thrust == null || !thrust.open || thrust.owner == Side.BLUE)) {      // 攻撃側は狙いを1つに絞って数で押す
            List<Flag> l = flags.stream().filter(g -> g.open && g.owner != Side.BLUE).toList();
            Flag was = thrust;
            thrust = l.isEmpty() ? null : l.stream().filter(g -> g != was).skip(l.size() > 2 ? random.nextInt(2) : 0).findFirst().orElse(l.getFirst());
            thrustEnd = now + 4800;
            for (Squad q : squads.get(Side.BLUE)) q.rethink = 0;
        }
        for (Side s : Side.values()) for (Squad q : squads.get(s)) {
            if (q.order != null && (!q.order.open || mode == Mode.BREAKTHROUGH && q.order.owner == Side.BLUE && s == Side.BLUE)) q.order = null;
            if (q.order != null && q.members.stream().noneMatch(m -> m instanceof Trooper)) { q.order = null; q.rethink = 0; }        // 指示した分隊長が抜けた
            if (q.members.isEmpty()) { q.goal = null; continue; }
            if (q.order != null) { q.goal = q.order; continue; }
            if (now < q.rethink && q.goal != null && q.goal.open) continue;
            q.rethink = now + 400 + random.nextInt(400);
            Fighter lead = q.leader();
            Location from = lead != null && lead.present() ? lead.location() : bases.get(s);
            Flag best = null;
            double bs = Double.MAX_VALUE;
            for (Flag g : flags) {
                if (!g.open) continue;
                boolean mine = g.owner == s;
                int foes = s == Side.BLUE ? g.red : g.blue;
                double c = g.at.distance(from) * (mode == Mode.CONQUEST ? 1 : 0.4) + random.nextInt(90) + (mine && foes == 0 && !(mode == Mode.BREAKTHROUGH && s == Side.RED) ? 170 : 0);
                if (g == thrust && s == Side.BLUE) c -= 330;
                for (Squad o : squads.get(s)) if (o != q && o.goal == g) c += 35;       // 分散させる
                if (c < bs) { bs = c; best = g; }
            }
            if (q.goal != best) q.lane = random.nextInt(4);
            q.goal = best;
        }
    }

    /** 拠点への距離表。無ければ裏で作り、できるまで null */
    private Flag thrust;            // ブレークスルーの攻撃側が集中している拠点
    private int thrustEnd, sectorAt;
    private final Map<Integer, List<Bot>> crowd = new HashMap<>();
    private int crowdAt = -1;
    /** 同じマスにいる NPC */
    List<Bot> near(int cell) {
        if (crowdAt != plugin.now()) {
            crowdAt = plugin.now();
            crowd.clear();
            for (Fighter f : fighters.values()) if (f instanceof Bot b && b.present()) { Location l = b.location(); crowd.computeIfAbsent(nav.cell(l.getX(), l.getZ()), k -> new ArrayList<>(2)).add(b); }
        }
        return crowd.getOrDefault(cell, List.of());
    }

    int[] route(Flag g, boolean car) { return route(g, car, 0); }

    int[] route(Flag g, boolean car, int lane) {
        if (g == null) return null;
        String k = g.key + flags.indexOf(g) + car + lane;
        int[] r = routes.get(k);
        if (r != null) return r;
        CompletableFuture<int[]> f = pending.computeIfAbsent(k, x -> {
            int c = nav.cell(g.at.getX(), g.at.getZ());
            return CompletableFuture.supplyAsync(() -> nav.field(c, car, lane));
        });
        if (!f.isDone()) return null;
        pending.remove(k);
        r = f.join();
        routes.put(k, r);
        return r;
    }

    /** 分隊長のプレイヤーについて行くための距離表(2秒ごとに作り直す) */
    int[] follow(Squad q, Fighter lead) {
        String k = "follow" + q.side + q.index;
        CompletableFuture<int[]> f = pending.get(k);
        if (f != null && f.isDone()) { chase.put(q, f.join()); pending.remove(k); f = null; }
        if (f == null && plugin.now() - chaseAt.getOrDefault(q, -100) > 40) {
            chaseAt.put(q, plugin.now());
            int c = nav.cell(lead.location().getX(), lead.location().getZ());
            pending.put(k, CompletableFuture.supplyAsync(() -> nav.field(c, false)));
        }
        return chase.get(q);
    }

    Collection<Fighter> enemies(Side s, Location at, double range) {
        double r = range * range;
        return fighters.values().stream().filter(f -> f.side != s && f.present() && f.location().getWorld() == world && f.location().distanceSquared(at) < r)
                .sorted(Comparator.comparingDouble(f -> f.location().distanceSquared(at))).toList();
    }

    // ------------------------------------------------------------ 出撃
    List<Spawn> spawns(Fighter f) {
        List<Spawn> out = new ArrayList<>();
        if (rear(f.side).isEmpty()) out.add(new Spawn("base", Lang.t("match.base"), bases.get(f.side), null));
        for (Flag g : mode == Mode.CONQUEST ? flags : rear(f.side)) if (g.owner == f.side && (mode == Mode.BREAKTHROUGH || !g.contested())) out.add(new Spawn("flag" + g.key, Lang.t("match.flag", g.key, g.name()), g.at, null));
        if (f.squad != null) for (Fighter m : f.squad.members) {
            if (m == f || !m.present() || plugin.now() - m.hurtAt < 100) continue;
            Location l = m.location();
            Vehicle v = m instanceof Bot b ? b.vehicle : plugin.vehicles().riding(m.entity());
            if (v != null && v.def().flies()) continue;
            out.add(new Spawn("mate" + m.id, Lang.t("match.squadmate", m.name), l, m));
        }
        return out;
    }

    /** 出撃地点の周りの足場を選ぶ */
    Location scatter(Spawn s) {
        int c = nav.cell(s.at().getX(), s.at().getZ());
        double r = s.mate() != null ? 3 : s.key().equals("base") ? 11 : 14;
        for (int i = 0; i < 40; i++) {
            int k = nav.cell(s.at().getX() + (random.nextDouble() - 0.5) * 2 * r, s.at().getZ() + (random.nextDouble() - 0.5) * 2 * r);
            if (!nav.walkable(k) || Math.abs(nav.y(k) - s.at().getY()) > 4) continue;
            Location l = new Location(world, nav.x(k) + 0.5, nav.y(k), nav.z(k) + 0.5, s.at().getYaw(), 0);
            if (plugin.vehicles().active().stream().anyMatch(v -> v.world() == world && v.distance(l.toVector()) < 1)) continue;
            return l;
        }
        int k = nav.near(c, false);
        return k < 0 ? s.at().clone() : new Location(world, nav.x(k) + 0.5, nav.y(k), nav.z(k) + 0.5, s.at().getYaw(), 0);
    }

    private Location botSpawn(Bot b) {
        List<Spawn> l = spawns(b);
        Flag g = b.squad == null ? null : b.squad.goal;
        if (g == null || random.nextInt(5) == 0) return scatter(l.getFirst());
        return scatter(l.stream().min(Comparator.comparingDouble(s -> s.at().distanceSquared(g.at))).orElse(l.getFirst()));
    }

    void enlist(Fighter f, Entity body) {
        fighters.values().removeIf(x -> x == f);        // NPC は体が変わるたびに登録し直す
        fighters.put(body.getUniqueId(), f);
        if (f instanceof Bot) fighters.remove(f.id);
        Team t = board.getTeam(f.side.name());
        String e = body instanceof Player p ? p.getName() : body.getUniqueId().toString();
        if (!t.hasEntry(e)) t.addEntry(e);
    }

    /** ID(プレイヤー、NPC の体、NPC 自身)から参加者を引く */
    Fighter fighter(UUID id) {
        if (id == null) return null;
        Fighter f = fighters.get(id);
        if (f != null) return f;
        for (Fighter x : fighters.values()) if (x.id.equals(id)) return x;
        return null;
    }

    List<Trooper> troopers() { return fighters.values().stream().filter(f -> f instanceof Trooper).map(f -> (Trooper) f).toList(); }
    long count(Side s) { return fighters.values().stream().filter(f -> f.side == s).count(); }

    /** 人数の少ない側を NPC で埋め、多ければ NPC を減らす */
    private void fill() {
        for (Side s : Side.values()) {
            long n = count(s);
            for (; n < perSide; n++) {
                Bot b = new Bot(plugin, this, s, botNo++);
                b.respawnAt = plugin.now() + random.nextInt(40);
                fighters.put(b.id, b);
                assign(b, null);
            }
            // プレイヤーの分隊からは外さない。次に、戦場にいない NPC、人数の少ない分隊の順
            if (n > perSide) fighters.values().stream().filter(f -> f instanceof Bot && f.side == s)
                    .min(Comparator.comparingInt((Fighter f) -> manned(f.squad) ? 1 : 0).thenComparingInt(f -> f.alive || f.down ? 1 : 0).thenComparingInt(f -> f.squad == null ? 0 : f.squad.members.size()))
                    .ifPresent(f -> dismiss((Bot) f));
        }
    }

    private static boolean manned(Squad q) { return q != null && q.members.stream().anyMatch(m -> m instanceof Trooper); }

    /** 仮死のまま抜けた人も戦死に数える */
    private void abandon(Fighter f) {
        if (phase != Phase.PLAYING) return;
        f.deaths++;
        lose(f.side, 1);
    }

    private void dismiss(Bot b) {
        if (b.squad != null) b.squad.members.remove(b);
        boolean down = b.down;
        rescue.drop(b);
        fighters.values().removeIf(x -> x == b);
        b.remove();
        if (down) abandon(b);
    }

    /** 分隊へ入れる。満員なら NPC と入れ替える。want が無ければ自動で選ぶ */
    boolean assign(Fighter f, Squad want) {
        List<Squad> l = squads.get(f.side);
        Squad q = want;
        if (q == null) {
            boolean human = f instanceof Trooper;
            // プレイヤーは、ロビーの分隊が予約した分隊をできるだけ避ける。NPC は NPC なしの分隊に入れない
            q = l.stream().filter(x -> !x.closed && !x.full() && (!human || x.party == null))
                    .min(Comparator.comparingInt(x -> manned(x) ? 0 : 1)).orElse(null);         // NPC も、プレイヤーのいる分隊から埋める
            if (q == null && human) q = l.stream().filter(x -> x.party == null && x.members.stream().anyMatch(m -> m instanceof Bot)).findFirst()
                    .or(() -> l.stream().filter(x -> !x.closed && (!x.full() || x.members.stream().anyMatch(m -> m instanceof Bot))).findFirst()).orElse(null);
            if (q == null) l.add(q = squad(f.side));        // どこも満員なら分隊を増やす
        }
        if (q == f.squad) return true;
        if (q.closed && f instanceof Bot) return false;
        Fighter bot = null;
        if (q.full()) {
            if (f instanceof Bot) return false;
            bot = q.members.stream().filter(m -> m instanceof Bot).findFirst().orElse(null);
            if (bot == null) return false;
            q.members.remove(bot);
            bot.squad = null;
        }
        Squad back = f.squad;
        if (back != null) { back.members.remove(f); release(back); }
        q.members.add(f);
        f.squad = q;
        if (bot != null) {
            if (back != null && !back.closed && !back.full()) { back.members.add(bot); bot.squad = back; }
            else assign(bot, null);
        }
        return true;
    }

    private Squad squad(Side s) {
        int n = squads.get(s).size();
        return new Squad(n, s);
    }

    /** ロビーの分隊の仲間で、この試合にいる人 */
    private Trooper mate(Party party, UUID self) {
        return party == null ? null : troopers().stream().filter(o -> !o.id.equals(self) && party.members.contains(o.id)).findFirst().orElse(null);
    }

    /** 参加した人、陣営を替えた人の分隊を決める。ロビーの分隊の仲間は同じ分隊へ */
    private void seat(Trooper t) {
        Party party = game.party(t.id);
        if (party != null) {
            Squad q = squads.get(t.side).stream().filter(x -> x.party == party).findFirst().orElse(null);
            if (q == null && mate(party, t.id) == null) q = reserve(t.side, party);
            if (q != null && assign(t, q)) return;
        }
        assign(t, null);
    }

    /** プレイヤーのいない分隊を、ロビーの分隊のために取っておく */
    private Squad reserve(Side s, Party party) {
        List<Squad> l = squads.get(s);
        Squad q = l.stream().filter(x -> x.party == null && x.members.stream().noneMatch(m -> m instanceof Trooper)).findFirst().orElse(null);
        if (q == null) l.add(q = squad(s));
        q.party = party;
        q.closed = !party.fill;
        if (q.closed) for (Fighter b : List.copyOf(q.members)) {
            q.members.remove(b);
            b.squad = null;
            assign(b, null);
        }
        return q;
    }

    /** プレイヤーがいなくなった分隊は、予約を解く */
    private void release(Squad q) {
        if (q.members.stream().anyMatch(m -> m instanceof Trooper)) return;
        q.party = null;
        q.closed = false;
    }

    // ------------------------------------------------------------ プレイヤー
    Trooper join(Player p, Side want) { return Lang.as(p, () -> enroll(p, want)); }

    private Trooper enroll(Player p, Side want) {
        long b = troopers().stream().filter(t -> t.side == Side.BLUE).count(), r = troopers().size() - b;
        Trooper mate = mate(game.party(p.getUniqueId()), p.getUniqueId());
        Side s = want != null ? want : mate != null ? mate.side : b <= r ? Side.BLUE : Side.RED;
        Trooper old = past.get(p.getUniqueId()) instanceof Trooper o ? o : null;
        if (old != null && old.side != s && plugin.now() < sideAt.getOrDefault(p.getUniqueId(), 0)) { s = old.side; p.sendMessage(ChatColor.YELLOW + Lang.t("match.side-locked", s.label())); }
        if (old != null && old.side != s) sideAt.put(p.getUniqueId(), plugin.now() + SWITCH);
        BossBar bar = Bukkit.createBossBar("", BarColor.WHITE, BarStyle.SOLID);
        bar.addPlayer(p);
        Trooper t = new Trooper(p, s, bar, world);
        t.kit = game.loadouts().kit(p.getUniqueId());
        fighters.put(p.getUniqueId(), t);
        enlist(t, p);
        seat(t);
        p.setScoreboard(board);
        Nms.sidebarTitle(p, "mw", title());
        t.hud = List.of();
        if (phase == Phase.PLAYING) stage(t, Math.max(0, backAt.getOrDefault(t.id, 0) - plugin.now()));
        else p.sendMessage(ChatColor.YELLOW + Lang.t("match.preparing", Lang.map(map)));
        if (fighters.get(t.id) == t) game.tab().show(this, t);
        return t;
    }

    void switchSide(Trooper t) { Lang.as(t.player(), () -> change(t)); }

    private void change(Trooper t) {
        Player p = t.player();
        if (p == null || fighters.get(t.id) != t || phase != Phase.PLAYING) return;
        int left = sideAt.getOrDefault(t.id, 0) - plugin.now();
        if (left > 0) { p.sendMessage(ChatColor.RED + Lang.t("match.side-cooldown", (left + 19) / 20)); return; }
        sideAt.put(t.id, plugin.now() + SWITCH);
        if (t.alive || t.down) kill(t, null);
        t.squad.members.remove(t);
        release(t.squad);
        t.squad = null;
        board.getTeam(t.side.name()).removeEntry(p.getName());
        t.side = t.side.other();
        enlist(t, p);
        seat(t);
        p.sendMessage(Lang.t("match.moved-side", t.side.text()));
    }

    /** 試合から外す(持ち物の復元は呼び出し側) */
    void leave(Trooper t) {
        boolean down = t.down || t.alive && plugin.now() - t.hurtAt < 200;       // 撃ち合いの最中に抜けても戦死に数える
        backAt.put(t.id, down ? plugin.now() + plugin.getConfig().getInt("game.respawn-seconds", 6) * 20 : t.alive ? 0 : t.readyAt);
        rescue.drop(t);
        film.release(t.player());
        if (result != null) result.release(t.player());
        fighters.remove(t.id);
        past.put(t.id, t);
        if (t.squad != null) { t.squad.members.remove(t); release(t.squad); }
        game.tab().clear(t.id);
        t.bar.removeAll();
        Team team = board.getTeam(t.side.name());
        if (team != null) team.removeEntry(t.name);
        t.alive = false;
        if (down) abandon(t);
        if (t.joined) ApiImpl.later(new MatchLeaveEvent(view(), t.player(), new ApiImpl.FighterView(t)));
    }

    /** 出撃待ち: 上空から見下ろし、出撃メニューを開く */
    void stage(Trooper t, int wait) { Lang.as(t.player(), () -> standby(t, wait)); }

    private void standby(Trooper t, int wait) {
        Player p = t.player();
        rescue.drop(t);
        plugin.stance().stand(p);
        t.alive = false;
        if (p.isDead()) Nms.respawn(p);
        if (!t.entered && !game.enter(t, overlook(t))) {
            game.leave(p);
            p.sendMessage(ChatColor.RED + Lang.t("match.join-failed"));
            return;
        }
        t.readyAt = plugin.now() + wait;
        t.autoAt = plugin.now() + wait + 600;
        plugin.guns().lower(p);
        p.leaveVehicle();
        p.setGameMode(GameMode.SPECTATOR);
        p.teleport(overlook(t));            // 移動すると画面が閉じるので、開く前に済ませる
        game.menu().deploy(p);
    }

    private Location overlook(Trooper t) {
        Location l = bases.get(t.side).clone().add(0, 45, 0);
        l.setPitch(50);
        return l;
    }

    void deploy(Trooper t, Spawn s) {
        if (!ready(t)) return;
        Lang.as(t.player(), () -> land(t, scatter(s)));
    }

    private boolean ready(Trooper t) {
        Player p = t.player();
        return p != null && fighters.get(t.id) == t && t.entered && !t.alive && !t.down && !p.isDead() && plugin.now() >= t.readyAt && phase == Phase.PLAYING;
    }

    /** 指定の場所へ、兵科の装備で出撃させる */
    private boolean land(Trooper t, Location at) {
        Player p = t.player();
        p.closeInventory();
        if (!p.teleport(at)) return false;
        p.setGameMode(GameMode.SURVIVAL);
        p.setFlying(false);
        p.setAllowFlight(false);
        p.setInvulnerable(false);
        p.setFallDistance(0);
        p.setFireTicks(0);
        for (PotionEffect e : p.getActivePotionEffects()) p.removePotionEffect(e.getType());
        p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
        p.setFoodLevel(20);
        p.setSaturation(20);
        equip(t);
        game.brace(p, true);
        t.alive = true;
        t.outside = 0;
        t.protectUntil = plugin.now() + 60;
        t.hurtAt = -1000;
        p.playSound(p, "modernwarfare:game.deploy", SoundCategory.MASTER, 0.8f, 1);
        return true;
    }

    private void equip(Trooper t) {
        Player p = t.player();
        PlayerInventory inv = p.getInventory();
        inv.clear();
        Items items = plugin.items();
        Roster.Force own = roster.of(t.side);
        String gun = game.loadouts().gun(t.id, t.kit, own);
        int slot = 0;
        inv.setItem(slot++, game.loadouts().build(t.id, gun));
        ammo(inv, gun, 7);
        if (t.kit.second != null) {
            String g = game.loadouts().second(t.id, t.kit, own);
            inv.setItem(slot++, game.loadouts().build(t.id, g));
            ammo(inv, g, 5);
        }
        String side = game.loadouts().sidearm(t.id, t.side, own);
        inv.setItem(slot++, game.loadouts().build(t.id, side));
        ammo(inv, side, 4);
        Map<String, Integer> kit = new LinkedHashMap<>();             // 置き換えて同じ品になったら、多いほうの数だけ持つ
        for (String g : game.loadouts().gadgets(t.id, t.kit)) kit.merge(own.item(plugin.defs(), Kit.id(g)), Kit.count(g), Math::max);
        t.gadgets = kit.entrySet().stream().map(g -> g.getKey() + " " + g.getValue()).toList();
        for (String g : t.gadgets) {
            ItemStack st = items.create(Kit.id(g));
            if (st == null) continue;
            st.setAmount(Kit.count(g));
            inv.setItem(slot++, st);
        }
        inv.setItem(slot, items.create(game.loadouts().melee(t.id, own)));
        inv.setHelmet(items.create(own.item(plugin.defs(), "combat_helmet")));
        inv.setChestplate(items.create(own.item(plugin.defs(), "light_vest")));
        inv.setLeggings(Bot.uniform(Material.LEATHER_LEGGINGS, t.side.color));
        inv.setBoots(Bot.uniform(Material.LEATHER_BOOTS, t.side.color));
        inv.setHeldItemSlot(0);
    }

    private void ammo(PlayerInventory inv, String gun, int n) {
        Defs.ItemDef d = plugin.defs().items.get(gun);
        ItemStack st = d == null ? null : plugin.items().create(d.data().getString("ammo", ""));
        if (st == null) return;
        st.setAmount(Math.min(n, st.getMaxStackSize()));
        for (int i = 9; i < 36; i++) if (inv.getItem(i) == null) { inv.setItem(i, st); return; }
    }

    private void trooper(Trooper t, int now) {
        Player p = t.player();
        if (p == null) return;
        if (!t.alive) {
            if (now % 10 == 0) {
                int left = (t.readyAt - now + 19) / 20;
                Items.hud(p, left > 0 ? ChatColor.YELLOW + Lang.t("match.deploy-in", left) : ChatColor.GREEN + Lang.t("match.deploy-ready", Math.max(0, (t.autoAt - now) / 20)));
            }
            if (now % 5 == 0 && p.getGameMode() == GameMode.SPECTATOR && p.getWorld() == world) {         // 待つ間に敵陣を見て回れないようにする
                Location o = overlook(t);
                if (p.getLocation().distanceSquared(o) > 9) { o.setYaw(p.getLocation().getYaw()); o.setPitch(p.getLocation().getPitch()); boolean menu = GameMenu.open(p); p.teleport(o); if (menu) game.menu().deploy(p); }
            }
            if (now >= t.autoAt) { List<Spawn> l = spawns(t); deploy(t, l.stream().filter(s -> s.key().equals(t.pick)).findFirst().orElse(l.getFirst())); }
            return;
        }
        if (p.getGameMode() != GameMode.SURVIVAL) return;
        Location l = p.getLocation();
        if (l.getWorld() != world) { kill(t, null); return; }        // ほかのワールドへ連れ出された
        Vehicle v = plugin.vehicles().riding(p);
        double past = Math.max(Math.max(map.minX() - l.getX(), l.getX() - map.maxX()), Math.max(map.minZ() - l.getZ(), l.getZ() - map.maxZ()))
                - (v != null && v.def().flies() ? conf("out-of-bounds.air-margin", 400) : conf("out-of-bounds.margin", 0));          // 航空機は旋回に場所が要るので広く取る
        if (past > 0 && l.distanceSquared(bases.get(t.side)) > 60 * 60) {
            outside(t, p, v, past);
            if (!t.alive) return;
        } else t.outside = 0;
        if (now % 10 == 0 && now - t.hurtAt > 120 && p.getHealth() < p.getAttribute(Attribute.MAX_HEALTH).getValue()) p.setHealth(Math.min(p.getAttribute(Attribute.MAX_HEALTH).getValue(), p.getHealth() + 1));
        if (now % 5 == 0) compass(t, p, l);
    }

    /** 試合の範囲の外にいる間、毎 tick。猶予の後は1秒ごとにダメージを受け、だんだん重くなる。離れすぎると猶予は無い。乗っている間は車両が受ける */
    private void outside(Trooper t, Player p, Vehicle v, double past) {
        int grace = Math.max(0, (int) conf("out-of-bounds.seconds", 5)) * 20;
        if (past > conf("out-of-bounds.far", 60)) t.outside = Math.max(t.outside, grace);
        int time = t.outside++;
        if (time % 20 != 0) return;
        boolean hurt = time >= grace;
        p.sendTitle(ChatColor.RED + Lang.t("match.out-of-bounds"), hurt ? ChatColor.RED + Lang.t("match.out-damage") : ChatColor.WHITE + Lang.t("match.return-in", (grace - time) / 20), 0, 25, 5);
        if (!hurt) return;
        double rate = 1 + (time - grace) / 20 * 0.25;
        if (v == null) p.damage(conf("out-of-bounds.damage", 4) * rate, org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.OUTSIDE_BORDER).build());
        else if (v.riders().getFirst() == p) v.wear(conf("out-of-bounds.vehicle-damage", 0.08) * rate);
    }

    /** 1秒ごと。補給地点の近くに立つ歩兵と、横に止めた車両へ補給する */
    private void load(Trooper t, int now) {
        Player p = t.player();
        Vehicle v = plugin.vehicles().riding(p);
        Location l = v == null ? p.getLocation() : v.location(), home = base(t.side == Side.BLUE ? map.blue() : map.red());
        boolean still = t.parked != null && t.parked.getWorld() == l.getWorld() && t.parked.distanceSquared(l) < 0.1;
        t.parked = l;
        // 本拠地は車庫と滑走路が広いので、車両は敷地のどこに止めてもよい
        boolean at = l.distanceSquared(home) < (v == null ? 30 * 30 : 95 * 95) || flags.stream().anyMatch(g -> g.owner == t.side && !g.contested() && g.supply.distanceSquared(l) < (v == null ? 7 * 7 : 10 * 10));
        if (!at) { t.load = 0; return; }
        if (v == null) {
            if (now % 40 == 0 && (plugin.guns().stock(p, 1) | kit(t, p))) p.playSound(p, "modernwarfare:tool.supply", SoundCategory.PLAYERS, 0.4f, 1.4f);
            return;
        }
        boolean hurt = v.health() < v.def().health(), dry = v.needsAmmo();
        if (v.driver() != p || v.airborne() || !hurt && !dry) { t.load = 0; return; }
        if (!still) { t.load = 0; if (now % 60 == 0) Items.notice(p, ChatColor.YELLOW + Lang.t(hurt && dry ? "match.stop-both" : hurt ? "match.stop-repair" : "match.stop-rearm")); return; }
        if (hurt) {                 // 修理キットなしの自力修理。全損寸前からおよそ25秒
            v.repair(v.def().health() * plugin.getConfig().getDouble("game.supply-repair", 0.04));
            if (now % 40 == 0) world.playSound(l, "modernwarfare:tool.repair", SoundCategory.PLAYERS, 0.7f, 1);
        }
        t.load = dry ? t.load + 1 : 0;
        if (t.load >= 6) {
            t.load = 0;
            dry = false;
            v.refill();
            world.playSound(l, "modernwarfare:tool.supply", SoundCategory.PLAYERS, 1, 1);
        }
        hurt = v.health() < v.def().health();
        Items.notice(p, !hurt && !dry ? ChatColor.GREEN + Lang.t("match.supplied") : ChatColor.YELLOW + (hurt ? Lang.t("match.repairing", (int) (v.health() * 100 / v.def().health())) : "") + (hurt && dry ? "  " : "") + (dry ? Lang.t("match.rearming", t.load * 100 / 6) : ""));
    }

    /** 兵科の道具を、使った分だけ1つ戻す */
    private boolean kit(Trooper t, Player p) {
        for (String g : t.gadgets) {
            if (plugin.items().count(p, Kit.id(g)) >= Kit.count(g)) continue;
            ItemStack st = plugin.items().create(Kit.id(g));
            if (st == null) continue;
            st.setAmount(1);
            if (p.getInventory().addItem(st).isEmpty()) return true;
        }
        return false;
    }

    /** 画面上部: 最寄り(または指示された)拠点の方角・距離・占領の進み */
    private void compass(Trooper t, Player p, Location l) {
        Flag g = flags.stream().filter(x -> x.open && x.inside(l)).findFirst().orElse(t.squad != null && t.squad.order != null ? t.squad.order
                : flags.stream().filter(x -> x.open).min(Comparator.comparingDouble(x -> x.at.distanceSquared(l) * (x.owner == t.side ? 6 : 1))).orElse(null));
        if (g == null) return;
        String arrow = "◆";
        if (!g.inside(l)) {
            Vector d = g.at.toVector().subtract(l.toVector());
            float a = Vehicle.wrap((float) Math.toDegrees(Math.atan2(-d.getX(), d.getZ())) - l.getYaw());
            arrow = new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"}[Math.floorMod(Math.round(a / 45), 8)];
        }
        String st = g.contested() ? ChatColor.YELLOW + " " + Lang.t("match.contested") + " " + Side.BLUE.chat + g.blue + ChatColor.WHITE + ":" + Side.RED.chat + g.red
                : Math.abs(g.progress) < 100 && g.progress != 0 ? ChatColor.WHITE + (g.inside(l) ? " " + Lang.t("match.capturing") + " " : " ") + Math.round(Math.abs(g.progress)) + "%" : "";
        t.bar.setTitle(ChatColor.WHITE + arrow + " " + g.chat() + ChatColor.BOLD + g.key + ChatColor.RESET + g.chat() + " " + g.name() + ChatColor.WHITE + "  " + Math.round(g.at.distance(l)) + "m" + st);
        t.bar.setProgress(Math.min(1, Math.abs(g.progress) / 100));
        t.bar.setColor(g.progress > 0 ? BarColor.BLUE : g.progress < 0 ? BarColor.RED : BarColor.WHITE);
    }

    // ------------------------------------------------------------ 戦死と得点
    void kill(Fighter f, Fighter by) {
        if (f.down) rescue.drop(f);                 // 時間切れ・あきらめ。撃破は倒れたときに数えてある
        else if (f.alive) credit(f, by);
        else return;
        f.alive = false;
        f.deaths++;
        fall(f, by);
        lose(f.side, 1);
        ApiImpl.later(new FighterDeathEvent(view(), new ApiImpl.FighterView(f)));
    }

    /** 撃破の得点と記録 */
    void credit(Fighter f, Fighter by) {
        if (by != null && by != f && by.side != f.side) {
            by.kills++;
            film.kill(by, plugin.now());
            reward(by, 100, () -> Lang.t("match.kill-reward", f.name));
            if (by.squad != null && by.squad.order != null && by.squad.order.inside(f.location())) reward(by, 25, () -> Lang.t("match.order-kill"));
        }
        obituary(f, by);
        if (by != null && by != f && by.side != f.side) ApiImpl.later(new FighterKillEvent(view(), new ApiImpl.FighterView(f), new ApiImpl.FighterView(by)));
    }

    private void fall(Fighter f, Fighter by) {
        if (f instanceof Bot b) {
            boolean inside = b.vehicle != null;
            b.leaveVehicle();
            org.bukkit.entity.Mannequin body = b.body;
            b.body = null;
            b.respawnAt = plugin.now() + 120 + random.nextInt(100) + (mode == Mode.BREAKTHROUGH && f.side == Side.RED ? 160 + Math.min(700, (plugin.now() - sectorAt) / 20) : 0);       // 守る側の増援は、区画が長引くほど遅くなる(1分で3秒)
            if (body != null) {
                Team team = board.getTeam(f.side.name());
                fighters.remove(body.getUniqueId());
                past.put(body.getUniqueId(), b);
                fighters.put(b.id, b);
                String e = body.getUniqueId().toString();
                if (inside || body.isDead()) body.remove(); else corpse(body);
                if (team != null) team.removeEntry(e);
            }
        } else if (f instanceof Trooper t) {
            Player p = t.player();
            if (p != null) {
                if (p.getWorld() == world && !p.isInsideVehicle()) {
                    org.bukkit.inventory.EntityEquipment worn = p.getEquipment();
                    corpse(world.spawn(p.getLocation(), org.bukkit.entity.Mannequin.class, m -> {
                        m.setPersistent(false);
                        m.setGravity(false);
                        m.setImmovable(true);
                        Platform.hideDescription(m);
                        Platform.skin(m, p);
                        m.getEquipment().setArmorContents(worn.getArmorContents());
                    }));
                }
                p.playSound(p, "modernwarfare:game.death", SoundCategory.MASTER, 1, 1);
                Lang.as(p, () -> {
                    String how = by == null || by == f ? "" : by.side.chat + Lang.t("match.downed-by", by.name) + (by.present() && p.getWorld() == world ? " (" + Math.round(by.location().distance(p.getLocation())) + "m)" : "");
                    p.sendTitle("", ChatColor.RED + Lang.t("match.dead", how), 0, 40, 10);
                });
                p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
                p.setFireTicks(0);
                p.getInventory().clear();
                stage(t, plugin.getConfig().getInt("game.respawn-seconds", 6) * 20);
            }
        }
    }

    /** 戦死した兵士。匍匐と見分けがつくよう、あおむけで少しの間残す */
    private void corpse(org.bukkit.entity.Mannequin body) {
        body.addScoreboardTag("mw_corpse");
        body.setInvulnerable(true);
        body.setCustomNameVisible(false);
        body.setFireTicks(0);
        body.getEquipment().setItemInMainHand(null);
        Location l = body.getLocation();
        int c = nav.near(nav.cell(l.getX(), l.getZ()), false);
        if (c >= 0) l.setY(Math.min(l.getY(), nav.y(c)));
        l.setPitch(0);
        body.teleport(l);
        body.setPose(org.bukkit.entity.Pose.SLEEPING);
        Bukkit.getScheduler().runTaskLater(plugin, body::remove, 80);
    }

    void reward(Fighter f, int n, Supplier<String> why) {
        f.score += n;
        if (f instanceof Trooper t && t.player() != null) Lang.as(t.player(), () -> Items.notice(t.player(), ChatColor.GOLD + "+" + n + " " + ChatColor.WHITE + why.get()));
    }

    /** 戦死の記録をチャットへ。NPC どうしの分は数が多いので、設定 game.kill-log が all のときだけ */
    private void obituary(Fighter f, Fighter by) {
        if (!(f instanceof Trooper) && !(by instanceof Trooper) && !"all".equals(plugin.getConfig().getString("game.kill-log", "players"))) return;
        if (by == null || by == f) { log(() -> f.side.chat + Lang.t("match.died", f.name)); return; }
        Supplier<String> weapon = Ballistics.cause();
        if (weapon == null) {
            Defs.ItemDef d = by instanceof Trooper t && t.player() != null ? plugin.items().held(t.player()) : null;
            weapon = d != null && d.type().equals("melee") ? d::name : () -> Lang.t("match.explosive");
        }
        Supplier<String> with = weapon;
        String far = f.entity() != null && by.present() ? "  " + Math.round(by.location().distance(f.location())) + "m" : "";
        Side a = by.side, b = f.side;
        log(() -> a.chat + by.name + ChatColor.GRAY + " [" + with.get() + "] " + ChatColor.WHITE + "» " + b.chat + f.name + ChatColor.GRAY + far);
    }

    void log(Supplier<String> s) { say(null, s, null); }

    // ------------------------------------------------------------ 車両
    private void garage(int now) {
        for (Garage g : garages) {
            if (g.vehicle != null && g.vehicle.removed()) {
                g.vehicle = null;
                g.next = now + plugin.getConfig().getInt("game.vehicle-respawn", 45) * 20;
            }
            if (g.vehicle == null) {
                if (now < g.next) continue;
                List<String> l = motors(g.side, g.pad.kind());
                if (l.isEmpty()) continue;
                Location at = ground(g.pad.x(), g.pad.z());
                at.setYaw(g.pad.yaw());
                if (fighters.values().stream().anyMatch(f -> f.present() && f.location().distanceSquared(at) < 9)) continue;
                g.vehicle = plugin.vehicles().deploy(l.get(random.nextInt(l.size())), at, g.side);
                if (g.vehicle != null) g.vehicle.kind = g.pad.kind();
                g.idle = now;
                continue;
            }
            Vehicle v = g.vehicle;
            boolean used = v.manned();
            if (used) g.idle = now;
            boolean away = v.location().distanceSquared(ground(g.pad.x(), g.pad.z())) > 20 * 20;
            if (away && now - g.idle > 1800) { plugin.vehicles().discard(v); continue; }       // 乗り捨てられた車両は片付ける
            if (!used && !away && v.side != g.side && now - g.idle > 600) v.side = g.side;                    // 奪われたまま放置された車両は元の軍へ戻す
            if (!used && v.needsAmmo() && !away) v.refill();
            // NPC の乗員: 拠点へ向かえる地上戦闘車両だけ
            if (used || away || now - g.idle < 300 || v.side != g.side || !v.def().ground() || v.arms().isEmpty() || !List.of("tank", "ifv", "light").contains(g.pad.kind())) continue;
            // 同じ車種の最後の1台は、プレイヤーのために残す
            if (garages.stream().noneMatch(o -> o != g && o.side == g.side && o.pad.kind().equals(g.pad.kind()) && o.vehicle != null && empty(o.vehicle) && o.vehicle.side == g.side && o.vehicle.location().distanceSquared(ground(o.pad.x(), o.pad.z())) < 20 * 20)) continue;
            crew(v, g.side, 70);
        }
    }

    /** 乗員に回してよい NPC か。救助中・近くに倒れた分隊の仲間がいる間は外し、プレイヤーのいる分隊から取るのは1人まで */
    private boolean spare(Bot b) {
        if (b.help != null) return false;
        boolean human = false, driver = false;
        for (Fighter f : fighters.values()) if (f.squad == b.squad) {
            if (f.down && f.location().distanceSquared(b.location()) < 40 * 40) return false;
            if (f instanceof Bot o) driver |= o.vehicle != null; else human = true;
        }
        return !human || !driver;
    }

    /** range 以内の NPC を乗せる。side が null ならどちらの軍でもよい */
    private void crew(Vehicle v, Side side, double range) {
        int max = plugin.getConfig().getInt("game.bot-vehicles", 8);
        fighters.values().stream().filter(f -> f instanceof Bot b && (side == null || b.side == side) && b.present() && b.vehicle == null && b.squad != null && b.squad.goal != null && spare(b)
                        && fighters.values().stream().filter(o -> o instanceof Bot c && c.side == b.side && c.vehicle != null && c.seat == 0).count() < max)
                .min(Comparator.comparingDouble(f -> f.location().distanceSquared(v.location()))).filter(f -> f.location().distanceSquared(v.location()) < range * range)
                .ifPresent(f -> ((Bot) f).board(v));
    }

    /** 銃座の空きに近くの NPC を座らせる。操縦手がいて、地上に止まっているか遅い車両だけ。人が銃座にいて操縦手がいなければ、NPC が運転を代わる */
    private void gunners() {
        int max = plugin.getConfig().getInt("game.bot-gunners", 6);
        for (Vehicle v : plugin.vehicles().active()) {
            if (v.world() != world || !v.stationed() || v.side == null || !v.alive() || v.airborne() || v.velocity().lengthSquared() > 0.09) continue;
            if (v.driver() == null && v.crew == null) {
                if (v.def().ground() && !v.riders().isEmpty()) crew(v, v.side, 40);
                continue;
            }
            long on = v.bots().stream().filter(b -> b.seat > 0).count(), all = fighters.values().stream().filter(f -> f instanceof Bot b && b.side == v.side && b.vehicle != null && b.seat > 0).count();
            int seat = v.post();
            if (seat < 0 || on >= (v.def().flies() ? 6 : 2) || all >= max) continue;
            fighters.values().stream().filter(f -> f instanceof Bot b && b.side == v.side && b.present() && b.vehicle == null && b.squad != null && spare(b)
                            && b.location().distanceSquared(v.location()) < 35 * 35)
                    .min(Comparator.comparingDouble(f -> f.location().distanceSquared(v.location()))).ifPresent(f -> ((Bot) f).man(v, seat));
        }
    }

    private List<String> motors(Side s, String kind) { return roster.of(s).motors(kind).stream().filter(plugin.defs().vehicles::containsKey).toList(); }
    private static boolean empty(Vehicle v) { return v.alive() && !v.manned(); }

    // ---- 拠点の置き場
    private static final int WILD = 1;          // 置き場の先頭は、自然に現れる車両のために空けておく
    private final Map<Flag, List<Location>> bays = new HashMap<>();

    /** 拠点ごとに、補給地点と車両の置き場を決める。乱数を使わないので、同じ地図ならいつも同じ場所になる */
    private void bays() {
        Location hq = base(map.blue());
        int[] main = nav.field(nav.cell(hq.getX(), hq.getZ()), true, 0);           // 車両で本拠地とつながっている場所
        List<CompletableFuture<int[]>> ways = flags.stream().map(g -> { int c = nav.reach(nav.cell(g.at.getX(), g.at.getZ()), main); return CompletableFuture.supplyAsync(() -> nav.field(c, true, 0)); }).toList();
        for (Flag g : flags) {
            int[] way = ways.get(flags.indexOf(g)).join();
            routes.put(g.key + flags.indexOf(g) + true + 0, way);
            List<Location> l = new ArrayList<>();
            for (double[] size : new double[][]{{12, 5}, {8, 4}}) for (int i = 0; i < 40 * 24 && l.size() < 8; i++) {
                double r = 6 + i / 24, a = i % 24 * Math.PI / 12;
                if (size[0] < 12 && l.size() > 5) break;
                Location at = spot(g.at.getX() + Math.cos(a) * r, g.at.getZ() + Math.sin(a) * r, size[0], size[1]);
                if (at == null || Math.abs(at.getY() - g.at.getY()) > 8 || way[nav.cell(at.getX(), at.getZ())] == Nav.FAR || l.stream().anyMatch(o -> o.distanceSquared(at) < 13 * 13)) continue;
                l.add(at);
            }
            g.supply = l.isEmpty() ? g.at : l.removeFirst();
            bays.put(g, l);
            depotMark(g.supply);
            if (l.size() < 4) plugin.getLogger().warning(Lang.t("log.match.few-bays", map.id(), g.key, l.size()));
        }
        for (MapDef.Base b : List.of(map.blue(), map.red())) depotMark(base(b));
    }

    /** 補給地点の目印。当たり判定は無い */
    private void depotMark(Location l) {
        block(l.clone().add(-1.1, 0, -0.5), Material.GREEN_TERRACOTTA, new Vector3f(1, 0.8f, 1));
        block(l.clone().add(0.1, 0, -0.5), Material.BARREL, new Vector3f(0.9f, 0.9f, 0.9f));
        block(l.clone().add(-0.6, 0.8, -0.4), Material.SPRUCE_PLANKS, new Vector3f(0.9f, 0.5f, 0.7f));
        Sign.spawn(plugin, l.clone().add(0, 2.4, 0), t -> {
            t.setBillboard(Display.Billboard.CENTER);
            t.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
            t.setBrightness(new Display.Brightness(15, 15));
            t.setViewRange(1.2f);
        }, () -> ChatColor.YELLOW + Lang.t("match.depot.title") + "\n" + ChatColor.WHITE + Lang.t("match.depot.desc"), null);
    }

    /** 空いている置き場。want 番目から順に探す。どこも使われていれば null */
    private Location bay(Flag f, int want, Defs.VehicleDef d) {
        List<Location> l = bays.getOrDefault(f, List.of());
        for (int i = 0; i < l.size(); i++) {
            int k = (want + i) % l.size();
            if (k < WILD && want >= WILD && l.size() > WILD) continue;
            Location at = l.get(k);
            if (plugin.vehicles().active().stream().noneMatch(v -> v.world() == world && v.distance(at.toVector()) < d.len() / 2 + 1)) return at.clone();
            if (want < WILD) return null;
        }
        return null;
    }

    /** 設定 game.depots.<地図> の「拠点: [車種 台数]」を読む。ブレークスルーでは front-depot をどの拠点にも置き、出撃地点になっている間だけ使える */
    private void depots() {
        if (mode == Mode.BREAKTHROUGH) {
            for (Flag f : flags) for (String e : plugin.getConfig().getStringList("game.front-depot")) depot(f, e);
            return;
        }
        for (Flag f : flags) for (String e : plugin.getConfig().contains("game.depots." + map.id()) || roster.depots() == null ? plugin.getConfig().getStringList("game.depots." + map.id() + "." + f.key) : roster.depots().getStringList(f.key)) depot(f, e);
    }

    private void depot(Flag f, String e) {
        String[] a = e.trim().split("\\s+");
        int n = 1;
        try { if (a.length > 1) n = Integer.parseInt(a[1]); } catch (NumberFormatException x) { n = 0; }
        if (!KINDS.contains(a[0]) || n < 1 || a[0].equals("jet")) { plugin.getLogger().warning(Lang.t("log.match.bad-pad", e)); return; }
        Depot d = new Depot();
        d.key = f.key + ":" + a[0];
        d.kind = a[0];
        d.flag = f;
        d.bay = WILD + depots.stream().filter(o -> o.flag == f).mapToInt(o -> o.max).sum();
        d.max = n;
        depots.add(d);
    }

    /** 壊れた分の補充を予約し、乗り捨てられた車両は片付けて枠を戻す */
    private void resupply(int now) {
        int wait = plugin.getConfig().getInt("game.vehicle-respawn", 45) * 20;
        for (Depot d : depots) for (Vehicle v : List.copyOf(d.out.keySet())) {
            if (v.removed()) { d.out.remove(v); d.next = now + wait; continue; }
            if (!empty(v)) { d.out.put(v, now); continue; }
            Location at = v.location();
            if (now - d.out.get(v) > 1800 && fighters.values().stream().noneMatch(f -> f instanceof Trooper && f.present() && f.location().distanceSquared(at) < 40 * 40)) { plugin.vehicles().discard(v); d.out.remove(v); }
        }
    }

    /** この人が乗って出撃できる車両の一覧。使えない物も理由を付けて返す */
    List<Ride> rides(Trooper t) {
        List<Ride> out = new ArrayList<>();
        int now = plugin.now(), wait = (rideAt.getOrDefault(t.id, 0) - now + 19) / 20;
        for (String kind : KINDS) {
            String common = limit(t.side, kind);
            if (common == null && wait > 0 && !kind.equals("light")) common = Lang.t("match.ride.wait", wait);
            int max = 0, left = 0, next = Integer.MAX_VALUE;
            Vehicle ready = null;
            for (Garage g : garages) {
                if (g.side != t.side || !g.pad.kind().equals(kind)) continue;
                max++;
                if (g.vehicle == null) next = Math.min(next, g.next);
                else if (empty(g.vehicle) && g.vehicle.side == t.side && g.vehicle.location().distanceSquared(ground(g.pad.x(), g.pad.z())) < 20 * 20) { left++; if (ready == null) ready = g.vehicle; }
            }
            if (max > 0) out.add(new Ride("base:" + kind, Lang.t("match.base"), kind, ready == null ? null : ready.def().id(), left, max,
                    ready == null ? next == Integer.MAX_VALUE ? Lang.t("match.ride.all-used") : Lang.t("match.ride.refill", Math.max(1, (next - now + 19) / 20)) : common, ready == null ? null : ready.location(), ready, null));
            for (Depot d : depots) {
                if (!d.kind.equals(kind) || d.flag.owner != t.side || mode == Mode.BREAKTHROUGH && !rear(t.side).contains(d.flag)) continue;
                List<String> l = motors(t.side, kind);
                if (l.isEmpty()) continue;
                if (d.type == null || !l.contains(d.type)) d.type = l.get(random.nextInt(l.size()));
                int free = d.max - d.out.size();
                String b = d.flag.contested() ? Lang.t("match.ride.contested") : free <= 0 ? Lang.t("match.ride.all-used") : now < d.next ? Lang.t("match.ride.refill", (d.next - now + 19) / 20) : common;
                out.add(new Ride(d.key, Lang.t("match.flag", d.flag.key, d.flag.name()), kind, d.type, Math.max(0, free), d.max, b, d.flag.at, null, d));
            }
        }
        return out;
    }

    /** 陣営全体で同時に動かせる数を超えているか */
    private String limit(Side s, String kind) {
        int max = plugin.getConfig().getInt("game.vehicle-limit." + kind, 0);
        if (max <= 0) return null;
        long n = plugin.vehicles().active().stream().filter(v -> v.side == s && kind.equals(v.kind) && v.world() == world && !empty(v)).count();
        return n >= max ? Lang.t("match.ride.limit", max) : null;
    }

    /** 出撃待ちなら乗った状態で出撃し、戦場にいるなら近くの置き場から受け取って乗る。失敗の理由を返す(成功は null) */
    String ride(Trooper t, String key) {
        Player p = t.player();
        Ride r = rides(t).stream().filter(x -> x.key().equals(key)).findFirst().orElse(null);
        if (p == null || r == null) return Lang.t("match.ride.gone");
        if (r.block() != null) return r.block();
        boolean fresh = !t.alive;
        if (fresh ? !ready(t) : phase != Phase.PLAYING || !t.present()) return Lang.t("match.ride.not-now");
        if (!fresh) {
            if (plugin.vehicles().riding(p) != null) return Lang.t("match.ride.leave-first");
            if (plugin.now() - t.hurtAt < 100) return Lang.t("match.ride.in-combat");
            if (p.getLocation().distanceSquared(r.at()) > 60 * 60) return Lang.t("match.ride.too-far", r.where());
        }
        Vehicle v = r.parked();
        if (v == null) {
            Depot d = (Depot) r.depot();
            Location at = bay(d.flag, d.bay, plugin.defs().vehicles.get(r.type()));
            if (at == null) return Lang.t("match.ride.blocked");
            v = plugin.vehicles().deploy(r.type(), at, t.side);
            if (v == null) return Lang.t("match.ride.failed");
            v.refit(game.loadouts().gear(p.getUniqueId(), r.type()));
            v.kind = r.kind();
            d.out.put(v, plugin.now());
            d.type = null;
        }
        Location seat = v.location();
        if (fresh ? !land(t, seat) : !p.teleport(seat)) return Lang.t("match.ride.no-teleport");
        if (!plugin.vehicles().enter(p, v)) p.teleport(scatter(new Spawn("ride", "", seat, null)));
        if (!r.kind().equals("light")) rideAt.put(t.id, plugin.now() + plugin.getConfig().getInt("game.vehicle-cooldown", 60) * 20);
        return null;
    }

    /** 本拠地の置き場にある車両は、最初に乗る人が選んだ装備に替える */
    void outfit(Player p, Vehicle v) {
        for (Garage g : garages) if (g.vehicle == v && g.side == plugin.game().side(p) && v.location().distanceSquared(ground(g.pad.x(), g.pad.z())) < 20 * 20) v.refit(game.loadouts().gear(p.getUniqueId(), v.def().id()));
    }

    /** (x,z) に置けるなら、車体が収まる向きを付けて返す */
    private Location spot(double x, double z, double len, double hei) {
        int k = nav.cell(x, z);
        if (!nav.wide(k)) return null;
        Location l = new Location(world, nav.x(k) + 0.5, nav.y(k), nav.z(k) + 0.5);
        for (int i = 0; i < 4; i++) {
            int dx = new int[]{1, 0, -1, 0}[i], dz = new int[]{0, 1, 0, -1}[i];
            boolean ok = true;
            for (int s = -1; ok && s <= 1; s += 2) for (int e = 1; ok && e <= len / 2; e++) { int n = nav.cell(l.getX() + dx * e * s, l.getZ() + dz * e * s); ok = nav.wide(n) && Math.abs(nav.y(n) - l.getY()) <= 1; }
            if (!ok) continue;
            for (int h = 2; ok && h < hei + 1; h++) ok = l.clone().add(0, h, 0).getBlock().isPassable();
            if (!ok) return null;
            l.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
            return l;
        }
        return null;
    }

    // ---- 自然に現れる車両
    private void wild(int now) {
        for (Wild w : List.copyOf(wild)) {
            Vehicle v = w.vehicle;
            if (v.removed()) { wild.remove(w); continue; }
            if (!empty(v)) { w.idle = now; continue; }
            if (v.side == null && now - w.idle > 400 && v.def().ground() && !v.arms().isEmpty()) crew(v, null, 30);
        }
        if (wildDone) return;               // 最初に各拠点へ置くだけで、壊れても補充しない
        wildDone = true;
        List<String> kinds = plugin.getConfig().getStringList("game.wild-vehicles.kinds").stream().filter(KINDS::contains).filter(k -> !k.equals("jet"))
                .filter(k -> Arrays.stream(Side.values()).anyMatch(x -> !motors(x, k).isEmpty())).toList();       // 編成に無い車種(大戦のヘリなど)は選ばない
        if (kinds.isEmpty()) return;
        int max = plugin.getConfig().getInt("game.wild-vehicles.max", 7);
        for (Flag f : flags) {
            if (wild.size() >= max) return;
            String kind = kinds.get(random.nextInt(kinds.size()));
            List<String> l = motors(Side.values()[random.nextInt(2)], kind);
            if (l.isEmpty()) continue;
            Defs.VehicleDef d = plugin.defs().vehicles.get(l.get(random.nextInt(l.size())));
            Location at = bay(f, 0, d);
            Vehicle v = at == null ? null : plugin.vehicles().deploy(d.id(), at, null);
            if (v == null) continue;
            v.kind = kind;
            Wild w = new Wild();
            w.vehicle = v;
            w.idle = now;
            wild.add(w);
        }
    }

    // ------------------------------------------------------------ 表示
    int timeLeft() { return Math.max(0, plugin.getConfig().getInt("game.time-limit", 60) * 60 - (plugin.now() - startedAt) / 20); }

    /** 右の情報欄。上から 戦力・残り時間と拠点・ミニマップ(下地の行に続く行へ印を重ねる)・分隊員。行数は変えない(クライアントは15行まで) */
    private void hud(Trooper t, int now) {
        Player p = t.player();
        if (p == null || !t.entered) return;
        if (!t.alive && p.getWorld() == world) compass(t, p, p.getLocation());      // 出撃待ちや仮死の間も、画面上部の拠点を更新する
        List<String> l = new ArrayList<>();
        int left = timeLeft();
        l.add(Side.BLUE.text() + ChatColor.WHITE + " " + (int) Math.ceil(tickets.get(Side.BLUE)) + "  " + Side.RED.text() + ChatColor.WHITE + " " + (mode == Mode.BREAKTHROUGH ? Lang.t("match.defending") : (int) Math.ceil(tickets.get(Side.RED))));
        StringBuilder k = new StringBuilder(ChatColor.GRAY + "" + left / 60 + ":" + String.format("%02d", left % 60) + " ");
        for (Flag g : flags) k.append(' ').append(g.contested() ? ChatColor.YELLOW : g.chat()).append(g.key);
        if (mode == Mode.BREAKTHROUGH) k.append(ChatColor.YELLOW).append(" ").append(Lang.t("match.sector", sector + 1, map.sectors().size()));
        l.add(k.toString());
        boolean out = t.alive || t.down;
        if (out && game.loadouts().near(t.id)) {
            Chart.Near n = new Chart.Near(map, p.getLocation());
            for (Flag g : flags) n.mark(g.at, Chart.FLAG + g.key.charAt(0) - 'A', g.contested() ? ChatColor.YELLOW : g.chat(), true);
            for (Fighter f : fighters.values()) if (f != t && f.side == t.side && f.squad != t.squad && (f.present() || f.down)) mark(n, f, Chart.FRIEND, t.side.chat);
            for (Fighter f : t.squad == null ? List.<Fighter>of() : t.squad.members) if (f != t && (f.present() || f.down)) mark(n, f, Chart.MATE, ChatColor.GREEN);
            n.mark(p.getLocation(), t.down ? Chart.DOWN : Chart.arrow(p.getLocation().getYaw()), ChatColor.WHITE, true);
            l.addAll(n.lines());
        } else {
        l.add(Chart.ground(map));
        StringBuilder m = new StringBuilder();
        for (Flag g : flags) m.append(Chart.mark(map, g.at, Chart.FLAG + g.key.charAt(0) - 'A', g.contested() ? ChatColor.YELLOW : g.chat()));
        for (Fighter f : fighters.values()) if (f != t && f.side == t.side && f.squad != t.squad && (f.present() || f.down)) mark(m, f, Chart.FRIEND, t.side.chat);
        for (Fighter f : t.squad == null ? List.<Fighter>of() : t.squad.members) if (f != t && (f.present() || f.down)) mark(m, f, Chart.MATE, ChatColor.GREEN);
        if (out) m.append(Chart.mark(map, p.getLocation(), t.down ? Chart.DOWN : Chart.arrow(p.getLocation().getYaw()), ChatColor.WHITE));
        l.add(m.toString());
        for (int i = 2; i < Chart.ROWS; i++) l.add("");
        }
        List<Fighter> mates = t.squad == null ? List.of() : t.squad.members.stream().filter(f -> f != t).sorted(Comparator.comparingInt(f -> f instanceof Bot ? 1 : 0)).toList();
        for (int i = 0; i < Squad.SIZE - 1; i++) l.add(i < mates.size() ? mates.get(i).label(true) : "");
        if (now % 100 < 5) t.hud = List.of();           // 取りこぼしに備え、ときどき全部送り直す
        if (t.hud.isEmpty()) Nms.sidebarTitle(p, "mw", title());
        Nms.sidebar(p, "mw", t.hud, l);
        t.hud = l;
    }

    private void mark(StringBuilder m, Fighter f, int kind, ChatColor c) {
        Location l = f.location();
        if (l != null && l.getWorld() == world) m.append(Chart.mark(map, l, f.down ? Chart.DOWN : kind, f.down ? ChatColor.RED : c));
    }

    private void mark(Chart.Near n, Fighter f, int kind, ChatColor c) {
        Location l = f.location();
        if (l != null && l.getWorld() == world) n.mark(l, f.down ? Chart.DOWN : kind, f.down ? ChatColor.RED : c, false);
    }

    private void display() {
        for (Flag g : flags) {
            g.label.refresh();
            Material m = g.owner == null ? Material.WHITE_WOOL : g.owner.wool;
            if (g.cloth.getBlock().getMaterial() != m) g.cloth.setBlock(m.createBlockData());
            if (!g.open) continue;
            Color c = g.owner == null ? Color.WHITE : g.owner.color;
            for (int i = 0; i < 40; i++) {              // 占領できる範囲の輪
                double a = Math.PI * 2 * i / 40;
                int x = (int) Math.floor(g.at.getX() + Math.cos(a) * g.radius), z = (int) Math.floor(g.at.getZ() + Math.sin(a) * g.radius), k = nav.cell(x, z);
                if (k >= 0) world.spawnParticle(Particle.DUST, x + 0.5, nav.y(k) + 0.3, z + 0.5, 1, 0, 0, 0, 0, new Particle.DustOptions(c, 1.6f));
            }
        }
    }

    void say(Side s, Supplier<String> text, String sound) {
        for (Trooper t : troopers()) {
            if (s != null && t.side != s || t.player() == null) continue;
            Lang.send(t.player(), text);
            if (sound != null) t.player().playSound(t.player(), sound, SoundCategory.MASTER, 0.8f, 1);
        }
    }

    private void announce(Supplier<String> title, Supplier<String> sub, String sound) {
        for (Trooper t : troopers()) if (t.player() != null) {
            Lang.as(t.player(), () -> t.player().sendTitle(title.get(), sub.get(), 5, 60, 15));
            t.player().playSound(t.player(), sound, SoundCategory.MASTER, 0.8f, 1);
        }
    }

    /** 実体と読み込み保持を片付ける。プレイヤーは先に外しておくこと */
    void dispose() {
        phase = Phase.ENDED;
        film.clear();
        if (result != null) result.clear();
        tags.clear();
        for (Fighter f : List.copyOf(fighters.values())) { rescue.drop(f); if (f instanceof Bot b) b.remove(); }
        fighters.clear();
        for (Vehicle v : plugin.vehicles().all()) if (v.side != null || v.world() == world) plugin.vehicles().discard(v);
        plugin.dogs().clearWorld(world);
        for (Flag g : flags) { g.pole.remove(); g.cloth.remove(); }
        Sign.clear(world);
        world.removePluginChunkTickets(plugin);
    }
}
