package work.maiotanet.modernwarfare.api.event;

import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwFlag;
import work.maiotanet.modernwarfare.api.MwMatch;
import work.maiotanet.modernwarfare.api.MwTeam;

/** 拠点が制圧された。 / A point was captured. */
public final class FlagCaptureEvent extends MwEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwMatch match;
    private final MwFlag flag;
    private final MwTeam team;

    public FlagCaptureEvent(MwMatch match, MwFlag flag, MwTeam team) {
        this.match = match;
        this.flag = flag;
        this.team = team;
    }

    public MwMatch getMatch() { return match; }
    public MwFlag getFlag() { return flag; }
    public MwTeam getTeam() { return team; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
