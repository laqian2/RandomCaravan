package me.danny.caravan;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 一座營地的擺法：大小、樣式，還有左右要不要對調。所有位置都從這裡拿，對調只在這裡處理。 */
record Layout(CampSize size, Style style, boolean flip) {
    enum Style {
        /** 帳篷圈。 */ TENTS,
        /** 篷車圈。 */ WAGONS,
        /** 斜棚和睡袋。 */ LEANTO,
        /** 手推車。 */ CART;

        String id() { return name().toLowerCase(Locale.ROOT); }

        static Style of(String id) {
            for (Style s : values()) if (s.id().equals(id)) return s;
            return null;
        }
    }

    enum Kind { TENT, WAGON, LEANTO, CART }

    /** 一件擺設：位置和朝向。 */
    record Prop(Kind kind, double x, double z, double yaw) {
        /** 這格被它佔住。先轉成以擺設自己為準的座標，lz 是它的正面。 */
        boolean covers(int cx, int cz) {
            double dx = cx - x, dz = cz - z, t = Math.toRadians(yaw);
            double lx = dx * Math.cos(t) + dz * Math.sin(t), lz = -dx * Math.sin(t) + dz * Math.cos(t);
            return switch (kind) {
                case TENT -> yaw == 0 ? Math.abs(dx) <= 1 && Math.abs(dz) <= 1 : Math.hypot(dx, dz) < 2;
                case WAGON -> Math.hypot(dx, dz) < 2.2;
                case LEANTO -> Math.abs(lx) < 1.9 && lz > -1.7 && lz < 1.5;
                // 後面還鋪著一個睡袋
                case CART -> Math.abs(lx) < 1.6 && lz > -1.6 && lz < 1.1;
            };
        }
    }

    static Layout of(CampSize size) { return new Layout(size, Style.TENTS, false); }

    /** 這個大小有哪些樣式。 */
    static List<Style> styles(CampSize size) {
        return switch (size) {
            case LARGE -> List.of(Style.TENTS, Style.WAGONS, Style.LEANTO);
            case MEDIUM -> List.of(Style.TENTS, Style.WAGONS, Style.LEANTO);
            case SMALL -> List.of(Style.TENTS, Style.LEANTO, Style.CART);
        };
    }

    private double[] turn(double[] at) {
        if (!flip) return at;
        double[] out = at.clone();
        out[0] = -out[0];
        return out;
    }

    int[] turn(int[] at) { return flip ? new int[]{-at[0], at[1]} : at; }

    double[] merchant(int i, int n) { return turn(size.merchant(i, n)); }
    double[] buyer() { return turn(size.buyer()); }
    double[] guest(int i) { return turn(size.guests[i]); }
    double[] captain() { return turn(size.captain); }
    /** 第 i 隻羊駝綁在哪根樁，兩隻共用一根。 */
    double[] post(int i) {
        return turn(switch (size) {
            case LARGE -> new double[]{-6 + i / 2 * 2, 4};
            case MEDIUM -> new double[]{-5, 3};
            case SMALL -> new double[]{-3, -3};
        });
    }

    double[] llama(int i) { return turn(size.llama(i)); }
    double[] melee(int i) { return turn(size.melee(i)); }
    double[] archer(int i, int n) { return turn(size.archer(i, n)); }

    /** 全部的擺設。 */
    List<Prop> props() {
        List<Prop> out = new ArrayList<>();
        switch (style) {
            case TENTS -> {
                for (double[] t : size.tents) out.add(prop(Kind.TENT, t[0], t[1], t[2]));
                if (size.wagon) out.add(prop(Kind.WAGON, 6, 4, 105));
            }
            case WAGONS -> {
                if (size == CampSize.LARGE) {
                    out.add(prop(Kind.WAGON, 0, -5, 0));
                    out.add(prop(Kind.WAGON, -6, -3, -50));
                    out.add(prop(Kind.WAGON, 6, 4, 105));
                    out.add(prop(Kind.LEANTO, 5.6, -3.4, 42));
                } else {
                    out.add(prop(Kind.WAGON, -4, -3, -40));
                    out.add(prop(Kind.LEANTO, 4, -3, 40));
                }
            }
            case LEANTO -> {
                switch (size) {
                    case LARGE -> {
                        out.add(prop(Kind.LEANTO, 0, -5, 0));
                        out.add(prop(Kind.LEANTO, -5, -3, -42));
                        out.add(prop(Kind.CART, 5, -3, 35));
                        out.add(prop(Kind.WAGON, 6, 4, 105));
                    }
                    case MEDIUM -> {
                        out.add(prop(Kind.LEANTO, -4, -3, -40));
                        out.add(prop(Kind.CART, 4, -3, 35));
                    }
                    case SMALL -> out.add(prop(Kind.LEANTO, 0, -3, 0));
                }
            }
            case CART -> out.add(prop(Kind.CART, 0, -3, 0));
        }
        return out;
    }

    private Prop prop(Kind k, double x, double z, double yaw) { return flip ? new Prop(k, -x, z, -yaw) : new Prop(k, x, z, yaw); }

    /** 商人會去翻的貨車或推車，沒有就是 null。 */
    static Prop cargo(List<Prop> props) {
        Prop best = null;
        for (Prop p : props) if (p.kind == Kind.WAGON || p.kind == Kind.CART && best == null) best = p;
        return best;
    }

    /** 營火和圓木座椅。 */
    static boolean fire(int x, int z) { return Math.abs(x) <= 1 && z >= 0 && z <= 3 || Math.abs(x) == 2 && z >= 0 && z <= 2; }

    /** 一定要空出來的格子：擺設、營火、商人和他前面那格。其他地方有樹、路燈沒關係。 */
    boolean[][] needs(int n) {
        boolean[][] out = new boolean[2 * size.w + 1][2 * size.d + 1];
        List<Prop> props = props();
        for (int x = -size.w; x <= size.w; x++) for (int z = -size.d; z <= size.d; z++) {
            boolean must = fire(x, z);
            for (Prop p : props) must |= p.covers(x, z);
            out[x + size.w][z + size.d] = must;
        }
        for (int i = 0; i < n; i++) {
            double[] m = merchant(i, n);
            int x = (int) Math.round(m[0]) + size.w, z = (int) Math.round(m[1]) + size.d;
            out[x][z] = true;
            if (z + 1 < out[x].length) out[x][z + 1] = true;
        }
        return out;
    }
}
