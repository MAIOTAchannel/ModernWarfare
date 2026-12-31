package work.maiotanet.modernwarfare.maps;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReferenceArray;

/** 地図の地形と建物を作る。配置計画は地図ごとに一度だけ作り、各チャンクは重なる部品だけを描く */
public final class MapGenerator extends ChunkGenerator {
    /** 作った配置計画の控え。1枚で約20MBあるので、直近の2枚だけ残す */
    private static final Map<String, Plan> PLANS = new LinkedHashMap<>(8, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Plan> e) { return size() > 2; }
    };
    private static final int CR = Plan.R / 16, CN = CR * 2;

    private final MapDef def;
    final Plan plan;
    private final AtomicReferenceArray<short[]> walk = new AtomicReferenceArray<>(CN * CN);

    public MapGenerator(MapDef def) {
        this.def = def;
        synchronized (PLANS) {
            Plan p = PLANS.get(def.id());
            if (p == null) PLANS.put(def.id(), p = Maps.entry(def.id()).plan().apply(def));
            plan = p;
        }
    }

    /** 登録が外れた地図の配置計画を捨てる */
    public static void forget(String id) { synchronized (PLANS) { PLANS.remove(id); } }

    /** 歩ける地面の y(その上が空気)。建物内は1階の床、橋は橋の上、トンネルは中の床。水面では水の y。壁の中では屋根など最初に立てる所 */
    public int surfaceY(int x, int z) {
        if (!Plan.in(x, z)) return Math.max(plan.sea, plan.y(x, z));
        int cx = x >> 4, cz = z >> 4, k = (cz + CR) * CN + cx + CR;
        short[] s = walk.get(k);
        if (s == null) walk.set(k, s = plan.surface(plan.render(cx, cz)));
        return s[(z & 15) * 16 + (x & 15)];
    }

    @Override public void generateNoise(WorldInfo w, Random r, int cx, int cz, ChunkData d) {
        Canvas c = plan.render(cx, cz);
        if (Plan.in(cx * 16, cz * 16)) walk.compareAndSet((cz + CR) * CN + cx + CR, null, plan.surface(c));
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            int o = ((z + 1) * Canvas.W + x + 1) * Canvas.H, y = 0;
            while (y < Canvas.H) {                          // 同じ材料が縦に続く所はまとめて置く
                short s = c.b[o + y];
                int e = y + 1;
                while (e < Canvas.H && c.b[o + e] == s) e++;
                if (s != Pal.AIR) {
                    if (e - y > 3) d.setRegion(x, Canvas.Y0 + y, z, x + 1, Canvas.Y0 + e, z + 1, Pal.data(s));
                    else for (int v = y; v < e; v++) d.setBlock(x, Canvas.Y0 + v, z, Pal.data(s));
                }
                y = e;
            }
        }
    }

    @Override public Location getFixedSpawnLocation(World w, Random r) {
        MapDef.Base b = def.blue();
        return new Location(w, b.x() + 0.5, surfaceY(b.x(), b.z()) + 1, b.z() + 0.5, b.yaw(), 0);
    }

    @Override public BiomeProvider getDefaultBiomeProvider(WorldInfo w) {
        Biome b = Registry.BIOME.getOrThrow(NamespacedKey.minecraft(Maps.entry(def.id()).biome()));
        List<Biome> l = List.of(b);
        return new BiomeProvider() {
            @Override public Biome getBiome(WorldInfo i, int x, int y, int z) { return b; }
            @Override public List<Biome> getBiomes(WorldInfo i) { return l; }
        };
    }

    @Override public boolean isParallelCapable() { return true; }
}
