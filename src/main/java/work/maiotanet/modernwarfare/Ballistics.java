package work.maiotanet.modernwarfare;

import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Blaze;
import org.bukkit.entity.Display;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Flying;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vex;
import org.bukkit.entity.Wither;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** 弾・ロケット・ミサイルの飛翔と命中、爆発、目標の選定 */
public final class Ballistics implements Listener {
    /** 誘導の目標。車両か生物のどちらか */
    public record Target(Vehicle vehicle, LivingEntity entity) {
        boolean valid() { return vehicle != null ? vehicle.alive() : entity.isValid() && !entity.isDead(); }
        World world() { return vehicle != null ? vehicle.world() : entity.getWorld(); }
        Vector pos() { return vehicle != null ? vehicle.center() : entity.getBoundingBox().getCenter(); }
        String name() { return vehicle != null ? vehicle.def().name() : entity.getName(); }
        boolean same(Target o) { return o != null && o.vehicle == vehicle && o.entity == entity; }
    }

    public final class Shot {
        final World world;
        final Defs.Weapon w;
        final Vector pos, vel;
        final Entity shooter;
        final UUID owner;
        final Vehicle from;
        Target target;
        ItemDisplay display;
        int age;
        boolean dead;

        Shot(World world, Vector pos, Vector vel, Defs.Weapon w, Entity shooter, UUID owner, Vehicle from, Target target) {
            this.world = world;
            this.pos = pos;
            this.vel = vel;
            this.w = w;
            this.shooter = shooter;
            this.owner = owner;
            this.from = from;
            this.target = target;
        }

        Vector position() { return pos.clone(); }
        /** 迎撃できる弾(爆発する飛翔体) */
        boolean interceptable() { return !dead && w.model() != null && w.explosion() > 0; }
        void destroy() {
            dead = true;
            world.spawnParticle(Particle.EXPLOSION, pos.toLocation(world), 2, 0.3, 0.3, 0.3, 0, null, true);
            world.playSound(pos.toLocation(world), "modernwarfare:explosion.small", SoundCategory.PLAYERS, 4, 1.3f);
        }

        void tick() {
            if (++age > w.life()) { if (w.explosion() > 0) impact(pos.clone(), null); dead = true; return; }
            steer();
            double len = vel.length();
            if (len < 1e-4) { vel.setY(vel.getY() - w.gravity()); return; }
            Vector dir = vel.clone().multiply(1 / len);
            Vector end = pos.clone().add(vel);
            if (!world.isChunkLoaded(end.getBlockX() >> 4, end.getBlockZ() >> 4) || end.getY() < world.getMinHeight() - 16) { dead = true; return; }
            Hit h = trace(world, pos, dir, len, this);
            Vector stop = h == null ? end : h.point;
            effects(dir, pos.distance(stop));
            if (h != null) {
                impact(stop, h);
                dead = true;
                return;
            }
            if (w.airburst() > 0 && nearAirTarget(end)) { impact(end, null); dead = true; return; }
            pos.copy(end);
            vel.setY(vel.getY() - w.gravity());
            if (display != null) place(display, pos, dir, w.modelScale());
        }

        private boolean nearAirTarget(Vector p) {
            for (Vehicle v : plugin.vehicles().active()) {
                if (v != from && v.world() == world && v.airborne() && v.center().distanceSquared(p) < sq(w.airburst() + v.def().len() / 2)) return true;
            }
            return false;
        }

        private void steer() {
            if (target == null) return;
            if (!target.valid() || target.world() != world) { target = null; return; }
            if (target.vehicle != null) {
                target.vehicle.warnMissile();
                if (target.vehicle.flareActive() && random.nextInt(4) == 0) { target = null; return; }
            }
            Vector to = target.pos().subtract(pos);
            double sp = vel.length();
            if (target.vehicle != null && sp > 0) to.add(target.vehicle.velocity().multiply(Math.min(20, to.length() / sp)));
            if (to.lengthSquared() < 1e-6) return;
            Vector d = vel.clone().normalize();
            to.normalize();
            double ang = d.angle(to), max = Math.toRadians(w.turn());
            if (Double.isNaN(ang) || ang < 1e-4) return;
            if (ang <= max) d = to;
            else {
                Vector ax = d.clone().crossProduct(to);
                if (ax.lengthSquared() < 1e-9) ax = new Vector(0, 1, 0);
                d.rotateAroundAxis(ax.normalize(), max);
            }
            vel.copy(d.multiply(sp));
        }

