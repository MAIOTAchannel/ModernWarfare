package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Random;
import java.util.UUID;

/** NPC 兵士。体は Mannequin で、毎 tick 位置を決めて動かす */
final class Bot extends Fighter {
    /** ゲームのユーザー名風の名前。実在の人やアカウントとは関係ない */
    private static final List<String> NAMES = List.of(
            "xX_Falcon_Xx", "NoScope77", "GhostPepper", "Rusty_Nail", "SilentMoose", "tango_down42", "MrWaffles", "PixelRaider", "Kazuki_FPS", "nekomimi_07",
            "LazySniper", "Bravo6Actual", "StormBreaker9", "potato_soldier", "DustyBoots", "IronMango", "TacticalToast", "yamaneko222", "zer0gravity", "Night0wl_",
            "CptPancake", "Reload_Please", "campfire_dave", "ArcticFoxx", "SgtBiscuit", "mizuiro_neko", "Vortex_31", "BlueJay88", "HeadshotHenry", "Kuma3",
            "RocketRaccoonie", "quietstorm_", "OneTapTom", "Umibozu_X", "LeadFarmer99", "TurboTurtle", "BananaBandit", "shironeko_san", "Deadeye_Dan", "Wolfpack_12",
            "coffee_first", "SneakyPenguin", "hayate_xx", "JetLagged", "Mudskipper", "FlankerFrank", "tofu_master", "RedPanda_64", "Clutch_or_Kick", "Obsidian_Ray",
            "Mango_Lassi", "Smoke_n_Mirrors", "kurobuta55", "GrizzlyPaws", "AFK_Andy", "Tankbuster_T", "sakuramochi_z", "ColdBrew_", "Spud_Gunner", "CobaltKite",
            "Zipline_Zoe", "onigiri_boy", "Bulletproof_Ben", "NachoLibro", "Echo_Seven", "DrPepperoni", "Tumbleweed_", "Rikuto_0419", "Longshot_Lee", "GravelEater",
            "HotDrop_Hero", "MossyRock", "ramen_ouji", "Overcooked_", "Raven_Six", "wasabi_pea", "Frostbyte_x", "Sir_Lags_A_Lot", "Kestrel_9", "paper_tiger",
            "Wildcard_Will", "haru_no_kaze", "Pineapple_Pete", "Zulu_Niner", "Trigger_Tibby", "Shadow_Taco", "mugicha_500ml", "Blitz_Bunny", "Crouching_Carl",
            "Sandstorm_Sam", "Nori_maki", "LostMyKnife", "Badger_Bait", "Quickscope_Q", "SteelToad", "Midnight_Oil", "kitsune_udon", "Hammerhead_H", "Cloud_Nine_9",
            "Dropshot_Dee", "Viper_Lite", "Gyoza_Tank", "NoAmmoNoCry", "Ashen_One_", "pon_de_ring", "Marble_Fox", "Payload_Pat", "Skylark_77", "Cactus_Jackal",
            "RespawnRandy", "tanuki_ponpoko", "Copperhead_C", "Major_Mishap", "Lucky_Bamboo", "Foxhole_Fred", "yuzu_ponzu", "Thunder_Yak", "Bunkerboi", "Crispy_Bacon_",
            "Solo_Queue_Sue", "Hawkeye_Hiro", "Boomstick_Bo", "Polar_Bearing", "daifuku_mogu", "Rogue_Pigeon", "Spare_Mag", "Kernel_Panic_", "Ninja_Noodle",
            "Gopher_Broke", "Mochi_Bomb", "Static_Line", "tsuki_usagi", "Ember_Wolf", "Dizzy_Dingo", "Prone_Star", "Lone_Llama", "Kappa_Maki_", "Zigzag_Zed");

    /** 人と見分けるために名前の前に付ける印 */
    static final String AI = "(AI) ";

    /** 試合ごとに順番を変えた名前の一覧 */
    static List<String> names(Random r) { List<String> l = new java.util.ArrayList<>(NAMES); java.util.Collections.shuffle(l, r); return l; }

    final ModernWarfarePlugin plugin;
    final Match match;
    final Kit kit;
    final Random random = new Random();
    final double skill;
    Mannequin body;
    int respawnAt;
    // 射撃
    private String gun, launcher = "rocket_launcher";
    private Defs.Weapon weapon;
    private int ammo, reloadEnd = -1, burst, rest, spotted, launcherAt, grenadeAt, pose = -1;
    private double next;
    private Fighter target;
    private Vehicle armor;
    private Vector lastSeen;
    private Fighter memory;                 // 最後に見た敵。隠れている間も覚えておく
    private int seenAt = -1000, smokeAt;
    // 移動
    /** 前進 / 遮蔽へ走る / 遮蔽の陰 / 陰から出て撃つ */
    enum State { ADVANCE, DASH, HIDE, PEEK }
    State state = State.ADVANCE;
    int post = -1;                          // 隠れる(または拠点を守る)マス
    private int peek = -1, stateEnd, peeks, peekMax, seekAt, pushUntil, stationAt, exposed;
    private boolean low, open;              // low=伏せて隠れる低い遮蔽  open=近くに遮蔽が無く、動きながら撃つ
    private int[] path;
    Fighter help;                           // 助けに向かっている、倒れた味方
    private int helpAt, helpEnd;
    private boolean reviving;
    private int pathAt;
    private Vector vel = new Vector(), push;
    private double pace;
    private float yaw;
    private int dodge = -1, dodgeEnd, thinkAt;
    private Vector anchor;                  // 最後に進めた場所
    private int anchorAt;
    private double fall;
    // 操縦
    Vehicle vehicle;
    int seat;                               // 0=操縦席、1から銃座
    private int carStuck, reverseEnd, bail;

    Bot(ModernWarfarePlugin plugin, Match match, Side side, int no) {
        super(UUID.randomUUID(), AI + match.names.get(no % match.names.size()) + (no >= match.names.size() ? "_" + (no / match.names.size() + 1) : ""), side);
        this.plugin = plugin;
        this.match = match;
        kit = new Kit[]{Kit.ASSAULT, Kit.ENGINEER, Kit.SUPPORT, Kit.RECON, Kit.MEDIC}[new int[]{0, 4, 1, 2, 0, 3, 4, 1}[no % 8]];
        double base = plugin.getConfig().getDouble("game.bot-skill", 0.5);
        skill = Math.max(0.05, Math.min(1, base + (match.talent(side) + (random.nextDouble() - 0.5) * 0.1) * plugin.getConfig().getDouble("game.bot-skill-spread", 1)));
    }

