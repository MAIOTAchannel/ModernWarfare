package work.maiotanet.modernwarfare.api.event;

import java.util.Optional;
import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwMatch;
import work.maiotanet.modernwarfare.api.MwTeam;

/** 決着がついたか、試合が途中で閉じられた。 / The match was decided or closed early. */
public final class MatchEndEvent extends MwEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwMatch match;
    private final MwTeam winner;

    public MatchEndEvent(MwMatch match, MwTeam winner) {
        this.match = match;
        this.winner = winner;
    }

    public MwMatch getMatch() { return match; }
    public Optional<MwTeam> getWinner() { return Optional.ofNullable(winner); }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
