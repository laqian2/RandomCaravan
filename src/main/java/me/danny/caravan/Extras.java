package me.danny.caravan;

import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;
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
    /** id 對應 lang 的 region.*；沒有對應時直接顯示 id。 */
    record Region(String id, List<Material> goods) {}

    private static final String[] COLORS = {"WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "CYAN", "PURPLE", "BLUE", "GREEN", "RED", "BLACK"};
    private static final Material[] TRASH = {Material.DIRT, Material.ROTTEN_FLESH, Material.DEAD_BUSH, Material.POISONOUS_POTATO,
            Material.COBBLESTONE, Material.GRAVEL, Material.STICK, Material.BOWL, Material.SPIDER_EYE, Material.PUFFERFISH};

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
                int kinds = 1 + rng.nextInt(3);
                for (int i = 0; i < kinds; i++) inside.add(new ItemStack(TRASH[rng.nextInt(TRASH.length)], 4 + rng.nextInt(13)));
            }
            case 1 -> inside.add(packable(1));
            case 2 -> inside.add(packable(2));
            case 3 -> inside.add(packable(3));
            case 6 -> {
                ItemFactory.Goods g = null;
                for (int i = 0; i < 10 && (g == null || g.item().getType().name().endsWith("BUNDLE")); i++) g = plugin.oddities.random(new java.util.HashSet<>());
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
        // 藏住內容，買之前看不到
        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        bag.setItemMeta(meta);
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

    // ==================== 地區特產 ====================

    Region region(Location at) {
        String biome = ((Keyed) at.getWorld().getBlockAt(at.getBlockX(), at.getBlockY(), at.getBlockZ()).getBiome()).getKey().getKey();
        for (String line : plugin.getConfig().getStringList("specialty.regions")) {
            String[] p = line.split("=", 3);
            if (p.length < 3 || !Pattern.matches(p[0].trim(), biome)) continue;
            List<Material> goods = new ArrayList<>();
            for (String s : p[2].trim().split("[ ,]+")) {
                Material m = Material.matchMaterial(s);
                if (m != null && plugin.items.prices.weight(m.name()) > 0) goods.add(m);
            }
            return goods.isEmpty() ? null : new Region(p[1].trim(), goods);
        }
        return null;
    }

    ItemFactory.Goods specialty(Region r, Set<String> used) {
        List<Material> left = new ArrayList<>(r.goods);
        left.removeIf(m -> used.contains(m.name()));
        if (left.isEmpty()) return null;
        Material m = left.get(rng.nextInt(left.size()));
        used.add(m.name());
        return plugin.items.build(m, PriceModel.tier(plugin.items.prices.weight(m.name())),
                plugin.getConfig().getDouble("specialty.discount", 0.6));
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
        double[] r = giant ? plugin.range("pets.giant-scale", 1.5, 3) : plugin.range("pets.tiny-scale", 0.3, 0.6);
        double at = rng.nextDouble(), scale = Math.round((r[0] + at * (r[1] - r[0])) * 100) / 100.0;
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
