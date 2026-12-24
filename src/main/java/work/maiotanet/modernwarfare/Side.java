package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;

/** 対戦の陣営 */
enum Side {
    BLUE("青軍", ChatColor.BLUE, Color.fromRGB(60, 120, 255), Material.BLUE_WOOL),
    RED("赤軍", ChatColor.RED, Color.fromRGB(235, 60, 50), Material.RED_WOOL);

    final String label;
    final ChatColor chat;
    final Color color;
    final Material wool;

    Side(String label, ChatColor chat, Color color, Material wool) {
        this.label = label;
        this.chat = chat;
        this.color = color;
        this.wool = wool;
    }

    Side other() { return this == BLUE ? RED : BLUE; }
    String text() { return chat + label; }
}
