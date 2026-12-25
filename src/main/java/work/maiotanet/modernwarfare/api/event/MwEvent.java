package work.maiotanet.modernwarfare.api.event;

import org.bukkit.event.Event;

/** ModernWarfare のイベントの親。すべてメインスレッドで起きる。
 * 取り消せるイベントはその場で、ほかは起きた次の tick に届くので、受け取った中で試合や車両を操作してよい。
 * 取り消せるイベントの中では、試合や車両を片付けず、次の tick に行うこと。
 * <p>Base of all events; always fired on the main thread. Cancellable events fire immediately. All others arrive on the next tick,
 * so handlers may safely stop the match or change vehicles. Do not do that inside a cancellable event; schedule it for the next tick.
 */
public abstract class MwEvent extends Event {
}
