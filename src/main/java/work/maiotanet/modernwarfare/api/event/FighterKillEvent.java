package work.maiotanet.modernwarfare.api.event;

import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwFighter;
import work.maiotanet.modernwarfare.api.MwMatch;

/** 敵を倒した。仮死にした時点で1回起きる。 / An enemy was taken down; fired once, when downed or killed outright. */
public final class FighterKillEvent extends MwEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwMatch match;
    private final MwFighter victim;
    private final MwFighter killer;

    public FighterKillEvent(MwMatch match, MwFighter victim, MwFighter killer) {
        this.match = match;
        this.victim = victim;
        this.killer = killer;
    }

    public MwMatch getMatch() { return match; }
    public MwFighter getVictim() { return victim; }
    public MwFighter getKiller() { return killer; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
