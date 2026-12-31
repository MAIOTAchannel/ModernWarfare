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

    /** アドオンのパック。本体のパックの後に送る */
    private record Extra(org.bukkit.plugin.Plugin owner, UUID id, byte[] data, byte[] sha1) {
        String path() { return "/" + HexFormat.of().formatHex(sha1) + ".zip"; }
    }
    private volatile java.util.List<Extra> extras = java.util.List.of();

    void add(org.bukkit.plugin.Plugin owner, byte[] zip) {
        try {
            byte[] sha = MessageDigest.getInstance("SHA-1").digest(zip);
            java.util.List<Extra> l = new java.util.ArrayList<>(extras);
            Extra x = new Extra(owner, UUID.nameUUIDFromBytes(("modernwarfare:" + owner.getName() + l.stream().filter(o -> o.owner == owner).count()).getBytes(StandardCharsets.UTF_8)), zip, sha);
            l.add(x);
            extras = java.util.List.copyOf(l);
            keep(owner.getName() + "-ResourcePack.zip", zip);
            for (Player p : Bukkit.getOnlinePlayers()) send(p, x);
        } catch (IOException | NoSuchAlgorithmException e) {
            plugin.getLogger().log(Level.SEVERE, Lang.t("log.core.pack-prepare-failed"), e);
        }
    }

    void remove(org.bukkit.plugin.Plugin owner) {
        for (Extra x : extras) if (x.owner == owner) for (Player p : Bukkit.getOnlinePlayers()) p.removeResourcePack(x.id);
        extras = extras.stream().filter(x -> x.owner != owner).toList();
    }

    private void send(Player p, Extra x) {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("resource-pack");
        if (c == null || !c.getBoolean("send")) return;
        String url = c.getString("addons." + x.owner.getName(), ""), at = !url.isEmpty() ? url : http == null ? null : base(p);
        if (at == null) { plugin.getLogger().warning(Lang.t("log.core.pack-addon-no-url", x.owner.getName())); return; }
        Lang.as(p, () -> p.addResourcePack(x.id, url.isEmpty() ? at + x.path() : url, x.sha1, ChatColor.GREEN + Lang.t("pack.prompt"), c.getBoolean("required")));
    }

    /** 手動配布・外部公開用の写し */
    private void keep(String name, byte[] data) throws IOException {
        Path out = plugin.getDataFolder().toPath().resolve(name);
        if (!Files.exists(out) || Files.size(out) != data.length || !java.util.Arrays.equals(Files.readAllBytes(out), data)) Files.write(out, data);
    }
    private ExecutorService pool;

    PackServer(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    void start() {
        try (InputStream in = plugin.getResource(NAME)) {
            if (in == null) { plugin.getLogger().severe(Lang.t("log.core.pack-missing")); return; }
            data = in.readAllBytes();
            sha1 = MessageDigest.getInstance("SHA-1").digest(data);
            keep(NAME, data);
        } catch (IOException | NoSuchAlgorithmException e) {
            plugin.getLogger().log(Level.SEVERE, Lang.t("log.core.pack-prepare-failed"), e);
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
                    String want = x.getRequestURI().getPath();
                    byte[] data = want.equals(path()) ? this.data : extras.stream().filter(o -> o.path().equals(want)).map(Extra::data).findFirst().orElse(null);
                    if (data == null) { x.sendResponseHeaders(404, -1); return; }
                    x.getResponseHeaders().set("Content-Type", "application/zip");
                    boolean head = x.getRequestMethod().equals("HEAD");
                    x.sendResponseHeaders(200, head ? -1 : data.length);
                    if (!head) x.getResponseBody().write(data);
                }
            });
            http.start();
            plugin.getLogger().info(Lang.t("log.core.pack-serving", http.getAddress().getPort(), path()));
        } catch (IOException | IllegalArgumentException e) {
            http = null;
            plugin.getLogger().severe(Lang.t("log.core.pack-port-failed", e.getMessage()));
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
        Lang.as(p, () -> p.addResourcePack(id, url, sha1, ChatColor.GREEN + Lang.t("pack.prompt"), c.getBoolean("required")));
        for (Extra x : extras) send(p, x);
        return true;
    }

    String url(Player p) {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("resource-pack");
        if (c == null || !c.getBoolean("send")) return null;
        String url = c.getString("url", "");
        if (!url.isEmpty()) return url;
        String at = http == null ? null : base(p);
        return at == null ? null : at + path();
    }

    /** 同梱の配布サーバーの、この人から見たアドレス */
    private String base(Player p) {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("resource-pack");
        String host = c.getString("builtin.public-host", "");
        if (host.isEmpty()) host = hostOnly(hosts.get(p.getUniqueId()));
        if (host.isEmpty()) host = p.getAddress() != null && p.getAddress().getAddress().isLoopbackAddress() ? "127.0.0.1" : Bukkit.getIp();
        if (host.isEmpty()) { plugin.getLogger().warning(Lang.t("log.core.pack-no-address")); return null; }
        return "http://" + host + ":" + http.getAddress().getPort();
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
            case DECLINED -> e.getPlayer().sendMessage(ChatColor.YELLOW + Lang.t("pack.declined"));
            case FAILED_DOWNLOAD, INVALID_URL -> {
                e.getPlayer().sendMessage(ChatColor.RED + Lang.t("pack.failed"));
                plugin.getLogger().warning(Lang.t("log.core.pack-player-failed", e.getPlayer().getName(), url(e.getPlayer())));
            }
            default -> { }
        }
    }
}
