package work.maiotanet.modernwarfare;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/** 試合に参加しているプレイヤー */
final class Trooper extends Fighter {
    final BossBar bar;
    Kit kit = Kit.ASSAULT;
    int readyAt, autoAt, outside;
    String pick = "base";       // 出撃画面で選んでいる地点
    java.util.List<String> hud = java.util.List.of();       // 右の情報欄に送った行
    int radioAt;
    int load;                   // 車両の補給の進み(秒)
    org.bukkit.Location parked;
    org.bukkit.inventory.ItemStack[] bag;       // 仮死の間あずかる持ち物
    java.util.List<String> gadgets = java.util.List.of();      // 出撃したときに持っていたガジェット。補給で戻る
    boolean joined;             // 参加のイベントを出したか
    boolean entered;            // 持ち物を退避して試合場へ移ったか
    final World arena;

    Trooper(Player p, Side side, BossBar bar, World arena) {
        super(p.getUniqueId(), p.getName(), side);
        this.bar = bar;
        this.arena = arena;
    }

    Player player() { return Bukkit.getPlayer(id); }
    @Override LivingEntity entity() { return player(); }
    @Override boolean present() { return super.present() && player().getWorld() == arena; }
}
