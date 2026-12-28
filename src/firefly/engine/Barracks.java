package firefly.engine;

import firefly.data.Branch;
import firefly.data.Point;
import firefly.data.Route;
import firefly.data.TowerType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 兵营指挥与阵地管理。战斗阶段调兵有移动时间，备战阶段允许直接落位。 */
final class Barracks {
    private static final int SNAP_RADIUS = 55;
    private final Game game;
    private final List<Guard> guards = new ArrayList<>();
    private final List<Guard> view = Collections.unmodifiableList(guards);

    Barracks(Game game) {
        this.game = game;
    }

    List<Guard> guards() {
        return view;
    }

    /**
     * 使用与怪物移动相同的道路采样点。只在兵营可达范围内找距鼠标最近的点，
     * 避免十字路口的一条不可达道路抢占另一条有效目标。自动部署时以塔座为参照。
     */
    Point nearest(Tower camp, Point request) {
        double reach = game.range(camp.type(),camp.level());
        double best = request == null ? Double.POSITIVE_INFINITY : SNAP_RADIUS;
        Point target = request == null ? camp.center() : request;
        Point selected = null;
        for (Route road : game.stage().routes()) {
            for (Point candidate : road.points()) {
                if (candidate.x() < 26 || candidate.x() > game.stage().width() - 26 ||
                        candidate.y() < 26 || candidate.y() > game.stage().height() - 26) continue;
                if (candidate.distance(camp.center()) > reach) continue;
                double distance = candidate.distance(target);
                if (distance < best) {
                    best = distance;
                    selected = candidate;
                }
            }
        }
        return selected;
    }

    boolean recruit(Tower camp) {
        Point post = nearest(camp,null);
        if (post == null) return false;
        camp.rally(post);
        for (int i=0; i<camp.guardCount(); i++) {
            guards.add(new Guard(camp,i,game.phase() == Phase.READY));
        }
        return true;
    }

    void disband(Tower camp) {
        guards.removeIf(g -> {
            if (g.camp() != camp) return false;
            g.release();
            return true;
        });
    }

    void promote(Tower camp) {
        // 成长只补足新获得的生命上限，避免升级重置已受的伤害或直接复活。
        double old = camp.type().power(camp.level()-1);
        for (Guard guard : guards) {
            if (guard.camp() == camp) guard.restore(guard.maxHp()-old);
        }
        if (camp.branch() == Branch.SHIELD) reinforce(camp);
    }

    /** 新兵只在备战时直接就位。其余士兵保留原生命、攻击冷却和拦截状态。 */
    void reinforce(Tower camp) {
        guards.add(new Guard(camp, camp.guardCount() - 1, game.phase() == Phase.READY));
    }

    void rally(Tower camp, Point point) {
        camp.rally(point);
        for (Guard guard : guards) {
            if (guard.camp()==camp) guard.reposition(game.phase() == Phase.READY);
        }
    }

    boolean command(Tower camp) {
        if (camp.commandCooldown() > 0) return false;
        boolean answered = false;
        for (Guard guard : guards) {
            if (guard.camp() == camp && guard.alive()) {
                answered = true;
                guard.restore(guard.maxHp() * .4);
                game.emit(Fx.area(Fx.Kind.HEAL,guard.x(),guard.y(),24));
            }
        }
        if (answered) camp.orderCharge();
        return answered;
    }

    void regroup() {
        for (Guard guard : guards) guard.assemble(true);
    }

    void advance(Combat combat) {
        for (Guard guard : guards) {
            if (guard.regenerate()) {
                game.emit(Fx.area(Fx.Kind.HEAL, guard.x(), guard.y(), 20));
            }
            if (!guard.mobilize()) continue;
            Tower camp = guard.camp();
            Enemy target = acquire(guard,combat.enemies());
            if (target == null) {
                guard.returnToPost();
                continue;
            }
            if (!guard.approach(target)) continue;
            int interval = game.interval(TowerType.CAMP,camp.level());
            if (guard.readyToStrike(interval)) combat.guardStrike(guard,target);
            if (target.alive()) guard.hold(target);
            else guard.release();
        }
        for (Tower tower : game.towers()) {
            if (tower.type() == TowerType.CAMP) tower.tickCommand();
        }
    }

    /** 优先截住漏网目标，所有敌人均已被拦截时才支援同伴。 */
    private Enemy acquire(Guard guard, List<Enemy> enemies) {
        Tower camp = guard.camp();
        boolean hunter = camp.branch()==Branch.HUNTER;
        int radius = Game.guardRange(camp.branch());
        double value = Double.POSITIVE_INFINITY;
        Enemy best = null;
        for (Enemy enemy : enemies) {
            if (!enemy.alive() || (!hunter && enemy.type().flying())) continue;
            double fromPost = enemy.distanceSquared(camp.rally().x(),camp.rally().y());
            if (fromPost > radius*radius) continue;
            double distance = enemy.distanceSquared(guard.x(),guard.y());
            // 同伴仍在拦截前排时保持阵地，接触不同目标比所有人挤向同一敌人更有利。
            double rank = camp.target().priority(enemy,distance);
            if (enemy.blocked()) rank += 1_000_000;
            if (rank < value) {
                best = enemy;
                value = rank;
            }
        }
        return best;
    }
}
