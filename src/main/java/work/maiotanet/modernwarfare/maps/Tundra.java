package work.maiotanet.modernwarfare.maps;

import java.util.List;
import java.util.function.Consumer;

/** 雪と氷の観測基地。西と東の本拠地の間に、北の滑走路跡、南の凍った湖、中央の観測所、レーダードーム群と雪に埋もれた居住棟 */
final class Tundra extends Plan {
    private static final Pave MAIN = new Pave(Pal.mix("light_gray_concrete*4", "andesite*2", "gravel"), Pal.mix("snow_block*2", "gravel", "light_gray_concrete_powder"), 1, Pal.of("orange_concrete"));
    private static final Pave LANE = new Pave(Pal.mix("gravel*3", "light_gray_concrete_powder*2", "andesite"), Pal.mix("snow_block*3", "gravel"), 1, (short) 0);
    private static final Pave RUNWAY = new Pave(Pal.mix("gray_concrete*5", "cyan_terracotta", "light_gray_concrete"), Pal.mix("snow_block", "light_gray_concrete"), 2, Pal.of("white_concrete"));
    private static final short[] SNOW = Pal.mix("snow_block*6", "powder_snow"), DRIFT = Pal.mix("snow_block"), ICE = Pal.mix("packed_ice*4", "blue_ice"), STEEL = Pal.mix("light_gray_concrete*3", "iron_block"),
            APRON = Pal.mix("light_gray_concrete*3", "smooth_stone*2", "andesite", "snow_block"), DECK = Pal.mix("smooth_stone*3", "polished_andesite");
    private static final int ICEY = 64;

    private static House.Style st(String wall, String band) {
        return new House.Style(Pal.mix(wall + "*7", "white_concrete"), Pal.mix("stone_bricks*3", "andesite"), Pal.mix(band), Pal.mix("spruce_planks*3", "smooth_stone"),
                Pal.mix("snow_block*4", "light_gray_concrete"), "stone_brick", Pal.of("light_blue_stained_glass_pane"), 2, 4, 55, false, 0, false, "panel");
    }
    private static final House.Style RED = st("red_concrete", "white_concrete"), ORANGE = st("orange_terracotta", "light_gray_concrete"), BLUE = st("light_blue_terracotta", "white_concrete"),
            GREY = st("light_gray_concrete", "orange_concrete");
    private static final House.Style[] MODULES = {RED, ORANGE, BLUE, GREY};

    static MapDef def() {
        List<MapDef.Flag> f = List.of(Maps.flag("A", "レーダー群", -150, -135, 24), Maps.flag("B", "雪の居住棟", -150, 135, 22), Maps.flag("C", "中央観測所", 0, 0, 22),
                Maps.flag("D", "通信アンテナ", 150, -135, 24), Maps.flag("E", "燃料集積所", 150, 135, 22),
                Maps.flag("F", "滑走路跡", 0, -188, 24), Maps.flag("G", "氷湖の調査船", 0, 185, 24));
        return Maps.def("tundra", "凍湖の観測基地", "雪原の観測基地。レーダードームと滑走路跡、雪に埋もれた居住棟、歩いて渡れる凍った湖と氷に閉ざされた調査船をめぐる、見通しの良い戦い", f, Maps.Edge.WEST, Maps.Edge.EAST,
                new MapDef.Base(-86, 38, 90, 7), new MapDef.Base(-80, -44, -90, 7), new MapDef.Base(86, -38, 90, 7), new MapDef.Base(80, 44, -90, 7),
                "西の雪原", "基地の中心", "東の施設群", 2500, false, "BLUE_ICE");
    }

    Tundra(MapDef d) { super(d, 56, "stone", 81001); }

    private static double lake(int x, int z) { return Math.hypot(x / 108.0, (z - 160) / 76.0) + 0.09 * noise(x / 23.0, z / 23.0, 5); }
    private static double pond(int x, int z) { return Math.hypot((Math.abs(x) - 236) / 34.0, (z + 196 * Math.signum(x)) / 26.0) + 0.1 * noise(x / 11.0, z / 11.0, 6); }

