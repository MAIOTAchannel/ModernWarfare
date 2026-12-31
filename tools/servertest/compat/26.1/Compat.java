package mwtest;

import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 26.1 と 26.2 のパケット */
final class Compat {
    /** サーバー内部の、外から見えないフィールドの名前 */
    static final String AWAITING_POSITION = "awaitingPositionFromClient", AWAITING_TELEPORT = "awaitingTeleport", CONNECTION = "connection";

    /** 粒の種類と場所 */
    static net.minecraft.core.particles.ParticleOptions particle(ClientboundLevelParticlesPacket k) { return k.getParticle(); }
    static double[] at(ClientboundLevelParticlesPacket k) { return new double[]{k.getX(), k.getY(), k.getZ()}; }

    /** 右クリック。Spigot の連打の制限は、受け取った時刻を見る(作ったパケットには入っていない) */
    static ServerboundUseItemPacket use(ServerboundUseItemPacket k) { k.timestamp = System.currentTimeMillis(); return k; }
    /** 左クリック */
    static void punch(ServerPlayer sp) { sp.connection.handleAnimate(new ServerboundSwingPacket(InteractionHand.MAIN_HAND)); }
    static void ackTeleport(ServerPlayer sp, int id, Vec3 v) { sp.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(id)); }
    static void interact(ServerPlayer sp, Entity e, boolean sneak) { sp.connection.handleInteract(new ServerboundInteractPacket(e.getId(), InteractionHand.MAIN_HAND, new Vec3(0, .5, 0), sneak)); }
}
