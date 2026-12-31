package work.maiotanet.modernwarfare.maps;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** 地図の一覧。どれも架空の土地で、青軍と赤軍だけが登場する */
public final class Maps {
    private Maps() {}

    /** 本拠地がある辺。rot は西側の配置図を時計回りに何回 90 度まわすか */
    public enum Edge {
        WEST(0), NORTH(1), EAST(2), SOUTH(3);
        final int rot;
        Edge(int rot) { this.rot = rot; }
        /** v=辺から内側への距離、u=辺に沿った位置 */
        public int x(int v, int u) { int a = v - HALF; return switch (rot) { case 0 -> a; case 1 -> -u; case 2 -> -a; default -> u; }; }
        public int z(int v, int u) { int a = v - HALF; return switch (rot) { case 0 -> u; case 1 -> a; case 2 -> -u; default -> -a; }; }
        public float inward() { return wrap(-90 + rot * 90); }
        public float along() { return wrap(rot * 90); }
        private static float wrap(int y) { return y > 180 ? y - 360 : y; }
    }

    public static final int HALF = 320;
    /** 地図1枚の登録: 定義・配置計画の作り方・気候(草や葉の色) */
    public record Entry(MapDef def, Function<MapDef, Plan> plan, String biome, int chart) {
        /** 絵の番号は並び順 */
        public Entry(MapDef def, Function<MapDef, Plan> plan, String biome) { this(def, plan, biome, -1); }
    }

    /** 並び順は tools/extras.py の CHARTS と同じにする。最大 27 枚(開催画面の枠の数) */
    private static final List<Entry> ENTRIES = List.of(
            new Entry(Steppe.def(), Steppe::new, "plains"),
            new Entry(Zagros.def(), Zagros::new, "desert"),
            new Entry(Strait.def(), Strait::new, "forest"),
            new Entry(Levant.def(), Levant::new, "savanna"),
            new Entry(Tundra.def(), Tundra::new, "snowy_plains"),
            new Entry(Taiga.def(), Taiga::new, "old_growth_spruce_taiga"),
            new Entry(Alpine.def(), Alpine::new, "meadow"),
            new Entry(Fjord.def(), Fjord::new, "taiga"),
            new Entry(Dunes.def(), Dunes::new, "desert"),
            new Entry(Oasis.def(), Oasis::new, "jungle"),
            new Entry(Canyon.def(), Canyon::new, "badlands"),
            new Entry(Savanna.def(), Savanna::new, "savanna"),
            new Entry(Jungle.def(), Jungle::new, "jungle"),
            new Entry(Paddy.def(), Paddy::new, "bamboo_jungle"),
            new Entry(Atoll.def(), Atoll::new, "warm_ocean"),
            new Entry(Volcano.def(), Volcano::new, "savanna"),
            new Entry(Metro.def(), Metro::new, "plains"),
            new Entry(Harbor.def(), Harbor::new, "beach"),
            new Entry(Airport.def(), Airport::new, "sunflower_plains"),
            new Entry(Dam.def(), Dam::new, "meadow"));
    /** アドオンが足した地図。生成の処理は別のスレッドからも読むので、変えるときは丸ごと入れ替える */
    private static volatile List<Entry> extra = List.of();
    private static volatile List<MapDef> all = ENTRIES.stream().map(Entry::def).toList();

    public static Entry entry(String id) {
        for (Entry e : ENTRIES) if (e.def().id().equals(id)) return e;
        for (Entry e : extra) if (e.def().id().equals(id)) return e;
        throw new IllegalArgumentException(id);
    }

    /** アドオンの地図を足す。サーバーでは ContentRegistry#map を使う(この口は検査用) */
    public static void register(Entry e) {
        if (get(e.def().id()) != null) throw new IllegalArgumentException("duplicate map: " + e.def().id());
        List<Entry> l = new ArrayList<>(extra);
        l.add(e);
        extra(l);
    }

    /** アドオンの地図を丸ごと入れ替える */
    public static void extra(List<Entry> l) {
        extra = List.copyOf(l);
        all = java.util.stream.Stream.concat(ENTRIES.stream(), extra.stream()).map(Entry::def).toList();
    }

    /** 地図の絵の番号(リソースパックの字)。アドオンは 32〜63 を使う */
    public static int chart(MapDef d) {
        int c = entry(d.id()).chart();
        return c >= 0 ? c : all.indexOf(d);
    }

    /** 同梱の地図の数。all() の先頭から並ぶ */
    public static int builtin() { return ENTRIES.size(); }

    public static List<MapDef> all() { return all; }

    public static MapDef get(String id) {
        for (MapDef m : all) if (m.id().equals(id)) return m;
        return null;
    }

    public static MapDef.Flag flag(String k, String n, int x, int z, int r) { return new MapDef.Flag(k, n, x, z, r); }

    /** 旗は A〜G の順。青軍側から 第1区画=A・B 第2区画=F・C・G 第3区画=D・E。
     * d0=第1区画の防衛側、a1/d1=第2区画の攻撃側と防衛側、a2=第3区画の攻撃側の出撃地点。残りは両軍の本拠地 */
    public static MapDef def(String id, String name, String desc, List<MapDef.Flag> f, Edge b, Edge r, MapDef.Base d0, MapDef.Base a1, MapDef.Base d1,
            MapDef.Base a2, String s0, String s1, String s2, long time, boolean storm, String icon) {
        MapDef.Base blue = base(b), red = base(r);
        List<MapDef.Pad> pads = new ArrayList<>();
        pads(pads, b, "blue");
        pads(pads, r, "red");
        List<MapDef.Sector> sec = List.of(new MapDef.Sector(s0, List.of(f.get(0), f.get(1)), blue, d0), new MapDef.Sector(s1, List.of(f.get(5), f.get(2), f.get(6)), a1, d1),
                new MapDef.Sector(s2, List.of(f.get(3), f.get(4)), a2, red));
        return new MapDef(id, name, desc, -HALF, -HALF, HALF, HALF, f, blue, red, sec, List.copyOf(pads), time, storm, icon);
    }

    private static MapDef.Base base(Edge e) { return new MapDef.Base(e.x(36, 0), e.z(36, 0), e.inward(), 12); }

    private static void pads(List<MapDef.Pad> l, Edge e, String side) {
        l.add(new MapDef.Pad("jet", side, e.x(12, -75), e.z(12, -75), e.along()));
        Object[][] p = {{"heli", 31, -72}, {"heli", 31, -50}, {"artillery", 31, -30}, {"tank", 31, 22}, {"tank", 31, 34}, {"ifv", 31, 46}, {"ifv", 31, 58},
                {"aa", 31, 70}, {"light", 45, 22}, {"light", 45, 34}, {"light", 45, 46}, {"light", 45, -38}, {"static", 46, -26}, {"static", 46, -50}};
        for (Object[] o : p) l.add(new MapDef.Pad((String) o[0], side, e.x((int) o[1], (int) o[2]), e.z((int) o[1], (int) o[2]), e.inward()));
    }
}
