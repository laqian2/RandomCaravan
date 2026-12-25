package me.danny.caravan;

/**
 * 營地的三種大小和裡面每樣東西的位置。座標以營地中心為原點，+z 是正面。
 * 大營要平坦露天；中營和小營能紮在樹下，樹幹可以留在營地裡，只要不擋到帳篷、營火和攤位。
 */
enum CampSize {
    LARGE(9, 7, true, new double[][]{{0, -5, 0}, {-5, -3, -42}, {5, -3, 42}},
            new double[][]{{-3.6, 2.4}, {3.6, 4.6}, {-1.2, 5.2}}, new double[]{3, 5}, 6, 4, 3,
            new int[][]{{-8, -6}, {0, -7}, {8, -6}, {8, 0}, {3, 6}, {-3, 6}, {-8, 6}, {-8, 0}},
            new int[][]{{-2, -7}, {2, -7}, {-7, -5}, {7, -5}, {0, -7}, {-4, -7}, {4, -7}, {-3, -6}, {3, -6}}),
    MEDIUM(6, 5, false, new double[][]{{-4, -3, -42}, {4, -3, 42}},
            new double[][]{{-3.6, 2.6}, {-1.2, 4.6}}, new double[]{2, 5}, 4, 3, 2,
            new int[][]{{-6, -1}, {-1, -5}, {1, -5}, {6, -1}, {6, 4}, {2, 5}, {-2, 5}, {-6, 1}},
            new int[][]{{0, -5}, {-1, -5}, {1, -5}, {0, -4}, {-1, -4}, {1, -4}, {-6, -5}, {6, -5}}),
    SMALL(4, 4, false, new double[][]{{0, -3, 0}},
            new double[][]{{-3, 3}}, new double[]{3, 4}, 4, 3, 1,
            new int[][]{{-4, -1}, {4, -1}, {4, 4}, {0, 4}, {-4, 4}},
            new int[][]{{2, -4}, {3, -4}, {2, -3}, {-2, -4}, {4, -3}, {-2, -2}, {2, -2}});

    /** 從中心往兩邊、往前後各佔幾格。 */
    final int w, d;
    final boolean wagon;
    /** x、z、朝向。 */
    final double[][] tents;
    /** 其他插件的商人站哪裡，有幾格就最多來幾位。 */
    final double[][] guests;
    final double[] captain;
    /** 弩手在後方左右各走多遠、隊長在前方左右各走多遠、隊長往前走幾排。 */
    final int back, front, rows;
    /** 護衛巡邏的點，和打架時商人躲的地方。 */
    final int[][] rounds, hide;

    CampSize(int w, int d, boolean wagon, double[][] tents, double[][] guests, double[] captain, int back, int front, int rows, int[][] rounds, int[][] hide) {
        this.w = w;
        this.d = d;
        this.wagon = wagon;
        this.tents = tents;
        this.guests = guests;
        this.captain = captain;
        this.back = back;
        this.front = front;
        this.rows = rows;
        this.rounds = rounds;
        this.hide = hide;
    }

    String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    /** 存檔裡沒寫或看不懂的都是以前的大營。 */
    static CampSize of(String id) {
        for (CampSize s : values()) if (s.id().equals(id)) return s;
        return LARGE;
    }

    /** 第 i 位商人，共 n 位：圍著營火站成半圈，正面留給客人。小營站在營火兩邊。 */
    double[] merchant(int i, int n) {
        if (this == SMALL) return new double[]{i % 2 == 0 ? -3 : 3, 0};
        double a = Math.toRadians(n == 1 ? 90 : 165 - 150.0 * i / (n - 1));
        return new double[]{Math.cos(a) * 3.4, 1 - Math.sin(a) * 2.4};
    }

    double[] buyer() { return this == LARGE ? new double[]{3.6, 2.4} : new double[]{3.6, 3}; }

    double[] llama(int i) {
        return switch (this) {
            case LARGE -> new double[]{-6 + i / 2 * 2, 3 + i % 2 * 2};
            case MEDIUM -> new double[]{-5.5, 4 - i * 2};
            case SMALL -> new double[]{-3.4, -3.2 + i * 1.6};
        };
    }

    double[] melee(int i) { return new double[]{(i % 2 == 0 ? -1 : 1) * (w - 1 + (this == SMALL ? 1 : 0)), 1 - i / 2 * 2}; }

    double[] archer(int i, int n) {
        return switch (this) {
            case LARGE -> new double[]{i * 5 - (n - 1) * 2.5, -6};
            case MEDIUM -> new double[]{i * 3 - (n - 1) * 1.5, -5};
            case SMALL -> new double[]{i % 2 == 0 ? 3 : -4, -3 + i / 2 * 2};
        };
    }

    /** 帳篷佔住的格子。 */
    boolean tent(int x, int z) {
        for (double[] t : tents) {
            if (t[2] == 0 ? Math.abs(x - t[0]) <= 1 && Math.abs(z - t[1]) <= 1 : Math.hypot(x - t[0], z - t[1]) < 2) return true;
        }
        return false;
    }

    /** 營火和圓木座椅。 */
    static boolean fire(int x, int z) { return Math.abs(x) <= 1 && z >= 0 && z <= 3 || Math.abs(x) == 2 && z >= 0 && z <= 2; }

    /** 一定要空出來的格子：帳篷、營火、商人和他前面那格。其他地方有樹沒關係。 */
    boolean needs(int x, int z) {
        if (tent(x, z) || fire(x, z)) return true;
        int most = this == SMALL ? 2 : 3;
        for (int i = 0; i < most; i++) {
            double[] m = merchant(i, most);
            if (Math.round(m[0]) == x && (Math.round(m[1]) == z || Math.round(m[1]) + 1 == z)) return true;
        }
        return false;
    }
}
