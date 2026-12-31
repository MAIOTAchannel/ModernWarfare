package mwtest;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Map;

import static mwtest.MWTest.call;
import static mwtest.MWTest.get;
import static mwtest.MWTest.num;

/** 銃座のある車両: 席替え・射界・外に出ている乗員の被弾 */
final class Ww2Phase {
    private final MWTest t;
    private Object v;
    private double before;

    Ww2Phase(MWTest t) { this.t = t; }

    private List<?> mounts() { return (List<?>) call(v, "mounts"); }
    private double rounds(int seat) { double n = 0; for (Object a : (List<?>) get(mounts().get(seat), "arms")) n += num(get(a, "mag")) + num(get(a, "reserve")); return n; }
    private int seat() { return (int) call(v, "seat", t.p); }
    private boolean blocked(int seat) { return (boolean) call(mounts().get(seat), "blocked"); }
    /** 車体から見て右へ deg 度の、遠くの点を見る */
    private void face(double deg, double pitch) { t.look((float) (num(call(v, "yaw")) + deg), (float) pitch); }
    private Object weapon(String id) { return ((Map<?, ?>) get(call(t.mw, "defs"), "weapons")).get(id); }

    /** 横から胴(または当てたい点)を撃つ */
    private void hitFrom(Vector at, Vector side) {
        Location from = at.clone().add(side.clone().multiply(12)).toLocation(t.w);
        call(t.ballistics, "fire", from, side.clone().multiply(-1).normalize(), weapon("ww2_mp40"), 0.0, null, null, null, null);
    }