    @Override LivingEntity entity() { return body; }

    void spawn(Location l) {
        Defs defs = plugin.defs();
        java.util.List<String> pool = defs.items.values().stream().filter(d -> d.type().equals("gun") && force().allows(d) && kit.guns.contains(d.data().getString("class", ""))
                && defs.weapons.get(d.id()).beam() == null).map(Defs.ItemDef::id).toList();
        gun = pool.isEmpty() ? kit.fallback : pool.get(random.nextInt(pool.size()));
        weapon = defs.weapons.get(gun);
        String heavy = force().first(defs, java.util.List.of("launcher"));
        launcher = heavy == null ? "rocket_launcher" : heavy;
        ammo = weapon.mag();
        reloadEnd = -1;
        burst = rest = 0;
        next = 0;
        target = null;
        armor = null;
        lastSeen = null;
        memory = null;
        hurtFrom = null;
        help = null;
        reviving = false;
        dodge = -1;
        anchor = null;
        pose = -1;
        advance();
        seekAt = pushUntil = stationAt = 0;
        yaw = l.getYaw();
        vel = new Vector();
        launcherAt = grenadeAt = smokeAt = plugin.now() + 100;
        body = l.getWorld().spawn(l, Mannequin.class, m -> {
            m.setPersistent(false);
            m.setGravity(false);
            m.setImmovable(true);
            Platform.hideDescription(m);
            m.setSilent(false);
            m.setCanPickupItems(false);
            skin(plugin, m, this);
            m.setCustomName(Lang.server(() -> side.chat + name + ChatColor.GRAY + " [" + kit.label() + "]"));       // 名札は皆が見るのでサーバーの言語
            m.setCustomNameVisible(true);
            m.addScoreboardTag("mw_bot");
        });
        EntityEquipment eq = body.getEquipment();
        eq.setHelmet(plugin.items().create(force().item(defs, "combat_helmet")));
        eq.setChestplate(plugin.items().create(force().item(defs, "light_vest")));
        hold(0);
        match.enlist(this, body);
        alive = true;
        protectUntil = plugin.now() + 40;
    }

    private Roster.Force force() { return match.roster.of(side); }

    private static void skin(ModernWarfarePlugin plugin, Mannequin m, Bot b) {
        Platform.skin(m, b.id, "mw_soldier", plugin.key("entity/soldier/" + b.force().skin() + "_" + b.kit.name().toLowerCase()));
    }

    /** その人の見た目にする(試合後の再生用) */
    static void dress(ModernWarfarePlugin plugin, Mannequin m, Fighter f) {
        Platform.hideDescription(m);
        EntityEquipment eq = m.getEquipment();
        Match game = f instanceof Bot b ? b.match : plugin.game().match();
        Roster.Force own = (game == null ? Roster.MODERN : game.roster).of(f.side);
        eq.setHelmet(plugin.items().create(own.item(plugin.defs(), "combat_helmet")));
        eq.setChestplate(plugin.items().create(own.item(plugin.defs(), "light_vest")));
        if (f instanceof Bot b) { skin(plugin, m, b); return; }
        if (f instanceof Trooper t && t.player() != null) Platform.skin(m, t.player());
        eq.setLeggings(uniform(org.bukkit.Material.LEATHER_LEGGINGS, f.side.color));
        eq.setBoots(uniform(org.bukkit.Material.LEATHER_BOOTS, f.side.color));
    }

    String gun() { return gun; }

    private void hold(int p) {
        if (p == pose || body == null) return;
        pose = p;
        ItemStack st = plugin.items().create(gun);
        if (st != null && p != 0) plugin.items().setPose(st, p);
        body.getEquipment().setItemInMainHand(st);
    }

    /** 仮死: その場にあおむけに倒れる。匍匐と見分けがつくようにする */
    void collapse() {
        target = null;
        armor = null;
        help = null;
        reviving = false;
        body.getEquipment().setItemInMainHand(null);
        pose = -1;
        Location l = body.getLocation();
        int c = match.nav.near(match.nav.cell(l.getX(), l.getZ()), false);
        if (c >= 0) { l.setY(Math.min(l.getY(), match.nav.y(c))); l.setPitch(0); body.teleport(l); }
        body.setFireTicks(0);
        body.setPose(Pose.SLEEPING);
    }

    void recover() {
        advance();
        vel = new Vector();
        fall = 0;
        ammo = weapon.mag();
        reloadEnd = -1;
        hold(0);
    }

    void remove() {
        leaveVehicle();
        alive = false;
        if (body != null) body.remove();
        body = null;
    }

    // ------------------------------------------------------------ 毎 tick
    void tick(int now) {
        if (!present()) return;
        if (now >= thinkAt) { thinkAt = now + 8 + random.nextInt(5); think(now); }
        if (target != null && !target.present()) { target = null; spotted = 0; }
        if (vehicle != null) { if (seat > 0) gun(now); else drive(now); return; }
        Location at = body.getLocation();
        boolean sees = target != null && target.present() && spotted > 0;
        move(at, now, sees);
        if (!present()) return;
        if (armor != null && !armor.alive()) armor = null;
        if (reloadEnd >= 0) {
            if (now >= reloadEnd) { reloadEnd = -1; ammo = weapon.mag(); at.getWorld().playSound(at, "modernwarfare:gun.reload_in", SoundCategory.PLAYERS, 0.7f, 1); }
        } else if (ammo <= 0) {
            reloadEnd = now + weapon.reload() + 10;
            at.getWorld().playSound(at, "modernwarfare:gun.reload_out", SoundCategory.PLAYERS, 0.7f, 1);
        }
        else if (state == State.HIDE && ammo < weapon.mag() * 0.5) ammo = 0;          // 陰にいるうちに弾倉を替える
        boolean hiding = state == State.HIDE && exposed < 6;
        if (armor != null && now >= launcherAt && !hiding && state != State.DASH) launch(now);
        else if (sees && !reviving && !hiding && (state != State.DASH || target.location().distanceSquared(at) < 18 * 18)) shoot(now);
        hold(sees || armor != null || vel.lengthSquared() < 0.03 ? 0 : 2);
        if (now - hurtAt > 160 && now % 20 == 0 && body.getHealth() < 20) body.setHealth(Math.min(20, body.getHealth() + 2));
    }

