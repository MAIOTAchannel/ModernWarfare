package work.maiotanet.modernwarfare.maps;

/** 大きなダムの渓谷。堤の上を車両が渡り、北は貯水湖と島を結ぶつり橋、南は発電所と段々畑。西と東の台地に村と鉄塔の尾根 */
final class Dam extends Plan {
    private static final Pave ROADWAY = new Pave(Pal.mix("cyan_terracotta*4", "gray_concrete*3", "andesite"), Pal.mix("gravel*2", "coarse_dirt"), 1, Pal.of("white_concrete"));
    private static final Pave CREST = new Pave(Pal.mix("gray_concrete*5", "cyan_terracotta*2"), Pal.mix("light_gray_concrete*3", "smooth_stone"), 2, Pal.of("yellow_concrete"));
    private static final Pave LANE = new Pave(Pal.mix("packed_mud*3", "gravel*2", "coarse_dirt"), Pal.mix("coarse_dirt", "grass_block*3"), 1, (short) 0);
    private static final short[] CONC = Pal.mix("light_gray_concrete*7", "smooth_stone*2", "andesite", "stone"), STONE = Pal.mix("stone*3", "andesite*2", "mossy_cobblestone", "tuff"),
            WALL = Pal.mix("cobblestone*3", "mossy_cobblestone*2", "stone_bricks"), YARD = Pal.mix("gravel*3", "andesite", "stone"), PLAZA = Pal.mix("stone_bricks*3", "cobblestone*2", "andesite");
    private static final short BARS = Pal.of("iron_bars"), CHAIN = Pal.of("iron_chain"), PLANK = Pal.of("spruce_planks"), LOG = Pal.of("stripped_spruce_log"), LAMP = Pal.of("sea_lantern");
    /** 台地と堤の高さ、貯水湖の水面、堤の半分の厚み */
    private static final int TOP = 88, LAKE = 84, HALF = 12;

    private static final House.Style FARM = new House.Style(Pal.mix("white_terracotta*4", "mushroom_stem", "birch_planks"), Pal.mix("cobblestone*3", "mossy_cobblestone", "stone_bricks"), Pal.mix("dark_oak_log"),
            Pal.mix("spruce_planks*3", "oak_planks"), Pal.mix("dark_oak_planks"), "spruce", Pal.of("glass_pane"), 2, 4, 50, false, 0, true, "cottage"),
            LODGE = new House.Style(Pal.mix("spruce_planks*4", "stripped_spruce_wood"), Pal.mix("stone_bricks*2", "cobblestone"), Pal.mix("spruce_log"),
                    Pal.mix("oak_planks"), Pal.mix("deepslate_tiles"), "deepslate_tile", Pal.of("glass_pane"), 2, 4, 50, false, 0, true, "cottage");

    static MapDef def() {
        java.util.List<MapDef.Flag> f = java.util.List.of(Maps.flag("A", "段々畑の村", -150, 140, 24), Maps.flag("B", "湖畔の船着場", -150, -140, 22), Maps.flag("C", "大堤の上", 0, 0, 18),
                Maps.flag("D", "鉄塔の尾根", 150, -140, 22), Maps.flag("E", "石切り場", 150, 140, 24),
                Maps.flag("F", "湖の中の島", 0, -190, 22), Maps.flag("G", "開閉所", 0, 190, 22));
        return Maps.def("dam", "大堤の渓谷", "谷をせき止めた巨大な堤を中心に、貯水湖のつり橋、下流の発電所、段々畑の村と鉄塔の尾根。堤の上と谷底の高低差を争う", f, Maps.Edge.WEST, Maps.Edge.EAST,
                new MapDef.Base(-92, 0, 90, 7), new MapDef.Base(-184, 46, -90, 7), new MapDef.Base(92, 0, 90, 7), new MapDef.Base(184, -46, -90, 7),
                "西の台地", "堤と渓谷", "東の台地", 2500, false, "WATER_BUCKET");
    }

    Dam(MapDef d) { super(d, 62, "stone", 81004); }

