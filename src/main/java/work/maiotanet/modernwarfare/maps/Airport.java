package work.maiotanet.modernwarfare.maps;

/** 国際空港。東西の長い滑走路と誘導路、中に入れるターミナルと搭乗橋、駐機した旅客機、管制塔、格納庫、貨物地区と駐車場 */
final class Airport extends Plan {
    private static final Pave ROADWAY = new Pave(Pal.mix("gray_concrete*4", "cyan_terracotta*2"), Pal.mix("smooth_stone*3", "andesite"), 1, Pal.of("white_concrete"));
    private static final Pave TAXI = new Pave(Pal.mix("light_gray_concrete*4", "smooth_stone*2", "andesite"), Pal.mix("gravel", "andesite"), 2, Pal.of("yellow_concrete"));
    private static final short[] APRON = Pal.mix("smooth_stone*6", "light_gray_concrete*2", "andesite"), RUNWAY = Pal.mix("black_concrete*2", "gray_concrete*4", "deepslate_tiles"),
            LOT = Pal.mix("gray_concrete*3", "cyan_terracotta"), FLOOR = Pal.mix("polished_diorite*3", "smooth_quartz", "polished_andesite"), SKIN = Pal.mix("white_concrete*8", "light_gray_concrete"),
            FRAME = Pal.mix("light_gray_concrete*3", "smooth_stone");
    private static final short BARS = Pal.of("iron_bars"), WHITE = Pal.of("white_concrete"), YELLOW = Pal.of("yellow_concrete"), GRAY = Pal.of("gray_concrete"),
            GLASS = Pal.of("light_blue_stained_glass"), LAMP = Pal.of("sea_lantern"), BLACK = Pal.of("black_concrete");
    /** ターミナル2階と客室の床の高さ */
    private static final int UP = 71;

    static MapDef def() {
        java.util.List<MapDef.Flag> f = java.util.List.of(Maps.flag("A", "中央駐車場", 140, 150, 24), Maps.flag("B", "整備格納庫", 140, -150, 24), Maps.flag("C", "駐機場", 0, -2, 22),
                Maps.flag("D", "貨物地区", -140, -150, 24), Maps.flag("E", "燃料基地", -140, 150, 24),
                Maps.flag("F", "管制塔", 0, -190, 20), Maps.flag("G", "旅客ロータリー", 0, 190, 22));
        return Maps.def("airport", "国際空港", "長い滑走路と搭乗橋のあるターミナル。駐機した旅客機の間を走り、管制塔と格納庫と貨物地区を奪い合う、開けた車両戦向きの地図", f, Maps.Edge.EAST, Maps.Edge.WEST,
                new MapDef.Base(92, -30, -90, 7), new MapDef.Base(97, 34, 90, 7), new MapDef.Base(-92, 30, -90, 7), new MapDef.Base(-80, -34, 90, 7),
                "東の外周", "滑走路と駐機場", "西の外周", 6000, false, "ELYTRA");
    }

    Airport(MapDef d) { super(d, 40, "stone", 81003); }

    // ---- 地形 ----
    @Override public double land(int x, int z) {
        double h = 66, a = Math.max(Math.abs(x) - 345, Math.abs(z) - 300);
        if (a > 0) h += Math.min(20, a * 0.2) * (0.6 + 0.6 * fbm(x, z, 60, 3, 4));
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        s.sub = Pal.of("dirt");
        if (h == 66 && Math.abs(x) <= 190 && z >= -40 && z <= 66) { s.top = Math.floorMod(x, 20) == 0 || Math.floorMod(z, 20) == 0 ? Pal.of("andesite") : Pal.pick(APRON, x, 0, z); return; }
        int r = Pal.hash(x, 6, z) % 100;
        s.top = Pal.of(noise(x / 30.0, z / 30.0, 9) > 0.62 ? "coarse_dirt" : "grass_block");
        if (s.top == Pal.of("grass_block")) { if (r < 18) s.deco = Pal.of("short_grass"); else if (r < 20) s.deco = Pal.of("dandelion"); else if (r < 23) s.deco = Pal.of("short_dry_grass"); }
    }

