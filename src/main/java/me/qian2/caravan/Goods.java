package me.qian2.caravan;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** 設定檔裡的物品清單：一行一種，* 是任何字。以前的正則寫法也照樣能用。 */
final class Goods {
    private static final Pattern PLAIN = Pattern.compile("[A-Za-z0-9_*:]+");
    private static final Material[] ALL = Material.values();

    private Goods() {}

    /** value 是清單或一行字。合成一條比對用的規則，不存在的東西記進 unknown。一樣都不認得就丟錯。 */
    static String rule(Object value, List<String> unknown) {
        List<String> lines = new ArrayList<>(), out = new ArrayList<>();
        if (value instanceof List<?> l) l.forEach(x -> lines.add(String.valueOf(x)));
        else if (value != null) lines.add(String.valueOf(value));
        int known = 0;
        for (String l : lines) {
            String s = l.trim();
            if (s.isEmpty()) continue;
            if (s.equals("*") || s.equals(".*")) return ".*";
            String r = PLAIN.matcher(s).matches() ? s.replaceFirst("^minecraft:", "").toUpperCase(Locale.ROOT).replace("*", ".*") : s;
            if (exists(r, s)) known++;
            else unknown.add(s);
            out.add(r);
        }
        if (out.isEmpty()) throw new IllegalArgumentException("goods 是空的｜goods is empty");
        if (known == 0) throw new IllegalArgumentException("goods 裡沒有認得的物品｜no known item in goods");
        return String.join("|", out);
    }

    private static boolean exists(String rule, String written) {
        // 沒有星號的直接查，不用每種都比
        if (PLAIN.matcher(written).matches() && !written.contains("*")) return Material.matchMaterial(rule) != null;
        Pattern p;
        try {
            p = Pattern.compile(rule);
        } catch (PatternSyntaxException e) {
            throw new IllegalArgumentException("goods 的「" + written + "」寫錯了｜not valid in goods: " + written);
        }
        for (Material m : ALL) if (p.matcher(m.name()).matches()) return true;
        return false;
    }

    /** 兩種寫法挑出來的東西一樣，就當作沒改過。 */
    static boolean same(Object a, Object b) {
        try {
            Pattern x = Pattern.compile(rule(a, new ArrayList<>())), y = Pattern.compile(rule(b, new ArrayList<>()));
            for (Material m : ALL) if (x.matcher(m.name()).matches() != y.matcher(m.name()).matches()) return false;
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
