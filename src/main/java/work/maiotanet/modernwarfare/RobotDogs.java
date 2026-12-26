package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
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
 * 軍用ロボット犬。見えない飼いならし済みのオオカミに歩行・追従を任せ、3D パーツを乗客として載せる。
 * オオカミ本体がワールドに保存されるので、パーツは読み込み時に付け直す。
 */
public final class RobotDogs implements Listener {
    private static final String TYPE = "robot_dog";

    private static final class Dog {
        Wolf wolf;
        final Map<String, ItemDisplay> parts = new HashMap<>();
        double phase, next;
        int mag, reloadEnd = -1;
        float yaw, gunYaw, gunPitch;
        Location last;
        LivingEntity target;
        boolean waiting;            // 飼い主が無人機を操縦している間だけ、待たせている
    }

    private final ModernWarfarePlugin plugin;
    private final Map<UUID, Dog> dogs = new HashMap<>();
    private final NamespacedKey key;

    RobotDogs(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        key = plugin.key(TYPE);
    }

    boolean isDog(Entity e) { return e instanceof Wolf && e.getPersistentDataContainer().has(key, PersistentDataType.BYTE); }

    public Wolf create(Location at, Player owner, Double health) {
        Defs.VehicleDef d = plugin.defs().vehicles.get(TYPE);
        Wolf w = at.getWorld().spawn(at, Wolf.class, x -> {
            x.setAdult();
            x.setAgeLock(true);
            x.setBreed(false);
            x.setInvisible(true);
            x.setSilent(true);
            x.setPersistent(true);
            x.setRemoveWhenFarAway(false);
            x.setCustomName(Lang.server(d::name));
            if (owner != null) { x.setTamed(true); x.setOwner(owner); }
            x.getAttribute(Attribute.MAX_HEALTH).setBaseValue(d.health());
            x.getAttribute(Attribute.ARMOR).setBaseValue(8);
            x.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(0.36);
            x.setHealth(health == null ? d.health() : Math.max(1, Math.min(d.health(), health)));
            x.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        });
        adopt(w);
        return w;
    }

    private void adopt(Entity e) {
        if (!isDog(e) || dogs.containsKey(e.getUniqueId()) && dogs.get(e.getUniqueId()).wolf.isValid()) return;
        Defs.VehicleDef def = plugin.defs().vehicles.get(TYPE);
        if (def == null) return;
        Dog d = new Dog();
        d.wolf = (Wolf) e;
        d.yaw = e.getLocation().getYaw();
        d.last = e.getLocation();
        d.mag = def.weapons().isEmpty() ? 0 : def.weapons().getFirst().mag();
        Location l = e.getLocation();
        l.setYaw(0);
        l.setPitch(0);
        for (Defs.Part p : def.model().parts()) {
            ItemDisplay x = e.getWorld().spawn(l, ItemDisplay.class, i -> {
                i.setPersistent(false);
                i.setItemStack(plugin.ballistics().modelItem(p.model()));
                i.setInterpolationDuration(2);
                i.setViewRange(2);
            });
            e.addPassenger(x);
            d.parts.put(p.name(), x);
        }
        dogs.put(e.getUniqueId(), d);
    }

    void adoptLoaded() { for (World w : Bukkit.getWorlds()) w.getEntitiesByClass(Wolf.class).forEach(this::adopt); }

    @EventHandler public void onLoad(EntitiesLoadEvent e) { e.getEntities().forEach(this::adopt); }

    int count() { return dogs.size(); }

    void tick() {
        for (Dog d : new ArrayList<>(dogs.values())) {
            if (!d.wolf.isValid()) { drop(d); continue; }
            if (d.parts.values().stream().anyMatch(p -> !p.isValid())) {       // パーツが欠けたら付け直す
                drop(d);
                adopt(d.wolf);
                continue;
            }
            update(d);
        }
    }

    private void drop(Dog d) {
        d.parts.values().forEach(Entity::remove);
        dogs.remove(d.wolf.getUniqueId());
    }

