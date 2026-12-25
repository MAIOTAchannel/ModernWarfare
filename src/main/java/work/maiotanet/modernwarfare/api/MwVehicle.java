package work.maiotanet.modernwarfare.api;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** 設置された車両・航空機・固定兵器。 / A placed vehicle, aircraft or emplacement. */
public interface MwVehicle {
    UUID id();
    /** 種類の ID("m1a2" など)。 / Type id such as "m1a2". */
    String type();
    String name();
    Location location();
    double health();
    double maxHealth();
    /** 壊れたり片付けられたりしていないか。 / False once destroyed or removed. */
    boolean valid();
    Optional<UUID> owner();
    /** 対戦用の車両の陣営。 / Side of a match vehicle. */
    Optional<MwTeam> team();
    /** 乗っている人。先頭が操縦者。 / Riders; the first one drives. */
    List<Player> riders();
    /** 耐久を回復する。 / Restores health. */
    void repair(double amount);
    /** 弾薬を満タンにする。 / Refills all ammunition. */
    void refill();
    /**
     * 被害を与える。装甲以下の値は効かない。 / Deals damage; amounts not above the armor value have no effect.
     *
     * @param source 与えた者。null でもよい。 / The attacker, or null.
     */
    void damage(double amount, Entity source);
    /** 爆発させずに片付ける。 / Removes it without an explosion. */
    void remove();
}