    @Override public double land(int x, int z) {
        double h = 66 + fbm(x, z, 80, 3, 11) * 2.4, az = Math.abs(z), ax = Math.abs(x);
        h += ease((az - 318) / 80) * (10 + 40 * ridge(x, z, 90, 4, 13)) + ease((ax - 372) / 60) * 24;
        h += 6 * bump(x, z, -232, -240, 50, 40) + 6 * bump(x, z, 232, 240, 50, 40) + 5 * bump(x, z, -240, 236, 46, 40) + 5 * bump(x, z, 240, -236, 46, 40);
        double q = Math.min(lake(x, z), pond(x, z));
        if (q < 1) h = ICEY + 0.3;
        else if (q < 1.3) h = ICEY + 0.3 + (h - ICEY) * ease((q - 1) / 0.3);
        return h;
    }

    @Override public void skin(int x, int z, int h, int slope, Skin s) {
        int r = Pal.hash(x, 9, z) % 1000;
        double n = noise(x / 26.0, z / 26.0, 41) + noise(x / 7.0, z / 7.0, 42) * 0.4;
        s.sub = Pal.of("dirt");
        if (Math.min(lake(x, z), pond(x, z)) < 1.03 && h <= ICEY) {
            s.sub = Pal.of("packed_ice");
            s.top = Pal.of(n > 0.55 ? "snow_block" : n < -0.6 ? "blue_ice" : n < -0.25 ? "ice" : "packed_ice");
            return;
        }
        if (slope > 1) { s.top = s.sub = Pal.of(r < 450 ? "stone" : r < 700 ? "packed_ice" : "snow_block"); return; }
        s.top = Pal.of(n > 0.85 ? "gravel" : n < -0.9 ? "packed_ice" : "snow_block");
        if (r < 9) s.deco = Pal.of("short_dry_grass"); else if (r < 11) s.deco = Pal.of("dead_bush");
    }

    @Override public void build() {
        prepare(66, 66, 66, 66, 66, 66, 66, 66, ICEY);
        flat(0, -222, 200, 16, 66, 20);
        roads();
        reserve();
        for (MapDef.Flag f : def.flags()) mark(f.x() - 6, f.z() - 6, f.x() + 6, f.z() + 6, CLEAR);
        radars();
        quarters();
        station();
        airstrip();
        antennas();
        depot();
        frozen();
        outposts();
        cover();
    }

    private void roads() {
        way(RUNWAY, 15, 8, 14, -196, -222, 196, -222);
        road(MAIN, 7, -268, 0, -200, 0, -120, -6, -60, 0, -22, 0);
        road(MAIN, 7, 22, 0, 60, 0, 120, 6, 200, 0, 268, 0);
        road(MAIN, 7, -268, -56, -232, -104, -190, -135, -150, -135, -100, -152, -50, -188, 0, -188, 50, -188, 100, -152, 150, -135, 190, -135, 232, -104, 268, -56);
        road(MAIN, 7, -268, 56, -232, 104, -190, 135, -150, 135, -110, 168, -60, 185, 0, 185, 60, 185, 110, 168, 150, 135, 190, 135, 232, 104, 268, 56);
        road(LANE, 7, 0, -186, 0, -120, 10, -60, 0, -22);
        road(LANE, 7, 0, 22, -10, 60, 0, 120, 0, 184);
        for (int s : new int[]{-1, 1}) {
            road(LANE, 7, s * 150, -135, s * 160, -70, s * 150, 0, s * 160, 70, s * 150, 135);
            road(LANE, 5, s * 62, 0, s * 70, -70, s * 112, -112, s * 150, -135);
            road(LANE, 5, s * 62, 0, s * 70, 56, s * 122, 80, s * 150, 135);
            road(LANE, 5, s * 232, -104, s * 262, -170, s * 196, -222);
            road(LANE, 5, s * 232, 104, s * 255, 190, s * 200, 252, s * 110, 268, 0, 262);
        }
    }

