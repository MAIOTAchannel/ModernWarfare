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
            Logger.getLogger("ModernWarfare").log(Level.WARNING, Lang.t("log.core.nms-tracking"), e);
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
            Logger.getLogger("ModernWarfare").log(Level.WARNING, Lang.t("log.core.nms-sidebar"), e);
        }
    }

    private static Constructor<?> objective, objectivePacket, board;
    private static Method legacy;
    private static Object dummy, integer;
    private static boolean noObjective;

    /** 共有のスコアボードの題を、この人の画面だけ書き換える */
    static void sidebarTitle(Player p, String name, String title) {
        if (noObjective) return;
        try {
            if (objective == null) {
                Class<?> sb = Class.forName("net.minecraft.world.scores.Scoreboard"), crit = Class.forName("net.minecraft.world.scores.criteria.ObjectiveCriteria"),
                        render = Class.forName(crit.getName() + "$RenderType"), comp = Class.forName("net.minecraft.network.chat.Component"),
                        format = Class.forName("net.minecraft.network.chat.numbers.NumberFormat"), type = Class.forName("net.minecraft.world.scores.Objective");
                board = sb.getConstructor();
                dummy = crit.getField("DUMMY").get(null);
                integer = render.getEnumConstants()[0];
                legacy = Class.forName(p.getServer().getClass().getPackageName() + ".util.CraftChatMessage").getMethod("fromString", String.class);
                objectivePacket = Class.forName("net.minecraft.network.protocol.game.ClientboundSetObjectivePacket").getConstructor(type, int.class);
                objective = type.getConstructor(sb, String.class, crit, comp, render, boolean.class, format);
            }
            Object o = objective.newInstance(board.newInstance(), name, dummy, ((Object[]) legacy.invoke(null, title))[0], integer, false, null);
            send(p, objectivePacket.newInstance(o, 2));         // 2 = 変更
        } catch (ReflectiveOperationException e) {
            noObjective = true;
            Logger.getLogger("ModernWarfare").log(Level.WARNING, Lang.t("log.core.nms-sidebar"), e);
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
            Logger.getLogger("ModernWarfare").log(Level.WARNING, Lang.t("log.core.nms-title"), e);
        }
        p.sendTitle(text, "", 0, 15, 0);
    }

    private static Class<?> infoAction;
    private static Constructor<?> info, entry, gameProfile, infoRemove;
    private static Field entries;
    private static Method chatText;
    private static Object survival, noSkin;
    private static boolean noTab;

    private static void tabInit(Player p) throws ReflectiveOperationException {
        if (infoRemove != null) return;
        Class<?> packet = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket"), profile = Class.forName("com.mojang.authlib.GameProfile"),
                props = Class.forName("com.mojang.authlib.properties.PropertyMap"), type = Class.forName("net.minecraft.world.level.GameType"), comp = Class.forName("net.minecraft.network.chat.Component");
        infoAction = Class.forName(packet.getName() + "$Action");
        info = packet.getConstructor(java.util.EnumSet.class, java.util.Collection.class);
        entries = packet.getDeclaredField("entries");
        entries.setAccessible(true);
        entry = Class.forName(packet.getName() + "$Entry").getConstructor(java.util.UUID.class, profile, boolean.class, int.class, type, comp, boolean.class, int.class,
                Class.forName("net.minecraft.network.chat.RemoteChatSession$Data"));
        gameProfile = profile.getConstructor(java.util.UUID.class, String.class, props);
        chatText = Class.forName(p.getServer().getClass().getPackageName() + ".util.CraftChatMessage").getMethod("fromString", String.class);
        survival = type.getField("SURVIVAL").get(null);
        noSkin = props.getField("EMPTY").get(null);
        infoRemove = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket").getConstructor(java.util.List.class);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void tabSend(Player p, java.util.List<Object> list, String... actions) throws ReflectiveOperationException {
        java.util.EnumSet set = java.util.EnumSet.noneOf((Class) infoAction);
        for (String a : actions) set.add(Enum.valueOf((Class) infoAction, a));
        Object packet = info.newInstance(set, java.util.List.of());
        entries.set(packet, list);
        send(p, packet);
    }

    private static void tabFailed(Exception e) {
        noTab = true;
        Logger.getLogger("ModernWarfare").log(Level.WARNING, Lang.t("log.core.nms-tab"), e);
    }

    /** TAB の一覧に、実在しない行を足す(add)か書き換える */
    static void tabPut(Player p, java.util.List<Tab.Row> rows, boolean add) {
        if (noTab || rows.isEmpty()) return;
        try {
            tabInit(p);
            java.util.List<Object> l = new java.util.ArrayList<>(rows.size());
            for (Tab.Row r : rows) {
                Object skin = noSkin;
                Player real = add && r.skin() != null ? org.bukkit.Bukkit.getPlayer(r.skin()) : null;
                if (real != null) {
                    Object h = real.getClass().getMethod("getHandle").invoke(real), g = h.getClass().getMethod("getGameProfile").invoke(h);
                    skin = g.getClass().getMethod("properties").invoke(g);
                }
                l.add(entry.newInstance(r.id(), gameProfile.newInstance(r.id(), r.profile(), skin), true, r.latency(), survival,
                        ((Object[]) chatText.invoke(null, r.text()))[0], true, r.order(), null));
            }
            if (add) tabSend(p, l, "ADD_PLAYER", "UPDATE_LISTED", "UPDATE_LATENCY", "UPDATE_DISPLAY_NAME", "UPDATE_LIST_ORDER", "UPDATE_GAME_MODE");
            else tabSend(p, l, "UPDATE_LATENCY", "UPDATE_DISPLAY_NAME", "UPDATE_LIST_ORDER");
        } catch (ReflectiveOperationException | RuntimeException e) {
            tabFailed(e);
        }
    }

    /** 本物のプレイヤーを、消さずに一覧から隠す・戻す */
    static void tabListed(Player p, java.util.List<java.util.UUID> ids, boolean listed) {
        if (noTab || ids.isEmpty()) return;
        try {
            tabInit(p);
            java.util.List<Object> l = new java.util.ArrayList<>(ids.size());
            for (java.util.UUID id : ids) l.add(entry.newInstance(id, null, listed, 0, survival, null, false, 0, null));
            tabSend(p, l, "UPDATE_LISTED");
        } catch (ReflectiveOperationException | RuntimeException e) {
            tabFailed(e);
        }
    }

    /** tabPut で足した行を消す。本物のプレイヤーの ID は渡さないこと */
    static void tabRemove(Player p, java.util.Collection<java.util.UUID> ids) {
        if (noTab || ids.isEmpty()) return;
        try {
            tabInit(p);
            send(p, infoRemove.newInstance(java.util.List.copyOf(ids)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            tabFailed(e);
        }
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
            Logger.getLogger("ModernWarfare").log(Level.WARNING, Lang.t("log.core.nms-downed"), e);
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
            Logger.getLogger("ModernWarfare").log(Level.WARNING, Lang.t("log.core.nms-recoil"), e);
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
            Logger.getLogger("ModernWarfare").log(Level.WARNING, Lang.t("log.core.nms-respawn"), e);
            p.spigot().respawn();
        }
    }
}
