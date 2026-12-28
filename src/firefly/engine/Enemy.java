package firefly.engine;

import firefly.data.Branch;
import firefly.data.Difficulty;
import firefly.data.EnemyType;
import firefly.data.Point;
import firefly.data.Route;
import firefly.data.Spawn;
import firefly.data.Talent;
import firefly.data.TowerType;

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
    private static final int BURN_PERIOD = 15;
    private static final int BURN_DURATION = 90;
    private static final double[] CALL_THRESHOLDS = {.70, .35};

    private final EnemyType type;
    private final Route route;
    private final double speedPerTick;
    private final double maxHp;
    private final double hpFactor;
    private double hp;
    private Point position;
    private double distance;
    private boolean flip;
    private boolean shield;
    private int frozenTicks;
    private int winterTicks;
    private int healCountdown = HEAL_INTERVAL;
    private int silenceTicks;
    private int nextBurn;
    private final int[] burnTicks = new int[Talent.EMBER.maxRank() + 1];
    private final Tower[] burnOwners = new Tower[burnTicks.length];
    private final int[] snareTicks = new int[Talent.SNARE.maxRank()];
    private boolean inspired;
    private Guard blocker;
    private int calls;

    // 同时被不同等级冰晶花打中，强减速到期后仍允许弱减速生效。
    private final int[] frostTicks = new int[Tower.MAX_LEVEL];
    private final double[] frostPower = new double[Tower.MAX_LEVEL];

    Enemy(Spawn spawn, Route route, Difficulty difficulty) {
        this.type = spawn.type();
        this.route = route;
        hpFactor = spawn.hpFactor();
        maxHp = type.hp() * hpFactor;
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

    public boolean inspired() {
        return inspired;
    }

    public boolean blocked() {
        return blocker != null;
    }

    public boolean silenced() {
        return silenceTicks > 0;
    }

    public boolean burning() {
        return nextBurn > 0;
    }

    /** 光环和卡位取决于本帧的距离，不能永久留在对象上。 */
    void resetContacts() {
        inspired = false;
        blocker = null;
    }

    void inspire() {
        inspired = true;
    }

    void blockWith(Guard guard) {
        if (type.blockable() && blocker == null) blocker = guard;
    }

    void release(Guard guard) {
        if (blocker == guard) blocker = null;
    }

    boolean canCast() {
        return alive() && !frozen() && !silenced();
    }

    /** 每次血量跨过一个门槛就允许一次召唤。冻结或沉默期间推迟判定。 */
    boolean readyToCall() {
        return type == EnemyType.BOSS && canCast() && calls < CALL_THRESHOLDS.length
                && hp <= maxHp * CALL_THRESHOLDS[calls];
    }

    void called() {
        calls++;
    }

    /** 影灵沿原路线从兽王身后生成。同一波的生命倍率（含难度）只应用一次。 */
    Enemy minion(Difficulty difficulty, int index, int total) {
        Enemy child = new Enemy(new Spawn(0, 0, EnemyType.WISP, hpFactor), route, difficulty);
        // 在入口附近可用路程不足时等比压缩队形，避免多只影灵全部挤在起点。
        double span = 32 + 37 * (total - 1);
        double offset = (32 + 37 * index) * Math.min(1, distance / span);
        child.distance = Math.max(0, distance - offset);
        child.position = route.at(child.distance);
        child.flip = route.at(child.distance + 1).x() < child.x();
        return child;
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
        freezeFor(Skill.FREEZE_TIME);
    }

    void freezeFor(int ticks) {
        frozenTicks = Math.max(frozenTicks, statusDuration(ticks));
    }

    void silence() {
        silence(Talent.HUSH.value(0));
    }

    void silence(int ticks) {
        silenceTicks = Math.max(silenceTicks, statusDuration(ticks));
    }

    /** 各级灼烧独立续时，伤害只取仍生效的最高级。新炮弹不推迟下一跳。 */
    void ignite(Tower owner, int rank) {
        if (!burning()) nextBurn = BURN_PERIOD;
        burnTicks[rank] = BURN_DURATION;
        burnOwners[rank] = owner;
    }

    boolean tickBurn() {
        if (!burning()) return false;
        int strongest = 0;
        boolean remaining = false;
        for (int rank = 0; rank < burnTicks.length; rank++) {
            if (burnTicks[rank] == 0) continue;
            strongest = rank;
            if (--burnTicks[rank] > 0) remaining = true;
        }
        boolean hit = --nextBurn == 0;
        if (hit) {
            nextBurn = BURN_PERIOD;
            takeHit(Talent.EMBER.value(strongest), true);
            if (!alive()) burnOwners[strongest].creditKill();
        }
        if (!remaining) nextBurn = 0;
        for (int rank = 0; rank < burnTicks.length; rank++) {
            if (burnTicks[rank] == 0) burnOwners[rank] = null;
        }
        return hit;
    }

    void frost(int level, double power) {
        frostTicks[level - 1] = statusDuration(FROST_TIME);
        frostPower[level - 1] = power;
    }

    void chill() {
        winterTicks = statusDuration(WINTER_TIME);
    }

    void snare(int rank) {
        snareTicks[rank - 1] = statusDuration(Game.TICKS_PER_SECOND);
    }

    private double slowRatio() {
        double strongest = winterTicks > 0 ? WINTER_POWER : 0;
        for (int i = 0; i < snareTicks.length; i++) {
            if (snareTicks[i] > 0) strongest = Math.max(strongest, Talent.SNARE.ratio(i + 1));
        }
        for (int i = 0; i < frostTicks.length; i++) {
            if (frostTicks[i] > 0) {
                strongest = Math.max(strongest, frostPower[i]);
            }
        }
        return strongest;
    }

    /** 护盾吸收整次命中，返回值告知外部是否可以施加附加效果。 */
    boolean takeHit(double damage, boolean ignoreArmor) {
        return absorb(damage, ignoreArmor, 0);
    }

    boolean takeTowerHit(TowerType source, Branch branch, double damage) {
        boolean pierce = branch == Branch.RANGER;
        return absorb(damage, pierce, pierce ? 0 : type.resistPercent(source.magic()));
    }

    /** 先破盾，后按次扣护甲，最后按伤害类别应用百分比抗性。 */
    private boolean absorb(double damage, boolean pierce, int resistance) {
        if (shield) {
            shield = false;
            return false;
        }
        double actual = pierce ? damage : Math.max(damage * 0.2, damage - type.armor());
        hp = Math.max(0, hp - actual * (100 - resistance) / 100);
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
        if (type != EnemyType.SHAMAN || !canCast()) {
            return false;
        }
        if (--healCountdown > 0) {
            return false;
        }
        healCountdown = HEAL_INTERVAL;
        return true;
    }

    void march() {
        if (!frozen() && !blocked()) {
            double speed = speedPerTick * (inspired ? 1.25 : 1) * (1 - slowRatio());
            distance = Math.min(route.length(), distance + speed);
            Point next = route.at(distance);
            if (Math.abs(next.x() - position.x()) > 0.01) {
                flip = next.x() < position.x();
            }
            position = next;
        }

        if (silenceTicks > 0) silenceTicks--;
        if (frozenTicks > 0) {
            frozenTicks--;
        }
        if (winterTicks > 0) {
            winterTicks--;
        }
        for (int i = 0; i < snareTicks.length; i++) {
            if (snareTicks[i] > 0) snareTicks[i]--;
        }
        for (int i = 0; i < frostTicks.length; i++) {
            if (frostTicks[i] > 0) {
                frostTicks[i]--;
            }
        }
    }
}
