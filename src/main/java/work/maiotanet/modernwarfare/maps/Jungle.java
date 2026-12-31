package work.maiotanet.modernwarfare.maps;

import java.util.ArrayList;
import java.util.List;

/** 密林と蛇行する大河。中央に階段状の石の塔、南西に高床の村、北西に野戦滑走路、南東に川の船着き場、北東に製材所。
 * 大河は東西に流れ、橋と浅瀬で南北を渡る。本拠地は西(青)と東(赤) */
final class Jungle extends Plan {
    private static final Pave TRACK = new Pave(Pal.mix("packed_mud*4", "coarse_dirt*3", "gravel"), Pal.mix("coarse_dirt*2", "rooted_dirt", "podzol"), 1, (short) 0);
    private static final Pave PATH = new Pave(Pal.mix("coarse_dirt*2", "rooted_dirt*2", "packed_mud"), Pal.mix("podzol", "coarse_dirt"), 1, (short) 0);
    private static final Pave BRIDGE = new Pave(Pal.mix("spruce_planks*3", "dark_oak_planks"), Pal.mix("stripped_spruce_wood"), 1, (short) 0);
    private static final short[] RUIN = Pal.mix("mossy_stone_bricks*4", "stone_bricks*3", "cracked_stone_bricks*2", "mossy_cobblestone*2"), RUINFLOOR = Pal.mix("mossy_cobblestone*2", "stone*2", "andesite", "moss_block"),
            SAND = Pal.mix("sand*3", "gravel", "coarse_dirt"), EARTH = Pal.mix("coarse_dirt*3", "packed_mud*2", "gravel"), PLANK = Pal.mix("spruce_planks*3", "stripped_spruce_wood"),
            THATCH = Pal.mix("packed_mud*2", "brown_terracotta*2", "stripped_dark_oak_wood"),
            MOSSROCK = Pal.mix("mossy_cobblestone*3", "stone*2", "moss_block", "andesite");

    private static final House.Style WOOD = new House.Style(Pal.mix("jungle_planks*5", "stripped_jungle_wood*2"), Pal.mix("cobblestone*2", "mossy_cobblestone"), Pal.mix("stripped_dark_oak_log[axis=y]"),
            Pal.mix("spruce_planks"), Pal.mix("dark_oak_planks"), "dark_oak", Pal.of("iron_bars"), 2, 4, 15, false, 0, false, "mud");
    private static final House.Style CAMP = new House.Style(Pal.mix("green_terracotta*4", "moss_block"), Pal.mix("cobblestone"), Pal.mix("stripped_spruce_log[axis=y]"),
            Pal.mix("spruce_planks"), Pal.mix("green_terracotta*2", "moss_block"), "spruce", Pal.of("iron_bars"), 2, 4, 10, false, 0, false, "mud");

