package me.qian2.caravan;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 內建設定檔放出去之前要做的事，升級的部分在 shared 的 Updates。 */
final class Defaults {
    /** 還沒有 .defaults 之前發出去的 advanced.yml（2.2.0、2.3.0、2.3.1）和 config.yml。 */
    static final Set<String> SHIPPED = Set.of(
            "bb264b9f3db2afa314ef7c55135c52411bc65733a1a611bd8223ea385bbc32ee",
            "eb07ce35c1f4cdf7586ade59ef4620c9c6c25f932809f672dccd988e721796ce",
            "fb876e06577a05aa6cf1af67820516de5ec47679acbcebd2b38549f7d0ff80ef",
            "dc9f099f3fbc9d082c89ef7ea1082aac480fa45260e8b4d6fbe2e847e514ea81");

    /** 一行一條規則、由上往下比對的長清單。 */
    static final Set<String> LINES = Set.of("weights", "less-often", "villager-floors");

    private Defaults() {}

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
}