    private void update(Dog d) {
        Defs.VehicleDef def = plugin.defs().vehicles.get(TYPE);
        Wolf w = d.wolf;
        Location l = w.getLocation();
        double moved = l.getWorld() == d.last.getWorld() ? Math.hypot(l.getX() - d.last.getX(), l.getZ() - d.last.getZ()) : 0;
        d.last = l;
        d.yaw = Vehicle.wrap(d.yaw + Math.max(-20, Math.min(20, Vehicle.wrap(l.getYaw() - d.yaw))));
        if (moved > 0.01) d.phase += Math.min(1.1, moved * 3.4);
        UUID owner = w.getOwner() == null ? null : w.getOwner().getUniqueId();
        fight(d, def, l, owner);
        // 無人機を操縦している間、飼い主の体は機体と一緒に動く。追いかけて行かないよう、その場で待たせる
        boolean away = owner != null && w.getOwner() instanceof Player p && p.isOnline() && plugin.vehicles().remote().active(p);
        if (away && !w.isSitting()) { w.setSitting(true); d.waiting = true; }
        else if (!away && d.waiting) { d.waiting = false; w.setSitting(false); }

        Quaternionf body = new Quaternionf().rotationY((float) Math.toRadians(-d.yaw));
        float down = w.isSitting() ? -0.22f : 0;
        for (Defs.Part p : def.model().parts()) {
            Vector v = p.pivot();
            Vector3f pos = body.transform(new Vector3f((float) -v.getX(), (float) v.getY() + down, (float) -v.getZ()));
            Quaternionf rot = new Quaternionf(body);
            if (p.role().equals("leg")) {
                boolean pair = p.name().equals("leg_fl") || p.name().equals("leg_br");       // 対角の脚を揃える
                float a = moved > 0.01 ? (float) (Math.sin(d.phase + (pair ? 0 : Math.PI)) * 0.55) : 0;
                if (w.isSitting()) a = p.name().startsWith("leg_f") ? -1.05f : 1.05f;
                rot.rotateX(a);
            } else if (p.role().equals("aim")) rot.rotateY((float) Math.toRadians(-d.gunYaw)).rotateX((float) Math.toRadians(d.gunPitch));
            ItemDisplay x = d.parts.get(p.name());
            pos.y -= (float) (x.getLocation().getY() - l.getY());
            Transformation old = x.getTransformation();
            if (old.getScale().x == (float) p.scale() && old.getTranslation().distanceSquared(pos) < 1e-6 && Math.abs(Vehicle.dot(old.getLeftRotation(), rot)) > 0.99999f) continue;
            x.setInterpolationDelay(0);
            x.setTransformation(new Transformation(pos, rot, new Vector3f((float) p.scale()), new Quaternionf()));
        }
    }

    private void fight(Dog d, Defs.VehicleDef def, Location l, UUID owner) {
        if (def.weapons().isEmpty()) return;
        Defs.Weapon wp = def.weapons().getFirst();
        int now = plugin.now();
        Location eye = l.clone().add(0, 0.95, 0);
        if (now % 8 == 0 || d.target != null && !d.target.isValid()) {
            d.target = plugin.ballistics().hostile(eye, def.range(), owner);
            // 飼い主が戦っている相手も狙う(味方とペットは除く)
            if (d.target == null && d.wolf.getTarget() instanceof LivingEntity t && !(t instanceof Player) && plugin.ballistics().sees(eye, t.getBoundingBox().getCenter())
                    && t.getLocation().distanceSquared(l) < def.range() * def.range()) d.target = t;
        }
        if (d.reloadEnd >= 0 && now >= d.reloadEnd) { d.reloadEnd = -1; d.mag = wp.mag(); }
        if (d.target == null) { d.gunYaw *= 0.85f; d.gunPitch *= 0.85f; return; }
        Vector to = d.target.getBoundingBox().getCenter().subtract(eye.toVector());
        if (to.lengthSquared() < 0.01) return;
        float wantYaw = Vehicle.wrap((float) Math.toDegrees(-Math.atan2(to.getX(), to.getZ())) - d.yaw);
        float wantPitch = (float) -Math.toDegrees(Math.atan2(to.getY(), Math.hypot(to.getX(), to.getZ())));
        float a = Vehicle.wrap(wantYaw - d.gunYaw), b = wantPitch - d.gunPitch;
        d.gunYaw = Vehicle.wrap(d.gunYaw + Math.max(-18, Math.min(18, a)));
        d.gunPitch += Math.max(-18, Math.min(18, b));
        if (Math.hypot(a, b) > 12 || now < d.next || d.reloadEnd >= 0) return;
        if (d.mag-- <= 0) { d.reloadEnd = now + wp.reload(); return; }
        d.next = now + wp.interval();
        Vector dir = to.normalize();
        plugin.ballistics().fire(eye.add(dir.clone().multiply(0.8)), dir, wp, 1, d.wolf, owner, null, null);
        l.getWorld().spawnParticle(Particle.SMALL_FLAME, eye, 1, 0, 0, 0, 0);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEntityEvent e) {
        if (!isDog(e.getRightClicked())) return;
        e.setCancelled(true);           // 餌・首輪・お座りなどオオカミ本来の操作は使わない
        if (e.getHand() != EquipmentSlot.HAND || ((Wolf) e.getRightClicked()).isDead()) return;
        Player p = e.getPlayer();
        Wolf w = (Wolf) e.getRightClicked();
        boolean mine = w.getOwner() != null && w.getOwner().getUniqueId().equals(p.getUniqueId());
        Defs.VehicleDef def = plugin.defs().vehicles.get(TYPE);
        Defs.ItemDef d = plugin.items().held(p);
        if (d != null && d.type().equals("repair")) {
            if (p.isSneaking()) {
                if (!mine && !p.hasPermission("modernwarfare.admin")) { Items.hud(p, ChatColor.RED + Lang.t("vehicle.owner-only")); return; }
                double hp = w.getHealth();
                remove(w);
                Items.giveOrDrop(p, plugin.items().packed(TYPE, hp, def.health(), null));
            } else if (w.getHealth() < def.health()) {
                w.setHealth(Math.min(def.health(), w.getHealth() + d.data().getDouble("heal", 200)));
                Items.consumeHand(p);
                p.getWorld().playSound(w.getLocation(), "modernwarfare:tool.repair", SoundCategory.PLAYERS, 0.9f, 1.1f);
            }
            return;
        }
        if (!mine) { Items.hud(p, ChatColor.GRAY + Lang.t("dog.status", def.name(), Math.round(w.getHealth()))); return; }
        w.setSitting(!w.isSitting());
        Items.hud(p, w.isSitting() ? ChatColor.YELLOW + Lang.t("dog.stay") : ChatColor.GREEN + Lang.t("dog.follow"));
        p.playSound(p, "modernwarfare:dog.command", SoundCategory.PLAYERS, 0.8f, w.isSitting() ? 0.8f : 1.1f);
    }