    // ---- レーダー群 ----
    private void radars() {
        int[][] q = {{-184, -168, 11}, {-118, -96, 9}, {-188, -96, 8}, {-116, -186, 8}, {-214, -190, 7}};
        for (int[] a : q) { int r = a[2]; site("レーダー", a[0], a[1], r * 2 + 1, r * 2 + 1, a[1] < -135 ? 2 : 0, 1, p -> Works.dome(p, r)); }
        site("大ドーム", -150, -176, 27, 27, 2, 1, Tundra::radome);
        site("管制室", -184, -120, 14, 11, 3, 1, p -> House.draw(p, 14, 11, 2, GREY, 0));
        site("受信棟", -118, -126, 13, 10, 3, 1, p -> House.draw(p, 13, 10, 2, BLUE, 0));
        for (int[] a : new int[][]{{-166, -108}, {-136, -110}, {-210, -150}}) site("回転レーダー", a[0], a[1], 7, 7, 0, 1, Works::radar);
    }

    /** 高い脚の上の大型レーダードーム。脚の間を通り抜けられ、階段で床へ上がれる */
    private static void radome(Pen p) {
        for (int x : new int[]{5, 13, 21}) for (int z : new int[]{5, 13, 21}) p.fill(x, 1, z, x + 1, 7, z + 1, STEEL);
        p.cyl(13, 13, 11.5, 8, 8, DECK, false);
        for (int y = 0; y <= 12; y++) {
            double q = Math.sqrt(144 - y * y);
            p.cyl(13, 13, Math.max(1, q), 9 + y, 9 + y, Pal.mix("white_concrete*4", "snow_block", "light_gray_concrete"), y < 12);
        }
        p.air(12, 9, 0, 14, 11, 3);
        for (int k = 0; k < 8; k++) for (int x = 12; x <= 14; x++) {
            p.fill(x, 1, -6 + k, x, k, -6 + k, DECK);
            p.set(x, k + 1, -6 + k, House.stair("stone_brick", "south"));
            p.air(x, k + 2, -6 + k, x, k + 5, -6 + k);
        }
        for (int[] a : new int[][]{{8, 8}, {18, 18}, {8, 18}, {18, 8}}) { p.set(a[0], 9, a[1], Pal.of("barrel[facing=up]")); p.set(a[0], 10, a[1], House.LAMP); }
        p.fill(13, 9, 13, 13, 14, 13, Pal.of("iron_bars"));
        p.fill(10, 9, 14, 16, 10, 14, Pal.of("light_gray_concrete"));
    }

    // ---- 雪に埋もれた居住棟 ----
    private void quarters() {
        int n = 0;
        for (int[] a : new int[][]{{-182, 110, 0}, {-182, 160, 2}, {-118, 108, 0}, {-120, 146, 2}, {-214, 150, 1}, {-182, 188, 2}, {-214, 186, 1}, {-182, 84, 0}, {-122, 82, 0}, {-214, 76, 1},
                {-148, 108, 0}, {-148, 165, 2}, {-118, 206, 2}, {-154, 212, 2}, {-112, 124, 3}, {-190, 224, 2}, {-126, 232, 0}, {-228, 160, 1}}) {
            House.Style s = MODULES[n % 4];
            int w = n % 3 == 0 ? 20 : 15, d = 10, fl = n % 5 == 0 ? 2 : 1, x = a[0], z = a[1], rot = a[2];
            if (site(null, x, z, w, d, rot, 1, p -> { House.draw(p, w, d, fl, s, 0); drift(p, w, d, fl); })) n++;
        }
        for (int[] a : new int[][]{{-166, 122}, {-134, 126}, {-166, 150}, {-132, 172}, {-200, 130}}) prop(a[0], a[1], 7, 4, 0, p -> mound(p, 7, 4));
    }

