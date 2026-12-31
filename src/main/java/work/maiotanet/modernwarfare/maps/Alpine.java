package work.maiotanet.modernwarfare.maps;

import java.util.List;
import java.util.function.Consumer;

/** 雪山の峠。南北に連なる峰が東西の本拠地を隔て、北のスキー場の鞍部、中央のつづら折りの峠、南の道路トンネルの3筋でつながる */
final class Alpine extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("cyan_terracotta*4", "gray_concrete*3", "andesite"), Pal.mix("cobblestone*2", "gravel", "snow_block"), 1, Pal.of("white_concrete"));
    private static final Pave LANE = new Pave(Pal.mix("cobblestone*3", "andesite*2", "stone_bricks", "gravel"), Pal.mix("coarse_dirt", "snow_block*2", "gravel"), 1, (short) 0);
    private static final short[] PLAZA = Pal.mix("stone_bricks*3", "cobblestone*2", "andesite"), YARD = Pal.mix("gravel*2", "coarse_dirt", "andesite"), LINING = Pal.mix("stone_bricks*4", "cracked_stone_bricks", "andesite"),
            FLOOR = Pal.mix("gray_concrete*3", "cyan_terracotta*2", "andesite"), CONC = Pal.mix("light_gray_concrete*3", "smooth_stone*2", "andesite");
    private static final int PASS = 96, SKI = 86, TUN = 72;

    private static House.Style st(String wall, String base, String roof, String stair) {
        return new House.Style(Pal.mix(wall), Pal.mix(base), Pal.mix("stripped_spruce_log"), Pal.mix("spruce_planks*3", "oak_planks"),
                Pal.mix(roof.equals("diorite*1") ? new String[]{"diorite", "snow_block*3"} : new String[]{roof}), stair, Pal.of("glass_pane"), 2, 4, 50, false, 0, true, "cottage");
    }
    private static final House.Style[] CHALET = {st("white_terracotta*6", "cobblestone*3", "dark_oak_planks", "dark_oak"), st("spruce_planks*4", "stone_bricks*3", "diorite*1", "diorite"),
            st("stripped_oak_log*4", "cobblestone*2", "spruce_planks", "spruce"), st("white_concrete*5", "bricks*3", "deepslate_tiles", "deepslate_tile")};

    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "リフト乗り場", 150, -145, 22), Maps.flag("B", "東の宿場町", 150, 145, 22), Maps.flag("C", "峠の山荘町", 0, 0, 22),
                Maps.flag("D", "西の製氷場", -150, -145, 22), Maps.flag("E", "西の宿場町", -150, 145, 22),
                Maps.flag("F", "スキー場", 0, -180, 24), Maps.flag("G", "大トンネル", 0, 150, 18));
        return Maps.def("alpine", "雪嶺の峠道", "雪山の峠。つづら折りを登る山荘町、斜面にリフトの並ぶスキー場、山を貫く道路トンネルの3筋を奪い合う高低差の大きい戦い", f, Maps.Edge.EAST, Maps.Edge.WEST,
                new MapDef.Base(112, -34, -90, 7), new MapDef.Base(112, 40, 90, 7), new MapDef.Base(-112, 34, -90, 7), new MapDef.Base(-112, -40, 90, 7),
                "東の山麓", "峠とトンネル", "西の山麓", 3500, false, "SNOW_BLOCK");
    }

    Alpine(MapDef d) { super(d, 50, "stone", 81003); }

    /** 峰の高さ(南北方向の断面)。鞍部が峠、深い所がスキー場 */
    private static double crest(int z) {
        int[] p = {-400, 62, -320, 60, -240, 40, -200, 14, -145, 14, -100, 50, -62, 46, -36, 24, 36, 24, 62, 48, 100, 50, 125, 42, 175, 42, 215, 52, 400, 60};
        for (int k = 2; k < p.length; k += 2) if (z <= p[k]) return p[k - 1] + (p[k + 1] - p[k - 1]) * ease((z - p[k - 2]) / (double) (p[k] - p[k - 2]));
        return 60;
    }

    @Override public double land(int x, int z) {
        double h = 72 + fbm(x, z, 70, 3, 23) * 2.6, ax = Math.abs(x), az = Math.abs(z);
        double w = ease((122 - ax - 8 * noise(z / 28.0, 1, 27)) / 80), c = crest(z), high = Math.max(0, Math.min(1, (c - 26) / 20));
        h += w * (c + 16 * high * (ridge(x, z, 46, 3, 29) - 0.45));
        h += ease((ax - 322) / 70) * (16 + 46 * ridge(x, z, 100, 3, 31)) + ease((az - 300) / 70) * (14 + 30 * ridge(x, z, 80, 3, 33)) * (1 - w);
        h += 14 * bump(ax, az, 232, 74, 40, 46) + 11 * bump(ax, az, 214, 232, 36, 40) + 18 * bump(ax, az, 296, 190, 44, 60);
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        double n = noise(x / 24.0, z / 24.0, 41) + noise(x / 7.0, z / 7.0, 42) * 0.4;
        s.sub = Pal.of("dirt");
        if (piste(x, z)) { s.top = Pal.of("snow_block"); return; }
        if (slope > 1) { s.top = s.sub = Pal.of(Math.floorMod(h + (int) (3 * n), 9) < 2 ? "andesite" : h > 108 && r < 30 ? "snow_block" : r < 80 ? "stone" : "tuff"); return; }
        if (h > 104 && noise(x / 13.0, z / 27.0, 43) + noise(x / 5.0, z / 5.0, 44) * 0.3 < -0.42) { s.top = s.sub = Pal.of(r < 70 ? "stone" : "andesite"); return; }      // 雪の間の岩肌
        if (h > 100 || n > 0.35) { s.top = Pal.of("snow_block"); return; }
        s.top = Pal.of(n < -0.6 ? "gravel" : n < -0.35 ? "coarse_dirt" : "grass_block");
        if (r < 18) s.deco = Pal.of("short_grass"); else if (r < 22) s.deco = Pal.of("fern"); else if (r < 23) s.deco = Pal.of("azure_bluet");
    }

    private static boolean piste(int x, int z) { return z < -196 && z > -300 && (Math.abs(x - 34 - 10 * Math.sin(z / 24.0)) < 15 || Math.abs(x + 36 + 8 * Math.sin(z / 19.0)) < 11); }

    @Override public void build() {
        prepare(TUN, TUN, TUN, TUN, PASS, TUN, TUN, SKI, Double.NaN);
        flat(0, 0, 40, 40, PASS, 18);
        flat(0, -182, 46, 20, SKI, 16);
        for (int s : new int[]{-1, 1}) flat(s * 112, 150, 16, 12, TUN, 12);
        tunnel();
        roads();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 6, f.z() - 6, f.x() + 6, f.z() + 6, CLEAR);
        portals();
        passTown();
        ski();
        station();
        iceWorks();
        village(150, 145, 1);
        village(-150, 145, -1);
        outposts();
        cover();
        forest();
    }

    private void tunnel() {
        bore(-100, 141, -26, 159, TUN, 7, LINING, FLOOR);
        bore(26, 141, 100, 159, TUN, 7, LINING, FLOOR);
        bore(-25, 126, 25, 174, TUN, 9, LINING, FLOOR);
        for (int s : new int[]{-1, 1}) bore(s * 62 - 5, 160, s * 62 + 5, 178, TUN, 5, LINING, FLOOR);   // 待避所
        // 坑内の車と遮蔽、中央の地下倉庫
        for (int[] a : new int[][]{{-80, 145, 0}, {-48, 154, 1}, {52, 146, 0}, {76, 153, 1}}) draw(a[0] - 3, TUN, a[1] - 1, 6, 3, 0, 2, p -> Props.car(p.at(a[2], 0, 3, 3), true));
        for (int[] a : new int[][]{{-14, 134}, {12, 134}, {-14, 164}, {12, 164}}) draw(a[0], TUN, a[1], 3, 7, 1, 2, p -> Props.container(p, 0, true));
        for (int[] a : new int[][]{{-18, 148}, {17, 146}, {-60, 172}, {60, 172}}) draw(a[0] - 1, TUN, a[1] - 1, 3, 3, 0, 1, Props::crates);
        for (int x : new int[]{-9, 9}) draw(x, TUN, 144, 2, 12, 0, 1, p -> { for (int z = 0; z < 12; z++) p.mix(0, 1, z, Props.BAG); });
        for (int x = -96; x <= 96; x += 12) { int q = x; piece(q, 141, q, 159, c -> { c.set(q, TUN + 5, 141, Pal.of("sea_lantern")); c.set(q, TUN + 5, 159, Pal.of("sea_lantern")); }); }
    }

    private void roads() {
        // 北: スキー場の鞍部
        road(MAIN, 7, 268, -52, 214, -110, 180, -145, 150, -145, 96, -150, 50, -178, 0, -180, -50, -178, -96, -150, -150, -145, -180, -145, -214, -110, -268, -52);
        // 中央: つづら折りで峠へ
        road(MAIN, 7, 268, 0, 190, 0, 134, 0, 112, 0, 92, -36, 68, -30, 72, 18, 52, 32, 36, 4, 20, 0, -20, 0, -36, -4, -52, -32, -72, -18, -68, 30, -92, 36, -112, 0, -134, 0, -190, 0, -268, 0);
        for (int s : new int[]{-1, 1}) {
            // 南: トンネルの前後
            road(MAIN, 7, s * 268, 52, s * 214, 112, s * 180, 145, s * 150, 145, s * 120, 150, s * 98, 150);
            road(MAIN, 7, s * 150, -145, s * 156, -76, s * 150, 0, s * 156, 74, s * 150, 145);
            road(LANE, 5, s * 156, -76, s * 224, -130, s * 250, -200, s * 190, -232, s * 110, -200, s * 96, -150);
            road(LANE, 5, s * 156, 74, s * 204, 40, s * 260, 24, s * 268, 0);
            road(LANE, 5, s * 150, 145, s * 146, 210, s * 190, 262, s * 250, 214, s * 214, 112);
        }
        road(LANE, 5, 0, -30, 0, 30);
        road(LANE, 5, -30, 22, 30, 22);
        road(LANE, 5, -30, -22, 30, -22);
    }

    // ---- トンネルの坑口 ----
    private void portals() {
        for (int s : new int[]{-1, 1}) {
            int x = s * 98;
            piece(x - 2, 132, x + 2, 168, c -> {
                for (int z = 134; z <= 166; z++) for (int v = 0; v <= 14; v++) {
                    int d = Math.abs(z - 150);
                    if (d <= 9 && v <= 7) continue;
                    if (v > 13 - Math.max(0, d - 11)) continue;
                    c.set(x, TUN + v, z, Pal.of(v == 8 && d <= 10 ? (d / 2 % 2 == 0 ? "yellow_concrete" : "black_concrete") : d == 10 || d == 16 ? "polished_andesite" : "stone_bricks"));
                }
                for (int z = 146; z <= 154; z++) c.set(x + s, TUN + 10, z, Pal.of("sea_lantern"));
            });
        }
        for (int s : new int[]{-1, 1}) {
            site("坑口詰所", s * 116, 124, 12, 10, 2, 1, p -> House.draw(p, 12, 10, 2, Styles.BUNKER, 0));
            site("除雪車庫", s * 118, 180, 15, 20, 0, 1, p -> House.hall(p, 15, 20, 8, Pal.mix("light_gray_concrete*3", "andesite"), Pal.mix("orange_concrete"), Pal.mix("gray_concrete*3", "cyan_terracotta"), s > 0, true));
            for (int[] a : new int[][]{{108, 134}, {108, 166}, {130, 134}}) prop(s * a[0], a[1], 7, 2, 0, p -> Props.jersey(p, 7));
        }
    }

    // ---- 峠の山荘町 ----
    private void passTown() {
        paint(-13, -13, 13, 13, PLAZA);
        site("大山荘", -30, -40, 24, 14, 2, 0, p -> House.draw(p, 24, 14, 3, CHALET[0], 0));
        site("峠の宿", 30, -40, 22, 13, 2, 0, p -> House.draw(p, 22, 13, 3, CHALET[2], 1));
        site("食堂", -30, 40, 18, 11, 0, 0, p -> House.draw(p, 18, 11, 2, CHALET[1], 0));
        site("土産物屋", 26, 40, 16, 11, 0, 0, p -> House.draw(p, 16, 11, 2, CHALET[3], 1));
        int n = 0;
        for (int[] a : new int[][]{{-36, -10, 1}, {36, -10, 3}, {-36, 10, 1}, {36, 12, 3}, {-13, -33, 2}, {12, -33, 2}, {-12, 34, 0}, {10, 34, 0}, {-20, -13, 1}, {20, 13, 3}, {-20, 12, 1}, {20, -11, 3}}) {
            House.Style s = CHALET[n++ % 4];
            site(null, a[0], a[1], 9 + n % 3, 9, a[2], 0, p -> House.draw(p, 9 + p.rnd(0, 0, 0, 1), 9, 2, s, p.rnd(2, 1, 1, 5) == 0 ? 2 : 0));
        }
        site("鐘の塔", 10, -10, 5, 5, 0, 0, p -> Props.tower(p, 12, "spruce"));
        prop(-9, 8, 5, 5, 0, Props::nest); prop(9, 9, 6, 2, 2, p -> Props.bags(p, 6)); prop(-9, -9, 6, 2, 0, p -> Props.bags(p, 6)); prop(-10, 0, 3, 3, 0, Props::crates);
        scatter(30, -44, -44, 44, 44, 3, 3, Props::barrels);
    }

    // ---- スキー場 ----
    private void ski() {
        paint(-40, -198, 40, -166, YARD);
        site("滑走の宿", -34, -160, 22, 12, 0, 1, p -> House.draw(p, 22, 12, 3, CHALET[0], 0));
        site("貸し道具屋", 30, -158, 16, 11, 0, 1, p -> House.draw(p, 16, 11, 2, CHALET[2], 1));
        for (int x : new int[]{34, -36}) {
            site("下のリフト駅", x, -200, 14, 11, 2, 0, p -> liftStation(p));
            lift(x, -212, -284);
        }
        site("山頂の小屋", 0, -268, 14, 11, 2, 1, p -> House.draw(p, 14, 11, 2, CHALET[1], 0));
        for (int[] a : new int[][]{{-74, -190, 1}, {-72, -214, 1}, {74, -192, 3}, {72, -216, 3}, {-58, -158, 0}, {58, -198, 3}}) site(null, a[0], a[1], 11, 9, a[2], 1, p -> House.draw(p, 11, 9, 2, CHALET[p.rnd(1, 1, 1, 4)], 0));
        // 旗門。青と赤が交互に並ぶ
        for (int z = -206; z > -296; z -= 9) for (int[] a : new int[][]{{34, 10, 24}, {-36, 8, 19}}) {
            int x = a[0] + (int) Math.round((a[0] > 0 ? 10 : -8) * Math.sin(z / (double) a[2])) + ((z / 9) % 2 == 0 ? 6 : -6), zz = z;
            prop(x, zz, 1, 1, 0, p -> { p.fill(0, 1, 0, 0, 2, 0, Pal.of("iron_bars")); p.set(0, 3, 0, Pal.of((zz / 9) % 2 == 0 ? "red_wool" : "blue_wool")); });
        }
        for (int[] a : new int[][]{{-14, -190}, {14, -192}, {-16, -170}, {16, -168}}) prop(a[0], a[1], 6, 2, a[1] < -180 ? 0 : 2, p -> Props.bags(p, 6));
        scatter(16, -44, -196, 44, -166, 3, 3, Props::crates); scatter(14, -90, -296, 90, -206, 5, 5, Alpine::rock);
    }
    private static void liftStation(Pen p) {
        short[] w = Pal.mix("spruce_planks*3", "stripped_spruce_log");
        p.fill(0, 0, 0, 13, 0, 10, CONC);
        for (int x : new int[]{0, 6, 13}) for (int z : new int[]{0, 10}) p.fill(x, 1, z, x, 6, z, Pal.of("stripped_dark_oak_log"));
        p.fill(0, 1, 0, 0, 3, 10, w); p.fill(13, 1, 0, 13, 3, 10, w); p.air(0, 1, 4, 0, 3, 6); p.air(13, 1, 4, 13, 3, 6);
        p.fill(-1, 7, -1, 14, 7, 11, Pal.of("dark_oak_slab")); p.fill(2, 8, 2, 11, 8, 8, Pal.of("snow_block"));
        p.cyl(6.5, 5, 3, 6, 6, Pal.mix("iron_block"), true); p.fill(6, 1, 5, 7, 5, 5, Pal.of("light_gray_concrete"));
        p.set(3, 6, 5, House.LAMP); p.set(10, 6, 5, House.LAMP);
    }
    /** リフトの柱と2本の索、ぶら下がる椅子。za(下)から zb(上)へ */
    private void lift(int x, int za, int zb) {
        int step = 18, n = (za - zb) / step;
        int[] zs = new int[n + 1], ys = new int[n + 1];
        for (int k = 0; k <= n; k++) { zs[k] = za - k * step; ys[k] = y(x, zs[k]) + 11; }
        for (int k = 0; k <= n; k++) {
            int z = zs[k], top = ys[k], foot = y(x, z);
            mark(x - 1, z - 1, x + 1, z + 1, PROP);
            piece(x - 5, z - 1, x + 5, z + 1, c -> {
                for (int v = foot - 2; v <= top; v++) c.set(x, v, z, Pal.of(v < foot + 2 ? "stone_bricks" : "light_gray_concrete"));
                for (int dx = -4; dx <= 4; dx++) c.set(x + dx, top + 1, z, Pal.of("iron_block"));
                c.set(x, top + 2, z, Pal.of("redstone_block"));
            });
            if (k == n) continue;
            int z2 = zs[k + 1], y2 = ys[k + 1];
            piece(x - 5, z2, x + 5, z, c -> {
                for (int q = 0; q <= step; q++) {
                    int v = top + Math.round((y2 - top) * q / (float) step);
                    for (int dx : new int[]{-4, 4}) {
                        c.set(x + dx, v + 1, z - q, Pal.of("iron_bars"));
                        if (q == step / 2) { for (int a = 0; a > -4; a--) c.set(x + dx, v + a, z - q, Pal.of("iron_chain")); c.set(x + dx, v - 4, z - q, Pal.of("spruce_slab")); c.set(x + dx - 1, v - 4, z - q, Pal.of("spruce_slab")); }
                    }
                }
            });
        }
    }

    // ---- リフト乗り場(東)と製氷場(西) ----
    private void station() {
        paint(134, -162, 166, -128, YARD);
        site("索道駅", 150, -174, 24, 16, 2, 1, p -> House.hall(p, 24, 16, 9, Pal.mix("white_concrete*3", "light_gray_concrete"), Pal.mix("stone_bricks"), Pal.mix("red_concrete*2", "snow_block"), false, true));
        site("駅前の宿", 120, -120, 18, 12, 0, 1, p -> House.draw(p, 18, 12, 3, CHALET[3], 0));
        site("索道事務所", 178, -122, 14, 10, 0, 1, p -> House.draw(p, 14, 10, 2, CHALET[1], 0));
        for (int[] a : new int[][]{{186, -172}, {124, -196}}) site("索道の鉄塔", a[0], a[1], 5, 5, 0, 1, p -> Props.pylon(p, 28));
        homes(new int[][]{{122, -170, 1}, {180, -196, 2}, {204, -160, 3}, {206, -184, 3}, {130, -90, 1}, {174, -92, 3}, {130, -62, 1}, {176, -60, 3}, {200, -84, 2}, {150, -206, 2}, {204, -68, 2}, {118, -144, 1}});
        for (int[] a : new int[][]{{136, -132, 0}, {166, -156, 1}, {162, -130, 2}}) prop(a[0], a[1], 7, 3, a[2], Alpine::woodpile);
        scatter(20, 126, -168, 176, -122, 3, 3, Props::crates); scatter(6, 100, -200, 210, -90, 3, 9, p -> Props.truck(p, false));
    }
    private void iceWorks() {
        paint(-166, -162, -134, -128, YARD);
        site("製氷庫", -150, -176, 26, 18, 2, 1, p -> House.hall(p, 26, 18, 9, Pal.mix("light_blue_terracotta*3", "white_concrete"), Pal.mix("stone_bricks"), Pal.mix("gray_concrete*3", "snow_block"), true, false));
        site("水槽", -120, -122, 11, 11, 0, 1, p -> Props.oilTank(p, 5, 9, "light_blue", false));
        site("水槽", -186, -116, 11, 11, 0, 1, p -> Props.oilTank(p, 5, 9, "white", false));
        site("給水塔", -188, -176, 8, 8, 0, 1, Props::waterTower);
        site("製氷の事務所", -120, -176, 14, 10, 0, 1, p -> House.draw(p, 14, 10, 2, Styles.BRICK, 1));
        for (int[] a : new int[][]{{-138, -132}, {-164, -156}, {-136, -158}, {-170, -132}}) prop(a[0], a[1], 5, 4, 0, p -> { for (int x = 0; x < 5; x++) for (int z = 0; z < 4; z++) { int v = 1 + p.rnd(x / 2, 1, z / 2, 2); p.fill(x, 1, z, x, v, z, Pal.mix("packed_ice*3", "blue_ice")); } });
        homes(new int[][]{{-122, -90, 3}, {-178, -90, 1}, {-130, -62, 3}, {-176, -60, 1}, {-200, -84, 2}, {-204, -160, 1}, {-206, -186, 1}, {-150, -208, 2}, {-182, -198, 2}, {-118, -144, 3}, {-204, -66, 2}, {-118, -66, 3}});
        scatter(20, -176, -168, -124, -122, 3, 3, Props::barrels); scatter(6, -200, -200, -100, -90, 3, 9, p -> Props.truck(p, true));
    }

    // ---- 麓の宿場町 ----
    private void village(int cx, int cz, int s) {
        paint(cx - 14, cz - 14, cx + 14, cz + 14, PLAZA);
        site("旅籠", cx + s * 28, cz - 30, 22, 12, 2, 1, p -> House.draw(p, 22, 12, 3, CHALET[s > 0 ? 0 : 2], 0));
        site("集会所", cx + s * 26, cz + 32, 20, 12, 0, 1, p -> House.draw(p, 20, 12, 2, CHALET[s > 0 ? 3 : 1], 1));
        homes(new int[][]{{cx - 22, cz - 14, 1}, {cx - 22, cz + 14, 1}, {cx + 22, cz - 14, 3}, {cx + 22, cz + 14, 3}, {cx - 26, cz - 40, 2}, {cx + 26, cz - 38, 2}, {cx - 26, cz + 40, 0}, {cx + 28, cz + 40, 0},
                {cx - 44, cz - 18, 1}, {cx + 44, cz - 18, 3}, {cx - 44, cz + 18, 1}, {cx + 44, cz + 20, 3}, {cx - 4, cz + 52, 0}, {cx - 4, cz - 54, 2}, {cx + s * 52, cz - 40, 2}, {cx + s * 56, cz + 46, 0}});
        prop(cx - 9, cz - 9, 5, 5, 0, Props::nest); prop(cx + 9, cz + 8, 6, 2, 2, p -> Props.bags(p, 6)); prop(cx + 9, cz - 8, 5, 4, 0, p -> Props.stall(p, "red")); prop(cx - 9, cz + 9, 3, 6, 1, p -> Props.car(p, true));
        scatter(16, cx - 40, cz - 40, cx + 40, cz + 40, 3, 3, Props::crates); scatter(14, cx - 46, cz - 46, cx + 46, cz + 46, 9, 1, p -> fence(p, 9));
    }

    private void homes(int[][] q) {
        for (int[] a : q) {
            int n = hash2(a[0], a[1]), w = 9 + n % 4, d = 9 + n / 5 % 2, f = 1 + n / 11 % 2;
            House.Style s = CHALET[n / 23 % 4];
            int dm = n / 37 % 6 == 0 ? 2 : n / 37 % 6 == 1 ? 1 : 0;
            site(null, a[0], a[1], w, d, a[2], 1, p -> House.draw(p, w, d, f, s, dm));
        }
    }

    private void outposts() {
        for (MapDef.Sector sec : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{sec.attack(), sec.defend()}) if (b != def.blue() && b != def.red())
            for (int t : new int[]{-1, 1}) { for (int k = -1; k <= 1; k += 2) { prop(b.x() + k * 6, b.z() + t * 11, 8, 2, 0, p -> Props.hesco(p, 8, 3)); prop(b.x() + t * 11, b.z() + k * 6, 6, 2, 1, p -> Props.hesco(p, 6, 3)); } prop(b.x(), b.z() + t * 16, 5, 7, 0, p -> Props.tent(p, "white")); }
        for (int s : new int[]{-1, 1}) {
            for (int[] a : new int[][]{{122, 70}, {122, -16}, {206, 24}, {236, -176}, {110, 210}, {236, 150}}) { prop(s * a[0], a[1], 7, 7, s > 0 ? 3 : 1, Props::pillbox); trench(YARD, Pal.mix("snow_block*2", "gravel"), s * (a[0] + 12), a[1] - 14, s * (a[0] + 18), a[1], s * (a[0] + 12), a[1] + 14); }
            // 麓の農家の集まり
            for (int[] a : new int[][]{{206, -34}, {204, 70}, {258, -100}, {262, 76}, {180, 232}, {262, -250}, {180, -262}, {120, 250}, {122, 98}, {252, 260}}) {
                homes(new int[][]{{s * a[0] - 10, a[1] - 7, 1}, {s * a[0] + 11, a[1] + 7, 3}});
                prop(s * a[0] + 4, a[1] - 7, 7, 3, rnd.nextInt(4), Alpine::woodpile); prop(s * a[0] - 7, a[1] + 8, 9, 1, 0, p -> fence(p, 9));
            }
        }
    }
    private static void fence(Pen p, int n) { for (int x = 0; x < n; x++) { p.set(x, 1, 0, Pal.of("cobblestone_wall")); if (x % 4 == 0) p.set(x, 2, 0, Pal.of("cobblestone_wall")); } }
    private static void woodpile(Pen p) { for (int x = 0; x < 7; x++) for (int y = 1; y <= 2; y++) p.set(x, y, 1, Pal.of("spruce_log[axis=z]")); p.set(0, 3, 1, Pal.of("spruce_slab")); }
    private static void rock(Pen p) { double q = 1.6 + p.rnd(1, 1, 1, 14) / 10.0; for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 1; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.3 + y * y * 0.8) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, Pal.mix("stone*3", "andesite", "tuff", "snow_block")); }

    private void cover() {
        for (int[] road : new int[][]{{268, 0, 134, 0}, {-134, 0, -268, 0}, {112, 0, 92, -36, 68, -30, 72, 18, 52, 32, 36, 4}, {-36, -4, -52, -32, -72, -18, -68, 30, -92, 36, -112, 0},
                {150, -145, 150, 145}, {-150, -145, -150, 145}, {268, -52, 180, -145}, {-268, -52, -180, -145}, {268, 52, 180, 145}, {-268, 52, -180, 145}})
            along(16, 7, true, (x, z, r) -> { switch (rnd.nextInt(7)) { case 0 -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.bags(p, 6)); case 1 -> prop(x, z, 3, 6, r + 1 & 3, p -> Props.car(p, true)); case 2 -> prop(x, z, 7, 2, r + 1 & 3, p -> Props.jersey(p, 7)); case 3 -> prop(x, z, 5, 5, 0, Alpine::rock); case 4 -> prop(x, z, 9, 1, r + 1 & 3, p -> fence(p, 9)); case 5 -> prop(x, z, 7, 3, r + 1 & 3, Alpine::woodpile); default -> prop(x, z, 1, 1, r, Props::pole); } }, road);
        for (int gz = -304; gz <= 304; gz += 13) for (int gx = -270; gx <= 270; gx += 13) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), k = rnd.nextInt(11), rot = rnd.nextInt(4);
            if (nearFlag(x, z, 14) || piste(x, z)) continue;
            switch (k) {
                case 0, 1, 2 -> prop(x, z, 5, 5, rot, Alpine::rock);
                case 3 -> prop(x, z, 9, 1, rot, p -> fence(p, 9));
                case 4 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 5 -> prop(x, z, 5, 5, rot, Props::nest);
                default -> { }
            }
        }
        scatter(16, -260, -240, 260, 240, 5, 8, Props::tank); scatter(30, -260, -240, 260, 240, 3, 3, Props::hedgehog);
    }

    /** 森林限界より下の針葉樹の林 */
    private void forest() {
        for (int gz = -340; gz <= 340; gz += 7) for (int gx = -340; gx <= 340; gx += 7) {
            int x = gx + rnd.nextInt(-2, 3), z = gz + rnd.nextInt(-2, 3);
            if (noise(x / 40.0, z / 40.0, 71) < 0.18 || y(x, z) > 112 || piste(x, z) || nearFlag(x, z, 22) || !free(x - 3, z - 3, x + 3, z + 3, ROAD | BUILD | CLEAR)) continue;
            prop(x, z, 1, 1, 0, Props::cypress);
        }
        scatter(120, -320, -300, 320, 300, 1, 1, Props::snag);
    }
}
