import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.lwjgl.sdl.SDLVideo;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** 紹介動画の撮影用。26.3 のクライアントを窓を隠して起動し、127.0.0.1 の命令で視点とキーを動かし、描いた画面を ffmpeg へ流す。
 * 命令(1行1つ): wait ms / look yaw pitch ms / turn dyaw dpitch ms / key 名前 0|1 / tap 名前 / cmd 文字 / gui 0|1 / fly|line x y z yaw pitch ms / slot 番号 / close / shot 出力.png / rec 出力.mp4 / stop / pos / quit
 * snd 名前の一部 秒(直近に再生された回数) / track 0|1(見えている敵へ視線を向け続ける)。rec した場面には、鳴った音の記録 <名前>.snd も残す */
public final class Cam {
    static final int FPS = 30;
    static volatile float fromYaw, fromPitch, toYaw, toPitch;
    static volatile double[] fly;           // 観戦中の移動: 始点xyz 終点xyz
    static volatile boolean smooth;
    static volatile long lookAt, lookFor = 0;
    static volatile Process enc;
    static BlockingQueue<int[]> frames;
    static Thread writer;
    static final Deque<Object[]> heard = new ConcurrentLinkedDeque<>();          // 再生された音: 時刻(ns), 内容
    static volatile long recAt;
    static volatile boolean track;
    static net.minecraft.world.entity.Entity foe;