    /** クライアントは標準の設定で 64 ブロックより遠い NPC を描かない。歩兵どうしでは、プレイヤーから見えない距離で狙わない */
    private static final double SEEN = 62;

    /** 目標を選ぶ。見えている敵のうち近いもの */
    private void think(int now) {
        Location eye = body.getEyeLocation();
        double range = Math.min(110, weapon.range() * 0.8), bd = Double.MAX_VALUE;
        Fighter best = null;
        int checks = 0;
        for (Fighter f : match.enemies(side, eye, vehicle != null ? 120 : range)) {
            Vehicle v = plugin.vehicles().aboard(f.entity());
            if (f instanceof Trooper t && t.player().isInvisible() && (v == null || !v.exposed(v.seat(t.player())))) continue;
            if (v != null && plugin.vehicles().sheltered(f.entity())) continue;
            if (seat > 0 && !vehicle.covers(seat, f.location().toVector())) continue;                 // 銃座の射界の外
            Vector to = f.location().toVector().subtract(eye.toVector());
            double d = to.length();
            if (f instanceof Trooper && v == null && vehicle == null && d > SEEN) continue;
            if (vehicle == null && f != target && now - hurtAt > 40 && to.angle(look()) > Math.toRadians(60 + 30 * skill) && !hears(f, d, now)) continue;     // 背後は気づきにくい
            if (d >= bd || checks++ > 5) continue;
            if (visible(vehicle == null ? eye : vehicle.muzzle(seat), f)) { best = f; bd = d; }
        }
        if (best != target) spotted = best == null ? 0 : best == memory && now - seenAt < 200 ? -(int) (2 + (1 - skill) * 5) : -(int) (4 + (1 - skill) * 20);       // 反応の遅れ。見失った直後の敵には速い
        target = best;
        if (best != null) {
            memory = best;
            seenAt = now;
            lastSeen = best.entity().getEyeLocation().toVector();
            if (squad != null) { squad.contact = lastSeen; squad.contactAt = now; }
        }
        armor = null;
        if (vehicle != null || kit == Kit.ENGINEER) {
            double vd = vehicle != null ? 140 : 90;
            for (Vehicle v : plugin.vehicles().active()) {
                if (v.side == null || v.side == side || v.world() != eye.getWorld() || !v.manned()) continue;
                if (seat > 0 && (vehicle.mounts().get(seat).arm().w.vehicle() <= v.def().armor() || !vehicle.covers(seat, v.center()))) continue;
                double d = v.center().distance(eye.toVector());
                if (d < vd && d > 8 && plugin.ballistics().sees(vehicle == null ? eye : vehicle.muzzle(seat), v.center().add(new Vector(0, v.def().hei() / 2, 0)))) { armor = v; vd = d; }
            }
        }
        if (vehicle == null) toss(eye, now, bd);
    }

    /** 視界の外の相手に気づくか。プレイヤーには、発砲か近くでのダッシュで音を立てたときと、見失った直後だけ気づく */
    private boolean hears(Fighter f, double d, int now) {
        if (d > 12) return false;
        if (!(f instanceof Trooper t)) return true;
        return now - f.noiseAt < 30 || f == memory && now - seenAt < 40 || d < 7 && t.player().isSprinting() && !t.player().isSneaking() || t.player().isInsideVehicle();
    }

    /** 手りゅう弾は、見えている敵にはまれに、陰へ隠れた敵には積極的に投げる */
    private void toss(Location eye, int now, double seen) {
        if (lastSeen == null || now < grenadeAt || now - seenAt > 120 || state == State.DASH) return;
        Vector dir = lastSeen.clone().subtract(eye.toVector());
        double d = dir.length();
        if (d < 10 || d > 28 || random.nextInt(target != null ? 14 : 4) != 0) return;
        Vector up = eye.toVector().add(dir.clone().setY(0).normalize().multiply(2.5)).add(new Vector(0, 1.6, 0));
        if (!clear(eye.getWorld(), eye.toVector(), up)) return;                 // 目の前の壁に当たって戻ってくる
        for (Fighter f : match.fighters.values()) if (f.side == side && f.present() && f.location().toVector().distanceSquared(lastSeen) < 49) return;
        grenadeAt = now + 400 + random.nextInt(200);
        plugin.throwables().toss(body, force().item(plugin.defs(), "frag_grenade"), dir.normalize().multiply(0.55 + d * 0.025).setY(0.32 + d * 0.006));
    }

    private static boolean clear(org.bukkit.World w, Vector a, Vector b) {
        Vector d = b.clone().subtract(a);
        double l = d.length();
        return l < 0.05 || w.rayTraceBlocks(a.toLocation(w), d.multiply(1 / l), l, org.bukkit.FluidCollisionMode.NEVER, true) == null;
    }

    /** 相手の頭か胴に、壁にも煙にも遮られず弾が通るか */
    private boolean visible(Location eye, Fighter f) {
        Vector out = torso(f);
        if (out != null) return !plugin.throwables().smokeBetween(eye.getWorld(), eye.toVector(), out) && clear(eye.getWorld(), eye.toVector(), out);
        Vector e = f.entity().getEyeLocation().toVector();
        if (plugin.throwables().smokeBetween(eye.getWorld(), eye.toVector(), e)) return false;
        return clear(eye.getWorld(), eye.toVector(), e) || clear(eye.getWorld(), eye.toVector(), f.location().toVector().add(new Vector(0, f.entity().getHeight() * 0.62, 0)));
    }

    /** 銃座から身を出している相手の胴。ふつうに立っているなら null */
    private Vector torso(Fighter f) {
        Vehicle v = plugin.vehicles().aboard(f.entity());
        return v == null || !v.stationed() ? null : v.torso(f.entity());
    }

    private Vector look() {
        double r = Math.toRadians(yaw);
        return new Vector(-Math.sin(r), 0, Math.cos(r));
    }

