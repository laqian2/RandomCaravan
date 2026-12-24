package me.danny.caravan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

/** 權重 → 稀有度與價格。不碰 Bukkit，方便獨立測試。 */
public final class PriceModel {
    public static final String[] TIERS = {"common", "uncommon", "rare", "epic"};
    /** 交易介面只有兩格，最多 2 組綠寶石磚。 */
    public static final int MAX_PRICE = 128 * 9;
    private static final int[] SIZES = {1, 2, 3, 4, 6, 8, 12, 16, 24, 32, 48, 64};

    private record Rule(Pattern pattern, double weight) {}

    private final List<Rule> rules = new ArrayList<>();
    private final Map<String, Double> floors = new HashMap<>();
    private final Map<String, Double> cache = new HashMap<>();
    /** 只影響出現率、不影響價格的倍率。 */
    private final List<Rule> lessOften = new ArrayList<>();
    private final Map<String, Double> drawCache = new HashMap<>();
    private final double defaultWeight, scale, power;

    public PriceModel(List<String> ruleLines, List<String> floorLines, double defaultWeight, double scale, double power) {
        for (String line : ruleLines) {
            int i = line.lastIndexOf('=');
            if (i < 0) throw new IllegalArgumentException("weights 格式錯誤（少了 =）: " + line);
            rules.add(new Rule(Pattern.compile(line.substring(0, i).trim()), Double.parseDouble(line.substring(i + 1).trim())));
        }
        for (String line : floorLines) {
            int i = line.lastIndexOf('=');
            if (i > 0) floors.put(line.substring(0, i).trim(), Double.parseDouble(line.substring(i + 1).trim()));
        }
        this.defaultWeight = defaultWeight;
        this.scale = scale;
        this.power = power;
    }

    public double weight(String item) {
        return cache.computeIfAbsent(item, this::match);
    }

    void setLessOften(List<String> lines) {
        lessOften.clear();
        drawCache.clear();
        for (String line : lines) {
            int i = line.lastIndexOf('=');
            if (i > 0) lessOften.add(new Rule(Pattern.compile(line.substring(0, i).trim()), Double.parseDouble(line.substring(i + 1).trim())));
        }
    }

    /** 抽商品時用的權重。 */
    public double draw(String item) {
        return drawCache.computeIfAbsent(item, k -> {
            for (Rule r : lessOften) if (r.pattern.matcher(k).matches()) return weight(k) * r.weight;
            return weight(k);
        });
    }

    private double match(String item) {
        for (Rule r : rules) if (r.pattern.matcher(item).matches()) return r.weight;
        return defaultWeight;
    }

    public static int tier(double weight) {
        return weight >= 40 ? 0 : weight >= 15 ? 1 : weight >= 5 ? 2 : 3;
    }

    public double unitPrice(String item) {
        double own = Math.max(scale * Math.pow(100 / weight(item), power), floor(item));
        String part = parts.get(item);
        // 能拆成 9 個的磚塊，不能比拆開買便宜太多；自己指定過價格的就照指定的
        if (part == null || rules.stream().anyMatch(r -> r.pattern.pattern().equals(item))) return own;
        return Math.max(own, 9 * 0.9 * unitPrice(part));
    }

    private static final Map<String, String> parts = Map.ofEntries(Map.entry("IRON_BLOCK", "IRON_INGOT"), Map.entry("GOLD_BLOCK", "GOLD_INGOT"),
            Map.entry("DIAMOND_BLOCK", "DIAMOND"), Map.entry("LAPIS_BLOCK", "LAPIS_LAZULI"), Map.entry("REDSTONE_BLOCK", "REDSTONE"),
            Map.entry("COAL_BLOCK", "COAL"), Map.entry("NETHERITE_BLOCK", "NETHERITE_INGOT"), Map.entry("RAW_IRON_BLOCK", "RAW_IRON"),
            Map.entry("RAW_GOLD_BLOCK", "RAW_GOLD"), Map.entry("RAW_COPPER_BLOCK", "RAW_COPPER"), Map.entry("COPPER_BLOCK", "COPPER_INGOT"),
            Map.entry("SLIME_BLOCK", "SLIME_BALL"), Map.entry("HAY_BLOCK", "WHEAT"), Map.entry("BONE_BLOCK", "BONE_MEAL"), Map.entry("DRIED_KELP_BLOCK", "DRIED_KELP"));

    /** 反過來算：想賣這個單價，權重該是多少。 */
    public double weightFor(double price) { return Math.max(0.01, 100 / Math.pow(price / scale, 1 / power)); }

    public double floor(String item) {
        String part = parts.get(item);
        return Math.max(floors.getOrDefault(item, 0.0), part == null ? 0 : 9 * floors.getOrDefault(part, 0.0));
    }

    /** 便宜的東西整組賣，貴的零售。 */
    public int amount(double unit, int maxStack, Random rng) {
        if (maxStack <= 1) return 1;
        double budget = 2 + rng.nextDouble() * 14;
        int best = 1;
        for (int s : SIZES) if (s <= maxStack && s * unit <= budget) best = s;
        return best;
    }

    /** extra 為附魔等附加價值。 */
    public int total(String item, int amount, double extra, double demand, double noise) {
        double raw = (unitPrice(item) * amount + extra) * demand * noise;
        raw = Math.max(raw, floor(item) * amount);
        return clamp(raw);
    }

    public static int clamp(double raw) {
        return (int) Math.max(1, Math.min(MAX_PRICE, Math.ceil(raw - 1e-9)));
    }

    /** 拆成兩格：{第一格是否為磚, 數量, 第二格是否為磚, 數量}，數量 0 表示空格。 */
    public static int[] payment(int price) {
        if (price <= 64) return new int[]{0, price, 0, 0};
        if (price <= 128) return new int[]{0, 64, 0, price - 64};
        int blocks = price / 9, rest = price % 9;
        if (blocks <= 64) return new int[]{1, blocks, 0, rest};
        blocks = Math.min(128, (price + 8) / 9);
        return new int[]{1, 64, 1, blocks - 64};
    }

    /** 以物易物：只剩一格放綠寶石，超過 64 顆就無條件進位成磚。回傳 {是否為磚, 數量}。 */
    public static int[] single(int price) {
        if (price <= 64) return new int[]{0, Math.max(1, price)};
        return new int[]{1, Math.min(64, (price + 8) / 9)};
    }

    /** 挑出價值約佔總價 20%~90% 的稀有物：回傳 {索引, 數量}，沒有合適的回傳 null。 */
    public static int[] barter(double price, double[] share, int maxCount, double[] values, int[] maxStacks, int skip, Random rng) {
        List<int[]> ok = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            if (i == skip) continue;
            for (int n = 1; n <= (values[i] >= 200 ? 1 : Math.min(maxCount, maxStacks[i])); n++) {
                double part = values[i] * n / price;
                if (part >= (values[i] >= 200 ? Math.min(0.2, share[0]) : share[0]) && part <= share[1]) { ok.add(new int[]{i, n}); break; }
            }
        }
        return ok.isEmpty() ? null : ok.get(rng.nextInt(ok.size()));
    }

    public static int pick(double[] weights, Random rng) {
        double sum = 0;
        for (double w : weights) sum += Math.max(0, w);
        double r = rng.nextDouble() * sum;
        for (int i = 0; i < weights.length; i++) {
            r -= Math.max(0, weights[i]);
            if (r < 0) return i;
        }
        return 0;
    }
}
