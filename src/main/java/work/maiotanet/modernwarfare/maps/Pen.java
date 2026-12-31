package work.maiotanet.modernwarfare.maps;

/** 部品を自分の座標で描くためのペン。原点・向きを変換して Canvas に書く。正面は z=0 側(向き0なら北) */
public final class Pen {
    public final Canvas c;
    public final int ox, oy, oz, r, seed;
    /** carve で残す範囲(x がこれ以下かつ z がこれ以上)。階段を守る */
    public int keepX = -99, keepZ;

    public Pen(Canvas c, int ox, int oy, int oz, int r, int seed) { this.c = c; this.ox = ox; this.oy = oy; this.oz = oz; this.r = r; this.seed = seed; }

    public int wx(int x, int z) { return switch (r) { case 0 -> ox + x; case 1 -> ox - z; case 2 -> ox - x; default -> ox + z; }; }
    public int wz(int x, int z) { return switch (r) { case 0 -> oz + z; case 1 -> oz + x; case 2 -> oz - z; default -> oz - x; }; }

    /** 位置をずらし、さらに q 回まわしたペン */
    public Pen at(int x, int y, int z, int q) { return new Pen(c, wx(x, z), oy + y, wz(x, z), r + q & 3, seed + x * 31 + z * 17 + y); }

    public void set(int x, int y, int z, short s) { c.set(wx(x, z), oy + y, wz(x, z), r == 0 ? s : Pal.turn(s, r)); }
    public void mix(int x, int y, int z, short[] s) { set(x, y, z, Pal.pick(s, wx(x, z), oy + y, wz(x, z))); }
    public short get(int x, int y, int z) { return c.get(wx(x, z), oy + y, wz(x, z)); }
    /** 空いている所にだけ置く */
    public void soft(int x, int y, int z, short s) { if (Pal.pass(get(x, y, z))) set(x, y, z, s); }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, short s) {
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) set(x, y, z, s);
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, short[] s) {
        for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) mix(x, y, z, s);
    }

    /** 四方の壁だけ */
    public void ring(int x1, int y1, int z1, int x2, int y2, int z2, short[] s) {
        fill(x1, y1, z1, x2, y2, z1, s);
        fill(x1, y1, z2, x2, y2, z2, s);
        fill(x1, y1, z1 + 1, x1, y2, z2 - 1, s);
        fill(x2, y1, z1 + 1, x2, y2, z2 - 1, s);
    }

    public void air(int x1, int y1, int z1, int x2, int y2, int z2) { fill(x1, y1, z1, x2, y2, z2, Pal.AIR); }

    /** 位置で決まる乱数 0..n-1。チャンクが違っても同じ値 */
    public int rnd(int x, int y, int z, int n) { return Pal.hash(x + seed * 7, y, z - seed * 13) % n; }

    /** 円柱(縦)。hollow なら側面だけ */
    public void cyl(double cx, double cz, double rad, int y1, int y2, short[] s, boolean hollow) {
        int k = (int) Math.ceil(rad) + 1;
        for (int z = (int) cz - k; z <= cz + k; z++) for (int x = (int) cx - k; x <= cx + k; x++) {
            double d = Math.hypot(x - cx, z - cz);
            if (d > rad + 0.3 || hollow && d < rad - 0.75) continue;
            for (int y = y1; y <= y2; y++) mix(x, y, z, s);
        }
    }

    /** 球状にえぐる。境目はがたつかせる */
    public void carve(int cx, int cy, int cz, double rad, int minY) {
        int k = (int) Math.ceil(rad) + 1;
        for (int z = cz - k; z <= cz + k; z++) for (int x = cx - k; x <= cx + k; x++) for (int y = Math.max(minY, cy - k); y <= cy + k; y++) {
            double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz));
            if (x <= keepX && z >= keepZ) continue;
            if (d < rad - rnd(x, y, z, 100) / 100.0 * 1.6) set(x, y, z, Pal.AIR);
        }
    }
}
