package work.maiotanet.modernwarfare.api;

import org.bukkit.entity.LivingEntity;

import java.util.Optional;
import java.util.UUID;

/** 試合の参加者(プレイヤーまたは NPC)。 / A participant of a match: a player or an NPC. */
public interface MwFighter {
    UUID id();
    String name();
    MwTeam team();
    /** NPC なら true。 / True for NPCs. */
    boolean bot();
    /** 出撃して戦っているか(仮死は false)。 / Deployed and fighting; false while downed or waiting. */
    boolean alive();
    /** 倒れて蘇生を待っているか。 / Downed and waiting to be revived. */
    boolean downed();
    int kills();
    int deaths();
    int captures();
    int score();
    /** 分隊の表示名。 / Display name of the squad. */
    Optional<String> squad();
    Optional<LivingEntity> entity();
}
