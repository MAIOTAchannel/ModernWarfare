package work.maiotanet.modernwarfare.maps;

/** 大きな施設の部品 */
public final class Works {
    private Works() {}

    private static short s(String n) { return Pal.of(n); }
    private static final short[] CONC = Pal.mix("light_gray_concrete*4", "smooth_stone*2", "andesite"), DARK = Pal.mix("gray_concrete*3", "cyan_terracotta", "deepslate_tiles");
    private static final short[] RUST = Pal.mix("waxed_exposed_copper*5", "brown_terracotta*2", "terracotta"), STEEL = Pal.mix("light_gray_concrete");
    private static final short BARS = Pal.of("iron_bars"), DECK = Pal.of("smooth_stone_slab[type=top]");

    /** 高炉 15×15、高さ約 26。点検通路から見下ろせる */
    public static void furnace(Pen p) {
        p.fill(0, 0, 0, 14, 0, 14, Pal.mix("stone*2", "andesite", "gravel"));
        for (int x : new int[]{2, 12}) for (int z : new int[]{2, 12}) p.fill(x, 1, z, x, 20, z, RUST);
        p.cyl(7, 7, 4.2, 1, 5, Pal.mix("bricks*3", "deepslate_tiles*2"), true);
        for (int y = 6; y <= 20; y++) p.cyl(7, 7, 4.6 - (y - 6) * 0.13, y, y, RUST, true);
        p.cyl(7, 7, 2.6, 21, 25, RUST, true);
        p.cyl(7, 7, 3.4, 5, 5, Pal.mix("bricks"), false);
        for (int y : new int[]{8, 14}) {
            for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) if (Math.hypot(x - 7, z - 7) > 5) p.set(x, y, z, DECK);
            p.ring(1, y + 1, 1, 13, y + 1, 13, Pal.mix("iron_bars"));
        }
        for (int f = 0; f < 2; f++) {                       // 外側の階段
            int y = f * 7;
            for (int k = 0; k < 7; k++) {
                int x = f == 0 ? 4 + k : 10 - k;
                p.air(x, y + 2 + k, 1 + f, x, y + 5 + k, 1 + f);
                p.set(x, y + (f == 0 ? 1 : 2) + k - f, 1 + f, s("stone_brick_stairs[facing=" + (f == 0 ? "east" : "west") + "]"));
            }
        }
        p.set(11, 8, 1, DECK);
        p.fill(3, 9, 2, 4, 14, 2, Pal.AIR); p.set(3, 14, 2, DECK);
        p.air(6, 1, 2, 8, 3, 4);
        p.set(7, 4, 7, s("shroomlight"));
        for (int z = 14; z < 19; z++) p.fill(7, 18 - (z - 14), z, 8, 19 - (z - 14), z, RUST);
        p.carve(11, 19, 11, 3.5, 6);
    }

    /** 蒸留塔 7×7 */
    public static void distill(Pen p, int hh, boolean burnt) {
        p.fill(0, 0, 0, 6, 0, 6, CONC);
        p.cyl(3, 3, 1.9, 1, hh, burnt ? RUST : Pal.mix("light_gray_concrete*3", "white_concrete"), true);
        p.cyl(3, 3, 1.4, hh + 1, hh + 1, STEEL, false);
        for (int y = 5; y <= hh; y += 5) {
            p.cyl(3, 3, 3.2, y, y, Pal.mix("smooth_stone_slab[type=top]"), true);
            for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) if (Math.max(Math.abs(x - 3), Math.abs(z - 3)) == 3 && Math.hypot(x - 3, z - 3) < 3.7) p.set(x, y + 1, z, s("yellow_stained_glass_pane"));
        }
        for (int y = 1; y <= hh; y++) p.set(3, y, 0, s("ladder[facing=north]"));
        for (int y = 1; y <= hh; y++) p.set(3, y, 1, STEEL[0]);
    }

    /** 配管の棚。x 方向に n、下は歩いて通れる(高さ5) */
    public static void pipes(Pen p, int n) {
        for (int x = 0; x < n; x += 6) { p.fill(x, 1, 0, x, 6, 0, s("gray_concrete")); p.fill(x, 1, 3, x, 6, 3, s("gray_concrete")); p.fill(x, 5, 1, x, 5, 2, s("gray_concrete")); }
        String[] c = {"white_concrete", "waxed_exposed_copper", "light_gray_concrete", "yellow_terracotta"};
        for (int z = 0; z < 4; z++) for (int x = 0; x < n; x++) if (p.rnd(x / 5, z, 3, 12) > 0) p.set(x, z % 2 == 0 ? 6 : 7, z, s(c[z]));
    }

    /** 駅のホーム。x 方向に n、高さ1、屋根つき */
    public static void platform(Pen p, int n) {
        p.fill(0, 1, 0, n - 1, 1, 4, Pal.mix("smooth_stone*3", "stone_bricks"));
        p.fill(0, 1, 4, n - 1, 1, 4, s("yellow_concrete"));
        for (int x : new int[]{0, n - 1}) for (int z = 0; z < 5; z++) p.set(x, 1, z, s("stone_brick_stairs[facing=" + (x == 0 ? "east" : "west") + "]"));
        for (int x = 1; x < n - 1; x++) p.set(x, 1, 0, s("stone_brick_stairs[facing=south]"));
        for (int x = 4; x < n - 3; x += 6) {
            p.fill(x, 2, 2, x, 5, 2, s("dark_oak_log")); p.set(x + 2, 5, 2, House.LAMP);
            if (x % 12 == 4) p.fill(x + 1, 2, 2, x + 3, 2, 2, s("spruce_slab"));
        }
        for (int x = 2; x < n - 2; x++) for (int z = 0; z < 5; z++) if (Plan.noise(p.wx(x, z) / 6.0, 3, 9) < 0.45) p.set(x, 6, z, s(z == 2 ? "deepslate_tiles" : "deepslate_tile_slab"));
    }

    /** 埠頭の門形クレーン。x 方向に 30(海側へ張り出す)、z 方向 11 */
    public static void gantry(Pen p) {
        short a = s("orange_concrete"), b = s("red_concrete");
        for (int x : new int[]{0, 13}) for (int z : new int[]{0, 10}) p.fill(x, 1, z, x, 20, z, a);
        for (int x : new int[]{0, 13}) { p.fill(x, 8, 0, x, 8, 10, b); p.fill(x, 20, 0, x, 20, 10, b); }
        for (int z : new int[]{0, 10}) p.fill(0, 20, z, 13, 20, z, b);
        for (int k = 0; k < 6; k++) { p.set(0, 9 + k * 2, 2 + k, BARS); p.set(13, 9 + k * 2, 2 + k, BARS); }
        p.fill(-5, 21, 4, 32, 21, 6, DECK); p.fill(-5, 22, 4, 32, 22, 4, BARS); p.fill(-5, 22, 6, 32, 22, 6, BARS);
        p.fill(3, 22, 3, 7, 25, 7, s("white_concrete")); p.air(4, 22, 4, 6, 24, 6); p.fill(3, 23, 4, 3, 23, 6, Pal.AIR); p.fill(7, 22, 5, 7, 23, 5, Pal.AIR);
        for (int y = 26; y < 31; y++) p.set(5, y, 5, a);
        for (int k = 0; k < 14; k++) p.set(6 + k, 30 - k * 9 / 14, 5, BARS);
        for (int y = 14; y < 21; y++) p.set(22, y, 5, s("iron_chain")); p.fill(21, 13, 3, 23, 13, 7, s("yellow_concrete"));
        for (int y = 1; y <= 21; y++) { p.set(1, y, 0, s("ladder[facing=east]")); }
        p.set(1, 21, 1, DECK); p.fill(1, 21, 0, 1, 21, 3, DECK); p.set(1, 21, 0, s("ladder[facing=east]"));
    }

    /** 岸に着いた貨物船。z 方向に 62、幅 15。y=0 が水面 */
    public static void ship(Pen p) {
        short[] hull = Pal.mix("red_terracotta"), up = Pal.mix("blue_concrete*5", "blue_terracotta"), deck = Pal.mix("gray_concrete*3", "cyan_terracotta");
        for (int z = 0; z < 62; z++) {
            int in = z < 10 ? (10 - z) * 7 / 10 : z > 57 ? z - 57 : 0;
            for (int x = in; x < 15 - in; x++) {
                boolean e = x == in || x == 14 - in || z == 0 || z == 61 || z < 10 && (x < in + 1 || x > 13 - in);
                for (int y = -5; y <= 5; y++) if (e || y == -5) p.mix(x, y, z, y < 1 ? hull : up); else if (y > -5) p.set(x, y, z, Pal.AIR);
                p.mix(x, 5, z, deck);
                if (e && z % 5 != 2) p.set(x, 6, z, s("light_gray_concrete"));
            }
        }
        p.fill(2, 5, 47, 12, 16, 57, s("white_concrete"));  // 船橋
        for (int f = 0; f < 3; f++) {
            p.air(3, 6 + f * 4, 48, 11, 8 + f * 4, 56); p.fill(3, 7 + f * 4, 47, 11, 8 + f * 4, 47, f == 2 ? Pal.AIR : s("light_blue_stained_glass_pane"));
            for (int x : new int[]{2, 12}) p.fill(x, 7 + f * 4, 50, x, 8 + f * 4, 53, Pal.AIR);
            p.set(7, 8 + f * 4, 52, House.LAMP);
            int zz = f % 2 == 0 ? 56 : 55;
            for (int k = 0; k < 4; k++) { int x = f % 2 == 0 ? 4 + k : 8 - k; p.air(x, 6 + f * 4 + k, zz, x, 10 + f * 4 + k > 16 && f == 2 ? 17 : 9 + f * 4 + k, zz); p.set(x, 6 + f * 4 + k, zz, House.stair("stone_brick", f % 2 == 0 ? "east" : "west")); }
        }
        p.air(6, 6, 47, 8, 8, 47); p.air(2, 6, 54, 2, 7, 55);
        p.ring(2, 17, 47, 12, 17, 57, Pal.mix("iron_bars")); p.fill(6, 17, 50, 8, 22, 51, s("orange_concrete")); p.fill(7, 23, 50, 7, 26, 50, BARS);
        for (int z = 12; z < 42; z += 8) for (int x = 2; x < 12; x += 4) { int n = p.rnd(x, 1, z, 3); for (int k = 0; k <= n; k++) Props.container(p.at(x, 5 + k * 3, z, 0), k, false); }
    }

    /** 船への渡り板。x 方向に n、1段ずつ下がる */
    public static void gangway(Pen p, int n, int up) { for (int x = 0; x < n; x++) for (int z = 0; z < 3; z++) p.set(x, Math.min(up, x), z, s("spruce_planks")); }

    /** 温室 9×n。骨組みとガラス、両端と横に口 */
    public static void greenhouse(Pen p, int n) {
        String[] crop = {"carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]", "wheat[age=5]"};
        short c = s(crop[p.rnd(1, 1, 1, 4)]);
        for (int z = 0; z < n; z++) {
            boolean rib = z % 5 == 0 || z == n - 1;
            for (int x = 0; x < 9; x++) {
                int y = x == 0 || x == 8 ? 3 : x == 1 || x == 7 ? 4 : 5;
                boolean gone = p.rnd(x, 1, z, 100) < 14;
                if (rib || !gone) p.set(x, y, z, rib ? s("white_concrete") : s("glass"));
                if (x == 0 || x == 8) for (int v = 1; v < 3; v++) if (rib || p.rnd(x, v, z, 100) > 22) p.set(x, v, z, rib ? s("white_concrete") : v == 1 ? s("smooth_stone") : s("glass"));
                if ((z == 0 || z == n - 1)) for (int v = 1; v < y; v++) p.set(x, v, z, x > 2 && x < 6 && v < 4 ? Pal.AIR : s("glass"));
                if (x > 0 && x < 8 && x != 4 && z > 0 && z < n - 1) { p.set(x, 0, z, s("farmland[moisture=7]")); p.set(x, 1, z, c); }
            }
            if (z % 10 == 5) p.set(4, 4, z, House.LAMP);
        }
        p.fill(4, 0, 0, 4, 0, n - 1, s("packed_mud"));
        for (int x : new int[]{0, 8}) p.air(x, 1, n / 2 - 1, x, 2, n / 2);
    }

    /** 迎撃ミサイルの発射機 7×9 */
    public static void launcher(Pen p) {
        p.fill(1, 1, 0, 5, 1, 8, s("green_terracotta")); p.fill(1, 1, 0, 5, 1, 1, s("gray_concrete"));
        for (int z : new int[]{1, 4, 7}) { p.set(1, 1, z, s("black_concrete")); p.set(5, 1, z, s("black_concrete")); }
        for (int k = 0; k < 7; k++) { p.fill(1, 2 + k * 3 / 4, 7 - k, 5, 4 + k * 3 / 4, 7 - k, s(k == 6 ? "light_gray_concrete" : "green_concrete")); if (k == 6) for (int x = 1; x <= 5; x += 2) p.set(x, 7, 1, s("red_concrete")); }
    }
    /** 回転式レーダー 7×7 */
    public static void radar(Pen p) {
        p.fill(1, 1, 1, 5, 3, 5, s("green_terracotta")); p.air(2, 1, 1, 4, 3, 4); p.set(3, 3, 3, House.LAMP);
        p.fill(3, 4, 3, 3, 6, 3, s("light_gray_concrete"));
        for (int x = -1; x <= 7; x++) for (int y = 6; y <= 10; y++) if (Math.abs(x - 3) + Math.abs(y - 8) < 6) p.set(x, y, Math.abs(x - 3) > 2 ? 2 : 3, s((x + y) % 2 == 0 ? "white_concrete" : "light_gray_concrete"));
        for (int k = 0; k < 3; k++) p.set(6, 1 + k, 4 - k, s("stone_brick_stairs[facing=north]"));
    }
    /** 半球のレーダードーム */
    public static void dome(Pen p, int r) {
        p.cyl(r, r, r, 0, 3, CONC, false); p.cyl(r, r, r - 1, 1, 3, Pal.mix("air"), false);
        for (int y = 0; y <= r; y++) { double q = Math.sqrt(r * r - y * y); if (q > 0.5) p.cyl(r, r, q, y + 4, y + 4, Pal.mix("white_concrete*5", "light_gray_concrete"), true); }
        p.cyl(r, r, 1, r + 4, r + 4, Pal.mix("white_concrete"), false);
        p.air(r, 1, 0, r, 3, 1); p.set(r, 3, r, House.LAMP); p.fill(r, 4, r, r, 4, r, s("light_gray_concrete"));
    }

    /** コンクリートの高い壁。x 方向に n、高さ 7。上に通路はなく、所々に銃眼 */
    public static void wall(Pen p, int n) {
        for (int x = 0; x < n; x++) {
            p.fill(x, 0, 0, x, 7, 0, x % 4 == 0 ? Pal.mix("light_gray_concrete") : Pal.mix("smooth_stone*3", "light_gray_concrete*2"));
            p.set(x, 8, 0, BARS);
            if (x % 12 == 6) { p.set(x, 2, 0, Pal.AIR); }
            if (x % 9 == 4) { p.fill(x, 1, 1, x + 2, 1, 1, s("light_gray_concrete")); }
        }
    }
    /** 壁ぎわの監視塔 7×7、床は y=9、階段つき */
    public static void guard(Pen p) {
        p.ring(0, 0, 0, 6, 8, 6, CONC); p.fill(0, 0, 0, 6, 0, 6, CONC); p.air(1, 1, 1, 5, 8, 5);
        int[][] q = {{1, 1}, {2, 1}, {3, 1}, {4, 1}, {5, 1}, {5, 2}, {5, 3}, {5, 4}, {5, 5}, {4, 5}, {3, 5}, {2, 5}, {1, 5}, {1, 4}, {1, 3}, {1, 2}};
        p.fill(0, 9, 0, 6, 9, 6, s("smooth_stone"));
        for (int k = 0; k < 9; k++) { p.fill(q[k + 1][0], 1, q[k + 1][1], q[k + 1][0], k + 1, q[k + 1][1], CONC); p.air(q[k + 1][0], k + 2, q[k + 1][1], q[k + 1][0], k + 4, q[k + 1][1]); }
        p.air(0, 1, 3, 0, 3, 3); p.set(3, 5, 3, s("smooth_stone")); p.set(3, 4, 3, House.LAMP);
        p.ring(-1, 9, -1, 7, 9, 7, Pal.mix("smooth_stone")); p.ring(-1, 10, -1, 7, 10, 7, Pal.mix("light_gray_concrete"));
        for (int x : new int[]{-1, 7}) for (int z : new int[]{-1, 7}) p.fill(x, 11, z, x, 12, z, s("gray_concrete"));
        p.fill(-2, 13, -2, 8, 13, 8, s("gray_concrete")); p.set(3, 12, 3, House.LAMP);
        for (int y = 3; y < 8; y += 3) { p.set(0, y, 3, Pal.AIR); p.set(6, y, 3, Pal.AIR); p.set(3, y, 6, Pal.AIR); }
    }
    /** 検問の屋根。道(x 方向)をまたぐ 12×17 */
    public static void gate(Pen p) {
        for (int x : new int[]{1, 10}) for (int z : new int[]{0, 16}) p.fill(x, 1, z, x, 6, z, s("light_gray_concrete"));
        p.fill(0, 7, -1, 11, 7, 17, s("white_concrete")); p.ring(0, 8, -1, 11, 8, 17, Pal.mix("blue_concrete*3", "white_concrete"));
        for (int z = 3; z < 16; z += 5) p.set(5, 6, z, House.LAMP);
        for (int z : new int[]{1, 14}) { p.ring(4, 1, z, 7, 3, z + 1, CONC); p.fill(4, 2, z, 7, 2, z + 1, s("glass_pane")); }
    }
    /** ミサイル陣地などを囲む土盛り。w×d、正面が開く */
    public static void revet(Pen p, int w, int d) {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            int e = Math.min(Math.min(x, w - 1 - x), d - 1 - z);
            if (e > 1) { p.mix(x, 0, z, Pal.mix("gravel*2", "coarse_dirt", "packed_mud")); p.air(x, 1, z, x, 3, z); continue; }
            p.fill(x, 1, z, x, e == 1 ? 3 : 2, z, Props.HESCO);
        }
        p.fill(w - 1, 1, d / 2, w - 1, 1, d / 2 + 1, Props.HESCO); p.air(w - 1, 2, d / 2, w - 1, 4, d / 2 + 1); p.air(w - 2, 3, d / 2, w - 2, 4, d / 2 + 1);
    }

    /** 旅客機の残骸。機首は -z。長さ 34、翼幅 31 */
    public static void plane(Pen p, String c) {
        short w = s("white_concrete"), g = s("light_gray_concrete");
        for (int z = 0; z < 34; z++) {
            double r = z < 5 ? 1.2 + z * 0.3 : z > 26 ? 2.6 - (z - 26) * 0.22 : 2.6;
            for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) {
                double q = Math.hypot(x, y);
                if (q > r + 0.2) continue;
                short b = q < r - 0.8 ? y == -1 ? g : Pal.AIR : y == 0 && z % 2 == 0 && z > 5 ? s("light_blue_stained_glass") : y < -1 ? g : y == 1 && Math.abs(x) > 1 ? s(c + "_concrete") : w;
                p.set(15 + x, 5 + y, z, b);
            }
        }
        for (int k = 3; k <= 15; k++) for (int z = 13 + k * 2 / 3; z < 19 + k / 2; z++) { p.set(15 + k, 4, z, g); if (k < 11) p.set(15 - k, 4, z, g); }
        for (int x : new int[]{8, 22}) p.fill(x - 1, 2, 14, x + 1, 3, 18, s("gray_concrete"));
        for (int k = 0; k < 7; k++) p.fill(15, 7 + k, 28 + k / 2, 15, 7 + k, 33, s(c + "_concrete"));
        p.fill(10, 6, 30, 20, 6, 32, g);
        for (int z : new int[]{4, 17}) p.fill(z == 4 ? 15 : 13, 1, z, z == 4 ? 15 : 17, 1, z, s("black_concrete"));
        p.air(17, 3, 8, 18, 6, 9); p.carve(19, 6, 23, 3.4, 1);
        for (int k = 0; k < 3; k++) p.fill(18 + k, 1, 8, 18 + k, 3 - k, 9, s("smooth_stone"));
    }

    /** 管制塔 9×9、展望室の床は y=hh。中をらせん階段で上がる */
    public static void control(Pen p, int hh) {
        p.ring(1, 0, 1, 7, hh, 7, Pal.mix("white_concrete*4", "light_gray_concrete")); p.fill(1, 0, 1, 7, 0, 7, CONC); p.air(2, 1, 2, 6, hh, 6);
        p.fill(-1, hh, -1, 9, hh, 9, s("smooth_stone"));
        int[][] q = {{2, 2}, {3, 2}, {4, 2}, {5, 2}, {6, 2}, {6, 3}, {6, 4}, {6, 5}, {6, 6}, {5, 6}, {4, 6}, {3, 6}, {2, 6}, {2, 5}, {2, 4}, {2, 3}};
        for (int k = 1; k <= hh; k++) { int[] a = q[k % 16]; p.set(a[0], k, a[1], s("smooth_stone")); for (int v = 1; v <= 3; v++) if (k + v >= hh) p.set(a[0], k + v, a[1], Pal.AIR); if (k % 8 == 4) p.set(4, k, 4, s("sea_lantern")); }
        p.air(4, 1, 1, 5, 3, 1);
        for (int y = 5; y < hh - 2; y += 5) { p.set(4, y, 1, Pal.AIR); p.set(1, y + 2, 4, Pal.AIR); p.set(7, y + 1, 4, Pal.AIR); }
        p.ring(-1, hh + 1, -1, 9, hh + 1, 9, Pal.mix("white_concrete")); 
        for (int k = -1; k <= 9; k++) if ((k + 1) % 5 == 0) for (int e : new int[]{-1, 9}) { p.fill(k, hh + 2, e, k, hh + 3, e, s("light_gray_concrete")); p.fill(e, hh + 2, k, e, hh + 3, k, s("light_gray_concrete")); }
        p.fill(-1, hh + 4, -1, 9, hh + 4, 9, s("light_gray_concrete")); p.set(4, hh + 3, 4, House.LAMP); p.fill(4, hh + 5, 4, 4, hh + 9, 4, BARS);
    }

    /** 上陸用舟艇 5×11。前(北)が開く */
    public static void landing(Pen p) {
        p.fill(0, 0, 1, 4, 0, 10, DARK); p.ring(0, 1, 1, 4, 2, 10, DARK); p.air(1, 1, 0, 3, 2, 2);
        for (int x = 1; x < 4; x++) p.set(x, 0, 0, s("iron_trapdoor[half=top]"));
        p.fill(1, 1, 8, 3, 3, 9, s("gray_concrete")); p.fill(1, 3, 8, 3, 3, 8, s("light_blue_stained_glass"));
    }
}
