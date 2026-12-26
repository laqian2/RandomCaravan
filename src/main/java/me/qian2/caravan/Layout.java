package me.qian2.caravan;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 一座營地的擺法。大小、指定的樣式和種子存進檔案；其他是 Planner 看過地形後填的，同一個種子在同一塊地上會擺得一樣。 */
final class Layout {
    /** 可以指定的樣式。沒指定就混著擺。 */
    enum Style {
        /** 帳篷。 */ TENTS(Kind.TENT),
        /** 篷車。 */ WAGONS(Kind.WAGON),
        /** 斜棚和睡袋。 */ LEANTO(Kind.LEANTO),
        /** 手推車。 */ CART(Kind.CART);

        final Kind kind;

        Style(Kind kind) { this.kind = kind; }

        String id() { return name().toLowerCase(Locale.ROOT); }

        static Style of(String id) {
            for (Style s : values()) if (s.id().equals(id)) return s;
            return null;
        }
    }

    /** 積木：左右半寬、前後半深、大約幾塊方塊展示。 */
    enum Kind {
        TENT(1.9, 1.9, 22), WAGON(2.2, 1.6, 40), LEANTO(1.9, 1.7, 16), CART(1.7, 1.7, 22),
        BEDROLLS(1.5, 1.3, 7), CRATES(1.4, 1.1, 8), BAGS(0.7, 0.7, 6), POT(0.9, 0.9, 8), LINE(1.9, 0.5, 6),
        WOODPILE(1.6, 0.8, 9), WHEEL(1.2, 0.8, 8), TABLE(1.4, 0.9, 7), TROUGH(1.5, 0.6, 7);

        final double w, d;
        final int cost;

        Kind(double w, double d, int cost) {
            this.w = w;
            this.d = d;
            this.cost = cost;
        }

        String id() { return name().toLowerCase(Locale.ROOT); }

        /** 要整塊平地才放得下的。 */
        boolean big() { return this == TENT || this == WAGON || this == LEANTO || this == CART; }

        /** 商人會去翻的。 */
        boolean cargo() { return this == WAGON || this == CART || this == CRATES; }
    }

    /** 一件擺設：位置和朝向。 */
    record Prop(Kind kind, double x, double z, double yaw) {
        /** 這格被它佔住。先轉成以擺設自己為準的座標，lz 是它的正面。 */
        boolean covers(int cx, int cz) {
            double dx = cx - x, dz = cz - z, t = Math.toRadians(yaw);
            double lx = dx * Math.cos(t) + dz * Math.sin(t), lz = -dx * Math.sin(t) + dz * Math.cos(t);
            return Math.abs(lx) <= kind.w + 0.25 && Math.abs(lz) <= kind.d + 0.25;
        }
    }

    final CampSize size;
    /** null 是混搭。 */
    final Style style;
    final long seed;

    // ==================== Planner 填的 ====================

    boolean planned;
    final List<Prop> props = new ArrayList<>();
    /** 商人站的地方，每個角落先放一位，再放第二位。 */
    final List<double[]> stands = new ArrayList<>();
    final List<double[]> posts = new ArrayList<>(), llamas = new ArrayList<>();
    /** 護衛巡邏的點，和打架時商人躲的地方。 */
    final List<int[]> rounds = new ArrayList<>(), hide = new ArrayList<>();
    /** 角落的中心，測試和避開別支商團用。 */
    final List<double[]> nooks = new ArrayList<>();
    double[] buyer, captain = {3, 5}, leader = {2.4, -1.4};

    Layout(CampSize size, Style style, long seed) {
        this.size = size;
        this.style = style;
        this.seed = seed;
    }

    static Layout of(CampSize size) { return new Layout(size, null, 0); }

    // 沒地方站的人圍在營火邊
    private static double[] around(int i) {
        double a = Math.toRadians(200 + i * 47);
        return new double[]{Math.cos(a) * 3.6, 1 + Math.sin(a) * 3.2};
    }

    /** 第 i 位商人，共 n 位。中間那位是商隊長，待在營火邊。 */
    double[] merchant(int i, int n) {
        if (i == n / 2) return leader;
        int k = i < n / 2 ? i : i - 1;
        return k < stands.size() ? stands.get(k) : around(k);
    }

    double[] buyer(int n) { return buyer != null ? buyer : guest(0, n); }

    /** 第 i 位客座商人，接在 n 位商人後面。 */
    double[] guest(int i, int n) {
        int k = n - 1 + i;
        return k < stands.size() ? stands.get(k) : around(k);
    }

    /** 第 i 隻羊駝綁在哪根樁，兩隻共用一根。 */
    double[] post(int i) { return posts.isEmpty() ? new double[]{-4, 3} : posts.get(i / 2 % posts.size()); }

    double[] llama(int i) { return llamas.isEmpty() ? new double[]{-4 + i % 2 * 1.6, 4.4} : llamas.get(i % llamas.size()); }

    /** 護衛平均散在外圍，弩手補在中間。 */
    double[] guard(int i, int n) {
        if (rounds.isEmpty()) return around(i + 3);
        int[] r = rounds.get((int) ((long) i * rounds.size() / Math.max(1, n)) % rounds.size());
        return new double[]{r[0], r[1]};
    }

    /** 商人會去翻的貨，沒有就是 null。 */
    static Prop cargo(List<Prop> props) {
        for (Prop p : props) if (p.kind.cargo()) return p;
        return null;
    }

    /** 營火和圓木座椅。 */
    static boolean fire(int x, int z) { return Math.abs(x) <= 1 && z >= 0 && z <= 3 || Math.abs(x) == 2 && z >= 0 && z <= 2; }
}
