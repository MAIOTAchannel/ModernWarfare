package work.maiotanet.modernwarfare.api.event;

import java.util.Optional;
import org.bukkit.entity.Entity;
import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwVehicle;

/** 車両が壊された。 / A vehicle is being destroyed. */
public final class VehicleDestroyEvent extends MwEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MwVehicle vehicle;
    private final Entity destroyer;

    public VehicleDestroyEvent(MwVehicle vehicle, Entity destroyer) {
        this.vehicle = vehicle;
        this.destroyer = destroyer;
    }

    public MwVehicle getVehicle() { return vehicle; }
    public Optional<Entity> getDestroyer() { return Optional.ofNullable(destroyer); }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
