package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.UUID;

/** 誘導弾の捕捉。同じ目標を need tick 捉え続けると確定する */
final class Lock {
    private Ballistics.Target target;
    private int ticks, need = 20, seen;

    void update(ModernWarfarePlugin pl, Player p, Location eye, Vector dir, Defs.Weapon w, UUID owner, Vehicle self) {
        if (pl.now() % 2 != 0) return;
        // 固定翼機は目標とすれ違うのが速いので、広い範囲を短い時間で捉え、一瞬外れても捕捉を保つ
        boolean fast = self != null && self.def().drive() == Defs.Drive.PLANE;
        need = fast ? 8 : 20;
        Ballistics.Target t = pl.ballistics().acquire(eye, dir, w, owner, self, fast ? 20 : 10, target);
        if (t == null && fast && target != null && target.valid() && pl.now() - seen <= 12) return;
        if (t == null) { clear(); return; }
        seen = pl.now();
        if (t.same(target)) ticks = Math.min(need, ticks + 2);
        else { target = t; ticks = 0; }
        if (locked() ? pl.now() % 4 == 0 : pl.now() % 10 == 0) {
            p.playSound(p, locked() ? "modernwarfare:lock.on" : "modernwarfare:lock.search", SoundCategory.PLAYERS, 0.5f, 1);
        }
    }

    void clear() { target = null; ticks = 0; }
    boolean locked() { return target != null && ticks >= need && target.valid(); }
    Ballistics.Target get() { return locked() ? target : null; }

    String text() {
        if (target == null) return ChatColor.GRAY + Lang.t("lock.none");
        return locked() ? ChatColor.RED + "\uE003" + Lang.t("lock.locked", target.name()) : ChatColor.YELLOW + Lang.t("lock.searching", ticks * 100 / need);
    }
}
