package work.maiotanet.modernwarfare;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.AttackRangeComponent;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.inventory.meta.components.SwingAnimationComponent;
import org.bukkit.inventory.meta.components.ToolComponent;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.inventory.meta.components.UseCooldownComponent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.stream.Stream;

/** アイテムの生成・判定と、装備の効果 */
public final class Items implements Listener {
    private final ModernWarfarePlugin plugin;
    private final NamespacedKey idKey, ammoKey, healthKey, loadKey, attKey;

    Items(ModernWarfarePlugin plugin) {
        this.plugin = plugin;
        idKey = plugin.key("id");
        ammoKey = plugin.key("ammo");
        healthKey = plugin.key("health");
        loadKey = plugin.key("load");
        attKey = plugin.key("attachments");
    }

    public ItemStack create(String id) {
        Defs.ItemDef d = plugin.defs().items.get(id);
        if (d == null) return null;
        ItemStack st = new ItemStack(Material.PAPER);
        ItemMeta m = st.getItemMeta();
        m.setItemName(ChatColor.WHITE + d.name());
        m.setItemModel(plugin.defs().look(id));
        m.setMaxStackSize(d.stack());
        m.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        if (List.of("throwable", "medkit", "supply").contains(d.type())) {       // 指定しないと素材(紙)全体で待ち時間が共通になる
            UseCooldownComponent c = m.getUseCooldown();
            c.setCooldownSeconds(0.6f);
            c.setCooldownGroup(plugin.key(id));
            m.setUseCooldown(c);
        }
        switch (d.type()) {
            case "gun" -> {
                m.getPersistentDataContainer().set(ammoKey, PersistentDataType.INTEGER, plugin.defs().weapons.get(id).mag());
                gunComponents(m);
                speed(m, id, -d.data().getDouble("slow"), EquipmentSlotGroup.MAINHAND);
                look(m, 0);
                m.setLore(lore(d, m));
                st.setItemMeta(m);
                String optic = d.data().getString("class", "").equals("marksman") ? "acog" : "sniper_scope";
                Defs.Attachment o = plugin.defs().attachments.get(optic);
                if (d.data().contains("scope") && o != null && plugin.defs().fits(id, o)) attach(st, "optic", optic);     // 狙撃銃は照準器付きで渡す
                return st;
            }
            case "melee" -> {
                m.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(plugin.key(id + "_damage"), d.data().getDouble("damage", 6) - 1,
                        AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
                m.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(plugin.key(id + "_speed"), d.data().getDouble("speed", 2) - 4,
                        AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
            }
            case "gear" -> gear(m, d);
            default -> { }
        }
        m.setLore(lore(d, m));
        st.setItemMeta(m);
        return st;
    }

    /** 説明。言語を変えたときに作り直せるよう、部品や残量はアイテムの記録から読む */
    private List<String> lore(Defs.ItemDef d, ItemMeta m) {
        if (d.type().equals("gun")) return gunLore(d, m);
        List<String> lore = new ArrayList<>();
        switch (d.type()) {
            case "melee" -> lore.add(Lang.t("item-lore.melee", num(d.data().getDouble("damage", 6))));
            case "throwable" -> {
                lore.add(Lang.t("item-lore.throwable"));
                if (d.data().getString("effect", "").equals("c4")) lore.add(Lang.t("item-lore.c4"));
            }
            case "mine" -> lore.add(Lang.t("item-lore.mine"));
            case "gear" -> gearLore(d, lore);
            case "supply" -> lore.add(Lang.t("item-lore.supply"));
            case "repair" -> {
                lore.add(Lang.t("item-lore.repair.fix"));
                lore.add(Lang.t("item-lore.repair.store"));
            }
            case "medkit" -> lore.add(Lang.t("item-lore.medkit"));
            case "controller" -> {
                lore.add(Lang.t("item-lore.controller.connect"));
                lore.add(Lang.t("item-lore.controller.disconnect"));
            }
            case "binoculars" -> lore.add(Lang.t("item-lore.binoculars"));
            case "vehicle" -> vehicleLore(d, lore);
            default -> { }
        }
        lore.replaceAll(s -> ChatColor.GRAY + s);
        PersistentDataContainer c = m.getPersistentDataContainer();
        if (c.has(loadKey, PersistentDataType.STRING)) lore.add(ChatColor.YELLOW + Lang.t("item-lore.used-ammo"));
        Double health = c.get(healthKey, PersistentDataType.DOUBLE);
        Defs.VehicleDef v = plugin.defs().vehicles.get(d.id());
        if (health != null && v != null) lore.add(ChatColor.YELLOW + Lang.t("item-lore.damaged", Math.round(health), num(v.health())));
        return lore;
    }

    /** 名前と説明だけを、今の見る人の言語にする。弾数・部品などの記録には触れない。変えたら true */
    boolean localize(ItemStack st) {
        if (st == null || !st.hasItemMeta()) return false;
        ItemMeta m = st.getItemMeta();
        PersistentDataContainer c = m.getPersistentDataContainer();
        String id = id(st), lobby = c.get(plugin.key("lobby"), PersistentDataType.STRING), down = c.get(plugin.key("downed"), PersistentDataType.STRING);
        if (id != null) {
            Defs.ItemDef d = plugin.defs().items.get(id);
            if (d == null) return false;
            m.setItemName(ChatColor.WHITE + d.name());
            m.setLore(lore(d, m));
        } else if (lobby != null) Lobby.label(m, lobby);
        else if (down != null) Rescue.label(m, down);
        else if (c.has(Bot.UNIFORM, PersistentDataType.BYTE)) m.setItemName(ChatColor.WHITE + Lang.t("bot.uniform"));
        else return false;
        if (m.equals(st.getItemMeta())) return false;
        st.setItemMeta(m);
        return true;
    }

    /** 持ち物(防具・手持ち・エンダーチェストを含む)を、本人の言語にする */
    void localize(Player p) {
        Lang.as(p, () -> {
            for (org.bukkit.inventory.Inventory inv : List.of(p.getInventory(), p.getEnderChest())) {
                for (int i = 0; i < inv.getSize(); i++) {
                    ItemStack st = inv.getItem(i);
                    if (localize(st)) inv.setItem(i, st);
                }
            }
            ItemStack cursor = p.getItemOnCursor();
            if (localize(cursor)) p.setItemOnCursor(cursor);
        });
    }

    private void vehicleLore(Defs.ItemDef d, List<String> lore) {
        Defs.VehicleDef v = plugin.defs().vehicles.get(d.id());
        lore.add(Lang.t("item-lore.vehicle.place"));
        lore.add(Lang.t("item-lore.vehicle.health", num(v.health())) + (v.armor() > 0 ? Lang.t("item-lore.vehicle.armor", num(v.armor())) : "") + (v.seats() > 0 ? Lang.t("item-lore.vehicle.seats", v.seats()) : ""));
        String desc = d.desc();
        if (!desc.isEmpty()) lore.addFirst(desc);
        lore.addAll(Stats.lines(Stats.vehicle(v), null));
        for (Defs.Weapon w : v.weapons()) lore.add(Lang.t("item-lore.vehicle.weapon", w.name()));
        if (v.remote()) lore.add(Lang.t("item-lore.vehicle.remote"));
        if (v.drive() == Defs.Drive.AUTO || v.drive() == Defs.Drive.DOG) lore.add(Lang.t("item-lore.vehicle.auto"));
    }

    private void gear(ItemMeta m, Defs.ItemDef d) {
        EquipmentSlot slot = EquipmentSlot.valueOf(d.data().getString("slot", "HEAD"));
        EquippableComponent eq = m.getEquippable();
        eq.setSlot(slot);
        if (slot != EquipmentSlot.HEAD) eq.setModel(plugin.defs().look(d.id()));   // 頭は 3D モデルをそのまま被る
        eq.setEquipOnInteract(false);
        m.setEquippable(eq);
        EquipmentSlotGroup g = slot.getGroup();
        add(m, Attribute.ARMOR, d.id() + "_armor", d.data().getDouble("armor"), g);
        add(m, Attribute.ARMOR_TOUGHNESS, d.id() + "_tough", d.data().getDouble("toughness"), g);
        speed(m, d.id(), -d.data().getDouble("slow"), g);
        if (d.data().getString("effect", "").equals("safe_fall")) add(m, Attribute.SAFE_FALL_DISTANCE, d.id() + "_fall", 3, g);
    }

    private void gearLore(Defs.ItemDef d, List<String> lore) {
        EquipmentSlot slot = EquipmentSlot.valueOf(d.data().getString("slot", "HEAD"));
        lore.add(Lang.t(slot == EquipmentSlot.HEAD ? "item-lore.gear.head" : "item-lore.gear.body",
                num(d.data().getDouble("armor")), Math.round(d.data().getDouble("bullet") * 100)));
        switch (d.data().getString("effect", "")) {
            case "night_vision" -> lore.add(Lang.t("item-lore.gear.night-vision"));
            case "gas_mask" -> lore.add(Lang.t("item-lore.gear.gas-mask"));
            case "safe_fall" -> lore.add(Lang.t("item-lore.gear.safe-fall"));
            default -> { }
        }
    }

    private void add(ItemMeta m, Attribute a, String key, double v, EquipmentSlotGroup g) {
        if (v != 0) m.addAttributeModifier(a, new AttributeModifier(plugin.key(key), v, AttributeModifier.Operation.ADD_NUMBER, g));
    }

    private void speed(ItemMeta m, String id, double v, EquipmentSlotGroup g) {
        if (v != 0) m.addAttributeModifier(Attribute.MOVEMENT_SPEED, new AttributeModifier(plugin.key(id + "_slow"), v, AttributeModifier.Operation.MULTIPLY_SCALAR_1, g));
    }

    static String num(double d) { return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d); }

    public String id(ItemStack st) {
        if (st == null || st.getType() != Material.PAPER || !st.hasItemMeta()) return null;
        return st.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
    }

    public Defs.ItemDef def(ItemStack st) {
        String id = id(st);
        return id == null ? null : plugin.defs().items.get(id);
    }

    public Defs.ItemDef held(Player p) { return def(p.getInventory().getItemInMainHand()); }

    public int ammo(ItemStack st) {
        Integer a = st.getItemMeta().getPersistentDataContainer().get(ammoKey, PersistentDataType.INTEGER);
        return a == null ? 0 : a;
    }

    public void setAmmo(ItemStack st, int n) {
        ItemMeta m = st.getItemMeta();
        m.getPersistentDataContainer().set(ammoKey, PersistentDataType.INTEGER, n);
        st.setItemMeta(m);
    }

    /** 左クリックの長押しを検知できるようにする: 遠くのブロックまで「採掘中」として腕振りが送られ続ける。壊れはしない */
    private void gunComponents(ItemMeta m) {
        AttackRangeComponent r = m.getAttackRange();        // 最短 64 = 手前の生き物を選ばず、その奥のブロックを指す
        r.setMinReach(64);
        r.setMaxReach(64);
        r.setMinCreativeReach(64);
        r.setMaxCreativeReach(64);
        r.setHitboxMargin(0);
        m.setAttackRange(r);
        SwingAnimationComponent sw = m.getSwingAnimation();
        sw.setType(SwingAnimationComponent.Type.NONE);
        m.setSwingAnimation(sw);
        ToolComponent t = m.getTool();
        t.setDefaultMiningSpeed(0);
        t.setDamagePerBlock(0);
        t.setCanDestroyBlocksInCreative(false);
        m.setTool(t);
        add(m, Attribute.ATTACK_SPEED, "gun_steady", 1000, EquipmentSlotGroup.MAINHAND);        // 左クリックのたびに銃が画面の下へ沈むのを防ぐ
        add(m, Attribute.BLOCK_INTERACTION_RANGE, "gun_range", 60, EquipmentSlotGroup.MAINHAND);
        m.addAttributeModifier(Attribute.BLOCK_BREAK_SPEED, new AttributeModifier(plugin.key("gun_break"), -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.MAINHAND));
    }

    private List<String> gunLore(Defs.ItemDef d, ItemMeta m) {
        String att = m.getPersistentDataContainer().getOrDefault(attKey, PersistentDataType.STRING, "");
        List<String> lore = new ArrayList<>(Stats.lines(Stats.gun(plugin, d.id(), att), null));
        String desc = d.desc();
        if (!desc.isEmpty()) lore.addFirst(ChatColor.GRAY + desc);
        Defs.ItemDef ammo = plugin.defs().items.get(d.data().getString("ammo", ""));
        lore.add(ChatColor.GRAY + Lang.t("item-lore.gun.fire", String.join(Lang.t("item-lore.gun.mode-sep"), plugin.defs().weapons.get(d.id()).modes().stream().map(Guns::modeName).toList()))
                + (ammo == null ? "" : Lang.t("item-lore.gun.ammo", ammo.name())));
        for (String a : parse(att).values()) {
            Defs.Attachment x = plugin.defs().attachments.get(a);
            if (x != null) lore.add(ChatColor.AQUA + "＋" + x.name());
        }
        lore.add(ChatColor.DARK_GRAY + Lang.t("item-lore.gun.controls"));
        lore.add(ChatColor.DARK_GRAY + Lang.t("item-lore.gun.controls-sneak"));
        if (plugin.defs().weapons.get(d.id()).homing() != Defs.Homing.NONE) lore.add(ChatColor.DARK_GRAY + Lang.t("item-lore.gun.homing"));
        return lore;
    }

    static Map<String, String> parse(String att) {
        Map<String, String> out = new LinkedHashMap<>();
        if (att != null) for (String kv : att.split(",")) {
            int i = kv.indexOf('=');
            if (i > 0) out.put(kv.substring(0, i), kv.substring(i + 1));
        }
        return out;
    }

    public String attachments(ItemStack st) { return st.getItemMeta().getPersistentDataContainer().getOrDefault(attKey, PersistentDataType.STRING, ""); }

    /** 部品を付け替える。id が null なら外す */
    public void attach(ItemStack st, String slot, String id) {
        Defs.ItemDef d = def(st);
        ItemMeta m = st.getItemMeta();
        Map<String, String> cur = parse(attachments(st));
        if (id == null) cur.remove(slot); else cur.put(slot, id);
        String att = String.join(",", Defs.SLOTS.stream().filter(cur::containsKey).map(k -> k + "=" + cur.get(k)).toList());
        m.getPersistentDataContainer().set(attKey, PersistentDataType.STRING, att);
        Integer n = m.getPersistentDataContainer().get(ammoKey, PersistentDataType.INTEGER);
        m.getPersistentDataContainer().set(ammoKey, PersistentDataType.INTEGER, Math.min(n == null ? 0 : n, plugin.defs().weapon(d.id(), att).mag()));
        double slow = d.data().getDouble("slow");
        for (String a : cur.values()) if (plugin.defs().attachments.containsKey(a)) slow += plugin.defs().attachments.get(a).data().getDouble("slow");
        m.removeAttributeModifier(Attribute.MOVEMENT_SPEED);
        speed(m, d.id(), -Math.min(0.6, slow), EquipmentSlotGroup.MAINHAND);
        look(m, 0);
        m.setLore(gunLore(d, m));
        st.setItemMeta(m);
    }

    /** 銃の姿勢 0=腰だめ 1=構え 2=ダッシュ 3=スコープを覗く(銃を描かない)。部品と合わせてモデルを選ぶ(items/<id>.json の custom_model_data) */
    public void setPose(ItemStack st, int pose) {
        ItemMeta m = st.getItemMeta();
        look(m, pose);
        st.setItemMeta(m);
    }

    private void look(ItemMeta m, int pose) {
        Map<String, String> att = parse(m.getPersistentDataContainer().getOrDefault(attKey, PersistentDataType.STRING, ""));
        CustomModelDataComponent c = m.getCustomModelDataComponent();
        c.setFlags(List.of(pose == 1, pose == 2, pose == 3));
        c.setStrings(Stream.of("optic", "muzzle", "under", "side").map(k -> plugin.defs().base(att.getOrDefault(k, ""))).toList());
        m.setCustomModelDataComponent(c);
    }

    public Double storedHealth(ItemStack st) { return st.getItemMeta().getPersistentDataContainer().get(healthKey, PersistentDataType.DOUBLE); }

    public String storedAmmo(ItemStack st) { return st.getItemMeta().getPersistentDataContainer().get(loadKey, PersistentDataType.STRING); }

    /** ammo は残弾。満タンなら null */
    public ItemStack packed(String id, double health, double max, String ammo) {
        ItemStack st = create(id);
        if (st == null) return null;
        ItemMeta m = st.getItemMeta();
        if (ammo != null) m.getPersistentDataContainer().set(loadKey, PersistentDataType.STRING, ammo);
        if (health < max) m.getPersistentDataContainer().set(healthKey, PersistentDataType.DOUBLE, health);
        m.setLore(lore(plugin.defs().items.get(id), m));
        st.setItemMeta(m);
        return st;
    }

    static boolean infinite(Player p) { return p.getGameMode() == GameMode.CREATIVE; }

    boolean take(Player p, String id) {
        if (infinite(p)) return true;
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (id.equals(id(st))) {
                st.setAmount(st.getAmount() - 1);
                inv.setItem(i, st.getAmount() > 0 ? st : null);
                return true;
            }
        }
        return false;
    }

