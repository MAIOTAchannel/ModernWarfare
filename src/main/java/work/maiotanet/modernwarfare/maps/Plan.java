package work.maiotanet.modernwarfare.maps;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.Consumer;

/** 地図1枚の配置計画。高さ・地表・占有の格子と、チャンクごとに描く部品の一覧。作った後は読むだけ */
public abstract class Plan {
    public static final int R = 480, N = R * 2;
    /** 占有の印。CLEAR は旗・出撃地点・車両置き場 */
    public static final int ROAD = 1, BUILD = 2, CLEAR = 4, PROP = 8, FIELD = 16;

    private record Piece(int x1, int z1, int x2, int z2, Consumer<Canvas> draw) {}
    /** 地表の材料。deco は地面の上の草など */
    public static final class Skin { public short top, sub, deco; }

    public final MapDef def;
    public final SplittableRandom rnd;
    public final float[] hf = new float[N * N];
    public final short[] h = new short[N * N], top = new short[N * N], sub = new short[N * N], deco = new short[N * N], walk = new short[N * N];
    public final byte[] occ = new byte[N * N];
    /** 橋の床の高さと材料(0=橋ではない)、海抜と別の水面の高さ(0=なし) */
    public final short[] deck = new short[N * N], deckTop = new short[N * N], pool = new short[N * N];
    public final int sea;
    public final short rock;
    public final List<String> skipped = new ArrayList<>();
    /** 建てた建物の範囲(検査用): x1,z1,x2,z2,床の高さ */
    public final Map<int[], String> built = new java.util.LinkedHashMap<>();
    private final List<Piece> pieces = new ArrayList<>();
    private final Map<Long, List<Piece>> index = new HashMap<>();

    public Plan(MapDef def, int sea, String rock, long seed) {
        this.def = def; this.sea = sea; this.rock = Pal.of(rock); rnd = new SplittableRandom(seed);
        for (int z = -R; z < R; z++) for (int x = -R; x < R; x++) hf[i(x, z)] = (float) land(x, z);
        Arrays.fill(walk, Short.MIN_VALUE);
        build();
        for (int k = 0; k < h.length; k++) h[k] = (short) Math.round(hf[k]);
        Skin s = new Skin();
        for (int z = -R; z < R; z++) for (int x = -R; x < R; x++) {
            int k = i(x, z);
            if (top[k] != 0) continue;
            s.top = s.sub = s.deco = 0;
            skin(x, z, h[k], slope(x, z), s);
            top[k] = s.top; sub[k] = s.sub;
            if (deco[k] == 0 && (occ[k] & (ROAD | BUILD | CLEAR)) == 0 && h[k] >= sea) deco[k] = s.deco;
        }
        for (Piece p : pieces)
            for (int cz = p.z1 - 1 >> 4; cz <= p.z2 + 1 >> 4; cz++) for (int cx = p.x1 - 1 >> 4; cx <= p.x2 + 1 >> 4; cx++)
                index.computeIfAbsent((long) cx << 32 | cz & 0xffffffffL, k -> new ArrayList<>()).add(p);
        pieces.clear();
    }

    /** 手を加える前の地形の高さ。どの座標でも呼べる */
    public abstract double land(int x, int z);
    public abstract void skin(int x, int z, int h, int slope, Skin s);
    /** 道・建物・小物を置く。乱数は rnd だけを使う */
    public abstract void build();

    public static int i(int x, int z) { return (z + R) * N + x + R; }
    public static boolean in(int x, int z) { return x >= -R && z >= -R && x < R && z < R; }
    public int y(int x, int z) { return in(x, z) ? Math.round(hf[i(x, z)]) : (int) Math.round(land(x, z)); }
    public int slope(int x, int z) {
        int a = y(x, z);
        return Math.max(Math.max(Math.abs(y(x + 1, z) - a), Math.abs(y(x - 1, z) - a)), Math.max(Math.abs(y(x, z + 1) - a), Math.abs(y(x, z - 1) - a)));
    }

    // ---- 描画 ----

