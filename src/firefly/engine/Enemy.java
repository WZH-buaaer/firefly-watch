package firefly.engine;

import firefly.data.Difficulty;
import firefly.data.EnemyType;
import firefly.data.Point;
import firefly.data.Route;
import firefly.data.Spawn;

/**
 * 敌人按路线弧长移动，速度单位为像素/秒。
 * 同类减速可以刷新；不同种类并行倒计时，取较强者，不重复相乘。
 */
public final class Enemy {
    private static final int HEAL_INTERVAL = 75;
    private static final int FROST_TIME = 2 * Game.TICKS_PER_SECOND;
    private static final int WINTER_TIME = Game.TICKS_PER_SECOND;
    private static final double WINTER_POWER = 0.20;
    private static final double HEAL_RATIO = 0.12;

    private final EnemyType type;
    private final Route route;
    private final double speedPerTick;
    private final double maxHp;
    private double hp;
    private Point position;
    private double distance;
    private boolean flip;
    private boolean shield;
    private int frozenTicks;
    private int winterTicks;
    private int healCountdown = HEAL_INTERVAL;

    // 同时被不同等级冰晶花打中，强减速到期后仍允许弱减速生效。
    private final int[] frostTicks = new int[Tower.MAX_LEVEL];
    private final double[] frostPower = new double[Tower.MAX_LEVEL];

    Enemy(Spawn spawn, Route route, Difficulty difficulty) {
        this.type = spawn.type();
        this.route = route;
        maxHp = type.hp() * spawn.hpFactor();
        hp = maxHp;
        speedPerTick = type.speed() * difficulty.speedFactor() / Game.TICKS_PER_SECOND;
        shield = type == EnemyType.MOTH;
        position = route.at(0);
        flip = route.at(1).x() < position.x();
    }

    public EnemyType type() {
        return type;
    }

    public double x() {
        return position.x();
    }

    public double y() {
        return position.y();
    }

    public double hp() {
        return hp;
    }

    public double maxHp() {
        return maxHp;
    }

    public boolean slowed() {
        return slowRatio() > 0;
    }

    public boolean frozen() {
        return frozenTicks > 0;
    }

    public boolean shielded() {
        return shield;
    }

    public boolean flip() {
        return flip;
    }

    boolean alive() {
        return hp > 0 && remainingDistance() > 0;
    }

    double remainingDistance() {
        return route.length() - distance;
    }

    double distanceSquared(double x, double y) {
        double dx = x - x();
        double dy = y - y();
        return dx * dx + dy * dy;
    }

    private int statusDuration(int ticks) {
        return type == EnemyType.BOSS ? ticks * 2 / 5 : ticks;
    }

    void freeze() {
        frozenTicks = statusDuration(Skill.FREEZE_TIME);
    }

    void frost(int level, double power) {
        frostTicks[level - 1] = statusDuration(FROST_TIME);
        frostPower[level - 1] = power;
    }

    void chill() {
        winterTicks = statusDuration(WINTER_TIME);
    }

    private double slowRatio() {
        double strongest = winterTicks > 0 ? WINTER_POWER : 0;
        for (int i = 0; i < frostTicks.length; i++) {
            if (frostTicks[i] > 0) {
                strongest = Math.max(strongest, frostPower[i]);
            }
        }
        return strongest;
    }

    /** 护盾吸收整次命中，返回值告知外部是否可以施加附加效果。 */
    boolean takeHit(double damage, boolean ignoreArmor) {
        if (shield) {
            shield = false;
            return false;
        }
        double actual = ignoreArmor ? damage : Math.max(damage * 0.2, damage - type.armor());
        hp = Math.max(0, hp - actual);
        return true;
    }

    boolean heal() {
        if (!alive() || hp >= maxHp || type == EnemyType.SHAMAN || type == EnemyType.BOSS) {
            return false;
        }
        hp = Math.min(maxHp, hp + maxHp * HEAL_RATIO);
        return true;
    }

    /** 冻结时敌人无法移动或施法，已有减速仍按真实逻辑帧到期。 */
    boolean readyToHeal() {
        if (type != EnemyType.SHAMAN || frozen()) {
            return false;
        }
        if (--healCountdown > 0) {
            return false;
        }
        healCountdown = HEAL_INTERVAL;
        return true;
    }

    void march() {
        if (!frozen()) {
            distance = Math.min(route.length(), distance + speedPerTick * (1 - slowRatio()));
            Point next = route.at(distance);
            if (Math.abs(next.x() - position.x()) > 0.01) {
                flip = next.x() < position.x();
            }
            position = next;
        }

        if (frozenTicks > 0) {
            frozenTicks--;
        }
        if (winterTicks > 0) {
            winterTicks--;
        }
        for (int i = 0; i < frostTicks.length; i++) {
            if (frostTicks[i] > 0) {
                frostTicks[i]--;
            }
        }
    }
}