    // ---- 組み立て ----
    @Override public void build() {
        prepare(66, 66, 66, 66, 66, 66, 66, 66, 66);
        roads();
        runway();
        reserve();
        terminal(-150, -12);
        terminal(12, 150);
        skybridge();
        int k = 0;
        for (int x : new int[]{-128, -66, 66, 128}) airliner(x, 58, new String[]{"blue", "red", "orange", "green"}[k++]);
        tower();
        hangars();
        cargo();
        fuel();
        parking();
        rotary();
        buildings();
        cover();
    }

    private void roads() {
        for (int z : new int[]{-228, -172, 122, 228}) way(ROADWAY, 7, 4, 6, -250, z, 250, z);
        for (int x : new int[]{-196, 196}) way(ROADWAY, 7, 4, 6, x, -228, x, 228);
        for (int x : new int[]{-88, 88}) { way(ROADWAY, 7, 4, 6, x, -228, x, -172); way(ROADWAY, 7, 4, 6, x, 122, x, 228); }
        way(TAXI, 13, 4, 6, -236, -44, 236, -44);
        for (int x : new int[]{-220, -96, 0, 96, 220}) way(TAXI, 11, 4, 6, x, -90, x, -44);
        for (int x : new int[]{-96, 0, 96}) way(TAXI, 11, 4, 6, x, -172, x, -90);
        way(ROADWAY, 9, 4, 6, 0, 40, 0, 122);
        way(ROADWAY, 7, 4, 6, 0, 122, 0, 176);
        way(ROADWAY, 7, 4, 6, 0, 204, 0, 228);
        for (int s : new int[]{-1, 1}) {
            way(ROADWAY, 7, 4, 6, s * 196, 0, s * 270, 0);
            way(ROADWAY, 7, 4, 6, s * 250, -228, s * 270, -200, s * 270, -105);
            way(ROADWAY, 7, 4, 6, s * 250, 228, s * 270, 200, s * 270, 105);
            way(ROADWAY, 7, 4, 6, s * 196, -150, s * 270, -150);
            way(ROADWAY, 7, 4, 6, s * 196, 150, s * 270, 150);
        }
    }

    private void runway() {
        for (int z = -108; z <= -72; z++) for (int x = -250; x <= 250; x++) {
            int k = i(x, z), dz = Math.abs(z + 90), ax = Math.abs(x);
            short t = Pal.pick(RUNWAY, x, 0, z);
            if (dz == 16) t = WHITE;
            else if (dz == 0 && Math.floorMod(x, 24) < 12) t = WHITE;
            else if (ax > 214 && ax < 236 && dz > 2 && dz < 14 && dz % 3 != 0) t = WHITE;
            else if (ax > 150 && ax < 165 && (dz == 6 || dz == 7)) t = WHITE;
            top[k] = t; sub[k] = Pal.of("stone"); deco[k] = 0; occ[k] |= ROAD;
        }
        for (int x = -240; x <= 240; x += 16) for (int s : new int[]{-1, 1}) { int z = -90 + s * 18; if (Math.floorMod(x, 96) != 0) prop(x, z, 1, 1, 0, BUILD | CLEAR, p -> p.set(0, 1, 0, LAMP)); }
    }

    private interface Column { void at(Canvas c, int x, int z); }
    private void area(int x1, int z1, int x2, int z2, Column f) {
        piece(x1, z1, x2, z2, c -> {
            for (int z = Math.max(z1, c.z0); z <= Math.min(z2, c.z0 + Canvas.W - 1); z++)
                for (int x = Math.max(x1, c.x0); x <= Math.min(x2, c.x0 + Canvas.W - 1); x++) f.at(c, x, z);
        });
    }

