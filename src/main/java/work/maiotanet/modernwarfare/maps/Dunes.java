package work.maiotanet.modernwarfare.maps;

import java.util.List;

/** 大きくうねる砂丘の油田。西と東に本拠地。中央に貯蔵タンク、油井やぐら群、砂に埋もれた隊商宿、墜落した輸送機、砂丘を渡るパイプライン */
final class Dunes extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("gray_concrete*4", "cyan_terracotta*2", "gray_concrete_powder"), Pal.mix("gravel*2", "coarse_dirt", "sand"), 1, Pal.of("yellow_concrete"));
    private static final Pave TRACK = new Pave(Pal.mix("packed_mud*4", "coarse_dirt*2", "gravel"), Pal.mix("sand*3", "coarse_dirt"), 1, (short) 0);
    private static final short[] YARD = Pal.mix("sand*3", "gravel*2", "smooth_stone", "coarse_dirt", "light_gray_concrete_powder"), OIL = Pal.mix("black_concrete_powder*2", "coal_block", "brown_concrete_powder*2", "gravel"),
            COURT = Pal.mix("smooth_sandstone*3", "cut_sandstone*2", "packed_mud"), WALL = Pal.mix("sandstone*4", "cut_sandstone*2", "mud_bricks"),
            ADOBE = Pal.mix("mud_bricks*3", "packed_mud*2"), ROCK = Pal.mix("sandstone*3", "terracotta*2", "brown_terracotta");
    private static final House.Style CABIN = new House.Style(Pal.mix("white_concrete*6", "light_gray_concrete"), Pal.mix("light_gray_concrete"), Pal.mix("orange_terracotta"), Pal.mix("smooth_stone"),
            Pal.mix("light_gray_concrete*3", "gray_concrete"), "stone_brick", Pal.of("glass_pane"), 2, 4, 45, false, 0, false, "plant");
    private static final House.Style DEPOT = new House.Style(Pal.mix("yellow_terracotta*5", "orange_terracotta"), Pal.mix("bricks*3", "terracotta"), Pal.mix("brown_terracotta"), Pal.mix("spruce_planks"),
            Pal.mix("smooth_stone*3", "andesite"), "spruce", Pal.of("iron_bars"), 1, 3, 30, false, 0, false, "brick");

    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "油井やぐら群", -150, -140, 24), Maps.flag("B", "埋もれた隊商宿", -150, 140, 22),
                Maps.flag("C", "貯蔵タンク基地", 0, 0, 22), Maps.flag("D", "積出し場", 150, -140, 22), Maps.flag("E", "飯場の町", 150, 140, 22),
                Maps.flag("F", "墜落した輸送機", 0, -190, 24), Maps.flag("G", "送油ポンプ場", 0, 190, 22));
        return Maps.def("dunes", "砂丘の油田", "うねる砂丘に広がる油田。貯蔵タンクと油井やぐら、砂に埋もれた隊商宿と墜落機を、長いパイプラインが結ぶ", f, Maps.Edge.WEST, Maps.Edge.EAST,
                new MapDef.Base(-96, -34, 90, 7), new MapDef.Base(-82, 40, -90, 7), new MapDef.Base(96, 34, 90, 7), new MapDef.Base(82, -40, -90, 7),
                "西の油井地帯", "タンクの列", "東の積出し地", 6000, false, "SAND");
    }

    Dunes(MapDef d) { super(d, 52, "sandstone", 83011); }

    // ---- 地形 ----
    /** 砂丘の波の位置 0..1。0.7 までが風上のゆるい坂、その先が風下の急な面 */
    private static double phase(int x, int z) {
        double u = (x * 0.86 + z * 0.51 + 40 * noise(x / 140.0, z / 140.0, 3) + 16 * noise(x / 47.0, z / 47.0, 4)) / 92.0;
        return u - Math.floor(u);
    }

    @Override public double land(int x, int z) {
        double t = phase(x, z), wave = t < 0.68 ? ease(t / 0.68) : 1 - ease((t - 0.68) / 0.32);
        double amp = 12.5 * Math.clamp(0.65 + 0.9 * noise(x / 120.0, z / 120.0, 5), 0.1, 1);
        double h = 65 + fbm(x, z, 70, 2, 6) * 2 + amp * wave + 2.5 * Math.max(0, noise(x / 24.0, z / 24.0, 7));
        double edge = Math.max(Math.abs(z) - 300, Math.abs(x) - 350);                 // 外周の大砂丘
        return h + 30 * ease(edge / 90) * (0.6 + 0.4 * ridge(x, z, 90, 3, 8));
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 1000;
        double t = phase(x, z), n = noise(x / 30.0, z / 30.0, 41) + 0.35 * noise(x / 7.0, z / 7.0, 42) + (r % 100 - 50) / 300.0;
        s.sub = Pal.of("sandstone");
        String top = "sand";
        if (t > 0.66 && t < 0.70 && h > 71) top = "smooth_sandstone";                 // 稜線
        else if (t > 0.70 && t < 0.93 && h > 69) top = r % 9 < 4 ? "red_sand" : "sand";
        else if (h < 69 && n > 0.55) top = n > 0.78 ? "coarse_dirt" : "packed_mud";  // 砂丘の間の固い地面
        else if (h < 69 && n < -0.7) top = "gravel";
        s.top = Pal.of(top);
        if (top.equals("sand") || top.equals("packed_mud")) { if (r < 8) s.deco = Pal.of("dead_bush"); else if (r < 22 && h < 70) s.deco = Pal.of("short_dry_grass"); }
    }

    // ---- 組み立て ----
    @Override public void build() {
        prepare(66, 66, 66, 66, 66, 66, 66, 66, 66);
        for (MapDef.Flag f : def.flags()) flat(f.x(), f.z(), 30, 30, 66, 30);
        roads();
        reserve();
        serai();
        derricks();
        tankFarm();
        crash();
        pumpStation();
        terminal();
        camp();
        pipelines();
        settlements();
        dress();
    }

    private static final int[] NORTH = {-266, -44, -232, -74, -196, -112, -172, -140, -112, -158, -60, -168, 0, -172, 60, -160, 112, -142, 172, -124, 204, -96, 236, -66, 266, -44},
            SOUTH = {-266, 44, -236, 70, -206, 110, -172, 132, -116, 142, -62, 172, 0, 168, 58, 170, 118, 156, 172, 130, 200, 100, 238, 68, 266, 44},
            SPINE = {-266, 0, -224, 0, -176, -22, -126, -6, -78, 14, -36, 4, 0, 0, 36, -4, 78, -14, 126, 6, 176, 22, 224, 0, 266, 0};

    private void roads() {
        way(MAIN, 7, 9, 12, NORTH);
        way(MAIN, 7, 9, 12, SOUTH);
        way(MAIN, 7, 9, 12, SPINE);
        way(TRACK, 7, 8, 10, -150, -140, -150, -90, -126, -40, -126, -6, -130, 46, -150, 92, -150, 140, -150, 172);
        way(TRACK, 7, 8, 10, 150, 140, 150, 90, 126, 40, 126, 6, 130, -46, 150, -92, 150, -140, 150, -172);
        way(TRACK, 7, 8, 10, 0, -190, 0, -150, -22, -96, -16, -44, 0, -10, 0, 10, 16, 44, 22, 96, 0, 150, 0, 190);
        way(TRACK, 7, 8, 10, 0, -190, -70, -214, -140, -232, -214, -206, -262, -130, -276, -50, -266, -20);
        way(TRACK, 7, 8, 10, 0, -190, 70, -216, 142, -228, 214, -200, 262, -126, 276, -50, 266, -20);
        way(TRACK, 7, 8, 10, 0, 190, -68, 216, -142, 230, -216, 204, -262, 128, -276, 50, -266, 20);
        way(TRACK, 7, 8, 10, 0, 190, 68, 214, 140, 232, 212, 206, 262, 130, 276, 50, 266, 20);
    }

    /** 砂をかぶった作業場。縁は不ぞろい */
    private void yard(int cx, int cz, int rx, int rz) {
        for (int z = cz - rz - 6; z <= cz + rz + 6; z++) for (int x = cx - rx - 6; x <= cx + rx + 6; x++) {
            if (!in(x, z) || (occ[i(x, z)] & (ROAD | CLEAR)) != 0) continue;
            double q = Math.pow((x - cx) / (double) rx, 4) + Math.pow((z - cz) / (double) rz, 4);
            if (q + 0.7 * noise(x / 9.0, z / 9.0, 51) < 0.95) paint(x, z, YARD);
        }
    }

    // ---- 隊商宿 ----
    private static final int SX = -150, SZ = 140, SH = 24;
    private void serai() {
        for (int z = -SH; z <= SH; z++) for (int x = -SH; x <= SH; x++) {
            int m = Math.max(Math.abs(x), Math.abs(z)), k = i(SX + x, SZ + z);
            if (m >= SH - 6 && Math.min(Math.abs(x), Math.abs(z)) > 5) occ[k] |= BUILD;
            else if (m < SH - 6 && (occ[k] & ROAD) == 0) paint(SX + x, SZ + z, COURT);
        }
        piece(SX - SH - 9, SZ - SH - 9, SX + SH + 9, SZ + SH + 9, c -> {
            Pen p = new Pen(c, SX, 66, SZ, 0, 11);
            for (int z = -SH; z <= SH; z++) for (int x = -SH; x <= SH; x++) {
                int m = Math.max(Math.abs(x), Math.abs(z)), n = Math.min(Math.abs(x), Math.abs(z));
                if (m < SH - 6) continue;
                p.mix(x, 0, z, COURT);
                p.air(x, 1, z, x, 9, z);
                if (n <= 5) {                                        // 門。高さ 7、車両も通れる
                    if (m >= SH - 1) { p.fill(x, 8, z, x, 9, z, WALL); if (n == 5) p.fill(x, 1, z, x, 7, z, WALL); }
                    continue;
                }
                p.fill(x, 5, z, x, 5, z, WALL);                       // 屋根(歩ける)
                if (m == SH) { p.fill(x, 1, z, x, 6, z, WALL); if ((x + z & 1) == 0) p.mix(x, 7, z, WALL); if (n % 7 == 3) p.set(x, 3, z, Pal.AIR); }
                else if (m == SH - 6) {                              // 中庭側のアーチ
                    if (n % 4 == 2) p.fill(x, 1, z, x, 4, z, WALL); else p.mix(x, 4, z, WALL);
                } else if (n % 9 == 0) p.fill(x, 1, z, x, 4, z, ADOBE);
                else if (m == SH - 1 && n % 9 == 4) p.set(x, 1, z, Pal.of(n % 2 == 0 ? "barrel[facing=up]" : "hay_block"));
                if (m == SH - 3 && n % 9 == 4) p.set(x, 4, z, House.LAMP);
            }
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
                for (int a = SH - 4; a <= SH + 2; a++) for (int b = SH - 4; b <= SH + 2; b++) {     // 隅の塔
                    boolean e = a == SH - 4 || a == SH + 2 || b == SH - 4 || b == SH + 2;
                    if (e) { p.fill(sx * a, 1, sz * b, sx * a, 11, sz * b, WALL); if ((a + b & 1) == 0) p.mix(sx * a, 12, sz * b, WALL); }
                    else p.air(sx * a, 1, sz * b, sx * a, 11, sz * b);
                    p.mix(sx * a, 5, sz * b, WALL); p.mix(sx * a, 10, sz * b, WALL);
                }
                p.air(sx * (SH - 4), 1, sz * (SH - 2), sx * (SH - 4), 3, sz * (SH - 1));
                p.air(sx * (SH - 4), 6, sz * (SH - 2), sx * (SH - 4), 8, sz * (SH - 1));
                p.set(sx * (SH - 1), 9, sz * (SH - 1), House.LAMP);
                for (int k = 0; k < 5; k++) {                                       // 中庭から屋根へ
                    int zz = sz * (SH - 7), xx = sx * (6 + k);
                    for (int w = 0; w < 3; w++) {
                        p.fill(xx, 1, zz - sz * w, xx, k + 1, zz - sz * w, WALL);
                        p.set(xx, k + 1, zz - sz * w, House.stair("sandstone", sx > 0 ? "east" : "west"));
                        p.air(xx, k + 2, zz - sz * w, xx, k + 5, zz - sz * w);
                    }
                }
            }
            // 北西から吹き寄せた砂。屋根まで歩いて上がれる
            for (int z = -SH - 9; z <= SH + 9; z++) for (int x = -SH - 9; x <= SH + 9; x++) {
                int out = Math.max(-SH - x, Math.abs(z) - SH), west = -SH - x;
                if (west < 1 || west > 8 || Math.abs(z) < 7) continue;
                int up = 6 - west + (int) Math.round(1.4 * noise((SX + x) / 6.0, (SZ + z) / 6.0, 12));
                for (int y = 1; y <= Math.min(6, up); y++) p.set(x, y, z, Pal.of(y == up ? "sand" : "sandstone"));
            }
            for (int z = -SH + 1; z < -6; z++) for (int x = -SH + 1; x < -5; x++) {  // 中庭の隅の砂山
                int up = (int) Math.round(4.5 - Math.hypot(x + SH - 2, z + SH - 2) * 0.35);
                for (int y = 1; y <= up; y++) p.set(x, y, z, Pal.of("sand"));
            }
        });
        for (int[] a : new int[][]{{-12, -12}, {12, -12}, {-12, 12}, {12, 12}}) prop(SX + a[0], SZ + a[1], 1, 1, 0, Props::palm);
        prop(SX - 10, SZ + 2, 5, 5, 0, p -> { p.ring(0, 1, 0, 4, 1, 4, Pal.mix("sandstone")); p.fill(1, 1, 1, 3, 1, 3, Pal.of("smooth_sandstone")); for (int e : new int[]{0, 4}) p.fill(e, 1, 2, e, 3, 2, Pal.of("spruce_fence")); p.fill(0, 4, 1, 4, 4, 3, Pal.of("spruce_slab")); });
        prop(SX + 10, SZ - 3, 5, 4, 3, p -> Props.stall(p, "red")); prop(SX + 10, SZ + 6, 5, 4, 3, p -> Props.stall(p, "cyan"));
        prop(SX - 8, SZ - 8, 7, 2, 0, p -> Props.bags(p, 7)); prop(SX + 8, SZ + 12, 3, 3, 0, Props::crates);
    }

    // ---- 油井 ----
    private void derricks() {
        int[][] at = {{-176, -162}, {-124, -170}, {-182, -112}, {-122, -112}, {-208, -150}, {-92, -140}, {176, 112}, {120, 178}, {-196, 50}};
        for (int[] a : at) {
            site("油井やぐら", a[0], a[1], 11, 11, 0, 2, p -> derrick(p, 28 + p.rnd(1, 1, 1, 6)));
            yard(a[0], a[1], 11, 11);
        }
        int[][] jacks = {{-160, -178}, {-140, -96}, {-198, -128}, {-106, -124}, {-108, -186}, {-166, -76}, {-228, -116}, {-76, -112}, {-220, -176}, {-58, -138}, {196, 150}, {96, 196}, {-60, 120}, {62, -122}};
        int n = 0;
        for (int[] a : jacks) { prop(a[0], a[1], 5, 13, n++ % 4, Dunes::pumpjack); crater(a[0] + 9, a[1] + 8, 3, OIL); }
        for (int[] a : new int[][]{{-196, -176}, {-100, -96}}) site("原油タンク", a[0], a[1], 13, 13, 0, 1, p -> Props.oilTank(p, 6, 8, "brown", false));
    }

    private static void derrick(Pen p, int hh) {
        short leg = Pal.of("waxed_exposed_copper"), brace = Pal.of("iron_bars");
        p.fill(0, 0, 0, 10, 0, 10, Pal.mix("gray_concrete*3", "smooth_stone", "black_concrete"));
        for (int y = 1; y <= hh; y++) {
            int in = y * 4 / hh, o = 10 - in;
            for (int x : new int[]{in, o}) for (int z : new int[]{in, o}) p.set(x, y, z, leg);
            if (y % 6 == 0) { p.ring(in, y, in, o, y, o, Pal.mix("waxed_exposed_cut_copper_slab[type=top]")); }
            int k = y % 6, w = o - in;
            if (k > 0 && y > 3) for (int e : new int[]{in, o}) { p.set(in + k * w / 6, y, e, brace); p.set(o - k * w / 6, y, e, brace); p.set(e, y, in + k * w / 6, brace); p.set(e, y, o - k * w / 6, brace); }
        }
        p.fill(3, hh + 1, 3, 7, hh + 1, 7, Pal.of("smooth_stone_slab[type=top]"));
        p.fill(4, hh + 2, 4, 6, hh + 3, 6, Pal.of("orange_concrete")); p.set(5, hh + 4, 5, Pal.of("lightning_rod"));
        p.fill(5, 1, 5, 5, hh, 5, Pal.of("stone_brick_wall"));
        // 作業台(y=4)。階段で上がって撃ち下ろせる
        for (int x = 2; x <= 8; x++) for (int z = 2; z <= 8; z++) if (x != 5 || z != 5) p.set(x, 4, z, Pal.of("smooth_stone_slab[type=top]"));
        for (int k = 0; k < 4; k++) { p.set(5, k + 1, 11 - k, House.stair("stone_brick", "north")); p.air(5, k + 2, 11 - k, 5, k + 4, 11 - k); }
        p.set(2, 5, 2, Pal.of("barrel[facing=up]")); p.set(8, 5, 8, Pal.of("barrel[facing=up]")); p.set(5, 9, 6, Pal.of("sea_lantern"));
        p.fill(1, 1, 1, 2, 2, 3, Pal.of("yellow_terracotta"));
    }

    /** 首振りポンプ 5×13 */
    private static void pumpjack(Pen p) {
        short body = Pal.of(p.rnd(1, 1, 1, 2) == 0 ? "yellow_concrete" : "orange_concrete"), k = Pal.of("black_concrete");
        p.fill(1, 1, 1, 3, 1, 11, Pal.of("light_gray_concrete"));
        for (int y = 2; y <= 6; y++) { int d = (6 - y) / 2; p.set(1, y, 6 - d, k); p.set(3, y, 6 - d, k); p.set(1, y, 6 + d, k); p.set(3, y, 6 + d, k); }
        p.fill(1, 6, 6, 3, 6, 6, k);
        int tilt = p.rnd(2, 1, 1, 3) - 1;
        for (int z = 2; z <= 10; z++) p.set(2, 7 + (z - 6) * tilt / 4, z, body);
        p.fill(2, 6 - tilt, 1, 2, 9 - tilt, 1, body); p.set(2, 8 - tilt, 0, body);
        p.fill(2, 2, 0, 2, 5 - tilt, 0, Pal.of("iron_chain"));
        p.fill(1, 2, 9, 3, 3, 11, Pal.of("gray_concrete")); p.fill(2, 4, 10, 2, 6 + tilt, 10, Pal.of("iron_bars"));
    }

    // ---- 貯蔵タンク ----
    private void tankFarm() {
        yard(0, 0, 70, 60);
        for (int[] a : new int[][]{{-32, -36}, {34, -38}, {-36, 36}, {32, 36}, {-62, -28}, {60, 28}}) site("大タンク", a[0], a[1], 17, 17, a[1] < 0 ? 2 : 0, 1, p -> Props.oilTank(p, 8, 10 + p.rnd(1, 1, 1, 4), "white", false));
        for (int[] a : new int[][]{{-60, 52}, {60, -54}}) site("球形タンク", a[0], a[1], 15, 15, 0, 1, Dunes::sphere);
        site("制御室", -22, 18, 12, 10, 3, 1, p -> House.draw(p, 12, 10, 2, CABIN, 0));
        site("守衛所", 22, -20, 10, 9, 1, 1, p -> House.draw(p, 10, 9, 2, CABIN, 1));
        for (int[] a : new int[][]{{-48, -64, 0}, {24, 62, 0}}) prop(a[0], a[1], 24, 4, a[2], p -> Works.pipes(p, 24));
        for (int[] a : new int[][]{{-12, -16, 0}, {13, 16, 2}, {-17, 4, 3}, {18, -6, 1}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.jersey(p, 7));
        for (int[] a : new int[][]{{-9, 24}, {10, -28}, {28, 14}, {-28, -14}, {46, 0}, {-46, 4}}) prop(a[0], a[1], 3, 3, 0, Props::barrels);
        prop(14, 34, 5, 5, 2, Props::nest); prop(-14, -34, 5, 5, 0, Props::nest);
    }

    /** 脚の付いた球形タンク 15×15 */
    private static void sphere(Pen p) {
        short[] w = Pal.mix("white_concrete*5", "light_gray_concrete");
        for (int y = 3; y <= 17; y++) { double q = Math.sqrt(Math.max(0, 50 - (y - 10) * (y - 10))); if (q > 0.8) p.cyl(7, 7, q, y, y, w, true); }
        for (int[] a : new int[][]{{2, 2}, {12, 2}, {2, 12}, {12, 12}, {0, 7}, {14, 7}, {7, 0}, {7, 14}}) p.fill(a[0], 1, a[1], a[0], a[0] == 0 || a[0] == 14 || a[1] == 0 || a[1] == 14 ? 9 : 7, a[1], Pal.of("gray_concrete"));
        p.cyl(7, 7, 7.3, 10, 10, Pal.mix("orange_concrete"), true);
        p.fill(7, 18, 7, 7, 19, 7, Pal.of("iron_bars"));
    }

    // ---- 墜落した輸送機 ----
    private void crash() {
        // 胴体は東西向き。機首は東
        for (int x = -110; x < -24; x++) for (int z = -228; z < -214; z++) if ((occ[i(x, z)] & (ROAD | CLEAR)) == 0 && Pal.hash(x, 1, z) % 100 < 70 - Math.abs(z + 221) * 8) paint(x, z, Pal.mix("coarse_dirt*3", "gravel*2", "black_concrete_powder"));
        flat(2, -222, 34, 26, 66, 14);
        draw(-22, 66, -245, 46, 46, 1, 6, Dunes::transport);
        mark(-22, -241, 24, -204, BUILD);
        for (int[] a : new int[][]{{-34, -212}, {32, -232}, {-30, -240}, {36, -206}}) prop(a[0], a[1], 5, 5, 0, p -> Props.rubble(p, 2));
        for (int[] a : new int[][]{{-18, -196, 0}, {16, -198, 0}, {-26, -184, 3}, {26, -184, 1}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        for (int[] a : new int[][]{{-12, -176}, {14, -180}, {30, -190}, {-32, -196}, {8, -204}, {-10, -202}}) prop(a[0], a[1], 3, 3, 0, Props::crates);
        prop(-40, -224, 3, 7, 1, p -> Props.container(p, 0, true)); prop(40, -222, 3, 7, 0, p -> Props.container(p, 0, true)); prop(-20, -172, 3, 9, 1, p -> Props.truck(p, true));
    }

    /** 輸送機の残骸。機首は z=0、長さ 46、翼幅 45。胴体の中を通り抜けられる */
    private static void transport(Pen p) {
        short[] skin = Pal.mix("light_gray_concrete*5", "gray_concrete", "light_gray_terracotta");
        short belly = Pal.of("gray_concrete"), glass = Pal.of("light_blue_stained_glass"), black = Pal.of("black_concrete");
        for (int z = 0; z < 46; z++) {
            if (z >= 31 && z <= 33) continue;                                  // 折れ目
            int cx = z > 33 ? 26 : 22;
            double r = z < 6 ? 2.0 + z * 0.45 : z > 40 ? 4.4 - (z - 40) * 0.4 : 4.6;
            int cy = z > 40 ? 3 + (z - 40) / 2 : 3;
            for (int x = -5; x <= 5; x++) for (int y = -5; y <= 5; y++) {
                double q = Math.hypot(x, y);
                if (q > r + 0.3 || cy + y < 0) continue;
                if (q < r - 0.8 && z > 0) { if (cy + y > 0) p.set(cx + x, cy + y, z, Pal.AIR); else p.set(cx + x, 0, z, belly); continue; }
                if (z >= 2 && z <= 5 && y >= 1 && y <= 2) p.set(cx + x, cy + y, z, glass);
                else if (y == 1 && z % 5 == 2 && Math.abs(x) > 2) p.set(cx + x, cy + y, z, Pal.AIR);
                else p.mix(cx + x, cy + y, z, y < -1 ? Pal.mix("gray_concrete") : skin);
            }
            if (z > 6 && z < 30 && z % 6 == 1) { p.set(cx - 3, 1, z, Pal.of("barrel[facing=up]")); p.set(cx + 3, 1, z + 2, Pal.of("spruce_planks")); }
            if (z % 9 == 4) p.set(cx, cy + (int) r - 1, z, House.LAMP);
        }
        p.air(20, 1, 0, 24, 3, 1);                                             // 割れた機首から入れる
        // 側面の扉
        p.air(16, 1, 9, 19, 3, 11); p.air(25, 1, 22, 28, 3, 24);
        // 高翼。右翼は折れて地面に刺さる
        for (int k = 1; k <= 22; k++) for (int z = 14 + k / 4; z < 22; z++) {
            p.mix(22 - k, 8, z, skin);
            if (k <= 8) p.mix(22 + k, 8, z, skin);
            else if (k >= 11) p.mix(22 + k, Math.max(1, 8 - (k - 10)), z + (k - 8) / 2, skin);
        }
        p.fill(18, 8, 14, 26, 8, 21, belly);
        for (int x : new int[]{5, 13, 30}) {                                  // 発動機
            int y = x == 30 ? 1 : 6;
            for (int z = 12; z < 19; z++) p.cyl(x, z, 1.2, y, y + 1, Pal.mix("gray_concrete"), false);
            p.fill(x - 2, y, 11, x + 2, y, 11, Pal.of("iron_bars")); p.fill(x, y - 1, 11, x, y + 2, 11, Pal.of("iron_bars")); p.set(x, y, 12, black);
        }
        // T 字の尾翼
        for (int y = 8; y <= 17; y++) p.fill(26, y, 38 + (y - 8) / 3, 26, y, 43 + (y - 8) / 4, y > 14 ? Pal.of("red_concrete") : Pal.of("light_gray_concrete"));
        p.fill(17, 18, 41, 35, 18, 45, Pal.of("light_gray_concrete"));
        // 吹き寄せる砂
        for (int z = 6; z < 40; z++) for (int x = 27; x < 34; x++) {
            int up = 34 - x - 3 + p.rnd(x / 3, 1, z / 3, 2);
            if (z < 13 || z > 26) for (int y = 1; y <= Math.min(3, up); y++) p.soft(x, y, z, Pal.of("sand"));
        }
    }

    // ---- ポンプ場 ----
    private void pumpStation() {
        yard(0, 198, 52, 40);
        site("ポンプ棟", -28, 210, 16, 22, 1, 1, p -> House.hall(p, 16, 22, 8, Pal.mix("light_gray_concrete*3", "white_concrete"), Pal.mix("cyan_terracotta"), Pal.mix("gray_concrete*4", "brown_terracotta"), false, true));
        site("ポンプ棟", 28, 210, 16, 22, 3, 1, p -> House.hall(p, 16, 22, 8, Pal.mix("light_gray_concrete*3", "light_gray_terracotta"), Pal.mix("orange_terracotta"), Pal.mix("gray_concrete*4", "brown_terracotta"), true, false));
        site("事務所", -28, 170, 14, 11, 0, 1, p -> House.draw(p, 14, 11, 3, CABIN, 0));
        site("蒸留塔", 26, 170, 7, 7, 0, 1, p -> Works.distill(p, 20, false)); site("蒸留塔", 38, 178, 7, 7, 0, 1, p -> Works.distill(p, 15, true));
        site("燃焼塔", 46, 226, 5, 5, 0, 1, p -> { Props.chimney(p, 28, 1.5); p.set(2, 29, 2, Pal.of("shroomlight")); p.set(2, 30, 2, Pal.of("orange_wool")); });
        for (int[] a : new int[][]{{-10, 214, 0}, {10, 214, 0}}) prop(a[0], a[1], 4, 18, 0, p -> Works.pipes(p.at(3, 0, 0, 1), 18));
        for (int[] a : new int[][]{{-14, 180, 1}, {14, 182, 3}, {0, 208, 2}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        for (int[] a : new int[][]{{-46, 190}, {46, 196}, {-12, 228}, {12, 166}}) prop(a[0], a[1], 3, 7, 0, p -> Props.container(p, 0, true));
    }

    // ---- 積出し場 ----
    private void terminal() {
        yard(152, -141, 50, 50);
        for (int[] a : new int[][]{{122, -176}, {176, -178}, {122, -110}}) site("積出しタンク", a[0], a[1], 15, 15, a[1] < -140 ? 2 : 0, 1, p -> Props.oilTank(p, 7, 9, "light_gray", a[0] == 176));
        site("出荷倉庫", 180, -108, 16, 22, 3, 1, p -> House.hall(p, 16, 22, 8, Pal.mix("yellow_terracotta*3", "terracotta"), Pal.mix("bricks"), Pal.mix("gray_concrete*4", "brown_terracotta"), true, true));
        site("出荷事務所", 150, -172, 18, 10, 2, 1, p -> House.draw(p, 18, 10, 2, CABIN, 0));
        site("荷役クレーン", 166, -100, 14, 11, 0, 0, Works::gantry);
        prop(140, -152, 16, 5, 0, p -> Works.platform(p, 16)); prop(164, -126, 16, 5, 0, p -> Works.platform(p, 16));
        for (int[] a : new int[][]{{132, -132}, {172, -154}, {136, -160}, {190, -140}, {110, -140}, {166, -110}}) prop(a[0], a[1], 3, 7, rnd.nextInt(4), p -> Props.container(p, 0, p.rnd(3, 1, 1, 2) == 0));
        for (int[] a : new int[][]{{138, -128}, {162, -152}, {128, -144}, {172, -138}}) prop(a[0], a[1], 3, 9, rnd.nextInt(4), p -> Props.truck(p, p.rnd(2, 2, 2, 2) == 0));
        for (int[] a : new int[][]{{140, -140, 3}, {162, -140, 1}, {150, -126, 2}, {150, -156, 0}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.jersey(p, 7));
    }

    // ---- 飯場の町 ----
    private void camp() {
        paint(132, 126, 170, 156, COURT);
        site("食堂", 128, 114, 18, 12, 2, 1, p -> House.draw(p, 18, 12, 2, DEPOT, 0));
        site("宿舎", 176, 166, 18, 10, 3, 1, p -> House.draw(p, 18, 10, 3, CABIN, 1));
        site("給水塔", 124, 160, 8, 8, 0, 1, Props::waterTower);
        for (int[] a : new int[][]{{136, 130, 1}, {164, 150, 3}, {162, 126, 2}}) prop(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "orange" : "light_blue"));
        for (int[] a : new int[][]{{140, 150}, {160, 134}}) prop(a[0], a[1], 7, 2, 0, p -> Props.bags(p, 7));
        along(12, 14, true, (x, z, r) -> house(x, z, 11, 9, r, 1 + rnd.nextInt(2), rnd.nextInt(3) == 0 ? DEPOT : CABIN, rnd.nextInt(6) == 0 ? 2 : 0), 108, 160, 150, 140, 150, 90);
    }

    // ---- パイプライン ----
    private void pipelines() {
        pipe(-192, -160, -108, -150, -74, -96, -46, -58, -14, -46);
        pipe(14, 46, 44, 66, 56, 110, 30, 140, 14, 168);
        pipe(46, -46, 82, -72, 100, -112, 122, -140, 132, -166);
        pipe(-46, 50, -80, 80, -104, 116, -110, 170, -60, 196, -44, 200);
        pipe(-116, -188, -60, -148, -16, -132, 40, -128, 96, -172, 130, -198, 196, -190);
        pipe(50, 196, 92, 176, 110, 132, 96, 80, 108, 30, 118, -40, 108, -90, 70, -100);
    }

    private void pipe(int... pts) {
        List<double[]> line = curve(pts);
        int n = line.size();
        int[] px = new int[n + 1], pz = new int[n + 1], lift = new int[n];
        for (int k = 0; k < n; k++) {
            px[k] = (int) Math.round(line.get(k)[0]); pz[k] = (int) Math.round(line.get(k)[1]);
            boolean road = false;
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) if (in(px[k] + a, pz[k] + b) && (occ[i(px[k] + a, pz[k] + b)] & (ROAD | CLEAR)) != 0) road = true;
            lift[k] = road ? 6 : k % 52 < 30 ? 3 : 0;            // 道は高くまたぎ、ほかは くぐる所と乗り越える所が交互
        }
        for (int k = 0; k < n; k++) {
            int x = px[k], z = pz[k];
            boolean alongX = Math.abs(line.get(Math.min(n - 1, k + 2))[0] - line.get(Math.max(0, k - 2))[0]) > Math.abs(line.get(Math.min(n - 1, k + 2))[1] - line.get(Math.max(0, k - 2))[1]);
            int sx = alongX ? 0 : 1, sz = alongX ? 1 : 0, q = k;
            int up = lift[k], near = Math.min(lift[Math.max(0, k - 1)], lift[Math.min(n - 1, k + 1)]);
            for (int w = 0; w < 2; w++) if (in(x + sx * w, z + sz * w) && (occ[i(x + sx * w, z + sz * w)] & (ROAD | CLEAR)) == 0) mark(x + sx * w, z + sz * w, x + sx * w, z + sz * w, BUILD);
            piece(x - 1, z - 1, x + 2, z + 2, c -> {
                int y = h[i(x, z)];
                short body = Pal.of(q % 13 == 0 ? "gray_concrete" : "waxed_oxidized_copper");
                for (int w = 0; w < 2; w++) {
                    int wx = x + sx * w, wz = z + sz * w;
                    c.set(wx, y + up + 1, wz, body);
                    if (up > 0) c.set(wx, y + up + 2, wz, body);
                    for (int v = y + near + 1; v < y + up + 1; v++) if (near < up) c.set(wx, v, wz, body);   // 立ち上がり
                }
                if (up == 3 && q % 9 == 4) for (int v = h[i(x, z)]; v <= y + up; v++) c.set(x, v, z, Pal.of("light_gray_concrete"));
            });
        }
    }

    // ---- 建物 ----
    private boolean level3(int x, int z, int w, int d) {
        double lo = 999, hi = -999;
        for (int a = -w / 2 - 2; a <= w / 2 + 2; a += 3) for (int b = -d / 2 - 2; b <= d / 2 + 2; b += 3) {
            if (!in(x + a, z + b)) return false;
            double v = hf[i(x + a, z + b)];
            lo = Math.min(lo, v); hi = Math.max(hi, v);
        }
        return hi - lo <= 4.5;
    }

    private boolean house(int x, int z, int w, int d, int rot, int floors, House.Style s, int damage) {
        if (nearFlag(x, z, 15) || Math.abs(x) > 250 && Math.abs(z) < 110) return false;
        if (!level3(x, z, (rot & 1) == 0 ? w : d, (rot & 1) == 0 ? d : w)) return false;
        return site(null, x, z, w, d, rot, 1, p -> House.draw(p, w, d, floors, s, damage));
    }

    /** 中心の周りに n 棟まで建てる。正面は中心を向く */
    private void village(int cx, int cz, int r0, int r1, int n, House.Style a, House.Style b) {
        for (int k = 0, made = 0; k < n * 30 && made < n; k++) {
            double g = rnd.nextDouble(Math.PI * 2), r = rnd.nextDouble(r0, r1);
            int x = cx + (int) (Math.cos(g) * r), z = cz + (int) (Math.sin(g) * r);
            int rot = Math.abs(cx - x) > Math.abs(cz - z) ? cx > x ? 1 : 3 : cz > z ? 2 : 0;
            int w = 10 + rnd.nextInt(4), d = 9 + rnd.nextInt(3), floors = 1 + rnd.nextInt(5) / 3 + rnd.nextInt(2), dm = rnd.nextInt(7) == 0 ? 2 : rnd.nextInt(6) == 0 ? 1 : 0;
            if (house(x, z, w, d, rot, floors, rnd.nextInt(3) == 0 ? b : a, dm)) made++;
        }
    }

    private void settlements() {
        village(SX, SZ, 38, 68, 20, Styles.MUD, Styles.SAND);
        village(-150, -140, 34, 72, 9, CABIN, DEPOT);
        village(0, 0, 58, 86, 10, CABIN, DEPOT);
        village(0, -190, 44, 76, 12, Styles.SAND, Styles.MUD);
        village(0, 190, 46, 76, 9, CABIN, DEPOT);
        village(150, -140, 40, 66, 10, CABIN, DEPOT);
        village(150, 140, 26, 70, 20, CABIN, DEPOT);
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()})
            if (b != def.blue() && b != def.red()) village(b.x(), b.z(), 16, 32, 5, Styles.SAND, Styles.MUD);
        // 道沿いと外れの小さな集落
        for (int[] a : new int[][]{{-216, -52}, {-214, 58}, {216, -52}, {214, 56}, {-70, -100}, {70, 100}, {-78, 112}, {80, -104}, {-236, -184}, {236, -184}, {-236, 186}, {236, 186}, {-72, -250}, {74, 252}, {-190, 244}, {190, -250}, {-236, 140}, {236, -130}, {-60, 250}, {90, -252}})
            village(a[0], a[1], 4, 26, 4, Styles.MUD, Styles.SAND);
        for (int[] a : new int[][]{{-100, 70}, {104, -54}, {-58, 216}, {62, -230}}) site(null, a[0], a[1], 14, 20, a[1] > 0 ? 1 : 3, 1, p -> House.hall(p, 14, 20, 8, Pal.mix("light_gray_concrete*3", "yellow_terracotta"), Pal.mix("orange_terracotta"), Pal.mix("gray_concrete*3", "brown_terracotta"), true, false));
        for (int[] a : new int[][]{{-206, -20}, {206, 20}, {-60, 42}, {60, -42}, {-200, 180}, {200, -168}, {-118, 60}, {118, -60}}) site(null, a[0], a[1], 7, 7, a[0] < 0 ? 1 : 3, 1, Works::guard);
    }

    // ---- 遮蔽物と飾り ----
    private static void rock(Pen p) { double q = 1.5 + p.rnd(1, 1, 1, 15) / 10.0; for (int x = -1; x < 6; x++) for (int z = -1; z < 6; z++) for (int y = 0; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.4 + y * y * 0.9) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, ROCK); }

    private static void ruin(Pen p) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 7; z++) { boolean e = x == 0 || x == 7 || z == 0 || z == 6; if (!e || x == 3 && z == 0 || x == 4 && z == 6) continue; for (int y = 1; y <= 1 + p.rnd(x / 2, 1, z / 2, 3); y++) p.mix(x, y, z, ADOBE); }
        p.soft(2, 1, 4, Pal.of("sand")); p.soft(1, 1, 1, Pal.of("sand"));
    }

    /** 予備の鋼管の山 */
    private static void stack(Pen p) {
        short a = Pal.of("waxed_exposed_copper"), b = Pal.of("light_gray_concrete");
        for (int x = 0; x < 8; x++) { p.set(x, 1, 0, x % 2 == 0 ? a : b); p.set(x, 1, 1, a); p.set(x, 1, 2, b); p.set(x, 2, 0, a); p.set(x, 2, 1, b); if (x > 0) p.set(x, 3, 0, a); }
    }

    private void dress() {
        for (int[] road : new int[][]{NORTH, SOUTH, SPINE}) {
            along(22, 7, false, (x, z, r) -> { if (Math.abs(x) < 258) prop(x, z, 1, 1, r, Props::pole); }, road);
            along(18, 9, true, (x, z, r) -> { switch (rnd.nextInt(7)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, r + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.bags(p, 6)); case 3 -> prop(x, z, 8, 3, r + 1 & 3, Dunes::stack); case 4 -> prop(x, z, 3, 6, r + 1 & 3, p -> Props.car(p, true)); case 5 -> prop(x, z, 5, 5, r, Dunes::rock); default -> prop(x, z, 3, 3, r, Props::barrels); } }, road);
        }
        for (int gz = -312; gz <= 312; gz += 14) for (int gx = -312; gx <= 312; gx += 14) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), k = rnd.nextInt(10), rot = rnd.nextInt(4);
            if (Math.abs(x) > 252 && Math.abs(z) < 108) continue;
            switch (k) {
                case 0 -> prop(x, z, 8, 7, rot, Dunes::ruin);
                case 1 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 2 -> prop(x, z, 8, 3, rot, Dunes::stack);
                case 3 -> prop(x, z, 6, 2, rot, p -> Props.hesco(p, 6, 2));
                case 4, 5, 6 -> prop(x, z, 5, 5, rot, Dunes::rock);
                case 7 -> prop(x, z, 3, 7, rot, p -> Props.container(p, -1, false));
                default -> { }
            }
        }
        for (int k = 0; k < 70; k++) crater(rnd.nextInt(-260, 260), rnd.nextInt(-280, 280), rnd.nextInt(2, 4), Pal.mix("sand*2", "coarse_dirt", "gravel"));
        scatter(24, -300, -280, 300, 280, 3, 3, Props::hedgehog); scatter(12, -250, -270, 250, 270, 5, 8, Props::tank);
        scatter(30, -190, 104, -110, 180, 1, 1, Props::palm); scatter(70, -300, -300, 300, 300, 1, 1, Props::snag);
    }
}
