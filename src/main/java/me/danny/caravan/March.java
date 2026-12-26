package me.danny.caravan;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.WanderingTrader;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 趕路的隊伍：排成一列沿著同一條路走，護衛走在兩側，羊駝被牽著、拉一台推車。
 * 所有人都在「路上第幾格」這條線上，所以不會走散，也不會撞牆。路是邊走邊找的。
 */
final class March {
    private static final class Member {
        final Mob mob;
        final double gap, want;
        double side, y;
        float yaw;
        int cx = Integer.MIN_VALUE, cz;
        boolean room = true;
        /** 追怪物離隊了，正在走回來；fuse 是最多再走幾刻。 */
        boolean away;
        int fuse;
        /** 正在搭的船。 */
        List<Entity> boat;

        Member(Mob mob, double gap, double want) {
            this.mob = mob;
            this.gap = gap;
            this.want = want;
        }
    }

    private final CaravanPlugin plugin;
    private final World world;
    final double goalX, goalZ;
    /** 走過和要走的點 x、y、z，和從頭算起的距離。 */
    private final List<double[]> points = new ArrayList<>();
    private final List<Double> marks = new ArrayList<>();
    private final List<Member> members = new ArrayList<>();
    private final Random rng = new Random();
    private Caravan caravan;
    private Camp cart, camp;
    private List<Entity> raft;
    private int sailing;
    private Member leader;
    private Route route;
    private double head, length, cartGap, rolled;
    private int age, halt, patience, rest;
    /** 前面過不去，已經走到底。 */
    boolean stuck;
    /** 有人走到沒載入的地方，該收起來了。 */
    boolean lost;
    /** 停在這裡不走。 */
    boolean hold;

    March(CaravanPlugin plugin, World world, List<double[]> path, double goalX, double goalZ) {
        this.plugin = plugin;
        this.world = world;
        this.goalX = goalX;
        this.goalZ = goalZ;
        for (double[] p : path) add(p);
    }

    /** 這段路有多長。 */
    static double length(List<double[]> path) {
        double sum = 0;
        for (int i = 1; i < path.size(); i++) sum += Math.hypot(path.get(i)[0] - path.get(i - 1)[0], path.get(i)[2] - path.get(i - 1)[2]);
        return sum;
    }

    private void add(double[] p) {
        if (points.isEmpty()) {
            points.add(p);
            marks.add(0.0);
            return;
        }
        double[] last = points.get(points.size() - 1);
        double d = Math.hypot(p[0] - last[0], p[2] - last[2]);
        if (d < 0.05) return;
        points.add(p);
        marks.add(end() + d);
    }

    private double end() { return marks.get(marks.size() - 1); }

    /** 生成時大家先站在這裡，馬上就會排好隊。 */
    Location gate() {
        double[] p = points.get(0);
        return new Location(world, p[0], p[1], p[2]);
    }

    /** 排隊：護衛隊長開路，商隊長、商人、羊駝、推車，最後是收購員和弩手。stalls 是一般商人有幾位。 */
    void line(Caravan caravan, int stalls, List<? extends Mob> merchants, List<? extends Mob> llamas, List<Mob> guards, List<Caravan.Pet> pets, Camp camp) {
        this.caravan = caravan;
        this.camp = camp;
        double gap = 0;
        for (Mob g : guards) if (caravan.role(g.getUniqueId()) == Caravan.Role.CAPTAIN) {
            members.add(new Member(g, gap, 0));
            gap += 2.4;
        }
        double[] at = new double[merchants.size()];
        List<Integer> order = new ArrayList<>(List.of(stalls / 2));
        for (int i = 0; i < merchants.size(); i++) if (i != stalls / 2) order.add(i);
        Mob holder = null;
        boolean packed = false;
        for (int k = 0; k <= order.size(); k++) {
            // 羊駝和推車夾在商人和收購員中間
            if (!packed && (k == order.size() || order.get(k) >= stalls)) {
                packed = true;
                for (Mob l : llamas) {
                    gap += 0.6;
                    members.add(new Member(l, gap, 0));
                    l.setLeashHolder(holder);
                    gap += 2.1;
                }
                if (!llamas.isEmpty() && plugin.getConfig().getBoolean("show-camp", true) && plugin.getConfig().getBoolean("camp.wagon", true) && !steep()) {
                    cart = camp;
                    cartGap = gap + 0.6;
                    gap = cartGap + 2.2;
                }
            }
            if (k == order.size()) break;
            int i = order.get(k);
            Member m = new Member(merchants.get(i), gap, 0);
            if (k == 0) leader = m;
            members.add(m);
            at[i] = gap;
            holder = merchants.get(i);
            gap += 1.9;
        }
        double body = Math.max(4, gap - 1.9);
        int side = 0, tail = 0;
        for (Mob g : guards) {
            Caravan.Role r = caravan.role(g.getUniqueId());
            if (r == Caravan.Role.MELEE) {
                members.add(new Member(g, leader.gap + 1 + side / 2 * 3.2 % body, side % 2 == 0 ? 1.9 : -1.9));
                side++;
            } else if (r == Caravan.Role.ARCHER) {
                members.add(new Member(g, gap + tail / 2 * 1.8, tail % 2 == 0 ? 0.8 : -0.8));
                tail++;
            }
        }
        for (Caravan.Pet p : pets) lead(p, at[p.merchant()]);
        for (Member m : members) length = Math.max(length, m.gap);
        head = Math.min(end(), length + 0.5);
        for (Member m : members) {
            m.y = spot(head - m.gap)[1];
            put(m, true);
        }
        if (cart != null) {
            Location l = axle();
            cart.roadCart(l);
        }
        sync();
    }

