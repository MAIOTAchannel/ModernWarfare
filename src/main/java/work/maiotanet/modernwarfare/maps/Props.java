package work.maiotanet.modernwarfare.maps;

/** 小物と樹木。ペンの原点(手前左)を基準に描く。y=0 が地面 */
public final class Props {
    private Props() {}

    private static short s(String n) { return Pal.of(n); }
    public static final short[] BAG = Pal.mix("end_stone*3", "sandstone*2", "packed_mud"), HESCO = Pal.mix("sandstone*3", "smooth_sandstone*2", "packed_mud*2");
    public static final short BAGTOP = Pal.of("smooth_sandstone_slab"), BARS = Pal.of("iron_bars"), FENCE = Pal.of("spruce_fence");
    private static final short[] CHAR = Pal.mix("black_concrete*3", "gray_concrete*2", "deepslate_tiles*2", "brown_terracotta");

    // ---- 防御物 ----
    /** 土のう。長さ n。前(北)へ弓なり */
    public static void bags(Pen p, int n) {
        for (int x = 0; x < n; x++) {
            int z = x == 0 || x == n - 1 ? 1 : 0;
            p.mix(x, 1, z, BAG);
            if (x == 0 || x == n - 1) p.mix(x, 1, 0, BAG);
            if (p.rnd(x, 1, 1, 4) > 0) p.set(x, 2, z, BAGTOP);
        }
    }
    /** 四方を囲った機関銃座 5×5 */
    public static void nest(Pen p) {
        p.ring(0, 1, 0, 4, 1, 4, BAG);
        for (int x = 0; x < 5; x++) { if (x != 2) p.set(x, 2, 0, BAGTOP); }
        p.set(0, 2, 2, BAGTOP); p.set(4, 2, 2, BAGTOP);
        p.set(2, 1, 4, Pal.AIR);
        p.set(1, 1, 3, s("barrel[facing=up]"));
    }
    public static void hedgehog(Pen p) {
        p.set(1, 1, 1, s("cobbled_deepslate_wall")); p.set(1, 2, 1, s("cobbled_deepslate_wall"));
        p.set(0, 1, 1, BARS); p.set(2, 1, 1, BARS); p.set(1, 1, 0, BARS); p.set(1, 1, 2, BARS);
    }
    public static void teeth(Pen p, int n) {
        for (int x = 0; x < n; x += 2) for (int z = 0; z < 3; z += 2) {
            int q = x + (z > 0 ? 1 : 0);
            p.set(q, 1, z, s("light_gray_concrete")); p.set(q, 2, z, s("stone_brick_wall"));
        }
    }
    public static void jersey(Pen p, int n) {
        for (int x = 0; x < n; x++) { p.set(x, 1, 0, s("light_gray_concrete")); if (x % 3 != 2) p.set(x, 2, 0, s("smooth_stone_slab")); }
    }
    public static void hesco(Pen p, int n, int hh) { p.fill(0, 1, 0, n - 1, hh, 1, HESCO); for (int x = 0; x < n; x += 3) p.fill(x, 1, 0, x, hh, 1, s("chiseled_sandstone")); }
    public static void wire(Pen p, int n) { for (int x = 0; x < n; x++) { if (x % 4 == 0) p.set(x, 1, 0, s("spruce_fence")); else p.set(x, 1, 0, BARS); } }
    /** 半地下でない小さなトーチカ 7×7。3方に銃眼、裏に入口 */
    public static void pillbox(Pen p) {
        short[] w = Pal.mix("light_gray_concrete*5", "andesite", "stone");
        p.fill(0, 0, 0, 6, 0, 6, w); p.ring(0, 1, 0, 6, 4, 6, w); p.air(1, 1, 1, 5, 3, 5); p.fill(0, 4, 0, 6, 4, 6, w);
        p.fill(1, 2, 0, 5, 2, 0, Pal.AIR); p.fill(0, 2, 2, 0, 2, 4, Pal.AIR); p.fill(6, 2, 2, 6, 2, 4, Pal.AIR);
        p.air(3, 1, 6, 3, 3, 6);
        p.set(1, 3, 5, House.LAMP); p.set(5, 1, 5, s("barrel[facing=up]"));
        for (int x = 0; x < 7; x += 2) p.set(x, 5, 0, BAGTOP);
        for (int k = 0; k < 4; k++) p.set(7, 1 + k, 5 - k, s("stone_brick_stairs[facing=north]"));   // 横から屋根へ
        for (int k = 1; k < 4; k++) p.fill(7, 1, 5 - k, 7, k, 5 - k, w);
    }
    /** はしごで上がる見張り台 5×5、床は y=hh */
    public static void tower(Pen p, int hh, String wood) {
        for (int x : new int[]{0, 4}) for (int z : new int[]{0, 4}) p.fill(x, 1, z, x, hh + 3, z, s(wood + "_log"));
        for (int y = 3; y < hh; y += 4) { p.ring(1, y, 0, 3, y, 4, Pal.mix(wood + "_fence")); for (int z = 1; z < 4; z++) { p.set(0, y, z, s(wood + "_fence")); p.set(4, y, z, s(wood + "_fence")); p.air(1, y, z, 3, y, z); } }
        p.fill(0, hh, 0, 4, hh, 4, s(wood + "_planks"));
        p.ring(0, hh + 1, 0, 4, hh + 1, 4, Pal.mix(wood + "_planks"));
        p.fill(-1, hh + 4, -1, 5, hh + 4, 5, s(wood + "_slab"));
        p.fill(2, 1, 3, 2, hh, 3, s(wood + "_planks"));
        for (int y = 1; y <= hh; y++) p.set(2, y, 2, s("ladder[facing=north]"));
        p.set(2, hh + 3, 2, House.LAMP);
    }

