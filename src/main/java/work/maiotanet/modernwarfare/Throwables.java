package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 手りゅう弾・C4・地雷・煙幕 */
public final class Throwables implements Listener {
    private static final class Thrown {
        Defs.ItemDef def;
        World world;
        Vector pos, vel, spin = new Vector(0, 0, 1);
        ItemDisplay display;
        Entity owner;
        int fuse;
        boolean stuck, dead;
    }

    private record Cloud(World world, Vector pos, double radius, int end, boolean fire, Entity owner, List<ItemDisplay> puffs) {}

    private final ModernWarfarePlugin plugin;
    private final List<Thrown> thrown = new ArrayList<>();
    private final List<Cloud> clouds = new ArrayList<>();
    private final List<ItemDisplay> mines = new ArrayList<>();
    private final NamespacedKey mineKey;

    Throwables(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        mineKey = plugin.key("mine");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() == Action.PHYSICAL) return;
        Player p = e.getPlayer();
        Defs.ItemDef d = plugin.items().held(p);
        if (d == null || !p.hasPermission("modernwarfare.use") || plugin.vehicles().controlling(p) != null) return;
        boolean right = e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK;
        if (d.type().equals("throwable")) {
            e.setCancelled(true);
            boolean c4 = "c4".equals(d.data().getString("effect"));
            if (right) {
                if (p.hasCooldown(p.getInventory().getItemInMainHand())) return;
                p.setCooldown(p.getInventory().getItemInMainHand(), 12);
                launch(p, d);
                Items.consumeHand(p);
            } else if (c4) detonate(p);
        } else if (d.type().equals("mine") && e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            e.setCancelled(true);
            if (e.getBlockFace() == BlockFace.UP) {
                Location l = e.getClickedBlock().getLocation().add(0.5, e.getClickedBlock().getBoundingBox().getHeight(), 0.5);
                if (e.getClickedBlock().getRelative(BlockFace.UP).isPassable() && mines.stream().noneMatch(m -> m.getWorld() == l.getWorld() && m.getLocation().distanceSquared(l) < 0.8)) {
                    placeMine(p.getUniqueId(), l);
                    Items.consumeHand(p);
                }
            }
        }
    }

    private void launch(Player p, Defs.ItemDef d) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        throwAt(p, d, eye.add(dir.clone().multiply(0.4)), dir.multiply(p.isSneaking() ? 0.35 : d.id().equals("c4") ? 0.7 : 1.25).add(new Vector(0, 0.08, 0)));
        p.getWorld().playSound(p.getLocation(), "modernwarfare:grenade.throw", SoundCategory.PLAYERS, 1, 1);
    }

    void toss(org.bukkit.entity.LivingEntity owner, String id, Vector vel) {
        Defs.ItemDef d = plugin.defs().items.get(id);
        if (d != null) throwAt(owner, d, owner.getEyeLocation(), vel);
    }

    void throwAt(Entity owner, Defs.ItemDef d, Location from, Vector vel) {
        Thrown t = new Thrown();
        t.def = d;
        t.world = from.getWorld();
        t.pos = from.toVector();
        t.vel = vel;
        t.owner = owner;
        t.fuse = d.id().equals("c4") ? Integer.MAX_VALUE : d.data().getInt("fuse", 40);
        t.display = plugin.ballistics().display(from, d.id(), t.spin, 1.5);
        t.display.setBrightness(null);
        thrown.add(t);
    }

    void detonate(Player p) {
        int n = 0;
        for (Thrown t : thrown) if (!t.dead && t.def.id().equals("c4") && t.owner.getUniqueId().equals(p.getUniqueId())) { t.fuse = ++n * 2; }
        Items.hud(p, n > 0 ? ChatColor.RED + Lang.t("throwable.detonate", n) : ChatColor.GRAY + Lang.t("throwable.no-c4"));
        p.playSound(p, "modernwarfare:grenade.detonator", SoundCategory.PLAYERS, 1, 1);
    }

    /** 爆風での誘爆 */
    void shock(Location l, double r, Entity source) {
        for (Thrown t : thrown) {
            if (!t.dead && t.def.id().equals("c4") && t.world == l.getWorld() && t.pos.distanceSquared(l.toVector()) < r * r) t.fuse = Math.min(t.fuse, 3);
        }
        for (ItemDisplay m : List.copyOf(mines)) {
            if (m.isValid() && m.getWorld() == l.getWorld() && m.getLocation().distanceSquared(l) < r * r) Bukkit.getScheduler().runTaskLater(plugin, () -> blow(m), 3);
        }
    }

    void tick() {
        for (Thrown t : List.copyOf(thrown)) move(t);
        thrown.removeIf(t -> {
            if (t.dead) t.display.remove();
            return t.dead;
        });
        clouds.removeIf(c -> { if (plugin.now() < c.end) return false; c.puffs.forEach(Entity::remove); return true; });
        for (Cloud c : clouds) cloud(c);
        if (plugin.now() % 3 == 0) mines();
    }

    private void move(Thrown t) {
        if (!t.display.isValid()) {
            if (!t.stuck || !t.def.id().equals("c4")) { t.dead = true; return; }
            if (!t.world.isChunkLoaded(t.pos.getBlockX() >> 4, t.pos.getBlockZ() >> 4)) return;      // 設置済みの C4 は読み込まれるまで待つ
            t.display = plugin.ballistics().display(t.pos.toLocation(t.world), t.def.id(), t.spin, 1.5);
            t.display.setBrightness(null);
        }
        if (--t.fuse <= 0) { t.dead = true; burst(t); return; }
        if (t.stuck) {
            if (t.def.id().equals("c4") && plugin.now() % 20 == 0) t.world.spawnParticle(Particle.DUST, t.pos.toLocation(t.world).add(0, 0.15, 0), 1, 0, 0, 0, 0, new Particle.DustOptions(org.bukkit.Color.RED, 0.5f));
            return;
        }
        t.vel.setY(t.vel.getY() - 0.05);
        double len = t.vel.length();
        Vector dir = t.vel.clone().normalize();
        if (len > 1e-4) {
            RayTraceResult r = t.world.rayTraceBlocks(t.pos.toLocation(t.world), dir, len + 0.08, FluidCollisionMode.NEVER, true);
            if (r != null && r.getHitBlockFace() != null) {
                Vector n = r.getHitBlockFace().getDirection();
                t.pos = r.getHitPosition().add(n.clone().multiply(0.08));
                if (t.def.id().equals("c4")) { t.stuck = true; t.vel.zero(); }
                else {
                    t.vel.subtract(n.clone().multiply(2 * t.vel.dot(n))).multiply(0.42);
                    if (len > 0.2) t.world.playSound(t.pos.toLocation(t.world), "modernwarfare:grenade.bounce", SoundCategory.PLAYERS, 0.8f, 1);
                    if (n.getY() > 0.5 && t.vel.length() < 0.12) { t.stuck = true; t.vel.zero(); }
                }
            } else t.pos.add(t.vel);
        }
        if (!t.stuck) t.spin.rotateAroundX(0.5).rotateAroundY(0.2);
        plugin.ballistics().place(t.display, t.pos, t.spin, 1.5);
        String fx = t.def.data().getString("effect", "");
        if (fx.equals("smoke") && t.fuse % 2 == 0) t.world.spawnParticle(Particle.SMOKE, t.pos.toLocation(t.world), 1, 0, 0, 0, 0.01);
    }

    private void burst(Thrown t) {
        Location l = t.pos.toLocation(t.world).add(0, 0.2, 0);
        double power = t.def.data().getDouble("power", 3);
        int dur = t.def.data().getInt("duration", 100);
        switch (t.def.data().getString("effect", "frag")) {
            case "smoke" -> smoke(l, power, dur, t.owner);
            case "fire" -> {
                clouds.add(new Cloud(t.world, l.toVector(), power, plugin.now() + dur, true, t.owner, List.of()));
                t.world.playSound(l, "modernwarfare:grenade.fire", SoundCategory.PLAYERS, 2, 1);
            }
            case "flash" -> flash(l, power, dur);
            case "c4" -> plugin.ballistics().explode(l, power, t.owner, 550, null);
            default -> {
                plugin.ballistics().explode(l, power, t.owner, 40, null);
                t.world.spawnParticle(Particle.CRIT, l, 60, 0.3, 0.3, 0.3, 1.2);
            }
        }
    }

    void smoke(Location l, double r, int dur, Entity by) {
        clouds.add(new Cloud(l.getWorld(), l.toVector(), r, plugin.now() + dur, false, by, puffs(l, r)));
        l.getWorld().playSound(l, "modernwarfare:grenade.smoke", SoundCategory.PLAYERS, 2, 1);
    }

    private void flash(Location l, double r, int dur) {
        l.getWorld().spawnParticle(Particle.FIREWORK, l, 80, 0.1, 0.1, 0.1, 0.4, null, true);
        l.getWorld().playSound(l, "modernwarfare:grenade.flash", SoundCategory.PLAYERS, 5, 1);
        for (Entity e : l.getWorld().getNearbyEntities(l, r, r, r, x -> x instanceof LivingEntity && !(x instanceof ArmorStand))) {
            LivingEntity le = (LivingEntity) e;
            Location eye = le.getEyeLocation();
            Vector to = l.toVector().subtract(eye.toVector());
            if (to.lengthSquared() > r * r || plugin.items().wearing(le, "gas_mask") || !plugin.ballistics().sees(eye, l.toVector())) continue;
            boolean facing = to.lengthSquared() < 4 || to.angle(eye.getDirection()) < Math.toRadians(75);
            int t = facing ? dur : dur / 3;
            le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, t, 0));
            le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, t, 2));
            if (le instanceof Mob m) m.setTarget(null);
            if (le instanceof Player p) p.playSound(p, "modernwarfare:grenade.tinnitus", SoundCategory.PLAYERS, 1, 1);
        }
    }

    private static final int PUFFS = 26, RISE = 30, FADE = 50;

    /** 煙の塊。粒だけでは薄く、画面の設定でも減るので、大きな煙の絵を球状に重ねて向こうを見えなくする */
    private List<ItemDisplay> puffs(Location l, double r) {
        List<ItemDisplay> out = new ArrayList<>();
        for (int i = 0; i < PUFFS; i++) {
            // 球面に偏りなく並べる。内側に数個、残りは外側
            double k = i < 6 ? 0.25 : 0.62, y = 1 - 2 * (i + 0.5) / PUFFS, a = i * 2.39996, q = Math.sqrt(1 - y * y);
            Location at = l.clone().add(Math.cos(a) * q * r * k, r * 0.35 + y * r * 0.45, Math.sin(a) * q * r * k);
            at.setYaw(0);
            at.setPitch(0);
            int n = i;
            out.add(l.getWorld().spawn(at, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(plugin.ballistics().modelItem("smoke_puff_" + n % 3));
                d.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                d.setViewRange(4);
                d.setShadowRadius(0);
                swell(d, 0.05, n, 0);
            }));
        }
        return out;
    }

    private static void swell(ItemDisplay d, double size, double turn, int ticks) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf().rotationZ((float) turn), new org.joml.Vector3f((float) size), new org.joml.Quaternionf()));
    }

    /** 広がる・ゆっくり渦を巻く・消える */
    private void billow(Cloud c) {
        int left = c.end - plugin.now(), i = 0;
        if (left == FADE) for (ItemDisplay d : c.puffs) swell(d, 0.05, i++, FADE);
        else if (left > FADE && c.puffs.stream().anyMatch(d -> d.getInterpolationDuration() == 0)) for (ItemDisplay d : c.puffs) { swell(d, c.radius * (0.95 + i % 4 * 0.08), i + 0.3, RISE); i++; }
        else if (left > FADE + 60 && left % 60 == 0) for (ItemDisplay d : c.puffs) { swell(d, c.radius * (0.95 + (i + left / 60) % 4 * 0.08), i + left / 60 * (i % 2 == 0 ? 0.35 : -0.35), 60); i++; }
    }

    private void cloud(Cloud c) {
        Location l = c.pos.toLocation(c.world);
        if (!c.world.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) return;
        double r = c.radius;
        if (c.fire) {
            c.world.spawnParticle(Particle.FLAME, l, 14, r * 0.45, 0.1, r * 0.45, 0.02);
            c.world.spawnParticle(Particle.LAVA, l, 1, r * 0.4, 0.1, r * 0.4);
        } else {
            billow(c);
            c.world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, l.clone().add(0, r * 0.3, 0), 6, r * 0.45, r * 0.3, r * 0.45, 0.004, null, true);
        }
        if (plugin.now() % 10 != 0) return;
        for (Entity e : c.world.getNearbyEntities(l, r, c.fire ? 1.5 : r, r, x -> x instanceof LivingEntity && !(x instanceof ArmorStand))) {
            LivingEntity le = (LivingEntity) e;
            Vehicle v = plugin.vehicles().riding(le);
            if (v != null && v.sheltered(v.seat(e))) continue;
            if (c.fire) {
                le.setFireTicks(Math.max(le.getFireTicks(), 60));
                Ballistics.damage(le, 2, c.owner);
            } else if (!plugin.items().wearing(le, "gas_mask")) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0, true, false));
                if (le instanceof Mob m) m.setTarget(null);
            }
        }
    }

    boolean smokeBetween(World w, Vector a, Vector b) {
        for (Cloud c : clouds) {
            if (c.fire || c.world != w) continue;
            Vector ab = b.clone().subtract(a);
            double t = Math.max(0, Math.min(1, c.pos.clone().subtract(a).dot(ab) / Math.max(1e-9, ab.lengthSquared())));
            if (a.clone().add(ab.multiply(t)).distanceSquared(c.pos) < c.radius * c.radius * 0.8) return true;
        }
        return false;
    }

    // ---- 地雷(表示エンティティ自体に所有者を保存し、再起動後も残る) ----
    ItemDisplay placeMine(UUID owner, Location l) {
        ItemDisplay d = plugin.ballistics().display(l, "landmine", new Vector(0, 0, 1), 1);
        d.setPersistent(true);
        d.setBrightness(null);
        d.getPersistentDataContainer().set(mineKey, PersistentDataType.STRING, owner.toString());
        l.getWorld().playSound(l, "modernwarfare:mine.place", SoundCategory.PLAYERS, 1, 1);
        mines.add(d);
        return d;
    }

    private void adopt(Entity e) {
        if (e instanceof ItemDisplay d && d.getPersistentDataContainer().has(mineKey, PersistentDataType.STRING) && !mines.contains(d)) mines.add(d);
    }

    void adoptLoaded() { for (World w : Bukkit.getWorlds()) w.getEntitiesByClass(ItemDisplay.class).forEach(this::adopt); }

    @EventHandler public void onLoad(EntitiesLoadEvent e) { e.getEntities().forEach(this::adopt); }

    private void mines() {
        mines.removeIf(m -> !m.isValid());
        for (ItemDisplay m : List.copyOf(mines)) {
            UUID owner = UUID.fromString(m.getPersistentDataContainer().get(mineKey, PersistentDataType.STRING));
            Location l = m.getLocation();
            for (Vehicle v : plugin.vehicles().active()) {
                if (v.world() == l.getWorld() && v.def().ground() && !owner.equals(v.owner()) && (v.side == null || v.side != plugin.game().side(owner)) && v.distance(l.toVector()) < 0.6) { blow(m); break; }
            }
            if (!m.isValid()) continue;
            for (Entity e : m.getWorld().getNearbyEntities(l, 0.6, 0.7, 0.6, x -> x instanceof LivingEntity && !(x instanceof ArmorStand))) {
                if (e instanceof Player p) {
                    if (p.getGameMode() == org.bukkit.GameMode.SPECTATOR || plugin.vehicles().riding(p) != null) continue;
                    if (p.getUniqueId().equals(owner)) {
                        if (p.isSneaking()) {
                            m.remove();
                            Lang.as(p, () -> Items.giveOrDrop(p, plugin.items().create("landmine")));
                            break;
                        }
                        continue;
                    }
                    if (plugin.ballistics().friendly(p, owner)) continue;
                }
                if (plugin.dogs().isDog(e) || Boolean.FALSE.equals(plugin.game().hostile(e, owner))) continue;
                blow(m);
                break;
            }
        }
    }

    private void blow(ItemDisplay m) {
        if (!m.isValid()) return;
        Player owner = Bukkit.getPlayer(UUID.fromString(m.getPersistentDataContainer().get(mineKey, PersistentDataType.STRING)));
        Location l = m.getLocation().add(0, 0.2, 0);
        m.remove();
        Defs.ItemDef d = plugin.defs().items.get("landmine");
        plugin.ballistics().explode(l, d == null ? 4 : d.data().getDouble("power", 4), owner, 350, null);
    }

    int clearMines() {
        int n = mines.size();
        mines.forEach(Entity::remove);
        mines.clear();
        return n;
    }

    int count() { return thrown.size(); }

    /** 閉じるワールドにある投擲物・煙・地雷を片付ける */
    void clearWorld(World w) {
        for (Thrown t : thrown) if (t.world == w) { t.dead = true; t.display.remove(); }
        thrown.removeIf(t -> t.dead);
        clouds.removeIf(c -> { if (c.world() != w) return false; c.puffs.forEach(Entity::remove); return true; });
        for (ItemDisplay m : List.copyOf(mines)) if (m.getWorld() == w) m.remove();
        mines.removeIf(m -> !m.isValid());
    }

    void shutdown() {
        clouds.forEach(c -> c.puffs.forEach(Entity::remove));
        clouds.clear();
        thrown.forEach(t -> t.display.remove());
        thrown.clear();
    }
}