    int count(Player p, String id) {
        int n = 0;
        for (ItemStack st : p.getInventory().getContents()) if (id.equals(id(st))) n += st.getAmount();
        return n;
    }

    static void consumeHand(Player p) {
        if (infinite(p)) return;
        ItemStack st = p.getInventory().getItemInMainHand();
        st.setAmount(st.getAmount() - 1);
        p.getInventory().setItemInMainHand(st.getAmount() > 0 ? st : null);
    }

    static void giveOrDrop(Player p, ItemStack st) {
        p.getInventory().addItem(st).values().forEach(r -> p.getWorld().dropItem(p.getLocation(), r));
    }

    private record Note(String text, long until) {}
    private static final Map<UUID, Note> NOTES = new java.util.HashMap<>();

    static void hud(Player p, String s) {
        Note n = NOTES.get(p.getUniqueId());
        if (n != null && System.currentTimeMillis() > n.until) { NOTES.remove(p.getUniqueId()); n = null; }
        bar(p, n == null ? s : s + "   " + n.text);
    }

    /** 得点などの小さな知らせ。しばらくの間、残弾などの表示の右に添える */
    static void notice(Player p, String s) {
        NOTES.put(p.getUniqueId(), new Note(s, System.currentTimeMillis() + 2500));
        bar(p, s);
    }

