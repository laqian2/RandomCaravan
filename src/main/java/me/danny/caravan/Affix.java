package me.danny.caravan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** 詞條定義與擲骰。全部對應原版機制，插件移除後仍然有效。 */
public enum Affix {
    // ---- 屬性詞條（原版 attribute modifier）----
    DAMAGE("猛擊", "碎岳", "attack_damage", false, 0.5, 2.5, 1, "攻擊傷害 +%s", "YSAMN"),
    HASTE("疾刃", "逐風", "attack_speed", false, 0.05, 0.25, 2, "攻擊速度 +%s", "YSAMN"),
    REACH("長鋒", "貫虹", "entity_interaction_range", false, 0.2, 0.6, 1, "攻擊距離 +%s 格", "YSAMNO"),
    KNOCK("震退", "崩山", "attack_knockback", false, 0.2, 0.8, 1, "擊退 +%s", "YSAMN"),
    SWIFT("輕靈", "流雲", "movement_speed", true, 2, 6, 0, "移動速度 +%s%%", "YSAMNRXPVLBTDO"),
    LUCK("天運", "福星", "luck", false, 0.5, 1, 1, "幸運 +%s", "YSAMNRXPVHTO"),
    HEALTH("厚命", "長生", "max_health", false, 1, 3, 0, "最大生命 +%s", "RXHCLBTDO"),
    ARMOR("堅甲", "玄鐵", "armor", false, 0.5, 1.5, 1, "護甲 +%s", "HCLBTD"),
    TOUGH("鋼骨", "不壞", "armor_toughness", false, 0.5, 1.5, 1, "盔甲韌性 +%s", "HCLBTD"),
    STEADY("磐石", "鎮嶽", "knockback_resistance", false, 0.03, 0.08, 2, "擊退抗性 +%s", "HCLBTDO"),
    FIREPROOF("避火", "寒泉", "burning_time", true, -30, -10, 0, "燃燒時間 %s%%", "HCLBTDO"),
    OXYGEN("深息", "滄海", "oxygen_bonus", false, 1, 2, 0, "水下氧氣 +%s", "HO"),
    SNEAK("潛影", "無聲", "sneaking_speed", false, 0.05, 0.2, 2, "潛行速度 +%s", "LO"),
    FEATHER("輕羽", "落櫻", "safe_fall_distance", false, 1, 4, 0, "安全落下 +%s 格", "BTO"),
    LEAP("騰躍", "踏月", "jump_strength", false, 0.02, 0.06, 2, "跳躍力 +%s", "BO"),
    STRIDE("跨步", "登雲", "step_height", false, 0.4, 0.5, 1, "跨越高度 +%s 格", "BO"),
    DIG("破岩", "裂地", "mining_efficiency", false, 3, 9, 0, "挖掘效率 +%s", "PV"),
    BREAK("迅掘", "開山", "block_break_speed", true, 4, 12, 0, "挖掘速度 +%s%%", "PV"),
    ARM("探臂", "摘星", "block_interaction_range", false, 0.3, 1, 1, "建築與挖掘距離 +%s 格", "PVO"),
    BUILDER("巧匠", "天工", "block_interaction_range", false, 1, 2.5, 1, "建築與挖掘距離 +%s 格", "H"),
    FARHAND("遙擊", "千里", "entity_interaction_range", false, 0.3, 0.8, 1, "攻擊與互動距離 +%s 格", "H"),
    // ---- 怪詞條（也是原版屬性）----
    GLOVE("巧手", "百工", "block_break_speed", true, 4, 12, 0, "挖掘速度 +%s%%", "CO"),
    TINY("迷你", "芥子", "scale", true, -30, -10, 0, "體型 %s%%", "HL"),
    TITAN("巨化", "法相", "scale", true, 10, 25, 0, "體型 +%s%%", "C"),
    MOON("月步", "嫦娥", "gravity", true, -30, -10, 0, "重力 %s%%", "CBO"),
    CUSHION("貓足", "九命", "fall_damage_multiplier", true, -60, -20, 0, "摔落傷害 %s%%", "LBTO"),
    BOUNCE("彈簧", "蹦極", "bounciness", false, 0.2, 0.6, 2, "落地反彈 +%s", "B"),
    GLIDE("御風", "列子", "air_drag_modifier", true, -40, -15, 0, "空氣阻力 %s%%", "L"),
    GHOST("匿蹤", "無相", "waypoint_transmit_range", true, -100, -100, 0, "不會出現在別人的定位條上", "H"),
    NAMELESS("無名", "忘川", "name_tag_distance", true, -90, -50, 0, "名牌可見距離 %s%%", "H"),
    SWIM("游魚", "鯤鵬", "water_movement_efficiency", false, 0.1, 0.4, 2, "水中移動效率 +%s", "LBO"),
    TRAIL("踏荒", "無疆", "movement_efficiency", false, 0.2, 0.6, 1, "難行地形移動效率 +%s", "B"),
    DIVER("海匠", "龍宮", "submerged_mining_speed", false, 0.2, 0.7, 1, "水下挖掘速度 +%s", "HO"),
    BLAST("鎮爆", "不動", "explosion_knockback_resistance", false, 0.2, 0.6, 1, "爆炸擊退抗性 +%s", "CD"),
    SWEEP("橫掃", "千軍", "sweeping_damage_ratio", false, 0.1, 0.25, 2, "橫掃傷害比例 +%s", "S"),
    CAMERA("天眼", "俯瞰", "camera_distance", false, 4, 16, 0, "第三人稱鏡頭拉遠 +%s 格", "H"),
    // ---- 附魔詞條（原版附魔，突破等級上限或裝在原本不能裝的裝備上）----
    SHARP("斬鐵", "弒星", "@sharpness", false, 6, 6, 0, "鋒利突破至 %s 級", "YSA"),
    LOOT("劫掠", "貪狼", "@looting", false, 4, 4, 0, "搶奪突破至 %s 級", "YSAMN"),
    FLAME("焚身", "焚天", "@fire_aspect", false, 3, 3, 0, "燃燒之刃突破至 %s 級", "YSAMN"),
    BREACH("破甲", "斷罪", "@breach", false, 1, 2, 0, "跨界附魔：破甲 %s 級", "YSAN"),
    GUST("乘風", "扶搖", "@wind_burst", false, 1, 1, 0, "跨界附魔：風爆 %s 級", "S"),
    CRUSH("墜星", "隕星", "@density", false, 6, 6, 0, "緻密突破至 %s 級", "M"),
    STORM("狂嵐", "天罡", "@wind_burst", false, 4, 4, 0, "風爆突破至 %s 級", "M"),
    SPEARFISH("獵海", "鎮海", "@impaling", false, 6, 6, 0, "魚叉突破至 %s 級", "N"),
    CHARGE("突刺", "破陣", "@lunge", false, 4, 4, 0, "突刺突破至 %s 級", "Y"),
    POWER("穿雲", "落日", "@power", false, 6, 6, 0, "強力突破至 %s 級", "R"),
    PUNCH("衝擊", "驚濤", "@punch", false, 3, 3, 0, "衝擊突破至 %s 級", "R"),
    ENDLESS("無盡", "無涯", "@infinity", false, 1, 1, 0, "無限與修補並存", "R"),
    QUICK("連弩", "瞬雷", "@quick_charge", false, 4, 4, 0, "快速上弦突破至 %s 級", "X"),
    PIERCE("貫穿", "洞虛", "@piercing", false, 5, 5, 0, "貫穿突破至 %s 級", "X"),
    MULTI("三星", "散華", "@multishot", false, 1, 1, 0, "多重射擊與貫穿並存", "X"),
    EFFICIENT("神工", "愚公", "@efficiency", false, 6, 6, 0, "效率突破至 %s 級", "PV"),
    FORTUNE("聚寶", "地脈", "@fortune", false, 4, 4, 0, "幸運附魔突破至 %s 級", "PV"),
    GUARD("金湯", "天守", "@protection", false, 5, 5, 0, "保護突破至 %s 級", "HCLB"),
    THORNS("荊棘", "逆鱗", "@thorns", false, 4, 4, 0, "尖刺突破至 %s 級", "HCLB"),
    FALL("無重", "墜羽", "@feather_falling", false, 5, 5, 0, "輕盈突破至 %s 級", "B"),
    SOUL("魂行", "黃泉", "@soul_speed", false, 4, 4, 0, "靈魂疾走突破至 %s 級", "B"),
    SHADOW("影步", "夜行", "@swift_sneak", false, 4, 4, 0, "迅捷潛行突破至 %s 級", "L"),
    BREATH("龍息", "歸墟", "@respiration", false, 4, 4, 0, "水中呼吸突破至 %s 級", "H"),
    LASTING("恆久", "永劫", "@unbreaking", false, 4, 4, 0, "耐久突破至 %s 級", "YSAMNRXPVHCLBD"),
    // ---- 負面詞條（CLUMSY 之後全部算負面）----
    CLUMSY("手殘", "", "attack_damage", false, -3, -0.5, 1, "攻擊傷害 %s", "YSAMN"),
    LAZY("懶散", "", "attack_speed", false, -0.3, -0.05, 2, "攻擊速度 %s", "YSAMN"),
    SHORT("手短", "", "block_interaction_range", false, -1.5, -0.5, 1, "建築與挖掘距離 %s 格", "HPVO"),
    TREX("暴龍手", "", "entity_interaction_range", false, -0.8, -0.3, 1, "攻擊距離 %s 格", "HYSAMN"),
    SLOW("腳麻", "", "movement_speed", true, -8, -2, 0, "移動速度 %s%%", "YSAMNRXPVCLBTDO"),
    FRAIL("體虛", "", "max_health", false, -4, -1, 0, "最大生命 %s", "HCLBTDO"),
    UNLUCKY("衰神", "", "luck", false, -2, -0.5, 1, "幸運 %s", "YSAMNRXPVHCLBTDO"),
    KITE("紙片人", "", "knockback_resistance", false, -0.6, -0.2, 1, "擊退抗性 %s（會被打飛）", "HCLBTDO"),
    FAT("發福", "", "scale", true, 5, 20, 0, "體型 +%s%%", "LBO"),
    HEAVY("沉重", "", "gravity", true, 4, 10, 0, "重力 +%s%%", "CBDO"),
    GLASS("玻璃腿", "", "fall_damage_multiplier", true, 20, 100, 0, "摔落傷害 +%s%%", "LBTO"),
    TINDER("易燃", "", "burning_time", true, 30, 100, 0, "燃燒時間 +%s%%", "HCLBTO"),
    WEAKLEG("腿軟", "", "jump_strength", false, -0.02, -0.01, 2, "跳躍力 %s", "B"),
    SLIPPERY("溜冰", "", "friction_modifier", true, -70, -30, 0, "地面摩擦力 %s%%（煞不住車）", "B"),
    CRAMP("抽筋", "", "sneaking_speed", false, -0.2, -0.1, 2, "潛行速度 %s", "L"),
    NOTICED("顯眼包", "", "name_tag_distance", true, 100, 300, 0, "名牌可見距離 +%s%%", "HO"),
    STUCK("黏人", "", "@binding_curse", false, 1, 1, 0, "綁定詛咒：穿上就脫不掉", "HCLB"),
    FICKLE("負心", "", "@vanishing_curse", false, 1, 1, 0, "消失詛咒：死了它就走", "YSAMNRXPVHCLBTDO");

