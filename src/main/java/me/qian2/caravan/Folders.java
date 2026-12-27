package me.qian2.caravan;

import me.qian2.shared.Packs;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * merchants 和 themes 資料夾，還有獨立出來的 gossip.yml、gear.yml。
 * 讀好的放回原本的位置（merchants.types、themes.list、gossip-talk、affix），其他程式照舊從那裡拿。
 */
final class Folders {
    static final String TYPES = "merchants.types", THEMES = "themes.list";
    /** 順序不要動，介面照這個排。新的內建檔案要加在這裡。 */
    private static final List<String> MERCHANTS = paths("merchants", "sundries", "potion", "antique", "armorer", "leather", "ore", "spice", "builder", "curio", "example"),
            PLACES = paths("themes", "plains", "forest", "cold", "jungle", "dry", "mountain", "water", "cave", "nether", "end", "example");
    /** 整個檔案就是 advanced.yml 以前的一段。 */
    static final String[][] PARTS = {{"gossip.yml", "gossip-talk"}, {"gear.yml", "affix"}};

    private final CaravanPlugin plugin;
    private final Packs packs;

    Folders(CaravanPlugin plugin) {
        this.plugin = plugin;
        packs = new Packs(plugin, plugin.updates);
    }

    private static List<String> paths(String folder, String... names) { return Stream.of(names).map(n -> folder + "/" + n + ".yml").toList(); }

    /** 以前寫在 advanced.yml 或 config.yml 的搬到新的位置，改過的都保留。 */
    void move(String from) {
        // 2.29.0 的商人檔案沒有寫代號
        if (from.equals("advanced.yml")) for (String n : MERCHANTS) if (!n.endsWith("/example.yml")) packs.wrap(n, "goods");
        Packs.Same goods = (k, a, b) -> k.endsWith(".goods") && Goods.same(k.startsWith("merchants") || a instanceof List ? a : words(a), b);
        packs.move(from, y -> y.getConfigurationSection(TYPES), t -> Packs.cut(t, TYPES), MERCHANTS, "merchants/custom.yml", goods);
        packs.move(from, y -> y.getConfigurationSection(THEMES), t -> Packs.cut(t, THEMES), PLACES, "themes/custom.yml", goods);
        for (String[] p : PARTS) packs.move(from, y -> y.getConfigurationSection(p[1]), t -> Packs.cut(t, p[1]), List.of(p[0]), p[0], (k, a, b) -> false);
    }

    /** 把兩個資料夾裡的東西放進設定。寫錯一種只少那一種。 */
    void load(YamlConfiguration into, String language) {
        packs.ship(MERCHANTS);
        packs.ship(PLACES);
        fill(into, TYPES, "merchants", MERCHANTS, language, "這種商人先不來｜this merchant stays away");
        fill(into, THEMES, "themes", PLACES, language, "先不從這裡來｜this place is skipped");
        if (into.getConfigurationSection(TYPES) == null) plugin.getLogger().warning("merchants 資料夾裡沒有可以用的商人｜no usable merchant in the merchants folder");
    }

    private void fill(YamlConfiguration into, String to, String folder, List<String> names, String language, String then) {
        into.set(to, null);
        for (Packs.Entry e : packs.read(folder, names, "goods").values()) {
            if (e.id().contains(".")) continue;
            try {
                List<String> unknown = new ArrayList<>();
                Object written = e.s().get("goods");
                String goods = Goods.rule(folder.equals("themes") ? words(written) : written, unknown);
                if (!unknown.isEmpty()) plugin.getLogger().warning(e.file() + " > " + e.id() + " 的 goods 沒有這種物品｜no such item in goods: " + String.join(", ", unknown));
                String at = to + "." + e.id() + ".";
                for (String k : e.s().getKeys(true)) if (!e.s().isConfigurationSection(k) && !k.startsWith("name.")) into.set(at + k, e.s().get(k));
                into.set(at + "goods", goods);
                into.set(at + "name", name(e.s(), e.id(), language));
            } catch (RuntimeException x) {
                plugin.getLogger().warning(e.file() + " > " + e.id() + " 寫錯了，" + then + ": " + x.getMessage());
            }
        }
    }

    /** 生態域以前是一行字，用空格隔開。 */
    private static Object words(Object v) { return v instanceof String s ? List.of(s.trim().split("[ ,]+")) : v; }

    /** 可以只寫一行，也可以分語言寫。 */
    private static String name(ConfigurationSection y, String id, String language) {
        ConfigurationSection s = y.getConfigurationSection("name");
        if (s == null) return y.getString("name", id);
        String mine = s.getString(language == null ? "zh_tw" : language, s.getString("en_us"));
        return mine != null ? mine : s.getKeys(false).stream().map(s::getString).filter(Objects::nonNull).findFirst().orElse(id);
    }

    /** items 資料夾：內建的放出去，回傳裡面所有的檔案。 */
    List<String> items(String... names) {
        List<String> built = paths("items", names);
        packs.ship(built);
        return packs.files("items", List.of());
    }
}
