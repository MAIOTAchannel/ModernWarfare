package work.maiotanet.modernwarfare.maps;

import java.util.List;

/** 対戦用の地図1枚の定義。座標はブロック単位で、中心が原点 */
public record MapDef(String id, String name, String desc, int minX, int minZ, int maxX, int maxZ,
        List<Flag> flags, Base blue, Base red, List<Sector> sectors,
        List<Pad> pads, long time, boolean storm, String icon) {
    /** 占領地点。key は "A".."E" */
    public record Flag(String key, String name, int x, int z, int radius) {}
    /** 出撃地点。半径 radius 以内は平らで障害物が無い */
    public record Base(int x, int z, float yaw, int radius) {}
    /** ブレークスルーの1区画。attack=青軍 defend=赤軍 の出撃地点 */
    public record Sector(String name, List<Flag> points, Base attack, Base defend) {}
    /** 車両の置き場。kind: tank/ifv/light/aa/artillery/heli/jet/static  side: blue/red */
    public record Pad(String kind, String side, int x, int z, float yaw) {}
}
