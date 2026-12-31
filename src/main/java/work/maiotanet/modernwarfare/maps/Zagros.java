package work.maiotanet.modernwarfare.maps;

/** 乾いた山あいの三筋の谷。南に製油所と土の町、中央にバザール、西に砦、東に採石場、北に山腹の地下施設とダム */
final class Zagros extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("cyan_terracotta*6", "gray_concrete*2", "light_gray_terracotta"), Pal.mix("sand*3", "gravel", "coarse_dirt"), 1, Pal.of("yellow_terracotta"));
    private static final Pave LANE = new Pave(Pal.mix("packed_mud*4", "smooth_sandstone*2", "coarse_dirt"), Pal.mix("sand*2", "coarse_dirt"), 1, (short) 0);
    private static final short[] MUD = Pal.mix("packed_mud*3", "coarse_dirt*2"), BANK = Pal.mix("sand*3", "sandstone", "coarse_dirt"), PLAZA = Pal.mix("smooth_sandstone*4", "cut_sandstone*2", "packed_mud"),
            LINING = Pal.mix("light_gray_concrete*4", "smooth_stone", "andesite"), HALLFLOOR = Pal.mix("smooth_stone*5", "light_gray_concrete*2"),
            ADOBE = Pal.mix("mud_bricks*4", "packed_mud*2", "sandstone"), ROCK = Pal.mix("sandstone*3", "smooth_sandstone*2", "terracotta"), STONE = Pal.mix("smooth_sandstone*3", "cut_sandstone", "sandstone*2");
    private static final int CAVE = 67, PIT = 60;
    /** 名所を描く間だけ使う、座標のずれ */
    private int ox, oz;

    /** 地図の定義。旗は A〜G の順 */
    static MapDef def() {
        java.util.List<MapDef.Flag> f = java.util.List.of(Maps.flag("A", "製油所", 140, 150, 24), Maps.flag("B", "日干しれんがの町", -140, 150, 22), Maps.flag("C", "バザール", 0, -2, 22),
                Maps.flag("D", "地下施設", -140, -150, 20), Maps.flag("E", "ダム", 140, -150, 22),
                Maps.flag("F", "隊商の砦", -190, 0, 24), Maps.flag("G", "採石場", 190, 0, 24));
        return Maps.def("zagros", "乾いた峡谷", "岩山に区切られた三筋の谷。バザールを中心に、製油所と土の町、古い砦と採石場、山腹の地下施設とダム。峠と高低差を使う戦い", f, Maps.Edge.SOUTH, Maps.Edge.NORTH,
                new MapDef.Base(-30, 96, 0, 7), new MapDef.Base(36, 82, 180, 7), new MapDef.Base(30, -96, 0, 7), new MapDef.Base(-36, -82, 180, 7),
                "谷の入口", "三つの谷", "山の要塞", 5000, false, "MUD_BRICKS");
    }

    Zagros(MapDef d) { super(d, 56, "stone", 71002); }

    // ---- 地形 ----
    @Override public double land(int x, int z) {
        double h = 66 + fbm(x, z, 60, 3, 21) * 3, ax = Math.abs(x), az = Math.abs(z);
        double r = ridge(x, z, 120, 4, 27), rough = ridge(x, z, 34, 3, 33), k = 0.75 + 0.35 * rough;
        h += ease((ax - 306 - 10 * noise(z / 46.0, 3, 25)) / 80) * (20 + 58 * r + 9 * rough);        // 外側の山
        h += ease((az - 362) / 90) * (16 + 52 * r);
        // 中央の谷と両側の谷を分ける尾根。峠(z=0 と ±150)は低い
        double line = 92 - 32 * ease((az - 95) / 45) + 5 * noise(z / 30.0, x > 0 ? 7 : 8, 51);
        h += 7 * (1 - ease(Math.abs(ax - line) / 32)) * (1 - ease((az - 200) / 34)) * k;
        h += 25 * Math.min(1, 1.25 * bump(ax, az, 92, 72, 44, 52)) * k;
        // 外側の小さな山なみと、四隅・本拠地前の丘
        h += (15 * bump(ax, az, 252, 66, 28, 36) + 12 * bump(ax, az, 250, 138, 24, 26) + 9 * bump(ax, az, 170, 228, 30, 15) + 8 * bump(ax, az, 32, 196, 18, 14) + 12 * bump(ax, az, 296, 236, 26, 32) + 6 * bump(ax, az, 212, 104, 18, 14)) * k;
        h += 34 * Math.min(1, 1.7 * bump(x, z, -158, -150, 50, 48)) * (0.8 + 0.25 * rough);           // 地下施設の山
        h = Math.max(h, 66 + 29 * Math.min(1, 1.7 * bump(x, z, 222, -148, 66, 62)) * (0.85 + 0.2 * rough));   // ダム湖を抱く山
        h += 26 * Math.min(1, 1.6 * bump(x, z, 184, -96, 32, 24)) * (0.8 + 0.3 * rough) * (x < 200 ? 1 : 1 - ease((x - 200) / 16.0)) ;
        h += 26 * Math.min(1, 1.6 * bump(x, z, 182, -200, 32, 20)) * (0.8 + 0.3 * rough) * (x < 200 ? 1 : 1 - ease((x - 200) / 16.0));
        h += 16 * bump(x, z, 236, -4, 34, 40) * k;                                                      // 採石場が削る丘
        double q = Math.hypot(x - 190, z) + 3 * noise(x / 11.0, z / 11.0, 61);
        if (q < 62) h = Math.min(h, PIT + 3 * Math.floor(Math.max(0, q - 15) / 8));
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 1000;
        double n = noise(x / 38.0, z / 38.0, 41) * 0.55 + noise(x / 9.0, z / 9.0, 42) * 0.3 + (r % 100 - 50) / 260.0;
        if (slope > 1) {                                     // 地層の縞
            int band = Math.floorMod(h + (int) (2 * noise(x / 30.0, z / 30.0, 43)), 11);
            s.top = s.sub = Pal.of(band < 3 ? "terracotta" : band < 5 ? "light_gray_terracotta" : band < 8 ? "smooth_sandstone" : band < 9 ? "brown_terracotta" : "sandstone");
            return;
        }
        s.sub = Pal.of("sandstone");
        s.top = Pal.of(n > 0.5 ? "coarse_dirt" : n > 0.36 ? "packed_mud" : n < -0.52 ? "gravel" : h > 92 && r % 7 < 4 ? "sandstone" : "sand");
        if (r < 22) s.deco = Pal.of("dead_bush"); else if (r < 90) s.deco = Pal.of("short_dry_grass"); else if (r < 115) s.deco = Pal.of("tall_dry_grass");
        if (s.top == Pal.of("gravel")) s.deco = 0;
    }

    // ---- 組み立て ----
    @Override public void build() {
        prepare(66, 66, 66, 66, 66, Double.NaN, 66, 66, PIT);
        basin();
        flat(-105, -150, 9, 8, CAVE, 14);
        roads();
        at(-74, -88, this::fortress);
        reserve();
        at(78, -88, this::dam);
        at(78, 78, this::refinery);
        bazaar();
        at(-82, 88, this::mudtown);
        castle();
        quarry();
        garrison();
        outskirts();
        dress();
    }

    private void at(int dx, int dz, Runnable r) { ox = dx; oz = dz; r.run(); ox = oz = 0; }
    private boolean st(String n, int x, int z, int w, int d, int r, int g, java.util.function.Consumer<Pen> f) { return site(n, x + ox, z + oz, w, d, r, g, f); }
    private boolean pr(int x, int z, int w, int d, int r, java.util.function.Consumer<Pen> f) { return prop(x + ox, z + oz, w, d, r, f); }
    private void dr(int x, int y, int z, int w, int d, int r, int m, java.util.function.Consumer<Pen> f) { draw(x + ox, y, z + oz, w, d, r, m, f); }
    private void sc(int n, int x1, int z1, int x2, int z2, int w, int d, java.util.function.Consumer<Pen> f) { scatter(n, x1 + ox, z1 + oz, x2 + ox, z2 + oz, w, d, f); }
    private void pt(int x1, int z1, int x2, int z2, short[] t) { paint(x1 + ox, z1 + oz, x2 + ox, z2 + oz, t); }
    private void mk(int x1, int z1, int x2, int z2, int b) { mark(x1 + ox, z1 + oz, x2 + ox, z2 + oz, b); }
    private void fl(int x, int z, int hx, int hz, double y, int b) { flat(x + ox, z + oz, hx, hz, y, b); }
    private void bo(int x1, int z1, int x2, int z2, int y, int hh, short[] l, short[] f) { bore(x1 + ox, z1 + oz, x2 + ox, z2 + oz, y, hh, l, f); }
    private void pc(int x1, int z1, int x2, int z2, java.util.function.Consumer<Pen> f) { int dx = ox, dz = oz; piece(x1 + dx, z1 + dz, x2 + dx, z2 + dz, c -> f.accept(new Pen(c, dx, 0, dz, 0, 5))); }

    private static final int[] SPINE = {0, 266, 0, 244, -18, 212, -14, 180, 10, 150, 4, 108, 27, 50, 27, 10, 27, -14, 8, -34, -8, -66, -4, -108, -12, -150, 14, -180, 18, -212, 0, -244, 0, -266},
            WEST = {-40, 266, -60, 238, -124, 210, -124, 192, -120, 170, -118, 134, -130, 108, -146, 80, -158, 45, -158, 0, -158, -45, -142, -80, -128, -98, -104, -125, -98, -150, -104, -196, -60, -238, -40, -266},
            EAST = {40, 266, 60, 238, 119, 210, 119, 182, 119, 134, 132, 106, 156, 76, 172, 44, 172, 0, 172, -40, 154, -78, 128, -104, 126, -116, 134, -132, 126, -168, 122, -194, 60, -238, 40, -266};
    private void roads() {
        way(MAIN, 7, 8, 12, SPINE);
        way(MAIN, 7, 7, 10, WEST);
        way(MAIN, 7, 7, 10, EAST);
        way(LANE, 7, 6, 10, -21, -2, -60, 0, -92, 0, -158, 0, -222, 0, -280, 0);           // 東西の峠道
        way(LANE, 7, 6, 10, 24, -2, 60, 0, 92, 0, 150, 0, 172, 0);
        way(LANE, 7, 6, 8, 172, 26, 214, 34, 250, 30, 280, 16);
        way(LANE, 7, 6, 10, -134, 150, -118, 150, -76, 154, -30, 150, 10, 150, 40, 150, 78, 146, 119, 150, 132, 150);
        way(LANE, 7, 6, 10, -122, -150, -98, -150, -70, -152, -30, -150, -12, -150, 40, -150, 78, -152, 126, -150, 136, -150);
        for (int s : new int[]{-1, 1}) way(LANE, 5, 6, 10, s * 70, 236, s * 150, 246, s * 222, 228, s * 270, 176, s * 284, 90, s * 280, 0, s * 284, -70, s * (s > 0 ? 296 : 284), -150, s * 276, -196, s * 222, -232, s * 150, -246, s * 70, -236);
        way(LANE, 5, 5, 8, -143, -122, -143, -106, -130, -98);                              // 地下施設の南口と北口
        way(LANE, 5, 5, 8, -145, -182, -145, -196, -126, -204, -104, -196);
        // 歩兵の細い道。尾根越え・尾根すそ・外側の谷・村の裏
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) {
            way(LANE, 3, 4, 4, s * 52, t * 86, s * 72, t * 72, s * 92, t * 62, s * 116, t * 66, s * 146, t * 78);
            way(LANE, 3, 4, 5, s * 40, t * 22, s * 50, t * 56, s * 50, t * 104, s * 62, t * 128, s * 78, t * 146);
            way(LANE, 3, 4, 5, s * 46, t * 18, s * 74, t * 25, s * 112, t * 26, s * 152, t * 24);
            way(LANE, 3, 4, 5, s * 112, t * 188, s * 62, t * 180, s * 20, t * 176, 0, t * 180);
            if (s < 0 || t > 0) way(LANE, 3, 4, 5, s * 200, t * 190, s * 222, t * 150, s * 226, t * 104, s * 222, t * 62, s * 212, t * 34);
        }
        way(LANE, 3, 4, 5, 212, -36, 224, -56, 232, -74, 284, -78);
    }

    // ---- ダム ----
    private static final int POOL = 85, DX = 84;
    private void basin() {
        for (int z = -200; z <= -96; z++) for (int x = 158; x <= 268; x++) {
            double q = Math.hypot((x - 208) / 40.0, (z + 148) / 34.0);
            int k = i(x, z);
            if (x > 162 && Math.abs(z + 148) < 29 && x < 208) q = Math.min(q, 0.8);
            if (q < 1) hf[k] = (float) (68 + (hf[k] - 68) * ease((q - 0.72) / 0.5) * 0.4);
            else if (q < 1.45 && x > 160) hf[k] = (float) Math.max(hf[k], POOL + 3 + 5 * (1.45 - q) + 3 * noise(x / 7.0, z / 7.0, 5));
            if (x > 163 && hf[k] < POOL && q < 1.3) pool[k] = POOL;
        }
        for (int z = -182; z <= -114; z++) for (int x = 150; x <= 162; x++) if (Math.abs(z + 148) < 27) hf[i(x, z)] = 66;
    }

    private void dam() {
        int z1 = -97, z2 = -23, crest = POOL + 3;
        for (int z = z1; z <= z2; z++) for (int x = DX - 2; x <= DX + 5; x++) { walk[i(x + ox, z + oz)] = (short) crest; }
        mk(DX - 9, -88, DX + 6, -32, BUILD);
        short[] body = Pal.mix("light_gray_concrete*8", "smooth_stone", "andesite");
        pc(DX - 18, z1, DX + 12, z2, c -> {
            for (int z = z1; z <= z2; z++) {
                for (int x = DX - 9; x <= DX + 5; x++) {
                    int up = x >= DX - 2 ? crest : crest - 3 - (DX - 2 - x) * 5 / 2;
                    boolean rib = Math.floorMod(z, 12) == 0;
                    if (rib && x < DX - 2) up += 2;
                    for (int y = 60; y <= up; y++) c.set(x, y, z, Pal.pick(body, x, y, z));
                    for (int y = crest + 1; y <= crest + 4; y++) if (x >= DX - 2) c.set(x, y, z, Pal.AIR);
                }
                c.set(DX, crest, z, Pal.of(Math.floorMod(z, 6) < 3 ? "yellow_concrete" : "gray_concrete")); for (int x : new int[]{DX - 1, DX + 1, DX + 2, DX + 3, DX + 4}) c.set(x, crest, z, Pal.of("gray_concrete"));
                c.set(DX - 2, crest + 1, z, Pal.of(Math.floorMod(z, 5) == 2 ? "air" : "light_gray_concrete")); c.set(DX + 5, crest + 1, z, Pal.of("light_gray_concrete"));
                if (Math.floorMod(z, 14) == 0) { for (int y = 1; y < 5; y++) c.set(DX + 5, crest + y, z, Pal.of("iron_bars")); c.set(DX + 5, crest + 5, z, Pal.of("sea_lantern")); }
            }
            for (int zc : new int[]{-66, -58, -50}) for (int x = DX - 12; x <= DX - 3; x++) for (int z = zc; z < zc + 4; z++) {   // 放水口
                boolean e = z == zc || z == zc + 3;
                int y = Math.min(crest - 6, 66 + (x - DX + 12) * 5 / 2);
                for (int v = 60; v <= y; v++) c.set(x, v, z, Pal.of("smooth_stone"));
                c.set(x, y + 1, z, Pal.of(e ? "light_gray_concrete" : "light_blue_stained_glass"));
                if (!e) for (int v = y + 2; v < y + 5; v++) c.set(x, v, z, Pal.AIR);
            }
        });
        // 下流側の壁づたいの階段。2 か所から堤頂へ
        for (int q : new int[]{-1, 1}) pc(DX - 16, q < 0 ? -92 : -48, DX - 2, q < 0 ? -66 : -28, c -> {
            int n = crest - 66;
            for (int k = 0; k <= n; k++) for (int w = 0; w < 3; w++) {
                int z = q < 0 ? -90 + k : -30 - k, x = DX - 12 + w;
                for (int y = 60; y < 66 + k; y++) c.set(x, y, z, Pal.of("smooth_stone"));
                if (k > 0) c.set(x, 66 + k, z, Pal.of("stone_brick_stairs[facing=" + (q < 0 ? "south" : "north") + "]"));
                for (int y = 1; y < 5; y++) c.set(x, 66 + k + y, z, Pal.AIR);
                if (w == 0) c.set(x - 1, 67 + k, z, Pal.of("iron_bars"));
            }
            for (int w = 0; w < 4; w++) for (int x = DX - 12; x < DX - 1; x++) {
                int z = q < 0 ? -90 + n + w : -30 - n - w;
                c.set(x, crest, z, Pal.of("smooth_stone")); for (int y = 1; y < 5; y++) c.set(x, crest + y, z, Pal.AIR);
                if (w == 3) c.set(x, crest + 1, z, Pal.of("iron_bars"));
            }
        });
        for (int z : new int[]{-84, -40}) dr(DX - 1, crest, z, 7, 7, 1, 2, p -> { p.ring(0, 1, 0, 6, 5, 6, Pal.mix("white_concrete*3", "light_gray_concrete")); p.air(1, 1, 1, 5, 4, 5); p.fill(0, 6, 0, 6, 6, 6, Pal.of("gray_concrete")); for (int e : new int[]{0, 6}) { p.air(e, 1, 1, e, 3, 5); p.fill(2, 2, e, 4, 3, e, Pal.AIR); } p.set(3, 5, 3, House.LAMP); p.set(3, 6, 3, Pal.of("smooth_stone")); });
        // 発電所と変電設備
        st("発電所", 63, -88, 16, 21, 1, 1, p -> House.hall(p, 16, 28, 9, Pal.mix("white_concrete*4", "light_gray_concrete"), Pal.mix("blue_concrete"), Pal.mix("light_gray_concrete*3", "gray_concrete"), false, true));
        st("管理棟", 67, -38, 14, 12, 0, 1, p -> House.draw(p, 18, 12, 3, Styles.PLANT, 1));
        pt(50, -74, 72, -48, Pal.mix("smooth_stone*4", "light_gray_concrete*2", "gravel"));
        for (int x = 52; x < 72; x += 6) pr(x, -72, 3, 3, 0, p -> { p.fill(0, 1, 0, 2, 2, 2, Pal.of("light_gray_terracotta")); for (int e = 0; e < 3; e++) { p.fill(e, 3, 1, e, 4, 1, Pal.of("end_rod")); } });
        pr(68, -55, 5, 5, 3, Props::nest); pr(56, -54, 7, 2, 2, p -> Props.bags(p, 7)); pr(69, -66, 7, 2, 1, p -> Props.bags(p, 7)); pr(55, -69, 6, 2, 0, p -> Props.bags(p, 6)); pr(70, -48, 3, 7, 0, p -> Props.container(p, 0, true)); pr(52, -52, 3, 9, 0, p -> Props.truck(p, false)); pr(66, -70, 3, 3, 0, Props::crates);
    }

    // ---- 山腹の地下施設 ----
    private void fortress() {
        int y = CAVE, gx = -40, gz = -72, gy = y + 12;
        fl(gx, gz, 4, 4, gy, 3);
        bo(-84, -73, -55, -51, y, 9, LINING, HALLFLOOR);           // 主室
        bo(-54, -66, -36, -58, y, 6, LINING, HALLFLOOR);           // 東の正門
        bo(-72, -50, -66, -22, y, 5, LINING, HALLFLOOR);           // 南の通路
        bo(-74, -102, -68, -74, y, 5, LINING, HALLFLOOR);          // 北の通路
        bo(-98, -66, -85, -58, y, 4, LINING, HALLFLOOR);           // 奥の指令室
        // 主室: 中2階・資材・起動台
        pc(-86, -76, -36, -48, c -> {
            Pen p = c.at(-84, y, -73, 0);
            for (int x = 6; x < 30; x += 8) for (int z : new int[]{5, 17}) p.fill(x, 1, z, x + 1, 9, z + 1, Pal.of("light_gray_concrete"));
            p.fill(0, 5, 0, 29, 5, 2, Pal.of("smooth_stone")); for (int x = 0; x < 30; x++) if (x < 3 || x > 4) p.set(x, 6, 2, Pal.of("iron_bars"));
            for (int k = 0; k < 5; k++) for (int x = 3; x < 5; x++) { p.set(x, 1 + k, 7 - k, Pal.of("stone_brick_stairs[facing=north]")); p.fill(x, 1, 7 - k, x, k, 7 - k, Pal.of("smooth_stone")); }
            for (int z = 0; z < 23; z += 5) for (int x = 3; x < 30; x += 6) p.set(x, 9, z + 1, House.LAMP);
            for (int[] a : new int[][]{{2, 10}, {2, 14}, {25, 4}, {25, 18}, {9, 19}}) Props.crates(p.at(a[0], 0, a[1], 0));
            for (int[] a : new int[][]{{14, 16}, {21, 6}}) Props.bags(p.at(a[0], 0, a[1], a[1] > 9 ? 2 : 0), 6);
            for (int x = 0; x < 30; x++) for (int z : new int[]{8, 14}) if (x % 3 > 0) p.set(x, 0, z, Pal.of("yellow_concrete"));
            for (int v = 0; v < 4; v++) p.fill(-1, 1, 7 + v * 2, -1, 3, 7 + v * 2, Pal.of("iron_bars"));
            p.air(-1, 1, 10, -1, 4, 12);
            for (int z = -3; z <= 3; z++) for (int x = -3; x <= 3; x++) if (Math.hypot(x, z) < 3.4) p.set(18 + x, 0, 11 + z, Pal.of(Math.hypot(x, z) > 2.3 ? "yellow_concrete" : "smooth_stone"));
        });
        for (int x = -96; x < -88; x += 4) { int q = x; pc(x, -66, x + 2, -64, c -> { Pen p = c.at(q, y, -66, 0); p.fill(0, 1, 0, 2, 1, 0, Pal.of("gray_concrete")); p.fill(0, 2, 0, 2, 2, 0, Pal.of("sea_lantern")); }); }
        // 主室の中2階から山腹の銃座へ抜ける階段
        pc(-56, -75, gx, -69, c -> { for (int k = 0; k < 14; k++) for (int z = -73; z <= -71; z++) { int x = -55 + k, v = y + 5 + Math.min(7, k); for (int a = 1; a <= 4; a++) c.set(x, v + a, z, Pal.AIR); c.set(x, v, z, Pal.of(k > 0 && k < 8 ? "stone_brick_stairs[facing=east]" : "smooth_stone")); c.set(x, v - 1, z, Pal.of("smooth_stone")); c.set(x, v + 5, z, Pal.of("light_gray_concrete")); if (k % 5 == 2) c.set(x, v + 4, -72, House.LAMP); for (int e : new int[]{-74, -70}) if (k < 10) for (int a = 0; a <= 5; a++) c.set(x, v + a, e, Pal.of("light_gray_concrete")); } });
        mk(gx - 5, gz - 4, gx + 4, gz + 4, PROP);
        dr(gx - 3, gy, gz - 3, 7, 7, 1, 1, p -> { for (int x = 0; x < 7; x++) { p.mix(x, 1, 0, Props.BAG); p.mix(0, 1, x, Props.BAG); p.mix(6, 1, x, Props.BAG); } for (int x = 0; x < 7; x += 2) p.set(x, 2, 0, Props.BAGTOP); });
        // 正門の枠
        pc(-37, -69, -33, -55, c -> { for (int z = -68; z <= -56; z++) for (int v = 0; v <= 9; v++) { boolean in = z >= -66 && z <= -58 && v > 0 && v <= 6; if (!in) c.set(-37, y + v, z, Pal.of(v == 7 ? "yellow_concrete" : "light_gray_concrete")); } });
    }

    // ---- 製油所 ----
    private void refinery() {
        pt(44, 54, 84, 92, Pal.mix("light_gray_concrete*3", "smooth_stone*3", "gravel", "sand"));
        for (int[] a : new int[][]{{86, 58}, {86, 74}, {86, 90}, {102, 66}, {102, 84}}) st("油槽", a[0], a[1], 13, 13, 3, 1, p -> Props.oilTank(p, 6, 9, "white", a[1] == 74));
        st("蒸留塔", 60, 56, 7, 7, 3, 0, p -> Works.distill(p, 24, false)); st("蒸留塔", 70, 55, 7, 7, 3, 0, p -> Works.distill(p, 18, true)); st("蒸留塔", 72, 88, 7, 7, 3, 0, p -> Works.distill(p, 21, false));
        st("制御棟", 56, 90, 16, 12, 0, 1, p -> House.draw(p, 16, 12, 2, Styles.PLANT, 1));
        st("整備工場", 58, 40, 15, 22, 1, 1, p -> House.hall(p, 15, 22, 8, Pal.mix("light_gray_concrete*3", "light_gray_terracotta"), Pal.mix("bricks"), Pal.mix("gray_concrete*4", "brown_terracotta"), true, false));
        st("煙突", 84, 108, 5, 5, 0, 1, p -> { Props.chimney(p, 30, 1.6); p.set(2, 31, 2, Pal.of("shroomlight")); p.set(2, 32, 2, Pal.of("orange_wool")); });
        dr(50, 66, 63, 30, 4, 0, 2, p -> Works.pipes(p, 30)); dr(76, 66, 62, 24, 4, 1, 2, p -> Works.pipes(p, 24));
        pr(56, 79, 7, 2, 2, p -> Props.bags(p, 7)); pr(69, 72, 7, 2, 1, p -> Props.bags(p, 7)); pr(52, 77, 5, 5, 3, Props::nest); pr(66, 80, 3, 7, 1, p -> Props.container(p, 0, true)); pr(48, 60, 3, 9, 0, p -> Props.truck(p, true)); pr(68, 65, 3, 3, 0, Props::barrels); pr(58, 66, 3, 3, 0, Props::crates); pr(48, 84, 3, 9, 1, p -> Props.truck(p, false));
        for (int z = 48; z < 98; z += 6) pr(112, z, 4, 1, 1, p -> Props.wire(p, 4));
    }

    // ---- 土の町 ----
    private void mudtown() {
        int[] main = {-42, 104, -38, 82, -36, 46, -48, 20};
        House.Style[] st = {Styles.MUD, Styles.SAND, Styles.MUD};
        int[][] q = {{-74, 60, 1}, {-58, 78, 0}, {-60, 46, 2}, {-74, 76, 0}, {-76, 44, 2}, {-90, 52, 1}, {-90, 70, 1}, {-58, 94, 0}, {-76, 94, 0}, {-92, 88, 1}, {-104, 60, 1}, {-104, 78, 1}, {-62, 30, 2}, {-80, 28, 2}, {-22, 92, 3}, {-20, 60, 3}, {-24, 46, 3}, {-10, 90, 0}, {-94, 34, 1}, {-60, 108, 0}, {-78, 110, 0}, {-20, 106, 0}, {-108, 96, 1}};
        int n = 0;
        for (int[] a : q) { int w = 11 + hash2(n, 3) % 4, d = 9 + hash2(n, 5) % 3, f = 1 + hash2(n, 8) % 3 % 2 + (n % 6 == 1 ? 1 : 0), dm = hash2(n, 11) % 5 == 0 ? 2 : hash2(n, 11) % 5 == 1 ? 1 : 0, s = n % 3; n++; st(null, a[0], a[1], w, d, a[2], 1, p -> House.draw(p, w, d, f, st[s], dm)); }
        along(13, 12, true, (x, z, r) -> { int f = 1 + rnd.nextInt(2), s = rnd.nextInt(3); st(null, x, z, 11, 9, r, 1, p -> House.draw(p, 11, 9, f, st[s], p.rnd(1, 1, 1, 4) == 0 ? 1 : 0)); }, main);
        st(null, -47, 72, 7, 7, 1, 0, p -> windtower(p, 12));
        pt(-66, 54, -49, 71, PLAZA);
        pr(-63, 69, 5, 5, 0, p -> { p.ring(0, 1, 0, 4, 1, 4, Pal.mix("sandstone")); p.fill(1, 1, 1, 3, 1, 3, Pal.of("smooth_sandstone")); for (int e : new int[]{0, 4}) p.fill(e, 1, 2, e, 3, 2, Pal.of("spruce_fence")); p.fill(0, 4, 1, 4, 4, 3, Pal.of("spruce_slab")); });
        String[] col = {"red", "orange", "cyan", "yellow"};
        for (int[] a : new int[][]{{-52, 56, 2}, {-65, 57, 1}, {-52, 69, 0}, {-60, 53, 2}}) pr(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, col[p.rnd(1, 1, 1, 4)]));
        // 路地の壁と絨毯のひも
        for (int[] a : new int[][]{{-82, 62, 8, 1}, {-68, 84, 7, 0}, {-84, 82, 7, 0}, {-66, 38, 7, 1}, {-86, 60, 6, 0}, {-54, 86, 6, 1}, {-98, 70, 8, 1}, {-70, 102, 9, 0}}) pr(a[0], a[1], a[2], 1, a[3], p -> { for (int x = 0; x < a[2]; x++) { int v = p.rnd(x, 3, 3, 6) == 0 ? 1 : 3; for (int y = 1; y <= v; y++) p.mix(x, y, 0, Pal.mix("mud_bricks*3", "packed_mud*2")); } });
        for (int k = 0; k < 14; k++) pr(-108 + rnd.nextInt(92), 28 + rnd.nextInt(84), 1, 1, 0, Props::palm);
        sc(14, -106, 26, -12, 110, 3, 3, Props::crates);
        pr(-46, 58, 3, 6, 0, p -> Props.car(p, true)); pr(-44, 90, 3, 9, 0, p -> Props.truck(p, true));
    }

    private static void windtower(Pen p, int hh) {
        short[] w = Pal.mix("mud_bricks*4", "packed_mud*2"); int[][] q = {{1, 1}, {2, 1}, {3, 1}, {4, 1}, {5, 1}, {5, 2}, {5, 3}, {5, 4}, {5, 5}, {4, 5}, {3, 5}, {2, 5}, {1, 5}, {1, 4}, {1, 3}, {1, 2}};
        p.fill(0, 0, 0, 6, 0, 6, w); p.ring(0, 1, 0, 6, hh + 1, 6, w); p.air(1, 1, 1, 5, hh + 4, 5); p.fill(1, hh, 1, 5, hh, 5, Pal.of("spruce_planks"));
        for (int k = 1; k <= hh; k++) { int[] a = q[k % 16]; p.set(a[0], k, a[1], Pal.of("smooth_sandstone")); for (int v = 1; v <= 3; v++) p.set(a[0], k + v, a[1], Pal.AIR); }
        for (int x : new int[]{0, 6}) for (int z : new int[]{0, 6}) p.fill(x, hh + 2, z, x, hh + 4, z, w);
        p.fill(0, hh + 5, 0, 6, hh + 5, 6, Pal.of("packed_mud")); for (int x = 0; x < 7; x += 2) { p.set(x, hh + 6, 0, w[0]); p.set(x, hh + 6, 6, w[0]); }
        p.air(0, 1, 3, 0, 3, 3); for (int y = 5; y < hh - 1; y += 4) { p.set(3, y, 0, Pal.AIR); p.set(0, y + 1, 3, Pal.AIR); p.set(6, y, 3, Pal.AIR); } p.set(3, hh + 4, 3, House.LAMP); p.set(3, 3, 3, Pal.AIR);
        for (int y = 4; y < hh; y += 6) p.set(3, y, 5, Pal.of("sea_lantern"));
    }

    // ---- バザール ----
    /** 十字の屋根つき商店街。通りは幅7・高さ5で車両も通れる。店の屋上を歩ける */
    private void bazaar() {
        paint(-22, -22, 22, 18, PLAZA);
        piece(-20, -24, 20, 20, c -> { Pen p = new Pen(c, -20, 66, -22, 0, 9); arm(p, 0, 7, 13, 13, false); arm(p, 27, 7, 13, 13, false); });
        mark(-20, -15, -8, -7, BUILD); mark(7, -15, 20, -7, BUILD); mark(-20, 3, -8, 11, BUILD); mark(7, 3, 20, 11, BUILD);
        draw(-20, 66, -7, 13, 5, 2, 1, p -> shops(p, 13)); draw(8, 66, -7, 13, 5, 2, 1, p -> shops(p, 13));
        draw(-20, 66, 3, 13, 5, 0, 1, p -> shops(p, 13)); draw(8, 66, 3, 13, 5, 0, 1, p -> shops(p, 13));
        for (int[] a : new int[][]{{-8, -22, 1}, {8, -22, 3}, {-8, 18, 1}, {8, 18, 3}}) site(null, a[0] + (a[2] == 1 ? -6 : 6), a[1], 12, 11, a[2], 1, p -> House.draw(p, 12, 11, 2, Styles.SAND, p.rnd(2, 2, 2, 3) == 0 ? 2 : 0));
        site("隊商宿", -21, 34, 20, 14, 0, 1, p -> House.draw(p, 20, 14, 2, Styles.MUD, 1)); site("両替屋", 14, 32, 11, 10, 0, 1, p -> House.draw(p, 11, 10, 3, Styles.SAND, 0));
        site("茶館", -14, -38, 14, 11, 2, 1, p -> House.draw(p, 14, 11, 2, Styles.MUD, 2)); site("塔", -28, 20, 7, 7, 0, 0, p -> windtower(p, 14)); site("北の塔", 34, -34, 7, 7, 0, 0, p -> windtower(p, 14));
        homes(new int[][]{{-42, 12, 1, 2}, {-42, -13, 1, 2}, {-44, -28, 1, 1}, {-32, -30, 0, 2}, {-42, 34, 1, 1}, {-40, 50, 2, 2}, {-20, 52, 0, 1}, {0, 48, 0, 2}, {42, 14, 3, 2}, {42, -14, 3, 2}, {46, -30, 3, 1}, {24, -42, 2, 1}, {42, 32, 3, 1}, {44, 50, 3, 2}, {-22, -56, 0, 2}, {20, -56, 0, 1}, {-40, -46, 1, 1}, {42, -48, 3, 2}, {-8, 66, 0, 1}});
        String[] col = {"red", "orange", "light_blue", "yellow", "green"};
        for (int[] a : new int[][]{{-14, -4, 0}, {13, 1, 2}, {-5, -14, 1}, {4, 12, 3}, {0, -20, 0}, {1, 20, 2}, {-6, 34, 1}, {4, 40, 3}}) prop(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, col[p.rnd(1, 1, 1, 5)]));
        prop(-3, 6, 6, 2, 2, p -> Props.bags(p, 6)); prop(4, -9, 6, 2, 0, p -> Props.bags(p, 6)); prop(9, -1, 2, 6, 0, p -> { for (int z = 0; z < 6; z++) p.mix(0, 1, z, Props.BAG); }); prop(-24, 8, 3, 6, 1, p -> Props.car(p, true)); prop(-1, -25, 5, 5, 0, Props::nest);
    }
    private static void arm(Pen p, int x0, int z0, int n, int w, boolean v) {
        // 通りの上の丸屋根。4ブロックごとに明かり取り
        for (int x = x0; x < x0 + n; x++) for (int z = z0 + 7; z < z0 + 14; z++) {
            int k = Math.min(z - z0 - 7, z0 + 13 - z), y = 6 + Math.min(2, k);
            if (x % 5 == 2 && k > 0) continue;
            p.mix(x, y, z, Pal.mix("mud_bricks*4", "packed_mud"));
            if (k == 0) p.mix(x, 6, z, Pal.mix("cut_sandstone"));
            if (x % 5 == 0 && k == 3) p.set(x, 7, z, House.LAMP);
        }
    }
    /** 奥行き5の店が並ぶ長屋。正面は開き、上は通路 */
    private static void shops(Pen p, int n) {
        short[] w = Pal.mix("smooth_sandstone*3", "sandstone*2", "mud_bricks*2");
        p.air(0, 1, 0, n - 1, 5, 4);
        for (int x = 0; x < n; x++) { p.fill(x, 1, 4, x, 4, 4, w); p.fill(x, 5, 0, x, 5, 4, w); if (x % 4 == 0) p.fill(x, 1, 0, x, 4, 4, w); else p.fill(x, 4, 0, x, 4, 0, Pal.of("stripped_spruce_log[axis=x]")); p.mix(x, 6, 4, w); }
        for (int x = 2; x < n; x += 4) { p.set(x, 4, 2, House.LAMP); p.set(x, 1, 3, Pal.of(p.rnd(x, 1, 1, 2) == 0 ? "barrel[facing=up]" : "bookshelf")); p.set(x + 1, 1, 3, Pal.of(p.rnd(x, 2, 1, 2) == 0 ? "red_wool" : "decorated_pot[facing=north]")); p.air(x, 1, 4, x, x == 6 ? 3 : 0, 4); }
        for (int k = 0; k < 5; k++) { p.air(k + 5, 6, 4, k + 5, 6, 4); p.fill(k + 5, 1, 5, k + 5, k, 5, w); p.set(k + 5, k + 1, 5, Pal.of("sandstone_stairs[facing=east]")); }
        p.fill(10, 1, 5, 10, 5, 5, w);
    }

    // ---- 隊商の砦 ----
    /** 四方に門のある古い砦。外壁の上は歩け、四隅の塔へ続く。中庭に長屋の店 */
    private void castle() {
        int cx = -190, y = 66, H = 22;
        flat(cx, 0, 27, 27, y, 8);
        paint(cx - 19, -19, cx + 19, 19, PLAZA);
        for (int[] a : new int[][]{{-22, -22, 22, -20}, {-22, 20, 22, 22}, {-22, -22, -20, 22}, {20, -22, 22, 22}}) for (int z = a[1]; z <= a[3]; z++) for (int x = a[0]; x <= a[2]; x++) if (Math.abs(x) > 4 && Math.abs(z) > 4) mark(cx + x, z, cx + x, z, BUILD);
        piece(cx - 27, -27, cx + 27, 27, c -> {
            Pen p = new Pen(c, cx, y, 0, 0, 3);
            for (int z = -H; z <= H; z++) for (int x = -H; x <= H; x++) {
                int m = Math.max(Math.abs(x), Math.abs(z)), n = Math.min(Math.abs(x), Math.abs(z));
                if (m < H - 2) continue;
                if (n <= 4) {                                              // 門。内側の高さは 6
                    p.air(x, 1, z, x, 6, z);
                    if (n == 4) p.fill(x, 1, z, x, 6, z, STONE); else p.fill(x, 7, z, x, 7, z, STONE);
                    if (n == 4) p.fill(x, 7, z, x, 7, z, STONE);
                    if (m == H) p.fill(x, 8, z, x, 8 + (n & 1), z, ADOBE);
                    continue;
                }
                int up = n <= 6 ? 5 + 7 - n : 5;                             // 門の上へ 2 段上がる
                p.fill(x, 0, z, x, up, z, ADOBE); p.air(x, up + 1, z, x, up + 4, z);
                if (m == H) p.fill(x, up + 1, z, x, up + 1 + (n % 3 > 0 ? 1 : 0), z, ADOBE);
            }
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
                for (int a = 18; a <= 26; a++) for (int b = 18; b <= 26; b++) {   // 塔
                    boolean e = a == 18 || a == 26 || b == 18 || b == 26;
                    p.fill(sx * a, 0, sz * b, sx * a, 5, sz * b, ADOBE);
                    p.air(sx * a, 6, sz * b, sx * a, 9, sz * b);
                    if (e && !(a == 18 && b > 19 && b < 22 || b == 18 && a > 19 && a < 22) && !(a % 4 == 0 || b % 4 == 0)) p.fill(sx * a, 6, sz * b, sx * a, 9, sz * b, ADOBE);
                    else if (e && (a == 26 || b == 26)) p.fill(sx * a, 6, sz * b, sx * a, 6, sz * b, ADOBE);
                    p.fill(sx * a, 10, sz * b, sx * a, 10, sz * b, STONE);
                    if (e && (a + b & 1) == 0) p.fill(sx * a, 11, sz * b, sx * a, 11, sz * b, ADOBE);
                }
                p.set(sx * 22, 9, sz * 22, House.LAMP);
                for (int k = 0; k < 5; k++) for (int x = 18; x < 20; x++) {       // 中庭から壁の上へ
                    p.fill(sx * x, 1, sz * (7 + k), sx * x, k, sz * (7 + k), ADOBE);
                    p.set(sx * x, k + 1, sz * (7 + k), House.stair("mud_brick", sz > 0 ? "south" : "north"));
                    p.air(sx * x, k + 2, sz * (7 + k), sx * x, k + 5, sz * (7 + k));
                }
            }
        });
        for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) { mark(cx + sx * 22 - 4, sz * 22 - 4, cx + sx * 22 + 4, sz * 22 + 4, BUILD); mark(cx + (sx < 0 ? -19 : 18), sz < 0 ? -12 : 7, cx + (sx < 0 ? -18 : 19), sz < 0 ? -7 : 12, BUILD); }
        for (int x : new int[]{cx - 18, cx + 5}) { draw(x + (x < cx ? 1 : 0), y, -17, 12, 5, 2, 1, p -> shops(p, 12)); draw(x + (x < cx ? 1 : 0), y, 13, 12, 5, 0, 1, p -> shops(p, 12)); mark(x, -18, x + 13, -13, BUILD); mark(x, 13, x + 13, 18, BUILD); }
        prop(cx - 10, -8, 5, 5, 0, this::well);
        for (int[] a : new int[][]{{-11, 8, 2}, {11, 9, 2}, {11, -8, 0}}) prop(cx + a[0], a[1], 5, 4, a[2], p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "red" : "orange"));
        for (int[] a : new int[][]{{0, -9, 0}, {0, 9, 2}}) prop(cx + a[0], a[1], 7, 2, a[2], p -> Props.bags(p, 7));
        prop(cx - 14, 0, 3, 3, 0, Props::crates); prop(cx + 7, 5, 3, 3, 0, Props::crates); prop(cx - 7, 5, 3, 3, 0, Props::barrels);
        homes(new int[][]{{-226, 14, 3, 2}, {-226, -14, 3, 1}, {-228, 28, 3, 1}, {-228, -28, 3, 2}, {-206, 38, 0, 1}, {-190, 40, 0, 2}, {-174, 38, 0, 1}, {-206, -38, 2, 2}, {-190, -40, 2, 1}, {-174, -38, 2, 2}, {-142, 12, 3, 2}, {-142, -12, 3, 1}, {-142, 36, 3, 1}, {-142, -36, 3, 1}, {-198, 54, 0, 1}, {-180, 54, 0, 2}, {-198, -54, 2, 1}, {-180, -54, 2, 1}, {-242, 12, 1, 1}, {-242, -12, 1, 1}});
    }

    private void well(Pen p) { p.ring(0, 1, 0, 4, 1, 4, Pal.mix("sandstone")); p.fill(1, 1, 1, 3, 1, 3, Pal.of("smooth_sandstone")); for (int e : new int[]{0, 4}) p.fill(e, 1, 2, e, 3, 2, Pal.of("spruce_fence")); p.fill(0, 4, 1, 4, 4, 3, Pal.of("spruce_slab")); }

    // ---- 採石場 ----
    private void quarry() {
        site("砕石場", 206, -14, 14, 18, 3, 1, p -> House.hall(p, 14, 18, 9, Pal.mix("light_gray_concrete*3", "brown_terracotta"), Pal.mix("orange_concrete"), Pal.mix("gray_concrete*3", "cyan_terracotta"), true, true));
        site("採石場の事務所", 156, 22, 14, 11, 1, 1, p -> House.draw(p, 14, 11, 2, Styles.PLANT, 1)); site("火薬庫", 156, -22, 9, 9, 1, 1, p -> House.draw(p, 9, 9, 1, Styles.BUNKER, 0));
        site("大型クレーン", 200, 16, 14, 11, 0, 0, Works::gantry);
        site("骨材タンク", 158, -40, 9, 9, 3, 1, p -> Props.oilTank(p, 4, 10, "white", false)); site("骨材タンク", 146, -34, 9, 9, 3, 1, p -> Props.oilTank(p, 4, 10, "white", false));
        site("整備場", 152, 44, 15, 20, 1, 1, p -> House.hall(p, 15, 20, 8, Pal.mix("light_gray_terracotta*3", "terracotta"), Pal.mix("bricks"), Pal.mix("gray_concrete*4", "brown_terracotta"), true, false)); site("給水塔", 196, -52, 8, 8, 0, 1, Props::waterTower);
        // 切り出した石。二段積みで、戦車も隠れる
        int[][] cut = {{182, -14}, {190, -20}, {180, 12}, {188, 20}, {198, 6}, {204, 4}, {176, -28}, {186, 32}, {200, -30}, {212, 20}, {216, 2}, {180, -36}, {196, 40}, {220, -20}};
        for (int[] a : cut) prop(a[0], a[1], 5, 4, rnd.nextInt(4), p -> { int n = 2 + p.rnd(1, 1, 1, 2); p.fill(0, 1, 0, 4, 2, 3, STONE); p.fill(p.rnd(2, 1, 1, 2), 3, 0, 3, n, 3, STONE); });
        prop(181, -5, 7, 2, 1, p -> Props.bags(p, 7)); prop(199, -4, 7, 2, 3, p -> Props.bags(p, 7)); prop(186, 9, 5, 5, 2, Props::nest); prop(192, -10, 3, 9, 0, p -> Props.truck(p, true)); prop(186, -27, 3, 9, 1, p -> Props.truck(p, false));
        homes(new int[][]{{146, 14, 3, 1}, {146, -14, 3, 1}, {182, 58, 0, 1}, {198, 58, 0, 2}, {214, 56, 0, 1}, {180, -58, 2, 1}, {212, -60, 2, 1}, {252, 14, 1, 1}, {256, 46, 0, 1}});
        scatter(26, 146, -56, 244, 56, 3, 3, Props::crates); scatter(14, 146, -56, 244, 56, 3, 7, p -> Props.container(p, 0, true)); scatter(12, 146, -56, 244, 56, 7, 2, p -> Props.jersey(p, 7));
    }

    // ---- 地下施設の外の駐屯地と、製油所・ダムの西側 ----
    private void garrison() {
        site("検問所", -84, -162, 9, 9, 1, 1, p -> House.draw(p, 9, 9, 1, Styles.BUNKER, 0)); site("兵舎", -80, -136, 18, 10, 2, 1, p -> House.draw(p, 18, 10, 2, Styles.BUNKER, 1)); site("兵舎", -78, -178, 18, 10, 0, 1, p -> House.draw(p, 18, 10, 2, Styles.BUNKER, 0));
        site("監視塔", -112, -136, 7, 7, 0, 1, Works::guard); site("監視塔", -112, -166, 7, 7, 2, 1, Works::guard); site("監視塔", -156, -98, 7, 7, 0, 1, Works::guard); site("監視塔", -160, -206, 7, 7, 2, 1, Works::guard);
        site("電探", -84, -200, 7, 7, 0, 2, Works::radar); site("防空陣地", -122, -218, 15, 15, 0, 1, p -> { Works.revet(p, 15, 15); Works.launcher(p.at(4, 0, 3, 0)); }); site("防空陣地", -204, -204, 15, 15, 1, 1, p -> { Works.revet(p, 15, 15); Works.launcher(p.at(4, 0, 3, 0)); });
        site("坑口の車庫", -174, -92, 15, 18, 2, 1, p -> House.hall(p, 15, 18, 8, Pal.mix("light_gray_concrete*3", "andesite"), Pal.mix("green_concrete"), Pal.mix("gray_concrete*4", "brown_terracotta"), true, false));
        for (int[] a : new int[][]{{-90, -141, 1}, {-90, -157, 1}, {-108, -142, 3}, {-108, -158, 3}, {-150, -104, 0}, {-136, -104, 0}, {-152, -198, 2}, {-138, -192, 2}, {-118, -110, 1}, {-116, -190, 1}}) prop(a[0], a[1], 6, 2, a[2], p -> Props.hesco(p, 6, 2));
        for (int[] a : new int[][]{{-92, -170}, {-72, -120}, {-128, -188}, {-160, -88}, {-66, -190}}) prop(a[0], a[1], 5, 7, 0, p -> Props.tent(p, "green"));
        scatter(16, -124, -224, -62, -106, 3, 7, p -> Props.container(p, 0, true)); scatter(16, -124, -224, -62, -106, 3, 3, Props::crates); scatter(10, -124, -224, -62, -106, 7, 2, p -> Props.jersey(p, 7));
        // 製油所の社宅と門前
        for (int[] a : new int[][]{{100, 134, 1}, {100, 166, 1}, {102, 186, 1}, {98, 204, 1}, {86, 170, 1}, {140, 204, 0}, {158, 206, 0}, {140, 112, 2}}) site(null, a[0], a[1], 13, 10, a[2], 1, p -> House.draw(p, 13, 10, 2, p.rnd(1, 1, 1, 2) == 0 ? Styles.BRICK : Styles.PANEL2, p.rnd(2, 1, 1, 4) == 0 ? 2 : 0));
        site("出荷場", 176, 118, 16, 22, 1, 1, p -> House.hall(p, 16, 22, 8, Pal.mix("light_gray_concrete*3", "white_concrete"), Pal.mix("orange_concrete"), Pal.mix("gray_concrete*4", "brown_terracotta"), true, true));
        scatter(20, 88, 108, 200, 208, 3, 7, p -> Props.container(p, 0, true)); scatter(10, 88, 108, 200, 208, 3, 9, p -> Props.truck(p, true)); scatter(16, 88, 108, 200, 208, 3, 3, Props::barrels); scatter(12, 88, 108, 200, 208, 7, 2, p -> Props.jersey(p, 7));
        // ダムの作業員街
        for (int[] a : new int[][]{{106, -134, 1}, {106, -166, 1}, {104, -184, 1}, {90, -132, 1}, {90, -168, 1}, {140, -204, 2}, {98, -206, 1}, {106, -116, 1}}) site(null, a[0], a[1], 13, 10, a[2], 1, p -> House.draw(p, 13, 10, 2, p.rnd(1, 1, 1, 2) == 0 ? Styles.PLANT : Styles.PANEL, p.rnd(2, 1, 1, 4) == 0 ? 2 : 0));
        site("資材倉庫", 88, -194, 14, 20, 1, 1, p -> House.hall(p, 14, 20, 8, Pal.mix("white_concrete*4", "light_gray_concrete"), Pal.mix("blue_concrete"), Pal.mix("light_gray_concrete*3", "gray_concrete"), true, false));
        scatter(20, 82, -212, 158, -104, 3, 7, p -> Props.container(p, 0, true)); scatter(10, 82, -212, 158, -104, 3, 9, p -> Props.truck(p, false)); scatter(16, 82, -212, 158, -104, 3, 3, Props::crates); scatter(12, 82, -212, 158, -104, 7, 2, p -> Props.jersey(p, 7));
    }

    // ---- 周辺 ----
    /** 土の家をまとめて置く。{x, z, 向き, 階数} */
    private void homes(int[][] q) {
        for (int[] a : q) { int n = hash2(a[0], a[1]), w = 11 + n % 3, d = 9 + n / 7 % 3, dm = n / 31 % 5 == 0 ? 2 : n / 31 % 5 == 1 ? 1 : 0; House.Style s = n / 5 % 2 == 0 ? Styles.MUD : Styles.SAND; site(null, a[0], a[1], w, d, a[2], 1, p -> House.draw(p, w, d, a[3], s, dm)); }
    }

    private static void mudwall(Pen p, int n) { for (int x = 0; x < n; x++) { int v = p.rnd(x, 3, 3, 6) == 0 ? 1 : p.rnd(x / 4, 5, 3, 4) == 0 ? 2 : 3; for (int y = 1; y <= v; y++) p.mix(x, y, 0, ADOBE); } }

    /** 広場を囲む小さな集落。道にかかる家は建たない */
    private void hamlet(int cx, int cz, boolean tower) {
        homes(new int[][]{{cx - 20, cz - 12, 1, 1}, {cx - 20, cz + 8, 1, 2}, {cx + 20, cz - 11, 3, 2}, {cx + 20, cz + 9, 3, 1}, {cx - 5, cz - 21, 2, 1}, {cx + 11, cz - 23, 2, 2}, {cx - 7, cz + 22, 0, 2}, {cx + 9, cz + 22, 0, 1}, {cx - 34, cz - 3, 1, 1}, {cx + 34, cz, 3, 1}});
        if (tower) site("見張りの塔", cx + 8, cz + 8, 7, 7, 0, 0, p -> windtower(p, 12));
        prop(cx - 6, cz - 7, 5, 5, 0, this::well); prop(cx + 7, cz - 7, 5, 4, 2, p -> Props.stall(p, "cyan")); prop(cx - 6, cz + 9, 3, 6, 1, p -> Props.car(p, true));
        for (int[] a : new int[][]{{-28, -20, 0}, {28, -20, 0}, {-28, 20, 0}, {28, 20, 0}, {-12, -31, 1}, {14, 32, 1}, {-31, 12, 1}, {31, -13, 1}}) prop(cx + a[0], cz + a[1], 9, 1, a[2], p -> mudwall(p, 9));
        scatter(6, cx - 26, cz - 26, cx + 26, cz + 26, 3, 3, Props::crates); scatter(5, cx - 26, cz - 26, cx + 26, cz + 26, 1, 1, Props::palm);
    }

    /** 塀で囲った果樹園。塀は所々切れている */
    private void orchard(int x1, int z1, int x2, int z2) {
        for (int x = x1 + 5; x < x2 - 3; x += 12) for (int z : new int[]{z1, z2}) prop(x, z, 9, 1, 0, p -> mudwall(p, 9));
        for (int z = z1 + 6; z < z2 - 3; z += 12) for (int x : new int[]{x1, x2}) prop(x, z, 9, 1, 1, p -> mudwall(p, 9));
        for (int z = z1 + 5; z < z2 - 2; z += 7) for (int x = x1 + 5 + (z & 1) * 3; x < x2 - 2; x += 7) prop(x, z, 1, 1, 0, p -> Props.round(p, "acacia_log", "azalea_leaves", 3, 2.4));
    }

    /** 途中の出撃地点。土盛りの囲いで敵の目から隠す */
    private void hide(int x, int z) {
        for (int s : new int[]{-1, 1}) { for (int k = -1; k <= 1; k += 2) { prop(x + k * 6, z + s * 11, 8, 2, 0, p -> Props.hesco(p, 8, 3)); prop(x + s * 11, z + k * 6, 6, 2, 1, p -> Props.hesco(p, 6, 3)); } prop(x, z + s * 15, 6, 2, 0, p -> Props.hesco(p, 6, 3)); }
        prop(x - 14, z - 10, 5, 7, 0, p -> Props.tent(p, "green")); prop(x + 15, z + 10, 3, 3, 0, Props::crates);
    }

    private void outskirts() {
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (b != def.blue() && b != def.red()) hide(b.x(), b.z());
        // 南北対称の塹壕と、尾根の上のトーチカ
        for (int t : new int[]{-1, 1}) for (int s : new int[]{-1, 1}) {
            trench(MUD, BANK, s * 12, t * 226, s * 26, t * 218, s * 42, t * 224, s * 56, t * 216);
            trench(MUD, BANK, s * 14, t * 116, s * 26, t * 122, s * 38, t * 116);
            trench(MUD, BANK, s * 176, t * 72, s * 186, t * 66, s * 200, t * 70, s * 210, t * 64);
            trench(MUD, BANK, s * 196, t * 222, s * 206, t * 214, s * 204, t * 200);
            trench(MUD, BANK, s * 258, t * 34, s * 264, t * 20, s * 260, t * 8);
            int x = s * 92, z = t * 76, y = y(x, z);
            flat(x, z, 4, 4, y, 4);
            site("尾根のトーチカ", x, z, 7, 7, s * t > 0 ? 0 : 2, 0, Props::pillbox);
            for (int[] a : new int[][]{{88, 46}, {98, 96}, {70, 60}, {112, 82}}) prop(s * a[0], t * a[1], 5, 5, t > 0 ? 0 : 2, Props::nest);
            site("峠の番所", s * 88, t * 13, 11, 9, t > 0 ? 0 : 2, 1, p -> House.draw(p, 11, 9, 2, Styles.MUD, 1));
            homes(new int[][]{{s * 72, t * 14, t > 0 ? 0 : 2, 1}, {s * 108, t * 14, t > 0 ? 0 : 2, 1}, {s * 66, t * 164, t > 0 ? 0 : 2, 1}, {s * 60, t * 138, t > 0 ? 2 : 0, 2}, {s * 62, t * 214, t > 0 ? 0 : 2, 1}, {s * 88, t * 232, t > 0 ? 0 : 2, 1}, {s * 24, t * 240, t > 0 ? 0 : 2, 1}, {s * 24, t * 206, t > 0 ? 0 : 2, 2}});
            hamlet(s * (t < 0 && s > 0 ? 248 : 236), t * 206, true);
            orchard(s > 0 ? 150 : -186, t > 0 ? 214 : -236, s > 0 ? 186 : -150, t > 0 ? 236 : -214);
        }
        hamlet(8, 150, true); hamlet(-10, -150, true);
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) {      // 本拠地の横。四隅から回り込める
            int f = t > 0 ? 0 : 2;
            way(LANE, 3, 4, 5, s * 124, t * 244, s * 132, t * 274, s * 190, t * 288, s * 246, t * 274, s * 262, t * 240);
            homes(new int[][]{{s * 146, t * 292, f, 1}, {s * 164, t * 268, f, 2}, {s * 206, t * 302, f, 1}, {s * 222, t * 266, f, 1}, {s * 270, t * 290, f, 1}, {s * 122, t * 300, f, 1}});
            orchard(s > 0 ? 166 : -196, t > 0 ? 292 : -314, s > 0 ? 196 : -166, t > 0 ? 314 : -292);
        }
        hamlet(-194, 88, false); hamlet(202, 90, false); hamlet(-200, -84, false);
        homes(new int[][]{{190, -74, 2, 1}, {206, -78, 2, 2}, {226, -66, 3, 1}, {244, -62, 3, 1}, {250, -88, 0, 1}, {168, -66, 3, 2}, {-248, 40, 1, 1}, {-262, 116, 1, 1}, {262, 116, 3, 1}, {-262, -112, 1, 1}, {268, -46, 3, 1}, {-262, -46, 1, 1}});
        orchard(-240, 112, -204, 140); orchard(206, 116, 242, 146); orchard(-246, -146, -214, -112); orchard(246, -36, 272, -8); orchard(-272, 40, -246, 66);
        orchard(20, 176, 52, 198); orchard(-52, 176, -20, 198); orchard(20, -198, 52, -176); orchard(-52, -198, -20, -176);
    }

    private static void rock(Pen p) { double q = 1.5 + p.rnd(1, 1, 1, 15) / 10.0; for (int x = -1; x < 6; x++) for (int z = -1; z < 6; z++) for (int y = 0; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.4 + y * y * 0.9) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, ROCK); }

    /** 崩れた小屋。胸の高さから頭の高さの壁が四方に残る */
    private static void ruin(Pen p) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 7; z++) { boolean e = x == 0 || x == 7 || z == 0 || z == 6; if (!e || x == 3 && z == 0 || x == 4 && z == 6) continue; for (int y = 1; y <= 1 + p.rnd(x / 2, 1, z / 2, 3); y++) p.mix(x, y, z, ADOBE); }
        p.mix(2, 1, 4, ROCK); p.mix(5, 1, 2, ROCK);
    }

    private void dress() {
        for (int[] road : new int[][]{SPINE, WEST, EAST}) {
            along(20, 6, false, (x, z, r) -> { if (Math.abs(z) < 262) prop(x, z, 1, 1, r, Props::pole); }, road);
            along(16, 8, true, (x, z, r) -> { switch (rnd.nextInt(8)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, r + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.bags(p, 6)); case 3 -> prop(x, z, 7, 2, r + 1 & 3, p -> Props.jersey(p, 7)); case 4 -> prop(x, z, 3, 6, r + 1 & 3, p -> Props.car(p, true)); case 5 -> prop(x, z, 9, 1, r + 1 & 3, p -> mudwall(p, 9)); case 6 -> prop(x, z, 5, 5, r, Zagros::rock); default -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.hesco(p, 6, 2)); } }, road);
        }
        // 13 ブロックごとに 1 つは身を隠せる物を置く。林・岩場・畑の塀と、場所ごとにまとまりを持たせる
        for (int gz = -312; gz <= 312; gz += 13) for (int gx = -312; gx <= 312; gx += 13) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), k = rnd.nextInt(12), rot = rnd.nextInt(4);
            if (Math.abs(z) > 256 && Math.abs(x) < 108) continue;             // 本拠地の前は空ける
            double n = noise(x / 52.0, z / 52.0, 71);
            boolean ok = switch (k) {
                case 0 -> prop(x, z, 8, 7, rot, Zagros::ruin);
                case 1 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 2 -> prop(x, z, 5, 5, rot, Props::nest);
                case 3 -> n > 0 ? prop(x, z, 10, 1, rot, p -> mudwall(p, 10)) : prop(x, z, 6, 2, rot, p -> Props.hesco(p, 6, 2));
                case 4 -> n > 0 && prop(x, z, 11, 1, rot, p -> mudwall(p, 11));
                default -> false;
            };
            if (ok) continue;
            if (n > 0.12) for (int j = 0; j < 3; j++) prop(x + rnd.nextInt(-4, 5), z + rnd.nextInt(-4, 5), 1, 1, 0, p -> Props.round(p, "acacia_log", "acacia_leaves", 3, 2.7));
            else { prop(x, z, 5, 5, rot, Zagros::rock); if (n < -0.3) prop(x + 5, z + 4, 5, 5, rot, Zagros::rock); }
        }
        for (int k = 0; k < 150; k++) crater(rnd.nextInt(-300, 300), rnd.nextInt(-250, 250), rnd.nextInt(2, 4), MUD);
        scatter(40, -300, -250, 300, 250, 3, 3, Props::hedgehog); scatter(16, -260, -240, 260, 240, 5, 8, Props::tank);
        scatter(120, -400, -400, 400, 400, 1, 1, Props::snag);
    }
}
