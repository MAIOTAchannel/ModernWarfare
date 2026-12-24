package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.UUID;

/** 誘導弾の捕捉。同じ目標を NEED tick 捉え続けると確定する */
final class Lock {
    private static final int NEED = 20;
    private Ballistics.Target target;
    private int ticks;

    void update(ModernWarfarePlugin pl, Player p, Location eye, Vector dir, Defs.Weapon w, UUID owner, Vehicle self) {
        if (pl.now() % 2 != 0) return;
        Ballistics.Target t = pl.ballistics().acquire(eye, dir, w, owner, self);
        if (t == null) { clear(); return; }
        if (t.same(target)) ticks = Math.min(NEED, ticks + 2);
        else { target = t; ticks = 0; }
        if (locked() ? pl.now() % 4 == 0 : pl.now() % 10 == 0) {
            p.playSound(p, locked() ? "modernwarfare:lock.on" : "modernwarfare:lock.search", SoundCategory.PLAYERS, 0.5f, 1);
        }
    }

    void clear() { target = null; ticks = 0; }
    boolean locked() { return target != null && ticks >= NEED && target.valid(); }
    Ballistics.Target get() { return locked() ? target : null; }

    String text() {
        if (target == null) return ChatColor.GRAY + "目標なし";
        return locked() ? ChatColor.RED + "\uE003捕捉: " + target.name() : ChatColor.YELLOW + "捕捉中 " + ticks * 100 / NEED + "%";
    }
}
