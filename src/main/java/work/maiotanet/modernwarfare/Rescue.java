package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Collection;
import java.util.List;

/** 仮死と蘇生。倒れた人は、同じ分隊の仲間か衛生兵がしゃがんで寄り添うと起き上がる */
final class Rescue {
    static final double REACH = 2.5;

    private final ModernWarfarePlugin plugin;
    private final Match match;

    Rescue(ModernWarfarePlugin plugin, Match match) {
        this.plugin = plugin;
        this.match = match;
    }

    private double conf(String k, double d) { return plugin.getConfig().getDouble("game.downed." + k, d); }

    static boolean medic(Fighter f) { return f instanceof Trooper t ? t.kit == Kit.MEDIC : f instanceof Bot b && b.kit == Kit.MEDIC; }
    /** h が f を起こせるか: 同じ軍で、同じ分隊か衛生兵 */
    static boolean allowed(Fighter h, Fighter f) { return h != f && h.side == f.side && (medic(h) || h.squad != null && h.squad == f.squad); }

    /** この被弾で(即死ではなく)仮死になるか */
    boolean can(Fighter f, EntityDamageEvent e, double health) {
        if (!plugin.getConfig().getBoolean("game.downed.enabled", true) || match.phase != Match.Phase.PLAYING || f.down) return false;
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID || e.getCause() == EntityDamageEvent.DamageCause.KILL) return false;
        if (f instanceof Bot b ? b.vehicle != null : plugin.vehicles().riding(f.entity()) != null) return false;
        return e.getFinalDamage() - health < conf("instant-death", 30);          // 戦車砲の直撃などは即死
    }

    void down(Fighter f, Fighter by) {
        // NPC だけの分隊は短め。固まって守る側ばかりが起き上がり続けるのを防ぐ
        boolean crew = f instanceof Bot && (f.squad == null || f.squad.members.stream().noneMatch(m -> m instanceof Trooper));
        int now = plugin.now(), secs = (int) (conf("seconds", 30) * (crew ? 0.45 : 1));
        f.alive = false;
        f.down = true;
        f.downAt = now;
        f.downUntil = now + secs * 20;
        f.revive = 0;
        match.credit(f, by);
        if (f instanceof Trooper t) {
            Player p = t.player();
            p.closeInventory();
            plugin.guns().lower(p);
            t.bag = p.getInventory().getContents();
            org.bukkit.inventory.ItemStack[] worn = p.getInventory().getArmorContents();
            p.getInventory().clear();
            p.getInventory().setArmorContents(worn);
            p.setItemOnCursor(null);
            p.getInventory().setItem(0, tool(Material.BELL, "radio", Lang.t("rescue.radio")));
            p.getInventory().setItem(8, tool(Material.SKELETON_SKULL, "giveup", Lang.t("rescue.give-up")));
            p.getInventory().setHeldItemSlot(1);
            p.setHealth(1);
            p.setFireTicks(0);
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, secs * 20 + 400, 6, false, false, false));
            plugin.stance().lie(p, true);
            p.playSound(p, "modernwarfare:game.death", SoundCategory.MASTER, 1, 1);
            p.sendTitle("", ChatColor.RED + Lang.t("rescue.downed") + (by == null || by == f ? "" : ChatColor.GRAY + " (" + by.side.chat + by.name + ChatColor.GRAY + ")"), 0, 40, 10);
        } else if (f instanceof Bot b) b.collapse();
        f.sign = sign(f.location().add(0, 1.1, 0), ChatColor.RED + "✚", helpers(f));
        for (Fighter m : f.squad == null ? List.<Fighter>of() : f.squad.members)
            if (m instanceof Trooper t && t != f && t.player() != null) t.player().sendMessage(ChatColor.GREEN + Lang.t("rescue.ally-down", f.name));
    }

    private Collection<Trooper> helpers(Fighter f) { return match.troopers().stream().filter(t -> allowed(t, f)).toList(); }

    private ItemStack tool(Material m, String id, String name) {
        ItemStack st = new ItemStack(m);
        ItemMeta im = st.getItemMeta();
        im.setItemName(ChatColor.YELLOW + Lang.t("rescue.right-click", name));
        im.getPersistentDataContainer().set(plugin.key("downed"), PersistentDataType.STRING, id);
        st.setItemMeta(im);
        return st;
    }

    /** 指定した人にだけ見える、壁越しの目印 */
    TextDisplay sign(Location l, String text, Collection<Trooper> to) {
        World w = l.getWorld();
        TextDisplay d = w.spawn(l, TextDisplay.class, t -> {
            t.setPersistent(false);
            t.setVisibleByDefault(false);
            t.setText(text);
            t.setBillboard(Display.Billboard.CENTER);
            t.setSeeThrough(true);
            t.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
            t.setBrightness(new Display.Brightness(15, 15));
            t.setViewRange(4);
        });
        for (Trooper t : to) if (t.player() != null) t.player().showEntity(plugin, d);
        return d;
    }

    /** 倒れている間、毎 tick */
    void tick(Fighter f, int now) {
        Entity body = f.entity();
        if (body == null || !body.isValid() || body.getWorld() != match.world) { match.kill(f, null); return; }
        Fighter h = helper(f);
        if (h != null) f.revive += 1 / (20 * Math.max(0.1, medic(h) ? conf("medic-seconds", 2.5) : conf("mate-seconds", 5)));
        else f.revive = Math.max(0, f.revive - 0.02);
        if (f.revive >= 1) { up(f, h); return; }
        if (h == null && now >= f.downUntil) { match.kill(f, null); return; }
        // 起こせる味方が近くにいない NPC は、長く寝かせておかない
        if (f instanceof Bot && now % 20 == 0 && now - f.downAt > 100 && match.fighters.values().stream().noneMatch(o -> o.present() && allowed(o, f) && o.location().distanceSquared(f.location()) < 45 * 45)) { match.kill(f, null); return; }
        if (f instanceof Trooper t && (now % 10 == 0 || now - f.downAt < 4)) Nms.supine(t.player(), match.world.getPlayers());
        if (now % 5 != 0) return;
        int left = Math.max(0, (f.downUntil - now + 19) / 20);
        String gauge = h == null ? "" : bar(f.revive);
        if (f instanceof Trooper t) Items.hud(t.player(), h != null ? ChatColor.GREEN + Lang.t("rescue.being-revived", h.name, gauge) : ChatColor.RED + Lang.t("rescue.bleeding", left));
        if (h instanceof Trooper t) Items.notice(t.player(), ChatColor.GREEN + Lang.t("rescue.reviving", f.name, gauge));
        if (f.sign != null && now % 10 == 0) {
            f.sign.setText(ChatColor.RED + "✚ " + ChatColor.WHITE + f.name + ChatColor.YELLOW + " " + Lang.t("rescue.seconds", left));
            f.sign.teleport(f.location().add(0, 1.1, 0));
            for (Trooper t : match.troopers()) if (t.player() != null) { if (allowed(t, f)) t.player().showEntity(plugin, f.sign); else t.player().hideEntity(plugin, f.sign); }
        }
    }

    private static String bar(double v) {
        int n = (int) (v * 10);
        return ChatColor.GREEN + "■".repeat(n) + ChatColor.DARK_GRAY + "■".repeat(10 - n);
    }

    /** いま寄り添っている人。衛生兵を優先する */
    private Fighter helper(Fighter f) {
        Fighter best = null;
        Location l = f.location();
        for (Fighter h : match.fighters.values()) {
            if (!h.present() || !allowed(h, f) || h.location().distanceSquared(l) > REACH * REACH || best != null && !medic(h)) continue;
            if (h instanceof Bot b ? b.vehicle == null && b.help == f
                    : (h.entity() instanceof Player p && (p.isSneaking() || plugin.stance().prone(p)) && !p.isInsideVehicle())) best = h;
        }
        return best;
    }

    private void up(Fighter f, Fighter by) {
        boolean pro = medic(by);
        double hp = pro ? conf("medic-health", 10) : conf("mate-health", 6);
        ItemStack[] bag = f instanceof Trooper t ? t.bag : null;
        drop(f);
        f.alive = true;
        f.protectUntil = plugin.now() + 30;
        f.hurtAt = plugin.now();
        f.hurtFrom = null;
        f.entity().setHealth(Math.max(1, Math.min(hp, f.entity().getAttribute(Attribute.MAX_HEALTH).getValue())));
        Location l = f.location();
        l.getWorld().playSound(l, "modernwarfare:tool.medkit", SoundCategory.PLAYERS, 1, 1);
        l.getWorld().spawnParticle(Particle.HEART, l.add(0, 1, 0), 5, 0.4, 0.3, 0.4);
        if (f instanceof Trooper t) {
            Player p = t.player();
            p.getInventory().setContents(bag);
            p.getInventory().setHeldItemSlot(0);
            t.outside = 0;
            p.sendMessage(ChatColor.GREEN + Lang.t("rescue.revived-by", by.name));
        } else if (f instanceof Bot b) b.recover();
        match.reward(by, 75, Lang.t("rescue.revive-reward", f.name));
    }

    /** 仮死の状態と、そのための仕掛けを消す。この後の生死は呼び出し側で決める */
    void drop(Fighter f) {
        if (!f.down) return;
        f.down = false;
        if (f.sign != null) f.sign.remove();
        f.sign = null;
        if (f instanceof Trooper t) {
            t.bag = null;
            Player p = t.player();
            if (p == null) return;
            p.closeInventory();                 // カーソルやクラフト枠の物を戻してから、まとめて消す
            p.setItemOnCursor(null);
            p.getInventory().clear();
            p.removePotionEffect(PotionEffectType.SLOWNESS);
            plugin.stance().stand(p);
        }
    }

    /** NPC が助けに行く相手。ほかの NPC が向かっている人は除く */
    Fighter nearest(Bot b, double range) {
        Fighter best = null;
        double bd = range * range;
        for (Fighter f : match.fighters.values()) {
            if (!f.down || !allowed(b, f)) continue;
            double d = f.location().distanceSquared(b.location());
            if (d >= bd || match.fighters.values().stream().anyMatch(o -> o != b && o instanceof Bot c && c.help == f && c.present())) continue;
            bd = d;
            best = f;
        }
        return best;
    }
}