        private void effects(Vector dir, double len) {
            if (w.beam() != null) {
                boolean laser = w.beam().equals("laser");
                Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(255, 60, 40), 0.7f);
                for (double d = 1; d < len; d += laser ? 0.6 : 1.2) {
                    Location l = pos.clone().add(dir.clone().multiply(d)).toLocation(world);
                    if (laser) world.spawnParticle(Particle.DUST, l, 1, 0, 0, 0, 0, dust, true);
                    else world.spawnParticle(Particle.ELECTRIC_SPARK, l, 1, 0.02, 0.02, 0.02, 0, null, true);
                }
            } else if (w.trail()) {
                for (double d = 0; d < len; d += 1.2) {
                    Location l = pos.clone().add(dir.clone().multiply(d)).toLocation(world);
                    world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, l, 0, 0, 0.01, 0, 1, null, true);
                    if (d < 1) world.spawnParticle(Particle.FLAME, l, 2, 0.05, 0.05, 0.05, 0.01, null, true);
                }
            } else if (w.model() == null) {
                for (double d = age == 1 ? 2 : 0; d < len; d += 3) {
                    world.spawnParticle(Particle.CRIT, pos.clone().add(dir.clone().multiply(d)).toLocation(world), 0, dir.getX(), dir.getY(), dir.getZ(), 0.6);
                }
            }
        }

        private void impact(Vector at, Hit h) {
            java.util.function.Supplier<String> before = cause;
            cause = w::name;
            try { strike(at, h == null ? null : h.entity, h == null ? null : h.vehicle, h); } finally { cause = before; }
        }

        private void strike(Vector at, LivingEntity e, Vehicle v, Hit h) {
            Location l = at.toLocation(world);
            if (v != null) v.damage(w.vehicle(), shooter, at);
            boolean heavy = w.explosion() >= 3.5;           // 戦車砲・榴弾・大型の誘導弾は、歩兵にはほぼ致命傷になる
            if (e != null && h.crew) hurt(e, at, w, shooter, heavy ? 5 : 1, h.head);
            else if (e != null) hurt(e, at, w, shooter, heavy ? 5 : 1);
            if (w.explosion() > 0) {
                double was = blast;
                blast = heavy ? 1.8 : 1;
                try { explode(l, w.explosion(), shooter, w.vehicle() * 0.5, v); } finally { blast = was; }
            } else if (e == null && v == null) {
                Block b = at.clone().add(vel.clone().normalize().multiply(0.05)).toLocation(world).getBlock();
                if (!b.getType().isAir() && b.getType().isBlock()) world.spawnParticle(Particle.BLOCK, l, 6, 0.05, 0.05, 0.05, b.getBlockData());
            } else if (v != null) {
                world.spawnParticle(Particle.CRIT, l, 6, 0.1, 0.1, 0.1, 0.2);
            }
        }
    }

    /** crew=銃座から身を出している人に当たった。head はそのとき頭だったか */
    record Hit(Vector point, LivingEntity entity, Vehicle vehicle, boolean crew, boolean head) {
        Hit(Vector point, LivingEntity entity, Vehicle vehicle) { this(point, entity, vehicle, false, false); }
    }

    private final ModernWarfarePlugin plugin;
    private final List<Shot> shots = new ArrayList<>(), pending = new ArrayList<>();
    final Random random = new Random();
    private boolean own;
    private double blast = 1;
    private static boolean shooting;

    Ballistics(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    static double sq(double d) { return d * d; }

    static boolean finite(Vector v) { return Double.isFinite(v.getX()) && Double.isFinite(v.getY()) && Double.isFinite(v.getZ()); }

    /** 弾を撃つ。dir は正規化済み。散布と散弾はここで処理する */
    public void fire(Location from, Vector dir, Defs.Weapon w, double spreadFactor, Entity shooter, UUID owner, Vehicle vehicle, Target target) {
        if (!finite(from.toVector()) || !finite(dir)) return;           // 壊れた向きの1発で、ほかの弾の処理まで止めない
        for (int i = 0; i < w.pellets(); i++) {
            Vector d = dir.clone();
            double s = Math.toRadians(w.spread() * spreadFactor);
            if (s > 0) d.add(new Vector(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).multiply(s * 0.5)).normalize();
            Vector v = d.clone().multiply(w.speed());
            if (vehicle != null && (w.drop() || vehicle.def().flies())) v.add(vehicle.velocity());
            Shot shot = new Shot(from.getWorld(), from.toVector(), v, w, shooter, owner, vehicle, target);
            if (w.model() != null) shot.display = display(from, w.model(), v.lengthSquared() > 1e-6 ? v.clone().normalize() : d, w.modelScale());
            pending.add(shot);
        }
        from.getWorld().playSound(from, w.sound(), SoundCategory.PLAYERS, w.volume(), w.pitch() * (0.96f + random.nextFloat() * 0.08f));
    }

    ItemDisplay display(Location at, String model, Vector dir, double scale) {
        Location l = at.clone();
        l.setYaw(0);
        l.setPitch(0);
        return at.getWorld().spawn(l, ItemDisplay.class, d -> {
            d.setItemStack(modelItem(model));
            d.setPersistent(false);
            d.setTeleportDuration(1);
            d.setViewRange(4);
            d.setBrightness(new Display.Brightness(15, 15));
            transform(d, dir, scale);
        });
    }

    ItemStack modelItem(String model) {
        ItemStack st = new ItemStack(Material.PAPER);
        ItemMeta m = st.getItemMeta();
        m.setItemModel(plugin.key(model));
        st.setItemMeta(m);
        return st;
    }

    private void transform(ItemDisplay d, Vector dir, double scale) {
        String id = d.getItemStack().getItemMeta().getItemModel().getKey();
        Defs.ModelInfo mi = plugin.defs().models.get(id);
        float s = (float) ((mi == null || mi.scale() == 0 ? 1 : mi.scale()) * scale);
        d.setTransformation(new Transformation(new Vector3f(), look(dir), new Vector3f(s), new Quaternionf()));
    }

    static Quaternionf look(Vector dir) {
        double yaw = Math.atan2(dir.getX(), dir.getZ()), pitch = -Math.atan2(dir.getY(), Math.hypot(dir.getX(), dir.getZ()));
        return new Quaternionf().rotationYXZ((float) yaw, (float) pitch, 0);
    }

    void place(ItemDisplay d, Vector pos, Vector dir, double scale) {
        d.teleport(pos.toLocation(d.getWorld()));
        transform(d, dir, scale);
    }

    void tick() {
        shots.addAll(pending);
        pending.clear();
        for (Shot s : shots) if (!s.dead) s.tick();
        shots.removeIf(s -> {
            if (s.dead && s.display != null) s.display.remove();
            return s.dead;
        });
    }

    List<Shot> shots() { return shots; }

    void shutdown() {
        pending.addAll(shots);
        for (Shot s : pending) if (s.display != null) s.display.remove();
        shots.clear();
        pending.clear();
    }

    private Hit trace(World world, Vector pos, Vector dir, double len, Shot s) {
        Location l = pos.toLocation(world);
        double best = len;
        Hit hit = null;
        RayTraceResult b = world.rayTraceBlocks(l, dir, len, FluidCollisionMode.NEVER, true);
        if (b != null) {
            best = b.getHitPosition().distance(pos);
            hit = new Hit(b.getHitPosition(), null, null);
        }
        if (best <= 1e-6) return hit;
        RayTraceResult e = world.rayTraceEntities(l, dir, best, s.w.model() != null ? 0.15 : 0.05, x -> hittable(x, s));
        if (e != null && e.getHitEntity() instanceof LivingEntity le) {
            best = e.getHitPosition().distance(pos);
            hit = new Hit(e.getHitPosition(), le, null);
        }
        for (Vehicle v : plugin.vehicles().active()) {
            if (v == s.from || v.world() != world) continue;
            double d = v.intersect(pos, dir, best);
            if (d >= 0 && d < best) {
                best = d;
                hit = new Hit(pos.clone().add(dir.clone().multiply(d)), null, v);
            }
            if (!v.stationed() || v.center().distanceSquared(pos) > sq(best + v.def().len() + 4)) continue;
            // 身を出している射手。弾は車体の箱の内側にいても当たる。砲弾は手前の車体が先に受ける
            double reach = hit != null && hit.vehicle == v && s.w.model() == null ? best + v.def().len() : best;       // 1tick 分の移動が車体の中で終わっても、その先の射手まで調べる
            Vehicle.Struck c = v.strike(pos, dir, reach, x -> target(x, s));
            if (c != null && (c.distance() < best || hit != null && hit.vehicle == v)) {
                best = Math.min(best, c.distance());
                hit = new Hit(pos.clone().add(dir.clone().multiply(c.distance())), c.entity(), null, true, c.head());
            }
        }
        return hit;
    }

    private boolean hittable(Entity x, Shot s) {
        if (!target(x, s)) return false;
        Vehicle v = plugin.vehicles().riding(x);
        if (v != null) return v != s.from && !v.def().enclosed() && !v.exposed(v.seat(x));          // 身を出している人は、席の位置で別に調べる
        return !(plugin.game().fighter(x) instanceof Bot b) || b.vehicle == null || b.seat == 0 && b.vehicle != s.from;
    }

    /** 弾が当たってよい相手か(乗っている場所は見ない) */
    private boolean target(Entity x, Shot s) {
        if (!(x instanceof LivingEntity le) || x instanceof ArmorStand || x == s.shooter || le.isDead() || le.getScoreboardTags().contains("mw_corpse")) return false;
        if (x instanceof Player p && p.getGameMode() == GameMode.SPECTATOR) return false;
        return s.shooter == null || !plugin.game().allied(s.shooter, x);                // 対戦の味方には当たらず通り抜ける
    }

    /** 大口径の砲弾の爆風は、歩兵への威力を上げる */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlast(org.bukkit.event.entity.EntityDamageEvent e) {
        if (own && blast != 1 && Platform.explosion(e)) e.setDamage(e.getDamage() * blast);
    }

    void hurt(LivingEntity e, Vector at, Defs.Weapon w, Entity shooter, double times) {
        hurt(e, at, w, shooter, times, at.getY() >= e.getEyeLocation().getY() - e.getHeight() * 0.1);
    }

    private void hurt(LivingEntity e, Vector at, Defs.Weapon w, Entity shooter, double times, boolean head) {
        double dmg = w.damage() * times * (head ? 1.8 : 1) * plugin.items().bulletFactor(e, head);
        damage(e, dmg, shooter);
        if (w.burn() > 0) e.setFireTicks(Math.max(e.getFireTicks(), w.burn()));
        e.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, at.toLocation(e.getWorld()), 2, 0.1, 0.1, 0.1, 0.1);
        if (shooter instanceof Player p) p.playSound(p, head ? "modernwarfare:hit.head" : "modernwarfare:hit.marker", SoundCategory.PLAYERS, 0.7f, 1);
    }

    /** 車両で轢いた被害。戦闘記録には車両の名前が出る */
    static void crush(LivingEntity e, double dmg, Entity by, java.util.function.Supplier<String> name) {
        java.util.function.Supplier<String> before = cause;
        cause = name;
        try { damage(e, dmg, by); } finally { cause = before; }
    }

    static void damage(LivingEntity e, double dmg, Entity shooter) {
        DamageSource.Builder b = DamageSource.builder(e instanceof Enderman ? DamageType.MOB_ATTACK : DamageType.ARROW)      // エンダーマンは飛び道具を無効化する
                ;
        if (shooter != null && shooter.isValid()) b.withCausingEntity(shooter).withDirectEntity(shooter);
        Nms.vulnerable(e);          // 連射が無敵時間で消えないようにする
        boolean prev = shooting;
        Entity before = culprit;
        shooting = true;
        culprit = shooter;
        try {
            e.damage(dmg, b.build());
        } finally {
            culprit = before;
            shooting = prev;
        }
    }

    /** 弾によるダメージの処理中か。Bukkit は射手が直接与えたダメージを近接攻撃(ENTITY_ATTACK)として通知するため区別に使う */
    static boolean shooting() { return shooting; }

    private static Entity culprit;
    /** 処理中のダメージを与えた者。撃った後に倒れていると DamageSource には載らないため別に持つ */
    static Entity culprit() { return culprit; }

    private static java.util.function.Supplier<String> cause;
    /** 処理中のダメージを与えた弾の武器名。弾以外なら null */
    static java.util.function.Supplier<String> cause() { return cause; }

    /** 爆発。vehicleDamage は中心での車両への威力、direct は直撃済みで除外する車両 */
    public void explode(Location l, double power, Entity source, double vehicleDamage, Vehicle direct) {
        World w = l.getWorld();
        boolean prev = own;
        Entity before = culprit;
        own = true;
        culprit = source;
        try {
            w.createExplosion(l, (float) power, false, plugin.getConfig().getBoolean("break-blocks"), source != null && source.isValid() ? source : null);
        } finally {
            own = prev;
            culprit = before;
        }
        w.playSound(l, power >= 2.5 ? "modernwarfare:explosion.large" : "modernwarfare:explosion.small", SoundCategory.PLAYERS, (float) Math.min(10, 3 + power * 1.6), 0.94f + random.nextFloat() * 0.12f);
        if (power >= 2.5) {
            w.spawnParticle(Particle.EXPLOSION_EMITTER, l, 1, 0, 0, 0, 0, null, true);
            w.spawnParticle(Particle.CAMPFIRE_SIGNAL_SMOKE, l, (int) (power * 3), power / 4, 0.4, power / 4, 0.02, null, true);
        }
        splash(l, power, vehicleDamage, source, direct);
    }

    private void splash(Location l, double power, double dmg, Entity source, Vehicle direct) {
        double r = power * 1.6;
        for (Vehicle v : List.copyOf(plugin.vehicles().active())) {
            if (v == direct || v.removed() || v.world() != l.getWorld()) continue;          // 誘爆で先に消えていることがある
            double d = v.distance(l.toVector());
            if (d < r) v.damage(dmg * (1 - d / r), source, l.toVector());
        }
        plugin.throwables().shock(l, r, source);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) { if (!own) splash(e.getLocation(), 4, 160, null, null); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) { if (!own) splash(e.getBlock().getLocation().add(0.5, 0.5, 0.5), 5, 200, null, null); }

    /** 視線の先(cone 度以内)で最も中心に近い、誘導できる目標 */
    Target acquire(Location eye, Vector dir, Defs.Weapon w, UUID owner, Vehicle self, double cone, Target keep) {
        double best = Math.toRadians(cone);
        Target out = null;
        boolean air = w.homing() == Defs.Homing.AIR;
        Vector o = eye.toVector();
        for (Vehicle v : plugin.vehicles().active()) {
            if (v == self || v.world() != eye.getWorld() || v.airborne() != air || v.side != null && v.side == plugin.game().side(owner)) continue;
            double a = angle(o, dir, v.center(), w.lock());
            if (a > Math.toRadians(cone)) continue;
            if (keep != null && keep.vehicle == v) a *= 0.4;           // 捉えている目標を優先し、近くの別の目標へ移りにくくする
            if (a < best && sees(eye, v.center())) { best = a; out = new Target(v, null); }
        }
        double r = Math.min(w.lock(), 120);
        for (Entity e : eye.getWorld().getNearbyEntities(eye.clone().add(dir.clone().multiply(r / 2)), r / 2, r / 2, r / 2,
                x -> x instanceof LivingEntity && (air ? flyingMob(x) : x instanceof Enemy && !flyingMob(x) || !air && Boolean.TRUE.equals(plugin.game().hostile(x, owner))))) {
            Vector c = e.getBoundingBox().getCenter();
            double a = angle(o, dir, c, r) + 0.02;         // 車両を優先
            if (a < best && sees(eye, c)) { best = a; out = new Target(null, (LivingEntity) e); }
        }
        return out;
    }

    private static double angle(Vector o, Vector dir, Vector p, double range) {
        Vector d = p.clone().subtract(o);
        double l = d.length();
        return l < 4 || l > range ? 9 : d.angle(dir);
    }

    static boolean flyingMob(Entity e) { return e instanceof Flying || e instanceof Phantom || e instanceof Wither || e instanceof EnderDragon || e instanceof Blaze || e instanceof Vex; }

    boolean sees(Location eye, Vector p) {
        Vector d = p.clone().subtract(eye.toVector());
        double l = d.length();
        if (l < 0.5) return true;
        d.multiply(1 / l);
        if (plugin.throwables().smokeBetween(eye.getWorld(), eye.toVector(), p)) return false;
        return eye.getWorld().rayTraceBlocks(eye, d, Math.max(0.1, l - 1), FluidCollisionMode.NEVER, true) == null;
    }

    /** 自動兵器の目標 */
    LivingEntity hostile(Location eye, double range, UUID owner) {
        LivingEntity best = null;
        double bd = range * range;
        for (Entity e : eye.getWorld().getNearbyEntities(eye, range, range, range, x -> x instanceof LivingEntity && isHostile((LivingEntity) x, owner))) {
            double d = e.getLocation().distanceSquared(eye);
            if (d < bd && sees(eye, e.getBoundingBox().getCenter())) { bd = d; best = (LivingEntity) e; }
        }
        return best;
    }

    boolean isHostile(LivingEntity e, UUID owner) {
        Boolean match = plugin.game().hostile(e, owner);
        if (match != null) return match;
        if (e.isDead() || e instanceof ArmorStand || e.getScoreboardTags().contains("mw_corpse")) return false;
        if (e instanceof Enemy) return true;
        return e instanceof Player p && plugin.getConfig().getBoolean("autonomous.target-players") && !friendly(p, owner)
                && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE);
    }

    boolean friendly(Player p, UUID owner) {
        Boolean match = plugin.game().hostile(p, owner);
        if (match != null) return !match;
        if (owner == null || p.getUniqueId().equals(owner)) return true;
        String on = plugin.getServer().getOfflinePlayer(owner).getName();
        var team = plugin.getServer().getScoreboardManager().getMainScoreboard().getEntryTeam(p.getName());
        return on != null && team != null && team.hasEntry(on);
    }
}
