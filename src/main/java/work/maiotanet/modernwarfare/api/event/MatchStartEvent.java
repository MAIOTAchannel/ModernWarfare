package work.maiotanet.modernwarfare.api.event;

import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwMatch;

/** 準備が終わり、戦闘が始まった。 / Fighting has begun. */
public final class MatchStartEvent extends MwEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwMatch match;

    public MatchStartEvent(MwMatch match) {
        this.match = match;
    }

    public MwMatch getMatch() { return match; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
