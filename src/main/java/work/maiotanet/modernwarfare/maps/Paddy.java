package work.maiotanet.modernwarfare.maps;

import java.util.ArrayList;
import java.util.List;

/** 段々の水田が広がる里。川が南北に流れて石橋で渡る。北西に瓦屋根の村、北東に煉瓦工場、南に竹林と水車、東に奇岩と大岩門。
 * 本拠地は北(青)と南(赤)。水田は深さ1で、あぜ道は乾いている */
final class Paddy extends Plan {
    private static final Pave ROADWAY = new Pave(Pal.mix("gravel*3", "packed_mud*3", "andesite"), Pal.mix("coarse_dirt*2", "packed_mud"), 1, (short) 0);
    private static final Pave STONE = new Pave(Pal.mix("stone_bricks*3", "cracked_stone_bricks", "andesite*2"), Pal.mix("polished_andesite", "stone_bricks"), 1, (short) 0);
    private static final Pave AZE = new Pave(Pal.mix("dirt_path*3", "coarse_dirt"), Pal.mix("grass_block"), 1, (short) 0);
    private static final short[] RIDGE = Pal.mix("grass_block*5", "coarse_dirt"), PLAZA = Pal.mix("stone_bricks*3", "andesite*2", "smooth_stone", "cracked_stone_bricks"),
            MUD = Pal.mix("mud*2", "packed_mud", "dirt"), YARD = Pal.mix("packed_mud*3", "coarse_dirt*2", "gravel"), KARST = Pal.mix("stone*4", "andesite*3", "calcite*2", "mossy_cobblestone"),
            BRICKS = Pal.mix("bricks*7", "granite", "terracotta"), WALL = Pal.mix("cobblestone*3", "mossy_cobblestone*2", "stone_bricks"), EARTHWALL = Pal.mix("packed_mud*3", "mud_bricks*2");

    private static final House.Style TILE = new House.Style(Pal.mix("white_concrete*4", "smooth_quartz*2", "calcite"), Pal.mix("stone_bricks*3", "cobblestone"), Pal.mix("stripped_dark_oak_log[axis=y]"),
            Pal.mix("spruce_planks"), Pal.mix("deepslate_tiles"), "deepslate_tile", Pal.of("glass_pane"), 2, 5, 30, false, 0, true, "cottage");
    private static final House.Style GREYTILE = new House.Style(Pal.mix("light_gray_concrete*3", "andesite", "stone_bricks"), Pal.mix("stone_bricks"), Pal.mix("dark_oak_planks"),
            Pal.mix("spruce_planks"), Pal.mix("deepslate_tiles"), "deepslate_tile", Pal.of("glass_pane"), 2, 4, 25, false, 0, true, "cottage");
    private static final House.Style REDHOUSE = new House.Style(Pal.mix("bricks*6", "granite"), Pal.mix("stone_bricks"), Pal.mix("smooth_stone"),
            Pal.mix("spruce_planks"), Pal.mix("deepslate_tiles"), "deepslate_tile", Pal.of("glass_pane"), 2, 5, 25, false, 0, true, "cottage");

    /** 奇岩の位置と半径・高さ */
    private static final int[][] PEAKS = {{232, -46, 13, 34}, {262, 36, 16, 42}, {214, 52, 9, 24}, {-258, -56, 14, 30}, {-236, 62, 10, 22}, {84, -108, 9, 20}, {-82, 104, 10, 24},
            {230, -206, 17, 36}, {-232, 210, 18, 40}, {-240, -214, 14, 28}, {246, 196, 13, 26}, {96, 62, 7, 17}, {-80, -52, 8, 18}, {282, -130, 18, 38}, {-286, 120, 20, 44}, {300, 110, 22, 40}, {-300, -130, 22, 36}};

