package work.maiotanet.modernwarfare.maps;

/** 1チャンク+周囲1ブロックの下書き。範囲外への書き込みは捨てるので、部品は自分の全体を描けばよい */
public final class Canvas {
    public static final int Y0 = 32, H = 176, W = 18;
    public final int x0, z0;
    public final short[] b = new short[W * W * H];

    public Canvas(int cx, int cz) { x0 = cx * 16 - 1; z0 = cz * 16 - 1; }

    public void set(int x, int y, int z, short s) {
        x -= x0; z -= z0; y -= Y0;
        if (x < 0 || z < 0 || y < 0 || x >= W || z >= W || y >= H) return;
        b[(z * W + x) * H + y] = s;
    }

    public short get(int x, int y, int z) {
        x -= x0; z -= z0; y -= Y0;
        if (x < 0 || z < 0 || y < 0 || x >= W || z >= W || y >= H) return 0;
        return b[(z * W + x) * H + y];
    }

    /** 柵や塀を隣とつなぐ。内側の 16×16 だけ */
    public void link() {
        for (int z = 1; z < 17; z++) for (int x = 1; x < 17; x++) {
            int o = (z * W + x) * H;
            for (int y = 1; y < H - 1; y++) {
                short s = b[o + y];
                int k = s == 0 ? 0 : Pal.link(s);
                if (k == 0) continue;
                int m = (joins(k, b[o - W * H + y]) ? 1 : 0) | (joins(k, b[o + H + y]) ? 2 : 0) | (joins(k, b[o + W * H + y]) ? 4 : 0) | (joins(k, b[o - H + y]) ? 8 : 0);
                b[o + y] = Pal.linked(s, m, !Pal.pass(b[o + y + 1]));
            }
        }
    }

    private static boolean joins(int k, short n) {
        if (n == 0) return false;
        int l = Pal.link(n);
        return Pal.full(n) || l == k || k > 1 && l > 1;
    }
}
