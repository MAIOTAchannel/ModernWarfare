package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.Maps;

import java.util.ArrayList;
import java.util.List;

/** リソースパックの字で描く地図。字の割り当ては tools/extras.py の chart_glyphs と同じ */
final class Chart {
    /** ミニマップの一辺(画素)。右の情報欄の ROWS 行分 */
    static final int SIZE = 90, ROWS = SIZE / 9;
    static final int FRIEND = 0, MATE = 1, ARROW = 2, FLAG = 10, DOWN = 19;
    private static final int KINDS = 24, MARK = 7, STEPS = SIZE - MARK + 1;

    /** 拡大したミニマップ。地図全体を TILES×TILES 枚に切り、そのうち ROWS×ROWS 枚を並べる */
    private static final int TILES = 30, TILE = SIZE / ROWS;

    private Chart() {}

    /** 横に n 画素ずらす */
    static String shift(int n) {
        StringBuilder b = new StringBuilder();
        int first = n < 0 ? 0xE108 : 0xE100;
        for (int k = 7, a = Math.abs(n); k >= 0; k--) while (a >= 1 << k) { b.append((char) (first + k)); a -= 1 << k; }
        return b.toString();
    }

    private static int index(MapDef d) { return Maps.all().indexOf(d); }

    /** 出撃画面の題。左 6×6 マスの下に地図の絵を敷く */
    static String title(MapDef d, String text) {
        return back() + shift(-1) + (char) (0xEC40 + index(d)) + shift(-108) + ChatColor.WHITE + text;
    }

    /** 54 マスの画面の題。標準のチェストの絵の上に下地を敷く */
    static String menu(String text) { return back() + text; }

    private static String back() { return ChatColor.WHITE + shift(-8) + (char) 0xEC80 + shift(-169); }

    /** ミニマップの下地 */
    static String ground(MapDef d) { return ChatColor.WHITE + "" + (char) (0xEC00 + index(d)); }

    /** 下地の次の行に書く印。書いた後は行の左端へ戻る */
    static String mark(MapDef d, Location l, int kind, ChatColor c) {
        int x = pixel(l.getX(), d.minX(), d.maxX()), y = pixel(l.getZ(), d.minZ(), d.maxZ());
        return c + shift(x) + (char) (0xE200 + y * KINDS + kind) + shift(-(x + MARK + 1));
    }

    /** 自分の付近を拡大したミニマップ。ROWS 行を返す。印は、置くマスの次の行に重ねる */
    static final class Near {
        private final MapDef d;
        private final int ox, oy;
        private final StringBuilder[] marks = new StringBuilder[ROWS];

        Near(MapDef d, Location center) {
            this.d = d;
            ox = origin(center.getX(), d.minX(), d.maxX());
            oy = origin(center.getZ(), d.minZ(), d.maxZ());
            for (int i = 0; i < ROWS; i++) marks[i] = new StringBuilder();
        }

        private static double at(double v, int min, int max) { return (v - min) / (max - min) * TILES * TILE; }
        private static int origin(double v, int min, int max) { return (int) Math.clamp(Math.round(at(v, min, max) / TILE - ROWS / 2.0), 0, TILES - ROWS); }

        /** edge=範囲の外なら端に寄せて出す。false なら出さない */
        void mark(Location l, int kind, ChatColor c, boolean edge) {
            long x = Math.round(at(l.getX(), d.minX(), d.maxX()) - ox * TILE - MARK / 2.0), y = Math.round(at(l.getZ(), d.minZ(), d.maxZ()) - oy * TILE - MARK / 2.0);
            if (!edge && (x < -MARK / 2 || y < -MARK / 2 || x > SIZE - MARK / 2 || y > SIZE - MARK / 2)) return;
            int px = Math.clamp(x, 0, STEPS - 1), py = Math.clamp(y, 0, STEPS - 1), row = Math.min(ROWS - 1, py / TILE + 1);
            marks[row].append(c).append(shift(px)).append((char) (0xE200 + (py - (row - 1) * TILE) * KINDS + kind)).append(shift(-(px + MARK + 1)));
        }

        List<String> lines() {
            List<String> out = new ArrayList<>();
            for (int r = 0; r < ROWS; r++) {
                StringBuilder b = new StringBuilder(ChatColor.WHITE + "");
                for (int c = 0; c < ROWS; c++) b.appendCodePoint(0xF0000 + (index(d) * TILES + oy + r) * TILES + ox + c).append('\uE020');
                if (!marks[r].isEmpty()) b.append(shift(-SIZE)).append(marks[r]).append(shift(SIZE));
                out.add(b.toString());
            }
            return out;
        }
    }

    private static int pixel(double v, int min, int max) { return Math.clamp(Math.round((v - min) / (max - min) * SIZE - MARK / 2.0), 0, STEPS - 1); }

    /** 向きの矢印。上が北(-z) */
    static int arrow(float yaw) { return ARROW + Math.floorMod(Math.round((yaw + 180) / 45), 8); }

    /** 出撃画面で、その場所に当たるマス(左 6 列) */
    static int slot(MapDef d, Location l) {
        int x = (int) ((l.getX() - d.minX()) * 6 / (d.maxX() - d.minX())), y = (int) ((l.getZ() - d.minZ()) * 6 / (d.maxZ() - d.minZ()));
        return Math.clamp(y, 0, 5) * 9 + Math.clamp(x, 0, 5);
    }
}
