package me.danny.caravan;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.logging.Level;

/** 產生商品。所有資料都寫成原版格式，不依賴插件。 */
final class ItemFactory {
    /** barter 不為 null 時，要用「barter ＋ price 綠寶石」交換。 */
    record Goods(ItemStack item, int price, ItemStack barter, int stock, String key, Affix.Tier tier) {}

    private final CaravanPlugin plugin;
    private final Random rng;
    private final List<List<Material>> byTier = new ArrayList<>();
    private final java.util.Map<String, List<List<Material>>> themed = new java.util.HashMap<>();
    private final List<Enchantment> enchantments = new ArrayList<>();
    private Material[] tokens = {};
    private double[] tokenValues = {};
    private int[] tokenStacks = {};
    private double[] barterShare = {0.3, 0.9};
    private int barterMax = 5;
    private double priceLevel = 1;
    PriceModel prices;

    ItemFactory(CaravanPlugin plugin, Random rng) {
        this.plugin = plugin;
        this.rng = rng;
    }

    void reload(ConfigurationSection c) {
        prices = new PriceModel(c.getStringList("weights"), c.getStringList("villager-floors"),
                c.getDouble("default-weight", 65), c.getDouble("price.scale", 0.1), c.getDouble("price.power", 1.738));
        prices.setNinePacks(c.getStringList("price.nine-packs"));
        prices.setLessOften(c.getStringList("less-often"));
        priceLevel = Math.max(0.1, plugin.level("price-level", 100));
        themed.clear();
        byTier.clear();
        for (int i = 0; i < 4; i++) byTier.add(new ArrayList<>());
        for (Material m : Material.values()) {
            // 單獨一張探險家地圖沒有位置，是廢紙；有標位置的由藏寶圖另外做
            if (m.isLegacy() || !m.isItem() || m.isAir() || m.name().endsWith("_MAP")) continue;
            double w = prices.weight(m.name());
            if (w > 0) byTier.get(PriceModel.tier(w)).add(m);
        }
        for (Affix.Tier t : Affix.Tier.values()) {
            String p = "affix.tiers." + t.name().toLowerCase(Locale.ROOT) + ".";
            double[] q = plugin.range(p + "quality", t.lo, t.hi);
            t.count = Math.max(1, c.getInt(p + "affixes", t.count));
            t.specials = c.getInt(p + "over-enchants", t.specials);
            t.price = c.getInt(p + "price", t.price);
            t.lo = q[0];
            t.hi = q[1];
            String color = c.getString(p + "color");
            if (color != null && color.matches("#[0-9a-fA-F]{6}")) t.color = color;
        }
        List<String> off = c.getStringList("affix.disabled");
        for (Affix a : Affix.values()) {
            String id = a.name().toLowerCase(Locale.ROOT);
            List<Double> v = c.getDoubleList("affix.values." + id);
            a.configure(!off.contains(id), v.size() < 2 ? null : new double[]{v.get(0), v.get(1)});
        }
        barterShare = plugin.range("barter.share", 0.3, 0.9);
        barterMax = c.getInt("barter.max-count", 5);
        List<Material> tm = new ArrayList<>();
        List<Double> tv = new ArrayList<>();
        for (String line : c.getStringList("barter.items")) {
            String[] p = line.split("=");
            Material m = Material.matchMaterial(p[0].trim());
            if (m == null || p.length < 2) {
                plugin.getLogger().warning("Skipped invalid barter.items line: " + line);
                continue;
            }
            tm.add(m);
            tv.add(Double.parseDouble(p[1].trim()));
        }
        tokens = tm.toArray(new Material[0]);
        tokenValues = tv.stream().mapToDouble(Double::doubleValue).toArray();
        tokenStacks = tm.stream().mapToInt(Material::getMaxStackSize).toArray();
        enchantments.clear();
        for (Enchantment e : Registry.ENCHANTMENT) enchantments.add(e);
    }

    int poolSize() { return byTier.stream().mapToInt(List::size).sum(); }

