package work.maiotanet.modernwarfare.maps;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/** 待機ワールド。ロビー棟・射撃場・車両区画を絶対座標の箱で描き、チャンクごとに切り取る。+x が右、+z が射撃方向 */
public final class LobbyWorld extends ChunkGenerator {
    public static final int FLOOR = 65;
    public static final int[] LANES = {-16, -8, 0, 8, 16};
    public static final int[] RANGES = {10, 25, 50, 75, 100};   // 標的の z

    private static final int G = FLOOR - 1;                     // 地面ブロックの y
    private static final int BOTTOM = G - 4;
    // 景観まで含めた生成範囲
    private static final int MIN_X = -47, MAX_X = 277, MIN_Z = -50, MAX_Z = 236;
    private static final int YARD_X = 250, YARD_Z = 210;         // 車両区画の東端と南端。西端は 26、北端は 7

    public static Location spawn(World w) {
        return new Location(w, 0.5, FLOOR, -13.5, 0, 0);
    }

    public static Location[] vehicleTargets(World w) {
        return new Location[]{
                new Location(w, 80.5, FLOOR, 50.5, 90, 0),
                new Location(w, 150.5, FLOOR, 90.5, 90, 0),
                new Location(w, 225.5, FLOOR, 140.5, 90, 0)};
    }

    /** 外壁の内側か */
    public static boolean inside(Location l) {
        int x = l.getBlockX(), z = l.getBlockZ();
        return l.getY() >= FLOOR - 3 && (in(x, z, -20, -25, 20, 112) || in(x, z, 21, -10, 30, 6) || in(x, z, 26, 7, YARD_X, YARD_Z));
    }

    /** 車両区画の中で、壁から margin 以上離れているか */
    public static boolean yard(Location l, double margin) {
        return l.getY() >= FLOOR - 3 && l.getX() >= 26 + margin && l.getX() <= YARD_X + 1 - margin && l.getZ() >= 8 + margin && l.getZ() <= YARD_Z + 1 - margin;
    }

    private static boolean in(int x, int z, int x1, int z1, int x2, int z2) {
        return x >= x1 && x <= x2 && z >= z1 && z <= z2;
    }

    @Override public void generateNoise(WorldInfo w, Random r, int cx, int cz, ChunkData d) {
        Pen p = new Pen(d, cx << 4, cz << 4);
        if (p.x > MAX_X || p.x + 15 < MIN_X || p.z > MAX_Z || p.z + 15 < MIN_Z) return;
        ground(p);
        scenery(p);
        walls(p);
        lobby(p);
        furniture(p);
        firingLine(p);
        yards(p);
    }

    @Override public Location getFixedSpawnLocation(World w, Random r) { return spawn(w); }

    @Override public BiomeProvider getDefaultBiomeProvider(WorldInfo w) {
        List<Biome> l = List.of(Biome.PLAINS);
        return new BiomeProvider() {
            @Override public Biome getBiome(WorldInfo i, int x, int y, int z) { return Biome.PLAINS; }
            @Override public List<Biome> getBiomes(WorldInfo i) { return l; }
        };
    }

    @Override public boolean isParallelCapable() { return true; }

    /** 1チャンク分の描画先。座標はすべて絶対座標で、両端を含む */
    private record Pen(ChunkData d, int x, int z) {
        void box(int x1, int y1, int z1, int x2, int y2, int z2, Material m) {
            int ax = Math.max(x1 - x, 0), az = Math.max(z1 - z, 0), bx = Math.min(x2 - x, 15), bz = Math.min(z2 - z, 15);
            if (ax <= bx && az <= bz) d.setRegion(ax, y1, az, bx + 1, y2 + 1, bz + 1, m);
        }

        void box(int x1, int y1, int z1, int x2, int y2, int z2, String state) {
            int ax = Math.max(x1 - x, 0), az = Math.max(z1 - z, 0), bx = Math.min(x2 - x, 15), bz = Math.min(z2 - z, 15);
            if (ax > bx || az > bz) return;
            BlockData b = Bukkit.createBlockData("minecraft:" + Pal.known(state));
            d.setRegion(ax, y1, az, bx + 1, y2 + 1, bz + 1, b);
        }

        void set(int bx, int by, int bz, Material m) { box(bx, by, bz, bx, by, bz, m); }

