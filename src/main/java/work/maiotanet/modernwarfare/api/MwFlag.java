package work.maiotanet.modernwarfare.api;

import org.bukkit.Location;

import java.util.Optional;

/** 占領できる拠点。 / A capturable point. */
public interface MwFlag {
    /** "A" 〜 "G" */
    String key();
    String name();
    Location location();
    int radius();
    Optional<MwTeam> owner();
    /** -100(赤軍)〜 100(青軍)。 / From -100 (red) to 100 (blue). */
    double progress();
    /** いま争える拠点か。ブレークスルーでは現在の区画だけ true。 / Whether it can be captured now. */
    boolean open();
}
