package me.danny.caravan;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.WanderingTrader;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * 讓營地活起來：商人會去烤火、餵羊駝、翻貨車、找同伴聊天，護衛會巡邏。
 * 不用原版 AI，每刻自己帶著走，所以不會走出營地，也不會穿過帳篷。
 */
final class CampLife {
    /** 格子範圍，跟找營地時檢查過的地方一樣大。 */
    private final int W, D;
    private final CampSize size;
    private final Layout layout;
    private final List<Layout.Prop> props;
    private final Layout.Prop cargo;
    private static final double SEE = 48;

    private enum Doing { HOME, FIRE, LLAMA, WAGON, CHAT, PATROL, HIDE }

    private final class Walker {
        final Mob mob;
        final Caravan.Role role;
        final double homeX, homeZ;
        final Set<UUID> greeted = new HashSet<>();
        double x, y, z, faceX, faceZ;
        float yaw, look;
        List<double[]> path = List.of();
        int step, wait, round, reply, patience;
        boolean arrived = true;
        Doing doing = Doing.HOME;
        Walker friend;
        /** 追怪物追出去了，要走回哪一格；fuse 是最多再走幾刻。 */
        int[] back;
        int fuse;

        Walker(Mob mob, Caravan.Role role, int index) {
            this.mob = mob;
            this.role = role;
            Location at = mob.getLocation();
            homeX = at.getX() - center.getX();
            homeZ = at.getZ() - center.getZ();
            // 角落的人看著營火那邊，營火邊的商隊長看著正面
            yaw = look = angle(homeX, homeZ, 0, Math.hypot(homeX, homeZ - 1) < 4 ? 6 : 1);
            wait = 40 + rng.nextInt(200);
            round = Math.max(0, near(homeX, homeZ));
        }

        boolean merchant() { return role == Caravan.Role.MERCHANT; }
    }

    /** 被牽著走的動物：照著主人走過的路跟在後面，所以一樣不會撞帳篷。 */
    private final class Follower {
        final Mob mob;
        final Walker keeper;
        final double gap;
        final ArrayDeque<double[]> trail = new ArrayDeque<>();
        float yaw;

        Follower(Mob mob, Walker keeper, double gap) {
            this.mob = mob;
            this.keeper = keeper;
            this.gap = gap;
            yaw = keeper.yaw;
            Location at = keeper.mob.getLocation();
            trail.add(new double[]{at.getX() - center.getX(), at.getZ() - center.getZ()});
        }
    }

    /** 綁在樁上的羊駝：繩子夠長的範圍裡走走停停、低頭吃草。 */
    private final class Grazer {
        final Mob mob;
        final double postX, postZ;
        double toX, toZ;
        float yaw;
        int wait = 20 + rng.nextInt(120);
        boolean walking;

        Grazer(Mob mob, double[] post) {
            this.mob = mob;
            postX = post[0];
            postZ = post[1];
            yaw = rng.nextInt(360) - 180;
        }
    }

    /** 拴繩多長。 */
    private static final double ROPE = 2.3;

    private final List<Grazer> grazers = new ArrayList<>();

