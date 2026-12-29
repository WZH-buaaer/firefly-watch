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
    public static final int CHARGE_DURATION = 3 * Game.TICKS_PER_SECOND;
    public static final int BARRIER_RADIUS = 140;
    private static final int BARRIER_INTERVAL = 3 * Game.TICKS_PER_SECOND;
    private static final int RUSH_INTERVAL = 4 * Game.TICKS_PER_SECOND;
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
    private final int lane;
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
    private int sluiceTicks;
    private int healCountdown = HEAL_INTERVAL;
    private int silenceTicks;
    private int nextBurn;
    private final int[] burnTicks = new int[Talent.EMBER.maxRank() + 1];
    private final Tower[] burnOwners = new Tower[burnTicks.length];
    private final int[] snareTicks = new int[Talent.SNARE.maxRank()];
    private boolean inspired;
    private Guard blocker;
    private int calls;
    private Poison poison;
    private int rushWait = RUSH_INTERVAL;
    private int rushTicks;
    private int barrierWait = BARRIER_INTERVAL;
    private int chargeTicks;
    private int empoweredTicks;
    private final int[] auroraTicks = new int[Talent.CHILL_RAY.maxRank() + 1];

    // 同时被不同等级冰晶花打中，强减速到期后仍允许弱减速生效。
    private final int[] frostTicks = new int[Tower.MAX_LEVEL];
    private final double[] frostPower = new double[Tower.MAX_LEVEL];

    Enemy(Spawn spawn, Route route, Difficulty difficulty) {
        this.type = spawn.type();
        this.lane = spawn.route();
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

    /** 入口编号在合流后仍保留，召唤物与召唤者归在同一路。 */
    public int lane() { return lane; }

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

    public int poisonStacks() { return poison == null ? 0 : poison.count; }
    public boolean charging() { return chargeTicks > 0; }
    public int chargeTicks() { return chargeTicks; }
    public int phaseNumber() { return calls + 1; }
    public boolean rushing() { return rushTicks > 0; }
    public boolean empowered() { return empoweredTicks > 0; }

    /** 灯芯灵只给附近同伴加盾，冻结和沉默期间计时暂停。 */
    boolean readyToWard() {
        if (type != EnemyType.WICK || !canCast() || --barrierWait > 0) return false;
        barrierWait = BARRIER_INTERVAL;
        return true;
    }

    boolean grantShield() {
        if (shield || !alive()) return false;
        shield = true;
        return true;
    }

    void empower() {
        empoweredTicks = 5 * Game.TICKS_PER_SECOND;
        grantShield();
    }

    /**
     * 每次只启动一道血线。先消费本次施法机会，避免打断后无限重试。
     * 同帧跨过两道阈值时，第二次必须等前一次结算、控制解除后才能开始。
     */
    boolean beginRitual() {
        if (type != EnemyType.REGENT || charging() || !canCast() || calls >= CALL_THRESHOLDS.length
                || hp > maxHp * CALL_THRESHOLDS[calls]) return false;
        calls++;
        chargeTicks = CHARGE_DURATION;
        return true;
    }

    boolean interruptRitual() {
        if (!charging() || (!frozen() && !silenced())) return false;
        chargeTicks = 0;
        return true;
    }

    boolean finishRitual() {
        return charging() && --chargeTicks == 0;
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
        Enemy child = new Enemy(new Spawn(0, lane, EnemyType.WISP, hpFactor), route, difficulty);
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

    public double remainingDistance() {
        return route.length() - distance;
    }

    double distanceSquared(double x, double y) {
        double dx = x - x();
        double dy = y - y();
        return dx * dx + dy * dy;
    }

    private int statusDuration(int ticks) {
        return type.boss() ? ticks * 2 / 5 : ticks;
    }

    void freeze() {
        freezeFor(Skill.FREEZE_TIME);
    }

    void freezeFor(int ticks) {
        frozenTicks = Math.max(frozenTicks, statusDuration(ticks));
        rushTicks = 0;
    }

    void silence() {
        silence(Talent.HUSH.value(0));
    }

    void silence(int ticks) {
        silenceTicks = Math.max(silenceTicks, statusDuration(ticks));
        rushTicks = 0;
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

    /**
     * 仅中毒者分配容器。三层共用剩余时长，每次追加刷新持续时间但不推迟下一跳。
     * 新毒挤出最早的一层，每层保留施加时的独立威力，击杀归于最后一次施毒者。
     */
    private static final class Poison {
        private final double[] layers = new double[3];
        private int count;
        private int slot;
        private int life;
        private int pulse = Game.TICKS_PER_SECOND / 2;
        private Tower owner;

        void add(Tower source, double strength) {
            owner = source;
            layers[slot] = strength;
            slot = (slot + 1) % layers.length;
            count = Math.min(count + 1, layers.length);
            life = 3 * Game.TICKS_PER_SECOND;
        }

        double strength() {
            return layers[0] + layers[1] + layers[2];
        }
    }

    void poison(Tower source, double strength) {
        if (poison == null) poison = new Poison();
        poison.add(source, strength);
    }

    void clearPoison() {
        poison = null;
    }

    boolean tickPoison() {
        if (poison == null || !alive()) return false;
        boolean pulse = --poison.pulse == 0;
        if (pulse) {
            poison.pulse = Game.TICKS_PER_SECOND / 2;
            // 毒素不受固定护甲影响，仍受护盾和魔法抗性限制。
            absorb(poison.strength(), true, type.resistPercent(true));
            if (!alive()) poison.owner.creditKill();
        }
        if (--poison.life == 0) clearPoison();
        return pulse;
    }

    void frost(int level, double power) {
        frostTicks[level - 1] = statusDuration(FROST_TIME);
        frostPower[level - 1] = power;
    }

    void chill() {
        winterTicks = statusDuration(WINTER_TIME);
    }

    /** 沿原路线倒退，弯道和岔路处不会被推到另一条路或入口之前。 */
    void washBack() {
        double rollback = type.boss() ? 42 : 105;
        distance = Math.max(0, distance - rollback);
        position = route.at(distance);
        flip = route.at(distance + 1).x() < position.x();
        blocker = null;
        rushTicks = 0;
        sluiceTicks = statusDuration(3 * Game.TICKS_PER_SECOND);
    }

    /** 与主动法术一样无视护甲和塔伤抗性。首领仅承受六成伤害，弩炮额外贯穿护盾。 */
    void mechanismHit(int damage, boolean shatter) {
        if (shatter) shield = false;
        takeHit(type.boss() ? damage * .6 : damage, true);
    }

    void snare(int rank) {
        snareTicks[rank - 1] = statusDuration(Game.TICKS_PER_SECOND);
    }

    void aurora(int rank) {
        auroraTicks[rank] = statusDuration(Game.TICKS_PER_SECOND);
    }

    private double slowRatio() {
        double strongest = winterTicks > 0 ? WINTER_POWER : 0;
        if (sluiceTicks > 0) strongest = .55;
        for (int i = 0; i < auroraTicks.length; i++) {
            if (auroraTicks[i] > 0) strongest = Math.max(strongest, Talent.CHILL_RAY.ratio(i));
        }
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

    /** 灵力普攻不受固定护甲影响，仍可被护盾或魔法抗性抵挡。 */
    boolean takeSpiritHit(double damage) {
        return absorb(damage, true, type.resistPercent(true));
    }

    boolean takeTowerHit(TowerType source, Branch branch, double damage) {
        if (branch == Branch.SUNLANCE) shield = false;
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
        if (!alive() || hp >= maxHp || type == EnemyType.SHAMAN || type.boss()) {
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

    /** 每四秒可冲锋一秒。进入近战或被控制时立即结束冲锋，不保留未走完的冲刺。 */
    private void updateRush() {
        if (blocked() || frozen() || silenced()) {
            rushTicks = 0;
            return;
        }
        if (rushTicks > 0) rushTicks--;
        if (--rushWait == 0) {
            rushWait = RUSH_INTERVAL;
            rushTicks = Game.TICKS_PER_SECOND;
        }
    }

    void march() {
        if (type == EnemyType.RAM) updateRush();
        if (!frozen() && !blocked() && !charging()) {
            // 蛾皇的强化与战鼓光环只取较强者，避免两层加速相乘。
            double speed = speedPerTick * (empowered() ? 1.35 : inspired ? 1.25 : 1) * (1 - slowRatio());
            if (rushing()) speed *= 2.2;
            distance = Math.min(route.length(), distance + speed);
            Point next = route.at(distance);
            if (Math.abs(next.x() - position.x()) > 0.01) {
                flip = next.x() < position.x();
            }
            position = next;
        }

        if (silenceTicks > 0) silenceTicks--;
        if (sluiceTicks > 0) sluiceTicks--;
        if (empoweredTicks > 0) empoweredTicks--;
        if (frozenTicks > 0) {
            frozenTicks--;
        }
        if (winterTicks > 0) {
            winterTicks--;
        }
        for (int i = 0; i < snareTicks.length; i++) {
            if (snareTicks[i] > 0) snareTicks[i]--;
        }
        for (int i = 0; i < auroraTicks.length; i++) {
            if (auroraTicks[i] > 0) auroraTicks[i]--;
        }
        for (int i = 0; i < frostTicks.length; i++) {
            if (frostTicks[i] > 0) {
                frostTicks[i]--;
            }
        }
    }
}
