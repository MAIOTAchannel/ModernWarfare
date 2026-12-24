package work.maiotanet.modernwarfare;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 待機ワールドなど試合の外で組む分隊。試合をまたいで残る。先頭が分隊長 */
final class Party {
    final List<UUID> members = new ArrayList<>();
    boolean fill = true;        // 足りない分を NPC で補う

    Party(UUID leader) { members.add(leader); }

    UUID leader() { return members.isEmpty() ? null : members.getFirst(); }
    boolean full() { return members.size() >= Squad.SIZE; }
}
