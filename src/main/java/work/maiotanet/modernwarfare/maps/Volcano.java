package work.maiotanet.modernwarfare.maps;

import java.util.ArrayList;
import java.util.List;

/** 火山の島。西に火口の山(中腹の見晴台まで車両で、火口の縁まで徒歩で登れる)、中央に地熱発電所、東の溶岩台地に洞の抜け道、
 * 南に温泉町と黒浜の漁港、北に観測所と硫黄の採掘場。本拠地は南(青)と北(赤) */
final class Volcano extends Plan {
    private static final Pave ASPHALT = new Pave(Pal.mix("light_gray_concrete*2", "andesite*3", "stone"), Pal.mix("tuff*2", "gravel"), 1, Pal.of("yellow_concrete"));
    private static final Pave CINDER = new Pave(Pal.mix("light_gray_terracotta*3", "gravel*2", "tuff"), Pal.mix("tuff", "cobbled_deepslate"), 1, (short) 0);
    private static final Pave PATH = new Pave(Pal.mix("brown_terracotta*2", "packed_mud", "gravel"), Pal.mix("tuff"), 1, (short) 0);
    private static final short[] LAVAROCK = Pal.mix("blackstone*3", "basalt*2", "smooth_basalt*2", "cobbled_deepslate"), CONC = Pal.mix("light_gray_concrete*4", "smooth_stone*2", "andesite"),
            YARD = Pal.mix("smooth_stone*3", "andesite*2", "gravel"), SPA = Pal.mix("stone_bricks*3", "mossy_stone_bricks", "andesite"), PLANK = Pal.mix("spruce_planks*3", "dark_oak_planks"),
            SULFUR = Pal.mix("yellow_concrete_powder*3", "yellow_terracotta*2", "yellow_concrete"), BLACKWALL = Pal.mix("polished_blackstone_bricks*3", "cracked_polished_blackstone_bricks", "blackstone");
    private static final int VX = -232, SHELF = 84;

    private static final House.Style INN = new House.Style(Pal.mix("white_terracotta*4", "smooth_quartz"), Pal.mix("polished_blackstone_bricks"), Pal.mix("dark_oak_planks"),
            Pal.mix("spruce_planks"), Pal.mix("dark_oak_planks"), "dark_oak", Pal.of("glass_pane"), 2, 4, 35, false, 0, true, "cottage");
    private static final House.Style BLACK = new House.Style(Pal.mix("polished_blackstone_bricks*3", "polished_basalt", "blackstone"), Pal.mix("blackstone"), Pal.mix("polished_blackstone"),
            Pal.mix("spruce_planks"), Pal.mix("red_nether_bricks*2", "deepslate_tiles"), "deepslate_tile", Pal.of("iron_bars"), 2, 4, 15, false, 0, false, "brick");
    private static final House.Style HARBOR = new House.Style(Pal.mix("cyan_terracotta*3", "light_blue_terracotta"), Pal.mix("stone_bricks"), Pal.mix("white_concrete"),
            Pal.mix("spruce_planks"), Pal.mix("red_terracotta*3", "brown_terracotta"), "spruce", Pal.of("glass_pane"), 2, 4, 35, false, 0, false, "brick");