    // ---- 資材 ----
    private static final String[] BOX = {"red", "blue", "orange", "green", "light_gray", "cyan", "brown", "white", "yellow"};
    /** 海上コンテナ 3×7。open なら両端が開いて通り抜けられる */
    public static void container(Pen p, int y, boolean open) {
        String c = BOX[p.rnd(y, 1, 1, 9)];
        short a = s(c + "_concrete"), b = s(c + "_terracotta");
        for (int z = 0; z < 7; z++) for (int x = 0; x < 3; x++) for (int v = 1; v <= 3; v++) p.set(x, y + v, z, z % 2 == 0 ? a : b);
        if (open) { p.air(1, y + 1, 0, 1, y + 2, 6); if (p.rnd(y, 2, 1, 2) == 0) p.set(1, y + 2, 3, House.LAMP); }
        else for (int v = 1; v <= 3; v++) p.set(1, y + v, 0, s("iron_block"));
    }
    public static void crates(Pen p) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
            int n = p.rnd(x, 2, z, 4);
            for (int y = 1; y <= Math.min(2, n); y++) p.set(x, y, z, s(p.rnd(x, y, z, 3) == 0 ? "barrel[facing=up]" : p.rnd(x, y, z, 2) == 0 ? "spruce_planks" : "stripped_oak_log[axis=x]"));
        }
    }
    public static void barrels(Pen p) { for (int k = 0; k < 5; k++) p.set(p.rnd(k, 1, 1, 3), 1, p.rnd(k, 2, 1, 3), s(p.rnd(k, 3, 1, 2) == 0 ? "red_terracotta" : "blue_terracotta")); }
    public static void hay(Pen p) { p.fill(0, 1, 0, 2, 1, 1, s("hay_block[axis=x]")); if (p.rnd(1, 1, 1, 2) == 0) p.fill(0, 2, 0, 1, 2, 1, s("hay_block[axis=z]")); }
    public static void rubble(Pen p, int r) { House.pile(p, r, r, r, 2 * r, 2 * r); if (r > 2) for (int k = 0; k < 4; k++) p.mix(r - 1 + p.rnd(k, 1, 1, 3), 2, r - 1 + p.rnd(k, 2, 1, 3), House.RUBBLE); }
    public static void tent(Pen p, String c) {
        for (int z = 0; z < 7; z++) for (int x = 0; x < 5; x++) {
            int y = x == 2 ? 4 : x == 1 || x == 3 ? 3 : 2;
            p.set(x, y, z, s(c + "_wool"));
            if (x == 0 || x == 4) p.set(x, 1, z, s(c + "_wool"));
        }
        p.set(1, 1, 3, s("barrel[facing=up]")); p.set(3, 1, 5, s("crafting_table")); p.set(2, 3, 3, House.LAMP);
    }
    /** 偽装網をかけた置き場 */
    public static void net(Pen p, int w, int d, String c) {
        for (int x : new int[]{0, w - 1}) for (int z : new int[]{0, d - 1}) p.fill(x, 1, z, x, 4, z, FENCE);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (p.rnd(x, 5, z, 9) > 0) p.set(x, 5, z, s((p.rnd(x, 6, z, 3) == 0 ? "brown" : c) + "_carpet"));
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (p.rnd(x, 5, z, 9) > 0) p.set(x, 4, z, x == 0 || z == 0 || x == w - 1 || z == d - 1 ? s("oak_leaves") : s("moss_carpet"));
        for (int x = 1; x < w - 1; x++) for (int z = 1; z < d - 1; z++) { p.set(x, 4, z, Pal.AIR); p.set(x, 5, z, s((p.rnd(x, 6, z, 3) == 0 ? "brown" : c) + "_wool_slab")); }
        for (int x = 0; x < w; x++) for (int z : new int[]{0, d - 1}) p.set(x, 5, z, s(c + "_wool_slab"));
        for (int z = 0; z < d; z++) for (int x : new int[]{0, w - 1}) p.set(x, 5, z, s(c + "_wool_slab"));
    }

    // ---- 残骸 ----
    /** 焼けた戦車 5×8 */
    public static void tank(Pen p) {
        p.fill(0, 1, 0, 0, 1, 7, s("polished_blackstone")); p.fill(4, 1, 0, 4, 1, 7, s("polished_blackstone"));
        p.fill(1, 1, 0, 3, 1, 7, CHAR); p.fill(0, 2, 1, 4, 2, 7, CHAR);
        p.fill(0, 2, 0, 4, 2, 0, s("deepslate_tile_stairs[facing=south]"));
        p.fill(1, 3, 2, 3, 3, 5, CHAR); p.set(2, 4, 4, s("deepslate_tile_slab"));
        for (int z = 1; z >= -3; z--) p.set(2, 3, z, s("iron_chain[axis=z]"));
        if (p.rnd(1, 1, 1, 2) == 0) p.set(3, 3, 5, Pal.AIR);
    }
    private static final String[] CAR = {"white", "red", "light_blue", "yellow", "gray", "green", "orange"};
    public static void car(Pen p, boolean burnt) {
        short a = burnt ? s("black_concrete") : s(CAR[p.rnd(1, 2, 3, 7)] + "_concrete"), st = burnt ? s("deepslate_tile_slab") : s("smooth_stone_slab");
        p.fill(0, 1, 0, 2, 1, 5, a); p.fill(0, 2, 2, 2, 2, 4, burnt ? BARS : s("gray_stained_glass"));
        p.fill(0, 3, 2, 2, 3, 4, st);
        for (int z : new int[]{1, 4}) { p.set(0, 1, z, s("black_terracotta")); p.set(2, 1, z, s("black_terracotta")); }
    }
    public static void truck(Pen p, boolean burnt) {
        short cab = burnt ? s("gray_concrete") : s("green_terracotta"), bed = burnt ? s("deepslate_tiles") : s("spruce_planks"), k = s("black_terracotta");
        p.fill(0, 1, 0, 2, 1, 8, s("gray_concrete")); p.fill(0, 2, 0, 2, 2, 2, cab); p.fill(0, 3, 1, 2, 3, 2, s("gray_stained_glass")); p.fill(0, 4, 1, 2, 4, 2, s("smooth_stone_slab"));
        p.fill(0, 2, 3, 2, 2, 8, bed);
        if (burnt) { for (int z = 3; z < 9; z += 2) { p.set(0, 3, z, BARS); p.set(2, 3, z, BARS); } } else p.fill(0, 3, 4, 2, 4, 8, s("green_wool"));
        for (int z : new int[]{1, 6, 8}) { p.set(0, 1, z, k); p.set(2, 1, z, k); }
    }
    /** 貨車。4×11、線路の向きは z */
    public static void wagon(Pen p, int kind) {
        p.fill(0, 1, 0, 3, 1, 10, s("gray_concrete"));
        for (int z : new int[]{1, 2, 8, 9}) { p.set(0, 1, z, s("polished_blackstone")); p.set(3, 1, z, s("polished_blackstone")); }
        short a = s(kind == 0 ? "brown_terracotta" : kind == 1 ? "green_terracotta" : "black_concrete");
        if (kind == 2) { p.fill(0, 2, 0, 3, 4, 10, a); p.fill(1, 5, 1, 2, 5, 9, a); p.set(1, 6, 5, s("iron_trapdoor")); return; }
        p.fill(0, 2, 0, 3, 4, 10, a); p.air(1, 2, 1, 2, 4, 9);
        if (kind == 0) { p.fill(0, 5, 0, 3, 5, 10, s("deepslate_tile_slab")); p.air(0, 2, 4, 3, 3, 6); p.set(1, 4, 2, House.LAMP); }
        else p.fill(1, 2, 1, 2, 3, 9, s("coal_block"));
    }

    // ---- 街の小物 ----
    public static void lamp(Pen p) { p.fill(0, 1, 0, 0, 1, 0, s("andesite_wall")); p.fill(0, 2, 0, 0, 5, 0, s("iron_bars")); p.fill(0, 6, -1, 0, 6, 0, s("smooth_stone_slab[type=top]")); p.set(0, 5, -1, House.LAMP); }
    public static void pole(Pen p) { p.fill(0, 1, 0, 0, 8, 0, s("stripped_spruce_log")); p.fill(-1, 7, 0, 1, 7, 0, FENCE); p.fill(-1, 8, 0, -1, 8, 0, s("end_rod")); p.set(1, 8, 0, s("end_rod")); }
    public static void bench(Pen p) { p.fill(0, 1, 0, 2, 1, 0, s("spruce_stairs[facing=south]")); }
    public static void stall(Pen p, String c) {
        for (int x : new int[]{0, 4}) for (int z : new int[]{0, 3}) p.fill(x, 1, z, x, 3, z, FENCE);
        for (int x = -1; x < 6; x++) for (int z = -1; z < 5; z++) p.set(x, 4, z, s((Math.floorMod(x, 2) == 0 ? c : "white") + "_wool_slab"));
        for (int x = 1; x < 4; x++) { p.set(x, 1, 0, s("barrel[facing=up]")); if (p.rnd(x, 1, 1, 2) == 0) p.set(x, 2, 0, s(new String[]{"melon", "pumpkin", "hay_block", "orange_wool"}[p.rnd(x, 2, 2, 4)])); }
        p.set(2, 3, 2, House.LAMP);
    }
    /** 円筒タンク。直径 2r+1、上へはしご */
    public static void oilTank(Pen p, int r, int hh, String c, boolean burnt) {
        short[] w = burnt ? Pal.mix("gray_concrete*2", "black_concrete*2", "brown_terracotta") : Pal.mix(c + "_concrete");
        p.cyl(r, r, r, 1, hh, w, true);
        p.cyl(r, r, r, hh, hh, burnt ? w : Pal.mix("light_gray_concrete"), false);
        p.cyl(r, r, r, hh + 1, hh + 1, Pal.mix("iron_bars"), true);
        for (int y = 2; y <= hh; y += 4) if (!burnt) p.cyl(r, r, r, y, y, Pal.mix("light_gray_concrete"), true);
        for (int y = 1; y <= hh + 1; y++) p.set(r, y, -1, s("ladder[facing=north]"));
        p.set(r, hh + 1, 0, Pal.AIR);
        for (int y = 1; y <= hh; y++) p.set(r, y, 0, w[0]);
        if (burnt) p.carve(2 * r, hh, r, r + 1.5, 2);
    }
    public static void chimney(Pen p, int hh, double r) {
        int k = (int) Math.ceil(r);
        for (int y = 1; y <= hh; y++) p.cyl(k, k, Math.max(1.4, r - y * r * 0.35 / hh), y, y, y > hh - 9 && (hh - y) / 3 % 2 == 0 ? Pal.mix("red_concrete") : y > hh - 9 ? Pal.mix("white_concrete") : Pal.mix("bricks*7", "granite"), true);
        p.fill(0, 1, 0, 2 * k, 3, 2 * k, Pal.mix("stone_bricks*4", "cracked_stone_bricks"));
    }
    public static void waterTower(Pen p) {
        for (int x : new int[]{1, 6}) for (int z : new int[]{1, 6}) p.fill(x, 1, z, x, 10, z, s("light_gray_concrete"));
        for (int y : new int[]{4, 8}) { p.ring(1, y, 1, 6, y, 6, Pal.mix("iron_bars")); }
        p.cyl(3.5, 3.5, 3.6, 11, 16, Pal.mix("light_blue_terracotta*2", "cyan_terracotta"), false);
        p.cyl(3.5, 3.5, 2.4, 17, 17, Pal.mix("gray_concrete"), false);
        for (int y = 1; y <= 11; y++) { p.set(3, y, 0, s("ladder[facing=north]")); p.set(3, y, 1, s("light_gray_concrete")); }
        p.air(2, 11, 0, 4, 12, 0); p.fill(1, 10, -1, 5, 10, 0, s("smooth_stone_slab[type=top]")); p.set(3, 10, 0, s("ladder[facing=north]"));
        p.fill(1, 11, -1, 5, 11, -1, BARS);
    }
    public static void pylon(Pen p, int hh) {
        for (int y = 1; y <= hh; y++) {
            int k = y < hh * 0.6 ? 2 - (int) (y / (hh * 0.35)) : 0;
            k = Math.max(0, k);
            for (int x : new int[]{2 - k, 2 + k}) for (int z : new int[]{2 - k, 2 + k}) p.set(x, y, z, BARS);
            if (y % 4 == 0) p.ring(2 - k, y, 2 - k, 2 + k, y, 2 + k, Pal.mix("iron_bars"));
        }
        for (int y : new int[]{hh - 5, hh - 1}) { p.fill(-2, y, 2, 6, y, 2, BARS); p.set(-2, y - 1, 2, s("end_rod[facing=down]")); p.set(6, y - 1, 2, s("end_rod[facing=down]")); }
    }

    // ---- 樹木 ----
    private static void leaf(Pen p, int x, int y, int z, short l) { p.soft(x, y, z, l); }
    public static void poplar(Pen p, String leaves) {
        int hh = 11 + p.rnd(1, 1, 1, 6);
        short l = s(leaves);
        for (int y = 3; y <= hh; y++) {
            double r = y < 5 ? 1.0 : y > hh - 3 ? 0.9 : 1.6;
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.hypot(x, z) <= r + p.rnd(x, y, z, 10) / 20.0) leaf(p, x, y, z, l);
        }
        p.fill(0, 1, 0, 0, hh - 1, 0, s("poplar_log")); p.set(0, hh + 1, 0, l);
    }
    public static void round(Pen p, String log, String leaves, int trunk, double r) {
        short l = s(leaves);
        int cy = trunk + (int) (r * 0.7), k = (int) Math.ceil(r);
        for (int y = trunk - 1; y <= cy + k; y++) for (int x = -k; x <= k; x++) for (int z = -k; z <= k; z++) {
            double d = Math.sqrt(x * x + z * z + (y - cy) * (y - cy) * 1.7);
            if (d < r - p.rnd(x, y, z, 10) / 10.0) leaf(p, x, y, z, l);
        }
        p.fill(0, 1, 0, 0, cy, 0, s(log));
    }
    public static void palm(Pen p) {
        int hh = 6 + p.rnd(1, 1, 1, 4);
        p.fill(0, 1, 0, 0, hh, 0, s("jungle_log"));
        short l = s("jungle_leaves");
        leaf(p, 0, hh + 1, 0, l);
        int[][] q = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] a : q) { boolean dg = a[0] != 0 && a[1] != 0; for (int k = 1; k <= (dg ? 2 : 4); k++) leaf(p, a[0] * k, hh + (k == 1 ? 1 : k < 4 ? 0 : -1) + (k == 2 && !dg ? 1 : 0), a[1] * k, l); }
    }
    public static void cypress(Pen p) {
        int hh = 7 + p.rnd(1, 1, 1, 5);
        for (int y = 2; y <= hh; y++) { leaf(p, 0, y, 0, s("spruce_leaves")); if (y < hh - 1) for (int[] a : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) leaf(p, a[0], y, a[1], s("spruce_leaves")); }
        p.fill(0, 1, 0, 0, hh - 1, 0, s("spruce_log")); p.set(0, hh + 1, 0, s("spruce_leaves"));
    }
    public static void snag(Pen p) { int hh = 4 + p.rnd(1, 1, 1, 5); p.fill(0, 1, 0, 0, hh, 0, s("stripped_dark_oak_log")); p.set(1, hh - 1, 0, s("dark_oak_fence")); p.set(0, hh - 2, -1, s("dark_oak_fence")); }
}