    private void remove(Wolf w) {
        Dog d = dogs.get(w.getUniqueId());
        if (d != null) drop(d);
        w.remove();
    }

    int clear() {
        int n = dogs.size();
        for (Dog d : new ArrayList<>(dogs.values())) remove(d.wolf);
        return n;
    }

    /** 閉じるワールドにいる犬を片付ける */
    private static boolean owned(Dog d, UUID owner) { return d.wolf.getOwner() != null && owner.equals(d.wolf.getOwner().getUniqueId()); }
    long owned(UUID owner) { return dogs.values().stream().filter(d -> owned(d, owner)).count(); }
    int clearOwned(org.bukkit.World w, UUID owner) {
        int n = 0;
        for (Dog d : new ArrayList<>(dogs.values())) if (d.wolf.getWorld() == w && owned(d, owner)) { remove(d.wolf); n++; }
        return n;
    }
    void clearWorld(org.bukkit.World w) { for (Dog d : new ArrayList<>(dogs.values())) if (d.wolf.getWorld() == w) remove(d.wolf); }

    @EventHandler public void onBreed(EntityBreedEvent e) { if (isDog(e.getMother()) || isDog(e.getFather())) e.setCancelled(true); }

    @EventHandler(ignoreCancelled = true)
    public void onHurt(EntityDamageEvent e) {
        if (!isDog(e.getEntity())) return;
        switch (e.getCause()) {
            case DROWNING, POISON, STARVATION, FREEZE -> e.setCancelled(true);      // 機械なので効かない
            default -> e.getEntity().getWorld().playSound(e.getEntity().getLocation(), "modernwarfare:dog.hurt", SoundCategory.NEUTRAL, 0.9f, 1);
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        if (!isDog(e.getEntity())) return;
        e.getDrops().clear();
        e.setDroppedExp(0);
        Dog d = dogs.get(e.getEntity().getUniqueId());
        if (d != null) drop(d);
        Location l = e.getEntity().getLocation().add(0, 0.5, 0);
        l.getWorld().spawnParticle(Particle.EXPLOSION, l, 1);
        l.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, l, 30, 0.4, 0.3, 0.4, 0.2);
        l.getWorld().playSound(l, "modernwarfare:explosion.small", SoundCategory.NEUTRAL, 2, 1.2f);
    }

    void shutdown() {
        dogs.values().forEach(d -> d.parts.values().forEach(Entity::remove));
        dogs.clear();
    }
}
