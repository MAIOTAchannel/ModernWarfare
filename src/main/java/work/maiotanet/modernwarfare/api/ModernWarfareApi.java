package work.maiotanet.modernwarfare.api;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * ModernWarfare の公開 API。plugin.yml に {@code depend: [ModernWarfare]} を書き、{@link #get()} で受け取る。
 * すべてサーバーのメインスレッドから呼ぶこと。
 * <p>Public API of ModernWarfare. Add {@code depend: [ModernWarfare]} to your plugin.yml and call {@link #get()}.
 * Everything must be called from the main server thread.
 */
public interface ModernWarfareApi {
    /** @throws IllegalStateException ModernWarfare が動いていないとき。 / If ModernWarfare is not enabled. */
    static ModernWarfareApi get() {
        ModernWarfareApi api = Bukkit.getServicesManager().load(ModernWarfareApi.class);
        if (api == null) throw new IllegalStateException("ModernWarfare is not enabled");
        return api;
    }

    // ---- アイテム / items
    Collection<MwItem> items();

    Optional<MwItem> item(String id);

    /** ModernWarfare のアイテムなら、その種類。 / The definition behind a stack, if it is a ModernWarfare item. */
    Optional<MwItem> item(ItemStack stack);

    /** @throws IllegalArgumentException その ID が無いとき。 / If the id is unknown. */
    ItemStack createItem(String id);

    // ---- 車両 / vehicles
    /** 設置できる車両の種類。 / Vehicle types accepted by {@link #spawnVehicle}. */
    Collection<String> vehicleTypes();

    /**
     * 車両を置く。 / Places a vehicle.
     *
     * @param owner 所有者。null でもよい。 / The owner, or null.
     * @throws IllegalArgumentException その種類が無いとき。 / If the type is unknown.
     */
    MwVehicle spawnVehicle(String type, Location at, UUID owner);

    List<MwVehicle> vehicles();

    /** 車両を構成するエンティティから、または乗っている人から車両を調べる。 / Finds the vehicle an entity belongs to or rides. */
    Optional<MwVehicle> vehicle(Entity entity);

    // ---- 対戦 / matches
    Optional<MwMatch> match();

    List<MwMap> maps();

    /**
     * 試合を開く。主催者の権限が要り、断られた理由は主催者へ表示される。
     * <p>Opens a match. The host needs the usual permissions and is told why if it is refused.
     *
     * @param teamSize 1チームの人数 4〜64。 / 4 to 64 fighters per side.
     * @return 開けたら true。 / True if the match was opened.
     * @throws IllegalArgumentException 地図の ID が無いか、人数が範囲外のとき。 / If the map is unknown or the size is out of range.
     */
    boolean startMatch(Player host, String mapId, MwMode mode, int teamSize);

    /**
     * 試合に参加させる。 / Puts a player into the match.
     *
     * @param team null なら自動で振り分ける。 / Null to balance automatically.
     * @return 参加しているなら true。 / True if the player is in the match afterwards.
     */
    boolean joinMatch(Player player, MwTeam team);

    /** 試合から抜けさせる。 / Takes a player out of the match. */
    boolean leaveMatch(Player player);

    /** 試合を終わらせる。 / Closes the match. */
    boolean stopMatch();

    // ---- 登録 / content
    /**
     * 兵器や訳をまとめて登録する。1つでも誤りがあれば、何も登録しない。onEnable で呼ぶとよい。
     * owner が無効になると自動で外れる。
     * <p>Registers content as one batch; nothing is registered if any entry is invalid. Call it from onEnable.
     * Entries are removed automatically when the owner is disabled.
     *
     * @throws IllegalArgumentException ID の重複、base-model の誤りなど。 / On duplicate ids, unknown base-model and so on.
     */
    void register(Plugin owner, Consumer<ContentRegistry> content);

    /** owner が登録したものをすべて外す。 / Removes everything the owner registered. */
    void unregister(Plugin owner);

    /** サーバーの言語設定("ja_jp" など)。 / The server's language setting. */
    String language();

    /**
     * そのプレイヤーに使っている言語("en_us" など)。本人が /mw lang で選んだもの、クライアントの言語、サーバーの言語の順に決まる。
     * <p>The language used for that player: their /mw lang choice, then their client's language, then the server's.
     * With {@code language-per-player: false} it is always {@link #language()}.
     */
    String language(Player player);

    /** 言語ファイルの文(サーバーの言語)。鍵が無ければ鍵をそのまま返す。 / A line from the language files, or the key itself. */
    String translate(String key, Object... args);
}