    /** S劍 A斧 M重錘 N三叉戟 R弓 X弩 P鎬 V鏟 H頭 C胸 L腿 B靴；attribute 以 @ 開頭代表附魔 */
    public final String title, epithet, attribute, text, gear;
    public final boolean percent;
    /** 預設範圍；可由 config.yml 的 affix.values 覆蓋。 */
    public double min, max;
    private final double min0, max0;
    public boolean enabled = true;
    public final int digits;

    Affix(String title, String epithet, String attribute, boolean percent, double min, double max, int digits, String text, String gear) {
        this.title = title; this.epithet = epithet; this.attribute = attribute; this.percent = percent;
        this.min = min; this.max = max; this.digits = digits; this.text = text; this.gear = gear;
        this.min0 = min; this.max0 = max;
    }

    /** range 為 null 時還原預設。 */
    public void configure(boolean enabled, double[] range) {
        this.enabled = enabled;
        min = range == null ? min0 : range[0];
        max = range == null ? max0 : range[1];
    }

    public boolean flaw() { return ordinal() >= CLUMSY.ordinal(); }

    public boolean enchant() { return attribute.startsWith("@"); }

    /** FIREPROOF 這類負值越小越好。 */
    public double value(double quality) {
        double v = max <= 0 ? max + (min - max) * quality : min + (max - min) * quality;
        double p = Math.pow(10, digits);
        return Math.round(v * p) / p;
    }

