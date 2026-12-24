package work.maiotanet.modernwarfare;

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

    abstract LivingEntity entity();
    Location location() { return entity().getLocation(); }
    boolean present() { return alive && entity() != null && entity().isValid(); }
}
