package work.maiotanet.modernwarfare.maps;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** 海峡の島。南の沖に青軍の人工島、海峡を渡る4本の橋と5本の砂州・突堤。南岸に浜と埠頭、中央に密集した市街、
 * 西に漁港の寺町と茶畑の丘、東に発電所と空港。北の川の向こうに赤軍の基地 */
final class Strait extends Plan {
    private static final Pave STREET = new Pave(Pal.mix("cyan_terracotta*5", "gray_concrete*4"), Pal.mix("smooth_stone*4", "polished_andesite", "andesite"), 2, Pal.of("yellow_concrete"));
    private static final Pave MAIN = new Pave(Pal.mix("cyan_terracotta*5", "gray_concrete*4"), Pal.mix("andesite*2", "gravel"), 1, Pal.of("white_concrete"));
    private static final Pave LANE = new Pave(Pal.mix("light_gray_concrete*3", "andesite", "smooth_stone"), Pal.mix("coarse_dirt", "grass_block*3"), 1, (short) 0);
    private static final Pave PATH = new Pave(Pal.mix("packed_mud*3", "coarse_dirt*2", "gravel"), Pal.mix("grass_block*3", "coarse_dirt"), 1, (short) 0);
    private static final short[] QUAY = Pal.mix("light_gray_concrete*4", "smooth_stone*3", "andesite"), MUD = Pal.mix("packed_mud*2", "coarse_dirt*2"), BANK = Pal.mix("coarse_dirt*2", "dirt", "grass_block"), SANDS = Pal.mix("sand*4", "sandstone"), PAVERS = Pal.mix("smooth_stone*5", "stone_bricks*2", "polished_andesite*2");

    private static final Pave BRIDGE = new Pave(Pal.mix("cyan_terracotta*5", "gray_concrete*4"), Pal.mix("smooth_stone*4", "andesite"), 1, Pal.of("white_concrete"));
    /** 南岸・川・岸壁の位置 */
    private static final int SHORE = 190, ISLE = 232, RIVER = -230;
    private static final int[] BRIDGES = {-96, -36, 36, 96};

