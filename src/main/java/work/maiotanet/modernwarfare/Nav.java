package work.maiotanet.modernwarfare;

import org.bukkit.Chunk;
import org.bukkit.block.Block;
import work.maiotanet.modernwarfare.maps.MapGenerator;

import java.util.Arrays;

/** 地図を1マス単位の高さで持ち、目的地ごとの距離表(流れ場)で NPC を導く。1階の床だけを扱う */
final class Nav {
    static final int FAR = Integer.MAX_VALUE;
    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1}, DZ = {0, 0, 1, -1, 1, -1, 1, -1};

    final int x0, z0, w, h;
    private final int[] y;
    private final boolean[] walk, wide;
    private final byte[] room;              // 足を置く高さから上の空き(2〜5段)。屋根の下へ上からすり抜けないように
    private final byte[] wall;              // 足場の高さから上に続く壁の段数(0〜2)
    private final byte[] high, low;         // 8方向それぞれの隣に、立って隠れられる壁(high)/伏せて隠れられる段(low)があるか

    Nav(int x0, int z0, int x1, int z1) {
        this.x0 = x0;
        this.z0 = z0;
        w = x1 - x0 + 1;
        h = z1 - z0 + 1;
        y = new int[w * h];
        walk = new boolean[w * h];
        wide = new boolean[w * h];
        wall = new byte[w * h];
        room = new byte[w * h];
        high = new byte[w * h];
        low = new byte[w * h];
    }

    int cell(double x, double z) {
        int a = (int) Math.floor(x) - x0, b = (int) Math.floor(z) - z0;
        return a < 0 || b < 0 || a >= w || b >= h ? -1 : a + b * w;
    }

    int x(int c) { return c % w + x0; }
    int z(int c) { return c / w + z0; }
    int y(int c) { return y[c]; }
    boolean walkable(int c) { return c >= 0 && walk[c]; }

    /** 読み込んだチャンクの足場を実物のブロックで確かめる */
    void scan(Chunk k, MapGenerator g) {
        for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) {
            int c = cell(k.getX() * 16 + i, k.getZ() * 16 + j);
            if (c < 0) continue;
            int t = g.surfaceY(x(c), z(c)) + 1;         // 足を置く高さ
            Block floor = k.getBlock(i, t - 1, j);
            y[c] = t;
            wall[c] = (byte) (free(k.getBlock(i, t, j)) ? 0 : free(k.getBlock(i, t + 1, j)) ? 1 : 2);
            int up = 2;
            while (up < 5 && free(k.getBlock(i, t + up, j))) up++;
            room[c] = (byte) up;
            walk[c] = !floor.isPassable() && !floor.isLiquid() && free(k.getBlock(i, t, j)) && free(k.getBlock(i, t + 1, j));
        }
    }

    private static boolean free(Block b) { return b.isPassable() && !b.isLiquid(); }

    /** 車両が通れるマス: 5×5 がほぼ平ら */
    void finish() {
        for (int c = 0; c < y.length; c++) {
            int a = c % w, b = c / w;
            boolean ok = a > 1 && b > 1 && a < w - 2 && b < h - 2;
            for (int i = -2; ok && i <= 2; i++) for (int j = -2; ok && j <= 2; j++) ok = walk[c + i + j * w] && Math.abs(y[c + i + j * w] - y[c]) <= 1;
            wide[c] = ok;
            for (int q = 0; walk[c] && q < 8; q++) {
                int n = beside(c, q);
                int d = n < 0 ? 0 : y[n] - y[c] + wall[n];
                if (d >= 2) high[c] |= (byte) (1 << q); else if (d == 1) low[c] |= (byte) (1 << q);
            }
        }
    }

    private int beside(int c, int q) {
        int a = c % w + DX[q], b = c / w + DZ[q];
        return a < 0 || b < 0 || a >= w || b >= h ? -1 : a + b * w;
    }

    private static int toward(double dx, double dz) {
        double a = Math.max(Math.abs(dx), Math.abs(dz));
        int x = Math.abs(dx) > a * 0.41 ? (int) Math.signum(dx) : 0, z = Math.abs(dz) > a * 0.41 ? (int) Math.signum(dz) : 0;
        for (int q = 0; q < 8; q++) if (DX[q] == x && DZ[q] == z) return q;
        return 0;
    }

    /** (dx,dz) の向きから来る弾を防ぐ物が隣にあるか。2=立って隠れられる 1=伏せれば隠れられる 0=無い */
    int cover(int c, double dx, double dz) {
        int m = 1 << toward(dx, dz);
        return (high[c] & m) != 0 ? 2 : (low[c] & m) != 0 ? 1 : 0;
    }

    boolean sheltered(int c) { return (high[c] | low[c]) != 0; }
    boolean wide(int c) { return c >= 0 && wide[c]; }
    /** 隣(dx,dz は -1/0/1)が体の入らない壁か */
    boolean solid(int c, int dx, int dz) {
        int a = c % w + dx, b = c / w + dz;
        return a < 0 || b < 0 || a >= w || b >= h || wall[a + b * w] > 0 || y[a + b * w] - y[c] > 1;
    }

    /** 近所(±r マス)の歩数表と、そこへの道 */
    final class Local {
        final int from, r;
        private final int[] dist, prev;

        Local(int from, int r) {
            this.from = from;
            this.r = r;
            int n = 2 * r + 1, head = 0, tail = 0;
            dist = new int[n * n];
            prev = new int[n * n];
            Arrays.fill(dist, FAR);
            int[] queue = new int[n * n];
            queue[tail++] = from;
            dist[slot(from)] = 0;
            while (head < tail) {
                int c = queue[head++], d = dist[slot(c)];
                for (int q = 0; q < 8; q++) {
                    int a = beside(c, q), s = slot(a);
                    if (s < 0 || dist[s] != FAR || !step(c, a, false)) continue;
                    if (q > 3 && !corner(c, a, false)) continue;
                    dist[s] = d + 1;
                    prev[s] = c;
                    queue[tail++] = a;
                }
            }
        }

        private int slot(int c) {
            if (c < 0) return -1;
            int x = c % w - from % w + r, z = c / w - from / w + r, n = 2 * r + 1;
            return x < 0 || z < 0 || x >= n || z >= n ? -1 : x + z * n;
        }

        int steps(int c) { int s = slot(c); return s < 0 ? FAR : dist[s]; }

        /** c までに通るマス(出発点は含まない)。steps が FAR でないこと */
        int[] path(int c) {
            int[] out = new int[steps(c)];
            for (int i = out.length - 1; i >= 0; i--) { out[i] = c; c = prev[slot(c)]; }
            return out;
        }
    }

    boolean step(int from, int to, boolean car) {
        if (from < 0 || to < 0 || !(car ? wide : walk)[to]) return false;
        int d = y[to] - y[from];
        return d <= 1 && d >= (car ? -1 : -3) && (d >= 0 || room[to] >= 2 - d);
    }

    /** 斜め隣へ進めるか。体は途中で両脇のどちらかのマスを踏むので、脇へ出られるだけでなく、脇からも行き先へ上がれること */
    private boolean corner(int from, int to, boolean car) {
        int s = to % w + from / w * w, t = from % w + to / w * w;
        return step(from, s, car) && step(from, t, car) && step(s, to, car) && step(t, to, car);
    }

    /** 歩いて目的地へ向かうとき、c から目指すマス。まっすぐ続く間だけ2マス先を見る(曲がり角の先を直に目指すと、角の外の段差へ落ちる) */
    int aim(int[] f, int c) {
        int a = follow(f, c, 1, false), b = follow(f, a, 1, false);
        return b != a && b - a == a - c ? b : a;
    }

    /** マス c にいる人が (vx,vz) だけ進んだ先の {x, z}。壁や段差では沿って滑る。f があれば、上がって戻れない段差へ道を外れて落ちない */
    double[] slide(int[] f, int c, double x, double z, double vx, double vz) {
        double nx = x + vx, nz = z + vz;
        int n = cell(nx, nz);
        if (n != c && !enter(f, c, n)) {          // 片方の軸だけ進めるなら壁沿いに滑る
            if (enter(f, c, cell(nx, z))) nz = z;
            else if (enter(f, c, cell(x, nz))) nx = x;
            else { nx = x(c) + 0.5 + (x - x(c) - 0.5) * 0.7; nz = z(c) + 0.5 + (z - z(c) - 0.5) * 0.7; }
            n = cell(nx, nz);
        }
        if (!walkable(n)) n = c;
        double bx = x(n), bz = z(n);                // 体(幅0.6)が隣の壁へめり込まないように
        if (solid(n, 1, 0)) nx = Math.min(nx, bx + 0.69);
        if (solid(n, -1, 0)) nx = Math.max(nx, bx + 0.31);
        if (solid(n, 0, 1)) nz = Math.min(nz, bz + 0.69);
        if (solid(n, 0, -1)) nz = Math.max(nz, bz + 0.31);
        return new double[]{nx, nz};
    }

    private boolean enter(int[] f, int c, int n) {
        return step(c, n, false) && (f == null || n == c || f[c] == FAR || f[n] <= f[c] || f[n] != FAR && step(n, c, false));
    }

    /** 目的地までの距離表。別スレッドで計算してよい */
    int[] field(int target, boolean car) { return field(target, car, 0); }

    /** lane が 0 以外なら、場所ごとに歩きにくさのむらを付けて、最短ではない別の道を通らせる */
    int[] field(int target, boolean car, int lane) {
        int[] dist = new int[w * h];
        Arrays.fill(dist, FAR);
        target = near(target, car);
        if (target < 0) return dist;
        int[][] ring = new int[32][256];
        int[] n = new int[32];
        dist[target] = 0;
        ring[0][n[0]++] = target;
        for (int d = 0, idle = 0; idle < 32; d++) {
            int k = d & 31;
            if (n[k] == 0) { idle++; continue; }
            idle = 0;
            for (int i = 0; i < n[k]; i++) {
                int c = ring[k][i], cx = c % w, cz = c / w;
                if (dist[c] != d) continue;
                for (int q = 0; q < 8; q++) {
                    int ax = cx + DX[q], az = cz + DZ[q];
                    if (ax < 0 || az < 0 || ax >= w || az >= h) continue;
                    int a = ax + az * w, nd = d + (q < 4 ? 5 : 7) * (lane == 0 ? 1 : rough(ax, az, lane));
                    if (nd >= dist[a] || !(car ? wide : walk)[a] || !step(a, c, car)) continue;
                    if (q > 3 && !corner(a, c, car)) continue;      // 角を抜けない
                    dist[a] = nd;
                    int b = nd & 31;
                    if (n[b] == ring[b].length) ring[b] = Arrays.copyOf(ring[b], n[b] * 2);
                    ring[b][n[b]++] = a;
                }
            }
            n[k] = 0;
        }
        return dist;
    }

    /** 32マス四方ごとの歩きにくさ 1〜4 */
    private static int rough(int x, int z, int lane) {
        int v = (x >> 5) * 73856093 ^ (z >> 5) * 19349663 ^ lane * 83492791;
        v = (v ^ v >>> 13) * 1274126177;
        return 1 + ((v ^ v >>> 16) & 3);
    }

    /** 立てるマスのうち最も近いもの */
    /** c に最も近い、field で届く場所。塀の中の小さな空き地などを選ばないようにする */
    int reach(int c, int[] field) {
        int best = c, cx = c % w, cz = c / w;
        double bd = 40 * 40;
        for (int z = Math.max(0, cz - 40); z <= Math.min(h - 1, cz + 40); z++) for (int x = Math.max(0, cx - 40); x <= Math.min(w - 1, cx + 40); x++) {
            double d = (x - cx) * (x - cx) + (z - cz) * (z - cz);
            if (d < bd && field[x + z * w] != FAR) { bd = d; best = x + z * w; }
        }
        return best;
    }

    int near(int c, boolean car) {
        if (c < 0) return -1;
        boolean[] ok = car ? wide : walk;
        if (ok[c]) return c;
        int cx = c % w, cz = c / w;
        for (int r = 1; r < 24; r++) for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
            if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
            int a = cx + i, b = cz + j;
            if (a >= 0 && b >= 0 && a < w && b < h && ok[a + b * w]) return a + b * w;
        }
        return -1;
    }

    /** 距離表を steps マス下った先。行き止まりなら今のマス */
    int follow(int[] f, int c, int steps, boolean car) {
        for (int s = 0; s < steps; s++) {
            int best = c, bd = f[c], cx = c % w, cz = c / w;
            for (int q = 0; q < 8; q++) {
                int ax = cx + DX[q], az = cz + DZ[q];
                if (ax < 0 || az < 0 || ax >= w || az >= h) continue;
                int a = ax + az * w;
                if (f[a] >= bd || !step(c, a, car)) continue;
                if (q > 3 && !corner(c, a, car)) continue;
                best = a;
                bd = f[a];
            }
            if (best == c) break;
            c = best;
        }
        return c;
    }
}
