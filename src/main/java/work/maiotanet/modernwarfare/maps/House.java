package work.maiotanet.modernwarfare.maps;

/** 中に入れる建物。1階と各階、屋上(または屋根裏)まで階段で上がれる。y=0 が1階の床で、外の地面と同じ高さ */
public final class House {
    private House() {}

    /** 見た目の設定。win=窓の幅 gap=窓の間隔(柱から柱) pane=ガラスが残る割合% arcade=1階正面の引っ込み */
    public record Style(short[] wall, short[] base, short[] trim, short[] floor, short[] roof, String stair, short glass, int win, int gap, int pane,
                 boolean balcony, int arcade, boolean gable, String kind) {}

    public static final int FH = 4;
    public static final short LAMP = Pal.of("lantern[hanging=true]");
    public static final short[] RUBBLE = Pal.mix("cobblestone*3", "gravel*2", "andesite*2", "stone_brick_slab*2", "cobblestone_slab*2", "light_gray_concrete");

    public static short stair(String s, String facing) { return Pal.of(s + "_stairs[facing=" + facing + "]"); }
    public static short slabTop(String s) { return Pal.of(s + "_slab[type=top]"); }

    /** damage: 0=無傷 1=角が欠けた 2=大きく壊れた 3=廃墟 */
    public static void draw(Pen p, int w, int d, int floors, Style s, int damage) {
        int top = floors * FH, za = s.gable ? d - 4 : d - 2, zb = za - 1, mid = w / 2;
        p.air(-1, 1, -1, w, 3, d);
        if (s.arcade > 0) p.air(0, 1, -1, w - 1, 3, s.arcade);
        for (int f = 0; f < floors; f++) {
            int y = f * FH, z0 = f == 0 ? s.arcade : 0;
            p.fill(0, y, 0, w - 1, y, d - 1, s.floor);
            p.ring(0, y, 0, w - 1, y, d - 1, f == 0 ? s.base : s.trim);
            p.ring(0, y + 1, z0, w - 1, y + 3, d - 1, f == 0 ? s.base : s.wall);
            p.air(1, y + 1, z0 + 1, w - 2, y + 3, d - 2);
            for (int side = 0; side < 4; side++) windows(p, w, d, z0, y, f, side, s);
            rooms(p, w, d, z0, y, f, zb, s);
        }
        // 階段。偶数階は奥の列を右へ、奇数階は手前の列を左へ上がる
        short e = stair(s.stair, "east"), we = stair(s.stair, "west");
        if (s.gable) attic(p, w, d, top, s); else roof(p, w, d, top, floors, s);
        for (int f = 0; f < floors; f++) {
            int y = f * FH, z = f % 2 == 0 ? za : zb;
            p.air(1, y + 1, zb, 6, y + 3, za);
            if (f > 0) for (int x = f % 2 == 0 ? 3 : 2; x <= (f % 2 == 0 ? 5 : 4); x++) p.set(x, y, f % 2 == 0 ? zb : za, Pal.AIR);
            for (int x = 2; x <= 5; x++) {
                p.set(x, y + 4, z, Pal.AIR);
                p.set(x, y + (f % 2 == 0 ? x - 1 : 6 - x), z, f % 2 == 0 ? e : we);
            }
            p.set(1, y + 3, f % 2 == 0 ? zb : za, LAMP);
        }
        // 出入口
        if (s.arcade > 0) {
            for (int x = 2; x < w - 3; x += 5) { p.air(x, 1, s.arcade, Math.min(x + 2, w - 3), 3, s.arcade); }
            for (int x = 0; x < w; x += 5) p.fill(x, 1, 0, x, 3, 0, s.trim);
            p.fill(w - 1, 1, 0, w - 1, 3, 0, s.trim);
            for (int x = 2; x < w; x += 5) p.set(x, 3, 1, LAMP);
        } else {
            p.air(mid - 1, 1, 0, mid, 3, 0);
            if (!s.kind.equals("mud")) for (int x = mid - 2; x <= mid + 1; x++) p.set(x, 4, -1, slabTop(s.stair));
        }
        int bx = w >= 12 ? w - 5 : w - 3;
        p.air(bx, 1, d - 1, bx + 1, 2, d - 1);
        if (d >= 13) { p.air(w - 1, 1, d / 2 - 2, w - 1, 2, d / 2 - 1); }
        if (s.balcony) balconies(p, w, d, floors, s);
        if (s.kind.equals("shop")) signs(p, w, floors);
        if (s.kind.equals("mud")) mud(p, w, d, top);
        p.keepX = 7; p.keepZ = zb - 1;
        damage(p, w, d, top, damage);
    }

