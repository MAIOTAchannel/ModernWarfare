package work.maiotanet.modernwarfare;

import java.util.ArrayList;
import java.util.List;

/** 最大4人の分隊。先頭が分隊長 */
final class Squad {
    static final int SIZE = 4;
    static final List<String> CODES = List.of("alpha", "bravo", "charlie", "delta", "echo", "foxtrot", "golf", "hotel",
            "india", "juliett", "kilo", "lima", "mike", "november", "oscar", "papa");
    /** 見る人の言語の名前 */
    String name() { return index < CODES.size() ? Lang.t("squad.name." + CODES.get(index)) : Lang.t("match.squad-number", index + 1); }

    final int index;
    final Side side;
    final List<Fighter> members = new ArrayList<>();
    Flag order;                 // 分隊長(プレイヤー)の指示
    Flag goal;                  // NPC が向かう拠点
    int rethink;
    int lane = java.util.concurrent.ThreadLocalRandom.current().nextInt(4);        // 通る道の選び方。分隊ごとに散らす
    org.bukkit.util.Vector contact;        // 分隊の誰かが最後に敵を見た位置
    int contactAt = -1000;
    Party party;               // この分隊を予約しているロビーの分隊
    boolean closed;            // NPC を入れない

    Squad(int index, Side side) {
        this.index = index;
        this.side = side;
    }

    Fighter leader() {
        if (party != null) for (Fighter f : members) if (f instanceof Trooper && f.id.equals(party.leader())) return f;
        return members.stream().filter(f -> f instanceof Trooper).findFirst().orElse(members.isEmpty() ? null : members.getFirst());
    }
    boolean full() { return members.size() >= SIZE; }
}
