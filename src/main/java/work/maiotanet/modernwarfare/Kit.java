package work.maiotanet.modernwarfare;

import java.util.List;

/** 兵科。guns=主武器に選べる分類、items=「ID 個数」 */
enum Kit {
    ASSAULT("突撃兵", "前線で戦い、救急キットで自分を治療する", "m4a1", "assault_rifle", List.of("assault", "battle", "shotgun"), null, List.of("frag_grenade 2", "flashbang 1", "medkit 3")),
    ENGINEER("工兵", "ロケットと地雷で車両を壊し、味方の車両を直す", "mp5a5", "smg", List.of("smg", "shotgun"), "launcher", List.of("repair_kit 6", "landmine 2", "frag_grenade 1")),
    SUPPORT("援護兵", "軽機関銃で制圧し、煙幕と補給で支える", "m249", "light_mg", List.of("lmg"), null, List.of("smoke_grenade 2", "ammo_crate 2", "medkit 4")),
    MEDIC("衛生兵", "倒れた味方なら分隊を問わず起こせる。早く、体力も半分まで戻る", "ump45", "smg", List.of("smg", "assault"), null, List.of("medkit 8", "smoke_grenade 3", "frag_grenade 1")),
    RECON("偵察兵", "遠距離射撃と索敵、C4での破壊工作", "l96a1", "sniper_rifle", List.of("sniper", "marksman"), null, List.of("binoculars 1", "c4 3", "smoke_grenade 1"));

    final String label, desc, first, fallback, second;
    final List<String> guns, items;

    Kit(String label, String desc, String first, String fallback, List<String> guns, String second, List<String> items) {
        this.label = label;
        this.desc = desc;
        this.first = first;
        this.fallback = fallback;
        this.guns = guns;
        this.second = second;
        this.items = items;
    }

    /** 初期の主武器。該当 ID が無い構成でも必ず持てるようにする */
    String gun(Defs defs) { return defs.items.containsKey(first) ? first : fallback; }
}