    private void graze(Grazer g) {
        if (!g.walking) {
            if (--g.wait > 0) return;
            // 找一個踩得到、沒人站、不會撞到另一隻的地方；找不到就晚點再試
            for (int tries = 0; tries < 6 && !g.walking; tries++) {
                double a = rng.nextDouble() * Math.PI * 2, r = 0.9 + rng.nextDouble() * (ROPE - 0.9);
                g.toX = g.postX + Math.cos(a) * r;
                g.toZ = g.postZ + Math.sin(a) * r;
                g.walking = room(g, g.toX, g.toZ);
            }
            g.wait = g.walking ? 60 + rng.nextInt(160) : 40;
            return;
        }
        Location at = g.mob.getLocation();
        double x = at.getX() - center.getX(), z = at.getZ() - center.getZ(), dx = g.toX - x, dz = g.toZ - z, len = Math.hypot(dx, dz);
        if (len < 0.08) {
            g.walking = false;
            if (rng.nextInt(3) == 0) world.playSound(at, "minecraft:entity.llama.eat", 0.4f, 0.9f + rng.nextFloat() * 0.2f);
            return;
        }
        float off = ((angle(0, 0, dx, dz) - g.yaw) % 360 + 540) % 360 - 180;
        g.yaw += Math.max(-8, Math.min(8, off));
        // 先轉身再走
        if (Math.abs(off) > 40) {
            g.mob.setRotation(g.yaw, 0);
            return;
        }
        double step = Math.min(len, 0.06), nx = x + dx / len * step, nz = z + dz / len * step, floor = height(nx, nz);
        // 有人走過來擋住，或前面不能走：停在這裡
        if (Double.isNaN(floor) && !post(g, nx, nz) || !room(g, nx, nz)) {
            g.walking = false;
            return;
        }
        if (Double.isNaN(floor)) floor = at.getY();
        double y = floor > at.getY() ? Math.min(floor, at.getY() + 0.34) : Math.max(floor, at.getY() - 0.34);
        g.mob.teleport(new Location(world, center.getX() + nx, y, center.getZ() + nz, g.yaw, 0));
    }

    /** 樁旁邊那格別人不能走，但羊駝自己可以。 */
    private static boolean post(Grazer g, double x, double z) { return Math.hypot(Math.round(x) - g.postX, Math.round(z) - g.postZ) < 0.9; }

    private boolean room(Grazer g, double x, double z) {
        // 身體有半格寬，不能探出營地或卡進擺設
        if (Math.abs(x) > W + 0.1 || Math.abs(z) > D + 0.1 || Double.isNaN(height(x, z)) && !post(g, x, z)) return false;
        Location me = g.mob.getLocation();
        double mx = me.getX() - center.getX(), mz = me.getZ() - center.getZ();
        for (Grazer o : grazers) if (o != g && o.mob.isValid() && closer(o.mob.getLocation(), x, z, mx, mz, 1.1)) return false;
        for (Walker w : walkers) if (w.mob.isValid() && closer(w.mob.getLocation(), x, z, mx, mz, 0.9)) return false;
        return true;
    }

    /** 會不會越走越貼近對方；本來就貼著的話，走開是可以的。 */
    private boolean closer(Location other, double x, double z, double mx, double mz, double gap) {
        double ox = other.getX() - center.getX(), oz = other.getZ() - center.getZ(), next = Math.hypot(ox - x, oz - z);
        return next < gap && next < Math.hypot(ox - mx, oz - mz);
    }

    private final List<Follower> followers = new ArrayList<>();
    private final CaravanPlugin plugin;
    private final Caravan caravan;
    private final Location center;
    private final World world;
    private final Random rng = new Random();
    private final List<Walker> walkers = new ArrayList<>();
    private final List<Mob> llamas;
    private final boolean tents, wagon;
    /** 每格的地面高度，不能走的是 NaN。 */
    private final double[][] ground;
    private int age;
    private boolean fighting;

    CampLife(CaravanPlugin plugin, Caravan caravan, Location center, List<? extends Mob> merchants, List<? extends Mob> llamas, List<double[]> posts, List<Mob> guards, List<Caravan.Pet> pets, java.util.function.Function<UUID, Caravan.Role> roles) {
        this.plugin = plugin;
        this.caravan = caravan;
        size = caravan.size;
        layout = caravan.layout;
        W = size.w;
        D = size.d;
        ground = new double[2 * W + 1][2 * D + 1];
        this.center = center;
        this.world = center.getWorld();
        this.llamas = new ArrayList<>(llamas);
        for (int k = 0; k < llamas.size(); k++) grazers.add(new Grazer(llamas.get(k), posts.get(k)));
        ConfigurationSection c = plugin.getConfig();
        tents = c.getBoolean("show-camp", true);
        props = tents ? caravan.props() : List.of();
        cargo = tents ? Layout.cargo(props) : null;
        wagon = cargo != null && props.contains(cargo);
        int i = 0;
        for (Mob m : merchants) walkers.add(new Walker(m, Caravan.Role.MERCHANT, i++));
        for (Mob m : guards) walkers.add(new Walker(m, roles.apply(m.getUniqueId()), i++));
        for (Caravan.Pet p : pets) lead(p);
        survey();
    }