    void run() {
        t.then(5, () -> {
            Map<?, ?> all = (Map<?, ?>) get(call(t.mw, "defs"), "vehicles");
            long n = all.keySet().stream().filter(k -> k.toString().startsWith("ww2_")).count();
            t.check("アドオンの車両が登録される", n >= 60, n);
            t.p.getInventory().clear();
            t.p.getInventory().setItem(5, new ItemStack(Material.DIAMOND));
            t.p.getInventory().setHeldItemSlot(5);
            v = t.spawn("ww2_sherman", t.at(0, 0), 0);
            t.p.teleport(t.at(5, 0));
        });
        t.then(20, () -> { t.look(t.loc(v).add(0, 1, 0)); t.interact(t.box(v)); });
        t.then(5, () -> { t.check("最初は操縦席", seat() == 0 && t.p.getInventory().getHeldItemSlot() == 0, seat() + " 手 " + t.p.getInventory().getHeldItemSlot());
            t.check("操縦手の武器は主砲と同軸だけ", ((List<?>) call(v, "arms")).size() == 2, ((List<?>) call(v, "arms")).size()); before = rounds(1) + rounds(2); t.punch(); });
        t.then(10, () -> { t.check("操縦手が撃っても銃座の弾は減らない", rounds(1) + rounds(2) == before, before); t.slot(2); });
        // 車体機銃(射界の狭い、装甲の中の席)
        t.then(5, () -> { t.check("数字キーで車体機銃へ", seat() == 2 && !(boolean) call(v, "exposed", 2), seat()); face(0, 0); });
        t.then(40, () -> { before = rounds(2); t.keys("_"); });
        t.then(12, () -> { t.keys(""); t.check("正面へは撃てる", rounds(2) < before && !blocked(2), before + " -> " + rounds(2)); face(90, 0); });
        t.then(30, () -> { before = rounds(2); t.keys("_"); });
        t.then(12, () -> { t.keys(""); t.check("真横へは撃てない", rounds(2) == before && blocked(2), before + " -> " + rounds(2) + " 向き " + get(mounts().get(2), "yaw")); });
        t.then(5, () -> { t.p.setHealth(20); hitFrom(t.loc(v).toVector().add(new Vector(0, 1.6, 0)), new Vector(1, 0, 0)); });
        t.then(8, () -> { t.check("装甲の中の射手は小銃弾で傷つかない", t.p.getHealth() == 20, t.p.getHealth()); t.slot(1); });
        // 車長機銃(全周・体が外に出る席)
        t.then(5, () -> { t.check("車長機銃へ移ると体が外に出る", seat() == 1 && (boolean) call(v, "exposed", 1) && call(v, "torso", t.p) != null, seat() + " " + call(v, "torso", t.p));
            t.check("乗員の姿が出る", !((java.util.Set<?>) get(v, "crewShown")).isEmpty(), get(v, "crewShown")); face(150, -5); });
        t.then(40, () -> { before = rounds(1); t.keys("_"); });
        t.then(12, () -> { t.keys(""); t.check("車長機銃は後ろへも撃てる", rounds(1) < before, before + " -> " + rounds(1)); });
        t.then(5, () -> { t.p.setHealth(20); t.p.setFoodLevel(10); before = t.hp(v); hitFrom((Vector) call(v, "torso", t.p), new Vector(0, 0, 1)); });
        t.then(14, () -> { t.check("外に出た射手は前から撃たれて傷つく", t.p.getHealth() < 20 && t.hp(v) == before, t.p.getHealth()); before = t.p.getHealth(); hitFrom((Vector) call(v, "torso", t.p), new Vector(1, 0, 0)); });
        t.then(14, () -> { t.check("横から撃たれてさらに傷つく", t.p.getHealth() < before, before + " -> " + t.p.getHealth()); before = t.p.getHealth(); hitFrom((Vector) call(v, "torso", t.p), new Vector(0, 0, -1)); });
        t.then(14, () -> { t.check("後ろから撃たれてさらに傷つく", t.p.getHealth() < before, before + " -> " + t.p.getHealth()); t.p.setHealth(20); t.p.setFoodLevel(20); t.slot(8); });
        t.then(5, () -> { t.check("無い番号の席へは移らない", seat() == 1 && t.p.getInventory().getHeldItemSlot() == 1, seat()); t.slot(4); });
        t.then(5, () -> { t.check("同乗席では持ち物が元の位置に戻る", seat() == 4 && call(t.vehicles, "controlling", t.p) == null && t.p.getInventory().getHeldItemSlot() == 5, seat() + " 手 " + t.p.getInventory().getHeldItemSlot()); t.swap(); });
        t.then(5, () -> { t.check("F で空いている席へ", seat() == 0, seat()); t.p.leaveVehicle(); });
        t.then(5, () -> { t.check("降りると席が空き、手の位置と持ち物が戻る", ((List<?>) get(v, "riders")).stream().allMatch(java.util.Objects::isNull) && t.p.getInventory().getHeldItemSlot() == 5 && t.p.getInventory().contains(Material.DIAMOND), t.p.getInventory().getHeldItemSlot()); t.clear(); });
        // 突撃砲: 主砲の射界
        t.then(5, () -> { v = t.spawn("ww2_stug3", t.at(0, 0), 0); t.p.teleport(t.at(5, 0)); });
        t.then(20, () -> { t.look(t.loc(v).add(0, 1, 0)); t.interact(t.box(v)); });
        t.then(5, () -> face(60, 0));
        t.then(50, () -> { before = rounds(0); t.punch(); });
        t.then(10, () -> { t.check("突撃砲は横へ撃てない", rounds(0) == before && blocked(0) && Math.abs(num(call(v, "turretYaw"))) <= 12.5, call(v, "turretYaw")); face(5, 0); });
        t.then(40, () -> { before = rounds(0); t.punch(); });
        t.then(10, () -> { t.check("突撃砲は正面へ撃てる", rounds(0) < before, before + " -> " + rounds(0)); t.p.leaveVehicle(); });
        t.then(5, t::clear);
        // 後ろ向きの銃座
        t.then(5, () -> { v = t.spawn("ww2_sdkfz251", t.at(0, 0), 0); t.p.teleport(t.at(5, 0)); });
        t.then(20, () -> { t.look(t.loc(v).add(0, 1, 0)); t.interact(t.box(v)); });
        t.then(5, () -> t.slot(2));
        t.then(5, () -> face(180, 0));
        t.then(40, () -> { before = rounds(2); Vector o = ((Vector) call(v, "torso", t.p)).subtract(((Location) call(v, "muzzle", 2)).toVector());
            t.check("後ろ向きの射手は銃の内側にいる", o.getZ() > 0.2, o); t.keys("_"); });
        t.then(12, () -> { t.keys(""); t.check("後部機銃は後ろへ撃てる", rounds(2) < before, before + " -> " + rounds(2)); t.p.leaveVehicle(); });
        t.then(5, t::clear);
    }
}