    public String fmt(double v) {
        return digits == 0 ? String.valueOf(Math.round(v)) : String.format(java.util.Locale.ROOT, "%." + digits + "f", v);
    }

    public record Roll(Affix affix, double quality) {
        public double value() { return affix.value(quality); }
        public String text() { return String.format(java.util.Locale.ROOT, affix.text, affix.fmt(value())); }
    }

    public enum Tier {
        JUNK("廢品", "#8E8E8A", 1, 1, 0.50, 1.00, 12),
        FINE("精良", "#A3B899", 2, 1, 0.00, 0.45, 90),
        RARE("稀有", "#93AEC4", 3, 1, 0.15, 0.65, 160),
        EPIC("史詩", "#AE9CC2", 4, 2, 0.30, 0.80, 320),
        LEGENDARY("傳說", "#CFB68A", 5, 2, 0.50, 0.95, 600),
        MYTHIC("神話", "#CB9494", 6, 3, 0.75, 1.00, 900);

        public final String label;
        public String color;
        /** 預設值；實際數值由 config.yml 的 affix.tiers 覆蓋。 */
        public int count, specials, price;
        public double lo, hi;

        Tier(String label, String color, int count, int specials, double lo, double hi, int price) {
            this.label = label; this.color = color; this.count = count; this.specials = specials;
            this.lo = lo; this.hi = hi; this.price = price;
        }
    }