    private void face(Vector to, float speed) {
        float want = (float) Math.toDegrees(Math.atan2(-to.getX(), to.getZ()));
        yaw = Vehicle.wrap(yaw + Math.max(-speed, Math.min(speed, Vehicle.wrap(want - yaw))));
    }

    /** 敵のほうへ向く。背後へは一瞬で振り返れず、腕前に応じて時間がかかる(180度で 0.6〜1 秒) */
    private void swing(Vector to, float speed) {
        float want = (float) Math.toDegrees(Math.atan2(-to.getX(), to.getZ()));
        face(to, Math.abs(Vehicle.wrap(want - yaw)) > 50 ? (float) (8 + 6 * skill) : speed);
    }

    void shove(Vector v) { push = v; }

    private void move(Location at, int now, boolean sees) {
        if (spotted < 0) spotted++;
        else if (target != null) spotted = 1;
        Nav nav = match.nav;
        int c = nav.cell(at.getX(), at.getZ());
        if (!nav.walkable(c)) {                         // 足場の外へ出たら近い足場へ戻す
            c = nav.near(c, false);
            if (c < 0) { match.kill(this, null); return; }
        }
        Flag goal = squad == null ? null : squad.goal;
        boolean hold = goal != null && goal.inside(at);
        pace = 0.23;
        Vector want = plan(nav, at, c, now, sees, goal, hold);
        double left = want == null ? 0 : want.length();
        if (left < 0.08) want = new Vector();
        else want.multiply(Math.min(pace, left) / left);
        for (Bot b : match.near(c)) if (b != this && b.present() && b.vehicle == null) {          // 味方と重ならないように少し離れる
            Location o = b.body.getLocation();
            double dx = at.getX() - o.getX(), dz = at.getZ() - o.getZ(), q = Math.hypot(dx, dz);
            if (q > 0.8) continue;
            if (q < 0.05) { double r = (id.hashCode() & 7) * Math.PI / 4; dx = Math.cos(r); dz = Math.sin(r); q = 1; }
            want.add(new Vector(dx / q * 0.09, 0, dz / q * 0.09));
            break;
        }
        vel.multiply(0.6).add(want.multiply(0.4));
        if (push != null) { vel = push; push = null; }              // 車両に押された
        double nx = at.getX() + vel.getX(), nz = at.getZ() + vel.getZ();
        int n = nav.cell(nx, nz);
        if (n != c && !nav.step(c, n, false)) {          // 片方の軸だけ進めるなら壁沿いに滑る
            if (nav.step(c, nav.cell(nx, at.getZ()), false)) { nz = at.getZ(); }
            else if (nav.step(c, nav.cell(at.getX(), nz), false)) { nx = at.getX(); }
            else { nx = nav.x(c) + 0.5 + (at.getX() - nav.x(c) - 0.5) * 0.7; nz = nav.z(c) + 0.5 + (at.getZ() - nav.z(c) - 0.5) * 0.7; }
            n = nav.cell(nx, nz);
        }
        if (!nav.walkable(n)) n = c;
        double bx = nav.x(n), bz = nav.z(n);                // 体(幅0.6)が隣の壁へめり込まないように
        if (nav.solid(n, 1, 0)) nx = Math.min(nx, bx + 0.69);
        if (nav.solid(n, -1, 0)) nx = Math.max(nx, bx + 0.31);
        if (nav.solid(n, 0, 1)) nz = Math.min(nz, bz + 0.69);
        if (nav.solid(n, 0, -1)) nz = Math.max(nz, bz + 0.31);
        double floor = nav.y(n), y = at.getY();
        if (y < floor) { y = Math.min(floor, y + 0.42); fall = 0; }
        else if (y > floor) { fall = Math.min(1.5, fall + 0.08); y = Math.max(floor, y - fall); }
        else fall = 0;
        boolean aim = sees && spotted >= 0 && !reviving;
        if (reviving) face(help.location().toVector().subtract(at.toVector()), 24);
        else if (aim) swing(target.location().toVector().subtract(at.toVector()), 24);
        else if (armor != null) face(armor.center().subtract(at.toVector()), 14);
        else if (vel.lengthSquared() > 0.002 && state != State.PEEK) face(vel, 16);
        else if (threat(now) != null) swing(threat(now).subtract(at.toVector()), 14);
        else if (lastSeen != null) face(lastSeen.clone().subtract(at.toVector()), 8);
        float pitch = 0;
        if (aim) {
            Vector d = target.entity().getEyeLocation().toVector().subtract(body.getEyeLocation().toVector());
            pitch = (float) -Math.toDegrees(Math.atan2(d.getY(), Math.hypot(d.getX(), d.getZ())));
        }
        boolean moved = Math.abs(nx - at.getX()) + Math.abs(nz - at.getZ()) + Math.abs(y - at.getY()) > 0.002;
        if (moved || Math.abs(Vehicle.wrap(at.getYaw() - yaw)) > 1 || Math.abs(at.getPitch() - pitch) > 1) {
            body.teleport(new Location(at.getWorld(), nx, y, nz, yaw, pitch));
            body.setRotation(yaw, pitch);
        }
        boolean still = vel.lengthSquared() < 0.006;
        Pose p = state == State.HIDE && low && still ? Pose.SWIMMING : still && (aim || reviving || state == State.HIDE || state == State.PEEK && low || hold) ? Pose.SNEAKING : Pose.STANDING;
        if (body.getPose() != p) body.setPose(p);
        // 同じ所から進めないまま続くなら動き直す。くぼみの中で押し合っていると動いて見えるので、速さではなく場所で見る
        if (anchor == null || anchor.distanceSquared(at.toVector()) > 2.25) { anchor = at.toVector(); anchorAt = now; }
        else if (goal == null || hold || state != State.ADVANCE) anchorAt = now;
        else if (now - anchorAt > (sees ? 200 : 60)) { anchorAt = now; dodge = -1; dodgeEnd = 0; teleportNear(nav, c); }
    }

    // ---- 遮蔽を使った動き
    private void advance() {
        state = State.ADVANCE;
        post = peek = -1;
        path = null;
        peeks = exposed = 0;
        open = false;
    }