    /** 地図の定義。旗は A〜G の順 */
    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "瓦屋根の村", -140, -150, 24), Maps.flag("B", "煉瓦工場", 140, -150, 24), Maps.flag("C", "石橋の市場", 0, 0, 22),
                Maps.flag("D", "竹林の里", 140, 150, 24), Maps.flag("E", "水車の辻", -140, 150, 22),
                Maps.flag("F", "奇岩の大門", 190, 0, 24), Maps.flag("G", "棚田の丘", -190, 0, 24));
        return Maps.def("paddy", "段々の水田", "浅い水田とあぜ道が段々に続く里で、石橋の川と竹林、奇岩の大門や煉瓦工場を舞台に瓦屋根の村を奪い合う", f, Maps.Edge.NORTH, Maps.Edge.SOUTH,
                new MapDef.Base(58, -94, 180, 7), new MapDef.Base(-44, -78, 0, 7), new MapDef.Base(-44, 94, 180, 7), new MapDef.Base(34, 78, 0, 7),
                "北の里", "川の中里", "南の里", 8500, false, "BAMBOO");
    }

    private List<int[]> roads;
    private List<int[]> zones;
    private boolean[] rice;

    Paddy(MapDef d) { super(d, 62, "stone", 72202); }

    private static double river(int z) { return 46 + 20 * Math.sin(z / 55.0) + 150 * ease((Math.abs(z) - 185) / 70.0); }

    @Override public double land(int x, int z) {
        double h = 66.4 + fbm(x, z, 90, 3, 211) * 3.2;
        h += 9 * ease((Math.abs(x) - 190) / 110.0) + 12 * bump(x, z, -212, 0, 78, 92) + 5 * bump(x, z, -90, 0, 42, 70) + 6 * bump(x, z, 108, 10, 34, 60);
        h += ease((Math.abs(x) - 322) / 50.0) * (14 + 30 * ridge(x, z, 60, 3, 213)) + ease((Math.abs(z) - 350) / 50.0) * 20;
        double d = Math.abs(x - river(z)) + 2.5 * noise(z / 19.0, x / 19.0, 215);
        if (d < 24) h = Math.min(h, 58 + Math.max(0, d - 8) * 0.75);
        for (int[] p : PEAKS) {                                          // 切り立った奇岩
            double q = Math.hypot(x - p[0], z - p[1]) / p[2] + 0.22 * noise(x / 4.0, z / 4.0, 217);
            if (q < 1) h = Math.max(h, 68 + p[3] * Math.min(1, (1 - q) * 3.2) * (0.82 + 0.3 * ridge(x, z, 9, 2, 219)));
        }
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        s.sub = Pal.of("dirt");
        if (slope > 1 || h > 92) { s.top = Pal.of(slope > 1 ? r < 45 ? "stone" : r < 70 ? "andesite" : r < 85 ? "calcite" : "mossy_cobblestone" : "moss_block"); s.sub = Pal.of("stone"); if (slope <= 1 && r < 30) s.deco = Pal.of("fern"); return; }
        if (h <= 63) { s.top = Pal.of(r < 50 ? "gravel" : r < 80 ? "sand" : "mud"); return; }
        s.top = Pal.of("grass_block");
        if (r < 16) s.deco = Pal.of("short_grass"); else if (r < 19) s.deco = Pal.of("oxeye_daisy"); else if (r < 21) s.deco = Pal.of("bush"); else if (r < 23) s.deco = Pal.of("wildflowers");
    }

    private void rd(Pave p, int w, int... pts) { way(p, w, 6, p == AZE ? 6 : 10, pts); if (p != AZE) roads.add(pts); }

    @Override public void build() {
        roads = new ArrayList<>();
        zones = new ArrayList<>();
        prepare(67, 67, 67, 67, 67, 67, 67, 70, 76);
        flat(-140, -150, 46, 40, 67, 12);
        flat(146, -152, 48, 42, 67, 12);
        flat(146, 150, 40, 36, 67, 10);
        flat(-140, 150, 44, 36, 67, 10);
        flat(-4, 0, 28, 30, 67, 8);
        roadnet();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 7, f.z() - 7, f.x() + 7, f.z() + 7, CLEAR);
        arches();
        fords();
        greatGate();
        tileVillage();
        brickworks();
        bambooVillage();
        millCrossing();
        market();
        terraceHill();
        hamlets();
        for (MapDef.Flag f : def.flags()) post(f);
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (Math.abs(b.z()) < 200) for (int k = 0; k < 10; k++) {
            double a = k * Math.PI / 5; int x = b.x() + (int) Math.round(12 * Math.cos(a)), z = b.z() + (int) Math.round(12 * Math.sin(a));
            if (k % 3 == 2) prop(x, z, 3, 3, 0, Paddy::haystack); else wall(x, z, 6, Math.abs(Math.cos(a)) > 0.7 ? 1 : 0, WALL);
        }
        dress();
        cover();
        groves();
        paddies();
    }

    private void roadnet() {
        for (int s = -1; s <= 1; s += 2) {
            // 本拠地から出る3本と、南北を貫く3本
            rd(ROADWAY, 7, 0, s * 266, 0, s * 240, -12, s * 186, -24, s * 110, -20, s * 40, -14, 0);
            rd(ROADWAY, 7, -40, s * 266, -92, s * 236, -132, s * 190, -156, s * 110, -148, s * 50, -152, 0);
            rd(ROADWAY, 7, 40, s * 266, 90, s * 238, 134, s * 192, 156, s * 110, 148, s * 50, 152, 0);
        }
        for (int z : new int[]{-150, 0, 150}) rd(STONE, 7, -224, z, -190, z, -150, z, -80, z + (z == 0 ? 0 : 8), -16, z, 20, z, 80, z + (z == 0 ? 0 : -8), 150, z, 190, z, 250, z);
        for (int s = -1; s <= 1; s += 2) {
            rd(ROADWAY, 5, -152, s * 76, -90, s * 68, -22, s * 70, 40, s * 78, 92, s * 72, 152, s * 76);
            rd(AZE, 3, -224, s * 150, -232, s * 96, -224, 0);
            rd(AZE, 3, 250, 0, 236, s * 84, 214, s * 130, 150, s * 150);
            rd(AZE, 3, -150, s * 200, -200, s * 190, -214, s * 110, -190, 0);
            rd(AZE, 3, 150, s * 200, 200, s * 176, 196, s * 90, 190, 0);
            rd(AZE, 3, -84, s * 232, -76, s * 180, -90, s * 120, -84, s * 76);
            rd(AZE, 3, 78, s * 232, 96, s * 190, 104, s * 120, 92, s * 76);
        }
    }

    /** 石橋の下の橋脚と反り */
    private void arches() {
        short[] w = Pal.mix("stone_bricks*4", "mossy_stone_bricks*2", "cracked_stone_bricks");
        piece(-30, -270, 260, 270, c -> {
            for (int z = c.z0; z < c.z0 + Canvas.W; z++) for (int x = c.x0; x < c.x0 + Canvas.W; x++) {
                if (!in(x, z) || deck[i(x, z)] == 0) continue;
                int y = deck[i(x, z)], t = Math.floorMod(x, 12);
                double a = Math.sin(Math.PI * t / 12.0);
                for (int v = y - 2; v >= y - 2 - (int) Math.round((1 - a) * 5); v--) c.set(x, v, z, Pal.pick(w, x, v, z));
            }
        });
    }

    /** 川の浅瀬。石を敷いた渡り */
    private void fords() {
        short[] t = Pal.mix("cobblestone*3", "gravel*2", "mossy_cobblestone");
        for (int z : new int[]{-112, -38, 38, 112}) {
            int xc = (int) river(z);
            for (int q = z - 4; q <= z + 4; q++) for (int x = xc - 24; x <= xc + 24; x++) {
                int k = i(x, q);
                if ((occ[k] & (ROAD | BUILD)) != 0 || hf[k] >= 63) continue;
                hf[k] = 63; paint(x, q, t); occ[k] |= PROP;
            }
            for (int c = 0; c < 4; c++) draw(xc - 9 + c * 6, 63, z + (c % 2 * 2 - 1) * 3, 1, 1, 0, 0, p -> { p.set(0, 1, 0, Pal.of("cobblestone")); p.set(0, 2, 0, Pal.of("mossy_cobblestone_wall")); });
        }
    }

    // ---- 奇岩の大門 ----
    private void greatGate() {
        // 東西の道をまたぐ天然の岩の門。中の下は車両が通れる
        int cx = 222;
        for (int z = -30; z <= 30; z++) for (int x = cx - 6; x <= cx + 6; x++) if (Math.abs(z) > 13 && Math.abs(z) < 27) mark(x, z, x, z, BUILD);
        piece(cx - 9, -32, cx + 9, 32, c -> {
            for (int z = -32; z <= 32; z++) for (int x = cx - 9; x <= cx + 9; x++) for (int y = 60; y <= 104; y++) {
                double n = noise(x / 4.0 + y * 0.13, z / 4.0, 221);
                double q = Math.hypot(z / 1.0, (y - 66) * 1.15);
                double thick = 6 + n * 2.5 - ease((y - 80) / 20.0) * 2;
                if (Math.abs(x - cx) > thick || q < 14 + n * 2 || q > 27 + n * 4) continue;
                c.set(x, y, z, Pal.pick(y % 7 < 2 ? Pal.mix("calcite*2", "stone") : KARST, x, y, z));
                if (noise(x / 3.0, z / 3.0, 223) > 0.25 && q > 24) c.set(x, y + 1, z, Pal.of("azalea_leaves"));
            }
        });
        for (int s = -1; s <= 1; s += 2) {
            for (int[] a : new int[][]{{176, 26}, {194, 32}, {176, 46}, {196, 64}, {168, 62}, {240, 76}, {214, 84}, {250, 108}, {198, 108}, {172, 100}})
                site("奇岩の里の家", a[0], s * a[1], 13, 11, s > 0 ? 0 : 2, 0, p -> House.draw(p, 13, 11, 1 + p.rnd(1, 1, 1, 2), GREYTILE, p.rnd(2, 1, 1, 4) == 0 ? 1 : 0));
            site("物見の楼", 172, s * 18, 7, 7, 3, 0, Works::guard);
            wall(180, s * 14, 9, 0, WALL); prop(204, s * 10, 5, 5, 0, Props::nest);
        }
    }

    // ---- 瓦屋根の村 ----
    private void tileVillage() {
        zones.add(new int[]{-186, -192, -96, -108});
        paint(-154, -164, -126, -136, PLAZA);
        int n = 0;
        for (int[] a : new int[][]{{-176, -170, 2}, {-160, -172, 2}, {-124, -170, 2}, {-108, -168, 3}, {-178, -134, 0}, {-164, -132, 0}, {-118, -132, 0}, {-102, -130, 3}, {-180, -186, 2}, {-112, -188, 2}, {-92, -170, 3}, {-190, -162, 1},
                {-176, -114, 2}, {-132, -108, 2}, {-108, -112, 3}, {-122, -188, 1}, {-188, -124, 1}, {-90, -130, 3}}) {
            int w = 11 + hash2(n, 3) % 4, f = 1 + hash2(n, 5) % 2; n++;
            site(null, a[0], a[1], w, 11, a[2], 0, p -> House.draw(p, w, 11, f, TILE, p.rnd(1, 2, 3, 6) == 0 ? 1 : 0));
        }
        site("鐘楼", -140, -176, 7, 7, 2, 0, p -> pavilion(p));
        site("村の楼", -116, -150, 9, 9, 3, 0, p -> Works.control(p, 13));
        for (int[] a : new int[][]{{-166, -160, 14, 0}, {-120, -158, 10, 1}, {-160, -140, 10, 0}, {-128, -122, 12, 0}, {-172, -144, 8, 1}}) wall(a[0], a[1], a[2], a[3], Pal.mix("white_concrete*3", "stone_bricks"));
        for (int k = 0; k < 22; k++) prop(rnd.nextInt(-190, -92), rnd.nextInt(-190, -108), 3, 3, 0, k % 2 == 0 ? Props::crates : Props::barrels);
        for (int[] a : new int[][]{{-150, -162, 0}, {-128, -140, 2}, {-154, -138, 1}}) prop(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "red" : "blue"));
    }
    /** 二層の楼 */
    private static void pavilion(Pen p) {
        for (int x : new int[]{0, 6}) for (int z : new int[]{0, 6}) p.fill(x, 1, z, x, 9, z, Pal.of("stripped_dark_oak_log"));
        p.fill(-1, 5, -1, 7, 5, 7, Pal.of("deepslate_tile_slab[type=top]")); p.fill(0, 5, 0, 6, 5, 6, Pal.of("spruce_planks"));
        p.fill(-1, 10, -1, 7, 10, 7, Pal.of("deepslate_tiles")); p.fill(1, 11, 1, 5, 11, 5, Pal.of("deepslate_tiles")); p.fill(2, 12, 2, 4, 12, 4, Pal.of("deepslate_tile_slab"));
        for (int y = 1; y <= 5; y++) { p.set(3, y, 5, Pal.of("ladder[facing=north]")); p.set(3, y, 6, Pal.of("stripped_dark_oak_log")); }
        p.ring(0, 6, 0, 6, 6, 6, Pal.mix("spruce_fence")); p.set(3, 9, 3, House.LAMP); p.set(3, 8, 3, Pal.of("bell[attachment=ceiling]"));
    }

    // ---- 煉瓦工場 ----
    private void brickworks() {
        zones.add(new int[]{96, -196, 198, -106});
        paint(102, -188, 190, -116, YARD);
        site("大窯", 118, -173, 30, 13, 2, 0, p -> kiln(p, 30));
        site("大窯", 164, -126, 30, 13, 0, 0, p -> kiln(p, 30));
        site("煙突", 150, -178, 9, 9, 0, 0, p -> Props.chimney(p, 40, 3.4));
        site("煙突", 138, -124, 7, 7, 0, 0, p -> Props.chimney(p, 30, 2.4));
        site("煙突", 188, -148, 7, 7, 0, 0, p -> Props.chimney(p, 34, 2.4));
        site("成形場", 112, -138, 16, 24, 1, 0, p -> House.hall(p, 16, 24, 8, BRICKS, Pal.mix("stone_bricks"), Pal.mix("deepslate_tiles*3", "gray_concrete"), true, true));
        site("乾燥場", 176, -176, 16, 22, 2, 0, p -> House.hall(p, 16, 22, 7, BRICKS, Pal.mix("stone_bricks"), Pal.mix("deepslate_tiles"), false, false));
        site("事務所", 112, -110, 16, 11, 2, 0, p -> House.draw(p, 16, 11, 3, REDHOUSE, 1));
        for (int[] a : new int[][]{{198, -172, 3}, {198, -126, 3}, {168, -102, 0}, {134, -100, 0}, {96, -170, 1}, {100, -194, 2}, {124, -196, 2}, {184, -196, 2}, {96, -122, 1}})
            site("工員の家", a[0], a[1], 12, 10, a[2], 0, p -> House.draw(p, 12, 10, 2, REDHOUSE, p.rnd(2, 1, 1, 4) == 0 ? 1 : 0));
        // 積み上げた煉瓦。遮蔽になる
        for (int[] a : new int[][]{{128, -158}, {152, -162}, {168, -158}, {120, -148}, {160, -142}, {128, -136}, {152, -130}, {110, -166}, {178, -140}, {146, -114}, {162, -188}, {104, -154}, {182, -114}, {134, -186}})
            prop(a[0], a[1], 7, 3, rnd.nextInt(2), p -> { for (int x = 0; x < 7; x++) for (int z = 0; z < 3; z++) { int t = 1 + p.rnd(x / 2, 1, 1, 3); for (int y = 1; y <= t; y++) p.mix(x, y, z, BRICKS); } });
        prop(140, -144, 3, 9, 1, p -> Props.truck(p, false)); prop(170, -134, 3, 9, 0, p -> Props.truck(p, true));
    }
    /** 長いトンネル窯。x 方向に n、中を通り抜けられる */
    private static void kiln(Pen p, int n) {
        int[] hh = {3, 4, 5, 6, 7, 7, 8, 7, 7, 6, 5, 4, 3};
        for (int z = 0; z < 13; z++) { p.fill(0, 1, z, n - 1, hh[z], z, BRICKS); p.fill(0, 0, z, n - 1, 0, z, Pal.mix("stone_bricks*2", "bricks")); }
        p.air(0, 1, 4, n - 1, 4, 8); p.air(0, 5, 5, n - 1, 5, 7);
        for (int x = 4; x < n - 3; x += 7) { p.air(x, 1, 0, x + 1, 3, 3); p.air(x + 3, 1, 9, x + 4, 3, 12); p.set(x, 5, 6, House.LAMP); p.set(x + 2, 1, 4, Pal.of("blast_furnace[facing=south]")); p.set(x + 2, 1, 8, Pal.of("blast_furnace[facing=north]")); }
        for (int x = 2; x < n - 1; x += 5) for (int y = 9; y <= 11; y++) p.set(x, y, 6, Pal.of("brick_wall"));
    }

    // ---- 竹林の里 ----
    private void bambooVillage() {
        zones.add(new int[]{96, 106, 192, 196});
        for (int[] a : new int[][]{{122, 130, 1}, {158, 128, 3}, {170, 134, 3}, {120, 170, 1}, {160, 170, 3}, {132, 184, 0}, {110, 140, 1}, {178, 172, 3}, {112, 112, 2}, {170, 112, 2}, {186, 122, 3}, {108, 188, 0}, {176, 190, 0}, {186, 150, 3}})
            site("竹の家", a[0], a[1], 12, 11, a[2], 0, p -> House.draw(p, 12, 11, 1 + p.rnd(1, 1, 1, 2), GREYTILE, p.rnd(2, 1, 1, 5) == 0 ? 2 : 0));
        site("竹の望楼", 126, 154, 5, 5, 0, 0, p -> Props.tower(p, 10, "jungle"));
        for (int k = 0; k < 60; k++) { int x = rnd.nextInt(96, 194), z = rnd.nextInt(104, 200); if (!nearFlag(x, z, 14)) clump(x, z); }
        for (int k = 0; k < 14; k++) prop(rnd.nextInt(110, 180), rnd.nextInt(116, 186), 3, 3, 0, Props::crates);
    }
    private void clump(int x, int z) {
        for (int k = 0; k < 7; k++) prop(x + rnd.nextInt(-3, 4), z + rnd.nextInt(-3, 4), 1, 1, 0, p -> {
            int n = 8 + p.rnd(1, 1, 1, 6);
            for (int y = 1; y <= n; y++) p.set(0, y, 0, Pal.of(y > n - 2 ? "bamboo[age=1,leaves=large]" : y > n - 4 ? "bamboo[age=1,leaves=small]" : "bamboo[age=1]"));
            for (int[] a : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (p.rnd(a[0], 1, a[1], 3) > 0) p.soft(a[0], n, a[1], Pal.of("azalea_leaves"));
        });
    }

    // ---- 水車の辻 ----
    private void millCrossing() {
        zones.add(new int[]{-192, 108, -96, 196});
        // 用水路
        for (int x = -200; x <= -98; x++) for (int z = 123; z <= 127; z++) {
            int k = i(x, z);
            if ((occ[k] & (ROAD | CLEAR)) != 0) continue;
            int y = y(x, 130);
            hf[k] = y - 2; pool[k] = (short) y; paint(x, z, Pal.mix("cobblestone", "gravel")); occ[k] |= PROP; deco[k] = 0;
        }
        for (int x : new int[]{-170, -112}) { site("水車小屋", x, 112, 14, 11, 2, 0, p -> House.draw(p, 14, 11, 2, GREYTILE, 0)); draw(x - 4, 66, 120, 3, 11, 0, 2, Paddy::wheel); mark(x - 4, 120, x - 2, 130, BUILD); }
        for (int[] a : new int[][]{{-168, 140, 0}, {-120, 138, 0}, {-172, 162, 1}, {-112, 162, 3}, {-160, 178, 0}, {-122, 178, 0}, {-182, 140, 1}, {-104, 142, 3}, {-140, 188, 0}, {-184, 186, 1}, {-100, 186, 3}, {-182, 108, 2}, {-132, 108, 2}})
            site("辻の家", a[0], a[1], 13, 11, a[2], 0, p -> House.draw(p, 13, 11, 1 + p.rnd(1, 1, 1, 2), TILE, p.rnd(2, 1, 1, 5) == 0 ? 1 : 0));
        for (int k = 0; k < 14; k++) prop(rnd.nextInt(-186, -100), rnd.nextInt(132, 190), 3, 3, 0, k % 2 == 0 ? Paddy::haystack : Props::barrels);
        for (int[] a : new int[][]{{-156, 164, 9, 0}, {-124, 160, 9, 0}, {-150, 134, 7, 0}, {-108, 176, 7, 1}}) wall(a[0], a[1], a[2], a[3], EARTHWALL);
    }
    /** 直径11の水車。水路(z 方向の中央)をまたいで回る */
    private static void wheel(Pen p) {
        for (int z = 0; z <= 10; z++) for (int y = -2; y <= 8; y++) {
            double d = Math.hypot(z - 5, y - 3);
            if (d > 4.2 && d <= 5.3) p.fill(0, y, z, 2, y, z, Pal.of(d > 4.8 ? "spruce_planks" : "dark_oak_planks"));
            else if (d <= 4.2 && (z == 5 || y == 3 || Math.abs(z - 5) == Math.abs(y - 3))) p.set(1, y, z, Pal.of("spruce_fence"));
        }
        p.fill(0, 3, 5, 3, 3, 5, Pal.of("stripped_spruce_log[axis=x]"));
    }

    // ---- 石橋の市場 ----
    private void market() {
        zones.add(new int[]{-60, -60, 24, 60});
        paint(-30, -28, 16, 28, PLAZA);
        for (int s = -1; s <= 1; s += 2) {
            for (int[] a : new int[][]{{-42, 18, 3}, {-44, 36, 3}, {8, 20, 1}, {10, 42, 1}, {-38, 54, 0}, {4, 60, 1}, {-58, 16, 3}, {-58, 40, 1}})
                site("市場の家", a[0], s * a[1], 12, 11, a[2], 0, p -> House.draw(p, 12, 11, 2, p.rnd(3, 1, 1, 2) == 0 ? TILE : GREYTILE, p.rnd(2, 1, 1, 4) == 0 ? 2 : 0));
            for (int[] a : new int[][]{{-16, 14}, {0, 15}, {-26, 12}}) prop(a[0], s * a[1], 5, 4, s > 0 ? 0 : 2, p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "red" : "cyan"));
            prop(-12, s * 22, 7, 2, 0, p -> Props.bags(p, 7)); prop(6, s * 9, 3, 3, 0, Props::crates);
        }
        // 川にかかる太鼓橋(歩兵用)。両端から階段で上がる
        for (int z : new int[]{-58, 58}) {
            int xc = (int) river(z);
            mark(xc - 17, z - 2, xc + 17, z + 2, BUILD);
            piece(xc - 17, z - 2, xc + 17, z + 2, c -> {
                for (int k = -17; k <= 17; k++) for (int q = -2; q <= 2; q++) {
                    int x = xc + k, y = 67 + Math.min(5, 17 - Math.abs(k)), a = Math.abs(k);
                    c.set(x, y, z + q, Pal.of(a >= 12 && a < 17 ? "stone_brick_stairs[facing=" + (k < 0 ? "east" : "west") + "]" : "stone_bricks"));
                    c.set(x, y - 1, z + q, Pal.of("stone_bricks"));
                    int lo = a < 9 ? y - 1 - (int) Math.round(6 * (a / 9.0) * (a / 9.0)) : 60;
                    for (int v = lo; v < y - 1; v++) c.set(x, v, z + q, Pal.of("mossy_stone_bricks"));
                    for (int v = 1; v <= 3; v++) c.set(x, y + v, z + q, Pal.AIR);
                    if (Math.abs(q) == 2) c.set(x, y + 1, z + q, Pal.of("stone_brick_wall"));
                }
            });
        }
        site("市場の楼", -36, -2, 9, 9, 1, 0, p -> Works.control(p, 16));
    }

    // ---- 棚田の丘 ----
    private void terraceHill() {
        for (int[] a : new int[][]{{-214, -22, 2}, {-172, -26, 2}, {-216, 22, 0}, {-170, 24, 0}, {-196, -44, 1}, {-188, 46, 3}}) site("丘の家", a[0], a[1], 12, 11, a[2], 0, p -> House.draw(p, 12, 11, 2, TILE, 0));
        site("丘の砦", -208, 0, 13, 13, 1, 0, p -> House.draw(p, 13, 13, 2, Styles.BUNKER, 0));
        for (int k = 0; k < 16; k++) { double a = k * Math.PI / 8; int x = -190 + (int) (24 * Math.cos(a)), z = (int) (24 * Math.sin(a)); wall(x, z, 7, Math.abs(Math.cos(a)) > 0.7 ? 1 : 0, EARTHWALL); }
    }

    // ---- 旗の間の小さな集落 ----
    private void hamlets() {
        int n = 0;
        for (int[] c : new int[][]{{-62, -206}, {60, -206}, {-190, -100}, {188, -100}, {-108, -38}, {112, -40}, {-190, -212}, {182, -224}, {-48, -122}, {110, -86}, {-112, -218}, {-260, -130}, {258, -92}, {-114, -96}}) {
            for (int s = -1; s <= 1; s += 2) {
                int cx = c[0], cz = s < 0 ? c[1] : -c[1];
                zones.add(new int[]{cx - 16, cz - 16, cx + 16, cz + 16});
                for (int[] a : new int[][]{{-11, -10, 2}, {11, -9, 3}, {-10, 11, 1}, {10, 11, 0}}) {
                    int w = 10 + hash2(n, 3) % 4, kind = hash2(n, 7) % 3; n++;
                    site(null, cx + a[0], cz + a[1], w, 11, a[2], 0, p -> House.draw(p, w, 11, 1 + p.rnd(3, 1, 1, 2), kind == 0 ? TILE : kind == 1 ? GREYTILE : REDHOUSE, p.rnd(1, 2, 3, 6) == 0 ? 2 : 0));
                }
                prop(cx, cz, 3, 3, 0, Paddy::haystack); wall(cx + 4, cz + 3, 7, 1, WALL); prop(cx - 4, cz - 2, 5, 5, 0, Props::nest);
            }
        }
    }

    // ---- 小物 ----
    private void wall(int x, int z, int n, int rot, short[] m) { prop(x, z, n, 1, rot, p -> { for (int k = 0; k < n; k++) for (int y = 1; y <= (p.rnd(k, 1, 1, 5) == 0 ? 1 : 2); y++) p.mix(k, y, 0, m); }); }
    private static void haystack(Pen p) { p.fill(0, 1, 0, 2, 2, 2, Pal.of("hay_block")); p.fill(1, 3, 0, 1, 3, 2, Pal.of("hay_block")); p.set(1, 4, 1, Pal.of("hay_block")); }
    private static void boulder(Pen p) { for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) { int t = x == 1 && z == 1 ? 3 : p.rnd(x, 1, z, 3); for (int y = 1; y <= t; y++) p.mix(x, y, z, KARST); } }

    private void post(MapDef.Flag f) {
        int a = BUILD | PROP | ROAD, x = f.x(), z = f.z();
        prop(x, z - 8, 7, 2, 0, a, p -> Props.bags(p, 7)); prop(x, z + 8, 7, 2, 2, a, p -> Props.bags(p, 7)); prop(x + 9, z, 7, 2, 1, a, p -> Props.jersey(p, 7)); prop(x - 9, z, 7, 2, 3, a, p -> Props.jersey(p, 7));
        prop(x + 9, z - 9, 5, 5, 0, a, Props::nest); prop(x - 9, z + 9, 5, 5, 2, a, Props::nest); prop(x + 8, z + 8, 3, 3, 0, a, Props::crates); prop(x - 8, z - 8, 3, 3, 0, a, Paddy::haystack);
    }

    private void dress() {
        for (int[] q : roads) {
            along(22, 6, false, (x, z, o) -> { if (Math.abs(z) < 258) prop(x, z, 1, 1, o, Props::pole); }, q);
            along(18, 7, true, (x, z, o) -> {
                if (Math.abs(z) > 256) return;
                switch (rnd.nextInt(9)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, o + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, o + 1 & 3, p -> Props.bags(p, 6));
                    case 3 -> wall(x, z, 8, o + 1 & 3, WALL); case 4 -> prop(x, z, 5, 5, o, Props::nest); case 5 -> prop(x, z, 3, 3, 0, Paddy::haystack); case 6 -> prop(x, z, 3, 6, o + 1 & 3, p -> Props.car(p, true)); default -> {} }
            }, q);
        }
        for (int k = 0; k < 80; k++) crater(rnd.nextInt(-240, 241), rnd.nextInt(-210, 211), rnd.nextInt(2, 4), MUD);
    }
    private void cover() {
        for (int gz = -252; gz <= 252; gz += 12) for (int gx = -300; gx <= 300; gx += 12) {
            int x = gx + rnd.nextInt(-3, 4), z = gz + rnd.nextInt(-3, 4), r = rnd.nextInt(4), k = rnd.nextInt(8);
            if (!free(x - 4, z - 4, x + 4, z + 4, BUILD | PROP | CLEAR) || y(x, z) < 63 || slope(x, z) > 1) continue;
            if (k < 2) wall(x, z, 8, r, EARTHWALL); else if (k < 4) wall(x, z, 7, r, WALL); else if (k == 4) prop(x, z, 3, 3, 0, Paddy::haystack);
            else if (k == 5) prop(x, z, 6, 2, r, p -> Props.bags(p, 6)); else if (k == 6) prop(x, z, 3, 3, 0, Paddy::boulder);
        }
    }

    /** 竹林と木立、奇岩の上の松 */
    private void groves() {
        for (int k = 0; k < 260; k++) {
            int x = rnd.nextInt(-300, 301), z = rnd.nextInt(-300, 301);
            if (noise(x / 40.0, z / 40.0, 231) < 0.2 || nearFlag(x, z, 18) || Math.abs(x) < 110 && Math.abs(z) > 250 || y(x, z) < 64 || !free(x - 3, z - 3, x + 3, z + 3, ROAD | BUILD | CLEAR)) continue;
            clump(x, z);
        }
        for (int k = 0; k < 2600; k++) {
            int x = rnd.nextInt(-430, 431), z = rnd.nextInt(-430, 431);
            boolean outer = Math.abs(x) > 262 || Math.abs(z) > 300;
            if (!outer && rnd.nextInt(4) > 0 || nearFlag(x, z, 18) || Math.abs(x) < 110 && Math.abs(z) > 244 && Math.abs(z) < 370 || !in(x, z) || y(x, z) < 64 || !free(x - 2, z - 2, x + 2, z + 2, ROAD | BUILD | CLEAR)) continue;
            int kind = rnd.nextInt(3);
            prop(x, z, 1, 1, 0, p -> { if (kind == 0) Props.round(p, "cherry_log", "oak_leaves", 4, 2.8); else if (kind == 1) Props.cypress(p); else Props.round(p, "oak_log", "azalea_leaves", 3, 2.4); });
        }
        // 奇岩の頂の松
        for (int[] q : PEAKS) for (int k = 0; k < q[2] / 2; k++) {
            int x = q[0] + rnd.nextInt(-q[2] / 2, q[2] / 2 + 1), z = q[1] + rnd.nextInt(-q[2] / 2, q[2] / 2 + 1);
            if (free(x, z, x, z, ROAD | BUILD | CLEAR | PROP)) draw(x, y(x, z), z, 1, 1, 0, 4, p -> Props.round(p, "spruce_log", "spruce_leaves", 3, 2.4));
        }
    }

    /** 残った平地を水田にする。区切りと段差はあぜ(乾いた土手)として残す */
    private void paddies() {
        int n = N;
        rice = new boolean[n * n];
        short[] level = new short[n * n];
        for (int k = 0; k < n * n; k++) level[k] = (short) Math.round(hf[k]);
        for (int z = -340; z <= 340; z++) next:
        for (int x = -340; x <= 340; x++) {
            if (Math.abs(x) > 308 + 30 * noise(z / 37.0, 3, 237) || Math.abs(z) > 312 + 28 * noise(x / 33.0, 4, 239)) continue;
            int k = i(x, z), y = level[k];
            if (Math.abs(x) < 112 && Math.abs(z) > 250 || y < 65 || y > 90 || (occ[k] & (ROAD | BUILD | CLEAR | PROP)) != 0 || top[k] != 0 || nearFlag(x, z, 17)) continue;
            for (int[] q : zones) if (x >= q[0] && x <= q[2] && z >= q[1] && z <= q[3]) continue next;
            for (MapDef.Sector s : def.sectors()) if (Math.hypot(x - s.attack().x(), z - s.attack().z()) < 16 || Math.hypot(x - s.defend().x(), z - s.defend().z()) < 16) continue next;
            // あぜ: 約17×15の区切りと、段差・道・建物のきわ
            int row = Math.floorDiv(z + (int) Math.round(3 * noise(x / 30.0, 1, 233)), 15), col = x + (row & 1) * 8 + (int) Math.round(3 * noise(z / 30.0, 2, 235));
            boolean edge = Math.floorMod(z + (int) Math.round(3 * noise(x / 30.0, 1, 233)), 15) < 2 || Math.floorMod(col, 18) < 2;
            for (int dz = -1; dz <= 1 && !edge; dz++) for (int dx = -1; dx <= 1; dx++) { int q = i(x + dx, z + dz); if (level[q] != y || (occ[q] & (ROAD | BUILD)) != 0) { edge = true; break; } }
            if (edge) { paint(x, z, RIDGE); if (Pal.hash(x, 3, z) % 100 < 14) deco[k] = Pal.of("short_grass"); continue; }
            int kind = hash2(row * 31, Math.floorDiv(col, 18)) % 10;
            occ[k] |= FIELD;
            if (kind < 6) { hf[k] = y - 1; pool[k] = (short) y; paint(x, z, MUD); deco[k] = 0; rice[k] = Math.floorMod(x, 2) == 0 && kind < 4; }
            else if (kind < 8) { paint(x, z, Pal.mix("moss_block")); deco[k] = Pal.hash(x, 4, z) % 3 > 0 ? Pal.of("short_grass") : 0; }
            else { paint(x, z, Pal.mix("farmland[moisture=7]")); deco[k] = Pal.of("wheat[age=" + (kind == 8 ? 7 : 5) + "]"); }
        }
        short plant = Pal.of("seagrass");
        piece(-342, -342, 342, 342, c -> {
            for (int z = c.z0; z < c.z0 + Canvas.W; z++) for (int x = c.x0; x < c.x0 + Canvas.W; x++)
                if (in(x, z) && rice[i(x, z)]) { int y = pool[i(x, z)]; if (c.get(x, y, z) == Pal.WATER) c.set(x, y, z, plant); }
        });
    }
}