    private static void windows(Pen p, int w, int d, int z0, int y, int f, int side, Style s) {
        int len = side < 2 ? w : d;
        for (int i = 2; i + s.win <= len - 2 + 1; i += s.gap) {
            if (side >= 2 && i < z0 + 1) continue;
            boolean shut = p.rnd(i, y, side, 100) < 7, glass = p.rnd(i, y, side + 9, 100) < s.pane;
            for (int k = i; k < Math.min(i + s.win, len - 1); k++) for (int v = 2; v <= 3; v++) {
                int x = side < 2 ? k : side == 2 ? 0 : w - 1, z = side == 0 ? z0 : side == 1 ? d - 1 : k;
                if (shut) p.set(x, y + v, z, Pal.of("spruce_planks"));
                else p.set(x, y + v, z, glass ? s.glass : Pal.AIR);
            }
        }
    }

    /** 部屋の仕切り・家具・明かり */
    private static void rooms(Pen p, int w, int d, int z0, int y, int f, int zb, Style s) {
        int zw = zb - 1;                                   // 奥の廊下との境
        boolean hall = d - z0 >= 11 && !s.gable;
        for (int x = 6; x < w - 4; x += 7) {
            int q = Math.abs(x - w / 2) <= 1 ? w / 2 + 2 : x;
            int zd = z0 + 1 + (zw - z0) / 2 + p.rnd(x, f, 3, 2) - 1;
            for (int z = z0 + 1; z <= zw; z++) if (z != zd && z != zd + 1) p.fill(q, y + 1, z, q, y + 3, z, s.wall);
                else p.fill(q, y + 3, z, q, y + 3, z, s.wall);
        }
        if (hall) for (int x = 7; x < w - 1; x++) {
            boolean door = x % 7 == 2 || x % 7 == 3;
            for (int v = door ? 3 : 1; v <= 3; v++) p.mix(x, y + v, zw, s.wall);
        }
        for (int x = 3; x < w - 1; x += 7) for (int z = z0 + 3; z < d - 1; z += 6) p.soft(x, y + 3, z, LAMP);
        // 家具は壁ぎわだけ。出入口の前は空ける
        for (int z = z0 + 1; z <= zw - 1; z++) for (int x = 1; x < w - 1; x++) {
            boolean edge = x == 1 || x == w - 2 || z == zw - 1 && hall && x > 7;
            if (!edge && p.rnd(x, y, z, 100) >= 3) continue;
            if (Math.abs(x - w / 2) <= 2 && z < z0 + 4 || d >= 13 && Math.abs(z - d / 2) < 4 && x > w - 4 || x > w - 7 && z > d - 4) continue;
            int r = p.rnd(x, y + 1, z, 100);
            if (r > (edge ? 34 : 60) || !Pal.pass(p.get(x, y + 1, z))) continue;
            String b = switch (r % 9) {
                case 0 -> "bookshelf"; case 1 -> "barrel[facing=up]"; case 2 -> "crafting_table"; case 3 -> "spruce_slab[type=top]"; case 4 -> "oak_stairs[facing=south]";
                case 5 -> "smoker[facing=south]"; case 6 -> "brown_wool"; case 7 -> "decorated_pot[facing=north]"; default -> "chiseled_bookshelf[facing=south]"; };
            p.set(x, y + 1, z, Pal.of(b));
            if (r % 9 == 0) p.set(x, y + 2, z, Pal.of("bookshelf"));
        }
        for (int x = 2; x < w - 3; x += 7) if (p.rnd(x, y, 91, 3) > 0) for (int z = z0 + 3; z < zw - 1 && z < z0 + 5; z++)
            for (int k = 0; k < 3; k++) p.soft(x + k, y + 1, z, Pal.of(new String[]{"red_carpet", "brown_carpet", "cyan_carpet", "gray_carpet"}[p.rnd(x, y, 7, 4)]));
    }

