package work.maiotanet.modernwarfare.api;

import org.bukkit.configuration.ConfigurationSection;

import work.maiotanet.modernwarfare.maps.MapDef;
import work.maiotanet.modernwarfare.maps.Plan;

import java.util.Map;
import java.util.function.Function;

/**
 * 兵器や訳を登録する窓口。{@link ModernWarfareApi#register} の中でだけ使う。
 * <p>書式は plugins/ModernWarfare の yml の1項目と同じ。加えて次の2つを使う。
 * <ul>
 * <li>{@code base-model}(銃・車両では必須): 見た目・大きさ・部品の取付位置を借りる、同梱の兵器の ID
 * <li>{@code item-model}(任意): 手に持つ・持ち物に出るモデル。{@code "myaddon:my_gun"} のように、自分のリソースパックのものを指せる
 * </ul>
 * <p>Registers weapons and translations; only valid inside {@link ModernWarfareApi#register}.
 * Sections use the same keys as the yml files in plugins/ModernWarfare, plus {@code base-model}
 * (required for guns and vehicles: the built-in id whose model, size and mounts are reused) and
 * {@code item-model} (optional: an item model from your own resource pack).
 * <p>ID は半角の小文字・数字・_ だけ。 / Ids may contain only a-z, 0-9 and _.
 */
public interface ContentRegistry {
    /** guns.yml の書式。class を書くと、兵器庫と兵科の選択肢にも並ぶ。 / guns.yml format. */
    void gun(String id, ConfigurationSection data);

    /** weapons.yml の書式。車両に積む武器。 / weapons.yml format, for vehicle weapons. */
    void weapon(String id, ConfigurationSection data);

    /** vehicles.yml の書式。 / vehicles.yml format. */
    void vehicle(String id, ConfigurationSection data);

    /** items.yml の書式(type: gun は {@link #gun} を使う)。 / items.yml format, except type: gun. */
    void item(String id, ConfigurationSection data);

    /** attachments.yml の書式。 / attachments.yml format. */
    void attachment(String id, ConfigurationSection data);

    /**
     * 車両の装備。vehicle_gear.yml の書式。era を書くと同じ時代の車両だけ、vehicles を書くとその車両だけに付く。
     * <p>Vehicle gear in the vehicle_gear.yml format. era limits it to vehicles of that era, vehicles to those ids.
     *
     * @since 1.6.0
     */
    void gear(String id, ConfigurationSection data);

    /**
     * 自分で作ったモデルの情報。同梱の models.json と同じ書式で、書いた ID の銃と車両は {@code base-model} が要らなくなる。
     * 見た目は {@link #resourcePack} に {@code modernwarfare} の名前空間で入れる。
     * <p>Your own model data, in the format of the bundled models.json. Guns and vehicles listed here need no
     * {@code base-model}; put their item models under the {@code modernwarfare} namespace of your pack.
     */
    void models(String json);

    /**
     * 参加者へ追加で送るリソースパック(zip の中身)。本体のパックの後に重ねる。
     * <p>An extra resource pack (zip bytes), sent after the main one and stacked on top of it.
     */
    void resourcePack(byte[] zip);

    /**
     * 対戦の地図を足す。作り方は本体の maps の地図と同じで、Plan を継いで書く。
     * rules の項目: chart(地図の絵の番号 32〜63。必須)、biome、era、blue / red(id, skin, vehicles, arms, items)、depots。
     * <p>Adds a match map. rules: chart (glyph number 32-63, required), biome, era, blue / red
     * (id, skin, vehicles, arms, items) and depots.
     */
    void map(MapDef def, Function<MapDef, Plan> plan, ConfigurationSection rules);

    /**
     * 訳を足す。同じ鍵が ModernWarfare の言語ファイルにあれば、そちらが優先される。
     * 登録した兵器の名前と説明は {@code item.<ID>.name} / {@code item.<ID>.desc}。
     * <p>Adds translations. Names of registered content use {@code item.<id>.name} and {@code item.<id>.desc}
     * ({@code weapon.<id>.name}, {@code attachment.<id>.name}, {@code gear.<id>.name} for the others).
     *
     * @param locale "en_us" など。 / Such as "en_us".
     */
    void translations(String locale, Map<String, String> entries);
}
