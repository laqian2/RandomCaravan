package me.qian2.caravan;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** 讀取 merchants 資料夾：一個檔案是一種商人。讀好的放進 merchants.types，其他程式照舊從那裡拿。 */
final class Merchants {
    static final String TYPES = "merchants.types";
    /** 順序不要動，介面照這個排。 */
    private static final List<String> DEFAULTS = List.of("sundries", "potion", "antique", "armorer", "leather", "ore", "spice", "builder", "curio");
    private static final Pattern PLAIN = Pattern.compile("[A-Za-z0-9_*:]+");

    private final CaravanPlugin plugin;
    private final File dir;

    Merchants(CaravanPlugin plugin) {
        this.plugin = plugin;
        dir = new File(plugin.getDataFolder(), "merchants");
    }

    /** 把資料夾裡的商人放進設定。一個檔案寫錯只少那一種。 */
    void load(YamlConfiguration into, String language) {
        plugin.updates.sync("merchants/example.yml");
        for (String d : DEFAULTS) plugin.updates.sync(path(d));
        into.set(TYPES, null);
        List<String> names = new ArrayList<>(DEFAULTS);
        File[] found = dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (found == null) return;
        Arrays.sort(found);
        for (File f : found) {
            String id = f.getName().substring(0, f.getName().length() - 4);
            if (!names.contains(id)) names.add(id);
        }
        for (String id : names) {
            File f = new File(plugin.getDataFolder(), path(id));
            if (!f.exists() || id.contains(".")) continue;
            try {
                YamlConfiguration y = read(f);
                if (!y.getBoolean("enabled", true)) continue;
                String goods = goods(y);
                for (String k : y.getKeys(true)) if (!y.isConfigurationSection(k) && !k.startsWith("name.")) into.set(TYPES + "." + id + "." + k, y.get(k));
                into.set(TYPES + "." + id + ".goods", goods);
                into.set(TYPES + "." + id + ".name", name(y, id, language));
            } catch (IOException | InvalidConfigurationException | RuntimeException e) {
                plugin.getLogger().warning(path(id) + " 寫錯了，這種商人先不來｜is not valid, this merchant stays away: " + e.getMessage());
            }
        }
        if (into.getConfigurationSection(TYPES) == null) plugin.getLogger().warning("merchants 資料夾裡沒有可以用的商人｜no usable merchant in the merchants folder");
    }

    private static String path(String id) { return "merchants/" + id + ".yml"; }

    private static YamlConfiguration read(File f) throws IOException, InvalidConfigurationException {
        YamlConfiguration y = new YamlConfiguration();
        y.load(f);
        return y;
    }

    /** 可以只寫一行，也可以分語言寫。 */
    private static String name(YamlConfiguration y, String id, String language) {
        ConfigurationSection s = y.getConfigurationSection("name");
        if (s == null) return y.getString("name", id);
        String mine = s.getString(language == null ? "zh_tw" : language, s.getString("en_us"));
        return mine != null ? mine : s.getKeys(false).stream().map(s::getString).filter(Objects::nonNull).findFirst().orElse(id);
    }

    /** 一行一種，* 是任何字。以前的正則寫法也照樣能用。 */
    static String goods(ConfigurationSection y) {
        List<String> lines = y.get("goods") instanceof List ? y.getStringList("goods") : y.getString("goods") == null ? List.of() : List.of(y.getString("goods"));
        List<String> out = new ArrayList<>();
        for (String l : lines) {
            String s = l.trim();
            if (s.isEmpty()) continue;
            if (s.equals("*") || s.equals(".*")) return ".*";
            out.add(PLAIN.matcher(s).matches() ? s.replaceFirst("^minecraft:", "").toUpperCase(Locale.ROOT).replace("*", ".*") : s);
        }
        if (out.isEmpty()) throw new IllegalArgumentException("goods 是空的｜goods is empty");
        String all = String.join("|", out);
        Pattern p = Pattern.compile(all);
        if (Arrays.stream(Material.values()).noneMatch(m -> p.matcher(m.name()).matches())) throw new IllegalArgumentException("goods 裡沒有認得的物品｜no known item in goods");
        return all;
    }

    // ==================== 從舊的寫法搬過來 ====================

