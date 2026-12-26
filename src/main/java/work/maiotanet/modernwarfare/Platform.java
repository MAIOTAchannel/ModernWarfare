package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.AttackRangeComponent;
import org.bukkit.inventory.meta.components.SwingAnimationComponent;
import org.bukkit.inventory.meta.components.ToolComponent;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerSkinPatch;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Consumer;

/** Spigot と Paper で名前や形が違う API を吸収する。Paper 用の部分は、Spigot の API だけでコンパイルできるようリフレクションで呼ぶ */
final class Platform {
    private Platform() { }

    static final boolean PAPER = paper();

    private static boolean paper() {
        try { Class.forName("io.papermc.paper.datacomponent.DataComponentTypes"); return true; } catch (ClassNotFoundException e) { return false; }
    }

    // ------------------------------------------------------------ ゲームルール(定数の名前が違うので、共通の ID で引く)
    @SuppressWarnings("unchecked")
    static <T> void rule(World w, String id, T v) {
        GameRule<T> r = (GameRule<T>) Registry.GAME_RULE.get(NamespacedKey.minecraft(id));
        if (r == null) throw new IllegalStateException("game rule: " + id);
        w.setGameRule(r, v);
    }

    static void off(World w, String... ids) { for (String id : ids) rule(w, id, false); }

    // ------------------------------------------------------------ ダメージ
    /** 爆発によるダメージか。Paper は、起こした者のいない爆発の原因を CUSTOM で知らせるので、ダメージの型も見る */
    static boolean explosion(EntityDamageEvent e) {
        EntityDamageEvent.DamageCause c = e.getCause();
        DamageType t = e.getDamageSource().getDamageType();
        return c == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION || c == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION || t == DamageType.EXPLOSION || t == DamageType.PLAYER_EXPLOSION;
    }

