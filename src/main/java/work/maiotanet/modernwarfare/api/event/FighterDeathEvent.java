package work.maiotanet.modernwarfare.api.event;

import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwFighter;
import work.maiotanet.modernwarfare.api.MwMatch;

/** 参加者が戦死した(仮死のあいだは起きない)。 / A fighter died; not fired when only downed. */
public final class FighterDeathEvent extends MwEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwMatch match;
    private final MwFighter fighter;

    public FighterDeathEvent(MwMatch match, MwFighter fighter) {
        this.match = match;
        this.fighter = fighter;
    }

    public MwMatch getMatch() { return match; }
    public MwFighter getFighter() { return fighter; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
