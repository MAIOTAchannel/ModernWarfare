package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** TAB の成績表(対戦中)と、待機ワールドの分隊の表示 */
final class Tab {
    /** 成績表の1行。skin は頭の絵を写す本人(無ければ null)、order が大きいほど上 */
    record Row(UUID id, String profile, UUID skin, int latency, int order, String text) {}

    /** 見ている人の画面に、いま出ているもの */
    private static final class View {
        final Map<UUID, Row> rows = new HashMap<>();
        final Set<UUID> hidden = new HashSet<>();      // 一覧から隠した本物のプレイヤー
        String head = "", foot = "";
        int runs;
    }

    private static final int ROWS = 20;         // クライアントの1列の行数
    private static final int TURN = 80;         // 入りきらないとき、次のページへ替える間隔(tick)

    private final Game game;
    private final Map<UUID, View> views = new HashMap<>();
    private final Map<UUID, String> lobby = new HashMap<>();

    Tab(Game game) { this.game = game; }

    /** 1秒ごと */
    void tick() {
        Match x = game.match();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (x != null && x.fighters.get(p.getUniqueId()) instanceof Trooper t) show(x, t);
            else {
                if (views.containsKey(p.getUniqueId())) clear(p.getUniqueId());
                Lang.as(p, () -> lobby(p));
            }
        }
    }

    void show(Match x, Trooper t) { Lang.as(t.player(), () -> draw(x, t)); }

    /** 言語が変わった人の見出しは、次に必ず送り直す */
    void relang(UUID id) {
        lobby.remove(id);
        View v = views.get(id);
        if (v != null) v.runs = 0;
    }

    private void draw(Match x, Trooper t) {
        Player p = t.player();
        if (p == null) return;
        lobby.remove(t.id);
        View v = views.computeIfAbsent(t.id, k -> new View());
        boolean all = v.runs++ % 10 == 0;           // 取りこぼしや再表示に備え、ときどき隠し直す
        List<Row> add = new ArrayList<>(), change = new ArrayList<>();
        Set<UUID> gone = new HashSet<>(v.rows.keySet());
        for (Row r : rows(x, t)) {
            gone.remove(r.id);
            Row old = v.rows.put(r.id, r);
            if (old == null) add.add(r); else if (!old.equals(r)) change.add(r);
        }
        v.rows.keySet().removeAll(gone);
        Nms.tabRemove(p, gone);
        Nms.tabPut(p, add, true);
        Nms.tabPut(p, change, false);
        List<UUID> hide = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        for (Player o : Bukkit.getOnlinePlayers()) if (p.canSee(o)) {
            seen.add(o.getUniqueId());
            if (all || !v.hidden.contains(o.getUniqueId())) hide.add(o.getUniqueId());
        }
        v.hidden.clear();
        v.hidden.addAll(seen);
        Nms.tabListed(p, hide, false);
        String head = head(x), foot = foot(t);
        if (all || !head.equals(v.head) || !foot.equals(v.foot)) p.setPlayerListHeaderFooter(v.head = head, v.foot = foot);
    }

    /** 成績表を消して、ふつうの一覧に戻す */
    void clear(UUID id) {
        View v = views.remove(id);
        Player p = Bukkit.getPlayer(id);
        if (v == null || p == null) return;
        Nms.tabRemove(p, v.rows.keySet());
        List<UUID> back = new ArrayList<>();
        for (Player o : Bukkit.getOnlinePlayers()) if (p.canSee(o)) back.add(o.getUniqueId());
        Nms.tabListed(p, back, true);
        p.setPlayerListHeaderFooter("", "");
    }

    /** 抜けた人のことは忘れる。入り直すと一覧は作り直される */
    void forget(UUID id) {
        views.remove(id);
        lobby.remove(id);
        for (View v : views.values()) v.hidden.remove(id);
    }

    void shutdown() {
        for (UUID id : List.copyOf(views.keySet())) clear(id);
        for (UUID id : lobby.keySet()) if (Bukkit.getPlayer(id) instanceof Player p) p.setPlayerListHeaderFooter("", "");
        lobby.clear();
    }

    /** 待機ワールドでは、ふつうの一覧の上下に自分の分隊を出す */
    private void lobby(Player p) {
        UUID id = p.getUniqueId();
        if (!game.lobby().in(p)) {
            if (lobby.remove(id) != null) p.setPlayerListHeaderFooter("", "");
            return;
        }
        Party q = game.party(id);
        String foot;
        if (q == null) foot = ChatColor.GRAY + Lang.t("tab.no-party");
        else {
            List<String> l = new ArrayList<>();
            for (UUID u : q.members) l.add((u.equals(q.leader()) ? "★" : "") + Bukkit.getOfflinePlayer(u).getName());
            foot = ChatColor.GREEN + Lang.t("tab.party", String.join(", ", l), Lang.t(q.fill ? "party.fill" : "party.no-fill"));
        }
        if (foot.equals(lobby.put(id, foot))) return;
        p.setPlayerListHeaderFooter(ChatColor.GOLD + Lang.t("tab.lobby"), foot);
    }

    private static UUID uuid(String s) { return UUID.nameUUIDFromBytes(("mw_tab" + s).getBytes(StandardCharsets.UTF_8)); }

    private static Row row(UUID id, UUID skin, int latency, int slot, String text) {
        return new Row(id, "mw" + id.toString().replace("-", "").substring(0, 14), skin, latency, 1000 - slot, text);
    }

    /** 左の列が青軍、右の列が赤軍。4列では幅が足りず文字が重なるので、必ず2列にし、入りきらない人はページを替えて全員出す。自分の分隊はいつも出す */
    private List<Row> rows(Match x, Trooper me) {
        Map<Side, List<Fighter>> teams = new HashMap<>();
        for (Side s : Side.values()) teams.put(s, new ArrayList<>());
        for (Fighter f : x.fighters.values()) teams.get(f.side).add(f);
        boolean playing = x.phase == Match.Phase.PLAYING;
        List<Row> out = new ArrayList<>(ROWS * 2);
        for (Side s : Side.values()) {
            boolean own = s == me.side;
            List<Fighter> l = teams.get(s);
            l.sort(Comparator.comparingInt((Fighter f) -> own && f.squad == me.squad ? 0 : 1).thenComparingInt(f -> -f.score).thenComparingInt(f -> -f.kills).thenComparing(f -> f.name));
            int end = out.size() + ROWS;
            String head = s.chat + "" + ChatColor.BOLD + s.label() + ChatColor.RESET + ChatColor.WHITE + " " + (x.phase == Match.Phase.ENDED ? Lang.t("tab.players", l.size()) : Lang.t("tab.alive", l.stream().filter(f -> f.alive).count(), l.size()));
            if (x.tickets.containsKey(s)) head += "  " + Lang.t("tab.tickets", x.mode == Match.Mode.BREAKTHROUGH && s == Side.RED ? Lang.t("tab.defend") : String.valueOf((int) Math.ceil(x.tickets.get(s))));
            out.add(row(uuid("head" + s), null, 0, out.size(), head));
            int pages = 1, page = 0;
            List<Fighter> shown = l;
            if (l.size() >= ROWS) {
                int pin = !own ? 0 : Math.min(Squad.SIZE, (int) l.stream().filter(f -> f.squad == me.squad).count()), each = ROWS - 2 - pin;
                pages = (l.size() - pin + each - 1) / each;
                page = game.now() / TURN % pages;
                shown = new ArrayList<>(l.subList(0, pin));
                shown.addAll(l.subList(pin + page * each, Math.min(l.size(), pin + (page + 1) * each)));
            }
            for (Fighter f : shown) {
                boolean dead = playing && !f.alive && !(f.down && own);
                Player p = f instanceof Trooper t ? t.player() : null;
                String name = (dead ? ChatColor.GRAY : own && f.squad == me.squad ? ChatColor.GREEN : ChatColor.WHITE) + "" + (f == me ? ChatColor.BOLD : "") + f.name + ChatColor.RESET;
                out.add(row(uuid(f.id.toString()), p == null ? null : f.id, p == null ? 0 : p.getPing(), out.size(),
                        f.mark(own, playing) + " " + name + (f instanceof Bot ? ChatColor.GRAY + " NPC" : "") + ChatColor.WHITE + "  " + f.kills + "/" + f.deaths + "  " + ChatColor.YELLOW + f.score));
            }
            while (out.size() < end - 1) out.add(row(uuid("blank" + out.size()), null, 0, out.size(), ""));
            if (pages > 1) out.add(row(uuid("more" + s), null, 0, out.size(), ChatColor.GRAY + Lang.t("tab.page", page + 1, pages)));
            while (out.size() < end) out.add(row(uuid("blank" + out.size()), null, 0, out.size(), ""));
        }
        return out;
    }

    private String head(Match x) {
        String state = switch (x.phase) {
            case LOADING -> Lang.t("tab.loading");
            case PLAYING -> { int left = x.timeLeft(); yield Lang.t("tab.time", left / 60, String.format("%02d", left % 60)); }
            case ENDED -> x.winner == null ? Lang.t("tab.ended") : Lang.t("tab.winner", x.winner.text());
        };
        return ChatColor.GOLD + x.mode.label() + ChatColor.WHITE + "  " + Lang.map(x.map) + "\n" + state;
    }

    private String foot(Trooper t) {
        return ChatColor.WHITE + Lang.t("tab.you", t.kills, t.deaths, t.score, t.captures) + "\n"
                + ChatColor.GRAY + Lang.t("tab.columns") + "\n"
                + Lang.t("tab.legend");
    }
}