    /** 多牽一隻。 */
    void lead(Caravan.Pet p) {
        Walker keeper = walkers.get(p.merchant());
        long mine = followers.stream().filter(f -> f.keeper == keeper && f.mob.isValid()).count();
        followers.add(new Follower(p.mob(), keeper, 2.1 + 1.1 * mine));
    }

    // ==================== 每刻 ====================

    void tick(boolean fight) {
        List<Player> near = new ArrayList<>();
        for (Player p : world.getPlayers()) if (p.getLocation().distanceSquared(center) < SEE * SEE) near.add(p);
        // 沒人看就不用走
        if (near.isEmpty() && !fighting && !fight) return;
        if (++age % 600 == 0) survey();
        if (fight != fighting) {
            fighting = fight;
            for (Walker w : walkers) {
                if (w.merchant()) {
                    if (fight) hide(w);
                    else home(w);
                } else {
                    // 護衛打完會被送回崗位
                    w.back = null;
                    w.path = List.of();
                    w.arrived = true;
                    w.doing = Doing.HOME;
                    w.wait = 60 + rng.nextInt(100);
                }
            }
        }
        for (Walker w : walkers) if (w.mob.isValid() && (!fight || w.merchant()) && !caravan.chasing(w.mob.getUniqueId())) {
            if (w.back != null && !w.merchant()) comeBack(w);
            else step(w, near);
        }
        followers.removeIf(f -> !f.mob.isValid());
        for (Follower f : followers) follow(f);
        if (!fight) for (Grazer g : grazers) if (g.mob.isValid()) graze(g);
    }

    private void step(Walker w, List<Player> near) {
        Location at = w.mob.getLocation();
        w.x = at.getX() - center.getX();
        w.y = at.getY();
        w.z = at.getZ() - center.getZ();
        if (!fighting) {
            Player guest = guest(w, at, near);
            // 走到一半被人看著：護衛照走；商人旁邊已經有人就先走開，不然大家會一個接一個停在同一處
            if (guest != null && w.step < w.path.size() && !(w.mob instanceof WanderingTrader t && t.isTrading())
                    && (!w.merchant() || guest.getLocation().distanceSquared(at) > 6.25 && beside(w))) guest = null;
            // 站著發呆的客人招呼 10 秒就好，盯著看的等 1 分鐘，交易中一直等
            if (guest == null) w.patience = Math.max(0, w.patience - 3);
            else if (!(w.mob instanceof WanderingTrader t && t.isTrading())) w.patience = Math.min(w.patience + 1, 1300);
            if (guest != null && (w.mob instanceof WanderingTrader t && t.isTrading() || w.patience < (watching(guest.getLocation(), at) ? 1200 : 200))) {
                Location g = guest.getLocation();
                turn(w, angle(w.x, w.z, g.getX() - center.getX(), g.getZ() - center.getZ()), 14);
                w.mob.setRotation(w.yaw, 0);
                return;
            }
        }
        // 打架時還在跟別人交易的，先留在原地
        if (fighting && w.mob instanceof WanderingTrader t && t.isTrading()) return;
        if (w.step < w.path.size()) {
            walk(w);
            return;
        }
        if (!w.arrived) {
            w.arrived = true;
            arrive(w);
        }
        if (--w.wait <= 0) {
            next(w);
            return;
        }
        idle(w);
    }

    /** 護衛打完怪物：走回最近一格能走的地方，再接著巡邏。 */
    void back(Mob guard) {
        for (Walker w : walkers) if (w.mob.equals(guard)) {
            Location at = guard.getLocation();
            double x = at.getX() - center.getX(), z = at.getZ() - center.getZ(), best = 1e9;
            w.yaw = at.getYaw();
            w.friend = null;
            w.path = List.of();
            w.step = 0;
            w.arrived = true;
            w.wait = 20 + rng.nextInt(30);
            w.back = null;
            for (int i = -W; i <= W; i++) for (int j = -D; j <= D; j++) {
                double far = Math.hypot(i - x, j - z);
                if (far >= best || !open(i, j)) continue;
                best = far;
                w.back = new int[]{i, j};
            }
            w.fuse = 200;
        }
    }

