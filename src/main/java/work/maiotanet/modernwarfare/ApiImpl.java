package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import work.maiotanet.modernwarfare.api.ContentRegistry;
import work.maiotanet.modernwarfare.api.ModernWarfareApi;
import work.maiotanet.modernwarfare.api.MwFighter;
import work.maiotanet.modernwarfare.api.MwFlag;
import work.maiotanet.modernwarfare.api.MwItem;
import work.maiotanet.modernwarfare.api.MwMap;
import work.maiotanet.modernwarfare.api.MwMatch;
import work.maiotanet.modernwarfare.api.MwMode;
import work.maiotanet.modernwarfare.api.MwTeam;
import work.maiotanet.modernwarfare.api.MwVehicle;
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.Maps;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/** 公開 API の実装。中の型は見せず、薄い包みを返す */
final class ApiImpl implements ModernWarfareApi, Listener {
    private final ModernWarfarePlugin plugin;

    ApiImpl(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    static <E extends Event> E call(E e) {
        Bukkit.getPluginManager().callEvent(e);
        return e;
    }

    private static final java.util.ArrayDeque<Event> waiting = new java.util.ArrayDeque<>();
    private static boolean booked;

    /** 起きたことの知らせ。受け取った側が試合や車両を片付けても途中の処理が壊れないよう、次の tick に起きた順で届ける */
    static void later(Event e) {
        waiting.add(e);
        book();
    }

    private static void book() {
        ModernWarfarePlugin p = org.bukkit.plugin.java.JavaPlugin.getPlugin(ModernWarfarePlugin.class);
        if (booked || waiting.isEmpty() || !p.isEnabled()) return;       // 停止中の分は onDisable の最後に届ける
        booked = true;
        Bukkit.getScheduler().runTask(p, () -> { booked = false; deliver(); book(); });
    }

    /** いま待っている分だけを届ける(届けている間に増えた分は次の tick) */
    static void deliver() {
        for (int n = waiting.size(); n > 0; n--) call(waiting.poll());
    }

    static MwTeam team(Side s) { return s == null ? null : s == Side.BLUE ? MwTeam.BLUE : MwTeam.RED; }
    private static Side side(MwTeam t) { return t == null ? null : t == MwTeam.BLUE ? Side.BLUE : Side.RED; }
    private static MwMap map(MapDef d) { return Lang.server(() -> new MwMap(d.id(), Lang.map(d), Lang.desc(d))); }

    private static void main() { if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("ModernWarfareApi must be used on the main thread"); }

    // ------------------------------------------------------------ 包み
    record FighterView(Fighter f) implements MwFighter {
        @Override public UUID id() { return f.id; }
        @Override public String name() { return f instanceof Bot ? f.name.substring(Bot.AI.length()) : f.name; }       // 印は付けない。bot() で分かる
        @Override public MwTeam team() { return ApiImpl.team(f.side); }
        @Override public boolean bot() { return f instanceof Bot; }
        @Override public boolean alive() { return f.alive; }
        @Override public boolean downed() { return f.down; }
        @Override public int kills() { return f.kills; }
        @Override public int deaths() { return f.deaths; }
        @Override public int captures() { return f.captures; }
        @Override public int score() { return f.score; }
        @Override public Optional<String> squad() { return Optional.ofNullable(f.squad).map(q -> Lang.server(q::name)); }
        @Override public Optional<LivingEntity> entity() { return Optional.ofNullable(f.entity()); }
    }

    record FlagView(Flag g) implements MwFlag {
        @Override public String key() { return g.key; }
        @Override public String name() { return Lang.server(g::name); }
        @Override public Location location() { return g.at.clone(); }
        @Override public int radius() { return g.radius; }
        @Override public Optional<MwTeam> owner() { return Optional.ofNullable(ApiImpl.team(g.owner)); }
        @Override public double progress() { return g.progress; }
        @Override public boolean open() { return g.open; }
    }

    record MatchView(Match m) implements MwMatch {
        @Override public MwMap map() { return ApiImpl.map(m.map); }
        @Override public MwMode mode() { return MwMode.valueOf(m.mode.name()); }
        @Override public Phase phase() { return Phase.valueOf(m.phase.name()); }
        @Override public World world() { return m.world; }
        @Override public int teamSize() { return m.perSide; }
        @Override public double tickets(MwTeam t) { return m.tickets.getOrDefault(side(t), 0.0); }
        @Override public int secondsLeft() { return m.phase == Match.Phase.LOADING ? m.plugin.getConfig().getInt("game.time-limit", 60) * 60 : m.phase == Match.Phase.ENDED ? 0 : m.timeLeft(); }
        @Override public List<MwFlag> flags() { return m.flags.stream().<MwFlag>map(FlagView::new).toList(); }
        @Override public List<MwFighter> fighters() { return m.fighters.values().stream().distinct().<MwFighter>map(FighterView::new).toList(); }
        @Override public Optional<MwFighter> fighter(UUID id) { return Optional.ofNullable(m.fighter(id)).map(FighterView::new); }
        @Override public Optional<MwTeam> winner() { return Optional.ofNullable(ApiImpl.team(m.winner)); }
    }

    record VehicleView(ModernWarfarePlugin plugin, Vehicle v) implements MwVehicle {
        @Override public UUID id() { return v.id(); }
        @Override public String type() { return v.def().id(); }
        @Override public String name() { return Lang.server(v.def()::name); }
        @Override public Location location() { return v.location(); }
        @Override public double health() { return Math.max(0, v.health()); }
        @Override public double maxHealth() { return v.def().health(); }
        @Override public boolean valid() { return !v.removed(); }
        @Override public Optional<UUID> owner() { return Optional.ofNullable(v.owner()); }
        @Override public Optional<MwTeam> team() { return Optional.ofNullable(ApiImpl.team(v.side)); }
        @Override public List<Player> riders() { return List.copyOf(v.riders()); }
        @Override public void repair(double amount) { main(); if (valid() && amount > 0) v.repair(amount); }
        @Override public void refill() { main(); if (valid()) v.refill(); }
        @Override public void damage(double amount, Entity source) { main(); if (valid() && amount > 0) v.damage(amount, source, v.center()); }
        @Override public void remove() { main(); if (valid()) plugin.vehicles().discard(v); }
    }

    MwVehicle view(Vehicle v) { return new VehicleView(plugin, v); }

    // ------------------------------------------------------------ アイテムと車両
    private static MwItem view(Defs.ItemDef d) { return Lang.server(() -> new MwItem(d.id(), d.name(), d.desc(), d.type(), d.category())); }

    @Override public Collection<MwItem> items() { return plugin.defs().items.values().stream().map(ApiImpl::view).toList(); }
    @Override public Optional<MwItem> item(String id) { return Optional.ofNullable(plugin.defs().items.get(id)).map(ApiImpl::view); }
    @Override public Optional<MwItem> item(ItemStack st) { return Optional.ofNullable(plugin.items().def(st)).map(ApiImpl::view); }

    @Override public ItemStack createItem(String id) {
        ItemStack st = Lang.server(() -> plugin.items().create(id));
        if (st == null) throw new IllegalArgumentException("unknown item: " + id);
        return st;
    }

    @Override public Collection<String> vehicleTypes() { return plugin.defs().vehicles.values().stream().filter(d -> d.drive() != Defs.Drive.DOG).map(Defs.VehicleDef::id).toList(); }

    @Override public MwVehicle spawnVehicle(String type, Location at, UUID owner) {
        main();
        if (at == null || at.getWorld() == null) throw new IllegalArgumentException("location has no world");
        Vehicle v = plugin.vehicles().create(type, at.clone(), owner, null);
        if (v == null) throw new IllegalArgumentException("unknown vehicle: " + type);
        return view(v);
    }

    @Override public List<MwVehicle> vehicles() {
        List<MwVehicle> l = new java.util.ArrayList<>();
        for (Vehicle v : plugin.vehicles().all()) l.add(view(v));
        return List.copyOf(l);
    }

    @Override public Optional<MwVehicle> vehicle(Entity e) {
        Vehicle v = plugin.vehicles().byEntity(e);
        return Optional.ofNullable(v != null ? v : plugin.vehicles().riding(e)).map(this::view);
    }

    // ------------------------------------------------------------ 対戦
    @Override public Optional<MwMatch> match() { return Optional.ofNullable(plugin.game().match()).map(MatchView::new); }
    @Override public List<MwMap> maps() { return Maps.all().stream().map(ApiImpl::map).toList(); }

    @Override public boolean startMatch(Player host, String mapId, MwMode mode, int size) {
        main();
        MapDef d = Maps.get(mapId);
        if (d == null) throw new IllegalArgumentException("unknown map: " + mapId);
        if (size < 4 || size > 64) throw new IllegalArgumentException("teamSize must be 4 to 64");
        Match before = plugin.game().match();
        plugin.game().start(host, d, Match.Mode.valueOf(mode.name()), size);
        return plugin.game().match() != null && plugin.game().match() != before;
    }

    @Override public boolean joinMatch(Player p, MwTeam t) {
        main();
        plugin.game().join(p, side(t));
        return plugin.game().fighter(p) != null;
    }

    @Override public boolean leaveMatch(Player p) { main(); return plugin.game().leave(p); }

    @Override public boolean stopMatch() {
        main();
        if (plugin.game().match() == null) return false;
        plugin.game().close();
        return true;
    }

    // ------------------------------------------------------------ 登録
    @Override public void register(Plugin owner, Consumer<ContentRegistry> c) { main(); plugin.content().register(owner, c); }
    @Override public void unregister(Plugin owner) { main(); plugin.content().unregister(owner); }
    @Override public String language() { return Lang.code(); }
    @Override public String language(Player p) { main(); return Lang.of(p); }
    @Override public String translate(String key, Object... a) { return Lang.server(() -> Lang.t(key, a)); }

    @EventHandler
    public void onDisable(PluginDisableEvent e) { if (e.getPlugin() != plugin) plugin.content().unregister(e.getPlugin()); }
}