        void set(int bx, int by, int bz, String state) { box(bx, by, bz, bx, by, bz, state); }
    }

    private static int hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return (h ^ h >>> 16) & 0x7fffffff;
    }

    // ---- 地面 ----

    private static void ground(Pen p) {
        p.box(MIN_X, BOTTOM, MIN_Z, MAX_X, G - 1, MAX_Z, Material.DIRT);
        for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) {
            int x = p.x + i, z = p.z + j;
            if (in(x, z, MIN_X, MIN_Z, MAX_X, MAX_Z)) p.set(x, G, z, top(x, z));
        }
    }

    private static Material top(int x, int z) {
        int h = hash(x, z) % 100, patch = hash(x >> 2, z >> 2) % 100;
        if (in(x, z, -20, 7, 20, 112)) {                        // 射撃場
            for (int i = 0; i < RANGES.length; i++)
                if (z == RANGES[i]) return switch (i) {
                    case 0 -> Material.WHITE_CONCRETE;
                    case 1 -> Material.YELLOW_CONCRETE;
                    case 2 -> Material.ORANGE_CONCRETE;
                    case 3 -> Material.RED_CONCRETE;
                    default -> Material.BLACK_CONCRETE;
                };
            for (int lane : LANES)
                if (Math.abs(x - lane) <= 1) return h < 25 ? Material.GRAVEL : h < 35 ? Material.DIRT : Material.COARSE_DIRT;
            return patch < 15 ? Material.COARSE_DIRT : Material.GRASS_BLOCK;
        }
        if (in(x, z, 26, 7, YARD_X, YARD_Z)) {                         // 車両区画
            for (Location t : vehicleTargets(null))
                if (Math.abs(x - t.getBlockX()) <= 3 && Math.abs(z - t.getBlockZ()) <= 3)
                    return Math.abs(x - t.getBlockX()) == 3 || Math.abs(z - t.getBlockZ()) == 3 ? Material.YELLOW_CONCRETE : Material.LIGHT_GRAY_CONCRETE;
            if (in(x, z, 34, 186, 244, 202))                    // 滑走路
                return z == 186 || z == 202 ? Material.WHITE_CONCRETE : z == 194 && x % 12 < 7 ? Material.WHITE_CONCRETE : Material.GRAY_CONCRETE;
            if (in(x, z, 32, 9, 66, 34))                        // 車両を出す舗装
                return x == 32 || x == 66 || z == 9 || z == 34 ? Material.YELLOW_CONCRETE : Material.SMOOTH_STONE;
            if (x % 14 == 0 && z % 14 == 0) return Material.OCHRE_FROGLIGHT;
            if (x >= 27 && x <= 30) return Material.GRAVEL;     // 通路から続く道
            return patch < 30 ? Material.COARSE_DIRT : patch < 45 ? Material.GRAVEL : h < 8 ? Material.DIRT : Material.GRASS_BLOCK;
        }
        if (in(x, z, 21, -10, 30, 6)) {                         // 連絡通路
            if (x == 25 && z % 4 == 0) return Material.SEA_LANTERN;
            return x == 21 || x == 30 ? Material.YELLOW_CONCRETE : Material.SMOOTH_STONE;
        }
        return h < 4 ? Material.COARSE_DIRT : Material.GRASS_BLOCK;
    }

    // ---- 敷地外の景観 ----

    private static void scenery(Pen p) {
        for (int gx = MIN_X + 4; gx <= MAX_X - 4; gx += 9) for (int gz = MIN_Z + 4; gz <= MAX_Z - 4; gz += 9) {
            int h = hash(gx, gz), x = gx + h % 5 - 2, z = gz + (h >> 5) % 5 - 2;
            // 外壁や塔の近くには植えない
            if (h % 3 == 0 || in(x, z, -28, -31, 36, 123) || in(x, z, 20, -2, YARD_X + 8, YARD_Z + 8)) continue;
            int t = FLOOR + 3 + (h >> 9) % 2;
            p.box(x - 2, t, z - 2, x + 2, t + 1, z + 2, "oak_leaves[persistent=true]");
            p.box(x - 1, t + 2, z - 1, x + 1, t + 2, z + 1, "oak_leaves[persistent=true]");
            p.box(x, FLOOR, z, x, t, z, Material.OAK_LOG);
        }
        // 外周の柵
        p.box(MIN_X, FLOOR, MIN_Z, MAX_X, FLOOR, MIN_Z, "oak_fence[east=true,west=true]");
        p.box(MIN_X, FLOOR, MAX_Z, MAX_X, FLOOR, MAX_Z, "oak_fence[east=true,west=true]");
        p.box(MIN_X, FLOOR, MIN_Z + 1, MIN_X, FLOOR, MAX_Z - 1, "oak_fence[north=true,south=true]");
        p.box(MAX_X, FLOOR, MIN_Z + 1, MAX_X, FLOOR, MAX_Z - 1, "oak_fence[north=true,south=true]");
        tower(p, -30, 60);
        tower(p, 262, 60);
        tower(p, 45, -18);
    }

    private static void tower(Pen p, int x, int z) {
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4)
            p.box(x + dx, FLOOR, z + dz, x + dx, FLOOR + 12, z + dz, Material.POLISHED_DEEPSLATE);
        p.box(x - 3, FLOOR + 8, z - 3, x + 3, FLOOR + 8, z + 3, Material.SPRUCE_PLANKS);
        p.box(x - 3, FLOOR + 9, z - 3, x + 3, FLOOR + 9, z + 3, Material.GREEN_TERRACOTTA);
        p.box(x - 2, FLOOR + 9, z - 2, x + 2, FLOOR + 9, z + 2, Material.AIR);
        p.box(x - 3, FLOOR + 13, z - 3, x + 3, FLOOR + 13, z + 3, Material.GRAY_CONCRETE);
        p.set(x, FLOOR + 12, z, Material.SEA_LANTERN);
    }

    // ---- 外壁と土手 ----

    private static void walls(Pen p) {
        // 射撃場の西の土手と、車両区画との間の土手
        berm(p, -21, 1, -21, 117, 7);
        berm(p, -22, 1, -22, 118, 8);
        berm(p, -24, 1, -23, 118, 6);
        berm(p, -25, 3, -25, 117, 3);
        berm(p, 21, 7, 21, 112, 7);
        berm(p, 22, 7, 24, 112, 9);
        berm(p, 25, 7, 25, 112, 7);
        // 射撃場の奥の土手
        berm(p, -22, 113, 23, 113, 12);
        berm(p, -23, 114, 24, 115, 14);
        berm(p, -22, 116, 23, 117, 10);
        berm(p, -21, 118, 22, 118, 5);

        concreteZ(p, -21, -26, 0);                              // ロビー西
        concreteX(p, -11, 21, 32);                              // 通路の北
        concreteX(p, -12, 21, 32);
        concreteZ(p, 31, -10, 6);                               // 通路の東
        concreteZ(p, 32, -10, 6);
        concreteX(p, 6, 33, YARD_X + 3);                        // 車両区画の北
        concreteX(p, 5, 33, YARD_X + 3);
        concreteZ(p, YARD_X + 1, 7, YARD_Z + 3);                // 東
        concreteZ(p, YARD_X + 2, 7, YARD_Z + 3);
        concreteX(p, YARD_Z + 1, 24, YARD_X);                   // 南
        concreteX(p, YARD_Z + 2, 24, YARD_X);
        concreteZ(p, 25, 113, YARD_Z);                          // 射撃場より奥の西
        concreteZ(p, 24, 118, YARD_Z);
    }

    private static void berm(Pen p, int x1, int z1, int x2, int z2, int h) {
        p.box(x1, FLOOR, z1, x2, FLOOR + h - 2, z2, Material.COARSE_DIRT);
        p.box(x1, FLOOR + h - 1, z1, x2, FLOOR + h - 1, z2, Material.GRASS_BLOCK);
        p.box(x1, FLOOR, z1, x2, FLOOR, z2, Material.PACKED_MUD);
    }

    private static void concreteX(Pen p, int z, int x1, int x2) {
        concrete(p, x1, z, x2, z);
        for (int x = x1 + 3; x <= x2; x += 8) p.set(x, FLOOR + 4, z, Material.SEA_LANTERN);
    }

    private static void concreteZ(Pen p, int x, int z1, int z2) {
        concrete(p, x, z1, x, z2);
        for (int z = z1 + 3; z <= z2; z += 8) p.set(x, FLOOR + 4, z, Material.SEA_LANTERN);
    }

    private static void concrete(Pen p, int x1, int z1, int x2, int z2) {
        p.box(x1, FLOOR, z1, x2, FLOOR, z2, Material.GRAY_CONCRETE);
        p.box(x1, FLOOR + 1, z1, x2, FLOOR + 6, z2, Material.LIGHT_GRAY_CONCRETE);
        p.box(x1, FLOOR + 7, z1, x2, FLOOR + 7, z2, Material.SMOOTH_STONE);
    }

    // ---- ロビー棟 ----

    private static void lobby(Pen p) {
        int roof = FLOOR + 7;
        // 床
        p.box(-20, G, -26, 20, G, 0, Material.POLISHED_ANDESITE);
        p.box(-1, G, -25, 1, G, -1, Material.SMOOTH_STONE);
        for (int lane : LANES) p.box(lane, G, -3, lane, G, 0, Material.YELLOW_CONCRETE);
        // 外周の壁
        p.box(-20, FLOOR, -26, 20, roof, -26, Material.LIGHT_GRAY_CONCRETE);
        p.box(-20, FLOOR, -25, -20, roof, 0, Material.LIGHT_GRAY_CONCRETE);
        p.box(20, FLOOR, -25, 20, roof, 0, Material.LIGHT_GRAY_CONCRETE);
        p.box(-20, FLOOR, -26, 20, FLOOR, -26, Material.GRAY_CONCRETE);
        p.box(-20, FLOOR, -25, -20, FLOOR, 0, Material.GRAY_CONCRETE);
        p.box(20, FLOOR, -25, 20, FLOOR, 0, Material.GRAY_CONCRETE);
        // 窓(北と東)
        for (int x = -17; x <= -11; x += 6) p.box(x, FLOOR + 2, -26, x + 2, FLOOR + 4, -26, Material.LIGHT_BLUE_STAINED_GLASS);
        for (int x = 9; x <= 15; x += 6) p.box(x, FLOOR + 2, -26, x + 2, FLOOR + 4, -26, Material.LIGHT_BLUE_STAINED_GLASS);
        for (int z = -23; z <= -15; z += 8) p.box(20, FLOOR + 2, z, 20, FLOOR + 4, z + 4, Material.LIGHT_BLUE_STAINED_GLASS);
        // 通路への出口
        p.box(20, FLOOR, -8, 20, FLOOR + 3, -4, Material.AIR);
        p.box(20, FLOOR + 4, -8, 20, FLOOR + 4, -4, Material.YELLOW_CONCRETE);
        // 射座側は柱と梁だけ
        p.box(-20, FLOOR + 4, 0, 20, roof, 0, Material.GRAY_CONCRETE);
        for (int x = -20; x <= 20; x += 8) p.box(x, FLOOR, 0, x, FLOOR + 3, 0, Material.IRON_BLOCK);
        for (int lane : LANES) p.set(lane, FLOOR + 4, 0, Material.SEA_LANTERN);
        // 屋根と埋め込み照明
        p.box(-20, roof, -26, 20, roof, 0, Material.SMOOTH_STONE);
        for (int x = -18; x <= 18; x += 6) for (int z = -23; z <= -3; z += 5)
            p.box(x, roof, z, x + 1, roof, z, Material.SEA_LANTERN);
        p.box(-20, roof + 1, -26, 20, roof + 1, -26, Material.GRAY_CONCRETE);
        p.box(-20, roof + 1, 0, 20, roof + 1, 0, Material.GRAY_CONCRETE);
        p.box(-20, roof + 1, -25, -20, roof + 1, -1, Material.GRAY_CONCRETE);
        p.box(20, roof + 1, -25, 20, roof + 1, -1, Material.GRAY_CONCRETE);
        // 床の隅の照明
        for (int z = -24; z <= -4; z += 10) {
            p.set(-18, G, z, Material.OCHRE_FROGLIGHT);
            p.set(18, G, z, Material.OCHRE_FROGLIGHT);
        }
    }

    private static void furniture(Pen p) {
        // 作戦地図(北の壁)
        p.box(-7, FLOOR + 1, -26, 7, FLOOR + 5, -26, Material.POLISHED_DEEPSLATE);
        for (int x = -6; x <= 6; x++) for (int y = FLOOR + 2; y <= FLOOR + 4; y++) {
            int h = hash(x >> 1, y) % 10;
            p.set(x, y, -26, x + y - FLOOR == 4 ? Material.LIGHT_BLUE_TERRACOTTA
                    : h < 5 ? Material.GREEN_TERRACOTTA : h < 8 ? Material.LIME_TERRACOTTA : Material.BROWN_TERRACOTTA);
        }
        p.set(-4, FLOOR + 3, -26, Material.BLUE_CONCRETE);
        p.set(4, FLOOR + 3, -26, Material.RED_CONCRETE);

        // 作戦机と椅子
        table(p, -3, -22, 3, -21);
        for (int x = -2; x <= 2; x += 2) chair(p, x, -20, "south");
        chair(p, -5, -22, "west");
        chair(p, 5, -22, "east");

        // 北の壁ぎわの長椅子
        p.box(-18, FLOOR, -25, -10, FLOOR, -25, "spruce_stairs[facing=north]");
        p.box(10, FLOOR, -25, 16, FLOOR, -25, "spruce_stairs[facing=north]");

        // 西の休憩机
        for (int z = -19; z <= -10; z += 9) {
            table(p, -13, z, -12, z);
            for (int x = -13; x <= -12; x++) {
                chair(p, x, z - 1, "north");
                chair(p, x, z + 1, "south");
            }
        }
        // 東のソファ
        table(p, 12, -18, 14, -17);
        p.box(12, FLOOR, -21, 14, FLOOR, -21, "dark_oak_stairs[facing=north]");
        p.box(12, FLOOR, -14, 14, FLOOR, -14, "dark_oak_stairs[facing=south]");
        p.box(17, FLOOR, -19, 17, FLOOR, -16, "dark_oak_stairs[facing=east]");

        // 西の壁の武器ラック
        for (int z = -22; z <= -7; z += 5) {
            p.box(-20, FLOOR + 1, z, -20, FLOOR + 3, z + 3, Material.BLACK_CONCRETE);
            p.box(-19, FLOOR, z, -19, FLOOR, z + 3, "dark_oak_slab[type=bottom]");
            p.box(-19, FLOOR + 1, z, -19, FLOOR + 1, z + 3, "iron_chain[axis=z]");
            p.box(-19, FLOOR + 2, z + 1, -19, FLOOR + 2, z + 2, "end_rod[facing=south]");
            p.box(-19, FLOOR + 3, z, -19, FLOOR + 3, z + 3, "iron_chain[axis=z]");
        }

        // 隅の物資箱と鉢植え
        p.box(17, FLOOR, -25, 19, FLOOR, -24, Material.SPRUCE_PLANKS);
        p.box(18, FLOOR + 1, -25, 19, FLOOR + 1, -25, Material.GREEN_TERRACOTTA);
        p.box(-19, FLOOR, -2, -18, FLOOR, -1, Material.GREEN_TERRACOTTA);
        p.set(-19, FLOOR + 1, -1, Material.SPRUCE_PLANKS);
        p.set(19, FLOOR, -1, Material.POTTED_FERN);
        p.set(19, FLOOR, -12, Material.POTTED_FERN);
        p.set(-19, FLOOR, -25, Material.POTTED_FERN);
    }

    private static void table(Pen p, int x1, int z1, int x2, int z2) {
        p.box(x1, FLOOR, z1, x2, FLOOR, z2, "spruce_slab[type=top]");
    }

    /** back は背もたれの向き */
    private static void chair(Pen p, int x, int z, String back) {
        p.set(x, FLOOR, z, "oak_stairs[facing=" + back + "]");
    }

    // ---- 射座 ----

    private static void firingLine(Pen p) {
        int roof = FLOOR + 5;
        p.box(-20, G, 1, 20, G, 6, Material.SMOOTH_STONE);
        p.box(-20, G, 4, 20, G, 4, Material.YELLOW_CONCRETE);
        // 両端の壁
        p.box(-20, FLOOR, 1, -20, roof, 3, Material.LIGHT_GRAY_CONCRETE);
        p.box(20, FLOOR, 1, 20, roof, 3, Material.LIGHT_GRAY_CONCRETE);
        p.box(-20, FLOOR, 4, -20, FLOOR + 2, 6, Material.PACKED_MUD);
        p.box(20, FLOOR, 4, 20, FLOOR + 2, 6, Material.PACKED_MUD);
        // 射台(高さ1)
        p.box(-19, FLOOR, 6, 19, FLOOR, 6, Material.POLISHED_DEEPSLATE);
        // レーンの仕切り
        for (int i = 0; i + 1 < LANES.length; i++) {
            int x = (LANES[i] + LANES[i + 1]) / 2;
            p.box(x, FLOOR, 2, x, FLOOR, 5, Material.IRON_BLOCK);
            p.box(x, FLOOR, 1, x, roof - 1, 1, Material.IRON_BLOCK);
        }
        // 屋根と照明
        p.box(-20, roof, 1, 20, roof, 6, Material.GRAY_CONCRETE);
        for (int lane : LANES) p.box(lane - 1, roof, 3, lane + 1, roof, 3, Material.SEA_LANTERN);
    }

    // ---- 屋外の飾り ----

    private static void yards(Pen p) {
        // 車両が通路や待機所へ入れないようにする柱。歩く人は間を通れる
        for (int x = 26; x <= 30; x += 2) p.box(x, FLOOR, 7, x, FLOOR + 1, 7, Material.YELLOW_CONCRETE);
        // 走って越えられる丘と、身を隠せる土手
        hill(p, 110, 130, 14);
        hill(p, 185, 45, 12);
        for (int[] b : new int[][]{{95, 70, 111, 72}, {130, 110, 132, 126}, {170, 125, 186, 127}, {60, 100, 62, 116}, {200, 85, 202, 101}})
            berm(p, b[0], b[1], b[2], b[3], 3);
        // 通路の土のう
        p.box(29, FLOOR, -10, 30, FLOOR, -9, Material.PACKED_MUD);
        p.box(30, FLOOR + 1, -10, 30, FLOOR + 1, -10, "mud_brick_slab[type=bottom]");
        p.box(21, FLOOR, -10, 23, FLOOR, -10, Material.PACKED_MUD);
        p.box(21, FLOOR, 5, 22, FLOOR, 6, Material.PACKED_MUD);
        // 射撃場の脇の距離灯。土手に埋め込む
        for (int i = 0; i < RANGES.length; i++) {
            p.box(-21, FLOOR + 1, RANGES[i], -21, FLOOR + 2, RANGES[i], Material.SEA_LANTERN);
            p.box(21, FLOOR + 1, RANGES[i], 21, FLOOR + 2, RANGES[i], Material.SEA_LANTERN);
        }
        // 着弾を受ける奥の壁面
        for (int lane : LANES) {
            p.box(lane - 2, FLOOR + 1, 113, lane + 2, FLOOR + 5, 113, Material.SPRUCE_PLANKS);
            p.set(lane, FLOOR + 7, 113, Material.SEA_LANTERN);
        }
        // 投光器(外壁の上)
        for (int z = 15; z <= 105; z += 30) {
                        lamp(p, -23, FLOOR + 6, z);
            lamp(p, 23, FLOOR + 9, z);
        }
        for (int z = 15; z <= YARD_Z; z += 30) lamp(p, YARD_X + 2, FLOOR + 8, z);
        for (int x = 34; x <= YARD_X; x += 30) {
            lamp(p, x, FLOOR + 8, 5);
            lamp(p, x, FLOOR + 8, YARD_Z + 2);
        }
    }

    /** 1段ずつ登れる丸い丘 */
    private static void hill(Pen p, int cx, int cz, int r) {
        for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) {
            int x = p.x + i, z = p.z + j, h = (int) ((r - Math.hypot(x - cx, z - cz)) / 3);
            if (h > 0) { p.box(x, FLOOR, z, x, FLOOR + h - 1, z, Material.DIRT); p.set(x, FLOOR + h - 1, z, Material.GRASS_BLOCK); }
        }
    }

    private static void lamp(Pen p, int x, int y, int z) {
        p.box(x, y, z, x, y + 2, z, Material.POLISHED_DEEPSLATE);
        p.set(x, y + 3, z, Material.SEA_LANTERN);
    }
}
