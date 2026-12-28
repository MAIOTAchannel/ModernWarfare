package work.maiotanet.modernwarfare;

import java.util.List;

/** 兵科。guns=主武器に選べる分類、items=「ID 個数」 */
enum Kit {
    ASSAULT("m4a1", "assault_rifle", List.of("assault", "battle", "shotgun"), null, List.of("frag_grenade 2", "flashbang 1", "medkit 3")),
    ENGINEER("mp5a5", "smg", List.of("smg", "shotgun"), "launcher", List.of("repair_kit 6", "landmine 2", "frag_grenade 1")),
    SUPPORT("m249", "light_mg", List.of("lmg"), null, List.of("smoke_grenade 2", "ammo_crate 2", "medkit 4")),
    MEDIC("ump45", "smg", List.of("smg", "assault"), null, List.of("medkit 8", "smoke_grenade 3", "frag_grenade 1")),
    RECON("l96a1", "sniper_rifle", List.of("sniper", "marksman"), null, List.of("binoculars 1", "c4 3", "smoke_grenade 1"));

    /** どの兵科でも選べるガジェット。兵科の初期品(items)は、その個数のまま選べる */
    private static final List<String> GADGETS = List.of("frag_grenade 2", "smoke_grenade 2", "flashbang 2", "incendiary_grenade 1", "c4 2", "landmine 2", "medkit 3", "ammo_crate 1", "binoculars 1");

    final String first, fallback, second;
    final List<String> guns, items;

    Kit(String first, String fallback, List<String> guns, String second, List<String> items) {
        this.first = first;
        this.fallback = fallback;
        this.guns = guns;
        this.second = second;
        this.items = items;
    }

    static String id(String gadget) { return gadget.split(" ")[0]; }
    static int count(String gadget) { return Integer.parseInt(gadget.split(" ")[1]); }

    /** この兵科で選べるガジェット */
    List<String> gadgets() {
        List<String> l = new java.util.ArrayList<>(items);
        for (String g : GADGETS) if (items.stream().noneMatch(e -> id(e).equals(id(g)))) l.add(g);
        return l;
    }

    String label() { return Lang.t("kit." + name().toLowerCase(java.util.Locale.ROOT) + ".name"); }
    String desc() { return Lang.t("kit." + name().toLowerCase(java.util.Locale.ROOT) + ".desc"); }

    /** 初期の主武器。該当 ID が無い構成でも必ず持てるようにする */
    String gun(Defs defs) { return defs.items.containsKey(first) ? first : fallback; }
}