    // ---- ターミナル ----
    /** 2階建てのターミナル(片翼)。全面ガラス、1階は手続き場、2階は待合と搭乗口、屋上にも上がれる */
    private void terminal(int x1, int x2) {
        int z1 = 68, z2 = 108, w = x2 - x1;
        mark(x1, z1, x2, z2, BUILD);
        built.put(new int[]{x1, z1, x2, z2, 66}, "ターミナル");
        area(x1, z1, x2, z2, (c, x, z) -> {
            int a = x - x1, b = z - z1;
            boolean wall = a == 0 || a == w || b == 0 || b == z2 - z1, column = a % 12 == 0 && b % 13 == 0;
            c.set(x, 66, z, Pal.pick(FLOOR, x, 66, z));
            c.set(x, UP, z, Pal.pick(FLOOR, x, UP, z));
            c.set(x, 76, z, Pal.pick(SKIN, x, 76, z));
            for (int y = 67; y <= 75; y++) if (y != UP) c.set(x, y, z, Pal.AIR);
            if (wall) {
                for (int y = 67; y <= 75; y++) c.set(x, y, z, y == UP || a % 6 == 0 ? Pal.pick(FRAME, x, y, z) : GLASS);
                // 出入口(南北)と、翼の端の通り抜け
                if ((b == 0 || b == z2 - z1) && a % 24 >= 8 && a % 24 <= 12) for (int y = 67; y <= 69; y++) c.set(x, y, z, Pal.AIR);
                if ((a == 0 || a == w) && b >= 17 && b <= 23) for (int y = 67; y <= 69; y++) c.set(x, y, z, Pal.AIR);
                c.set(x, 77, z, WHITE);
            } else if (column) for (int y = 67; y <= 75; y++) c.set(x, y, z, Pal.of("quartz_pillar"));
            else {
                if (b % 9 == 5 && a % 8 == 4) { c.set(x, UP - 1, z, LAMP); c.set(x, 76, z, LAMP); }
                // 1階の受付台と荷物の台、2階の椅子と売店の仕切り
                if (b == 28 && a % 16 >= 2 && a % 16 <= 11) c.set(x, 67, z, Pal.of("smooth_quartz_slab[type=top]"));
                if (b == 32 && a % 16 >= 2 && a % 16 <= 11 && a % 3 != 0) c.set(x, 67, z, Pal.of("smooth_stone_slab"));
                if ((b == 10 || b == 14) && a % 14 >= 4 && a % 14 <= 9) c.set(x, UP + 1, z, Pal.of("dark_oak_stairs[facing=" + (b == 10 ? "south" : "north") + "]"));
                if (a % 30 == 17 && b >= 28 && b <= 34) for (int y = UP + 1; y <= UP + 3; y++) c.set(x, y, z, Pal.of(y == UP + 2 ? "glass" : "light_blue_terracotta"));
                if (a % 30 == 8 && b == 33) c.set(x, UP + 1, z, Pal.of("barrel[facing=up]"));
            }
            // 屋上の設備
            if (!wall && b % 14 == 7 && a % 18 >= 6 && a % 18 <= 9) { c.set(x, 77, z, Pal.of("light_gray_concrete")); if (a % 18 < 8) c.set(x, 78, z, Pal.of("light_gray_concrete")); }
        });
        // 階段。1階→2階(2か所)、2階→屋上(1か所)
        for (int sx : new int[]{x1 + 20, x2 - 26}) stair(sx, 90, 66);
        stair(x1 + w / 2, 96, UP);
    }

    /** 東へ上がる幅3の階段。y の床から 5 段上の床へ */
    private void stair(int x, int z, int y) {
        area(x - 1, z - 1, x + 5, z + 3, (c, a, b) -> {
            int k = a - x, q = b - z;
            if (q < 0 || q > 2) return;
            if (k >= 1 && k <= 5) {
                for (int v = y + 1; v < y + k; v++) c.set(a, v, b, GRAY);
                c.set(a, y + k, b, Pal.of("stone_brick_stairs[facing=east]"));
                for (int v = y + k + 1; v <= y + 8; v++) c.set(a, v, b, Pal.AIR);
            }
        });
    }

    /** 両翼をつなぐ2階の渡り廊下。下は車両が通れる */
    private void skybridge() {
        area(-12, 82, 12, 96, (c, x, z) -> {
            c.set(x, UP, z, Pal.pick(FLOOR, x, UP, z));
            c.set(x, 76, z, Pal.pick(SKIN, x, 76, z));
            for (int y = UP + 1; y <= 75; y++) c.set(x, y, z, (z == 82 || z == 96) && x > -12 && x < 12 ? y == UP + 1 || Math.floorMod(x, 6) == 0 ? WHITE : GLASS : Pal.AIR);
        });
    }

