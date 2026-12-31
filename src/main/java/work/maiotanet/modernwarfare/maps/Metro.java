package work.maiotanet.modernwarfare.maps;

/** 夜の都心。碁盤目の大通りと高層のガラス街、東西に抜ける高架道路、中央公園と地下道、立体駐車場 */
final class Metro extends Plan {
    private static final Pave AVE = new Pave(Pal.mix("black_concrete*2", "gray_concrete*5", "cyan_terracotta"), Pal.mix("smooth_stone*4", "polished_andesite"), 2, Pal.of("yellow_concrete"));
    private static final Pave WALKWAY = new Pave(Pal.mix("polished_andesite*3", "smooth_stone"), Pal.mix("stone_bricks"), 1, (short) 0);
    private static final short[] PAVE = Pal.mix("smooth_stone*5", "stone*2", "polished_andesite*2"), PLAZA = Pal.mix("polished_andesite*4", "polished_diorite*2", "smooth_stone"),
            GRASS = Pal.mix("grass_block"), CONC = Pal.mix("light_gray_concrete*5", "smooth_stone*2", "andesite"), DECKTOP = Pal.mix("gray_concrete*5", "cyan_terracotta"),
            TILE = Pal.mix("smooth_stone*3", "polished_andesite"), ROOF = Pal.mix("gray_concrete*3", "andesite"), WATERBED = Pal.mix("prismarine_bricks");
    private static final short GLOW = Pal.of("sea_lantern"), BARS = Pal.of("iron_bars");
    /** 通りの位置。東西・南北とも同じ並び(中央公園の中は通らない) */
    private static final int[] LINES = {-232, -182, -108, -60, 60, 108, 182, 232};
    private static final int HW = 108, HY = 75, SUB = 60;

    /** ガラス張りの高層。k で色を変える */
    private static House.Style tower(int k) {
        String[][] c = {{"gray_concrete", "light_blue_stained_glass_pane"}, {"black_concrete", "cyan_stained_glass_pane"}, {"white_concrete", "blue_stained_glass_pane"},
                {"blue_terracotta", "white_stained_glass_pane"}, {"light_gray_concrete", "gray_stained_glass_pane"}, {"cyan_terracotta", "yellow_stained_glass_pane"}};
        String[] a = c[Math.floorMod(k, c.length)];
        return new House.Style(Pal.mix(a[0]), Pal.mix("polished_andesite*3", "smooth_stone"), Pal.mix("smooth_quartz*3", "white_concrete"), TILE, ROOF, "stone_brick", Pal.of(a[1]), 3, 4, 96, false, 0, false, "tower");
    }

    static MapDef def() {
        java.util.List<MapDef.Flag> f = java.util.List.of(Maps.flag("A", "駅前広場", -145, 145, 22), Maps.flag("B", "立体駐車場", -145, -145, 22), Maps.flag("C", "中央公園", 0, 0, 24),
                Maps.flag("D", "金融街", 145, -145, 22), Maps.flag("E", "建設現場", 145, 145, 22),
                Maps.flag("F", "電波塔", 0, -207, 20), Maps.flag("G", "屋上市場", 0, 207, 20));
        return Maps.def("metro", "摩天楼の夜", "灯りの消えない都心の碁盤目。ガラス張りの高層ビルを駆け上がり、高架道路と地下道を使い分け、中央公園と立体駐車場を奪い合う夜の市街戦", f, Maps.Edge.WEST, Maps.Edge.EAST,
                new MapDef.Base(-84, -34, 90, 7), new MapDef.Base(-84, 80, -90, 7), new MapDef.Base(84, 34, 90, 7), new MapDef.Base(84, -80, -90, 7),
                "西の街区", "公園通り", "東の金融街", 18000, false, "SEA_LANTERN");
    }

    Metro(MapDef d) { super(d, 40, "stone", 81001); }

    // ---- 地形 ----
    @Override public double land(int x, int z) {
        double h = 66, a = Math.max(Math.abs(x) - 350, Math.abs(z) - 340);
        if (a > 0) h += Math.min(26, a * 0.3) * (0.6 + 0.4 * fbm(x, z, 50, 3, 5));
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        s.sub = Pal.of("stone");
        if (Math.abs(x) <= 312 && Math.abs(z) <= 312 && h == 66) s.top = Pal.pick(PAVE, x, 0, z);
        else { s.top = Pal.of("grass_block"); s.sub = Pal.of("dirt"); if (Pal.hash(x, 2, z) % 100 < 20) s.deco = Pal.of("short_grass"); }
    }

