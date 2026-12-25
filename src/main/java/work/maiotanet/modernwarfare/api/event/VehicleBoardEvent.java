package work.maiotanet.modernwarfare.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwVehicle;

/** プレイヤーが車両に乗ろうとしている。 / A player is about to board a vehicle. */
public final class VehicleBoardEvent extends MwEvent implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwVehicle vehicle;
    private final Player player;
    private boolean cancelled;

    public VehicleBoardEvent(MwVehicle vehicle, Player player) {
        this.vehicle = vehicle;
        this.player = player;
    }

    public MwVehicle getVehicle() { return vehicle; }
    public Player getPlayer() { return player; }
    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { cancelled = cancel; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
