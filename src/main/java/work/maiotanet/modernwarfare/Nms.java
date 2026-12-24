package work.maiotanet.modernwarfare;

import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.Logger;

/** API に無い操作。使えない環境では何もしない */
final class Nms {
    private static Method handle, send;
    private static Field connection;
    private static Constructor<?> rotation;
    private static boolean broken;

    private static java.lang.reflect.Method json;
    private static Constructor<?> titleTimes, titleText;
    private static boolean noTitle;

    private Nms() {}

    private static void send(Player p, Object... packets) throws ReflectiveOperationException {
        Object h = p.getClass().getMethod("getHandle").invoke(p), c = h.getClass().getField("connection").get(h);
        Method m = c.getClass().getMethod("send", Class.forName("net.minecraft.network.protocol.Packet"));
        for (Object k : packets) m.invoke(c, k);
    }

    /** このワールドで、人・車両をクライアントへ送る距離を range 以上にする。Spigot の初期値(人 48、NPC 64)では、遠くの兵士が画面に出ない */
    static void tracking(org.bukkit.World w, int range) {
        try {
            Object level = w.getClass().getMethod("getHandle").invoke(w), c = level.getClass().getField("spigotConfig").get(level);
            for (String n : new String[]{"playerTrackingRange", "otherTrackingRange", "displayTrackingRange"}) {
                Field f = c.getClass().getField(n);
                f.setInt(c, Math.max(range, f.getInt(c)));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Logger.getLogger("ModernWarfare").log(Level.WARNING, "兵士を表示する距離を変えられませんでした", e);
        }
    }

    private static Constructor<?> score;
    private static Method text;
    private static Object blank;
    private static boolean noScore;

    /** 右の情報欄を人ごとに書き換える。old と同じ行は送らない。objective 側には得点を持たせないこと */
    static void sidebar(Player p, String objective, java.util.List<String> old, java.util.List<String> now) {
        if (noScore) return;
        try {
            if (score == null) {
                Class<?> format = Class.forName("net.minecraft.network.chat.numbers.BlankFormat");
                blank = format.getField("INSTANCE").get(null);
                text = Class.forName(p.getServer().getClass().getPackageName() + ".util.CraftChatMessage").getMethod("fromString", String.class);
                score = Class.forName("net.minecraft.network.protocol.game.ClientboundSetScorePacket").getConstructor(String.class, String.class, int.class, java.util.Optional.class, java.util.Optional.class);
            }
            for (int i = 0; i < now.size(); i++) {
                if (i < old.size() && old.get(i).equals(now.get(i))) continue;
                Object line = ((Object[]) text.invoke(null, now.get(i)))[0];
                send(p, score.newInstance("mw" + i, objective, 100 - i, java.util.Optional.of(line), java.util.Optional.of(blank)));
            }
        } catch (ReflectiveOperationException e) {
            noScore = true;
            Logger.getLogger("ModernWarfare").log(Level.WARNING, "右の情報欄(ミニマップ)を表示できません", e);
        }
    }

    /** 影の付かない題字。API の題字は影が付き、照準線が二重に見える */
    static void title(Player p, String text) {
        if (!noTitle) try {
            if (json == null) {
                Class<?> comp = Class.forName("net.minecraft.network.chat.Component");
                titleTimes = Class.forName("net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket").getConstructor(int.class, int.class, int.class);
                titleText = Class.forName("net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket").getConstructor(comp);
                json = Class.forName(p.getServer().getClass().getPackageName() + ".util.CraftChatMessage").getMethod("fromJSON", String.class);
            }
            Object c = json.invoke(null, "{\"text\":\"" + text + "\",\"color\":\"white\",\"shadow_color\":0}");
            send(p, titleTimes.newInstance(0, 15, 0), titleText.newInstance(c));
            return;
        } catch (ReflectiveOperationException e) {
            noTitle = true;
            Logger.getLogger("ModernWarfare").log(Level.WARNING, "影の無い題字を使えません", e);
        }
        p.sendTitle(text, "", 0, 15, 0);
    }

    private static Constructor<?> data;
    private static Method value;
    private static Object poseKey, sleeping;
    private static boolean noPose;

    /** p を、本人以外の画面でだけ、あおむけに寝かせる(仮死と匍匐を見分けられるようにする) */
    static void supine(Player p, Iterable<Player> to) {
        if (noPose) return;
        try {
            if (data == null) {
                Class<?> pose = Class.forName("net.minecraft.world.entity.Pose");
                sleeping = pose.getField("SLEEPING").get(null);
                Field f = Class.forName("net.minecraft.world.entity.Entity").getDeclaredField("DATA_POSE");
                f.setAccessible(true);
                poseKey = f.get(null);
                value = Class.forName("net.minecraft.network.syncher.SynchedEntityData$DataValue").getMethod("create", Class.forName("net.minecraft.network.syncher.EntityDataAccessor"), Object.class);
                data = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket").getConstructor(int.class, java.util.List.class);
            }
            Object packet = data.newInstance(p.getEntityId(), java.util.List.of(value.invoke(null, poseKey, sleeping)));
            for (Player o : to) if (o != p && o.canSee(p)) send(o, packet);
        } catch (ReflectiveOperationException | RuntimeException e) {
            noPose = true;
            Logger.getLogger("ModernWarfare").log(Level.WARNING, "倒れた人をあおむけに表示できません", e);
        }
    }

    /** 視点を相対的に動かす(銃の反動)。移動は妨げない */
    static void kick(Player p, float yaw, float pitch) {
        if (broken) return;
        try {
            if (rotation == null) {
                Class<?> packet = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket");
                handle = p.getClass().getMethod("getHandle");
                connection = handle.getReturnType().getField("connection");
                send = connection.getType().getMethod("send", Class.forName("net.minecraft.network.protocol.Packet"));
                rotation = packet.getConstructor(float.class, boolean.class, float.class, boolean.class);
            }
            send.invoke(connection.get(handle.invoke(p)), rotation.newInstance(yaw, true, pitch, true));
        } catch (ReflectiveOperationException e) {
            broken = true;
            Logger.getLogger("ModernWarfare").log(Level.WARNING, "視点の反動を使えません", e);
        }
    }

    /**
     * 死亡画面から復帰させる。26.3 の Player.Spigot#respawn は接続側の「復帰待ち」を解かず、
     * 以後の操作もダメージも無視されるため、クライアントの復帰ボタンと同じ処理を通す
     */
    static void respawn(Player p) {
        try {
            Object c = p.getClass().getMethod("getHandle").invoke(p);
            c = c.getClass().getField("connection").get(c);
            Class<?> packet = Class.forName("net.minecraft.network.protocol.game.ServerboundClientCommandPacket");
            Class<?> action = Class.forName("net.minecraft.network.protocol.game.ServerboundClientCommandPacket$Action");
            Object respawn = action.getField("PERFORM_RESPAWN").get(null);
            c.getClass().getMethod("handleClientCommand", packet).invoke(c, packet.getConstructor(action).newInstance(respawn));
        } catch (ReflectiveOperationException e) {
            Logger.getLogger("ModernWarfare").log(Level.WARNING, "復帰の処理を API で代用します", e);
            p.spigot().respawn();
        }
    }
}