    /** 地図の定義。旗は A〜G の順 */
    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "温泉町", 140, 150, 24), Maps.flag("B", "黒浜の漁港", -140, 150, 24), Maps.flag("C", "地熱発電所", 0, 0, 22),
                Maps.flag("D", "火山観測所", -140, -150, 22), Maps.flag("E", "硫黄の採掘場", 140, -150, 24),
                Maps.flag("F", "中腹の見晴台", -162, 0, 20), Maps.flag("G", "溶岩洞", 190, 0, 18));
        return Maps.def("volcano", "火の山の島", "火口のそびえる黒い溶岩の島で、地熱発電所と温泉町、中腹の見晴台と溶岩洞の抜け道を舞台に高低差を使って戦う", f, Maps.Edge.SOUTH, Maps.Edge.NORTH,
                new MapDef.Base(-44, 98, 0, 7), new MapDef.Base(44, 82, 180, 7), new MapDef.Base(44, -98, 0, 7), new MapDef.Base(-44, -82, 180, 7),
                "南の海辺", "山と発電所", "北の台地", 12000, false, "MAGMA_BLOCK");
    }

    private List<int[]> roads;

    Volcano(MapDef d) { super(d, 62, "basalt", 72404); }

    private static double coast(int x, int z) { return Math.pow(Math.pow(Math.abs(x) / 322.0, 4) + Math.pow(Math.abs(z) / 366.0, 4), 0.25) + 0.045 * fbm(x, z, 38, 3, 411); }

    @Override public double land(int x, int z) {
        double h = 66.2 + fbm(x, z, 48, 3, 413) * 3.4;
        h += 9 * bump(x, z, 92, -48, 34, 32) + 9 * bump(x, z, 92, 48, 34, 32) + 7 * bump(x, z, 252, 150, 36, 44) + 7 * bump(x, z, 252, -150, 36, 44) + 6 * bump(x, z, -44, 150, 26, 26) + 6 * bump(x, z, -44, -150, 26, 26);
        h = Math.max(h, 66 + 24 * Math.min(1, 1.8 * bump(x, z, 190, 0, 62, 46)) * (0.9 + 0.2 * ridge(x, z, 22, 3, 415)));   // 洞のある溶岩台地
        double r = Math.hypot(x - VX, z);                                                                                     // 火の山
        if (r < 140) {
            double v = 66 + 62 * Math.pow(Math.max(0, 1 - r / 140), 1.1) + (ridge(x, z, 26, 3, 417) - 0.5) * 7 * ease((r - 40) / 30) * ease((140 - r) / 40);
            h = Math.max(h, v);
            if (r < 33) h = Math.min(h, Math.max(90, 108 - (33 - r) * 2.3));
        }
        double in = (1 - coast(x, z)) * 320;
        if (in < 14) h = in < 0 ? Math.max(48, 61.5 + in * 0.3) : 61.5 + (h - 61.5) * ease((in + 1) / 15);
        double bay = Math.hypot(x + 236, z - 236) + 4 * noise(x / 13.0, z / 13.0, 419);        // 南西の入り江(漁港)
        if (bay < 72) h = Math.min(h, bay < 64 ? Math.max(52, 61.5 - (64 - bay) * 0.3) : 61.5 + (bay - 64) * 0.6);
        double q = Math.hypot(x - 410, z + 230); h = Math.max(h, 84 - q * 0.5);                // 沖の岩
        q = Math.hypot(x + 390, z - 300); h = Math.max(h, 80 - q * 0.5);
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        double n = noise(x / 17.0, z / 17.0, 421) + (r - 50) / 260.0, green = noise(x / 46.0, z / 46.0, 423), rv = Math.hypot(x - VX, z);
        s.sub = Pal.of("basalt");
        if (h <= 63) { s.top = Pal.of(r < 45 ? "blackstone" : r < 75 ? "gravel" : "tuff"); return; }
        if (rv < 130 && h > 80) {                                      // 山肌と、冷えた溶岩の筋
            double a = Math.atan2(z, x - VX);
            boolean flow = Math.abs(noise(a * 5.5, rv / 60.0, 425)) < 0.07 && rv > 36;
            s.top = Pal.of(flow ? slope > 1 ? "magma_block" : "red_nether_bricks" : rv < 46 ? r < 50 ? "blackstone" : "netherrack" : n > 0.2 ? "tuff" : n < -0.3 ? "blackstone" : "basalt");
            return;
        }
        if (slope > 1) { s.top = Pal.of(r < 40 ? "basalt" : r < 70 ? "blackstone" : "tuff"); return; }
        if (green > 0.22 && h < 76) { s.top = Pal.of(n > 0.35 ? "moss_block" : n < -0.4 ? "coarse_dirt" : "grass_block"); s.sub = Pal.of("dirt");
            if (r < 24) s.deco = Pal.of("short_grass"); else if (r < 34) s.deco = Pal.of("fern"); else if (r < 37) s.deco = Pal.of("bush"); return; }
        s.top = Pal.of(n > 0.5 ? "smooth_basalt" : n > 0.2 ? "blackstone" : n > -0.15 ? "tuff" : n > -0.45 ? "cobbled_deepslate" : "gravel");
        if (r < 3) s.deco = Pal.of("dead_bush"); else if (r < 6) s.deco = Pal.of("short_dry_grass");
    }

    private void rd(Pave p, int w, int... pts) { way(p, w, 6, p == PATH ? 5 : 10, pts); if (p != PATH) roads.add(pts); }

    @Override public void build() {
        roads = new ArrayList<>();
        prepare(66, 66, 66, 66, 66, 66, 66, SHELF, Double.NaN);
        flat(0, 0, 58, 54, 66, 14);
        flat(140, 150, 48, 40, 66, 12);
        flat(-140, 154, 46, 36, 66, 12);
        flat(-140, -154, 42, 36, 66, 12);
        flat(146, -152, 46, 40, 66, 12);
        flat(-164, 0, 16, 26, SHELF, 18);
        lavaTube();
        roadnet();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 7, f.z() - 7, f.x() + 7, f.z() + 7, CLEAR);
        crater();
        plant();
        spaTown();
        fishery();
        observatory();
        sulfurPit();
        lookout();
        hamlets();
        for (MapDef.Flag f : def.flags()) if (!f.key().equals("G")) post(f);
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (Math.abs(b.z()) < 200) for (int k = 0; k < 10; k++) {
            double a = k * Math.PI / 5; int x = b.x() + (int) Math.round(12 * Math.cos(a)), z = b.z() + (int) Math.round(12 * Math.sin(a));
            if (k % 3 == 2) prop(x, z, 3, 3, 0, Volcano::rock); else wall(x, z, 6, Math.abs(Math.cos(a)) > 0.7 ? 1 : 0);
        }
        dress();
        cover();
        plants();
    }

    private void roadnet() {
        for (int s = -1; s <= 1; s += 2) {
            rd(ASPHALT, 7, 0, s * 266, 0, s * 230, -16, s * 180, -22, s * 120, -10, s * 70, 0, s * 30, 0, 0);
            rd(ASPHALT, 7, -40, s * 266, -86, s * 234, -112, s * 196, -138, s * 152, -116, s * 104, -92, s * 56, -90, 0);
            rd(ASPHALT, 7, 40, s * 266, 92, s * 238, 122, s * 196, 138, s * 154, 168, s * 104, 186, s * 74, 190, s * 46);
            rd(CINDER, 7, -112, s * 196, -50, s * 190, -16, s * 180, 40, s * 186, 122, s * 196);
            rd(CINDER, 7, -92, s * 56, -52, s * 66, -10, s * 70, 40, s * 68, 100, s * 80, 168, s * 104);
            // 中腹の見晴台へ上るつづら折り
            rd(CINDER, 7, -92, s * 56, -108, s * 74, -140, s * 68, -168, s * 46, -166, s * 22, -162, 0);
            // 外周の小道
            rd(PATH, 3, -122, s * 196, -178, s * 186, -250, s * 156, -262, s * 110, -240, s * 90);
            rd(PATH, 3, 122, s * 196, 200, s * 214, 252, s * 180, 268, s * 100, 252, 0);
            // 火口の縁へ登る道(歩兵)
            rd(PATH, 3, -166, s * 22, -184, s * 46, -214, s * 56, -240, s * 46, -238, s * 34);
        }
        rd(ASPHALT, 7, -90, 0, -46, 0, 0, 0, 46, 0, 90, 0, 130, 0);
    }

    /** 溶岩台地の下の洞。中央の広間と四方の口 */
    private void lavaTube() {
        short[] lining = Pal.mix("basalt*3", "smooth_basalt*2", "blackstone*2", "tuff"), floor = Pal.mix("smooth_basalt*3", "tuff*2", "gravel");
        bore(170, -20, 210, 20, 66, 9, lining, floor);
        bore(186, -46, 194, -21, 66, 6, lining, floor);
        bore(186, 21, 194, 46, 66, 6, lining, floor);
        bore(130, -4, 169, 4, 66, 6, lining, floor);
        bore(211, -4, 254, 4, 66, 6, lining, floor);
        // 広間の柱と足場
        piece(170, -20, 210, 20, c -> {
            for (int x : new int[]{178, 201}) for (int z : new int[]{-13, 12}) for (int y = 67; y <= 75; y++) for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) c.set(x + a, y, z + b, Pal.of("polished_basalt[axis=y]"));
            for (int x : new int[]{178, 201}) for (int z : new int[]{-13, 12}) c.set(x - 1, 72, z, Pal.of("shroomlight"));
        });
        for (int s = -1; s <= 1; s += 2) {
            draw(172, 66, s * 16 - 2, 7, 2, 0, 1, p -> Props.bags(p, 7)); draw(200, 66, s * 15 - 2, 3, 3, 0, 1, Props::crates); draw(186, 66, s * 17 - 2, 3, 3, 0, 1, Props::barrels);
        }
    }

    // ---- 火口 ----
    private void crater() {
        piece(VX - 10, -10, VX + 10, 10, c -> {
            for (int z = -10; z <= 10; z++) for (int x = VX - 10; x <= VX + 10; x++) {
                double q = Math.hypot(x - VX, z);
                if (q > 9.5) continue;
                c.set(x, 88, z, Pal.of("blackstone")); c.set(x, 89, z, Pal.of(q < 8.5 ? "lava" : "blackstone"));
                c.set(x, 90, z, Pal.of(q < 8.5 ? "orange_stained_glass" : "blackstone"));      // 硝子のふたで、触れられない
                for (int y = 91; y <= 93; y++) c.set(x, y, z, Pal.AIR);
            }
        });
        for (int k = 0; k < 8; k++) { double a = k * Math.PI / 4 + 0.3; int x = VX + (int) Math.round(38 * Math.cos(a)), z = (int) Math.round(38 * Math.sin(a));
            if (free(x - 1, z - 1, x + 1, z + 1, ROAD | BUILD | CLEAR | PROP)) draw(x - 1, y(x, z), z - 1, 3, 3, 0, 1, Volcano::rock); }
        site("火口の観測小屋", VX, -46, 9, 8, 2, 0, p -> House.draw(p, 9, 8, 1, BLACK, 1));
    }

    // ---- 地熱発電所 ----
    private void plant() {
        paint(-52, -50, 52, 50, YARD);
        for (int s = -1; s <= 1; s += 2) {
            site("冷却塔", -36, s * 36, 21, 21, 0, 0, Volcano::cooling);
            site("タービン棟", 30, s * 28, 30, 18, 0, 0, p -> House.hall(p, 30, 18, 10, Pal.mix("white_concrete*4", "light_gray_concrete"), Pal.mix("cyan_terracotta"), Pal.mix("light_gray_concrete*3", "gray_concrete"), false, true));
            site("制御棟", -13, s * 22, 14, 11, s > 0 ? 0 : 2, 0, p -> House.draw(p, 14, 11, 3, Styles.PLANT, 0));
            site("蒸気井", 57, s * 46, 9, 9, 0, 0, Volcano::wellhead);
            site("蒸気井", -56, s * 14, 9, 9, 0, 0, Volcano::wellhead);
            site("開閉所", 56, s * 14, 13, 11, 3, 0, p -> House.draw(p, 13, 11, 2, Styles.PLANT, 1));
            site("鉄塔", 16, s * 50, 5, 5, 0, 0, p -> Props.pylon(p, 24));
            for (int[] a : new int[][]{{10, 12}, {-24, 9}}) if (free(a[0], s * a[1] - 2, a[0] + 23, s * a[1] + 1, ROAD | BUILD | CLEAR)) { mark(a[0], s * a[1] - 2, a[0] + 23, s * a[1] + 1, PROP); draw(a[0], 66, s * a[1] - 2, 24, 4, 0, 2, p -> Works.pipes(p, 24)); }
            for (int[] a : new int[][]{{-8, 40}, {8, 36}, {46, 44}, {-52, 30}}) prop(a[0], s * a[1], 3, 7, rnd.nextInt(2), p -> Props.container(p, 0, true));
        }
        for (int k = 0; k < 30; k++) prop(rnd.nextInt(-54, 55), rnd.nextInt(-52, 53), 3, 3, 0, k % 2 == 0 ? Props::crates : Props::barrels);
        for (int k = 0; k < 16; k++) prop(rnd.nextInt(-54, 55), rnd.nextInt(-52, 53), 7, 2, rnd.nextInt(4), p -> Props.jersey(p, 7));
    }
    private static void cooling(Pen p) {
        short[] w = Pal.mix("light_gray_concrete*3", "white_concrete*2", "smooth_stone");
        p.cyl(10, 10, 9.4, 0, 0, Pal.mix("smooth_stone*3", "andesite"), false);
        for (int y = 1; y <= 22; y++) { double t = (y - 15) / 15.0; p.cyl(10, 10, 6.8 + 2.9 * t * t, y, y, y > 20 ? Pal.mix("red_concrete") : w, true); }
        p.air(9, 1, 0, 11, 4, 20); p.air(0, 1, 9, 20, 4, 11);
        for (int[] a : new int[][]{{5, 5}, {14, 5}, {5, 14}, {14, 14}}) p.fill(a[0], 1, a[1], a[0] + 1, 2, a[1] + 1, Pal.of("smooth_stone"));
    }
    private static void wellhead(Pen p) {
        p.fill(0, 0, 0, 8, 0, 8, Pal.mix("calcite*2", "diorite", "smooth_stone"));
        p.fill(3, 1, 3, 5, 3, 5, Pal.of("light_gray_concrete")); p.fill(4, 4, 4, 4, 8, 4, Pal.of("waxed_exposed_copper"));
        for (int x = 0; x < 9; x++) { p.set(x, 2, 4, Pal.of("waxed_exposed_copper")); } p.fill(1, 1, 4, 1, 1, 4, Pal.of("iron_bars"));
        for (int y = 9; y <= 13; y++) for (int k = 0; k <= (y - 9) / 2; k++) p.soft(4 + k, y, 4 - k / 2, Pal.of("white_stained_glass"));
        p.ring(2, 1, 2, 6, 1, 2, Pal.mix("iron_bars"));
    }

    // ---- 温泉町 ----
    private void spaTown() {
        paint(116, 126, 166, 176, SPA);
        for (int[] a : new int[][]{{120, 130}, {160, 132}, {122, 170}, {162, 172}}) site("露天風呂", a[0], a[1], 13, 11, 0, 0, Volcano::bath);
        site("大浴場", 180, 150, 16, 22, 3, 0, p -> { House.hall(p, 16, 22, 7, Pal.mix("spruce_planks*3", "stripped_dark_oak_wood"), Pal.mix("stone_bricks"), Pal.mix("dark_oak_planks"), false, true);
            p.fill(8, 0, 5, 12, 0, 15, Pal.of("water")); p.ring(7, 1, 4, 13, 1, 16, Pal.mix("smooth_stone_slab")); p.air(10, 1, 4, 10, 1, 4); });
        int n = 0;
        for (int[] a : new int[][]{{100, 130, 1}, {100, 150, 1}, {100, 172, 1}, {118, 110, 2}, {158, 106, 2}, {198, 126, 3}, {200, 170, 3}, {114, 192, 0}, {140, 186, 0}, {164, 192, 0}, {186, 186, 3},
                {92, 110, 1}, {186, 118, 3}, {176, 208, 0}, {150, 212, 0}, {216, 150, 3}, {216, 176, 3}, {216, 126, 3}, {90, 196, 1}}) {
            int w = 11 + hash2(n, 3) % 4; n++;
            site(null, a[0], a[1], w, 11, a[2], 0, p -> House.draw(p, w, 11, 1 + p.rnd(1, 1, 1, 2), INN, p.rnd(2, 1, 1, 6) == 0 ? 1 : 0));
        }
        site("火の見の塔", 138, 118, 7, 7, 2, 0, Works::guard);
        for (int[] a : new int[][]{{130, 144, 1}, {150, 156, 3}, {132, 160, 2}}) prop(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "red" : "orange"));
        for (int k = 0; k < 18; k++) prop(rnd.nextInt(108, 196), rnd.nextInt(114, 196), 3, 3, 0, Props::barrels);
    }
    /** 石囲いの露天風呂。湯は深さ1 */
    private static void bath(Pen p) {
        p.fill(0, -1, 0, 12, -1, 10, SPA); p.fill(0, 0, 0, 12, 0, 10, SPA); p.air(0, 1, 0, 12, 5, 10);
        p.fill(2, 0, 2, 10, 0, 8, Pal.of("water"));
        for (int[] a : new int[][]{{2, 2}, {10, 8}, {2, 8}}) p.fill(a[0], 0, a[1], a[0], 1, a[1], Pal.of("mossy_cobblestone"));
        for (int x = 0; x < 13; x++) if (x < 5 || x > 7) { p.fill(x, 1, 10, x, 2, 10, Pal.of("bamboo_planks")); }
        for (int x : new int[]{0, 12}) { p.fill(x, 1, 0, x, 3, 0, Pal.of("stripped_spruce_log")); p.set(x, 4, 0, Pal.of("lantern")); }
    }

    // ---- 黒浜の漁港 ----
    private void fishery() {
        paint(-184, 132, -100, 178, YARD);
        for (int[] a : new int[][]{{-162, 132}, {-120, 132}}) site("魚市場", a[0], a[1], 24, 16, 0, 0, p -> House.hall(p, 24, 16, 7, Pal.mix("cyan_terracotta*3", "light_gray_concrete"), Pal.mix("stone_bricks"), Pal.mix("red_terracotta*3", "brown_terracotta"), p.rnd(1, 1, 1, 2) == 0, false));
        site("灯台", -192, 190, 9, 9, 1, 0, p -> { Works.control(p, 22); p.cyl(4, 4, 1.4, 27, 29, Pal.mix("sea_lantern"), false); for (int v = 4; v < 20; v += 7) p.ring(1, v, 1, 7, v + 3, 7, Pal.mix("red_concrete")); });
        int n = 0;
        for (int[] a : new int[][]{{-182, 152, 1}, {-166, 172, 0}, {-146, 176, 0}, {-124, 174, 0}, {-104, 168, 3}, {-98, 146, 3}, {-168, 112, 2}, {-142, 110, 2}, {-184, 124, 1}, {-112, 190, 0}, {-138, 196, 0}, {-166, 196, 1}, {-90, 182, 3}, {-160, 154, 2}}) {
            int w = 11 + hash2(n, 3) % 3; n++;
            site(null, a[0], a[1], w, 10, a[2], 0, p -> House.draw(p, w, 10, 1 + p.rnd(1, 1, 1, 2), HARBOR, p.rnd(2, 1, 1, 6) == 0 ? 2 : 0));
        }
        // 黒浜の桟橋と舟
        for (int x : new int[]{-238, -218, -198}) {
            int z1 = 156;
            while (z1 < 420 && y(x, z1) >= sea) z1++;
            int a = z1 - 4, b = z1 + 26;
            piece(x, a, x + 3, b, c -> { for (int z = a; z <= b; z++) for (int q = x; q <= x + 3; q++) { if (Pal.solid(c.get(q, 63, z))) continue; c.set(q, 63, z, Pal.pick(PLANK, q, 63, z)); if (z % 6 == 0 && (q == x || q == x + 3)) for (int v = 52; v < 63; v++) c.set(q, v, z, Pal.of("dark_oak_log")); } });
            for (int z = a; z <= b; z++) for (int q = x; q <= x + 3; q++) if (y(q, z) < 63) walkAt(q, z, 63);
            draw(x + 7, 62, z1 + 8, 5, 11, 0, 2, Works::landing);
        }
        for (int k = 0; k < 24; k++) prop(rnd.nextInt(-190, -90), rnd.nextInt(116, 204), 3, 3, 0, k % 2 == 0 ? Props::crates : Props::barrels);
        for (int[] a : new int[][]{{-176, 140}, {-106, 154}, {-146, 154}, {-128, 160}}) prop(a[0], a[1], 3, 7, rnd.nextInt(4), p -> Props.container(p, 0, true));
    }

    // ---- 火山観測所 ----
    private void observatory() {
        paint(-176, -184, -104, -124, CONC);
        site("電探ドーム", -176, -174, 17, 17, 2, 0, p -> Works.dome(p, 8));
        site("電探ドーム", -108, -178, 13, 13, 2, 0, p -> Works.dome(p, 6));
        site("大アンテナ", -140, -186, 5, 5, 0, 0, p -> Props.pylon(p, 34));
        site("観測塔", -112, -128, 9, 9, 3, 0, p -> Works.control(p, 16));
        site("研究棟", -166, -128, 22, 13, 0, 0, p -> House.draw(p, 22, 13, 3, Styles.white(0), 1));
        for (int[] a : new int[][]{{-182, -148, 1}, {-100, -158, 3}, {-150, -110, 0}, {-124, -108, 0}, {-184, -112, 1}, {-166, -198, 2}, {-118, -198, 2}, {-92, -138, 3}, {-186, -190, 1}, {-94, -184, 3}, {-140, -210, 2}})
            site("観測所の宿舎", a[0], a[1], 13, 10, a[2], 0, p -> House.draw(p, 13, 10, 1 + p.rnd(1, 1, 1, 2), p.rnd(3, 1, 1, 2) == 0 ? BLACK : Styles.PANEL, p.rnd(2, 1, 1, 5) == 0 ? 1 : 0));
        for (int k = 0; k < 20; k++) prop(rnd.nextInt(-180, -100), rnd.nextInt(-188, -112), 3, 3, 0, Props::crates);
        for (int[] a : new int[][]{{-130, -164}, {-156, -144}}) prop(a[0], a[1], 3, 9, 1, p -> Props.truck(p, false));
    }

    // ---- 硫黄の採掘場 ----
    private void sulfurPit() {
        paint(114, -184, 182, -122, Pal.mix("yellow_terracotta*2", "tuff*3", "gravel*2", "calcite"));
        for (int[] a : new int[][]{{120, -166}, {162, -172}, {170, -138}, {118, -134}, {148, -176}, {140, -126}}) prop(a[0], a[1], 11, 11, 0, p -> heap(p, 11));
        site("選鉱場", 176, -156, 16, 26, 3, 0, p -> House.hall(p, 16, 26, 9, Pal.mix("waxed_exposed_copper*3", "brown_terracotta"), Pal.mix("bricks"), Pal.mix("gray_concrete*3", "brown_terracotta"), true, false));
        site("精錬炉", 130, -186, 15, 15, 2, 0, Works::furnace);
        site("煙突", 106, -176, 7, 7, 0, 0, p -> Props.chimney(p, 32, 2.4));
        for (int[] a : new int[][]{{104, -150, 1}, {104, -128, 1}, {128, -108, 0}, {154, -108, 0}, {198, -130, 3}, {198, -178, 3}, {176, -198, 2}, {152, -204, 2}, {98, -196, 2}, {186, -108, 0}, {204, -154, 3}})
            site("坑夫の家", a[0], a[1], 12, 10, a[2], 0, p -> House.draw(p, 12, 10, 1 + p.rnd(1, 1, 1, 2), BLACK, p.rnd(2, 1, 1, 4) == 0 ? 2 : 0));
        for (int k = 0; k < 20; k++) prop(rnd.nextInt(112, 190), rnd.nextInt(-190, -114), 3, 3, 0, k % 2 == 0 ? Props::crates : Props::barrels);
        for (int[] a : new int[][]{{134, -140}, {156, -136}, {132, -158}}) prop(a[0], a[1], 3, 9, rnd.nextInt(2), p -> Props.truck(p, a[0] == 156));
    }
    private static void heap(Pen p, int n) { double c = (n - 1) / 2.0; for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) { int t = (int) Math.round(c + 0.4 - Math.hypot(x - c, z - c)); for (int y = 1; y <= Math.min(4, t); y++) p.mix(x, y, z, SULFUR); } }

    // ---- 中腹の見晴台 ----
    private void lookout() {
        for (int s = -1; s <= 1; s += 2) {
            draw(-153, SHELF, s * 14 - 1, 2, 12, 0, 1, p -> { for (int z = 0; z < 12; z++) { p.mix(0, 1, z, BLACKWALL); if (z % 3 != 1) p.mix(0, 2, z, BLACKWALL); } });
            site("見晴台の砦", -172, s * 18, 10, 9, 1, 0, p -> House.draw(p, 10, 9, 2, BLACK, 0));
        }
        site("見張り塔", -176, 0, 5, 5, 0, 0, p -> Props.tower(p, 9, "dark_oak"));
    }

    // ---- 道ぞいと旗の間の集落 ----
    private void hamlets() {
        int n = 0;
        for (int[] c : new int[][]{{-58, 122}, {24, 126}, {62, 160}, {-60, 214}, {60, 216}, {-200, 156}, {236, 110}, {128, 44}, {-52, 100}, {-200, 226}, {214, 222}, {128, 232}, {236, 46}}) {
            for (int s = -1; s <= 1; s += 2) {
                int cx = c[0], cz = s * c[1];
                for (int[] a : new int[][]{{-11, -10, 1}, {11, -9, 2}, {-10, 11, 0}, {10, 11, 3}}) {
                    int w = 10 + hash2(n, 3) % 4, kind = hash2(n, 7) % 3; n++;
                    site(null, cx + a[0], cz + a[1], w, 10, a[2], 0, p -> House.draw(p, w, 10, 1 + p.rnd(3, 1, 1, 2), kind == 0 ? BLACK : kind == 1 ? INN : HARBOR, p.rnd(1, 2, 3, 6) == 0 ? 2 : 0));
                }
                prop(cx, cz, 3, 3, 0, Props::crates); wall(cx + 4, cz + 3, 7, 1); prop(cx - 4, cz - 2, 5, 5, 0, Props::nest);
            }
        }
    }

    // ---- 小物 ----
    private void wall(int x, int z, int n, int rot) { prop(x, z, n, 1, rot, p -> { for (int k = 0; k < n; k++) for (int y = 1; y <= (p.rnd(k, 1, 1, 5) == 0 ? 1 : 2); y++) p.mix(k, y, 0, BLACKWALL); }); }
    private static void rock(Pen p) { for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) { int t = x == 1 && z == 1 ? 3 : p.rnd(x, 1, z, 3); for (int y = 1; y <= t; y++) p.mix(x, y, z, LAVAROCK); } }
    /** 六角の柱が並んだような玄武岩 */
    private static void columns(Pen p) { for (int x = 0; x < 5; x++) for (int z = 0; z < 4; z++) { int t = p.rnd(x, 1, z, 5) - 1; for (int y = 1; y <= t; y++) p.set(x, y, z, Pal.of("basalt[axis=y]")); } }

    private void post(MapDef.Flag f) {
        int a = BUILD | PROP | ROAD, x = f.x(), z = f.z();
        prop(x, z - 8, 7, 2, 0, a, p -> Props.bags(p, 7)); prop(x, z + 8, 7, 2, 2, a, p -> Props.bags(p, 7)); prop(x + 9, z, 6, 2, 1, a, p -> Props.hesco(p, 6, 2)); prop(x - 9, z, 6, 2, 3, a, p -> Props.hesco(p, 6, 2));
        prop(x + 9, z - 9, 5, 5, 0, a, Props::nest); prop(x - 9, z + 9, 5, 5, 2, a, Props::nest); prop(x + 8, z + 8, 3, 3, 0, a, Props::crates); prop(x - 8, z - 8, 3, 3, 0, a, Props::crates);
    }

    private void dress() {
        for (int[] q : roads) {
            along(22, 6, false, (x, z, o) -> { if (Math.abs(z) < 258) prop(x, z, 1, 1, o, Props::pole); }, q);
            along(16, 8, true, (x, z, o) -> {
                if (Math.abs(z) > 256) return;
                switch (rnd.nextInt(8)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, o + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, o + 1 & 3, p -> Props.bags(p, 6));
                    case 3 -> wall(x, z, 8, o + 1 & 3); case 4 -> prop(x, z, 5, 5, o, Props::nest); case 5 -> prop(x, z, 3, 3, 0, Volcano::rock); case 6 -> prop(x, z, 3, 6, o + 1 & 3, p -> Props.car(p, true)); default -> prop(x, z, 5, 4, o, Volcano::columns); }
            }, q);
        }
        short[] ash = Pal.mix("tuff*2", "gravel", "blackstone");
        for (int k = 0; k < 130; k++) crater(rnd.nextInt(-200, 271), rnd.nextInt(-220, 221), rnd.nextInt(2, 4), ash);
    }
    private void cover() {
        for (int gz = -300; gz <= 300; gz += 12) for (int gx = -300; gx <= 300; gx += 12) {
            int x = gx + rnd.nextInt(-3, 4), z = gz + rnd.nextInt(-3, 4), r = rnd.nextInt(4), k = rnd.nextInt(8);
            if (!free(x - 4, z - 4, x + 4, z + 4, BUILD | PROP | CLEAR) || y(x, z) < 63 || slope(x, z) > 1 || Math.hypot(x - 190, z) < 50) continue;
            if (k < 2) prop(x, z, 3, 3, 0, Volcano::rock); else if (k < 4) prop(x, z, 5, 4, r, Volcano::columns); else if (k == 4) wall(x, z, 7, r);
            else if (k == 5) prop(x, z, 6, 2, r, p -> Props.bags(p, 6)); else if (k == 6) prop(x, z, 6, 2, r, p -> Props.hesco(p, 6, 2));
        }
    }
    private void plants() {
        for (int k = 0; k < 3400; k++) {
            int x = rnd.nextInt(-320, 321), z = rnd.nextInt(-360, 361);
            if (y(x, z) < 64 || y(x, z) > 77 || nearFlag(x, z, 16) || Math.abs(x) < 108 && Math.abs(z) > 250 || !free(x - 3, z - 3, x + 3, z + 3, ROAD | BUILD | CLEAR)) continue;
            double green = noise(x / 46.0, z / 46.0, 423);
            if (green > 0.22) prop(x, z, 1, 1, 0, p -> { if (p.rnd(1, 1, 1, 2) == 0) Props.round(p, "oak_log", "oak_leaves", 4, 2.8); else Props.palm(p); });
            else if (k % 9 == 0) prop(x, z, 1, 1, 0, Props::snag);
        }
    }
}
