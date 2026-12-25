package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;

/** 対戦の陣営 */
enum Side {
    BLUE(ChatColor.BLUE, Color.fromRGB(60, 120, 255), Material.BLUE_WOOL),
    RED(ChatColor.RED, Color.fromRGB(235, 60, 50), Material.RED_WOOL);

    final ChatColor chat;
    final Color color;
    final Material wool;

    Side(ChatColor chat, Color color, Material wool) {
        this.chat = chat;
        this.color = color;
        this.wool = wool;
    }

    Side other() { return this == BLUE ? RED : BLUE; }
    String label() { return Lang.t("side." + name().toLowerCase(java.util.Locale.ROOT)); }
    String text() { return chat + label(); }
}
