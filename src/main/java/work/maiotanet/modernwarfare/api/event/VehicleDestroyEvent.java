package work.maiotanet.modernwarfare.api.event;

import java.util.Optional;
import org.bukkit.entity.Entity;
import org.bukkit.event.HandlerList;
import work.maiotanet.modernwarfare.api.MwVehicle;

/** 車両が壊された。届いたときには車両はもう無い(valid() は false、乗員は空)。 / A vehicle was destroyed; it is already gone (valid() is false, no riders). */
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