    private static void roof(Pen p, int w, int d, int top, int floors, Style s) {
        p.fill(0, top, 0, w - 1, top, d - 1, s.roof);
        p.ring(0, top, 0, w - 1, top, d - 1, s.trim);
        p.ring(0, top + 1, 0, w - 1, top + 1, d - 1, s.wall);
        for (int x = 0; x < w; x += 4) { p.mix(x, top + 2, 0, s.trim); p.mix(x, top + 2, d - 1, s.trim); }
        for (int z = 0; z < d; z += 4) { p.mix(0, top + 2, z, s.trim); p.mix(w - 1, top + 2, z, s.trim); }
        // 階段の上の小屋
        int zl = d - 2, zr = d - 3;
        p.fill(0, top + 1, d - 1, 7, top + 3, d - 1, s.wall);
        p.fill(2, top + 1, zr - 1, 5, top + 3, zr - 1, s.wall);
        p.fill(0, top + 4, zr - 1, 7, top + 4, d - 1, s.trim);
        for (int x : new int[]{0, 7}) p.fill(x, top + 1, zr - 1, x, top + 3, zr - 1, s.wall);
        p.set(floors % 2 == 1 ? 6 : 1, top + 3, zl, LAMP);
        if (s.kind.equals("mud")) return;
        // 屋上の設備。伏せる場所にもなる
        for (int k = 0; k < 1 + w * d / 60; k++) {
            int x = 2 + p.rnd(k, 1, 3, Math.max(1, w - 6)), z = 2 + p.rnd(k, 2, 5, Math.max(1, d - 8));
            switch (p.rnd(k, 3, 7, 4)) {
                case 0 -> { p.fill(x, top + 1, z, x + 1, top + 1, z, Pal.of("light_gray_concrete")); p.fill(x, top + 2, z, x + 1, top + 2, z, Pal.of("iron_trapdoor[half=bottom]")); }
                case 1 -> { p.fill(x, top + 1, z, x, top + 4, z, Pal.of("iron_bars")); p.set(x, top + 5, z, Pal.of("lightning_rod")); }
                case 2 -> { if (s.kind.equals("white")) { p.fill(x, top + 1, z, x, top + 1, z + 1, Pal.of("iron_bars")); p.fill(x, top + 2, z, x + 1, top + 2, z + 1, Pal.of("white_concrete"));
                        p.set(x + 2, top + 1, z, Pal.of("daylight_detector")); p.set(x + 2, top + 1, z + 1, Pal.of("daylight_detector")); }
                    else p.fill(x, top + 1, z, x + 2, top + 1, z, Pal.of("smooth_stone")); }
                default -> { p.fill(x, top + 1, z, x + 1, top + 2, z + 1, Pal.of(s.kind.equals("shop") ? "light_blue_terracotta" : "light_gray_terracotta")); }
            }
        }
    }

    /** 切妻屋根。棟は x 方向。両端の窓から狙える */
    private static void attic(Pen p, int w, int d, int top, Style s) {
        p.fill(0, top, 0, w - 1, top, d - 1, s.floor);
        String[] rs = {"north", "south"};
        int half = (d + 1) / 2;
        for (int k = 0; k < half; k++) {
            for (int x : new int[]{0, w - 1}) for (int z = k; z <= d - 1 - k; z++) p.mix(x, top + 1 + k, z, s.wall);
            p.air(1, top + 1 + k, k + 1, w - 2, top + 1 + k, d - 2 - k);
            for (int x = -1; x <= w; x++) {
                if (d - 1 - k == k) { p.mix(x, top + 1 + k, k, s.roof); continue; }
                p.set(x, top + 1 + k, k, stair(Pal.base(Pal.name(s.roof[0])).replace("_planks", "").replace("bricks", "brick").replace("tiles", "tile"), rs[1]));
                p.set(x, top + 1 + k, d - 1 - k, stair(Pal.base(Pal.name(s.roof[0])).replace("_planks", "").replace("bricks", "brick").replace("tiles", "tile"), rs[0]));
            }
        }
        for (int x = -1; x <= w; x++) { p.set(x, top, -1, stairEave(s, "south")); p.set(x, top, d, stairEave(s, "north")); }
        for (int x : new int[]{0, w - 1}) p.air(x, top + 2, d / 2 - 1, x, top + 3, d / 2);
        p.set(w / 2, top + Math.min(half, 4), d / 2, LAMP);
        p.fill(w - 3, top + 1, d / 2 + 1, w - 3, top + half + 2, d / 2 + 1, s.base);   // 煙突
    }
    private static short stairEave(Style s, String f) { return stair(Pal.base(Pal.name(s.roof[0])).replace("_planks", "").replace("bricks", "brick").replace("tiles", "tile"), f); }

