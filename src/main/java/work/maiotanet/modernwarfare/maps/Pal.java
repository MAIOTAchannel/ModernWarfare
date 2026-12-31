package work.maiotanet.modernwarfare.maps;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** ブロックの状態を short の番号で扱う表。サーバーが無くても使え、BlockData は必要になった時に作る */
public final class Pal {
    private Pal() {}

    private static final int MAX = 8192;
    private static final Map<String, Short> IDS = new ConcurrentHashMap<>();
    private static final String[] NAMES = new String[MAX];
    private static final byte[] KIND = new byte[MAX];           // 0=固体 1=通り抜けられる 2=水
    private static final byte[] LINK = new byte[MAX];           // 1=柵 2=板ガラス・格子 3=塀
    private static final boolean[] FULL = new boolean[MAX];     // 柵などがつながる立方体
    private static final short[] UPPER = new short[MAX];        // 2段の草の上半分
    private static final short[][] TURN = new short[4][MAX];
    private static final short[][] LINKED = new short[MAX][];
    private static final BlockData[] DATA = new BlockData[MAX];
    private static int count;

    public static final short AIR = of("air"), WATER = of("water"), BEDROCK = of("bedrock");

    public static short of(String s) {
        Short v = IDS.get(s);
        return v != null ? v : add(s);
    }

    private static synchronized short add(String s) {
        Short v = IDS.get(s);
        if (v != null) return v;
        short id = (short) count++;
        String n = base(s);
        NAMES[id] = s;
        KIND[id] = (byte) (n.equals("water") ? 2 : passName(n) ? 1 : 0);
        LINK[id] = (byte) (n.endsWith("_fence") ? 1 : n.endsWith("_pane") || n.endsWith("_bars") ? 2 : n.endsWith("_wall") ? 3 : 0);
        FULL[id] = KIND[id] == 0 && LINK[id] == 0 && !partName(n);
        UPPER[id] = -1;
        IDS.put(s, id);
        if (s.contains("half=lower")) UPPER[id] = add(s.replace("half=lower", "half=upper"));
        return id;
    }

    public static String base(String s) { int i = s.indexOf('['); return i < 0 ? s : s.substring(0, i); }

    private static boolean passName(String n) {
        return switch (n) {
            case "air", "short_grass", "tall_grass", "fern", "bush", "dead_bush", "short_dry_grass", "tall_dry_grass", "wheat", "carrots", "potatoes", "beetroots",
                    "sunflower", "poppy", "dandelion", "cornflower", "oxeye_daisy", "azure_bluet", "rail", "ladder", "torch", "wall_torch", "vine", "light",
                    "sugar_cane", "leaf_litter", "red_shrub", "seagrass", "firefly_bush", "wildflowers", "rose_bush", "lever" -> true;
            default -> n.endsWith("_carpet") || n.endsWith("_button") || n.endsWith("_plate") || n.endsWith("_sign");
        };
    }

    private static boolean partName(String n) {
        return n.endsWith("_slab") || n.endsWith("_stairs") || n.endsWith("_leaves") || n.endsWith("lantern") && !n.equals("sea_lantern") || n.endsWith("_chain") || n.endsWith("anvil")
                || n.endsWith("_trapdoor") || n.endsWith("_door") || n.endsWith("_gate") || n.endsWith("_rod") || n.endsWith("farmland") || n.endsWith("dirt_path")
                || n.equals("cauldron") || n.equals("hopper") || n.equals("brewing_stand") || n.equals("flower_pot") || n.equals("campfire") || n.equals("lectern")
                || n.equals("grindstone") || n.equals("bell") || n.equals("cactus") || n.equals("scaffolding") || n.equals("decorated_pot") || n.equals("barrier");
    }

    public static String name(short id) { return NAMES[id]; }
    public static boolean pass(short id) { return KIND[id] == 1; }
    public static boolean solid(short id) { return KIND[id] == 0; }
    public static boolean full(short id) { return FULL[id]; }
    public static int link(short id) { return LINK[id]; }
    public static short upper(short id) { return UPPER[id]; }

    /** 上から見て時計回りに 90 度 × r まわした状態 */
    public static short turn(short id, int r) {
        if (r == 0) return id;
        short t = TURN[r][id];
        if (t != 0) return (short) (t - 1);
        String s = NAMES[id];
        for (int i = 0; i < r; i++) s = quarter(s);
        t = of(s);
        TURN[r][id] = (short) (t + 1);
        return t;
    }

