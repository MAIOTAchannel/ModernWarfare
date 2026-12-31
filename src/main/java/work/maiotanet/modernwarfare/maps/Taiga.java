package work.maiotanet.modernwarfare.maps;

import java.util.List;
import java.util.function.Consumer;

/** 針葉樹の深い森。北の製材所と伐採場、東西に流れる川と屋根つきの木橋、丸太小屋の村、西の地下発射施設、東の水車小屋、南の猟師の集落と監視の丘 */
final class Taiga extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("gravel*3", "andesite*2", "cobblestone", "light_gray_concrete_powder"), Pal.mix("coarse_dirt*2", "podzol", "gravel"), 1, (short) 0);
    private static final Pave LANE = new Pave(Pal.mix("dirt_path*4", "coarse_dirt*2", "packed_mud"), Pal.mix("coarse_dirt", "podzol*2", "rooted_dirt"), 1, (short) 0);
    private static final Pave PLANKS = new Pave(Pal.mix("spruce_planks*4", "dark_oak_planks"), Pal.mix("dark_oak_planks"), 1, (short) 0);
    private static final short[] BANK = Pal.mix("gravel*2", "coarse_dirt", "clay"), YARD = Pal.mix("coarse_dirt*3", "podzol*2", "gravel", "brown_terracotta"), CONC = Pal.mix("light_gray_concrete*3", "smooth_stone*2", "andesite"),
            LINING = Pal.mix("light_gray_concrete*4", "smooth_stone", "cyan_terracotta"), LOG = Pal.mix("spruce_log[axis=x]*3", "dark_oak_log[axis=x]");

    private static House.Style st(String wall, String roof, String stair) {
        return new House.Style(Pal.mix(wall), Pal.mix("cobblestone*3", "mossy_cobblestone"), Pal.mix("stripped_dark_oak_log"), Pal.mix("spruce_planks*3", "oak_planks"),
                Pal.mix(roof), stair, Pal.of("glass_pane"), 1, 4, 45, false, 0, true, "cottage");
    }
    private static final House.Style[] CABINS = {st("stripped_spruce_log", "dark_oak_planks", "dark_oak"), st("spruce_planks", "spruce_planks", "spruce"), st("stripped_oak_log", "mossy_cobblestone", "mossy_cobblestone")};

    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "製材所", -150, -145, 24), Maps.flag("B", "丸太の集積場", 150, -145, 24), Maps.flag("C", "丸太小屋の村", 0, -6, 22),
                Maps.flag("D", "猟師の集落", -150, 145, 22), Maps.flag("E", "監視の丘", 150, 145, 22),
                Maps.flag("F", "地下発射施設", -192, -8, 24), Maps.flag("G", "水車小屋", 192, -8, 22));
        return Maps.def("taiga", "針葉樹の深森", "針葉樹の深い森と川。製材所と丸太小屋の村、屋根つきの木橋、サイロの蓋が並ぶ地下発射施設をめぐる、視界の狭い森の戦い", f, Maps.Edge.NORTH, Maps.Edge.SOUTH,
                new MapDef.Base(30, -94, 180, 7), new MapDef.Base(-34, -78, 0, 7), new MapDef.Base(-30, 112, 180, 7), new MapDef.Base(36, 98, 0, 7),
                "森の入口", "川沿いの村", "南の丘", 7000, false, "SPRUCE_LOG");
    }

    Taiga(MapDef d) { super(d, 62, "stone", 81002); }

    private static double river(int x) { return 40 + 12 * Math.sin(x / 68.0) + 5 * noise(x / 31.0, 3, 7); }

    @Override public double land(int x, int z) {
        double h = 66.4 + fbm(x, z, 72, 3, 17) * 4.5, ax = Math.abs(x), az = Math.abs(z);
        h += ease((ax - 300) / 80) * (14 + 30 * ridge(x, z, 90, 3, 19)) + ease((az - 372) / 60) * 20;
        h += 7 * bump(x, z, -80, -200, 44, 34) + 7 * bump(x, z, 80, 204, 44, 34) + 8 * bump(x, z, 88, -70, 40, 32) + 7 * bump(x, z, -96, 130, 34, 34) + 10 * bump(x, z, 262, 120, 44, 50) + 10 * bump(x, z, -262, -126, 44, 50);
        h += 14 * bump(x, z, -248, -8, 46, 52) + 13 * bump(x, z, 150, 145, 66, 58);
        double dr = Math.abs(z - river(x));
        if (dr < 40) h = Math.min(h, 58.6 + Math.max(0, dr - 8) * 0.62);
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 100;
        double n = noise(x / 22.0, z / 22.0, 41) + noise(x / 6.0, z / 6.0, 42) * 0.4;
        s.sub = Pal.of("dirt");
        if (h <= 63) { s.top = Pal.of(n > 0.3 ? "clay" : n < -0.3 ? "sand" : "gravel"); return; }
        if (slope > 1) { s.top = s.sub = Pal.of(r < 55 ? "stone" : r < 80 ? "mossy_cobblestone" : "andesite"); return; }
        s.top = Pal.of(n > 0.55 ? "coarse_dirt" : n > 0.05 ? "podzol" : n < -0.75 ? "moss_block" : "grass_block");
        if (r < 24) s.deco = Pal.of("fern"); else if (r < 34) s.deco = Pal.of("short_grass"); else if (r < 37) s.deco = Pal.of("large_fern[half=lower]"); else if (r < 39) s.deco = Pal.of("sweet_berry_bush[age=2]"); else if (r < 40) s.deco = Pal.of("brown_mushroom");
    }

    @Override public void build() {
        prepare(67, 67, 67, 67, 66, 66, 75, 67, 66);
        flat(-192, -8, 34, 30, 67, 12);
        flat(0, -12, 46, 30, 66, 8);
        roads();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 6, f.z() - 6, f.x() + 6, f.z() + 6, CLEAR);
        coveredBridge(0);
        sawmill();
        logyard();
        village();
        silos();
        waterMill();
        hunters();
        watchHill();
        outposts();
        cover();
        forest();
    }

    private void roads() {
        // 川を渡る橋を先に決める。中央と左右の3本の幹線、歩兵向けの板橋2本
        road(PLANKS, 9, 0, 12, 0, 74);
        for (int s : new int[]{-1, 1}) { road(PLANKS, 7, s * 160, 8, s * 160, 76); road(PLANKS, 3, s * 74, 8, s * 74, 74); }
        road(MAIN, 7, 0, -268, 0, -220, 14, -180, 0, -145, -10, -90, 0, -40, 0, -10, 0, 12);
        road(MAIN, 7, 0, 74, 8, 110, 0, 145, -12, 190, 0, 230, 0, 268);
        for (int s : new int[]{-1, 1}) {
            road(MAIN, 7, s * 52, -268, s * 90, -225, s * 150, -180, s * 150, -145, s * 168, -92, s * 176, -48, s * 192, -30, s * 160, -10, s * 160, 8);
            road(MAIN, 7, s * 160, 76, s * 158, 100, s * 150, 145, s * 140, 190, s * 90, 232, s * 52, 268);
            road(LANE, 5, s * 160, -10, s * 100, -18, s * 50, -10, 0, -6);
            road(LANE, 5, s * 150, -145, s * 226, -140, s * 252, -80, s * 240, -8, s * 244, 18);
            road(LANE, 5, s * 244, 70, s * 234, 100, s * 214, 150, s * 150, 190);
        }
        road(MAIN, 7, -150, -145, -90, -132, -50, -146, 0, -145, 50, -146, 90, -132, 150, -145);
        road(MAIN, 7, -160, 92, -90, 96, -40, 88, 0, 96, 40, 88, 90, 96, 160, 92);
        road(LANE, 5, -150, 145, -90, 158, -40, 146, 0, 145, 40, 146, 90, 158, 150, 145);
        // 浅瀬(両端の道を結ぶ)
        for (int x : new int[]{-244, 244}) {
            for (int z = 0; z <= 90; z++) for (int dx = -5; dx <= 5; dx++) {
                int zz = (int) river(x) - 45 + z, k = i(x + dx, zz);
                if (hf[k] < 63 && Math.abs(zz - river(x + dx)) < 24) { hf[k] = 63; paint(x + dx, zz, BANK); occ[k] |= ROAD; }
            }
            road(LANE, 5, x, 16, x, (int) river(x) - 22);
            road(LANE, 5, x, (int) river(x) + 22, x, 76);
        }
    }

    /** 中央の橋の屋根。車両が通れる高さを空ける */
    private void coveredBridge(int bx) {
        int zc = (int) river(bx), y = Math.max(64, deck[i(bx, zc)]);
        piece(bx - 8, zc - 17, bx + 8, zc + 17, c -> {
            Pen p = new Pen(c, bx, y, zc, 0, 3);
            for (int z = -15; z <= 15; z++) {
                for (int s : new int[]{-1, 1}) {
                    if (z % 5 == 0) { p.fill(s * 6, -5, z, s * 6, 7, z, Pal.of("stripped_dark_oak_log")); p.set(s * 5, 6, z, Pal.of("dark_oak_planks")); }
                    p.set(s * 6, 2 + Math.abs(Math.floorMod(z, 10) - 5) % 5, z, Pal.of("dark_oak_fence"));
                    for (int k = 0; k <= 6; k++) p.set(s * (7 - k), 7 + k / 2, z, k % 2 == 0 ? Pal.of("spruce_slab") : Pal.of("spruce_slab[type=top]"));
                }
                p.set(0, 10, z, Pal.of("dark_oak_planks"));
                if (z % 10 == 0) p.set(0, 9, z, House.LAMP);
            }
        });
    }

    private void cabin(int x, int z, int rot, int floors) {
        if (Math.abs(z - river(x)) < 23) return;            // 川の中には建てない
        int n = hash2(x, z), w = 9 + n % 4, d = 9 + n / 5 % 2;
        House.Style s = CABINS[n / 11 % 3];
        int dm = n / 37 % 6 == 0 ? 2 : n / 37 % 6 == 1 ? 1 : 0;
        site(null, x, z, w, d, rot, 1, p -> House.draw(p, w, d, floors, s, dm));
    }
    private void cabins(int[][] q) { for (int[] a : q) cabin(a[0], a[1], a[2], a.length > 3 ? a[3] : 1); }

    // ---- 製材所 ----
    private void sawmill() {
        paint(-186, -176, -112, -116, YARD);
        site("製材工場", -184, -176, 24, 34, 0, 1, p -> House.hall(p, 24, 34, 10, Pal.mix("spruce_planks*4", "stripped_spruce_log"), Pal.mix("cobblestone"), Pal.mix("dark_oak_planks*3", "spruce_planks"), true, true));
        site("製材工場", -114, -176, 18, 26, 0, 1, p -> House.hall(p, 18, 26, 8, Pal.mix("spruce_planks*4", "stripped_spruce_log"), Pal.mix("cobblestone"), Pal.mix("dark_oak_planks*3", "spruce_planks"), false, true));
        site("大鋸", -124, -118, 18, 9, 0, 1, Taiga::saw);
        site("木くず炉", -184, -118, 7, 7, 0, 1, p -> Props.chimney(p, 22, 2.6));
        site("製材事務所", -118, -200, 14, 10, 2, 1, p -> House.draw(p, 14, 10, 2, CABINS[1], 0));
        for (int[] a : new int[][]{{-164, -122, 0}, {-140, -124, 0}, {-136, -168, 1}, {-180, -144, 1}, {-106, -150, 1}, {-144, -196, 0}, {-168, -198, 0}})
            prop(a[0], a[1], 12, 6, a[2], Taiga::logs);
        prop(-130, -158, 3, 9, 1, p -> Props.truck(p, false)); prop(-170, -134, 3, 9, 0, p -> Props.truck(p, true));
        cabins(new int[][]{{-206, -162, 1}, {-206, -138, 1, 2}, {-206, -114, 1}, {-182, -208, 2}, {-120, -92, 0}, {-206, -186, 1}});
        scatter(26, -196, -186, -100, -106, 3, 3, Props::crates);
    }
    /** 積んだ丸太 12×6 */
    private static void logs(Pen p) {
        for (int y = 1; y <= 3; y++) for (int z = y - 1; z < 7 - y; z++) p.fill(p.rnd(z, y, 1, 2), y, z, 11 - p.rnd(z, y, 2, 2), y, z, LOG);
    }
    /** 丸太を送る台と大きな丸鋸 */
    private static void saw(Pen p) {
        p.fill(0, 1, 3, 17, 1, 5, Pal.of("smooth_stone")); p.fill(0, 2, 4, 6, 2, 4, LOG);
        for (int x = 4; x <= 14; x++) for (int y = 1; y <= 8; y++) { double d = Math.hypot(x - 9, y - 3); if (d < 4.6) p.set(x, y, 3, Pal.of(d > 3.8 ? "iron_bars" : d < 1 ? "black_concrete" : "light_gray_concrete")); }
        for (int x : new int[]{1, 16}) for (int z : new int[]{1, 7}) p.fill(x, 1, z, x, 7, z, Pal.of("spruce_log"));
        p.fill(0, 8, 0, 17, 8, 8, Pal.of("spruce_slab"));
    }

    // ---- 丸太の集積場 ----
    private void logyard() {
        paint(112, -176, 188, -116, YARD);
        for (int x : new int[]{112, 130, 170, 188}) for (int z : new int[]{-182, -164, -126, -108}) prop(x, z, 12, 6, rnd.nextInt(2) * 2, Taiga::logs);
        site("積み込み起重機", 184, -146, 14, 11, 0, 0, Works::gantry);
        site("運材倉庫", 122, -198, 22, 15, 2, 1, p -> House.hall(p, 22, 15, 8, Pal.mix("spruce_planks*3", "dark_oak_planks"), Pal.mix("cobblestone"), Pal.mix("deepslate_tiles"), true, false));
        site("運材倉庫", 180, -198, 22, 15, 2, 1, p -> House.hall(p, 22, 15, 8, Pal.mix("spruce_planks*3", "dark_oak_planks"), Pal.mix("cobblestone"), Pal.mix("deepslate_tiles"), false, true));
        site("飯場", 118, -92, 20, 11, 0, 1, p -> House.draw(p, 20, 11, 2, CABINS[0], 1));
        cabins(new int[][]{{206, -172, 3}, {206, -146, 3, 2}, {206, -120, 3}, {150, -218, 2}, {110, -114, 1}, {186, -96, 0}});
        for (int[] a : new int[][]{{134, -148, 0}, {166, -136, 1}, {150, -124, 0}, {140, -168, 1}}) prop(a[0], a[1], 3, 9, a[2], p -> Props.truck(p, p.rnd(1, 1, 1, 2) == 0));
        scatter(30, 104, -200, 196, -90, 3, 3, Props::crates); scatter(14, 104, -200, 196, -90, 1, 1, Taiga::stump);
    }

    // ---- 丸太小屋の村 ----
    private void village() {
        paint(-14, -20, 14, 8, YARD);
        cabins(new int[][]{{-18, -28, 2}, {18, -28, 2, 2}, {-36, -26, 2}, {36, -26, 2}, {-20, 8, 0, 2}, {20, 8, 0}, {-38, 10, 0}, {40, 8, 0, 2}, {-56, -30, 2}, {56, -30, 2},
                {-14, -50, 1}, {16, -54, 3, 2}, {-36, -48, 2}, {38, -48, 2}, {-58, -50, 1}, {60, -50, 3}, {-20, -68, 1}, {20, -72, 3}, {-58, 8, 0}, {62, 10, 0}, {-82, -32, 2}, {84, -32, 2, 2}, {-46, 76, 0}, {48, 74, 0}, {-22, 76, 0, 2}, {24, 74, 0}});
        site("村の集会所", -42, -70, 18, 12, 1, 1, p -> House.draw(p, 18, 12, 2, CABINS[1], 0));
        site("見張り櫓", 44, -72, 5, 5, 0, 1, p -> Props.tower(p, 10, "spruce"));
        prop(-10, -14, 5, 5, 0, Props::nest); prop(11, 1, 6, 2, 0, p -> Props.bags(p, 6)); prop(-12, 3, 3, 3, 0, Props::crates); prop(10, -16, 3, 6, 1, p -> Props.car(p, true));
        for (int[] a : new int[][]{{-28, -12, 1}, {28, -12, 3}, {-48, -12, 0}, {48, -14, 0}, {-30, -38, 0}, {30, -40, 0}}) prop(a[0], a[1], 9, 1, a[2], p -> fence(p, 9));
        scatter(24, -70, -60, 70, 20, 3, 3, Props::crates); scatter(16, -70, -60, 70, 20, 7, 3, Taiga::woodpile);
    }
    private static void fence(Pen p, int n) { for (int x = 0; x < n; x++) { p.set(x, 1, 0, Pal.of("cobblestone_wall")); if (x % 4 == 0) p.set(x, 2, 0, Pal.of("spruce_fence")); } }
    private static void woodpile(Pen p) { for (int x = 0; x < 7; x++) for (int y = 1; y <= 2; y++) p.set(x, y, 1, Pal.of("spruce_log[axis=z]")); p.set(0, 3, 1, Pal.of("spruce_slab")); }
    private static void stump(Pen p) { p.set(0, 1, 0, Pal.of("stripped_spruce_log")); }

    // ---- 地下発射施設 ----
    private void silos() {
        paint(-224, -36, -164, 20, CONC);
        int n = 0;
        for (int[] a : new int[][]{{-214, -30}, {-176, -34}, {-214, 14}, {-174, 14}}) { boolean open = n++ == 1; site("発射サイロ", a[0], a[1], 15, 15, 0, 0, p -> silo(p, open)); }
        // 山の下の地下指令所。東の坑口から入る
        bore(-262, -20, -234, 4, 67, 6, LINING, CONC);
        bore(-233, -12, -222, -4, 67, 5, LINING, CONC);
        piece(-264, -22, -221, 6, c -> {
            Pen p = new Pen(c, -262, 67, -20, 0, 5);
            for (int x = 2; x < 22; x += 4) { p.fill(x, 1, 1, x + 1, 1, 1, Pal.of("light_gray_concrete")); p.set(x, 2, 1, Pal.of("sea_lantern")); p.fill(x, 1, 23, x + 1, 2, 23, Pal.of("observer[facing=north]")); }
            for (int x : new int[]{8, 18}) for (int z : new int[]{7, 17}) p.fill(x, 1, z, x, 6, z, Pal.of("light_gray_concrete"));
            p.fill(12, 1, 10, 16, 1, 14, Pal.of("cyan_terracotta")); p.set(14, 2, 12, Pal.of("sea_lantern"));
            for (int[] a : new int[][]{{2, 6}, {2, 18}, {22, 5}}) Props.crates(p.at(a[0], 0, a[1], 0));
            for (int z = 7; z <= 17; z++) { boolean door = z >= 8 && z <= 16; for (int v = 1; v <= 7; v++) if (!door || v > 5) p.set(41, v, z, Pal.of(v == 6 ? "yellow_concrete" : "light_gray_concrete")); }
        });
        site("発射管制棟", -196, -68, 24, 14, 2, 1, p -> House.draw(p, 24, 14, 2, Styles.BUNKER, 0));
        site("警備詰所", -150, -40, 12, 10, 3, 1, p -> House.draw(p, 12, 10, 1, Styles.BUNKER, 0));
        site("兵舎", -224, -68, 18, 10, 2, 1, p -> House.draw(p, 18, 10, 2, Styles.BUNKER, 1));
        site("監視塔", -158, -62, 7, 7, 0, 1, Works::guard); site("監視塔", -232, 24, 7, 7, 0, 1, Works::guard); site("監視塔", -144, 14, 7, 7, 0, 1, Works::guard);
        for (int x = -232; x <= -150; x += 11) for (int z : new int[]{-50, 26}) prop(x, z, 9, 1, 0, p -> Props.wire(p, 9));
        for (int[] a : new int[][]{{-190, -28}, {-200, 8}, {-166, -12}, {-206, -10}}) prop(a[0], a[1], 6, 2, rnd.nextInt(4), p -> Props.hesco(p, 6, 2));
        scatter(20, -224, -40, -164, 22, 3, 3, Props::crates); scatter(8, -224, -44, -150, 24, 3, 9, p -> Props.truck(p, false));
    }
    /** サイロの蓋。縁は低いコンクリートで、open なら蓋が立ち、中の大型ミサイルの頭がのぞく */
    private static void silo(Pen p, boolean open) {
        p.cyl(7, 7, 6.6, 1, 1, Pal.mix("light_gray_concrete*3", "smooth_stone"), false);
        p.cyl(7, 7, 6.6, 2, 2, Pal.mix("smooth_stone_slab"), true);
        for (int x = 2; x <= 12; x++) for (int z = 2; z <= 12; z++) if (Math.hypot(x - 7, z - 7) < 5) p.set(x, 1, z, Pal.of(x == 7 ? "yellow_concrete" : open ? "black_concrete" : "gray_concrete"));
        if (!open) return;
        for (int x : new int[]{1, 13}) p.fill(x, 2, 3, x, 8, 11, Pal.mix("gray_concrete*3", "cyan_terracotta"));
        p.cyl(7, 7, 2, 2, 9, Pal.mix("white_concrete"), true);
        for (int k = 0; k < 4; k++) p.cyl(7, 7, 2 - k * 0.55, 10 + k, 10 + k, Pal.mix("red_concrete"), false);
    }

    // ---- 水車小屋 ----
    private void waterMill() {
        paint(170, -28, 214, 8, YARD);
        site("粉ひき小屋", 214, 2, 16, 14, 1, 1, p -> House.draw(p, 16, 14, 3, CABINS[2], 0));
        site("穀物蔵", 214, -28, 14, 18, 3, 1, p -> House.hall(p, 14, 18, 8, Pal.mix("spruce_planks"), Pal.mix("cobblestone*2", "stone_bricks"), Pal.mix("dark_oak_planks"), false, true));
        int zc = (int) river(208);
        piece(198, zc - 12, 220, zc + 12, c -> wheel(new Pen(c, 208, 66, zc, 0, 3)));
        mark(200, zc - 10, 216, zc + 10, PROP);
        cabins(new int[][]{{168, -46, 2}, {190, -50, 2, 2}, {214, -56, 2}, {138, -36, 1}, {134, -10, 1}, {214, 90, 3}, {190, 80, 0, 2}, {138, 78, 0}, {128, 18, 0}, {228, -70, 3}});
        scatter(16, 140, -40, 230, 14, 3, 3, Props::barrels); scatter(8, 140, -40, 230, 14, 7, 3, Taiga::woodpile);
    }
    /** 川に下ろした大きな水車(直径 17)と軸受け */
    private static void wheel(Pen p) {
        for (int x = -1; x <= 1; x++) for (int z = -9; z <= 9; z++) for (int y = -9; y <= 9; y++) {
            double d = Math.hypot(z, y), a = Math.atan2(y, z);
            boolean spoke = x == 0 && d < 8 && Math.abs(a / (Math.PI / 4) - Math.round(a / (Math.PI / 4))) * d < 0.6;
            if (d > 7.2 && d < 8.6) p.set(x, y + 3, z, Pal.of("spruce_planks")); else if (spoke) p.set(x, y + 3, z, Pal.of("stripped_dark_oak_log")); else if (d >= 8.6 && d < 9.6 && ((int) (a * 6 + 20)) % 3 == 0) p.set(x, y + 3, z, Pal.of("dark_oak_planks"));
        }
        for (int x : new int[]{-3, 3}) p.fill(x, -8, -1, x, 3, 1, Pal.of("cobblestone"));
        p.fill(-6, 3, 0, 6, 3, 0, Pal.of("stripped_dark_oak_log[axis=x]"));
    }

    // ---- 猟師の集落と監視の丘 ----
    private void hunters() {
        paint(-164, 132, -136, 158, YARD);
        cabins(new int[][]{{-174, 126, 1}, {-176, 164, 1, 2}, {-126, 126, 3, 2}, {-126, 166, 3}, {-150, 116, 0}, {-150, 176, 0, 2}, {-200, 140, 1}, {-204, 166, 1}, {-198, 114, 1}, {-106, 132, 3}, {-108, 178, 2}, {-180, 190, 0}, {-122, 200, 0}, {-196, 92, 0}, {-122, 78, 2}, {-198, 190, 0}, {-214, 210, 0}, {-164, 216, 2}});
        site("毛皮の倉", -184, 76, 14, 18, 2, 1, p -> House.hall(p, 14, 18, 8, Pal.mix("spruce_planks*3", "stripped_oak_log"), Pal.mix("mossy_cobblestone"), Pal.mix("dark_oak_planks"), true, false));
        site("鹿待ち櫓", -228, 150, 5, 5, 0, 1, p -> Props.tower(p, 8, "spruce"));
        for (int[] a : new int[][]{{-162, 130, 0}, {-138, 160, 2}, {-166, 156, 1}, {-134, 134, 3}}) prop(a[0], a[1], 7, 3, a[2], Taiga::woodpile);
        scatter(20, -200, 110, -100, 190, 3, 3, Props::crates); scatter(14, -210, 100, -96, 200, 9, 1, p -> fence(p, 9));
    }
    private void watchHill() {
        site("展望塔", 172, 124, 9, 9, 0, 1, p -> Works.control(p, 20));
        site("観測レーダー", 126, 128, 7, 7, 0, 2, Works::radar);
        site("中継所", 182, 160, 18, 11, 1, 1, p -> House.draw(p, 18, 11, 2, Styles.BUNKER, 0));
        site("中継所の宿舎", 122, 172, 18, 11, 3, 1, p -> House.draw(p, 18, 11, 2, CABINS[1], 1));
        for (int[] a : new int[][]{{112, 118}, {192, 190}}) site("鉄塔", a[0], a[1], 5, 5, 0, 1, p -> Props.pylon(p, 34));
        for (int[] a : new int[][]{{132, 122}, {170, 168}, {130, 160}}) site("陣地", a[0], a[1], 7, 7, 2, 0, Props::pillbox);
        cabins(new int[][]{{200, 112, 3}, {204, 140, 3, 2}, {150, 110, 0}, {108, 100, 0}, {196, 92, 0}, {214, 182, 3}, {170, 214, 2}, {118, 212, 2}, {100, 172, 1}, {198, 214, 0}});
        for (int k = 0; k < 16; k++) { double a = k * Math.PI / 8; prop(150 + (int) (32 * Math.cos(a)), 145 + (int) (30 * Math.sin(a)), 6, 2, k % 4 < 2 ? 1 : 0, p -> Props.hesco(p, 6, 2)); }
        scatter(18, 110, 110, 200, 190, 3, 3, Props::crates);
    }

    private void outposts() {
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (b != def.blue() && b != def.red())
            for (int t : new int[]{-1, 1}) { for (int k = -1; k <= 1; k += 2) { prop(b.x() + k * 6, b.z() + t * 11, 12, 6, 0, Taiga::logs); prop(b.x() + t * 11, b.z() + k * 6, 6, 2, 1, p -> Props.hesco(p, 6, 3)); } }
        // 森の中の小屋の集まり
        int[][] c = {{-62, -186}, {62, -188}, {-72, 190}, {66, 182}, {-80, -100}, {92, -96}, {-96, 60}, {104, 62}, {-60, 122}, {62, 124}, {-246, -176}, {250, -178}, {-250, 186}, {252, 188}, {-270, 64}, {272, -44},
                {-110, -246}, {118, -250}, {-112, 250}, {120, 252}};
        for (int[] a : c) {
            cabins(new int[][]{{a[0] - 10, a[1] - 8, 1}, {a[0] + 11, a[1] + 6, 3, 1 + rnd.nextInt(2)}});
            prop(a[0] + 4, a[1] - 6, 7, 3, rnd.nextInt(4), Taiga::woodpile); prop(a[0] - 6, a[1] + 8, 3, 3, 0, Props::crates);
        }
        for (int s : new int[]{-1, 1}) for (int[] a : new int[][]{{36, 118}, {122, 54}, {40, 210}, {216, 60}}) {
            prop(s * a[0], s * a[1], 7, 7, s > 0 ? 0 : 2, Props::pillbox);
            trench(YARD, BANK, s * (a[0] - 14), s * (a[1] + 10), s * a[0], s * (a[1] + 17), s * (a[0] + 14), s * (a[1] + 10));
        }
    }

    private void cover() {
        for (int[] road : new int[][]{{0, -260, 0, -40}, {0, 100, 0, 260}, {-150, -145, 150, -145}, {-160, 92, 160, 92}, {-150, -140, -192, -30}, {150, -140, 192, -30}, {-160, 80, -90, 232}, {160, 80, 90, 232}})
            along(18, 8, true, (x, z, r) -> { switch (rnd.nextInt(7)) { case 0 -> prop(x, z, 12, 6, r + 1 & 3, Taiga::logs); case 1 -> prop(x, z, 3, 9, r + 1 & 3, p -> Props.truck(p, true)); case 2 -> prop(x, z, 6, 2, r + 1 & 3, p -> Props.bags(p, 6)); case 3 -> prop(x, z, 5, 8, rnd.nextInt(4), Props::tank); case 4 -> prop(x, z, 5, 5, 0, Taiga::rock); case 5 -> prop(x, z, 7, 3, r + 1 & 3, Taiga::woodpile); default -> { } } }, road);
        for (int gz = -258; gz <= 258; gz += 15) for (int gx = -296; gx <= 296; gx += 15) {
            int x = gx + rnd.nextInt(-5, 6), z = gz + rnd.nextInt(-5, 6), k = rnd.nextInt(10), rot = rnd.nextInt(4);
            if (nearFlag(x, z, 14)) continue;
            switch (k) {
                case 0, 1 -> prop(x, z, 5, 5, rot, Taiga::rock);
                case 2 -> prop(x, z, 8, 1, rot, p -> { p.fill(0, 1, 0, 7, 1, 0, LOG); if (p.rnd(1, 1, 1, 2) == 0) p.set(2, 2, 0, Pal.of("moss_carpet")); });
                case 3 -> prop(x, z, 5, 5, rot, Props::nest);
                case 4 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                default -> { }
            }
        }
    }
    private static void rock(Pen p) { double q = 1.6 + p.rnd(1, 1, 1, 14) / 10.0; for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 1; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.3 + y * y * 0.8) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, Pal.mix("stone*2", "mossy_cobblestone*2", "andesite")); }

    /** 背の高い針葉樹。枝は頭より上から始まるので下を歩ける */
    private static void spruce(Pen p) {
        int hh = 10 + p.rnd(1, 1, 1, 8);
        short l = Pal.of("spruce_leaves");
        for (int y = 3; y <= hh; y++) {
            double r = 0.7 + (hh - y) * 2.4 / hh + (y % 3 == 0 ? 0.6 : y % 3 == 1 ? 0 : -0.3);
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (Math.hypot(x, z) <= r) p.soft(x, y, z, l);
        }
        p.fill(0, 1, 0, 0, hh - 1, 0, Pal.of("spruce_log")); p.set(0, hh, 0, l); p.set(0, hh + 1, 0, l);
    }

    /** 森。切り開いた所(旗・施設・道のそば)以外を木で埋める */
    private void forest() {
        for (int gz = -340; gz <= 340; gz += 7) for (int gx = -340; gx <= 340; gx += 7) {
            int x = gx + rnd.nextInt(-2, 3), z = gz + rnd.nextInt(-2, 3);
            double n = noise(x / 46.0, z / 46.0, 71);
            if (n < -0.38 || nearFlag(x, z, 22) || !free(x - 3, z - 3, x + 3, z + 3, ROAD | BUILD | CLEAR)) continue;
            prop(x, z, 1, 1, 0, Taiga::spruce);
        }
        scatter(140, -310, -270, 310, 270, 1, 1, Props::snag);
    }
}