    private static void balconies(Pen p, int w, int d, int floors, Style s) {
        for (int f = 1; f < floors; f++) for (int i = 2; i + s.win <= w - 1; i += s.gap * 2) {
            int y = f * FH, x2 = Math.min(i + s.win, w - 2);
            boolean cloth = p.rnd(i, f, 5, 4) == 0;
            for (int side = 0; side < 2; side++) {
                int z = side == 0 ? -1 : d, zo = side == 0 ? -2 : d + 1;
                p.fill(i - 1, y, Math.min(z, zo), x2, y, Math.max(z, zo), s.trim);
                for (int x = i - 1; x <= x2; x++) p.set(x, y + 1, zo, cloth ? Pal.of("light_blue_terracotta") : s.kind.equals("white") ? Pal.of("white_stained_glass_pane") : Pal.of("iron_bars"));
                p.set(i - 1, y + 1, z, Pal.of("iron_bars")); p.set(x2, y + 1, z, Pal.of("iron_bars"));
                p.air(i, y + 1, side == 0 ? 0 : d - 1, i, y + 3, side == 0 ? 0 : d - 1);
            }
        }
    }

    private static final String[] NEON = {"red", "yellow", "light_blue", "lime", "orange", "magenta", "white", "cyan"};
    /** 商店街の看板。横長の帯と、道へ突き出す縦看板 */
    private static void signs(Pen p, int w, int floors) {
        for (int x = 0; x + 4 < w; x += 5) {
            String a = NEON[p.rnd(x, 1, 1, 8)], b = NEON[p.rnd(x, 2, 1, 8)];
            for (int k = 1; k < 5; k++) p.set(x + k, 4, -1, Pal.of((p.rnd(x + k, 4, 2, 3) == 0 ? b : a) + "_concrete"));
            if (p.rnd(x, 3, 1, 3) > 0) {
                int y = 5 + p.rnd(x, 4, 1, 2), n = Math.min(floors * FH - 1, y + 3 + p.rnd(x, 5, 1, 4));
                for (int v = y; v <= n; v++) for (int z = -2; z <= -1; z++) p.set(x + 1, v, z, Pal.of((v % 2 == 0 ? b : a) + (v == y || v == n ? "_concrete" : "_wool")));
                p.set(x + 1, y - 1, -2, Pal.of("ochre_froglight"));
            }
            if (p.rnd(x, 6, 1, 2) == 0) for (int k = 1; k < 4; k++) { p.set(x + k, 3, -1, Pal.of((k % 2 == 0 ? "white" : a) + "_wool_slab[type=top]")); }
            for (int f = 1; f < floors; f++) if (p.rnd(x, f, 8, 3) == 0) p.set(x + 4, f * FH + 1, -1, Pal.of("light_gray_concrete"));
        }
    }

    private static void mud(Pen p, int w, int d, int top) {
        for (int x = 2; x < w - 1; x += 3) { p.set(x, top - 1, -1, Pal.of("stripped_spruce_log[axis=z]")); p.set(x, top - 1, d, Pal.of("stripped_spruce_log[axis=z]")); }
        if (p.rnd(1, 1, 1, 2) == 0) {                       // 屋上の日よけ
            int x = w - 5, z = 1;
            for (int a : new int[]{x, x + 3}) for (int b : new int[]{z, z + 3}) p.fill(a, top + 1, b, a, top + 3, b, Pal.of("spruce_fence"));
            for (int a = x; a <= x + 3; a++) for (int b = z; b <= z + 3; b++) p.set(a, top + 4, b, Pal.of((a % 2 == 0 ? "red" : "white") + "_carpet"));
        }
    }

    /** 角や屋根を欠けさせ、足元にがれきを散らす。奥の左にある階段は残す */
    public static void damage(Pen p, int w, int d, int top, int level) {
        if (level <= 0) return;
        for (int k = 0; k < level + 1; k++) {
            int cx = (int) (w * (0.62 + p.rnd(k, 1, 1, 40) / 100.0)), cz = p.rnd(k, 2, 1, Math.max(1, (int) (d * 0.6))), cy = top - p.rnd(k, 3, 1, Math.max(1, top / 2 + 2)) + 2;
            double r = 3.5 + level + p.rnd(k, 4, 1, 25) / 10.0;
            p.carve(cx, cy, cz, r, 1);
            pile(p, cx, cz, (int) r + 1, w, d);
        }
        if (level >= 3) { p.carve(w / 2 + 2, top + 1, d / 3, Math.max(w, d) * 0.55, 3); pile(p, w / 2 + 1, d / 3, w / 2, w, d); }
    }