    static boolean clear(Minecraft m, net.minecraft.world.entity.Entity e) {
        var eye = m.player.getEyePosition();
        var to = e.position().add(0, e.getBbHeight() * .75, 0);
        return m.level.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, m.player)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    static void aim(Minecraft m) {
        if (m.player == null || m.level == null) return;
        if (foe == null || foe.isRemoved() || !foe.isAlive() || !clear(m, foe)) {
            foe = null; double bd = 55;
            for (var e : m.level.entitiesForRendering()) {
                if (!(e instanceof net.minecraft.world.entity.decoration.Mannequin) || !e.isAlive() || e.getTeam() == null || m.player.getTeam() == null || e.getTeam().getName().equals(m.player.getTeam().getName())) continue;
                var d = e.position().subtract(m.player.position());
                double turn = Math.abs(net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(-d.x, d.z)) - m.player.getYRot())), q = d.length() + turn * .5;
                if (turn < 70 && q < bd && clear(m, e)) { bd = q; foe = e; }
            }
        }
        if (foe == null) return;
        var d = foe.position().add(0, foe.getBbHeight() * .72, 0).subtract(m.player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        m.player.setYRot(m.player.getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - m.player.getYRot()) * .14f);
        m.player.setXRot(m.player.getXRot() + (pitch - m.player.getXRot()) * .14f);
    }
    static volatile String recTo;

    /** クライアントが実際に再生した音を記録する。撮影したら <名前>.snd に「録画開始からの ms, ファイル, 音量, 高さ, 右, 前, 距離, 届く距離」で残す */
    static void hear(Minecraft m) {
        m.getSoundManager().addListener((i, e, range) -> {
            if (m.player == null || i.getSound() == null) return;
            var c = m.gameRenderer.mainCamera().position();
            double x = i.getX() - c.x, y = i.getY() - c.y, z = i.getZ() - c.z, yaw = Math.toRadians(m.player.getYRot());
            if (i.isRelative()) x = y = z = 0;
            heard.add(new Object[]{System.nanoTime(), String.format(Locale.ROOT, "%s %.4f %.4f %.2f %.2f %.2f %d", i.getSound().getLocation(), i.getVolume(), i.getPitch(),
                    -x * Math.cos(yaw) - z * Math.sin(yaw), -x * Math.sin(yaw) + z * Math.cos(yaw), Math.sqrt(x * x + y * y + z * z), i.isRelative() ? 0 : i.getSound().getAttenuationDistance())});
            while (heard.size() > 20000) heard.poll();
        });
    }

    public static void main(String[] a) throws Exception {
        Thread t = new Thread(Cam::serve, "cam");
        t.setDaemon(true);
        t.start();
        net.minecraft.client.main.Main.main(a);
    }

    static void serve() {
        try {
            Minecraft mc;
            while ((mc = Minecraft.getInstance()) == null || mc.getWindow() == null) Thread.sleep(20);
            Minecraft m = mc;
            m.execute(() -> SDLVideo.SDL_HideWindow(m.getWindow().handle()));
            while (m.getSoundManager() == null) Thread.sleep(20);
            hear(m);
            Thread look = new Thread(() -> loop(m), "cam-frame");
            look.setDaemon(true);
            look.start();
            try (ServerSocket s = new ServerSocket(Integer.getInteger("cam.port", 25990), 4, InetAddress.getLoopbackAddress())) {
                while (true) try (Socket c = s.accept()) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
                    PrintWriter w = new PrintWriter(new OutputStreamWriter(c.getOutputStream(), StandardCharsets.UTF_8), true);
                    for (String l; (l = r.readLine()) != null; ) if (!l.isBlank()) try { w.println(run(m, l.trim())); } catch (Exception e) { w.println("ERR " + e); }
                } catch (IOException e) { }              // 相手が途中で切っても受け付けを続ける
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    static <T> T on(Minecraft m, Callable<T> f) throws Exception {
        CompletableFuture<T> r = new CompletableFuture<>();
        m.execute(() -> { try { r.complete(f.call()); } catch (Throwable e) { r.completeExceptionally(e); } });
        return r.get(20, TimeUnit.SECONDS);
    }

    static KeyMapping key(Minecraft m, String n) {
        for (KeyMapping k : m.options.keyMappings) if (k.getName().equals("key." + n)) return k;
        throw new IllegalArgumentException(n);
    }

    static String run(Minecraft m, String l) throws Exception {
        String[] a = l.split("\\s+");
        switch (a[0]) {
            case "wait" -> Thread.sleep(Long.parseLong(a[1]));
            case "fly", "line" -> {           // fly=始めと終わりをなめらかに line=等速
                double[] c = on(m, () -> new double[]{m.player.getX(), m.player.getY(), m.player.getZ()});
                run(m, "look " + a[4] + " " + a[5] + " " + a[6]);
                smooth = a[0].equals("fly");
                fly = new double[]{c[0], c[1], c[2], Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3])};
            }
            case "look", "turn" -> {
                fly = null; smooth = true;
                float[] c = on(m, () -> new float[]{m.player.getYRot(), m.player.getXRot()});
                boolean rel = a[0].equals("turn");
                fromYaw = c[0]; fromPitch = c[1];
                float y = Float.parseFloat(a[1]);
                toYaw = rel ? c[0] + y : c[0] + (float) (((y - c[0]) % 360 + 540) % 360 - 180);
                toPitch = rel ? c[1] + Float.parseFloat(a[2]) : Float.parseFloat(a[2]);
                lookFor = Math.max(1, Long.parseLong(a[3])); lookAt = System.nanoTime();
            }
            case "key" -> on(m, () -> {
                key(m, a[1]).setDown(a[2].equals("1"));
                if (a[1].equals("attack")) { java.lang.reflect.Field g = net.minecraft.client.MouseHandler.class.getDeclaredField("mouseGrabbed"); g.setAccessible(true); g.setBoolean(m.mouseHandler, a[2].equals("1")); }     // 長押しは、マウスを掴んでいるときだけ続く
                return 0;
            });
            case "tap" -> on(m, () -> { KeyMapping.click(InputConstants.getKey(key(m, a[1]).saveString())); return 0; });
            case "cmd" -> on(m, () -> { m.player.connection.sendCommand(l.substring(4)); return 0; });
            case "gui" -> on(m, () -> { if (m.gui.hud.isHidden() != a[1].equals("0")) m.gui.hud.toggle(); return 0; });
            case "slot" -> on(m, () -> { m.gameMode.handleContainerInput(m.player.containerMenu.containerId, Integer.parseInt(a[1]), 0, net.minecraft.world.inventory.ContainerInput.PICKUP, m.player); return 0; });
            case "close" -> on(m, () -> { if (m.player != null) m.player.closeContainer(); return 0; });
            case "pos" -> { return on(m, () -> m.player == null ? "none" : m.player.getX() + " " + m.player.getY() + " " + m.player.getZ() + " " + m.player.getYRot() + " " + m.player.getXRot() + " fps " + m.getFps() + " " + m.getWindow().getWidth() + "x" + m.getWindow().getHeight()); }
            case "shot" -> { CompletableFuture<Integer> d = new CompletableFuture<>(); on(m, () -> { Screenshot.takeScreenshot(m.gameRenderer.mainRenderTarget(), i -> { try (i) { i.writeToFile(Path.of(a[1])); d.complete(1); } catch (IOException e) { d.completeExceptionally(e); } }); return 0; }); d.get(20, TimeUnit.SECONDS); }
            case "rec" -> {
                int w = m.getWindow().getWidth(), h = m.getWindow().getHeight();
                frames = new ArrayBlockingQueue<>(90);
                enc = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", w + "x" + h, "-r", "" + FPS, "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "14", "-pix_fmt", "yuv420p", a[1]).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.INHERIT).start();
                Process p = enc; BlockingQueue<int[]> q = frames;
                writer = new Thread(() -> {
                    try (OutputStream o = p.getOutputStream()) {
                        ByteBuffer b = ByteBuffer.allocate(w * h * 4).order(ByteOrder.LITTLE_ENDIAN);
                        for (int[] f; (f = q.take()).length > 0; ) { b.asIntBuffer().put(f, 0, w * h); o.write(b.array()); }
                    } catch (Exception e) { e.printStackTrace(); }
                });
                writer.start();
                recAt = System.nanoTime(); recTo = a[1];
            }
            case "snd" -> {               // 直近 <秒> に再生された <名前> を含む音の数
                long from = System.nanoTime() - (long) (Double.parseDouble(a[2]) * 1e9);
                return "" + heard.stream().filter(h -> (long) h[0] > from && h[1].toString().contains(a[1])).count();
            }
            case "stop" -> {
                StringBuilder b = new StringBuilder();
                for (Object[] h : heard) if ((long) h[0] > recAt - 4_000_000_000L) b.append(((long) h[0] - recAt) / 1_000_000).append(' ').append(h[1]).append('\n');
                Files.writeString(Path.of(recTo.replaceAll("\\.mp4$", ".snd")), b);
                Process p = enc; enc = null; Thread.sleep(300); frames.put(new int[0]); writer.join(); p.waitFor(); }
            case "track" -> { track = a[1].equals("1"); }        // 見えている敵へ視線を向け続ける
            case "quit" -> m.execute(m::stop);
            default -> { return "?"; }
        }
        return "ok";
    }

    /** 描画のたびに視点を補間し、一定の間隔で画面を取り出す */
    static void loop(Minecraft m) {
        long next = System.nanoTime(); int[] last = null;
        while (true) {
            try {
                on(m, () -> {
                    if (track) aim(m);
                    if (lookFor > 0 && m.player != null) {
                        double t = Math.min(1, (System.nanoTime() - lookAt) / 1e6 / lookFor), e = smooth ? t * t * (3 - 2 * t) : t;
                        m.player.setYRot((float) (fromYaw + (toYaw - fromYaw) * e)); m.player.setXRot((float) (fromPitch + (toPitch - fromPitch) * e));
                        double[] f = fly;
                        if (f != null) { m.player.setPos(f[0] + (f[3] - f[0]) * e, f[1] + (f[4] - f[1]) * e, f[2] + (f[5] - f[2]) * e); m.player.setDeltaMovement(0, 0, 0); m.player.setOldPosAndRot(); }
                        if (t >= 1) lookFor = 0;
                    }
                    return 0;
                });
                long now = System.nanoTime();
                if (enc == null) { next = now; Thread.sleep(4); continue; }
                if (now < next) { Thread.sleep(2); continue; }
                int n = 0;
                while (next <= now) { next += 1_000_000_000L / FPS; n++; }
                int k = n; BlockingQueue<int[]> q = frames;
                on(m, () -> { Screenshot.takeScreenshot(m.gameRenderer.mainRenderTarget(), i -> { try (i) { int[] px = i.getPixelsABGR(); for (int j = 0; j < k; j++) q.offer(px); } }); return 0; });
            } catch (Exception e) { try { Thread.sleep(100); } catch (InterruptedException x) { return; } }
        }
    }
}