    /**
     * 2.28.0 以前商人都寫在 advanced.yml 的 merchants.types。使用者改過、加上、刪掉的搬進資料夾，再把那一段從檔案裡拿掉。
     * 原本的檔案留一份在 backup。
     */
    void move(String name) {
        File mine = new File(plugin.getDataFolder(), name), kept = new File(plugin.getDataFolder(), ".defaults/" + name);
        if (!mine.exists()) return;
        try {
            String text = text(mine), cut = cut(text);
            if (cut == null) return;
            ConfigurationSection now = parse(text).getConfigurationSection(TYPES), before = kept.exists() ? parse(text(kept)).getConfigurationSection(TYPES) : null;
            File backup = new File(plugin.getDataFolder(), "backup/" + name.replace(".yml", "-merchants.yml"));
            backup.getParentFile().mkdirs();
            Files.copy(mine.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            int moved = 0;
            if (now != null) {
                Set<String> ids = new TreeSet<>(now.getKeys(false));
                if (before != null) ids.addAll(before.getKeys(false));
                else ids.addAll(DEFAULTS);
                for (String id : ids) if (carry(id, now.getConfigurationSection(id), before == null ? null : before.getConfigurationSection(id), before != null)) moved++;
            }
            Files.writeString(mine.toPath(), cut);
            if (kept.exists()) {
                String old = cut(text(kept));
                if (old != null) Files.writeString(kept.toPath(), old);
            }
            plugin.getLogger().info("商人搬到 merchants 資料夾了，你改過的 " + moved + " 種都保留｜merchants now live in the merchants folder, kept your " + moved + " changed ones");
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            plugin.getLogger().warning(name + " 的商人沒有搬過去｜merchants were not moved: " + e.getMessage());
        }
    }

    /** 跟原廠不一樣的才寫成檔案。known 是知不知道原廠長怎樣。回傳有沒有動到。 */
    private boolean carry(String id, ConfigurationSection now, ConfigurationSection before, boolean known) throws IOException, InvalidConfigurationException {
        if (now == null && known && before == null) return false;
        plugin.updates.sync(path(id));
        File f = new File(plugin.getDataFolder(), path(id));
        YamlConfiguration y = f.exists() ? read(f) : new YamlConfiguration();
        boolean any = false;
        if (now == null) {
            y.set("enabled", false);
            any = true;
        } else {
            Set<String> keys = new TreeSet<>(now.getKeys(false));
            if (before != null) keys.addAll(before.getKeys(false));
            for (String k : keys) {
                Object mine = now.get(k), old = before != null ? before.get(k) : known ? null : k.equals("goods") && y.contains(k) ? goods(y) : y.get(k);
                if (!known && k.equals("goods") && mine != null && same(String.valueOf(mine), String.valueOf(old)) || Objects.equals(mine, old)) continue;
                y.set(k, mine);
                any = true;
            }
        }
        if (any) {
            f.getParentFile().mkdirs();
            y.save(f);
        }
        return any;
    }

    /** 兩種寫法挑出來的東西一樣，就當作沒改過。 */
    private static boolean same(String a, String b) {
        Pattern x = Pattern.compile(a), y = Pattern.compile(b);
        return Arrays.stream(Material.values()).allMatch(m -> x.matcher(m.name()).matches() == y.matcher(m.name()).matches());
    }

    /** 拿掉 merchants 底下的 types 整段，其他一個字都不動。沒有這段就是 null。 */
    static String cut(String text) {
        List<String> out = new ArrayList<>();
        boolean in = false, found = false;
        int skip = -1;
        for (String line : text.split("\n", -1)) {
            String s = line.stripLeading();
            int indent = line.length() - s.length();
            boolean blank = s.isBlank(), note = s.startsWith("#");
            if (skip >= 0) {
                if (blank || indent > skip) continue;
                skip = -1;
                out.add("");
            }
            if (!blank && !note && indent == 0) in = s.startsWith("merchants:");
            if (in && !note && indent > 0 && s.startsWith("types:")) {
                skip = indent;
                found = true;
                continue;
            }
            out.add(line);
        }
        return found ? String.join("\n", out) : null;
    }

    private static String text(File f) throws IOException { return Files.readString(f.toPath(), StandardCharsets.UTF_8); }

    private static YamlConfiguration parse(String text) throws InvalidConfigurationException {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(text);
        return y;
    }
}
