package work.maiotanet.modernwarfare;

import com.sun.net.httpserver.HttpServer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

/** 同梱のリソースパックを HTTP で配り、参加者へ送る */
public final class PackServer implements Listener {
    private static final String NAME = "ModernWarfare-ResourcePack.zip";
    private final ModernWarfarePlugin plugin;
    private final Map<UUID, String> hosts = new HashMap<>();
    private byte[] data, sha1;
    private HttpServer http;
    private ExecutorService pool;

    PackServer(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    void start() {
        try (InputStream in = plugin.getResource(NAME)) {
            if (in == null) { plugin.getLogger().severe("リソースパックが同梱されていません"); return; }
            data = in.readAllBytes();
            sha1 = MessageDigest.getInstance("SHA-1").digest(data);
            Path out = plugin.getDataFolder().toPath().resolve(NAME);       // 手動配布・外部公開用の写し
            if (!Files.exists(out) || Files.size(out) != data.length || !java.util.Arrays.equals(Files.readAllBytes(out), data)) Files.write(out, data);
        } catch (IOException | NoSuchAlgorithmException e) {
            plugin.getLogger().log(Level.SEVERE, "リソースパックを準備できません", e);
            return;
        }
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("resource-pack");
        if (c == null || !c.getBoolean("send") || !c.getString("url", "").isEmpty() || !c.getBoolean("builtin.enabled")) return;
        try {
            http = HttpServer.create(new InetSocketAddress(c.getString("builtin.bind", "0.0.0.0"), c.getInt("builtin.port", 8163)), 0);
            pool = Executors.newFixedThreadPool(4, r -> {
                Thread t = new Thread(r, "ModernWarfare-Pack");
                t.setDaemon(true);
                return t;
            });
            http.setExecutor(pool);
            http.createContext("/", x -> {
                try (x) {
                    if (!x.getRequestURI().getPath().equals(path())) { x.sendResponseHeaders(404, -1); return; }
                    x.getResponseHeaders().set("Content-Type", "application/zip");
                    boolean head = x.getRequestMethod().equals("HEAD");
                    x.sendResponseHeaders(200, head ? -1 : data.length);
                    if (!head) x.getResponseBody().write(data);
                }
            });
            http.start();
            plugin.getLogger().info("リソースパックを配布中: ポート " + http.getAddress().getPort() + path());
        } catch (IOException | IllegalArgumentException e) {
            http = null;
            plugin.getLogger().severe("リソースパック配布用のポートを開けません(" + e.getMessage() + ")。config.yml の resource-pack を確認してください");
        }
    }

    private String path() { return "/" + HexFormat.of().formatHex(sha1) + ".zip"; }

    void stop() {
        if (http != null) http.stop(0);
        if (pool != null) pool.shutdownNow();
    }

    @EventHandler
    public void onLogin(PlayerLoginEvent e) { if (e.getHostname() != null) hosts.put(e.getPlayer().getUniqueId(), e.getHostname()); }

    @EventHandler public void onJoin(PlayerJoinEvent e) { Bukkit.getScheduler().runTaskLater(plugin, () -> { if (e.getPlayer().isOnline()) send(e.getPlayer()); }, 20); }
    @EventHandler public void onQuit(PlayerQuitEvent e) { hosts.remove(e.getPlayer().getUniqueId()); }

    public boolean send(Player p) {
        String url = url(p);
        if (sha1 == null || url == null) return false;
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("resource-pack");
        UUID id = UUID.nameUUIDFromBytes("modernwarfare".getBytes(StandardCharsets.UTF_8));
        p.addResourcePack(id, url, sha1, ChatColor.GREEN + "ModernWarfare の兵器・装備の3Dモデルです", c.getBoolean("required"));
        return true;
    }

    String url(Player p) {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("resource-pack");
        if (c == null || !c.getBoolean("send")) return null;
        String url = c.getString("url", "");
        if (!url.isEmpty()) return url;
        if (http == null) return null;
        String host = c.getString("builtin.public-host", "");
        if (host.isEmpty()) host = hostOnly(hosts.get(p.getUniqueId()));
        if (host.isEmpty()) host = p.getAddress() != null && p.getAddress().getAddress().isLoopbackAddress() ? "127.0.0.1" : Bukkit.getIp();
        if (host.isEmpty()) { plugin.getLogger().warning("配布アドレスを決められません。resource-pack.builtin.public-host を設定してください"); return null; }
        return "http://" + host + ":" + http.getAddress().getPort() + path();
    }

    /** 接続時のアドレス "host:port" からポートと余分な印を除く */
    static String hostOnly(String h) {
        if (h == null) return "";
        int z = h.indexOf('\0');
        if (z >= 0) h = h.substring(0, z);
        if (h.startsWith("[")) return h.substring(0, h.indexOf(']') + 1);
        int c = h.lastIndexOf(':');
        if (c >= 0 && h.indexOf(':') == c) h = h.substring(0, c);
        else if (c >= 0) h = "[" + h.substring(0, c) + "]";
        return h.endsWith(".") ? h.substring(0, h.length() - 1) : h;
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent e) {
        switch (e.getStatus()) {
            case DECLINED -> e.getPlayer().sendMessage(ChatColor.YELLOW + "リソースパックを使わないと、兵器が紙や見えない物として表示されます。/mw pack でもう一度受け取れます");
            case FAILED_DOWNLOAD, INVALID_URL -> {
                e.getPlayer().sendMessage(ChatColor.RED + "リソースパックを取得できませんでした。サーバー管理者に連絡してください");
                plugin.getLogger().warning(e.getPlayer().getName() + " がリソースパックを取得できません: " + url(e.getPlayer()));
            }
            default -> { }
        }
    }
}