    // ---- 組み立て ----
    @Override public void build() {
        prepare(66, 66, 66, 66, 66, 66, 66, 66, 66);
        roads();
        for (int s : new int[]{-1, 1}) {
            way(AVE, 7, 3, 4, -288, s * 288, 288, s * 288);
            way(AVE, 7, 3, 4, s * 288, s * 100, s * 288, s * 288);
            way(AVE, 7, 3, 4, s * 288, -s * 100, s * 288, -s * 288);
            for (int v : new int[]{-182, -60, 60, 182}) way(AVE, 7, 3, 4, v, s * 250, v, s * 288);
        }
        reserve();
        park();
        underpass(30);
        underpass(-30);
        highway();
        station();
        parking();
        finance();
        construction();
        radioTower();
        market();
        blocks();
        outer();
        streets();
        cover();
    }

    private void roads() {
        for (int v : LINES) {
            way(AVE, 7, 3, 4, -252, v, 252, v);
            way(AVE, 7, 3, 4, v, -252, v, 252);
        }
        for (int s : new int[]{-1, 1}) {
            way(AVE, 7, 3, 4, s * 60, 0, s * 270, 0);
            way(AVE, 7, 3, 4, 0, s * 60, 0, s * 182);
            way(AVE, 7, 3, 4, -270, s * 60, -232, s * 60);
            way(AVE, 7, 3, 4, 232, s * 60, 270, s * 60);
            way(AVE, 7, 3, 4, -270, s * 182, -232, s * 182);
            way(AVE, 7, 3, 4, 232, s * 182, 270, s * 182);
        }
        way(WALKWAY, 3, 3, 4, -54, 0, -10, 0); way(WALKWAY, 3, 3, 4, 10, 0, 54, 0);
        way(WALKWAY, 3, 3, 4, 0, -54, 0, -10); way(WALKWAY, 3, 3, 4, 0, 10, 0, 54);
    }

    /** 範囲の1列ごとに描く。チャンクに重なる分だけ回す */
    private interface Column { void at(Canvas c, int x, int z); }
    private void area(int x1, int z1, int x2, int z2, Column f) {
        piece(x1, z1, x2, z2, c -> {
            for (int z = Math.max(z1, c.z0); z <= Math.min(z2, c.z0 + Canvas.W - 1); z++)
                for (int x = Math.max(x1, c.x0); x <= Math.min(x2, c.x0 + Canvas.W - 1); x++) f.at(c, x, z);
        });
    }

    private void tree(int x, int z, int k) {
        prop(x, z, 1, 1, 0, BUILD | CLEAR | PROP | ROAD, p -> Props.round(p, k % 3 == 0 ? "birch_log" : "oak_log", k % 3 == 0 ? "birch_leaves" : "oak_leaves", 4, 2.8));
    }

