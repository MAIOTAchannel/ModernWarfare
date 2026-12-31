package work.maiotanet.modernwarfare.maps;

/** 東の平原。畑と防風林の間に、村・駅・団地・製鉄所跡・塹壕の丘・集団農場・穀物倉庫。東寄りを川、西寄りを涸れ谷が南北に、南寄りを鉄道が東西に通る */
final class Steppe extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("cyan_terracotta*5", "gray_concrete*3", "deepslate_tiles"), Pal.mix("gravel*3", "coarse_dirt*2", "andesite"), 1, Pal.of("white_concrete"));
    private static final Pave LANE = new Pave(Pal.mix("packed_mud*3", "coarse_dirt*3", "gravel"), Pal.mix("coarse_dirt", "grass_block*2"), 1, (short) 0);
    private static final Pave YARD = new Pave(Pal.mix("light_gray_concrete*3", "smooth_stone*3", "andesite*2"), Pal.mix("andesite", "gravel"), 1, (short) 0);
    private static final short[] MUD = Pal.mix("packed_mud*2", "coarse_dirt*2", "mud"), BANK = Pal.mix("coarse_dirt*3", "dirt*2", "rooted_dirt"), DARKSOIL = Pal.mix("dirt*2", "coarse_dirt*2", "gravel");
    private static final short[] RED = Pal.mix("red_terracotta*4", "brown_terracotta"), ST = Pal.mix("cobblestone*3", "stone"), DARKWOOD = Pal.mix("dark_oak_planks"), BARN = Pal.mix("spruce_planks*4", "dark_oak_planks"),
            PALE = Pal.mix("light_gray_concrete*4", "light_gray_terracotta"), GRAY = Pal.mix("gray_concrete*6", "brown_terracotta"), RUSTWALL = Pal.mix("light_gray_terracotta*7", "brown_terracotta"), BRICKS = Pal.mix("bricks*4", "granite");
    private static final String[][] COTTAGE = {{"white_terracotta", "bricks"}, {"yellow_terracotta", "dark_oak_planks"}, {"light_blue_terracotta", "deepslate_tiles"}, {"birch_planks", "bricks"}, {"lime_terracotta", "spruce_planks"}};
    /** 線路の中心と、鉄道が通る帯の高さ */
    private static final int RAIL1 = 152, RAIL2 = 157;
    private static final double BED = 66;
    /** 古墳のような塚: x, z, 半径, 高さ */
    private static final int[][] MOUND = {{-196, 28, 20, 5}, {196, 28, 20, 5}, {-196, -28, 18, 4}, {196, -28, 18, 4}, {-100, -218, 20, 5}, {150, -208, 20, 5}, {-112, 222, 20, 5}, {152, 210, 18, 5}, {30, -118, 18, 5}, {28, 118, 18, 4},
            {-282, -206, 26, 7}, {282, -206, 26, 7}, {-282, 214, 26, 7}, {282, 214, 26, 7}, {-40, -292, 22, 6}, {112, 296, 20, 6}};
    private int house;

    /** 地図の定義。旗は A〜G の順 */
    static MapDef def() {
        java.util.List<MapDef.Flag> f = java.util.List.of(Maps.flag("A", "ひまわり村", -150, -140, 22), Maps.flag("B", "鉄道駅", -150, 140, 22), Maps.flag("C", "団地", 0, 0, 24),
                Maps.flag("D", "製鉄所跡", 150, 140, 22), Maps.flag("E", "塹壕の丘", 150, -140, 22),
                Maps.flag("F", "北の集団農場", 0, -190, 22), Maps.flag("G", "穀物倉庫", 0, 190, 22));
        return Maps.def("steppe", "黒土の平原", "麦とひまわりの畑、塹壕、団地、鉄道駅、製鉄所跡。見通しが良く車両戦が中心", f, Maps.Edge.WEST, Maps.Edge.EAST,
                new MapDef.Base(-100, -4, 90, 7), new MapDef.Base(-100, -4, -90, 7), new MapDef.Base(104, -4, 90, 7), new MapDef.Base(104, -4, -90, 7),
                "平原の入口", "団地と南北の農地", "川向こうの工業地帯", 1500, false, "HAY_BLOCK");
    }

    Steppe(MapDef d) { super(d, 60, "stone", 71001); }

    private static double river(double z) { return 74 + 7 * Math.sin(z / 60); }
    private static double balka(double z) { return -river(z); }

    @Override public double land(int x, int z) {
        double h = 66.6 + fbm(x, z, 105, 2, 11) * 3.6 + fbm(x, z, 34, 2, 15) * 1.8;
        double out = Math.max(Math.abs(x), Math.abs(z)), dr = Math.abs(x - river(z)), db = Math.abs(x - balka(z)), rail = Math.abs(z - (RAIL1 + RAIL2) / 2.0);
        if (out > 325) h += ease((out - 325) / 120) * (6 + 16 * ridge(x, z, 190, 3, 19)) * ease((dr - 14) / 70) * ease((rail - 9) / 50);
        for (int[] m : MOUND) h += m[3] * bump(x, z, m[0], m[1], m[2], m[2]);
        h += 6.5 * bump(x, z, 150, -140, 62, 50);
        if (db < 17) h = Math.max(62.2, h - 4.4 * (1 - ease((db - 3) / 14)));       // 涸れ谷。歩兵が身を隠して南北へ動ける
        if (rail < 26) h = BED + (h - BED) * ease((rail - 7) / 19);
        if (dr < 23) {
            double ford = 0;
            for (int f : new int[]{-118, -30, 40, 206}) ford = Math.max(ford, 1 - ease((Math.abs(z - f) - 4) / 7.0));
            double bed = 55.5 + 5.1 * ford;
            h = bed + (h - bed) * ease((dr - 5) / 18);
        }
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        double n = noise(x / 14.0, z / 14.0, 31);
        int r = Pal.hash(x, 9, z) % 100;
        s.sub = Pal.of("dirt");
        if (h < sea) { s.top = Pal.of(n > 0 ? "gravel" : "sand"); return; }
        if (h <= sea + 1) { s.top = Pal.of(r < 40 ? "mud" : r < 70 ? "coarse_dirt" : "grass_block"); if (r > 70) s.deco = Pal.of("tall_grass[half=lower]"); return; }
        s.top = Pal.of(slope > 1 ? "coarse_dirt" : n > 0.55 && r < 55 ? "coarse_dirt" : "grass_block");
        if (r < 26) s.deco = Pal.of("short_grass"); else if (r < 32) s.deco = Pal.of("tall_grass[half=lower]"); else if (r < 36) s.deco = Pal.of(n > 0 ? "poppy" : "cornflower"); else if (r < 38) s.deco = Pal.of("bush");
        if (s.top != Pal.of("grass_block")) s.deco = r < 12 ? Pal.of("short_dry_grass") : 0;
    }

    private static final int[] CENTER = {-266, 0, -200, 0, -140, 12, -60, 14, 60, 14, 140, 12, 200, 0, 266, 0},
            NORTH = {-266, -40, -226, -60, -204, -116, -180, -152, -120, -152, -86, -164, -76, -192, -58, -204, 32, -204, 64, -180, 116, -164, 180, -166, 206, -120, 226, -60, 266, -40},
            SOUTH = {-266, 40, -226, 60, -208, 100, -180, 114, -110, 114, -84, 118, -70, 134, -70, 180, -58, 204, 32, 204, 52, 184, 52, 134, 64, 116, 110, 114, 180, 114, 208, 100, 226, 60, 266, 40};

    @Override public void build() {
        prepare(66, 66, 66, 66, 66, 66, 72, 66, 66);
        flat(-150, 134, 48, 32, 66, 14); flat(150, 138, 50, 36, 66, 14); flat(0, -4, 44, 40, 66, 12); flat(0, 190, 48, 26, 66, 12); flat(0, -190, 48, 26, 66, 12);
        road(MAIN, 7, CENTER); road(MAIN, 7, NORTH); road(MAIN, 7, SOUTH);
        // 旗どうしを南北に結ぶ道
        road(YARD, 7, -36, 14, -36, -30, -46, -100, -30, -140, -22, -165, -22, -204);
        road(YARD, 7, -36, 14, -36, 60, -28, 110, -26, 150, -24, 204);
        for (int m = -1; m <= 1; m += 2) {
            road(LANE, 7, m * 122, m < 0 ? -152 : -164, m * 114, -100, m * 124, -50, m * 140, 12, m * 124, 60, m * 118, 114);
            for (int s = -1; s <= 1; s += 2) {
                road(LANE, 5, m * 120, s * 80, m * 78, s * 66, m * 36, s * 62);                                            // 団地へ入る裏道(東は橋)
                road(LANE, 5, m * 206, s * (s < 0 ? 118 : 102), m * 204, s * 170, m * 182, s * 232, m * 100, s * 264, 0, s * 268);     // 外周
                road(LANE, 5, m * 182, s * 232, m * 250, s * 246, m * 292, s * 200, m * 284, s * 130, m * 240, s * 110, m * 222, s * 72);
            }
        }
        road(LANE, 5, -36, -62, 36, -62); road(LANE, 5, -36, 62, 36, 62);
        road(YARD, 7, 146, 114, 146, 200, 150, 248);
        road(LANE, 5, -196, 114, -196, 176, -160, 182, -110, 182, -70, 176);
        road(LANE, 5, 166, -164, 166, -142, 156, -139);
        road(LANE, 5, 0, -204, 0, -268); road(LANE, 5, 0, 204, 0, 268);
        reserve();
        rails();
        village(); station(); estate(); steel(); hill(); farm(); elevator();
        outposts();
        paths();
        farmland();
        dress();
    }

    // ---- 建物の短い書き方 ----

    private void cottage(int x, int z, int rot, int floors, int damage) {
        String[] c = COTTAGE[house % 5];
        House.Style s = Styles.cottage(c[0], c[1]);
        int w = 11 + house++ % 3;
        site("家", x, z, w, 11, rot, 2, p -> House.draw(p, w, 11, floors, s, damage));
    }
    private void block(String n, int x, int z, int w, int d, int rot, int floors, House.Style s, int damage) { site(n, x, z, w, d, rot, 1, p -> House.draw(p, w, d, floors, s, damage)); }
    private void hall(String n, int x, int z, int w, int d, int rot, int hh, short[] wall, short[] roof, boolean broken) { site(n, x, z, w, d, rot, 1, p -> House.hall(p, w, d, hh, wall, ST, roof, broken, !broken)); }
    private void bags(int x, int z, int n, int rot) { prop(x, z, n, 2, rot, p -> Props.bags(p, n)); }
    private void box(int x, int z, int rot, boolean open) { prop(x, z, 3, 7, rot, p -> Props.container(p, 0, open)); }
    private void fence(int x, int z, int n, int rot) { prop(x, z, n, 1, rot, p -> { for (int k = 0; k < n; k++) if (p.rnd(k, 1, 1, 9) > 0) { p.fill(k, 1, 0, k, k % 4 == 0 ? 2 : 1, 0, Pal.mix("cobblestone*3", "stone_bricks", "mossy_cobblestone")); if (k % 4 != 0) p.set(k, 2, 0, Pal.of("cobblestone_slab")); } }); }
    private void hedge(int x, int z, int n, int rot) { prop(x, z, n, 1, rot, p -> { for (int k = 0; k < n; k++) p.fill(k, 1, 0, k, 2 + (p.rnd(k, 1, 1, 3) == 0 ? 1 : 0), 0, Pal.of(p.rnd(k, 2, 1, 3) == 0 ? "birch_leaves" : "oak_leaves")); }); }
    private void rock(int x, int z) { prop(x, z, 4, 4, 0, p -> { for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) { int v = 3 - (int) Math.round(Math.hypot(a - 1.4, b - 1.6) * 1.1 + p.rnd(a, 1, b, 2) * 0.5); if (v > 0) p.fill(a, 1, b, a, v, b, Pal.mix("stone*3", "andesite*2", "mossy_cobblestone")); } }); }
    private void logs(int x, int z, int rot) { prop(x, z, 5, 2, rot, p -> { p.fill(0, 1, 0, 4, 1, 1, Pal.of("stripped_oak_log[axis=x]")); p.fill(0, 2, 0, 4, 2, 0, Pal.of("oak_log[axis=x]")); }); }
    private void heap(int x, int z) { prop(x, z, 9, 9, 0, p -> { for (int a = 0; a < 9; a++) for (int b = 0; b < 9; b++) { int v = 5 - (int) Math.hypot(a - 4, b - 4); for (int y = 1; y <= v; y++) p.mix(a, y, b, Pal.mix("coal_block", "black_terracotta", "gravel*2", "deepslate_tiles")); } }); }
    private void tractor(int x, int z, int rot) { prop(x, z, 3, 5, rot, p -> { short k = Pal.of("black_concrete"), r = Pal.of("red_concrete"); p.fill(1, 1, 0, 1, 2, 2, r); p.fill(0, 1, 3, 2, 2, 4, k); p.fill(1, 2, 3, 1, 2, 4, r); p.fill(1, 3, 3, 1, 3, 4, Pal.of("light_gray_stained_glass")); p.fill(1, 4, 3, 1, 4, 4, Pal.of("smooth_stone_slab")); p.set(0, 1, 0, k); p.set(2, 1, 0, k); }); }

    /** 歩兵が次に駆け込む遮蔽を一つ置く。rot は道に沿う向き */
    private void cover(int x, int z, int rot) {
        switch (rnd.nextInt(9)) {
            case 0, 1 -> fence(x, z, 7, rot); case 2 -> bags(x, z, 6, rot); case 3, 4 -> hedge(x, z, 7, rot); case 5 -> rock(x, z); case 6 -> logs(x, z, rot);
            case 7 -> prop(x, z, 3, 2, rot, Props::hay); default -> prop(x, z, 3, 3, 0, Props::crates);
        }
    }

    /** 塹壕を掘る。川や谷底のように掘ると水が出る所は避ける */
    private void dig(int... pts) {
        java.util.List<Integer> l = new java.util.ArrayList<>();
        java.util.List<double[]> c = curve(pts);
        for (int k = 0; k < c.size(); k++) {
            int x = (int) Math.round(c.get(k)[0]), z = (int) Math.round(c.get(k)[1]);
            boolean ok = y(x, z) >= sea + 4 && free(x - 1, z - 1, x + 1, z + 1, ROAD | BUILD | CLEAR);
            if (ok && k % 4 == 0) { l.add(x); l.add(z); }
            if (!ok || k == c.size() - 1) { if (l.size() >= 6) trench(MUD, BANK, l.stream().mapToInt(q -> q).toArray()); l.clear(); }
        }
    }

    /** 土手。高さ 2〜3 で両側から登れ、戦車の射線も切る */
    private void berm(int x1, int z1, int x2, int z2) {
        double len = Math.hypot(x2 - x1, z2 - z1);
        for (int z = Math.min(z1, z2) - 4; z <= Math.max(z1, z2) + 4; z++) for (int x = Math.min(x1, x2) - 4; x <= Math.max(x1, x2) + 4; x++) {
            if (!in(x, z) || (occ[i(x, z)] & (ROAD | BUILD | CLEAR | PROP)) != 0) continue;
            double t = Math.clamp(((x - x1) * (x2 - x1) + (z - z1) * (z2 - z1)) / (len * len), 0, 1), d = Math.hypot(x - x1 - t * (x2 - x1), z - z1 - t * (z2 - z1));
            if (d < 4) { hf[i(x, z)] += (float) Math.min(2.6, 3.6 - d * 0.9); if (d < 2.5) paint(x, z, Pal.mix("grass_block*3", "coarse_dirt")); occ[i(x, z)] |= PROP; }
        }
    }

    // ---- 鉄道 ----

    private void rails() {
        short rail = Pal.of("rail[shape=east_west]"), sleeper = Pal.of("spruce_planks");
        Pave bed = new Pave(Pal.mix("gravel*4", "andesite", "cobblestone"), Pal.mix("gravel", "coarse_dirt"), 0, (short) 0);
        boolean[] cross = new boolean[N];
        for (int x = -R; x < R; x++) for (int z = RAIL1 - 2; z <= RAIL2 + 2; z++) cross[x + R] |= (occ[i(x, z)] & ROAD) != 0;
        int e = R - 2;
        for (int z : new int[]{RAIL1, RAIL2}) way(bed, 3, 3, 4, -e, z, e, z);
        for (int z : new int[]{RAIL1, RAIL2}) for (int x = -e + 1; x < e; x++) {
            int k = i(x, z);
            if (cross[x + R]) continue;
            deco[k] = deck[k] == 0 ? rail : 0;
            if (x % 2 == 0) for (int q = -1; q <= 1; q++) if (deck[k] == 0) top[i(x, z + q)] = sleeper; else deckTop[i(x, z + q)] = sleeper;
        }
        int[][] w = {{-180, 0, 0}, {-164, 1, 1}, {-138, 1, 2}, {-126, 1, 2}, {-108, 0, 1}, {-84, 1, 0}, {-240, 0, 2}, {-228, 0, 2}, {-268, 1, 1}, {-8, 0, 1}, {4, 0, 0}, {18, 1, 2}, {34, 1, 1},
                {108, 0, 2}, {120, 0, 1}, {164, 1, 0}, {178, 1, 1}, {188, 0, 2}, {232, 1, 2}, {244, 1, 0}, {270, 0, 1}};
        for (int[] q : w) if (!cross[q[0] + R - 6] && !cross[q[0] + R + 6]) prop(q[0], q[1] == 0 ? RAIL1 : RAIL2, 4, 11, 1, BUILD | CLEAR | PROP, p -> Props.wagon(p, q[2]));
        for (int x = -456; x < 460; x += 24) prop(x, RAIL2 + 4, 1, 1, 0, Props::pole);
    }

    // ---- 旗 ----

    private void village() {
        int fx = -150, fz = -140;
        int[][] q = {{16, -24, 2, 2, 0}, {-2, -26, 2, 1, 1}, {-18, -26, 2, 1, 0}, {18, 0, 3, 2, 1}, {0, 21, 0, 1, 0}, {-18, 28, 0, 2, 2}, {21, 16, 3, 1, 0}, {-36, -28, 2, 1, 2}, {-36, -2, 1, 1, 0}, {-34, 14, 1, 1, 1},
                {-2, 40, 0, 2, 1}, {-34, 42, 1, 1, 0}, {50, -4, 3, 2, 0}, {54, 14, 3, 1, 1}, {14, -46, 0, 2, 0}, {-34, -48, 0, 1, 2}, {34, -40, 2, 1, 1}};
        for (int[] a : q) cottage(fx + a[0], fz + a[1], a[2], a[3], a[4]);
        hall("納屋", fx + 18, fz + 38, 17, 24, 0, 7, BARN, DARKWOOD, true);
        block("村の学校", fx - 10, fz - 46, 26, 13, 2, 2, Styles.BRICK, 1);
        site("給水塔", fx - 48, fz - 16, 8, 8, 0, 1, Props::waterTower);
        bags(fx - 6, fz + 7, 6, 0); bags(fx + 6, fz + 6, 6, 0); bags(fx - 9, fz - 4, 6, 3); prop(fx + 7, fz - 6, 5, 5, 1, Props::nest);
        prop(fx + 1, fz + 11, 3, 6, 1, p -> Props.car(p, true)); prop(fx - 11, fz + 10, 3, 2, 0, Props::hay); prop(fx - 17, fz - 6, 5, 8, 1, Props::tank); tractor(fx + 40, fz + 30, 1);
        for (int[] a : new int[][]{{-30, -10, 1}, {-20, 12, 0}, {30, -6, 1}, {8, 30, 1}, {-26, 34, 1}, {36, 8, 0}, {42, -18, 0}}) fence(fx + a[0], fz + a[1], 9, a[2]);
        // 菜園と柵
        for (int[] a : new int[][]{{-48, 0, -43, 10}, {36, -6, 42, 4}, {-12, 24, -7, 34}, {8, 24, 12, 32}, {-48, 24, -42, 36}}) field(fx + a[0], fz + a[1], fx + a[2], fz + a[3], 4);
    }

    private void station() {
        int fx = -150, fz = 140;
        site("駅舎", fx, fz - 12, 34, 12, 0, 1, p -> { House.draw(p, 34, 12, 2, Styles.STATION, 1); p.fill(15, 8, 1, 18, 13, 4, Pal.mix("yellow_terracotta")); p.fill(15, 14, 1, 18, 14, 4, Pal.of("deepslate_tiles")); p.fill(16, 11, 0, 17, 12, 0, Pal.of("white_concrete")); });
        draw(fx - 22, y(fx, fz + 7), fz + 6, 44, 5, 0, 2, p -> Works.platform(p, 44)); mark(fx - 22, fz + 6, fx + 21, fz + 10, PROP);
        for (int z = fz - 5; z <= fz + 5; z++) for (int x = fx - 24; x <= fx + 24; x++) if ((occ[i(x, z)] & (CLEAR | BUILD)) == 0) paint(x, z, Pal.mix("stone_bricks*3", "smooth_stone*3", "andesite", "cracked_stone_bricks"));
        for (int x = -18; x < 22; x += 9) prop(fx + x, fz - 4, 1, 1, 2, Props::lamp);
        bags(fx - 12, fz + 1, 7, 1); bags(fx + 11, fz + 2, 7, 3); prop(fx - 8, fz - 4, 3, 3, 0, Props::crates); prop(fx + 8, fz - 4, 3, 1, 0, Props::bench); prop(fx + 6, fz + 4, 3, 3, 0, Props::crates); prop(fx - 6, fz + 4, 3, 3, 0, Props::crates);
        hall("貨物倉庫", fx - 32, fz - 2, 17, 22, 1, 7, BRICKS, Pal.mix("brown_terracotta*3", "gray_concrete"), true);
        block("貨物事務所", fx + 36, fz - 8, 12, 11, 3, 2, Styles.BRICK, 2);
        block("鉄道宿舎", fx - 14, fz + 30, 18, 12, 0, 3, Styles.BRICK, 1); block("鉄道宿舎", fx + 12, fz + 30, 18, 12, 0, 2, Styles.BRICK, 3); block("鉄道宿舎", fx + 38, fz + 28, 18, 12, 0, 3, Styles.BRICK, 0);
        hall("機関庫", fx - 14, fz + 56, 20, 26, 0, 9, BRICKS, GRAY, false); hall("修理工場", fx + 18, fz + 56, 17, 24, 0, 7, RUSTWALL, GRAY, true);
        block("駅前商店", fx - 22, fz - 38, 18, 11, 2, 2, Styles.shop(1), 1); block("駅前商店", fx + 2, fz - 38, 18, 11, 2, 1, Styles.shop(2), 0); block("駅前食堂", fx + 24, fz - 38, 15, 11, 2, 2, Styles.shop(5), 2);
        cottage(fx - 40, fz - 40, 2, 1, 1); cottage(fx + 2, fz - 56, 2, 2, 0); cottage(fx - 24, fz - 56, 2, 1, 1);
        site("給水塔", fx + 48, fz + 6, 8, 8, 0, 1, Props::waterTower);
        for (int k = 0; k < 5; k++) box(fx - 36 + k * 5, fz + 25, 0, k % 2 == 0);
        for (int k = 0; k < 3; k++) box(fx + 24, fz - 14 + k * 9, 1, k == 1);
        heap(fx - 40, fz + 50); heap(fx + 48, fz + 48); bags(fx - 26, fz + 20, 6, 0); bags(fx + 24, fz + 21, 6, 0);
        prop(fx - 6, fz - 21, 3, 6, 1, p -> Props.car(p, false)); prop(fx + 10, fz - 21, 3, 6, 1, p -> Props.car(p, true));
    }

    private void estate() {
        block("北棟", 2, -26, 34, 12, 2, 5, Styles.PANEL, 1); block("東棟", 30, -6, 30, 12, 3, 5, Styles.PANEL2, 2); block("西棟", -22, -4, 26, 12, 1, 5, Styles.PANEL2, 0); block("南棟", -6, 31, 28, 12, 0, 5, Styles.PANEL, 3);
        block("高層棟", -16, -50, 20, 14, 2, 8, Styles.PANEL, 1); block("高層棟", 20, 50, 20, 14, 0, 7, Styles.PANEL, 2);
        block("東南棟", 26, 31, 26, 12, 0, 4, Styles.PANEL2, 1); block("北東棟", 32, -44, 24, 12, 2, 4, Styles.PANEL2, 3);
        block("西南棟", -56, 34, 26, 12, 1, 5, Styles.PANEL, 1); block("西北棟", -56, -40, 26, 12, 1, 4, Styles.PANEL2, 2);
        block("商店", 10, -49, 18, 11, 2, 1, Styles.PANEL2, 1); block("商店", -10, 50, 18, 11, 0, 1, Styles.shop(4), 1);
        block("変電小屋", 17, 3, 9, 8, 0, 1, Styles.BRICK, 0);
        site("車庫", -52, -6, 9, 26, 1, 1, p -> garages(p, 9, 26));
        for (int z = -16; z <= 8; z++) for (int x = -13; x <= 20; x++) if ((occ[i(x, z)] & (ROAD | CLEAR | BUILD)) == 0) paint(x, z, Pal.mix("grass_block*3", "coarse_dirt*2", "stone_bricks", "gravel"));
        // 中庭: 遊び場・壊れた車・土のう
        prop(-7, -10, 7, 5, 0, p -> { p.fill(0, 1, 0, 0, 3, 0, Pal.of("red_concrete")); p.fill(6, 1, 0, 6, 3, 0, Pal.of("red_concrete")); p.fill(0, 4, 0, 6, 4, 0, Pal.of("yellow_concrete")); p.fill(2, 2, 0, 2, 3, 0, Pal.of("iron_chain")); p.fill(4, 2, 0, 4, 3, 0, Pal.of("iron_chain")); p.fill(1, 1, 4, 5, 1, 4, Pal.of("blue_concrete")); });
        bags(-6, 6, 7, 0); bags(7, -8, 7, 2); prop(8, 1, 5, 5, 3, Props::nest); bags(-8, -3, 6, 3);
        prop(15, -9, 3, 6, 0, p -> Props.car(p, true)); prop(0, -13, 3, 6, 1, p -> Props.car(p, false)); prop(-12, 4, 3, 9, 0, p -> Props.truck(p, true));
        for (int[] a : new int[][]{{-10, -13}, {11, -4}, {-11, 0}, {18, -14}, {4, 7}, {-46, 24}, {40, 20}, {4, 42}, {-46, -22}}) prop(a[0], a[1], 1, 1, 0, p -> Props.round(p, "birch_log", "birch_leaves", 4, 2.6));
        prop(24, 21, 5, 8, 3, Props::tank); prop(-26, 22, 3, 6, 1, p -> Props.car(p, true)); prop(-46, 40, 7, 7, 0, p -> Props.rubble(p, 3)); prop(12, 40, 7, 7, 0, p -> Props.rubble(p, 3)); prop(14, -36, 7, 7, 0, p -> Props.rubble(p, 3));
        for (int[] a : new int[][]{{-44, 6, 1}, {-28, 40, 1}, {44, 10, 1}, {-28, -30, 1}, {2, -38, 0}, {44, -28, 1}}) bags(a[0], a[1], 6, a[2]);
    }

    private static void garages(Pen p, int w, int d) {
        for (int z = 0; z < d; z += 5) { p.fill(0, 1, z, w - 1, 3, z, Pal.mix("bricks*3", "light_gray_terracotta")); }
        p.fill(0, 1, d - 1, w - 1, 3, d - 1, Pal.mix("bricks")); p.fill(w - 1, 1, 0, w - 1, 3, d - 1, Pal.mix("bricks"));
        p.fill(0, 4, 0, w - 1, 4, d - 1, Pal.mix("gray_concrete*3", "andesite")); p.fill(0, 0, 0, w - 1, 0, d - 1, Pal.mix("smooth_stone"));
        for (int z = 2; z < d - 2; z += 5) { p.set(4, 3, z, House.LAMP); if (p.rnd(z, 1, 1, 2) == 0) p.fill(5, 1, z, 7, 1, z + 1, Pal.of("red_concrete")); if (p.rnd(z, 2, 1, 3) == 0) p.fill(0, 1, z - 1, 0, 3, z + 2, Pal.of("green_terracotta")); }
        for (int z = 5; z < d - 1; z += 5) if (p.rnd(z, 3, 1, 2) == 0) p.air(3, 1, z, 4, 2, z);
    }

    private void steel() {
        int fx = 150, fz = 140;
        hall("圧延工場", fx + 27, fz - 9, 20, 32, 3, 12, RUSTWALL, GRAY, true);
        hall("鋳造工場", fx + 28, fz + 30, 17, 28, 3, 9, RUSTWALL, GRAY, true);
        site("高炉", fx - 22, fz - 10, 15, 15, 1, 1, Works::furnace); site("高炉", fx - 40, fz - 10, 15, 15, 1, 1, Works::furnace);
        site("煙突", fx - 14, fz - 38, 9, 9, 0, 1, p -> Props.chimney(p, 44, 3.6)); site("煙突", fx - 28, fz - 38, 7, 7, 0, 1, p -> Props.chimney(p, 34, 2.8));
        block("管理棟", fx - 16, fz + 28, 14, 12, 1, 3, Styles.BRICK, 2);
        hall("資材倉庫", fx + 26, fz - 42, 20, 32, 1, 9, RUSTWALL, GRAY, true);
        for (int[] a : new int[][]{{-38, 34}, {-34, 58}}) site("冷却塔", fx + a[0], fz + a[1], 17, 17, 0, 1, p -> { for (int y = 0; y <= 24; y++) p.cyl(8, 8, 8 - 2.6 * Math.sin(Math.min(1.7, y / 13.0)), y, y, Pal.mix("light_gray_concrete*4", "smooth_stone"), y > 0); p.air(7, 1, 0, 9, 4, 2); p.air(7, 1, 14, 9, 4, 16); p.set(8, 1, 8, Pal.of("sea_lantern")); });
        hall("修理工場", fx + 14, fz + 56, 17, 24, 3, 8, BRICKS, GRAY, false); block("工員宿舎", fx + 44, fz + 52, 18, 12, 3, 3, Styles.BRICK, 1);
        for (int z = fz - 22; z <= fz + 10; z++) for (int x = fx - 12; x <= fx + 10; x++) if ((occ[i(x, z)] & (ROAD | CLEAR | BUILD)) == 0) paint(x, z, Pal.mix("gravel*3", "coarse_dirt*2", "andesite*2", "stone"));
        box(fx + 8, fz - 5, 0, true); box(fx - 10, fz - 3, 1, false); prop(fx + 7, fz + 5, 5, 5, 1, Props::nest); bags(fx - 10, fz + 5, 6, 0); prop(fx + 6, fz - 15, 7, 7, 0, p -> Props.rubble(p, 3)); prop(fx - 10, fz - 16, 3, 9, 0, p -> Props.truck(p, true));
        if (free(fx - 12, fz + 7, fx - 9, fz + 8, ROAD | BUILD)) draw(fx - 46, y(fx - 30, fz + 2), fz + 1, 34, 4, 0, 2, p -> Works.pipes(p, 34));
        for (int[] a : new int[][]{{-54, 22}, {52, -30}, {48, 14}, {0, -42}, {-50, -34}}) heap(fx + a[0], fz + a[1]);
        prop(fx + 48, fz - 8, 9, 9, 0, p -> Props.oilTank(p, 4, 9, "light_gray", true)); prop(fx + 48, fz + 2, 9, 9, 0, p -> Props.oilTank(p, 4, 9, "light_gray", false));
        for (int k = 0; k < 4; k++) box(fx - 8 + k * 5 + (k > 1 ? 4 : 0), fz + 40, 0, k % 2 == 0);
        bags(fx - 26, fz + 10, 6, 0); bags(fx + 16, fz + 21, 6, 2); bags(fx + 4, fz + 24, 6, 1);
    }

    private void hill() {
        int fx = 150, fz = -140;
        site("司令壕", fx - 12, fz + 2, 12, 11, 1, 1, p -> { House.draw(p, 12, 11, 1, Styles.BUNKER, 0); for (int x = 0; x < 12; x += 2) p.set(x, 6, 0, Props.BAGTOP); });
        for (int[] a : new int[][]{{-26, -10, 3}, {-18, 24, 3}, {8, 23, 2}, {30, 24, 2}, {-28, 44, 3}, {40, -4, 1}, {-20, -40, 3}}) site("トーチカ", fx + a[0], fz + a[1], 7, 7, a[2], 2, Props::pillbox);
        site("監視塔", fx + 3, fz - 12, 5, 5, 3, 1, p -> Props.tower(p, 9, "spruce")); site("通信塔", fx + 8, fz - 40, 5, 5, 0, 1, p -> Props.pylon(p, 26)); site("監視塔", fx - 40, fz + 30, 5, 5, 3, 1, p -> Props.tower(p, 7, "spruce"));
        block("兵舎", fx + 34, fz - 40, 20, 12, 2, 2, Styles.BRICK, 2); block("通信所", fx - 4, fz - 42, 14, 11, 2, 1, Styles.BUNKER, 1);
        block("弾薬庫", fx + 34, fz + 4, 14, 12, 3, 1, Styles.BUNKER, 0);
        cottage(fx - 44, fz - 34, 2, 1, 3); cottage(fx - 46, fz - 12, 1, 1, 3); cottage(fx + 2, fz + 48, 0, 2, 3); cottage(fx + 48, fz + 30, 3, 1, 3);
        for (int[] a : new int[][]{{46, -18}, {18, 44}, {-46, 52}}) { site("掩体", fx + a[0], fz + a[1], 13, 11, 0, 1, p -> Works.revet(p, 13, 11)); prop(fx + a[0], fz + a[1], 5, 8, 0, ROAD | CLEAR, Props::tank); }
        dig(fx - 30, fz + 20, fx - 24, fz + 10, fx - 28, fz + 2, fx - 22, fz - 6, fx - 27, fz - 15);
        dig(fx - 26, fz + 32, fx - 8, fz + 34, fx, fz + 30, fx + 24, fz + 34, fx + 40, fz + 30);
        dig(fx - 8, fz - 9, fx, fz - 8, fx + 12, fz - 11); dig(fx - 8, fz + 11, fx, fz + 13, fx + 14, fz + 10); dig(fx - 22, fz + 8, fx - 14, fz + 9, fx - 8, fz + 11); dig(fx + 14, fz + 10, fx + 22, fz + 6, fx + 28, fz + 14, fx + 40, fz + 12); dig(fx + 24, fz - 6, fx + 30, fz - 14, fx + 40, fz - 12);
        dig(fx - 2, fz + 13, fx + 2, fz + 22, fx, fz + 30);
        prop(fx + 7, fz + 3, 9, 9, 3, p -> Props.net(p, 9, 9, "green")); prop(fx + 7, fz + 3, 3, 3, 0, ROAD | BUILD | CLEAR, Props::crates);
        bags(fx - 2, fz + 6, 6, 2); bags(fx - 1, fz - 6, 6, 0); prop(fx + 22, fz - 2, 5, 7, 1, p -> Props.tent(p, "green")); prop(fx + 22, fz + 20, 5, 7, 1, p -> Props.tent(p, "green"));
        for (int z = -20; z < 50; z += 7) prop(fx - 33, fz + z, 4, 1, 1, p -> Props.wire(p, 4));
        for (int x = -22; x < 40; x += 7) prop(fx + x, fz + 39, 4, 1, 0, p -> Props.wire(p, 4));
    }

    private void farm() {
        int fx = 0, fz = -190;
        hall("牛舎", fx - 44, fz + 4, 15, 28, 1, 6, BARN, DARKWOOD, true); hall("牛舎", fx - 46, fz + 24, 15, 28, 1, 6, RED, DARKWOOD, false);
        hall("農機庫", fx + 30, fz + 4, 17, 26, 3, 7, PALE, GRAY, true);
        for (int k = 0; k < 3; k++) site("温室", fx + 10 + k * 13, fz + 32, 9, 24, 0, 1, p -> Works.greenhouse(p, 24));
        for (int k = 0; k < 4; k++) site("飼料塔", fx + 12 + k * 9, fz - 28, 7, 7, 0, 1, p -> Props.oilTank(p, 3, 14, "white", false));
        block("農場事務所", fx - 14, fz - 28, 18, 11, 2, 2, Styles.BRICK, 1); hall("干し草小屋", fx - 10, fz + 28, 13, 20, 0, 6, BARN, DARKWOOD, true);
        cottage(fx - 38, fz - 34, 2, 1, 0); cottage(fx - 54, fz - 18, 1, 2, 1); cottage(fx + 54, fz - 30, 2, 1, 1); cottage(fx + 20, fz - 48, 0, 2, 0); cottage(fx - 18, fz - 48, 0, 1, 2); cottage(fx - 60, fz + 40, 1, 1, 0);
        site("給水塔", fx - 34, fz - 52, 8, 8, 0, 1, Props::waterTower); block("ポンプ小屋", fx + 38, fz - 50, 11, 9, 2, 1, Styles.BRICK, 1);
        bags(fx - 8, fz + 6, 6, 1); bags(fx + 6, fz + 8, 6, 0); bags(fx - 4, fz - 7, 6, 0); prop(fx + 9, fz - 4, 5, 5, 1, Props::nest); tractor(fx - 12, fz - 3, 1); tractor(fx + 13, fz + 14, 0); prop(fx - 14, fz + 10, 3, 2, 0, Props::hay); prop(fx + 1, fz + 13, 3, 2, 1, Props::hay); prop(fx - 6, fz + 14, 3, 2, 0, Props::hay);
        fence(fx - 28, fz + 14, 9, 1); fence(fx + 4, fz + 20, 9, 0); fence(fx + 46, fz + 14, 9, 1);
    }

    private void elevator() {
        int fx = 0, fz = 190;
        site("穀物サイロ", fx + 6, fz - 18, 41, 17, 0, 1, p -> {
            short[] w = Pal.mix("light_gray_concrete*4", "smooth_stone*2", "white_concrete");
            p.fill(0, 0, 0, 40, 0, 16, Pal.mix("smooth_stone*3", "andesite"));
            for (int k = 0; k < 5; k++) for (int z : new int[]{4, 12}) { p.cyl(4 + k * 8, z, 4, 1, 24, w, true); p.cyl(4 + k * 8, z, 4, 25, 25, w, false); }
            p.fill(12, 26, 2, 28, 31, 14, w); p.air(13, 26, 3, 27, 30, 13); for (int x = 14; x < 27; x += 4) { p.fill(x, 28, 2, x + 1, 29, 2, Pal.AIR); p.fill(x, 28, 14, x + 1, 29, 14, Pal.AIR); } p.air(12, 26, 7, 12, 28, 8); p.air(28, 26, 7, 28, 28, 8);
            p.air(0, 1, 7, 40, 4, 9); p.fill(0, 5, 7, 40, 5, 9, Pal.of("smooth_stone"));                       // 下を抜ける通路と、各筒の口
            for (int k = 0; k < 5; k++) { p.air(3 + k * 8, 1, 0, 5 + k * 8, 3, 16); p.set(4 + k * 8, 4, 8, House.LAMP); if (k % 2 == 0) p.fill(2 + k * 8, 1, 3, 2 + k * 8, 2, 4, Pal.of("hay_block")); }
            for (int y = 1; y <= 25; y++) { p.set(0, y, 3, Pal.of("smooth_stone")); p.set(-1, y, 3, Pal.of("ladder[facing=west]")); }
            p.carve(38, 24, 14, 5, 6);
        });
        hall("穀物倉庫", fx - 46, fz - 6, 17, 30, 1, 8, PALE, GRAY, true); hall("穀物倉庫", fx - 46, fz + 32, 17, 28, 1, 8, PALE, GRAY, false);
        hall("袋詰め場", fx + 32, fz + 32, 17, 28, 3, 7, RUSTWALL, GRAY, true); block("検査所", fx + 38, fz + 4, 14, 11, 3, 2, Styles.BRICK, 1);
        block("倉庫事務所", fx - 12, fz + 30, 16, 11, 0, 2, Styles.BRICK, 2); cottage(fx - 14, fz + 48, 0, 1, 1); cottage(fx + 14, fz + 52, 0, 2, 0); cottage(fx - 40, fz + 54, 0, 1, 0); cottage(fx + 44, fz + 54, 0, 2, 2);
        for (int k = 0; k < 3; k++) site("穀物塔", fx - 58 + k * 9, fz - 24, 7, 7, 0, 1, p -> Props.oilTank(p, 3, 13, "white", false));
        prop(fx + 9, fz + 5, 3, 9, 1, p -> Props.truck(p, false)); prop(fx - 11, fz + 2, 3, 9, 0, p -> Props.truck(p, true)); bags(fx - 2, fz + 7, 6, 2); bags(fx + 6, fz - 5, 6, 0); prop(fx + 17, fz + 2, 5, 5, 1, Props::nest); prop(fx - 7, fz - 6, 3, 3, 0, Props::crates); prop(fx + 14, fz - 4, 3, 3, 0, Props::crates);
        box(fx + 26, fz + 2, 0, true); box(fx - 16, fz + 6, 0, false); bags(fx - 16, fz + 21, 6, 2); bags(fx + 8, fz + 22, 6, 2); bags(fx + 28, fz - 2, 6, 0);
    }

    // ---- 旗と旗の間 ----

    /** 中間の集落・陣地。東西で同じ数になるよう左右対称に置く */
    private void outposts() {
        for (int m = -1; m <= 1; m += 2) {
            for (int s = -1; s <= 1; s += 2) {
                outpost(m < 0 ? -104 : s < 0 ? 112 : 118, s * 86, s < 0 ? 0 : 2); outpost(m * 172, s * 52, 1); outpost(m * 232, s * 146, s < 0 ? 0 : 2); outpost(m < 0 ? -88 : 114, s * 208, s < 0 ? 2 : 0);
                outpost(m * 140, s * 246, 3); outpost(m * 252, s * 270, 0); outpost(m < 0 ? -50 : 34, s * 242, 1); outpost(m < 0 ? -50 : 32, s * 288, 3); outpost(m * 250, s * 200, 1); outpost(m * 150, s * 292, 4);
                outpost(m * 166, s * 84, 3); outpost(m * 296, s * 150, 3);
            }
            outpost(m * 168, 0, 4); outpost(m * 226, -22, 1); outpost(m * 226, 24, 1);
            // 出撃地点の目隠し
            int x = m < 0 ? -100 : 104;
            hall("中継所の倉庫", x, -22, 17, 20, 1, 7, BRICKS, GRAY, false); block("中継所", x + m * 14, 0, 12, 11, m < 0 ? 1 : 3, 2, Styles.BRICK, 1);
            prop(x - m * 12, -4, 12, 2, 1, p -> Props.hesco(p, 12, 3)); prop(x - m * 12, 26, 8, 2, 1, p -> Props.hesco(p, 8, 3)); cottage(x - 6, 32, 0, 2, 1); cottage(x + 12, 34, 0, 1, 0);
        }
        for (int s = -1; s <= 1; s += 2) { outpost(12, s * 112, s < 0 ? 2 : 0); outpost(4, s * 86, 1); outpost(s < 0 ? -66 : -48, s * 134, 3); outpost(s < 0 ? 36 : 28, s * 138, 3); }
    }

    private void outpost(int x, int z, int kind) {
        switch (kind) {
            case 0 -> { cottage(x - 14, z - 9, 2, 1, 0); cottage(x + 13, z - 10, 2, 2, 1); hall("納屋", x + 12, z + 11, 13, 18, 3, 6, BARN, DARKWOOD, true); cottage(x - 13, z + 11, 0, 1, 1); fence(x, z - 12, 9, 1); fence(x - 2, z + 16, 9, 1); prop(x, z, 3, 2, 0, Props::hay); tractor(x + 5, z - 1, 1); bags(x - 6, z + 2, 6, 1); }
            case 1 -> {
                site("掩体", x - 10, z - 4, 13, 11, z < 0 ? 0 : 2, 1, p -> Works.revet(p, 13, 11)); site("トーチカ", x + 9, z - 7, 7, 7, x < 0 ? 1 : 3, 1, Props::pillbox);
                prop(x - 10, z - 4, 5, 8, 0, ROAD | CLEAR, Props::tank); prop(x + 9, z + 7, 5, 5, 0, Props::nest); prop(x - 9, z + 9, 5, 7, 1, p -> Props.tent(p, "green")); prop(x + 1, z + 8, 3, 3, 0, Props::crates); bags(x, z - 11, 6, 0);
                dig(x - 18, z + 15, x - 6, z + 17, x + 4, z + 14, x + 18, z + 16);
            }
            case 2 -> { hall("倉庫", x - 10, z - 2, 15, 22, 0, 7, BRICKS, GRAY, true); block("詰所", x + 12, z - 8, 12, 11, 2, 2, Styles.BRICK, 1); for (int k = 0; k < 3; k++) box(x + 6 + k * 5, z + 8, 0, k != 1); prop(x + 2, z - 4, 3, 9, 0, p -> Props.truck(p, true)); bags(x + 4, z + 15, 6, 2); }
            case 3 -> { cottage(x - 10, z - 8, 2, 1, 3); cottage(x + 11, z + 8, 0, 1, 3); prop(x + 9, z - 8, 7, 7, 0, p -> Props.rubble(p, 3)); prop(x - 9, z + 8, 7, 7, 0, p -> Props.rubble(p, 3)); fence(x, z - 2, 9, 1); fence(x - 4, z + 14, 9, 0); prop(x + 3, z, 3, 6, 0, p -> Props.car(p, true)); }
            default -> { block("給油所", x - 8, z - 12, 14, 11, 2, 1, Styles.shop(0), 1); block("整備小屋", x + 11, z - 13, 12, 11, 2, 1, Styles.BRICK, 0); cottage(x + 2, z + 20, 0, 2, 1); for (int k = 0; k < 2; k++) prop(x - 10 + k * 8, z - 2, 3, 6, 0, p -> Props.car(p, true)); bags(x + 8, z - 3, 6, 0); }
        }
    }

    /** 歩兵の道。塹壕の筋と、防風林の筋を各旗の間に通す。四方で対称 */
    private void paths() {
        for (int m = -1; m <= 1; m += 2) for (int s = -1; s <= 1; s += 2) {
            // 本拠地 → A/B/D/E
            dig(m * 256, s * 78, m * 238, s * 104, m * 222, s * 136, m * 200, s * 148, m * 180, s * 142);
            belt(m * 260, s * 20, m * 232, s * 34, m * 204, s * 68, m * 180, s * 100);
            // A–B、D–E
            dig(m * 170, s * 104, m * 178, s * 72, m * 162, s * 36, m * 170, s * 14); belt(m * 100, s * 114, m * 96, s * 70, m * 112, s * 40, m * 108, s * 20);
            // 四隅の旗 → C
            dig(m * 128, s * 116, m * 98, s * 98, m * 66, s * 84, m * 46, s * 54); belt(m * 112, s * 136, m * 72, s * 112, m * 48, s * 84, m * 22, s * 72);
            // 四隅の旗 → F/G
            dig(m * 112, s * 170, m * 84, s * 190, m * 58, s * 196, m * 40, s * 192); belt(m * 106, s * 132, m * 74, s * 144, m * 40, s * 160, m * 14, s * 168);
            // C → F/G
            dig(m * 10, s * 62, m * 18, s * 92, m * 8, s * 126, m * 12, s * 164); belt(m * 46, s * 66, m * 56, s * 104, m * 50, s * 138, m * 42, s * 172);
            // 外回り
            belt(m * 196, s * 178, m * 160, s * 214, m * 110, s * 238, m * 60, s * 232, m * 18, s * 232); belt(m * 266, s * 112, m * 276, s * 172, m * 262, s * 226, m * 200, s * 260, m * 120, s * 284, m * 20, s * 288);
            dig(m * 304, s * 110, m * 308, s * 160, m * 300, s * 230, m * 306, s * 290); dig(m * 280, s * 300, m * 200, s * 296, m * 120, s * 306, m * 20, s * 304);
            berm(m * 214, s * 14, m * 214, s * 44); berm(m * 186, s * 70, m * 214, s * 84); berm(m * 144, s * 74, m * 132, s * 96); berm(m * 84, s * 160, m * 66, s * 172); berm(m * 20, s * 136, m * 44, s * 122); berm(m * 60, s * 30, m * 56, s * 50);
            berm(m * 100, s * 58, m * 112, s * 66); berm(m * 240, s * 176, m * 224, s * 196); berm(m * 80, s * 250, m * 110, s * 250);
        }
    }

    /** 木立と生け垣・石塀の筋。身を隠しながら脇を進める */
    private void belt(int... pts) {
        along(11, 3, true, (x, z, r) -> cover(x, z, r), pts);
        along(5, 5, true, (x, z, r) -> { if (rnd.nextInt(5) > 0) tree(x, z, (x >> 5) + (z >> 5) & 1); }, pts);
        for (int off = -1; off <= 1; off++) for (double[] q : curve(pts)) { int x = (int) q[0], z = (int) q[1] + off, k = in(x, z) ? i(x, z) : 0; if (k > 0 && top[k] == 0 && (occ[k] & (ROAD | BUILD | CLEAR | PROP)) == 0) { paint(x, z, Pal.mix("dirt_path*3", "coarse_dirt*2", "grass_block")); occ[k] |= FIELD; } }
    }

    private void farmland() {
        for (int gx = -9; gx < 9; gx++) for (int gz = -10; gz < 10; gz++) {
            int x1 = gx * 46 + 3, z1 = gz * 40 + 2, k = hash2(gx * 5 + 1, gz * 3 + 2) % 10, kind = k < 4 ? 0 : k < 7 ? 1 : k < 8 ? 2 : k < 9 ? 3 : 4;
            if (Math.hypot(x1 + 20 + 150, z1 + 17 + 140) < 60) kind = 1;                // 村の周りはひまわり
            // 畑の中の遮蔽。先に置いてから耕す
            boolean play = gx >= -7 && gx < 7 && gz >= -8 && gz < 8;                 // 外側は景色だけ
            for (int a = 0; play && a < 3; a++) for (int b = 0; b < 3; b++) {
                int x = x1 + 7 + a * 14 + rnd.nextInt(-4, 5), z = z1 + 6 + b * 12 + rnd.nextInt(-4, 5);
                if (!free(x - 7, z - 7, x + 7, z + 7, BUILD | CLEAR | PROP)) continue;
                if (rnd.nextInt(5) == 0) crater(x, z, rnd.nextInt(3, 5), DARKSOIL); else cover(x, z, rnd.nextInt(2));
            }
            field(x1, z1, x1 + 41, z1 + 35, kind);
            int hx = x1 - 2;
            if (hash2(gx, gz + 50) % 4 > 0) for (int z = z1 - 1; z < z1 + 38; z += 4) tree(hx, z, hash2(gx, gz) % 3);
            if (hash2(gx + 50, gz) % 3 == 0) for (int x = x1; x < x1 + 42; x += 4) tree(x, z1 - 2, hash2(gz, gx) % 3);
        }
    }

    private void tree(int x, int z, int kind) {
        x += rnd.nextInt(2); z += rnd.nextInt(2);
        if (nearFlag(x, z, 26)) return;
        if (rnd.nextInt(12) == 0) { prop(x, z, 1, 1, 0, Props::snag); return; }
        if (kind == 0) { String l = rnd.nextInt(4) == 0 ? "orange_poplar_leaves" : "yellow_poplar_leaves"; prop(x, z, 1, 1, 0, p -> Props.poplar(p, l)); }
        else if (kind == 1) prop(x, z, 1, 1, 0, p -> Props.round(p, "oak_log", "oak_leaves", 4 + p.rnd(1, 2, 3, 2), 3.1)); else prop(x, z, 1, 1, 0, p -> Props.round(p, "birch_log", "birch_leaves", 5 + p.rnd(1, 2, 3, 2), 2.6));
    }

    private void dress() {
        for (int[] r : new int[][]{CENTER, NORTH, SOUTH}) {
            along(24, 6, false, (x, z, q) -> prop(x, z, 1, 1, q, Props::pole), r);
            along(20, 9, true, (x, z, q) -> { if (nearFlag(x, z, 20)) return; switch (rnd.nextInt(7)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, q + 1 & 3, p -> Props.truck(p, true)); case 2 -> bags(x, z, 6, q + 1 & 3); case 3 -> prop(x, z, 3, 3, 0, Props::hedgehog); case 4 -> prop(x, z, 3, 6, q + 1 & 3, p -> Props.car(p, true)); case 5 -> prop(x, z, 5, 5, q, Props::nest); default -> prop(x, z, 8, 3, q + 1 & 3, p -> Props.teeth(p, 8)); } }, r);
        }
        for (int k = 0; k < 160; k++) crater(rnd.nextInt(-262, 262), rnd.nextInt(-310, 310), rnd.nextInt(2, 5), DARKSOIL);
        scatter(40, -262, -310, 262, 310, 3, 3, Props::hedgehog);
        scatter(24, -262, -310, 262, 310, 5, 8, Props::tank);
        scatter(30, -262, -310, 262, 310, 5, 5, Props::nest);
        scatter(260, -460, -460, 460, 460, 1, 1, p -> Props.round(p, "oak_log", "oak_leaves", 5, 3.4));
        for (int x = -460; x < 470; x += 46) prop(x, -236, 5, 5, 0, p -> Props.pylon(p, 24));
    }
}
