package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import java.util.UUID;

/** 試合の参加者(プレイヤーまたは NPC) */
abstract class Fighter {
    final UUID id;
    final String name;
    Side side;
    Squad squad;
    int kills, deaths, score, captures;
    int hurtAt = -1000, protectUntil;
    boolean alive;
    // 仮死。alive=false のまま、起こされるか時間切れになるのを待つ
    boolean down;
    int downAt, downUntil;
    double revive;                          // 蘇生の進み 0〜1
    org.bukkit.entity.TextDisplay sign;
    org.bukkit.util.Vector hurtFrom;       // 最後に撃ってきた相手の位置

    Fighter(UUID id, String name, Side side) {
        this.id = id;
        this.name = name;
        this.side = side;
    }

    /** 生死の印。敵の仮死は戦死と同じに見せる(蘇生できる敵を教えない) */
    String mark(boolean own, boolean playing) {
        return !playing ? ChatColor.GRAY + "●" : alive ? ChatColor.GREEN + "●" : down && own ? ChatColor.YELLOW + "✚" : ChatColor.DARK_GRAY + "✖";
    }

    /** 味方向けの、印と名前 */
    String label(boolean playing) {
        return mark(true, playing) + " " + (!playing || alive ? ChatColor.WHITE : down ? ChatColor.YELLOW : ChatColor.GRAY) + name;
    }

    abstract LivingEntity entity();
    Location location() { return entity().getLocation(); }
    boolean present() { return alive && entity() != null && entity().isValid(); }
}
