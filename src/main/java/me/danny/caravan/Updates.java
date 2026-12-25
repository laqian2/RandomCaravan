package me.danny.caravan;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 更新插件時自動換新設定檔。.defaults 資料夾存著上次放出去的原廠檔，用來分辨使用者改了什麼：
 * 沒改過就整份換新；改過就用新版當底，再套回使用者改的那幾項。
 */
final class Updates {
    /** 還沒有 .defaults 之前發出去的 advanced.yml（2.2.0、2.3.0、2.3.1）和 config.yml。 */
    private static final Set<String> SHIPPED = Set.of(
            "bb264b9f3db2afa314ef7c55135c52411bc65733a1a611bd8223ea385bbc32ee",
            "eb07ce35c1f4cdf7586ade59ef4620c9c6c25f932809f672dccd988e721796ce",
            "fb876e06577a05aa6cf1af67820516de5ec47679acbcebd2b38549f7d0ff80ef",
            "dc9f099f3fbc9d082c89ef7ea1082aac480fa45260e8b4d6fbe2e847e514ea81");

    private final CaravanPlugin plugin;
    private final List<String> unsure = new ArrayList<>();

    Updates(CaravanPlugin plugin) { this.plugin = plugin; }

    /** 確保檔案存在而且是最新的。出任何問題都保留使用者原本的檔案。 */
    void sync(String name) {
        File file = new File(plugin.getDataFolder(), name), kept = new File(plugin.getDataFolder(), ".defaults/" + name);
        try {
            String fresh;
            try (InputStream in = plugin.getResource(name)) {
                if (in == null) return;
                fresh = fill(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
            if (!file.exists()) {
                write(file, fresh);
                write(kept, fresh);
                return;
            }
            String mine = text(file);
            if (same(mine, fresh)) {
                if (!kept.exists() || !same(text(kept), fresh)) write(kept, fresh);
                return;
            }
            String before = kept.exists() ? text(kept) : SHIPPED.contains(hash(mine)) ? mine : null;
            if (before == null) {
                unsure.add(name);
                return;
            }
            if (same(before, fresh)) return;
            if (same(before, mine)) {
                write(file, fresh);
                write(kept, fresh);
                plugin.getLogger().info(name + " 已更新｜updated");
                return;
            }
            YamlConfiguration merged = parse(fresh);
            int changes = carry(parse(before), parse(mine), merged);
            File backup = new File(plugin.getDataFolder(), "backup/" + name);
            backup.getParentFile().mkdirs();
            Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            if (changes == 0) write(file, fresh);
            else merged.save(file);
            write(kept, fresh);
            plugin.getLogger().info(name + " 已更新，你改過的 " + changes + " 項都保留，舊檔在 backup 資料夾｜updated, kept your " + changes + " changes, old file is in backup");
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            plugin.getLogger().warning(name + " 沒有更新，先用你原本的檔案｜not updated, keeping your file: " + e.getMessage());
        }
    }

    private static final Pattern KEY = Pattern.compile("lang:([a-z0-9_]+(?:\\.[a-z0-9_]+)*)");

    /**
     * 內建檔裡的 lang:代號 換成目前語言的文字，這樣使用者打開設定檔看到的就是名字本身。
     * 換語言時內容會跟著變，沒改過的部分就由 sync 自動更新。
     */
    static String fill(String yaml) {
        StringBuilder out = new StringBuilder(yaml.length() * 2);
        for (String line : yaml.split("\n", -1)) {
            Matcher m = KEY.matcher(line);
            int from = 0;
            while (m.find()) {
                char quote = quote(line, m.start());
                if (quote == '#') break;
                // 八卦存在聊天那一組裡
                String key = Lang.has(m.group(1)) ? m.group(1) : "chat." + m.group(1);
                if (!Lang.has(key)) continue;
                String t = Lang.text(key);
                t = quote == '\'' ? t.replace("'", "''") : t.replace("\\", "\\\\").replace("\"", "\\\"");
                out.append(line, from, m.start()).append(quote == 0 ? "\"" + t + "\"" : t);
                from = m.end();
            }
            out.append(line, from, line.length()).append('\n');
        }
        out.setLength(out.length() - 1);
        return out.toString();
    }

    /** 這個位置在哪種引號裡：單引號、雙引號、0 沒有、# 是註解。 */
    private static char quote(String line, int at) {
        char in = 0;
        for (int i = 0; i < at; i++) {
            char c = line.charAt(i);
            if (in == '"' && c == '\\') i++;
            else if (in == c) in = 0;
            else if (in == 0 && (c == '"' || c == '\'')) in = c;
            else if (in == 0 && c == '#' && (i == 0 || line.charAt(i - 1) == ' ')) return '#';
        }
        return in;
    }

    /** 分不出有沒有改過的檔案，最後一次講完。 */
    void report() {
        if (unsure.isEmpty()) return;
        String list = String.join(", ", unsure);
        unsure.clear();
        plugin.getLogger().warning("這些檔案不是新版，看不出你有沒有改過，所以沒動：" + list + "。想換成新版，刪掉它們再打 /caravan reload");
        plugin.getLogger().warning("These files are not current and may hold your edits, so they were left alone: " + list + ". To get the new versions, delete them and run /caravan reload");
    }

    /** 把使用者改過、加上、刪掉的項目套到新版上，回傳共幾項。 */
    static int carry(YamlConfiguration before, YamlConfiguration mine, YamlConfiguration fresh) {
        int n = 0;
        for (String k : before.getKeys(true)) {
            if (mine.contains(k)) continue;
            int dot = k.lastIndexOf('.');
            if (dot < 0 || mine.contains(k.substring(0, dot))) n++;
            fresh.set(k, null);
        }
        for (String k : mine.getKeys(true)) {
            if (mine.isConfigurationSection(k) || before.contains(k) && Objects.equals(before.get(k), mine.get(k))) continue;
            n++;
            int dot = k.lastIndexOf('.');
            String parent = dot < 0 ? null : k.substring(0, dot);
            // 新版拿掉了整件商品，但使用者改過它：整件留下，不要只剩半件
            if (parent != null && before.isConfigurationSection(parent) && !fresh.isConfigurationSection(parent)) {
                for (String all : mine.getKeys(true)) if (all.startsWith(parent + ".") && !mine.isConfigurationSection(all)) fresh.set(all, mine.get(all));
            }
            fresh.set(k, LINES.contains(k) && before.get(k) instanceof List && fresh.get(k) instanceof List ? lines(before.getStringList(k), mine.getStringList(k), fresh.getStringList(k)) : mine.get(k));
        }
        return n;
    }

    /** 一行一條規則、由上往下比對的長清單：只保留使用者動過的那幾行，其他照樣更新。 */
    private static final Set<String> LINES = Set.of("weights", "less-often", "villager-floors");

    /** 使用者刪掉的行不要回來；他加的行放在原本的前一行後面，因為順序會影響結果。 */
    static List<String> lines(List<String> before, List<String> mine, List<String> fresh) {
        List<String> out = new ArrayList<>(fresh);
        out.removeIf(l -> before.contains(l) && !mine.contains(l));
        int at = 0;
        for (String l : mine) {
            int here = out.indexOf(l);
            if (here >= 0) at = here + 1;
            else if (!before.contains(l)) out.add(at++, l);
        }
        return out;
    }

    private static YamlConfiguration parse(String text) throws IOException, InvalidConfigurationException {
        File f = File.createTempFile("caravan", ".yml");
        try {
            Files.writeString(f.toPath(), text);
            YamlConfiguration y = new YamlConfiguration();
            y.load(f);
            return y;
        } finally {
            Files.deleteIfExists(f.toPath());
        }
    }

    private static String text(File f) throws IOException { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }

    private static void write(File f, String text) throws IOException {
        f.getParentFile().mkdirs();
        Files.writeString(f.toPath(), text);
    }

    /** 記事本會改換行和加 BOM，不算有改過。 */
    private static String clean(String s) { return s.replace("\r\n", "\n").replace("\uFEFF", "").stripTrailing(); }

    private static boolean same(String a, String b) { return clean(a).equals(clean(b)); }

    private static String hash(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((clean(s) + "\n").getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
