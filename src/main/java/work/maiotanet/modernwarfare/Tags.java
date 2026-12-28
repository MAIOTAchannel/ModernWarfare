package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** 壁越しに見える名札。同じ分隊の仲間と、人の乗った味方の車両に付ける */
final class Tags {
    private static final class Tag { Sign sign; String text; }

    private final ModernWarfarePlugin plugin;
    private final Match match;
    private final Map<Object, Tag> tags = new HashMap<>();

    Tags(ModernWarfarePlugin plugin, Match match) {
        this.plugin = plugin;
        this.match = match;
    }

    /** 2 tick ごと */
    void tick() {
        List<Object> live = new ArrayList<>();
        for (Trooper t : match.troopers()) if (t.squad != null) for (Fighter f : t.squad.members) {
            if (live.contains(f) || !f.present() || riding(f) != null) continue;         // 倒れた仲間には蘇生の印が出る
            if (f == t && t.squad.members.stream().noneMatch(o -> o != f && o instanceof Trooper)) continue;     // 自分のほかに見る人がいない
            Entity e = f.entity();
            live.add(f);
            put(f, e.getLocation().add(0, e.getHeight() + 0.75, 0), f.name, () -> ChatColor.GREEN + "◆ " + f.name, p -> match.game.fighter(p) instanceof Trooper o && o != f && o.squad != null && o.squad == f.squad);
        }
        for (Vehicle v : plugin.vehicles().active()) {
            if (v.side == null || v.world() != match.world || !v.alive()) continue;
            List<String> names = new ArrayList<>();
            if (v.crew != null) names.add(v.crew.name);
            for (Player p : v.riders()) names.add(p.getName());
            if (names.isEmpty()) continue;
            live.add(v);
            Side side = v.side;
            String crew = String.join(", ", names);
            put(v, v.location().add(0, v.def().hei() + 1, 0), side + crew, () -> side.chat + v.def().name() + "\n" + ChatColor.WHITE + crew,
                    p -> match.game.side(p) == side && plugin.vehicles().riding(p) != v);
        }
        for (Iterator<Map.Entry<Object, Tag>> i = tags.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<Object, Tag> e = i.next();
            if (!live.contains(e.getKey())) { e.getValue().sign.remove(); i.remove(); }
        }
    }

    private Vehicle riding(Fighter f) { return f instanceof Bot b ? b.vehicle : plugin.vehicles().riding(f.entity()); }

    private void put(Object key, Location at, String text, Supplier<String> show, Predicate<Player> who) {
        at.setYaw(0);
        at.setPitch(0);
        Tag t = tags.get(key);
        if (t != null && !t.text.equals(text)) { t.sign.remove(); t = null; }          // 乗員や陣営が変わった
        if (t != null) { t.sign.teleport(at); return; }
        tags.put(key, t = new Tag());
        t.text = text;
        t.sign = Sign.spawn(plugin, at, d -> {
            d.setBillboard(Display.Billboard.CENTER);
            d.setSeeThrough(true);
            d.setBackgroundColor(Color.fromARGB(70, 0, 0, 0));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setViewRange(4);
            d.setTeleportDuration(3);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.3f), new Quaternionf()));
        }, show, who);
    }

    void clear() {
        tags.values().forEach(t -> t.sign.remove());
        tags.clear();
    }
}
