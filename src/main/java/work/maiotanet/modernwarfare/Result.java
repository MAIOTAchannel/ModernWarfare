package work.maiotanet.modernwarfare;

import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** 試合後の成績表。上空に置いた板を、全員に正面から見せる */
final class Result {
    /** 1チームに載せる人数。入らない人の成績は、いちばん下の自分の行で分かる */
    private static final int ROWS = 16;
    /** 置いてから視点を移すまで。先に実体をクライアントへ届ける */
    private static final int WAIT = 10;
    /** 文字の倍率、1ドットと1行の大きさ、板までの距離 */
    private static final float SCALE = 0.62f;
    private static final double DOT = 0.025 * SCALE, LINE = 0.25 * SCALE, AWAY = 4.3;
    /** 名前の列の幅(空白の数。1つ4ドット)。左端をそろえるため、見出しの行をこの幅にする */
    private static final int NAME = 33;

    private final ModernWarfarePlugin plugin;
    private final Match match;
    private final Map<Side, List<Fighter>> teams = new EnumMap<>(Side.class);       // 終わった時点の順位。後で抜けた人も残す
    private final List<Entity> props = new ArrayList<>();
    private ItemDisplay camera;
    private Location at;
    private int openAt;

    Result(ModernWarfarePlugin plugin, Match match) {
        this.plugin = plugin;
        this.match = match;
        for (Side s : Side.values()) teams.put(s, match.fighters.values().stream().filter(f -> f.side == s)
                .sorted(Comparator.comparingInt((Fighter f) -> -f.score).thenComparingInt(f -> -f.kills).thenComparingInt(f -> f.deaths).thenComparing(f -> f.name)).toList());
    }

    /** 毎 tick。見せ終えるまで true */
    boolean play(int now) {
        int length = plugin.getConfig().getInt("game.result-seconds", 15) * 20;
        if (length <= 0) return false;
        if (camera == null) { openAt = now; open(); }
        if (now - openAt >= WAIT) for (Trooper t : match.troopers()) watch(t.player());
        return now - openAt < WAIT + length;
    }

    private void open() {
        at = match.bases.get(Side.BLUE).clone();
        at.setY(match.world.getMaxHeight() - 20);
        at.setYaw(180);             // 北向き。画面の右が +X
        at.setPitch(0);
        camera = match.world.spawn(at, ItemDisplay.class, d -> d.setPersistent(false));
        match.closeHud();
        for (Trooper t : match.troopers()) {
            Player p = t.player();
            if (p == null || p.getGameMode() != GameMode.SPECTATOR) continue;
            p.setSpectatorTarget(null);
            p.teleport(at);
        }
        double top = LINE * (ROWS + 6) / 2, bottom = top - LINE * (ROWS + 6.5);
        props.add(match.world.spawn(spot(0, bottom - LINE, -0.05), BlockDisplay.class, d -> {
            d.setPersistent(false);
            d.setBlock(Material.BLACK_CONCRETE.createBlockData());
            d.setBrightness(new Display.Brightness(15, 15));
            float w = (float) (DOT * 520), h = (float) (top - bottom + LINE * 2);
            d.setTransformation(new Transformation(new Vector3f(-w / 2, 0, 0), new Quaternionf(), new Vector3f(w, h, 0.01f), new Quaternionf()));
        }));
        text(0, top - LINE * 0.6, 1.5f, () -> match.winner == null ? Lang.t("tab.ended") : Lang.t("match.winner", match.winner.text()), null);
        text(0, top - LINE * 1.7, 1, () -> ChatColor.GRAY + Lang.map(match.map) + " / " + match.mode.label(), null);
        for (Side s : Side.values()) table(s, s == Side.BLUE ? -128 : 128, bottom + LINE * 1.4);
        for (Trooper t : match.troopers()) {
            int place = teams.get(t.side).indexOf(t) + 1;
            if (place > 0) text(0, bottom - LINE * 0.2, 1.1f, () -> ChatColor.GREEN + Lang.t("match.result-you", place, teams.get(t.side).size(), t.score, t.kills, t.deaths, t.captures), p -> p.getUniqueId().equals(t.id));
        }
    }

    /** 1チーム分。列ごとに1つの文字にして、桁をそろえる */
    private void table(Side s, int middle, double y) {
        List<Fighter> l = teams.get(s);
        text(middle, y + LINE * (ROWS + 1), 1, () -> s.chat + "" + ChatColor.BOLD + s.label() + ChatColor.RESET + ChatColor.WHITE + "  " + Lang.t("tab.players", l.size()), null);
        column(l, middle - 116, y, TextDisplay.TextAlignment.CENTER, () -> "#", f -> ChatColor.GRAY + "" + (l.indexOf(f) + 1));
        column(l, middle - 40, y, TextDisplay.TextAlignment.LEFT, () -> " ".repeat(NAME), f -> (f instanceof Trooper ? ChatColor.YELLOW : ChatColor.WHITE) + f.name);
        column(l, middle + 43, y, TextDisplay.TextAlignment.CENTER, () -> Lang.t("match.column.score"), f -> ChatColor.GOLD + "" + f.score);
        column(l, middle + 70, y, TextDisplay.TextAlignment.CENTER, () -> Lang.t("match.column.kills"), f -> ChatColor.WHITE + "" + f.kills);
        column(l, middle + 93, y, TextDisplay.TextAlignment.CENTER, () -> Lang.t("match.column.deaths"), f -> ChatColor.WHITE + "" + f.deaths);
        column(l, middle + 116, y, TextDisplay.TextAlignment.CENTER, () -> Lang.t("match.column.captures"), f -> ChatColor.WHITE + "" + f.captures);
    }

    private void column(List<Fighter> l, int x, double y, TextDisplay.TextAlignment align, Supplier<String> head, Function<Fighter, String> cell) {
        text(x, y, 1, align, () -> {
            StringBuilder b = new StringBuilder(ChatColor.GRAY + head.get());
            for (int i = 0; i < ROWS; i++) b.append('\n').append(i < l.size() ? cell.apply(l.get(i)) : " ");        // 文字は下端が基準なので、行数をそろえる
            return b.toString();
        }, null);
    }

    private void text(int x, double y, float size, Supplier<String> s, Predicate<Player> who) { text(x, y, size, TextDisplay.TextAlignment.CENTER, s, who); }

    private void text(int x, double y, float size, TextDisplay.TextAlignment align, Supplier<String> s, Predicate<Player> who) {
        Sign.spawn(plugin, spot(x * DOT, y, 0), d -> {
            d.setBillboard(Display.Billboard.FIXED);
            d.setAlignment(align);
            d.setLineWidth(1000);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(SCALE * size), new Quaternionf()));
        }, s, who);
    }

    private Location spot(double x, double y, double z) { return new Location(match.world, at.getX() + x, at.getY() + y, at.getZ() - AWAY + z, 0, 0); }

    private void watch(Player p) {
        if (p == null || p.getGameMode() != GameMode.SPECTATOR || p.getWorld() != match.world || !camera.isValid() || camera.equals(p.getSpectatorTarget())) return;
        p.setSpectatorTarget(camera);
    }

    /** 試合から抜ける人の視点を戻す */
    void release(Player p) {
        if (p != null && camera != null && p.getGameMode() == GameMode.SPECTATOR && p.getSpectatorTarget() != null) p.setSpectatorTarget(null);
    }

    void clear() {          // 文字は Sign.clear で消える
        props.forEach(Entity::remove);
        if (camera != null) camera.remove();
    }
}