    /** 這類物品同一個商人可以賣好幾種（藥水效果、附魔不同）。 */
    private static final List<String> VARIED = List.of("POTION", "SPLASH_POTION", "LINGERING_POTION", "TIPPED_ARROW", "ENCHANTED_BOOK");

    /** 先抽稀有度，再依權重抽物品；theme 是物品 ID 正則，null 代表不限。 */
    Goods random(java.util.Set<String> used, String theme) { return random(used, theme, 1); }

    /** 符合的東西裡還有沒有人在賣的。 */
    boolean stocks(String theme, java.util.Set<String> used) {
        return pools(theme).stream().flatMap(List::stream).anyMatch(m -> !used.contains(m.name()) || VARIED.contains(m.name()));
    }

    Goods random(java.util.Set<String> used, String theme, double discount) {
        ConfigurationSection c = plugin.getConfig();
        // 已經有人在賣的先拿掉，才不會一直抽到重複的
        List<List<Material>> pools = pools(theme).stream().map(p -> p.stream().filter(m -> !used.contains(m.name()) || VARIED.contains(m.name())).toList()).toList();
        double[] tw = new double[4];
        double sum = 0;
        for (int i = 0; i < 4; i++) sum += tw[i] = pools.get(i).isEmpty() ? 0 : c.getDouble("tier-chance." + PriceModel.TIERS[i]);
        if (sum <= 0) return theme == null ? null : random(used, null);
        for (int tries = 0; tries < 20; tries++) {
            int tier = PriceModel.pick(tw, rng);
            Material m = pick(pools.get(tier));
            if (m == null || !used.add(m.name()) && !VARIED.contains(m.name())) continue;
            try {
                Goods g = build(m, tier, discount);
                // 太便宜的雜物多半換別的，貨架才不會被佔滿
                if (g.barter() == null && g.price() < c.getDouble("merchants.min-price", 3) && tries < 19 && rng.nextInt(10) != 0) continue;
                return g;
            } catch (RuntimeException | LinkageError e) {
                plugin.getLogger().log(Level.WARNING, "Skipped an item that could not be created: " + m.name(), e);
            }
        }
        return null;
    }

    private List<List<Material>> pools(String theme) {
        if (theme == null || theme.equals(".*")) return byTier;
        return themed.computeIfAbsent(theme, t -> {
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(t);
            List<List<Material>> out = new ArrayList<>();
            for (List<Material> pool : byTier) out.add(pool.stream().filter(m -> p.matcher(m.name()).matches()).toList());
            return out;
        });
    }

    /** 第二貨幣值多少綠寶石。 */
    double worth(ItemStack token) {
        int i = List.of(tokens).indexOf(token.getType());
        return i < 0 ? 0 : tokenValues[i] * token.getAmount();
    }

    Goods treasure(Material m) { return build(m, 3); }

    Goods goods(ItemStack item, int price, int stock, String key, Affix.Tier tier, boolean rare) {
        if (rare && plugin.getConfig().getBoolean("barter.enabled", true)) {
            int[] b = PriceModel.barter(price, barterShare, barterMax, tokenValues, tokenStacks, List.of(tokens).indexOf(item.getType()), rng);
            if (b != null) {
                int left = (int) Math.ceil(price - tokenValues[b[0]] * b[1]);
                return new Goods(item, Math.max(1, left), new ItemStack(tokens[b[0]], b[1]), stock, key, tier);
            }
        }
        return new Goods(item, price, null, stock, key, tier);
    }

    Material pick(int tier) { return pick(byTier.get(tier)); }

    private Material pick(List<Material> pool) {
        if (pool.isEmpty()) return null;
        double[] w = new double[pool.size()];
        for (int i = 0; i < w.length; i++) w[i] = prices.draw(pool.get(i).name());
        return pool.get(PriceModel.pick(w, rng));
    }

    Goods build(Material m, int tier) { return build(m, tier, 1); }

