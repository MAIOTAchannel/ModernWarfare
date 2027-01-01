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
    private String bar;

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

    /** 乗っている間、本人の画面のホットバーが席の一覧になる。持ち物そのものは変わらない */
    private static final List<String> CLS = List.of("battle", "sniper", "assault", "smg", "lmg", "shotgun", "pistol", "launcher");

    /** アドオンの銃・部品・車両の装備を、選べるか・付くかまで全部試す */
    private void arsenal() {
        t.then(5, () -> {
            t.clear();
            Object defs = call(t.mw, "defs"), load = call(call(t.mw, "game"), "loadouts");
            Map<?, ?> items = (Map<?, ?>) get(defs, "items"), atts = (Map<?, ?>) get(defs, "attachments"), cars = (Map<?, ?>) get(defs, "vehicles"), gears = (Map<?, ?>) get(defs, "gears");
            Map<String, List<String>> guns = new java.util.TreeMap<>();
            for (Object id : items.keySet()) if (id.toString().startsWith("ww2_") && "gun".equals(call(items.get(id), "type")))
                guns.computeIfAbsent(((org.bukkit.configuration.ConfigurationSection) call(items.get(id), "data")).getString("class"), k -> new java.util.ArrayList<>()).add(id.toString());
            int n = guns.values().stream().mapToInt(List::size).sum();
            t.check("銃が元の46丁の3倍ある", n >= 138 && CLS.containsAll(guns.keySet()), n);
            List<String> few = new java.util.ArrayList<>(), bad = new java.util.ArrayList<>();
            int fits = 0;
            for (List<String> l : guns.values()) for (String g : l) {
                java.util.Set<Object> slots = new java.util.TreeSet<>();
                for (Object a : atts.values()) if ((boolean) call(defs, "fits", g, a)) {
                    fits++;
                    slots.add(call(a, "slot"));
                    if (!call(a, "id").toString().startsWith("ww2_")) bad.add(g + "+" + call(a, "id"));
                    ItemStack st = (ItemStack) call(t.items, "create", g);
                    call(t.items, "attach", st, call(a, "slot"), call(a, "id"));
                    if (!call(t.items, "attachments", st).toString().contains(call(a, "id").toString()) || num(call(call(defs, "weapon", g, call(t.items, "attachments", st)), "damage")) <= 0) bad.add(g + "!" + call(a, "id"));
                }
                if (slots.size() < (guns.getOrDefault("pistol", List.of()).contains(g) ? 1 : 2) && !guns.getOrDefault("launcher", List.of()).contains(g)) few.add(g + slots);
            }
            t.check("発射器のほかは、2か所以上(拳銃は1か所以上)に部品が付く", few.isEmpty(), few);
            t.check("付く部品は当時の物だけで、付けると効く", bad.isEmpty() && fits > 1000, fits + " " + bad);
            for (String g : guns.get("sniper")) if (!call(t.items, "attachments", call(t.items, "create", g)).toString().contains("optic=ww2_")) bad.add(g);
            t.check("狙撃銃は眼鏡付きで受け取る", bad.isEmpty(), bad);
            List<String> thin = new java.util.ArrayList<>();
            int sets = 0;
            for (Object id : cars.keySet()) if (id.toString().startsWith("ww2_")) {
                java.util.Set<Object> slots = new java.util.TreeSet<>();
                for (Object g : gears.values()) if ((boolean) call(defs, "fits", cars.get(id), g)) {
                    sets++;
                    slots.add(call(g, "slot"));
                    String on = call(g, "slot") + "=" + call(g, "id");
                    Object d = call(defs, "vehicle", id, on);
                    if (!call(g, "id").toString().startsWith("ww2_") || !on.equals(call(d, "gear")) || d == cars.get(id)) bad.add(id + "+" + call(g, "id"));
                }
                if (slots.size() < 2) thin.add(id + "" + slots);
            }
            t.check("どの車両にも2枠以上の装備がある", thin.isEmpty(), thin);
            t.check("車両の装備は当時の物だけで、付けると性能に入る", bad.isEmpty() && sets > 300, sets + " " + bad);
            java.util.Set<?> forces = ((Map<?, ?>) call(call(t.mw, "content"), "forces")).keySet();
            t.check("試合の外で選べる軍", forces.size() == 6 && forces.contains("ww2_jp"), forces);
            for (int i = 0; i < 6 && !"ww2_de".equals(call(call(load, "force", t.p.getUniqueId()), "id")); i++) call(load, "turn", t.p.getUniqueId(), 1);
            call(call(call(t.mw, "game"), "menu"), "armory", t.p);
        });
        t.then(3, () -> { t.check("装備の画面が選んだ軍の銃になる", model(9).startsWith("ww2_"), model(9)); rclick(9); });
        t.then(3, () -> { int s = -1; for (int i = 9; i < 45 && s < 0; i++) if (model(i).startsWith("ww2_")) s = i;
            t.check("右クリックで部品の画面が開く", s > 0 && model(0).startsWith("ww2_"), model(0) + " " + s); if (s > 0) t.click(t.p, s); });
        t.then(3, () -> { Object load = call(call(t.mw, "game"), "loadouts"); String on = call(t.items, "attachments", call(load, "build", t.p.getUniqueId(), model(0))).toString();
            t.check("選んだ部品が装備に残る", on.contains("ww2_"), on); t.click(t.p, 48); });
        t.then(3, () -> { t.check("戻ると装備の画面", model(9).startsWith("ww2_"), model(9)); call(call(call(t.mw, "game"), "menu"), "garage", t.p, null); });
        t.then(3, () -> { t.check("車両の画面も当時の車両", model(18).startsWith("ww2_"), model(18)); t.click(t.p, 18); });
        t.then(3, () -> { t.check("車両の装備を選べる", t.p.getOpenInventory().getTopInventory().getItem(19) != null, model(0)); t.click(t.p, 19); });
        t.then(3, () -> { Object load = call(call(t.mw, "game"), "loadouts"); String on = call(load, "gear", t.p.getUniqueId(), model(0)).toString(); t.check("選んだ車両の装備が残る", on.contains("ww2_"), model(0) + " " + on);
            while (!"".equals(call(call(load, "force", t.p.getUniqueId()), "id"))) call(load, "turn", t.p.getUniqueId(), 1); t.p.closeInventory(); });
    }

    private String model(int slot) {
        ItemStack st = t.p.getOpenInventory().getTopInventory().getItem(slot);
        return st == null || !st.hasItemMeta() || !st.getItemMeta().hasItemModel() ? "" : st.getItemMeta().getItemModel().getKey();
    }

    private void rclick(int slot) {
        org.bukkit.Bukkit.getPluginManager().callEvent(new org.bukkit.event.inventory.InventoryClickEvent(t.p.getOpenInventory(), org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER, slot,
                org.bukkit.event.inventory.ClickType.RIGHT, org.bukkit.event.inventory.InventoryAction.PICKUP_HALF));
    }

    private void seats() {
        t.then(5, () -> { t.p.getInventory().setItem(0, (ItemStack) call(t.items, "create", "assault_rifle")); t.clear(); v = t.spawn("ww2_sherman", t.at(0, 0), 0); t.p.teleport(t.at(5, 0)); });
        t.then(20, () -> { t.look(t.loc(v).add(0, 1, 0)); t.interact(t.box(v)); });
        t.then(3, () -> { Object[] kinds = new Object[5]; for (int i = 0; i < 5; i++) kinds[i] = call(v, "exposed", i);
            t.check("乗るとホットバーが席の一覧になる", t.bar().matches("ui_seat_drive_1,ui_seat_(gun|open)_2,ui_seat_(gun|open)_3,.*") && !t.bar().contains("DIAMOND"), t.bar() + " " + java.util.Arrays.toString(kinds)); face(0, -30); });
        t.then(12, () -> { bar = t.bar(); before = (boolean) call(v, "sight", t.p) ? 1 : 0; t.use(); t.check("右クリックしても席の一覧が消えない", t.bar().equals(bar), t.bar()); });
        t.then(3, () -> { t.check("空へ向けた右クリックで照準器", ((boolean) call(v, "sight", t.p) ? 1 : 0) != before, call(v, "sight", t.p)); });
        t.then(12, () -> { t.use(); });
        t.then(3, () -> t.drop());
        t.then(3, () -> { t.check("Q を押しても席の一覧に戻り、銃を落とさない", t.bar().equals(bar) && t.p.getInventory().getItem(0) != null, t.bar()); t.p.closeInventory(); t.slot(2); });
        t.then(3, () -> { t.check("席を移っても席の一覧のまま", seat() == 2 && t.bar().equals(bar), t.bar()); face(0, -30); });
        t.then(12, () -> { ItemStack st = new ItemStack(Material.WHITE_BANNER); org.bukkit.inventory.meta.ItemMeta im = st.getItemMeta();
            im.getPersistentDataContainer().set(new org.bukkit.NamespacedKey("modernwarfare", "lobby"), org.bukkit.persistence.PersistentDataType.STRING, "party"); st.setItemMeta(im); t.p.getInventory().setItem(2, st); });
        t.then(25, () -> { t.use(); t.check("待機ワールドの道具が裏にあっても席の一覧のまま", t.bar().equals(bar), t.bar()); });
        t.then(12, () -> { t.p.getInventory().setItem(2, null); t.slot(4); });
        t.then(3, () -> { t.check("同乗席では本当の持ち物が見える", t.bar().contains("DIAMOND") && !t.bar().contains("ui_seat"), t.bar()); t.swap(); });
        t.then(3, () -> t.p.leaveVehicle());
        t.then(3, () -> { ItemStack gun = t.p.getInventory().getItem(0), gem = t.p.getInventory().getItem(5);
            t.check("降りると本当の持ち物に戻る", !t.bar().contains("ui_seat") && t.bar().contains("DIAMOND") && gun != null && gem != null && gem.getType() == Material.DIAMOND, t.bar()); });
        t.then(3, t::clear);
        t.then(3, () -> { v = t.spawn("humvee", t.at(0, 0), 0); t.p.teleport(t.at(5, 0)); });
        t.then(20, () -> { t.look(t.loc(v).add(0, 1, 0)); t.interact(t.box(v)); });
        t.then(3, () -> { t.check("席を移れない車両では、選んだ枠に印だけ出る", t.bar().replace(",", "").equals("ui_seat_drive"), t.bar()); t.slot(3); });
        t.then(3, () -> { t.check("枠を選び直すと印も動く", t.bar().equals(",,,ui_seat_drive,,,,,"), t.bar()); t.p.leaveVehicle(); });
        t.then(3, () -> { t.check("屋根の無い車両でも、降りると持ち物に戻る", !t.bar().contains("ui_seat") && t.bar().contains("DIAMOND"), t.bar()); t.p.getInventory().setItem(0, null); t.p.getInventory().setHeldItemSlot(5); });
        t.then(3, t::clear);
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
        seats();
        arsenal();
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
