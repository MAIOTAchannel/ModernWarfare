package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 1台の車両・固定兵器・無人機。
 * 見えない ArmorStand(root)を速度で動かし、表示パーツと搭乗者をその乗客にする。
 * 乗客の高さは root の SCALE 属性で決まり、表示は変形でその分を差し引く。
 * 表示の変形空間は 前=+Z 右=-X(ItemDisplay がモデルを Y 軸 180 度回して描くため)。
 */
public final class Vehicle {
    static final class Arm {
        final Defs.Weapon w;
        int mag, reserve, reloadEnd = -1, muzzle;
        double next;

        Arm(Defs.Weapon w) {
            this.w = w;
            refill();
        }

        void refill() {
            mag = w.mag();
            reserve = Math.max(0, w.total() - mag);
            reloadEnd = -1;
        }
    }

    private static final class Pose {
        Vector3f pos;
        Quaternionf rot;
    }

    private final ModernWarfarePlugin plugin;
    private Defs.VehicleDef def;         // 装備を替えると入れ替わる
    private final UUID id, owner;
    private Location home;             // 実体が無い間の位置
    private ArmorStand root;
    private Interaction box;
    private final Map<String, ItemDisplay> displays = new HashMap<>();
    private final Map<String, Pose> poses = new HashMap<>();
    private final List<UUID> riders = new ArrayList<>();
    private final List<Arm> arms = new ArrayList<>();
    private final Lock lock = new Lock();
    private int selected, holdUntil = -1, warned = -100, flareUntil = -1, hurtAt = -200, apsAt;
    private int smokeUntil = -1;
    private double health;
    private boolean sight;
    private float yaw, pitch, roll, turretYaw, gunPitch;     // turretYaw は車体からの相対(度)
    private double speed, throttle, rotor, rotorSpeed;
    private Vector vel = new Vector();
    private boolean removed, airborne;
    private int nextEngine;
    private LivingEntity autoTarget;
    // 対戦: 所属と NPC の操縦
    Side side;
    String kind;                // 対戦での車種(tank, ifv など)
    boolean target;             // 射撃場の標的。乗れない
    Bot crew;
    private double botWant, botSteer, aimLeft = 180;
    private Vector botAim;
    private boolean botFire;

    Vehicle(ModernWarfarePlugin plugin, Defs.VehicleDef def, UUID id, UUID owner, Location at, double health) {
        this.plugin = plugin;
        this.def = def;
        this.id = id;
        this.owner = owner;
        this.home = at.clone();
        this.yaw = at.getYaw();
        this.health = health;
        for (Defs.Weapon w : def.weapons()) arms.add(new Arm(w));
        if (def.elevate() > 0) gunPitch = (float) -def.elevate();
    }

    // ------------------------------------------------------------ 実体
    void spawn() {
        World w = home.getWorld();
        Location l = home.clone();
        l.setYaw(0);
        l.setPitch(0);
        double seat = Math.max(0.13, seatHeight());
        root = w.spawn(l, ArmorStand.class, a -> {
            a.setPersistent(false);
            a.setInvisible(true);
            a.setInvulnerable(true);
            a.setSilent(true);
            a.setBasePlate(false);
            a.setCollidable(false);
            a.setCanPickupItems(false);
            a.getAttribute(Attribute.SCALE).setBaseValue(Math.max(0.0625, Math.min(16, seat / 1.975)));
            // F5 の視点を車体の大きさに合わせて離す(クライアントは 属性×台座の大きさ を使う)
            a.getAttribute(Attribute.CAMERA_DISTANCE).setBaseValue(Math.min(32, Math.max(5, Math.min(24, def.len() * 1.15 + 2)) / a.getAttribute(Attribute.SCALE).getBaseValue()));
            a.getAttribute(Attribute.STEP_HEIGHT).setBaseValue(def.ground() ? climb() : 0.6);
            a.addScoreboardTag("modernwarfare");
        });
        for (Defs.Part p : def.model().parts()) {
            ItemDisplay d = w.spawn(l, ItemDisplay.class, x -> {
                x.setPersistent(false);
                x.setItemStack(plugin.ballistics().modelItem(p.model()));
                x.setViewRange((float) Math.max(1, Math.min(8, def.len())));
                x.setInterpolationDuration(2);
                x.setShadowRadius(0);
                x.addScoreboardTag("modernwarfare");
            });
            displays.put(p.name(), d);
            root.addPassenger(d);
        }
        box = w.spawn(l, Interaction.class, i -> {
            i.setPersistent(false);
            i.setInteractionWidth((float) Math.max(0.7, Math.min(def.len(), def.wid() * 1.6)));
            i.setInteractionHeight((float) Math.max(0.6, def.hei()));
            i.setResponsive(true);
            i.addScoreboardTag("modernwarfare");
        });
        vel.zero();
        speed = 0;
        render();
    }

    private double seatHeight() { return def.model().seat() > 0 ? def.model().seat() : def.hei() * 0.6; }

    boolean spawned() { return root != null && root.isValid(); }

    /** 実体だけを消して位置を覚える(チャンクの読み込み解除・サーバー停止時) */
    void despawn() {
        if (root != null) {
            home = location();
            ejectAll();
            root.remove();
        }
        displays.values().forEach(Entity::remove);
        displays.clear();
        if (box != null) box.remove();
        root = null;
        box = null;
    }

    void remove() {
        removed = true;
        despawn();
    }

    void ejectAll() { for (Player p : riders()) p.leaveVehicle(); riders.clear(); }

    boolean owns(Entity e) { return e != null && (e.equals(root) || e.equals(box) || displays.containsValue(e)); }
    boolean alive() { return !removed && health > 0 && spawned(); }
    boolean removed() { return removed; }
    Defs.VehicleDef def() { return def; }
    UUID id() { return id; }
    UUID owner() { return owner; }
    double health() { return health; }
    World world() { return root != null ? root.getWorld() : home.getWorld(); }
    boolean airborne() { return airborne; }
    Vector velocity() { return vel.clone(); }
    ArmorStand root() { return root; }
    Map<String, ItemDisplay> displays() { return displays; }
    List<Arm> arms() { return arms; }
    int selected() { return selected; }
    float yaw() { return yaw; }
    float gunPitch() { return gunPitch; }
    float turretYaw() { return turretYaw; }

    Location location() {
        Location l = root != null ? root.getLocation() : home.clone();
        l.setYaw(yaw);
        l.setPitch(0);
        return l;
    }

    Vector center() { return location().toVector().add(new Vector(0, def.hei() / 2, 0)); }

    // ------------------------------------------------------------ 搭乗
    List<Player> riders() {
        List<Player> out = new ArrayList<>();
        for (UUID u : riders) { Player p = Bukkit.getPlayer(u); if (p != null) out.add(p); }
        return out;
    }

    Player driver() { return riders.isEmpty() ? null : Bukkit.getPlayer(riders.getFirst()); }
    boolean full() { return riders.size() >= def.seats(); }