    public static void pile(Pen p, int cx, int cz, int r, int w, int d) {
        for (int z = cz - r; z <= cz + r; z++) for (int x = cx - r; x <= cx + r; x++) {
            double q = Math.hypot(x - cx, z - cz) / r;
            if (q > 1 || p.rnd(x, 9, z, 100) > 62 - q * 50 || x < -4 || z < -4 || x > w + 3 || z > d + 3) continue;
            p.soft(x, 1, z, Pal.pick(RUBBLE, p.wx(x, z), 1, p.wz(x, z)));
        }
    }

    /** 鉄骨の大きな平屋。前後に車両が入れる口、中2階の通路、天窓。broken で屋根が抜ける */
    public static void hall(Pen p, int w, int d, int hh, short[] wall, short[] base, short[] roof, boolean broken, boolean skylight) {
        short[] steel = Pal.mix("light_gray_concrete"), floor = Pal.mix("smooth_stone*6", "stone*2", "andesite*2", "light_gray_concrete_powder");
        p.fill(0, 0, 0, w - 1, 0, d - 1, floor);
        p.air(0, 1, 0, w - 1, hh + 3, d - 1);
        p.ring(0, 1, 0, w - 1, 2, d - 1, base);
        p.ring(0, 3, 0, w - 1, hh, d - 1, wall);
        for (int z = 0; z < d; z += 6) {
            p.fill(0, 1, z, 0, hh, z, steel); p.fill(w - 1, 1, z, w - 1, hh, z, steel);
            p.fill(1, hh, z, w - 2, hh, z, Pal.of("iron_bars"));
            if (z > 0 && z < d - 1) p.set(w / 2, hh - 1, z, LAMP);
        }
        int mid = w / 2;
        for (int x = 0; x < w; x++) {
            int up = Math.min(3, Math.min(x, w - 1 - x) / 3);
            for (int z = 0; z < d; z++) {
                boolean hole = broken && Plan.noise(p.wx(x, z) / 5.0, p.wz(x, z) / 5.0, 41) > 0.22;
                if (hole) continue;
                if (skylight && z % 6 == 3 && Math.abs(x - mid) > 1 && Math.abs(x - mid) < mid - 2) p.set(x, hh + 1 + up, z, Pal.of("light_blue_stained_glass"));
                else p.mix(x, hh + 1 + up, z, roof);
            }
            for (int v = hh + 1; v < hh + 1 + up; v++) { p.mix(x, v, 0, wall); p.mix(x, v, d - 1, wall); }
        }
        for (int z = 2; z < d - 3; z += 6) for (int k = 0; k < 3; k++) for (int x : new int[]{0, w - 1}) {
            boolean g = p.rnd(x, 5, z, 3) == 0;
            p.fill(x, 6, z + k, x, 7, z + k, g ? Pal.of("gray_stained_glass_pane") : Pal.AIR);
        }
        for (int z : new int[]{0, d - 1}) {
            p.air(mid - 3, 1, z, mid + 3, 5, z);
            p.fill(mid - 3, 6, z, mid + 3, 6, z, Pal.of("yellow_concrete"));
        }
        for (int x : new int[]{0, w - 1}) p.air(x, 1, d / 2, x, 3, d / 2 + 1);
        // 左の壁ぎわの通路(床は y=4)。奥から階段で上がる
        p.fill(1, 4, 1, 2, 4, d - 2, Pal.of("smooth_stone_slab[type=top]"));
        for (int z = 1; z < d - 1; z++) if (z < d - 7 || z > d - 3) p.set(3, 5, z, Pal.of("iron_bars"));
        p.fill(3, 4, 1, 3, 4, d - 2, Pal.of("smooth_stone_slab[type=top]"));
        for (int k = 0; k < 4; k++) { p.air(4, 1 + k, d - 6 + k, 5, 5 + k, d - 6 + k); }
        for (int k = 0; k < 4; k++) for (int z = d - 6; z <= d - 5; z++) p.set(7 - k, 1 + k, z, Pal.of("stone_brick_stairs[facing=west]"));
        p.set(3, 5, d - 6, Pal.AIR); p.set(3, 5, d - 5, Pal.AIR);
    }
}
