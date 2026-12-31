package mwtest;

import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 1.21.11 のパケット。フィールドの名前は Spigot が動く時の名前 */
final class Compat {
    /** サーバー内部の、外から見えないフィールドの名前 */
    static final String AWAITING_POSITION = "H", AWAITING_TELEPORT = "I", CONNECTION = "e";

    /** 粒の種類と場所 */
    static net.minecraft.core.particles.ParticleOptions particle(ClientboundLevelParticlesPacket k) { return k.getParticle(); }
    static double[] at(ClientboundLevelParticlesPacket k) { return new double[]{k.getX(), k.getY(), k.getZ()}; }

    /** 右クリック。Spigot の連打の制限は、受け取った時刻を見る(作ったパケットには入っていない) */
    static ServerboundUseItemPacket use(ServerboundUseItemPacket k) { k.timestamp = System.currentTimeMillis(); return k; }
    /** 左クリック */
    static void punch(ServerPlayer sp) { sp.connection.handleAnimate(new ServerboundSwingPacket(InteractionHand.MAIN_HAND)); }
    static void ackTeleport(ServerPlayer sp, int id, Vec3 v) { sp.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(id)); }
    /** 実体の右クリック。この版のクライアントは、当たった位置を付けたものと付けないものの2つを続けて送る */
    static void interact(ServerPlayer sp, Entity e, boolean sneak) {
        sp.connection.handleInteract(ServerboundInteractPacket.createInteractionPacket(e, sneak, InteractionHand.MAIN_HAND, new Vec3(0, .5, 0)));
        sp.connection.handleInteract(ServerboundInteractPacket.createInteractionPacket(e, sneak, InteractionHand.MAIN_HAND));
    }
}
