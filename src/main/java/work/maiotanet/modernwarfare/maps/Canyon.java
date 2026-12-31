package work.maiotanet.modernwarfare.maps;

import java.util.List;

/** 縞模様の赤い岩の大峡谷。東と西に本拠地。谷をまたぐ大鉄橋と中州の岩台、南北の切り通し、露天の鉱山と鉱車の線路、木造の町 */
final class Canyon extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("packed_mud*3", "brown_terracotta*2", "coarse_dirt*2"), Pal.mix("coarse_dirt*2", "gravel", "red_sand"), 1, (short) 0);
    private static final Pave LANE = new Pave(Pal.mix("coarse_dirt*3", "packed_mud", "gravel"), Pal.mix("red_sand*2", "coarse_dirt"), 1, (short) 0);
    /** 地層。高さ順に繰り返す */
    private static final String[] STRATA = {"red_sandstone", "red_sandstone", "orange_terracotta", "terracotta", "terracotta", "red_terracotta", "white_terracotta", "terracotta",
            "brown_terracotta", "cut_red_sandstone", "yellow_terracotta", "red_sandstone", "red_terracotta", "smooth_red_sandstone"};
    private static final short[] BAND = new short[STRATA.length];
    static { for (int k = 0; k < STRATA.length; k++) BAND[k] = Pal.of(STRATA[k]); }
    private static final short[] GROUND = Pal.mix("coarse_dirt*2", "packed_mud*2", "red_sand", "gravel"), ORE = Pal.mix("stone*3", "andesite*2", "gravel*2", "tuff"),
            ROCK = Pal.mix("red_sandstone*3", "terracotta*2", "orange_terracotta", "brown_terracotta"), PIER = Pal.mix("stone_bricks*3", "andesite");
    private static final int TOP = 86, FLOOR = 64, BUTTE = 27;
    private static final House.Style TIMBER = timber("spruce_planks", "stripped_spruce_wood", "dark_oak_planks"), OAK = timber("oak_planks", "stripped_oak_wood", "spruce_planks"),
            DARK = timber("dark_oak_planks", "stripped_dark_oak_wood", "spruce_planks"), RED = timber("mangrove_planks", "stripped_mangrove_wood", "dark_oak_planks"),
            STONE = new House.Style(Pal.mix("red_sandstone*3", "cut_red_sandstone", "terracotta"), Pal.mix("cut_red_sandstone"), Pal.mix("smooth_red_sandstone"), Pal.mix("spruce_planks"),
                    Pal.mix("smooth_red_sandstone*3", "terracotta"), "red_sandstone", Pal.of("iron_bars"), 1, 3, 20, false, 0, false, "mud");

    private static House.Style timber(String wall, String trim, String roof) {
        return new House.Style(Pal.mix(wall), Pal.mix(trim, wall), Pal.mix(trim), Pal.mix("spruce_planks*3", "oak_planks"), Pal.mix(roof), "spruce", Pal.of("glass_pane"), 2, 4, 55, false, 0, false, "mud");
    }

    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "駅馬車の町", 150, -140, 24), Maps.flag("B", "露天掘りの鉱山", 150, 140, 22),
                Maps.flag("C", "中洲の岩台", 0, 0, 22), Maps.flag("D", "開拓者の町", -150, 140, 24), Maps.flag("E", "石切りの集落", -150, -140, 22),
                Maps.flag("F", "北の渡し場", 0, -175, 20), Maps.flag("G", "南の鉱石置き場", 0, 175, 20));
        return Maps.def("canyon", "赤岩の大峡谷", "縞模様の赤い岩が切り立つ大峡谷。谷をまたぐ鉄橋と南北の切り通し、露天の鉱山と木造の町を奪い合う", f, Maps.Edge.EAST, Maps.Edge.WEST,
                new MapDef.Base(96, -30, -90, 7), new MapDef.Base(84, 40, 90, 7), new MapDef.Base(-96, 30, -90, 7), new MapDef.Base(-84, -40, 90, 7),
                "東の台地", "大峡谷", "西の台地", 10500, false, "RED_SANDSTONE");
    }

    Canyon(MapDef d) { super(d, 56, "terracotta", 65533); }

    // ---- 地形 ----
    private static double center(int z) { return 16 * Math.sin(z * Math.PI / 175) + 5 * noise(z / 41.0, 3, 11) * Math.min(1, Math.abs(Math.abs(z) - 175) / 60.0) * Math.min(1, Math.abs(z) / 60.0); }
    /** 切り通し(南北の渡り場)の度合い */
    private static double pass(int z) { return 1 - ease((Math.abs(Math.abs(z) - 175) - 30) / 30.0); }

    @Override public double land(int x, int z) {
        double h = TOP + 1.2 * fbm(x, z, 48, 2, 13);
        // 外周の段丘と岩台
        double edge = Math.max(Math.abs(z) - 290, Math.abs(x) - 345) + 18 * noise(x / 33.0, z / 33.0, 14);
        h += 9 * Math.min(4, Math.floor(Math.max(0, edge) / 16));
        for (int[] m : MESAS) {
            double q = Math.hypot(x - m[0], z - m[1]) + 4 * noise(x / 9.0, z / 9.0, 15);
            if (q < m[2] + 5) h = Math.max(h, TOP + m[3] * Math.clamp((m[2] - q) / 4.0 + 0.3, 0, 1));
        }
        // 露天掘り
        double pit = Math.hypot(x - 150, z - 140) + 2 * noise(x / 8.0, z / 8.0, 16);
        if (pit < 44) h = Math.min(h, 76 + Math.floor(Math.max(0, pit - 16) / 2.4));
        // 大峡谷
        double p = pass(z), mid = Math.max(0, 1 - ease((Math.abs(z) - 26) / 34.0));
        double d = Math.abs(x - center(z)) + (1 - p) * (1 - mid) * 4 * noise(x / 13.0, z / 13.0, 17);
        double fw = 23 + 13 * p + 23 * mid, run = 6 + 68 * p;
        if (d < fw + run) {
            double t = Math.clamp((d - fw) / run, 0, 1);
            if (p < 0.5 && t > 0.35 && t < 0.65) t = 0.5;                       // 途中の段
            h = Math.min(h, FLOOR + (h - FLOOR) * t);
        }
        // 中洲の岩台
        double b = Math.hypot(x, z) + 2.5 * noise(x / 7.0, z / 7.0, 18);
        if (b < BUTTE + 4) h = Math.max(h, TOP - (TOP - FLOOR) * Math.clamp((b - BUTTE) / 4.0, 0, 1));
        return h;
    }

    /** {x, z, 半径, 高さ} */
    private static final int[][] MESAS = {{232, -212, 30, 16}, {-232, 212, 30, 16}, {70, -250, 22, 12}, {-70, 250, 22, 12}, {236, 62, 18, 13}, {-236, -62, 18, 13},
            {96, -100, 14, 9}, {-96, 100, 14, 9}, {84, 236, 24, 14}, {-84, -236, 24, 14}, {224, 236, 20, 11}, {-224, -236, 20, 11}, {-214, 56, 13, 10}, {214, -56, 13, 10}};

    private static short band(int x, int y, int z) { return BAND[Math.floorMod(y + (int) Math.round(1.6 * noise(x / 46.0, z / 46.0, 19)), BAND.length)]; }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 1000;
        double n = noise(x / 31.0, z / 31.0, 41) + 0.4 * noise(x / 8.0, z / 8.0, 42) + (r % 100 - 50) / 300.0;
        boolean side = h > FLOOR + 2 && h < TOP - 3 && Math.abs(x - center(z)) < 130;
        if (slope > 1 || side) { s.top = s.sub = band(x, h, z); if (slope <= 1 && r < 180) s.top = Pal.of(r < 90 ? "coarse_dirt" : "red_sand"); return; }
        s.sub = Pal.of("red_sandstone");
        if (h <= FLOOR + 2) s.top = Pal.of(n > 0.45 ? "coarse_dirt" : n < -0.45 ? "gravel" : "red_sand");
        else s.top = Pal.of(n > 0.66 ? "terracotta" : n > 0.42 ? "coarse_dirt" : n < -0.7 ? "orange_terracotta" : "red_sand");
        if (r < 18) s.deco = Pal.of("dead_bush"); else if (r < 70) s.deco = Pal.of("short_dry_grass"); else if (r < 90) s.deco = Pal.of("tall_dry_grass");
        if (s.top == Pal.of("gravel")) s.deco = 0;
    }

    // ---- 組み立て ----
    @Override public void build() {
        strata();
        prepare(TOP, TOP, TOP, 76, TOP, TOP, TOP, FLOOR, FLOOR);
        for (MapDef.Flag f : def.flags()) if (f.x() != 0 && !f.key().equals("B")) flat(f.x(), f.z(), 34, 34, TOP, 16);
        roads();
        reserve();
        bridges();
        river();
        mine();
        railway();
        towns();
        arches();
        settlements();
        dress();
    }

    /** 崖の面を高さごとの縞に塗る。ほかの部品より先に描く */
    private void strata() {
        piece(-R + 1, -R + 1, R - 2, R - 2, c -> {
            for (int z = c.z0; z < c.z0 + Canvas.W; z++) for (int x = c.x0; x < c.x0 + Canvas.W; x++) {
                if (x <= -R || z <= -R || x >= R - 1 || z >= R - 1) continue;
                int k = i(x, z), top = h[k], low = Math.min(Math.min(h[k - 1], h[k + 1]), Math.min(h[k - N], h[k + N]));
                if (top - low < 2) continue;
                for (int y = low; y <= top; y++) c.set(x, y, z, band(x, y, z));
            }
        });
    }

    private static final int[] NORTH = {266, -46, 240, -96, 200, -130, 172, -166, 124, -178, 64, -175, 0, -175, -64, -175, -124, -178, -172, -166, -200, -130, -240, -96, -266, -46},
            SOUTH = {266, 46, 240, 96, 208, 150, 184, 190, 140, 196, 100, 178, 52, 175, 0, 175, -64, 175, -124, 178, -172, 168, -200, 130, -240, 96, -266, 46};

    private void roads() {
        way(MAIN, 7, 7, 10, NORTH);
        way(MAIN, 7, 7, 10, SOUTH);
        for (int s : new int[]{-1, 1}) {
            way(MAIN, 7, 1, 10, s * 266, 0, s * 210, s * -12, s * 150, s * 10, s * 110, 0, s * 58, 0);
            way(LANE, 5, 6, 10, s * 124, -178, s * 134, -110, s * 122, -50, s * 134, 0, s * 122, 50, s * 134, 110, s * 124, 178);
            way(LANE, 5, 6, 10, s * 130, -266, s * 100, -224, s * 124, -178);
            way(LANE, 5, 6, 10, s * 130, 266, s * 100, 224, s * 124, 178);
            way(LANE, 5, 6, 10, s * 266, -70, s * 280, -140, s * 196, -256, s * 130, -266);
            way(LANE, 5, 6, 10, s * 266, 70, s * 280, 140, s * 196, 256, s * 130, 266);
            way(LANE, 3, 4, 5, s * 122, -50, s * 76, -84, s * 66, -130, s * 64, -175);
            way(LANE, 3, 4, 5, s * 122, 50, s * 76, 84, s * 66, 130, s * 64, 175);
        }
        way(MAIN, 7, 1, 4, -22, 0, 22, 0);
        way(LANE, 3, 3, 4, 0, -20, 0, 20);
        // 鉱山へ下りる道と、岩台へ登る坂
        way(LANE, 7, 5, 8, 150, 196, 150, 170, 150, 140);
        way(LANE, 3, 3, 0, 164, -224, 190, -248, 216, -240, 232, -212);
        way(LANE, 3, 3, 0, -164, 224, -190, 248, -216, 240, -232, 212);
    }

    // ---- 橋 ----
    private void bridges() {
        iron(-58, -BUTTE + 2);
        iron(BUTTE - 2, 58);
        for (int z : new int[]{-92, 92}) {
            int c = (int) Math.round(center(z));
            foot(c - 36, c + 36, z);
        }
        for (int s : new int[]{-1, 1}) {                       // 橋のたもとの監視塔と土のう
            site("橋の番所", s * 70, 18 * s, 11, 9, s < 0 ? 1 : 3, 1, p -> House.draw(p, 11, 9, 2, STONE, 0));
            site("見張り塔", s * 68, -17 * s, 7, 7, s < 0 ? 1 : 3, 1, Works::guard);
            prop(s * 62, 7, 2, 4, 0, p -> { for (int z = 0; z < 4; z++) p.mix(0, 1, z, Props.BAG); });
            prop(s * 62, -8, 2, 4, 0, p -> { for (int z = 0; z < 4; z++) p.mix(0, 1, z, Props.BAG); });
        }
    }

    /** 東西に架かる赤い鉄橋。下は弓形の支え、上は組んだ梁。車道の幅 7 */
    private void iron(int x1, int x2) {
        for (int x = x1; x <= x2; x++) for (int z = -5; z <= 5; z++) {
            if (Math.abs(z) <= 3) walkAt(x, z, TOP);
            occ[i(x, z)] |= ROAD | CLEAR;
        }
        piece(x1, -6, x2, 6, c -> {
            short red = Pal.of("red_concrete"), dark = Pal.of("red_nether_bricks"), bar = Pal.of("iron_bars");
            int len = x2 - x1;
            for (int x = x1; x <= x2; x++) {
                int k = x - x1;
                double t = 2.0 * k / len - 1;
                int arch = TOP - 3 - (int) Math.round(15 * t * t);
                for (int z = -4; z <= 4; z++) {
                    c.set(x, TOP, z, Pal.of(z == 0 && k % 4 < 2 ? "yellow_concrete" : Math.abs(z) == 4 ? "smooth_stone" : "gray_concrete"));
                    c.set(x, TOP - 1, z, Math.abs(z) == 4 || k % 6 == 0 ? dark : Pal.of("smooth_stone_slab[type=top]"));
                    for (int y = TOP + 1; y <= TOP + 6; y++) c.set(x, y, z, Pal.AIR);
                }
                for (int z : new int[]{-4, 4}) {
                    c.set(x, arch, z, red); c.set(x, arch - 1, z, red);
                    if (k % 6 == 0) for (int y = arch; y < TOP; y++) c.set(x, y, z, red);
                }
                for (int z : new int[]{-5, 5}) {
                    c.set(x, TOP, z, dark); c.set(x, TOP + 1, z, bar);
                    int high = 3 + (int) Math.round(3 * (1 - t * t)), m = k % 8;
                    c.set(x, TOP + high, z, red);
                    if (m == 0) for (int y = 1; y < high; y++) c.set(x, TOP + y, z, red);
                    else c.set(x, TOP + 1 + Math.min(high - 1, m < 4 ? m : 8 - m), z, red);
                }
                if (k % 6 == 0) for (int z = -4; z <= 4; z++) c.set(x, arch, z, dark);
            }
        });
    }

    /** 人だけが渡れる木の吊り橋 */
    private void foot(int x1, int x2, int z) {
        for (int x = x1; x <= x2; x++) for (int b = -1; b <= 1; b++) { walkAt(x, z + b, TOP); occ[i(x, z + b)] |= ROAD | CLEAR; }
        piece(x1, z - 2, x2, z + 2, c -> {
            for (int x = x1; x <= x2; x++) {
                for (int b = -1; b <= 1; b++) { c.set(x, TOP, z + b, Pal.of("spruce_planks")); for (int y = 1; y <= 3; y++) c.set(x, TOP + y, z + b, Pal.AIR); }
                for (int b : new int[]{-2, 2}) { c.set(x, TOP, z + b, Pal.of("stripped_spruce_log[axis=x]")); c.set(x, TOP + 1, z + b, Pal.of("spruce_fence")); }
                if ((x - x1) % 12 == 0 || x == x2) for (int b : new int[]{-2, 2}) { for (int y = TOP + 1; y <= TOP + 4; y++) c.set(x, y, z + b, Pal.of("spruce_log")); for (int y = h[i(x, z + b)]; y < TOP; y++) c.set(x, y, z + b, Pal.of("spruce_fence")); }
            }
        });
        for (int e : new int[]{x1 - 4, x2 + 4}) for (int b : new int[]{-6, 6}) prop(e, z + b, 5, 2, b < 0 ? 0 : 2, p -> Props.bags(p, 5));
    }

    // ---- 川 ----
    private void river() {
        for (int z = -R + 40; z < R - 40; z++) {
            int cx = (int) Math.round(center(z) + 13 * Math.sin(z / 29.0) * (1 - Math.max(0, 1 - Math.abs(Math.abs(z) - 175) / 40.0)));
            double m = 1 - ease((Math.abs(z) - 24) / 36.0);                       // 中ほどは岩台の西を回る
            cx = (int) Math.round(cx + (center(z) - 36 - cx) * m);
            for (int x = cx - 6; x <= cx + 6; x++) {
                int k = i(x, z);
                if ((occ[k] & (ROAD | CLEAR | BUILD)) != 0 && !(hf[k] < FLOOR + 1 && (occ[k] & ROAD) != 0 && Math.abs(Math.abs(z) - 175) > 12)) continue;
                if (hf[k] > FLOOR + 1.2) continue;
                int e = Math.abs(x - cx);
                if (e <= 3) { hf[k] = FLOOR - 1; pool[k] = FLOOR; paint(x, z, Pal.mix("gravel*2", "sand", "clay")); deco[k] = 0; }
                else if ((occ[k] & ROAD) == 0) { paint(x, z, Pal.mix("sand*2", "gravel", "coarse_dirt")); deco[k] = Pal.hash(x, 2, z) % 5 == 0 ? Pal.of("short_grass") : 0; }
            }
        }
    }

    // ---- 鉱山 ----
    private void mine() {
        for (int z = 94; z <= 186; z++) for (int x = 104; x <= 196; x++)
            if (Math.hypot(x - 150, z - 140) < 42 && (occ[i(x, z)] & (ROAD | CLEAR)) == 0) paint(x, z, ORE);
        track(139, 124, 139, 156, 150, 164, 164, 156, 166, 140);
        for (int[] a : new int[][]{{139, 130}, {139, 150}, {165, 146}}) prop(a[0], a[1], 3, 4, 0, p -> cart(p));
        for (int[] a : new int[][]{{132, 122, 0}, {168, 122, 1}, {166, 160, 2}, {132, 158, 3}}) prop(a[0], a[1], 5, 5, a[2], Props::nest);
        for (int[] a : new int[][]{{150, 126, 0}, {150, 155, 2}, {136, 140, 3}, {164, 132, 1}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        for (int k = 0; k < 24; k++) prop(150 + rnd.nextInt(-36, 37), 140 + rnd.nextInt(-36, 37), 3, 3, 0, p -> { if (p.rnd(1, 1, 1, 3) == 0) Props.crates(p); else pile(p); });
        site("立坑やぐら", 200, 118, 13, 13, 3, 1, Canyon::headframe);
        site("選鉱場", 226, 178, 18, 24, 3, 1, p -> House.hall(p, 18, 24, 9, Pal.mix("brown_terracotta*3", "waxed_exposed_copper"), Pal.mix("red_nether_bricks"), Pal.mix("waxed_exposed_cut_copper*3", "gray_concrete"), true, true));
        site("鉱山事務所", 108, 112, 16, 11, 1, 1, p -> House.draw(p, 16, 11, 2, OAK, 0));
        for (int[] a : new int[][]{{214, 138}, {218, 192}, {96, 144}}) site("火薬庫", a[0], a[1], 9, 9, 1, 1, p -> House.draw(p, 9, 9, 1, STONE, 0));
    }

    private static void pile(Pen p) { p.fill(0, 1, 0, 2, 1, 2, ORE); p.fill(1, 2, 0, 1, 2, 2, ORE); p.set(1, 2, 1, Pal.of("coal_block")); p.set(1, 3, 1, Pal.of("raw_iron_block")); }

    private static void cart(Pen p) {
        p.fill(0, 1, 0, 2, 1, 3, Pal.of("polished_blackstone"));
        p.ring(0, 2, 0, 2, 2, 3, Pal.mix("waxed_exposed_copper"));
        p.fill(1, 2, 1, 1, 2, 2, Pal.of(p.rnd(1, 1, 1, 2) == 0 ? "coal_block" : "raw_iron_block"));
    }

    /** 立坑の上の大きなやぐらと滑車 */
    private static void headframe(Pen p) {
        short leg = Pal.of("dark_oak_log"), wheel = Pal.of("black_concrete");
        p.fill(0, 0, 0, 12, 0, 12, Pal.mix("stone_bricks*3", "gravel"));
        for (int y = 1; y <= 20; y++) { int in = y / 7; for (int x : new int[]{2 + in, 10 - in}) for (int z : new int[]{2 + in, 10 - in}) p.set(x, y, z, leg); if (y % 6 == 0) p.ring(2 + in, y, 2 + in, 10 - in, y, 10 - in, Pal.mix("spruce_planks")); }
        for (int k = 0; k <= 8; k++) p.set(6, 16 - k * 2, 12, Pal.of("spruce_fence"));
        for (int x : new int[]{4, 8}) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) { double r = Math.hypot(y, z); if (r <= 3.3 && r > 2.2 || (y == 0 || z == 0) && r < 3) p.set(x, 23 + y, 6 + z, wheel); }
        p.fill(4, 21, 6, 8, 23, 6, Pal.of("iron_bars"));
        p.ring(4, 1, 4, 8, 4, 8, Pal.mix("spruce_planks")); p.air(5, 1, 4, 7, 3, 4); p.fill(6, 5, 6, 6, 20, 6, Pal.of("iron_chain"));
        p.set(6, 6, 4, House.LAMP);
    }

    // ---- 線路 ----
    private void railway() {
        track(200, 104, 200, 70, 196, 30, 182, -30, 184, -80, 204, -110);
        track(200, 180, 190, 214, 150, 232, 110, 226, 84, 204);
        for (int[] a : new int[][]{{200, 90, 0}, {194, 26, 0}, {182, -44, 0}, {150, 232, 1}, {120, 228, 1}}) prop(a[0] + (a[2] == 0 ? 0 : 1), a[1], 3, 4, a[2], Canyon::cart);
        site("給水塔", 214, -90, 8, 8, 0, 1, Props::waterTower);
        site("駅舎", 214, -28, 18, 12, 3, 1, p -> House.draw(p, 18, 12, 2, RED, 0));
        prop(207, -34, 6, 24, 0, p -> Works.platform(p.at(4, 0, 0, 1), 24));
        for (int[] a : new int[][]{{-190, -40}, {-190, 8}, {-190, 56}}) prop(a[0], a[1], 4, 11, 0, p -> Props.wagon(p, p.rnd(1, 1, 1, 3)));
        track(-190, -110, -190, 100);
    }

    /** 枕木と軌条。道や建物の上は避ける */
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
                deco[j] = w == 0 ? Pal.of(ns ? "rail[shape=north_south]" : "rail[shape=east_west]") : 0;
                occ[j] |= PROP;
            }
        }
    }

    // ---- 町 ----
    /** 張り出した軒と、屋根より高い飾り壁のある店 */
    private static void saloon(Pen p, int w, int d, int floors, House.Style s) {
        House.draw(p, w, d, floors, s, 0);
        int top = floors * 4;
        for (int x = 0; x < w; x++) { p.set(x, 4, -1, Pal.of("spruce_slab[type=top]")); p.set(x, 4, -2, Pal.of("spruce_slab[type=top]")); }
        for (int x = 0; x < w; x += Math.max(2, (w - 1) / 3)) p.fill(x, 1, -2, x, 3, -2, Pal.of("spruce_fence"));
        for (int x = 0; x < w; x++) {
            int up = x < 2 || x > w - 3 ? 2 : x > w / 2 - 3 && x < w / 2 + 2 ? 4 : 3;
            for (int v = 1; v <= up; v++) p.mix(x, top + v, 0, s.wall());
            p.set(x, top + up + 1, 0, Pal.of("spruce_slab"));
        }
        if (p.rnd(1, 2, 1, 2) == 0) for (int x = w / 2 - 2; x <= w / 2 + 1; x++) p.set(x, top + 2, -1, Pal.of("stripped_birch_wood[axis=x]"));
        p.set(1, 3, -1, House.LAMP); p.set(w - 2, 3, -1, House.LAMP);
    }

    private void towns() {
        House.Style[] st = {TIMBER, OAK, DARK, RED};
        for (int[] t : new int[][]{{150, -140}, {-150, 140}}) {
            int cx = t[0], cz = t[1];
            for (int z = cz - 34; z <= cz + 34; z++) for (int x = cx - 34; x <= cx + 34; x++) if ((occ[i(x, z)] & (ROAD | CLEAR)) == 0 && Math.abs(z - cz) < 16) paint(x, z, GROUND);
            // 旗を挟んで向かい合う目抜き通り
            for (int k = -3; k <= 3; k++) for (int side : new int[]{-1, 1}) {
                int w = 9 + rnd.nextInt(3), fl = 1 + rnd.nextInt(2);
                House.Style s = st[rnd.nextInt(4)];
                site(null, cx + k * 13, cz + side * 23, w, 10, side < 0 ? 2 : 0, 1, p -> saloon(p, w, 10, fl, s));
            }
            site("保安官事務所", cx - 44, cz + (cz > 0 ? -12 : 12), 12, 11, 1, 1, p -> saloon(p, 12, 11, 2, DARK));
            site("酒場", cx + (cx > 0 ? 28 : -28), cz + (cz > 0 ? -46 : 46), 18, 13, cz > 0 ? 2 : 0, 1, p -> saloon(p, 18, 13, 2, RED));
            site("給水塔", cx + (cz > 0 ? -40 : 40), cz + (cz > 0 ? 36 : -36), 8, 8, 0, 1, Props::waterTower);
            prop(cx - 9, cz - 9, 5, 5, 0, p -> { p.ring(0, 1, 0, 4, 1, 4, Pal.mix("cobblestone")); for (int e : new int[]{0, 4}) p.fill(e, 1, 2, e, 3, 2, Pal.of("spruce_fence")); p.fill(0, 4, 1, 4, 4, 3, Pal.of("spruce_slab")); });
            for (int[] a : new int[][]{{-12, 6, 1}, {11, -6, 0}}) prop(cx + a[0], cz + a[1], 3, 9, a[2], p -> wagonCart(p));
            for (int[] a : new int[][]{{0, -10, 0}, {0, 10, 2}, {-22, 0, 3}, {22, 3, 1}}) prop(cx + a[0], cz + a[1], 7, 2, a[2], p -> Props.bags(p, 7));
            for (int k = 0; k < 18; k++) prop(cx + rnd.nextInt(-30, 31), cz + rnd.nextInt(-14, 15), 3, 3, 0, p -> { if (p.rnd(1, 1, 1, 3) == 0) Props.hay(p); else if (p.rnd(1, 2, 1, 2) == 0) Props.barrels(p); else Props.crates(p); });
        }
        // 石切りの集落
        for (int[] a : new int[][]{{-18, -22, 2}, {0, -24, 2}, {19, -22, 2}, {-18, 22, 0}, {1, 24, 0}, {20, 22, 0}, {-30, 0, 1}, {30, -2, 3}}) site(null, -150 + a[0], -140 + a[1], 12, 11, a[2], 1, p -> House.draw(p, 12, 11, 2, STONE, p.rnd(1, 1, 1, 4) == 0 ? 2 : 0));
        for (int[] a : new int[][]{{-12, -8}, {10, 9}, {12, -9}, {-10, 10}, {0, -10}, {-14, 2}}) prop(-150 + a[0], -140 + a[1], 5, 4, rnd.nextInt(4), Canyon::blocks);
        // 谷底の渡し場と鉱石置き場
        for (int t : new int[]{-1, 1}) {
            for (int[] a : new int[][]{{-24, -18}, {-24, 17}, {24, -18}, {24, 17}}) site(null, a[0] + (int) Math.round(center(t * 175)), t * 175 + a[1], 11, 9, a[1] < 0 ? 2 : 0, 0, p -> House.draw(p, 11, 9, 2, t < 0 ? TIMBER : OAK, 0));
            for (int[] a : new int[][]{{-12, -10, 0}, {12, 10, 2}, {-13, 9, 3}, {13, -9, 1}}) prop(a[0], t * 175 + a[1], 6, 2, a[2], p -> Props.bags(p, 6));
            for (int k = 0; k < 16; k++) prop(rnd.nextInt(-36, 37), t * 175 + rnd.nextInt(-32, 33), 3, 3, 0, p -> { if (t > 0) pile(p); else Props.crates(p); });
        }
        // 中洲の岩台
        for (int s : new int[]{-1, 1}) {
            site(null, s * 13, s * -16, 9, 8, s < 0 ? 2 : 0, 0, p -> House.draw(p, 9, 8, 1, STONE, 1));
            site(null, s * -13, s * -16, 9, 8, s < 0 ? 2 : 0, 0, p -> House.draw(p, 9, 8, 2, STONE, 2));
            prop(s * 16, s * 9, 2, 5, 0, p -> { for (int z = 0; z < 5; z++) p.mix(0, 1, z, Props.BAG); });
            prop(s * -9, s * 9, 6, 2, 0, p -> Props.bags(p, 6));
        }
    }

    private static void wagonCart(Pen p) {
        p.fill(0, 2, 1, 2, 2, 7, Pal.of("spruce_planks"));
        for (int z : new int[]{2, 6}) for (int x : new int[]{0, 2}) p.set(x, 1, z, Pal.of("dark_oak_fence"));
        for (int z = 2; z <= 6; z++) { p.set(0, 3, z, Pal.of("white_wool")); p.set(2, 3, z, Pal.of("white_wool")); p.set(1, 4, z, Pal.of("white_wool")); }
    }

    private static void blocks(Pen p) { int n = 2 + p.rnd(1, 1, 1, 2); p.fill(0, 1, 0, 4, 2, 3, Pal.mix("cut_red_sandstone*3", "smooth_red_sandstone")); p.fill(p.rnd(2, 1, 1, 2), 3, 0, 3, n, 3, Pal.mix("cut_red_sandstone")); }

    // ---- 岩の門 ----
    private void arches() {
        for (int[] a : new int[][]{{196, 60, 0}, {-196, -82, 0}, {74, -206, 1}, {-74, 206, 1}, {236, -150, 1}, {-236, 150, 1}})
            prop(a[0], a[1], 25, 5, a[2], Canyon::arch);
    }

    /** 風に削られた岩の門 25×5 */
    private static void arch(Pen p) {
        for (int x = 0; x < 25; x++) for (int y = 1; y <= 17; y++) for (int z = 0; z < 5; z++) {
            double out = Math.hypot((x - 12) / 12.5, y / 16.5), in = Math.hypot((x - 12) / 7.5, y / 10.5);
            if (out > 1 + p.rnd(x, y, z, 10) / 120.0 || in < 1 || (z == 0 || z == 4) && p.rnd(x / 2, y / 2, z, 4) == 0) continue;
            p.set(x, y, z, BAND[Math.floorMod(y + 3, BAND.length)]);
        }
    }

    // ---- 集落 ----
    private boolean flatEnough(int x, int z, int w, int d) {
        double lo = 999, hi = -999;
        for (int a = -w / 2 - 2; a <= w / 2 + 2; a += 2) for (int b = -d / 2 - 2; b <= d / 2 + 2; b += 2) {
            if (!in(x + a, z + b) || pool[i(x + a, z + b)] > 0) return false;
            double v = hf[i(x + a, z + b)];
            lo = Math.min(lo, v); hi = Math.max(hi, v);
        }
        return hi - lo <= 2.5;
    }

    private void village(int cx, int cz, int r0, int r1, int n) {
        House.Style[] st = {TIMBER, OAK, DARK, RED, STONE};
        for (int k = 0, made = 0; k < n * 30 && made < n; k++) {
            double g = rnd.nextDouble(Math.PI * 2), r = rnd.nextDouble(r0, r1);
            int x = cx + (int) (Math.cos(g) * r), z = cz + (int) (Math.sin(g) * r);
            int rot = Math.abs(cx - x) > Math.abs(cz - z) ? cx > x ? 1 : 3 : cz > z ? 2 : 0;
            int w = 10 + rnd.nextInt(4), d = 9 + rnd.nextInt(3), floors = 1 + rnd.nextInt(5) / 3 + rnd.nextInt(2), dm = rnd.nextInt(8) == 0 ? 2 : rnd.nextInt(7) == 0 ? 1 : 0;
            House.Style s = st[rnd.nextInt(5)];
            if (nearFlag(x, z, 16) || Math.abs(x) > 250 && Math.abs(z) < 108) continue;
            if (!flatEnough(x, z, (rot & 1) == 0 ? w : d, (rot & 1) == 0 ? d : w)) continue;
            if (site(null, x, z, w, d, rot, 1, p -> House.draw(p, w, d, floors, s, dm))) made++;
        }
    }

    private void settlements() {
        village(150, -140, 40, 76, 8);
        village(-150, 140, 40, 76, 8);
        village(-150, -140, 34, 70, 14);
        village(150, 140, 50, 80, 8);
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()})
            if (b != def.blue() && b != def.red()) village(b.x(), b.z(), 15, 34, 5);
        for (int[] a : new int[][]{{74, -130}, {-74, 130}, {74, 120}, {-74, -120}, {104, -224}, {-104, 224}, {170, -230}, {-170, 230}, {248, -110}, {-248, 110}, {240, 130}, {-240, -130}, {166, 66}, {-166, -66},
                {162, -62}, {-162, 62}, {100, 60}, {-100, -60}, {60, -214}, {-60, 214}, {172, 262}, {-172, -262}, {280, -200}, {-280, 200}, {44, -246}, {-44, 246}})
            village(a[0], a[1], 4, 30, 4);
        for (int[] a : new int[][]{{232, -212}, {-232, 212}}) site("岩台の見張り", a[0], a[1], 7, 7, 0, 0, Works::guard);
    }

    // ---- 遮蔽物と飾り ----
    private static void rock(Pen p) { double q = 1.5 + p.rnd(1, 1, 1, 15) / 10.0; for (int x = -1; x < 6; x++) for (int z = -1; z < 6; z++) for (int y = 0; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.4 + y * y * 0.9) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, ROCK); }

    /** 重なった平たい岩の柱 */
    private static void hoodoo(Pen p) {
        int hh = 6 + p.rnd(1, 1, 1, 6);
        for (int y = 1; y <= hh; y++) { int k = y == hh || y == hh - 1 ? 2 : y % 3 == 0 ? 1 : y < 3 ? 2 : 1; for (int x = -k; x <= k; x++) for (int z = -k; z <= k; z++) if (Math.abs(x) + Math.abs(z) <= k + (y % 3 == 0 || y >= hh - 1 ? 1 : 0)) p.set(2 + x, y, 2 + z, BAND[Math.floorMod(y, BAND.length)]); }
    }

    private static void fence(Pen p) { for (int x = 0; x < 9; x++) { p.set(x, 1, 0, Pal.of("spruce_fence")); if (x % 4 == 0) p.set(x, 2, 0, Pal.of("spruce_fence")); } }

    private static void juniper(Pen p) { Props.round(p, "spruce_log", "spruce_leaves", 2, 2.2); }

    private void dress() {
        for (int[] road : new int[][]{NORTH, SOUTH}) {
            along(21, 7, false, (x, z, r) -> { if (Math.abs(x) < 258 && Math.abs(x) > 120) prop(x, z, 1, 1, r, Props::pole); }, road);
            along(16, 9, true, (x, z, r) -> { switch (rnd.nextInt(7)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, r + 1 & 3, Canyon::wagonCart); case 2 -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.bags(p, 6)); case 3 -> prop(x, z, 9, 1, r + 1 & 3, Canyon::fence); case 4 -> prop(x, z, 3, 6, r + 1 & 3, p -> Props.car(p, true)); case 5 -> prop(x, z, 5, 5, r, Canyon::rock); default -> prop(x, z, 3, 3, r, Props::crates); } }, road);
        }
        for (int gz = -312; gz <= 312; gz += 13) for (int gx = -312; gx <= 312; gx += 13) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), k = rnd.nextInt(14), rot = rnd.nextInt(4);
            if (Math.abs(x) > 252 && Math.abs(z) < 108) continue;
            switch (k) {
                case 0, 1, 2 -> prop(x, z, 5, 5, rot, Canyon::rock);
                case 3 -> prop(x, z, 5, 5, rot, Canyon::hoodoo);
                case 4 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 5 -> prop(x, z, 9, 1, rot, Canyon::fence);
                case 6 -> prop(x, z, 6, 2, rot, p -> Props.hesco(p, 6, 2));
                case 7, 8 -> prop(x, z, 1, 1, 0, Canyon::juniper);
                case 9 -> prop(x, z, 1, 1, 0, Props::snag);
                default -> { }
            }
        }
        for (int k = 0; k < 50; k++) crater(rnd.nextInt(-260, 260), rnd.nextInt(-260, 260), rnd.nextInt(2, 4), GROUND);
        scatter(18, -270, -270, 270, 270, 3, 3, Props::hedgehog); scatter(9, -250, -260, 250, 260, 5, 8, Props::tank);
    }
}
