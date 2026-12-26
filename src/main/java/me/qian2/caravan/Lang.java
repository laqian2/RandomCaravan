package me.qian2.caravan;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.bukkit.command.CommandSender;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** 所有文字。整個伺服器用同一種語言，由 config.yml 的 language 決定，玩家不用裝任何東西。 */
final class Lang {
    private static final String[] BUILT_IN = {"zh_tw", "zh_cn", "en_us", "ja_jp"};
    private static final Map<String, Map<String, String>> TABLES = new HashMap<>();
    private static String fallback = "en_us";

    private Lang() {}

    /** 認得的語言代號；en 會變成 en_us，zh 是 zh_tw，都不是就回傳 null。 */
    static String find(String typed) {
        String t = typed.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (TABLES.containsKey(t)) return t;
        if (t.isEmpty()) return null;
        for (String l : BUILT_IN) if (l.startsWith(t + "_")) return l;
        return null;
    }

    static String all() { return String.join(" ", new java.util.TreeSet<>(TABLES.keySet())); }

    static void load(CaravanPlugin plugin, String defaultLanguage) throws IOException {
        TABLES.clear();
        for (String l : BUILT_IN) {
            try (InputStream in = Lang.class.getResourceAsStream("/lang/" + l + ".json")) {
                if (in != null) read(l, new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        }
        // 伺服器可在 plugins/RandomCaravan/lang/ 放自己的 xx_xx.json，新增語言或覆蓋文字
        File[] own = new File(plugin.getDataFolder(), "lang").listFiles((d, n) -> n.endsWith(".json"));
        if (own != null) for (File f : own) {
            try (Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                read(f.getName().replace(".json", "").toLowerCase(Locale.ROOT), r);
            }
        }
        fallback = TABLES.containsKey(defaultLanguage) ? defaultLanguage : "en_us";
    }

    private static void read(String language, Reader reader) {
        Map<String, String> table = TABLES.computeIfAbsent(language, k -> new HashMap<>());
        for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
            table.put(e.getKey(), e.getValue().getAsString());
        }
    }

    static boolean has(String key) { return TABLES.get("en_us").containsKey("caravan." + key); }

    // ==================== 物品 ====================

    /** 本插件的文字，已是組件語法。args 也必須是組件。 */
    static String tr(String key, String... args) {
        return "{translate:\"caravan." + key + "\",fallback:\"" + escape(raw(fallback, key)) + "\"" + with(args) + "}";
    }

    /** 原版自己就有的文字，任何語言都會自動翻譯。 */
    static String vanilla(String key, String... args) { return "{translate:\"" + key + "\"" + with(args) + "}"; }

    static String plain(Object value) { return "{text:\"" + escape(String.valueOf(value)) + "\"}"; }

    /** 加上顏色並取消斜體；color 為 null 時沿用稀有度顏色。 */
    static String style(String component, String color) {
        return component.substring(0, component.length() - 1) + ",italic:false" + (color == null ? "" : ",color:\"" + color + "\"") + "}";
    }

    static String gray(String key, String... args) { return style(tr(key, args), "gray"); }

    private static final java.util.regex.Pattern WORDS = java.util.regex.Pattern.compile("(?:fallback|text):\"((?:[^\"\\\\]|\\\\.)*)\"");

    /** 組件裡看得到的字，搜尋用。 */
    static String read(String component) { return WORDS.matcher(component).results().map(m -> m.group(1)).collect(java.util.stream.Collectors.joining(" ")); }

    private static String with(String[] args) { return args.length == 0 ? "" : ",with:[" + String.join(",", args) + "]"; }

    private static String escape(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n"); }

    // ==================== 聊天 ====================

    /** 以 @ 開頭的參數會當成代號，一起翻成同一種語言。 */
    static String chat(CommandSender to, String key, Object... args) {
        String language = fallback;
        Object[] a = new Object[args.length];
        for (int i = 0; i < a.length; i++) {
            a[i] = args[i] instanceof String s && s.startsWith("@") ? raw(language, s.substring(1)) : args[i];
        }
        return String.format(Locale.ROOT, raw(language, "chat." + key), a);
    }

    /** 有人開口：開頭的「<名字>」一律白色，後面才是這句話的顏色。 */
    static String spoken(String color, String line) {
        int end = line.startsWith("<") ? line.indexOf('>') : -1;
        return end < 0 ? color + line : "§f" + line.substring(0, end + 1) + color + line.substring(end + 1);
    }

    /** 登記 items 資料夾裡自訂的文字。 */
    static void put(String language, String key, String value) {
        TABLES.computeIfAbsent(language.toLowerCase(Locale.ROOT), k -> new HashMap<>()).put("caravan." + key, value);
    }

    static String text(String key) { return raw(fallback, key); }

    private static String raw(String language, String key) {
        String k = "caravan." + key, v = TABLES.getOrDefault(language, Map.of()).get(k);
        if (v == null) v = TABLES.get("en_us").get(k);
        return v == null ? key : v;
    }
}