    /** 地図の定義。旗は A〜G の順 */
    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "上陸海岸", -140, 150, 24), Maps.flag("B", "コンテナ埠頭", 140, 150, 24), Maps.flag("C", "中心街", 0, 0, 22),
                Maps.flag("D", "茶畑の丘", -140, -150, 24), Maps.flag("E", "空港ターミナル", 140, -150, 24),
                Maps.flag("F", "漁港の寺町", -190, 0, 22), Maps.flag("G", "臨海発電所", 190, 0, 24));
        return Maps.def("strait", "海峡の島", "橋と砂州で海峡を渡り、上陸海岸と埠頭、アーケードの続く市街、寺町と発電所、茶畑の丘と空港へ。市街の接近戦が激しい", f, Maps.Edge.SOUTH, Maps.Edge.NORTH,
                new MapDef.Base(-18, 90, 0, 7), new MapDef.Base(18, 96, 180, 7), new MapDef.Base(18, -90, 0, 7), new MapDef.Base(-18, -96, 180, 7),
                "海岸線", "中心街", "丘と空港", 9000, true, "PRISMARINE");
    }

    /** build() は親の生成中に呼ばれるので、初期化は build() の先頭で行う */
    private List<int[]> roads;

    Strait(MapDef d) { super(d, 62, "stone", 71003); }

    private static double river(int x) { return RIVER + 6 * noise(x / 45.0, 4, 67); }
    private static boolean basin(int x, int z) { return x < -240 && x > -300 && z > -32 && z < 38; }

    @Override public double land(int x, int z) {
        double n = noise(x / 40.0, z / 40.0, 51), n2 = fbm(x, z, 40, 3, 53);
        double south = SHORE + 4 * noise(x / 24.0, 1, 55) - z, east = 286 + 9 * n - x, west = x + 290 + 9 * noise(1, z / 40.0, 57);     // 正なら陸
        double in = Math.min(south, Math.min(east, west));
        double h = 66.6 + n2 * 4;
        h += 19 * Math.min(1, 1.25 * bump(x, z, -148, -154, 92, 80)) + 26 * bump(x, z, -262, -268, 76, 62) * ridge(x, z, 60, 3, 61) + 22 * bump(x, z, 256, -270, 74, 58) * ridge(x, z, 50, 3, 65)
                + 64 * bump(x, z, 0, -470, 330, 105) * ridge(x, z, 70, 3, 63) + 6 * bump(x, z, -262, 110, 34, 60) + 6 * bump(x, z, 258, 105, 34, 60);
        if (in < 0) h = 61.6 + in * (south < 0 && Math.abs(x) < 230 ? 0.1 : 0.32); else if (in < 14) h = 61.6 + (h - 61.6) * ease((in + 2) / 16);
        if (in < 0) h = Math.max(h, 52 + 2 * n);
        double dr = Math.abs(z - river(x));                                                        // 北の川
        if (dr < 40 && in > 0) h = Math.min(h, 59.5 + Math.max(0, dr - 7) * 0.62);
        if (basin(x, z)) h = Math.min(h, 55);
        for (int s = -1; s <= 1; s += 2) h = Math.max(h, 72 - Math.hypot(x - s * 238, z - 246) * 0.3 + 2 * n2);   // 南の両隅の小島
        double far = Math.hypot(x + 60, z - 460), isle = Math.hypot(x - 450, z + 40);             // 沖の小島
        h = Math.max(h, 78 - far * 0.42 + 6 * n2); h = Math.max(h, 96 - isle * 0.5 + 9 * n2);
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        double n = noise(x / 12.0, z / 12.0, 71);
        s.sub = Pal.of("dirt");
        if (h <= 64) { s.top = Pal.of(h < 58 && n > 0.2 || z < 0 && n > 0.1 ? "gravel" : "sand"); s.sub = Pal.of("sandstone"); if (h >= sea && r < 3) s.deco = Pal.of("short_dry_grass"); return; }
        s.top = Pal.of(slope > 1 ? r < 60 ? "stone" : "mossy_cobblestone" : n > 0.6 ? "coarse_dirt" : "grass_block");
        if (slope > 1) return;
        if (r < 34) s.deco = Pal.of("short_grass"); else if (r < 44) s.deco = Pal.of("fern"); else if (r < 50) s.deco = Pal.of("tall_grass[half=lower]"); else if (r < 54) s.deco = Pal.of("bush"); else if (r < 55) s.deco = Pal.of("azure_bluet");
    }

    /** 道を引いて、後の飾り付けのために覚えておく */
    private void rd(Pave p, int w, int... pts) { way(p, w, p == MAIN || p == BRIDGE ? 8 : 6, p == STREET ? 9 : p == PATH ? 6 : 10, pts); if (p != PATH) roads.add(pts); }

    @Override public void build() {
        roads = new ArrayList<>();
        prepare(66, 67, 67, 66, 66, 84, 67, 66, 66);
        flat(0, 0, 88, 72, 66, 14);
        flat(-140, 146, 62, 20, 67, 12);
        flat(159, 150, 62, 40, 66, 4);
        flat(158, -156, 68, 46, 67, 10);
        flat(-196, 0, 42, 44, 66, 10);
        flat(222, 0, 64, 46, 66, 10);
        terrace();
        ground();
        roadnet();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 7, f.z() - 7, f.x() + 7, f.z() + 7, CLEAR);
        for (int z = ISLE; z <= 360; z++) for (int x = -175; x <= 175; x++) if (top[i(x, z)] == 0) paint(x, z, Math.abs(x) == 175 || z == ISLE ? Pal.mix("yellow_concrete") : QUAY);
        crossings();
        port();
        beach();
        city();
        temple();
        plant();
        tea();
        airport();
        villages();
        island();
        riverside();
        corners();
        for (MapDef.Flag f : def.flags()) post(f);
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (Math.abs(b.z()) < 200) for (int k = 0; k < 10; k++) {   // 出撃地点の目隠し
            double a = k * Math.PI / 5; int x = b.x() + (int) Math.round(12 * Math.cos(a)), z = b.z() + (int) Math.round(12 * Math.sin(a));
            if (k % 3 == 2) prop(x, z, 3, 7, 0, p -> Props.container(p, 0, true)); else lowWall(x, z, 5, Math.abs(Math.cos(a)) > 0.7 ? 1 : 0);
        }
        dress();
        cover();
    }

    /** 人工島・岸壁・船の入る深み */
    private void ground() {
        for (int z = ISLE; z <= 360; z++) for (int x = -175; x <= 175; x++) hf[i(x, z)] = 66;
        for (int z = SHORE + 1; z <= 212; z++) for (int x = 104; x <= 220; x++) hf[i(x, z)] = Math.min(hf[i(x, z)], 54);
        for (int z = -33; z <= 39; z++) for (int x = -299; x <= -240; x++) if (basin(x, z)) hf[i(x, z)] = (float) land(x, z);
        for (int z = -38; z <= 38; z++) for (int x = 255; x <= 312; x++) hf[i(x, z)] = x <= 289 ? 66 : 54;
    }

    private void roadnet() {
        // 本拠地から外周の道へ。両岸とも同じ4本の橋で渡る
        for (int s = -1; s <= 1; s += 2) {
            for (int x : new int[]{-40, 0, 40}) rd(MAIN, 7, x, s * 267, x, s * 248);
            rd(MAIN, 7, -150, s * 248, -96, s * 248, 0, s * 248, 96, s * 248, 150, s * 248);
        }
        for (int x : BRIDGES) { rd(BRIDGE, 11, x, 248, x, 176); rd(MAIN, 9, x, -248, x, -205); }
        for (int x : new int[]{-36, 36}) { rd(MAIN, 7, x, 178, x, 118, x, 58); rd(STREET, 7, x, 60, x, -60); rd(MAIN, 7, x, -58, x, -118, x, -207); }
        for (int s = -1; s <= 1; s += 2) rd(MAIN, 7, s * 96, 178, s * 98, 163, s * 106, 118, s * 112, 60, s * 112, -60, s * 106, -118, s * 96, -165, s * 96, -207);
        // 市街の格子
        for (int z : new int[]{58, 24, -24, -58}) rd(STREET, 7, -112, z, 112, z);
        for (int x : new int[]{-72, 72}) rd(STREET, 7, x, 60, x, -60);
        rd(STREET, 7, 0, 60, 0, 12); rd(STREET, 7, 0, -12, 0, -60);
        rd(LANE, 5, 0, 58, 0, 120); rd(LANE, 5, 0, -58, 0, -120);
        // 東西の幹線と両岸を縦に結ぶ道
        rd(MAIN, 7, -205, 122, -140, 122, -36, 118, 36, 118, 140, 118, 205, 118);
        rd(MAIN, 7, -200, -112, -140, -106, -36, -118, 36, -118, 140, -108, 226, -108);
        rd(MAIN, 7, -205, 122, -216, 60, -214, 0, -216, -60, -200, -112, -212, -160, -185, -198, -96, -204);
        rd(MAIN, 7, 205, 118, 226, 60, 226, 0, 226, -60, 226, -108, 232, -160, 200, -207, 96, -204);
        rd(MAIN, 7, -96, -204, -36, -200, 36, -200, 96, -204);
        rd(MAIN, 7, -205, 122, -202, 163, -98, 163, -36, 160, 36, 160, 98, 163, 212, 163, 208, 118);
        for (int z : new int[]{24, -24}) { rd(MAIN, 7, -112, z, -214, z); rd(MAIN, 7, 112, z, 226, z); }
        rd(LANE, 7, -102, -140, -112, -162, -128, -176, -156, -174, -168, -150, -156, -128, -140, -106);
        rd(LANE, 7, 100, -165, 160, -165, 232, -165);
        // 歩兵の細い道
        for (int s = -1; s <= 1; s += 2) {
            rd(PATH, 3, s * 202, 163, s * 246, 158, s * 262, 110, s * 254, 60, s * 226, 48);
            rd(PATH, 3, s * 216, -48, s * 256, -66, s * 262, -130, s * 250, -190, s * 210, -208);
            for (int t = -1; t <= 1; t += 2) { rd(PATH, 3, s * 72, t * 58, s * 78, t * 92, s * 68, t * 118); rd(PATH, 3, s * 112, t * 60, s * 142, t * 74, s * 168, t * 60, s * 190, t * 24); rd(PATH, 3, s * 142, t * 74, s * 150, t * 114); }
            rd(PATH, 3, s * 68, -118, s * 62, -160, s * 66, -204); rd(PATH, 3, s * 68, 118, s * 62, 140, s * 66, 162);
            rd(PATH, 3, s * 185, -200, s * 215, -214, s * 250, -205);
        }
        rd(PATH, 3, 0, -118, 0, -200); rd(PATH, 3, 0, 118, 0, 176);
    }

    /** 海や川を歩いて渡る浅瀬。両端の高さ ya,yb から mid まで下がる。両側に互い違いの遮蔽 */
    private void shoal(int xa, int za, int xb, int zb, double w, double ya, double yb, double mid, short[] t) {
        double len = Math.hypot(xb - xa, zb - za), ux = (xb - xa) / len, uz = (zb - za) / len;
        int m = (int) w + 6;
        for (int z = Math.min(za, zb) - m; z <= Math.max(za, zb) + m; z++) for (int x = Math.min(xa, xb) - m; x <= Math.max(xa, xb) + m; x++) {
            double s = (x - xa) * ux + (z - za) * uz, d = Math.abs((x - xa) * uz - (z - za) * ux) + (t == SANDS ? 1.3 * noise(x / 6.0, z / 6.0, 81) : 0);
            if (s < 0 || s > len || d > w + 4 || (occ[i(x, z)] & (ROAD | BUILD)) != 0) continue;
            double v = Math.max(mid, Math.max(ya - s * 0.45, yb - (len - s) * 0.45)) - Math.max(0, d - w) * 1.3;
            int k = i(x, z);
            if (v > hf[k]) { hf[k] = (float) v; if (d <= w) paint(x, z, t); }
        }
        int c = 0;
        for (double s = 4; s < len - 2; s += 6, c++) {
            double q = (c % 2 * 2 - 1) * (w - 2);
            int x = (int) Math.round(xa + ux * s - uz * q), z = (int) Math.round(za + uz * s + ux * q), rot = Math.abs(uz) > 0.7 ? 0 : 1;
            switch (hash2(x, z) % 4) { case 0 -> wet(x, z, 3, 3, Props::hedgehog); case 1 -> { if (rot == 0) wet(x, z, 5, 3, p -> Props.teeth(p, 5)); else wet(x, z, 3, 3, Props::hedgehog); } case 2 -> wet(x, z, 5, 5, p -> rock(p, 5)); default -> wet(x, z, 3, 3, p -> rock(p, 3)); }
        }
    }

    private void crossings() {
        // 海峡: 橋の間に砂州、両隅の小島を伝う回り道
        for (int x : new int[]{-150, -66, 66}) shoal(x, ISLE, x + (x == -150 ? 6 : 0), 183, 5, 66, 62, 63, SANDS);
        shoal(0, ISLE, 0, 183, 6, 66, 62, 63, SANDS);
        shoal(190, ISLE, 190, SHORE, 4, 66, 66, 63, QUAY);
        for (int s = -1; s <= 1; s += 2) { shoal(s * 175, 250, s * 222, 247, 5, 66, 64, 63, SANDS); shoal(s * 238, 228, s * 236, 180, 5, 63, 63, 63, SANDS); }
        // 川: 橋の間の浅瀬
        for (int x : new int[]{-180, -66, 0, 66, 180}) shoal(x, -212, x, -248, 5, 63, 64, 63, SANDS);
        // 橋の上の遮蔽。片側に寄せて車両の幅を残す
        for (int x : BRIDGES) for (int z = 184, c = 0; z < 230; z += 9, c++) {
            int q = i(x, z), y = deck[q], ox = x + (c % 2 == 0 ? 4 : -4);
            if (y == 0) continue;
            int k = c; draw(ox - 1, y, z - 1, 3, 3, 0, 2, k % 3 == 2 ? p -> p.fill(0, 1, 0, 2, 2, 1, Props.HESCO) : Props::crates);
        }
        // 沖の防波堤
        for (int[] a : new int[][]{{-134, 214, -112, 217}, {-88, 210, -76, 213}, {-22, 212, -12, 215}, {14, 206, 24, 209}, {76, 212, 86, 215}}) for (int z = a[1]; z <= a[3]; z++) for (int x = a[0]; x <= a[2]; x++) { hf[i(x, z)] = 64; paint(x, z, QUAY); if ((x + z) % 3 == 0) wet(x, z, 1, 1, p -> p.fill(0, 1, 0, 0, 2, 0, Pal.of("light_gray_concrete"))); }
    }
    private static void rock(Pen p, int n) { double c = (n - 1) / 2.0; for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) { double q = Math.hypot(x - c, z - c); int t = (int) Math.round((c + 0.9 - q) * 1.3); for (int y = 0; y <= Math.min(3, t); y++) p.mix(x, y, z, STONE); } }
    private static final short[] STONE = Pal.mix("stone*3", "andesite*2", "mossy_cobblestone"), WALL = Pal.mix("cobblestone*3", "mossy_cobblestone*2", "stone_bricks");

    // ---- 家並み ----
    /** 種類 0=商店 1=民家 2=団地 3=倉庫や事務所 */
    private Consumer<Pen> home(int t, int w, int d, int f, int k, int dm) {
        House.Style s = switch (t) { case 0 -> Styles.shop(k); case 2 -> k % 2 == 0 ? Styles.PANEL : Styles.PANEL2; case 3 -> k % 3 == 0 ? Styles.BRICK : Styles.PLANT; default -> Styles.cottage(k % 3 == 0 ? "bricks" : k % 3 == 1 ? "white_terracotta" : "light_gray_terracotta", k % 2 == 0 ? "deepslate_tiles" : "spruce_planks"); };
        return p -> House.draw(p, w, d, f, s, dm);
    }
    private int homes;
    /** 東西の通り z の片側(s=1 南)に家を並べる。fill は建てる割合% */
    private void rowX(int t, int x1, int x2, int z, int s, int off, int fmin, int fr, int fill) {
        for (int x = x1; x < x2; x++) {
            int r = hash2(x, z * 3 + s), w = 9 + r % 5, f = fmin + r / 7 % fr, dm = r / 90 % 7 == 0 ? 2 : r / 90 % 7 < 3 ? 1 : 0;
            if (r / 1000 % 100 >= fill) { x += 6; continue; }
            if (site(null, x + w / 2, z + s * (off + 5), w, 11, s > 0 ? 0 : 2, 0, home(t, w, 11, f, homes, dm))) { homes++; x += w - 1 + (t == 0 ? r % 4 == 0 ? 3 : 0 : 3 + r % 4); }
        }
    }
    /** 南北の通り x の片側(s=1 東) */
    private void rowZ(int t, int z1, int z2, int x, int s, int off, int fmin, int fr, int fill) {
        for (int z = z1; z < z2; z++) {
            int r = hash2(x * 3 + s, z), w = 9 + r % 5, f = fmin + r / 7 % fr, dm = r / 90 % 7 == 0 ? 2 : r / 90 % 7 < 3 ? 1 : 0;
            if (r / 1000 % 100 >= fill) { z += 6; continue; }
            if (site(null, x + s * (off + 5), z + w / 2, w, 11, s > 0 ? 3 : 1, 0, home(t, w, 11, f, homes, dm))) { homes++; z += w - 1 + (t == 0 ? r % 4 == 0 ? 3 : 0 : 3 + r % 4); }
        }
    }
    private void hall(String name, int x, int z, int w, int d, int hh, int rot, String wall, String roof, boolean broken) {
        site(name, x, z, w, d, rot, 1, p -> House.hall(p, w, d, hh, Pal.mix(wall + "*4", "light_gray_concrete"), Pal.mix("light_gray_concrete"), Pal.mix(roof), broken, true));
    }

    // ---- 浜 ----
    private void beach() {
        // 防潮堤。所々に車両の通れる切れ目と階段
        for (int x = -232; x <= 84; x += 8) {
            int q = x;
            if (Math.abs(x + 4) < 9 || Math.abs(x + 70) < 5 || Math.abs(x - 62) < 5 || Math.abs(x + 148) < 5 || x == -192) continue;
            prop(x + 4, 174, 8, 3, 0, ROAD | BUILD | CLEAR, p -> { for (int k = 0; k < 8; k++) { p.fill(k, -3, 1, k, 2, 2, Pal.mix("light_gray_concrete*3", "smooth_stone")); p.fill(k, -4, 0, k, 0, 0, Pal.mix("andesite*2", "stone")); if (k % 4 != 1) p.set(k, 3, 2, Pal.of("smooth_stone_slab")); }
                if (Math.floorMod(q, 24) == 0) for (int k = 0; k < 2; k++) { p.set(3 + k, 2, 2, Pal.AIR); p.set(3 + k, 2, 1, Pal.AIR); p.set(3 + k, 2, 0, Pal.AIR); p.set(3 + k, 1, 0, Pal.of("stone_brick_stairs[facing=south]")); p.set(3 + k, 1, 3, Pal.of("stone_brick_stairs[facing=north]")); } });
        }
        site("砲台", -170, 148, 14, 12, 2, 1, p -> House.draw(p, 14, 12, 2, Styles.BUNKER, 1));
        site("海の家", -117, 143, 12, 10, 1, 1, p -> House.draw(p, 12, 10, 1, Styles.shop(2), 1)); site("監視塔", -152, 138, 5, 5, 2, 0, p -> Props.tower(p, 8, "jungle"));
        site("漁協", -128, 136, 16, 12, 0, 1, p -> House.draw(p, 16, 12, 2, Styles.shop(5), 1)); site("灯台", -222, 160, 9, 9, 1, 1, p -> { Works.control(p, 22); p.cyl(4, 4, 1.4, 27, 29, Pal.mix("sea_lantern"), false); for (int v = 4; v < 20; v += 6) p.ring(1, v, 1, 7, v + 2, 7, Pal.mix("red_concrete")); });
        site("海浜旅館", 16, 141, 22, 13, 2, 1, p -> House.draw(p, 22, 13, 4, Styles.PANEL2, 1)); site("水族館", -18, 141, 20, 14, 2, 1, p -> House.draw(p, 20, 14, 2, Styles.white(1), 1));
        for (int x : new int[]{-186, -160, -122, -82, -52, -20, 20, 52, 80}) site("海岸トーチカ", x, 171, 7, 7, 2, 0, Props::pillbox);
        trench(MUD, BANK, -166, 157, -158, 154, -152, 158); trench(MUD, BANK, -130, 158, -124, 154, -116, 157); trench(MUD, BANK, -62, 150, -54, 146, -46, 150); trench(MUD, BANK, 48, 146, 56, 150, 64, 146);
        rowX(1, -198, -40, 163, -1, 7, 1, 3, 90); rowX(1, -198, -40, 122, 1, 7, 1, 3, 90); rowX(1, -30, 90, 160, -1, 7, 2, 2, 55); rowX(0, -30, 92, 118, 1, 7, 1, 3, 70);
        // 波打ちぎわの障害物と乗り捨てた舟艇
        for (int x = -226; x < 90; x += 7) wet(x + hash2(x, 1) % 3, 186 + hash2(x, 2) % 6, 3, 3, Props::hedgehog);
        for (int x = -224; x < 90; x += 9) wet(x + hash2(x, 3) % 4, 181, 7, 3, p -> Props.teeth(p, 7));
        for (int[] a : new int[][]{{-206, 196}, {-172, 192}, {-128, 195}, {-112, 200}, {-78, 194}, {-50, 199}, {-20, 194}, {18, 197}, {52, 194}, {82, 198}}) wet(a[0], a[1], 5, 11, p -> Works.landing(p));
        for (int[] a : new int[][]{{-164, 184}, {-108, 183}, {-58, 184}, {24, 183}, {-198, 185}, {78, 183}}) wet(a[0], a[1], 5, 8, Props::tank);
        for (int k = 0; k < 90; k++) prop(rnd.nextInt(-232, 92), rnd.nextInt(167, 182), 1, 1, 0, Props::palm);
        for (int k = 0; k < 26; k++) crater(rnd.nextInt(-225, 90), rnd.nextInt(178, 185), 2, SANDS);
    }
    /** 浅い水の中にも置ける小物 */
    private void wet(int cx, int cz, int w, int d, java.util.function.Consumer<Pen> f) {
        if (!free(cx - w / 2, cz - d / 2, cx + w / 2, cz + d / 2, ROAD | BUILD | CLEAR | PROP)) return;
        mark(cx - w / 2, cz - d / 2, cx + w / 2, cz + d / 2, PROP);
        int y = Math.max(sea - 1, y(cx, cz));
        draw(cx - w / 2, y, cz - d / 2, w, d, 0, 5, f);
    }


    // ---- 埠頭 ----
    private void port() {
        for (int z = 110; z <= SHORE; z++) for (int x = 104; x <= 220; x++) if ((occ[i(x, z)] & ROAD) == 0 && Math.hypot(x - 140, z - 150) > 3.5) { hf[i(x, z)] = 66; paint(x, z, z >= SHORE - 1 || z == 170 ? Pal.mix("yellow_concrete") : QUAY); }
        piece(103, SHORE, 221, SHORE, c -> { for (int x = 104; x <= 220; x++) for (int v = 50; v <= 65; v++) c.set(x, v, SHORE, Pal.of(v > 63 ? x % 4 < 2 ? "yellow_concrete" : "black_concrete" : "smooth_stone")); });
        for (int x : new int[]{122, 146, 170}) { draw(x, 66, 172, 30, 11, 1, 6, Works::gantry); for (int z : new int[]{172, 185}) for (int q : new int[]{x, x + 10}) mark(q, z, q, z, BUILD); }
        // 貨物船。陸側に渡り板2本、沖側にも浮き桟橋がつき、船を通って上陸できる
        draw(118, 62, 194, 15, 62, 1, 0, Works::ship);
        for (int x = 118; x < 180; x++) for (int z = 194; z < 209; z++) walkAt(x, z, 67);
        for (int x : new int[]{142, 162}) piece(x, SHORE - 1, x + 2, 196, c -> { for (int z = SHORE; z <= 195; z++) for (int q = x; q < x + 3; q++) { int v = z > SHORE + 2 ? 67 : 66; c.set(q, v, z, Pal.of("spruce_planks")); for (int k = 1; k < 4; k++) c.set(q, v + k, z, Pal.AIR); } });
        shoal(152, ISLE, 152, 209, 2.4, 66, 67, 64, QUAY);
        piece(150, 206, 154, 209, c -> { for (int q = 151; q <= 153; q++) for (int z = 207; z <= 209; z++) { c.set(q, 67, z, Pal.of("spruce_planks")); for (int k = 1; k < 4; k++) c.set(q, 67 + k, z, Pal.AIR); } });
        for (int x = 152, z = 190; z <= 209; z++) for (int q = x - 1; q <= x + 1; q++) if (z > 208) walkAt(q, z, 67);
        // コンテナの山。間は歩ける幅、所々中を抜けられる
        for (int z : new int[]{127, 137, 147, 157, 176}) for (int x = 108; x < 218; x += 4) {
            int k = hash2(x, z + 9) % 12;
            if (x % 20 == 8 || k < 3) { x += 1; continue; }
            prop(x, z, 3, 7, 0, p -> { for (int v = 0; v <= Math.min(3, k / 3 - 1); v++) Props.container(p, v * 3, k % 3 == 0 && v == 0 || v == 1 && k % 2 == 0); });
        }
        hall("上屋", 196, 140, 16, 26, 8, 0, "light_blue_terracotta", "gray_concrete", true);
        site("港湾事務所", 170, 131, 18, 11, 0, 1, p -> House.draw(p, 18, 11, 3, Styles.PLANT, 1));
        hall("冷凍倉庫", 116, 132, 14, 18, 8, 1, "white_concrete", "light_gray_concrete", false);
        for (int[] a : new int[][]{{126, 158}, {182, 158}, {158, 146}}) prop(a[0], a[1], 3, 9, 0, p -> Props.truck(p, a[0] == 182));
        for (int x = 112; x < 216; x += 16) prop(x, 169, 1, 1, 0, Props::lamp);
        scatter(30, 104, 124, 218, 188, 3, 3, Props::crates); scatter(16, 104, 124, 218, 188, 7, 2, p -> Props.jersey(p, 7));
    }

    // ---- 市街 ----
    private void city() {
        for (int z = -72; z <= 72; z++) for (int x = -92; x <= 92; x++) if (top[i(x, z)] == 0) paint(x, z, PAVERS);
        for (int z = -9; z <= 9; z++) for (int x = -20; x <= 20; x++) if ((occ[i(x, z)] & ROAD) == 0 && Math.hypot(x, z) > 3.5) paint(x, z, Pal.mix("stone_bricks*3", "bricks*2", "smooth_stone"));
        site("百貨店", -92, 0, 20, 14, 1, 1, p -> House.draw(p, 20, 14, 6, Styles.shop(0), 1)); site("市庁舎", 92, 0, 20, 14, 3, 1, p -> House.draw(p, 20, 14, 5, Styles.STATION, 1));
        site("時計塔", -29, 0, 7, 7, 1, 0, Works::guard);
        // 通りに面した町家。階数をばらして屋根から屋根を狙えるようにする
        for (int z : new int[]{24, -24, 58, -58}) for (int s = -1; s <= 1; s += 2) rowX(0, -106, 106, z, s, 6, 2, 4, 93);
        for (int x : new int[]{-72, -36, 36, 72}) for (int s = -1; s <= 1; s += 2) rowZ(0, -54, 54, x, s, 6, 2, 4, 90);
        // 夜市の屋台・小物
        String[] col = {"red", "yellow", "lime", "orange", "light_blue"};
        for (int[] a : new int[][]{{-12, -7, 2}, {12, -7, 2}, {-12, 7, 0}, {12, 7, 0}, {-17, 0, 1}, {17, -1, 3}, {-54, 3, 1}, {54, -3, 3}, {-54, -5, 1}, {54, 5, 3}}) prop(a[0], a[1], 5, 4, a[2], p -> Props.stall(p, col[p.rnd(1, 1, 1, 5)]));
        for (int z : new int[]{58, 24, -24, -58}) for (int x = -106; x < 108; x += 9) if (Math.abs(Math.floorMod(x + 18, 36) - 18) > 5) { int q = x % 2 == 0 ? 1 : -1; over(x, z + q * 4, 1, 1, q > 0 ? 0 : 2, x % 3 == 0 ? Props::pole : Props::lamp); }
        for (int z : new int[]{58, 24, -24, -58}) for (int x = -100; x < 104; x += 23) over(x + hash2(x, z) % 7, z + (hash2(x, z) % 2 * 2 - 1) * 3, 3, 6, 1, p -> Props.car(p, p.rnd(1, 1, 1, 2) == 0));
        for (int x : new int[]{-72, -36, 0, 36, 72}) for (int z = -44; z < 54; z += 17) over(x + (hash2(x, z) % 2 * 2 - 1) * 3, z, 3, 6, 0, p -> Props.car(p, p.rnd(1, 1, 1, 2) == 0));
        scatter(260, -106, -72, 106, 72, 3, 3, Props::crates); scatter(90, -106, -72, 106, 72, 1, 1, p -> Props.round(p, "oak_log", "azalea_leaves", 3, 2.2));
        scatter(160, -106, -72, 106, 72, 2, 1, p -> { p.fill(0, 1, 0, 1, 1, 0, Pal.of("mud_bricks")); p.fill(0, 2, 0, 1, 2, 0, Pal.of("azalea_leaves")); });
        // 通りを渡す電線と提灯
        for (int z : new int[]{58, 24, -24, -58}) for (int x = -68; x < 70; x += 6) if (Math.abs(Math.floorMod(x + 18, 36) - 18) > 5) { int q = x; piece(x, z - 6, x, z + 6, c -> { for (int k = -5; k <= 5; k++) c.set(q, 73, z + k, Pal.of("iron_chain[axis=z]")); for (int k : new int[]{-3, 0, 3}) c.set(q, 72, z + k, Pal.of(k == 0 ? "ochre_froglight" : "red_wool")); }); }
    }
    /** 歩道の上にも置く */
    private void over(int cx, int cz, int w, int d, int rot, Consumer<Pen> f) { prop(cx, cz, w, d, rot, BUILD | CLEAR | PROP, f); }

    // ---- 漁港の寺町 ----
    private void temple() {
        for (int z = -30; z <= 36; z++) for (int x = -239; x <= -222; x++) if (top[i(x, z)] == 0) paint(x, z, x == -239 ? Pal.mix("smooth_stone") : QUAY);
        for (int z = -14; z <= 14; z++) for (int x = -206; x <= -166; x++) if (top[i(x, z)] == 0) paint(x, z, Math.abs(z) < 2 ? Pal.mix("smooth_stone") : Pal.mix("gravel*3", "andesite", "coarse_dirt"));
        site("本堂", -165, 0, 21, 15, 3, 1, p -> shrine(p, 21, 15)); site("鐘楼", -183, -13, 5, 5, 0, 0, p -> Props.tower(p, 6, "mangrove"));
        site("魚市場", -230, 17, 14, 22, 0, 0, p -> { House.hall(p, 14, 22, 7, Pal.mix("light_blue_terracotta*3", "white_concrete"), Pal.mix("smooth_stone"), Pal.mix("cyan_terracotta*3", "gray_concrete"), true, true); for (int x = 8; x < 12; x += 3) for (int z = 4; z < 18; z += 4) p.fill(x, 1, z, x, 1, z + 1, Pal.of("barrel[facing=up]")); });
        site("製氷所", -230, -16, 13, 16, 0, 0, p -> House.draw(p, 13, 16, 3, Styles.PLANT, 1));
        for (int[] a : new int[][]{{-178, 34, 2}, {-196, 34, 2}, {-178, -34, 0}, {-196, -34, 0}}) rowX(1, a[0] - 8, a[0] + 9, a[1] > 0 ? 24 : -24, a[1] > 0 ? 1 : -1, 6, 1, 3, 95);
        for (int z : new int[]{24, -24}) { rowX(1, -208, -118, z, 1, 6, 1, 3, 85); rowX(1, -208, -118, z, -1, 6, 1, 3, 85); }
        rowZ(1, -90, 110, -215, 1, 7, 1, 3, 70); rowZ(1, -90, -36, -215, -1, 7, 1, 2, 70); rowZ(1, 44, 110, -215, -1, 7, 1, 2, 70);
        // 突堤と漁船、外の防波堤
        for (int z : new int[]{-20, 2, 26}) for (int x = -262; x < -239; x++) for (int q = z - 1; q <= z + 1; q++) { hf[i(x, q)] = 65; paint(x, q, Pal.mix("spruce_planks*4", "dark_oak_planks")); }
        for (int z = -30; z <= 24; z++) for (int x = -292; x <= -287; x++) { hf[i(x, z)] = 65; paint(x, z, QUAY); if (x == -292) wet(x, z, 1, 1, p -> p.fill(0, 1, 0, 0, 1 + (p.rnd(1, 1, 1, 2)), 0, Pal.of("light_gray_concrete"))); }
        for (int[] a : new int[][]{{-256, -11, 0}, {-247, -9, 1}, {-258, 12, 2}, {-248, 14, 0}, {-272, 4, 1}, {-274, -16, 2}, {-252, 33, 0}}) draw(a[0] - 2, 62, a[1] - 5, 5, 11, 0, 1, p -> boat(p, a[2]));
        for (int z = -26; z < 36; z += 9) prop(-237, z, 3, 3, 0, z % 2 == 0 ? Props::crates : Props::barrels);
        scatter(40, -236, -40, -120, 40, 2, 1, p -> { p.fill(0, 1, 0, 1, 1, 0, Pal.of("mud_bricks")); p.fill(0, 2, 0, 1, 2, 0, Pal.of("azalea_leaves")); });
        for (int[] a : new int[][]{{-204, -12}, {-204, 12}, {-180, 12}, {-178, -4}, {-178, 5}, {-196, -14}}) prop(a[0], a[1], 1, 1, 0, p -> Props.round(p, "cherry_log", "cherry_leaves", 4, 3));
        for (int z : new int[]{-5, 5}) for (int x = -202; x < -178; x += 6) prop(x, z, 1, 1, 0, p -> { p.fill(0, 1, 0, 0, 2, 0, Pal.of("andesite_wall")); p.set(0, 3, 0, Pal.of("smooth_stone")); });
    }
    /** 寺の本堂。床は1段高く、四方の口から入れる。二重の反り屋根 */
    private static void shrine(Pen p, int w, int d) {
        short[] tile = Pal.mix("deepslate_tiles*4", "polished_deepslate"), red = Pal.mix("red_terracotta*3", "red_concrete");
        p.fill(0, 0, 0, w - 1, 1, d - 1, Pal.mix("smooth_stone*3", "stone_bricks")); p.air(0, 2, 0, w - 1, 16, d - 1);
        for (int k = -2; k <= 2; k++) { p.set(w / 2 + k, 1, -1, Pal.of("stone_brick_stairs[facing=south]")); p.set(w / 2 + k, 1, d, Pal.of("stone_brick_stairs[facing=north]")); }
        p.ring(3, 2, 3, w - 4, 6, d - 4, Pal.mix("white_terracotta*4", "spruce_planks"));
        for (int x = 0; x < w; x += 4) for (int z : new int[]{0, d - 1}) p.fill(x, 2, z, x, 6, z, red);
        for (int z = 3; z < d - 1; z += 4) for (int x : new int[]{0, w - 1}) p.fill(x, 2, z, x, 6, z, red);
        for (int z : new int[]{3, d - 4}) { p.air(w / 2 - 2, 2, z, w / 2 + 2, 4, z); for (int x : new int[]{5, w - 6}) p.air(x, 3, z, x + 1, 4, z); }
        for (int x : new int[]{3, w - 4}) p.air(x, 2, d / 2 - 1, x, 4, d / 2 + 1);
        for (int k = 0; k < 9; k++) { int a = k < 3 ? k - 2 : k - 1, y = k < 3 ? 7 + k : 8 + k; if (a * 2 >= d - 1) break; p.ring(a, y, a, w - 1 - a, y, d - 1 - a, tile); p.ring(a + 1, y, a + 1, w - 2 - a, y, d - 2 - a, tile); if (k == 2) p.ring(2, 10, 2, w - 3, 10, d - 3, red); }
        for (int x : new int[]{-2, w + 1}) for (int z : new int[]{-2, d + 1}) p.set(x, 8, z, Pal.of("deepslate_tiles"));
        p.fill(w / 2 - 3, 2, d / 2, w / 2 + 3, 2, d / 2, Pal.of("polished_andesite")); p.fill(w / 2, 3, d / 2, w / 2, 5, d / 2, Pal.of("gold_block")); p.set(5, 6, 5, House.LAMP); p.set(w - 6, 6, d - 6, House.LAMP);
    }
    private static void boat(Pen p, int k) {
        short hull = Pal.of(k == 0 ? "blue_concrete" : k == 1 ? "white_concrete" : "green_terracotta");
        for (int z = 0; z < 11; z++) for (int x = z < 2 ? 2 - z : 0; x < (z < 2 ? 3 + z : 5); x++) { p.set(x, -1, z, hull); boolean e = x == 0 || x == 4 || z == 0 || z == 10 || z < 2 && (x == 2 - z || x == 2 + z); p.set(x, 0, z, Pal.of("spruce_planks")); if (e) p.set(x, 1, z, hull); }
        p.fill(1, 1, 6, 3, 3, 8, Pal.of("white_concrete")); p.fill(1, 2, 6, 3, 2, 6, Pal.of("light_blue_stained_glass")); p.fill(2, 4, 7, 2, 7, 7, Pal.of("spruce_fence"));
    }

    // ---- 発電所 ----
    private void plant() {
        for (int z = -44; z <= 44; z++) for (int x = 160; x <= 289; x++) if (top[i(x, z)] == 0) paint(x, z, x == 289 ? Pal.mix("yellow_concrete") : z % 11 == 0 ? Pal.mix("smooth_stone") : QUAY);
        piece(289, -38, 290, 38, c -> { for (int z = -38; z <= 38; z++) for (int v = 50; v <= 65; v++) c.set(289, v, z, Pal.of(v > 63 ? z % 4 == 0 ? "yellow_concrete" : "black_concrete" : "smooth_stone")); });
        draw(293, 62, -31, 15, 62, 0, 0, Works::ship);          // 石炭船
        for (int z = -29; z < 31; z++) for (int x = 293; x < 308; x++) walkAt(x, z, 67);
        for (int z : new int[]{-8, 8}) piece(288, z, 295, z + 2, c -> { for (int x = 289; x <= 294; x++) for (int q = z; q < z + 3; q++) { int v = x > 291 ? 67 : 66; c.set(x, v, q, Pal.of("spruce_planks")); for (int k = 1; k < 4; k++) c.set(x, v + k, q, Pal.AIR); } });
        site("発電機棟", 206, 1, 22, 32, 0, 0, p -> { House.hall(p, 22, 32, 11, Pal.mix("light_gray_concrete*4", "light_blue_terracotta"), Pal.mix("bricks"), Pal.mix("cyan_terracotta"), true, true); for (int z = 5; z < 24; z += 9) { p.fill(10, 1, z, 17, 2, z + 4, Pal.of("light_blue_concrete")); p.fill(11, 3, z + 1, 16, 3, z + 3, Pal.of("light_gray_concrete")); } });
        site("ボイラー", 246, -13, 15, 15, 3, 1, Works::furnace); site("ボイラー", 246, 11, 15, 15, 3, 1, Works::furnace);
        site("煙突", 265, -14, 9, 9, 0, 1, p -> Props.chimney(p, 46, 3.6)); site("煙突", 265, 12, 9, 9, 0, 1, p -> Props.chimney(p, 46, 3.6));
        site("冷却塔", 205, 49, 23, 23, 0, 1, Strait::cooling); site("冷却塔", 205, -49, 23, 23, 0, 1, Strait::cooling); site("冷却塔", 250, 48, 23, 23, 0, 1, Strait::cooling);
        site("開閉所", 126, 0, 18, 12, 3, 1, p -> House.draw(p, 18, 12, 2, Styles.PLANT, 1)); site("制御棟", 170, -8, 16, 11, 1, 1, p -> House.draw(p, 16, 11, 3, Styles.PLANT, 1)); site("変電所", 144, 38, 12, 11, 0, 1, p -> House.draw(p, 12, 11, 2, Styles.PLANT, 1));
        for (int[] a : new int[][]{{246, -42}, {262, -42}, {278, -42}}) site("燃料槽", a[0], a[1], 13, 13, 2, 1, p -> Props.oilTank(p, 6, 9, "white", a[0] == 262));
        for (int z : new int[]{-26, 0, 26}) prop(279, z, 13, 13, 0, Strait::coal); prop(262, 0, 9, 9, 0, Strait::coal2);
        for (int[] a : new int[][]{{146, 8}, {146, -8}, {132, 8}, {132, -8}}) { site("鉄塔", a[0], a[1], 5, 5, 0, 1, p -> Props.pylon(p, 22)); prop(a[0] + 6, a[1], 4, 5, 0, p -> { p.fill(0, 1, 0, 3, 3, 4, Pal.of("light_gray_concrete")); for (int z = 0; z < 5; z += 2) p.fill(1, 4, z, 1, 5, z, Pal.of("brown_terracotta")); }); }
        pipe(236, -32, 24, 0); pipe(236, 28, 24, 0); pipe(256, -8, 16, 1); pipe(184, 13, 10, 0);
        rowZ(3, 46, 104, 226, 1, 7, 1, 3, 70); rowZ(3, 46, 104, 226, -1, 7, 1, 3, 70); rowZ(3, -100, -46, 226, 1, 7, 1, 3, 70); rowZ(3, -100, -46, 226, -1, 7, 1, 3, 70);
        for (int z : new int[]{24, -24}) for (int s = -1; s <= 1; s += 2) rowX(3, 118, 220, z, s, 6, 1, 3, 75);
        scatter(26, 158, -44, 288, 44, 3, 3, Props::barrels); scatter(26, 158, -44, 288, 44, 7, 2, p -> Props.jersey(p, 7)); scatter(14, 158, -44, 288, 44, 3, 7, p -> Props.container(p, 0, p.rnd(1, 1, 1, 2) == 0)); scatter(10, 158, -44, 288, 44, 3, 9, p -> Props.truck(p, true));
    }
    private void pipe(int x, int z, int n, int rot) { int ww = rot == 0 ? n : 4, dd = rot == 0 ? 4 : n; if (!free(x, z, x + ww - 1, z + dd - 1, ROAD | BUILD | CLEAR)) return; mark(x, z, x + ww - 1, z + dd - 1, PROP); draw(x, 66, z, n, 4, rot, 2, p -> Works.pipes(p, n)); }
    /** 冷却塔。根元の四方が開き、中に入れる */
    private static void cooling(Pen p) {
        short[] w = Pal.mix("light_gray_concrete*4", "white_concrete*2", "smooth_stone");
        p.cyl(11, 11, 10, 0, 0, Pal.mix("smooth_stone*3", "andesite"), false);
        for (int y = 1; y <= 26; y++) { double t = (y - 18) / 17.0; p.cyl(11, 11, 7.6 + 3 * t * t, y, y, y > 24 ? Pal.mix("red_concrete") : w, true); }
        p.air(10, 1, 0, 12, 4, 22); p.air(0, 1, 10, 22, 4, 12);
        for (int[] a : new int[][]{{6, 6}, {15, 6}, {6, 15}, {15, 15}}) p.fill(a[0], 1, a[1], a[0] + 1, 2, a[1] + 1, Pal.of("smooth_stone"));
        p.fill(9, 1, 11, 13, 1, 11, Pal.of("smooth_stone"));
    }
    private static void coal(Pen p) { heap(p, 13); }
    private static void coal2(Pen p) { heap(p, 9); }
    private static void heap(Pen p, int n) { double c = (n - 1) / 2.0; for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) { int t = (int) Math.round(c + 0.4 - Math.hypot(x - c, z - c)); p.fill(x, 1, z, x, Math.min(5, t), z, Pal.mix("coal_block*4", "black_concrete", "deepslate_tiles")); } }

    // ---- 茶畑 ----
    private static double hill(int x, int z) { return bump(x, z, -148, -154, 92, 80); }
    private void terrace() {
        for (int z = -240; z < -70; z++) for (int x = -244; x < -52; x++) { int k = i(x, z); if (hill(x, z) > 0.05) hf[k] = (float) (hf[k] + 0.2 * Math.sin((hf[k] - 0.25) * 2 * Math.PI) / 2); }
    }
    private void tea() {
        hall("製茶場", -166, -160, 14, 20, 7, 1, "spruce_planks", "dark_oak_planks", true);
        site("茶屋", -146, -130, 13, 11, 2, 1, home(1, 13, 11, 2, 1, 1)); site("茶屋", -124, -140, 13, 11, 3, 1, home(1, 13, 11, 2, 4, 0)); site("展望楼", -140, -164, 7, 7, 2, 1, Works::guard); site("電探", -120, -158, 7, 7, 1, 1, Works::radar);
        for (int[] a : new int[][]{{-186, -138, 1, 2}, {-184, -176, 1, 1}, {-112, -184, 0, 2}, {-150, -190, 0, 2}, {-190, -118, 1, 1}, {-112, -122, 0, 2}, {-172, -122, 2, 1}, {-86, -150, 1, 2}}) site("農家", a[0], a[1], 13, 11, a[2], 1, home(1, 13, 11, a[3], a[0] + 200, a[0] % 3 == 0 ? 1 : 0));
        for (int[] a : new int[][]{{-196, -156, 3}, {-150, -112, 2}, {-104, -146, 1}, {-134, -186, 0}, {-172, -186, 0}}) site("トーチカ", a[0], a[1], 7, 7, a[2], 0, Props::pillbox);
        trench(MUD, BANK, -122, -146, -118, -138, -124, -130); trench(MUD, BANK, -158, -142, -152, -138, -146, -141); trench(MUD, BANK, -154, -160, -148, -166, -150, -172); trench(MUD, BANK, -196, -142, -200, -150, -196, -166); trench(MUD, BANK, -180, -112, -168, -108, -160, -114);
        prop(-131, -152, 7, 2, 1, p -> Props.bags(p, 7)); prop(-150, -152, 5, 5, 3, Props::nest); prop(-134, -140, 7, 2, 2, p -> Props.bags(p, 7)); prop(-152, -146, 3, 3, 0, Props::crates); prop(-128, -166, 3, 9, 0, p -> Props.truck(p, true));
        for (int x = -188; x < -100; x += 21) for (int z = -196; z < -112; z += 17) { int q = x + hash2(x, z) % 8, r = z + hash2(z, x) % 6; if (hash2(x, z) % 3 == 0) prop(q, r, 3, 3, 0, Props::hay); else for (int k = 0; k < 2; k++) lowWall(q + k * 6, r, 6, 0); }
        short leaf = Pal.of("azalea_leaves"), fl = Pal.of("flowering_azalea_leaves"), soil = Pal.of("coarse_dirt");
        for (int z = -240; z < -70; z++) for (int x = -244; x < -52; x++) {
            int k = i(x, z);
            if (hill(x, z) < 0.1 || (occ[k] & 0xff & (ROAD | BUILD | CLEAR | PROP)) != 0 || nearFlag(x, z, 9) || slope(x, z) > 1 || y(x, z) < 66) continue;
            double a = Math.hypot((x + 148) / 1.15, z + 154); int row = (int) Math.floor(a);       // 等高線に沿った畝
            boolean gap = (int) (Math.toDegrees(Math.atan2(z + 154, x + 148)) + 180) % 30 < 4;
            if (gap || row % 4 == 3) { if (gap) paint(x, z, Pal.mix("grass_block*2", "coarse_dirt")); continue; }
            if (row % 4 < 2) { top[k] = soil; sub[k] = Pal.of("dirt"); deco[k] = hash2(x, z) % 12 == 0 ? fl : leaf; occ[k] |= FIELD; }
        }
    }

    // ---- 空港 ----
    private void airport() {
        for (int z = -200; z <= -114; z++) for (int x = 104; x <= 224; x++) if (top[i(x, z)] == 0) paint(x, z, z == -178 || x == 184 ? Pal.mix("yellow_concrete") : QUAY);
        site("ターミナル", 152, -127, 46, 14, 0, 1, p -> terminal(p, 46, 14));
        site("管制塔", 188, -140, 9, 9, 3, 1, p -> Works.control(p, 24));
        for (int x : new int[]{116, 145}) site("格納庫", x, -185, 26, 24, 2, 1, p -> { House.hall(p, 26, 24, 10, Pal.mix("light_gray_concrete*4", "white_concrete"), Pal.mix("blue_concrete"), Pal.mix("light_gray_terracotta*3", "gray_concrete"), true, true); p.air(5, 1, 0, 20, 8, 0); });
        hall("貨物庫", 210, -132, 16, 22, 8, 0, "light_gray_concrete", "gray_concrete", false);
        hall("整備場", 202, -184, 16, 22, 8, 2, "light_blue_terracotta", "gray_concrete", true);
        int y = 67;
        draw(159, y, -205, 31, 34, 0, 3, p -> Works.plane(p, "cyan")); mark(171, -205, 178, -172, BUILD); mark(159, -193, 189, -183, PROP);
        for (int[] a : new int[][]{{128, -156}, {158, -158}, {172, -152}, {200, -156}}) prop(a[0], a[1], 3, 9, 1, p -> Props.truck(p, a[0] == 158));
        for (int[] a : new int[][]{{114, -150, 0}, {114, -140, 1}, {166, -144, 1}, {176, -160, 0}, {204, -170, 1}, {132, -170, 0}}) prop(a[0], a[1], 3, 7, a[2], p -> Props.container(p, 0, a[2] == 0));
        for (int x = 108; x < 222; x += 14) prop(x, -159, 1, 1, 0, Props::lamp);
        scatter(24, 104, -200, 224, -114, 7, 2, p -> Props.jersey(p, 7)); scatter(20, 104, -200, 224, -114, 3, 3, Props::crates); scatter(8, 104, -200, 224, -114, 5, 5, Props::nest); scatter(10, 104, -200, 224, -114, 3, 7, p -> Props.container(p, 0, true));
    }
    /** ガラス張りの旅客ターミナル。2階の通路が吹き抜けを見下ろす */
    private static void terminal(Pen p, int w, int d) {
        short g = Pal.of("light_blue_stained_glass"), f = Pal.of("white_concrete"), fl = Pal.of("polished_andesite"), st = Pal.of("smooth_stone");
        p.fill(0, 0, 0, w - 1, 0, d - 1, Pal.mix("smooth_quartz*4", "polished_andesite")); p.air(0, 1, 0, w - 1, 10, d - 1);
        for (int x = 0; x < w; x++) for (int z : new int[]{0, d - 1}) for (int y = 1; y <= 9; y++) p.set(x, y, z, x % 6 == 0 || y == 5 || y == 9 ? f : p.rnd(x, y, z, 100) < 40 ? Pal.AIR : g);
        for (int z = 0; z < d; z++) for (int x : new int[]{0, w - 1}) for (int y = 1; y <= 9; y++) p.set(x, y, z, z % 6 == 0 || y == 5 || y == 9 ? f : g);
        for (int x = -1; x <= w; x++) for (int z = -2; z <= d; z++) if (Plan.noise(p.wx(x, z) / 6.0, p.wz(x, z) / 6.0, 3) < 0.5) p.set(x, 10 + (z > 2 && z < d - 3 ? 1 : 0), z, x % 6 == 0 ? f : Pal.of("light_gray_concrete"));
        p.fill(1, 5, d - 6, w - 2, 5, d - 2, fl); for (int x = 1; x < w - 1; x++) if (Math.abs(x - w / 2) > 1) p.set(x, 6, d - 6, Pal.of("white_stained_glass_pane"));
        for (int k = 0; k < 5; k++) for (int x = w / 2 - 1; x <= w / 2 + 1; x++) { p.fill(x, 1, 4 + k - 1, x, k, 4 + k - 1, st); p.set(x, 1 + k, 4 + k - 1, Pal.of("quartz_stairs[facing=south]")); }
        for (int x = 4; x < w - 4; x += 8) if (Math.abs(x - w / 2) > 4) { p.fill(x, 1, 5, x + 3, 1, 5, Pal.of("blue_concrete")); p.fill(x, 1, 10, x + 3, 1, 10, Pal.of("quartz_stairs[facing=north]")); p.fill(x, 6, d - 3, x + 2, 6, d - 3, Pal.of("quartz_stairs[facing=north]")); }
        for (int x = 3; x < w - 1; x += 6) { p.set(x, 9, 4, House.LAMP); p.set(x, 9, d - 4, House.LAMP); p.set(x, 4, d - 4, House.LAMP); if (x % 12 == 3) p.fill(x, 6, 1, x + 3, 7, 1, Pal.of("black_concrete")); }
        for (int x : new int[]{6, w / 2 - 1, w - 9}) { p.air(x, 1, 0, x + 2, 3, 0); p.air(x, 1, d - 1, x + 2, 3, d - 1); } p.air(0, 1, 6, 0, 3, 7); p.air(w - 1, 1, 6, w - 1, 3, 7);
        for (int k = 0; k < 5; k++) { p.set(w - 3 - k, 6 + k, d - 2, Pal.of("quartz_stairs[facing=west]")); p.air(w - 3 - k, 9, d - 2, w - 3 - k, 13, d - 2); if (k < 4) p.set(w - 3 - k, 6 + k, d - 2, Pal.of("quartz_stairs[facing=west]")); }
        p.set(w - 7, 10, d - 2, Pal.of("quartz_stairs[facing=west]"));
        p.carve(w - 8, 9, 2, 5, 1); House.pile(p, w - 8, 2, 5, w, d);
    }


    // ---- 旗の間の集落と陣地 ----
    private void villages() {
        // 市街の北と南: 出撃地点を囲む下町
        for (int t = -1; t <= 1; t += 2) {
            rowX(0, -104, 104, t * 118, -t, 7, 1, 3, 65); rowX(0, -104, 104, t * 118, t, 7, 1, 3, 55);
            for (int x : new int[]{-36, 36}) for (int s = -1; s <= 1; s += 2) rowZ(0, Math.min(t * 72, t * 112), Math.max(t * 72, t * 112), x, s, 7, 2, 3, 60);
            for (int s = -1; s <= 1; s += 2) { rowZ(1, Math.min(t * 62, t * 112), Math.max(t * 62, t * 112), s * 110, -s, 9, 1, 3, 60); rowZ(s < 0 ? 1 : 2, Math.min(t * 34, t * 112), Math.max(t * 34, t * 112), s * 110, s, 9, 1, s < 0 ? 2 : 4, 60); }
        }
        // 西は田畑の村、東は倉庫街と団地
        for (int[] a : new int[][]{{-152, 92, 1}, {-176, 84, 3}, {-134, 90, 3}, {-150, -86, 1}, {-176, -78, 3}, {-134, -84, 3}, {-168, 104, 0}, {-172, -94, 2}}) site("農家", a[0], a[1], 13, 11, a[2], 1, home(1, 13, 11, 1 + a[2] % 2, a[0] + 200, a[2] == 3 ? 1 : 0));
        hall("倉庫", 163, 98, 16, 24, 8, 0, "light_blue_terracotta", "gray_concrete", true); hall("倉庫", 182, 94, 14, 22, 8, 0, "white_terracotta", "cyan_terracotta", false); hall("工場", 146, 62, 14, 22, 8, 1, "light_gray_concrete", "bricks", true);
        for (int[] a : new int[][]{{172, -90, 2}, {200, -88, 0}, {144, -62, 0}, {204, -66, 0}}) site("団地", a[0], a[1], 24, 12, a[2], 1, p -> House.draw(p, 24, 12, 5, Styles.PANEL, 1));
        site("給水塔", 190, 74, 8, 8, 0, 1, Props::waterTower); site("給水塔", -96, 78, 8, 8, 0, 1, Props::waterTower); site("給水塔", 122, -76, 8, 8, 0, 1, Props::waterTower);
        // 丘と空港の間: 検問と兵舎、赤軍側の出口の町
        site("兵舎", -14, -148, 20, 11, 1, 1, p -> House.draw(p, 20, 11, 2, Styles.BUNKER, 1)); site("兵舎", 14, -148, 20, 11, 3, 1, p -> House.draw(p, 20, 11, 2, Styles.BUNKER, 0)); site("検査場", -16, -176, 14, 12, 1, 1, p -> House.draw(p, 14, 12, 2, Styles.PLANT, 1)); site("詰所", 16, -176, 13, 11, 3, 1, p -> House.draw(p, 13, 11, 2, Styles.shop(5), 1));
        for (int x : new int[]{-36, 36}) for (int s = -1; s <= 1; s += 2) rowZ(1, -194, -126, x, s, 7, 1, 3, 65);
        for (int s = -1; s <= 1; s += 2) rowZ(1, -196, -126, s * 97, -s, 8, 1, 3, 65);
        trench(MUD, BANK, -84, -138, -76, -146, -78, -160); trench(MUD, BANK, 84, -138, 76, -146, 78, -160); trench(MUD, BANK, -88, 134, -78, 142, -84, 152);
        // 田畑を石垣で区切る
        for (int[] a : new int[][]{{-204, 72, -124, 114, 4}, {-206, -104, -124, -44, 0}, {-284, 60, -226, 156, 4}, {-284, -204, -226, -70, 2}, {238, -204, 280, -60, 0}, {-206, 40, -124, 70, 2}}) parcels(a[0], a[1], a[2], a[3], a[4]);
        // 東岸の太陽光発電
        for (int z = 68; z < 176; z += 7) for (int x = 240; x < 280; x += 9) prop(x, z, 7, 3, 0, p -> { p.fill(0, 1, 2, 6, 2, 2, Pal.of("light_gray_concrete")); p.fill(0, 2, 0, 6, 2, 1, Pal.of("blue_stained_glass")); p.fill(0, 1, 0, 0, 1, 0, Pal.of("iron_bars")); p.fill(6, 1, 0, 6, 1, 0, Pal.of("iron_bars")); });
    }
    private void lowWall(int x, int z, int n, int rot) { prop(x, z, n, 1, rot, p -> { for (int k = 0; k < n; k++) for (int y = 0; y <= (p.rnd(k, 1, 1, 5) == 0 ? 1 : 2); y++) p.mix(k, y, 0, WALL); }); }
    private void parcels(int x1, int z1, int x2, int z2, int kind) {
        for (int z = z1; z <= z2; z += 14) for (int x = x1; x <= x2; x += 8) if (hash2(x, z) % 5 > 0) lowWall(x, z, 7, 0);
        for (int x = x1; x <= x2; x += 20) for (int z = z1 + 5; z <= z2; z += 8) if (hash2(x, z) % 4 > 0) lowWall(x, z, 7, 1);
        int c = 0;
        for (int z = z1 + 1; z < z2; z += 14) for (int x = x1 + 1; x < x2; x += 20) field(x, z, Math.min(x2, x + 18), Math.min(z2, z + 12), (kind + c++ % 3) % 5);
    }

    // ---- 人工島の外縁 ----
    private void island() {
        for (int s = -1; s <= 1; s += 2) {
            hall("資材庫", s * 118, 268, 16, 24, 8, 2, "light_gray_concrete", "blue_concrete", false); hall("資材庫", s * 142, 268, 16, 24, 8, 2, "light_blue_terracotta", "gray_concrete", false);
            site("哨所", s * 164, 240, 7, 7, 0, 1, Works::guard); site("油槽", s * 160, 272, 13, 13, 0, 1, p -> Props.oilTank(p, 6, 8, "white", false)); site("油槽", s * 160, 292, 13, 13, 0, 1, p -> Props.oilTank(p, 6, 8, "white", false));
            hall("船渠", s * 124, 300, 22, 26, 9, 2, "white_concrete", "blue_concrete", false);
            for (int x = 100; x < 172; x += 9) prop(s * x, 236, 3, 7, x % 2, p -> Props.container(p, 0, p.rnd(1, 1, 1, 2) == 0));
            for (int z = 254; z < 330; z += 10) prop(s * 171, z, 6, 2, 1, p -> Props.hesco(p, 6, 2));
        }
        for (int x = -88; x < 92; x += 11) { prop(x, 235, 6, 2, 0, p -> Props.hesco(p, 6, 2)); prop(x + 5, 257, 7, 2, 0, p -> Props.jersey(p, 7)); }
        for (int x : new int[]{-52, -18, 18, 52}) prop(x, 240, 5, 5, 0, Props::nest);
        scatter(24, -170, 234, 170, 262, 3, 3, Props::crates); scatter(10, -170, 234, 170, 262, 3, 9, p -> Props.truck(p, false));
    }

    // ---- 川ぞい ----
    private void riverside() {
        for (int s = -1; s <= 1; s += 2) {
            hall("赤軍の車庫", s * 120, -268, 16, 24, 8, 0, "light_gray_concrete", "red_concrete", false); hall("赤軍の車庫", s * 144, -268, 16, 24, 8, 0, "terracotta", "gray_concrete", false);
            site("哨所", s * 164, -250, 7, 7, 2, 1, Works::guard); hall("修理場", s * 124, -300, 22, 26, 9, 0, "white_terracotta", "red_concrete", false);
            for (int z = 266; z < 330; z += 10) prop(s * 158, -z, 6, 2, 1, p -> Props.hesco(p, 6, 2));
            for (int x = 14; x < 160; x += 12) { prop(s * x, -243, 6, 2, 0, p -> Props.hesco(p, 6, 2)); prop(s * x + 5, -210, 6, 2, 0, p -> Props.bags(p, 6)); }
        }
        for (int x : new int[]{-126, -52, 52, 126}) { site("川のトーチカ", x, -212, 7, 7, 0, 0, Props::pillbox); prop(x, -241, 5, 5, 2, Props::nest); }
        scatter(24, -170, -262, 170, -236, 3, 3, Props::crates); scatter(10, -170, -262, 170, -236, 3, 9, p -> Props.truck(p, false));
    }

    // ---- 四隅の回り込み ----
    private void corners() {
        // 南の両隅: 小島の旧砲台と灯標
        site("旧砲台", -240, 250, 14, 12, 0, 1, p -> House.draw(p, 14, 12, 1, Styles.BUNKER, 1)); site("灯標", -250, 238, 5, 5, 0, 0, p -> Props.tower(p, 8, "jungle"));
        site("測候所", 240, 250, 12, 11, 0, 1, p -> House.draw(p, 12, 11, 2, Styles.PLANT, 1)); site("灯標", 250, 238, 5, 5, 0, 0, p -> Props.tower(p, 8, "jungle"));
        // 北の両隅: 丘の祠と電探
        site("山の祠", -250, -246, 13, 11, 1, 1, home(1, 13, 11, 1, 1, 0)); site("電探", 250, -246, 7, 7, 3, 1, Works::radar); site("通信所", 236, -240, 13, 11, 3, 1, p -> House.draw(p, 13, 11, 2, Styles.PLANT, 1)); site("山小屋", -232, -236, 12, 10, 1, 1, home(1, 12, 10, 1, 4, 1));
        for (int s = -1; s <= 1; s += 2) { trench(MUD, BANK, s * 246, 252, s * 236, 258, s * 226, 254); trench(MUD, BANK, s * 214, -246, s * 206, -254, s * 210, -266); trench(MUD, BANK, s * 240, -96, s * 248, -104, s * 244, -116); }
        site("海辺の家", -262, 140, 13, 11, 1, 1, home(1, 13, 11, 2, 3, 1)); site("海辺の家", -270, 84, 13, 11, 1, 1, home(1, 13, 11, 1, 2, 0)); site("松林の家", -270, -92, 13, 11, 1, 1, home(1, 13, 11, 2, 5, 1)); site("松林の家", -268, -160, 13, 11, 1, 1, home(1, 13, 11, 1, 6, 0));
        site("管理棟", 268, 150, 13, 11, 3, 1, p -> House.draw(p, 13, 11, 2, Styles.PLANT, 1)); site("海辺の家", 268, 62, 13, 11, 3, 1, home(1, 13, 11, 1, 3, 1)); site("海辺の家", 270, -92, 13, 11, 3, 1, home(1, 13, 11, 2, 7, 1)); site("無線局", 268, -160, 13, 11, 3, 1, home(3, 13, 11, 2, 1, 0));
    }

    /** 旗の周りの陣地 */
    private void post(MapDef.Flag f) {
        int a = BUILD | PROP | ROAD, x = f.x(), z = f.z();
        prop(x, z - 7, 7, 2, 0, a, p -> Props.bags(p, 7)); prop(x, z + 7, 7, 2, 2, a, p -> Props.bags(p, 7)); prop(x + 8, z, 7, 2, 1, a, p -> Props.jersey(p, 7)); prop(x - 8, z, 7, 2, 3, a, p -> Props.jersey(p, 7));
        prop(x + 9, z - 9, 5, 5, 0, a, Props::nest); prop(x - 9, z + 9, 5, 5, 2, a, Props::nest); prop(x + 8, z + 8, 3, 3, 0, a, Props::crates); prop(x - 8, z - 8, 3, 3, 0, a, Props::crates);
    }

    private void dress() {
        for (int[] q : roads) {
            along(20, 6, false, (x, z, o) -> { if (Math.abs(x) > 92 || Math.abs(z) > 72) prop(x, z, 1, 1, o, Props::pole); }, q);
            along(15, 8, true, (x, z, o) -> { switch (rnd.nextInt(6)) { case 0 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 1 -> prop(x, z, 3, 9, o + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, o + 1 & 3, p -> Props.bags(p, 6)); case 3 -> prop(x, z, 7, 2, o + 1 & 3, p -> Props.jersey(p, 7)); case 4 -> prop(x, z, 5, 5, o, Props::nest); default -> prop(x, z, 3, 6, o + 1 & 3, p -> Props.car(p, true)); } }, q);
        }
        for (int k = 0; k < 130; k++) crater(rnd.nextInt(-280, 280), rnd.nextInt(-220, 165), rnd.nextInt(2, 4), MUD);
        for (int k = 0; k < 6500; k++) {
            int x = rnd.nextInt(-420, 420), z = rnd.nextInt(-470, 270);
            if (noise(x / 26.0, z / 26.0, 91) < 0.05 && Math.abs(x) < 285 && z > -330 || nearFlag(x, z, 18) || in(x, z) && (y(x, z) < 65 || top[i(x, z)] != 0) || Math.abs(x) < 100 && z < -255 && z > -360) continue;
            switch (rnd.nextInt(5)) { case 0 -> prop(x, z, 1, 1, 0, p -> Props.round(p, "dark_oak_log", "oak_leaves", 5, 3.4)); case 1 -> prop(x, z, 1, 1, 0, p -> Props.round(p, "jungle_log", "jungle_leaves", 6, 3.2)); case 2 -> prop(x, z, 1, 1, 0, Props::palm); case 3 -> bamboo(x, z); default -> prop(x, z, 1, 1, 0, p -> Props.round(p, "oak_log", "oak_leaves", 4, 2.6)); }
        }
    }
    /** 仕上げ。12ブロックごとに見て、近くに何も無い所へ遮蔽を足す */
    private void cover() {
        for (int gz = -312; gz <= 312; gz += 11) for (int gx = -312; gx <= 312; gx += 11) {
            int x = gx + rnd.nextInt(-2, 3), z = gz + rnd.nextInt(-2, 3), r = rnd.nextInt(4), k = rnd.nextInt(8);
            if (!free(x - 4, z - 4, x + 4, z + 4, BUILD | PROP | CLEAR) || y(x, z) < 63) continue;
            boolean paved = top[i(x, z)] != 0 && (occ[i(x, z)] & FIELD) == 0;
            if (paved) { if (k < 3) prop(x, z, 7, 2, r, p -> Props.jersey(p, 7)); else if (k < 6) prop(x, z, 3, 3, r, Props::crates); else prop(x, z, 3, 7, r, p -> Props.container(p, 0, true)); }
            else if (k < 3) prop(x, z, 5, 5, 0, p -> rock(p, 5)); else if (k < 5) lowWall(x, z, 7, r); else if (k == 5) prop(x, z, 6, 2, r, p -> Props.bags(p, 6)); else prop(x, z, 7, 2, r, p -> { p.fill(0, 1, 0, 6, 1, 1, Pal.of("oak_leaves")); p.fill(1, 2, 0, 5, 2, 0, Pal.of("azalea_leaves")); });
        }
    }
    private void bamboo(int x, int z) { for (int k = 0; k < 7; k++) prop(x + rnd.nextInt(-3, 4), z + rnd.nextInt(-3, 4), 1, 1, 0, p -> { int n = 7 + p.rnd(1, 1, 1, 5); p.fill(0, 1, 0, 0, n, 0, Pal.of("bamboo_fence")); for (int[] a : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0, 0}}) for (int v = n - 3; v <= n + 1; v++) if (p.rnd(a[0], v, a[1], 3) > 0) p.soft(a[0], v, a[1], Pal.of("mangrove_leaves")); }); }
}
