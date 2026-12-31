package work.maiotanet.modernwarfare.maps;

import java.util.ArrayList;
import java.util.List;

/** 礁湖を囲む珊瑚の環礁。白砂の島々を土手道と浅瀬で結び、北に滑走路、南に座礁した貨物船、北東に燃料基地、南西に水上の小屋、
 * 中央の小島に円い砦。本拠地は東(青)と西(赤)の島 */
final class Atoll extends Plan {
    private static final Pave CAUSEWAY = new Pave(Pal.mix("light_gray_concrete*3", "andesite", "smooth_stone*2"), Pal.mix("cobblestone*2", "sandstone", "stone"), 1, (short) 0);
    private static final Pave SHELL = new Pave(Pal.mix("smooth_sandstone*3", "gravel", "calcite"), Pal.mix("sand*2", "sandstone"), 1, (short) 0);
    private static final Pave PATH = new Pave(Pal.mix("packed_mud*2", "coarse_dirt", "gravel"), Pal.mix("sand"), 1, (short) 0);
    private static final short[] BEACH = Pal.mix("sand"), ROCKS = Pal.mix("sandstone*2", "smooth_sandstone", "calcite*2", "andesite"), CONC = Pal.mix("light_gray_concrete*4", "smooth_stone*2", "andesite"),
            WOOD = Pal.mix("spruce_planks*3", "oak_planks", "stripped_spruce_wood"), REEF = Pal.mix("brain_coral_block", "tube_coral_block", "horn_coral_block", "fire_coral_block", "bubble_coral_block", "sand*2"),
            FORT = Pal.mix("stone_bricks*4", "mossy_stone_bricks", "andesite*2", "cracked_stone_bricks");

    private static final House.Style HUT = new House.Style(Pal.mix("bamboo_planks*3", "stripped_bamboo_block"), Pal.mix("stripped_jungle_log[axis=y]*2", "jungle_planks"), Pal.mix("stripped_jungle_wood"),
            Pal.mix("jungle_planks"), Pal.mix("spruce_planks"), "spruce", Pal.of("iron_bars"), 2, 4, 10, false, 0, true, "cottage");