    public Canvas render(int cx, int cz) {
        Canvas c = new Canvas(cx, cz);
        Skin s = new Skin();
        for (int z = 0; z < Canvas.W; z++) for (int x = 0; x < Canvas.W; x++) {
            int wx = c.x0 + x, wz = c.z0 + z, y;
            if (in(wx, wz)) { int k = i(wx, wz); y = h[k]; s.top = top[k]; s.sub = sub[k]; s.deco = deco[k]; }
            else {
                y = (int) Math.round(land(wx, wz));
                s.top = s.sub = s.deco = 0;
                skin(wx, wz, y, slope(wx, wz), s);
                if (y < sea) s.deco = 0;
            }
            y = Math.clamp(y, Canvas.Y0 + 4, Canvas.Y0 + Canvas.H - 40);
            int o = (z * Canvas.W + x) * Canvas.H - Canvas.Y0;
            c.b[o + Canvas.Y0] = Pal.BEDROCK;
            Arrays.fill(c.b, o + Canvas.Y0 + 1, o + y - 2, rock);
            c.b[o + y - 2] = c.b[o + y - 1] = s.sub;
            c.b[o + y] = s.top;
            int wet = in(wx, wz) && pool[i(wx, wz)] > 0 ? pool[i(wx, wz)] : sea;
            if (y < wet) Arrays.fill(c.b, o + y + 1, o + wet + 1, Pal.WATER);
            else if (s.deco != 0) { c.b[o + y + 1] = s.deco; if (Pal.upper(s.deco) >= 0) c.b[o + y + 2] = Pal.upper(s.deco); }
        }
        for (int z = 0; z < Canvas.W; z++) for (int x = 0; x < Canvas.W; x++) bridge(c, c.x0 + x, c.z0 + z);
        List<Piece> l = index.get((long) cx << 32 | cz & 0xffffffffL);
        if (l != null) for (Piece p : l) p.draw.accept(c);
        c.link();
        return c;
    }

    private static final short BEAM = Pal.of("smooth_stone"), RAIL = Pal.of("stone_brick_wall"), PIER = Pal.of("stone_bricks");
    private void bridge(Canvas c, int x, int z) {
        if (!in(x, z) || deck[i(x, z)] == 0) return;
        int k = i(x, z), y = deck[k];
        c.set(x, y, z, deckTop[k]); c.set(x, y - 1, z, BEAM);
        boolean edge = false;
        for (int[] a : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int q = i(x + a[0], z + a[1]); if ((occ[q] & ROAD) == 0) edge = true; }
        if (edge) c.set(x, y + 1, z, RAIL);
        if (Math.floorMod(x, 9) < 2 && Math.floorMod(z, 9) < 2) for (int v = h[k]; v < y - 1; v++) c.set(x, v, z, PIER);
    }