    // ---- 旅客機 ----
    /** 機首を南(ターミナル側)へ向けた旅客機。客室を歩け、搭乗橋と後ろの階段で乗り込む */
    private void airliner(int cx, int nose, String col) {
        int tail = nose - 56, cy = 73;
        mark(cx - 5, tail, cx + 5, nose, BUILD);
        mark(cx - 24, tail + 10, cx + 24, nose - 14, PROP);
        short stripe = Pal.of(col + "_concrete");
        area(cx - 25, tail, cx + 25, nose, (c, x, z) -> {
            int dx = x - cx, ax = Math.abs(dx), t = z - tail;                       // t=0 尾, 56 機首
            double r = t < 14 ? 1.6 + t * 0.2 : t > 47 ? Math.max(0.8, 4.4 - (t - 47) * 0.4) : 4.4;
            int lift = t < 14 ? (14 - t) / 5 : 0;
            if (ax <= 5) for (int y = -5; y <= 5; y++) {
                double q = Math.hypot(dx, y - (y > 0 ? 0 : 0) - 0);
                if (q > r + 0.2) continue;
                boolean shell = q > r - 1.1 || t == 0 || t >= 55;
                short s = shell ? y == 0 && t % 3 == 0 && t > 12 && t < 48 ? GLASS : y == -1 ? stripe : y < -2 ? Pal.of("light_gray_concrete") : Pal.pick(SKIN, x, y, z)
                        : y == -2 ? GRAY : y < -2 ? Pal.of("light_gray_concrete") : Pal.AIR;
                if (shell && t >= 49 && t <= 51 && y >= 1 && y <= 2) s = BLACK;
                c.set(x, cy + y + lift, z, s);
            }
            // 客室の座席と明かり
            if (t > 14 && t < 44 && t % 3 == 0 && ax >= 1 && ax <= 2) c.set(x, cy - 1, z, Pal.of(col + "_wool"));
            if (dx == 0 && t > 12 && t < 48 && t % 8 == 0) c.set(x, cy + 3, z, LAMP);
            // 搭乗口(西の前方)と後ろの扉(東)
            if ((dx <= -3 && t >= 44 && t <= 46) || (dx >= 3 && t >= 16 && t <= 18)) for (int y = -1; y <= 1; y++) c.set(x, cy + y, z, Pal.AIR);
            if ((dx <= -3 && t >= 44 && t <= 46) || (dx >= 3 && t >= 16 && t <= 18)) c.set(x, cy - 2, z, GRAY);
            // 主翼・発動機・水平尾翼・垂直尾翼
            if (ax > 4 && ax <= 24) {
                int front = 36 - (ax - 4) / 2, back = 22 - (ax - 4) / 5;
                if (ax > 4 && t <= front && t >= back) c.set(x, cy - 3, z, Pal.of(ax >= 23 ? col + "_concrete" : "light_gray_concrete"));
                if ((ax >= 10 && ax <= 13) && t >= 30 && t <= 38) {
                    for (int y = -6; y <= -4; y++) if (!(y != -5 && (ax == 10 || ax == 13))) c.set(x, cy + y, z, t == 38 ? BLACK : t == 37 ? stripe : Pal.of("light_gray_concrete"));
                }
                if (ax <= 13 && t >= 1 && t <= 8 - (ax - 4) / 3 && ax >= 3) c.set(x, cy + 2, z, Pal.of("light_gray_concrete"));
            }
            if (dx == 0 && t <= 12) for (int y = 3; y <= 13 - t / 1.5; y++) c.set(x, cy + y, z, y > 9 ? WHITE : stripe);
            // 車輪
            if ((ax == 6 && t >= 27 && t <= 29) || (ax == 0 && t >= 47 && t <= 48)) { c.set(x, 67, z, BLACK); for (int y = 68; y <= cy - 4; y++) c.set(x, y, z, BARS); }
        });
        // 後ろのタラップ(東側から)
        area(cx + 4, tail + 16, cx + 11, tail + 18, (c, x, z) -> {
            int k = cx + 10 - x;
            if (k < 0) return;
            int y = 67 + Math.min(k, UP - 67);
            for (int v = 67; v < y; v++) c.set(x, v, z, Pal.of("light_gray_concrete"));
            c.set(x, y, z, Pal.of(k < UP - 67 ? "stone_brick_stairs[facing=west]" : "smooth_stone"));
            for (int v = y + 1; v <= y + 3; v++) c.set(x, v, z, Pal.AIR);
        });
        // 搭乗橋: 扉から西へ出て、南のターミナルへ
        int door = tail + 44;
        area(cx - 11, door - 1, cx - 4, 68, (c, x, z) -> {
            boolean across = z <= door + 3 && x <= cx - 4, along = x >= cx - 11 && x <= cx - 7;
            if (!across && !along) return;
            boolean side = along && z > door + 3 ? x == cx - 11 || x == cx - 7 : z == door - 1 || z == door + 3 && !along || x == cx - 11;
            if (z == 68) side = x == cx - 11 || x == cx - 7;
            c.set(x, UP, z, Pal.of("light_gray_concrete"));
            for (int y = UP + 1; y <= UP + 3; y++) c.set(x, y, z, side ? y == UP + 2 ? GLASS : WHITE : Pal.AIR);
            c.set(x, UP + 4, z, WHITE);
            if (x == cx - 9 && z % 8 == 0) for (int y = 67; y < UP; y++) c.set(x, y, z, GRAY);
        });
    }

