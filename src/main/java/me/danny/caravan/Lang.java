package me.danny.caravan;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 多語言。
 * 物品：存「翻譯代號＋預設文字」，由玩家的遊戲翻譯；沒裝資源包或移除插件時顯示預設文字。
 * 聊天：依玩家的遊戲語言，由伺服器直接翻好，不需要資源包。
 */
final class Lang {
    private static final String[] BUILT_IN = {"zh_tw", "zh_cn", "en_us", "ja_jp"};
    private static final Map<String, Map<String, String>> TABLES = new HashMap<>();
    private static String fallback = "en_us";

    private Lang() {}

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

    private static String with(String[] args) { return args.length == 0 ? "" : ",with:[" + String.join(",", args) + "]"; }

    private static String escape(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n"); }

    // ==================== 聊天 ====================

    /** 以 @ 開頭的參數會當成代號，一起翻成同一種語言。 */
    static String chat(CommandSender to, String key, Object... args) {
        String language = to instanceof Player p ? match(p.getLocale()) : fallback;
        Object[] a = new Object[args.length];
        for (int i = 0; i < a.length; i++) {
            a[i] = args[i] instanceof String s && s.startsWith("@") ? raw(language, s.substring(1)) : args[i];
        }
        return String.format(Locale.ROOT, raw(language, "chat." + key), a);
    }

    /** 登記 items 資料夾裡自訂的文字。 */
    static void put(String language, String key, String value) {
        TABLES.computeIfAbsent(language.toLowerCase(Locale.ROOT), k -> new HashMap<>()).put("caravan." + key, value);
    }

    /** 把目前所有語言（含自訂）打包成資源包，回傳 SHA-1。 */
    static String writePack(File out) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(out.toPath()))) {
            entry(zip, "pack.mcmeta", "{\"pack\":{\"description\":\"RandomCaravan languages (text only)\",\"min_format\":75,\"max_format\":9999}}");
            for (String l : new TreeSet<>(TABLES.keySet())) {
                String json = new Gson().toJson(new TreeMap<>(TABLES.get(l)));
                entry(zip, "assets/caravan/lang/" + l + ".json", json);
                if (l.equals("zh_tw")) for (String same : new String[]{"zh_hk", "lzh"}) {
                    if (!TABLES.containsKey(same)) entry(zip, "assets/caravan/lang/" + same + ".json", json);
                }
            }
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(out.toPath())));
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    private static void entry(ZipOutputStream zip, String name, String text) throws IOException {
        ZipEntry e = new ZipEntry(name);
        e.setTime(0);
        zip.putNextEntry(e);
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    static String text(String key) { return raw(fallback, key); }

    /** 完全相同 → 同語系（例如 en_gb 用 en_us）→ 預設語言。 */
    private static String match(String locale) {
        String l = locale == null ? fallback : locale.toLowerCase(Locale.ROOT).replace('-', '_');
        if (TABLES.containsKey(l)) return l;
        if (l.equals("zh_hk") || l.equals("lzh")) return "zh_tw";
        String family = l.split("_")[0] + "_";
        if (fallback.startsWith(family)) return fallback;
        for (String t : TABLES.keySet().stream().sorted().toList()) if (t.startsWith(family)) return t;
        return "en_us";
    }

    private static String raw(String language, String key) {
        String k = "caravan." + key, v = TABLES.getOrDefault(language, Map.of()).get(k);
        if (v == null) v = TABLES.get("en_us").get(k);
        return v == null ? key : v;
    }
}
