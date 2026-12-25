package work.maiotanet.modernwarfare.api;

import org.bukkit.World;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** 開かれている試合。 / A running match. */
public interface MwMatch {
    enum Phase { LOADING, PLAYING, ENDED }

    MwMap map();
    MwMode mode();
    Phase phase();
    World world();
    /** 1チームの人数。 / Fighters per side. */
    int teamSize();
    /** 残りの戦力。ブレークスルーの赤軍と、準備中は 0。 / Remaining tickets; 0 for red in breakthrough and while loading. */
    double tickets(MwTeam team);
    /** 残り時間(秒)。準備中は最長の試合時間。 / Seconds left. */
    int secondsLeft();
    List<MwFlag> flags();
    List<MwFighter> fighters();
    Optional<MwFighter> fighter(UUID id);
    /** 決着後の勝者。 / The winner once decided. */
    Optional<MwTeam> winner();
}
