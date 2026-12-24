package me.danny.caravan;

import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;

/** 福袋、地區特產、怪寵物。產物全是原版物品與原版生物資料。 */
final class Extras {
    /** 某個地區的特產。 */
    /** 商團從哪個生態域來，設定在 themes.list。 */
    record Region(String id, String name, String goods, List<String> tents, List<String> also) {
        /** 給 Lang.chat 用：lang:代號 會翻譯，其他照原文顯示。 */
        String title() { return name.startsWith("lang:") ? "@" + name.substring(5) : name; }
    }

    private static final String[] COLORS = {"WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "CYAN", "PURPLE", "BLUE", "GREEN", "RED", "BLACK"};

    private final CaravanPlugin plugin;
    private final Random rng;

    Extras(CaravanPlugin plugin, Random rng) {
        this.plugin = plugin;
        this.rng = rng;
    }

    // ==================== 福袋 ====================

    ItemFactory.Goods luckyBag() {
        ConfigurationSection c = plugin.getConfig();
        double[] w = {c.getDouble("lucky-bag.trash"), c.getDouble("lucky-bag.normal"), c.getDouble("lucky-bag.rare"),
                c.getDouble("lucky-bag.epic"), c.getDouble("lucky-bag.junk-gear"), c.getDouble("lucky-bag.affix-gear"), c.getDouble("lucky-bag.oddity")};
        if (!plugin.sells("affix-gear")) w[4] = w[5] = 0;
        List<ItemStack> inside = new ArrayList<>();
        switch (PriceModel.pick(w, rng)) {
            case 0 -> {
                List<Material> trash = c.getStringList("lucky-bag.trash-items").stream().map(Material::matchMaterial).filter(java.util.Objects::nonNull).toList();
                int kinds = 1 + rng.nextInt(3);
                for (int i = 0; i < kinds; i++) {
                    Material m = trash.isEmpty() ? Material.DIRT : trash.get(rng.nextInt(trash.size()));
                    inside.add(new ItemStack(m, Math.min(Math.min(16, m.getMaxStackSize()), 4 + rng.nextInt(13))));
                }
            }
            case 1 -> inside.add(packable(1));
            case 2 -> inside.add(packable(2));
            case 3 -> inside.add(packable(3));
            case 6 -> {
                ItemFactory.Goods g = null;
                for (int i = 0; i < 10 && (g == null || g.item().getType().name().endsWith("BUNDLE")); i++) g = plugin.oddities.random(new java.util.HashSet<>(Set.of("map")));
                inside.add(g == null || g.item().getType().name().endsWith("BUNDLE") ? packable(1) : g.item());
            }
            case 4 -> inside.add(plugin.items.affixed(Affix.Tier.JUNK).item());
            default -> {
                Affix.Tier t = plugin.items.randomTier();
                inside.add(plugin.items.affixed(t == Affix.Tier.JUNK ? Affix.Tier.FINE : t).item());
            }
        }
        ItemStack bag = Oddities.give(COLORS[rng.nextInt(COLORS.length)].toLowerCase(Locale.ROOT) + "_bundle",
                Lang.style(Lang.tr("bag"), null), null, List.of(Lang.gray("bag.lore"), Lang.gray("bag.lore2")));
        BundleMeta meta = (BundleMeta) bag.getItemMeta();
        meta.setItems(inside);
        bag.setItemMeta(meta);
        Server.IT.conceal(bag);
        return new ItemFactory.Goods(bag, plugin.priced("LUCKY_BAG", c.getDouble("lucky-bag.price", 16)), null, 1, "LUCKY_BAG", null);
    }

    /** 束口袋裝不下界伏盒與另一個束口袋。 */
    private ItemStack packable(int tier) {
        for (int i = 0; i < 50; i++) {
            Material m = plugin.items.pick(tier);
            if (m != null && !m.name().endsWith("SHULKER_BOX") && !m.name().endsWith("BUNDLE")) {
                return plugin.items.build(m, tier).item();
            }
        }
        return new ItemStack(Material.DIRT, 1);
    }

    // ==================== 生態域主題 ====================

    private String lastTheme;

    /** want 是指定的主題代號；null 就隨機抽，不會連續兩趟一樣。 */
    Region region(String want, Random rng) {
        ConfigurationSection all = plugin.getConfig().getConfigurationSection("themes.list");
        if (all == null) return null;
        List<String> ids = new ArrayList<>();
        for (String id : all.getKeys(false)) {
            ConfigurationSection t = all.getConfigurationSection(id);
            if (t != null && t.getDouble("weight", 10) > 0 && t.getString("goods") != null && !t.getString("goods").isBlank()) ids.add(id);
        }
        if (want != null && !ids.contains(want)) return null;
        if (ids.size() > 1 && want == null) ids.remove(lastTheme);
        if (ids.isEmpty()) return null;
        String id = want != null ? want : ids.get(PriceModel.pick(ids.stream().mapToDouble(k -> all.getDouble(k + ".weight", 10)).toArray(), rng));
        lastTheme = id;
        ConfigurationSection t = all.getConfigurationSection(id);
        String goods = String.join("|", t.getString("goods").trim().split("[ ,]+"));
        String skip = plugin.getConfig().getString("themes.skip");
        if (skip != null && !skip.isBlank()) goods = "(?!(?:" + skip + ")$)(?:" + goods + ")";
        try {
            Pattern.compile(goods);
        } catch (java.util.regex.PatternSyntaxException e) {
            plugin.getLogger().warning("themes.list." + id + " 的 goods 寫錯了，先跳過｜goods is not valid, skipped: " + e.getDescription());
            return null;
        }
        return new Region(id, t.getString("name") == null ? id : t.getString("name"), goods, t.getStringList("tents"), t.getStringList("also"));
    }

    /** 一樣特產。merchant 是商人自己的商品，優先挑兩邊都符合的，例如礦石商賣地獄的石英。 */
    ItemFactory.Goods specialty(Region r, Set<String> used, String merchant) {
        double price = plugin.getConfig().getDouble("themes.discount", 0.8);
        String both = merchant == null || merchant.equals(".*") ? null : "(?=(?:" + merchant + ")$)(?:" + r.goods + ")";
        if (both != null && plugin.items.stocks(both, used)) return plugin.items.random(used, both, price);
        return plugin.items.stocks(r.goods, used) ? plugin.items.random(used, r.goods, price) : null;
    }

    // ==================== 怪寵物 ====================

    /** 種類來自 items/pet.yml。 */
    ItemFactory.Goods pet() {
        SpecialItems.Entry e = plugin.special.pick("pet");
        return e == null ? null : pet(e);
    }

    ItemFactory.Goods pet(SpecialItems.Entry e) {
        String mob = e.id().toLowerCase(Locale.ROOT);
        boolean mayGiant = e.s().getBoolean("giant", true), mayTiny = e.s().getBoolean("tiny", true);
        boolean giant = mayGiant && (!mayTiny || rng.nextBoolean());
        double[] r = giant ? plugin.range("pets.giant-scale", 1.5, 5) : plugin.range("pets.tiny-scale", 0.1, 0.6);
        // 越極端越少見
        double at = giant ? Math.pow(rng.nextDouble(), 1.6) : 1 - Math.pow(rng.nextDouble(), 1.6), scale = Math.round((r[0] + at * (r[1] - r[0])) * 100) / 100.0;
        // 最極端的三分之一算「超」，貴一半
        boolean extreme = giant ? at > 2 / 3.0 : at < 1 / 3.0;
        String size = giant ? extreme ? "huge" : "giant" : extreme ? "micro" : "mini";
        // 原版生物資料：只改體型，並避免自然消失
        ItemStack egg = Oddities.give(mob + "_spawn_egg",
                Lang.style(Lang.tr("pet." + size, Lang.vanilla("item.minecraft." + mob + "_spawn_egg")), null), null,
                List.of(Lang.gray("pet.size", Lang.plain(Math.round(scale * 100))), Lang.gray("pet.baby")),
                String.format(Locale.ROOT, "entity_data={id:\"minecraft:%s\",PersistenceRequired:1b,attributes:[{id:\"minecraft:scale\",base:%.2fd}]}", mob, scale));
        return new ItemFactory.Goods(egg, plugin.priced("PET", e.s().getDouble("price", 40) * (extreme ? 1.5 : 1)), null, 1, "PET", null);
    }
}