    // ---- 中央公園 ----
    private void park() {
        for (int z = -53; z <= 53; z++) for (int x = -53; x <= 53; x++) {
            int k = i(x, z);
            if ((occ[k] & (ROAD | CLEAR)) != 0) continue;
            paint(x, z, GRASS);
            int r = Pal.hash(x, 8, z) % 100;
            if (r < 18) deco[k] = Pal.of("short_grass"); else if (r < 20) deco[k] = Pal.of("poppy"); else if (r < 22) deco[k] = Pal.of("cornflower");
        }
        // 噴水の輪と池
        for (int s : new int[]{-1, 1}) {
            int cx = s * 30, cz = s * 18;
            mark(cx - 9, cz - 9, cx + 9, cz + 9, BUILD);
            area(cx - 9, cz - 9, cx + 9, cz + 9, (c, x, z) -> {
                double q = Math.hypot(x - cx, z - cz);
                if (q <= 7.3) { c.set(x, 65, z, Pal.pick(WATERBED, x, 0, z)); c.set(x, 66, z, q > 6.2 ? Pal.of("stone_bricks") : Pal.WATER); }
                if (q > 6.2 && q <= 7.3) c.set(x, 67, z, Pal.of("stone_brick_slab"));
                if (q < 1.5) { for (int y = 66; y <= 69; y++) c.set(x, y, z, Pal.of("quartz_pillar")); c.set(x, 70, z, GLOW); }
            });
        }
        // 四隅のあずまやと築山
        for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) {
            prop(sx * 40, sz * 42, 9, 9, 0, p -> {
                for (int x : new int[]{0, 8}) for (int z : new int[]{0, 8}) p.fill(x, 1, z, x, 4, z, Pal.of("dark_oak_log"));
                p.fill(-1, 5, -1, 9, 5, 9, Pal.of("dark_oak_slab")); p.fill(2, 6, 2, 6, 6, 6, Pal.of("dark_oak_slab"));
                p.set(4, 4, 4, House.LAMP); p.fill(3, 1, 3, 5, 1, 3, Pal.of("spruce_stairs[facing=south]"));
                for (int k = 0; k < 9; k += 2) p.set(k, 1, 0, Pal.of("stone_brick_wall"));
            });
            for (int k = 0; k < 14; k++) tree(sx * (12 + rnd.nextInt(40)), sz * (10 + rnd.nextInt(42)), k);
            prop(sx * 16, sz * 14, 7, 2, sx > 0 ? 1 : 3, p -> Props.bags(p, 7));
            prop(sx * 14, sz * 46, 6, 2, 0, p -> Props.hesco(p, 6, 2));
            prop(sx * 47, sz * 16, 2, 6, 0, p -> p.fill(0, 1, 0, 1, 2, 5, Pal.of("mossy_stone_bricks")));
        }
        for (int a = -48; a <= 48; a += 12) for (int b : new int[]{-5, 5}) { prop(a, b, 1, 1, 0, Props::lamp); prop(b, a, 1, 1, 1, Props::lamp); }
    }

    // ---- 地下道 ----
    /** 公園の下をくぐる地下道。両端の階段から下りる。地上の道はそのまま */
    private void underpass(int zc) {
        int end = 86;
        for (int s : new int[]{-1, 1}) mark(Math.min(s * 74, s * 90), zc - 2, Math.max(s * 74, s * 90), zc + 2, CLEAR);
        area(-end - 1, zc - 2, end + 1, zc + 2, (c, x, z) -> {
            int dz = Math.abs(z - zc), ax = Math.abs(x), k = ax - (end - 6);      // k>=0 は階段
            if (ax > end) return;
            int floor = k >= 0 ? SUB + k : SUB;
            if (dz == 2) {
                if (ax > end - 1) return;
                for (int y = SUB; y <= (k >= 0 ? 66 : 65); y++) c.set(x, y, z, Pal.pick(CONC, x, y, z));
                if (k >= 0) c.set(x, 67, z, BARS);
                return;
            }
            for (int y = SUB; y <= floor; y++) c.set(x, y, z, Pal.pick(TILE, x, y, z));
            if (k > 0 && k <= 6) c.set(x, floor, z, Pal.of("stone_brick_stairs[facing=" + (x > 0 ? "east" : "west") + "]"));
            int top = k >= 0 ? 70 : SUB + 4;
            for (int y = floor + 1; y <= top; y++) c.set(x, y, z, Pal.AIR);
            if (k < 0) { c.set(x, SUB + 5, z, Pal.pick(CONC, x, SUB + 5, z)); if (dz == 0 && Math.floorMod(x, 7) == 0) c.set(x, SUB + 5, z, GLOW); }
            if (k < -4 && dz == 1 && Math.floorMod(x, 16) == 3) for (int y = SUB + 1; y <= SUB + 4; y++) c.set(x, y, z, Pal.of("quartz_pillar"));
        });
    }

    // ---- 高架道路 ----
    private void highway() {
        int e = 190, n = HY - 66;
        mark(-e - n * 3, HW - 6, -e - 1, HW + 6, BUILD);
        mark(e + 1, HW - 6, e + n * 3, HW + 6, BUILD);
        area(-e - n * 3, HW - 5, e + n * 3, HW + 5, (c, x, z) -> {
            int ax = Math.abs(x), dz = Math.abs(z - HW), y = ax <= e ? HY : HY - (ax - e + 2) / 3;
            if (y <= 66) return;
            short top = dz == 0 && Math.floorMod(x, 8) < 4 ? Pal.of("white_concrete") : Pal.pick(DECKTOP, x, y, z);
            for (int v = ax <= e ? y - 1 : 66; v < y; v++) c.set(x, v, z, Pal.pick(CONC, x, v, z));
            c.set(x, y, z, top);
            for (int v = y + 1; v <= y + 5; v++) c.set(x, v, z, Pal.AIR);
            if (dz == 5) {
                c.set(x, y + 1, z, Pal.pick(CONC, x, y + 1, z));
                if (Math.floorMod(x, 18) == 0) { for (int v = y + 2; v <= y + 5; v++) c.set(x, v, z, BARS); c.set(x, y + 6, z, GLOW); }
                if (ax <= e && Math.floorMod(x, 20) == 10) for (int v = 67; v < y - 1; v++) c.set(x, v, z, Pal.of("smooth_stone"));
            }
        });
        // 上に残った車
        for (int x = -170; x <= 170; x += 34) { int q = x, s = Math.floorMod(x, 68) == 0 ? 2 : -3; draw(x, HY, HW + s - 1, 3, 6, 1, 1, p -> { if (q % 3 == 0) Props.truck(p, true); else Props.car(p, q % 2 == 0); }); }
    }

    // ---- 名所 ----
    /** 旗Aの駅。高いホーム屋根と線路、駅舎 */
    private void station() {
        paint(-173, 115, -117, 175, PLAZA);
        site("駅舎", -167, 148, 16, 38, 0, 0, p -> { House.hall(p, 16, 38, 9, Pal.mix("bricks*4", "granite"), Pal.mix("stone_bricks"), Pal.mix("waxed_oxidized_copper"), false, true); p.air(15, 1, 10, 15, 4, 14); p.air(15, 1, 22, 15, 4, 26);
            for (int x = 5; x <= 10; x++) for (int y = 11; y <= 15; y++) p.set(x, y, 0, Pal.of(y == 13 && x > 6 || x == 7 && y > 12 ? "black_concrete" : "sea_lantern")); });
        for (int z : new int[]{122, 170}) site(null, -133, z, 24, 10, z < 145 ? 2 : 0, 0, p -> House.draw(p, 24, 10, 4, Styles.STATION, 0));
        for (int x : new int[]{-124, -118}) { for (int z = 132; z <= 160; z++) deco[i(x, z)] = Pal.of("rail"); }
        prop(-121, 146, 4, 11, 0, p -> Props.wagon(p, 0));
        for (int[] a : new int[][]{{-156, 134}, {-156, 158}, {-134, 137}, {-134, 156}}) prop(a[0], a[1], 7, 2, 1, p -> Props.jersey(p, 7));
        prop(-150, 160, 9, 3, 0, p -> bus(p, "yellow")); prop(-141, 130, 9, 3, 0, p -> bus(p, "red"));
        prop(-157, 145, 5, 5, 3, Props::nest);
    }

    /** 9×3 の路線バス */
    private static void bus(Pen p, String c) {
        p.fill(0, 1, 0, 8, 1, 2, Pal.of("gray_concrete")); p.fill(0, 2, 0, 8, 2, 2, Pal.of(c + "_concrete")); p.fill(0, 3, 0, 8, 3, 2, Pal.of("gray_stained_glass")); p.fill(0, 4, 0, 8, 4, 2, Pal.of("white_concrete"));
        for (int x : new int[]{1, 7}) { p.set(x, 1, 0, Pal.of("black_concrete")); p.set(x, 1, 2, Pal.of("black_concrete")); }
    }

    /** 旗Bの隣の立体駐車場。4層と屋上。南北の坂を車も人も上れる */
    private void parking() {
        paint(-173, -175, -117, -115, PLAZA);
        garage(-174, -181, 4);
        prop(-132, -152, 3, 6, 0, p -> Props.car(p, false)); prop(-124, -138, 3, 6, 1, p -> Props.car(p, true)); prop(-145, -126, 9, 3, 0, p -> bus(p, "light_blue"));
        for (int[] a : new int[][]{{-134, -136}, {-156, -136}, {-130, -166}}) prop(a[0], a[1], 6, 2, 0, p -> Props.bags(p, 6));
        site("料金所", -122, -122, 9, 9, 0, 1, p -> House.draw(p, 9, 9, 2, Styles.PLANT, 0));
        site("管理会社", -163, -125, 12, 20, 3, 0, p -> House.draw(p, 12, 20, 5, tower(4), 0));
    }

    private void garage(int x1, int z1, int levels) {
        int w = 40, d = 26;
        site("立体駐車場", x1 + 24, z1 + 19, w, d, 0, 0, p -> {
            for (int f = 0; f <= levels; f++) {
                int y = f * 5;
                p.fill(0, y, 0, w - 1, y, d - 1, Pal.mix("light_gray_concrete*4", "smooth_stone"));
                if (f < levels) p.air(0, y + 1, 0, w - 1, y + 4, d - 1);
                else p.air(0, y + 1, 0, w - 1, y + 3, d - 1);
                if (f > 0) p.ring(0, y + 1, 0, w - 1, y + 1, d - 1, Pal.mix("white_concrete*3", "yellow_concrete"));
                if (f < levels) {
                    for (int x = 0; x < w; x += 13) for (int z : new int[]{0, 8, d - 1}) p.fill(x, y + 1, z, x, y + 4, z, Pal.of("light_gray_concrete"));
                    for (int x = 6; x < w; x += 13) p.set(x, y + 4, d / 2, House.LAMP);
                    for (int x = 3; x < w - 4; x += 5) if (p.rnd(x, f, 1, 3) > 0) Props.car(p.at(x, y, d - 7, 0), p.rnd(x, f, 2, 4) == 0);
                }
            }
            p.air(16, 1, 0, 22, 4, 0); p.air(16, 1, d - 1, 22, 4, d - 1);
            // 手前の壁ぎわの坂(幅5)。偶数層は東へ、奇数層は西へ
            for (int f = 0; f < levels; f++) {
                int y = f * 5, z0 = f % 2 == 0 ? 2 : 9;
                for (int k = 1; k <= 5; k++) {
                    int x = f % 2 == 0 ? 8 + k * 3 : 31 - k * 3;
                    for (int q = 0; q < 3; q++) {
                        int xx = f % 2 == 0 ? x + q : x - q;
                        p.fill(xx, y + 1, z0, xx, y + k, z0 + 4, Pal.of("smooth_stone"));
                        p.air(xx, y + k + 1, z0, xx, y + k + 4, z0 + 4);
                    }
                }
            }
            for (int x = 1; x < w - 1; x += 6) p.set(x, levels * 5 + 2, 0, GLOW);
        });
    }

    /** 旗Dの周り。低い銀行と広い石段、二本の超高層 */
    private void finance() {
        paint(115, -175, 175, -115, PLAZA);
        for (int[] a : new int[][]{{126, -166, 2}, {164, -124, 0}}) site("超高層", a[0], a[1], 20, 18, a[2], 0, p -> skyscraper(p, 20, 18, 10, 1));
        site("銀行", 164, -163, 18, 22, 3, 0, p -> { House.draw(p, 18, 22, 3, Styles.white(1), 0); for (int x = 1; x < 18; x += 4) p.fill(x, 1, -2, x, 8, -2, Pal.of("quartz_pillar")); p.fill(0, 9, -2, 17, 9, -1, Pal.of("smooth_quartz")); });
        site("証券館", 126, -125, 20, 16, 1, 0, p -> House.draw(p, 20, 16, 4, Styles.white(0), 0));
        for (int[] a : new int[][]{{145, -131, 0}, {145, -160, 0}, {131, -145, 1}, {159, -145, 1}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.jersey(p, 7));
        prop(151, -154, 3, 6, 0, p -> Props.car(p, false)); prop(139, -136, 3, 9, 1, p -> Props.truck(p, false));
    }

    /** ガラスの高層。角の光の柱と屋上の赤い灯 */
    private static void skyscraper(Pen p, int w, int d, int floors, int k) {
        House.draw(p, w, d, floors, tower(k), 0);
        int top = floors * House.FH;
        for (int x : new int[]{0, w - 1}) for (int z : new int[]{0, d - 1}) for (int y = 1; y <= top + 1; y++) p.set(x, y, z, y % 4 == 2 ? GLOW : Pal.of("smooth_quartz"));
        p.fill(w / 2, top + 1, d / 2 - 2, w / 2, top + 5, d / 2 - 2, BARS); p.set(w / 2, top + 6, d / 2 - 2, Pal.of("shroomlight"));
    }

    /** 旗Eの建設現場。鉄骨の骨組み、仮設の階段、塔形クレーン */
    private void construction() {
        paint(115, 115, 175, 175, Pal.mix("coarse_dirt*3", "gravel*2", "packed_mud"));
        site("鉄骨の棟", 126, 127, 20, 18, 0, 0, p -> frame(p, 20, 18, 6));
        site("鉄骨の棟", 165, 165, 18, 18, 0, 0, p -> frame(p, 18, 18, 4));
        if (site("塔形クレーン", 166, 124, 7, 7, 0, 0, p -> { })) draw(163, 66, 121, 7, 7, 0, 32, p -> crane(p, 34));
        site("現場事務所", 122, 165, 14, 10, 0, 0, p -> House.draw(p, 14, 10, 2, Styles.PLANT, 0));
        site("仮設の詰所", 143, 169, 10, 9, 0, 0, p -> House.draw(p, 10, 9, 1, Styles.BRICK, 0));
        for (int[] a : new int[][]{{145, 131}, {131, 147}, {160, 146}, {146, 159}}) prop(a[0], a[1], 5, 5, 0, p -> { for (int k = 0; k < 4; k++) p.fill(0, 1 + k % 2, k, 4, 1 + k % 2, k, Pal.of("iron_block")); });
        prop(155, 134, 3, 9, 0, p -> Props.truck(p, false)); prop(134, 157, 3, 3, 0, Props::crates); prop(152, 155, 3, 3, 0, Props::barrels);
        for (int z = 118; z < 174; z += 9) prop(176, z, 1, 7, 0, p -> p.fill(0, 1, 0, 0, 2, 6, Pal.of("orange_concrete")));
    }

    private static void frame(Pen p, int w, int d, int floors) {
        short steel = Pal.of("red_terracotta");
        for (int f = 1; f <= floors; f++) {
            int y = f * 4;
            p.ring(0, y, 0, w - 1, y, d - 1, Pal.mix("red_terracotta"));
            p.fill(0, y, d / 2, w - 1, y, d / 2, steel);
            for (int x = 1; x < w - 1; x++) for (int z = 1; z < d - 1; z++) if (p.rnd(x / 4, f, z / 4, 5) > 1 || x < 8 && z > d - 5) p.set(x, y, z, Pal.of("smooth_stone_slab[type=top]"));
        }
        for (int x = 0; x < w; x += w / 3) for (int z : new int[]{0, d / 2, d - 1}) p.fill(x, 1, z, x, floors * 4 + 2, z, steel);
        for (int f = 0; f < floors; f++) for (int k = 0; k < 4; k++) {
            int x = f % 2 == 0 ? 2 + k : 5 - k, z = f % 2 == 0 ? d - 2 : d - 3, y = f * 4;
            p.air(x, y + k + 2, z, x, y + k + 4, z);
            p.set(x, y + k + 1, z, House.stair("stone_brick", f % 2 == 0 ? "east" : "west"));
        }
        for (int f = 1; f <= floors; f++) p.set(w / 2, f * 4 - 1, d / 2, House.LAMP);
        for (int x = 3; x < w - 3; x += 6) Props.bags(p.at(x, floors * 4, 1, 0), 5);
    }

    private static void crane(Pen p, int hh) {
        short y = Pal.of("yellow_concrete");
        for (int v = 1; v <= hh; v++) for (int x : new int[]{2, 4}) for (int z : new int[]{2, 4}) p.set(x, v, z, y);
        for (int v = 4; v <= hh; v += 4) p.ring(2, v, 2, 4, v, 4, Pal.mix("yellow_concrete"));
        p.fill(-28, hh + 1, 3, 12, hh + 1, 3, y); p.fill(-28, hh + 2, 3, 12, hh + 2, 3, BARS);
        p.fill(8, hh - 1, 2, 12, hh, 4, Pal.of("light_gray_concrete"));
        for (int v = hh - 14; v <= hh; v++) p.set(-22, v, 3, Pal.of("iron_chain"));
        p.fill(-23, hh - 15, 2, -21, hh - 15, 4, Pal.of("iron_block"));
        p.set(3, hh + 3, 3, Pal.of("shroomlight"));
    }

    /** 旗Fの電波塔 */
    private void radioTower() {
        paint(-53, -225, 53, -189, PLAZA);
        site("電波塔", 0, -222, 11, 11, 0, 0, p -> {
            for (int y = 1; y <= 44; y++) {
                int k = Math.max(1, 5 - y / 8);
                short s = Pal.of(y / 6 % 2 == 0 ? "red_concrete" : "white_concrete");
                for (int x : new int[]{5 - k, 5 + k}) for (int z : new int[]{5 - k, 5 + k}) p.set(x, y, z, s);
                if (y % 6 == 0) p.ring(5 - k, y, 5 - k, 5 + k, y, 5 + k, Pal.mix("iron_bars"));
            }
            p.fill(0, 18, 0, 10, 18, 10, Pal.of("smooth_stone")); p.ring(0, 19, 0, 10, 19, 10, Pal.mix("iron_bars"));
            for (int y = 1; y <= 18; y++) { p.set(5, y, 5, Pal.of("light_gray_concrete")); p.set(5, y, 4, Pal.of("ladder[facing=north]")); }
            p.set(5, 18, 4, Pal.of("ladder[facing=north]"));
            p.fill(5, 45, 5, 5, 52, 5, BARS); p.set(5, 53, 5, Pal.of("shroomlight")); p.set(5, 17, 6, GLOW);
        });
        for (int s : new int[]{-1, 1}) {
            site("放送局", s * 32, -212, 26, 18, 2, 0, p -> House.draw(p, 26, 18, 3, tower(s + 3), 0));
            prop(s * 12, -197, 7, 2, 0, p -> Props.bags(p, 7)); prop(s * 48, -192, 3, 6, 0, p -> Props.car(p, s > 0));
            prop(s * 16, -215, 3, 9, 0, p -> Props.truck(p, false));
        }
    }

    /** 旗Gの市場。屋台が並ぶ広場と、屋上へ上がれる商店 */
    private void market() {
        paint(-53, 189, 53, 225, PLAZA);
        for (int s : new int[]{-1, 1}) for (int k = 0; k < 2; k++) {
            int cx = s * (18 + k * 24);
            site(null, cx, 219, 18, 12, 0, 0, p -> House.draw(p, 18, 12, 2, Styles.shop(p.rnd(1, 1, 1, 6)), 0));
            site(null, cx + s * 3, 193, 12, 9, 2, 0, p -> House.draw(p, 12, 9, 1, Styles.shop(p.rnd(2, 1, 1, 6)), 0));
        }
        String[] col = {"red", "yellow", "light_blue", "lime", "orange"};
        for (int x = -46; x <= 46; x += 10) for (int z : new int[]{198, 208}) if (Math.abs(x) > 7) { int q = Math.floorMod(x + z, col.length); prop(x, z, 5, 4, z < 200 ? 0 : 2, p -> Props.stall(p, col[q])); }
        prop(0, 196, 7, 2, 0, p -> Props.bags(p, 7)); prop(-6, 216, 7, 2, 0, p -> Props.jersey(p, 7));
    }

    // ---- 街区 ----
    /** 通りに囲まれた区画を建物で埋める。空いた路地は通り抜けられる */
    private void blocks() {
        int[] edge = {-252, -232, -182, -108, -60, 0, 60, 108, 182, 232, 252};
        for (int j = 1; j + 2 < edge.length; j++) for (int i = 1; i + 2 < edge.length; i++) {
            int x1 = edge[i] + 7, x2 = edge[i + 1] - 7, z1 = edge[j] + 7, z2 = edge[j + 1] - 7;
            int mx = (x1 + x2) / 2, mz = (z1 + z2) / 2;
            if (Math.abs(mx) < 55 && (Math.abs(mz) < 55 || Math.abs(mz) > 185)) continue;                      // 公園と旗 F・G
            if (Math.abs(mx) > 108 && Math.abs(mx) < 182 && Math.abs(mz) > 108 && Math.abs(mz) < 182) {
                continue;                                                                                  // 名所の区画
            }
            fill(x1, z1, x2, z2, hash2(i, j));
        }
    }

    private void fill(int x1, int z1, int x2, int z2, int seed) {
        int w = x2 - x1 + 1, d = z2 - z1 + 1, nx = w > 48 ? 2 : 1, nz = d > 48 ? 2 : d > 30 ? 2 : 1;
        if (w < 30 && nx == 1) nz = 2;
        paint(x1, z1, x2, z2, TILE);
        for (int a = 0; a < nx; a++) for (int b = 0; b < nz; b++) {
            int cw = (w - (nx - 1) * 7) / nx, cd = (d - (nz - 1) * 5) / nz;
            int cx = x1 + a * (cw + 7) + cw / 2, cz = z1 + b * (cd + 5) + cd / 2;
            int r = hash2(cx, cz + seed % 7), bw = Math.min(cw - 1, 30), bd = Math.min(cd - 1, 24);
            int rot = nz == 2 ? b == 0 ? 0 : 2 : a == 0 ? 3 : 1;
            boolean turned = rot == 1 || rot == 3;
            int fw = turned ? bd : bw, fd = turned ? bw : bd;
            if (fw < 9 || fd < 9) continue;
            double dist = Math.hypot(cx, cz);
            int floors = dist < 200 ? 6 + r % 5 : 3 + r % 4;
            if (bd < 14) floors = Math.min(floors, 6);
            int k = r / 11 % 6, floorsF = floors;
            if (r % 9 == 0) site(null, cx, cz, fw, fd, rot, 0, p -> House.draw(p, fw, fd, 2 + p.rnd(1, 1, 1, 2), Styles.shop(k), 1));
            else if (r % 4 == 1) site(null, cx, cz, fw, fd, rot, 0, p -> House.draw(p, fw, fd, Math.min(floorsF, 5), Styles.shop(k), 0));
            else site(null, cx, cz, fw, fd, rot, 0, p -> skyscraper(p, fw, fd, floorsF, k));
        }
    }

    /** 街の外側の住宅と倉庫。環状の道を回して四隅まで埋める */
    private void outer() {
        for (int s : new int[]{-1, 1}) {
            for (int x = -290; x <= 290; x += 29) for (int z = 244; z <= 304; z += 24) {
                int zz = z > 280 ? 306 : z > 260 ? 271 : 246, k = hash2(x, z * s);
                if (k % 7 == 0) { prop(x, s * zz, 9, 3, 0, p -> bus(p, "white")); continue; }
                site(null, x, s * zz, 17 + k % 5, 11 + k / 5 % 3, s * (zz > 286 ? 1 : zz > 260 ? -1 : 1) > 0 ? 0 : 2, 1, p -> house(p, 17 + k % 5, 11 + k / 5 % 3, k));
            }
            for (int z = 108; z <= 232; z += 22) for (int x : new int[]{268, 306}) for (int q : new int[]{-1, 1}) {
                int k = hash2(x * q, z * s);
                site(null, q * x, s * z, 18 + k % 4, 13, x < 286 ? q > 0 ? 1 : 3 : q > 0 ? 3 : 1, 1, p -> house(p, 18 + k % 4, 13, k));
            }
            for (int x = -316; x <= 316; x += 9) for (int z : new int[]{258, 318}) tree(x + rnd.nextInt(-2, 3), s * z + rnd.nextInt(-3, 3), x);
        }
    }

    private static void house(Pen p, int w, int d, int k) {
        House.Style st = switch (k % 4) { case 0 -> Styles.PANEL; case 1 -> Styles.PANEL2; case 2 -> Styles.BRICK; default -> Styles.shop(k / 9 % 6); };
        House.draw(p, w, d, 2 + k / 3 % 2, st, k / 13 % 5 == 0 ? 1 : 0);
    }

    /** 街灯、乗り捨てた車、検問の障害物 */
    private void streets() {
        for (int v : LINES) for (int a = -246; a <= 246; a += 14) {
            boolean cross = false;
            for (int u : new int[]{-232, -182, -108, -60, 0, 60, 108, 182, 232}) if (Math.abs(a - u) < 8) cross = true;
            if (cross) continue;
            prop(a, v + 5, 1, 1, 0, BUILD | CLEAR | PROP, Props::lamp);
            prop(v - 5, a, 1, 1, 3, BUILD | CLEAR | PROP, Props::lamp);
        }
        int[] all = {-232, -182, -108, -60, 0, 60, 108, 182, 232};
        for (int v : all) for (int a = -225; a <= 225; a += 21) {
            boolean cross = false;
            for (int u : all) if (Math.abs(a - u) < 11) cross = true;
            if (cross || Math.abs(v) < 61 && Math.abs(a) < 66) continue;
            for (int q = 0; q < 2; q++) {
                int r = rnd.nextInt(9), side = rnd.nextBoolean() ? 3 : -3, at = a + rnd.nextInt(-4, 5);
                int x = q == 0 ? at : v + side, z = q == 0 ? v + side : at, rot = q == 0 ? 1 : 0;
                switch (r) {
                    case 0, 1 -> prop(x, z, 3, 6, rot, BUILD | CLEAR | PROP, p -> Props.car(p, p.rnd(1, 1, 1, 2) == 0));
                    case 2 -> prop(x, z, 7, 2, rot ^ 1, BUILD | CLEAR | PROP, p -> Props.jersey(p, 7));
                    case 3 -> prop(x, z, 6, 2, rot ^ 1, BUILD | CLEAR | PROP, p -> Props.bags(p, 6));
                    case 4 -> prop(x, z, 3, 9, rot, BUILD | CLEAR | PROP, p -> bus(p.at(2, 0, 0, 1), p.rnd(1, 1, 1, 2) == 0 ? "white" : "green"));
                    default -> { }
                }
            }
        }
    }

    /** 本拠地の前や空き地に身を隠す物を散らす */
    private void cover() {
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (b != def.blue() && b != def.red())
            for (int q : new int[]{-1, 1}) {
                int z = Math.abs(b.z()) < 50 ? b.z() + Integer.signum(b.z()) * 7 : b.z();
                site(null, b.x() + q * 13, z, 9, 13, q < 0 ? 0 : 2, 0, p -> skyscraper(p, 9, 13, 4, q + 2));
                prop(b.x() + q * 4, b.z() - q * 9, 6, 2, 0, p -> Props.bags(p, 6));
            }
    }
}