    public static List<Roll> roll(Tier tier, char gear, Random rng) {
        List<Affix> attr = new ArrayList<>(), spec = new ArrayList<>();
        for (Affix a : values()) if (a.enabled && !a.flaw() && a.gear.indexOf(gear) >= 0) (a.enchant() ? spec : attr).add(a);
        Collections.shuffle(attr, rng);
        Collections.shuffle(spec, rng);
        List<Affix> chosen = new ArrayList<>(spec.subList(0, Math.min(tier.specials, spec.size())));
        for (Affix a : attr) if (chosen.size() < tier.count) chosen.add(a);
        for (Affix a : spec) if (chosen.size() < tier.count && !chosen.contains(a)) chosen.add(a);
        chosen.sort((x, y) -> Boolean.compare(x.enchant(), y.enchant()));
        List<Roll> out = new ArrayList<>();
        for (Affix a : chosen) out.add(new Roll(a, tier.lo + rng.nextDouble() * (tier.hi - tier.lo)));
        return out;
    }

    /** 負面詞條，不會和已有詞條改到同一個屬性。 */
    public static List<Roll> flaws(int count, char gear, List<Roll> taken, Random rng) {
        List<Affix> pool = new ArrayList<>();
        for (Affix a : values()) {
            if (a.enabled && a.flaw() && a.gear.indexOf(gear) >= 0
                    && taken.stream().noneMatch(r -> r.affix().attribute.equals(a.attribute))) pool.add(a);
        }
        Collections.shuffle(pool, rng);
        List<Roll> out = new ArrayList<>();
        for (Affix a : pool.subList(0, Math.min(count, pool.size()))) out.add(new Roll(a, rng.nextDouble()));
        return out;
    }

    public static double quality(List<Roll> rolls) {
        return rolls.stream().mapToDouble(Roll::quality).average().orElse(0);
    }
}