    /** 地図の定義。旗は A〜G の順 */
    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "燃料基地", 150, -140, 24), Maps.flag("B", "椰子の村", 150, 140, 24), Maps.flag("C", "礁湖の砦", 0, 0, 22),
                Maps.flag("D", "水上の小屋", -150, 140, 22), Maps.flag("E", "灯台の港", -150, -140, 24),
                Maps.flag("F", "座礁した貨物船", 0, 196, 24), Maps.flag("G", "環礁の滑走路", 0, -196, 24));
        return Maps.def("atoll", "珊瑚の環礁", "礁湖を囲む白砂の島々を土手道と浅瀬で渡り、燃料基地と滑走路、座礁した貨物船と水上の小屋、湖の中の砦を奪い合う", f, Maps.Edge.EAST, Maps.Edge.WEST,
                new MapDef.Base(96, 26, -90, 7), new MapDef.Base(84, -28, 90, 7), new MapDef.Base(-96, -26, -90, 7), new MapDef.Base(-84, 28, 90, 7),
                "東の島々", "礁湖の帯", "西の島々", 7000, false, "NAUTILUS_SHELL");
    }

    private List<int[]> roads;

    Atoll(MapDef d) { super(d, 62, "stone", 72303); }

    /** 中心(cx,cz)の島。半径 r の内側が陸で、浜をなだらかに下る高さ */
    private static double islet(int x, int z, double cx, double cz, double r, double n) {
        double q = Math.hypot(x - cx, z - cz) + n * 7;
        return 63.6 + Math.min(2.6, (r - q) * 0.22);
    }

    @Override public double land(int x, int z) {
        double n = noise(x / 19.0, z / 19.0, 311), n2 = fbm(x, z, 46, 3, 313);
        double r = Math.hypot(x, z), deg = Math.toDegrees(Math.atan2(z, x));
        // 環礁の輪。ところどころの水路で切れる
        double gap = 99;
        for (int g : new int[]{-160, -112, -68, -22, 20, 66, 114, 158}) gap = Math.min(gap, Math.abs(Math.IEEEremainder(deg - g, 360)));
        double w = 31 + 13 * n2 + 7 * n, ring = Math.abs(r - 204 - 7 * noise(deg / 23.0, 1, 315)) - w;
        double in = -ring;
        in = Math.min(in, (gap - 4.6 - 1.5 * n) * 4);
        double h = in > 0 ? 63 + Math.min(3.4, in * 0.2) + Math.max(0, n2) * 2.4 * Math.min(1, in / 16) : 0;
        if (in <= 0) {
            boolean lagoon = r < 204;
            h = 62.4 + Math.max(in, ring > 0 ? -60 : -10) * (lagoon ? 0.34 : 0.55);
            h = Math.max(h, lagoon ? 56 + 3.4 * noise(x / 26.0, z / 26.0, 317) : 47 + 2 * n);
        }
        h = Math.max(h, islet(x, z, 0, 0, 47, n2));                                         // 礁湖の中の小島
        for (int[] p : new int[][]{{96, 26}, {84, -28}, {-96, -26}, {-84, 28}}) h = Math.max(h, islet(x, z, p[0], p[1], 24, n));   // 途中の出撃地点の小島
        for (int s = -1; s <= 1; s += 2) {                                                  // 本拠地の島と、隅の小島
            double bx = Math.abs(Math.abs(x) - 306) - 62 + 8 * n2, bz = Math.abs(z) - 118 + 9 * n;
            if (Math.abs(x) > 230) h = Math.max(h, 63.6 + Math.min(2.6, -Math.max(bx, bz) * 0.22));
            for (int t = -1; t <= 1; t += 2) h = Math.max(h, islet(x, z, s * 258, t * 236, 30, n));
            h = Math.max(h, islet(x, z, s * 74, s * 96, 15, n));
            h = Math.max(h, islet(x, z, s * 96, -s * 78, 12, n));
        }
        h = Math.max(h, islet(x, z, 30, -348, 44, n2)); h = Math.max(h, islet(x, z, -52, 352, 40, n2));
        return Math.max(h, 46);
    }


    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        double n = noise(x / 13.0, z / 13.0, 319);
        s.sub = Pal.of("sandstone");
        if (h < sea) {
            s.top = Pal.of("sand");
            if (h >= 55 && noise(x / 7.0, z / 7.0, 321) > 0.32) { s.top = REEF[Pal.hash(x / 3, 2, z / 3) % REEF.length]; }
            return;
        }
        if (h >= 66 && n > -0.05) { s.top = Pal.of(n > 0.45 ? "moss_block" : "grass_block"); s.sub = Pal.of("dirt");
            if (r < 30) s.deco = Pal.of("short_grass"); else if (r < 38) s.deco = Pal.of("fern"); else if (r < 41) s.deco = Pal.of("bush"); return; }
        s.top = Pal.of(n < -0.55 ? "smooth_sandstone" : "sand");
        if (h >= 64 && r < 5) s.deco = Pal.of("short_dry_grass"); else if (h >= 64 && r == 7) s.deco = Pal.of("dead_bush");
    }

    private void rd(Pave p, int w, int... pts) { way(p, w, 6, p == PATH ? 6 : 9, pts); if (p != PATH) roads.add(pts); }

    /** 土手道の土台。海の中に岩を積んで路面の高さにする */
    private void mole(int half, int... pts) {
        for (double[] q : curve(pts)) for (int z = (int) q[1] - half - 2; z <= q[1] + half + 2; z++) for (int x = (int) q[0] - half - 2; x <= q[0] + half + 2; x++) {
            double d = Math.hypot(x - q[0], z - q[1]);
            if (d > half + 2 || !in(x, z)) continue;
            int k = i(x, z);
            double v = d <= half ? 64 : 62;
            if (hf[k] < v) { hf[k] = (float) v; paint(x, z, ROCKS); }
        }
    }

    @Override public void build() {
        roads = new ArrayList<>();
        prepare(65, 65, 65, 65, 65, 65, 65, 65, 65);
        flat(152, -142, 34, 32, 65, 10);
        flat(152, 142, 34, 32, 65, 10);
        flat(-152, -142, 34, 32, 65, 10);
        flat(-150, 134, 24, 24, 65, 10);
        flat(0, -200, 96, 22, 65, 10);
        flat(0, 0, 30, 30, 65, 10);
        roadnet();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 7, f.z() - 7, f.x() + 7, f.z() + 7, CLEAR);
        sandbars();
        fort();
        fuel();
        runway();
        wreck();
        village();
        stiltHuts();
        harbour();
        ringHouses();
        for (MapDef.Flag f : def.flags()) post(f);
        dress();
        cover();
        plants();
    }

    private void roadnet() {
        int[] north = {262, -40, 232, -46, 204, -62, 184, -100, 150, -140, 104, -174, 62, -184, 0, -176, -62, -184, -104, -174, -150, -140, -184, -100, -204, -62, -232, -46, -262, -40};
        int[] south = {262, 40, 232, 46, 204, 62, 184, 100, 150, 140, 104, 176, 58, 196, 26, 210, -26, 210, -58, 196, -104, 176, -150, 140, -184, 100, -204, 62, -232, 46, -262, 40};
        int[] mid = {262, 0, 230, 0, 204, 0, 160, 6, 100, -6, 46, 0, 0, 0, -46, 0, -100, 6, -160, -6, -204, 0, -230, 0, -262, 0};
        mole(8, north); mole(8, south); mole(8, mid);
        int[][] links = {{0, -176, 8, -116, -6, -60, 0, 0}, {0, 210, -8, 130, 6, 60, 0, 0}, {204, -62, 210, 0, 204, 62}, {-204, -62, -210, 0, -204, 62}};
        for (int[] q : links) mole(6, q);
        rd(CAUSEWAY, 7, north); rd(CAUSEWAY, 7, south); rd(CAUSEWAY, 7, mid);
        for (int[] q : links) rd(SHELL, 7, q);
        for (int s = -1; s <= 1; s += 2) {
            // 外海側の浜の小道
            mole(3, s * 196, -92, s * 222, -130, s * 180, -188, s * 120, -212, s * 60, -218);
            mole(3, s * 196, 92, s * 222, 130, s * 180, 188, s * 120, 212, s * 62, 222);
            rd(PATH, 3, s * 196, -92, s * 222, -130, s * 180, -188, s * 120, -212, s * 60, -218, s * 40, -186);
            rd(PATH, 3, s * 196, 92, s * 222, 130, s * 180, 188, s * 120, 212, s * 62, 222, s * 40, 208);
        }
    }

    /** 礁湖の浅瀬。水面すれすれの砂州で、車両も渡れる */
    private void sandbars() {
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) {
            bar(s * 24, t * 26, s * 74, s * 96, 5);
            bar(s * 74, s * 96, s * 130, t * 130, 5);
            bar(s * 96, -s * 78, s * 150, t * 30, 4);
        }
        for (int s = -1; s <= 1; s += 2) { bar(s * 74, s * 96, s * 8, s * 140, 4); bar(s * 96, -s * 78, s * 40, -s * 170, 4); }
    }
    private void bar(int xa, int za, int xb, int zb, int w) {
        double len = Math.hypot(xb - xa, zb - za), ux = (xb - xa) / len, uz = (zb - za) / len;
        for (double t = 0; t <= len; t++) {
            double cx = xa + ux * t + 7 * noise(t / 17.0, xa / 9.0, 323), cz = za + uz * t + 7 * noise(t / 17.0, za / 9.0, 325);
            for (int z = (int) cz - w; z <= cz + w; z++) for (int x = (int) cx - w; x <= cx + w; x++) {
                if (Math.hypot(x - cx, z - cz) > w) continue;
                int k = i(x, z);
                if ((occ[k] & (ROAD | BUILD)) == 0 && hf[k] < sea) { hf[k] = sea; paint(x, z, BEACH); }
            }
        }
        for (double t = 8; t < len - 6; t += 11) { int x = (int) (xa + ux * t), z = (int) (za + uz * t); prop(x + 2, z + 2, 3, 3, 0, Atoll::rock); }
    }

    // ---- 礁湖の砦 ----
    private void fort() {
        paint(-20, -20, 20, 20, FORT);
        // 円い城壁。東西南北に車両の通れる口
        for (int z = -34; z <= 34; z++) for (int x = -34; x <= 34; x++) { double q = Math.hypot(x, z); if (q > 27 && q < 32 && Math.abs(x) > 7 && Math.abs(z) > 7) mark(x, z, x, z, BUILD); }
        piece(-34, -34, 34, 34, c -> {
            for (int z = -34; z <= 34; z++) for (int x = -34; x <= 34; x++) {
                double q = Math.hypot(x, z);
                if (q <= 27 || q >= 32 || Math.abs(x) <= 7 || Math.abs(z) <= 7) continue;
                for (int y = 63; y <= 70; y++) c.set(x, y, z, Pal.pick(FORT, x, y, z));
                if (q < 29) for (int y = 66; y <= 68; y++) if (Math.floorMod((int) (Math.atan2(z, x) * 14), 3) != 0) c.set(x, y, z, Pal.AIR);
                if (q > 30.8 && (x + z & 1) == 0) c.set(x, 71, z, Pal.pick(FORT, x, 71, z));
                if (q < 29 && y(x, z) <= 65) c.set(x, 69, z, Pal.of("stone_brick_slab[type=top]"));
            }
            for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) for (int k = 0; k < 6; k++) {   // 城壁へ上がる階段
                int x = s * (17 - k), z = t * 17;
                for (int v = 65; v <= 65 + k; v++) c.set(x, v, z, Pal.pick(FORT, x, v, z));
                c.set(x, 66 + k, z, Pal.of("stone_brick_stairs[facing=" + (s > 0 ? "west" : "east") + "]"));
                c.set(x, 66 + k, z + t, Pal.of("stone_bricks"));
                for (int e = 0; e < 3; e++) c.set(s * 11, 70, t * (17 + e), Pal.of("stone_bricks"));
            }
        });
        for (int s = -1; s <= 1; s += 2) {
            site("砦の兵舎", s * 16, -13, 12, 9, 2, 0, p -> House.draw(p, 12, 9, 1, Styles.SAND, 0));
            site("砦の倉", s * 16, 13, 12, 9, 0, 0, p -> House.draw(p, 12, 9, 1, Styles.SAND, 1));
            prop(s * 12, 0, 2, 6, 0, p -> Props.bags(p.at(0, 0, 0, 1), 6));
        }
        site("砦の電探", -10, -25, 7, 7, 0, 0, Works::radar);
        site("砦の見張り", 11, 25, 5, 5, 0, 0, p -> Props.tower(p, 10, "jungle"));
    }

    // ---- 燃料基地 ----
    private void fuel() {
        paint(122, -170, 182, -114, CONC);
        for (int[] a : new int[][]{{132, -162}, {152, -168}, {172, -158}, {176, -122}}) site("燃料槽", a[0], a[1], 15, 15, 0, 0, p -> Props.oilTank(p, 7, 9, "white", p.rnd(1, 1, 1, 4) == 0));
        site("送油所", 128, -126, 14, 12, 1, 0, p -> House.draw(p, 14, 12, 2, Styles.PLANT, 1));
        site("蒸留塔", 126, -144, 7, 7, 0, 0, p -> Works.distill(p, 20, false));
        site("蒸留塔", 172, -140, 7, 7, 0, 0, p -> Works.distill(p, 16, false));
        for (int[] a : new int[][]{{140, -152}, {140, -130}}) if (free(a[0], a[1], a[0] + 27, a[1] + 3, ROAD | BUILD | CLEAR)) { mark(a[0], a[1], a[0] + 27, a[1] + 3, PROP); draw(a[0], 65, a[1], 24, 4, 0, 2, p -> Works.pipes(p, 24)); }
        for (int[] a : new int[][]{{200, -148}, {196, -168}, {118, -108}, {172, -100}, {112, -160}})
            site("基地の棟", a[0], a[1], 13, 10, 3, 1, p -> House.draw(p, 13, 10, 2, Styles.white(2), 1));
        for (int k = 0; k < 24; k++) prop(rnd.nextInt(122, 186), rnd.nextInt(-172, -110), 3, 3, 0, Props::barrels);
        for (int[] a : new int[][]{{140, -146}, {164, -134}, {138, -120}}) prop(a[0], a[1], 3, 9, 1, p -> Props.truck(p, false));
    }

    // ---- 滑走路 ----
    private void runway() {
        for (int z = -214; z <= -198; z++) for (int x = -90; x <= 90; x++) {
            int k = i(x, z);
            if ((occ[k] & (ROAD | CLEAR | BUILD)) != 0) continue;
            hf[k] = 65; deco[k] = 0;
            paint(x, z, z == -214 || z == -198 || z == -206 && Math.floorMod(x, 12) < 6 || Math.abs(x) > 82 && z % 3 != 0 ? Pal.mix("white_concrete") : Pal.mix("gray_concrete*6", "cyan_terracotta"));
            occ[k] |= ROAD;
        }
        site("滑走路の管制塔", -34, -229, 9, 9, 2, 0, p -> Works.control(p, 18));
        for (int x : new int[]{-72, 46, 76}) site("掩体格納庫", x, -232, 20, 20, 2, 0, p -> { House.hall(p, 20, 20, 8, Pal.mix("light_gray_concrete*3", "smooth_stone"), Pal.mix("andesite"), Pal.mix("light_gray_terracotta*3", "gray_concrete"), p.rnd(1, 1, 1, 2) == 0, false); p.air(3, 1, 0, 16, 6, 0); });
        site("待機所", 14, -230, 16, 11, 2, 0, p -> House.draw(p, 16, 11, 2, Styles.white(0), 1));
        draw(24, 65, -238, 31, 34, 1, 3, p -> Works.plane(p, "light_blue")); mark(22, -238, 58, -218, PROP);
        for (int x = -80; x <= 80; x += 20) if (Math.abs(x) > 8) prop(x, -194, 7, 2, 0, p -> Props.hesco(p, 7, 2));
        for (int[] a : new int[][]{{-52, -168}, {-24, -164}, {26, -166}, {54, -170}, {-80, -164}, {84, -164}})
            site("兵舎", a[0], a[1], 14, 10, 0, 0, p -> House.draw(p, 14, 10, 1 + p.rnd(1, 1, 1, 2), Styles.BUNKER, 0));
    }

    // ---- 座礁した貨物船 ----
    private void wreck() {
        // 南の浜に乗り上げた船。二つに折れ、割れ目と左右の渡り板から乗り込める
        draw(-74, 62, 224, 15, 62, 3, 0, p -> { Works.ship(p); p.air(0, 1, 27, 14, 14, 33); p.carve(14, 4, 12, 5, 0); p.carve(0, 2, 44, 4, 0);
            for (int k = 0; k < 40; k++) p.soft(p.rnd(k, 1, 1, 13) + 1, 6, p.rnd(k, 2, 2, 44) + 2, Pal.of("moss_carpet")); });
        draw(14, 61, 228, 15, 40, 3, 0, p -> { Works.landing(p.at(4, 1, 10, 0)); });
        mark(-74, 224, -13, 238, BUILD);
        for (int x : new int[]{-62, -30}) piece(x, 216, x + 2, 224, c -> { for (int z = 217; z <= 224; z++) for (int q = x; q < x + 3; q++) { int v = 65 + Math.min(2, z - 217); c.set(q, v, z, Pal.of("spruce_planks")); for (int k = 1; k < 4; k++) c.set(q, v + k, z, Pal.AIR); } });
        for (int x = -74; x <= -13; x++) for (int z = 224; z <= 238; z++) walkAt(x, z, 67);
        for (int k = 0; k < 20; k++) { int x = rnd.nextInt(-70, 74), z = rnd.nextInt(166, 222); prop(x, z, 3, 7, rnd.nextInt(4), p -> Props.container(p, 0, p.rnd(1, 1, 1, 3) > 0)); }
        for (int[] a : new int[][]{{-48, 172}, {-22, 176}, {24, 172}, {50, 168}, {76, 164}, {-76, 162}, {38, 224}, {-96, 204}, {96, 204}})
            site("解体小屋", a[0], a[1], 13, 10, a[1] > 200 ? 0 : 2, 0, p -> House.draw(p, 13, 10, 1 + p.rnd(1, 1, 1, 2), Styles.BRICK, p.rnd(2, 1, 1, 3)));
        for (int k = 0; k < 16; k++) prop(rnd.nextInt(-60, 61), rnd.nextInt(174, 222), 5, 2, rnd.nextInt(4), p -> Props.jersey(p, 5));
    }

    // ---- 椰子の村 ----
    private void village() {
        paint(140, 130, 162, 150, Pal.mix("smooth_sandstone*3", "cut_sandstone", "sand"));
        int n = 0;
        for (int[] a : new int[][]{{130, 122, 2}, {148, 114, 2}, {170, 128, 3}, {128, 142, 1}, {172, 150, 3}, {130, 162, 0}, {150, 168, 0}, {170, 170, 0}, {112, 150, 1}, {198, 138, 3}, {194, 160, 3}, {108, 190, 0}, {186, 118, 3}, {122, 104, 2}}) {
            int w = 10 + hash2(n, 3) % 4, s = n % 4; n++;
            site(null, a[0], a[1], w, 10, a[2], 0, p -> House.draw(p, w, 10, 1 + p.rnd(1, 1, 1, 2), s == 3 ? HUT : Styles.white(s), p.rnd(2, 1, 1, 6) == 0 ? 2 : 0));
        }
        site("村の望楼", 166, 112, 7, 7, 2, 0, Works::guard);
        for (int[] a : new int[][]{{140, 128, 2}, {162, 152, 0}, {138, 154, 1}}) prop(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "yellow" : "cyan"));
        for (int k = 0; k < 20; k++) prop(rnd.nextInt(116, 190), rnd.nextInt(108, 180), 3, 3, 0, k % 2 == 0 ? Props::crates : Props::barrels);
    }

    // ---- 水上の小屋 ----
    private void stiltHuts() {
        // 浜から礁湖へ延びる桟橋と、その両側の小屋
        for (int z : new int[]{96, 122}) board(-150, z, -84, z);
        board(-122, 62, -122, 122);
        board(-92, 96, -92, 122);
        board(-160, 62, -122, 62);
        for (int[] a : new int[][]{{-142, 82, 2}, {-106, 82, 2}, {-138, 110, 2}, {-106, 110, 2}, {-138, 134, 0}, {-108, 134, 0}, {-138, 74, 0}, {-104, 62, 3}, {-76, 110, 3}, {-84, 82, 2}, {-138, 50, 2}})
            hut(a[0], a[1], a[2]);
        for (int[] a : new int[][]{{-172, 122, 1}, {-172, 154, 1}, {-154, 168, 0}, {-134, 164, 0}, {-190, 132, 1}, {-122, 176, 0}, {-198, 108, 1}})
            site("漁師の家", a[0], a[1], 12, 10, a[2], 0, p -> House.draw(p, 12, 10, 1 + p.rnd(1, 1, 1, 2), HUT, p.rnd(2, 1, 1, 5) == 0 ? 1 : 0));
    }
    /** 板張りの桟橋。幅3、水面の1段上 */
    private void board(int xa, int za, int xb, int zb) {
        int x1 = Math.min(xa, xb) - 1, x2 = Math.max(xa, xb) + 1, z1 = Math.min(za, zb) - 1, z2 = Math.max(za, zb) + 1;
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) if (y(x, z) < 63) { walkAt(x, z, 63); occ[i(x, z)] |= BUILD; }
        piece(x1, z1, x2, z2, c -> {
            for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) {
                if (y(x, z) >= 63) continue;
                c.set(x, 63, z, Pal.pick(WOOD, x, 63, z));
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) < 2) for (int v = y(x, z) + 1; v < 63; v++) c.set(x, v, z, Pal.of("stripped_jungle_log"));
            }
        });
    }
    private void hut(int cx, int cz, int rot) {
        int x1 = cx - 5, z1 = cz - 5;
        if (!free(x1, z1, x1 + 10, z1 + 10, CLEAR | ROAD)) return;
        for (int z = z1; z <= z1 + 10; z++) for (int x = x1; x <= x1 + 10; x++) { if (y(x, z) < 63) walkAt(x, z, 63); occ[i(x, z)] |= BUILD; }
        built.put(new int[]{x1, z1, x1 + 10, z1 + 10, 63}, "水上の小屋");
        draw(x1 + 1, 63, z1 + 1, 9, 9, rot, 3, p -> {
            for (int x : new int[]{-1, 4, 9}) for (int z : new int[]{-1, 4, 9}) p.fill(x, -7, z, x, -1, z, Pal.of("stripped_jungle_log"));
            p.fill(-1, 0, -1, 9, 0, 9, WOOD);
            House.draw(p, 9, 9, 1, HUT, p.rnd(3, 1, 1, 6) == 0 ? 1 : 0);
        });
    }

    // ---- 灯台の港 ----
    private void harbour() {
        paint(-176, -166, -130, -118, Pal.mix("smooth_stone*3", "stone_bricks", "andesite"));
        site("灯台", -180, -162, 9, 9, 1, 0, p -> { Works.control(p, 30); p.cyl(4, 4, 1.4, 35, 37, Pal.mix("sea_lantern"), false); for (int v = 4; v < 28; v += 8) p.ring(1, v, 1, 7, v + 3, 7, Pal.mix("red_concrete")); });
        for (int[] a : new int[][]{{-132, -164, 0}, {-168, -122, 1}}) site("上屋", a[0], a[1], 16, 22, a[2], 0, p -> House.hall(p, 16, 22, 8, Pal.mix("cyan_terracotta*3", "light_gray_concrete"), Pal.mix("bricks"), Pal.mix("light_gray_concrete*2", "cyan_terracotta"), p.rnd(1, 1, 1, 2) == 0, true));
        for (int[] a : new int[][]{{-132, -122, 0}, {-112, -148, 1}, {-196, -142, 1}, {-200, -122, 1}, {-116, -126, 0}, {-108, -196, 2}, {-126, -190, 2}, {-184, -104, 1}, {-146, -186, 2}})
            site("港の家", a[0], a[1], 12, 10, a[2], 0, p -> House.draw(p, 12, 10, 2, Styles.white(p.rnd(3, 1, 1, 4)), p.rnd(2, 1, 1, 5) == 0 ? 2 : 0));
        for (int k = 0; k < 24; k++) prop(rnd.nextInt(-184, -112), rnd.nextInt(-172, -108), 3, 7, rnd.nextInt(2), p -> Props.container(p, 0, p.rnd(1, 1, 1, 3) == 0));
        // 礁湖側の岸壁と舟
        for (int z : new int[]{-104, -82}) board(-150, z, -106, z);
        board(-150, -122, -150, -82);
        for (int[] a : new int[][]{{-136, -96}, {-118, -96}, {-130, -74}}) { draw(a[0], 62, a[1], 5, 11, 1, 1, Works::landing); }
    }

    /** 輪の上の道ぞいの家と陣地 */
    private void ringHouses() {
        for (int k = 0; k < 120; k++) {
            double a = k * Math.PI * 2 / 120;
            int rr = k % 2 == 0 ? 190 : 221, x = (int) Math.round(rr * Math.cos(a)), z = (int) Math.round(rr * Math.sin(a));
            if (nearFlag(x, z, 30) || y(x, z) < 63) continue;
            int rot = Math.abs(x) > Math.abs(z) ? (x > 0) == (rr < 204) ? 1 : 3 : (z > 0) == (rr < 204) ? 2 : 0, w = 9 + k % 4;
            if (k % 7 == 3) site(null, x, z, 7, 7, rot, 0, Props::pillbox);
            else site(null, x, z, w, 9, rot, 1, p -> House.draw(p, w, 9, 1 + p.rnd(1, 1, 1, 2), p.rnd(4, 1, 1, 3) == 0 ? HUT : Styles.white(p.rnd(3, 1, 1, 4)), p.rnd(2, 1, 1, 6) == 0 ? 2 : 0));
        }
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) {
            site("隅の砲台", s * 258, t * 236, 14, 12, t < 0 ? 2 : 0, 0, p -> House.draw(p, 14, 12, 1, Styles.BUNKER, 1));
            site("小島の小屋", s * 74, s * 96 + t * 6, 8, 7, t < 0 ? 2 : 0, 0, p -> House.draw(p, 8, 7, 1, HUT, 1));
        }
    }

    // ---- 小物 ----
    private static void rock(Pen p) { for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) { int t = x == 1 && z == 1 ? 3 : p.rnd(x, 1, z, 3); for (int y = -1; y <= t; y++) p.mix(x, y, z, ROCKS); } }
    private static void boat(Pen p) {
        for (int z = 0; z < 8; z++) { int in = z == 0 || z == 7 ? 1 : 0; for (int x = in; x < 3 - in; x++) p.set(x, 1, z, Pal.of("spruce_planks")); if (in == 0) { p.set(0, 2, z, Pal.of("spruce_slab")); p.set(2, 2, z, Pal.of("spruce_slab")); } }
    }

    private void post(MapDef.Flag f) {
        int a = BUILD | PROP | ROAD, x = f.x(), z = f.z();
        prop(x, z - 8, 7, 2, 0, a, p -> Props.bags(p, 7)); prop(x, z + 8, 7, 2, 2, a, p -> Props.bags(p, 7)); prop(x + 9, z, 6, 2, 1, a, p -> Props.hesco(p, 6, 2)); prop(x - 9, z, 6, 2, 3, a, p -> Props.hesco(p, 6, 2));
        prop(x + 9, z - 9, 5, 5, 0, a, Props::nest); prop(x - 9, z + 9, 5, 5, 2, a, Props::nest); prop(x + 8, z + 8, 3, 3, 0, a, Props::crates); prop(x - 8, z - 8, 3, 3, 0, a, Props::crates);
    }

    private void dress() {
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (Math.abs(b.x()) < 200) for (int k = 0; k < 10; k++) {
            double a = k * Math.PI / 5; int x = b.x() + (int) Math.round(12 * Math.cos(a)), z = b.z() + (int) Math.round(12 * Math.sin(a));
            if (k % 2 == 0) prop(x, z, 3, 3, 0, Atoll::rock); else prop(x, z, 6, 2, Math.abs(Math.cos(a)) > 0.7 ? 1 : 0, p -> Props.hesco(p, 6, 2));
        }
        for (int[] q : roads) along(17, 7, true, (x, z, o) -> {
            if (Math.abs(x) > 256) return;
            switch (rnd.nextInt(8)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, o + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, o + 1 & 3, p -> Props.bags(p, 6));
                case 3 -> prop(x, z, 7, 2, o + 1 & 3, p -> Props.jersey(p, 7)); case 4 -> prop(x, z, 5, 5, o, Props::nest); case 5 -> prop(x, z, 3, 3, 0, Atoll::rock); case 6 -> prop(x, z, 3, 8, o + 1 & 3, Atoll::boat); default -> {} }
        }, q);
        for (int k = 0; k < 90; k++) crater(rnd.nextInt(-230, 231), rnd.nextInt(-230, 231), 2, BEACH);
    }
    private void cover() {
        for (int gz = -300; gz <= 300; gz += 11) for (int gx = -300; gx <= 300; gx += 11) {
            int x = gx + rnd.nextInt(-3, 4), z = gz + rnd.nextInt(-3, 4), r = rnd.nextInt(4), k = rnd.nextInt(8);
            if (!free(x - 4, z - 4, x + 4, z + 4, BUILD | PROP | CLEAR) || y(x, z) < 62) continue;
            if (k < 2) prop(x, z, 3, 3, 0, Atoll::rock); else if (k == 2) prop(x, z, 6, 2, r, p -> Props.hesco(p, 6, 2)); else if (k == 3) prop(x, z, 6, 2, r, p -> Props.bags(p, 6));
            else if (k == 4) prop(x, z, 3, 3, 0, Props::crates); else if (k == 5 && y(x, z) <= 63) prop(x, z, 3, 8, r, Atoll::boat); else if (k == 6) prop(x, z, 7, 2, r, p -> Props.jersey(p, 7));
        }
    }
    private void plants() {
        for (int k = 0; k < 5200; k++) {
            int x = rnd.nextInt(-380, 381), z = rnd.nextInt(-380, 381);
            if (y(x, z) < 64 || nearFlag(x, z, 14) || Math.abs(x) > 236 && Math.abs(z) < 104 || !free(x - 1, z - 1, x + 1, z + 1, ROAD | BUILD | CLEAR)) continue;
            double n = noise(x / 22.0, z / 22.0, 331);
            if (n < -0.1) continue;
            if (k % 5 < 3) prop(x, z, 1, 1, 0, Props::palm);
            else if (k % 5 == 3 && y(x, z) >= 66) prop(x, z, 1, 1, 0, p -> Props.round(p, "jungle_log", "jungle_leaves", 3, 2.6));
            else prop(x, z, 2, 2, 0, p -> { for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) if (p.rnd(a, 1, b, 3) > 0) p.set(a, 1, b, Pal.of("azalea_leaves")); });
        }
    }
}
