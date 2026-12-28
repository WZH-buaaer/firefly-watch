package firefly.engine;

import firefly.data.Branch;
import firefly.data.Point;
import firefly.data.Talent;

/**
 * 士兵属于一座兵营。复活、移动、攻击和反击各自计时，改变集结点不会刷新攻击间隔。
 * 未抵达新阵地前士兵不再拦路，调兵时需要考虑路上的空档。
 */
public final class Guard {
    public static final int RESPAWN_TICKS = 5 * Game.TICKS_PER_SECOND;
    private static final double MARCH_STEP = 165.0 / Game.TICKS_PER_SECOND;
    private final Tower camp;
    private final int index;
    private Point position;
    private Enemy engaged;
    private double hp;
    private int cooldown;
    private int respawn;
    private int regenClock;
    private boolean deploying;

    Guard(Tower camp, int index, boolean ready) {
        this.camp = camp;
        this.index = index;
        assemble(ready);
    }

    public int slot() { return camp.slot(); }
    public double x() { return position.x(); }
    public double y() { return position.y(); }
    public double hp() { return hp; }
    public int respawn() { return respawn; }
    public boolean alive() { return hp > 0; }
    public boolean fighting() { return engaged != null && engaged.alive(); }

    public double maxHp() {
        return camp.type().power(camp.level()) * (camp.branch() == Branch.SHIELD ? 1.5 : 1);
    }

    Tower camp() {
        return camp;
    }

    private Point formation() {
        // 三名前卫保持原有阵形，扩编后的两名增援分别守在侧后方。
        int offsetX = index == 2 ? -18 : index >= 3 ? 36 : 8;
        int offsetY = index == 2 ? 0 : index == 0 || index == 3 ? -17 : 17;
        return new Point(camp.rally().x() + offsetX, camp.rally().y() + offsetY);
    }

    void assemble(boolean ready) {
        release();
        hp = maxHp();
        cooldown = 0;
        respawn = 0;
        regenClock = 0;
        deploying = !ready;
        position = ready ? formation() : camp.center();
    }

    void reposition(boolean ready) {
        release();
        deploying = true;
        if (ready && alive()) {
            position = formation();
            deploying = false;
        }
    }

    void release() {
        if (engaged != null) {
            engaged.release(this);
            engaged = null;
        }
    }

    /** 水闸可能在两帧之间冲走目标，围攻该目标的士兵都必须即时脱离。 */
    void disengage(Enemy enemy) {
        if (engaged == enemy) release();
    }

    void restore(double amount) {
        if (alive()) hp = Math.min(maxHp(), hp + amount);
    }

    private boolean protectedByOak() {
        return camp.branch() == Branch.SHIELD && camp.rank(1) > 0;
    }

    /** 按每名士兵的存活时间独立计时，调兵不刷新，死亡期间不累积。 */
    boolean regenerate() {
        if (!alive() || !protectedByOak() || ++regenClock < 2 * Game.TICKS_PER_SECOND) return false;
        regenClock = 0;
        if (hp >= maxHp()) return false;
        restore(maxHp() * Talent.OAK.ratio(camp.rank(1)));
        return true;
    }

    /** 返回 true 表示已部署，可接受本帧的作战任务。 */
    boolean mobilize() {
        if (!alive()) {
            if (--respawn == 0) assemble(false);
            return false;
        }
        cooldown = Math.max(0, cooldown - (camp.commandTime() > 0 ? 2 : 1));
        if (deploying) {
            deploying = !walk(formation());
            return false;
        }
        return true;
    }

    private boolean walk(Point target) {
        double distance = position.distance(target);
        double speed = MARCH_STEP * (camp.commandTime() > 0 ? 1.5 : 1.0);
        if (distance <= speed) {
            position = target;
            return true;
        }
        position = position.toward(target, speed / distance);
        return false;
    }

    void returnToPost() {
        release();
        walk(formation());
    }

    /** 普通士兵需要靠近目标才能攻击或拦截。猎手能隔空射击，但远射不能拦路。 */
    boolean approach(Enemy enemy) {
        if (engaged != enemy) release();
        double close = enemy.distanceSquared(x(),y());
        if (camp.branch() == Branch.HUNTER && close <= 138 * 138) {
            engaged = enemy;
            return true;
        }
        double offsetX = index == 2 ? -24 : index >= 3 ? -10 : 14;
        double offsetY = index == 2 ? 0 : index == 0 || index == 3 ? -19 : 19;
        if (close > 29 * 29) {
            walk(new Point(enemy.x() + offsetX, enemy.y() + offsetY));
            return false;
        }
        engaged = enemy;
        return true;
    }

    boolean readyToStrike(int interval) {
        if (cooldown != 0) return false;
        cooldown = camp.adjustedInterval(interval);
        return true;
    }

    /** 地面敌人与士兵接触时每帧反击。被冻结的敌人不能反击，兽王不会停步。 */
    void hold(Enemy enemy) {
        if (enemy.type().flying() || enemy.distanceSquared(x(),y()) > 29 * 29) return;
        enemy.blockWith(this);
        if (enemy.frozen()) return;
        int retaliation = switch (enemy.type()) {
            case BOSS -> 64;
            case RAM -> 30;
            case SHELL -> 24;
            case DRUM, HEX, SHAMAN, WICK -> 18;
            default -> 14;
        };
        // 现有敌人的接触反击均视作物理伤害。
        double taken = (double)retaliation / Game.TICKS_PER_SECOND;
        if (protectedByOak()) taken *= 0.9;
        hp = Math.max(0, hp - taken);
        if (hp == 0) {
            release();
            respawn = RESPAWN_TICKS;
        }
    }
}