    // ------------------------------------------------------------ 人形
    /** 名札の下の「NPC」を隠す */
    static void hideDescription(Mannequin m) {
        if (!PAPER) { Spigot.hideDescription(m); return; }
        try { Mannequin.class.getMethod("setDescription", type("net.kyori.adventure.text.Component")).invoke(m, (Object) null); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** リソースパックの絵を肌にする */
    static void skin(Mannequin m, UUID id, String name, NamespacedKey texture) {
        if (!PAPER) { Spigot.skin(m, id, name, texture); return; }
        try {
            Object b = item("ResolvableProfile").getMethod("resolvableProfile").invoke(null);
            call(b, "ResolvableProfile$Builder", "uuid", UUID.class, id);
            call(b, "ResolvableProfile$Builder", "name", String.class, name);
            Class<?> key = type("net.kyori.adventure.key.Key");
            Consumer<Object> patch = s -> {
                try { call(s, "ResolvableProfile$SkinPatchBuilder", "body", key, texture); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
            };
            call(b, "ResolvableProfile$Builder", "skinPatch", Consumer.class, patch);
            profile(m, build(b));
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** プレイヤーの肌を写す */
    static void skin(Mannequin m, Player p) {
        if (!PAPER) { Spigot.skin(m, p); return; }
        try {
            Class<?> c = type("com.destroystokyo.paper.profile.PlayerProfile");
            Object f = null;
            for (Method x : Player.class.getMethods()) if (x.getName().equals("getPlayerProfile") && x.getReturnType() == c) f = x.invoke(p);
            profile(m, item("ResolvableProfile").getMethod("resolvableProfile", c).invoke(null, f));
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    private static void profile(Mannequin m, Object f) throws ReflectiveOperationException { Mannequin.class.getMethod("setProfile", item("ResolvableProfile")).invoke(m, f); }

    // ------------------------------------------------------------ 銃の部品
    /** 攻撃の届く範囲を reach だけにし、腕振りを消し、ブロックを壊せなくする */
    static void gun(ItemStack st, float reach) {
        if (!PAPER) { Spigot.gun(st, reach); return; }
        try {
            Object r = item("AttackRange").getMethod("attackRange").invoke(null);
            for (String n : new String[]{"minReach", "maxReach", "minCreativeReach", "maxCreativeReach"}) call(r, "AttackRange$Builder", n, float.class, reach);
            call(r, "AttackRange$Builder", "hitboxMargin", float.class, 0f);
            data(st, "ATTACK_RANGE", r);
            Object s = item("SwingAnimation").getMethod("swingAnimation").invoke(null);
            Class<?> kind = item("SwingAnimation$Animation");
            call(s, "SwingAnimation$Builder", "type", kind, kind.getField("NONE").get(null));
            data(st, swing(), s);
            Object t = item("Tool").getMethod("tool").invoke(null);
            call(t, "Tool$Builder", "defaultMiningSpeed", float.class, 0f);
            call(t, "Tool$Builder", "damagePerBlock", int.class, 0);
            call(t, "Tool$Builder", "canDestroyBlocksInCreative", boolean.class, false);
            data(st, "TOOL", t);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** 腕振りの部品の名前。26.3 で SWING_ANIMATION から ATTACK_ANIMATION に変わった */
    private static String swing() throws ClassNotFoundException {
        try { type("io.papermc.paper.datacomponent.DataComponentTypes").getField("ATTACK_ANIMATION"); return "ATTACK_ANIMATION"; } catch (NoSuchFieldException e) { return "SWING_ANIMATION"; }
    }

    private static void data(ItemStack st, String kind, Object builder) throws ReflectiveOperationException {
        Object k = type("io.papermc.paper.datacomponent.DataComponentTypes").getField(kind).get(null);
        ItemStack.class.getMethod("setData", type("io.papermc.paper.datacomponent.DataComponentType$Valued"), type("io.papermc.paper.datacomponent.DataComponentBuilder")).invoke(st, k, builder);
    }

    private static Object build(Object b) throws ReflectiveOperationException { return type("io.papermc.paper.datacomponent.DataComponentBuilder").getMethod("build").invoke(b); }
    private static void call(Object o, String owner, String name, Class<?> arg, Object v) throws ReflectiveOperationException { item(owner).getMethod(name, arg).invoke(o, v); }
    private static Class<?> item(String n) throws ClassNotFoundException { return type("io.papermc.paper.datacomponent.item." + n); }
    private static Class<?> type(String n) throws ClassNotFoundException { return Class.forName(n); }

    /** Spigot だけにあるクラスを使う部分。Paper では読み込まない */
    private static final class Spigot {
        static void hideDescription(Mannequin m) { m.setHideDescription(true); }

        static void skin(Mannequin m, UUID id, String name, NamespacedKey texture) {
            PlayerProfile p = Bukkit.createPlayerProfile(id, name);
            PlayerSkinPatch s = p.getSkinPatch();
            s.setTexturePatch(texture);
            p.setSkinPatch(s);
            m.setPlayerProfile(p);
        }

        static void skin(Mannequin m, Player p) { m.setPlayerProfile(p.getPlayerProfile()); }

        static void gun(ItemStack st, float reach) {
            ItemMeta m = st.getItemMeta();
            AttackRangeComponent r = m.getAttackRange();
            r.setMinReach(reach);
            r.setMaxReach(reach);
            r.setMinCreativeReach(reach);
            r.setMaxCreativeReach(reach);
            r.setHitboxMargin(0);
            m.setAttackRange(r);
            SwingAnimationComponent sw = m.getSwingAnimation();
            sw.setType(SwingAnimationComponent.Type.NONE);
            m.setSwingAnimation(sw);
            ToolComponent t = m.getTool();
            t.setDefaultMiningSpeed(0);
            t.setDamagePerBlock(0);
            t.setCanDestroyBlocksInCreative(false);
            m.setTool(t);
            st.setItemMeta(m);
        }
    }
}