    /** 建物の片側に吹きだまりを寄せ、屋根にも雪を盛る */
    private static void drift(Pen p, int w, int d, int floors) {
        for (int z = 0; z < d; z++) {
            int v = 1 + p.rnd(0, 1, z / 2, 3);
            if (Math.abs(z - d / 2) <= 2) continue;
            for (int y = 1; y <= v; y++) p.mix(-1, y, z, DRIFT);
            if (v > 1) p.mix(-2, 1, z, DRIFT);
        }
        for (int x = 8; x < w - 1; x++) for (int z = 1; z < d - 4; z++) if (p.rnd(x / 2, 3, z / 2, 5) == 0) p.soft(x, floors * House.FH + 1, z, SNOW[0]);
    }
    private static void mound(Pen p, int w, int d) {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            int v = (int) Math.round(2.4 - Math.hypot((x - (w - 1) / 2.0) / (w / 2.0), (z - (d - 1) / 2.0) / (d / 2.0)) * 2);
            for (int y = 1; y <= v; y++) p.mix(x, y, z, DRIFT);
        }
    }

    // ---- 中央観測所 ----
    private void station() {
        paint(-22, -22, 22, 22, APRON);
        site("観測本館", -32, -30, 22, 15, 2, 1, p -> House.draw(p, 22, 15, 3, RED, 0));
        site("研究棟", 32, -30, 22, 15, 2, 1, p -> House.draw(p, 22, 15, 2, ORANGE, 1));
        site("食堂棟", -32, 30, 20, 13, 0, 1, p -> House.draw(p, 20, 13, 2, BLUE, 1));
        site("通信棟", 32, 30, 20, 13, 0, 1, p -> House.draw(p, 20, 13, 3, GREY, 0));
        site("気象塔", 26, -52, 9, 9, 0, 1, p -> Works.control(p, 16));
        site("発電棟", -42, 56, 14, 20, 1, 1, p -> House.hall(p, 14, 20, 8, Pal.mix("light_gray_concrete*3", "white_concrete"), Pal.mix("red_concrete"), Pal.mix("snow_block*3", "light_gray_concrete"), false, true));
        site("車庫", 42, 56, 15, 18, 3, 1, p -> House.hall(p, 15, 18, 8, Pal.mix("light_gray_concrete*3", "andesite"), Pal.mix("orange_concrete"), Pal.mix("snow_block*3", "gray_concrete"), true, false));
        int n = 0;
        for (int[] a : new int[][]{{-62, -28, 1}, {62, -28, 3}, {-60, 26, 1}, {60, 26, 3}, {-28, -68, 2}, {-52, -54, 2}, {56, -56, 2}, {26, 70, 0}, {-24, 90, 0}, {46, 90, 0}, {-48, -94, 2}, {44, -92, 2}, {-28, -126, 1}, {28, -122, 3}, {-28, 40, 0}}) {
            House.Style s = MODULES[n++ % 4];
            site(null, a[0], a[1], 13, 9, a[2], 1, p -> House.draw(p, 13, 9, 1 + p.rnd(1, 1, 1, 2), s, 0));
        }
        for (int[] a : new int[][]{{-12, -12, 0}, {12, -12, 0}, {-12, 12, 2}, {12, 12, 2}}) prop(a[0], a[1], 6, 2, a[2], p -> Props.bags(p, 6));
        prop(-14, 0, 3, 7, 0, p -> Props.container(p, 0, true)); prop(14, 3, 3, 9, 0, p -> Props.truck(p, false)); prop(0, -14, 3, 3, 0, Props::crates); prop(5, 14, 3, 3, 0, Props::barrels);
    }

    // ---- 滑走路跡 ----
    private void airstrip() {
        paint(-86, -209, 86, -172, APRON);
        int n = 0;
        for (int x : new int[]{-150, -96, -46, 46, 96, 150}) {
            boolean broken = n++ % 3 == 1;
            site("格納庫", x, -256, 26, 24, 2, 1, p -> House.hall(p, 26, 24, 9, Pal.mix("light_gray_concrete*3", "light_gray_terracotta"), Pal.mix("orange_terracotta"), Pal.mix("snow_block*2", "cyan_terracotta"), broken, true));
        }
        site("管制塔", 30, -168, 9, 9, 0, 1, p -> Works.control(p, 14));
        site("待合棟", -34, -164, 18, 11, 0, 1, p -> House.draw(p, 18, 11, 2, GREY, 2));
        site("整備室", -66, -160, 12, 10, 0, 1, p -> House.draw(p, 12, 10, 1, ORANGE, 1));
        site("整備室", 62, -162, 12, 10, 0, 1, p -> House.draw(p, 12, 10, 1, BLUE, 2));
        site("輸送機", -228, -222, 31, 34, 1, 0, p -> Works.plane(p, "red"));
        site("輸送機", 108, -186, 31, 34, 3, 0, p -> Works.plane(p, "orange"));
        for (int x = -180; x <= 180; x += 24) { prop(x, -209, 1, 1, 0, p -> { p.set(0, 1, 0, Pal.of("andesite_wall")); p.set(0, 2, 0, Pal.of("end_rod")); }); prop(x, -236, 1, 1, 0, p -> { p.set(0, 1, 0, Pal.of("andesite_wall")); p.set(0, 2, 0, Pal.of("end_rod")); }); }
        for (int[] a : new int[][]{{-18, -204}, {18, -204}, {-24, -176}, {20, -174}, {72, -196}, {-88, -196}}) prop(a[0], a[1], 3, 7, 1, p -> Props.container(p, 0, true));
        scatter(30, -110, -212, 110, -166, 3, 3, Props::crates); scatter(14, -190, -245, 190, -236, 3, 3, Props::barrels);
    }

    // ---- 通信アンテナ ----
    private void antennas() {
        site("大型アンテナ", 150, -176, 25, 15, 2, 1, Tundra::dish);
        site("大型アンテナ", 205, -175, 25, 15, 2, 1, Tundra::dish);
        for (int[] a : new int[][]{{118, -176}, {182, -112}, {120, -92}, {208, -124}, {100, -122}, {176, -206}}) site("鉄塔", a[0], a[1], 5, 5, 0, 1, p -> Props.pylon(p, 30));
        int n = 0;
        for (int[] a : new int[][]{{126, -154, 1}, {176, -152, 3}, {126, -116, 1}, {176, -88, 3}, {128, -68, 1}, {188, -66, 3}, {214, -96, 3}, {106, -196, 2}, {128, -204, 2}, {212, -148, 3}}) {
            House.Style s = n++ % 2 == 0 ? GREY : BLUE;
            site(null, a[0], a[1], 14, 10, a[2], 1, p -> House.draw(p, 14, 10, 1 + p.rnd(1, 1, 1, 2), s, p.rnd(2, 1, 1, 4) == 0 ? 1 : 0));
        }
        scatter(14, 100, -190, 215, -70, 6, 2, p -> Props.hesco(p, 6, 2)); scatter(12, 100, -190, 215, -70, 3, 7, p -> Props.container(p, 0, true));
    }

    /** 斜め上を向いたおわん形のアンテナ。台座の中へ入れる */
    private static void dish(Pen p) {
        p.ring(8, 1, 4, 16, 4, 12, STEEL); p.fill(8, 5, 4, 16, 5, 12, DECK); p.air(11, 1, 4, 13, 3, 4); p.air(11, 1, 12, 13, 3, 12); p.set(12, 4, 8, House.LAMP);
        p.fill(11, 6, 8, 13, 11, 10, STEEL);
        for (int x = 0; x < 25; x++) for (int y = 0; y < 17; y++) {
            double d = Math.hypot(x - 12, (y - 8) * 1.25);
            if (d > 11.5) continue;
            int z = 9 - (int) (d * d / 30) - (y - 8) / 3;
            p.set(x, y + 9, z, Pal.of(d > 10.3 ? "light_gray_concrete" : "white_concrete"));
        }
        for (int k = 0; k < 7; k++) p.set(12, 16 - k / 3, 8 - k, Pal.of("iron_bars"));
        p.set(12, 14, 1, Pal.of("sea_lantern"));
    }

    // ---- 燃料集積所 ----
    private void depot() {
        paint(120, 112, 180, 158, APRON);
        for (int[] a : new int[][]{{120, 108}, {120, 162}, {182, 108}, {184, 168}, {214, 160}, {150, 98}}) site("燃料槽", a[0], a[1], 13, 13, 0, 1, p -> Props.oilTank(p, 6, 8, a[0] > 150 ? "orange" : "white", a[0] == 184));
        site("給油管理棟", 150, 172, 16, 11, 0, 1, p -> House.draw(p, 16, 11, 2, ORANGE, 0));
        site("倉庫", 214, 126, 15, 22, 3, 1, p -> House.hall(p, 15, 22, 8, Pal.mix("light_gray_concrete*3", "brown_terracotta"), Pal.mix("red_concrete"), Pal.mix("snow_block*3", "gray_concrete"), true, false));
        site("倉庫", 120, 66, 15, 22, 1, 1, p -> House.hall(p, 15, 22, 8, Pal.mix("light_gray_concrete*3", "white_concrete"), Pal.mix("blue_concrete"), Pal.mix("snow_block*3", "gray_concrete"), false, true));
        draw(124, 66, 119, 30, 4, 0, 2, p -> Works.pipes(p, 30));
        int n = 0;
        for (int[] a : new int[][]{{178, 70, 0}, {196, 92, 3}, {186, 196, 0}, {214, 198, 0}, {128, 202, 2}, {156, 204, 2}, {112, 92, 1}, {232, 196, 3}, {122, 140, 1}, {186, 148, 3}}) {
            House.Style s = MODULES[n++ % 4];
            site(null, a[0], a[1], 13, 9, a[2], 1, p -> House.draw(p, 13, 9, 1, s, p.rnd(2, 1, 1, 4) == 0 ? 2 : 0));
        }
        scatter(30, 112, 90, 220, 190, 3, 3, Props::barrels); scatter(14, 112, 90, 220, 190, 3, 7, p -> Props.container(p, 0, true)); scatter(8, 112, 90, 220, 190, 3, 9, p -> Props.truck(p, true));
    }

    // ---- 凍った湖 ----
    private void frozen() {
        site("調査船", -46, 142, 62, 15, 0, 0, Tundra::ship);
        for (int[] a : new int[][]{{34, 112}, {60, 140}, {-62, 208}, {66, 206}, {-30, 222}, {34, 224}}) site(null, a[0], a[1], 9, 7, a[1] > 180 ? 0 : 2, 0, p -> House.draw(p, 9, 7, 1, ORANGE, 0));
        for (int k = 0; k < 110; k++) {
            int x = rnd.nextInt(-100, 101), z = rnd.nextInt(88, 232), t = rnd.nextInt(5);
            if (lake(x, z) > 0.95) continue;
            switch (t) {
                case 0, 1 -> prop(x, z, 5, 4, rnd.nextInt(4), Tundra::floe);
                case 2 -> prop(x, z, 3, 3, 0, Props::crates);
                case 3 -> prop(x, z, 6, 2, rnd.nextInt(4), p -> Props.bags(p, 6));
                default -> prop(x, z, 7, 4, rnd.nextInt(4), p -> mound(p, 7, 4));
            }
        }
    }
    /** 氷の上へ押し上げられた氷塊 */
    private static void floe(Pen p) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 4; z++) {
            int v = p.rnd(x / 2, 2, z / 2, 4) - (x == 0 || x == 4 ? 1 : 0);
            for (int y = 1; y <= v; y++) p.mix(x, y, z, ICE);
        }
    }
    /** 氷に閉ざされた調査船。x 方向に 62。氷の穴から甲板へ上がれる */
    private static void ship(Pen p) {
        for (int x = 0; x < 62; x++) {
            int in = x < 12 ? (12 - x) * 6 / 12 : x > 57 ? x - 57 : 0;
            for (int z = in; z < 15 - in; z++) {
                boolean e = z == in || z == 14 - in || x == 0 || x == 61;
                p.fill(x, 1, z, x, 3, z, Pal.mix("red_concrete"));
                if (e) { p.set(x, 4, z, Pal.of("black_concrete")); if (x % 4 != 2) p.set(x, 6, z, Pal.of("iron_bars")); }
                p.mix(x, 5, z, Pal.mix("spruce_planks*3", "snow_block"));
                if (e) p.set(x, 4, z, Pal.of("black_concrete"));
                if (!e) p.air(x, 1, z, x, 4, z);
            }
        }
        for (int x : new int[]{20, 38}) { p.air(x, 1, 0, x + 2, 3, 2); p.air(x, 1, 12, x + 2, 3, 14); }
        for (int k = 0; k < 5; k++) for (int z = 11; z <= 12; z++) { p.set(26 + k, 1 + k, z, House.stair("spruce", "east")); p.air(26 + k, 2 + k, z, 26 + k, 5 + k, z); }
        p.ring(40, 6, 3, 54, 9, 11, Pal.mix("white_concrete")); p.fill(40, 10, 3, 54, 10, 11, Pal.of("light_gray_concrete"));
        p.fill(40, 8, 3, 54, 8, 3, Pal.of("light_blue_stained_glass")); p.fill(40, 8, 11, 54, 8, 11, Pal.of("light_blue_stained_glass"));
        p.air(40, 6, 6, 40, 8, 8); p.air(54, 6, 6, 54, 8, 8); p.set(47, 9, 7, House.LAMP);
        p.fill(46, 11, 7, 46, 18, 7, Pal.of("light_gray_concrete")); p.fill(46, 16, 3, 46, 16, 11, Pal.of("iron_bars"));
        p.fill(10, 6, 7, 10, 16, 7, Pal.of("orange_concrete")); for (int k = 0; k < 12; k++) p.set(11 + k, 16 - k / 2, 7, Pal.of("iron_bars"));
        for (int x = 14; x < 36; x += 7) for (int z : new int[]{3, 9}) { p.fill(x, 6, z, x + 2, 7, z + 1, Pal.mix("barrel[facing=up]*2", "spruce_planks")); }
        p.fill(4, 1, 7, 4, 4, 7, Pal.of("ladder[facing=east]"));
    }

    // ---- 途中の拠点と小屋 ----
    private void outposts() {
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()}) if (b != def.blue() && b != def.red())
            for (int t : new int[]{-1, 1}) { for (int k = -1; k <= 1; k += 2) { prop(b.x() + k * 6, b.z() + t * 11, 8, 2, 0, p -> Props.hesco(p, 8, 3)); prop(b.x() + t * 11, b.z() + k * 6, 6, 2, 1, p -> Props.hesco(p, 6, 3)); } prop(b.x() + t * 17, b.z(), 5, 7, 0, p -> Props.tent(p, "white")); }
        // 観測小屋の集まり。旗と旗の間に置く
        int[][] c = {{-74, -130}, {74, -130}, {-84, 126}, {92, 130}, {-104, -40}, {104, -40}, {-104, 40}, {104, 40}, {-200, -48}, {200, -48}, {-200, 48}, {200, 48},
                {-232, -150}, {232, 150}, {-240, 112}, {240, -112}, {-60, -298}, {70, 270}, {-70, -100}, {80, -100}, {-84, 62}, {86, 70}, {-244, -96}, {244, 96}, {-168, 262}, {168, -290}, {-222, -266}, {220, 268}};
        int n = 0;
        for (int[] a : c) {
            for (int[] o : new int[][]{{-10, -8, 1}, {11, -6, 3}, {-2, 12, 0}}) {
                House.Style s = MODULES[n++ % 4];
                site(null, a[0] + o[0], a[1] + o[1], 11, 9, o[2], 1, p -> { House.draw(p, 11, 9, 1 + p.rnd(1, 1, 1, 3) / 2, s, p.rnd(2, 1, 1, 5) == 0 ? 2 : 0); drift(p, 11, 9, 1); });
            }
            prop(a[0] + 2, a[1] - 2, 3, 3, 0, Props::crates); prop(a[0] + 12, a[1] + 12, 3, 6, rnd.nextInt(4), p -> Props.car(p, true));
        }
        for (int s : new int[]{-1, 1}) for (int[] a : new int[][]{{46, 66}, {120, 40}, {216, 30}, {60, 140}}) {
            prop(s * a[0], -s * a[1], 7, 7, s > 0 ? 3 : 1, Props::pillbox);
            trench(Pal.mix("gravel", "coarse_dirt"), DRIFT, s * (a[0] + 16), -s * (a[1] + 14), s * (a[0] + 26), -s * a[1], s * (a[0] + 16), -s * (a[1] - 14));
        }
    }

    private void cover() {
        for (int k = 0; k < 130; k++) crater(rnd.nextInt(-260, 261), rnd.nextInt(-200, 80), rnd.nextInt(2, 4), Pal.mix("snow_block*2", "gravel", "coarse_dirt"));
        for (int gz = -304; gz <= 304; gz += 11) for (int gx = -262; gx <= 262; gx += 11) {
            int x = gx + rnd.nextInt(-4, 5), z = gz + rnd.nextInt(-4, 5), k = rnd.nextInt(13), rot = rnd.nextInt(4);
            if (nearFlag(x, z, 14) || lake(x, z) < 1.05) continue;
            switch (k) {
                case 0, 1, 2 -> prop(x, z, 7, 4, rot, p -> mound(p, 7, 4));
                case 3 -> prop(x, z, 9, 1, rot, p -> { for (int i = 0; i < 9; i++) for (int y = 1; y <= 1 + p.rnd(i / 3, 1, 1, 2); y++) p.mix(i, y, 0, DRIFT); });
                case 4 -> prop(x, z, 5, 4, rot, Tundra::floe);
                case 5 -> prop(x, z, 5, 5, rot, Tundra::rock);
                case 6 -> prop(x, z, 3, 7, rot, p -> Props.container(p, 0, p.rnd(1, 1, 1, 2) == 0));
                case 7 -> prop(x, z, 1, 1, 0, Props::snag);
                case 8, 10 -> { if (noise(x / 60.0, z / 60.0, 71) > -0.1) for (int j = 0; j < 5; j++) prop(x + rnd.nextInt(-6, 7), z + rnd.nextInt(-6, 7), 1, 1, 0, Props::cypress); }
                case 11 -> prop(x, z, 5, 5, rot, Props::nest);
                case 9 -> prop(x, z, 6, 2, rot, p -> Props.bags(p, 6));
                default -> { }
            }
        }
        scatter(22, -250, -200, 250, 240, 5, 8, Props::tank); scatter(30, -250, -200, 250, 80, 3, 3, Props::hedgehog);
        along(34, 7, false, (x, z, r) -> prop(x, z, 1, 1, r, Props::pole), -266, 0, -30, 0);
        along(34, 7, false, (x, z, r) -> prop(x, z, 1, 1, r, Props::pole), 30, 0, 266, 0);
    }

    private static void rock(Pen p) { double q = 1.6 + p.rnd(1, 1, 1, 14) / 10.0; for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 1; y < 5; y++) if (Math.sqrt((x - 2) * (x - 2) + (z - 2) * (z - 2) * 1.3 + y * y * 0.8) < q + p.rnd(x, y, z, 5) / 10.0) p.mix(x, y, z, Pal.mix("stone*3", "andesite", "snow_block")); }
}