    static void forget(Player p) { NOTES.remove(p.getUniqueId()); }

    private static void bar(Player p, String s) { p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(TextComponent.fromLegacyText(s))); }

    /** 銃弾の軽減後の倍率 */
    double bulletFactor(LivingEntity e, boolean head) {
        EntityEquipment eq = e.getEquipment();
        if (eq == null) return 1;
        double cut = 0;
        ItemStack[] body = head ? new ItemStack[]{eq.getHelmet()} : new ItemStack[]{eq.getChestplate(), eq.getLeggings(), eq.getBoots()};
        for (ItemStack st : body) {
            Defs.ItemDef d = def(st);
            if (d != null && d.type().equals("gear")) cut += d.data().getDouble("bullet");
        }
        return Math.max(0.2, 1 - cut);
    }

    boolean wearing(LivingEntity e, String effect) {
        if (e.getEquipment() == null) return false;
        Defs.ItemDef d = def(e.getEquipment().getHelmet());
        return d != null && d.type().equals("gear") && effect.equals(d.data().getString("effect"));
    }

    void tick() {
        if (plugin.now() % 20 != 0) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (wearing(p, "night_vision")) p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 260, 0, true, false, false));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onGas(EntityDamageEvent e) {
        if (e.getEntity() instanceof LivingEntity le && (e.getCause() == EntityDamageEvent.DamageCause.POISON || e.getCause() == EntityDamageEvent.DamageCause.DRAGON_BREATH)
                && wearing(le, "gas_mask")) e.setCancelled(true);
    }

    /** 土台が紙なので、本や地図などバニラのレシピに使われないようにする */
    @EventHandler
    public void onPrepare(PrepareItemCraftEvent e) {
        for (ItemStack st : e.getInventory().getMatrix()) if (id(st) != null) { e.getInventory().setResult(null); return; }
    }

    @EventHandler
    public void onCraft(CraftItemEvent e) {
        for (ItemStack st : e.getInventory().getMatrix()) if (id(st) != null) { e.setCancelled(true); return; }
    }
}