    boolean mount(Player p) {
        if (!spawned() || full() || p.isInsideVehicle()) return false;
        if (!root.addPassenger(p)) return false;
        riders.add(p.getUniqueId());
        if (box != null) p.hideEntity(plugin, box);      // 席が乗り込み判定の内側にあると、常に自分の機体を指して長押しが届かない
        refreshVisibility();
        return true;
    }

    /** 照準器を覗いているか(運転者だけ) */
    boolean sight() { return sight; }

    /** 照準器を覗く。視界を遮らないよう、覗いている本人にだけ自分の車体を隠す */
    void sight(Player p, boolean on) {
        if (on == sight || on && (arms.isEmpty() || def.drive() == Defs.Drive.AUTO)) return;
        sight = on;
        double zoom = def.drive() == Defs.Drive.PLANE ? 0.5 : def.flies() ? 0.75 : 0.92;
        plugin.guns().zoom(p, on ? zoom : 0);
        for (ItemDisplay d : displays.values()) if (d.isValid()) { if (on) p.hideEntity(plugin, d); else p.showEntity(plugin, d); }
        if (!on) { p.resetTitle(); return; }
        p.playSound(p, "modernwarfare:gun.aim", SoundCategory.PLAYERS, 0.8f, 0.8f);
        plugin.guns().overlay(p, def.flies() ? Guns.POD : Guns.GUNNER, true);
    }