    private void comeBack(Walker w) {
        Location at = w.mob.getLocation();
        double x = at.getX() - center.getX(), z = at.getZ() - center.getZ(), dx = w.back[0] - x, dz = w.back[1] - z, len = Math.hypot(dx, dz);
        if (len < 0.2 && Math.abs(at.getY() - ground[w.back[0] + W][w.back[1] + D]) < 0.6) {
            w.back = null;
            w.look = w.yaw;
            return;
        }
        Location next = --w.fuse > 0 ? Watch.stride(at, dx, dz, 0.2) : null;
        if (next != null) {
            turn(w, next.getYaw(), 25);
            next.setYaw(w.yaw);
            w.mob.teleport(next);
            return;
        }
        // 真的回不來，例如掉進坑裡
        w.mob.teleport(new Location(world, center.getX() + w.back[0], ground[w.back[0] + W][w.back[1] + D], center.getZ() + w.back[1], w.yaw, 0));
    }

    /** 旁邊一格半內已經站了人。 */
    private boolean beside(Walker me) {
        for (Walker o : walkers) if (o != me && o.mob.isValid() && Math.hypot(o.x - me.x, o.z - me.z) < 1.8) return true;
        return false;
    }

    /** 正在交易、站得很近，或是正看著他的客人：停下來招呼，不然點不到。 */
    private Player guest(Walker w, Location at, List<Player> near) {
        Player best = null;
        double dist = w.merchant() ? 36 : 6;
        for (Player p : near) {
            Location l = p.getLocation();
            double d = l.distanceSquared(at);
            if (d >= dist || d > 9 && !watching(l, at)) continue;
            dist = d;
            best = p;
        }
        if (best != null && w.merchant() && dist < 16 && w.greeted.add(best.getUniqueId())) sound(w, "entity.wandering_trader.yes", 0.7f);
        if (best == null && w.mob instanceof WanderingTrader t && t.isTrading()) {
            for (Player p : near) if (best == null || p.getLocation().distanceSquared(at) < best.getLocation().distanceSquared(at)) best = p;
        }
        return best;
    }

