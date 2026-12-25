package work.maiotanet.modernwarfare;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLocaleChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryHolder;

/** 個人の言語の切り替え。/mw lang と、言語が変わったときの表示の作り直し */
final class Languages implements Listener {
    private final ModernWarfarePlugin plugin;

    Languages(ModernWarfarePlugin plugin) { this.plugin = plugin; }

    @EventHandler
    public void onLocale(PlayerLocaleChangeEvent e) {
        // この知らせの間は getLocale() がまだ古いので、知らせの値を使う
        if (Lang.locale(e.getPlayer(), e.getLocale())) apply(e.getPlayer());
    }

    /** 前に入っていたときの言語が残っていれば消す。ほかの処理より先に行う */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onEnter(PlayerJoinEvent e) { Lang.forget(e.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        later(() -> { if (p.isOnline()) plugin.items().localize(p); });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { Lang.forget(e.getPlayer().getUniqueId()); }

    /** 他人が落とした物は、拾った人の言語にする。この知らせの間に束を差し替えると、入りきらない分が消えるので後で行う */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player p) later(() -> { if (p.isOnline()) plugin.items().localize(p); });
    }

    /** 箱などから取り出した物 */
    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getPlayer() instanceof Player p) later(() -> { if (p.isOnline()) plugin.items().localize(p); });
    }

    private void later(Runnable r) {
        if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, r);
    }

    /** 訳を読み直した後 */
    void refreshAll() {
        Sign.reload();
        for (Player p : Bukkit.getOnlinePlayers()) apply(p);
    }

    /** 開いている画面・TAB・右の情報欄・空中の文字・持ち物を、いまの言語にする */
    void apply(Player p) {
        Lang.as(p, () -> {
            InventoryHolder h = p.getOpenInventory().getTopInventory().getHolder();
            Class<?> owner = h == null ? null : h.getClass().getEnclosingClass();
            if (owner == GameMenu.class || owner == Armory.class || owner == Gunsmith.class) {
                p.closeInventory();                                 // 開き直せば新しい言語になる
                if (owner == GameMenu.class) plugin.game().menu().deploy(p);       // 出撃待ちなら出撃画面に戻る
            }
            plugin.items().localize(p);
            Match m = plugin.game().match();
            if (m != null && m.fighter(p.getUniqueId()) instanceof Trooper t) m.retitle(t);
            plugin.game().tab().relang(p.getUniqueId());
            Sign.sync(p);
        });
    }

    // ------------------------------------------------------------ /mw lang
    void command(CommandSender s, String[] a) {
        String arg = a.length < 2 ? "" : a[1].toLowerCase();
        if (arg.equals("export")) { export(s, a); return; }
        if (!(s instanceof Player p)) {
            s.sendMessage(Lang.t("command.lang-server", Lang.code(), String.join(", ", Lang.available())));
            return;
        }
        if (arg.isEmpty()) { list(p); return; }
        if (!Lang.personal()) { p.sendMessage(ChatColor.RED + Lang.t("command.lang-disabled")); return; }
        String code = null;
        if (!arg.equals("auto")) {
            String n = Lang.normalize(arg);
            code = n == null ? null : Lang.match(n);
            if (code == null) { p.sendMessage(ChatColor.RED + Lang.t("command.lang-unknown", a[1], String.join(", ", Lang.available()))); return; }
        }
        Lang.choose(p, code);
        apply(p);
        boolean auto = code == null;
        Lang.send(p, () -> ChatColor.GREEN + Lang.t(auto ? "command.lang-auto" : "command.lang-changed", Lang.name(Lang.of(p))));
    }

    private void list(Player p) {
        p.sendMessage(ChatColor.GOLD + Lang.t("command.lang-current", Lang.name(Lang.of(p)), Lang.of(p),
                Lang.t(Lang.chosen(p) != null ? "command.lang-by-choice" : "command.lang-by-auto")));
        if (!Lang.personal()) { p.sendMessage(ChatColor.GRAY + Lang.t("command.lang-disabled")); return; }
        p.sendMessage(ChatColor.GRAY + Lang.t("command.lang-pick"));
        for (String c : Lang.available()) choice(p, (c.equals(Lang.of(p)) ? ChatColor.GREEN : ChatColor.WHITE) + "  " + Lang.name(c) + ChatColor.GRAY + " (" + c + ")", c);
        choice(p, ChatColor.YELLOW + "  " + Lang.t("command.lang-auto-label"), "auto");
    }

    private void choice(Player p, String label, String arg) {
        TextComponent t = new TextComponent(TextComponent.fromLegacyText(label));
        t.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/mw lang " + arg));
        p.spigot().sendMessage(t);
    }

    private void export(CommandSender s, String[] a) {
        if (!s.hasPermission("modernwarfare.admin")) { s.sendMessage(Lang.t("common.no-permission")); return; }
        if (a.length < 3) { s.sendMessage(Lang.t("command.lang-export-usage")); return; }
        String c = Lang.normalize(a[2]);
        if (c == null) { s.sendMessage(Lang.t("command.lang-bad", a[2])); return; }
        int n = Lang.export(plugin, c);
        s.sendMessage(n < 0 ? Lang.t("command.lang-failed", c) : Lang.t("command.lang-exported", c, n));
    }
}