    /** 弾が飛んでくる(と思われる)位置。無ければ null */
    private Vector threat(int now) {
        if (target != null && target.present() && spotted != 0) return target.entity().getEyeLocation().toVector();
        if (armor != null && armor.alive()) return armor.center();
        if (hurtFrom != null && now - hurtAt < 120 && hurtAt > seenAt) return hurtFrom.clone().add(new Vector(0, 1.5, 0));
        if (lastSeen != null && now - seenAt < 160) return lastSeen.clone();
        if (squad != null && squad.contact != null && now - squad.contactAt < 100 && squad.contact.distanceSquared(body.getLocation().toVector()) < 70 * 70) return squad.contact.clone();
        return null;
    }

    private Vector to(Nav nav, int k, Location at) { return new Vector(nav.x(k) + 0.5 - at.getX(), 0, nav.z(k) + 0.5 - at.getZ()); }

    /** 状態を進め、いま向かう方向と残りの距離を返す。速さは pace に入れる */
    private Vector plan(Nav nav, Location at, int c, int now, boolean sees, Flag goal, boolean hold) {
        Vector danger = threat(now);
        boolean hit = now - hurtAt < 8, pressed = sees || now - hurtAt < 60 || armor != null;
        reviving = false;
        if (help == null && now >= helpAt) {
            helpAt = now + 30 + random.nextInt(20);
            boolean medic = kit == Kit.MEDIC;
            if (!pressed || medic && now - hurtAt > 60) help = match.rescue.nearest(this, medic ? 38 : 22);
            if (help != null) {
                int k = nav.near(nav.cell(help.location().getX(), help.location().getZ()), false);
                Nav.Local near = nav.new Local(c, 40);
                // 上の階や水中など、足場から手の届かない所にいる人は助けに行けない
                boolean reach = k >= 0 && help.location().distanceSquared(new Location(at.getWorld(), nav.x(k) + 0.5, nav.y(k), nav.z(k) + 0.5)) < 1.8 * 1.8;
                if (!reach || near.steps(k) == Nav.FAR) { help = null; helpAt = now + 200; }
                else { advance(); path = near.path(k); pathAt = 0; helpEnd = now + 120 + path.length * 7; }
            }
        }
        if (help != null) {
            if (!help.down || now > helpEnd || !Rescue.allowed(this, help) || now - hurtAt < 8 && help.revive < 0.6) { help = null; helpAt = now + 60; path = null; }
            else {
                if (help.location().distanceSquared(at) < 1.9 * 1.9) { reviving = true; return null; }
                pace = 0.26;
                Vector v = walk(nav, at, c);
                if (v != null) return v;
                help = null;
                helpAt = now + 200;
            }
        }
        switch (state) {
            case DASH -> {
                pace = 0.27;
                Vector v = walk(nav, at, c);
                if (v != null && now < stateEnd) return v;
                if (v != null) { advance(); seekAt = now + 20; break; }
                state = State.HIDE;
                exposed = 0;
                stateEnd = now + 4 + random.nextInt(10);
                return to(nav, post, at);
            }
            case HIDE -> {
                exposed = sees ? exposed + 1 : 0;
                if (exposed > 12 && now >= seekAt && seek(nav, at, c, now, danger, goal, hold)) return walk(nav, at, c);        // 回り込まれた
                boolean busy = reloadEnd >= 0 || body.getHealth() < 6 && now - hurtAt < 80 || now - hurtAt < 8;
                if (busy || now < stateEnd) return to(nav, post, at);
                if (danger == null) { advance(); break; }
                if (peek < 0 || peeks >= peekMax) {                 // 1〜2度撃ったら前へ出る。拠点を守る間は持ち場に残る
                    if (!hold) { advance(); pushUntil = now + 90 + random.nextInt(80); break; }
                    peeks = 0;
                    if (peek < 0) stateEnd = now + 40;
                    if (peek < 0) return to(nav, post, at);
                }
                state = State.PEEK;
                thinkAt = now + (peek == post ? 2 : 6);             // 出たらすぐ索敵する
                peeks++;
                rest = Math.min(rest, now + 6);
                stateEnd = now + 80 + random.nextInt(70);
                return to(nav, peek, at);
            }
            case PEEK -> {
                pace = 0.2;
                boolean hurt = hit && body.getHealth() < 12;         // かすり傷では引っ込まず撃ち返す
                if (hurt || now >= stateEnd || ammo <= 0 || reloadEnd >= 0) {
                    state = State.HIDE;
                    exposed = 0;
                    stateEnd = now + (hurt ? 14 : 6) + random.nextInt(14);
                    return to(nav, post, at);
                }
                return to(nav, peek, at);
            }
            default -> { }
        }
        // 前進中: 撃たれるか敵を見つけたら遮蔽へ
        if (danger != null && pressed && now >= seekAt && (hit || now >= pushUntil)) {
            seekAt = now + 25 + random.nextInt(10);
            if (random.nextDouble() < (hit ? body.getHealth() > 12 ? 0.55 : 0 : 0.7) * (1.4 - 0.8 * skill)) pushUntil = now + 60 + random.nextInt(60);        // 隠れずに、撃ちながら進む
            else if (seek(nav, at, c, now, danger, goal, hold)) { pace = 0.27; Vector v = walk(nav, at, c); return v == null ? new Vector() : v; }
            else open = true;
            if (open && hit && now > smokeAt && at.toVector().distanceSquared(danger) > 225) {           // 隠れる所が無ければ煙幕を張る
                smokeAt = now + 900;
                Vector d = danger.clone().subtract(at.toVector()).setY(0).normalize();
                if (clear(at.getWorld(), body.getEyeLocation().toVector(), body.getEyeLocation().toVector().add(d.clone().multiply(3)))) plugin.throwables().toss(body, "smoke_grenade", d.multiply(0.6).setY(0.3));
            }
        }
        if (!pressed) open = false;
        if (open && sees && now >= pushUntil) {                     // 遮蔽の無い場所では止まらず左右へ動く
            path = null;
            if (dodge < 0 || now >= dodgeEnd || c == dodge) {
                dodge = -1;
                for (int i = 0; i < 6 && dodge < 0; i++) {
                    int k = nav.cell(at.getX() + (random.nextDouble() - 0.5) * 10, at.getZ() + (random.nextDouble() - 0.5) * 10);
                    if (straight(nav, c, k)) dodge = k;
                }
                dodgeEnd = now + 20 + random.nextInt(25);
            }
            pace = 0.19;
            return dodge < 0 ? null : to(nav, dodge, at);
        }
        if (goal == null) return null;
        if (hold) {                                                 // 拠点の中では、物陰の持ち場につく
            if (now >= stationAt) { stationAt = now + 160 + random.nextInt(200); station(nav, c, goal); }
            pace = 0.16;
            return walk(nav, at, c);
        }
        path = null;
        post = -1;
        stationAt = 0;
        Fighter lead = squad.leader();
        int[] f = lead instanceof Trooper && lead.present() && squad.order == null && lead.location().distanceSquared(at) > 144 ? match.follow(squad, lead) : null;
        if (f == null || f[c] == Nav.FAR) f = match.route(goal, false, squad.lane);
        if (f == null || f[c] == Nav.FAR) return null;
        int k = nav.follow(f, c, 2, false);
        if (k != c && !straight(nav, c, k)) k = nav.follow(f, c, 1, false);         // 折れ曲がった段差で、壁へまっすぐ向かわない
        return k == c ? null : to(nav, k, at).normalize();
    }

