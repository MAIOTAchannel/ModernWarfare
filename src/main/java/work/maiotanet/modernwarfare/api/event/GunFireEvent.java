package work.maiotanet.modernwarfare.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

/** プレイヤーが手持ちの銃を1発撃とうとしている。取り消すと弾は減らず、引き金も離れる。 / A player is about to fire one shot; cancelling saves the round and releases the trigger. */
public final class GunFireEvent extends MwEvent implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final String gun;
    private boolean cancelled;

    public GunFireEvent(Player player, String gun) {
        this.player = player;
        this.gun = gun;
    }

    public Player getPlayer() { return player; }
    /** 銃の ID("m4a1" など)。 / The gun id. */
    public String getGun() { return gun; }
    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { cancelled = cancel; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
