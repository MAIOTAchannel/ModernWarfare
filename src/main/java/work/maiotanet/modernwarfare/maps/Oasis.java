package work.maiotanet.modernwarfare.maps;

import java.util.List;

/** 泉とナツメヤシの古都。北と南に本拠地。中央の泉を環状の道が囲み、列柱の遺跡、円形劇場、城壁の町、段の神殿、水路の菜園 */
final class Oasis extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("smooth_stone*3", "polished_andesite*2", "stone", "andesite"), Pal.mix("cut_sandstone*2", "smooth_sandstone", "gravel"), 1, (short) 0);
    private static final Pave LANE = new Pave(Pal.mix("packed_mud*3", "coarse_dirt*2", "rooted_dirt"), Pal.mix("coarse_dirt*2", "sand"), 1, (short) 0);
    private static final short[] FORUM = Pal.mix("smooth_sandstone*3", "cut_sandstone*2", "polished_diorite", "calcite"), COURT = Pal.mix("cut_sandstone*2", "smooth_sandstone*2", "packed_mud"),
            MARBLE = Pal.mix("smooth_quartz*3", "calcite*2", "quartz_bricks", "white_concrete"), OCHRE = Pal.mix("cut_sandstone*3", "smooth_sandstone*2", "sandstone"),
            ADOBE = Pal.mix("mud_bricks*4", "packed_mud*2", "sandstone"), ROCK = Pal.mix("sandstone*3", "smooth_sandstone", "tuff", "terracotta");
    private static final House.Style PLASTER = new House.Style(Pal.mix("white_terracotta*6", "smooth_sandstone*2"), Pal.mix("cut_sandstone*2", "sandstone"), Pal.mix("stripped_jungle_wood"), Pal.mix("smooth_sandstone"),
            Pal.mix("smooth_quartz*2", "calcite", "white_terracotta*2"), "sandstone", Pal.of("iron_bars"), 1, 3, 30, false, 0, false, "mud");

    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "列柱の広場", -150, -140, 24), Maps.flag("B", "円形劇場", 150, -140, 22),
                Maps.flag("C", "泉の島", 0, 0, 20), Maps.flag("D", "隊商の市", 150, 140, 22), Maps.flag("E", "段の神殿", -150, 140, 24),
                Maps.flag("F", "城壁の町", -188, 0, 22), Maps.flag("G", "水車と菜園", 188, 0, 22));
        return Maps.def("oasis", "泉の古都", "ナツメヤシが茂る泉を囲む古い都。列柱の遺跡と円形劇場、城壁の町と水路の菜園を、環の道がつなぐ", f, Maps.Edge.NORTH, Maps.Edge.SOUTH,
                new MapDef.Base(34, -96, 180, 7), new MapDef.Base(-36, -84, 0, 7), new MapDef.Base(-34, 96, 180, 7), new MapDef.Base(36, 84, 0, 7),
                "北の遺跡群", "泉と城壁", "南の市と神殿", 2500, false, "CHISELED_SANDSTONE");
    }

    Oasis(MapDef d) { super(d, 56, "sandstone", 94127); }

    // ---- 地形 ----
    @Override public double land(int x, int z) {
        double h = 66 + fbm(x, z, 55, 2, 31) * 1.2;
        for (int[] m : new int[][]{{-88, -200, 8, 34}, {92, -204, 7, 30}, {-96, 200, 7, 30}, {86, 196, 8, 34}, {-262, -130, 12, 46}, {262, 134, 12, 46}, {258, -150, 10, 40}, {-258, 146, 10, 40}, {96, -52, 4, 24}, {-98, 54, 4, 24}})
            h += m[2] * Math.min(1, 1.5 * bump(x, z, m[0], m[1], m[3], m[3] * 0.8)) * (0.8 + 0.3 * ridge(x, z, 30, 3, 33));
        double edge = Math.max(Math.abs(x) - 300, Math.abs(z) - 345) + 14 * noise(x / 40.0, z / 40.0, 34);      // 外周の段丘
        return h + 9 * Math.floor(Math.max(0, edge) / 18) * 0.9 + 6 * ease(edge / 60) * ridge(x, z, 70, 3, 35);
    }

    private static boolean green(int x, int z) {
        double n = 34 * noise(x / 42.0, z / 42.0, 36) + 10 * noise(x / 11.0, z / 11.0, 37);
        return Math.hypot(x, z) + n < 128 || Math.hypot((x - 196) * 1.2, z) + n < 100 || Math.abs(Math.abs(x) - Math.abs(z)) + n < 8 && Math.abs(x) < 165;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 1000;
        double n = noise(x / 26.0, z / 26.0, 41) + 0.4 * noise(x / 7.0, z / 7.0, 42) + (r % 100 - 50) / 300.0;
        if (slope > 1) { s.top = s.sub = Pal.of(Math.floorMod(h, 7) < 3 ? "sandstone" : Math.floorMod(h, 7) < 5 ? "cut_sandstone" : "terracotta"); return; }
        s.sub = Pal.of("sandstone");
        if (green(x, z) && h < 71) {
            s.sub = Pal.of("dirt");
            s.top = Pal.of(n > 0.75 ? "coarse_dirt" : n < -0.8 ? "moss_block" : "grass_block");
            if (s.top == Pal.of("grass_block")) {
                if (r < 230) s.deco = Pal.of("short_grass"); else if (r < 250) s.deco = Pal.of("fern"); else if (r < 262) s.deco = Pal.of("poppy"); else if (r < 275) s.deco = Pal.of("dandelion"); else if (r < 282) s.deco = Pal.of("cornflower");
            }
        } else {
            s.top = Pal.of(n > 0.6 ? "coarse_dirt" : n > 0.42 ? "packed_mud" : n < -0.72 ? "gravel" : "sand");
            if (r < 14) s.deco = Pal.of("dead_bush"); else if (r < 50) s.deco = Pal.of("short_dry_grass"); else if (r < 62) s.deco = Pal.of("tall_dry_grass");
            if (s.top == Pal.of("gravel")) s.deco = 0;
        }
    }

    // ---- 組み立て ----
    @Override public void build() {
        prepare(66, 66, 66, 66, 66, 66, 66, 66, 66);
        for (MapDef.Flag f : def.flags()) flat(f.x(), f.z(), 32, 32, 66, 22);
        flat(-188, 0, 56, 56, 66, 18);
        roads();
        reserve();
        water();
        spring();
        colonnade();
        theatre();
        city();
        ziggurat();
        market();
        gardens();
        settlements();
        dress();
    }

    private static final int[] SPINE = {0, -266, 0, -238, -24, -196, -18, -152, 0, -110, 0, -72, 0, 0, 0, 72, 0, 110, 18, 152, 24, 196, 0, 238, 0, 266},
            WEST = {-44, -266, -74, -232, -116, -200, -150, -168, -150, -112, -188, -74, -188, 0, -188, 74, -150, 112, -126, 140, -124, 178, -90, 222, -44, 266},
            EAST = {44, -266, 74, -232, 112, -204, 123, -170, 122, -116, 168, -92, 196, -62, 188, 0, 196, 62, 168, 92, 122, 116, 123, 170, 112, 204, 74, 232, 44, 266};

    private void roads() {
        way(MAIN, 7, 8, 10, SPINE);
        way(MAIN, 7, 8, 10, WEST);
        way(MAIN, 7, 8, 10, EAST);
        way(MAIN, 7, 7, 8, -250, 0, -188, 0, -74, 0, 0, 0, 74, 0, 188, 0, 250, 0);
        int[] ring = new int[34];
        for (int k = 0; k <= 16; k++) { ring[k * 2] = (int) Math.round(74 * Math.cos(k * Math.PI / 8)); ring[k * 2 + 1] = (int) Math.round(74 * Math.sin(k * Math.PI / 8)); }
        way(MAIN, 5, 7, 6, ring);
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) {
            way(LANE, 7, 7, 8, s * 52, t * 52, s * 84, t * 88, s * 120, t * 116, s * (t * s > 0 ? 124 : 150), t * (t * s > 0 ? 150 : 140));
            way(LANE, 5, 6, 8, s * 44, t * 266, s * 130, t * 260, s * 212, t * 222, s * 236, t * 160, s * 226, t * 92, s * 250, t * 40, s * 250, 0);
            way(LANE, 3, 4, 6, s * 123, t * 178, s * 180, t * 190, s * 236, t * 160);
            way(LANE, 3, 4, 6, s * 18, t * 152, s * 70, t * 160, s * 124, t * 178);
        }
    }

    // ---- 水 ----
    private boolean dry(int x, int z) { return (occ[i(x, z)] & (ROAD | CLEAR | BUILD)) == 0; }

    private void water() {
        for (int z = -60; z <= 60; z++) for (int x = -60; x <= 60; x++) {
            double r = Math.hypot(x, z), q = r + 6 * noise(x / 17.0, z / 17.0, 51);
            if (r < 19 || q > 54 || !dry(x, z)) continue;
            int k = i(x, z);
            if (q > 49) { paint(x, z, COURT); deco[k] = 0; continue; }
            double depth = Math.min(4, Math.min((49 - q) / 3.0, (r - 18) / 2.0));
            hf[k] = (float) (65 - Math.max(0, depth));
            pool[k] = 65;
            paint(x, z, Pal.mix("sand*3", "gravel", "clay"));
            occ[k] |= PROP;
            if (depth > 0.5 && depth < 2 && Pal.hash(x, 4, z) % 9 == 0) deco[k] = Pal.of("seagrass");
        }
        // 泉から四隅の畑へ伸びる水路と、菜園を横切る水路
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) {
            channel(s * 22, t * 42, s * 34, t * 76, s * 52, t * 104, s * 80, t * 124, s * 108, t * 140);
            channel(s * 42, t * 22, s * 84, t * 40, s * 116, t * 62, s * 140, t * 92);
            channel(s * 188, t * 14, s * 178, t * 40, s * 210, t * 66, s * 214, t * 100);
        }
            }

    private void channel(int... pts) {
        for (double[] q : curve(pts)) for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) {
            int x = (int) Math.round(q[0]) + a, z = (int) Math.round(q[1]) + b;
            if (!in(x, z) || !dry(x, z)) continue;
            int k = i(x, z);
            double d = Math.hypot(x - q[0], z - q[1]);
            if (d <= 1.6 && hf[k] >= 65.4) {
                if (pool[k] > 0) continue;
                hf[k] = 65; pool[k] = 66; paint(x, z, Pal.mix("cut_sandstone", "sand*2", "clay")); deco[k] = 0; occ[k] |= PROP;
            } else if (d <= 2.8 && pool[k] == 0) { paint(x, z, OCHRE); deco[k] = 0; occ[k] |= PROP; }
        }
    }

    // ---- 泉の島 ----
    private void spring() {
        for (int z = -18; z <= 18; z++) for (int x = -18; x <= 18; x++) if (Math.hypot(x, z) < 17 && (occ[i(x, z)] & ROAD) == 0 && Math.hypot(x, z) > 3.4) paint(x, z, FORUM);
        piece(-14, -14, 14, 14, c -> {
            Pen p = new Pen(c, 0, 66, 0, 0, 3);
            for (int z = -13; z <= 13; z++) for (int x = -13; x <= 13; x++) {
                double r = Math.hypot(x, z);
                if (Math.abs(x) < 6 || Math.abs(z) < 6) { if (r > 10.2 && r < 13 && (Math.abs(x) < 6 || Math.abs(z) < 6)) p.mix(x, 7, z, MARBLE); continue; }
                if (r > 10.2 && r < 13) p.mix(x, 7, z, MARBLE);       // 丸い梁
                if (r > 11 && r < 12.3) p.mix(x, 8, z, OCHRE);
            }
            for (int[] a : new int[][]{{11, 6}, {6, 11}, {9, 9}}) for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) column(p, sx * a[0], sz * a[1], 6);
            for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) p.set(sx * 9, 6, sz * 8, House.LAMP);
        });
        for (int[] a : new int[][]{{-8, -13}, {8, -13}, {-8, 13}, {8, 13}, {-13, -8}, {13, -8}, {-13, 8}, {13, 8}}) prop(a[0], a[1], 1, 1, 0, Props::palm);
        for (int[] a : new int[][]{{-7, -5, 1}, {7, 5, 3}}) prop(a[0], a[1], 5, 2, a[2], p -> Props.bags(p, 5));
    }

    private static void column(Pen p, int x, int z, int hh) {
        p.set(x, 1, z, Pal.of("chiseled_sandstone"));
        p.fill(x, 2, z, x, hh - 1, z, Pal.of("quartz_pillar"));
        p.set(x, hh, z, Pal.of("chiseled_quartz_block"));
    }

    // ---- 列柱の遺跡 ----
    private void colonnade() {
        int cx = -150, cz = -140;
        for (int z = cz - 30; z <= cz + 30; z++) for (int x = cx - 30; x <= cx + 30; x++) if ((occ[i(x, z)] & (ROAD | CLEAR)) == 0) paint(x, z, FORUM);
        // 広場を囲む二重の列柱。ところどころ折れ、梁が残る
        for (int ring : new int[]{18, 26}) for (int k = -ring; k <= ring; k += 6) for (int[] a : new int[][]{{k, -ring}, {k, ring}, {-ring, k}, {ring, k}}) {
            int x = cx + a[0], z = cz + a[1];
            int hh = hash2(x, z) % 5 == 0 ? 3 + hash2(z, x) % 3 : 9;
            prop(x, z, 1, 1, 0, p -> { column(p, 0, 0, hh); if (hh == 9) p.set(0, 10, 0, Pal.of("cut_sandstone")); });
        }
        for (int ring : new int[]{18, 26}) piece(cx - ring, cz - ring, cx + ring, cz + ring, c -> {
            Pen p = new Pen(c, cx, 66, cz, 0, 4);
            for (int k = -ring; k <= ring; k++) for (int[] a : new int[][]{{k, -ring}, {k, ring}, {-ring, k}, {ring, k}})
                if (Math.abs(k) > 6 && hash2((k + 64) / 6 * 7 + a[0] / 60, a[1] / 60 + ring) % 3 > 0) p.mix(a[0], 11, a[1], MARBLE);
        });
        // 基壇の上の神殿跡
        site("神殿跡", cx - 46, cz - 6, 19, 27, 1, 1, Oasis::temple);
        site("凱旋門", cx - 34, cz - 44, 17, 5, 0, 1, Oasis::arch);
        site("書庫跡", cx + 2, cz + 46, 18, 11, 0, 1, p -> House.draw(p, 18, 11, 2, PLASTER, 2));
        for (int[] a : new int[][]{{-8, -6, 0}, {10, 8, 1}, {-12, 12, 2}, {12, -12, 3}, {0, -23, 0}, {22, 4, 1}}) prop(cx + a[0], cz + a[1], 7, 2, a[2], Oasis::drums);
        prop(cx - 9, cz + 1, 2, 6, 0, p -> { for (int z = 0; z < 6; z++) p.mix(0, 1, z, Props.BAG); }); prop(cx + 8, cz - 8, 7, 2, 0, p -> Props.bags(p, 7)); prop(cx + 6, cz + 14, 5, 5, 2, Props::nest);
        for (int k = 0; k < 16; k++) prop(cx + rnd.nextInt(-44, 45), cz + rnd.nextInt(-44, 45), 1, 1, 0, Props::cypress);
    }

    /** 倒れた柱 */
    private static void drums(Pen p) {
        for (int x = 0; x < 7; x++) if (x != 3) { p.set(x, 1, 0, Pal.of("quartz_pillar[axis=x]")); if (x < 3) p.set(x, 1, 1, Pal.of("quartz_pillar[axis=x]")); if (x == 1) p.set(x, 2, 0, Pal.of("chiseled_quartz_block")); }
    }

    /** 3段の基壇に柱が並ぶ神殿 19×27。正面(z=0)に大階段 */
    private static void temple(Pen p) {
        for (int k = 0; k < 3; k++) p.fill(k, 0 + k, 3 + k, 18 - k, 1 + k, 26 - k, OCHRE);
        for (int k = 0; k < 3; k++) for (int x = 4; x <= 14; x++) { p.set(x, k + 1, k + 2, House.stair("sandstone", "south")); if (k > 0) p.fill(x, 1, k + 2, x, k, k + 2, OCHRE); p.air(x, k + 2, k + 2, x, k + 5, k + 3); }
        p.air(4, 4, 3, 14, 7, 5);
        for (int x = 3; x <= 15; x += 4) for (int z : new int[]{6, 23}) p.fill(x, 4, z, x, 11, z, Pal.of("quartz_pillar"));
        for (int z = 10; z <= 20; z += 4) for (int x : new int[]{3, 15}) p.fill(x, 4, z, x, 11, z, Pal.of("quartz_pillar"));
        p.ring(3, 12, 6, 15, 12, 23, MARBLE);
        for (int x = 3; x <= 15; x++) for (int k = 0; k <= Math.min(x - 3, 15 - x) / 2; k++) p.mix(x, 13 + k, 6, MARBLE);
        p.ring(6, 4, 12, 12, 7, 20, OCHRE); p.air(8, 4, 12, 10, 6, 12); p.air(6, 4, 15, 6, 6, 17); p.air(12, 6, 15, 12, 6, 17);
        p.set(9, 4, 19, Pal.of("chiseled_sandstone")); p.set(9, 5, 19, House.LAMP);
    }

    /** 道や広場の飾り門 17×5。上へは登れない */
    private static void arch(Pen p) {
        p.fill(0, 0, 0, 16, 0, 4, FORUM);
        p.fill(0, 1, 1, 16, 11, 3, OCHRE);
        p.air(5, 1, 1, 11, 6, 3); p.air(6, 7, 1, 10, 7, 3);
        for (int x : new int[]{1, 13}) p.air(x, 1, 1, x + 2, 4, 3);
        p.ring(0, 12, 0, 16, 12, 4, MARBLE);
        for (int x : new int[]{0, 4, 12, 16}) for (int z : new int[]{0, 4}) p.fill(x, 1, z, x, 9, z, Pal.of("quartz_pillar"));
        p.set(8, 7, 2, House.LAMP);
    }

    // ---- 円形劇場 ----
    private void theatre() {
        int cx = 150, cz = -140;
        for (int z = -32; z <= 32; z++) for (int x = -22; x <= 32; x++) {
            int k = i(cx + x, cz + z);
            double r = Math.hypot(x, z);
            if ((occ[k] & (ROAD | CLEAR)) == 0 && r < 33) paint(cx + x, cz + z, FORUM);
            if (x >= -1 && r >= 12.5 && r <= 31 && Math.abs(z) > 2) occ[k] |= BUILD;
        }
        piece(cx - 2, cz - 32, cx + 32, cz + 32, c -> {
            Pen p = new Pen(c, cx, 66, cz, 0, 8);
            for (int z = -31; z <= 31; z++) for (int x = 0; x <= 31; x++) {
                double r = Math.hypot(x, z);
                if (r < 13 || r > 30.5) continue;
                if (Math.abs(z) <= 2) { p.air(x, 1, z, x, 12, z); continue; }          // 中央の通路(舞台から外へ抜ける)
                if (r > 28) {                                          // 外周の壁とアーチ
                    double g = Math.atan2(z, x) * 29;
                    boolean open = Math.floorMod((int) Math.round(g), 7) < 3;
                    p.fill(x, 1, z, x, 10, z, OCHRE);
                    if (open) { p.air(x, 1, z, x, 3, z); p.air(x, 9, z, x, 9, z); }
                    continue;
                }
                int up = Math.min(7, (int) ((r - 13) / 2) + 1);
                if (up > 1) p.fill(x, 1, z, x, up - 1, z, OCHRE);
                boolean stair = Math.abs(Math.abs(Math.atan2(z, x)) - 0.8) < 0.08;
                p.set(x, up, z, stair ? Pal.of("smooth_sandstone") : House.stair("sandstone", Math.abs(x) >= Math.abs(z) ? "east" : z > 0 ? "south" : "north"));
                p.air(x, up + 1, z, x, up + 4, z);
            }
        });
        // 舞台の背の壁(西側)
        for (int s : new int[]{-1, 1}) {
            mark(cx - 20, cz + (s < 0 ? -22 : 4), cx - 17, cz + (s < 0 ? -4 : 22), BUILD);
            draw(cx - 20, 66, cz + (s < 0 ? -22 : 4), 19, 4, 1, 1, p -> {
                p.fill(0, 1, 2, 18, 9, 3, OCHRE);
                for (int x = 2; x < 17; x += 5) { p.air(x, 1, 2, x + 1, 3, 3); p.air(x, 6, 2, x + 1, 8, 3); p.fill(x - 1, 1, 0, x - 1, 8, 0, Pal.of("quartz_pillar")); }
                p.fill(0, 5, 0, 18, 5, 1, MARBLE); p.fill(0, 10, 2, 18, 10, 3, MARBLE);
                for (int k = 0; k < 5; k++) { p.set(18 - k, k + 1, 1, House.stair("sandstone", "west")); p.air(18 - k, k + 2, 1, 18 - k, k + 4, 1); }
            });
        }
        for (int[] a : new int[][]{{-6, -7, 0}, {-6, 7, 2}}) prop(cx + a[0], cz + a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        prop(cx + 7, cz - 6, 3, 3, 0, Props::crates); prop(cx - 10, cz + 1, 2, 6, 0, Oasis::stones);
        for (int k = 0; k < 14; k++) prop(cx + rnd.nextInt(34, 56), cz + rnd.nextInt(-40, 41), 1, 1, 0, Props::cypress);
    }

    private static void stones(Pen p) { for (int z = 0; z < 6; z++) for (int y = 1; y <= 1 + p.rnd(0, 1, z / 2, 2); y++) p.mix(0, y, z, OCHRE); }

    // ---- 城壁の町 ----
    private static final int CX = -188, H = 50;
    private void city() {
        for (int z = -H; z <= H; z++) for (int x = -H; x <= H; x++) {
            int m = Math.max(Math.abs(x), Math.abs(z)), n = Math.min(Math.abs(x), Math.abs(z)), k = i(CX + x, z);
            if (m >= H - 2 && n > 6) occ[k] |= BUILD;
            else if (m < H - 2 && (occ[k] & ROAD) == 0 && Math.hypot(x, z) < 17) paint(CX + x, z, COURT);
        }
        piece(CX - H - 3, -H - 3, CX + H + 3, H + 3, c -> {
            Pen p = new Pen(c, CX, 66, 0, 0, 6);
            for (int z = -H - 2; z <= H + 2; z++) for (int x = -H - 2; x <= H + 2; x++) {
                int m = Math.max(Math.abs(x), Math.abs(z)), n = Math.min(Math.abs(x), Math.abs(z));
                boolean tower = Math.abs(m - H) <= 2 && (n >= H - 4 || Math.abs(n - 10) <= 3);
                if (tower) {                                          // 塔は壁より高く、中を通れる
                    p.fill(x, 1, z, x, 12, z, ADOBE);
                    boolean edge = Math.abs(m - H) == 2 || (n >= H - 4 ? n == H - 4 : Math.abs(n - 10) == 3);
                    if (!edge) { p.air(x, 1, z, x, 4, z); p.air(x, 7, z, x, 11, z); }
                    else if ((x + z) % 4 == 0) p.set(x, 9, z, Pal.AIR);
                    if (edge && (x + z & 1) == 0) p.mix(x, 13, z, ADOBE);
                    if (m == H && n <= H - 3 && edge) { p.air(x, 7, z, x, 8, z); }
                    continue;
                }
                if (m < H - 2 || m > H) continue;
                if (n <= 6) {                                          // 門
                    p.air(x, 1, z, x, 8, z); p.fill(x, 9, z, x, 9, z, ADOBE);
                    if (m == H) p.fill(x, 10, z, x, 10 + (n & 1), z, ADOBE);
                    continue;
                }
                p.fill(x, 1, z, x, 6, z, ADOBE);                       // 上は通路
                p.air(x, 7, z, x, 10, z);
                if (m == H) p.fill(x, 7, z, x, 7 + (n % 3 > 0 ? 1 : 0), z, ADOBE);
                if (n <= 8) p.fill(x, 7, z, x, 9, z, m == H ? Pal.mix("mud_bricks") : Pal.mix("air"));
            }
            for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) for (int k = 0; k < 6; k++) for (int w = 3; w < 5; w++) {   // 通路へ上がる階段
                int x = s * (20 + k), z = t * (H - w);
                if (k > 0) p.fill(x, 1, z, x, k, z, ADOBE);
                p.set(x, k + 1, z, House.stair("mud_brick", s > 0 ? "east" : "west"));
                p.air(x, k + 2, z, x, k + 5, z);
            }
        });
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) {
            mark(CX + Math.min(s * 20, s * 27), t * (H - 5), CX + Math.max(s * 20, s * 27), t * (H - 3), BUILD);
        }
        // 町並み。道と広場を残して詰めて建てる
        for (int gz = -36; gz <= 36; gz += 14) for (int gx = -36; gx <= 36; gx += 15) {
            if (Math.hypot(gx, gz) < 20) continue;
            int w = 10 + rnd.nextInt(3), d = 9 + rnd.nextInt(2), fl = 1 + rnd.nextInt(2), dm = rnd.nextInt(6) == 0 ? 2 : 0, rot = Math.abs(gx) > Math.abs(gz) ? gx > 0 ? 3 : 1 : gz > 0 ? 0 : 2;
            House.Style st = rnd.nextInt(4) == 0 ? PLASTER : rnd.nextBoolean() ? Styles.MUD : Styles.SAND;
            if (!site(null, CX + gx, gz, w, d, rot, 1, p -> House.draw(p, w, d, fl, st, dm)))       // 入らない区画には小さい家
                site(null, CX + gx + (gx < 0 ? -3 : 3), gz + (gz < 0 ? -3 : 3), 9, 8, rot, 0, p -> House.draw(p, 9, 8, 1, st, dm));
        }
        for (int[] a : new int[][]{{-11, -11, 0}, {11, 11, 2}}) prop(CX + a[0], a[1], 5, 4, a[2], p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "red" : "orange"));
        for (int[] a : new int[][]{{-9, 6}, {9, -6}}) prop(CX + a[0], a[1], 5, 5, a[0] < 0 ? 3 : 1, Props::nest);
        for (int k = 0; k < 24; k++) prop(CX + rnd.nextInt(-44, 45), rnd.nextInt(-44, 45), 1, 1, 0, Props::palm);
        for (int k = 0; k < 20; k++) prop(CX + rnd.nextInt(-44, 45), rnd.nextInt(-44, 45), 3, 3, 0, Props::crates);
    }

    // ---- 段の神殿 ----
    private void ziggurat() {
        int cx = -150, cz = 140;
        for (int z = cz - 26; z <= cz + 26; z++) for (int x = cx - 24; x <= cx + 24; x++) if ((occ[i(x, z)] & (ROAD | CLEAR)) == 0) paint(x, z, COURT);
        site("段の神殿", cx - 42, cz + 8, 37, 37, 1, 1, p -> {
            for (int k = 0; k < 4; k++) {
                int a = k * 4, b = 36 - k * 4, y = k * 5;
                p.ring(a, y + 1, a, b, y + 4, b, OCHRE);
                for (int q = a + 3; q <= b - 3; q += 5) { p.air(q, y + 2, a, q + 1, y + 3, a); p.air(q, y + 2, b, q + 1, y + 3, b); p.air(a, y + 2, q, a, y + 3, q + 1); p.air(b, y + 2, q, b, y + 3, q + 1); }
                p.air(a + 1, y + 1, a + 1, b - 1, y + 4, b - 1);
                for (int q = a + 6; q <= b - 6; q += 6) for (int e = a + 6; e <= b - 6; e += 6) p.fill(q, y + 1, e, q, y + 4, e, Pal.of("cut_sandstone"));
                p.fill(a, y + 5, a, b, y + 5, b, OCHRE);
                p.ring(a, y + 6, a, b, y + 6, b, Pal.mix("sandstone_wall", "air"));
                p.set(18, y + 4, a + 2, House.LAMP); p.set(18, y + 4, b - 2, House.LAMP);
                p.air(17, y + 1, a, 19, y + 3, a);
            }
            for (int k = 0; k < 4; k++) for (int s = 0; s < 5; s++) {          // 各段を左右交互に上がる内階段
                int x = k % 2 == 0 ? 13 + s : 23 - s, z = 36 - 3 - k * 4 - 1;
                for (int w = 0; w < 2; w++) {
                    p.set(x, k * 5 + s + 1, z - w, House.stair("sandstone", k % 2 == 0 ? "east" : "west"));
                    if (s > 0) p.fill(x, k * 5 + 1, z - w, x, k * 5 + s, z - w, OCHRE);
                    p.air(x, k * 5 + s + 2, z - w, x, k * 5 + s + 5, z - w);
                }
            }
            for (int x : new int[]{15, 21}) for (int z : new int[]{15, 21}) p.fill(x, 21, z, x, 25, z, Pal.of("quartz_pillar"));
            p.fill(14, 26, 14, 22, 26, 22, MARBLE); p.fill(17, 27, 17, 19, 27, 19, Pal.of("waxed_weathered_copper"));
        });
        site("祭官の館", cx - 24, cz + 32, 18, 12, 0, 1, p -> House.draw(p, 18, 12, 2, PLASTER, 0));
        site("記念門", cx + 4, cz - 40, 17, 5, 0, 1, Oasis::arch);
        for (int s : new int[]{-1, 1}) for (int k = -18; k <= 18; k += 9) prop(cx + s * 20, cz + k, 1, 1, 0, p -> column(p, 0, 0, 7));
        for (int[] a : new int[][]{{-10, -10, 0}, {10, 10, 2}, {0, -16, 0}, {-14, 12, 3}}) prop(cx + a[0], cz + a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        prop(cx + 9, cz - 9, 5, 5, 0, Props::nest); prop(cx - 9, cz + 8, 7, 2, 1, Oasis::drums);
    }

    // ---- 隊商の市 ----
    private void market() {
        int cx = 150, cz = 140;
        for (int z = cz - 32; z <= cz + 32; z++) for (int x = cx - 30; x <= cx + 34; x++) if ((occ[i(x, z)] & (ROAD | CLEAR)) == 0) paint(x, z, COURT);
        String[] col = {"red", "orange", "cyan", "yellow", "light_blue", "lime", "purple"};
        for (int gz = -18; gz <= 18; gz += 9) for (int gx = -18; gx <= 18; gx += 9)
            if (Math.hypot(gx, gz) > 10) prop(cx + gx + rnd.nextInt(-1, 2), cz + gz, 5, 4, rnd.nextInt(4), p -> Props.stall(p, col[p.rnd(1, 1, 1, 7)]));
        for (int k = -1; k <= 1; k++) {
            site(null, cx + k * 19, cz - 34, 15, 10, 2, 1, p -> House.draw(p, 15, 10, 2, PLASTER, 0));
            site(null, cx + k * 19, cz + 34, 15, 10, 0, 1, p -> House.draw(p, 15, 10, 2, Styles.SAND, 0));
            site(null, cx + 36, cz + k * 19, 15, 10, 3, 1, p -> House.draw(p, 15, 10, 3, Styles.MUD, 0));
        }
        site("大隊商宿", cx + 66, cz + 8, 20, 30, 3, 1, p -> House.hall(p, 20, 30, 9, OCHRE, Pal.mix("mud_bricks"), Pal.mix("packed_mud*3", "mud_bricks"), false, true));
        for (int k = 0; k < 22; k++) prop(cx + rnd.nextInt(-30, 34), cz + rnd.nextInt(-28, 29), 3, 3, 0, p -> { if (p.rnd(1, 1, 1, 2) == 0) Props.crates(p); else Props.barrels(p); });
        for (int[] a : new int[][]{{-14, -12, 0}, {13, 14, 2}}) prop(cx + a[0], cz + a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        prop(cx - 6, cz + 24, 3, 9, 1, p -> Props.truck(p, true));
    }

    // ---- 水車と菜園 ----
    private void gardens() {
        // 水路のそばの段々でない畑
        for (int s : new int[]{-1, 1}) {
            plot(146, s * 16, 172, s * 52, 4);
            plot(202, s * 16, 232, s * 54, 0);
            plot(150, s * 62, 176, s * 84, 2);
            plot(224, s * 62, 246, s * 84, 4);
        }
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) { plot(s * 56, t * 92, s * 80, t * 112, 0); plot(s * 100, t * 70, s * 128, t * 90, 4); }
        for (int s : new int[]{-1, 1}) site("水車小屋", 214, s * 24, 11, 11, s < 0 ? 2 : 0, 1, p -> House.draw(p, 11, 11, 2, Styles.MUD, 0));
        for (int s : new int[]{-1, 1}) site("水車", 166, s * 34, 17, 5, 0, 0, Oasis::noria);
        for (int s : new int[]{-1, 1}) site("納屋", 208, s * 70, 13, 17, 3, 1, p -> House.hall(p, 13, 17, 7, ADOBE, Pal.mix("sandstone"), Pal.mix("stripped_jungle_wood*2", "spruce_planks"), true, false));
        for (int[] a : new int[][]{{176, -10, 0}, {200, 10, 2}, {188, -18, 0}, {188, 18, 2}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        prop(176, 8, 3, 3, 0, Props::crates); prop(198, -10, 3, 2, 0, Props::hay);
        for (int k = 0; k < 40; k++) prop(rnd.nextInt(140, 252), rnd.nextInt(-92, 93), 1, 1, 0, Props::palm);
    }

    /** 低い土塀で囲った畑 */
    private void plot(int x1, int z1, int x2, int z2, int kind) {
        int xa = Math.min(x1, x2), xb = Math.max(x1, x2), za = Math.min(z1, z2), zb = Math.max(z1, z2);
        for (int x = xa + 4; x < xb - 2; x += 10) for (int z : new int[]{za, zb}) prop(x, z, 7, 1, 0, p -> wall(p, 7));
        for (int z = za + 5; z < zb - 2; z += 10) for (int x : new int[]{xa, xb}) prop(x, z, 7, 1, 1, p -> wall(p, 7));
        field(xa + 1, za + 1, xb - 1, zb - 1, kind);
    }

    private static void wall(Pen p, int n) { for (int x = 0; x < n; x++) { int v = p.rnd(x / 3, 5, 3, 4) == 0 ? 1 : 2; for (int y = 1; y <= v; y++) p.mix(x, y, 0, ADOBE); } }

    /** 大きな水揚げ車。17×5、直径 15 */
    private static void noria(Pen p) {
        short wood = Pal.of("stripped_jungle_wood"), dark = Pal.of("spruce_planks");
        for (int x = 0; x < 15; x++) for (int y = 0; y < 15; y++) {
            double dx = x - 7, dy = y - 7, r = Math.hypot(dx, dy);
            if (r <= 7.3 && r > 6.2 || r <= 4.3 && r > 3.4) p.fill(x, y + 2, 1, x, y + 2, 3, r > 5 ? dark : wood);
            else if (r < 6.3 && (dx == 0 || dy == 0 || Math.abs(dx) == Math.abs(dy))) p.set(x, y + 2, 2, wood);
        }
        for (int z : new int[]{0, 4}) { p.fill(7, 1, z, 7, 9, z, Pal.of("cut_sandstone")); p.fill(6, 1, z, 8, 3, z, OCHRE); }
        p.fill(7, 9, 1, 7, 9, 3, Pal.of("jungle_log[axis=z]"));
        p.fill(15, 1, 1, 16, 9, 3, OCHRE); p.fill(7, 17, 1, 16, 17, 3, Pal.of("sandstone_slab")); p.fill(16, 10, 2, 16, 16, 2, OCHRE);
    }

    // ---- 町と村 ----
    private boolean flatEnough(int x, int z, int w, int d) {
        double lo = 999, hi = -999;
        for (int a = -w / 2 - 2; a <= w / 2 + 2; a += 3) for (int b = -d / 2 - 2; b <= d / 2 + 2; b += 3) {
            if (!in(x + a, z + b) || pool[i(x + a, z + b)] > 0) return false;
            double v = hf[i(x + a, z + b)];
            lo = Math.min(lo, v); hi = Math.max(hi, v);
        }
        return hi - lo <= 4;
    }

    /** 屋上に丸屋根の小部屋をのせた土の家 */
    private boolean house(int x, int z, int rot, int floors) {
        int w = 10 + rnd.nextInt(4), d = 9 + rnd.nextInt(3), dm = rnd.nextInt(9) == 0 ? 2 : rnd.nextInt(8) == 0 ? 1 : 0, kind = rnd.nextInt(5);
        if (nearFlag(x, z, 16) || Math.abs(z) > 250 && Math.abs(x) < 108) return false;
        if (!flatEnough(x, z, (rot & 1) == 0 ? w : d, (rot & 1) == 0 ? d : w)) return false;
        House.Style s = kind < 2 ? PLASTER : kind < 4 ? Styles.SAND : Styles.MUD;
        boolean cap = kind < 2 && dm == 0;
        return site(null, x, z, w, d, rot, 1, p -> {
            House.draw(p, w, d, floors, s, dm);
            if (!cap) return;
            int cx = w - 5, cz = 3, top = floors * 4;
            for (int y = 1; y <= 3; y++) p.cyl(cx, cz, y == 1 ? 3 : y == 2 ? 2.4 : 1.2, top + y, top + y, Pal.mix("smooth_quartz*2", "calcite"), false);
        });
    }

    private void village(int cx, int cz, int r0, int r1, int n) {
        for (int k = 0, made = 0; k < n * 30 && made < n; k++) {
            double g = rnd.nextDouble(Math.PI * 2), r = rnd.nextDouble(r0, r1);
            int x = cx + (int) (Math.cos(g) * r), z = cz + (int) (Math.sin(g) * r);
            int rot = Math.abs(cx - x) > Math.abs(cz - z) ? cx > x ? 1 : 3 : cz > z ? 2 : 0;
            if (house(x, z, rot, 1 + rnd.nextInt(5) / 3 + rnd.nextInt(2))) made++;
        }
    }

    private void settlements() {
        village(0, 0, 86, 108, 14);
        village(-150, -140, 46, 78, 12);
        village(150, -140, 42, 78, 12);
        village(-150, 140, 50, 80, 12);
        village(150, 140, 48, 82, 10);
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()})
            if (b != def.blue() && b != def.red()) village(b.x(), b.z(), 16, 32, 5);
        for (int[] a : new int[][]{{-70, -160}, {60, -170}, {-70, 170}, {62, 162}, {-226, -74}, {226, -130}, {-232, 76}, {232, 130}, {-60, -230}, {70, -240}, {-60, 236}, {60, 236}, {-200, -218}, {200, -218}, {-200, 220}, {200, 220}, {-270, -50}, {-268, 50}, {272, -40}, {272, 50}, {-112, -52}, {110, 46}})
            village(a[0], a[1], 4, 28, 4);
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) site(null, s * 100, t * 30, 7, 7, s < 0 ? 1 : 3, 1, Works::guard);
    }

    // ---- 遮蔽物と飾り ----
    private static void rock(Pen p) { double q = 1.5 + p.rnd(1, 1, 1, 15) / 10.0; for (int x = -1; x < 6; x++) for (int z = -1; z < 6; z++) for (int y = 0; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.4 + y * y * 0.9) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, ROCK); }

    private static void ruin(Pen p) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 7; z++) { boolean e = x == 0 || x == 7 || z == 0 || z == 6; if (!e || x == 3 && z == 0 || x == 4 && z == 6) continue; for (int y = 1; y <= 1 + p.rnd(x / 2, 1, z / 2, 3); y++) p.mix(x, y, z, OCHRE); }
        column(p, 2, 3, 3 + p.rnd(1, 1, 1, 4));
    }

    private static void tree(Pen p) { Props.round(p, "jungle_log", p.rnd(1, 1, 1, 2) == 0 ? "azalea_leaves" : "flowering_azalea_leaves", 3, 2.6); }

    private void dress() {
        for (int[] road : new int[][]{SPINE, WEST, EAST}) {
            along(11, 7, true, (x, z, r) -> { if (green(x, z) && rnd.nextInt(3) > 0) prop(x, z, 1, 1, r, Props::palm); }, road);
            along(17, 10, true, (x, z, r) -> { switch (rnd.nextInt(7)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, r + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.bags(p, 6)); case 3 -> prop(x, z, 7, 2, r + 1 & 3, Oasis::drums); case 4 -> prop(x, z, 3, 6, r + 1 & 3, p -> Props.car(p, true)); case 5 -> prop(x, z, 9, 1, r + 1 & 3, p -> wall(p, 9)); default -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.hesco(p, 6, 2)); } }, road);
        }
        for (int gz = -312; gz <= 312; gz += 13) for (int gx = -312; gx <= 312; gx += 13) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), k = rnd.nextInt(12), rot = rnd.nextInt(4);
            if (Math.abs(z) > 252 && Math.abs(x) < 108) continue;
            boolean g = green(x, z);
            boolean ok = switch (k) {
                case 0 -> prop(x, z, 8, 7, rot, Oasis::ruin);
                case 1 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 2 -> prop(x, z, 9, 1, rot, p -> wall(p, 9));
                case 3 -> prop(x, z, 7, 2, rot, Oasis::drums);
                case 4 -> prop(x, z, 6, 2, rot, p -> Props.hesco(p, 6, 2));
                default -> false;
            };
            if (ok) continue;
            if (g) { prop(x, z, 1, 1, 0, Props::palm); prop(x + 4, z + 3, 1, 1, 0, p -> { if (p.rnd(2, 1, 1, 3) == 0) tree(p); else Props.palm(p); }); }
            else if (k < 9) prop(x, z, 5, 5, rot, Oasis::rock);
            else if (k < 11) prop(x, z, 1, 1, 0, Oasis::tree);
        }
        for (int k = 0; k < 90; k++) { double g = rnd.nextDouble(Math.PI * 2), r = rnd.nextDouble(52, 68); prop((int) (Math.cos(g) * r), (int) (Math.sin(g) * r), 1, 1, 0, Props::palm); }
        for (int k = 0; k < 40; k++) crater(rnd.nextInt(-260, 260), rnd.nextInt(-240, 240), rnd.nextInt(2, 4), Pal.mix("coarse_dirt*2", "packed_mud", "sand"));
        scatter(20, -280, -240, 280, 240, 3, 3, Props::hedgehog); scatter(10, -260, -240, 260, 240, 5, 8, Props::tank);
    }
}