    // ---- 地形 ----
    private static double river(int z) { return -34 + 7 * Math.sin(z / 47.0); }
    /** 貯水湖の半幅。北へ行くほど狭まる */
    private static double lake(int z) { return 128 - Math.max(0, -z - 212) * 3.0; }

    @Override public double land(int x, int z) {
        double ax = Math.abs(x), az = Math.abs(z), rough = fbm(x, z, 46, 3, 14);
        double h = TOP + ease((ax - 200) / 60) * ease((az - 30) / 60) * 2.5 * rough;
        // 台地の上の尾根と、外側の山
        h += 13 * Math.min(1, 1.3 * bump(ax, az, 214, 98, 30, 66)) * (0.85 + 0.3 * rough);
        h += ease((ax - 326) / 60) * (18 + 40 * ridge(x, z, 110, 4, 17)) + ease((az - 318) / 60) * (14 + 34 * ridge(x, z, 90, 4, 19));
        if (ax >= 148) return h;
        if (z > HALF) {                                              // 下流の谷。両岸は段々
            double v = 66 + 22 * Math.clamp((ax - 58) / 84, 0, 1);
            if (Math.floorMod(z, 26) >= 5) v = 66 + 2 * Math.floor((v - 66) / 2);
            if (ax >= 142) v = TOP;
            v = Math.min(v, h);
            v += (h - v) * ease((az - 292) / 40);                      // 谷の端は外の山へつなぐ
            double dr = Math.abs(x - river(z));
            if (dr < 14) v = Math.min(v, 59 + Math.max(0, dr - 6) * 1.6);
            return Math.max(v, TOP - (z - HALF) * 1.5);               // 堤の下流面
        }
        if (z >= -HALF) return TOP;
        double w = lake(z), v = 66 + 22 * ease((ax - (w - 24)) / 40);
        if (z < -236) v = Math.max(v, 66 + 22 * ease((-236 - z) / 22.0));
        double isle = Math.hypot(x, z + 190) + 2.5 * noise(x / 9.0, z / 9.0, 23);
        v = Math.max(v, TOP - Math.max(0, isle - 35) * 2.2);
        v = Math.min(v, Math.max(h, TOP));
        return v + (h - v) * ease((az - 292) / 40);
    }

