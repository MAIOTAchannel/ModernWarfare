package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.Maps;

/** リソースパックの字で描く地図。字の割り当ては tools/extras.py の chart_glyphs と同じ */
final class Chart {
    /** ミニマップの一辺(画素)。右の情報欄の ROWS 行分 */
    static final int SIZE = 90, ROWS = SIZE / 9;
    static final int FRIEND = 0, MATE = 1, ARROW = 2, FLAG = 10, DOWN = 19;
    private static final int KINDS = 24, MARK = 7, STEPS = SIZE - MARK + 1;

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
        return ChatColor.WHITE + shift(-1) + (char) (0xEC40 + index(d)) + shift(-108) + ChatColor.RESET + text;
    }

    /** ミニマップの下地 */
    static String ground(MapDef d) { return ChatColor.WHITE + "" + (char) (0xEC00 + index(d)); }

    /** 下地の次の行に書く印。書いた後は行の左端へ戻る */
    static String mark(MapDef d, Location l, int kind, ChatColor c) {
        int x = pixel(l.getX(), d.minX(), d.maxX()), y = pixel(l.getZ(), d.minZ(), d.maxZ());
        return c + shift(x) + (char) (0xE200 + y * KINDS + kind) + shift(-(x + MARK + 1));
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
