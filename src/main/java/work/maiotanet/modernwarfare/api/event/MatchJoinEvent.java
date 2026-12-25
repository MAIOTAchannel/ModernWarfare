package work.maiotanet.modernwarfare.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwMatch;
import work.maiotanet.modernwarfare.api.MwTeam;

/** プレイヤーが試合に参加した。 / A player joined the match. */
public final class MatchJoinEvent extends MwEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwMatch match;
    private final Player player;
    private final MwTeam team;

    public MatchJoinEvent(MwMatch match, Player player, MwTeam team) {
        this.match = match;
        this.player = player;
        this.team = team;
    }

    public MwMatch getMatch() { return match; }
    public Player getPlayer() { return player; }
    public MwTeam getTeam() { return team; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