    /** チャンク内 16×16 の歩ける高さ */
    public short[] surface(Canvas c) {
        short[] r = new short[256];
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            int wx = c.x0 + 1 + x, wz = c.z0 + 1 + z;
            int y = !in(wx, wz) ? y(wx, wz) : walk[i(wx, wz)] != Short.MIN_VALUE ? walk[i(wx, wz)] : h[i(wx, wz)];
            r[z * 16 + x] = (short) stand(c, wx, y, wz);
        }
        return r;
    }

    private static int stand(Canvas c, int x, int y, int z) {
        int top = Canvas.Y0 + Canvas.H - 3, wet = -1;
        while (y > Canvas.Y0 && Pal.pass(c.get(x, y, z))) y--;
        for (int k = y; k < top; k++) {
            short s = c.get(x, k, z);
            if (Pal.solid(s) && Pal.pass(c.get(x, k + 1, z)) && Pal.pass(c.get(x, k + 2, z))) return k;
            if (!Pal.solid(s) && !Pal.pass(s) && Pal.pass(c.get(x, k + 1, z)) && wet < 0) wet = k;
            if (wet > 0 && k > wet + 1) return wet;
        }
        return wet > 0 ? wet : y;
    }

    // ---- 地形 ----

    public static double ease(double t) { t = Math.clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    /** 中心と半幅で指定した長方形を高さ y に均し、blend ブロックかけて元の地形へつなぐ */
    public void flat(int cx, int cz, int hx, int hz, double y, int blend) {
        int m = blend + 1;
        for (int z = cz - hz - m; z <= cz + hz + m; z++) for (int x = cx - hx - m; x <= cx + hx + m; x++) {
            if (!in(x, z)) continue;
            double d = Math.hypot(Math.max(0, Math.abs(x - cx) - hx), Math.max(0, Math.abs(z - cz) - hz));
            if (d > blend) continue;
            int k = i(x, z);
            hf[k] = (float) (y + (hf[k] - y) * ease(d / (blend + 1)));
        }
    }

    /** 旗や出撃地点の周りを平らにして空けておく */
    public void clear(int cx, int cz, int hx, int hz, double y, int blend) {
        flat(cx, cz, hx, hz, y, blend);
        mark(cx - hx, cz - hz, cx + hx, cz + hz, CLEAR);
    }

    public void mark(int x1, int z1, int x2, int z2, int bit) {
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) if (in(x, z)) occ[i(x, z)] |= (byte) bit;
    }

    public boolean free(int x1, int z1, int x2, int z2, int bits) {
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) if (!in(x, z) || (occ[i(x, z)] & bits) != 0) return false;
        return true;
    }

    public void paint(int x1, int z1, int x2, int z2, short[] t) {
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) if (in(x, z)) paint(x, z, t);
    }

    public void paint(int x, int z, short[] t) { int k = i(x, z); top[k] = Pal.pick(t, x, 0, z); sub[k] = Pal.of("dirt"); }

    /** 舗装の種類。edge は路肩、line は中央線(無ければ null) */
    public record Pave(short[] body, short[] edge, int edgeW, short line) {}

    /** 折れ線の道。width は車道、両側に pave.edgeW の路肩。前後の高さをならして車両が通れる勾配にする */
    public void road(Pave p, int width, int... pts) { way(p, width, 6, 9, pts); }

    public void way(Pave p, int width, int blend, int smooth, int... pts) {
        List<double[]> line = curve(pts);
        int n = line.size();
        double[] y = new double[n];
        for (int k = 0; k < n; k++) { double[] q = line.get(k); y[k] = Math.max(sea + 2, roadY((int) Math.round(q[0]), (int) Math.round(q[1]))); }
        for (int pass = 0; pass < 2; pass++) {
            double[] t = y.clone();
            for (int k = 0; k < n; k++) {
                int w = Math.min(smooth, Math.min(k, n - 1 - k));
                double s = 0;
                for (int j = k - w; j <= k + w; j++) s += t[j];
                y[k] = s / (2 * w + 1);
            }
        }
        for (int pass = 0; pass < 4; pass++) {
            for (int k = 1; k < n; k++) y[k] = Math.clamp(y[k], y[k - 1] - 0.29, y[k - 1] + 0.29);
            for (int k = n - 2; k >= 0; k--) y[k] = Math.clamp(y[k], y[k + 1] - 0.29, y[k + 1] + 0.29);
        }
        double half = width / 2.0, full = half + p.edgeW;
        int m = (int) Math.ceil(full + blend) + 1;
        Map<Integer, double[]> near = new HashMap<>();
        for (int k = 0; k < n; k++) {
            double[] q = line.get(k);
            for (int z = (int) q[1] - m; z <= q[1] + m; z++) for (int x = (int) q[0] - m; x <= q[0] + m; x++) {
                if (!in(x, z)) continue;
                double d = Math.hypot(x - q[0], z - q[1]);
                if (d > full + blend) continue;
                double[] o = near.get(i(x, z));
                if (o == null) near.put(i(x, z), new double[]{d, y[k], k});
                else if (d < o[0]) { o[0] = d; o[1] = y[k]; o[2] = k; }
            }
        }
        for (var e : near.entrySet()) {
            int k = e.getKey(), x = k % N - R, z = k / N - R;
            double d = e.getValue()[0], v = e.getValue()[1];
            if ((occ[k] & (BUILD | CLEAR)) != 0) continue;
            if ((occ[k] & ROAD) != 0) {
                if (d < half) { top[k] = Pal.pick(p.body, x, 0, z); }   // 交差点は車道を優先
                continue;
            }
            boolean over = land(x, z) < sea + 0.4 && hf[k] < sea + 0.4;
            if (d <= full && over) {
                deck[k] = (short) Math.round(v);
                deckTop[k] = p.line != 0 && d < 0.55 && (int) (e.getValue()[2] / 4) % 2 == 0 ? p.line : Pal.pick(d < half ? p.body : p.edge, x, 0, z);
                walk[k] = deck[k];
                occ[k] |= ROAD;
            } else if (over) continue;
            else if (d <= full) {
                hf[k] = (float) v;
                occ[k] |= ROAD;
                boolean mid = p.line != 0 && d < 0.55 && (int) (e.getValue()[2] / 4) % 2 == 0;
                top[k] = mid ? p.line : Pal.pick(d < half ? p.body : p.edge, x, 0, z);
                sub[k] = Pal.of("coarse_dirt");
                deco[k] = 0;
            } else hf[k] = (float) (v + (hf[k] - v) * ease((d - full) / blend));
        }
    }

    private int roadY(int x, int z) { return in(x, z) && deck[i(x, z)] > 0 ? deck[i(x, z)] : y(x, z); }

    /** 角を丸めて 1 ブロックごとの点にする */
    public static List<double[]> curve(int... p) {
        List<double[]> l = new ArrayList<>();
        for (int k = 0; k < p.length; k += 2) l.add(new double[]{p[k], p[k + 1]});
        for (int it = 0; it < 2 && l.size() > 2; it++) {
            List<double[]> o = new ArrayList<>();
            o.add(l.getFirst());
            for (int k = 0; k + 1 < l.size(); k++) {
                double[] a = l.get(k), b = l.get(k + 1);
                double len = Math.hypot(b[0] - a[0], b[1] - a[1]), t = Math.min(0.25, 8 / Math.max(1, len));
                if (k > 0) o.add(new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t});
                if (k + 2 < l.size()) o.add(new double[]{b[0] + (a[0] - b[0]) * t, b[1] + (a[1] - b[1]) * t});
            }
            o.add(l.getLast());
            l = o;
        }
        List<double[]> r = new ArrayList<>();
        for (int k = 0; k + 1 < l.size(); k++) {
            double[] a = l.get(k), b = l.get(k + 1);
            int s = Math.max(1, (int) Math.round(Math.hypot(b[0] - a[0], b[1] - a[1])));
            for (int j = 0; j < s; j++) r.add(new double[]{a[0] + (b[0] - a[0]) * j / s, a[1] + (b[1] - a[1]) * j / s});
        }
        r.add(l.getLast());
        return r;
    }

    /** 塹壕。片側に 1 段の足場があり、どこからでも登って出られる。土は両側に盛る */
    public void trench(short[] floor, short[] bank, int... pts) {
        List<double[]> line = curve(pts);
        Map<Integer, Double> side = new HashMap<>();
        for (int k = 0; k + 1 < line.size(); k++) {
            double[] a = line.get(k), b = line.get(k + 1);
            double dx = b[0] - a[0], dz = b[1] - a[1], len = Math.max(0.01, Math.hypot(dx, dz));
            for (double t = -4.5; t <= 4.5; t += 0.5) {
                int x = (int) Math.round(a[0] - dz / len * t), z = (int) Math.round(a[1] + dx / len * t);
                if (in(x, z)) side.merge(i(x, z), t, (o, v) -> Math.abs(o) < Math.abs(v) ? o : v);
            }
        }
        for (var e : side.entrySet()) {
            int k = e.getKey(), x = k % N - R, z = k / N - R;
            if ((occ[k] & (ROAD | BUILD | CLEAR)) != 0) continue;
            double t = e.getValue();
            if (Math.abs(t) <= 1) { hf[k] -= 2; top[k] = Pal.pick(floor, x, 0, z); }
            else if (t > 1 && t <= 2 || t < -1 && t >= -2 && hash2(x >> 3, z >> 3) % 3 == 0) { hf[k] -= 1; top[k] = Pal.pick(floor, x, 1, z); }
            else if (Math.abs(t) <= 3 && Math.abs(t) > 2) { hf[k] += hash2(x >> 2, z >> 2) % 3 > 0 ? 1 : 0; top[k] = Pal.pick(bank, x, 0, z); }
            else { top[k] = Pal.pick(bank, x, 0, z); continue; }
            sub[k] = Pal.of("dirt");
            occ[k] |= PROP;
            deco[k] = 0;
        }
        for (int k : side.keySet()) if (sub[k] == 0) sub[k] = Pal.of("dirt");
    }

    /** 砲弾の穴 */
    public void crater(int cx, int cz, int r, short[] t) {
        if (!free(cx - r, cz - r, cx + r, cz + r, ROAD | BUILD | CLEAR | PROP)) return;
        for (int z = cz - r - 1; z <= cz + r + 1; z++) for (int x = cx - r - 1; x <= cx + r + 1; x++) {
            if (!in(x, z)) continue;
            double d = Math.hypot(x - cx, z - cz) + Pal.hash(x, 5, z) % 10 / 20.0;
            if (d > r + 1.2) continue;
            int k = i(x, z);
            if (d < r) hf[k] -= (float) Math.min(2.4, (r - d) * 0.75);
            else hf[k] += 0.6f;
            paint(x, z, t);
            deco[k] = 0;
        }
    }

    public static int hash2(int x, int z) { return Pal.hash(x, 77, z); }

    // ---- 部品 ----

    public void piece(int x1, int z1, int x2, int z2, Consumer<Canvas> d) { pieces.add(new Piece(Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), d)); }

    /** 原点が左手前の角になるペンで描く部品。w,d は回す前の大きさ、m は外へはみ出す量 */
    public void draw(int x1, int y, int z1, int w, int d, int rot, int m, Consumer<Pen> f) {
        int ww = (rot & 1) == 0 ? w : d, dd = (rot & 1) == 0 ? d : w, seed = rnd.nextInt(1 << 20);
        int ox = rot == 1 ? x1 + d - 1 : rot == 2 ? x1 + w - 1 : x1, oz = rot == 2 ? z1 + d - 1 : rot == 3 ? z1 + w - 1 : z1;
        piece(x1 - m, z1 - m, x1 + ww - 1 + m, z1 + dd - 1 + m, c -> f.accept(new Pen(c, ox, y, oz, rot, seed)));
    }

    /** 建物を中心座標で置く。敷地を平らにし、周りへ gap ブロックの余地を取る。向きは正面の向き 0北 1東 2南 3西 */
    public boolean site(String name, int cx, int cz, int w, int d, int rot, int gap, Consumer<Pen> f) {
        int ww = (rot & 1) == 0 ? w : d, dd = (rot & 1) == 0 ? d : w, x1 = cx - ww / 2, z1 = cz - dd / 2;
        if (name != null) {                                 // 道や隣と重なる時は、近くの空いている所へずらす
            int bx = 0, bz = 0, best = 999;
            for (int a = -12; a <= 12; a++) for (int b = -12; b <= 12; b++) if (a * a + b * b < best && free(x1 + a, z1 + b, x1 + a + ww - 1, z1 + b + dd - 1, ROAD | BUILD | CLEAR)) { best = a * a + b * b; bx = a; bz = b; }
            x1 += bx; z1 += bz; cx += bx; cz += bz;
        }
        int x2 = x1 + ww - 1, z2 = z1 + dd - 1;
        if (!free(x1, z1, x2, z2, ROAD | BUILD | CLEAR)) { if (name != null) skipped.add(name + " " + cx + "," + cz); return false; }
        float[] v = new float[ww * dd];
        int n = 0;
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) v[n++] = hf[i(x, z)];
        Arrays.sort(v);
        int y = Math.max(sea + 1, Math.round(v[n / 2]));
        // 道に面した側は道の高さに合わせる
        for (int k = 1; k <= 3; k++) {
            int fx = cx + (rot == 1 ? ww / 2 + k : rot == 3 ? -ww / 2 - k : 0), fz = cz + (rot == 2 ? dd / 2 + k : rot == 0 ? -dd / 2 - k : 0);
            if (in(fx, fz) && (occ[i(fx, fz)] & ROAD) != 0) { y = y(fx, fz); break; }
        }
        level(x1, z1, x2, z2, y, gap);
        built.put(new int[]{x1, z1, x2, z2, y}, name == null ? "家" : name);
        mark(x1, z1, x2, z2, BUILD);
        mark(x1 - gap, z1 - gap, x2 + gap, z2 + gap, PROP);
        draw(x1, y, z1, w, d, rot, 5, f);
        return true;
    }

    /** 建物の敷地。道・ほかの建物・空き地の高さは変えない */
    public void level(int x1, int z1, int x2, int z2, int y, int gap) {
        int b = 5;
        for (int z = z1 - gap - b; z <= z2 + gap + b; z++) for (int x = x1 - gap - b; x <= x2 + gap + b; x++) {
            if (!in(x, z) || (occ[i(x, z)] & (ROAD | BUILD | CLEAR)) != 0) continue;
            double d = Math.hypot(Math.max(0, Math.max(x1 - gap - x, x - x2 - gap)), Math.max(0, Math.max(z1 - gap - z, z - z2 - gap)));
            if (d > b) continue;
            int k = i(x, z);
            hf[k] = (float) (y + (hf[k] - y) * ease(d / (b + 1)));
        }
    }

    /** 小物。空いていて傾きが小さい所にだけ置く */
    public boolean prop(int cx, int cz, int w, int d, int rot, Consumer<Pen> f) { return prop(cx, cz, w, d, rot, ROAD | BUILD | CLEAR | PROP, f); }

    public boolean prop(int cx, int cz, int w, int d, int rot, int avoid, Consumer<Pen> f) {
        int ww = (rot & 1) == 0 ? w : d, dd = (rot & 1) == 0 ? d : w, x1 = cx - ww / 2, z1 = cz - dd / 2;
        if (!free(x1, z1, x1 + ww - 1, z1 + dd - 1, avoid)) return false;
        int lo = 999, hi = -999;
        for (int z = z1; z < z1 + dd; z++) for (int x = x1; x < x1 + ww; x++) { int v = y(x, z); lo = Math.min(lo, v); hi = Math.max(hi, v); }
        if (hi - lo > 2 || lo < sea) return false;
        mark(x1, z1, x1 + ww - 1, z1 + dd - 1, PROP);
        draw(x1, lo, z1, w, d, rot, 5, f);
        return true;
    }

    /** 範囲内にでたらめに n 回置いてみる */
    public void scatter(int n, int x1, int z1, int x2, int z2, int w, int d, Consumer<Pen> f) {
        for (int k = 0; k < n; k++) prop(rnd.nextInt(x1, x2 + 1), rnd.nextInt(z1, z2 + 1), w, d, rnd.nextInt(4), f);
    }

    public interface Spot { void at(int x, int z, int rot); }

    /** 道に沿って gap ごとに、中心から off 離れた両側(both)または片側。rot は道の方を向く向き */
    public void along(int gap, int off, boolean both, Spot s, int... pts) {
        List<double[]> l = curve(pts);
        for (int k = gap / 2, c = 0; k + 1 < l.size(); k += gap, c++) {
            double[] a = l.get(k), b = l.get(Math.min(l.size() - 1, k + 2)), o = l.get(Math.max(0, k - 2));
            double dx = b[0] - o[0], dz = b[1] - o[1], len = Math.max(0.01, Math.hypot(dx, dz));
            for (int q = both ? -1 : c % 2 * 2 - 1; q <= 1; q += 2) {
                double nx = -dz / len * q, nz = dx / len * q;
                int rot = Math.abs(nx) > Math.abs(nz) ? nx > 0 ? 3 : 1 : nz > 0 ? 0 : 2;
                s.at((int) Math.round(a[0] + nx * off), (int) Math.round(a[1] + nz * off), rot);
                if (!both) break;
            }
        }
    }

    /** 歩ける高さを部品側から指定する(橋・トンネル) */
    public void walkAt(int x, int z, int y) { if (in(x, z)) walk[i(x, z)] = (short) y; }

    // ---- 共通の場所 ----

    /** 旗・途中の出撃地点・本拠地の高さを先に均す。道を引く前に呼ぶ */
    public void prepare(double blueY, double redY, double... flagY) {
        MapDef d = def;
        baseFlat(edge(d.blue()), blueY);
        baseFlat(edge(d.red()), redY);
        for (int k = 0; k < flagY.length; k++) { MapDef.Flag f = d.flags().get(k); if (!Double.isNaN(flagY[k])) flat(f.x(), f.z(), 10, 10, flagY[k], 14); }
        java.util.Set<MapDef.Base> fronts = new java.util.LinkedHashSet<>();
        for (MapDef.Sector s : d.sectors()) { fronts.add(s.attack()); fronts.add(s.defend()); }
        for (MapDef.Base b : fronts)
            if (b != d.blue() && b != d.red()) flat(b.x(), b.z(), 9, 9, y(b.x(), b.z()), 10);
    }

    /** 道を引いた後で、旗と出撃地点を空き地として押さえ、本拠地を描く */
    public void reserve() {
        for (MapDef.Flag f : def.flags()) {
            mark(f.x() - 3, f.z() - 3, f.x() + 3, f.z() + 3, CLEAR);
            for (int z = -3; z <= 3; z++) for (int x = -3; x <= 3; x++) if (Math.hypot(x, z) < 3.4 && walk[i(f.x() + x, f.z() + z)] == Short.MIN_VALUE) paint(f.x() + x, f.z() + z, Math.hypot(x, z) > 2.3 ? YELLOW : PAVE);
        }
        for (MapDef.Sector s : def.sectors()) for (MapDef.Base b : new MapDef.Base[]{s.attack(), s.defend()})
            if (b != def.blue() && b != def.red()) mark(b.x() - 7, b.z() - 7, b.x() + 7, b.z() + 7, CLEAR);
        camp(edge(def.blue()), "blue");
        camp(edge(def.red()), "red");
    }

    private static final short[] YELLOW = Pal.mix("yellow_concrete"), PAVE = Pal.mix("smooth_stone*3", "polished_andesite", "stone"), APRON = Pal.mix("smooth_stone*6", "andesite*2", "stone"),
            RUNWAY = Pal.mix("gray_concrete*7", "cyan_terracotta*2", "deepslate_tiles"), WHITE = Pal.mix("white_concrete");

    public static Maps.Edge edge(MapDef.Base b) { for (Maps.Edge e : Maps.Edge.values()) if (e.x(36, 0) == b.x() && e.z(36, 0) == b.z()) return e; throw new IllegalArgumentException(); }

    private void baseFlat(Maps.Edge e, double y) {
        int cx = e.x(12, 0), cz = e.z(12, 0);
        boolean side = (e.rot & 1) == 0;
        flat(cx, cz, side ? 46 : 96, side ? 96 : 46, y, 26);
    }

    public void spot(Maps.Edge e, int v, int u, short[] t) { paint(e.x(v, u), e.z(v, u), t); }

    /** 本拠地。滑走路・駐機場・司令部・外周の土盛り */
    /** 本拠地。別の見た目にするときは上書きする */
    public void camp(Maps.Edge e, String side) {
        short[] col = Pal.mix(side + "_concrete");
        for (int v = 1; v <= 52; v++) for (int u = -88; u <= 88; u++) {
            boolean run = v >= 4 && v <= 19;
            if (!run && Math.abs(u) > 82) continue;
            short[] t = APRON;
            if (run) {
                t = RUNWAY;
                if (v == 4 || v == 19) t = WHITE;
                else if ((v == 11 || v == 12) && Math.floorMod(u, 12) < 7) t = WHITE;
                else if (Math.abs(u) > 81 && Math.abs(u) < 87 && v % 3 != 0) t = WHITE;
            } else if (v == 22 && Math.floorMod(u, 3) > 0) t = YELLOW;
            spot(e, v, u, t);
            occ[i(e.x(v, u), e.z(v, u))] |= CLEAR | ROAD;
        }
        for (int v = -12; v <= 12; v++) for (int u = -12; u <= 12; u++) { double q = Math.hypot(u, v); if (q > 11 && q <= 12) spot(e, 36 + v, u, col); }
        for (MapDef.Pad p : def.pads()) if (p.side().equals(side)) {
            int hv = switch (p.kind()) { case "heli" -> 9; case "static" -> 3; case "light" -> 5; default -> 6; }, hu = switch (p.kind()) { case "heli" -> 9; case "static", "light" -> 3; default -> 4; };
            for (int v = -hv; v <= hv; v++) for (int u = -hu; u <= hu; u++) {
                boolean heli = p.kind().equals("heli"), rim = Math.abs(v) == hv || Math.abs(u) == hu;
                int x = p.x() + e.x(v + Maps.HALF, u), z = p.z() + e.z(v + Maps.HALF, u);
                if (p.kind().equals("jet")) continue;
                if (rim && (heli ? (v + u & 1) == 0 : Math.abs(v) > hv - 3)) paint(x, z, heli ? WHITE : YELLOW);
                if (heli && (Math.abs(u) == 3 && Math.abs(v) <= 4 || v == 0 && Math.abs(u) < 3)) paint(x, z, WHITE);
            }
        }
        int y = y(e.x(36, 0), e.z(36, 0));
        for (int u = -84; u <= 84; u += 6) if (Math.abs(u) > 8 && Math.abs(Math.abs(u) - 40) > 7) at(e, 54, u, y, 6, 2, 0, p -> Props.hesco(p, 6, 3));
        for (int u : new int[]{-46, -34, -7, 7, 34, 46}) at(e, 54, u, y, 1, 2, 0, p -> { p.fill(0, 1, 0, 0, 5, 1, col); p.set(0, 6, 0, Pal.of("lantern")); });
        for (int u : new int[]{-15, 15}) at(e, 50, u, y, 5, 5, 0, p -> Props.tower(p, 6, "spruce"));
        for (int u : new int[]{-17, 15}) at(e, 31, u, y, 1, 11, 0, p -> { p.fill(0, 1, 0, 0, 3, 10, Props.HESCO); });
        for (int v : new int[]{27, 36, 44}) at(e, v, -20, y, 5, 7, 0, p -> Props.tent(p, "green"));
        for (int v = 24; v <= 48; v += 12) for (int u : new int[]{-84, 80}) at(e, v, u, y, 3, 7, 0, p -> Props.container(p, 0, false));
        for (int u : new int[]{-76, -60, -14, 14, 28, 54, 76}) at(e, 52, u, y, 1, 1, 0, Props::lamp);
        at(e, 46, 62, y, 9, 12, 0, p -> Props.net(p, 9, 12, "green"));
        at(e, 46, 64, y, 3, 3, 0, Props::crates); at(e, 48, 60, y, 3, 3, 0, Props::crates); at(e, 45, -66, y, 3, 3, 0, Props::crates); at(e, 47, -70, y, 3, 3, 0, Props::barrels);
        // 区域の外側に見える格納庫・管制塔・燃料
        short[] tin = Pal.mix("light_gray_concrete*3", "light_gray_terracotta"), rf = Pal.mix("cyan_terracotta*3", "gray_concrete");
        for (int u : new int[]{-60, -30, 34, 62}) at(e, -18, u, y, 24, 24, 2, p -> { House.hall(p, 24, 24, 9, tin, col, rf, false, true); p.air(4, 1, 0, 19, 8, 0); });
        at(e, -14, 2, y, 9, 9, 2, p -> Works.control(p, 18));
        at(e, -16, -10, y, 12, 16, 2, p -> House.draw(p, 12, 16, 2, Styles.PLANT, 0));
        for (int u : new int[]{-84, -76}) at(e, -14, u, y, 7, 7, 0, p -> Props.oilTank(p, 3, 7, "white", false));
        mark(e.x(-30, -90), e.z(-30, -90), e.x(-30, -90), e.z(-30, -90), PROP);
        int xa = Math.min(e.x(-34, -92), e.x(0, 92)), xb = Math.max(e.x(-34, -92), e.x(0, 92)), za = Math.min(e.z(-34, -92), e.z(0, 92)), zb = Math.max(e.z(-34, -92), e.z(0, 92));
        mark(xa, za, xb, zb, BUILD);
    }

    /** 本拠地の座標で部品を置く。q=0 なら正面が戦場側 */
    public void at(Maps.Edge e, int v, int u, int y, int w, int d, int q, Consumer<Pen> f) {
        int rot = e.rot + 1 + q & 3, x = e.x(v, u), z = e.z(v, u), ww = (rot & 1) == 0 ? w : d, dd = (rot & 1) == 0 ? d : w;
        draw(x - ww / 2, y, z - dd / 2, w, d, rot, 5, f);
    }

    /** 畑。k: 0麦 1ひまわり 2耕した土 3刈り跡(干し草) 4豆 */
    public void field(int x1, int z1, int x2, int z2, int kind) {
        short[] farm = Pal.mix("farmland[moisture=7]"), dirt = Pal.mix("coarse_dirt*2", "dirt"), rough = Pal.mix("grass_block*3", "coarse_dirt", "dirt"), stub = Pal.mix("coarse_dirt", "packed_mud", "dirt");
        short wheat = Pal.of("wheat[age=7]"), sun = Pal.of("sunflower[half=lower]"), pot = Pal.of("potatoes[age=7]"), dry = Pal.of("short_dry_grass"), tall = Pal.of("tall_dry_grass");
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) {
            if (!in(x, z)) continue;
            int k = i(x, z);
            if ((occ[k] & (ROAD | BUILD | CLEAR | PROP)) != 0 || hf[k] < sea + 1 || slope(x, z) > 1 || top[k] != 0) continue;
            if (nearFlag(x, z, 20)) continue;
            occ[k] |= FIELD;
            int r = Pal.hash(x, 3, z) % 100;
            switch (kind) {
                case 0 -> { paint(x, z, farm); if (r < 96) deco[k] = wheat; }
                case 1 -> { paint(x, z, rough); if (Math.floorMod(x, 2) == 0 && r < 88) deco[k] = sun; }
                case 2 -> { paint(x, z, Math.floorMod(z, 3) == 0 ? dirt : farm); }
                case 3 -> { paint(x, z, stub); if (r < 45) deco[k] = r < 12 ? tall : dry; }
                default -> { paint(x, z, Math.floorMod(x, 3) == 0 ? dirt : farm); if (Math.floorMod(x, 3) != 0 && r < 90) deco[k] = pot; }
            }
        }
        if (kind == 3) scatter((x2 - x1) * (z2 - z1) / 130, x1 + 2, z1 + 2, x2 - 2, z2 - 2, 3, 2, Props::hay);
    }

    public boolean nearFlag(int x, int z, int r) {
        for (MapDef.Flag f : def.flags()) if (Math.hypot(x - f.x(), z - f.z()) < r) return true;
        return false;
    }

    /** 中が空の通路をくり抜く。覆いが薄い所は切り通しになる */
    public void bore(int x1, int z1, int x2, int z2, int y, int hh, short[] lining, short[] floor) {
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) {
            int k = i(x, z);
            if (hf[k] < y + hh + 1.5) { hf[k] = y; paint(x, z, floor); } else walk[k] = (short) y;
            occ[k] |= PROP | CLEAR;
        }
        short lamp = Pal.of("sea_lantern");
        piece(x1 - 1, z1 - 1, x2 + 1, z2 + 1, c -> {
            for (int z = z1 - 1; z <= z2 + 1; z++) for (int x = x1 - 1; x <= x2 + 1; x++) {
                boolean in = x >= x1 && x <= x2 && z >= z1 && z <= z2;
                for (int v = y; v <= y + hh + 1; v++) {
                    if (in && v > y && v <= y + hh) c.set(x, v, z, Pal.AIR);
                    else if (Pal.solid(c.get(x, v, z)) && (in || walk[i(x, z)] == Short.MIN_VALUE && hf[i(x, z)] > y + 1))
                        c.set(x, v, z, v == y ? Pal.pick(floor, x, v, z) : v == y + hh + 1 && x % 6 == 0 && z % 6 == 0 ? lamp : Pal.pick(lining, x, v, z));
                }
            }
        });
    }

    // ---- 起伏の素 ----

    public static double noise(double x, double z, int seed) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        double u = ease(x - xi), v = ease(z - zi);
        double a = val(xi, zi, seed), b = val(xi + 1, zi, seed), c = val(xi, zi + 1, seed), d = val(xi + 1, zi + 1, seed);
        return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
    }
    private static double val(int x, int z, int s) { return Pal.hash(x, s, z) / (double) 0x7fffffff * 2 - 1; }

    public static double fbm(double x, double z, double size, int oct, int seed) {
        double s = 0, a = 1, t = 0;
        for (int k = 0; k < oct; k++) { s += a * noise(x / size, z / size, seed + k); t += a; a *= 0.5; size *= 0.5; }
        return s / t;
    }
    /** 尾根のとがった起伏 0..1 */
    public static double ridge(double x, double z, double size, int oct, int seed) {
        double s = 0, a = 1, t = 0;
        for (int k = 0; k < oct; k++) { double n = 1 - Math.abs(noise(x / size, z / size, seed + k)); s += a * n * n; t += a; a *= 0.5; size *= 0.5; }
        return s / t;
    }
    /** 山なりの重み。中心で1、半径 r で0 */
    public static double bump(double x, double z, double cx, double cz, double rx, double rz) {
        return 1 - ease(Math.hypot((x - cx) / rx, (z - cz) / rz));
    }
}
