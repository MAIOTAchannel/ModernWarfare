package work.maiotanet.modernwarfare.api;

/**
 * アイテムの種類。 / An item definition.
 *
 * @param type     gun / melee / throwable / mine / gear / medkit / supply / repair / ammo / vehicle …
 * @param category 兵器庫の分類。 / Armory tab: guns, explosives, supply, gear, ground, air, emplacement, nextgen
 */
public record MwItem(String id, String name, String description, String type, String category) {}
