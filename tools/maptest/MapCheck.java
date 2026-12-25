package work.maiotanet.modernwarfare.maps;


import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** サーバーを立てずに地図を検査する: 俯瞰図(1ブロック1画素、±400、北が上)と、青軍の本拠地から各地点へ歩いて届くか。引数=出力先 地図ID... */
public final class MapCheck {
    private static final int R = 400;
    private static final java.io.PrintStream OUT = System.out;       // bootStrap が System.out をログへ差し替えるので、先に控える
    private static int bad;

    public static void main(String[] a) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        List<String> ids = a.length > 1 ? Arrays.asList(a).subList(1, a.length) : Maps.all().stream().map(MapDef::id).toList();
        try { for (String id : ids) check(Maps.get(id), new File(a[0])); } catch (Throwable e) { e.printStackTrace(OUT); System.exit(2); }
        OUT.println(bad == 0 ? "すべて合格" : "不合格 " + bad + " 件");
        System.exit(bad == 0 ? 0 : 1);
    }

    private static void fail(String s) { bad++; OUT.println("  NG " + s); }

    private static void check(MapDef d, File out) throws Exception {
        long t0 = System.nanoTime();
        MapGenerator g = new MapGenerator(d);
        Plan plan = g.plan;
        int[][] col = new int[R * 2][R * 2], top = new int[R * 2][R * 2];
        Map<Short, Integer> rgb = new HashMap<>();
        java.util.Set<Short> seen = new java.util.HashSet<>();
        int water = 0x4040FF;
        for (int cx = -R / 16; cx < R / 16; cx++) for (int cz = -R / 16; cz < R / 16; cz++) {
            Canvas c = plan.render(cx, cz);
            for (short b : c.b) if (b != 0) seen.add(b);
            for (int x = cx * 16; x < cx * 16 + 16; x++) for (int z = cz * 16; z < cz * 16 + 16; z++) for (int y = Canvas.Y0 + Canvas.H - 2; y > Canvas.Y0; y--) {
                short b = c.get(x, y, z);
                if (b == 0) continue;
                Integer k = rgb.get(b);
                if (k == null) {
                    String n = Pal.name(b);
                    try {
                        var st = net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(net.minecraft.core.registries.BuiltInRegistries.BLOCK, "minecraft:" + n, false).blockState();
                        int q = st.isAir() ? 0 : st.getMapColor(null, null).col;
                        rgb.put(b, k = q == 0 ? -1 : q);
                    } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { fail("無いブロック: " + n); rgb.put(b, k = -1); }
                }
                if (k < 0) continue;
                col[x + R][z + R] = k;
                top[x + R][z + R] = y;
                break;
            }
        }
        for (short b : seen) if (!rgb.containsKey(b)) try {
            net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(net.minecraft.core.registries.BuiltInRegistries.BLOCK, "minecraft:" + Pal.name(b), false);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { fail("無いブロック: " + Pal.name(b)); }
        BufferedImage im = new BufferedImage(R * 2, R * 2, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < R * 2; x++) for (int z = 0; z < R * 2; z++) {
            double f = 0.86 + Math.clamp((top[x][z] - top[Math.max(0, x - 1)][Math.max(0, z - 1)]) * 0.07, -0.3, 0.14);
            int c = col[x][z];
            im.setRGB(x, z, (int) ((c >> 16 & 255) * f) << 16 | (int) ((c >> 8 & 255) * f) << 8 | (int) ((c & 255) * f));
        }
        out.mkdirs();
        javax.imageio.ImageIO.write(im, "png", new File(out, d.id() + ".png"));
        OUT.println("== " + d.id() + " " + d.name() + "  " + (System.nanoTime() - t0) / 1000000 + "ms  建物 " + plan.built.size() + "  最高 " + Arrays.stream(top).flatMapToInt(Arrays::stream).max().orElse(0) + "  置けなかった物 " + plan.skipped);
        if (plan.skipped.size() > 2) fail("置けなかった物が " + plan.skipped.size() + " 件");
        if (plan.built.size() < 40) fail("建物が少なすぎる " + plan.built.size());
        // 歩いて届くか(登り1、降り3まで。水は不可)
        int H = 332, W = H * 2;
        int[] ys = new int[W * W];
        for (int i = 0; i < W * W; i++) ys[i] = g.surfaceY(i % W - H, i / W - H);
        int[] dist = walk(ys, col, plan.sea, water, d.blue(), 1), car = walk(ys, col, plan.sea, water, d.blue(), 2);
        Map<String, int[]> goals = new LinkedHashMap<>();
        for (MapDef.Flag f : d.flags()) goals.put("旗" + f.key(), new int[]{f.x(), f.z()});
        int n = 0;
        for (MapDef.Sector s : d.sectors()) {
            goals.put("攻撃側" + ++n, new int[]{s.attack().x(), s.attack().z()});
            goals.put("防衛側" + n, new int[]{s.defend().x(), s.defend().z()});
        }
        goals.put("赤本拠地", new int[]{d.red().x(), d.red().z()});
        StringBuilder b = new StringBuilder("  歩数/高さ:");
        for (Map.Entry<String, int[]> e : goals.entrySet()) {
            int x = e.getValue()[0], z = e.getValue()[1], k = (z + H) * W + x + H;
            b.append(' ').append(e.getKey()).append('=').append(dist[k]).append('/').append(ys[k]);
            if (dist[k] < 0) fail(e.getKey() + " (" + x + "," + z + ") へ歩いて届かない");
            else if (car[k] < 0) fail(e.getKey() + " (" + x + "," + z + ") へ幅5の車両が届かない");
        }
        OUT.println(b);
        // 両軍から旗までの近さの差。中央の旗ほど釣り合っていること
        int[] red = walk(ys, col, plan.sea, water, d.red(), 1);
        StringBuilder q = new StringBuilder("  青/赤からの歩数:");
        for (MapDef.Flag f : d.flags()) { int k = (f.z() + H) * W + f.x() + H; q.append(' ').append(f.key()).append('=').append(dist[k]).append('/').append(red[k]); }
        OUT.println(q);
        int open = 0, all = 0;
        for (int z = -300; z < 300; z += 4) for (int x = -300; x < 300; x += 4) { all++; if (dist[(z + H) * W + x + H] >= 0) open++; }
        OUT.println("  歩ける割合 " + open * 100 / all + "%");
        for (MapDef.Pad p : d.pads()) {
            int y = ys[(p.z() + H) * W + p.x() + H];
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (Math.abs(ys[(p.z() + dz + H) * W + p.x() + dx + H] - y) > 1) { fail("車両置き場 " + p.kind() + " " + p.side() + " (" + p.x() + "," + p.z() + ") が平らでない"); dx = 9; break; }
        }
    }

    /** step=1: 人(登り1)、2: 車両(登り2、周囲2マスに高い段差が無い) */
    private static int[] walk(int[] ys, int[][] col, int sea, int water, MapDef.Base from, int step) {
        int H = 332, W = H * 2;
        int[] dist = new int[W * W];
        Arrays.fill(dist, -1);
        ArrayDeque<Integer> q = new ArrayDeque<>();
        int s = (from.z() + H) * W + from.x() + H;
        dist[s] = 0;
        q.add(s);
        while (!q.isEmpty()) {
            int c = q.poll(), x = c % W, z = c / W;
            next:
            for (int[] a : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + a[0], nz = z + a[1], n = nz * W + nx;
                if (nx < 2 || nz < 2 || nx >= W - 2 || nz >= W - 2 || dist[n] >= 0 || ys[n] - ys[c] > step || ys[c] - ys[n] > 3) continue;
                if (ys[n] <= sea && col[nx - H + R][nz - H + R] == water) continue;
                if (step == 2) for (int i = -2; i <= 2; i += 2) for (int j = -2; j <= 2; j += 2) if (ys[n + j * W + i] - ys[n] > 3) continue next;
                dist[n] = dist[c] + 1;
                q.add(n);
            }
        }
        return dist;
    }
}
