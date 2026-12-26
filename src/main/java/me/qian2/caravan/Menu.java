package me.qian2.caravan;

import me.qian2.shared.Chest;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** 測試箱子裡的內容：詞條裝備照品質分，特殊商品照 items 資料夾的檔案分，都是點了就拿。 */
final class Menu {
    private static final Map<Affix.Tier, Material> GEAR = Map.of(Affix.Tier.JUNK, Material.WOODEN_SWORD, Affix.Tier.FINE, Material.STONE_SWORD, Affix.Tier.RARE, Material.IRON_SWORD,
            Affix.Tier.EPIC, Material.GOLDEN_SWORD, Affix.Tier.LEGENDARY, Material.DIAMOND_SWORD, Affix.Tier.MYTHIC, Material.NETHERITE_SWORD);

    private final CaravanPlugin plugin;
    private final Chest.Owner owner;

    Menu(CaravanPlugin plugin) {
        this.plugin = plugin;
        owner = new Chest.Owner(plugin, "caravan.admin", k -> say(k));
    }

    private static String say(String key, Object... args) { return Lang.chat((CommandSender) null, key.replace('-', '.'), args); }

    void open(Player p) {
        List<Chest.Slot> l = new ArrayList<>();
        for (Affix.Tier t : Affix.Tier.values()) {
            String name = Lang.text("tier." + t.name().toLowerCase(Locale.ROOT)) + say("menu.gear");
            l.add(Chest.door(owner, () -> Chest.icon(GEAR.get(t), name, say("menu.fresh")), x -> {
                List<Chest.Slot> all = new ArrayList<>();
                for (int i = 0; i < ItemFactory.gearNames().size(); i++) {
                    int gear = i;
                    all.add(Chest.goods(owner, () -> plugin.items.affixed(t, gear).item()));
                }
                list(x, name, all, this::open);
            }));
        }
        l.add(Chest.door(owner, () -> Chest.icon(Material.BUNDLE, say("menu.random"), say("menu.fresh")), this::random));
        for (String f : plugin.special.menu()) {
            List<SpecialItems.Entry> all = plugin.special.entries(f);
            l.add(Chest.door(owner, () -> Chest.icon(make(all.get(0)), name(f), say("menu.count", all.size())), x -> list(x, name(f), slots(all), this::open)));
        }
        list(p, "", l, null);
    }

    void search(Player p, String what) {
        List<Chest.Slot> l = slots(plugin.special.find(what));
        if (l.isEmpty()) p.sendMessage("§7" + say("menu.none", what));
        else list(p, what, l, this::open);
    }

    private void list(Player p, String name, List<Chest.Slot> l, Consumer<Player> back) {
        Chest.open(owner, p, say("menu.title") + (name.isEmpty() ? "" : " - " + name), l, List.of(say(back == null ? "menu.pick" : "menu.take"), say(back == null ? "menu.search" : "menu.stack")), back);
    }

    /** 新加的檔案不用登記，名字從檔案第一行的註解來。 */
    private String name(String file) { return Lang.has("menu." + file) ? Lang.text("menu." + file) : plugin.special.title(file); }

    private ItemStack make(SpecialItems.Entry e) { return (e.file().equals("pet") ? plugin.extras.pet(e) : plugin.special.build(e)).item(); }

    private List<Chest.Slot> slots(List<SpecialItems.Entry> all) {
        List<Chest.Slot> l = new ArrayList<>();
        for (SpecialItems.Entry e : all) l.add(Chest.goods(owner, () -> make(e)));
        return l;
    }

    /** 每次內容都不同的：福袋、藥水、煙火、地圖…… */
    private void random(Player p) {
        List<Chest.Slot> l = new ArrayList<>();
        l.add(Chest.goods(owner, () -> plugin.extras.luckyBag().item()));
        for (String k : Oddities.BUILT_IN) l.add(Chest.goods(owner, () -> {
            ItemFactory.Goods g = null;
            // 藏寶圖有時附近剛好沒有，多試幾次
            for (int i = 0; i < 4 && g == null; i++) g = plugin.oddities.make(k);
            return g == null ? null : g.item();
        }));
        list(p, say("menu.random"), l, this::open);
    }
}