    private void lead(Caravan.Pet p, double owner) {
        long mine = members.stream().filter(m -> Math.abs(m.gap - owner - 1.1) < 0.9 && m.want != 0).count();
        members.add(new Member(p.mob(), owner + 1.1, mine % 2 == 0 ? 1.4 : -1.4));
    }

    /** 路太顛，推車過不去。 */
    private boolean steep() {
        int ups = 0;
        for (int i = 1; i < points.size(); i++) if (Math.abs(points.get(i)[1] - points.get(i - 1)[1]) > 0.6) ups++;
        return ups * 3 > points.size();
    }

    // ==================== 每刻 ====================

    /** 有人找他們做生意：停一下。 */
    void stop() { halt = 160; }

    void tick(boolean fight) {
        age++;
        if (fight) return;
        search();
        if (age % 5 == 0) watch();
        if (caravan.trading()) halt = Math.max(halt, 100);
        // 護衛在打怪，等他們回來再走
        if (caravan.chasing()) halt = Math.max(halt, 40);
        if (halt > 0) halt--;
        boolean go = halt == 0 && !hold && patience <= 0 && head < end() - 0.05;
        if (go) {
            double step = Math.max(0.03, Math.min(0.3, plugin.getConfig().getDouble("road.speed", 0.11)));
            head = Math.min(end(), head + step);
            rolled += step;
            blocked();
        }
        for (Member m : members) if (m.mob.isValid()) {
            if (caravan.chasing(m.mob.getUniqueId())) {
                m.away = true;
                m.fuse = 200;
                continue;
            }
            if (m.away) {
                halt = Math.max(halt, 10);
                comeBack(m);
                continue;
            }
            // 停在水上時也要扶著，護衛才不會掉下水
            if (go || sailing > 0 || m.boat != null || off(m)) put(m, false);
            else if (age % 10 == 0) look(m);
        }
        if (go && cart != null && age % 3 == 0) cart.drive(axle(), rolled / 0.32);
        if (age % 3 == 0) sail();
        if (go) sounds();
        if (age % 10 == 0) sync();
        trim();
    }

    /** 打完架回來，或被推開了。 */
    private boolean off(Member m) {
        if (age % 10 != 0) return false;
        double[] p = spot(head - m.gap);
        Location l = m.mob.getLocation();
        return Math.hypot(l.getX() - p[0], l.getZ() - p[2]) > Math.abs(m.want) + 1.5;
    }

    private void search() {
        if (stuck || hold || --rest > 0) return;
        if (route == null) {
            if (end() - head > 12) return;
            double[] p = points.get(points.size() - 1);
            // 最後一段磨過角，找路要從整格的地方開始
            route = new Route(world, Math.floor(p[0]) + 0.5, p[1], Math.floor(p[2]) + 0.5, goalX, goalZ);
        }
        if (!route.run(100)) return;
        List<double[]> more = route.path();
        boolean none = route.stuck() || more.size() < 3;
        if (!none) for (int i = 1; i < more.size(); i++) add(more.get(i));
        else if (route.edge) {
            // 不是過不去，是前面還沒載入
            if (end() - head < 2) lost = true;
        } else if (end() - head < 0.5) stuck = true;
        // 找不到就走到底，隔兩秒再找一次
        route = null;
        if (none) rest = 40;
    }