    private static boolean watching(Location eye, Location at) {
        double dx = at.getX() - eye.getX(), dz = at.getZ() - eye.getZ(), len = Math.hypot(dx, dz);
        double yaw = Math.toRadians(eye.getYaw());
        return len > 0 && (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / len > 0.95;
    }

    private void walk(Walker w) {
        double[] to = w.path.get(w.step);
        double dx = to[0] - w.x, dz = to[1] - w.z, len = Math.hypot(dx, dz);
        double speed = plugin.getConfig().getDouble("camp.walk-speed", 0.11) * (fighting ? 2 : w.merchant() ? 1 : 0.85);
        boolean last = len <= speed;
        if (last) {
            if (len < 0.01) {
                w.step++;
                return;
            }
            speed = len;
        } else {
            float off = turn(w, angle(0, 0, dx, dz), fighting ? 40 : 20);
            // 先轉身再走，才不會倒著滑
            if (Math.abs(off) > 60) {
                w.mob.setRotation(w.yaw, 0);
                return;
            }
        }
        double x = w.x + dx / len * speed, z = w.z + dz / len * speed, floor = height(x, z), ahead = height(x + dx / len * 0.35, z + dz / len * 0.35);
        if (Double.isNaN(floor)) floor = w.y;
        if (ahead > floor && ahead - floor <= 1.01) floor = ahead;
        // 高一格的先抬腳再跨過去，身體才不會埋進土裡
        if (floor > w.y + 0.35) {
            x = w.x;
            z = w.z;
        } else if (last) w.step++;
        double y = floor > w.y ? Math.min(floor, w.y + 0.34) : Math.max(floor, w.y - 0.34);
        w.mob.teleport(new Location(world, center.getX() + x, y, center.getZ() + z, w.yaw, 0));
    }

    private void follow(Follower f) {
        Location at = f.mob.getLocation(), lead = f.keeper.mob.getLocation();
        double x = at.getX() - center.getX(), z = at.getZ() - center.getZ(), kx = lead.getX() - center.getX(), kz = lead.getZ() - center.getZ();
        double[] last = f.trail.peekLast();
        if (last == null || Math.hypot(last[0] - kx, last[1] - kz) > 0.3) f.trail.add(new double[]{kx, kz});
        // 沿著腳印算離主人多遠
        double far = 0, px = x, pz = z;
        for (double[] t : f.trail) {
            far += Math.hypot(t[0] - px, t[1] - pz);
            px = t[0];
            pz = t[1];
        }
        if (far <= f.gap || f.trail.size() < 2) {
            if (age % 60 == 0 && rng.nextInt(3) == 0) f.mob.setRotation(f.yaw = f.yaw + rng.nextInt(121) - 60, 0);
            return;
        }
        double[] to = f.trail.peekFirst();
        double dx = to[0] - x, dz = to[1] - z, len = Math.hypot(dx, dz);
        // 落後太多就加快，牽繩才不會繃斷
        double speed = Math.min(far - f.gap, far > f.gap + 1.5 ? 0.3 : 0.13);
        if (len <= speed || len < 0.05) {
            f.trail.pollFirst();
            speed = len;
        }
        if (len < 0.001) return;
        f.yaw += Math.max(-25, Math.min(25, ((angle(0, 0, dx, dz) - f.yaw) % 360 + 540) % 360 - 180));
        double nx = x + dx / len * speed, nz = z + dz / len * speed, floor = height(nx, nz);
        if (Double.isNaN(floor)) floor = lead.getY();
        double y = floor > at.getY() ? Math.min(floor, at.getY() + 0.34) : Math.max(floor, at.getY() - 0.34);
        f.mob.teleport(new Location(world, center.getX() + nx, y, center.getZ() + nz, f.yaw, 0));
    }

    /** 站著的時候也會東張西望。 */
    private void idle(Walker w) {
        if (w.doing == Doing.CHAT && w.friend != null) {
            boolean there = w.friend.mob.isValid() && w.friend.step >= w.friend.path.size() && Math.hypot(w.friend.x - w.x, w.friend.z - w.z) < 3;
            if (!there) {
                w.wait = 0;
                return;
            }
            w.look = angle(w.x, w.z, w.friend.x, w.friend.z);
            Caravan c = caravan;
            if (w.reply > 0 && --w.reply == 0) {
                plugin.gossip.reply(w.friend.mob.getLocation(), c.merchantName(w.friend.mob.getUniqueId()), c);
                sound(w.friend, "entity.wandering_trader.yes", 0.5f);
            } else if (w.reply == 0 && age % 30 == 0 && plugin.gossip.overheard(w.mob.getLocation(), c.merchantName(w.mob.getUniqueId()), c)) {
                sound(w, "entity.wandering_trader.ambient", 0.6f);
                w.reply = 45;
                w.wait = Math.max(w.wait, 80);
            }
            if (age % 45 == 0) {
                boolean mine = rng.nextBoolean();
                sound(mine ? w : w.friend, rng.nextInt(3) == 0 ? "entity.wandering_trader.no" : "entity.wandering_trader.yes", 0.4f);
                if (rng.nextInt(4) == 0) world.spawnParticle(Particle.HAPPY_VILLAGER, (mine ? w : w.friend).mob.getLocation().add(0, 2.1, 0), 3, 0.25, 0.15, 0.25, 0);
            }
        } else if (w.friend != null && w.friend.doing == Doing.CHAT && w.friend.step >= w.friend.path.size()) {
            // 有人過來找他聊天
            w.look = angle(w.x, w.z, w.friend.x, w.friend.z);
        } else if (rng.nextInt(70) == 0) {
            float base = angle(w.x, w.z, w.faceX, w.faceZ);
            w.look = base + rng.nextInt(w.merchant() && w.doing != Doing.HOME ? 41 : 121) - (w.merchant() && w.doing != Doing.HOME ? 20 : 60);
            if (w.doing == Doing.WAGON && rng.nextInt(2) == 0) sound(w, "block.barrel.open", 0.3f);
        }
        if (Math.abs(turn(w, w.look, 7)) > 0.5) w.mob.setRotation(w.yaw, 0);
    }

    // ==================== 決定做什麼 ====================

    private void next(Walker w) {
        if (w.friend != null) {
            // 聊完了，兩邊都散
            if (w.friend.friend == w) {
                w.friend.friend = null;
                w.friend.wait = 20 + rng.nextInt(60);
            }
            w.friend = null;
        }
        if (fighting) {
            w.wait = 40;
            return;
        }
        if (!w.merchant()) {
            patrol(w);
            return;
        }
        long away = walkers.stream().filter(o -> o.merchant() && o != w && o.doing != Doing.HOME).count();
        // 一直留人顧攤；出去過的先回來
        if (w.doing != Doing.HOME || away >= plugin.getConfig().getInt("camp.strollers", 2)) {
            home(w);
            return;
        }
        List<Doing> ideas = new ArrayList<>(List.of(Doing.CHAT, Doing.CHAT));
        if (tents) ideas.addAll(List.of(Doing.FIRE, Doing.FIRE));
        if (wagon) ideas.add(Doing.WAGON);
        if (!llamas.isEmpty()) ideas.addAll(List.of(Doing.LLAMA, Doing.LLAMA));
        Collections.shuffle(ideas, rng);
        for (Doing d : ideas) if (go(w, d)) return;
        w.wait = 100;
    }

    private boolean go(Walker w, Doing d) {
        double x = 0, z = 1, from = 2.3, to = 3.4;
        Walker friend = null;
        if (d == Doing.WAGON) { x = cargo.x(); z = cargo.z(); from = 1.7; to = 3.6; }
        if (d == Doing.LLAMA) {
            Mob l = llamas.get(rng.nextInt(llamas.size()));
            if (!l.isValid()) return false;
            x = l.getLocation().getX() - center.getX();
            z = l.getLocation().getZ() - center.getZ();
            from = 1.1;
            to = 2.3;
        }
        if (d == Doing.CHAT) {
            List<Walker> free = new ArrayList<>(walkers.stream().filter(o -> o != w && o.merchant() && o.doing == Doing.HOME && o.arrived && o.friend == null && o.mob.isValid()).toList());
            if (free.isEmpty()) return false;
            friend = free.get(rng.nextInt(free.size()));
            x = friend.x;
            z = friend.z;
            from = 1.1;
            to = 2.1;
        }
        List<int[]> spots = new ArrayList<>();
        for (int i = -W; i <= W; i++) for (int j = -D; j <= D; j++) {
            double r = Math.hypot(i - x, j - z);
            if (r >= from && r <= to && open(i, j) && !taken(w, i, j)) spots.add(new int[]{i, j});
        }
        if (spots.isEmpty()) return false;
        int[] s = spots.get(rng.nextInt(spots.size()));
        if (!send(w, s[0], s[1], d)) return false;
        w.faceX = x;
        w.faceZ = z;
        if (friend != null) {
            w.friend = friend;
            // 等他走過來
            friend.friend = w;
            friend.wait = Math.max(friend.wait, 400);
        }
        return true;
    }

    private boolean taken(Walker me, double x, double z) {
        for (Walker o : walkers) {
            if (o == me) continue;
            double[] end = o.path.isEmpty() ? null : o.path.get(o.path.size() - 1);
            if (Math.hypot(o.x - x, o.z - z) < 0.9 || end != null && Math.hypot(end[0] - x, end[1] - z) < 0.9) return true;
        }
        return false;
    }

    /** 躲的時候只看別的商人，護衛馬上就會離開。 */
    private boolean crowded(Walker me, int[] spot) {
        for (Walker o : walkers) {
            if (o == me || !o.merchant() || o.doing != Doing.HIDE || o.path.isEmpty()) continue;
            double[] end = o.path.get(o.path.size() - 1);
            if (Math.hypot(end[0] - spot[0], end[1] - spot[1]) < 0.9) return true;
        }
        return false;
    }

    private void home(Walker w) {
        w.faceX = 0;
        w.faceZ = Math.hypot(w.homeX, w.homeZ - 1) < 4 ? 6 : 1;
        if (!send(w, w.homeX, w.homeZ, Doing.HOME)) w.wait = 100;
    }

    /** 離這裡最近的巡邏點。 */
    private int near(double x, double z) {
        int best = -1;
        for (int i = 0; i < layout.rounds.size(); i++) if (best < 0 || far(i, x, z) < far(best, x, z)) best = i;
        return best;
    }

    private double far(int i, double x, double z) { return Math.hypot(layout.rounds.get(i)[0] - x, layout.rounds.get(i)[1] - z); }

    /** 護衛沿著營地外圍一站一站走；弩手守自己那一帶；隊長在正面。 */
    private void patrol(Walker w) {
        int n = layout.rounds.size();
        for (int tries = 0; tries < Math.max(4, n); tries++) {
            int[] r;
            if (w.role == Caravan.Role.CAPTAIN || n == 0) {
                r = new int[]{(int) Math.round(w.homeX) + rng.nextInt(7) - 3, (int) Math.round(w.homeZ) + rng.nextInt(5) - 2};
            } else if (w.role == Caravan.Role.ARCHER) {
                r = layout.rounds.get(Math.floorMod(near(w.homeX, w.homeZ) + rng.nextInt(3) - 1, n));
            } else {
                w.round = (w.round + 1) % n;
                r = layout.rounds.get(w.round);
            }
            if (!open(r[0], r[1]) || taken(w, r[0], r[1]) || !send(w, r[0], r[1], Doing.PATROL)) continue;
            // 背對營地往外看
            w.faceX = r[0] * 3;
            w.faceZ = r[1] * 3;
            return;
        }
        w.wait = 60;
    }

    private void hide(Walker w) {
        w.friend = null;
        w.wait = 40;
        w.faceX = 0;
        w.faceZ = 0;
        sound(w, "entity.wandering_trader.no", 1f);
        // 先躲自己這個角落後面
        List<int[]> all = new ArrayList<>(layout.hide);
        Collections.shuffle(all, rng);
        all.sort(java.util.Comparator.comparingInt(h -> (int) (Math.hypot(h[0] - w.x, h[1] - w.z) / 5)));
        for (int[] h : all) {
            if (open(h[0], h[1]) && !crowded(w, h) && send(w, h[0], h[1], Doing.HIDE)) return;
        }
    }

    private void arrive(Walker w) {
        w.wait = switch (w.doing) {
            case HOME -> 160 + rng.nextInt(300);
            case FIRE -> 120 + rng.nextInt(160);
            case CHAT -> 140 + rng.nextInt(160);
            case LLAMA, WAGON -> 80 + rng.nextInt(80);
            case PATROL -> w.role == Caravan.Role.MELEE ? 30 + rng.nextInt(70) : 100 + rng.nextInt(200);
            case HIDE -> 40;
        };
        w.look = angle(w.x, w.z, w.faceX, w.faceZ);
        if (w.doing == Doing.LLAMA) {
            sound(w, "entity.llama.eat", 0.6f);
            world.spawnParticle(Particle.HEART, new Location(world, center.getX() + w.faceX, w.y + 2, center.getZ() + w.faceZ), 2, 0.3, 0.2, 0.3, 0);
        }
        if (w.doing == Doing.WAGON) sound(w, "block.barrel.open", 0.4f);
    }

    // ==================== 認路 ====================

    /** 量一次每格的高度。擋路的東西和沒載入的區塊都不能走。 */
    private void survey() {
        for (int i = -W; i <= W; i++) for (int j = -D; j <= D; j++) {
            ground[i + W][j + D] = Double.NaN;
            if (blocked(i, j)) continue;
            double x = center.getX() + i, z = center.getZ() + j;
            if (!world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) continue;
            Location at = CaravanPlugin.surface(world, x, z, center.getY());
            if (at != null) ground[i + W][j + D] = at.getY();
        }
    }

    private boolean blocked(int x, int z) {
        for (Grazer g : grazers) if (Math.hypot(g.postX - x, g.postZ - z) < 0.9) return true;
        if (!tents) return false;
        if (Layout.fire(x, z)) return true;
        for (Layout.Prop p : props) if (p.covers(x, z)) return true;
        return false;
    }

    private boolean open(int x, int z) { return Math.abs(x) <= W && Math.abs(z) <= D && !Double.isNaN(ground[x + W][z + D]); }

    private double height(double x, double z) {
        int i = (int) Math.round(x), j = (int) Math.round(z);
        return Math.abs(i) <= W && Math.abs(j) <= D ? ground[i + W][j + D] : Double.NaN;
    }

    /** 找一條繞過障礙的路。找不到就回傳 false，留在原地。 */
    private boolean send(Walker w, double x, double z, Doing doing) {
        int sx = (int) Math.round(w.x), sz = (int) Math.round(w.z), ex = (int) Math.round(x), ez = (int) Math.round(z);
        List<int[]> cells = route(sx, sz, ex, ez);
        if (cells == null) return false;
        List<double[]> path = new ArrayList<>();
        for (int i = 1; i < cells.size() - 1; i++) {
            int[] a = cells.get(i - 1), b = cells.get(i), c = cells.get(i + 1);
            // 直線中間的格子不用停
            if (b[0] - a[0] != c[0] - b[0] || b[1] - a[1] != c[1] - b[1]) path.add(new double[]{b[0], b[1]});
        }
        path.add(new double[]{x, z});
        w.path = path;
        w.step = 0;
        w.arrived = false;
        w.doing = doing;
        return true;
    }

    private List<int[]> route(int sx, int sz, int ex, int ez) {
        if (Math.abs(sx) > W || Math.abs(sz) > D || !open(ex, ez)) return null;
        int cols = 2 * D + 1, start = (sx + W) * cols + sz + D, end = (ex + W) * cols + ez + D;
        int[] from = new int[(2 * W + 1) * cols];
        Arrays.fill(from, -1);
        from[start] = start;
        ArrayDeque<Integer> todo = new ArrayDeque<>(List.of(start));
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        while (!todo.isEmpty() && from[end] < 0) {
            int at = todo.poll(), x = at / cols - W, z = at % cols - D;
            double here = ground[x + W][z + D];
            for (int[] k : ways) {
                int nx = x + k[0], nz = z + k[1];
                if (!open(nx, nz) || from[(nx + W) * cols + nz + D] >= 0) continue;
                // 不切過障礙的角，也不爬超過一格
                if (k[0] != 0 && k[1] != 0 && (!open(x + k[0], z) || !open(x, z + k[1]))) continue;
                if (!Double.isNaN(here) && Math.abs(ground[nx + W][nz + D] - here) > 1) continue;
                from[(nx + W) * cols + nz + D] = at;
                todo.add((nx + W) * cols + nz + D);
            }
        }
        if (from[end] < 0) return null;
        List<int[]> out = new ArrayList<>();
        for (int at = end; ; at = from[at]) {
            out.add(new int[]{at / cols - W, at % cols - D});
            if (at == from[at]) break;
        }
        Collections.reverse(out);
        return out;
    }

    // ==================== 小工具 ====================

    private static float angle(double x, double z, double tx, double tz) { return (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z)); }

    /** 慢慢轉過去，回傳還差幾度。 */
    private static float turn(Walker w, float want, float most) {
        float off = ((want - w.yaw) % 360 + 540) % 360 - 180;
        w.yaw += Math.max(-most, Math.min(most, off));
        return off;
    }

    private void sound(Walker w, String id, float volume) { world.playSound(w.mob.getLocation(), "minecraft:" + id, volume, 0.9f + rng.nextFloat() * 0.2f); }
}
