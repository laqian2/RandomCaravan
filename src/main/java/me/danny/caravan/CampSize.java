package me.danny.caravan;

/** 營地的三種大小。人和擺設放哪裡由 Planner 看地形決定，座標以營地中心為原點，+z 是正面。 */
enum CampSize {
    LARGE(14, 12, 3, 5, 8, 10.5, 7.5, 6.6, 3, 1, 330),
    MEDIUM(11, 10, 2, 3, 6.6, 8.6, 7, 6, 2, 0.65, 170),
    SMALL(8, 7, 1, 2, 4.8, 6, 5.5, 4.6, 1, 0.45, 55);

    /** 從中心往兩邊、往前後最遠幾格。 */
    final int w, d;
    /** 幾個角落，和離營火多遠。 */
    final int least, most;
    final double near, far;
    /** 角落之間、角落和營火之間至少隔多遠（中心到中心）。 */
    final double apart, clear;
    /** 其他插件的商人最多來幾位。 */
    final int guests;
    /** 擺設的上限是大營的幾成。 */
    final double share;
    /** 至少要有幾格走得到的空地。 */
    final int room;

    CampSize(int w, int d, int least, int most, double near, double far, double apart, double clear, int guests, double share, int room) {
        this.w = w;
        this.d = d;
        this.least = least;
        this.most = most;
        this.near = near;
        this.far = far;
        this.apart = apart;
        this.clear = clear;
        this.guests = guests;
        this.share = share;
        this.room = room;
    }

    String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    /** 存檔裡沒寫或看不懂的都是以前的大營。 */
    static CampSize of(String id) {
        for (CampSize s : values()) if (s.id().equals(id)) return s;
        return LARGE;
    }
}