    /** 前面的路被人堵住了：剩下的重新找。 */
    private void blocked() {
        if (age % 5 != 0) return;
        for (double far = 1; far <= 3; far++) {
            if (head + far > end()) return;
            double[] p = spot(head + far);
            int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[2]);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) { lost = true; return; }
            if (!Double.isNaN(Route.foot(world, x, p[1], z))) continue;
            while (points.size() > 1 && marks.get(marks.size() - 1) > head) {
                points.remove(points.size() - 1);
                marks.remove(marks.size() - 1);
            }
            head = Math.min(head, end());
            route = null;
            return;
        }
    }

    /** 有人擋在前面看著他們，就停下來招呼。最多等十秒，不會被卡住不走。 */
    private void watch() {
        Location at = leader.mob.getLocation();
        boolean seen = false;
        for (Player p : world.getPlayers()) {
            Location l = p.getLocation();
            if (l.distanceSquared(at) > 25 || !Caravan.fightable(p)) continue;
            double dx = at.getX() - l.getX(), dz = at.getZ() - l.getZ(), len = Math.hypot(dx, dz), yaw = Math.toRadians(l.getYaw());
            double[] f = facing(head - leader.gap);
            // 站在前方，而且面對他們
            if (len > 0.1 && (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / len > 0.8 && (-dx * f[0] - dz * f[1]) / len > 0.3) seen = true;
        }
        if (!seen) waited = Math.max(0, waited - 1);
        patience = seen && waited < 40 ? 5 : 0;
        if (patience > 0) waited++;
    }

    private int waited;

    private void look(Member m) {
        if (!(m.mob instanceof WanderingTrader)) return;
        Player best = null;
        double dist = 100;
        Location at = m.mob.getLocation();
        for (Player p : world.getPlayers()) {
            double d = p.getLocation().distanceSquared(at);
            if (d < dist) { dist = d; best = p; }
        }
        if (best == null) return;
        Location l = best.getLocation();
        m.yaw = (float) Math.toDegrees(Math.atan2(-(l.getX() - at.getX()), l.getZ() - at.getZ()));
        m.mob.setRotation(m.yaw, 0);
    }

    private void put(Member m, boolean first) {
        double s = head - m.gap;
        double[] p = spot(s), f = facing(s);
        // 兩側走得過才散開，不然排回隊伍裡
        if (m.want != 0) {
            double sx = p[0] - f[1] * m.want, sz = p[2] + f[0] * m.want;
            int cx = (int) Math.floor(sx), cz = (int) Math.floor(sz);
            if (cx != m.cx || cz != m.cz) {
                m.cx = cx;
                m.cz = cz;
                // 先看兩格外，窄的地方提早靠攏
                double[] q = spot(Math.min(head, s + 2)), g = facing(s + 2);
                m.room = clear(sx, p[1], sz) && clear(q[0] - g[1] * m.want, q[1], q[2] + g[0] * m.want);
            }
            double to = m.room ? m.want : 0;
            m.side = first ? to : m.side + Math.max(-0.12, Math.min(0.08, to - m.side));
            // 還沒靠攏就碰到牆：直接貼回隊伍
            while (Math.abs(m.side) > 0.3 && !clear(p[0] - f[1] * m.side, p[1], p[2] + f[0] * m.side)) m.side *= 0.7;
        }
        double x = p[0] - f[1] * m.side, z = p[2] + f[0] * m.side;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) { lost = true; return; }
        // 上坡提早抬腳，下坡晚一點放下，腳才不會埋進土裡
        double floor = Math.max(p[1], Math.max(spot(s + 0.45)[1], spot(s - 0.3)[1]));
        if (Math.abs(m.side) > 0.4) {
            double own = Route.foot(world, bx, p[1], bz);
            if (!Double.isNaN(own)) floor = own;
        }
        m.y = first ? floor : floor > m.y ? Math.min(floor, m.y + 0.34) : Math.max(floor, m.y - 0.34);
        float want = (float) Math.toDegrees(Math.atan2(-f[0], f[1])), off = ((want - m.yaw) % 360 + 540) % 360 - 180;
        m.yaw = first ? want : m.yaw + Math.max(-12, Math.min(12, off));
        m.mob.teleport(new Location(world, x, m.y, z, m.yaw, 0));
    }

    /** 用走的歸隊，走不到才直接排回去。 */
    private void comeBack(Member m) {
        double[] p = spot(head - m.gap), f = facing(head - m.gap);
        Location at = m.mob.getLocation();
        double dx = p[0] - f[1] * m.side - at.getX(), dz = p[2] + f[0] * m.side - at.getZ(), len = Math.hypot(dx, dz);
        Location next = len > 0.5 && --m.fuse > 0 ? Watch.stride(at, dx, dz, 0.22) : null;
        if (next != null) {
            m.y = next.getY();
            m.yaw = next.getYaw();
            m.mob.teleport(next);
            return;
        }
        m.away = false;
        m.y = at.getY();
        put(m, len > 2);
    }

    private boolean clear(double x, double y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        return world.isChunkLoaded(bx >> 4, bz >> 4) && !Double.isNaN(Route.foot(world, bx, y, bz));
    }

    /** 到了深水就上船，上岸就收起來。 */
    private void sail() {
        int was = sailing;
        sailing = 0;
        for (Member m : members) {
            Location at = m.mob.getLocation();
            boolean wet = m.mob.isValid() && world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4) && Route.afloat(world, at.getX(), at.getY(), at.getZ());
            boolean pack = caravan.role(m.mob.getUniqueId()) == Caravan.Role.PACK;
            m.boat = ferry(m.boat, wet, at, pack ? 1.0 : 0.8, pack ? 1.9 : 1.3);
        }
        if (cart != null) {
            Location at = axle();
            at.setPitch(0);
            boolean wet = world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4) && Route.afloat(world, at.getX(), at.getY(), at.getZ());
            raft = ferry(raft, wet, at, 1.5, 2.3);
        }
        if (sailing > was && was == 0) world.playSound(leader.mob.getLocation(), "minecraft:entity.generic.splash", 0.4f, 1.1f);
    }

    /** 有人在船上。 */
    boolean afloat() { return sailing > 0; }

    private List<Entity> ferry(List<Entity> boat, boolean wet, Location at, double w, double len) {
        if (wet) {
            sailing++;
            if (boat == null) return camp.boat(at, w, len);
            for (Entity e : boat) e.teleport(at);
            return boat;
        }
        if (boat != null) camp.scrap(boat);
        return null;
    }

    /** 鈴鐺和車輪聲，聽得到他們從哪裡來。 */
    private void sounds() {
        if (age % 45 == 0) world.playSound(leader.mob.getLocation(), "minecraft:block.note_block.cow_bell", 0.9f, 0.7f + rng.nextFloat() * 0.15f);
        if (sailing > 0) {
            if (age % 24 == 0) world.playSound(leader.mob.getLocation(), "minecraft:entity.boat.paddle_water", 0.6f, 0.9f + rng.nextFloat() * 0.2f);
        } else if (cart != null && age % 14 == 0) world.playSound(axle(), "minecraft:block.wood.step", 0.35f, 0.7f + rng.nextFloat() * 0.2f);
    }

    /** 商團的位置跟著商隊長走。 */
    private void sync() {
        double[] p = spot(head - leader.gap);
        caravan.center.setX(p[0]);
        caravan.center.setY(p[1]);
        caravan.center.setZ(p[2]);
    }

    /** 走過的路只留隊伍那麼長。 */
    private void trim() {
        if (age % 100 != 0) return;
        int n = 0;
        while (n < marks.size() - 2 && marks.get(n + 1) < head - length - 4) n++;
        if (n == 0) return;
        points.subList(0, n).clear();
        marks.subList(0, n).clear();
    }

    // ==================== 線上的位置 ====================

    /** 第 s 格的地方；y 是腳下那格的高度，不是斜的。 */
    private double[] spot(double s) {
        int i = index(s);
        double[] a = points.get(i), b = points.get(Math.min(i + 1, points.size() - 1));
        double t = part(s, i);
        return new double[]{a[0] + (b[0] - a[0]) * t, t < 0.5 ? a[1] : b[1], a[2] + (b[2] - a[2]) * t};
    }

    private int index(double s) {
        int lo = 0, hi = marks.size() - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (marks.get(mid) <= s) lo = mid;
            else hi = mid - 1;
        }
        return lo;
    }

    private double part(double s, int i) { return i + 1 >= marks.size() ? 0 : Math.max(0, Math.min(1, (s - marks.get(i)) / (marks.get(i + 1) - marks.get(i)))); }

    private double[] facing(double s) {
        s = Math.max(marks.get(0), s);
        double[] a = spot(Math.max(marks.get(0), s - 0.6)), b = spot(Math.min(end(), s + 0.6));
        double dx = b[0] - a[0], dz = b[2] - a[2], len = Math.hypot(dx, dz);
        return len < 0.001 ? new double[]{0, 1} : new double[]{dx / len, dz / len};
    }

    private double slope(double s) {
        int i = index(s);
        double t = part(s, i);
        return points.get(i)[1] * (1 - t) + points.get(Math.min(i + 1, points.size() - 1))[1] * t;
    }

    /** 推車輪軸的位置、方向和斜度。 */
    private Location axle() {
        double s = head - cartGap;
        double[] p = spot(s), f = facing(s);
        double front = slope(s + 0.7), back = slope(s - 0.7);
        return new Location(world, p[0], (front + back) / 2, p[2], (float) Math.toDegrees(Math.atan2(-f[0], f[1])), (float) -Math.toDegrees(Math.atan2(front - back, 1.4)));
    }

    boolean leads(Entity e) { return leader != null && leader.mob.getUniqueId().equals(e.getUniqueId()); }
}
