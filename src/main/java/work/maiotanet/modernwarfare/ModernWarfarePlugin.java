package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

public final class ModernWarfarePlugin extends JavaPlugin {
    private Defs defs;
    private Content content;
    private ApiImpl api;
    private Items items;
    private Ballistics ballistics;
    private Guns guns;
    private Throwables throwables;
    private Vehicles vehicles;
    private RobotDogs dogs;
    private PackServer packServer;
    private Gunsmith gunsmith;
    private Upgrade upgrade;
    private Game game;
    private Stance stance;
    private Languages languages;
    private NewYear newYear;
    NewYear newYear() { return newYear; }
    Languages languages() { return languages; }
    Stance stance() { return stance; }
    private int tick;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        content = new Content(this);
        Lang.load(this);
        modernize();
        upgrade = new Upgrade(this);
        defs = new Defs(this);
        items = new Items(this);
        ballistics = new Ballistics(this);
        guns = new Guns(this);
        throwables = new Throwables(this);
        vehicles = new Vehicles(this);
        dogs = new RobotDogs(this);
        packServer = new PackServer(this);
        gunsmith = new Gunsmith(this);
        stance = new Stance(this);
        game = new Game(this);
        newYear = new NewYear(this);
        api = new ApiImpl(this);
        languages = new Languages(this);
        Lang.listen(this, languages);      // 入った人の言語を最初に決め直す
        for (Listener l : new Listener[]{items, ballistics, guns, throwables, vehicles, vehicles.remote(), dogs, packServer, gunsmith, stance, game, newYear, upgrade, api}) {
            Lang.listen(this, l);
        }
        Armory armory = new Armory(this);
        Lang.listen(this, armory);
        getCommand("mw").setExecutor(armory);
        getCommand("mw").setTabCompleter(armory);
        game.lobby().start();
        vehicles.load();
        dogs.adoptLoaded();
        throwables.adoptLoaded();
        packServer.start();
        getServer().getServicesManager().register(work.maiotanet.modernwarfare.api.ModernWarfareApi.class, api, this, org.bukkit.plugin.ServicePriority.Normal);
        upgrade.start();
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            tick++;
            step("items", items::tick);
            step("stance", stance::tick);
            step("guns", guns::tick);
            step("game", game::tick);
            step("vehicles", vehicles::tick);
            step("dogs", dogs::tick);
            step("throwables", throwables::tick);
            step("ballistics", ballistics::tick);
            step("new-year", newYear::tick);
        }, 1, 1);
        getLogger().info(Lang.t("log.core.loaded", defs.weapons.size(), defs.vehicles.size(), defs.items.size()));
    }

    /** 64対64にする前の設定ファイルで、値が当時の初期値のままなら、新しい初期値で動かす(ファイルは書き換えない) */
    private void modernize() {
        var c = getConfig();
        // 1.4.0 までの配分(NPC が段差やくぼみで詰まる前提だった)のままなら、新しい配分で動かす。1つでも変えてあれば触らない
        java.util.Map<String, Double> before = java.util.Map.of("bot-damage", 0.55, "breakthrough-capture-speed", 0.15, "breakthrough-tickets", 600.0, "sector-bonus", 200.0);
        if (before.entrySet().stream().allMatch(e -> c.contains("game." + e.getKey(), true) && c.getDouble("game." + e.getKey()) == e.getValue())) {
            before.keySet().forEach(n -> c.set("game." + n, c.getDefaults().get("game." + n)));
            getLogger().info(Lang.t("log.core.old-balance"));
        }
        if (c.contains("game.conquest-drain", true)) return;
        java.util.Map<String, Object> old = java.util.Map.of("time-limit", 25, "conquest-tickets", 250, "breakthrough-tickets", 120, "team-size", 12, "bot-vehicles", 2,
                "vehicle-limit.tank", 3, "vehicle-limit.ifv", 3, "vehicle-limit.heli", 2, "vehicle-limit.jet", 1, "wild-vehicles.max", 4);
        old.forEach((k, v) -> { if (v.equals(c.get("game." + k))) c.set("game." + k, c.getDefaults().get("game." + k)); });
        getLogger().info(Lang.t("log.core.old-config", c.getInt("game.team-size"), c.getInt("game.time-limit")));
    }

    private int complained = -1200;

    /** 1つの機能の失敗で、ほかの機能まで止めない。記録は1分に1回まで */
    private void step(String name, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            if (tick - complained < 1200) return;
            complained = tick;
            getLogger().log(java.util.logging.Level.SEVERE, Lang.t("log.core.step-failed", Lang.t("log.core.step." + name)), e);
        }
    }

    @Override
    public void onDisable() {
        if (packServer != null) packServer.stop();
        if (newYear != null) close(newYear::shutdown);
        if (game != null) close(game::shutdown);
        if (stance != null) close(stance::shutdown);
        if (guns != null) close(guns::shutdown);
        if (vehicles != null) close(vehicles::shutdown);
        if (dogs != null) close(dogs::shutdown);
        if (throwables != null) close(throwables::shutdown);
        if (ballistics != null) close(ballistics::shutdown);
        close(ApiImpl::deliver);
    }

    /** 1つが失敗しても、残りの保存と片付けは続ける */
    private void close(Runnable r) {
        try { r.run(); } catch (RuntimeException e) { getLogger().log(java.util.logging.Level.SEVERE, Lang.t("log.core.shutdown-failed"), e); }
    }

    /** 性能データを読み直す。設置済みの車両は次に設置したものから新しい値になる */
    public void reloadAll() {
        reloadConfig();
        modernize();
        refresh();
        newYear.load();
    }

    /** 訳と性能データを組み直す */
    void refresh() {
        Lang.load(this);
        defs.load();
        guns.resetAll();
        if (languages != null) languages.refreshAll();
    }

    public NamespacedKey key(String s) { return new NamespacedKey(this, s); }
    public int now() { return tick; }
    public Defs defs() { return defs; }
    Content content() { return content; }
    ApiImpl api() { return api; }
    public Items items() { return items; }
    public Ballistics ballistics() { return ballistics; }
    public Guns guns() { return guns; }
    public Throwables throwables() { return throwables; }
    public Vehicles vehicles() { return vehicles; }
    public RobotDogs dogs() { return dogs; }
    public Game game() { return game; }
    Upgrade upgrade() { return upgrade; }
    public Gunsmith gunsmith() { return gunsmith; }
    public PackServer packServer() { return packServer; }
}
