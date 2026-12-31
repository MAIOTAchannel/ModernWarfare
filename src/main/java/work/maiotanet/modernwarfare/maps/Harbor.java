package work.maiotanet.modernwarfare.maps;

/** 巨大なコンテナ港。中央はコンテナの迷路、東の岸壁に大型船と門型クレーン、北に倉庫街、南西に引き込み線、西に貯油所 */
final class Harbor extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("cyan_terracotta*4", "gray_concrete*3", "light_gray_terracotta"), Pal.mix("andesite*2", "gravel"), 1, Pal.of("yellow_concrete"));
    private static final Pave LANE = new Pave(Pal.mix("light_gray_concrete*3", "andesite", "smooth_stone"), Pal.mix("gravel", "coarse_dirt"), 1, (short) 0);
    private static final short[] APRON = Pal.mix("light_gray_concrete*5", "smooth_stone*3", "andesite", "stone"), BALLAST = Pal.mix("gravel*3", "andesite", "coarse_dirt"),
            QUAY = Pal.mix("stone_bricks*3", "andesite", "mossy_stone_bricks"), OIL = Pal.mix("gravel*2", "gray_concrete_powder", "coarse_dirt"),
            HULL = Pal.mix("black_concrete*4", "black_terracotta"), KEEL = Pal.mix("red_concrete*3", "red_terracotta"), DECK = Pal.mix("green_terracotta*4", "cyan_terracotta"),
            STEEL = Pal.mix("light_gray_concrete");
    private static final short BARS = Pal.of("iron_bars"), YELLOW = Pal.of("yellow_concrete"), WHITE = Pal.of("white_concrete"), GRAY = Pal.of("gray_concrete");
    private static final String[] BOX = {"red", "blue", "orange", "green", "light_gray", "cyan", "brown", "white", "yellow", "lime", "magenta", "light_blue"};
    /** 岸壁の線。これより東は海 */
    private static final int SHORE = 232, DK = 67;

    static MapDef def() {
        java.util.List<MapDef.Flag> f = java.util.List.of(Maps.flag("A", "倉庫街", -140, -150, 24), Maps.flag("B", "第一埠頭", 140, -150, 24), Maps.flag("C", "コンテナ迷路", 0, 0, 22),
                Maps.flag("D", "引き込み線", -140, 150, 24), Maps.flag("E", "第二埠頭", 140, 150, 24),
                Maps.flag("F", "貯油所", -185, 0, 22), Maps.flag("G", "停泊船の岸", 185, 0, 22));
        return Maps.def("harbor", "巨大貨物港", "色とりどりのコンテナが迷路をなす大きな港。停泊した大型船に乗り込み、門型クレーンの下を抜けて、倉庫街と引き込み線と貯油所を奪い合う", f, Maps.Edge.NORTH, Maps.Edge.SOUTH,
                new MapDef.Base(-30, -96, 180, 7), new MapDef.Base(36, -82, 0, 7), new MapDef.Base(30, 96, 180, 7), new MapDef.Base(-36, 82, 0, 7),
                "北の岸", "コンテナ置き場", "南の岸", 8000, false, "BARREL");
    }

    Harbor(MapDef d) { super(d, 62, "stone", 81002); }

    // ---- 地形 ----
    @Override public double land(int x, int z) {
        if (x > SHORE) return 52 + 2 * noise(x / 20.0, z / 20.0, 3);
        double h = 66, a = Math.max(-x - 318, Math.abs(z) - 336);
        if (a > 0) h += Math.min(22, a * 0.25) * (0.6 + 0.5 * fbm(x, z, 46, 3, 8));
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        s.sub = Pal.of("stone");
        int r = Pal.hash(x, 4, z) % 100;
        if (h < 60) { s.top = Pal.of(r < 50 ? "gravel" : "sand"); return; }
        if (x >= -240 && Math.abs(z) <= 262) { s.top = Math.floorMod(x, 16) == 0 || Math.floorMod(z, 16) == 0 ? Pal.of("andesite") : Pal.pick(APRON, x, 0, z); return; }
        s.sub = Pal.of("dirt");
        s.top = Pal.of(noise(x / 14.0, z / 14.0, 12) > 0.25 ? "coarse_dirt" : "grass_block");
        if (s.top == Pal.of("grass_block") && r < 25) s.deco = Pal.of(r < 4 ? "bush" : "short_grass");
    }

    // ---- 組み立て ----
    @Override public void build() {
        prepare(66, 66, 66, 66, 66, 66, 66, 66, 66);
        roads();
        reserve();
        quay();
        ship(-196, -40, "blue");
        ship(40, 196, "red");
        for (int z : new int[]{-168, -84, 84, 168}) crane(z);
        warehouses();
        piers();
        sidings();
        depot();
        offices();
        landmarks();
        maze();
        cover();
    }

    private void roads() {
        int[] xs = {-230, -86, 0, 86, 206};
        for (int x : new int[]{-230, 0, 206}) way(MAIN, 7, 4, 6, x, -228, x, 228);
        for (int x : new int[]{-86, 86}) way(LANE, 7, 4, 6, x, -228, x, 228);
        for (int z : new int[]{-222, -108, 0, 108, 222}) way(MAIN, 7, 4, 6, -230, z, 206, z);
        for (int s : new int[]{-1, 1}) {
            way(LANE, 7, 4, 6, -230, s * 54, 206, s * 54);
            for (int x : new int[]{-40, 0, 40}) way(MAIN, 7, 4, 6, x, s * 270, x, s * 222);
            way(MAIN, 7, 4, 6, -230, s * 222, -290, s * 222, -290, s * 108, -230, s * 108);
        }
        way(LANE, 7, 4, 6, -290, -108, -290, 108);
        way(LANE, 7, 4, 6, -290, 0, -230, 0);
    }

    private interface Column { void at(Canvas c, int x, int z); }
    private void area(int x1, int z1, int x2, int z2, Column f) {
        piece(x1, z1, x2, z2, c -> {
            for (int z = Math.max(z1, c.z0); z <= Math.min(z2, c.z0 + Canvas.W - 1); z++)
                for (int x = Math.max(x1, c.x0); x <= Math.min(x2, c.x0 + Canvas.W - 1); x++) f.at(c, x, z);
        });
    }
    private static void box(Canvas c, int x1, int y1, int z1, int x2, int y2, int z2, short s) {
        for (int z = Math.max(z1, c.z0); z <= Math.min(z2, c.z0 + Canvas.W - 1); z++)
            for (int x = Math.max(x1, c.x0); x <= Math.min(x2, c.x0 + Canvas.W - 1); x++) for (int y = y1; y <= y2; y++) c.set(x, y, z, s);
    }

    /** 岸壁の石積み、係船柱、落下止めの黄色い縁 */
    private void quay() {
        area(SHORE - 1, -330, SHORE, 330, (c, x, z) -> {
            for (int y = 52; y <= 65; y++) c.set(x, y, z, Pal.pick(QUAY, x, y, z));
            c.set(x, 66, z, x == SHORE && Math.floorMod(z, 6) < 3 ? YELLOW : Pal.of("smooth_stone"));
            if (x == SHORE && Math.floorMod(z, 14) == 7) { c.set(x, 67, z, Pal.of("polished_blackstone_wall")); }
        });
    }

    /** 停泊した大型船。甲板へは渡り板、船倉へは階段。甲板にコンテナ、船尾に船橋 */
    private void ship(int z1, int z2, String funnel) {
        int x1 = 240, x2 = 269, mid = (x1 + x2) / 2, len = z2 - z1;
        area(x1, z1, x2, z2, (c, x, z) -> {
            int t = z - z1, in = half(t, len);
            if (x < x1 + in || x > x2 - in) return;
            boolean wall = x < x1 + in + 1 || x > x2 - in - 1 || half(t - 1, len) > x - x1 || half(t - 1, len) > x2 - x || half(t + 1, len) > x - x1 || half(t + 1, len) > x2 - x;
            for (int y = 56; y <= DK; y++) {
                short s = y <= 62 ? Pal.pick(KEEL, x, y, z) : y == 65 && wall ? WHITE : Pal.pick(HULL, x, y, z);
                c.set(x, y, z, wall || y <= 59 ? s : Pal.AIR);
            }
            c.set(x, DK, z, Pal.pick(DECK, x, DK, z));
            if (wall) { c.set(x, DK + 1, z, t % 4 == 0 ? WHITE : BARS); }
            else if (t % 18 == 9 && (x == mid - 6 || x == mid + 6)) c.set(x, 65, z, Pal.of("lantern[hanging=true]"));
            // 船倉の隔壁と荷
            if (!wall && t % 30 == 0 && Math.abs(x - mid) > 3) box(c, x, 60, z, x, 66, z, Pal.of("gray_terracotta"));
            if (!wall && t % 30 > 8 && t % 30 < 15 && (x - x1) % 9 == 5 && t > 24 && t < len - 30) box(c, x, 60, z, x, 61, z, Pal.of("barrel[facing=up]"));
        });
        // 船倉への階段(甲板の開口)
        for (int z0 : new int[]{z1 + 34, z2 - 46}) area(mid - 2, z0 - 1, mid + 2, z0 + 9, (c, x, z) -> {
            int k = z - z0;
            if (Math.abs(x - mid) == 2) { if (k >= 0 && k < 9) c.set(x, DK + 1, z, BARS); return; }
            if (k < 0 || k > 7) return;
            for (int y = 60; y <= DK - k - 1; y++) c.set(x, y, z, GRAY);
            for (int y = DK - k; y <= DK + 3; y++) c.set(x, y, z, Pal.AIR);
            if (k < 8) c.set(x, DK - k, z, Pal.of("stone_brick_stairs[facing=north]"));
        });
        // 甲板のコンテナ
        for (int z = z1 + 48; z + 12 < z2 - 34; z += 17) for (int x : new int[]{x1 + 3, x1 + 9, x1 + 18, x1 + 24}) {
            int k = hash2(x, z);
            if (k % 5 == 0) continue;
            box3(x, DK + 1, z, false, 1 + k / 7 % 2, k);
        }
        // 船橋と煙突
        draw(x1 + 4, DK, z2 - 26, 22, 14, 0, 3, p -> {
            House.draw(p, 22, 14, 4, Styles.PLANT, 0);
            p.fill(-4, 16, 0, 25, 16, 2, Pal.of("smooth_stone")); p.fill(-4, 17, 0, 25, 17, 0, BARS);
            p.fill(16, 17, 8, 19, 24, 11, Pal.of(funnel + "_concrete")); p.fill(16, 23, 8, 19, 23, 11, WHITE); p.fill(17, 24, 9, 18, 24, 10, Pal.AIR);
            p.fill(8, 17, 6, 8, 26, 6, BARS); p.set(8, 27, 6, Pal.of("shroomlight"));
        });
        // 前檣
        area(mid, z1 + 14, mid, z1 + 14, (c, x, z) -> { for (int y = DK + 1; y < DK + 16; y++) c.set(x, y, z, BARS); c.set(x, DK + 16, z, Pal.of("sea_lantern")); });
        // 渡り板。岸から 1 段で甲板へ
        for (int zz : new int[]{z1 + 40, (z1 + z2) / 2, z2 - 36}) area(SHORE + 1, zz, x1 + 1, zz + 2, (c, x, z) -> {
            int y = Math.min(DK, 66 + (x - SHORE) / 3 + 0);
            c.set(x, y, z, Pal.of("spruce_planks"));
            for (int v = y + 1; v <= DK + 3; v++) c.set(x, v, z, Pal.AIR);
        });
    }
    private static int half(int t, int len) { return t < 0 || t > len ? 99 : t < 28 ? (28 - t) * 13 / 28 : t > len - 8 ? (t - len + 8) / 2 : 0; }

    /** 長さ 12・幅 3・高さ 3 のコンテナを n 段。alongX で向き。k で色と中の状態 */
    private void box3(int x, int y, int z, boolean alongX, int n, int k) {
        int w = alongX ? 12 : 3, d = alongX ? 3 : 12;
        area(x, z, x + w - 1, z + d - 1, (c, wx, wz) -> {
            int a = alongX ? wx - x : wz - z, b = alongX ? wz - z : wx - x;
            for (int f = 0; f < n; f++) {
                int q = Pal.hash(k, f, 7), y0 = y + f * 3;
                String col = BOX[q % BOX.length];
                short s = Pal.of(col + (a % 2 == 0 ? "_concrete" : "_terracotta"));
                boolean open = f == 0 && q / 13 % 4 == 0;
                for (int v = 0; v < 3; v++) c.set(wx, y0 + v, wz, open && b == 1 && v < 2 ? Pal.AIR : s);
                if (!open && (a == 0 || a == 11) && b == 1) c.set(wx, y0 + 1, wz, Pal.of("iron_block"));
                if (open && a == 6 && b == 0) c.set(wx, y0 + 1, wz, s);
            }
        });
    }

    /** 岸壁の門型クレーン。脚は道をまたぎ、腕は船の上まで */
    private void crane(int zc) {
        int a = 198, b = 226, top = 92;
        for (int x : new int[]{a, b}) for (int s : new int[]{-1, 1}) mark(x - 1, zc + s * 8 - 1, x + 1, zc + s * 8 + 1, BUILD);
        short c1 = Pal.of("orange_concrete"), c2 = Pal.of("red_concrete");
        piece(a - 6, zc - 10, 272, zc + 10, c -> {
            for (int x : new int[]{a, b}) {
                for (int s : new int[]{-1, 1}) { box(c, x - 1, 67, zc + s * 8 - 1, x + 1, 68, zc + s * 8 + 1, GRAY); box(c, x, 69, zc + s * 8, x, top, zc + s * 8, c1); }
                box(c, x, 78, zc - 8, x, 78, zc + 8, c2); box(c, x, top, zc - 8, x, top, zc + 8, c2);
                for (int k = 0; k < 13; k++) c.set(x, 79 + k, zc - 6 + k, BARS);
            }
            for (int s : new int[]{-1, 1}) box(c, a, top, zc + s * 8, b, top, zc + s * 8, c2);
            box(c, a - 4, top + 1, zc - 2, 270, top + 1, zc + 2, Pal.of("smooth_stone_slab[type=top]"));
            for (int s : new int[]{-2, 2}) box(c, a - 4, top + 2, zc + s, 270, top + 2, zc + s, BARS);
            box(c, a + 6, top + 2, zc - 2, a + 12, top + 5, zc + 2, WHITE); box(c, a + 7, top + 2, zc - 1, a + 11, top + 4, zc + 1, Pal.AIR);
            box(c, a + 6, top + 2, zc, a + 6, top + 3, zc, Pal.AIR); box(c, a + 12, top + 2, zc, a + 12, top + 3, zc, Pal.AIR);
            for (int x = a + 2; x <= 270; x++) { int q = x < b ? top + 2 + (x - a - 2) / 2 : top + 14 - (x - b) * 12 / 44; c.set(x, q, zc, BARS); }
            box(c, b, top + 2, zc, b, top + 14, zc, c1);
            box(c, 254, top - 16, zc, 254, top, zc, Pal.of("iron_chain"));
            box(c, 252, top - 17, zc - 3, 256, top - 17, zc + 3, YELLOW);
            for (int y = 67; y <= top + 1; y++) c.set(a - 1, y, zc + 8, Pal.of("ladder[facing=west]"));
            box(c, a, 67, zc + 8, a, 68, zc + 8, GRAY);
            box(c, a - 4, top + 1, zc + 2, a - 1, top + 1, zc + 8, Pal.of("smooth_stone_slab[type=top]"));
            c.set(a - 1, top + 1, zc + 8, Pal.of("ladder[facing=west]"));
        });
    }

    private void shed(String name, int x, int z, int w, int d, int rot, int k) {
        String[][] col = {{"white_concrete*4", "blue_concrete"}, {"bricks*4", "gray_concrete"}, {"light_gray_terracotta*4", "orange_concrete"}, {"cyan_terracotta*4", "light_gray_concrete"}, {"yellow_terracotta*3", "red_terracotta"}};
        String[] c = col[Math.floorMod(k, col.length)];
        site(name, x, z, w, d, rot, 1, p -> House.hall(p, w, d, 8, Pal.mix(c[0], "light_gray_concrete"), Pal.mix("stone_bricks"), Pal.mix(c[1]), k % 4 == 3, true));
    }

    /** 旗Aの倉庫街と南の対になる倉庫 */
    private void warehouses() {
        int k = 0;
        for (int x : new int[]{-206, -180, -112}) for (int z : new int[]{-192, -132}) shed(null, x, z, 18, 30, 0, k++);
        for (int z : new int[]{-204, -130}) shed(null, -144, z, 26, 16, 1, k++);
        for (int x : new int[]{-58, -28, 30, 60}) { shed(null, x, -194, 20, 28, 0, k++); shed(null, x, 194, 20, 28, 0, k++); }
        for (int x : new int[]{-200, -172, -116}) shed(null, x, 82, 20, 30, 0, k++);
        for (int x : new int[]{-200, -172, -116}) shed(null, x, -82, 20, 30, 0, k++);
        for (int[] a : new int[][]{{-154, -150}, {-126, -150}, {-140, -164}, {-140, -136}}) prop(a[0], a[1], 3, 3, 0, Props::crates);
    }

    /** 旗B・Eの埠頭。荷捌きの上屋と、低く積んだコンテナ */
    private void piers() {
        for (int s : new int[]{-1, 1}) {
            int zc = s * 150;
            shed("荷捌き上屋", 108, zc - 26, 20, 30, 0, s + 2);
            shed("荷捌き上屋", 172, zc + 26, 20, 30, 0, s + 3);
            site("税関", 110, zc + 30, 18, 12, s > 0 ? 0 : 2, 1, p -> House.draw(p, 18, 12, 3, Styles.STATION, 0));
            site("詰所", 172, zc - 32, 12, 10, s > 0 ? 0 : 2, 1, p -> House.draw(p, 12, 10, 2, Styles.BRICK, 0));
            for (int[] a : new int[][]{{125, -6}, {153, -6}, {125, 8}, {153, 8}, {134, -38}, {150, 30}}) if (free(a[0], zc + a[1], a[0] + 11, zc + a[1] + 2, ROAD | BUILD | CLEAR | PROP)) { mark(a[0], zc + a[1], a[0] + 11, zc + a[1] + 2, PROP); box3(a[0], 67, zc + a[1], true, 1, hash2(a[0], zc + a[1])); }
        }
    }

    /** 引き込み線。貨車の列と信号所、貨物ホーム。北側には短い線が 2 本 */
    private void sidings() {
        for (int z : new int[]{122, 132, 142, 162, 172, 182}) {
            for (int x = -222; x <= -94; x++) {
                int k = i(x, z);
                if ((occ[k] & (ROAD | CLEAR | BUILD)) != 0) continue;
                for (int q = -2; q <= 2; q++) if ((occ[i(x, z + q)] & (ROAD | CLEAR)) == 0) paint(x, z + q, BALLAST);
                deco[k] = Pal.of("rail[shape=east_west]");
            }
            for (int x = -214 + hash2(z, 1) % 20; x < -100; x += 16 + hash2(x, z) % 22) { int q = hash2(x, z) / 7 % 3; prop(x, z, 4, 11, 1, BUILD | CLEAR | PROP, p -> Props.wagon(p, q)); }
        }
        site("信号所", -102, 152, 9, 9, 3, 0, p -> House.draw(p, 9, 9, 3, Styles.BRICK, 0));
        site("機関庫", -200, 204, 40, 14, 0, 0, p -> House.hall(p, 40, 14, 8, Pal.mix("bricks*4", "granite"), Pal.mix("stone_bricks"), Pal.mix("deepslate_tiles"), true, true));
        site("貨物事務所", -124, 204, 20, 12, 0, 0, p -> House.draw(p, 20, 12, 3, Styles.STATION, 0));
        prop(-170, 151, 30, 5, 0, p -> Works.platform(p, 30));
        for (int x = -196; x < -100; x += 24) prop(x, 112, 9, 4, 0, p -> { p.fill(0, 1, 0, 8, 1, 3, Pal.of("spruce_planks")); Props.crates(p.at(2, 1, 0, 0)); });
    }

    /** 旗Fの貯油所。土手に囲まれた円筒タンクと配管 */
    private void depot() {
        for (int z = -48; z <= 48; z++) for (int x = -222; x <= -94; x++) if ((occ[i(x, z)] & (ROAD | CLEAR)) == 0) paint(x, z, OIL);
        for (int x : new int[]{-212, -156, -130, -106}) for (int z : new int[]{-32, 30}) site(null, x, z, 17, 17, 0, 1, p -> Props.oilTank(p, 8, 9 + p.rnd(1, 1, 1, 4), p.rnd(2, 1, 1, 3) == 0 ? "light_gray" : "white", p.rnd(3, 1, 1, 6) == 0));
        site("ポンプ室", -185, -36, 14, 12, 2, 0, p -> House.draw(p, 14, 12, 2, Styles.PLANT, 1));
        site("ポンプ室", -185, 36, 14, 12, 0, 0, p -> House.draw(p, 14, 12, 2, Styles.PLANT, 0));
        for (int x = -224; x < -110; x += 34) for (int z : new int[]{-46, 8, 44}) prop(x + 14, z, 30, 4, 0, p -> Works.pipes(p, 30));
        for (int[] a : new int[][]{{-196, -12}, {-172, 12}, {-166, -10}, {-202, 10}}) prop(a[0], a[1], 7, 2, 1, p -> Props.jersey(p, 7));
    }

    /** 港の西の街。作業員の宿舎と事務所 */
    private void offices() {
        for (int x : new int[]{-308, -274, -256}) for (int z = -256; z <= 256; z += 20) {
            int k = hash2(x, z);
            if (k % 9 == 0) { prop(x, z, 3, 9, k % 2, p -> Props.truck(p, false)); continue; }
            site(null, x, z, 12 + k % 3, 11 + k / 3 % 3, x < -290 ? 1 : 3, 1, p -> House.draw(p, 12 + k % 3, 11 + k / 3 % 3, 2 + k / 7 % 2, k % 3 == 0 ? Styles.PANEL : k % 3 == 1 ? Styles.BRICK : Styles.shop(k / 11 % 6), k / 13 % 5 == 0 ? 1 : 0));
        }
        for (int s : new int[]{-1, 1}) for (int x = -216; x <= 216; x += 24) {
            int k = hash2(x, s);
            if (Math.abs(x) < 110) continue;
            site(null, x, s * 244, 16, 12, s > 0 ? 0 : 2, 1, p -> House.draw(p, 16, 12, 2 + k % 2, k % 2 == 0 ? Styles.PLANT : Styles.PANEL2, 0));
            site(null, x, s * 274, 18, 14, s > 0 ? 0 : 2, 1, p -> House.hall(p, 18, 14, 7, Pal.mix("light_gray_concrete*3", "andesite"), Pal.mix("stone_bricks"), Pal.mix(k % 3 == 0 ? "blue_concrete" : "gray_concrete"), false, true));
        }
    }

    /** 灯台と管理棟、港の高い照明塔 */
    private void landmarks() {
        site("港の管制塔", 182, -54 + 22, 11, 11, 3, 0, p -> Works.control(p, 24));
        site("港湾局", 112, 24, 26, 16, 3, 1, p -> House.draw(p, 26, 16, 4, Styles.white(0), 0));
        site("港湾局", 112, -28, 26, 16, 3, 1, p -> House.draw(p, 26, 16, 3, Styles.BRICK, 0));
        for (int x : new int[]{-94, 94, 196}) for (int z : new int[]{-196, -62, 62, 196}) prop(x, z, 3, 3, 0, BUILD | CLEAR | PROP, p -> {
            p.fill(1, 1, 1, 1, 18, 1, Pal.of("light_gray_concrete")); p.fill(0, 19, 0, 2, 19, 2, GRAY); for (int a = 0; a < 3; a++) { p.set(a, 18, 0, Pal.of("sea_lantern")); p.set(a, 18, 2, Pal.of("sea_lantern")); }
        });
    }

    /** コンテナの迷路。16 ブロックの枡ごとに向きを変えて積み、通路は 4 ブロック前後 */
    private void maze() {
        yard(-82, -196 + 92, 80, 102);
        yard(96, -96, 194, 96);
        yard(-82, -176, 80, -112);
        yard(-82, 112, 80, 176);
        yard(16, -218, 80, -212);
        for (int s : new int[]{-1, 1}) { yard(96, s > 0 ? 190 : -218, 194, s > 0 ? 218 : -190); }
    }

    private void yard(int x1, int z1, int x2, int z2) {
        for (int gz = z1; gz + 12 <= z2 + 1; gz += 15) for (int gx = x1; gx + 12 <= x2 + 1; gx += 15) {
            int k = hash2(gx, gz);
            boolean alongX = k % 2 == 0;
            for (int j = 0; j < 2; j++) {
                int q = hash2(gx + j * 31, gz - j * 17), x = gx + (alongX ? 0 : j * 7 + 1), z = gz + (alongX ? j * 7 + 1 : 0);
                if (q % 9 == 0 || !free(x, z, x + (alongX ? 11 : 2), z + (alongX ? 2 : 11), ROAD | BUILD | CLEAR | PROP)) continue;
                mark(x, z, x + (alongX ? 11 : 2), z + (alongX ? 2 : 11), PROP);
                int n = q / 11 % 7 < 3 ? 1 : q / 11 % 7 < 5 ? 2 : 3;
                box3(x, 67, z, alongX, n, q);
                if (n == 1 && q / 5 % 3 == 0) {          // 上がる足場
                    int sx = alongX ? x + 3 : x + 3, sz = alongX ? z + 3 : z + 3;
                    if (free(sx, sz, sx, sz, ROAD | BUILD | CLEAR)) area(sx, sz, sx, sz, (c, a, b) -> c.set(a, 67, b, Pal.of("barrel[facing=up]")));
                }
            }
        }
    }

    private void cover() {
        for (int x : new int[]{-230, -86, 0, 86, 206}) along(24, 3, false, (px, pz, r) -> {
            switch (rnd.nextInt(6)) {
                case 0 -> prop(px, pz, 3, 9, 0, BUILD | CLEAR | PROP, p -> Props.truck(p, rnd.nextBoolean()));
                case 1 -> prop(px, pz, 2, 7, 1, BUILD | CLEAR | PROP, p -> Props.jersey(p.at(1, 0, 0, 1), 7));
                case 2 -> prop(px, pz, 3, 6, 0, BUILD | CLEAR | PROP, p -> Props.car(p, true));
                default -> { }
            }
        }, x, -220, x, 220);
        for (int gz = -212; gz <= 212; gz += 13) for (int gx = -222; gx <= 222; gx += 13) {
            int x = gx + rnd.nextInt(-3, 4), z = gz + rnd.nextInt(-3, 4), rot = rnd.nextInt(4);
            switch (rnd.nextInt(8)) {
                case 0 -> prop(x, z, 3, 3, rot, Props::crates);
                case 1 -> prop(x, z, 3, 3, rot, Props::barrels);
                case 2 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 3 -> prop(x, z, 7, 2, rot, p -> Props.jersey(p, 7));
                case 4 -> prop(x, z, 6, 2, rot, p -> Props.hesco(p, 6, 2));
                default -> { }
            }
        }
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (b != def.blue() && b != def.red())
            for (int q : new int[]{-1, 1}) prop(b.x() + q * 11, b.z(), 3, 9, 0, p -> Props.truck(p, false));
        for (int s : new int[]{-1, 1}) for (int x = -200; x <= 200; x += 20) if (Math.abs(x) > 100) prop(x, s * 258, 7, 2, 0, p -> Props.hesco(p, 7, 2));
        for (int k = 0; k < 120; k++) { int x = rnd.nextInt(-396, -240), z = rnd.nextInt(-396, 396); prop(x, z, 1, 1, 0, p -> Props.round(p, "oak_log", "oak_leaves", 3, 2.6)); }
    }
}
