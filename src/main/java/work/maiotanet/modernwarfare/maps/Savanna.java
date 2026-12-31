package work.maiotanet.modernwarfare.maps;

import java.util.List;

/** 赤土の草原の鉱山町。南と北に本拠地。斜めに横切る干上がった川、中央の精錬所と捨て石の山、トタン屋根の集落、柵の牧場、大樹の丘 */
final class Savanna extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("brown_concrete_powder*2", "packed_mud*2", "brown_terracotta", "coarse_dirt"), Pal.mix("red_sand*2", "coarse_dirt*2", "gravel"), 2, (short) 0);
    private static final Pave LANE = new Pave(Pal.mix("coarse_dirt*3", "packed_mud*2", "rooted_dirt"), Pal.mix("coarse_dirt", "red_sand"), 1, (short) 0);
    private static final short[] EARTH = Pal.mix("red_sand*2", "coarse_dirt*3", "packed_mud"), SLAG = Pal.mix("gravel*3", "andesite*2", "stone*2", "cobblestone", "tuff"),
            GRANITE = Pal.mix("granite*4", "polished_granite", "stone", "terracotta"), YARD = Pal.mix("gravel*3", "coarse_dirt*2", "andesite", "stone"), MOUND = Pal.mix("terracotta*3", "brown_terracotta", "packed_mud");
    private static final short FENCE = Pal.of("acacia_fence"), RAILWAY = Pal.of("rail[shape=north_south]");
    /** トタンの家。壁の色ちがい4種と錆びた切妻屋根 */
    private static final House.Style[] TIN = {tin("white_terracotta", "waxed_exposed_cut_copper", "waxed_exposed_cut_copper"), tin("light_blue_terracotta", "waxed_weathered_cut_copper", "waxed_weathered_cut_copper"),
            tin("light_gray_concrete", "deepslate_tiles", "deepslate_tile"), tin("yellow_terracotta", "waxed_cut_copper", "waxed_cut_copper")};
    private static final House.Style BARN = new House.Style(Pal.mix("mangrove_planks"), Pal.mix("stripped_mangrove_wood"), Pal.mix("stripped_birch_wood"), Pal.mix("spruce_planks"), Pal.mix("dark_oak_planks"),
            "spruce", Pal.of("glass_pane"), 2, 5, 40, false, 0, true, "cottage"),
            WORKS = new House.Style(Pal.mix("bricks*4", "terracotta", "granite"), Pal.mix("stone_bricks*3", "andesite"), Pal.mix("light_gray_concrete"), Pal.mix("smooth_stone"), Pal.mix("light_gray_concrete*2", "andesite"),
                    "stone_brick", Pal.of("iron_bars"), 2, 4, 20, false, 0, false, "brick");

    private static House.Style tin(String wall, String roof, String stair) {
        return new House.Style(Pal.mix(wall + "*6", "light_gray_terracotta"), Pal.mix("bricks", wall + "*2"), Pal.mix("stripped_acacia_wood"), Pal.mix("spruce_planks"), Pal.mix(roof), stair,
                Pal.of("glass_pane"), 2, 4, 40, false, 0, true, "cottage");
    }

    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "トタン屋根の集落", -140, 150, 24), Maps.flag("B", "柵の牧場", 140, 150, 24),
                Maps.flag("C", "精錬所", 0, 0, 22), Maps.flag("D", "立坑の町", -140, -150, 22), Maps.flag("E", "市場と給水塔", 140, -150, 22),
                Maps.flag("F", "大樹の丘", -190, 0, 22), Maps.flag("G", "捨て石の山", 190, 0, 22));
        return Maps.def("savanna", "赤土の鉱山町", "赤土の草原に開けた鉱山町。精錬所と捨て石の山、トタンの集落と牧場、大樹の丘を、干上がった川が斜めに分ける", f, Maps.Edge.SOUTH, Maps.Edge.NORTH,
                new MapDef.Base(-42, 94, 0, 7), new MapDef.Base(46, 80, 180, 7), new MapDef.Base(42, -94, 0, 7), new MapDef.Base(-20, -80, 180, 7),
                "南の集落と牧場", "精錬所の帯", "北の坑と市場", 12000, false, "ACACIA_LOG");
    }

    Savanna(MapDef d) { super(d, 52, "granite", 57219); }

    // ---- 地形 ----
    /** 干上がった川の中心の x */
    private static double river(int z) { return -0.32 * z - 64 + 17 * Math.sin(z / 47.0) + 5 * noise(z / 19.0, 5, 3); }

    private static final int[][] HEAPS = {{232, -34, 36, 16}, {226, 44, 30, 12}, {150, -34, 22, 9}, {48, -38, 26, 11}, {-30, 40, 20, 8}, {262, -100, 28, 13}};

    @Override public double land(int x, int z) {
        double h = 66 + 2.6 * fbm(x, z, 75, 3, 61) + 1.1 * fbm(x, z, 21, 2, 62);
        for (int[] m : new int[][]{{-262, 150, 46, 14}, {268, 170, 50, 15}, {-270, -130, 52, 16}, {120, -238, 30, 8}, {-110, 236, 32, 8}, {-236, -40, 24, 7}, {96, 44, 26, 6}, {-100, -60, 22, 5}})
            h += m[3] * Math.min(1, 1.5 * bump(x, z, m[0], m[1], m[2], m[2] * 0.8)) * (0.75 + 0.35 * ridge(x, z, 26, 3, 63));
        for (int[] m : HEAPS) {                                              // 捨て石の山。段になった円すい
            double q = Math.hypot(x - m[0], z - m[1]) + 3 * noise(x / 8.0, z / 8.0, 64);
            if (q < m[2]) h = Math.max(h, 66 + Math.floor(Math.min(m[3], (m[2] - q) * 0.62)));
        }
        double d = Math.abs(x - river(z));
        if (d < 20) h = Math.min(h, 62 + Math.max(0, d - 8) * 0.45 + (h - 66) * ease((d - 8) / 12));
        double edge = Math.max(Math.abs(x) - 310, Math.abs(z) - 350) + 16 * noise(x / 37.0, z / 37.0, 65);
        return h + 24 * ease(edge / 90) * (0.5 + 0.7 * ridge(x, z, 100, 3, 66));
    }

    private static boolean heap(int x, int z) {
        for (int[] m : HEAPS) if (Math.hypot(x - m[0], z - m[1]) + 3 * noise(x / 8.0, z / 8.0, 64) < m[2] - 1) return true;
        return false;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 1000;
        double n = noise(x / 34.0, z / 34.0, 41) + 0.45 * noise(x / 8.0, z / 8.0, 42) + (r % 100 - 50) / 300.0;
        s.sub = Pal.of("terracotta");
        if (heap(x, z)) { s.top = s.sub = Pal.pick(SLAG, x, h, z); return; }
        if (Math.abs(x - river(z)) < 13 + 2 * noise(z / 9.0, 2, 4) && h < 66) {
            s.top = Pal.of(n > 0.4 ? "gravel" : n < -0.5 ? "packed_mud" : "sand");
            if (r < 18) s.deco = Pal.of("dead_bush");
            return;
        }
        if (slope > 1) { s.top = s.sub = Pal.of(n > 0.2 ? "granite" : n < -0.3 ? "brown_terracotta" : "terracotta"); return; }
        s.top = Pal.of(n > 0.24 ? "red_sand" : n > 0.04 ? "coarse_dirt" : n < -0.68 ? "granite" : n < -0.42 ? "red_sand" : "grass_block");
        if (s.top == Pal.of("grass_block")) { s.sub = Pal.of("dirt"); if (r < 190) s.deco = Pal.of("short_grass"); else if (r < 290) s.deco = Pal.of("tall_grass[half=lower]"); else if (r < 330) s.deco = Pal.of("short_dry_grass"); }
        else if (s.top == Pal.of("red_sand")) { if (r < 14) s.deco = Pal.of("dead_bush"); else if (r < 90) s.deco = Pal.of("short_dry_grass"); else if (r < 130) s.deco = Pal.of("tall_dry_grass"); }
    }

    // ---- 組み立て ----
    @Override public void build() {
        prepare(66, 66, 66, 66, 66, 66, 66, 66, 66);
        for (MapDef.Flag f : def.flags()) flat(f.x(), f.z(), 30, 30, 66, 18);
        roads();
        reserve();
        bridge();
        smelter();
        tinTown();
        ranch();
        pitTown();
        market();
        grove();
        tailings();
        settlements();
        dress();
    }

    private static final int[] MID = {0, 266, -4, 232, 24, 190, 62, 140, 66, 92, 36, 44, 0, 0, -20, -46, -58, -96, -40, -150, 8, -196, 10, -234, 0, -266},
            WEST = {-46, 266, -80, 230, -112, 184, -140, 150, -196, 112, -212, 54, -190, 0, -206, -60, -186, -112, -140, -150, -104, -206, -46, -266},
            EAST = {46, 266, 92, 236, 140, 196, 140, 150, 118, 92, 150, 40, 190, 0, 190, -60, 166, -108, 140, -150, 104, -212, 46, -266},
            SW_NE = {-140, 150, -106, 104, -54, 62, 0, 0, 52, -58, 92, -108, 140, -150},
            SE_NW = {140, 150, 96, 116, 56, 58, 0, 0, -58, -46, -108, -98, -140, -150};

    private void roads() {
        way(MAIN, 7, 8, 12, MID);
        way(MAIN, 7, 8, 12, WEST);
        way(MAIN, 7, 8, 12, EAST);
        way(MAIN, 7, 7, 10, SW_NE);
        way(MAIN, 7, 7, 10, SE_NW);
        way(LANE, 7, 6, 10, -190, 0, -132, 8, -78, -6, 0, 0, 80, 8, 134, -6, 190, 0);
        for (int t : new int[]{-1, 1}) {
            way(LANE, 5, 6, 10, -46, t * 262, -150, t * 250, -232, t * 206, -276, t * 110, -268, t * 40, -190, 0);
            way(LANE, 5, 6, 10, 46, t * 262, 150, t * 250, 232, t * 206, 276, t * 110, 268, t * 40, 190, 0);
            way(LANE, 3, 4, 6, -140, t * 150, -60, t * 166, 0, t * 158, 60, t * 172, 140, t * 150);
        }
    }

    /** 川を渡る鉄道の木橋と、川をはさんだ線路 */
    private void bridge() {
        int z = -212, c = (int) Math.round(river(z)), x1 = c - 24, x2 = c + 24;
        for (int x = x1; x <= x2; x++) for (int b = -2; b <= 2; b++) { walkAt(x, z + b, 66); occ[i(x, z + b)] |= ROAD | CLEAR; }
        piece(x1, z - 3, x2, z + 3, cv -> {
            for (int x = x1; x <= x2; x++) {
                for (int b = -2; b <= 2; b++) { cv.set(x, 66, z + b, Pal.of(x % 2 == 0 ? "dark_oak_planks" : "spruce_planks")); for (int y = 67; y < 71; y++) cv.set(x, y, z + b, Pal.AIR); }
                cv.set(x, 67, z, Pal.of("rail[shape=east_west]"));
                for (int b : new int[]{-3, 3}) { cv.set(x, 66, z + b, Pal.of("stripped_dark_oak_log[axis=x]")); cv.set(x, 67, z + b, Pal.of("dark_oak_fence")); }
                if ((x - x1) % 6 == 0) for (int b : new int[]{-3, -1, 1, 3}) for (int y = h[i(x, z + b)]; y < 66; y++) cv.set(x, y, z + b, Pal.of("dark_oak_log"));
            }
        });
        track(x2 + 1, z, 40, -218, 90, -232, 150, -224, 214, -190, 232, -124, 226, -66);
        track(x1 - 1, z, -120, -218, -176, -206, -232, -160);
        for (int[] a : new int[][]{{96, -232, 1}, {112, -231, 1}, {-176, -205, 1}}) prop(a[0], a[1], 4, 11, a[2], p -> Props.wagon(p, p.rnd(1, 1, 1, 3)));
    }

    private void track(int... pts) {
        List<double[]> l = curve(pts);
        for (int k = 0; k < l.size(); k++) {
            double[] q = l.get(k), a = l.get(Math.max(0, k - 2)), b = l.get(Math.min(l.size() - 1, k + 2));
            int x = (int) Math.round(q[0]), z = (int) Math.round(q[1]);
            boolean ns = Math.abs(b[1] - a[1]) >= Math.abs(b[0] - a[0]);
            for (int w = -1; w <= 1; w++) {
                int xx = x + (ns ? w : 0), zz = z + (ns ? 0 : w), j = i(xx, zz);
                if ((occ[j] & (BUILD | CLEAR | ROAD)) != 0) continue;
                paint(xx, zz, k % 2 == 0 ? Pal.mix("dark_oak_planks") : Pal.mix("gravel*3", "andesite"));
                deco[j] = w == 0 ? ns ? RAILWAY : Pal.of("rail[shape=east_west]") : 0;
                occ[j] |= PROP;
            }
        }
    }

    // ---- 精錬所 ----
    private void yard(int cx, int cz, int rx, int rz, short[] t) {
        for (int z = cz - rz - 8; z <= cz + rz + 8; z++) for (int x = cx - rx - 8; x <= cx + rx + 8; x++) {
            if (!in(x, z) || (occ[i(x, z)] & (ROAD | CLEAR)) != 0) continue;
            double q = Math.pow((x - cx) / (double) rx, 4) + Math.pow((z - cz) / (double) rz, 4);
            if (q + 0.8 * noise(x / 9.0, z / 9.0, 51) < 0.95) { paint(x, z, t); deco[i(x, z)] = 0; }
        }
    }

    private void smelter() {
        yard(0, 0, 62, 52, YARD);
        site("高炉", 48, -24, 15, 19, 0, 1, Works::furnace);
        site("高炉", -50, 26, 15, 19, 2, 1, Works::furnace);
        for (int[] a : new int[][]{{-30, 16, 34}, {30, -18, 30}, {34, 16, 26}}) site("大煙突", a[0], a[1], 7, 7, 0, 1, p -> Props.chimney(p, a[2], 2.6));
        site("製錬工場", 12, -58, 22, 18, 1, 1, p -> House.hall(p, 22, 18, 10, Pal.mix("waxed_exposed_copper*3", "brown_terracotta"), Pal.mix("bricks"), Pal.mix("waxed_weathered_cut_copper*2", "gray_concrete"), true, true));
        site("鋳造場", 0, 54, 24, 16, 2, 1, p -> House.hall(p, 24, 16, 9, Pal.mix("light_gray_concrete*3", "light_gray_terracotta"), Pal.mix("bricks"), Pal.mix("waxed_exposed_cut_copper*2", "gray_concrete"), false, true));
        site("選鉱棟", -58, -22, 16, 12, 2, 1, p -> House.draw(p, 16, 12, 3, WORKS, 1));
        site("分析室", -24, 72, 14, 10, 0, 1, p -> House.draw(p, 14, 10, 2, WORKS, 0));
        site("鉱石コンベヤー", 66, 24, 34, 5, 0, 0, Savanna::conveyor);
        site("薬液タンク", -62, 50, 11, 11, 1, 0, p -> Props.oilTank(p, 5, 7, "brown", false));
        site("薬液タンク", 62, -54, 11, 11, 3, 0, p -> Props.oilTank(p, 5, 6, "orange", true));
        for (int[] a : new int[][]{{-14, 14, 0}, {14, -14, 2}, {-14, -8, 3}, {14, 10, 1}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.jersey(p, 7));
        for (int k = 0; k < 20; k++) prop(rnd.nextInt(-55, 56), rnd.nextInt(-48, 49), 3, 3, 0, p -> { if (p.rnd(1, 1, 1, 2) == 0) ore(p); else Props.barrels(p); });
        prop(-12, -34, 3, 9, 1, p -> Props.truck(p, false)); prop(18, 36, 3, 9, 3, p -> Props.truck(p, true));
    }

    private static void ore(Pen p) { p.fill(0, 1, 0, 2, 1, 2, SLAG); p.fill(1, 2, 0, 1, 2, 2, SLAG); p.set(1, 2, 1, Pal.of("raw_copper_block")); }

    /** 斜めに上る鉱石の帯。34×5、x の大きい方が高い。下はくぐれる */
    private static void conveyor(Pen p) {
        for (int x = 0; x < 34; x++) {
            int y = 1 + x * 15 / 33;
            p.fill(x, y, 1, x, y, 3, Pal.of("black_concrete"));
            p.set(x, y + 1, 0, Pal.of("iron_bars")); p.set(x, y + 1, 4, Pal.of("iron_bars"));
            p.set(x, y, 0, Pal.of("orange_terracotta")); p.set(x, y, 4, Pal.of("orange_terracotta"));
            if (x % 3 == 0) p.set(x, y + 1, 2, Pal.of("raw_copper_block"));
            if (x % 8 == 6) for (int z : new int[]{0, 4}) p.fill(x, 1, z, x, y - 1, z, Pal.of("light_gray_concrete"));
        }
        p.fill(31, 16, 0, 33, 19, 4, Pal.of("waxed_exposed_copper")); p.air(31, 17, 1, 32, 18, 3);
    }

    // ---- トタンの集落 ----
    private void tinTown() {
        int cx = -140, cz = 150;
        yard(cx, cz, 26, 26, EARTH);
        for (int gz = -52; gz <= 52; gz += 15) for (int gx = -52; gx <= 52; gx += 14) {
            if (Math.hypot(gx, gz) < 19 || Math.hypot(gx, gz) > 62) continue;
            int w = 9 + rnd.nextInt(3), d = 9 + rnd.nextInt(2), rot = rnd.nextInt(4), dm = rnd.nextInt(9) == 0 ? 2 : 0;
            House.Style s = TIN[rnd.nextInt(4)];
            site(null, cx + gx + rnd.nextInt(-2, 3), cz + gz + rnd.nextInt(-2, 3), w, d, rot, 1, p -> House.draw(p, w, d, 1, s, dm));
        }
        for (int[] a : new int[][]{{-10, -8, 0}, {10, 9, 2}, {-9, 10, 1}}) prop(cx + a[0], cz + a[1], 5, 4, a[2], p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "lime" : "orange"));
        for (int[] a : new int[][]{{0, -13, 0}, {13, 0, 1}, {-13, 0, 3}, {0, 13, 2}}) prop(cx + a[0], cz + a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        for (int k = 0; k < 34; k++) prop(cx + rnd.nextInt(-55, 56), cz + rnd.nextInt(-55, 56), 4, 1, rnd.nextInt(4), Savanna::sheet);
        for (int k = 0; k < 18; k++) prop(cx + rnd.nextInt(-50, 51), cz + rnd.nextInt(-50, 51), 3, 3, 0, Props::barrels);
    }

    /** トタン板の塀 */
    private static void sheet(Pen p) { for (int x = 0; x < 4; x++) { p.set(x, 1, 0, Pal.of(x % 2 == 0 ? "waxed_exposed_copper" : "light_gray_terracotta")); if (p.rnd(x, 1, 1, 4) > 0) p.set(x, 2, 0, Pal.of("waxed_exposed_copper")); } }

    // ---- 牧場 ----
    private void ranch() {
        for (int[] a : new int[][]{{154, 108, 204, 140}, {176, 156, 222, 196}, {84, 176, 122, 218}, {152, 208, 204, 240}, {80, 118, 108, 146}}) corral(a[0], a[1], a[2], a[3]);
        site("大納屋", 140, 120, 22, 13, 2, 1, p -> House.draw(p, 22, 13, 2, BARN, 0));
        site("納屋", 110, 164, 16, 11, 1, 1, p -> House.draw(p, 16, 11, 2, BARN, 0));
        site("納屋", 168, 176, 14, 11, 3, 1, p -> House.draw(p, 14, 11, 1, BARN, 1));
        site("母屋", 130, 224, 18, 12, 0, 1, p -> House.draw(p, 18, 12, 2, TIN[0], 0));
        site("飼料庫", 112, 198, 9, 9, 1, 0, p -> Props.oilTank(p, 4, 11, "red", false));
        site("風車", 172, 144, 9, 9, 0, 0, Savanna::windmill); site("風車", 74, 192, 9, 9, 0, 0, Savanna::windmill);
        for (int[] a : new int[][]{{128, 146}, {152, 154}, {140, 135}, {142, 168}, {124, 158}}) prop(a[0], a[1], 3, 2, rnd.nextInt(4), Props::hay);
        for (int k = 0; k < 20; k++) prop(rnd.nextInt(86, 222), rnd.nextInt(110, 238), 3, 2, rnd.nextInt(4), Props::hay);
    }

    /** 柵で囲った放牧地。四辺に出入口、中に牛 */
    private void corral(int x1, int z1, int x2, int z2) {
        int mx = (x1 + x2) / 2, mz = (z1 + z2) / 2;
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) {
            boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
            if ((occ[i(x, z)] & (ROAD | CLEAR | BUILD)) != 0) continue;
            if (!edge) { if (Pal.hash(x, 4, z) % 5 < 2) { paint(x, z, EARTH); deco[i(x, z)] = 0; } continue; }
            if (Math.abs(x - mx) < 4 || Math.abs(z - mz) < 4) continue;
            deco[i(x, z)] = FENCE;
            occ[i(x, z)] |= PROP;
        }
        for (int k = 0; k < (x2 - x1) * (z2 - z1) / 220; k++) prop(rnd.nextInt(x1 + 4, x2 - 3), rnd.nextInt(z1 + 4, z2 - 3), 2, 4, rnd.nextInt(4), Savanna::cow);
    }

    private static void cow(Pen p) {
        short c = Pal.of(p.rnd(1, 1, 1, 3) == 0 ? "white_wool" : "brown_wool"), leg = Pal.of("dark_oak_fence");
        for (int x = 0; x < 2; x++) for (int z : new int[]{1, 3}) p.set(x, 1, z, leg);
        p.fill(0, 2, 1, 1, 2, 3, c); p.set(0, 3, 0, c); p.set(1, 3, 0, Pal.of("brown_terracotta"));
    }

    private static void windmill(Pen p) {
        for (int y = 1; y <= 15; y++) { int in = y / 6; for (int x : new int[]{2 + in, 6 - in}) for (int z : new int[]{2 + in, 6 - in}) p.set(x, y, z, Pal.of("light_gray_concrete")); if (y % 5 == 0) p.ring(2 + in, y, 2 + in, 6 - in, y, 6 - in, Pal.mix("iron_bars")); }
        for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) if ((a == 0 || b == 0 || Math.abs(a) == Math.abs(b)) && a * a + b * b <= 18) p.set(4 + a, 16 + b, 2, Pal.of("smooth_stone"));
        p.set(4, 16, 1, Pal.of("red_concrete")); p.fill(4, 16, 3, 4, 16, 6, Pal.of("iron_bars")); p.fill(4, 15, 6, 4, 17, 7, Pal.of("red_concrete"));
        p.cyl(4, 4, 2, 1, 2, Pal.mix("cut_copper"), true); p.air(4, 2, 1, 4, 3, 2);
    }

    // ---- 立坑の町 ----
    private void pitTown() {
        int cx = -140, cz = -150;
        yard(cx, cz, 40, 36, YARD);
        for (int[] a : new int[][]{{-166, -172}, {-116, -124}, {-90, -176}}) site("立坑やぐら", a[0], a[1], 15, 15, 0, 1, Savanna::headframe);
        site("巻上げ機室", -168, -150, 12, 14, 3, 1, p -> House.draw(p, 12, 14, 2, WORKS, 0));
        site("巻上げ機室", -114, -102, 14, 11, 0, 1, p -> House.draw(p, 14, 11, 2, WORKS, 1));
        site("鉱員宿舎", -112, -170, 20, 10, 1, 1, p -> House.draw(p, 20, 10, 3, TIN[2], 0));
        site("鉱石倉庫", -182, -122, 16, 20, 1, 1, p -> House.hall(p, 16, 20, 8, Pal.mix("light_gray_terracotta*3", "terracotta"), Pal.mix("bricks"), Pal.mix("waxed_exposed_cut_copper*3", "gray_concrete"), true, false));
        for (int[] a : new int[][]{{-12, -10, 0}, {11, 10, 2}, {-10, 12, 3}, {12, -11, 1}}) prop(cx + a[0], cz + a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        for (int[] a : new int[][]{{-152, -132}, {-128, -168}, {-178, -186}, {-96, -132}, {-156, -190}}) prop(a[0], a[1], 3, 4, rnd.nextInt(4), Savanna::cart);
        for (int k = 0; k < 24; k++) prop(cx + rnd.nextInt(-44, 45), cz + rnd.nextInt(-44, 45), 3, 3, 0, p -> { if (p.rnd(1, 1, 1, 2) == 0) ore(p); else Props.crates(p); });
    }

    private static void cart(Pen p) {
        p.fill(0, 1, 0, 2, 1, 3, Pal.of("polished_blackstone"));
        p.ring(0, 2, 0, 2, 2, 3, Pal.mix("waxed_exposed_copper"));
        p.fill(1, 2, 1, 1, 2, 2, Pal.of("raw_copper_block"));
    }

    /** 立坑の上の鉄骨やぐら 15×15、大きな滑車 */
    private static void headframe(Pen p) {
        short leg = Pal.of("gray_concrete"), red = Pal.of("red_terracotta");
        p.fill(0, 0, 0, 14, 0, 14, Pal.mix("stone_bricks*3", "gravel"));
        for (int y = 1; y <= 24; y++) {
            int in = y / 8;
            for (int x : new int[]{3 + in, 11 - in}) for (int z : new int[]{3 + in, 11 - in}) p.set(x, y, z, leg);
            if (y % 6 == 0) p.ring(3 + in, y, 3 + in, 11 - in, y, 11 - in, Pal.mix("red_terracotta"));
        }
        for (int k = 0; k < 12; k++) for (int x : new int[]{5, 9}) p.fill(x, 23 - k * 2, 8 + (k + 1) / 2, x, 24 - k * 2, 8 + (k + 1) / 2, red);   // 後ろの斜め支え
        for (int x : new int[]{5, 9}) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) { double r = Math.hypot(y, z); if (r <= 3.3 && r > 2.2 || (y == 0 || z == 0) && r < 3) p.set(x, 27 + y, 7 + z, Pal.of("black_concrete")); }
        p.fill(5, 25, 7, 9, 27, 7, Pal.of("iron_bars")); p.fill(7, 5, 7, 7, 24, 7, Pal.of("iron_chain"));
        p.ring(5, 1, 5, 9, 4, 9, Pal.mix("waxed_exposed_copper")); p.air(6, 1, 5, 8, 3, 5); p.set(7, 4, 7, House.LAMP);
    }

    // ---- 市場と給水塔 ----
    private void market() {
        int cx = 140, cz = -150;
        yard(cx, cz, 30, 28, EARTH);
        String[] col = {"red", "orange", "cyan", "yellow", "lime", "light_blue", "white"};
        for (int gz = -18; gz <= 18; gz += 9) for (int gx = -18; gx <= 18; gx += 9)
            if (Math.hypot(gx, gz) > 10) prop(cx + gx + rnd.nextInt(-1, 2), cz + gz, 5, 4, rnd.nextInt(4), p -> Props.stall(p, col[p.rnd(1, 1, 1, 7)]));
        site("給水塔", 176, -176, 8, 8, 0, 1, Props::waterTower); site("給水塔", 106, -122, 8, 8, 0, 1, Props::waterTower);
        site("映画館", 176, -138, 20, 16, 3, 1, p -> House.draw(p, 20, 16, 2, WORKS, 1));
        site("雑貨屋", 100, -164, 16, 11, 1, 1, p -> House.draw(p, 16, 11, 2, TIN[3], 0));
        site("車庫", 140, -194, 22, 14, 2, 1, p -> House.hall(p, 22, 14, 8, Pal.mix("light_blue_terracotta*3", "light_gray_terracotta"), Pal.mix("bricks"), Pal.mix("waxed_weathered_cut_copper*3", "gray_concrete"), false, true));
        for (int[] a : new int[][]{{-28, -14, 1}, {-26, 14, 0}, {26, -10, 3}, {24, 20, 2}, {-6, -32, 2}, {10, 32, 0}, {-22, 34, 0}, {30, 38, 0}}) {
            int k = rnd.nextInt(4);
            site(null, cx + a[0], cz + a[1], 11, 9, a[2], 1, p -> House.draw(p, 11, 9, 1, TIN[k], 0));
        }
        for (int k = 0; k < 20; k++) prop(cx + rnd.nextInt(-30, 31), cz + rnd.nextInt(-30, 31), 3, 3, 0, p -> { if (p.rnd(1, 1, 1, 2) == 0) Props.crates(p); else Props.barrels(p); });
        prop(cx - 8, cz + 22, 3, 9, 1, p -> Props.truck(p, false)); prop(cx + 9, cz - 24, 3, 6, 1, p -> Props.car(p, true));
    }

    // ---- 大樹の丘 ----
    private void grove() {
        for (int[] a : new int[][]{{-214, -26}, {-166, 26}, {-222, 34}, {-160, -34}, {-244, -4}, {-196, -64}, {-200, 72}, {-124, 34}, {-128, -48}})
            prop(a[0], a[1], 9, 9, rnd.nextInt(4), ROAD | BUILD | CLEAR | PROP, p -> baobab(p, 3.1 + p.rnd(1, 1, 1, 10) / 12.0, 13 + p.rnd(1, 2, 1, 6)));
        site("見張りの大樹", -242, 36, 13, 13, 0, 1, p -> baobab(p.at(2, 0, 2, 0), 5.4, 22));
        for (int[] a : new int[][]{{-206, -12, 0}, {-174, 12, 2}, {-206, 16, 3}, {-172, -14, 1}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        prop(-198, -26, 5, 5, 0, Props::nest); prop(-180, 30, 5, 5, 2, Props::nest);
        site("番小屋", -232, -34, 11, 10, 1, 1, p -> House.draw(p, 11, 10, 1, TIN[1], 1));
    }

    /** バオバブ風の太い木。原点から 9×9 の中央に幹 */
    private static void baobab(Pen p, double r, int hh) {
        short[] bark = Pal.mix("stripped_acacia_wood*3", "stripped_jungle_wood", "stripped_oak_wood");
        for (int y = 1; y <= hh; y++) {
            double q = r * (y < 3 ? 1.2 : y > hh - 3 ? 0.65 : 1 - 0.12 * Math.sin(y * 3.14 / hh * 2));
            p.cyl(4, 4, q, y, y, bark, false);
        }
        for (int[] a : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
            int len = 4 + p.rnd(a[0], 3, a[1], 3), ex = 4, ez = 4, ey = hh;
            for (int k = 1; k <= len; k++) { ex = 4 + a[0] * k; ez = 4 + a[1] * k; ey = hh + k / 2; p.set(ex, ey, ez, Pal.of("acacia_wood")); }
            p.cyl(ex, ez, 2.6, ey + 1, ey + 1, Pal.mix("acacia_leaves"), false);
            p.cyl(ex, ez, 1.4, ey + 2, ey + 2, Pal.mix("acacia_leaves"), false);
        }
    }

    // ---- 捨て石の山 ----
    private void tailings() {
        for (int[] m : HEAPS) for (int k = 0; k < m[2] / 4; k++) {
            double g = rnd.nextDouble(Math.PI * 2), r = rnd.nextDouble(m[2] * 0.3, m[2] * 1.15);
            prop(m[0] + (int) (Math.cos(g) * r), m[1] + (int) (Math.sin(g) * r), 5, 5, rnd.nextInt(4), Savanna::slagRock);
        }
        for (int[] a : new int[][]{{232, -34}, {226, 44}}) site("頂の見張り小屋", a[0], a[1], 7, 7, 0, 0, Props::pillbox);
        site("積込み場", 212, -76, 15, 18, 3, 1, p -> House.hall(p, 15, 18, 8, Pal.mix("waxed_exposed_copper*3", "brown_terracotta"), Pal.mix("bricks"), Pal.mix("gray_concrete*3", "brown_terracotta"), true, false));
        site("鉱石コンベヤー", 208, 16, 34, 5, 0, 0, Savanna::conveyor);
        site("重機庫", 164, 30, 16, 14, 1, 1, p -> House.hall(p, 16, 14, 8, Pal.mix("yellow_terracotta*4", "orange_terracotta"), Pal.mix("bricks"), Pal.mix("waxed_exposed_cut_copper"), false, true));
        track(190, -52, 190, -90, 204, -116);
        for (int[] a : new int[][]{{176, -14, 1}, {204, -12, 3}, {180, 18, 0}, {202, 36, 2}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        for (int[] a : new int[][]{{170, -24}, {206, -26}, {178, 44}}) prop(a[0], a[1], 3, 9, rnd.nextInt(4), p -> Props.truck(p, p.rnd(1, 1, 1, 2) == 0));
    }

    private static void slagRock(Pen p) { double q = 1.4 + p.rnd(1, 1, 1, 14) / 10.0; for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 0; y < 4; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) + y * y * 1.4) < q) p.mix(x, y, z, SLAG); }

    // ---- 集落 ----
    private boolean flatEnough(int x, int z, int w, int d) {
        double lo = 999, hi = -999;
        for (int a = -w / 2 - 2; a <= w / 2 + 2; a += 3) for (int b = -d / 2 - 2; b <= d / 2 + 2; b += 3) {
            if (!in(x + a, z + b) || heap(x + a, z + b) || Math.abs(x + a - river(z + b)) < 17) return false;
            double v = hf[i(x + a, z + b)];
            lo = Math.min(lo, v); hi = Math.max(hi, v);
        }
        return hi - lo <= 3;
    }

    private void village(int cx, int cz, int r0, int r1, int n) {
        for (int k = 0, made = 0; k < n * 30 && made < n; k++) {
            double g = rnd.nextDouble(Math.PI * 2), r = rnd.nextDouble(r0, r1);
            int x = cx + (int) (Math.cos(g) * r), z = cz + (int) (Math.sin(g) * r);
            int rot = Math.abs(cx - x) > Math.abs(cz - z) ? cx > x ? 1 : 3 : cz > z ? 2 : 0;
            int w = 9 + rnd.nextInt(4), d = 9 + rnd.nextInt(2), floors = 1 + rnd.nextInt(4) / 3, dm = rnd.nextInt(8) == 0 ? 2 : 0, kind = rnd.nextInt(6);
            if (nearFlag(x, z, 16) || Math.abs(z) > 250 && Math.abs(x) < 108) continue;
            if (!flatEnough(x, z, (rot & 1) == 0 ? w : d, (rot & 1) == 0 ? d : w)) continue;
            House.Style s = kind < 4 ? TIN[kind] : kind == 4 ? WORKS : Styles.MUD;
            if (site(null, x, z, w, d, rot, 1, p -> House.draw(p, w, d, floors, s, dm))) made++;
        }
    }

    private void settlements() {
        village(0, 0, 70, 100, 10);
        village(140, 150, 48, 84, 6);
        village(-140, -150, 50, 80, 10);
        village(140, -150, 46, 82, 14);
        village(-190, 0, 46, 76, 7);
        village(190, 0, 40, 80, 5);
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()})
            if (b != def.blue() && b != def.red()) village(b.x(), b.z(), 15, 34, 6);
        for (int[] a : new int[][]{{-214, 180}, {214, -200}, {-232, -96}, {232, 108}, {-70, 210}, {70, 212}, {-20, -210}, {60, -130}, {-10, 130}, {-240, 100}, {244, -140}, {100, -60}, {-110, 70}, {-190, 224}, {30, 250}, {-60, -250},
                {-250, -200}, {250, 210}, {-30, -130}, {110, 40}, {-90, -110}, {20, 110}})
            village(a[0], a[1], 4, 30, 4);
        for (int[] a : new int[][]{{26, 96}, {-24, -96}, {130, -88}, {-130, 92}}) site("監視塔", a[0], a[1], 7, 7, a[0] > 0 ? 3 : 1, 1, Works::guard);
    }

    // ---- 遮蔽物と飾り ----
    /** 丸い花こう岩が積み重なった岩場 */
    private static void boulder(Pen p) {
        for (int[] b : new int[][]{{3, 1, 3, 3}, {6, 1, 5, 2}, {2, 1, 6, 2}, {3, 4, 4, 2}}) {
            double r = b[3] + p.rnd(b[0], b[1], b[2], 8) / 10.0;
            for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++) for (int z = -4; z <= 4; z++)
                if (Math.sqrt(x * x + y * y * 1.3 + z * z) < r && b[1] + y >= 0) p.mix(b[0] + x, b[1] + y, b[2] + z, GRANITE);
        }
    }

    private static void termite(Pen p) {
        int hh = 3 + p.rnd(1, 1, 1, 4);
        for (int y = 1; y <= hh; y++) { int k = y * 2 < hh ? 1 : 0; for (int x = -k; x <= k; x++) for (int z = -k; z <= k; z++) if (k == 0 || Math.abs(x) + Math.abs(z) < 2) p.mix(1 + x, y, 1 + z, MOUND); }
    }

    /** 傘のように平たい木 */
    private static void flatTop(Pen p) {
        int hh = 5 + p.rnd(1, 1, 1, 4), dx = p.rnd(2, 1, 1, 3) - 1, x = 0;
        for (int y = 1; y <= hh; y++) { if (y > hh / 2 && y % 2 == 0) x += dx; p.set(x, y, 0, Pal.of("acacia_log")); }
        p.cyl(x, 0, 3.4, hh + 1, hh + 1, Pal.mix("acacia_leaves"), false);
        p.cyl(x, 0, 2, hh + 2, hh + 2, Pal.mix("acacia_leaves"), false);
    }

    private static void fence(Pen p) { for (int x = 0; x < 9; x++) p.set(x, 1, 0, FENCE); }

    private void dress() {
        for (int[] road : new int[][]{MID, WEST, EAST}) {
            along(24, 8, false, (x, z, r) -> { if (Math.abs(z) < 258) prop(x, z, 1, 1, r, Props::pole); }, road);
            along(17, 10, true, (x, z, r) -> { switch (rnd.nextInt(7)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, r + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.bags(p, 6)); case 3 -> prop(x, z, 9, 1, r + 1 & 3, Savanna::fence); case 4 -> prop(x, z, 3, 6, r + 1 & 3, p -> Props.car(p, true)); case 5 -> prop(x, z, 9, 9, r, Savanna::boulder); default -> prop(x, z, 4, 1, r + 1 & 3, Savanna::sheet); } }, road);
        }
        for (int gz = -312; gz <= 312; gz += 13) for (int gx = -312; gx <= 312; gx += 13) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), k = rnd.nextInt(16), rot = rnd.nextInt(4);
            if (Math.abs(z) > 252 && Math.abs(x) < 108) continue;
            switch (k) {
                case 0 -> prop(x, z, 9, 9, rot, Savanna::boulder);
                case 1 -> prop(x, z, 3, 3, rot, Savanna::termite);
                case 2 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 3 -> prop(x, z, 9, 1, rot, Savanna::fence);
                case 4 -> prop(x, z, 6, 2, rot, p -> Props.hesco(p, 6, 2));
                case 5 -> prop(x, z, 4, 1, rot, Savanna::sheet);
                case 6, 7, 8 -> prop(x, z, 1, 1, 0, Savanna::flatTop);
                case 9 -> prop(x, z, 1, 1, 0, Props::snag);
                default -> { }
            }
        }
        for (int z = -250; z < 250; z += 11) prop((int) river(z) + rnd.nextInt(-7, 8), z, 5, 5, rnd.nextInt(4), Savanna::slagRock);
        for (int k = 0; k < 40; k++) crater(rnd.nextInt(-260, 260), rnd.nextInt(-240, 240), rnd.nextInt(2, 4), EARTH);
        scatter(18, -280, -240, 280, 240, 3, 3, Props::hedgehog); scatter(9, -260, -240, 260, 240, 5, 8, Props::tank);
    }
}
