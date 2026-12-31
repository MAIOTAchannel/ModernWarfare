package work.maiotanet.modernwarfare.maps;

import java.util.List;
import java.util.function.Consumer;

/** 切り立った入り江。蛇行する深い水面を中島経由の大吊橋と左右の低い橋で渡る。北と南の漁港、造船台、崖の砲台、灯台 */
final class Fjord extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("gray_concrete*4", "cyan_terracotta*3", "andesite"), Pal.mix("cobblestone*2", "gravel", "andesite"), 1, Pal.of("white_concrete"));
    private static final Pave LANE = new Pave(Pal.mix("gravel*3", "cobblestone*2", "andesite"), Pal.mix("coarse_dirt*2", "gravel"), 1, (short) 0);
    private static final Pave WOOD = new Pave(Pal.mix("spruce_planks*4", "oak_planks"), Pal.mix("stripped_spruce_log[axis=x]"), 1, (short) 0);
    private static final short[] QUAY = Pal.mix("stone_bricks*3", "cobblestone*2", "andesite"), YARD = Pal.mix("gravel*3", "coarse_dirt", "smooth_stone*2"), CONC = Pal.mix("light_gray_concrete*3", "andesite*2", "stone"),
            RED = Pal.mix("red_concrete*5", "red_terracotta"), STEEL = Pal.mix("light_gray_concrete");
    private static final int DECK = 76;

    private static House.Style st(String wall, String roof, String stair) {
        return new House.Style(Pal.mix(wall + "*7", wall.replace("concrete", "terracotta")), Pal.mix("cobblestone*2", "stone_bricks*2"), Pal.mix("white_concrete*3", "stripped_birch_log"),
                Pal.mix("spruce_planks*3", "oak_planks"), Pal.mix(roof), stair, Pal.of("glass_pane"), 2, 4, 55, false, 0, true, "cottage");
    }
    private static final House.Style[] WOODEN = {st("red_concrete", "mangrove_planks", "mangrove"), st("yellow_concrete", "bamboo_planks", "bamboo"),
            st("red_concrete", "spruce_planks", "spruce"), st("yellow_concrete", "deepslate_tiles", "deepslate_tile"), st("white_concrete", "bricks", "brick")};

    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "南の赤い町", -145, 145, 22), Maps.flag("B", "魚の加工場", 145, 145, 24), Maps.flag("C", "橋の中島", 0, 0, 22),
                Maps.flag("D", "北の黄色い町", -145, -145, 22), Maps.flag("E", "灯台の岬", 145, -145, 22),
                Maps.flag("F", "漁港", -190, -2, 20), Maps.flag("G", "造船台", 190, 2, 20));
        return Maps.def("fjord", "切り立つ入江", "深い入り江を大きな吊橋と2本の低い橋で渡る。赤と黄の木の家が並ぶ漁港、造船台、崖の砲台をめぐる、海と高低差の戦い", f, Maps.Edge.SOUTH, Maps.Edge.NORTH,
                new MapDef.Base(-38, 112, 0, 7), new MapDef.Base(40, 108, 180, 7), new MapDef.Base(38, -112, 0, 7), new MapDef.Base(-40, -108, 180, 7),
                "南の岸", "入り江の両岸", "北の岸", 11500, true, "OAK_BOAT");
    }

    Fjord(MapDef d) { super(d, 62, "stone", 81004); }

    /** 入り江の中心と半幅。点対称 */
    private static double mid(int x) { return -55 * Math.sin(Math.clamp(x, -285, 285) * Math.PI / 380); }
    private static double half(int x) { return 32 + 30 * ease((78 - Math.abs(x)) / 48.0) - 12 * ease((Math.abs(x) - 236) / 30.0); }
    /** 水ぎわからの距離。負なら水面 */
    private static double shore(int x, int z) { return Math.abs(z - mid(x)) - half(x) - 3 * noise(x / 19.0, z > mid(x) ? 3 : 8, 5) * Math.min(1, Math.abs(x) / 40.0); }
    private static double cliff(int x) { return 1 - ease((Math.abs(Math.abs(x) - 100) - 14) / 34.0); }

    @Override public double land(int x, int z) {
        double ax = Math.abs(x), az = Math.abs(z), d = shore(x, z), isle = Math.hypot(x, z) - 30 - 3 * noise(x / 9.0, z / 9.0, 9);
        if (isle < 0) return DECK;
        if (d < 0) return Math.max(46, 59 + d * 1.6);
        double h = 67.6 + fbm(x, z, 66, 3, 37) * 4;
        h += ease((ax - 296) / 60) * (24 + 36 * ridge(x, z, 80, 3, 39)) + ease((az - 366) / 60) * 26;
        h += 12 * bump(ax, az, 60, 218, 40, 30) + 14 * bump(ax, az, 262, 150, 46, 60) + 10 * bump(ax, az, 98, 182, 28, 26);
        h = Math.min(h, 64 + d * 0.9 + 40 * ease((ax - 290) / 40));                 // 低い岸はなだらかに水へ
        double c = cliff(x) * (1 - ease((d - 14) / 46));                            // 砲台の崖は切り立つ
        h += (86 - h) * c;
        h += (DECK - h) * ease((46 - ax) / 22) * (1 - ease((d - 14) / 48));         // 吊橋のたもと
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        double n = noise(x / 20.0, z / 20.0, 41) + noise(x / 6.0, z / 6.0, 42) * 0.4;
        s.sub = Pal.of("dirt");
        if (h <= 63) { s.top = Pal.of(n > 0.2 ? "stone" : n < -0.4 ? "sand" : "gravel"); return; }
        if (slope > 1 || cliff(x) > 0.6 && shore(x, z) < 7) { s.top = s.sub = Pal.of(Math.floorMod(h + (int) (3 * n), 8) < 2 ? "tuff" : r < 60 ? "stone" : r < 85 ? "andesite" : "mossy_cobblestone"); return; }
        s.top = Pal.of(n > 0.75 ? "moss_block" : n < -0.8 ? "stone" : n < -0.55 ? "coarse_dirt" : "grass_block");
        if (r < 30) s.deco = Pal.of("short_grass"); else if (r < 37) s.deco = Pal.of("fern"); else if (r < 39) s.deco = Pal.of("dandelion"); else if (r < 41) s.deco = Pal.of("oxeye_daisy"); else if (r < 43) s.deco = Pal.of("bush");
    }

    @Override public void build() {
        prepare(68, 68, 67, 67, DECK, 68, 67, 66, 66);
        flat(-190, -4, 24, 20, 66, 10);
        flat(190, 4, 24, 20, 66, 10);
        grandBridge();
        roads();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 6, f.z() - 6, f.x() + 6, f.z() + 6, CLEAR);
        towers();
        islet();
        batteries();
        harbor();
        shipyard();
        redTown();
        yellowTown();
        cannery();
        lighthouseCape();
        outposts();
        cover();
        forest();
    }

    /** 中島をまたぐ吊橋の床。高さ 76、幅 13 */
    private void grandBridge() {
        for (int z = -80; z <= 80; z++) for (int x = -6; x <= 6; x++) {
            int k = i(x, z);
            short t = Math.abs(x) >= 5 ? Pal.pick(MAIN.edge(), x, 0, z) : x == 0 && Math.floorMod(z, 8) < 4 ? MAIN.line() : Pal.pick(MAIN.body(), x, 0, z);
            if (hf[k] < DECK - 0.5) { deck[k] = DECK; deckTop[k] = t; walk[k] = DECK; }
            else { hf[k] = DECK; top[k] = t; sub[k] = Pal.of("dirt"); }
            occ[k] |= ROAD;
        }
    }

    /** 主塔と太い索。z=±46 の塔の間を中島へ向けて索が下がる */
    private void towers() {
        for (int s : new int[]{-1, 1}) piece(-10, s * 46 - 2, 10, s * 46 + 2, c -> {
            for (int dz = -1; dz <= 1; dz++) for (int x : new int[]{-9, -8, 8, 9}) for (int y = 46; y <= DECK + 34; y++) c.set(x, y, s * 46 + dz, Pal.pick(RED, x, y, dz));
            for (int y : new int[]{DECK - 3, DECK + 13, DECK + 24, DECK + 33}) for (int x = -7; x <= 7; x++) for (int dz = -1; dz <= 1; dz++) c.set(x, y, s * 46 + dz, Pal.pick(RED, x, y, dz));
            for (int x : new int[]{-9, 9}) { c.set(x, DECK + 35, s * 46, Pal.of("sea_lantern")); }
        });
        piece(-9, -80, 9, 80, c -> {
            for (int z = -80; z <= 80; z++) {
                int a = Math.abs(z), y = a <= 46 ? DECK + 6 + (int) Math.round(28 * Math.pow(a / 46.0, 2)) : DECK + 1 + (int) Math.round(33 * Math.pow((80 - a) / 34.0, 1.3));
                int ny = a == 0 ? y : a <= 46 ? DECK + 6 + (int) Math.round(28 * Math.pow((a - 1) / 46.0, 2)) : DECK + 1 + (int) Math.round(33 * Math.pow((81 - a) / 34.0, 1.3));
                for (int x : new int[]{-8, 8}) {
                    for (int v = Math.min(y, ny); v <= Math.max(y, ny); v++) c.set(x, v, z, Pal.of("red_concrete"));
                    c.set(x, DECK - 1, z, Pal.of("red_concrete"));
                    if (a % 6 == 3) for (int v = DECK; v < y; v++) c.set(x, v, z, Pal.of("iron_bars"));
                    if (a == 80) c.set(x, DECK, z, Pal.of("stone_bricks"));
                }
            }
        });
        // 橋の上の遮蔽
        for (int z = -66, n = 0; z <= 66; z += 11, n++) {
            if (Math.abs(z) < 34 || Math.abs(Math.abs(z) - 46) < 3) continue;
            int zz = z, x = n % 2 == 0 ? 3 : -4, k = n;
            draw(x - 1, DECK, zz - 1, 3, 3, 0, 2, k % 3 == 0 ? p -> p.fill(0, 1, 1, 2, 2, 1, Props.HESCO) : Props::crates);
        }
    }

    private void roads() {
        for (int s : new int[]{1, -1}) {
            // s=1 が南岸、-1 は点対称の北岸
            road(MAIN, 7, 0, s * 268, 0, s * 215, s * 10, s * 160, 0, s * 122, 0, s * 80);
            road(MAIN, 7, -s * 52, s * 268, -s * 80, s * 215, -s * 145, s * 190, -s * 145, s * 145, -s * 182, s * 115, -s * 190, s * 94);
            road(MAIN, 7, s * 52, s * 268, s * 90, s * 215, s * 145, s * 185, s * 145, s * 145, s * 188, s * 112, s * 190, s * 94);
            road(MAIN, 7, -s * 145, s * 145, -s * 90, s * 140, -s * 45, s * 146, 0, s * 140, s * 45, s * 146, s * 90, s * 140, s * 145, s * 145);
            road(LANE, 5, -s * 145, s * 145, -s * 110, s * 100, -s * 60, s * 92, 0, s * 98);
            road(LANE, 5, 0, s * 98, s * 50, s * 80, s * 98, s * 34, s * 140, s * 24, s * 190, s * 8);
            road(LANE, 5, s * 145, s * 145, s * 232, s * 130, s * 252, s * 70, s * 268, s * 26);
            road(LANE, 5, -s * 145, s * 190, -s * 210, s * 200, -s * 250, s * 150, -s * 268, s * 110);
        }
        // 低い橋(左右)。両岸の町と港を結ぶ
        for (int s : new int[]{1, -1}) {
            road(MAIN, 9, -s * 190, s * 94, -s * 190, s * 22);
            road(MAIN, 7, -s * 190, s * 22, -s * 190, s * 2, -s * 196, -s * 40, -s * 180, -s * 90, -s * 145, -s * 145);
        }
        // 奥の浅瀬
        for (int x : new int[]{-268, 268}) {
            int zc = (int) mid(x);
            for (int z = zc - 40; z <= zc + 40; z++) for (int dx = -5; dx <= 5; dx++) { int k = i(x + dx, z); if (hf[k] < 63) { hf[k] = 63; paint(x + dx, z, YARD); occ[k] |= ROAD; } }
            road(LANE, 5, x, zc + 44, x, zc + 30); road(LANE, 5, x, zc - 30, x, zc - 44);
        }
        road(LANE, 5, -268, 110, -268, (int) mid(-268) + 34); road(LANE, 5, -268, (int) mid(-268) - 34, -250, -20, -196, -30);
        road(LANE, 5, 268, -110, 268, (int) mid(268) - 34); road(LANE, 5, 268, (int) mid(268) + 34, 250, 20, 196, 30);
    }

    /** 水面や崖にかからない時だけ建てる */
    private boolean house(int x, int z, int w, int d, int rot, int floors, int style, int damage) {
        int hx = ((rot & 1) == 0 ? w : d) / 2 + 2, hz = ((rot & 1) == 0 ? d : w) / 2 + 2;
        for (int a = -hx; a <= hx; a++) for (int b = -hz; b <= hz; b++) if (!in(x + a, z + b) || hf[i(x + a, z + b)] < 63 || Math.abs(y(x + a, z + b) - y(x, z)) > 4) return false;
        return site(null, x, z, w, d, rot, 1, p -> House.draw(p, w, d, floors, WOODEN[style], damage));
    }
    /** {x, z, 向き} の家並み。色は flavor から選ぶ */
    private void town(int flavor, int[][] q) {
        for (int[] a : q) {
            int n = hash2(a[0], a[1]);
            int style = n % 7 == 0 ? 4 : flavor < 0 ? n / 7 % 4 : n % 4 == 0 ? (flavor + 1) % 2 : flavor + (n / 9 % 2) * 2;
            house(a[0], a[1], 9 + n / 3 % 4, 9 + n / 13 % 2, a[2], 1 + n / 29 % 2, style, n / 37 % 6 == 0 ? 2 : n / 37 % 6 == 1 ? 1 : 0);
        }
    }
    /** 名のある大きな建物 */
    private void hall(String name, int x, int z, int w, int d, int rot, int floors, int style) { site(name, x, z, w, d, rot, 1, p -> House.draw(p, w, d, floors, WOODEN[style], 0)); }

    // ---- 中島 ----
    private void islet() {
        hall("番所", -19, -6, 11, 12, 1, 2, 0); hall("番所", 19, 6, 11, 12, 3, 2, 1);
        for (int[] a : new int[][]{{-12, 16}, {12, -16}}) site("塔の詰所", a[0], a[1], 9, 9, a[1] > 0 ? 0 : 2, 0, p -> House.draw(p, 9, 9, 1, Styles.BUNKER, 0));
        for (int[] a : new int[][]{{-10, -18, 0}, {10, 18, 2}, {-10, 6, 1}, {10, -6, 3}}) prop(a[0], a[1], 6, 2, a[2], p -> Props.bags(p, 6));
        prop(-22, 10, 5, 5, 0, Props::nest); prop(22, -10, 5, 5, 2, Props::nest); prop(-17, -19, 3, 3, 0, Props::crates); prop(17, 19, 3, 3, 0, Props::crates);
        for (int k = 0; k < 40; k++) { double a = k * Math.PI / 20; int x = (int) Math.round(27 * Math.cos(a)), z = (int) Math.round(27 * Math.sin(a)); if (Math.abs(x) > 10) prop(x, z, 1, 1, 0, p -> { p.set(0, 1, 0, Pal.of("cobblestone_wall")); }); }
    }

    // ---- 崖の砲台 ----
    private void batteries() {
        for (int s : new int[]{1, -1}) {
            // s=1 は南岸(x=+100)で北を向く。-1 は北岸で南を向く
            for (int[] a : new int[][]{{88, 2}, {118, 14}}) {
                int x = s * a[0], z = (int) (mid(x) + s * (half(x) + 16)), rot = s > 0 ? 0 : 2;
                flat(x, z, 9, 9, 86, 5);
                site("砲台", x, z, 15, 15, rot, 0, Fjord::battery);
            }
            int x = s * 104, z = (int) (mid(x) + s * (half(x) + 42));
            site("砲台の兵舎", x, z, 18, 10, s > 0 ? 0 : 2, 1, p -> House.draw(p, 18, 10, 2, Styles.BUNKER, 0));
            site("弾薬庫", s * 74, z + s * 4, 10, 10, s > 0 ? 1 : 3, 1, p -> House.draw(p, 10, 10, 1, Styles.BUNKER, 0));
            site("見張り塔", s * 136, (int) (mid(s * 136) + s * (half(s * 136) + 34)), 7, 7, s > 0 ? 0 : 2, 1, Works::guard);
            for (int k = 0; k < 8; k++) { int xx = s * (66 + k * 10); prop(xx, (int) (mid(xx) + s * (half(xx) + 5)), 7, 1, 0, p -> { p.fill(0, 1, 0, 6, 1, 0, CONC); p.set(1, 2, 0, Pal.of("stone_brick_wall")); p.set(5, 2, 0, Pal.of("stone_brick_wall")); }); }
        }
    }
    /** 正面(z=0 側)の海を狙う大砲の陣地。後ろから入る */
    private static void battery(Pen p) {
        p.fill(1, 0, 1, 13, 0, 13, CONC);
        p.ring(1, 1, 2, 13, 2, 12, CONC); p.air(2, 1, 3, 12, 4, 11); p.air(6, 1, 12, 8, 3, 12); p.air(5, 2, 2, 9, 2, 2);
        p.cyl(7, 8, 3, 1, 1, Pal.mix("gray_concrete"), false);
        p.fill(5, 2, 7, 9, 4, 10, Pal.mix("green_terracotta*3", "gray_concrete")); p.set(7, 5, 9, Pal.of("iron_trapdoor"));
        for (int z = -5; z <= 6; z++) { p.set(7, 3, z, Pal.of("polished_blackstone")); if (z > 2) { p.set(6, 3, z, Pal.of("polished_blackstone_slab")); p.set(8, 3, z, Pal.of("polished_blackstone_slab")); } }
        p.set(7, 3, -6, Pal.of("black_concrete"));
        for (int x : new int[]{2, 12}) { p.set(x, 1, 5, Pal.of("barrel[facing=up]")); p.set(x, 1, 7, Pal.of("barrel[facing=up]")); p.set(x, 2, 6, Pal.of("lantern")); }
    }

    // ---- 漁港(F)。水は南側 ----
    private void harbor() {
        int w = (int) (mid(-190) - half(-190));
        paint(-216, 6, -164, w - 2, QUAY);
        for (int x : new int[]{-226, -212, -170, -156}) pier(x, (int) (mid(x) - half(x)) - 2, (int) (mid(x) - half(x)) + 16);
        hall("競り市場", -216, -10, 20, 12, 2, 2, 1); hall("網元の家", -162, -12, 14, 11, 2, 2, 0);
        site("製氷小屋", -216, 12, 14, 12, 1, 1, p -> House.hall(p, 14, 12, 7, Pal.mix("red_concrete"), Pal.mix("stone_bricks"), Pal.mix("deepslate_tiles"), false, true));
        town(1, new int[][]{{-232, -34, 2}, {-216, -34, 2}, {-176, -38, 1}, {-160, -36, 2}, {-216, -54, 2}, {-160, -56, 2}, {-176, -62, 1}, {-232, -12, 1}, {-146, -12, 3}, {-134, -34, 2}, {-236, -56, 1}, {-214, -76, 2},
                {-158, -78, 3}, {-146, 2, 0}, {-236, 8, 1}, {-130, -56, 3}, {-200, -92, 1}, {-224, -92, 2}});
        for (int[] a : new int[][]{{-206, 8}, {-176, 14}, {-168, 4}}) prop(a[0], a[1], 5, 4, 0, p -> Props.stall(p, p.rnd(1, 1, 1, 2) == 0 ? "red" : "yellow"));
        scatter(24, -216, 4, -164, w - 3, 3, 3, Props::barrels); scatter(8, -216, 4, -164, w - 3, 3, 3, Props::crates);
    }
    /** 木の桟橋と舟。za から水の上を zb へ */
    private void pier(int x, int za, int zb) {
        int a = Math.min(za, zb), b = Math.max(za, zb);
        for (int z = a; z <= b; z++) for (int dx = -2; dx <= 2; dx++) {
            int k = i(x + dx, z);
            if ((occ[k] & ROAD) != 0) continue;
            if (hf[k] < 62.5) { deck[k] = 63; deckTop[k] = Pal.of("spruce_planks"); walk[k] = 63; occ[k] |= ROAD; }
        }
        int zz = za < zb ? zb - 8 : zb + 8;
        piece(x + 4, zz - 6, x + 9, zz + 6, c -> {
            for (int z = -5; z <= 5; z++) { int q = Math.abs(z) > 3 ? 1 : 2; for (int dx = -q; dx <= q; dx++) { c.set(x + 6 + dx, 62, zz + z, Pal.of("spruce_planks")); if (Math.abs(dx) == q || Math.abs(z) == 5) c.set(x + 6 + dx, 63, zz + z, Pal.of("red_concrete")); } }
            for (int y = 63; y <= 68; y++) c.set(x + 6, y, zz, Pal.of("spruce_fence")); c.set(x + 6, 67, zz + 1, Pal.of("white_wool")); c.set(x + 6, 66, zz + 1, Pal.of("white_wool")); c.set(x + 6, 66, zz + 2, Pal.of("white_wool"));
        });
    }

    // ---- 造船台(G)。水は北側 ----
    private void shipyard() {
        int w = (int) (mid(190) + half(190));
        paint(160, w + 2, 236, 14, YARD);
        for (int x : new int[]{212, 230}) {                       // 水へ下る斜路と建造中の船
            for (int z = w - 14; z <= w + 32; z++) for (int dx = -7; dx <= 7; dx++) { int k = i(x + dx, z); if ((occ[k] & (ROAD | CLEAR)) != 0) continue; hf[k] = (float) Math.min(66, 61 + Math.max(0, z - w + 4) * 0.2); paint(x + dx, z, CONC); occ[k] |= PROP; }
            int z0 = w + 2, done = x > 220 ? 30 : 14;
            piece(x - 8, z0 - 1, x + 8, z0 + 34, c -> hull(new Pen(c, x - 6, 62, z0, 0, 3), done));
        }
        site("大型クレーン", 162, w + 14, 14, 11, 3, 0, Works::gantry);
        site("鋼板工場", 214, 58, 22, 24, 3, 1, p -> House.hall(p, 22, 24, 10, Pal.mix("red_terracotta*3", "red_concrete"), Pal.mix("stone_bricks"), Pal.mix("deepslate_tiles*2", "gray_concrete"), true, true));
        site("艤装工場", 164, 46, 18, 22, 1, 1, p -> House.hall(p, 18, 22, 9, Pal.mix("yellow_terracotta*3", "yellow_concrete"), Pal.mix("stone_bricks"), Pal.mix("deepslate_tiles*2", "gray_concrete"), false, true));
        hall("造船所の事務所", 236, 30, 14, 11, 3, 3, 0);
        town(0, new int[][]{{146, 14, 1}, {160, 74, 2}, {146, 62, 1}, {236, 52, 3}, {238, 76, 3}, {212, 84, 0}, {166, 92, 0}, {146, 88, 1}, {236, 100, 3}, {214, 104, 0}, {232, 8, 3}});
        for (int[] a : new int[][]{{174, 18}, {196, 30}, {180, 36}, {210, 36}}) prop(a[0], a[1], 7, 3, rnd.nextInt(4), p -> { p.fill(0, 1, 0, 6, 1, 2, Pal.of("iron_block")); p.fill(1, 2, 0, 5, 2, 1, Pal.mix("waxed_exposed_copper")); });
        scatter(20, 160, -20, 236, 40, 3, 3, Props::crates); scatter(8, 140, 0, 244, 100, 3, 7, p -> Props.container(p, 0, true));
    }
    /** 建造中の船体。長さ方向が x、done までが外板張り、残りは肋骨だけ */
    private static void hull(Pen p, int done) {
        for (int x = 0; x < 32; x++) {
            int in = x > 24 ? (x - 24) * 5 / 7 : 0;
            p.fill(x, 0, 6, x, 1, 6, Pal.of("dark_oak_log[axis=x]"));
            for (int z = in; z <= 12 - in; z++) {
                int e = Math.abs(z - 6), y0 = 1 + Math.max(0, e - 3);
                boolean rim = e >= 6 - in;
                if (x < done) p.fill(x, y0, z, x, rim ? 7 : y0, z, x % 2 == 0 ? RED : Pal.mix("red_terracotta"));
                else if (x % 4 == 0) p.fill(x, y0, z, x, rim ? 8 : y0, z, Pal.mix("spruce_planks"));
            }
            if (x % 5 == 2) for (int y = 1; y <= 7; y++) { p.set(x, y, -1, Pal.of("spruce_fence")); p.set(x, y, 13, Pal.of("spruce_fence")); }
        }
        p.air(8, 3, 0, 9, 4, 12);
    }

    // ---- 町 ----
    private void redTown() {
        hall("旅館", -168, 126, 20, 12, 1, 3, 0); hall("学び舎", -120, 164, 22, 12, 0, 2, 2); hall("雑貨店", -168, 166, 14, 11, 1, 2, 0);
        town(0, new int[][]{{-126, 126, 2}, {-108, 126, 2}, {-90, 122, 2}, {-72, 122, 2}, {-124, 184, 0}, {-106, 162, 0}, {-90, 160, 0}, {-72, 164, 0}, {-166, 108, 2}, {-126, 106, 1}, {-164, 188, 1}, {-164, 208, 0},
                {-124, 204, 3}, {-104, 186, 0}, {-86, 184, 0}, {-62, 166, 3}, {-186, 138, 1}, {-188, 162, 1}, {-206, 122, 2}, {-216, 160, 1}, {-220, 184, 2}, {-190, 182, 3}, {-92, 82, 0}, {-70, 78, 0}, {-144, 106, 2}, {-60, 124, 1}, {-200, 222, 0}, {-160, 232, 0}});
        common(-145, 145);
    }
    private void yellowTown() {
        hall("公会堂", -120, -120, 20, 12, 1, 3, 1); hall("役場", -120, -164, 22, 12, 2, 2, 3); hall("酒場", -168, -166, 14, 11, 1, 2, 1);
        town(1, new int[][]{{-126, -126, 0}, {-108, -126, 0}, {-90, -122, 0}, {-72, -122, 0}, {-124, -184, 2}, {-106, -162, 2}, {-90, -160, 2}, {-72, -164, 2}, {-166, -108, 0}, {-126, -106, 1}, {-164, -188, 1}, {-164, -208, 2},
                {-124, -204, 3}, {-104, -186, 2}, {-86, -184, 2}, {-62, -166, 3}, {-186, -138, 1}, {-188, -162, 1}, {-214, -124, 0}, {-216, -160, 1}, {-220, -184, 0}, {-190, -182, 3}, {-62, -86, 0}, {-144, -106, 0}, {-60, -124, 1}, {-200, -222, 2}, {-160, -232, 2}, {-118, -88, 1}});
        common(-145, -145);
    }
    private void common(int cx, int cz) {
        paint(cx - 10, cz - 10, cx + 10, cz + 10, QUAY);
        prop(cx - 9, cz - 9, 5, 5, 0, Props::nest); prop(cx + 9, cz + 9, 6, 2, 2, p -> Props.bags(p, 6)); prop(cx + 9, cz - 9, 3, 3, 0, Props::crates); prop(cx - 9, cz + 9, 3, 6, 1, p -> Props.car(p, true));
        scatter(20, cx - 50, cz - 50, cx + 50, cz + 50, 9, 1, p -> fence(p, 9)); scatter(14, cx - 50, cz - 50, cx + 50, cz + 50, 3, 3, Props::crates);
    }

    // ---- 魚の加工場(B) ----
    private void cannery() {
        paint(122, 122, 168, 168, YARD);
        site("加工場", 120, 122, 24, 20, 2, 1, p -> House.hall(p, 24, 20, 9, Pal.mix("red_concrete*3", "red_terracotta"), Pal.mix("stone_bricks"), Pal.mix("deepslate_tiles"), false, true));
        site("加工場", 120, 170, 24, 20, 0, 1, p -> House.hall(p, 24, 20, 9, Pal.mix("yellow_concrete*3", "yellow_terracotta"), Pal.mix("stone_bricks"), Pal.mix("deepslate_tiles"), true, false));
        site("冷凍倉庫", 222, 200, 18, 24, 2, 1, p -> House.hall(p, 18, 24, 9, Pal.mix("white_concrete*4", "light_gray_concrete"), Pal.mix("blue_concrete"), Pal.mix("light_gray_concrete"), false, false));
        site("燃料槽", 172, 170, 11, 11, 0, 1, p -> Props.oilTank(p, 5, 8, "white", false)); site("燃料槽", 190, 160, 11, 11, 0, 1, p -> Props.oilTank(p, 5, 8, "red", false));
        site("煙突", 100, 146, 5, 5, 0, 1, p -> Props.chimney(p, 24, 1.6)); hall("番屋", 168, 196, 16, 11, 0, 2, 1);
        town(-1, new int[][]{{100, 122, 1}, {90, 162, 3}, {108, 196, 0}, {126, 206, 0}, {146, 208, 0}, {74, 122, 2}, {58, 160, 0}, {76, 186, 0}, {204, 126, 3}, {210, 150, 3}, {206, 180, 0}, {190, 204, 0}, {60, 122, 2}, {222, 118, 3}});
        for (int[] a : new int[][]{{134, 132}, {158, 134}, {132, 158}, {160, 160}}) prop(a[0], a[1], 3, 7, rnd.nextInt(4), p -> Props.container(p, 0, true));
        scatter(30, 100, 104, 190, 190, 3, 3, Props::barrels); scatter(8, 90, 100, 200, 200, 3, 9, p -> Props.truck(p, false));
    }

    // ---- 灯台の岬(E) ----
    private void lighthouseCape() {
        site("灯台", 166, -166, 11, 11, 2, 0, Fjord::lighthouse);
        hall("灯台守の家", 122, -160, 16, 11, 1, 2, 4); hall("測候所", 150, -116, 18, 11, 2, 2, 3);
        town(-1, new int[][]{{120, -124, 1}, {100, -132, 0}, {86, -160, 2}, {104, -184, 2}, {126, -188, 2}, {148, -190, 2}, {172, -198, 2}, {194, -176, 3}, {198, -150, 3}, {180, -122, 0}, {74, -122, 0}, {58, -162, 2},
                {76, -186, 2}, {212, -126, 3}, {222, -168, 3}, {206, -202, 2}, {168, -102, 0}, {128, -212, 2}, {60, -122, 1}});
        for (int k = 0; k < 14; k++) { double a = k * Math.PI / 7; prop(145 + (int) (30 * Math.cos(a)), -145 + (int) (30 * Math.sin(a)), 6, 2, k % 7 < 3 ? 1 : 0, p -> Props.hesco(p, 6, 2)); }
        scatter(16, 110, -180, 185, -110, 3, 3, Props::crates);
    }
    /** 赤と白の縞の灯台。中の階段で灯室まで上がれる */
    private static void lighthouse(Pen p) {
        int hh = 30;
        Works.control(p.at(1, 0, 1, 0), hh);
        for (int y = 1; y < hh; y++) if ((y / 5) % 2 == 0) for (int x = 2; x <= 8; x++) for (int z = 2; z <= 8; z++)
            if ((x == 2 || x == 8 || z == 2 || z == 8) && Pal.solid(p.get(x, y, z))) p.set(x, y, z, Pal.of("red_concrete"));
        p.fill(5, hh + 1, 5, 5, hh + 2, 5, Pal.of("sea_lantern"));
    }

    private void outposts() {
        for (MapDef.Sector sec : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{sec.attack(), sec.defend()}) if (b != def.blue() && b != def.red())
            for (int t : new int[]{-1, 1}) { for (int k = -1; k <= 1; k += 2) { prop(b.x() + k * 6, b.z() + t * 11, 8, 2, 0, p -> Props.hesco(p, 8, 3)); prop(b.x() + t * 11, b.z() + k * 6, 6, 2, 1, p -> Props.hesco(p, 6, 3)); } }
        for (int s : new int[]{-1, 1}) {
            for (int[] a : new int[][]{{22, 190}, {-60, 214}, {236, 180}, {-250, 196}, {-216, 100}, {40, 104}}) {
                prop(s * a[0], s * a[1], 7, 7, s > 0 ? 0 : 2, Props::pillbox);
                trench(YARD, Pal.mix("coarse_dirt*2", "gravel"), s * a[0] - 14, s * (a[1] + 8), s * a[0], s * (a[1] + 14), s * a[0] + 14, s * (a[1] + 8));
            }
            // 岸辺の小さな集落
            for (int[] a : new int[][]{{-30, 172}, {34, 176}, {-40, 232}, {96, 236}, {-112, 248}, {180, 236}, {-250, 232}, {256, 206}, {282, 76}, {-282, 130}, {30, 214}, {240, 156}}) {
                town(-1, new int[][]{{s * a[0] - 10, s * a[1] - 7, 1}, {s * a[0] + 11, s * a[1] + 7, 3}});
                prop(s * a[0] + 4, s * a[1] - 7, 3, 3, 0, Props::crates); prop(s * a[0] - 7, s * a[1] + 8, 9, 1, 0, p -> fence(p, 9));
            }
        }
    }
    private static void fence(Pen p, int n) { for (int x = 0; x < n; x++) { p.set(x, 1, 0, Pal.of("cobblestone_wall")); if (x % 4 == 0) p.set(x, 2, 0, Pal.of("spruce_fence")); } }
    private static void rock(Pen p) { double q = 1.6 + p.rnd(1, 1, 1, 14) / 10.0; for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 1; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.3 + y * y * 0.8) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, Pal.mix("stone*3", "andesite*2", "mossy_cobblestone")); }

    private void cover() {
        for (int[] road : new int[][]{{0, 268, 0, 100}, {0, -268, 0, -100}, {-145, 145, 145, 145}, {-145, -145, 145, -145}, {-52, 268, -145, 190}, {52, 268, 145, 185}, {52, -268, 145, -190}, {-52, -268, -145, -185}})
            along(17, 8, true, (x, z, r) -> { switch (rnd.nextInt(7)) { case 0 -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.bags(p, 6)); case 1 -> prop(x, z, 3, 6, r + 1 & 3, p -> Props.car(p, true)); case 2 -> prop(x, z, 7, 2, r + 1 & 3, p -> Props.jersey(p, 7)); case 3 -> prop(x, z, 5, 5, 0, Fjord::rock); case 4 -> prop(x, z, 9, 1, r + 1 & 3, p -> fence(p, 9)); case 5 -> prop(x, z, 3, 9, r + 1 & 3, p -> Props.truck(p, true)); default -> prop(x, z, 1, 1, r, Props::pole); } }, road);
        for (int gz = -258; gz <= 258; gz += 13) for (int gx = -286; gx <= 286; gx += 13) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), k = rnd.nextInt(11), rot = rnd.nextInt(4);
            if (nearFlag(x, z, 14) || shore(x, z) < 3) continue;
            switch (k) {
                case 0, 1 -> prop(x, z, 5, 5, rot, Fjord::rock);
                case 2 -> prop(x, z, 9, 1, rot, p -> fence(p, 9));
                case 3 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                case 4 -> prop(x, z, 5, 5, rot, Props::nest);
                default -> { }
            }
        }
        scatter(14, -260, -240, 260, 240, 5, 8, Props::tank); scatter(30, -260, -240, 260, 240, 3, 3, Props::hedgehog);
    }

    private void forest() {
        for (int gz = -340; gz <= 340; gz += 7) for (int gx = -340; gx <= 340; gx += 7) {
            int x = gx + rnd.nextInt(-2, 3), z = gz + rnd.nextInt(-2, 3);
            if (noise(x / 44.0, z / 44.0, 71) < 0.12 || shore(x, z) < 4 || nearFlag(x, z, 24) || !free(x - 3, z - 3, x + 3, z + 3, ROAD | BUILD | CLEAR)) continue;
            if (hash2(x, z) % 4 == 0) prop(x, z, 1, 1, 0, p -> Props.round(p, "birch_log", "birch_leaves", 4, 2.6));
            else prop(x, z, 1, 1, 0, Props::cypress);
        }
    }
}
