package me.danny.caravan;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 一座營地的擺法：大小、樣式，還有左右要不要對調。所有位置都從這裡拿，對調只在這裡處理。 */
record Layout(CampSize size, Style style, boolean flip) {
    enum Style {
        /** 帳篷圈。 */ TENTS,
        /** 市集：每位商人有自己的攤棚。 */ MARKET,
        /** 篷車圈。 */ WAGONS,
        /** 斜棚和睡袋。 */ LEANTO,
        /** 手推車。 */ CART;

        String id() { return name().toLowerCase(Locale.ROOT); }

        static Style of(String id) {
            for (Style s : values()) if (s.id().equals(id)) return s;
            return null;
        }
    }

    enum Kind { TENT, WAGON, STALL, LEANTO, CART }

    /** 一件擺設：位置和朝向。 */
    record Prop(Kind kind, double x, double z, double yaw) {
        /** 這格被它佔住。先轉成以擺設自己為準的座標，lz 是它的正面。 */
        boolean covers(int cx, int cz) {
            double dx = cx - x, dz = cz - z, t = Math.toRadians(yaw);
            double lx = dx * Math.cos(t) + dz * Math.sin(t), lz = -dx * Math.sin(t) + dz * Math.cos(t);
            return switch (kind) {
                case TENT -> yaw == 0 ? Math.abs(dx) <= 1 && Math.abs(dz) <= 1 : Math.hypot(dx, dz) < 2;
                case WAGON -> Math.hypot(dx, dz) < 2.2;
                // 攤棚底下站商人，只有櫃台擋路
                case STALL -> lz > 0.5 && lz < 1.5 && Math.abs(lx) < 1.3;
                case LEANTO -> Math.abs(lx) < 1.9 && Math.abs(lz) < 1.5;
                case CART -> Math.abs(lx) < 1.6 && Math.abs(lz) < 1.1;
            };
        }
    }

    static Layout of(CampSize size) { return new Layout(size, Style.TENTS, false); }

    /** 這個大小有哪些樣式。 */
    static List<Style> styles(CampSize size) {
        return switch (size) {
            case LARGE -> List.of(Style.TENTS, Style.MARKET, Style.WAGONS);
            case MEDIUM -> List.of(Style.TENTS, Style.MARKET, Style.LEANTO);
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

    /** 第 i 位商人，共 n 位。市集的攤位排得比較開，而且要站在格子正中間，棚子才對得準。 */
    double[] merchant(int i, int n) {
        if (style != Style.MARKET) return turn(size.merchant(i, n));
        int[][] at = size == CampSize.LARGE ? switch (n) {
            case 1 -> new int[][]{{0, -3}};
            case 2 -> new int[][]{{-3, -3}, {3, -3}};
            case 3 -> new int[][]{{-5, -1}, {0, -4}, {5, -1}};
            case 4 -> new int[][]{{-6, 0}, {-2, -4}, {2, -4}, {6, 0}};
            default -> new int[][]{{-6, 1}, {-4, -3}, {0, -5}, {4, -3}, {6, 1}};
        } : switch (n) {
            case 1 -> new int[][]{{0, -3}};
            case 2 -> new int[][]{{-3, -2}, {3, -2}};
            default -> new int[][]{{-4, -1}, {0, -3}, {4, -1}};
        };
        int[] a = at[Math.min(i, at.length - 1)];
        return turn(new double[]{a[0], a[1]});
    }

    double[] buyer() { return turn(size.buyer()); }
    double[] guest(int i) { return turn(size.guests[i]); }
    double[] captain() { return turn(size.captain); }
    double[] llama(int i) { return turn(size.llama(i)); }
    double[] melee(int i) { return turn(size.melee(i)); }
    double[] archer(int i, int n) { return turn(size.archer(i, n)); }

    /** 全部的擺設，n 是商人幾位。 */
    List<Prop> props(int n) {
        List<Prop> out = new ArrayList<>();
        switch (style) {
            case TENTS -> {
                for (double[] t : size.tents) out.add(prop(Kind.TENT, t[0], t[1], t[2]));
                if (size.wagon) out.add(prop(Kind.WAGON, 6, 4, 105));
            }
            case MARKET -> {
                for (int i = 0; i < n; i++) {
                    double[] m = merchant(i, n);
                    // 櫃台朝營火前面的客人
                    out.add(new Prop(Kind.STALL, m[0], m[1], Math.toDegrees(Math.atan2(m[0], 4 - m[1]))));
                }
                if (size == CampSize.LARGE) {
                    out.add(prop(Kind.TENT, -6, -4, -42));
                    out.add(prop(Kind.CART, 6, -4, 40));
                }
            }
            case WAGONS -> {
                out.add(prop(Kind.WAGON, 0, -5, 0));
                out.add(prop(Kind.WAGON, -6, -3, -50));
                out.add(prop(Kind.WAGON, 6, 4, 105));
                out.add(prop(Kind.LEANTO, 5.6, -3.4, 42));
            }
            case LEANTO -> {
                if (size == CampSize.SMALL) out.add(prop(Kind.LEANTO, 0, -3, 0));
                else {
                    out.add(prop(Kind.LEANTO, -4, -3, -40));
                    out.add(prop(Kind.CART, 4, -3, 35));
                }
            }
            case CART -> out.add(prop(Kind.CART, 0, -3, 0));
        }
        return out;
    }

    private Prop prop(Kind k, double x, double z, double yaw) { return flip ? new Prop(k, -x, z, -yaw) : new Prop(k, x, z, yaw); }

    /** 商人會去翻的貨車或推車，沒有就是 null。 */
    Prop cargo() {
        Prop best = null;
        for (Prop p : props(3)) if (p.kind == Kind.WAGON || p.kind == Kind.CART && best == null) best = p;
        return best;
    }

    /** 營火和圓木座椅。 */
    static boolean fire(int x, int z) { return Math.abs(x) <= 1 && z >= 0 && z <= 3 || Math.abs(x) == 2 && z >= 0 && z <= 2; }

    /** 一定要空出來的格子：擺設、營火、商人和他前面那格。其他地方有樹、路燈沒關係。 */
    boolean[][] needs(int n) {
        boolean[][] out = new boolean[2 * size.w + 1][2 * size.d + 1];
        List<Prop> props = props(n);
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