    /** path に沿った次の向き。着いたら null */
    private Vector walk(Nav nav, Location at, int c) {
        if (path == null) return null;
        while (pathAt < path.length && to(nav, path[pathAt], at).lengthSquared() < (pathAt == path.length - 1 ? 0.04 : 0.16)) pathAt++;
        if (pathAt >= path.length) { path = null; return null; }
        Vector v = to(nav, path[pathAt], at);
        if (v.lengthSquared() > 9) { path = null; return null; }           // 押し出されるなどで道から外れた
        return pathAt == path.length - 1 ? v : v.normalize();
    }

    private boolean taken(Nav nav, int k) {
        for (Fighter f : match.fighters.values()) if (f != this && f instanceof Bot b && b.side == side && b.post >= 0 && b.present() && Math.abs(nav.x(b.post) - nav.x(k)) < 2 && Math.abs(nav.z(b.post) - nav.z(k)) < 2) return true;
        return false;
    }

    private record Spot(int cell, int peek, boolean low, double score) {}

    /** 14マス以内で、敵の射線を切れて、そこから撃ち返せる場所を探して走り出す */
    private boolean seek(Nav nav, Location at, int c, int now, Vector danger, Flag goal, boolean hold) {
        if (danger == null) return false;
        seekAt = now + 25;
        final int r = 14;
        Nav.Local near = nav.new Local(c, r);
        int[] f = goal == null ? null : match.route(goal, false);
        java.util.List<Spot> spots = new java.util.ArrayList<>();
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
            int k = nav.cell(nav.x(c) + i + 0.5, nav.z(c) + j + 0.5);
            if (k < 0 || near.steps(k) == Nav.FAR || !nav.sheltered(k)) continue;
            double dx = danger.getX() - nav.x(k) - 0.5, dz = danger.getZ() - nav.z(k) - 0.5, far = Math.hypot(dx, dz);
            int cv = nav.cover(k, dx, dz);
            if (cv == 0 || far < 5) continue;
            int out = cv == 1 ? k : -1;
            if (cv == 2) {                              // 立って隠れる壁なら、撃つために出る隣のマス
                double best = Double.MAX_VALUE;
                for (int q = 0; q < 4; q++) {
                    int n = nav.cell(nav.x(k) + 0.5 + new int[]{1, -1, 0, 0}[q], nav.z(k) + 0.5 + new int[]{0, 0, 1, -1}[q]);
                    if (n < 0 || !nav.step(k, n, false) || !nav.step(n, k, false)) continue;
                    double ex = danger.getX() - nav.x(n) - 0.5, ez = danger.getZ() - nav.z(n) - 0.5;
                    if (nav.cover(n, ex, ez) == 2) continue;
                    double e = Math.hypot(ex, ez);
                    if (e < best) { best = e; out = n; }
                }
            }
            double score = near.steps(k) + (out < 0 ? 10 : 0) + (far < 9 ? 8 : 0) + random.nextDouble() * 2;
            if (f != null && f[k] != Nav.FAR && f[c] != Nav.FAR) score += (f[k] - f[c]) / 5.0 * 0.5;      // 目標に近づく遮蔽を好む
            if (hold && goal != null && !goal.inside(new Location(at.getWorld(), nav.x(k) + 0.5, nav.y(k), nav.z(k) + 0.5))) score += 12;
            spots.add(new Spot(k, out, cv == 1, score));
        }
        spots.sort(java.util.Comparator.comparingDouble(Spot::score));
        Spot pick = null;
        int tries = 0;
        for (Spot o : spots) {
            if (tries >= 8) break;
            if (taken(nav, o.cell)) continue;
            tries++;
            Vector foot = new Vector(nav.x(o.cell) + 0.5, nav.y(o.cell), nav.z(o.cell) + 0.5);
            if (clear(at.getWorld(), danger, foot.clone().add(new Vector(0, o.low ? 0.4 : 1.6, 0)))) continue;        // 実際には丸見え
            if (o.peek >= 0 && !clear(at.getWorld(), new Vector(nav.x(o.peek) + 0.5, nav.y(o.peek) + (o.low ? 1.27 : 1.6), nav.z(o.peek) + 0.5), danger)) {
                if (pick == null) pick = new Spot(o.cell, -1, o.low, o.score);             // 隠れるだけなら使える
                continue;
            }
            if (o.peek >= 0 || pick == null) pick = o;
            if (o.peek >= 0) break;
        }
        if (pick == null) return false;
        path = near.path(pick.cell);
        pathAt = 0;
        post = pick.cell;
        peek = pick.peek;
        low = pick.low;
        open = false;
        peeks = exposed = 0;
        peekMax = 1 + random.nextInt(2);
        state = State.DASH;
        stateEnd = now + 30 + path.length * 7;
        return true;
    }

    /** 拠点の中の持ち場。物陰を優先し、仲間と重ならない所 */
    private void station(Nav nav, int c, Flag goal) {
        Nav.Local near = nav.new Local(c, 14);
        int best = -1;
        double bs = Double.MAX_VALUE;
        for (int i = 0; i < 40; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * goal.radius * 0.85;
            int k = nav.cell(goal.at.getX() + Math.cos(a) * r, goal.at.getZ() + Math.sin(a) * r);
            if (k < 0 || near.steps(k) == Nav.FAR || !goal.inside(new Location(goal.at.getWorld(), nav.x(k) + 0.5, nav.y(k), nav.z(k) + 0.5))) continue;
            double score = (nav.sheltered(k) ? 0 : 10) + (taken(nav, k) ? 20 : 0) + random.nextDouble() * 6;
            if (score < bs) { bs = score; best = k; }
        }
        if (best < 0) return;
        post = best;
        path = near.path(best);
        pathAt = 0;
    }

    /** 孤立した足場に閉じ込められたとき、経路のある近くの足場へ移す */
    private void teleportNear(Nav nav, int c) {
        int[] f = match.route(squad.goal, false);
        if (f == null || f[c] != Nav.FAR) return;
        for (int i = 0; i < 200; i++) {
            int k = nav.cell(nav.x(c) + random.nextInt(25) - 12, nav.z(c) + random.nextInt(25) - 12);
            if (k >= 0 && f[k] != Nav.FAR) { body.teleport(new Location(body.getWorld(), nav.x(k) + 0.5, nav.y(k), nav.z(k) + 0.5, yaw, 0)); return; }
        }
    }

    private static boolean straight(Nav nav, int a, int b) {
        if (!nav.walkable(b)) return false;
        double dx = nav.x(b) - nav.x(a), dz = nav.z(b) - nav.z(a);
        int n = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dz)) * 2), p = a;
        for (int i = 1; i <= n; i++) {
            int c = nav.cell(nav.x(a) + 0.5 + dx * i / n, nav.z(a) + 0.5 + dz * i / n);
            if (c != p && !nav.step(p, c, false)) return false;
            p = c;
        }
        return true;
    }

    private void shoot(int now) {
        if (spotted < 0 || reloadEnd >= 0 || ammo <= 0 || now < rest || !target.present()) return;
        Location eye = body.getEyeLocation();
        Vector chest = target.entity().getLocation().add(0, target.entity().getHeight() * 0.62, 0).toVector(), head = target.entity().getEyeLocation().toVector(), out = torso(target);
        if (out != null) { chest = out; head = out.clone().add(new Vector(0, 0.25, 0)); }
        boolean torso = clear(eye.getWorld(), eye.toVector(), chest);
        if (!torso && !clear(eye.getWorld(), eye.toVector(), head)) return;                  // 壁は撃たない
        Vector to = (torso && random.nextDouble() > skill * skill * 0.67 ? chest : head).subtract(eye.toVector());
        if (to.lengthSquared() < 0.01) to = look().multiply(0.1);          // 相手と同じ場所に重なっている
        double d = to.length();
        if (to.clone().setY(0).angle(look()) > Math.toRadians(20)) return;
        if (next < now - 1) next = now;
        if (burst <= 0) burst = weapon.modes().getFirst().equals("auto") ? d < 20 ? 3 + random.nextInt(8) : d < 50 ? 3 + random.nextInt(3) : 2 + random.nextInt(2) : 1;
        double err = Math.toRadians((0.7 + (1 - skill) * 2.4) * (target.entity().getVelocity().setY(0).lengthSquared() > 0.02 ? 1.4 : 1));
        while (next < now + 1 && ammo > 0 && burst > 0) {
            Vector aim = to.clone().add(target instanceof Bot b ? b.vel.clone().multiply(d / weapon.speed()) : new Vector()).normalize();
            aim.setY(aim.getY() + weapon.gravity() * d / weapon.speed() / weapon.speed() / 2);
            aim.add(new Vector(random.nextGaussian(), random.nextGaussian() * 0.7, random.nextGaussian()).multiply(err * 0.6)).normalize();
            plugin.ballistics().fire(eye, aim, weapon, 0.5, body, id, null, null);
            eye.getWorld().spawnParticle(Particle.SMALL_FLAME, eye.clone().add(aim.clone().multiply(1.1)).subtract(0, 0.2, 0), 2, 0.02, 0.02, 0.02, 0.01);
            shotAt = noiseAt = now;
            next += weapon.interval();
            ammo--;
            burst--;
            protectUntil = 0;
        }
        if (burst <= 0) rest = now + (int) ((weapon.modes().getFirst().equals("auto") ? 8 + random.nextInt(18) : 4 + random.nextInt(8) + weapon.interval() * 0.3) * (1.4 - 0.8 * skill)) + (int) (d * 0.25);        // 遠いほど、下手なほど、狙い直しが長い
    }

    /** 工兵: 車両へロケット弾 */
    private void launch(int now) {
        Defs.Weapon w = plugin.defs().weapons.get(launcher);
        if (w == null) return;
        Location eye = body.getEyeLocation();
        Vector to = armor.center().subtract(eye.toVector());
        double d = to.length(), t = d / w.speed();
        if (to.clone().setY(0).angle(look()) > Math.toRadians(15)) return;
        to.add(armor.velocity().multiply(t)).setY(to.getY() + w.gravity() * t * t / 2);
        to.normalize().add(new Vector(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).multiply(0.02 * (1.6 - skill))).normalize();
        plugin.ballistics().fire(eye, to, w, 0.6, body, id, null, null);
        launcherAt = now + 200 + random.nextInt(100);
    }

    // ------------------------------------------------------------ 車両
    boolean board(Vehicle v) {
        if (!v.alive() || v.crew != null || v.driver() != null || v.side != null && v.side != side) return false;
        v.side = side;
        v.crew = this;
        climb(v, 0);
        return true;
    }

    /** 銃座につく */
    void man(Vehicle v, int at) {
        v.mounts().get(at).bot = this;
        climb(v, at);
    }

    private void climb(Vehicle v, int at) {
        seat = at;
        help = null;
        reviving = false;
        advance();
        vehicle = v;
        carStuck = 0;
        body.setInvisible(true);
        body.setCustomNameVisible(false);
        body.getEquipment().clear();
        pose = -1;
        bail = plugin.now() + 20 * 240;
        idle = 0;
    }

    private int idle;                       // 銃座で、操縦手がいないまま過ぎた時間

    /** 銃座での1tick。目標は think が射界の中から選ぶ */
    private void gun(int now) {
        Vehicle v = vehicle;
        if (!v.alive()) { vehicle = null; seat = 0; return; }
        body.teleport(v.location().add(0, 0.2, 0));
        idle = v.driver() == null && v.crew == null ? idle + 1 : 0;
        if (!v.airborne() && (idle > 200 || now > bail)) { leaveVehicle(); return; }
        if (spotted < 0) spotted++;
        Defs.Weapon w = v.mounts().get(seat).arm().w;
        Vector from = v.muzzle(seat).toVector(), aim = null, speed = new Vector();
        if (target != null && target.present() && spotted >= 0) {
            aim = torso(target);
            if (aim == null) aim = target.location().toVector().add(new Vector(0, 1, 0));
        } else if (armor != null && armor.alive()) { aim = armor.center(); speed = armor.velocity(); }
        if (aim == null) { v.order(seat, null, false); return; }
        double d = aim.distance(from), t = d / Math.max(1, w.speed());
        aim.add(speed.multiply(t)).add(new Vector(0, w.gravity() * t * t / 2, 0))
                .add(new Vector(random.nextGaussian(), random.nextGaussian() * 0.5, random.nextGaussian()).multiply((1.3 - skill) * (0.4 + d * 0.02)));
        v.order(seat, aim, (now + id.hashCode() & 63) < 34);              // 短い連射で区切る
    }

    void leaveVehicle() {
        if (vehicle == null) return;
        Vehicle v = vehicle;
        int was = seat;
        vehicle = null;
        seat = 0;
        if (was > 0) { v.order(was, null, false); v.mounts().get(was).bot = null; }
        else { v.crew = null; v.order(0, 0, null, false, 0); }
        if (body == null || !body.isValid()) return;
        body.setInvisible(false);
        body.setCustomNameVisible(true);
        body.getEquipment().setHelmet(plugin.items().create(force().item(plugin.defs(), "combat_helmet")));
        body.getEquipment().setChestplate(plugin.items().create(force().item(plugin.defs(), "light_vest")));
        int c = match.nav.near(match.nav.cell(v.location().getX() + 3, v.location().getZ()), false);
        if (c >= 0) body.teleport(new Location(body.getWorld(), match.nav.x(c) + 0.5, match.nav.y(c), match.nav.z(c) + 0.5));
        hold(0);
    }

    private void drive(int now) {
        Vehicle v = vehicle;
        if (!v.alive()) { vehicle = null; return; }
        Location at = v.location();
        body.teleport(at.clone().add(0, 0.2, 0));
        Vector aim = null;
        boolean fire = false;
        int arm = 0;
        if (v.arms().isEmpty()) {                                       // 銃座だけの車両。運転だけする
        } else if (armor != null && armor.alive()) {
            Defs.Weapon w = v.arms().getFirst().w;
            double t = armor.center().distance(v.muzzle().toVector()) / Math.max(1, w.speed());
            aim = armor.center().add(armor.velocity().multiply(t)).add(new Vector(0, w.gravity() * t * t / 2, 0));
            fire = true;
        } else if (target != null && target.present() && spotted >= 0) {
            arm = v.antiInfantry();
            Defs.Weapon w = v.arms().get(arm).w;
            double t = target.location().distance(v.muzzle()) / Math.max(1, w.speed());
            aim = target.entity().getLocation().add(0, w.explosion() > 0 ? 0.3 : 1, 0).toVector().add(new Vector(0, w.gravity() * t * t / 2, 0))
                    .add(new Vector(random.nextGaussian(), random.nextGaussian() * 0.4, random.nextGaussian()).multiply((1.3 - skill) * 0.9));
            fire = random.nextInt(4) > 0;
        }
        if (spotted < 0) spotted++;
        double want = 0, steer = 0;
        Flag goal = squad == null ? null : squad.goal;
        int[] f = goal == null ? null : match.route(goal, true);
        Nav nav = match.nav;
        int c = nav.near(nav.cell(at.getX(), at.getZ()), true);
        boolean near = goal != null && at.distanceSquared(goal.at) < Math.pow(goal.radius * 0.8, 2);
        if (f != null && c >= 0 && f[c] != Nav.FAR && !near && !(armor != null && now % 200 < 90)) {
            int k = nav.follow(f, c, 7, true);
            Vector to = new Vector(nav.x(k) + 0.5 - at.getX(), 0, nav.z(k) + 0.5 - at.getZ());
            if (to.lengthSquared() > 1) {
                float d = Vehicle.wrap((float) Math.toDegrees(Math.atan2(-to.getX(), to.getZ())) - v.yaw());
                steer = Math.max(-1, Math.min(1, d / 12));
                want = v.def().drive() == Defs.Drive.TRACKED ? Math.abs(d) < 35 ? 0.8 : 0 : Math.abs(d) < 90 ? 0.6 : 0.35;
            }
            if (now < reverseEnd) { want = -0.8; steer = -steer; }
            else if (want > 0 && v.velocity().setY(0).lengthSquared() < 0.002) { if (++carStuck > 50) { carStuck = 0; reverseEnd = now + 30; bail -= 700; } }
            else if (want > 0) carStuck = Math.max(0, carStuck - 2);
        }
        if (aim != null && Math.abs(v.excess()) > 1) {              // 砲が横を向けない車両は、車体ごと向ける
            steer = Math.signum(v.excess()) * Math.min(1, Math.abs(v.excess()) / 8);
            want = v.def().drive() == Defs.Drive.TRACKED ? 0 : 0.3;
        }
        v.order(want, steer, aim, fire, arm);
        if (now > bail || f != null && c >= 0 && f[c] == Nav.FAR && !near) leaveVehicle();
    }

    static final org.bukkit.NamespacedKey UNIFORM = new org.bukkit.NamespacedKey("modernwarfare", "uniform");

    static ItemStack uniform(Material m, Color c) {
        ItemStack st = new ItemStack(m);
        org.bukkit.inventory.meta.LeatherArmorMeta l = (org.bukkit.inventory.meta.LeatherArmorMeta) st.getItemMeta();
        l.setColor(c);
        l.setUnbreakable(true);
        l.setItemName(ChatColor.WHITE + Lang.t("bot.uniform"));
        l.getPersistentDataContainer().set(UNIFORM, org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
        st.setItemMeta(l);
        return st;
    }
}
