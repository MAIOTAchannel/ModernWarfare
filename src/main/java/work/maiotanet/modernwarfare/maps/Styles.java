package work.maiotanet.modernwarfare.maps;

/** 建物の見た目の一覧 */
public final class Styles {
    private Styles() {}
    private static short[] m(String... s) { return Pal.mix(s); }
    private static House.Style st(short[] wall, short[] base, short[] trim, short[] floor, short[] roof, String stair, String glass, int win, int gap, int pane, boolean balcony, int arcade, boolean gable, String kind) {
        return new House.Style(wall, base, trim, floor, roof, stair, Pal.of(glass), win, gap, pane, balcony, arcade, gable, kind);
    }
    private static final short[] WOOD = m("spruce_planks*3", "oak_planks"), TILE = m("smooth_stone*3", "polished_andesite", "stone"), FLAT = m("andesite*2", "stone*2", "light_gray_concrete");

    public static final House.Style PANEL = st(m("smooth_stone*7", "andesite*2", "light_gray_concrete"), m("stone_bricks*3", "andesite*2"), m("light_gray_concrete"), TILE, FLAT, "stone_brick", "glass_pane", 2, 4, 30, true, 0, false, "panel");
    public static final House.Style PANEL2 = st(m("white_terracotta*8", "light_gray_terracotta"), m("bricks*3", "granite"), m("light_gray_concrete"), TILE, FLAT, "stone_brick", "glass_pane", 2, 4, 30, true, 0, false, "panel");
    public static final House.Style BRICK = st(m("bricks*5", "granite", "terracotta"), m("stone_bricks*3", "andesite"), m("smooth_stone"), WOOD, FLAT, "spruce", "glass_pane", 2, 5, 30, false, 0, false, "brick");
    public static final House.Style STATION = st(m("yellow_terracotta*4", "smooth_sandstone"), m("stone_bricks*3", "polished_andesite"), m("white_concrete*3", "quartz_block"), TILE, FLAT, "stone_brick", "glass_pane", 2, 4, 40, false, 0, false, "brick");
    public static House.Style cottage(String wall, String roof) { return st(m(wall + "*5", "white_terracotta"), m("cobblestone*3", "stone_bricks"), m("spruce_planks"), WOOD, m(roof), "spruce", "glass_pane", 2, 5, 40, false, 0, true, "cottage"); }

    public static final House.Style MUD = st(m("mud_bricks*5", "packed_mud*3", "terracotta"), m("mud_bricks*3", "packed_mud*2", "sandstone"), m("packed_mud*2", "mud_bricks"), m("packed_mud*2", "smooth_sandstone"), m("packed_mud*4", "mud_bricks", "coarse_dirt"), "mud_brick", "iron_bars", 1, 3, 10, false, 0, false, "mud");
    public static final House.Style SAND = st(m("smooth_sandstone*4", "sandstone*3", "cut_sandstone"), m("sandstone*3", "packed_mud"), m("cut_sandstone*2", "chiseled_sandstone"), m("smooth_sandstone"), m("smooth_sandstone*3", "packed_mud"), "sandstone", "iron_bars", 1, 3, 10, false, 0, false, "mud");
    public static final House.Style PLANT = st(m("white_concrete*8", "light_gray_concrete"), m("gray_concrete"), m("blue_concrete"), TILE, FLAT, "stone_brick", "glass_pane", 3, 5, 40, false, 0, false, "plant");

    public static House.Style shop(int k) {
        short[][] w = {m("white_concrete*4", "light_gray_concrete"), m("bricks*8", "terracotta"), m("light_gray_terracotta*8", "white_terracotta"), m("cyan_terracotta*8", "light_gray_concrete"), m("pink_terracotta*8", "white_terracotta"), m("smooth_stone*4", "andesite")};
        return st(w[k % w.length], m("smooth_stone*3", "polished_andesite"), m("light_gray_concrete"), TILE, FLAT, "stone_brick", "light_blue_stained_glass_pane", 2, 4, 30, false, 3, false, "shop");
    }
    public static House.Style white(int k) {
        short[][] w = {m("white_concrete*9", "smooth_quartz"), m("smooth_quartz*7", "white_concrete*2", "calcite"), m("smooth_sandstone*9", "white_terracotta"), m("white_concrete*8", "white_terracotta")};
        return st(w[k % w.length], m("smooth_sandstone*3", "cut_sandstone"), m("light_gray_concrete"), TILE, m("smooth_stone*6", "white_concrete*2"), "sandstone", "light_blue_stained_glass_pane", 2, 4, 30, true, 0, false, "white");
    }
    public static final House.Style BUNKER = st(m("light_gray_concrete*5", "andesite", "stone"), m("gray_concrete*2", "stone"), m("gray_concrete"), TILE, m("gray_concrete*2", "coarse_dirt"), "stone_brick", "iron_bars", 2, 5, 0, false, 0, false, "mud");
}