    // ---- 管制塔 ----
    private void tower() {
        site("管制塔", 0, -214, 11, 11, 2, 0, p -> Works.control(p.at(1, 0, 1, 0), 40));
        site("管制庁舎", -30, -198, 24, 18, 3, 0, p -> House.draw(p, 24, 18, 4, Styles.white(0), 0));
        site("管制庁舎", 30, -198, 24, 18, 1, 0, p -> House.draw(p, 24, 18, 3, Styles.PLANT, 0));
        site("電探", -54, -214, 7, 7, 0, 1, Works::radar);
        site("観測所", 56, -208, 17, 17, 0, 0, p -> Works.dome(p, 8));
        for (int[] a : new int[][]{{-12, -184, 1}, {12, -184, 1}, {-14, -201, 0}, {14, -201, 0}}) prop(a[0], a[1], 6, 2, a[2], p -> Props.hesco(p, 6, 2));
    }

    // ---- 格納庫 ----
    private void hangar(int x, int z, int rot) {
        site("格納庫", x, z, 34, 30, rot, 1, p -> House.hall(p, 34, 30, 12, SKIN, FRAME, Pal.mix("cyan_terracotta*3", "gray_concrete"), Math.abs(x) % 3 == 0, true));
    }
    private void hangars() {
        for (int x : new int[]{112, 170}) { hangar(x, -138, 2); hangar(x, -200, 0); }
        hangar(226, -130, 3);
        site("大扉の倉庫", 228, -196, 24, 30, 3, 1, p -> House.hall(p, 24, 30, 10, Pal.mix("light_gray_terracotta*3", "terracotta"), FRAME, Pal.mix("red_concrete"), false, true));
        for (int[] a : new int[][]{{134, -154, 0}, {150, -160, 1}, {128, -166, 0}, {156, -132, 1}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.jersey(p, 7));
        prop(143, -130, 3, 9, 0, p -> Props.truck(p, false)); prop(140, -140, 3, 3, 0, Props::crates); prop(140, -180, 25, 22, 0, p -> fighter(p));
    }

    /** 整備中の小型機 */
    private static void fighter(Pen p) {
        for (int z = 0; z < 18; z++) { int w = z < 3 ? 0 : 1; for (int x = -w; x <= w; x++) { p.set(12 + x, 2, z, Pal.of("light_gray_concrete")); if (z > 3) p.set(12 + x, 3, z, Pal.of(z >= 5 && z <= 7 && x == 0 ? "black_stained_glass" : "gray_concrete")); } }
        for (int k = 2; k <= 8; k++) for (int z = 7 + k / 2; z <= 13; z++) { p.set(12 + k, 2, z, GRAY); p.set(12 - k, 2, z, GRAY); }
        for (int k = 0; k < 4; k++) p.fill(12, 4 + k, 14 + k / 2, 12, 4 + k, 17, GRAY);
        p.set(12, 1, 3, BLACK); p.set(10, 1, 11, BLACK); p.set(14, 1, 11, BLACK);
    }

    // ---- 貨物地区 ----
    private void cargo() {
        paint(-190, -166, -102, -116, APRON);
        for (int x : new int[]{-214, -176, -112, -64, -36}) site("貨物上屋", x, x == -64 || x == -36 ? -140 : -200, 22, 30, 0, 1, p -> House.hall(p, 22, 30, 8, Pal.mix("light_gray_concrete*3", "white_concrete"), FRAME, Pal.mix(p.rnd(1, 1, 1, 2) == 0 ? "blue_concrete" : "orange_concrete"), false, true));
        for (int x : new int[]{-144, -60}) site("貨物事務所", x, -204, 20, 14, 2, 1, p -> House.draw(p, 20, 14, 2, Styles.PANEL2, 0));
        for (int x : new int[]{-220, -172, -112}) site("貨物棟", x, -136, 24, 20, 1, 1, p -> House.draw(p, 24, 20, 2, Styles.BRICK, 0));
        for (int z = -164; z <= -118; z += 11) for (int x = -168; x <= -108; x += 10) if (Math.abs(x + 140) > 6 || Math.abs(z + 150) > 8) { int q = hash2(x, z); if (q % 4 != 0) prop(x, z, 3, 7, q % 2, p -> Props.container(p, 0, q % 3 == 0)); }
    }

    // ---- 燃料基地 ----
    private void fuel() {
        paint(-190, 128, -96, 215, Pal.mix("gravel*2", "coarse_dirt", "gray_concrete_powder"));
        for (int x : new int[]{-176, -112}) for (int z : new int[]{142, 172, 202}) site("燃料槽", x, z, 17, 17, 0, 1, p -> Props.oilTank(p, 8, 9, "white", p.rnd(1, 1, 1, 7) == 0));
        site("給油管理所", -142, 204, 20, 14, 0, 0, p -> House.draw(p, 20, 14, 3, Styles.PLANT, 0));
        for (int z : new int[]{132, 186}) prop(-144, z, 30, 4, 0, p -> Works.pipes(p, 30));
        prop(-132, 158, 3, 9, 0, p -> Props.truck(p, false)); prop(-154, 148, 3, 9, 1, p -> Props.truck(p, true)); prop(-130, 140, 7, 2, 0, p -> Props.bags(p, 7)); prop(-156, 166, 5, 5, 1, Props::nest);
    }

    // ---- 駐車場 ----
    private void lot(int x1, int z1, int x2, int z2) {
        paint(x1, z1, x2, z2, LOT);
        for (int z = z1 + 4; z < z2 - 6; z += 11) for (int x = x1 + 3; x < x2 - 3; x += 5) {
            for (int q = 0; q < 7; q++) if (in(x + 2, z + q) && (occ[i(x + 2, z + q)] & (ROAD | CLEAR | BUILD)) == 0) top[i(x + 2, z + q)] = WHITE;
            int r = hash2(x, z);
            if (r % 9 < 3) prop(x, z + 3, 3, 6, 0, p -> Props.car(p, r % 9 == 0));
        }
    }

    private void parking() {
        lot(98, 130, 186, 218);
        site("立体駐車場", 116, 196, 32, 24, 0, 0, p -> deck(p, 32, 24));
        site("立体駐車場", 168, 140, 24, 24, 0, 0, p -> deck(p, 24, 24));
        for (int[] a : new int[][]{{150, 196}, {176, 176}, {110, 140}, {176, 210}}) site("管理小屋", a[0], a[1], 10, 9, 0, 1, p -> House.draw(p, 10, 9, 2, Styles.PLANT, 0));
        for (int[] a : new int[][]{{130, 140}, {152, 162}, {128, 164}}) prop(a[0], a[1], 9, 3, 0, p -> { p.fill(0, 1, 0, 8, 3, 2, Pal.of("yellow_concrete")); p.fill(1, 3, 0, 7, 3, 2, Pal.of("gray_stained_glass")); });
    }

    /** 2層の駐車場。外の階段で上がる */
    private static void deck(Pen p, int w, int d) {
        for (int f = 0; f <= 2; f++) {
            int y = f * 4;
            p.fill(0, y, 0, w - 1, y, d - 1, Pal.mix("light_gray_concrete*4", "smooth_stone"));
            p.air(0, y + 1, 0, w - 1, y + 3, d - 1);
            if (f > 0) p.ring(0, y + 1, 0, w - 1, y + 1, d - 1, Pal.mix("white_concrete*3", "blue_concrete"));
            if (f < 2) for (int x = 0; x < w; x += 8) for (int z : new int[]{0, d / 2, d - 1}) p.fill(x, y + 1, z, x, y + 3, z, Pal.of("light_gray_concrete"));
            if (f < 2) for (int x = 3; x < w - 4; x += 6) { if (p.rnd(x, f, 1, 3) > 0) Props.car(p.at(x, y, d - 7, 0), false); p.set(x + 3, y + 3, d / 2, House.LAMP); }
        }
        for (int f = 0; f < 2; f++) for (int k = 1; k <= 4; k++) for (int z = 2 + f * 4; z < 5 + f * 4; z++) {
            int x = 8 + k;
            p.fill(x, f * 4 + 1, z, x, f * 4 + k, z, Pal.of("smooth_stone"));
            p.air(x, f * 4 + k + 1, z, x, f * 4 + k + 4, z);
            p.set(x, f * 4 + k, z, House.stair("stone_brick", "east"));
        }
    }

    // ---- 旅客ロータリー ----
    private void rotary() {
        for (int z = 164; z <= 216; z++) for (int x = -28; x <= 28; x++) {
            double q = Math.hypot(x, z - 190);
            if (q <= 26) { if (q > 15) { paint(x, z, ROADWAY.body()); occ[i(x, z)] |= ROAD; } else if (q > 7) paint(x, z, FLOOR); }
        }
        for (int[] a : new int[][]{{-11, 182}, {11, 182}, {-11, 199}, {11, 199}}) prop(a[0], a[1], 1, 1, 0, p -> Props.round(p, "birch_log", "birch_leaves", 3, 2.6));
        for (int[] a : new int[][]{{0, 179, 0}, {0, 201, 2}}) prop(a[0], a[1], 7, 2, a[2], p -> Props.jersey(p, 7));
        for (int s : new int[]{-1, 1}) {
            site("ホテル", s * 52, 160, 30, 18, s > 0 ? 1 : 3, 1, p -> House.draw(p, 30, 18, 6, Styles.white(s + 1), 0));
            site("旅客会館", s * 52, 204, 26, 18, s > 0 ? 1 : 3, 1, p -> House.draw(p, 26, 18, 4, Styles.shop(s + 3), 0));
            prop(s * 30, 178, 3, 9, 0, p -> { p.fill(0, 1, 0, 2, 3, 8, Pal.of("light_blue_concrete")); p.fill(0, 3, 1, 2, 3, 7, Pal.of("gray_stained_glass")); });
        }
    }

    // ---- 周りの建物 ----
    private void house(int x, int z, int rot) {
        int k = hash2(x, z), w = 13 + k % 5, d = 11 + k / 5 % 3;
        House.Style s = switch (k / 17 % 5) { case 0 -> Styles.PLANT; case 1 -> Styles.PANEL; case 2 -> Styles.BRICK; case 3 -> Styles.PANEL2; default -> Styles.shop(k / 91 % 6); };
        site(null, x, z, w, d, rot, 1, p -> House.draw(p, w, d, 1 + k / 31 % 3, s, k / 61 % 6 == 0 ? 1 : 0));
    }

    private void buildings() {
        for (int s : new int[]{-1, 1}) {
            for (int x = -270; x <= 270; x += 23) { house(x, s * 248, s > 0 ? 0 : 2); house(x, s * 276, s > 0 ? 2 : 0); }
            for (int z = 24; z <= 220; z += 23) { house(s * 218, z, s > 0 ? 3 : 1); if (z > 100) house(s * 248, z, s > 0 ? 1 : 3); house(s * 296, z + 90 > 240 ? z : z + 90, s > 0 ? 1 : 3); }
            for (int z = -212; z <= -20; z += 25) house(s * 250, z, s > 0 ? 1 : 3);
            for (int x = -70; x <= 70; x += 22) if (Math.abs(x) > 16) { house(x, s > 0 ? 141 : -152, s > 0 ? 0 : 2); }
        }
        for (int x : new int[]{-72, -46, -20, 20, 46, 72}) house(x, -128, 2);
        for (int x : new int[]{-168, -144, -120, -96, -72}) house(x, 102 + 134, 0);
        for (int x : new int[]{-176, -172}) for (int z : new int[]{80, 104}) house(x, z, 1);
        for (int x : new int[]{176, 172}) for (int z : new int[]{80, 104}) house(x, z, 3);
    }

    // ---- 遮蔽物 ----
    /** 吹き返しよけの壁 */
    private static void blast(Pen p, int n) {
        for (int x = 0; x < n; x++) { p.set(x, 1, 0, Pal.of("light_gray_concrete")); p.set(x, 2, 0, Pal.of("light_gray_concrete")); p.set(x, 3, 0, x % 3 == 0 ? Pal.of("yellow_concrete") : Pal.of("light_gray_concrete")); p.set(x, 1, 1, Pal.of("smooth_stone_slab")); }
    }
    /** 荷を積んだ連結車 */
    private static void cart(Pen p) {
        for (int k = 0; k < 3; k++) { int z = k * 3; p.fill(0, 1, z, 1, 1, z + 1, Pal.of("gray_concrete")); if (k > 0) { p.fill(0, 2, z, 1, 2, z + 1, Pal.of(k == 1 ? "brown_wool" : "blue_wool")); if (p.rnd(k, 1, 1, 2) == 0) p.set(0, 3, z, Pal.of("barrel[facing=up]")); } else p.fill(0, 2, z, 1, 2, z, Pal.of("yellow_concrete")); }
    }

    private void cover() {
        // 滑走路と誘導路の上の残骸。車両は間を抜けられる
        for (int x = -228; x <= 228; x += 33) { int q = hash2(x, 1); prop(x, -90 + q % 19 - 9, 5, 8, q / 19 % 4, BUILD | CLEAR | PROP, q % 3 == 0 ? Props::tank : q % 3 == 1 ? p -> Props.truck(p, true) : p -> blast(p, 8)); }
        for (int x = -215; x <= 215; x += 26) { int q = hash2(x, 2); prop(x, -58 + q % 5, 7, 2, 0, p -> Props.hesco(p, 7, 2)); prop(x + 13, -122, 6, 2, 0, p -> Props.bags(p, 6)); }
        for (int gz = -26; gz <= 52; gz += 13) for (int gx = -186; gx <= 186; gx += 15) {
            int x = gx + rnd.nextInt(-3, 4), z = gz + rnd.nextInt(-3, 4);
            switch (rnd.nextInt(7)) {
                case 0 -> prop(x, z, 2, 8, rnd.nextInt(4), Airport::cart);
                case 1 -> prop(x, z, 9, 2, rnd.nextInt(2), p -> blast(p, 9));
                case 2 -> prop(x, z, 3, 7, rnd.nextInt(4), p -> Props.container(p, 0, rnd.nextBoolean()));
                case 3 -> prop(x, z, 3, 3, 0, Props::crates);
                case 4 -> prop(x, z, 6, 2, rnd.nextInt(4), p -> Props.bags(p, 6));
                default -> { }
            }
        }
        for (int gz = -312; gz <= 312; gz += 15) for (int gx = -312; gx <= 312; gx += 15) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), rot = rnd.nextInt(4);
            if (Math.abs(x) <= 188 && z > -68 && z < 112) continue;
            if (z > -112 && z < -68) continue;
            switch (rnd.nextInt(8)) {
                case 0 -> prop(x, z, 6, 2, rot, p -> Props.hesco(p, 6, 2));
                case 1 -> prop(x, z, 3, 6, rot, p -> Props.car(p, rnd.nextBoolean()));
                case 2 -> prop(x, z, 5, 5, rot, Props::nest);
                case 3 -> prop(x, z, 7, 2, rot, p -> Props.jersey(p, 7));
                case 4, 5 -> prop(x, z, 1, 1, 0, p -> Props.round(p, "oak_log", "oak_leaves", 3, 2.6));
                default -> { }
            }
        }
        // 外周の柵と照明塔
        for (int s : new int[]{-1, 1}) for (int x = -310; x <= 300; x += 10) prop(x, s * 310, 10, 1, 0, p -> Props.wire(p, 10));
        for (int x : new int[]{-160, -100, -36, 36, 100, 160}) prop(x, 61, 3, 1, 0, BUILD | CLEAR, p -> { p.fill(1, 1, 0, 1, 14, 0, Pal.of("light_gray_concrete")); p.fill(0, 15, 0, 2, 15, 0, LAMP); });
    }
}