    private static boolean damAt(int x, int z, int h) { return Math.abs(x) < 142 && (Math.abs(z) <= HALF || z > HALF && z < 30 && Math.abs(h - (TOP - (z - HALF) * 1.5)) < 1); }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        s.sub = Pal.of("dirt");
        if (damAt(x, z, h)) { s.top = s.sub = Pal.pick(CONC, x, h, z); return; }
        if (h < sea || Math.abs(x) < 150 && z < -HALF && h < LAKE + 1) { s.top = Pal.of(r < 50 ? "gravel" : r < 75 ? "clay" : "sand"); s.sub = Pal.of("stone"); return; }
        if (slope > 2) { s.top = s.sub = Pal.pick(STONE, x, h, z); return; }
        double n = noise(x / 16.0, z / 16.0, 31);
        s.top = Pal.of(n > 0.62 ? "coarse_dirt" : n < -0.66 ? "moss_block" : h > 112 ? "stone" : "grass_block");
        if (s.top == Pal.of("grass_block")) {
            if (r < 24) s.deco = Pal.of("short_grass"); else if (r < 30) s.deco = Pal.of("fern"); else if (r < 33) s.deco = Pal.of("oxeye_daisy"); else if (r < 35) s.deco = Pal.of("poppy"); else if (r < 38) s.deco = Pal.of("wildflowers");
        }
    }

    // ---- 組み立て ----
    @Override public void build() {
        prepare(TOP, TOP, TOP, TOP, Double.NaN, TOP, TOP, TOP, 66);
        for (int z = -80; z <= 60; z++) for (int x = -141; x <= 141; x++) hf[i(x, z)] = (float) land(x, z);   // 出撃地点の整地を堤の面に残さない
        water();
        bridgeDeck(-138, -30);
        bridgeDeck(30, 138);
        roads();
        reserve();
        body();
        for (int s : new int[]{-1, 1}) suspension(s);
        footbridge(96);
        power();
        switchyard();
        island();
        harbor();
        ridgeLine();
        quarry();
        villages();
        fields();
        cover();
    }

    private void water() {
        for (int z = -275; z < -HALF; z++) for (int x = -150; x <= 150; x++) if (hf[i(x, z)] < LAKE) pool[i(x, z)] = LAKE;
    }

    private void bridgeDeck(int x1, int x2) {
        for (int z = -194; z <= -186; z++) for (int x = x1; x <= x2; x++) {
            if (hf[i(x, z)] > TOP - 0.5) continue;
            walkAt(x, z, TOP);
            occ[i(x, z)] |= ROAD;
        }
    }

    private void roads() {
        way(CREST, 9, 5, 6, -270, 0, 270, 0);
        for (int s : new int[]{-1, 1}) {
            way(ROADWAY, 7, 7, 8, s * 270, -190, s * 190, -190, s * 139, -190);
            way(ROADWAY, 7, 7, 8, s * 186, -275, s * 190, -190, s * 184, -90, s * 186, 0, s * 184, 100, s * 190, 190, s * 186, 275);
            way(ROADWAY, 7, 6, 8, s * 258, -250, s * 264, -100, s * 258, 0, s * 264, 100, s * 258, 250);
            way(ROADWAY, 7, 7, 10, s * 188, 190, s * 148, 190, s * 100, 196, s * 62, 190, s * 24, 190);   // 谷へ下る道
            way(LANE, 5, 5, 8, s * 186, 92, s * 134, 94, s * 143, 96);
            way(LANE, 5, 5, 8, s * 186, -92, s * 146, -92);
        }
        way(ROADWAY, 7, 5, 8, -24, 190, 0, 192, 24, 190);
        way(ROADWAY, 7, 5, 8, 24, 190, 30, 140, 22, 96, 24, 66);
        way(ROADWAY, 7, 5, 8, 24, 190, 26, 240, 20, 280);
        way(ROADWAY, 7, 7, 10, -186, 275, -140, 280, -60, 284, 0, 282, 60, 284, 140, 280, 186, 275);
        way(ROADWAY, 7, 7, 10, -186, -275, -100, -280, 0, -278, 100, -280, 186, -275);
        way(LANE, 5, 5, 8, -26, -190, 0, -190, 26, -190);
    }

    private interface Column { void at(Canvas c, int x, int z); }
    private void area(int x1, int z1, int x2, int z2, Column f) {
        piece(x1, z1, x2, z2, c -> {
            for (int z = Math.max(z1, c.z0); z <= Math.min(z2, c.z0 + Canvas.W - 1); z++)
                for (int x = Math.max(x1, c.x0); x <= Math.min(x2, c.x0 + Canvas.W - 1); x++) f.at(c, x, z);
        });
    }

    /** 堤体。コンクリートで芯まで固め、堤の上に胸壁と街灯、下流面に控え壁と階段 */
    private void body() {
        area(-141, -HALF, 141, 32, (c, x, z) -> {
            int h = y(x, z);
            if (!damAt(x, z, h)) return;
            for (int y = 58; y <= h; y++) c.set(x, y, z, Pal.pick(CONC, x, y, z));
            if (z > HALF && Math.floorMod(x, 18) == 0 && h > 67) { c.set(x, h + 1, z, Pal.pick(CONC, x, h, z)); c.set(x, h + 2, z, Pal.pick(CONC, x, h, z)); }
            if (Math.abs(z) == HALF && Math.abs(x) < 136 && Math.floorMod(x, 34) > 3) {
                c.set(x, TOP + 1, z, Pal.of("stone_brick_wall"));
                if (Math.floorMod(x, 17) == 8) { c.set(x, TOP + 1, z, Pal.of("light_gray_concrete")); for (int y = TOP + 2; y <= TOP + 5; y++) c.set(x, y, z, BARS); c.set(x, TOP + 6, z, LAMP); }
            }
        });
        // 下流面の階段。堤の上から谷底へ
        for (int x : new int[]{-108, -62, 62, 108}) area(x - 2, HALF + 1, x + 2, HALF + 30, (c, a, z) -> {
            int y = TOP - (z - HALF);
            double v = 66 + 22 * Math.clamp((Math.abs(a) - 58) / 84.0, 0, 1);
            if (y <= v - 1) return;
            if (Math.abs(a - x) == 2) { for (int q = 58; q <= y + 1; q++) c.set(a, q, z, Pal.pick(CONC, a, q, z)); return; }
            for (int q = 58; q < y; q++) c.set(a, q, z, Pal.pick(CONC, a, q, z));
            c.set(a, y, z, Pal.of("stone_brick_stairs[facing=north]"));
            for (int q = y + 1; q <= y + 4; q++) c.set(a, q, z, Pal.AIR);
            if (z == HALF + 1) c.set(a, TOP + 1, HALF, Pal.AIR);
        });
        // 湖側の取水塔と水門
        for (int x : new int[]{-68, -34, 34, 68}) {
            built.put(new int[]{x - 4, -HALF - 9, x + 4, -HALF - 1, TOP}, "取水塔");
            draw(x - 4, TOP, -HALF - 9, 9, 9, 2, 1, p -> {
                p.fill(0, -30, 0, 8, -1, 8, CONC); p.fill(0, 0, 0, 8, 0, 8, Pal.mix("smooth_stone"));
                p.ring(0, 1, 0, 8, 5, 8, CONC); p.air(1, 1, 1, 7, 5, 7); p.fill(0, 6, 0, 8, 6, 8, Pal.mix("deepslate_tiles"));
                p.air(3, 1, 0, 5, 3, 0);
                for (int a : new int[]{2, 3, 5, 6}) { p.air(a, 3, 8, a, 3, 8); p.air(0, 3, a, 0, 3, a); p.air(8, 3, a, 8, 3, a); }
                p.set(4, 5, 4, House.LAMP); p.set(1, 1, 7, Pal.of("barrel[facing=up]"));
            });
            area(x - 2, -HALF, x + 2, -HALF, (c, a, z) -> { for (int y = TOP + 1; y <= TOP + 3; y++) c.set(a, y, z, Pal.AIR); });
        }
        // 放水路の門(飾り)
        for (int x : new int[]{-24, -8, 8, 24}) area(x - 3, HALF + 1, x + 3, HALF + 4, (c, a, z) -> {
            if (Math.abs(a - x) == 3) for (int y = 66; y <= TOP - 2; y++) c.set(a, y, z, Pal.pick(CONC, a, y, z));
            else if (z == HALF + 1) for (int y = TOP - 12; y <= TOP - 5; y++) c.set(a, y, z, Pal.of(y % 3 == 0 ? "gray_concrete" : "waxed_weathered_copper"));
        });
    }

    /** 車両が渡れるつり橋。主塔と垂れ下がる綱 */
    private void suspension(int s) {
        int x1 = s < 0 ? -138 : 30, x2 = s < 0 ? -30 : 138, len = x2 - x1;
        area(x1, -196, x2, -184, (c, x, z) -> {
            int dz = Math.abs(z + 190), t = x - x1;
            if (dz <= 4) {
                c.set(x, TOP, z, t % 5 == 0 ? LOG : PLANK);
                if (dz == 4) c.set(x, TOP - 1, z, Pal.of("dark_oak_planks"));
                for (int y = TOP + 1; y <= TOP + 5; y++) c.set(x, y, z, Pal.AIR);
                if (dz == 4) c.set(x, TOP + 1, z, Pal.of("spruce_fence"));
            }
            if (dz != 5) return;
            double q = 2.0 * t / len - 1;
            int cable = TOP + 2 + (int) Math.round(14 * q * q);
            c.set(x, cable, z, Pal.of("iron_chain[axis=x]"));
            if (t % 6 == 3) for (int y = TOP + 1; y < cable; y++) c.set(x, y, z, BARS);
            c.set(x, TOP, z, Pal.of("dark_oak_planks"));
            if (t <= 1 || t >= len - 1) for (int y = 60; y <= TOP + 18; y++) c.set(x, y, z, y >= TOP + 16 && y % 2 == 0 ? Pal.of("red_terracotta") : Pal.pick(WALL, x, y, z));
        });
        for (int x : new int[]{x1, x2 - 1}) area(x, -195, x + 1, -185, (c, a, z) -> c.set(a, TOP + 16, z, Pal.of("dark_oak_planks")));
    }

    /** 下流の谷を渡る歩行者用のつり橋 */
    private void footbridge(int zc) {
        area(-143, zc - 2, 143, zc + 2, (c, x, z) -> {
            int dz = Math.abs(z - zc);
            if (dz <= 1) {
                if (y(x, z) < TOP) c.set(x, TOP, z, Math.floorMod(x, 4) == 0 ? LOG : PLANK);
                for (int v = TOP + 1; v <= TOP + 3; v++) c.set(x, v, z, Pal.AIR);
                return;
            }
            double q = x / 143.0;
            int cable = TOP + 1 + (int) Math.round(13 * q * q);
            c.set(x, cable, z, Pal.of("iron_chain[axis=x]"));
            if (Math.floorMod(x, 5) == 0) for (int v = TOP + 1; v < cable; v++) c.set(x, v, z, BARS);
            if (y(x, z) < TOP) c.set(x, TOP, z, Pal.of("dark_oak_planks"));
            if (Math.abs(x) >= 142) for (int v = TOP; v <= TOP + 15; v++) c.set(x, v, z, Pal.of("dark_oak_log"));
        });
    }

    /** 堤の下の発電所と、堤を下る水圧管 */
    private void power() {
        paint(-18, 32, 58, 72, YARD);
        site("発電所", 24, 46, 54, 22, 0, 0, p -> House.hall(p, 54, 22, 12, Pal.mix("white_concrete*4", "light_gray_concrete"), Pal.mix("stone_bricks"), Pal.mix("waxed_weathered_copper*3", "cyan_terracotta"), false, true));
        for (int x : new int[]{6, 18, 30, 42}) area(x - 2, HALF + 1, x + 2, 36, (c, a, z) -> {
            int y = Math.max(69, TOP - 3 - (int) Math.round((z - HALF) * 1.1));
            for (int v = y - 2; v <= y + 2; v++) if (Math.hypot(a - x, v - y) <= 2.3) c.set(a, v, z, Pal.of(z % 7 == 0 ? "gray_concrete" : "waxed_exposed_copper"));
            if (z % 7 == 0 && a == x) for (int v = 66; v < y - 2; v++) c.set(a, v, z, Pal.pick(CONC, a, v, z));
        });
        site("中央制御棟", 2, 76, 22, 14, 0, 1, p -> House.draw(p, 22, 14, 3, Styles.PLANT, 0));
        site("作業場", 46, 82, 16, 22, 3, 1, p -> House.hall(p, 16, 22, 8, Pal.mix("light_gray_concrete*3", "andesite"), Pal.mix("stone_bricks"), Pal.mix("gray_concrete"), true, true));
        for (int[] a : new int[][]{{-10, 62}, {38, 66}, {52, 62}, {-14, 92}, {6, 96}}) prop(a[0], a[1], 7, 2, 0, p -> Props.bags(p, 7));
    }

    private void switchyard() {
        paint(-20, 120, 56, 240, YARD);
        for (int x : new int[]{-6, 8, 44}) for (int z = 130; z <= 232; z += 17) if (Math.abs(z - 190) > 14) prop(x, z, 5, 5, 0, p -> {
            p.fill(1, 1, 1, 3, 3, 3, Pal.of("light_gray_terracotta")); for (int k = 0; k < 3; k++) p.fill(k + 1, 4, 2, k + 1, 5, 2, Pal.of("end_rod"));
            p.set(0, 1, 2, Pal.of("iron_block")); p.set(4, 1, 2, Pal.of("iron_block"));
        });
        for (int s : new int[]{-1, 1}) for (int z : new int[]{168, 214}) prop(s * 24 + 4, z, 5, 5, 0, p -> Props.pylon(p, 18));
        site("開閉所の詰所", -12, 207, 14, 11, 0, 1, p -> House.draw(p, 14, 11, 2, Styles.PLANT, 1));
        site("開閉所の詰所", 46, 174, 14, 11, 3, 1, p -> House.draw(p, 14, 11, 2, Styles.BUNKER, 0));
        for (int[] a : new int[][]{{-12, 176, 0}, {14, 204, 2}, {12, 176, 1}, {-14, 194, 1}}) prop(a[0], a[1], 6, 2, a[2], p -> Props.hesco(p, 6, 2));
        mark(-20, 120, 56, 240, PROP);                               // 砂利敷きに木を生やさない
    }

    private void island() {
        site("島の灯台", -18, -204, 9, 9, 0, 0, p -> { Works.guard(p.at(1, 0, 1, 0)); p.set(4, 14, 4, LAMP); });
        site("水門管理所", 17, -207, 16, 11, 2, 0, p -> House.draw(p, 16, 11, 3, LODGE, 0));
        site("舟小屋", -16, -172, 12, 9, 0, 0, p -> House.draw(p, 12, 9, 1, LODGE, 1));
        site("番小屋", 17, -172, 10, 9, 0, 0, p -> House.draw(p, 10, 9, 2, LODGE, 0));
        for (int[] a : new int[][]{{-9, -198, 0}, {9, -182, 1}, {-9, -181, 1}, {8, -201, 0}}) prop(a[0], a[1], 5, 2, a[2], p -> Props.bags(p, 5));
    }

    /** 旗Bの船着場。桟橋と舟、湖畔の町 */
    private void harbor() {
        for (int z : new int[]{-166, -140, -114, -70, -44}) for (int s : new int[]{-1, 1}) {
            area(s < 0 ? -134 : 98, z - 1, s < 0 ? -98 : 134, z + 1, (c, x, a) -> {
                if (y(x, a) >= LAKE + 1) return;
                c.set(x, LAKE + 1, a, PLANK);
                if (Math.floorMod(x, 8) == 0 && a != z) for (int v = 64; v <= LAKE + 2; v++) c.set(x, v, a, LOG);
            });
            draw(s < 0 ? -112 : 106, LAKE, z + 3, 4, 9, 0, 1, p -> { p.fill(0, 0, 1, 3, 0, 8, Pal.of("dark_oak_planks")); p.ring(0, 1, 1, 3, 1, 8, Pal.mix("spruce_slab")); p.fill(1, 1, 0, 2, 1, 1, Pal.of("spruce_planks")); });
        }
        paint(-176, -162, -156, -122, PLAZA);
        for (int[] a : new int[][]{{-168, -168, 2}, {-168, -112, 0}, {-134, -110, 3}}) site("舟屋", a[0], a[1], 16, 12, a[2], 1, p -> House.draw(p, 16, 12, 2, LODGE, 0));
        for (int[] a : new int[][]{{-158, -150}, {-142, -130}, {-160, -128}, {-140, -156}}) prop(a[0], a[1], 3, 3, 0, Props::crates);
    }

    /** 旗Dと尾根の鉄塔 */
    private void ridgeLine() {
        for (int s : new int[]{-1, 1}) for (int z = -258; z <= 258; z += 43) if (Math.abs(z) > 20) prop(s * 214, z, 5, 5, 0, BUILD | CLEAR | PROP, p -> Props.pylon(p, 26));
        paint(132, -166, 172, -114, YARD);
        for (int[] a : new int[][]{{134, -162}, {168, -162}, {134, -118}, {168, -118}}) prop(a[0], a[1], 5, 5, 0, p -> Props.pylon(p, 30));
        site("変電所", 160, -170, 16, 13, 2, 1, p -> House.draw(p, 16, 13, 2, Styles.BUNKER, 0));
        site("通信所", 134, -108, 14, 12, 0, 1, p -> House.draw(p, 14, 12, 3, Styles.PLANT, 1));
        site("電波塔の小屋", 214, -120, 7, 7, 1, 0, Works::radar);
        for (int[] a : new int[][]{{150, -128, 0}, {150, -154, 2}, {137, -141, 1}, {164, -139, 1}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.hesco(p, 7, 2));
    }

    /** 旗Eの石切り場。段に積まれた石と砕石場 */
    private void quarry() {
        paint(122, 112, 176, 170, YARD);
        site("砕石場", 130, 168, 20, 14, 0, 1, p -> House.hall(p, 20, 14, 8, Pal.mix("light_gray_concrete*3", "brown_terracotta"), Pal.mix("cobblestone"), Pal.mix("orange_terracotta"), true, true));
        site("石工の事務所", 168, 116, 14, 11, 2, 1, p -> House.draw(p, 14, 11, 2, LODGE, 0));
        for (int[] a : new int[][]{{134, 122}, {142, 132}, {164, 132}, {132, 146}, {160, 152}, {168, 164}, {146, 156}, {138, 110}, {158, 118}, {170, 148}}) {
            prop(a[0], a[1], 5, 4, rnd.nextInt(4), p -> { p.fill(0, 1, 0, 4, 2, 3, STONE); p.fill(p.rnd(1, 1, 1, 2), 3, 0, 3, 3 + p.rnd(2, 1, 1, 2), 3, STONE); });
        }
        prop(152, 128, 3, 9, 0, p -> Props.truck(p, false)); prop(142, 144, 3, 9, 1, p -> Props.truck(p, true)); prop(158, 143, 5, 5, 3, Props::nest);
    }

    private void home(int x, int z, int rot, House.Style st) {
        int k = hash2(x, z), w = 10 + k % 4, d = 9 + k / 5 % 3;
        site(null, x, z, w, d, rot, 1, p -> House.draw(p, w, d, 1 + k / 31 % 2, st, k / 61 % 7 == 0 ? 2 : 0));
    }

    /** 台地の集落と、谷の段の上の家 */
    private void villages() {
        // 旗Aの村
        paint(-166, 126, -134, 154, PLAZA);
        for (int[] a : new int[][]{{-170, 120, 1}, {-171, 138, 1}, {-171, 156, 1}, {-150, 112, 2}, {-132, 116, 3}, {-150, 168, 0}, {-132, 162, 3}, {-168, 172, 0}, {-160, 106, 2}}) home(a[0], a[1], a[2], FARM);
        prop(-158, 148, 5, 5, 0, p -> { p.ring(0, 1, 0, 4, 1, 4, Pal.mix("cobblestone")); for (int e : new int[]{0, 4}) p.fill(e, 1, 2, e, 3, 2, Pal.of("spruce_fence")); p.fill(0, 4, 1, 4, 4, 3, Pal.of("spruce_slab")); });
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) {
            for (int z = 26; z <= 250; z += 19) {
                home(s * 201, t * z, s > 0 ? 3 : 1, z % 2 == 0 ? FARM : LODGE);
                home(s * 171, t * z, s > 0 ? 1 : 3, FARM);
                home(s * 244, t * (z + 7), s > 0 ? 1 : 3, LODGE);
                home(s * 280, t * Math.max(z, 108), s > 0 ? 3 : 1, LODGE);
            }
            for (int x : new int[]{154, 222}) for (int z : new int[]{212, 232, 256}) home(s * x, t * z, t > 0 ? 0 : 2, FARM);
            for (int x = 134; x <= 236; x += 20) home(s * x, t * 302, t > 0 ? 0 : 2, LODGE);
        }
        // 下流の谷の家。段の上に点々と
        for (int z : new int[]{74, 124, 150, 176, 214, 240}) for (int x : new int[]{-126, -102, -78, -56, 74, 96, 122}) if (hash2(x, z) % 5 != 0) home(x + hash2(z, x) % 7 - 3, z, x < 0 ? 3 : 1, FARM);
    }

    private void fields() {
        for (int s : new int[]{-1, 1}) {
            for (int z = 40; z <= 270; z += 26) {
                field(s < 0 ? -138 : 62, z + 6, s < 0 ? -62 : 138, z + 24, Math.floorMod(z / 26 + s, 5));
            }
            field(s < 0 ? -242 : 204, 30, s < 0 ? -204 : 242, 76, 0);
        }
    }

    private static void rock(Pen p) { double q = 1.6 + p.rnd(1, 1, 1, 14) / 10.0; for (int x = -1; x < 6; x++) for (int z = -1; z < 6; z++) for (int y = 0; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.4 + y * y * 0.9) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, STONE); }

    private void cover() {
        // 堤の上
        for (int x = -128; x <= 128; x += 16) {
            if (Math.abs(x) < 14 || Math.abs(Math.abs(x) - 92) < 11) continue;
            int z = Math.floorMod(x / 16, 2) == 0 ? 8 : -8;
            if (hash2(x, z) % 2 == 0) prop(x, z, 6, 2, 0, BUILD | CLEAR | PROP, p -> Props.bags(p, 6)); else prop(x, z, 3, 3, 0, BUILD | CLEAR | PROP, Props::crates);
        }
        for (int x : new int[]{-60, -26, 40, 74}) prop(x, x % 4 == 0 ? 3 : -3, 6, 3, 0, BUILD | CLEAR | PROP, p -> { p.fill(0, 1, 0, 5, 1, 2, Pal.of("gray_concrete")); p.fill(0, 2, 0, 5, 2, 2, Pal.of("green_terracotta")); p.fill(1, 3, 0, 2, 3, 2, Pal.of("gray_stained_glass")); });
        for (int s : new int[]{-1, 1}) for (int x = 48; x <= 120; x += 24) prop(s * x, -190 + (x % 48 == 0 ? 2 : -2), 3, 2, 0, BUILD | CLEAR | PROP, p -> p.fill(0, 1, 0, 2, 2, 0, Props.BAG));
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (b != def.blue() && b != def.red() && b.z() != 0)
            for (int q : new int[]{-1, 1}) prop(b.x(), b.z() + q * 11, 8, 2, 0, p -> Props.hesco(p, 8, 3));
        for (int gz = -312; gz <= 312; gz += 13) for (int gx = -312; gx <= 312; gx += 13) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), rot = rnd.nextInt(4), k = rnd.nextInt(10);
            if (Math.abs(z) <= HALF + 3 && Math.abs(x) < 150) continue;
            double n = noise(x / 54.0, z / 54.0, 77);
            switch (k) {
                case 0 -> prop(x, z, 5, 5, rot, Dam::rock);
                case 1 -> prop(x, z, 10, 1, rot, p -> { for (int a = 0; a < 10; a++) p.fill(a, 1, 0, a, 1 + p.rnd(a / 3, 1, 1, 2), 0, WALL); });
                case 2 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 3 -> prop(x, z, 3, 2, rot, Props::hay);
                default -> { if (n > 0.05 || Math.abs(x) > 270 || Math.abs(z) > 290) prop(x, z, 1, 1, 0, p -> Props.round(p, k % 2 == 0 ? "spruce_log" : "oak_log", k % 2 == 0 ? "spruce_leaves" : "oak_leaves", 3 + p.rnd(1, 1, 1, 3), 2.7)); }
            }
        }
        for (int k = 0; k < 500; k++) { int x = rnd.nextInt(-398, 398), z = rnd.nextInt(-398, 398); if (Math.abs(x) > 318 || Math.abs(z) > 318) prop(x, z, 1, 1, 0, Props::cypress); }
    }
}
