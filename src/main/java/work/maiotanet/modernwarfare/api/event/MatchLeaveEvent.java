package work.maiotanet.modernwarfare.api.event;

import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwFighter;
import work.maiotanet.modernwarfare.api.MwMatch;

/** プレイヤーが試合から抜けた(試合の終了時も含む)。 / A player left the match, including when it closes. */
public final class MatchLeaveEvent extends MwEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwMatch match;
    private final Player player;
    private final MwFighter fighter;

    public MatchLeaveEvent(MwMatch match, Player player, MwFighter fighter) {
        this.match = match;
        this.player = player;
        this.fighter = fighter;
    }

    public MwMatch getMatch() { return match; }
    public Optional<Player> getPlayer() { return Optional.ofNullable(player); }
    public MwFighter getFighter() { return fighter; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