    /** 視線の先までの距離。何も無ければ -1 */
    private int range(Player p) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        RayTraceResult r = eye.getWorld().rayTraceBlocks(eye, dir, 400, FluidCollisionMode.NEVER, true);
        double best = r == null ? 400 : r.getHitPosition().distance(eye.toVector());
        for (Vehicle v : plugin.vehicles().active()) {
            if (v == this || v.world() != eye.getWorld()) continue;
            double d = v.intersect(eye.toVector(), dir, best);
            if (d >= 0 && d < best) best = d;
        }
        return best >= 400 ? -1 : (int) Math.round(best);
    }

    void unmounted(Player p) {
        if (sight && !riders.isEmpty() && riders.getFirst().equals(p.getUniqueId())) sight(p, false);
        riders.remove(p.getUniqueId());
        if (box != null) p.showEntity(plugin, box);
        plugin.vehicles().setHidden(p, false);
        refreshVisibility();
        holdUntil = -1;
    }

    /** 乗客は全員同じ点に座るため、運転者以外は車内にいるものとして隠す。屋根のある車両では運転者も外から見えない */
    private void refreshVisibility() {
        for (int i = 0; i < riders.size(); i++) {
            Player p = Bukkit.getPlayer(riders.get(i));
            if (p != null) plugin.vehicles().setHidden(p, i > 0 || def.remote() || def.enclosed());
        }
    }

    // ------------------------------------------------------------ 操作
    void press(int ticks) { holdUntil = Math.max(holdUntil, plugin.now() + ticks); }

    void click() {
        if (arms.isEmpty()) return;
        press(arms.get(selected).w.rpm() >= 200 ? 6 : 1);
    }

    void cycle(Player p) {
        if (arms.size() < 2) return;
        selected = (selected + 1) % arms.size();
        lock.clear();
        holdUntil = -1;         // 撃ちながら切り替えたとき、次の武器(爆弾など)が勝手に出ないようにする
        p.playSound(p, "modernwarfare:vehicle.switch", SoundCategory.PLAYERS, 0.8f, 1);
    }

    void refill() { arms.forEach(Arm::refill); }
    String ammo() { return String.join(",", arms.stream().map(a -> a.w.id() + ":" + a.mag + "+" + a.reserve).toList()); }

    /** 装備を替える。耐久の割合と、同じ武器の残弾は引き継ぐ */
    void refit(String gear) {
        Defs.VehicleDef d = plugin.defs().vehicle(def.id(), gear);
        if (d == null || removed || d.gear().equals(def.gear())) return;
        Player p = driver();
        if (sight && p != null) sight(p, false);
        String left = ammo();
        health = d.health() * Math.min(1, health / def.health());
        def = d;
        arms.clear();
        for (Defs.Weapon w : def.weapons()) arms.add(new Arm(w));
        loadAmmo(left);
        selected = 0;
        holdUntil = -1;
        lock.clear();
    }

    void loadAmmo(String s) {
        if (s == null || s.isEmpty()) return;
        String[] am = s.split(",");
        for (int i = 0; i < am.length && (i < arms.size() || am[i].indexOf(':') > 0); i++) {
            int c = am[i].indexOf(':');                 // 以前の記録には武器の ID が無く、並び順で対応する
            String id = c < 0 ? null : am[i].substring(0, c);
            Arm to = id == null ? arms.get(i) : arms.stream().filter(x -> x.w.id().equals(id)).findFirst().orElse(null);
            String[] a = am[i].substring(c + 1).split("\\+");
            if (to == null || a.length != 2) continue;
            to.mag = Math.min(to.w.mag(), Integer.parseInt(a[0]));
            to.reserve = Math.min(Math.max(0, to.w.total() - to.w.mag()), Integer.parseInt(a[1]));
        }
    }
    boolean needsAmmo() { return arms.stream().anyMatch(a -> a.mag + a.reserve < Math.max(a.w.total(), a.w.mag())); }

    boolean repair(double hp) {
        if (health >= def.health()) return false;
        health = Math.min(def.health(), health + hp);
        return true;
    }

    // ------------------------------------------------------------ 毎 tick
    void tick() {
        if (root.getLocation().getY() < world().getMinHeight() - 64) { plugin.vehicles().discard(this); return; }     // 奈落
        Player d = driver();
        Input in = d == null ? null : d.getCurrentInput();
        switch (def.drive()) {
            case TRACKED, WHEELED -> {
                if (d == null && crew != null) driveGround(botWant * def.speed(), botSteer);
                else driveGround(in == null ? 0 : in.isForward() ? def.speed() : in.isBackward() ? -def.speed() * 0.5 : 0, in == null ? 0 : (in.isRight() ? 1 : 0) - (in.isLeft() ? 1 : 0));
            }
            case HELI, QUAD -> driveHeli(d, in);
            case PLANE -> drivePlane(d, in);
            default -> driveFixed();
        }
        if (removed) return;
        shove(d);
        aim(d);
        if (def.aps() > 0 && plugin.now() >= apsAt) protect();
        if (def.regen() > 0 && plugin.now() % 20 == 0 && plugin.now() - hurtAt > 100) repair(def.regen());
        if (d != null && in != null && in.isJump() && !(def.drive() == Defs.Drive.HELI || def.drive() == Defs.Drive.QUAD)) press(1);
        weapons(d);
        if (removed) return;
        render();
        if (box != null && box.isValid()) {
            Location l = root.getLocation();
            if (box.getLocation().distanceSquared(l) > 1e-4) box.teleport(l);
        }
        effects();
        if (plugin.now() % 20 == 0) for (Player p : riders()) plugin.vehicles().strip(p);
        if (d != null) Lang.as(d, () -> hud(d));
        if (sight && d != null) plugin.guns().overlay(d, def.flies() ? Guns.POD : Guns.GUNNER, false);
    }

    private Vector forward() {
        double y = Math.toRadians(yaw);
        return new Vector(-Math.sin(y), 0, Math.cos(y));
    }

    private static Vector right(Vector f) { return new Vector(-f.getZ(), 0, f.getX()); }

    private void move(Vector v) {
        vel = v;
        double m = v.length();
        root.setVelocity(m > 3.9 ? v.clone().multiply(3.9 / m) : v);
    }

    private void driveFixed() {
        // 設置型は落下だけ許す
        Vector v = root.getVelocity();
        if (Math.abs(v.getX()) + Math.abs(v.getZ()) > 1e-3) root.setVelocity(new Vector(0, Math.min(0, v.getY()), 0));
        vel = new Vector();
    }

    /** NPC の操作。want は最高速度に対する割合、aim は狙う位置(null なら前を向く) */
    void order(double want, double steer, Vector aim, boolean fire, int arm) {
        botWant = want;
        botSteer = steer;
        botAim = aim;
        botFire = fire;
        if (arm < arms.size()) selected = arm;
    }

    /** 歩兵に使う武器: 連射の速いもの */
    int antiInfantry() {
        int best = 0;
        for (int i = 1; i < arms.size(); i++) if (arms.get(i).w.rpm() > arms.get(best).w.rpm() && arms.get(i).w.homing() == Defs.Homing.NONE && !arms.get(i).w.flare()) best = i;
        return best;
    }

    Location muzzle() { return gunOrigin().toLocation(world()); }

    private final java.util.Map<UUID, Integer> struck = new java.util.HashMap<>();

    /** 車体に重なった人を外へ押し出す。動いている車両なら、速さに応じて傷つける(味方は押すだけ) */
    private void shove(Player d) {
        int now = plugin.now();
        double s = vel.dot(forward());
        boolean moving = Math.abs(s) > 0.12;
        if (airborne || def.len() < 1.8 || !moving && now % 2 != 0) return;
        double r = Math.hypot(def.len(), def.wid()) / 2 + 1, hx = def.wid() / 2 + 0.3, hz = def.len() / 2 + 0.3;
        Entity by = d != null ? d : crew != null ? crew.entity() : null;
        for (Entity e : world().getNearbyEntities(root.getLocation(), r, def.hei() + 1, r, x -> x instanceof LivingEntity && !(x instanceof ArmorStand))) {
            LivingEntity le = (LivingEntity) e;
            if (le.isDead() || le.isInsideVehicle() || le.getScoreboardTags().contains("mw_corpse") || le instanceof Player p && (p.getGameMode() == org.bukkit.GameMode.SPECTATOR || p.isFlying())) continue;
            Fighter f = plugin.game().fighter(le);
            if (f instanceof Bot b && b.vehicle != null) continue;
            double[] o = local(le.getLocation().toVector());
            double px = hx - Math.abs(o[0]), pz = hz - Math.abs(o[2]);
            if (px <= 0 || pz <= 0 || o[1] > def.hei() * 0.7 || o[1] < -1.5) continue;             // 上に立っている人は動かさない
            boolean front = moving && o[2] * s > 0;
            Vector out = right(forward()).multiply((o[0] < 0 ? -1 : 1) * Math.min(0.4, 0.12 + px * 0.3));
            if (front) out.add(forward().multiply(s * 1.1));                                        // 進む先の人は、前と横へはね飛ばす
            else if (pz < px) out = forward().multiply((o[2] < 0 ? -1 : 1) * Math.min(0.4, 0.12 + pz * 0.3));
            if (f instanceof Bot b && b.alive) b.shove(out);
            else if (!le.getScoreboardTags().contains("mw_target") && !(le instanceof org.bukkit.entity.Mannequin)) le.setVelocity(out.setY(front ? 0.18 : le.getVelocity().getY()));
            if (!front || by == null || le instanceof org.bukkit.entity.Tameable || now - struck.getOrDefault(le.getUniqueId(), -100) < 10) continue;
            if (le instanceof Player p ? plugin.ballistics().friendly(p, by.getUniqueId()) : plugin.game().allied(by, le)) continue;
            struck.put(le.getUniqueId(), now);
            Ballistics.crush(le, Math.abs(s) * 70, by, def::name);
            world().playSound(le.getLocation(), "minecraft:entity.player.attack.knockback", SoundCategory.PLAYERS, 1, 0.6f);
        }
        if (now % 200 == 0) struck.values().removeIf(t -> now - t > 100);
    }

    private void driveGround(double want, double steer) {
        if (root.isInWater()) want *= 0.6;
        double acc = def.speed() * (want == 0 || Math.signum(want) != Math.signum(speed) ? 0.07 : 0.045);
        speed += Math.max(-acc, Math.min(acc, want - speed));
        if (Math.abs(speed) < 0.004) speed = 0;
        if (steer != 0) {
            // 履帯はその場で回れる。車輪は走っているときだけ曲がる
            double k = def.drive() == Defs.Drive.TRACKED ? 1 - 0.4 * Math.abs(speed) / def.speed() : Math.min(1, Math.abs(speed) / def.speed() * 3);
            yaw = wrap(yaw + (float) (steer * def.turn() * k * (speed < 0 ? -1 : 1)));
        }
        Vector f = forward(), r = right(f);
        Location at = root.getLocation();
        if (speed != 0) {
            double sign = Math.signum(speed);
            boolean mid = blocked(at, f, r, sign, 0), left = !mid && blocked(at, f, r, sign, -1), right = !mid && blocked(at, f, r, sign, 1);
            if (mid || left && right) speed = 0;
            else if (left || right) {                       // 角だけが引っかかったら、止まらずに車体を逸らして擦り抜ける
                yaw = wrap(yaw + (float) ((left ? 2.2 : -2.2) * sign));
                speed = sign * Math.min(Math.abs(speed), Math.max(0.12, def.speed() * 0.45));
            }
        }
        Vector v = f.clone().multiply(speed);
        double vy = root.getVelocity().getY();
        move(new Vector(v.getX(), Math.max(-3, Math.min(0.6, vy)), v.getZ()));
        airborne = false;
        if (root.isOnGround() && (speed != 0 || steer != 0 || plugin.now() % 20 == 0)) {
            double l = def.len() / 3, s = def.wid() / 2.4;
            float tp = (float) Math.toDegrees(Math.atan2(height(at, f, -l) - height(at, f, l), 2 * l));
            float tr = (float) Math.toDegrees(Math.atan2(height(at, r, -s) - height(at, r, s), 2 * s));
            tiltPitch = clamp(tp, -32, 32);
            tiltRoll = clamp(tr, -25, 25);
        }
        pitch += (tiltPitch - pitch) * 0.22f;
        roll += (tiltRoll - roll) * 0.22f;
        rotor += speed;
    }

    private float tiltPitch, tiltRoll;

    private double height(Location at, Vector dir, double dist) {
        double h = at.getY(), step = Math.signum(dist);
        for (double d = 1; d <= Math.abs(dist) + 0.5; d++) {
            double e = Math.min(d, Math.abs(dist)) * step;
            double n = ground(at.getWorld(), at.getX() + dir.getX() * e, h, at.getZ() + dir.getZ() * e);
            if (Double.isNaN(n)) break;
            h = n;
        }
        return h;
    }

    /** 乗り越えられる段差。大きな車両は2ブロック、小型車は1.5ブロック */
    private double climb() { return def.len() >= 4 ? 2.1 : 1.6; }

    /** 車両が踏みつぶせる軽い物(葉・柵・ガラス・垣根など) */
    private static boolean soft(org.bukkit.Material m) {
        String n = m.name();
        return org.bukkit.Tag.LEAVES.isTagged(m) || org.bukkit.Tag.FENCES.isTagged(m) || org.bukkit.Tag.FENCE_GATES.isTagged(m) || org.bukkit.Tag.WOODEN_TRAPDOORS.isTagged(m) || org.bukkit.Tag.WOODEN_DOORS.isTagged(m)
                || n.endsWith("GLASS_PANE") || n.equals("IRON_BARS") || n.equals("BAMBOO") || n.equals("CACTUS") || n.equals("HAY_BLOCK") || n.equals("MELON") || n.equals("PUMPKIN") || n.endsWith("LANTERN") || n.equals("SCAFFOLDING");
    }

    /** 通れるか。対戦の専用ワールド(保存しない)では、軽い物を踏みつぶして通る */
    private boolean clear(Block b) {
        if (b.isPassable()) return true;
        if (!plugin.game().arena(b.getWorld()) || !soft(b.getType())) return false;
        b.getWorld().spawnParticle(Particle.BLOCK, b.getLocation().add(0.5, 0.5, 0.5), 12, 0.3, 0.3, 0.3, b.getBlockData());
        b.getWorld().playSound(b.getLocation(), b.getBlockData().getSoundGroup().getBreakSound(), SoundCategory.BLOCKS, 0.8f, 0.8f);
        b.setType(org.bukkit.Material.AIR, false);
        return true;
    }

    /** (x,z) で高さ h から乗り越えられる段差以内にある床。塞がっていれば NaN、深い穴は h-1.5 */
    private double ground(World w, double x, double h, double z) {
        int bx = floor(x), bz = floor(z);
        if (!w.isChunkLoaded(bx >> 4, bz >> 4)) return Double.NaN;
        double up = climb() + 0.05;
        int top = floor(h + up);
        for (int y = top; y >= floor(h - 1.5); y--) {
            Block b = w.getBlockAt(bx, y, bz);
            if (b.isPassable()) continue;
            double t = b.getBoundingBox().getMaxY();
            if (t > h + up && y >= h + def.hei()) continue;           // 頭上の物
            return t > h + up ? Double.NaN : t;
        }
        return h - 1.5;
    }

    /** 進む先が塞がっているか。lane は 0=車体の中心 -1=左端 1=右端 */
    private boolean blocked(Location at, Vector f, Vector r, double sign, int lane) {
        double half = def.len() / 2 + 0.3, s = lane * Math.max(0, def.wid() / 2 - 0.25);
        {
            double h = at.getY();
            for (double d = 1; ; d++) {
                double e = Math.min(d, half) * sign;
                double x = at.getX() + f.getX() * e + r.getX() * s, z = at.getZ() + f.getZ() * e + r.getZ() * s;
                if (plugin.game().arena(at.getWorld())) for (int y = floor(h + 0.5); y <= floor(h + 2.2); y++) clear(at.getWorld().getBlockAt(floor(x), y, floor(z)));
                h = ground(at.getWorld(), x, h, z);
                if (Double.isNaN(h)) return true;
                if (d >= half) {
                    if (h - at.getY() > Math.max(climb() + 0.05, half)) return true;              // 45度より急な斜面は登れない
                    for (double y = 1.2; y < def.hei(); y += 1) if (!clear(at.getWorld().getBlockAt(floor(x), floor(h + y), floor(z)))) return true;
                    break;
                }
            }
        }
        return false;
    }

    private void driveHeli(Player d, Input in) {
        boolean ground = root.isOnGround();
        Vector want = new Vector();
        double vy;
        if (d != null && in != null) {
            float dy = wrap(d.getLocation().getYaw() - yaw);
            if (!ground || in.isJump()) yaw = wrap(yaw + clamp(dy * 0.35f, (float) -def.turn(), (float) def.turn()));
            Vector f = forward(), r = right(f);
            double a = (in.isForward() ? 1 : 0) - (in.isBackward() ? 0.6 : 0), b = ((in.isRight() ? 1 : 0) - (in.isLeft() ? 1 : 0)) * 0.6;
            if (!ground) want = f.multiply(a * def.speed()).add(r.multiply(b * def.speed()));
            vy = in.isJump() ? def.climb() : in.isSprint() ? -def.climb() : 0;
        } else vy = ground ? 0 : -0.25;                     // 無人なら自動で降りる
        rotorSpeed += ((d != null || !ground ? 48 : 0) - rotorSpeed) * 0.04;
        if (rotorSpeed < 25 && d != null && ground) vy = 0;   // 回転が上がるまで離陸しない
        rotor += rotorSpeed;
        double k = def.drive() == Defs.Drive.QUAD ? 0.14 : 0.05;
        Vector v = vel.clone();
        v.setX(v.getX() + (want.getX() - v.getX()) * k);
        v.setZ(v.getZ() + (want.getZ() - v.getZ()) * k);
        v.setY(v.getY() + (vy - v.getY()) * 0.18);
        if (crash(v)) return;
        if (ground && v.getY() <= 0) v = new Vector(0, -0.08, 0);
        move(v);
        airborne = !ground;
        Vector f = forward();
        float tp = (float) (v.dot(f) / Math.max(0.1, def.speed()) * 17), tr = (float) (v.dot(right(f)) / Math.max(0.1, def.speed()) * 17);
        pitch += ((ground ? 0 : tp) - pitch) * 0.15f;
        roll += ((ground ? 0 : tr) - roll) * 0.15f;
    }

    private void drivePlane(Player d, Input in) {
        boolean ground = root.isOnGround();
        if (d != null && in != null) throttle = Math.max(0, Math.min(1, throttle + (in.isForward() ? 0.015 : in.isBackward() ? -0.025 : 0)));
        else throttle = Math.max(0, throttle - 0.01);
        double wantSpeed = throttle * def.speed();
        speed += (wantSpeed - speed) * (wantSpeed > speed ? 0.022 : ground ? 0.05 : 0.018);
        if (speed < 0.005) speed = 0;
        double auth = Math.min(1, speed / def.stall());
        float dy = 0;
        if (d != null) {
            Location l = d.getLocation();
            dy = clamp(wrap(l.getYaw() - yaw) * 0.12f, (float) (-def.turn() * auth), (float) (def.turn() * auth));
            yaw = wrap(yaw + dy);
            float tp = clamp(l.getPitch(), -70, 70);
            if (ground) tp = speed >= def.stall() ? Math.min(0, tp) : 0;
            pitch += clamp((tp - pitch) * 0.12f, (float) (-def.turn() * auth), (float) (def.turn() * auth));
        } else if (!ground) pitch += (25 - pitch) * 0.03f;
        if (ground && speed < def.stall()) pitch *= 0.8f;
        roll += (dy / (float) def.turn() * 55 - roll) * 0.12f;
        if (ground) roll *= 0.5f;
        double p = Math.toRadians(pitch);
        Vector v = forward().multiply(Math.cos(p) * speed).setY(-Math.sin(p) * speed);
        if (speed < def.stall()) v.setY(v.getY() - (ground ? 0.08 : (def.stall() - speed) * 0.7 + 0.05));    // 失速
        if (crash(v)) return;
        move(v);
        airborne = !ground;
        rotor += speed * 40 + throttle * 25;
    }

    /** 進む先の障害物に当たったら損傷して止まる。破壊されたら true */
    private boolean crash(Vector v) {
        double s = v.length();
        if (s < 0.12) return false;
        Vector dir = v.clone().multiply(1 / s);
        double reach = s + (Math.abs(dir.getY()) > 0.8 ? 0.3 : def.len() / 2 * 0.8);
        Location c = root.getLocation().add(0, Math.max(0.3, def.hei() * 0.4), 0);
        RayTraceResult hit = c.getWorld().rayTraceBlocks(c, dir, reach, FluidCollisionMode.NEVER, true);
        if (hit == null || hit.getHitBlockFace() == null) return false;
        double into = -v.dot(hit.getHitBlockFace().getDirection());
        if (into <= 0) return false;
        boolean floor = hit.getHitBlockFace().getModY() > 0;
        if (floor && into < 0.55) {       // 着陸
            if (def.drive() != Defs.Drive.PLANE) v.setY(Math.max(v.getY(), -0.3));
            return false;
        }
        if (into > 0.25) {
            if (def.weapons().stream().anyMatch(Defs.Weapon::suicide)) { detonate(); return true; }
            damageRaw(def.health() * into * (def.drive() == Defs.Drive.PLANE ? 0.9 : 0.35), driver());
            if (removed) return true;
            world().playSound(c, "modernwarfare:vehicle.crash", SoundCategory.PLAYERS, 3, 1);
        }
        Vector n = hit.getHitBlockFace().getDirection();
        v.add(n.multiply(into * 1.25));
        speed *= 0.3;
        throttle *= 0.5;
        return false;
    }

    // ------------------------------------------------------------ 照準
    private void aim(Player d) {
        if (def.drive() == Defs.Drive.AUTO) { autoAim(); return; }
        if (d == null && crew != null) { aimLeft = turn(botAim == null ? forward() : botAim.clone().subtract(gunOrigin())); return; }
        if (d == null || def.drive() == Defs.Drive.PLANE) return;
        Location eye = d.getEyeLocation();
        Vector look = eye.getDirection();
        if (def.traverseBody()) yaw = wrap(yaw + clamp(wrap(eye.getYaw() - yaw), (float) -def.turret(), (float) def.turret()));
        if (def.elevate() > 0) {
            // 曲射: 視線の角度に仰角を足す
            Vector flat = look.clone();
            double pitchNow = Math.toRadians(Math.max(-89, eye.getPitch() - def.elevate())), y = Math.toRadians(eye.getYaw());
            flat.setX(-Math.sin(y) * Math.cos(pitchNow)).setY(-Math.sin(pitchNow)).setZ(Math.cos(y) * Math.cos(pitchNow));
            turn(flat);
            return;
        }
        turn(aimPoint(eye, look).subtract(gunOrigin()));
    }

    /** 視線が当たる点(最大 160m)。銃口と目の位置のずれを補正するために使う */
    private Vector aimPoint(Location eye, Vector look) {
        RayTraceResult r = eye.getWorld().rayTraceBlocks(eye, look, 160, FluidCollisionMode.NEVER, true);
        double dist = r == null ? 160 : Math.max(8, r.getHitPosition().distance(eye.toVector()));
        return eye.toVector().add(look.clone().multiply(dist));
    }

    private Vector gunOrigin() {
        Defs.Part g = gunPart();
        Pose p = g == null ? null : poses.get(g.name());
        return p == null ? center() : root.getLocation().toVector().add(new Vector(p.pos.x, p.pos.y, p.pos.z));
    }

    private Defs.Part gunPart() {
        for (Defs.Part p : def.model().parts()) if (!p.muzzles().isEmpty()) return p;
        return null;
    }

    /** 砲塔を world 方向へ、旋回速度と俯仰の範囲内で向ける。残り角度(度)を返す */
    private double turn(Vector world) {
        if (world.lengthSquared() < 1e-6) return 0;
        Vector3f v = new Vector3f((float) world.getX(), (float) world.getY(), (float) world.getZ()).normalize();
        body().invert().transform(v);
        float wantYaw = def.traverseBody() ? 0 : (float) -Math.toDegrees(Math.atan2(v.x, v.z));
        float wantPitch = (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
        wantPitch = clamp(wantPitch, (float) -def.pitchMax(), (float) -def.pitchMin());
        float r = (float) def.turret();
        turretYaw = wrap(turretYaw + clamp(wrap(wantYaw - turretYaw), -r, r));
        gunPitch += clamp(wantPitch - gunPitch, -r, r);
        return Math.hypot(wrap(wantYaw - turretYaw), wantPitch - gunPitch);
    }

    private void autoAim() {
        Location eye = gunOrigin().toLocation(world());
        Ballistics b = plugin.ballistics();
        Arm arm = arms.isEmpty() ? null : arms.getFirst();
        if (arm == null) return;
        if (def.intercept()) {
            Ballistics.Shot best = null;
            double bd = def.range() * def.range();
            for (Ballistics.Shot s : b.shots()) {
                if (!s.interceptable() || s.world != world() || s.from == this || same(s.owner)) continue;
                double q = s.pos.distanceSquared(eye.toVector());
                if (q < bd && b.sees(eye, s.pos)) { bd = q; best = s; }
            }
            if (best != null) {
                if (turn(best.position().subtract(eye.toVector())) < 6 && ready(arm)) {
                    shoot(arm, null);
                    if (b.random.nextInt(100) < (arm.w.beam() != null ? 45 : 22)) best.destroy();
                }
                return;
            }
        }
        if (plugin.now() % 5 == 0 || autoTarget != null && !autoTarget.isValid()) autoTarget = b.hostile(eye, def.range(), owner);
        if (autoTarget != null) {
            Vector p = autoTarget.getBoundingBox().getCenter();
            if (arm.w.speed() > 0) p.add(autoTarget.getVelocity().setY(0).multiply(p.distance(eye.toVector()) / arm.w.speed()));
            if (turn(p.subtract(eye.toVector())) < 4 && ready(arm)) shoot(arm, null);
            return;
        }
        if (plugin.getConfig().getBoolean("autonomous.target-players")) {
            for (Vehicle v : plugin.vehicles().active()) {
                Player dr = v.driver();
                if (v == this || v.world() != world() || dr == null || b.friendly(dr, owner) || v.center().distanceSquared(eye.toVector()) > def.range() * def.range()) continue;
                if (!b.sees(eye, v.center())) continue;
                if (turn(v.center().subtract(eye.toVector())) < 4 && ready(arm)) shoot(arm, null);
                return;
            }
        }
        // 待機中はゆっくり見回す
        turretYaw = wrap(turretYaw + 0.8f);
        gunPitch += clamp(-8 - gunPitch, -2, 2);
    }

    private boolean same(UUID other) {
        if (owner == null || other == null) return other == owner;
        Player p = Bukkit.getPlayer(other);
        return owner.equals(other) || p != null && plugin.ballistics().friendly(p, owner);
    }

    // ------------------------------------------------------------ 射撃
    private boolean ready(Arm a) { return a.reloadEnd < 0 && a.mag > 0 && plugin.now() >= a.next; }

    private void weapons(Player d) {
        int now = plugin.now();
        for (Arm a : arms) {
            if (a.reloadEnd >= 0 && now >= a.reloadEnd) {
                a.reloadEnd = -1;
                int n = Math.min(a.w.mag(), a.reserve);
                a.mag = n;
                a.reserve -= n;
            } else if (a.reloadEnd < 0 && a.mag <= 0 && a.reserve > 0) {
                a.reloadEnd = now + a.w.reload();
                if (d != null && a.w.reload() >= 40) d.playSound(root, "modernwarfare:vehicle.reload", SoundCategory.PLAYERS, 0.8f, 1);
            }
        }
        if (d == null && crew != null && botFire && botAim != null && aimLeft < 1.5 && !arms.isEmpty()) {
            Arm a = arms.get(selected);
            if (!ready(a)) return;
            if (a.next < now - 1) a.next = now;
            for (int i = 0; i < 4 && a.next < now + 1 && a.mag > 0; i++) shoot(a, null);
            if (a.mag + a.reserve <= 0) a.refill();
            return;
        }
        if (d == null || arms.isEmpty() || !d.hasPermission("modernwarfare.use")) return;
        Arm a = arms.get(selected);
        if (a.w.homing() != Defs.Homing.NONE) lock.update(plugin, d, d.getEyeLocation(), d.getEyeLocation().getDirection(), a.w, owner, this);
        if (now > holdUntil) return;
        if (a.w.suicide()) { detonate(); return; }
        if (!ready(a)) return;
        if (a.w.homing() != Defs.Homing.NONE && !lock.locked()) return;
        if (a.next < now - 1) a.next = now;
        for (int i = 0; i < 4 && a.next < now + 1 && a.mag > 0; i++) shoot(a, d);
    }

    private void shoot(Arm a, Player d) {
        int now = plugin.now();
        a.next = Math.max(a.next, now) + a.w.interval();
        if (a.mag > 0) a.mag--;
        if (a.w.flare()) {
            flareUntil = now + 60;
            if (a.w.smoke()) {
                smokeUntil = flareUntil;
                plugin.throwables().smoke(location().add(forward().multiply(def.len() / 2 + 1)), 6.5, 240, d);
                return;
            }
            world().playSound(root.getLocation(), a.w.sound(), SoundCategory.PLAYERS, a.w.volume(), a.w.pitch());
            return;
        }
        Vector origin = root.getLocation().toVector(), from, dir;
        Defs.Part gp = gunPart();
        boolean pod = a.w.model() != null && !def.pods().isEmpty();
        if (gp != null && !pod) {
            Pose p = poses.get(gp.name());
            Vector m = gp.muzzles().get(a.muzzle++ % gp.muzzles().size());
            from = origin.clone().add(vec(p.rot.transform(toSpace(m)).add(p.pos)));
            dir = vec(p.rot.transform(new Vector3f(0, 0, 1)));
        } else {
            List<Vector> pts = pod ? def.pods() : def.muzzles();
            Vector m = pts.isEmpty() ? new Vector(0, def.hei() / 2, def.len() / 2) : pts.get(a.muzzle++ % pts.size());
            // vehicles.yml の座標は 右,上,前
            from = origin.clone().add(vec(body().transform(new Vector3f((float) -m.getX(), (float) m.getY(), (float) m.getZ()))));
            dir = vec(body().transform(new Vector3f(0, 0, 1)));
            if (d != null) {
                Vector look = aimPoint(d.getEyeLocation(), d.getEyeLocation().getDirection()).subtract(from).normalize();
                if (def.drive() != Defs.Drive.PLANE || look.angle(dir) < Math.toRadians(12)) dir = look;
            }
        }
        Location l = from.toLocation(world());
        Entity shooter = d != null ? d : crew != null ? crew.entity() : owner == null ? null : Bukkit.getPlayer(owner);
        plugin.ballistics().fire(l, dir.normalize(), a.w, 1, shooter, d != null ? d.getUniqueId() : crew != null ? crew.id : owner, this, a.w.homing() == Defs.Homing.NONE ? null : lock.get());
        if (a.w.drop() || a.w.beam() != null) return;
        boolean big = a.w.model() != null;
        world().spawnParticle(Particle.FLAME, l, big ? 14 : 2, 0.08, 0.08, 0.08, big ? 0.08 : 0.02, null, true);
        world().spawnParticle(big ? Particle.LARGE_SMOKE : Particle.SMOKE, l, big ? 16 : 2, 0.15, 0.15, 0.15, 0.04, null, true);
    }

    private void detonate() {
        if (removed) return;
        Defs.Weapon w = def.weapons().stream().filter(Defs.Weapon::suicide).findFirst().orElse(null);
        Location l = location().add(0, 0.3, 0);
        Entity shooter = driver() != null ? driver() : owner == null ? null : Bukkit.getPlayer(owner);
        List<Player> crew = riders();
        plugin.vehicles().discard(this);
        if (def.remote()) crew.forEach(plugin.vehicles().remote()::end);      // 爆発の前に操縦者を本来の場所へ戻す
        if (w != null) plugin.ballistics().explode(l, w.explosion(), shooter, w.vehicle(), null);
    }

    /** 防護システム: 車体のすぐ外まで来た飛翔体を1発落とす */
    private void protect() {
        for (Ballistics.Shot s : plugin.ballistics().shots()) {
            if (!s.interceptable() || s.world != world() || s.from == this || same(s.owner) || distance(s.pos) > 8) continue;
            s.destroy();
            apsAt = plugin.now() + (int) (def.aps() * 20);
            for (Player p : riders()) Lang.send(p, () -> ChatColor.AQUA + Lang.t("vehicle.aps", Items.num(def.aps())));
            return;
        }
    }

    void warnMissile() { warned = plugin.now(); }
    boolean flareActive() { return plugin.now() < flareUntil; }

    // ------------------------------------------------------------ 損傷
    void damage(double amount, Entity by, Vector at) {
        if (side != null && by != null && plugin.game().origin(by) == side) return;      // 味方の誤射
        if (removed || amount <= def.armor()) {
            if (!removed && by instanceof Player p && amount > 0) p.playSound(p, "modernwarfare:hit.ricochet", SoundCategory.PLAYERS, 0.7f, 1);
            return;
        }
        if (by instanceof Player p) {
            p.playSound(p, "modernwarfare:hit.metal", SoundCategory.PLAYERS, 0.8f, 1);
        }
        if (by != null) for (Player p : riders()) if (p != by && by.getWorld() == p.getWorld()) plugin.guns().sting(p, by.getLocation().toVector());
        damageRaw(amount, by);
    }

    /** 装甲に関係なく耐久の割合を減らす(試合の範囲の外に出たとき) */
    void wear(double rate) { damageRaw(def.health() * rate, null); }

    private void damageRaw(double amount, Entity by) {
        if (removed) return;
        health -= amount;
        hurtAt = plugin.now();
        if (health > 0) return;
        List<Player> crew = riders();
        Bot bot = this.crew;
        plugin.game().wrecked(this, by);
        ApiImpl.later(new work.maiotanet.modernwarfare.api.event.VehicleDestroyEvent(plugin.api().view(this), by));
        Location l = location().add(0, def.hei() / 2, 0);
        plugin.vehicles().discard(this);
        if (def.remote()) crew.forEach(plugin.vehicles().remote()::end);
        double power = Math.max(1.5, Math.min(4, def.len() / 2.2));
        plugin.vehicles().shield(crew, () -> plugin.ballistics().explode(l, power, by, 60, null));     // 乗員が受けるのは下の固定ダメージだけ
        l.getWorld().spawnParticle(Particle.FLAME, l, 80, def.len() / 4, 0.6, def.len() / 4, 0.05, null, true);
        if (!def.remote()) for (Player p : crew) if (!p.isDead()) Ballistics.damage(p, 9, by);
        if (bot != null) plugin.game().kill(bot, by);
    }

    // ------------------------------------------------------------ 表示
    private Quaternionf body() {
        return new Quaternionf().rotationYXZ((float) Math.toRadians(-yaw), (float) Math.toRadians(pitch), (float) Math.toRadians(roll));
    }

    private static Vector3f toSpace(Vector m) { return new Vector3f((float) -m.getX(), (float) m.getY(), (float) -m.getZ()); }
    private static Vector vec(Vector3f v) { return new Vector(v.x, v.y, v.z); }

    private void render() {
        // 乗客の基準点は実測する(版や縮尺で変わっても表示がずれない)
        Quaternionf b = body();
        for (Defs.Part p : def.model().parts()) {
            Pose parent = p.parent() == null ? null : poses.get(p.parent());
            Quaternionf pr = parent == null ? b : parent.rot;
            Pose q = new Pose();
            q.pos = pr.transform(toSpace(p.pivot()), new Vector3f());
            if (parent != null) q.pos.add(parent.pos);
            q.rot = new Quaternionf(pr);
            float ty = (float) Math.toRadians(-turretYaw), gp = (float) Math.toRadians(gunPitch), ro = (float) Math.toRadians(rotor % 360) * (p.name().contains("lower") ? -1 : 1);
            switch (p.role()) {
                case "yaw" -> q.rot.rotateY(ty);
                case "pitch" -> q.rot.rotateX(gp);
                case "aim" -> q.rot.rotateY(ty).rotateX(gp);
                case "rotor" -> {
                    if (p.axis() == 'x') q.rot.rotateX(ro);
                    else if (p.axis() == 'z') q.rot.rotateZ(ro);
                    else q.rot.rotateY(ro);
                }
                default -> { }
            }
            poses.put(p.name(), q);
            ItemDisplay d = displays.get(p.name());
            if (d == null || !d.isValid()) continue;
            float dy = (float) (d.getLocation().getY() - root.getLocation().getY());
            Vector3f t = new Vector3f(q.pos).sub(0, dy, 0);
            Transformation old = d.getTransformation();
            if (old.getTranslation().distanceSquared(t) < 1e-6 && Math.abs(dot(old.getLeftRotation(), q.rot)) > 0.999999f && old.getScale().x > 0.0001f && old.getScale().x == (float) p.scale()) continue;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(2);
            d.setTransformation(new Transformation(t, new Quaternionf(q.rot), new Vector3f((float) p.scale()), new Quaternionf()));
        }
    }

    private void effects() {
        int now = plugin.now();
        World w = world();
        Location l = root.getLocation();
        if (health < def.health() * 0.35 && now % 4 == 0) w.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, l.clone().add(0, def.hei() * 0.8, 0), 1, 0.3, 0.1, 0.3, 0.02, null, true);
        if (flareActive() && now >= smokeUntil && now % 3 == 0) w.spawnParticle(Particle.FIREWORK, l.clone().add(0, 0.4, 0), 8, 0.8, 0.2, 0.8, 0.15, null, true);
        if (def.drive() == Defs.Drive.PLANE && throttle > 0.3) {
            Vector back = vec(body().transform(new Vector3f(0, (float) (def.hei() * 0.4), (float) (-def.len() / 2))));
            if (!def.remote()) w.spawnParticle(Particle.FLAME, l.clone().add(back), 2, 0.15, 0.1, 0.15, 0.01, null, true);
        }
        if (def.recon() > 0 && now % 20 == 0 && driver() != null) {
            for (Entity e : root.getNearbyEntities(def.recon(), def.recon(), def.recon())) {
                if (e instanceof LivingEntity le && plugin.ballistics().isHostile(le, owner)) le.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 40, 0, true, false));
            }
        }
        engine(now);
        if (now % 6 == 0 && def.ground() && Math.abs(speed) > 0.2 && root.isOnGround()) w.spawnParticle(Particle.POOF, l.clone().subtract(forward().multiply(def.len() / 2 * Math.signum(speed))), 2, def.wid() / 3, 0.1, def.wid() / 3, 0.01);
    }

    /** 走行・飛行音。3秒の音を1秒(20tick)ごとに重ね、常に3つ鳴らして途切れさせない。高さは間隔がちょうど整数tickになる値に丸め、重ねた音の拍を揃える */
    private void engine(int now) {
        if (now < nextEngine) return;
        String name;
        double reach, loud, pitch;      // reach = 音量1の時に届く距離/16 (tools/sounds.py の attenuation_distance と揃える)
        switch (def.drive()) {
            case TRACKED, WHEELED -> {
                if (driver() == null) return;
                boolean tracked = def.drive() == Defs.Drive.TRACKED;
                double r = Math.min(1, Math.abs(speed) / def.speed());
                name = tracked ? "tracked" : "wheeled";
                reach = tracked ? 5 : 4;
                loud = (0.5 + 0.5 * r) * (def.remote() ? 0.5 : 1);
                pitch = 0.75 + 0.55 * r + (def.remote() ? 0.35 : 0);
            }
            case HELI, QUAD -> {
                if (rotorSpeed <= 8) return;
                boolean heli = def.drive() == Defs.Drive.HELI;
                double r = Math.min(1, rotorSpeed / 48);
                name = heli ? "heli" : "quad";
                reach = heli ? 8 : 2;
                loud = 0.4 + 0.6 * r;
                pitch = 0.6 + 0.4 * r + Math.min(0.12, vel.length() * 0.1);
            }
            case PLANE -> {
                if (throttle <= 0.02) return;
                name = def.remote() || def.id().equals("ac130") ? "prop" : "jet";
                reach = def.remote() ? 6 : 10;
                loud = 0.4 + 0.6 * throttle;
                pitch = 0.75 + 0.4 * throttle;
            }
            default -> { return; }
        }
        int hop = Math.clamp(Math.round(20 / pitch), 12, 40);
        pitch = 20.0 / hop;
        nextEngine = now + hop;
        // 機体に付いて動く音は、機体が表示されている相手にしか鳴らない。遠くの相手には今の位置から鳴らす
        // 土台(root)は無音に設定してあり、そこに付けた音をクライアントは鳴らさないので、表示パーツに付ける
        Entity from = displays.values().iterator().next();
        Location at = root.getLocation().add(vel.clone().multiply(hop * 1.5));      // 音の山が来る頃の位置
        double far = reach * 16;
        String key = "modernwarfare:engine." + name;
        for (Player p : world().getPlayers()) {
            double q = p.getLocation().distanceSquared(at);
            if (q > far * far) continue;
            if (q < 40 * 40) p.playSound(from, key, SoundCategory.PLAYERS, (float) (reach * loud), (float) pitch);
            else p.playSound(at, key, SoundCategory.PLAYERS, (float) (reach * loud), (float) pitch);
        }
    }

    private void hud(Player p) {
        int now = plugin.now();
        if (now - warned < 10 && now % 5 == 0) p.playSound(p, "modernwarfare:lock.warning", SoundCategory.PLAYERS, 0.8f, 1);
        if (now % 2 != 0) return;
        double r = health / def.health();
        StringBuilder s = new StringBuilder(ChatColor.WHITE + (sight ? "" : def.name() + " ") + (r > 0.6 ? ChatColor.GREEN : r > 0.3 ? ChatColor.YELLOW : ChatColor.RED) + Math.round(r * 100) + "%");
        if (!arms.isEmpty()) {
            Arm a = arms.get(selected);
            s.append(ChatColor.GRAY).append("  [").append(a.w.name()).append("] ");
            if (a.w.suicide()) s.append(ChatColor.RED).append(Lang.t("vehicle.hud.detonate"));
            else if (a.reloadEnd >= 0) s.append(ChatColor.YELLOW).append(Lang.t("vehicle.hud.reloading", Math.max(0, 100 - (a.reloadEnd - now) * 100 / Math.max(1, a.w.reload()))));
            else s.append(a.mag == 0 ? ChatColor.RED : ChatColor.WHITE).append(a.mag).append(ChatColor.GRAY).append("+").append(a.reserve);
            if (a.w.homing() != Defs.Homing.NONE) s.append("  ").append(lock.text());
        }
        if (sight) { int m = range(p); s.append(ChatColor.GREEN).append("  ").append(Lang.t("vehicle.hud.distance", m < 0 ? "---" : m + "m")); }
        if (def.flies()) {
            s.append(ChatColor.AQUA).append("  ").append(Lang.t("vehicle.hud.altitude", root.getLocation().getBlockY())).append("  ").append(Math.round(vel.length() * 72)).append("km/h");
            if (def.drive() == Defs.Drive.PLANE) s.append(" ").append(Lang.t("vehicle.hud.thrust", Math.round(throttle * 100))).append(airborne && speed < def.stall() ? ChatColor.RED + " " + Lang.t("vehicle.hud.stall") : "");
        } else if (def.ground()) s.append(ChatColor.AQUA).append("  ").append(Math.round(Math.abs(speed) * 72)).append("km/h");
        else if (def.elevate() > 0) s.append(ChatColor.AQUA).append("  ").append(Lang.t("vehicle.hud.elevation", Math.round(-gunPitch)));
        if (now - warned < 10) s.append(ChatColor.DARK_RED).append(ChatColor.BOLD).append("  " + Lang.t("vehicle.hud.missile"));
        Items.hud(p, s.toString());
    }

    // ------------------------------------------------------------ 当たり判定(車体の向きに合わせた箱)
    private double[] local(Vector p) {
        Vector o = p.clone().subtract(root.getLocation().toVector()), f = forward();
        return new double[]{o.dot(right(f)), o.getY(), o.dot(f)};
    }

    /** 光線との交点までの距離。当たらなければ -1 */
    double intersect(Vector from, Vector dir, double max) {
        double[] o = local(from);
        Vector f = forward();
        double[] d = {dir.dot(right(f)), dir.getY(), dir.dot(f)};
        double[] lo = {-def.wid() / 2, 0, -def.len() / 2}, hi = {def.wid() / 2, def.hei(), def.len() / 2};
        double t0 = 0, t1 = max;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) {
                if (o[i] < lo[i] || o[i] > hi[i]) return -1;
                continue;
            }
            double a = (lo[i] - o[i]) / d[i], b = (hi[i] - o[i]) / d[i];
            t0 = Math.max(t0, Math.min(a, b));
            t1 = Math.min(t1, Math.max(a, b));
            if (t0 > t1) return -1;
        }
        return t0;
    }

    /** 箱の表面までの距離(内側なら 0) */
    double distance(Vector p) {
        double[] o = local(p);
        double x = Math.max(0, Math.abs(o[0]) - def.wid() / 2), z = Math.max(0, Math.abs(o[2]) - def.len() / 2), y = Math.max(0, Math.max(-o[1], o[1] - def.hei()));
        return Math.sqrt(x * x + y * y + z * z);
    }

    private static int floor(double d) { return (int) Math.floor(d); }
    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
    static float wrap(float a) {
        a %= 360;
        return a >= 180 ? a - 360 : a < -180 ? a + 360 : a;
    }

    /** Quaternionf#dot は、サーバーに入っている JOML の版(26.2 までと 26.3 から)で引数の型が違い、どちらかで動かなくなるので使わない */
    static float dot(Quaternionf a, Quaternionf b) { return a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w; }
}
