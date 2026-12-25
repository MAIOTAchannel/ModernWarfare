package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.BlockDisplay;

/** 占領できる拠点。progress は -100(赤)〜 100(青) */
final class Flag {
    final String key;
    private final java.util.function.Supplier<String> name;
    final Location at;
    final int radius;
    double progress;
    Location supply;            // 補給地点
    Side owner;
    boolean open = true;        // 争える拠点か(ブレークスルーでは現在の区画だけ)
    int blue, red;
    Sign label;
    BlockDisplay pole, cloth;

    /** 見る人の言語の名前 */
    String name() { return name.get(); }

    Flag(String key, java.util.function.Supplier<String> name, Location at, int radius) {
        this.key = key;
        this.name = name;
        this.at = at;
        this.radius = radius;
    }

    boolean inside(Location l) {
        double x = l.getX() - at.getX(), z = l.getZ() - at.getZ();
        return l.getWorld() == at.getWorld() && x * x + z * z <= radius * radius && Math.abs(l.getY() - at.getY()) < 14;
    }

    boolean contested() { return blue > 0 && red > 0; }
    ChatColor chat() { return !open ? ChatColor.DARK_GRAY : owner == null ? ChatColor.WHITE : owner.chat; }
}
