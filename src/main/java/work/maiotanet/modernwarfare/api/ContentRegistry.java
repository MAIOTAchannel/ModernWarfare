package work.maiotanet.modernwarfare.api;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Map;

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
     * 訳を足す。同じ鍵が ModernWarfare の言語ファイルにあれば、そちらが優先される。
     * 登録した兵器の名前と説明は {@code item.<ID>.name} / {@code item.<ID>.desc}。
     * <p>Adds translations. Names of registered content use {@code item.<id>.name} and {@code item.<id>.desc}
     * ({@code weapon.<id>.name}, {@code attachment.<id>.name} for the others).
     *
     * @param locale "en_us" など。 / Such as "en_us".
     */
    void translations(String locale, Map<String, String> entries);
}