    Goods build(Material m, int tier, double discount) {
        ConfigurationSection c = plugin.getConfig();
        String key = m.name();
        int amount = prices.amount(prices.unitPrice(key), m.getMaxStackSize(), rng);
        ItemStack item = new ItemStack(m, amount);
        double extra = 0;
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof EnchantmentStorageMeta book) {
            Enchantment e = enchantments.get(rng.nextInt(enchantments.size()));
            int level = 1 + rng.nextInt(e.getMaxLevel());
            book.addStoredEnchant(e, level, true);
            item.setItemMeta(book);
            extra = enchantValue(e, level);
        } else if (meta instanceof PotionMeta potion) {
            List<PotionType> types = new ArrayList<>(List.of(PotionType.values()));
            types.removeIf(t -> List.of("WATER", "MUNDANE", "THICK", "AWKWARD").contains(t.name()));
            potion.setBasePotionType(types.get(rng.nextInt(types.size())));
            item.setItemMeta(potion);
        } else if (m.getMaxDurability() > 0 && rng.nextDouble() * 100 < c.getDouble("price.enchanted-gear-chance", 35)) {
            List<Enchantment> able = new ArrayList<>(enchantments);
            Collections.shuffle(able, rng);
            int left = 1 + rng.nextInt(3);
            List<Enchantment> added = new ArrayList<>();
            boolean over = beyond() && rng.nextDouble() * 100 < c.getDouble("price.over-enchant-chance", 20);
            for (Enchantment e : able) {
                if (left == 0) break;
                if (e.isCursed() || !e.canEnchantItem(item) || added.stream().anyMatch(e::conflictsWith)) continue;
                int level = 1 + rng.nextInt(e.getMaxLevel());
                // 超限附魔：比原版上限多 1 級，運氣好多 2 級，每件最多一條
                if (over && e.getMaxLevel() > 1 && !((Keyed) e).getKey().getKey().equals("depth_strider")) {
                    level = e.getMaxLevel() + 1;
                    if (twice(e, c.getDouble("price.two-over-chance", 25))) level++;
                    extra += enchantValue(e, level);
                    over = false;
                }
                meta.addEnchant(e, level, true);
                extra += enchantValue(e, level);
                added.add(e);
                left--;
            }
            item.setItemMeta(meta);
        }
        // 附魔再好，裝在皮革或黃金上也沒那麼值錢
        for (String l : c.getStringList("price.material-worth")) {
            int at = l.lastIndexOf('=');
            if (at > 0 && key.matches(l.substring(0, at).trim())) { extra *= Double.parseDouble(l.substring(at + 1).trim()); break; }
        }
        double[] noise = plugin.range("price.random", 0.8, 1.3);
        int price = prices.total(key, amount, extra, plugin.demand.get(key) * discount * priceLevel, noise[0] + rng.nextDouble() * (noise[1] - noise[0]));
        int[] st = plugin.intRange("price.stock." + PriceModel.TIERS[tier], 1, 1);
        int stock = st[0] + rng.nextInt(Math.max(1, st[1] - st[0] + 1));
        return goods(item, price, stock, key, null, tier == 3);
    }

    private double enchantValue(Enchantment e, int level) {
        String k = ((Keyed) e).getKey().getKey();
        double mult = plugin.getConfig().getDouble("price.enchant-worth." + k, 1);
        return plugin.getConfig().getDouble("price.enchant-value", 14) * mult * level / e.getMaxLevel();
    }

    // ==================== 詞條裝備 ====================

    private record Gear(char code, EquipmentSlot slot, EquipmentSlotGroup group, String suffix) {}

    private static final List<Gear> GEAR = List.of(
            new Gear('S', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "SWORD"),
            new Gear('A', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "AXE"),
            new Gear('M', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "=MACE"),
            new Gear('N', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "=TRIDENT"),
            new Gear('R', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "=BOW"),
            new Gear('X', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "=CROSSBOW"),
            new Gear('P', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "PICKAXE"),
            new Gear('V', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "SHOVEL"),
            new Gear('H', EquipmentSlot.HEAD, EquipmentSlotGroup.HEAD, "HELMET"),
            new Gear('C', EquipmentSlot.CHEST, EquipmentSlotGroup.CHEST, "CHESTPLATE"),
            new Gear('L', EquipmentSlot.LEGS, EquipmentSlotGroup.LEGS, "LEGGINGS"),
            new Gear('B', EquipmentSlot.FEET, EquipmentSlotGroup.FEET, "BOOTS"),
            new Gear('Y', EquipmentSlot.HAND, EquipmentSlotGroup.MAINHAND, "SPEAR"),
            // 副手：不死圖騰照樣擋一次死，擋完就消耗
            new Gear('T', EquipmentSlot.OFF_HAND, EquipmentSlotGroup.OFFHAND, "=TOTEM_OF_UNDYING"),
            new Gear('D', EquipmentSlot.OFF_HAND, EquipmentSlotGroup.OFFHAND, "=SHIELD"),
            new Gear('O', EquipmentSlot.OFF_HAND, EquipmentSlotGroup.OFFHAND, "=TRINKET"));

    Affix.Tier randomTier() {
        Affix.Tier[] t = Affix.Tier.values();
        double[] w = new double[t.length];
        for (int i = 0; i < w.length; i++) w[i] = plugin.getConfig().getDouble("affix.tier-weight." + t[i].name().toLowerCase(Locale.ROOT));
        return t[PriceModel.pick(w, rng)];
    }

    static List<String> gearNames() {
        return GEAR.stream().map(g -> g.suffix.replace("=", "").toLowerCase(Locale.ROOT)).toList();
    }

    Goods affixed(Affix.Tier tier) { return affixed(tier, rng.nextInt(GEAR.size())); }

    Goods affixed(Affix.Tier tier, int gearIndex) {
        Gear gear = GEAR.get(gearIndex);
        boolean junk = tier == Affix.Tier.JUNK;
        // 廢品圖騰太浪費，換成小飾品
        if (junk && gear.code == 'T') gear = GEAR.get(GEAR.size() - 1);
        Material m = gear.code == 'O' ? trinket() : junk ? Material.valueOf(gear.suffix.startsWith("=") ? (gear.code == 'M' || gear.code == 'N' ? "WOODEN_SWORD" : gear.suffix.substring(1)) : material("junk-material", "GOLDEN", gear.suffix))
                : gear.suffix.startsWith("=") ? Material.valueOf(gear.suffix.substring(1))
                : goodMaterial(tier, gear.suffix);
        List<Affix.Roll> rolls = Affix.roll(tier, gear.code, rng);
        double quality = Affix.quality(rolls);
        List<Affix.Roll> flaws = Affix.flaws(junk ? 3 : rng.nextDouble() * 100 < plugin.getConfig().getDouble(
                "affix.flaw-chance." + tier.name().toLowerCase(Locale.ROOT)) ? 1 : 0, gear.code, rolls, rng);
        List<Affix.Roll> all = new ArrayList<>(rolls);
        all.addAll(flaws);

        // 附魔與屬性交給遊戲顯示，這裡只取名字和寫一行品質
        Affix best = rolls.stream().max(java.util.Comparator.comparingDouble(Affix.Roll::quality)).orElseThrow().affix();
        String flaw = flaws.isEmpty() ? null : title(flaws.get(0).affix());
        boolean top = tier.ordinal() >= Affix.Tier.EPIC.ordinal();
        String called = gearName(m, gear, junk ? "junk" : top ? "top" : "good");
        // 詞條一律寫在名字前面，介紹只留品質。有瑕疵的先寫瑕疵
        // 名字裡已經有「的」就直接接上，唸起來才順
        String tight = called.contains("的") || called.contains("の") ? "_tight" : "";
        String name = junk ? Lang.tr("gear.name" + tight, flaw == null ? title(best) : flaw, called)
                : flaw == null ? Lang.tr("gear.name" + tight, title(best), called) : Lang.tr("gear.flawed" + tight, flaw, title(best), called);
        String grade = Lang.tr("tier." + tier.name().toLowerCase(Locale.ROOT));
        ItemStack item = Oddities.give(m.name().toLowerCase(Locale.ROOT), Lang.style(name, tier.color), null,
                List.of(Lang.style(grade, tier.color)));
        ItemMeta meta = item.getItemMeta();

        // 自訂屬性會蓋掉裝備原本的數值，所以先把原版數值抄回去
        Multimap<Attribute, AttributeModifier> defaults = m.getDefaultAttributeModifiers(gear.slot);
        // 最後整組一起設定：護甲和韌性的原版代號相同，Spigot 的 addAttributeModifier 會拒絕
        Multimap<Attribute, AttributeModifier> stats = LinkedHashMultimap.create(defaults);

        // 原版附魔打底，品質越高越完整，詞條再往上疊
        Map<String, Integer> ench = new LinkedHashMap<>();
        double start = 0;
        if (!junk) {
            double[] share = plugin.range("affix.start." + tier.name().toLowerCase(Locale.ROOT), 1, 1);
            double most = 0;
            for (String part : new String[]{m.getMaxDurability() > 0 ? "all" : "none", gear.suffix.replace("=", "").toLowerCase(Locale.ROOT)}) {
                ConfigurationSection q = plugin.getConfig().getConfigurationSection("affix.base-enchants." + part);
                if (q != null) for (String k : q.getKeys(false)) {
                    int max = q.getInt(k, 0);
                    double s = share[0] + rng.nextDouble() * (share[1] - share[0]);
                    most++;
                    // 同一個數字決定有沒有、也決定幾級
                    if (max <= 0 || rng.nextDouble() >= s) continue;
                    int level = Math.max(1, (int) Math.round(max * s));
                    ench.put(k, level);
                    start += (double) level / max;
                }
            }
            start = most == 0 ? 1 : start / most;
            ConfigurationSection q = plugin.getConfig().getConfigurationSection("affix.always");
            if (q != null) for (String k : q.getKeys(false)) if (q.getInt(k, 0) > 0) ench.put(k, q.getInt(k, 0));
        }
        // 每件用不同 ID，多件同時裝備才會正確疊加
        String id = Long.toHexString(rng.nextLong());
        for (int i = 0; i < all.size(); i++) {
            Affix.Roll r = all.get(i);
            Affix a = r.affix();
            if (a.enchant()) {
                ench.merge(a.attribute.substring(1), (int) r.value(), Math::max);
            } else {
                Attribute attr = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(a.attribute));
                if (attr == null) continue;
                stats.put(attr, new AttributeModifier(new NamespacedKey("caravan", "affix_" + id + "_" + i),
                        a.percent ? r.value() / 100 : r.value(),
                        a.percent ? AttributeModifier.Operation.ADD_SCALAR : AttributeModifier.Operation.ADD_NUMBER, gear.group));
            }
        }
        int twice = 0, capped = 0;
        for (Map.Entry<String, Integer> e : ench.entrySet()) {
            Enchantment en = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(e.getKey()));
            if (en == null) continue;
            int level = e.getValue();
            // 沒開超附魔：停在原版滿級，價格也便宜一點
            if (level > en.getMaxLevel() && !beyond()) {
                level = en.getMaxLevel();
                capped++;
            }
            // 突破一級的詞條，有機會再多一級
            if (level == en.getMaxLevel() + 1 && twice(en, plugin.getConfig().getDouble("affix.two-over-chance." + tier.name().toLowerCase(Locale.ROOT), 0))) {
                level++;
                twice++;
            }
            meta.addEnchant(en, level, true);
        }

        if (!stats.isEmpty()) meta.setAttributeModifiers(stats);
        item.setItemMeta(meta);

        double[] noise = plugin.range("price.random", 0.8, 1.3);
        String key = "AFFIX_" + tier.name();
        // 本身就很難拿的東西，以普通版的價格起跳
        boolean spent = plugin.getConfig().getStringList("affix.emeralds-only").contains(m.name());
        int price = PriceModel.clamp(((!junk && plugin.getConfig().getStringList("affix.plus-plain-price").contains(m.name()) ? prices.unitPrice(m.name()) * priceLevel : 0) + tier.price * priceLevel * (junk ? 1 : (0.65 + 0.35 * start) * materialPrice(m)) * (0.7 + 0.6 * quality) * Math.pow(1.12, twice - capped) * (junk ? 1 : Math.pow(plugin.getConfig().getDouble("affix.flaw-discount", 0.8), flaws.size()))) * plugin.demand.get(key)
                * (noise[0] + rng.nextDouble() * (noise[1] - noise[0])));
        return goods(item, price, 1, key, tier, !junk && !spent && price >= plugin.getConfig().getInt("barter.gear-from", 45));
    }

    /** 裝備的附魔能不能超過原版上限。 */
    private boolean beyond() { return plugin.getConfig().getBoolean("over-enchants", false); }

    /** 能不能超過上限 2 級。快速上弦再高，弩會拉不開；深海漫遊沒有差別。 */
    private boolean twice(Enchantment e, double chance) {
        String id = ((Keyed) e).getKey().getKey();
        return e.getMaxLevel() > 1 && !id.equals("quick_charge") && !id.equals("depth_strider") && rng.nextDouble() * 100 < chance;
    }

    /** 依品質抽材質；沒有這種裝備的材質（例如鎖鏈劍）會跳過。 */
    private Material goodMaterial(Affix.Tier tier, String suffix) {
        String fixed = plugin.getConfig().getString("affix.material");
        if (fixed != null && !fixed.equalsIgnoreCase("mixed")) return Material.valueOf(material("material", "NETHERITE", suffix));
        ConfigurationSection q = plugin.getConfig().getConfigurationSection("affix.materials." + tier.name().toLowerCase(Locale.ROOT));
        List<Material> found = new ArrayList<>();
        List<Double> w = new ArrayList<>();
        if (q != null) for (String k : q.getKeys(false)) {
            Material m = Material.matchMaterial(k.toUpperCase(Locale.ROOT) + "_" + suffix);
            if (m == null || q.getDouble(k, 0) <= 0) continue;
            found.add(m);
            w.add(q.getDouble(k, 0));
        }
        return found.isEmpty() ? Material.valueOf("DIAMOND_" + suffix) : found.get(PriceModel.pick(w.stream().mapToDouble(Double::doubleValue).toArray(), rng));
    }

    /** 從 affix.names 抽一個名字；沒寫就用原版物品名稱。 */
    private String gearName(Material m, Gear gear, String part) {
        String kind = m.name().endsWith("_SWORD") ? "sword" : gear.suffix.replace("=", "").toLowerCase(Locale.ROOT);
        List<String> all = plugin.getConfig().getStringList("affix.names." + kind + "." + part);
        if (all.isEmpty()) return Lang.vanilla("item.minecraft." + m.name().toLowerCase(Locale.ROOT));
        String n = all.get(rng.nextInt(all.size()));
        return n.startsWith("lang:") ? Lang.tr(n.substring(5)) : Lang.plain(n);
    }

    /** 拿在副手的小飾品，清單在 affix.trinkets。 */
    private Material trinket() {
        List<Material> all = plugin.getConfig().getStringList("affix.trinkets").stream().map(Material::matchMaterial).filter(java.util.Objects::nonNull).toList();
        return all.isEmpty() ? Material.RABBIT_FOOT : all.get(rng.nextInt(all.size()));
    }

    private double materialPrice(Material m) {
        ConfigurationSection q = plugin.getConfig().getConfigurationSection("affix.material-price");
        if (q != null) for (String k : q.getKeys(false)) if (m.name().startsWith(k.toUpperCase(Locale.ROOT) + "_") || m.name().equalsIgnoreCase(k)) return q.getDouble(k, 1);
        return plugin.getConfig().getStringList("affix.trinkets").contains(m.name()) ? q == null ? 1 : q.getDouble("trinket", 1) : 1;
    }

    /** 設定的材質沒有這種裝備時（例如填錯字），退回原本的。 */
    private String material(String path, String normal, String suffix) {
        String want = plugin.getConfig().getString("affix." + path);
        String id = (want == null ? normal : want.trim().toUpperCase(Locale.ROOT)) + "_" + suffix;
        return Material.matchMaterial(id) == null ? normal + "_" + suffix : id;
    }

    private static String title(Affix a) { return Lang.tr("affix." + a.name().toLowerCase(Locale.ROOT)); }
}
