package work.maiotanet.modernwarfare.maps;

import java.util.function.Consumer;

/** 東地中海の岸辺。南に浜と遊歩道と港、西に白い街、中央を南北に走る壁と検問所、北の丘に旧市街、東に温室と果樹園、北東の丘に迎撃陣地 */
final class Levant extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("cyan_terracotta*6", "gray_concrete*3"), Pal.mix("smooth_stone*3", "smooth_sandstone*2"), 1, Pal.of("white_concrete"));
    private static final Pave STREET = new Pave(Pal.mix("cyan_terracotta*6", "gray_concrete*3"), Pal.mix("smooth_sandstone*3", "cut_sandstone"), 2, (short) 0);
    private static final Pave TRACK = new Pave(Pal.mix("packed_mud*3", "coarse_dirt*2", "smooth_sandstone"), Pal.mix("coarse_dirt", "sand"), 1, (short) 0);
    private static final short[] MUD = Pal.mix("packed_mud*2", "coarse_dirt*2"), BANK = Pal.mix("sand*2", "coarse_dirt*2", "sandstone"), TILES = Pal.mix("smooth_sandstone*4", "cut_sandstone*2", "white_terracotta"), PROM = Pal.mix("smooth_quartz*2", "smooth_sandstone*2"), YARD = Pal.mix("smooth_stone*4", "light_gray_concrete*2", "andesite"), GRAVEL = Pal.mix("gravel*3", "coarse_dirt*2", "sand");
    private static final short[] FIELDSTONE = Pal.mix("sandstone*3", "cobblestone*2", "smooth_sandstone", "calcite"), CONC = Pal.mix("light_gray_concrete*4", "smooth_stone*2", "andesite"), ROCK = Pal.mix("calcite*2", "sandstone*3", "stone", "smooth_sandstone"), COBBLE = Pal.mix("smooth_sandstone*3", "sandstone*2", "cobblestone", "packed_mud");
    /** 壁の x。北の旧市街では西へ折れて NWALL を通る */
    private static final int WALL = 24, NWALL = -26, JOG = -100;
    /** 主な道。0=中央 1=南 2=北 3=北の外周 4=海沿い 5=中北 6=中南 */
    private static final int[][] WAYS = {
            {-266, 0, -215, -6, -170, 10, -125, 4, -60, 4, -20, 8, 62, 8, 125, 4, 170, 10, 215, -6, 266, 0},
            {-266, 40, -228, 72, -207, 130, -190, 150, -110, 150, -60, 160, -30, 166, 30, 166, 60, 160, 108, 128, 194, 128, 207, 118, 228, 72, 266, 40},
            {-266, -40, -228, -72, -207, -112, -190, -120, -110, -120, -60, -150, -30, -163, 30, -163, 60, -150, 106, -116, 126, -108, 190, -108, 207, -102, 228, -72, 266, -40},
            {-207, -112, -224, -170, -192, -236, -90, -248, 0, -248, 90, -248, 192, -236, 224, -170, 207, -102},
            {-207, 130, -224, 172, -205, 196, -95, 198, -62, 206, -30, 211, 60, 211, 95, 205, 205, 202, 224, 165, 207, 118},
            {-228, -72, -150, -62, -95, -80, -43, -78, 0, -80, 54, -78, 95, -80, 150, -62, 228, -72},
            {-228, 72, -152, 78, -95, 64, -41, 72, 54, 72, 95, 64, 152, 78, 228, 72}};

    /** 地図の定義。旗は A〜G の順 */
    static MapDef def() {
        java.util.List<MapDef.Flag> f = java.util.List.of(Maps.flag("A", "海辺の遊歩道", -150, 172, 24), Maps.flag("B", "白い集合住宅", -150, -140, 24), Maps.flag("C", "検問所", 4, 8, 22),
                Maps.flag("D", "温室農場", 150, 150, 24), Maps.flag("E", "迎撃陣地", 148, -140, 24),
                Maps.flag("F", "丘の旧市街", 0, -190, 24), Maps.flag("G", "港の市場", 0, 190, 24));
        return Maps.def("levant", "地中海の岸辺", "白い街並みと海辺の港、コンクリートの壁、丘の旧市街、温室と果樹園、迎撃陣地", f, Maps.Edge.WEST, Maps.Edge.EAST,
                new MapDef.Base(-98, 22, 90, 7), new MapDef.Base(-80, -14, -90, 7), new MapDef.Base(88, -14, 90, 7), new MapDef.Base(98, 22, -90, 7),
                "沿岸都市", "壁の一帯", "農地と丘", 3500, false, "SMOOTH_SANDSTONE");
    }

    Levant(MapDef d) { super(d, 62, "stone", 71004); }

    private static double near(double x, double c, double r) { return 1 - ease(Math.abs(x - c) / r); }

    @Override public double land(int x, int z) {
        double coast = 264 + 5 * noise(x / 46.0, 3, 81) - 30 * near(x, -150, 80) - 26 * near(x, 0, 85) - z;
        double h = 66 + fbm(x, z, 60, 3, 83) * 3.2;
        h += 14 * Math.min(1, 1.35 * bump(x, z, 152, -146, 82, 66)) + 12 * Math.min(1, 1.4 * bump(x, z, 0, -192, 105, 72));
        for (int s = -1; s <= 1; s += 2) {
            h += 6 * bump(x, z, s * 72, -40, 30, 24) + 6 * bump(x, z, s * 76, 108, 32, 24) + 7 * bump(x, z, s * 236, -205, 48, 60) + 5 * bump(x, z, s * 190, 40, 30, 22) + 5 * bump(x, z, s * 246, 118, 26, 44) + 8 * bump(x, z, s * 100, -300, 70, 40);
            // 涸れ川。歩兵が身を隠して南北へ動ける
            double w = 97 + 8 * Math.sin(z / 37.0) + 3 * noise(z / 16.0, s, 89);
            h = Math.max(Math.min(h, 64), h - 3.2 * near(x, s * w, 9) * ease((z + 236) / 20.0) * ease((132 - z) / 20.0));
        }
        double r = ridge(x, z, 90, 4, 85), out = ease((Math.abs(x) - 355) / 90.0) + ease((-z - 335) / 90.0);
        h += Math.min(1.4, out) * (12 + 44 * r);
        if (coast < 0) return Math.max(46 + 3 * noise(x / 30.0, z / 30.0, 87), 61.7 + coast * 0.16);
        if (coast < 16) h = 61.7 + (h - 61.7) * ease((coast + 1) / 17);
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 1000;
        double n = noise(x / 40.0, z / 40.0, 91) * 0.5 + noise(x / 10.0, z / 10.0, 92) * 0.35 + (r % 100 - 50) / 240.0;
        s.sub = Pal.of("dirt");
        if (h <= 64 && z > 205 || h < sea) { s.top = Pal.of(h < 54 && n > 0.2 ? "gravel" : "sand"); s.sub = Pal.of("sandstone"); if (h > sea && r < 15) s.deco = Pal.of("short_dry_grass"); return; }
        if (slope > 1) { s.top = Pal.of(r < 500 ? "calcite" : r < 800 ? "sandstone" : "smooth_sandstone"); s.sub = Pal.of("sandstone"); return; }
        double dry = n + bump(x, z, 152, -146, 120, 110) * 0.5 + bump(x, z, 0, -200, 120, 90) * 0.3 + ease((x - 210) / 110.0) * 0.4;
        s.top = Pal.of(dry > 0.5 ? r % 3 == 0 ? "sandstone" : "sand" : dry > 0.2 ? "coarse_dirt" : "grass_block");
        if (s.top == Pal.of("grass_block")) s.deco = r < 240 ? Pal.of("short_grass") : r < 330 ? Pal.of("tall_dry_grass") : r < 360 ? Pal.of("bush") : r < 372 ? Pal.of("poppy") : 0;
        else s.deco = r < 60 ? Pal.of("short_dry_grass") : r < 90 ? Pal.of("tall_dry_grass") : r < 100 ? Pal.of("dead_bush") : 0;
        if (s.top == Pal.of("sand")) s.sub = Pal.of("sandstone");
    }

    @Override public void build() {
        prepare(66, 66, 66, 67, 66, 66, 80, 78, 65);
        flat(-150, -136, 44, 42, 67, 14); flat(-150, 172, 52, 26, 66, 10); flat(150, 152, 40, 32, 66, 10); flat(4, 8, 30, 20, 66, 12);
        flat(0, -188, 58, 38, 78, 24); flat(0, 186, 62, 24, 65, 12); flat(0, 224, 68, 13, 65, 3);
        basin();
        for (int k = 0; k < 3; k++) way(MAIN, 7, 8, 9, WAYS[k]);
        way(STREET, 7, 5, 9, WAYS[4]); way(TRACK, 7, 6, 12, WAYS[3]);
        for (int k = 5; k < 7; k++) way(TRACK, 7, 6, 9, WAYS[k]);
        // 旗をつなぐ南北の道
        for (int s = -1; s <= 1; s += 2) { way(STREET, 7, 6, 9, s * 150, s < 0 ? -120 : -108, s * 150, -62, s * 141, -30, s * 146, 6); way(STREET, 7, 6, 9, s * 146, 6, s * 158, 42, s * 152, 78, s * 150, s < 0 ? 150 : 128); }
        way(MAIN, 7, 6, 9, -34, 7, -43, -78, -46, -156); way(MAIN, 7, 6, 9, -34, 7, -41, 72, -46, 163);
        way(MAIN, 7, 6, 9, 62, 8, 54, -78, 46, -157); way(MAIN, 7, 6, 9, 62, 8, 54, 72, 46, 163);
        // 白い街の通り
        for (int x : new int[]{-174, -124}) road(STREET, 7, x, -180, x, -84);
        road(STREET, 7, -174, -162, -124, -162); road(STREET, 5, -150, -120, -150, -136); way(TRACK, 7, 6, 9, -174, -180, -178, -238); way(TRACK, 7, 6, 9, -124, -180, -118, -246);
        // 海辺・農場
        way(STREET, 7, 4, 9, -126, 150, -122, 198); road(STREET, 5, -150, 150, -150, 168); road(STREET, 5, 0, 166, 0, 186);
        way(TRACK, 7, 6, 9, 126, 128, 126, 178, 128, 203); way(TRACK, 7, 6, 9, 186, 128, 184, 178, 184, 202); way(TRACK, 5, 6, 9, 126, 178, 184, 178); way(TRACK, 5, 6, 9, 150, 128, 150, 146);
        // 迎撃陣地の丘
        way(TRACK, 7, 6, 12, 126, -108, 118, -134, 124, -166, 150, -180, 178, -166, 184, -134, 182, -108); way(TRACK, 5, 6, 12, 119, -138, 148, -140, 183, -138); way(TRACK, 7, 6, 12, 150, -180, 152, -240);
        // 旧市街の坂と路地
        way(TRACK, 7, 6, 12, 0, -163, 0, -186); way(TRACK, 7, 6, 12, -64, -152, -72, -190, -60, -246); way(TRACK, 7, 6, 12, 64, -148, 72, -190, 60, -246);
        reserve();
        for (int z : new int[]{-36, 42}) underpass(z);
        wall();
        checkpoint(); junction();
        coast(); harbour();
        blocks();
        oldTown();
        farm();
        battery();
        between();
        dress();
        fill();
    }

    // ---- 部品 ----
    /** 既存の一帯をまとめて動かすためのずれ */
    private int ox, oz;
    private void at(int x, int z) { ox = x; oz = z; }
    private void s(String n, int x, int z, int w, int d, int rot, int gap, Consumer<Pen> f) { site(n, x + ox, z + oz, w, d, rot, gap, f); }
    private void q(int x, int z, int w, int d, int rot, Consumer<Pen> f) { prop(x + ox, z + oz, w, d, rot, f); }
    /** 家の一覧 {x, z, 幅, 奥行, 向き, 階数, 損傷} */
    private void homes(String n, House.Style[] st, int[][] l) { int k = 0; for (int[] a : l) { House.Style t = st[k++ % st.length]; s(n, a[0], a[1], a[2], a[3], a[4], 1, p -> House.draw(p, a[2], a[3], a[5], t, a[6])); } }
    private static final House.Style[] WHITE = {Styles.white(0), Styles.white(2), Styles.white(1), Styles.white(3)}, OLD = {Styles.SAND, Styles.white(2), Styles.SAND, Styles.MUD};

    /** 地面に沿う石垣。道と建物をよけ、所々に切れ目がある */
    private void stones(int x1, int z1, int x2, int z2, int hh, short[] m) {
        int gap = 5 + rnd.nextInt(6), n = 0;
        for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            if (++n % 12 >= gap % 10 && n % 12 < gap % 10 + 2 || !free(x, z, x, z, ROAD | BUILD | CLEAR | PROP) || y(x, z) <= sea) continue;
            int a = x, b = z, up = hh - (Pal.hash(x, 6, z) % 7 == 0 ? 1 : 0);
            occ[i(x, z)] |= PROP;
            piece(x, z, x, z, c -> { int g = h[i(a, b)]; for (int v = 1; v <= up; v++) c.set(a, g + v, b, Pal.pick(m, a, g + v, b)); });
        }
    }
    /** 四角い囲い。中心と半幅 */
    private void yard(int cx, int cz, int hx, int hz, int hh, short[] m) {
        stones(cx - hx, cz - hz, cx + hx, cz - hz, hh, m); stones(cx - hx, cz + hz, cx + hx, cz + hz, hh, m); stones(cx - hx, cz - hz + 1, cx - hx, cz + hz - 1, hh, m); stones(cx + hx, cz - hz + 1, cx + hx, cz + hz - 1, hh, m);
    }
    private static void boulder(Pen p, int w, int hh) {
        double c = (w - 1) / 2.0;
        for (int x = 0; x < w; x++) for (int z = 0; z < w; z++) for (int v = 0; v <= hh; v++) if (Math.hypot(Math.hypot(x - c, z - c) / (c + 0.5), v / (hh + 0.6)) < 1 - p.rnd(x, v, z, 10) / 60.0) p.mix(x, v, z, ROCK);
    }
    private void rock(int x, int z) { int w = rnd.nextInt(3, 7), hh = rnd.nextInt(2, 4); prop(x, z, w, w, 0, p -> boulder(p, w, hh)); }
    private void olive(int x, int z) { boolean o = noise(x / 40.0, z / 40.0, 98) > 0; prop(x, z, 1, 1, 0, p -> Props.round(p, o ? "oak_log" : "acacia_log", o ? "flowering_azalea_leaves" : "azalea_leaves", 3, 2.3)); }
    private void grove(int x1, int z1, int x2, int z2) { for (int z = z1; z <= z2; z += 6) for (int x = x1; x <= x2; x += 6) if (!nearFlag(x, z, 14) && Pal.hash(x, 8, z) % 9 > 0) olive(x, z); }
    /** 列柱の残る屋根つき市場。x 方向に n、奥行 6 */
    private static void arcade(Pen p, int n) {
        p.fill(0, 0, 0, n - 1, 0, 5, COBBLE);
        for (int x = 0; x < n; x += 4) for (int z : new int[]{0, 5}) { p.fill(x, 1, z, x, 3, z, Pal.of("cut_sandstone")); p.set(x, 4, z, Pal.of("chiseled_sandstone")); }
        for (int x = 0; x < n; x++) for (int z = 0; z < 6; z++) if (p.rnd(x / 3, 5, z / 3, 6) > 0) p.set(x, 5, z, Pal.of("smooth_sandstone_slab"));
        for (int x = 2; x < n - 1; x += 4) { p.set(x, 1, 3, Pal.of("barrel[facing=up]")); if (x % 8 == 2) p.set(x + 1, 1, 3, Pal.of("hay_block")); }
    }
    private static void warehouse(Pen p, int w, int d, String trim) { House.hall(p, w, d, 8, Pal.mix("white_concrete*4", "light_gray_concrete"), Pal.mix(trim), Pal.mix("light_gray_concrete*3", "smooth_stone"), true, true); }

    // ---- 壁 ----
    private void wall() {
        wallRun(true, NWALL, -319, JOG, -282, -204, -128); wallRun(false, JOG, NWALL + 1, WALL, 0); wallRun(true, WALL, JOG + 1, 262, -58, 98, 124, 150, 190, 224);
        for (int[] a : new int[][]{{17, -46, 1}, {31, -92, 3}, {31, 28, 3}, {17, 62, 1}, {31, -20, 3}, {31, 84, 3}, {-33, -112, 1}, {-19, -234, 3}, {-33, -262, 1}, {17, 112, 1}}) site("壁の監視塔", a[0], a[1], 7, 7, a[2] == 1 ? 3 : 1, 1, Works::guard);
    }
    /** 壁を 12 ブロックずつ建てる。holes は崩れて歩いて抜けられる所の中心。南の港では取り壊しが進んでいる */
    private void wallRun(boolean vert, int at, int from, int to, int... holes) {
        for (int q0 = from; q0 <= to; q0 += 12) {
            int a = q0, e = Math.min(to, q0 + 11), y = Math.min(y(vert ? at : a, vert ? a : at), y(vert ? at : e, vert ? e : at)), h1 = hash2(a, 7) % 9;
            boolean low = vert && a > 128;
            piece(vert ? at - 1 : a, vert ? a : at - 1, vert ? at + 1 : e, vert ? e : at + 1, c -> {
                for (int q = a; q <= e; q++) {
                    int x = vert ? at : q, z = vert ? q : at, d = 99;
                    if ((occ[i(x, z)] & ROAD) != 0 || h[i(x, z)] < sea) continue;
                    for (int o : holes) d = Math.min(d, Math.abs(q - o));
                    int g = h[i(x, z)], b = Math.min(y, g), up = d < 2 ? 0 : d < 5 ? 1 + Pal.hash(q, 4, at) % 2 : low ? 2 + Pal.hash(q / 3, 1, 5) % 4 : h1 == 5 ? 4 + Pal.hash(q, 1, 1) % 3 : 7, top = d < 5 || low ? g + up : Math.max(y, g - 2) + up;
                    for (int v = b - 1; v <= top; v++) c.set(x, v, z, Pal.of(Math.floorMod(q, 4) == 0 || v == y + 4 ? "light_gray_concrete" : "smooth_stone"));
                    if (up == 7) { c.set(x, top + 1, z, Pal.of("iron_bars")); if (Math.floorMod(q, 12) == 5) c.set(x, g + 2, z, Pal.AIR); }
                }
            });
            for (int q = a; q <= e; q++) mark(vert ? at : q, vert ? q : at, vert ? at : q, vert ? q : at, BUILD);
        }
        for (int o : holes) for (int s = -1; s <= 1; s += 2) prop(vert ? at + s * 5 : o + 5, vert ? o + 5 : at + s * 5, 5, 5, 0, p -> Props.rubble(p, 2));
    }
    /** 壁の下をくぐる歩兵用の地下道。z から 3 ブロック幅 */
    private void underpass(int z) {
        flat(WALL, z + 1, 13, 5, Math.max(sea + 5, y(WALL, z + 1)), 6);
        int b = y(WALL, z + 1), f = b - 5;
        for (int x = WALL - 11; x <= WALL + 11; x++) for (int w = z; w < z + 3; w++) { int k = i(x, w); hf[k] = Math.min(b, f + Math.max(0, Math.abs(x - WALL) - 6)); paint(x, w, YARD); occ[k] |= ROAD | PROP | CLEAR; }
        piece(WALL - 11, z - 1, WALL + 11, z + 3, c -> {
            for (int x = WALL - 11; x <= WALL + 11; x++) for (int w = z - 1; w <= z + 3; w++) {
                boolean in = w >= z && w < z + 3; int d = Math.abs(x - WALL);
                if (!in) { for (int v = f; v < b; v++) c.set(x, v, w, Pal.pick(CONC, x, v, w)); if (d > 4) c.set(x, b + 1, w, Pal.of("smooth_stone_slab")); }
                else if (d <= 4) c.set(x, b, w, Pal.of(w == z + 1 && d % 4 == 2 ? "sea_lantern" : "smooth_stone"));
                if (in && d == 0) for (int v = b + 1; v <= b + 7; v++) c.set(x, v, w, Pal.of("smooth_stone"));
            }
        });
    }

    private void checkpoint() {
        paint(-16, -8, 22, 22, YARD); 
        for (int z = 5; z <= 11; z++) for (int x = -16; x < 23; x++) if ((occ[i(x, z)] & ROAD) != 0 && (occ[i(x, z)] & CLEAR) == 0) paint(x, z, Pal.mix("cyan_terracotta*6", "gray_concrete*3"));
        draw(17 - 3, 66, 0, 12, 17, 0, 3, Works::gate); for (int z : new int[]{0, 16}) for (int x : new int[]{15, 24}) mark(x, z, x, z, BUILD);
        site("検問事務所", 8, -14, 22, 12, 2, 1, p -> House.draw(p, 22, 12, 3, Styles.white(2), 1)); site("待合所", -4, 27, 24, 11, 0, 1, p -> House.draw(p, 24, 11, 2, Styles.PLANT, 2)); site("検査場", 40, 24, 15, 20, 1, 1, p -> House.hall(p, 15, 20, 8, Pal.mix("light_gray_concrete*4", "white_concrete"), Pal.mix("blue_concrete"), Pal.mix("light_gray_terracotta*3", "gray_concrete"), true, true)); site("兵舎", 42, -12, 20, 11, 2, 1, p -> House.draw(p, 20, 11, 2, Styles.white(2), 1));
        for (int[] a : new int[][]{{-10, 1, 0}, {-2, 0, 0}, {8, 0, 0}, {-8, 16, 0}, {2, 16, 0}, {11, 17, 0}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.jersey(p, 7));
        prop(10, 3, 5, 5, 1, Props::nest); prop(-12, 14, 5, 5, 3, Props::nest); prop(9, 14, 3, 7, 0, p -> Props.container(p, 0, true)); prop(-11, -3, 3, 9, 1, p -> Props.truck(p, true)); prop(-14, 19, 3, 6, 1, p -> Props.car(p, true)); prop(0, -4, 6, 2, 0, p -> Props.bags(p, 6)); prop(4, 14, 6, 2, 2, p -> Props.bags(p, 6));
        for (int x : new int[]{34, 48}) prop(x, 1, 8, 3, 1, p -> Props.teeth(p, 8));
        for (int x = -14; x < 20; x += 10) prop(x, 19, 1, 1, 0, Props::lamp);
    }

    /** 検問所のまわりの町 */
    private void junction() {
        at(0, 0);
        homes("検問所の町", WHITE, new int[][]{{-22, -22, 13, 11, 2, 2, 1}, {-50, -16, 14, 12, 1, 2, 2}, {-50, 24, 14, 12, 1, 3, 1}, {-20, 50, 18, 12, 0, 3, 1}, {2, 52, 13, 11, 0, 2, 2}, {6, -52, 18, 12, 2, 3, 1}, {-20, -52, 14, 12, 2, 2, 3},
                {44, -34, 13, 11, 1, 2, 2}, {44, 46, 14, 12, 1, 3, 1}, {76, 24, 13, 11, 3, 2, 1}, {72, -30, 14, 12, 3, 2, 2}, {42, -58, 14, 12, 1, 2, 1}, {-64, -30, 13, 11, 1, 2, 2}});
        for (int s = -1; s <= 1; s += 2) { int m = 14 + s * 14; prop(m + s * 30, -4, 7, 2, 1, p -> Props.bags(p, 7)); trench(MUD, BANK, 14 + s * 52, 30, 14 + s * 58, 40, 14 + s * 52, 52); trench(MUD, BANK, 14 + s * 50, -44, 14 + s * 56, -54, 14 + s * 52, -64); }
        stones(-30, 38, 10, 38, 2, FIELDSTONE); stones(-28, -38, 8, -38, 2, FIELDSTONE); stones(34, 60, 52, 60, 2, FIELDSTONE); stones(32, -46, 50, -46, 2, FIELDSTONE);
    }

    // ---- 海辺 ----
    private void coast() {
        for (int x = -212; x <= -84; x++) for (int z = 182; z <= 232; z++) if (y(x, z) >= 65 && top[i(x, z)] == 0) paint(x, z, Math.floorMod(x + (z / 3 % 2) * 2, 8) < 2 ? Pal.mix("light_gray_terracotta") : PROM);
        for (int x = -176; x <= -128; x++) for (int z = 156; z < 182; z++) if (top[i(x, z)] == 0 && Math.hypot(x + 150, z - 172) < 24) paint(x, z, TILES);
        at(0, 0);
        homes("海辺のホテル", new House.Style[]{Styles.white(0), Styles.white(1)}, new int[][]{{-186, 170, 32, 14, 1, 7, 1}, {-106, 170, 22, 13, 3, 5, 2}});
        homes("海辺の家", WHITE, new int[][]{{-168, 134, 20, 12, 2, 3, 1}, {-130, 132, 18, 12, 2, 3, 2}, {-104, 134, 13, 11, 2, 2, 1}, {-190, 132, 13, 11, 2, 2, 2}, {-166, 114, 14, 12, 1, 4, 1}, {-134, 112, 14, 12, 3, 2, 3}, {-110, 112, 14, 12, 0, 3, 1}, {-84, 134, 14, 12, 2, 2, 1}, {-86, 178, 13, 11, 3, 3, 1}, {-190, 110, 14, 12, 0, 2, 1}});
        homes("海の家", new House.Style[]{Styles.white(2)}, new int[][]{{-182, 210, 18, 11, 2, 1, 1}, {-104, 211, 18, 11, 2, 1, 2}});
        site("海の監視所", -208, 214, 7, 7, 2, 1, Works::guard);
        at(-80, 106);
        q(-76, 72, 7, 2, 2, p -> Props.bags(p, 7)); q(-64, 68, 7, 2, 1, p -> Props.bags(p, 7)); q(-70, 76, 5, 5, 2, Props::nest); q(-79, 59, 3, 3, 0, Props::crates); q(-66, 80, 3, 6, 1, p -> Props.car(p, true)); q(-82, 66, 7, 2, 3, p -> Props.bags(p, 7)); q(-58, 60, 3, 9, 0, p -> Props.truck(p, true));
        for (int x : new int[]{-78, -61}) q(x, 54, 5, 5, 0, p -> { p.ring(0, 1, 0, 4, 1, 4, Pal.mix("smooth_quartz")); p.fill(1, 1, 1, 3, 1, 3, Pal.of("light_blue_stained_glass")); p.fill(2, 1, 2, 2, 3, 2, Pal.of("smooth_quartz")); });
        String[] c1 = {"blue", "orange", "red"}, col = {"red", "blue", "yellow", "light_blue", "orange"};
        for (int x = -206; x < -88; x += 9) { prop(x, 204, 1, 1, 0, Props::palm); prop(x + 4, 190, 1, 1, 0, Props::palm); prop(x + 4, 219, 1, 1, 2, Props::lamp); if (x % 2 == 0) prop(x + 2, 213, 5, 4, 0, p -> Props.stall(p, c1[p.rnd(1, 1, 1, 3)])); else prop(x + 2, 217, 9, 1, 0, p -> p.fill(0, 1, 0, 8, 2, 0, TILES)); }
        for (int k = 0; k < 170; k++) { int x = rnd.nextInt(-290, 290), z = rnd.nextInt(218, 262); if (Math.abs(x) < 72 || x > -212 && x < -84 && z < 222) continue; if (k % 3 == 0) prop(x, z, 4, 2, 0, p -> { p.fill(0, 1, 0, 1, 1, 0, Pal.of("birch_slab")); p.set(3, 1, 0, Pal.of("barrel[facing=up]")); });
            else prop(x, z, 5, 5, 0, p -> { String a = col[p.rnd(1, 1, 1, 5)]; p.fill(2, 1, 2, 2, 3, 2, Pal.of("birch_fence")); for (int u = 0; u < 5; u++) for (int v = 0; v < 5; v++) if (Math.abs(u - 2) + Math.abs(v - 2) < 4) p.set(u, 4, v, Pal.of(((u + v) % 2 == 0 ? a : "white") + "_wool_slab")); p.fill(0, 1, 1, 0, 1, 2, Pal.of("birch_slab")); }); }
        for (int x : new int[]{-190, -118}) pier(x, 56);
        for (int[] a : new int[][]{{-230, 262}, {-165, 246}, {-100, 262}, {105, 268}, {183, 268}, {235, 270}}) draw(a[0], 62, a[1], 5, 11, 0, 1, Works::landing);
        for (int x = 92; x < 300; x += 26) { int a0 = x; piece(a0, 258, a0 + 5, 290, c -> { for (int z = 258; z < 288; z++) for (int a = a0; a < a0 + 4; a++) for (int v = 46; v <= 63 + Pal.hash(a, 1, z) % 2; v++) if (v < 63 || Pal.hash(a, 2, z) % 3 > 0) c.set(a, v, z, Pal.of(Pal.hash(a, v, z) % 3 == 0 ? "stone" : "andesite")); }); }
        for (int s = -1; s <= 1; s += 2) for (int x = 100; x < 290; x += 24) { int a = s * x; if (a > -212 && a < -84) continue; prop(a, 238, 7, 2, 2, p -> Props.bags(p, 7)); prop(a + 11, 228, 3, 3, 0, Props::hedgehog); stones(a - 4, 232, a + 4, 232, 2, FIELDSTONE); }
    }
    /** 板の桟橋。岸の高さが 65 になる所から n だけ海へ伸びる */
    private void pier(int x, int n) {
        int z = 205;
        while (y(x + 2, z) > 65) z++;
        int z0 = z, z1 = z + n;
        piece(x, z0, x + 5, z1, c -> { for (int w = z0; w <= z1; w++) for (int a = x; a < x + 5; a++) { c.set(a, 65, w, Pal.of("spruce_planks")); for (int v = 1; v < 4; v++) c.set(a, 65 + v, w, Pal.AIR); if (w % 6 == 0 && (a == x || a == x + 4)) { for (int v = 48; v < 65; v++) c.set(a, v, w, Pal.of("stripped_oak_log")); c.set(a, 66, w, Pal.of("spruce_fence")); if (w % 12 == 0) c.set(a, 67, w, Pal.of("lantern")); } } });
        for (int w = z0; w <= z1; w++) for (int a = x; a < x + 5; a++) { walkAt(a, w, 65); mark(a, w, a, w, BUILD); }
    }

    // ---- 港 ----
    /** 港の泊地を掘り、両側に防波堤を出す */
    private void basin() {
        for (int z = 238; z < 330; z++) for (int x = -76; x <= 76; x++) {
            int k = i(x, z), e = Math.abs(x);
            if (e <= 68) hf[k] = Math.min(hf[k], 53);
            if (e >= 61 && e <= 67 && z < 306) { hf[k] = 65; paint(x, z, e == 61 || e == 67 ? ROCK : YARD); }
        }
        for (int z = 213; z < 238; z++) for (int x = -68; x <= 68; x++) paint(x, z, z == 237 ? Pal.mix("yellow_concrete") : YARD);
    }
    private void harbour() {
        for (int z = 172; z < 208; z++) for (int x = -46; x <= 46; x++) if (top[i(x, z)] == 0) paint(x, z, TILES);
        at(0, 0);
        site("魚市場", -36, 188, 20, 22, 1, 1, p -> warehouse(p, 20, 22, "blue_concrete")); site("青果市場", 38, 188, 20, 22, 3, 1, p -> warehouse(p, 20, 22, "green_concrete"));
        homes("港の町", new House.Style[]{Styles.white(0), Styles.shop(0), Styles.white(2), Styles.shop(2)}, new int[][]{{-2, 146, 26, 12, 2, 3, 1}, {-28, 146, 14, 12, 2, 2, 2}, {62, 142, 14, 12, 2, 2, 1}, {-62, 142, 14, 12, 2, 2, 1}, {-66, 184, 14, 12, 1, 3, 1}, {66, 184, 14, 12, 3, 3, 1}, {-4, 126, 14, 12, 2, 2, 2}, {-26, 122, 14, 12, 1, 3, 1}, {40, 126, 14, 12, 3, 2, 1}, {40, 104, 14, 12, 3, 2, 2}, {-22, 98, 14, 12, 1, 2, 1}, {82, 178, 13, 11, 3, 2, 1}, {-2, 102, 14, 12, 2, 2, 1}});
        String[] col = {"blue", "green", "orange", "red"};
        for (int[] a : new int[][]{{-12, 178}, {12, 178}, {-12, 187}, {13, 187}, {-12, 198}, {12, 198}, {0, 201}}) prop(a[0], a[1], 5, 4, a[1] < 188 ? 2 : 0, p -> Props.stall(p, col[p.rnd(1, 1, 1, 4)]));
        prop(-6, 183, 7, 2, 0, p -> Props.bags(p, 7)); prop(7, 193, 7, 2, 1, p -> Props.bags(p, 7)); prop(-8, 193, 5, 5, 2, Props::nest); prop(8, 183, 3, 3, 0, Props::crates);
        // 岸壁
        for (int x : new int[]{-18, 34}) { draw(x, 65, 223, 30, 11, 1, 6, Works::gantry); for (int a : new int[]{x, x + 10}) for (int b : new int[]{223, 236}) mark(a, b, a, b, BUILD); }
        piece(-52, 241, 14, 258, c -> Works.ship(new Pen(c, 10, 62, 241, 1, 77)));
        for (int z = 242; z < 255; z++) for (int x = -51; x < 10; x++) walkAt(x, z, 67);
        for (int[] g : new int[][]{{-37, 239}, {-17, 239}}) { int gx = g[0]; piece(gx, 235, gx + 2, 241, c -> { for (int z = 236; z <= 241; z++) for (int x = gx; x < gx + 3; x++) { int v = Math.min(67, 65 + Math.max(0, z - 236)); c.set(x, v, z, Pal.of("spruce_planks")); for (int u = 1; u < 4; u++) c.set(x, v + u, z, Pal.AIR); } }); for (int z = 236; z <= 241; z++) for (int x = gx; x < gx + 3; x++) walkAt(x, z, Math.min(67, 65 + Math.max(0, z - 236))); }
        site("港の倉庫", -50, 225, 18, 13, 0, 1, p -> warehouse(p, 18, 13, "cyan_concrete")); site("税関", 58, 226, 12, 11, 0, 1, p -> House.draw(p, 12, 11, 2, Styles.PLANT, 1));
        for (int[] a : new int[][]{{-32, 220, 0}, {-28, 220, 1}, {-32, 230, 1}, {-4, 218, 1}, {0, 228, 0}, {4, 228, 1}, {18, 220, 0}, {22, 220, 0}, {26, 229, 1}, {14, 230, 0}, {46, 220, 0}, {50, 232, 1}}) prop(a[0], a[1], 3, 7, a[2] == 1 && a[0] % 4 == 0 ? 1 : 0, p -> { Props.container(p, 0, a[2] == 1); if (a[0] % 3 == 0) Props.container(p, 3, false); });
        for (int s = -1; s <= 1; s += 2) { int x = s * 64; for (int z = 246; z < 292; z += 11) { prop(x + z / 11 % 2 * 2 - 1, z, 3, 3, 0, Props::crates); prop(x - z / 11 % 2 * 2 + 1, z + 5, 4, 1, 0, p -> Props.jersey(p, 4)); }
            draw(x - 3, 65, 297, 7, 7, 0, 1, p -> { for (int y = 1; y < 18; y++) p.cyl(3, 3, y < 15 ? 2.5 : 1.6, y, y, Pal.mix(y / 4 % 2 == 0 ? "white_concrete" : "red_concrete"), y > 1); p.set(3, 17, 3, Pal.of("sea_lantern")); p.cyl(3, 3, 2.2, 18, 18, Pal.mix("red_concrete"), false); }); mark(x - 3, 297, x + 3, 303, BUILD); }
    }

    // ---- 白い街 ----
    private void blocks() {
        for (int z = -196; z <= -76; z++) for (int x = -206; x <= -96; x++) if (top[i(x, z)] == 0 && noise(x / 9.0, z / 9.0, 95) > -0.35) paint(x, z, TILES);
        at(-76, -90);
        homes("集合住宅", new House.Style[]{Styles.white(0), Styles.white(1), Styles.white(2), Styles.white(3), Styles.white(0)}, new int[][]{{-61, -12, 12, 11, 0, 5, 0}, {-86, -12, 12, 11, 0, 4, 1}, {-88, -48, 13, 13, 3, 4, 2}, {-60, -50, 14, 12, 1, 6, 0}, {-73, -88, 30, 13, 2, 5, 3}, {-114, -56, 30, 13, 1, 4, 0}, {-114, -14, 22, 13, 1, 3, 1}, {-32, -54, 28, 13, 3, 5, 2}, {-32, -14, 20, 13, 3, 4, 1}, {-32, -84, 14, 12, 3, 3, 3}, {-114, -90, 14, 12, 1, 6, 0}, {-90, 8, 14, 12, 0, 4, 0}, {-60, 8, 14, 12, 0, 3, 2}, {-12, -30, 13, 11, 3, 2, 1}, {-12, -60, 14, 12, 3, 3, 0}, {-74, -110, 24, 12, 0, 3, 1}});
        q(-79, -46, 7, 2, 1, p -> Props.bags(p, 7)); q(-69, -53, 7, 2, 3, p -> Props.bags(p, 7)); q(-78, -57, 5, 5, 0, Props::nest); q(-68, -44, 3, 3, 0, Props::crates); q(-74, -61, 3, 9, 1, p -> Props.truck(p, true)); q(-66, -40, 3, 6, 0, p -> Props.car(p, true)); q(-83, -39, 3, 6, 0, p -> Props.car(p, false));
        for (int[] a : new int[][]{{-80, -41}, {-68, -58}, {-82, -64}, {-66, -64}, {-88, -38}, {-60, -39}}) q(a[0], a[1], 1, 1, 0, p -> Props.round(p, "oak_log", "azalea_leaves", 3, 2.5));
        for (int[] a : new int[][]{{-93, -52}, {-93, -10}, {-53, -60}, {-53, -4}, {-43, -44}, {-103, 8}, {-22, -40}, {-122, -34}}) q(a[0], a[1], 1, 1, 0, Props::cypress);
        for (int x : new int[]{-174, -124}) for (int z = -176; z < -84; z += 11) { int o = z % 2 == 0 ? 5 : -5; prop(x + o, z, 1, 1, o > 0 ? 3 : 1, BUILD | CLEAR | PROP, Props::lamp); if (z % 3 == 0) prop(x - o / 5 * 3, z + 4, 3, 6, 0, BUILD | CLEAR | PROP, p -> Props.car(p, p.rnd(1, 1, 1, 3) > 0)); }
        String[] col = {"blue", "green", "orange"};
        for (int[] a : new int[][]{{-88, 0, 2}, {-60, -4, 2}, {-40, 0, 2}, {-84, -33, 0}, {-64, -34, 0}}) q(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, col[p.rnd(1, 1, 1, 3)]));
    }

    // ---- 丘の旧市街 ----
    private void oldTown() {
        for (int z = -232; z <= -134; z++) for (int x = -84; x <= 84; x++) if (top[i(x, z)] == 0 && Math.hypot(x / 84.0, (z + 186) / 50.0) < 1 + noise(x / 9.0, z / 9.0, 96) * 0.2) paint(x, z, COBBLE);
        at(0, 0);
        site("時計塔", 6, -226, 11, 11, 2, 1, p -> House.draw(p, 11, 11, 6, Styles.SAND, 1));
        homes("旧市街の家", OLD, new int[][]{{-12, -213, 13, 11, 2, 2, 1}, {22, -210, 13, 11, 2, 3, 2}, {17, -178, 12, 10, 1, 2, 1}, {-16, -178, 11, 10, 3, 1, 2}, {24, -194, 11, 10, 3, 2, 0}, {-38, -190, 13, 11, 1, 3, 1}, {-40, -208, 13, 11, 1, 2, 3}, {-40, -174, 13, 11, 2, 2, 1}, {40, -178, 13, 11, 3, 2, 2}, {40, -194, 13, 11, 3, 3, 1}, {42, -210, 13, 11, 3, 2, 1}, {-56, -182, 12, 11, 1, 2, 1}, {-56, -200, 12, 11, 1, 2, 2}, {-54, -218, 13, 11, 0, 1, 1}, {57, -184, 12, 11, 3, 2, 1}, {57, -202, 12, 11, 3, 2, 3}, {54, -220, 13, 11, 0, 1, 1},
                {-14, -147, 13, 11, 0, 3, 1}, {5, -146, 14, 11, 0, 2, 2}, {24, -146, 13, 11, 0, 3, 1}, {-60, -132, 14, 12, 1, 2, 1}, {60, -128, 14, 12, 3, 2, 1}, {-86, -186, 13, 11, 1, 2, 1}, {86, -186, 13, 11, 3, 2, 1}, {-24, -126, 13, 11, 0, 2, 2}, {22, -126, 13, 11, 0, 2, 2}, {-86, -210, 13, 11, 1, 2, 2}, {86, -210, 13, 11, 3, 2, 2}, {0, -124, 13, 11, 0, 2, 1}});
        for (int[] a : new int[][]{{-10, -199, 17, 0}, {12, -200, 17, 0}}) prop(a[0], a[1], a[2], 6, a[3], p -> arcade(p, a[2]));
        prop(-8, -185, 7, 2, 1, p -> Props.bags(p, 7)); prop(7, -193, 7, 2, 3, p -> Props.bags(p, 7)); prop(8, -185, 5, 5, 0, Props::nest); prop(-8, -193, 3, 3, 0, Props::crates);
        String[] col = {"red", "orange", "brown"};
        for (int[] a : new int[][]{{-8, -172}, {8, -171}, {-46, -160}, {38, -156}}) prop(a[0], a[1], 5, 4, 2, p -> Props.stall(p, col[p.rnd(1, 1, 1, 3)]));
        // 古い城壁
        for (int s = -1; s <= 1; s += 2) { stones(s * 78, -226, s * 78, -152, 3, FIELDSTONE); stones(s * 8, -235, s * 76, -235, 3, FIELDSTONE); stones(s * 8, -236, s * 76, -236, 2, FIELDSTONE); stones(s * 30, -154, s * 34, -154, 3, FIELDSTONE); stones(s * 48, -168, s * 48, -224, 2, FIELDSTONE); }
        for (int x = -70; x <= 70; x += 14) prop(x, -240, 1, 1, 0, Props::cypress);
    }

    // ---- 温室農場 ----
    private void farm() {
        paint(138, 140, 162, 162, GRAVEL);
        at(82, 86);
        for (int[] a : new int[][]{{52, 60, 24}, {84, 58, 22}, {95, 58, 22}, {56, 80, 16}, {92, 80, 14}, {54, 26, 18}, {78, 26, 18}, {90, 26, 18}, {32, 60, 22}, {20, 60, 22}, {32, 88, 18}, {114, 60, 24}, {114, 26, 18}, {102, 8, 18}, {42, 10, 18}}) s("温室", a[0], a[1], 9, a[2], 0, 1, p -> Works.greenhouse(p, a[2]));
        s("選果場", 73, 80, 16, 20, 1, 1, p -> warehouse(p, 16, 20, "green_concrete")); s("肥料倉庫", 30, 26, 16, 20, 1, 1, p -> warehouse(p, 16, 20, "brown_concrete"));
        homes("農場の家", WHITE, new int[][]{{54, 6, 13, 11, 1, 2, 2}, {84, 8, 13, 11, 3, 2, 1}, {8, 40, 13, 11, 1, 2, 1}, {116, 88, 13, 11, 3, 2, 1}, {56, 98, 18, 11, 0, 2, 1}, {92, 98, 16, 11, 0, 2, 2}, {8, 88, 13, 11, 1, 2, 2}});
        s("給水塔", 80, 47, 8, 8, 0, 0, Props::waterTower);
        q(74, 60, 7, 2, 1, p -> Props.bags(p, 7)); q(62, 68, 7, 2, 2, p -> Props.bags(p, 7)); q(76, 67, 5, 5, 1, Props::nest); q(60, 57, 3, 3, 0, Props::crates); q(74, 53, 3, 9, 0, p -> Props.truck(p, false)); q(66, 72, 3, 7, 1, p -> Props.container(p, 0, true)); q(76, 74, 3, 2, 0, Props::hay);
        for (int[] a : new int[][]{{100, 84, 122, 122}, {166, 84, 202, 118}, {210, 128, 256, 196}, {76, 24, 92, 60}, {160, 20, 204, 60}, {-122, 84, -100, 104}, {-204, 84, -160, 102}, {-256, 128, -212, 196}, {-92, 34, -62, 60}, {-204, 20, -160, 60}, {-110, -56, -72, -40}, {72, -60, 110, -44}}) grove(a[0], a[1], a[2], a[3]);
        for (int[] a : new int[][]{{108, 30, 140, 66, 4}, {-140, 30, -108, 66, 3}, {108, -52, 142, -12, 2}, {-142, -52, -108, -12, 0}, {160, -50, 206, -16, 0}, {-206, -50, -160, -16, 2}, {232, 60, 260, 108, 1}, {-260, 60, -232, 108, 4}, {190, -290, 250, -250, 3}, {-250, -290, -190, -250, 3}}) field(a[0], a[1], a[2], a[3], a[4]);
    }

    // ---- 迎撃陣地 ----
    private void battery() {
        at(68, -84);
        for (int[] a : new int[][]{{66, -72, 3}, {92, -76, 0}, {104, -106, 0}, {36, -84, 3}, {130, -70, 1}, {60, -108, 0}}) s("発射陣地", a[0], a[1], 13, 15, a[2], 1, p -> { Works.revet(p, 13, 15); Works.launcher(p.at(3, 0, 3, 0)); });
        s("電探", 100, -62, 7, 7, 3, 0, Works::radar); s("電探ドーム", 128, -46, 13, 13, 3, 1, p -> Works.dome(p, 6)); s("指揮所", 66, -44, 12, 11, 1, 1, p -> { House.draw(p, 12, 11, 1, Styles.BUNKER, 0); for (int x = 0; x < 12; x += 2) p.set(x, 6, 0, Props.BAGTOP); });
        homes("陣地の兵舎", new House.Style[]{Styles.BUNKER, Styles.white(2), Styles.PLANT}, new int[][]{{96, -40, 18, 11, 2, 2, 1}, {40, -56, 13, 11, 1, 2, 1}, {76, -10, 18, 11, 0, 2, 1}, {104, -10, 13, 11, 0, 2, 2}, {50, -14, 14, 12, 0, 3, 1}, {28, -30, 13, 11, 1, 2, 2}, {128, -14, 13, 11, 3, 2, 1}, {30, -110, 14, 12, 1, 2, 1}, {136, -98, 14, 12, 3, 2, 1}});
        s("弾薬庫", 100, -122, 14, 18, 2, 1, p -> House.hall(p, 14, 18, 7, Pal.mix("light_gray_terracotta*3", "terracotta"), Pal.mix("sandstone"), Pal.mix("brown_terracotta*3", "gray_concrete"), true, false));
        s("監視塔", 92, -46, 5, 5, 0, 0, p -> Props.tower(p, 8, "spruce")); s("トーチカ", 42, -68, 7, 7, 3, 0, Props::pillbox); s("トーチカ", 82, -30, 7, 7, 2, 0, Props::pillbox); s("トーチカ", 124, -82, 7, 7, 1, 0, Props::pillbox);
        trench(MUD, BANK, 126, -156, 132, -150, 130, -144); trench(MUD, BANK, 128, -126, 134, -120, 148, -122); trench(MUD, BANK, 138, -150, 148, -153, 158, -148); trench(MUD, BANK, 160, -130, 168, -124, 176, -128); trench(MUD, BANK, 192, -150, 198, -160, 194, -172);
        q(78, -48, 7, 2, 2, p -> Props.bags(p, 7)); q(74, -59, 7, 2, 1, p -> Props.bags(p, 7)); q(88, -50, 5, 5, 1, Props::nest); q(84, -62, 3, 3, 0, Props::crates); q(98, -68, 5, 7, 0, p -> Props.tent(p, "brown")); q(106, -44, 9, 9, 0, p -> Props.net(p, 9, 9, "brown"));
    }

    // ---- 旗と旗の間 ----
    /** 左右で同じ数だけ置く小さな集落と陣地 */
    private void between() {
        int[][] l = {{72, -42, 1}, {78, 104, 2}, {212, -36, 0}, {212, 34, 2}, {172, -34, 3}, {128, 46, 0}, {118, -30, 2}, {184, 48, 1}, {250, -205, 0}, {240, -128, 1}, {246, 214, 3}, {250, 140, 1}, {106, -222, 3}, {102, 216, 2}, {200, -272, 2}, {118, -284, 1}, {56, -280, 0}, {246, -276, 1}, {240, 82, 0}, {240, -84, 3}, {160, -266, 0}, {104, -174, 2}, {290, -170, 2}, {288, 160, 0}, {290, -240, 3}, {288, -120, 1}, {198, -204, 3}, {190, 92, 2}, {8, -290, 3}};
        for (int[] a : l) for (int s = -1; s <= 1; s += 2) hamlet(s * a[0], a[1], a[2], s);
    }
    private void hamlet(int x, int z, int kind, int s) {
        at(x, z);
        int in = s < 0 ? 1 : 3;
        switch (kind) {
            case 0 -> { homes("集落", WHITE, new int[][]{{-9, -5, 13, 11, 2, 2, 1}, {9, 6, 12, 10, 0, 1, 2}}); q(8, -7, 3, 2, 0, Props::hay); q(-7, 8, 3, 9, 1, p -> Props.truck(p, false)); yard(x, z, 19, 16, 2, FIELDSTONE); olive(x - 16, z + 12); olive(x + 15, z - 12); }
            case 1 -> { site("掩体", x + s * 9, z, 13, 11, in, 1, p -> Works.revet(p, 13, 11)); q(s * -8, -8, 5, 7, 1, p -> Props.tent(p, "brown")); q(s * -9, 6, 5, 5, in, Props::nest); q(0, 12, 6, 2, 2, p -> Props.hesco(p, 6, 2)); q(0, -13, 6, 2, 0, p -> Props.hesco(p, 6, 2)); q(s * -2, 3, 3, 3, 0, Props::crates); for (int k = -1; k <= 1; k++) { q(s * -17, k * 8, 3, 3, 0, Props::hedgehog); q(s * 19, k * 8, 6, 2, 1, p -> Props.bags(p, 6)); } }
            case 2 -> { homes("廃屋", OLD, new int[][]{{-9, 5, 13, 11, 1, 2, 3}, {9, -5, 12, 10, 3, 1, 3}}); q(-7, -9, 5, 5, 0, p -> Props.rubble(p, 2)); q(8, 9, 7, 7, 0, p -> Props.rubble(p, 3)); q(0, 0, 3, 6, 1, p -> Props.car(p, true)); stones(x - 18, z - 14, x + 18, z - 14, 2, FIELDSTONE); stones(x - 18, z + 15, x + 18, z + 15, 2, FIELDSTONE); }
            default -> { homes("別荘", WHITE, new int[][]{{0, -6, 16, 12, 2, 3, 1}}); q(0, 8, 9, 5, 0, p -> { p.ring(0, 1, 0, 8, 1, 4, Pal.mix("smooth_quartz")); p.fill(1, 1, 1, 7, 1, 3, Pal.of("light_blue_stained_glass")); }); for (int k = -14; k <= 14; k += 7) q(k, 13, 1, 1, 0, Props::cypress); yard(x, z, 17, 16, 2, TILES); q(12, 3, 3, 6, 0, p -> Props.car(p, false)); }
        }
    }

    private void dress() {
        int n = 0;
        for (int[] q : WAYS) { boolean dirt = n == 3 || n > 4; n++; if (!dirt) along(19, 6, false, (x, z, o) -> prop(x, z, 1, 1, o, x < 20 ? Props::lamp : Props::pole), q); along(12, 8, true, (x, z, o) -> { switch (rnd.nextInt(8)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, o + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, o + 1 & 3, p -> Props.bags(p, 6)); case 3 -> prop(x, z, 7, 2, o + 1 & 3, p -> Props.jersey(p, 7)); case 4 -> prop(x, z, 1, 1, 0, Props::palm); case 5 -> prop(x, z, 1, 1, 0, Props::cypress); case 6 -> rock(x, z); default -> prop(x, z, 3, 6, o + 1 & 3, p -> Props.car(p, true)); } }, q); }
        // 路肩の残骸。道の長い射線を切り、車両の幅は残す
        int[][] cut = {WAYS[0], WAYS[1], WAYS[2], WAYS[4], {-150, -108, -150, -62, -141, -30, -146, 6}, {-146, 6, -158, 42, -152, 78, -150, 140}, {150, -100, 150, -62, 141, -30, 146, 6}, {146, 6, 158, 42, 152, 78, 150, 122}, {-34, 7, -43, -78, -46, -150}, {-34, 7, -41, 72, -46, 158}, {62, 8, 54, -78, 46, -150}, {62, 8, 54, 72, 46, 158}};
        for (int[] q : cut) along(27, 5, false, (x, z, o) -> { if (nearFlag(x, z, 9)) return; if (rnd.nextInt(3) > 0) prop(x, z, 3, 9, o + 1 & 3, BUILD | CLEAR | PROP, p -> Props.truck(p, p.rnd(4, 1, 1, 3) > 0)); else prop(x, z, 3, 7, o + 1 & 3, BUILD | CLEAR | PROP, p -> Props.container(p, 0, false)); }, q);
        for (int k = 0; k < 170; k++) crater(rnd.nextInt(-262, 262), rnd.nextInt(-300, 215), rnd.nextInt(2, 4), GRAVEL);
        scatter(90, -262, -305, 262, 225, 6, 2, p -> Props.bags(p, 6)); scatter(50, -262, -305, 262, 225, 3, 3, Props::hedgehog); scatter(36, -262, -305, 262, 225, 5, 5, Props::nest); scatter(22, -262, -305, 262, 225, 5, 8, Props::tank);
    }

    /** 遮蔽の無い所を格子で探して埋め、残りに木を散らす */
    private void fill() {
        for (int z = -312; z <= 246; z += 9) for (int x = -314; x <= 314; x += 9) {
            int a = x + rnd.nextInt(-2, 3), b = z + rnd.nextInt(-2, 3);
            if (!free(a - 5, b - 5, a + 5, b + 5, BUILD | PROP | CLEAR) || y(a, b) < 64) continue;
            switch (rnd.nextInt(6)) {
                case 0 -> { stones(a - 4, b, a + 4, b, 2, FIELDSTONE); stones(a + 4, b + 1, a + 4, b + 4, 2, FIELDSTONE); }
                case 1 -> { stones(a, b - 4, a, b + 4, 2, FIELDSTONE); stones(a - 4, b - 4, a - 1, b - 4, 2, FIELDSTONE); }
                case 2 -> prop(a, b, 6, 2, rnd.nextInt(4), p -> Props.bags(p, 6));
                case 3 -> { olive(a - 2, b - 2); olive(a + 3, b + 2); rock(a + 2, b - 3); }
                default -> rock(a, b);
            }
        }
        for (int k = 0; k < 2600; k++) { int x = rnd.nextInt(-470, 470), z = rnd.nextInt(-470, 250); if (nearFlag(x, z, 18) || top[i(x, z)] != 0 || y(x, z) < 65) continue; switch (rnd.nextInt(4)) { case 0 -> prop(x, z, 1, 1, 0, Props::cypress); case 1 -> prop(x, z, 1, 1, 0, p -> Props.round(p, "acacia_log", "acacia_leaves", 4, 3)); default -> prop(x, z, 1, 1, 0, p -> Props.round(p, "oak_log", "azalea_leaves", 3, 2.6)); } }
    }
}