    private static String quarter(String s) {
        if (s.indexOf('[') < 0) return s;
        String[] f = {"north", "east", "south", "west"};
        for (int i = 0; i < 4; i++) if (s.contains("facing=" + f[i])) { s = s.replace("facing=" + f[i], "facing=" + f[(i + 1) % 4]); break; }
        if (s.contains("axis=x")) s = s.replace("axis=x", "axis=z");
        else if (s.contains("axis=z")) s = s.replace("axis=z", "axis=x");
        if (s.contains("shape=north_south")) s = s.replace("north_south", "east_west");
        else if (s.contains("shape=east_west")) s = s.replace("east_west", "north_south");
        return s;
    }

    /** 柵・板ガラス・塀を隣とつなげた状態。mask は北1 東2 南4 西8、up は上にブロックがあるか */
    public static short linked(short id, int mask, boolean up) {
        short[] t = LINKED[id];
        if (t == null) LINKED[id] = t = new short[32];
        int k = mask + (up ? 16 : 0);
        if (t[k] != 0) return (short) (t[k] - 1);
        String[] f = {"north", "east", "south", "west"};
        StringBuilder b = new StringBuilder(NAMES[id]).append('[');
        boolean wall = LINK[id] == 3;
        for (int i = 0; i < 4; i++) {
            boolean on = (mask >> i & 1) != 0;
            b.append(i > 0 ? "," : "").append(f[i]).append('=').append(wall ? on ? up ? "tall" : "low" : "none" : String.valueOf(on));
        }
        if (wall) b.append(",up=").append(mask != 5 && mask != 10);
        short r = of(b.append(']').toString());
        t[k] = (short) (r + 1);
        return r;
    }

    /** 26.3 より前のサーバーに無いブロックを、形が同じで色の近い物に替える。形が同じなので、歩ける所や当たり判定は変わらない */
    public static String known(String s) {
        String n = base(s);
        if (Material.matchMaterial(n) != null) return s;
        String to = switch (n) {
            case "orange_poplar_leaves" -> "acacia_leaves";
            case "red_poplar_leaves" -> "mangrove_leaves";
            case "yellow_poplar_leaves" -> "birch_leaves";
            case "red_shrub" -> "dead_bush";
            case "sulfur" -> "yellow_terracotta";
            default -> {
                int i = n.lastIndexOf('_');
                String shape = i < 0 ? "" : n.substring(i), body = i < 0 ? n : n.substring(0, i);
                if (n.startsWith("poplar_")) yield "birch" + n.substring(6);
                if (!shape.equals("_slab") && !shape.equals("_stairs")) yield n;
                yield switch (body.replaceFirst("_(wool|concrete)$", "")) {
                    case "white" -> "smooth_quartz";
                    case "light_gray" -> "andesite";
                    case "gray" -> "deepslate_tile";
                    case "black" -> "polished_blackstone";
                    case "brown" -> "dark_oak";
                    case "red" -> "mangrove";
                    case "orange" -> "acacia";
                    case "yellow" -> "bamboo";
                    case "lime", "green" -> "mossy_cobblestone";
                    case "cyan" -> "warped";
                    case "light_blue" -> "prismarine_brick";
                    case "blue" -> "dark_prismarine";
                    case "purple", "magenta" -> "purpur";
                    case "pink" -> "cherry";
                    default -> body;
                } + shape;
            }
        };
        return to + s.substring(n.length());
    }

    public static BlockData data(short id) {
        BlockData d = DATA[id];
        if (d == null) {
            String s = NAMES[id];
            if (s.contains("_leaves")) s += "[persistent=true]";
            DATA[id] = d = Bukkit.createBlockData("minecraft:" + known(s));
        }
        return d;
    }

    /** "石*3" のように重みを付けて並べた素材表。場所ごとに pick で選ぶ */
    public static short[] mix(String... s) {
        short[] r = new short[64];
        int n = 0;
        for (String e : s) {
            int i = e.indexOf('*'), c = i < 0 ? 1 : Integer.parseInt(e.substring(i + 1));
            short id = of(i < 0 ? e : e.substring(0, i));
            while (c-- > 0) r[n++] = id;
        }
        return java.util.Arrays.copyOf(r, n);
    }

    public static int hash(int x, int y, int z) {
        int h = x * 0x2c1b3c6d + y * 0x297a2d39 + z * 0x1b56c4e9;
        h = (h ^ h >>> 15) * 0x2c1b3c6d;
        h = (h ^ h >>> 12) * 0x297a2d39;
        return (h ^ h >>> 15) & 0x7fffffff;
    }

    /** 材料を選ぶ。3ブロックほどのまだらになり、並びの前の方ほど広く出る */
    public static short pick(short[] p, int x, int y, int z) {
        if (p.length == 1) return p[0];
        int h = hash(x, y, z);
        double n = Math.abs(Plan.noise(x / 2.7 + y * 0.31, z / 2.7 + y * 0.43, 7)) * 1.25 + (h % 100 - 50) / 260.0;
        return p[Math.clamp((int) (n * p.length), 0, p.length - 1)];
    }
}