    /** 地図の定義。旗は A〜G の順 */
    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "高床の村", -150, 140, 24), Maps.flag("B", "野戦滑走路", -150, -140, 24), Maps.flag("C", "石の遺跡", 0, 0, 22),
                Maps.flag("D", "製材所", 150, -140, 24), Maps.flag("E", "川の船着き場", 150, 140, 22),
                Maps.flag("F", "苔の城壁", 0, -190, 22), Maps.flag("G", "中継アンテナ", 0, 190, 22));
        return Maps.def("jungle", "密林の大河", "蛇行する大河と深い密林の中で、石の遺跡の塔と高床の村、船着き場と野戦滑走路を橋と浅瀬をたどって奪い合う", f, Maps.Edge.WEST, Maps.Edge.EAST,
                new MapDef.Base(-96, -34, 90, 7), new MapDef.Base(-84, 36, -90, 7), new MapDef.Base(96, 34, 90, 7), new MapDef.Base(84, -36, -90, 7),
                "川の西", "遺跡の一帯", "川の東", 3000, false, "MOSSY_COBBLESTONE");
    }

    private List<int[]> roads;

    Jungle(MapDef d) { super(d, 62, "stone", 72101); }

    private static double river(int x) { return 92 + 28 * Math.sin(x / 58.0) + 82 * ease((Math.abs(x) - 190) / 70.0); }

    @Override public double land(int x, int z) {
        double h = 66 + fbm(x, z, 52, 3, 111) * 3;
        h += ease((Math.abs(x) - 340) / 60.0) * (18 + 26 * ridge(x, z, 60, 3, 113)) + ease((Math.abs(z) - 292) / 60.0) * (16 + 30 * ridge(x, z, 70, 3, 115));
        for (int s = -1; s <= 1; s += 2) h += 10 * bump(x, z, s * 62, -92, 40, 34) + 9 * bump(x, z, s * 226, -76, 30, 36) + 13 * bump(x, z, s * 86, -256, 50, 36) + 8 * bump(x, z, s * 232, 250, 44, 34);
        double d = Math.abs(z - river(x)) + 3 * noise(x / 23.0, z / 23.0, 117);
        if (d < 34) h = Math.min(h, 57 + Math.max(0, d - 11) * 0.56);
        double q = Math.hypot((x + 68) / 1.5, z + 232);                 // 三日月の池
        if (q < 24) h = Math.min(h, 58 + Math.max(0, q - 14) * 0.7);
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        double n = noise(x / 14.0, z / 14.0, 121) + (r - 50) / 300.0;
        s.sub = Pal.of("dirt");
        if (h <= 63) { s.top = Pal.of(h < 60 ? n > 0 ? "gravel" : "clay" : n > 0.3 ? "mud" : "sand"); return; }
        if (slope > 1) { s.top = Pal.of(r < 45 ? "mossy_cobblestone" : r < 75 ? "stone" : "moss_block"); return; }
        s.top = Pal.of(n > 0.45 ? "podzol" : n < -0.5 ? "rooted_dirt" : n < -0.25 ? "moss_block" : "grass_block");
        if (r < 26) s.deco = Pal.of("short_grass"); else if (r < 46) s.deco = Pal.of("fern"); else if (r < 52) s.deco = Pal.of("tall_grass[half=lower]"); else if (r < 56) s.deco = Pal.of("bush");
    }

    private void rd(Pave p, int w, int... pts) { way(p, w, 6, p == PATH ? 6 : 10, pts); if (p != PATH) roads.add(pts); }

    @Override public void build() {
        roads = new ArrayList<>();
        prepare(66, 66, 66, 66, 66, 66, 66, 66, 66);
        flat(0, 0, 58, 56, 66, 14);
        flat(-148, -158, 70, 34, 66, 14);
        flat(-150, 146, 44, 34, 66, 10);
        flat(156, -146, 46, 40, 66, 12);
        flat(152, 148, 44, 20, 66, 8);
        flat(0, -192, 40, 30, 66, 12);
        flat(0, 194, 36, 30, 66, 12);
        roadnet();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 7, f.z() - 7, f.x() + 7, f.z() + 7, CLEAR);
        fords();
        ruins();
        stilts();
        airstrip();
        sawmill();
        docks();
        rampart();
        relay();
        hamlets();
        for (MapDef.Flag f : def.flags()) post(f);
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (Math.abs(b.x()) < 200) for (int k = 0; k < 10; k++) {
            double a = k * Math.PI / 5; int x = b.x() + (int) Math.round(12 * Math.cos(a)), z = b.z() + (int) Math.round(12 * Math.sin(a));
            if (k % 3 == 2) prop(x, z, 3, 3, 0, Props::crates); else wall(x, z, 6, Math.abs(Math.cos(a)) > 0.7 ? 1 : 0);
        }
        dress();
        cover();
        forest();
    }

    /** 両軍の本拠地を結ぶ3本の幹線と、南北の連絡路 */
    private void roadnet() {
        for (int s = -1; s <= 1; s += 2) {
            rd(TRACK, 7, s * 266, 0, s * 236, 2, s * 196, 10, s * 130, -10, s * 72, 0, s * 30, 0, 0, 0);
            rd(TRACK, 7, s * 266, -40, s * 240, -48, s * 222, -104, s * 186, -126, s * 150, -122, s * 84, -150, s * 40, -178, 0, -172);
            rd(TRACK, 7, s * 266, 40, s * 244, 54, s * 226, 100, s * 204, 142, s * 160, 160, s * 118, 164, s * 70, 170, 0, 172);
            // 南北の連絡路。大河は橋で渡る
            rd(TRACK, 7, s * 100, -143, s * 92, -90, s * 104, -30, s * 94, 30, s * 100, 80, s * 96, 130, s * 92, 167);
            rd(PATH, 5, s * 222, -104, s * 206, -46, s * 192, 8, s * 176, 62, s * 160, 122, s * 156, 160);
            rd(PATH, 3, s * 46, -174, s * 40, -112, s * 52, -64, s * 46, -4);
            rd(PATH, 3, s * 100, -90, s * 150, -68, s * 188, -76, s * 222, -104);
            rd(PATH, 3, s * 104, -30, s * 140, 30, s * 134, 60);
            rd(PATH, 3, s * 186, -126, s * 220, -180, s * 180, -230, s * 100, -236, s * 30, -214);
            rd(PATH, 3, s * 204, 142, s * 238, 200, s * 180, 244, s * 90, 240, s * 26, 214);
            rd(PATH, 3, s * 238, 200, s * 248, 262, s * 150, 284, s * 60, 288, s * 26, 214);
            rd(PATH, 3, s * 220, -180, s * 246, -250, s * 150, -282, s * 60, -288, s * 24, -214);
        }
        rd(TRACK, 7, 0, -178, 0, -120, -10, -76, 0, -40, 0, -10, 0, 30, 10, 70, 0, 120, 0, 172);
        rd(PATH, 5, -96, 36, -46, 48, 0, 52, 46, 48, 96, 36);
    }

    /** 浅瀬。砂と丸石の洲を水面の上に積む */
    private void fords() {
        short[] t = Pal.mix("sand*2", "gravel*2", "mossy_cobblestone");
        for (int x : new int[]{-262, -185, -135, -48, 48, 135, 185, 262}) {
            int zc = (int) river(x);
            for (int z = zc - 30; z <= zc + 30; z++) for (int q = x - 6; q <= x + 6; q++) {
                int k = i(q, z);
                if ((occ[k] & (ROAD | BUILD)) != 0) continue;
                double v = 63 - Math.max(0, Math.abs(q - x) + 1.4 * noise(q / 5.0, z / 5.0, 131) - 4);
                if (v > hf[k]) { hf[k] = (float) v; if (v >= 62) paint(q, z, t); occ[k] |= PROP; }
            }
            for (int c = 0; c < 5; c++) { int z = zc - 14 + c * 7, q = x + (c % 2 * 2 - 1) * 3; draw(q - 1, 63, z - 1, 3, 3, 0, 1, Jungle::boulder); }
        }
    }

    // ---- 石の遺跡 ----
    private void ruins() {
        paint(-24, -18, 24, 18, RUINFLOOR);
        site("大きな塔", -28, -42, 35, 35, 2, 0, p -> ziggurat(p, 35, 4));
        site("西の塔", -40, 30, 23, 23, 0, 0, p -> ziggurat(p, 23, 3));
        site("東の塔", 40, -30, 19, 19, 1, 0, p -> ziggurat(p, 19, 2));
        site("南の塔", 32, 30, 19, 19, 3, 0, p -> ziggurat(p, 19, 2));
        for (int[] a : new int[][]{{-56, -22, 1}, {24, -62, 1}, {40, -56, 3}, {-18, 30, 2}, {-16, 66, 0}, {22, 66, 2}, {-66, -22, 1}, {66, 20, 3}, {-68, 18, 1}, {64, -22, 3}})
            site("石の家", a[0], a[1], 13, 11, a[2], 0, p -> stonehouse(p, 13, 11));
        for (int k = 0; k < 8; k++) { double a = k * Math.PI / 4 + 0.39; int x = (int) Math.round(18 * Math.cos(a)), z = (int) Math.round(18 * Math.sin(a));
            prop(x, z, 3, 3, 0, p -> pillar(p, 3 + p.rnd(1, 1, 1, 5))); }
        for (int k = 0; k < 70; k++) { int x = rnd.nextInt(-70, 71), z = rnd.nextInt(-72, 66);
            if (nearFlag(x, z, 12)) continue;
            if (k % 3 == 0) wall(x, z, 7, rnd.nextInt(4)); else if (k % 3 == 1) prop(x, z, 3, 3, 0, p -> pillar(p, 1 + p.rnd(1, 2, 1, 4))); else prop(x, z, 3, 3, 0, Jungle::boulder); }
    }

    /** 階段状の石の塔。n=一辺、tiers=段数。1段は高さ5で、4面の中央に登り階段。1段目の中は回廊 */
    private static void ziggurat(Pen p, int n, int tiers) {
        for (int t = 0; t < tiers; t++) {
            int a = t * 4, b = n - 1 - t * 4, y = t * 5;
            p.fill(a, y, a, b, y + 5, b, RUIN);
            for (int k = a; k <= b; k += 2) { p.set(k, y + 6, a, Pal.of("mossy_stone_brick_wall")); p.set(k, y + 6, b, Pal.of("mossy_stone_brick_wall")); p.set(a, y + 6, k, Pal.of("mossy_stone_brick_wall")); p.set(b, y + 6, k, Pal.of("mossy_stone_brick_wall")); }
        }
        int mid = n / 2;
        // 1段目の回廊: 四方に口、柱で仕切る
        p.air(3, 1, 3, n - 4, 4, n - 4);
        for (int x = 6; x < n - 5; x += 5) for (int z = 6; z < n - 5; z += 5) p.fill(x, 1, z, x, 4, z, RUIN);
        p.air(mid - 6, 1, 0, mid - 4, 3, 3); p.air(mid + 4, 1, n - 4, mid + 6, 3, n - 1);
        p.air(0, 1, mid + 4, 3, 3, mid + 6); p.air(n - 4, 1, mid - 6, n - 1, 3, mid - 4);
        for (int[] a : new int[][]{{4, 4}, {n - 5, 4}, {4, n - 5}, {n - 5, n - 5}}) { p.set(a[0], 1, a[1], Pal.of("barrel[facing=up]")); p.set(a[0], 4, a[1], House.LAMP); }
        // 登り階段(幅3)。段の壁ぎわを削って、外へ張り出さないように上る
        for (int t = 0; t < tiers; t++) {
            int a = t * 4, b = n - 1 - t * 4, y = t * 5;
            for (int k = 0; k < 5; k++) for (int w = -1; w <= 1; w++) {
                int[][] q = {{mid + w, a + k - 1, 0}, {mid + w, b - k + 1, 2}, {a + k - 1, mid + w, 3}, {b - k + 1, mid + w, 1}};
                for (int[] s : q) {
                    String face = s[2] == 0 ? "south" : s[2] == 2 ? "north" : s[2] == 3 ? "east" : "west";
                    p.air(s[0], y + k + 2, s[1], s[0], y + k + 6, s[1]);
                    p.fill(s[0], y, s[1], s[0], y + k, s[1], RUIN);
                    p.set(s[0], y + k + 1, s[1], Pal.of("stone_brick_stairs[facing=" + face + "]"));
                }
            }
        }
        // 頂上の祠堂ふうの見張り小屋
        int a = (tiers - 1) * 4 + 3, b = n - 1 - a, y = tiers * 5;
        if (b - a >= 4) {
            for (int[] c : new int[][]{{a, a}, {a, b}, {b, a}, {b, b}}) p.fill(c[0], y + 1, c[1], c[0], y + 4, c[1], RUIN);
            p.fill(a, y + 5, a, b, y + 5, b, RUIN); p.fill(a + 1, y + 6, a + 1, b - 1, y + 6, b - 1, RUINFLOOR); p.set(mid, y + 4, mid, House.LAMP);
        }
        // 這う根とつる
        for (int k = 0; k < n * 2; k++) {
            int x = p.rnd(k, 1, 2, n), side = p.rnd(k, 2, 3, 4), len = 2 + p.rnd(k, 3, 4, 5);
            if (Math.abs(x - mid) < 8) continue;
            int px = side == 0 || side == 2 ? x : side == 1 ? n : -1, pz = side == 0 ? -1 : side == 2 ? n : x;
            for (int v = 5; v > 5 - len; v--) p.soft(px, v, pz, Pal.of(v <= 1 ? "mangrove_roots" : "jungle_leaves"));
        }
        for (int k = 0; k < n; k++) { int x = p.rnd(k, 5, 5, n), z = p.rnd(k, 6, 6, n); for (int v = tiers * 5 + 7; v > 0; v--) if (Pal.solid(p.get(x, v, z))) { if (Pal.full(p.get(x, v, z))) p.set(x, v, z, Pal.of("moss_block")); break; } }
    }
    private static void stonehouse(Pen p, int w, int d) {
        p.fill(0, 0, 0, w - 1, 0, d - 1, RUINFLOOR); p.air(0, 1, 0, w - 1, 6, d - 1);
        p.ring(0, 1, 0, w - 1, 4, d - 1, RUIN); p.fill(0, 5, 0, w - 1, 5, d - 1, RUIN);
        p.air(w / 2 - 1, 1, 0, w / 2, 3, 0); p.air(w - 1, 1, d / 2, w - 1, 2, d / 2); p.air(2, 1, d - 1, 3, 2, d - 1);
        for (int x = 2; x < w - 2; x += 3) { p.set(x, 2, 0, Pal.AIR); p.set(x, 2, d - 1, Pal.AIR); } p.fill(0, 2, 2, 0, 2, 3, Pal.AIR);
        p.set(w / 2, 4, d / 2, House.LAMP); p.fill(4, 1, d / 2, 5, 2, d / 2, RUIN);
        for (int k = 0; k < 5; k++) { p.set(w - 2, 1 + k, d - 3 - k, Pal.of("stone_brick_stairs[facing=north]")); p.fill(w - 2, 1, d - 3 - k, w - 2, k, d - 3 - k, RUIN); p.air(w - 2, 2 + k, d - 3 - k, w - 2, 5 + k, d - 3 - k); }
        for (int x = 0; x < w; x += 2) { p.mix(x, 6, 0, RUIN); p.mix(x, 6, d - 1, RUIN); }
        for (int k = 0; k < 26; k++) p.soft(p.rnd(k, 1, 1, w), 6, p.rnd(k, 2, 1, d), Pal.of("moss_carpet"));
    }
    private static void pillar(Pen p, int hh) {
        p.fill(0, 1, 0, 2, 1, 2, RUINFLOOR); p.fill(1, 2, 1, 1, hh + 1, 1, Pal.of("chiseled_stone_bricks"));
        if (hh > 3) p.fill(0, hh + 2, 0, 2, hh + 2, 2, Pal.of("mossy_stone_brick_slab"));
    }

    // ---- 高床の村 ----
    private void stilts() {
        int[][] q = {{-182, 124, 2}, {-166, 120, 2}, {-132, 122, 2}, {-112, 128, 1}, {-186, 142, 1}, {-170, 142, 3}, {-130, 140, 1}, {-118, 146, 3}, {-184, 178, 0}, {-168, 180, 0}, {-138, 178, 0}, {-122, 182, 0},
                {-182, 198, 0}, {-152, 198, 0}, {-126, 200, 1}, {-214, 172, 1}, {-196, 164, 0}, {-108, 190, 3}, {-150, 116, 2}, {-200, 186, 1}};
        for (int[] a : q) site(null, a[0], a[1], 11, 12, a[2], 0, p -> stilt(p, 11, 9));
        for (int[] a : new int[][]{{-162, 134, 0}, {-138, 156, 2}, {-166, 170, 1}}) prop(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "green" : "brown"));
        for (int k = 0; k < 20; k++) prop(rnd.nextInt(-196, -104), rnd.nextInt(114, 200), 3, 3, 0, k % 2 == 0 ? Props::crates : Props::barrels);
        for (int k = 0; k < 16; k++) prop(rnd.nextInt(-196, -104), rnd.nextInt(114, 200), 1, 1, 0, Props::palm);
        for (int k = 0; k < 10; k++) wall(rnd.nextInt(-190, -110), rnd.nextInt(122, 188), 7, rnd.nextInt(4));
    }
    /** 高床の家。床は y=4、正面の外階段で上がる。床下も通れる。敷地は w×(d+3) */
    private static void stilt(Pen p, int w, int d) {
        Pen h = p.at(0, 0, 3, 0);
        for (int x : new int[]{0, w / 2, w - 1}) for (int z : new int[]{0, d - 1}) h.fill(x, 1, z, x, 3, z, Pal.of("stripped_jungle_log"));
        h.fill(0, 4, -1, w - 1, 4, d - 1, PLANK);
        h.air(0, 5, -1, w - 1, 7, d - 1);
        h.ring(0, 5, 0, w - 1, 7, d - 1, Pal.mix("bamboo_planks*5", "stripped_bamboo_block"));
        for (int x : new int[]{0, w - 1}) for (int z : new int[]{0, d - 1}) h.fill(x, 5, z, x, 7, z, Pal.of("stripped_jungle_log"));
        for (int x = 2; x < w - 2; x += 3) { h.fill(x, 6, d - 1, x + 1, 6, d - 1, Pal.AIR); h.set(x, 6, 0, Pal.AIR); }
        h.fill(0, 6, 3, 0, 6, 4, Pal.AIR); h.fill(w - 1, 6, 3, w - 1, 6, 4, Pal.AIR);
        h.air(6, 5, 0, 7, 6, 0);
        for (int k = -1; k <= d / 2; k++) { int y = 8 + Math.min(k + 1, d / 2);
            h.fill(-1, y, k, w, y, k, THATCH); h.fill(-1, y, d - 1 - k, w, y, d - 1 - k, THATCH);
            for (int x : new int[]{0, w - 1}) if (k >= 0) h.fill(x, 8, k, x, y - 1, d - 1 - k, Pal.of("bamboo_planks")); }
        h.set(w / 2, 7, d / 2, House.LAMP); h.set(1, 5, d - 2, Pal.of("barrel[facing=up]")); h.set(w - 2, 5, d - 2, Pal.of("crafting_table"));
        for (int x = 0; x < w; x++) if (x > 7) h.set(x, 5, -1, Pal.of("bamboo_fence"));
        for (int k = 0; k < 4; k++) { p.set(1 + k, 1 + k, 1, Pal.of("jungle_stairs[facing=east]")); p.air(1 + k, 2 + k, 1, 1 + k, 4 + k, 1); }
        p.fill(5, 4, 1, 7, 4, 2, PLANK); p.air(5, 5, 1, 7, 7, 2);
        p.set(w - 2, 1, d / 2 + 3, Pal.of("barrel[facing=up]")); p.set(2, 1, d, Pal.of("hay_block"));
    }

    // ---- 野戦滑走路 ----
    private void airstrip() {
        for (int z = -181; z <= -163; z++) for (int x = -214; x <= -84; x++) {
            if ((occ[i(x, z)] & (ROAD | CLEAR)) != 0) continue;
            hf[i(x, z)] = 66; deco[i(x, z)] = 0;
            paint(x, z, z == -181 || z == -163 ? Pal.mix(x % 8 < 2 ? "white_concrete" : "coarse_dirt") : Pal.mix("coarse_dirt*4", "packed_mud*3", "gravel*2"));
            occ[i(x, z)] |= ROAD;
        }
        draw(-206, 66, -188, 31, 34, 3, 3, p -> Works.plane(p, "green")); mark(-206, -188, -173, -158, BUILD);
        for (int x : new int[]{-142, -112}) site("掩体格納庫", x, -198, 18, 20, 2, 0, p -> { House.hall(p, 18, 20, 8, Pal.mix("green_terracotta*3", "moss_block"), Pal.mix("cobblestone"), Pal.mix("green_terracotta*2", "moss_block", "brown_terracotta"), false, false); p.air(4, 1, 0, 13, 6, 0); });
        site("指揮所", -186, -152, 14, 10, 0, 0, p -> House.draw(p, 14, 10, 2, CAMP, 0));
        site("管制塔", -88, -192, 9, 9, 2, 0, p -> Works.control(p, 14));
        for (int[] a : new int[][]{{-168, -114}, {-148, -112}, {-124, -116}, {-192, -108}}) site("兵舎", a[0], a[1], 14, 10, 0, 0, p -> House.draw(p, 14, 10, 1, CAMP, 0));
        for (int x = -206; x < -110; x += 16) prop(x, -106, 5, 7, 0, p -> Props.tent(p, "green"));
        for (int[] a : new int[][]{{-162, -156}, {-132, -154}, {-118, -132}, {-176, -132}}) prop(a[0], a[1], 3, 9, 1, p -> Props.truck(p, p.rnd(1, 1, 1, 3) == 0));
        for (int k = 0; k < 18; k++) prop(rnd.nextInt(-200, -100), rnd.nextInt(-158, -112), 3, 3, 0, k % 3 == 0 ? Props::barrels : Props::crates);
        for (int[] a : new int[][]{{-166, -140}, {-136, -140}, {-150, -156}}) prop(a[0], a[1], 5, 5, 0, Props::nest);
        prop(-104, -168, 9, 12, 0, p -> Props.net(p, 9, 12, "green"));
        prop(-196, -134, 5, 5, 0, p -> Props.tower(p, 8, "jungle"));
    }

    // ---- 製材所 ----
    private void sawmill() {
        paint(122, -172, 188, -122, Pal.mix("coarse_dirt*3", "packed_mud*2", "gravel", "podzol"));
        for (int[] a : new int[][]{{132, -164, 0}, {176, -168, 0}}) site("製材小屋", a[0], a[1], 18, 26, a[2], 0, p -> { House.hall(p, 18, 26, 8, Pal.mix("spruce_planks*4", "stripped_spruce_wood"), Pal.mix("cobblestone"), Pal.mix("dark_oak_planks*3", "spruce_planks"), true, true); for (int z = 4; z < 20; z += 4) { p.fill(8, 1, z, 14, 1, z, Pal.of("stripped_jungle_log[axis=x]")); p.set(11, 2, z, Pal.of("stonecutter[facing=north]")); } });
        site("事務所", 122, -130, 12, 10, 1, 0, p -> House.draw(p, 12, 10, 2, WOOD, 0));
        for (int[] a : new int[][]{{182, -130, 3}, {184, -112, 3}, {164, -106, 0}, {142, -104, 0}, {186, -148, 3}}) site("職人の家", a[0], a[1], 12, 10, a[2], 0, p -> House.draw(p, 12, 10, 2, WOOD, 1));
        for (int[] a : new int[][]{{146, -186}, {160, -188}, {118, -148}, {118, -186}, {164, -122}, {134, -124}, {192, -176}, {152, -158}, {142, -132}, {170, -150}, {126, -108}})
            prop(a[0], a[1], 9, 5, rnd.nextInt(2) * 2, p -> logpile(p, 9));
        for (int k = 0; k < 22; k++) prop(rnd.nextInt(116, 194), rnd.nextInt(-190, -104), 1, 1, 0, p -> { p.fill(0, 1, 0, 0, 1, 0, Pal.of("jungle_log")); });
        prop(158, -112, 3, 9, 1, p -> Props.truck(p, false)); prop(128, -146, 3, 9, 0, p -> Props.truck(p, true));
        site("材木の見張り台", 196, -130, 5, 5, 0, 0, p -> Props.tower(p, 9, "jungle"));
    }
    private static void logpile(Pen p, int n) {
        for (int x = 0; x < n; x++) for (int y = 1; y <= 3; y++) for (int z = y - 1; z <= 5 - y; z++) p.set(x, y, z, Pal.of(y % 2 == 0 ? "jungle_log[axis=x]" : "spruce_log[axis=x]"));
    }

    // ---- 船着き場 ----
    private void docks() {
        // 北岸へ向けた桟橋と荷船
        for (int x : new int[]{122, 144, 172}) {
            int zc = (int) river(x);
            piece(x, zc - 4, x + 3, zc + 24, c -> { for (int z = zc - 4; z <= zc + 24; z++) for (int q = x; q <= x + 3; q++) { if (Pal.solid(c.get(q, 63, z))) continue; c.set(q, 63, z, Pal.of("spruce_planks")); if (z % 6 == 0 && (q == x || q == x + 3)) { for (int v = 56; v < 63; v++) c.set(q, v, z, Pal.of("spruce_log")); c.set(q, 64, z, Pal.of("spruce_fence")); } } });
            for (int z = zc - 4; z <= zc + 24; z++) for (int q = x; q <= x + 3; q++) if (y(q, z) < 63) walkAt(q, z, 63);
            draw(x + 5, 62, zc - 2, 7, 17, 0, 2, Jungle::barge);
        }
        for (int[] a : new int[][]{{126, 150, 2}, {190, 156, 2}}) site("倉庫", a[0], a[1], 16, 14, 0, 0, p -> House.hall(p, 16, 14, 7, Pal.mix("spruce_planks*3", "stripped_spruce_wood"), Pal.mix("mossy_cobblestone"), Pal.mix("cyan_terracotta*2", "brown_terracotta"), a[0] > 150, false));
        for (int[] a : new int[][]{{172, 178, 0}, {188, 182, 3}, {118, 182, 0}, {134, 186, 0}, {156, 188, 0}, {200, 170, 3}, {112, 142, 1}, {190, 128, 3}})
            site("船着き場の家", a[0], a[1], 12, 10, a[2], 0, p -> House.draw(p, 12, 10, 1 + p.rnd(1, 1, 1, 2), WOOD, p.rnd(2, 1, 1, 3) == 0 ? 1 : 0));
        site("灯りの塔", 166, 132, 7, 7, 1, 0, Works::guard);
        for (int k = 0; k < 24; k++) prop(rnd.nextInt(108, 196), rnd.nextInt(126, 176), 3, 3, 0, k % 2 == 0 ? Props::crates : Props::barrels);
        for (int[] a : new int[][]{{138, 138}, {160, 148}, {136, 166}, {182, 142}}) prop(a[0], a[1], 3, 7, a[0] % 4, p -> Props.container(p, 0, true));
        for (int[] a : new int[][]{{140, 128}, {172, 162}}) prop(a[0], a[1], 7, 2, 0, p -> Props.bags(p, 7));
    }
    /** 荷船。z 方向に 17、y=0 が水面。甲板は歩ける */
    private static void barge(Pen p) {
        for (int z = 0; z < 17; z++) { int in = z < 2 || z > 14 ? 1 : 0; for (int x = in; x < 7 - in; x++) { p.set(x, -1, z, Pal.of("dark_oak_planks")); p.set(x, 0, z, Pal.of("spruce_planks")); p.set(x, 1, z, x == in || x == 6 - in || z == 0 || z == 16 ? Pal.of("dark_oak_slab") : Pal.AIR); } }
        for (int z = 3; z < 9; z++) for (int x = 2; x < 5; x++) if (p.rnd(x, 1, z, 3) > 0) p.set(x, 1, z, Pal.of("barrel[facing=up]"));
        p.ring(1, 1, 11, 5, 3, 15, Pal.mix("stripped_jungle_wood")); p.air(3, 1, 11, 3, 2, 11); p.fill(1, 4, 11, 5, 4, 15, Pal.of("bamboo_mosaic_slab")); p.fill(2, 2, 15, 4, 2, 15, Pal.AIR);
    }

    // ---- 苔の城壁 ----
    private void rampart() {
        paint(-30, -212, 30, -172, RUINFLOOR);
        for (int s = -1; s <= 1; s += 2) {
            draw(s * 24 - 12, 66, -220, 24, 3, 0, 2, p -> bulwark(p, 24)); mark(s * 24 - 12, -220, s * 24 + 11, -218, BUILD);
            site("城壁の塔", s * 42, -214, 9, 9, 2, 0, p -> keep(p, 12));
            site("城壁の塔", s * 40, -154, 9, 9, 0, 0, p -> keep(p, 9));
            for (int[] a : new int[][]{{24, -204}, {30, -186}, {18, -152}, {62, -196}, {66, -216}, {28, -232}, {62, -170}})
                site("砦の家", s * a[0], a[1], 13, 11, s > 0 ? 3 : 1, 0, p -> stonehouse(p, 13, 11));
        }
        for (int[] a : new int[][]{{-14, -200}, {14, -180}, {-18, -176}, {16, -204}}) prop(a[0], a[1], 7, 2, 0, p -> Props.bags(p, 7));
        for (int k = 0; k < 26; k++) wall(rnd.nextInt(-60, 61), rnd.nextInt(-236, -146), 6, rnd.nextInt(4));
    }
    /** 通路のある城壁。x 方向に n、高さ6 */
    private static void bulwark(Pen p, int n) {
        for (int x = 0; x < n; x++) { p.fill(x, 0, 0, x, 6, 1, RUIN); if (x % 2 == 0) p.mix(x, 7, 0, RUIN); if (x % 8 == 3) { p.fill(x, 1, 0, x + 1, 3, 2, Pal.AIR); } }
        for (int k = 0; k < 6; k++) { p.set(5 - k, 6 - k, 2, Pal.of("stone_brick_stairs[facing=east]")); if (k < 5) p.fill(5 - k, 1, 2, 5 - k, 5 - k, 2, RUIN); }
    }
    private static void keep(Pen p, int hh) {
        p.fill(0, 0, 0, 8, 0, 8, RUINFLOOR); p.ring(0, 1, 0, 8, hh, 8, RUIN); p.air(1, 1, 1, 7, hh + 3, 7); p.fill(1, hh, 1, 7, hh, 7, PLANK);
        p.air(3, 1, 0, 5, 3, 0);
        for (int y = 1; y <= hh; y++) p.set(4, y, 7, Pal.of("ladder[facing=north]"));
        for (int y = 4; y < hh; y += 4) { p.set(0, y, 4, Pal.AIR); p.set(8, y, 4, Pal.AIR); p.set(4, y, 0, Pal.AIR); }
        for (int k = 0; k < 9; k += 2) { p.mix(k, hh + 1, 0, RUIN); p.mix(k, hh + 1, 8, RUIN); p.mix(0, hh + 1, k, RUIN); p.mix(8, hh + 1, k, RUIN); }
        p.set(4, 4, 4, House.LAMP);
    }

    // ---- 中継アンテナ ----
    private void relay() {
        paint(-28, 176, 28, 214, EARTH);
        site("大アンテナ", 0, 212, 5, 5, 0, 0, p -> Props.pylon(p, 40));
        site("アンテナ", -22, 184, 5, 5, 0, 0, p -> Props.pylon(p, 24));
        site("電探", 22, 186, 7, 7, 0, 0, Works::radar);
        for (int s = -1; s <= 1; s += 2) for (int[] a : new int[][]{{24, 208}, {42, 196}, {46, 166}, {22, 156}, {52, 214}, {30, 232}, {64, 188}})
            site("通信所", s * a[0], a[1], 13, 11, s > 0 ? 3 : 1, 0, p -> House.draw(p, 13, 11, 1 + p.rnd(1, 1, 1, 2), CAMP, p.rnd(2, 1, 1, 4) == 0 ? 1 : 0));
        for (int[] a : new int[][]{{-12, 202}, {12, 180}, {-14, 176}, {14, 204}}) prop(a[0], a[1], 5, 5, 0, Props::nest);
        for (int k = 0; k < 20; k++) prop(rnd.nextInt(-56, 57), rnd.nextInt(150, 236), 3, 3, 0, k % 2 == 0 ? Props::crates : Props::barrels);
    }

    // ---- 道ぞいと旗の間の集落 ----
    private void hamlets() {
        int n = 0;
        for (int[] c : new int[][]{{-210, -30}, {-212, 30}, {-160, -34}, {-160, 38}, {-126, -62}, {-124, 24}, {-68, -122}, {-62, 140}, {-200, -168}, {-222, 138}, {-44, -108}, {-48, 84}, {-214, -68}, {-66, 210}, {-66, -200}, {-148, -88},
                {-58, 270}, {-142, 266}, {-58, -270}, {-142, -264}, {-236, -224}, {-242, 244}}) {
            for (int s = -1; s <= 1; s += 2) {
                int cx = s * c[0], cz = c[1];
                for (int[] a : new int[][]{{-11, -10, 1}, {10, -11, 2}, {-10, 11, 0}, {11, 10, 3}}) {
                    int w = 10 + hash2(n, 3) % 4, d = 9 + hash2(n, 5) % 3, kind = hash2(n, 7) % 5; n++;
                    if (kind == 0) site(null, cx + a[0], cz + a[1], 11, 12, a[2], 0, p -> stilt(p, 11, 9));
                    else site(null, cx + a[0], cz + a[1], w, d, a[2], 1, p -> House.draw(p, w, d, kind > 3 ? 2 : 1, kind == 1 ? CAMP : WOOD, p.rnd(1, 2, 3, 5) == 0 ? 2 : p.rnd(1, 2, 3, 5) == 1 ? 1 : 0));
                }
                prop(cx, cz, 3, 3, 0, Props::crates); wall(cx + 4, cz + 3, 6, 1); prop(cx - 4, cz - 2, 5, 5, 0, k -> Props.nest(k));
            }
        }
    }

    // ---- 小物 ----
    private void wall(int x, int z, int n, int rot) { prop(x, z, n, 1, rot, p -> { for (int k = 0; k < n; k++) for (int y = 1; y <= (p.rnd(k, 1, 1, 4) == 0 ? 1 : 2); y++) p.mix(k, y, 0, MOSSROCK); }); }
    private static void boulder(Pen p) { for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) { int t = x == 1 && z == 1 ? 2 : p.rnd(x, 1, z, 3); for (int y = 1; y <= t; y++) p.mix(x, y, z, MOSSROCK); } }
    private static void fallen(Pen p) { p.fill(0, 1, 0, 8, 1, 1, Pal.of("jungle_log[axis=x]")); p.fill(2, 2, 0, 6, 2, 0, Pal.of("moss_carpet")); p.fill(8, 2, 0, 8, 2, 1, Pal.of("jungle_log[axis=x]")); }

    private void post(MapDef.Flag f) {
        int a = BUILD | PROP | ROAD, x = f.x(), z = f.z();
        prop(x, z - 8, 7, 2, 0, a, p -> Props.bags(p, 7)); prop(x, z + 8, 7, 2, 2, a, p -> Props.bags(p, 7)); prop(x + 9, z, 6, 2, 1, a, p -> Props.hesco(p, 6, 2)); prop(x - 9, z, 6, 2, 3, a, p -> Props.hesco(p, 6, 2));
        prop(x + 9, z - 9, 5, 5, 0, a, Props::nest); prop(x - 9, z + 9, 5, 5, 2, a, Props::nest); prop(x + 8, z + 8, 3, 3, 0, a, Props::crates); prop(x - 8, z - 8, 3, 3, 0, a, Props::crates);
    }

    private void dress() {
        for (int[] q : roads) along(17, 7, true, (x, z, o) -> {
            if (Math.abs(x) > 256) return;
            switch (rnd.nextInt(9)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, o + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, o + 1 & 3, p -> Props.bags(p, 6));
                case 3 -> prop(x, z, 9, 2, o + 1 & 3, Jungle::fallen); case 4 -> prop(x, z, 5, 5, o, Props::nest); case 5 -> prop(x, z, 3, 3, 0, Jungle::boulder); case 6 -> wall(x, z, 7, o + 1 & 3); default -> {} }
        }, q);
        for (int k = 0; k < 90; k++) crater(rnd.nextInt(-220, 221), rnd.nextInt(-220, 220), rnd.nextInt(2, 4), EARTH);
    }
    private void cover() {
        for (int gz = -300; gz <= 300; gz += 12) for (int gx = -256; gx <= 256; gx += 12) {
            int x = gx + rnd.nextInt(-3, 4), z = gz + rnd.nextInt(-3, 4), r = rnd.nextInt(4), k = rnd.nextInt(8);
            if (!free(x - 4, z - 4, x + 4, z + 4, BUILD | PROP | CLEAR) || y(x, z) < 63) continue;
            if (k < 2) prop(x, z, 3, 3, r, Jungle::boulder); else if (k < 4) prop(x, z, 9, 2, r, Jungle::fallen); else if (k == 4) wall(x, z, 7, r);
            else if (k == 5) prop(x, z, 6, 2, r, p -> Props.bags(p, 6)); else prop(x, z, 3, 3, 0, Jungle::thicket);
        }
    }

    // ---- 密林 ----
    private static void thicket(Pen p) { for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) { int t = x == 1 && z == 1 ? 3 : p.rnd(x, 2, z, 3); for (int y = 1; y <= t; y++) p.set(x, y, z, Pal.of("jungle_leaves")); } p.set(1, 1, 1, Pal.of("jungle_log")); }
    /** 板根のある大木。幹は 2×2 */
    private static void giant(Pen p) {
        int hh = 11 + p.rnd(1, 1, 1, 7);
        short l = Pal.of(p.rnd(2, 1, 1, 4) == 0 ? "mangrove_leaves" : "jungle_leaves");
        for (int y = hh - 2; y <= hh + 2; y++) { double r = y == hh + 2 ? 2.2 : y == hh - 2 ? 2.8 : y == hh + 1 ? 3.6 : 4.6;
            for (int x = -4; x <= 5; x++) for (int z = -4; z <= 5; z++) if (Math.hypot(x - 0.5, z - 0.5) < r - p.rnd(x, y, z, 10) / 9.0) p.soft(x, y, z, l); }
        p.fill(0, 1, 0, 1, hh, 1, Pal.of("jungle_log"));
        for (int[] a : new int[][]{{-1, 0}, {2, 1}, {1, -1}, {0, 2}}) { p.set(a[0], 1, a[1], Pal.of("jungle_wood")); p.set(a[0], 2, a[1], Pal.of("jungle_wood")); }
        for (int k = 0; k < 6; k++) { int x = -3 + p.rnd(k, 3, 3, 8), z = -3 + p.rnd(k, 4, 4, 8); if (Pal.solid(p.get(x, hh - 2, z))) for (int y = hh - 3; y > hh - 6 - p.rnd(k, 5, 5, 3); y--) p.soft(x, y, z, l); }
    }
    private void forest() {
        short bamboo = Pal.of("bamboo_fence");
        for (int gz = -440; gz <= 440; gz += 7) for (int gx = -440; gx <= 440; gx += 7) {
            int x = gx + rnd.nextInt(-2, 3), z = gz + rnd.nextInt(-2, 3), k = rnd.nextInt(10);
            boolean outer = Math.abs(x) > 270 || Math.abs(z) > 262;
            if (Math.abs(x) > 222 && Math.abs(z) < 118 && Math.abs(x) < 366 || nearFlag(x, z, 17) || !in(x - 6, z - 6) || !in(x + 6, z + 6) || y(x, z) < 63) continue;
            double n = noise(x / 34.0, z / 34.0, 141);
            if (!outer && n < -0.12) continue;                      // 開けた所を残して車両が抜けられるようにする
            if (!free(x - 3, z - 3, x + 4, z + 4, ROAD | BUILD | CLEAR)) continue;
            if (k < (outer ? 6 : 3)) prop(x, z, 2, 2, 0, Jungle::giant);
            else if (k < 7) prop(x, z, 1, 1, 0, p -> Props.round(p, "jungle_log", "jungle_leaves", 5, 2.8));
            else if (k == 7) prop(x, z, 1, 1, 0, Props::palm);
            else if (k == 8) for (int j = 0; j < 5; j++) prop(x + rnd.nextInt(-2, 3), z + rnd.nextInt(-2, 3), 1, 1, 0, p -> p.fill(0, 1, 0, 0, 5 + p.rnd(1, 1, 1, 5), 0, bamboo));
            else prop(x, z, 3, 3, 0, Jungle::thicket);
        }
    }
}
